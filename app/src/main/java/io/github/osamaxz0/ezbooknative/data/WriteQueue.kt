package io.github.osamaxz0.ezbooknative.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.AmountMotion
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.LedgerBus
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.OfflineException
import io.github.osamaxz0.ezbooknative.core.Time
import io.github.osamaxz0.ezbooknative.data.db.PendingOpEntity
import io.github.osamaxz0.ezbooknative.data.db.QueueDb
import java.io.File
import java.util.UUID

/**
 * Offline write queue (0.92.21) — local-first queued writes against the
 * server mirror, per the design notes (Dec 10/12):
 *
 * - Offline (NetState not validated) add/edit/delete land locally with
 *   pending markers and queue here; on reconnect the queue pushes in order.
 * - Creates get negative temp ids (`-opId`); the server id remaps on confirm.
 *   Edits/deletes *of a pending create* fold into its payload — no second op
 *   ever points at a row the server doesn't know.
 * - CREATE carries a stable `clientSessionId` (dedupe verified on the demo
 *   instance Dec 14 2026: same session id → same transaction id), so an
 *   unknown-outcome retry resends the same UUID safely. MODIFY has no dedupe
 *   but is a full replace, so resending the same body is idempotent; its
 *   unknown-outcome path first fingerprint-checks via get.json.
 * - Before pushing an UPDATE/DELETE the server row is compared (full-row
 *   `comparableOne`) against the queued base: changed → CONFLICT, and the
 *   owner resolves it in the sheet. Creates never conflict. Server stays
 *   authoritative; balances are never adjusted locally.
 * - Photo bytes for queued writes live under `pending-queue/` in filesDir
 *   and upload at push time (each with its own stable session id; the
 *   uploaded picture id is persisted per photo so a retry never re-uploads
 *   blindly). Successful uploads are referenced by replacing the negative
 *   placeholder ids in the payload's `pictureIds`, in order.
 *
 * This queue is user data in its own DB (`ledger-queue.db`): clear-cache
 * and mirror migrations must never drop it.
 */

enum class PendingState { PENDING, PUSHING, FAILED, CONFLICT }

/** One local photo awaiting upload for a queued write. */
data class PendingPhoto(
    val tempId: Long,
    val file: String,
    val session: String,
    var uploadedId: Long? = null,
)

/**
 * Where offline-picked and local-ledger photos live. `filesDir`, not
 * `cacheDir` (0.99.0): these are the only copy of the bytes, and the OS
 * evicts / "Clear cache" wipes cacheDir. Existing files are moved by
 * [io.github.osamaxz0.ezbooknative.core.StorageMigration].
 */
fun pendingPhotoDir(ctx: android.content.Context): File =
    File(ctx.filesDir, "pending-queue").apply { mkdirs() }

/** Pure: swap negative placeholder picture ids for uploaded server ids. */
internal fun resolvePictureIds(ids: List<Long>, uploads: Map<Long, Long>): List<Long> =
    ids.map { uploads[it] ?: it }

/**
 * A server-down/gateway-page failure is an unknown outcome, never a permanent
 * refusal: keep the op PENDING and retry later (2.0.1).
 */
internal fun isRetryableServerFailure(e: Throwable): Boolean =
    e is java.io.IOException ||
        e is ServerUnavailableException ||
        e.message?.startsWith("API 5") == true

/**
 * Re-applies queued optimistic rows on top of a fetched server month before it
 * is cached, written to the mirror or diffed (2.0.1). Without this a stale
 * server list erased a pending CREATE/UPDATE from the mirror and the next diff
 * reported it as removed.
 */
internal fun mergePendingMonth(
    server: List<Tx>,
    upserts: List<Tx>,
    deletedIds: Set<Long>,
    monthKeyOf: (Tx) -> String,
    ym: String,
): List<Tx> {
    val byId = LinkedHashMap<Long, Tx>()
    server.forEach { byId[it.id] = it }
    deletedIds.forEach { byId.remove(it) }
    upserts.forEach { row -> if (monthKeyOf(row) == ym) byId[row.id] = row }
    return byId.values.sortedWith(
        compareByDescending<Tx> { it.time }
            .thenByDescending { it.timeSequenceId }
            .thenByDescending { it.id },
    )
}

/** Queued account edit payloads (hide/unhide included) ride the same queue. */
internal const val OP_ACCOUNT_MODIFY = "ACCOUNT_MODIFY"

/**
 * Account edits push before transaction ops so a queued hide/rename lands
 * before transactions queued after it; relative order inside each group is
 * kept (opId ascending).
 */
internal fun accountOpsFirst(ops: List<PendingOpEntity>): List<PendingOpEntity> =
    ops.filter { it.kind == OP_ACCOUNT_MODIFY } + ops.filter { it.kind != OP_ACCOUNT_MODIFY }

internal class WriteQueueEngine(private val repo: LedgerRepo) {
    private val dao get() = QueueDb.get(repo.ctx).queueDao()
    private val scopeKey get() = repo.scopeKey
    private val mutex = Mutex()
    private val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun pendingFlow(): Flow<Map<Long, PendingState>> =
        dao.flow(scopeKey).map { ops ->
            ops.associate { op ->
                op.txId to runCatching { PendingState.valueOf(op.state) }.getOrDefault(PendingState.PENDING)
            }
        }

    fun trigger() {
        bg.launch { syncPending() }
    }

    /**
     * The phone having a validated network says nothing about the server.
     * True when the server answered with real JSON (an API error such as a
     * 401 still counts: the server is up, the push path handles the token);
     * false for no answer, timeouts, and gateway error pages (HTML).
     */
    private fun serverAnswers(): Boolean = repo.api.serverReachable()

    /** Set when the reachability probe fails; read by the status line in AppRoot. */
    var serverDown by androidx.compose.runtime.mutableStateOf(false)
        private set

    private var retryJob: kotlinx.coroutines.Job? = null

    /** Retries the whole sync with backoff (15 s doubling to 2 min) while the server stays down. */
    private fun scheduleRetry() {
        if (retryJob?.isActive == true) return
        retryJob = bg.launch {
            var wait = 15_000L
            while (true) {
                kotlinx.coroutines.delay(wait)
                if (!NetState.validated || dao.count(scopeKey) == 0) {
                    serverDown = false
                    break
                }
                syncPending()
                if (!serverDown) break
                wait = (wait * 2).coerceAtMost(120_000L)
            }
        }
    }

    /**
     * Re-applies queued, not-yet-synced rows onto a freshly fetched server
     * month: pending creates/edits keep their optimistic row, pending deletes
     * stay hidden. Without it a refresh landing before (or after a failed)
     * push replaced the mirror month and the row vanished from the list.
     */
    fun overlayPending(key: String, server: List<Tx>): List<Tx> {
        val ops = dao.all(scopeKey)
        if (ops.isEmpty()) return server
        val upserts = mutableListOf<Tx>()
        val deletes = mutableSetOf<Long>()
        for (op in ops) {
            if (op.kind == OP_ACCOUNT_MODIFY) continue
            when (op.kind) {
                "DELETE" -> deletes += op.txId
                "CREATE" -> {
                    val row = repo.mirror.readTx(scopeKey, op.txId) ?: continue
                    if (repo.monthKeyOf(row) != key) continue
                    if (op.state == PendingState.PUSHING.name &&
                        server.any {
                            it.time == row.time && it.type == row.type &&
                                it.sourceAmount == row.sourceAmount && it.categoryId == row.categoryId
                        }
                    ) {
                        // The push already landed; the server copy is the row.
                        continue
                    }
                    upserts += row
                }
                "UPDATE" -> {
                    val row = repo.mirror.readTx(scopeKey, op.txId) ?: continue
                    if (repo.monthKeyOf(row) == key) {
                        upserts += row
                    } else {
                        // Edited into another month: gone from this one until it syncs.
                        deletes += op.txId
                    }
                }
            }
        }
        return mergePendingMonth(server, upserts, deletes, { repo.monthKeyOf(it) }, key)
    }

    suspend fun opFor(txId: Long): PendingOpEntity? = withContext(Dispatchers.IO) {
        dao.forTx(scopeKey, txId)
    }

    suspend fun pendingCount(): Int = withContext(Dispatchers.IO) {
        dao.count(scopeKey)
    }

    suspend fun projectedBalanceDeltas(): Map<Long, Long> = withContext(Dispatchers.IO) {
        val out = HashMap<Long, Long>()
        fun apply(tx: Tx?, sign: Long) {
            if (tx == null) return
            for ((id, d) in LedgerRepo.txBalanceMovements(tx)) out[id] = (out[id] ?: 0L) + sign * d
        }
        for (op in dao.all(scopeKey)) {
            val state = runCatching { PendingState.valueOf(op.state) }.getOrDefault(PendingState.PENDING)
            if (state == PendingState.FAILED || state == PendingState.CONFLICT) continue
            when (op.kind) {
                "CREATE" -> apply(repo.mirror.readTx(scopeKey, op.txId), 1)
                "UPDATE" -> {
                    apply(repo.mirror.readTx(scopeKey, op.txId), 1)
                    apply(txFromQueueJson(op.baseJson), -1)
                }
                "DELETE" -> apply(txFromQueueJson(op.baseJson), -1)
            }
        }
        out.filterValues { it != 0L }
    }

    // ── queueing ─────────────────────────────────────────────────────────

    suspend fun queueCreate(
        payload: JSONObject,
        session: String,
        photos: List<PendingPhoto>,
        buildRow: (Long) -> Tx,
    ): Long = withContext(Dispatchers.IO) {
        val body = JSONObject(payload.toString()).put("clientSessionId", session)
        val opId = dao.insert(
            PendingOpEntity(
                scope = scopeKey, kind = "CREATE", txId = 0,
                payloadJson = body.toString(), baseJson = "",
                clientSessionId = session, state = PendingState.PENDING.name,
                createdAt = System.currentTimeMillis(), photosJson = photosToJson(photos),
            ),
        )
        val tempId = -opId
        dao.update(dao.all(scopeKey).first { it.opId == opId }.copy(txId = tempId))
        val row = buildRow(tempId)
        AmountMotion.expectChange()
        repo.mirror.putTx(scopeKey, repo.monthKeyOf(row), row)
        repo.dropMonthCache(repo.monthKeyOf(row))
        if (NetState.validated) trigger()
        tempId
    }

    suspend fun queueReplaceCreate(
        tempId: Long, payload: JSONObject, photos: List<PendingPhoto>, row: Tx,
    ) = withContext(Dispatchers.IO) {
        val op = dao.forTx(scopeKey, tempId) ?: return@withContext
        deletePhotoFiles(photosFromJson(op.photosJson), keep = photos.map { it.file }.toSet())
        val body = JSONObject(payload.toString()).put("clientSessionId", op.clientSessionId)
        dao.update(op.copy(payloadJson = body.toString(), photosJson = photosToJson(photos)))
        AmountMotion.expectChange()
        repo.mirror.putTx(scopeKey, repo.monthKeyOf(row), row)
        repo.dropMonthCache(repo.monthKeyOf(row))
        if (NetState.validated) trigger()
    }

    suspend fun queueUpdate(
        base: Tx, payload: JSONObject, photos: List<PendingPhoto>, optimistic: Tx,
    ) = withContext(Dispatchers.IO) {
        val existing = dao.forTx(scopeKey, base.id)
        if (existing != null && existing.kind == "UPDATE") {
            deletePhotoFiles(photosFromJson(existing.photosJson), keep = photos.map { it.file }.toSet())
            val body = JSONObject(payload.toString()).put("clientSessionId", existing.clientSessionId)
            dao.update(
                existing.copy(
                    payloadJson = body.toString(),
                    photosJson = photosToJson(photos),
                    state = if (existing.state == PendingState.CONFLICT.name) {
                        PendingState.CONFLICT.name
                    } else {
                        PendingState.PENDING.name
                    },
                    error = null,
                ),
            )
        } else {
            dao.insert(
                PendingOpEntity(
                    scope = scopeKey, kind = "UPDATE", txId = base.id,
                    payloadJson = JSONObject(payload.toString())
                        .put("clientSessionId", UUID.randomUUID().toString()).toString(),
                    baseJson = base.toQueueJson(),
                    clientSessionId = UUID.randomUUID().toString(),
                    state = PendingState.PENDING.name,
                    createdAt = System.currentTimeMillis(), photosJson = photosToJson(photos),
                ),
            )
        }
        AmountMotion.expectChange()
        repo.mirror.putTx(scopeKey, repo.monthKeyOf(optimistic), optimistic)
        repo.dropMonthCache(repo.monthKeyOf(optimistic))
        if (NetState.validated) trigger()
    }

    /** Offline/temp delete entry: folds pending creates away, queues the rest. */
    suspend fun queueDelete(tx: Tx) = withContext(Dispatchers.IO) {
        if (tx.id < 0) {
            dropCreate(tx.id)
            return@withContext
        }
        // Base for the conflict compare must be the ORIGINAL server snapshot,
        // not the mirror row: after an offline edit the mirror holds the
        // optimistic row, and comparing the server against that flagged a
        // spurious conflict on every edit-then-delete (0.92.31). A queued
        // UPDATE still carries the original baseJson — use it, then fold it
        // away below.
        val existingOp = dao.forTx(scopeKey, tx.id)
        val base = existingOp?.takeIf { it.kind == "UPDATE" }
            ?.let { txFromQueueJson(it.baseJson) }
            ?: repo.mirror.readTx(scopeKey, tx.id) ?: tx
        existingOp?.let { existing ->
            if (existing.kind == "UPDATE") {
                deletePhotoFiles(photosFromJson(existing.photosJson), keep = emptySet())
                dao.delete(scopeKey, existing.opId)
            }
        }
        val ym = repo.mirror.txMonth(scopeKey, tx.id) ?: repo.monthKeyOf(tx)
        AmountMotion.expectChange()
        repo.mirror.removeTx(scopeKey, tx.id)
        repo.dropMonthCache(ym)
        dao.insert(
            PendingOpEntity(
                scope = scopeKey, kind = "DELETE", txId = tx.id,
                payloadJson = "{}", baseJson = base.toQueueJson(),
                clientSessionId = UUID.randomUUID().toString(),
                state = PendingState.PENDING.name,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    /**
     * Offline account edit (including hide/unhide). The caller has already
     * patched the mirror optimistically; the full accountModify body is
     * queued and folded per account so repeated edits send only the latest
     * state. Uses txId = -opId for its pending marker, which cannot collide
     * with a transaction id or a pending create's -opId (opIds are unique).
     */
    suspend fun queueAccountModify(accountId: Long, body: JSONObject) = withContext(Dispatchers.IO) {
        val existing = dao.all(scopeKey).firstOrNull { op ->
            op.kind == OP_ACCOUNT_MODIFY &&
                runCatching { JSONObject(op.payloadJson).optString("id") }.getOrNull() == accountId.toString()
        }
        if (existing != null) {
            dao.update(
                existing.copy(
                    payloadJson = body.toString(),
                    state = PendingState.PENDING.name,
                    error = null,
                ),
            )
        } else {
            val opId = dao.insert(
                PendingOpEntity(
                    scope = scopeKey, kind = OP_ACCOUNT_MODIFY, txId = 0,
                    payloadJson = body.toString(), baseJson = "",
                    clientSessionId = UUID.randomUUID().toString(),
                    state = PendingState.PENDING.name,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            dao.update(dao.all(scopeKey).first { it.opId == opId }.copy(txId = -opId))
        }
        if (NetState.validated) trigger()
    }

    /** Discards a queued op (owner action from the detail sheet). */
    suspend fun discard(txId: Long) = withContext(Dispatchers.IO) {
        val op = dao.forTx(scopeKey, txId) ?: return@withContext
        when (op.kind) {
            "CREATE" -> dropCreate(txId)
            "UPDATE", "DELETE" -> {
                val base = txFromQueueJson(op.baseJson)
                if (base != null) {
                    AmountMotion.expectChange()
                    repo.mirror.putTx(scopeKey, repo.monthKeyOf(base), base)
                    repo.dropMonthCache(repo.monthKeyOf(base))
                }
                deletePhotoFiles(photosFromJson(op.photosJson), keep = emptySet())
                dao.delete(scopeKey, op.opId)
            }
        }
    }

    suspend fun resolveConflict(txId: Long, keepMine: Boolean, serverRow: Tx?) =
        withContext(Dispatchers.IO) {
            val op = dao.forTx(scopeKey, txId) ?: return@withContext
            if (keepMine) {
                dao.update(op.copy(state = PendingState.PENDING.name, force = 1, error = null))
                trigger()
            } else {
                deletePhotoFiles(photosFromJson(op.photosJson), keep = emptySet())
                dao.delete(scopeKey, op.opId)
                if (serverRow != null) {
                    AmountMotion.expectChange()
                    repo.mirror.putTx(scopeKey, repo.monthKeyOf(serverRow), serverRow)
                    repo.dropMonthCache(repo.monthKeyOf(serverRow))
                } else if (op.kind == "UPDATE") {
                    // Server copy is gone: the optimistic row must not linger.
                    AmountMotion.expectChange()
                    repo.mirror.removeTx(scopeKey, txId)
                }
            }
        }

    /**
     * Classified server fetch (0.92.31): the push-time conflict checks must
     * tell "row is gone" apart from "fetch failed" — conflating them (the old
     * catch-all → null) manufactured spurious conflicts on UPDATE and
     * silently dropped DELETEs on a transient network error. Conservative
     * classification: IO failures and anything unrecognised are Failed
     * (park + retry next sync); only an explicit 404 / "not found" API error
     * is Gone.
     */
    internal sealed interface ServerTxFetch {
        data class Found(val tx: Tx) : ServerTxFetch
        data object Gone : ServerTxFetch
        data class Failed(val error: Throwable) : ServerTxFetch
    }

    suspend fun fetchServerTxResult(id: Long): ServerTxFetch = withContext(Dispatchers.IO) {
        if (id < 0) return@withContext ServerTxFetch.Gone
        try {
            ServerTxFetch.Found(repo.parseTx(repo.api.transactionGet(id), repo.store.token))
        } catch (e: CancellationException) {
            throw e
        } catch (e: java.io.IOException) {
            ServerTxFetch.Failed(e)
        } catch (e: RuntimeException) {
            val msg = e.message.orEmpty()
            if (msg.startsWith("API 404") || msg.contains("not found", ignoreCase = true)) {
                ServerTxFetch.Gone
            } else {
                ServerTxFetch.Failed(e)
            }
        } catch (e: Throwable) {
            ServerTxFetch.Failed(e)
        }
    }

    suspend fun fetchServerTx(id: Long): Tx? =
        (fetchServerTxResult(id) as? ServerTxFetch.Found)?.tx

    /** Months ("yyyy-M") an op touches: its base snapshot and/or payload time. */
    private fun opMonths(op: PendingOpEntity): Set<String> {
        val months = mutableSetOf<String>()
        txFromQueueJson(op.baseJson)?.let { months += repo.monthKeyOf(it) }
        val payload = runCatching { JSONObject(op.payloadJson) }.getOrNull()
        val epoch = payload?.optLong("time", 0L) ?: 0L
        if (epoch > 0L) {
            val off = payload?.optInt("utcOffset", Time.offsetMinutes()) ?: Time.offsetMinutes()
            val local = java.time.Instant.ofEpochSecond(epoch)
                .atOffset(java.time.ZoneOffset.ofTotalSeconds(off * 60))
            months += "${local.year}-${local.monthValue}"
        }
        return months
    }

    // ── sync ─────────────────────────────────────────────────────────────

    private enum class Outcome { DONE, FAILED, CONFLICT, STOP }

    suspend fun syncPending(): Int = withContext(Dispatchers.IO) {
        if (!mutex.tryLock()) return@withContext 0
        var pushed = 0
        var conflicts = 0
        var affectedMonths: Set<String> = emptySet()
        try {
            if (!NetState.validated) {
                // We own the mutex, so no push is in flight: a PUSHING row is
                // stale from a killed process. Show it as waiting, not syncing.
                dao.all(scopeKey)
                    .filter { it.state != PendingState.PENDING.name }
                    .forEach { op ->
                        dao.update(op.copy(state = PendingState.PENDING.name, error = null))
                    }
                return@withContext 0
            }
            val ops = accountOpsFirst(dao.all(scopeKey))
            // Reconnect false positive: a validated network is not a reachable
            // server. Probe before touching any op, so a down server leaves the
            // queue exactly as it was (rows stay, marked pending) and retries.
            if (ops.isNotEmpty()) {
                if (!serverAnswers()) {
                    serverDown = true
                    // Leave every queued op PENDING (a crash mid-push must not
                    // strand one in PUSHING while the server is unreachable).
                    ops.filter { it.state != PendingState.PENDING.name }.forEach { op ->
                        dao.update(op.copy(state = PendingState.PENDING.name, error = null))
                    }
                    repo.disarmReconnectReport()
                    scheduleRetry()
                    return@withContext 0
                }
                serverDown = false
            } else {
                serverDown = false
            }
            // Months this run touches, for the merged sync toast (0.92.31):
            // other-device changes landing in them during the offline window
            // are reported in the push banner instead of arriving silently.
            affectedMonths = ops.filter { it.kind != OP_ACCOUNT_MODIFY }
                .flatMap { opMonths(it) }.toSet()
            for (op in ops) {
                if (!NetState.validated) break
                val outcome = try {
                    when (op.kind) {
                        OP_ACCOUNT_MODIFY -> pushAccountModify(op)
                        "CREATE" -> pushCreate(op)
                        "UPDATE" -> pushUpdate(op)
                        else -> pushDelete(op)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: OfflineException) {
                    dao.update(op.copy(state = PendingState.PENDING.name, error = null))
                    break
                } catch (e: Throwable) {
                    // Post-mutation/reconciliation failure must not strand the op
                    // in PUSHING or crash the sync: CREATE resends are deduped by
                    // clientSessionId and UPDATE/DELETE are idempotent, so parking
                    // as PENDING is safe. (e.g. create landed but rich-fetch
                    // failed — relaunch must not be required.)
                    runCatching { dao.update(op.copy(state = PendingState.PENDING.name, error = null)) }
                    break
                }
                when (outcome) {
                    Outcome.DONE -> pushed++
                    Outcome.CONFLICT -> conflicts++
                    Outcome.FAILED -> Unit
                    Outcome.STOP -> break
                }
            }
        } finally {
            mutex.unlock()
        }
        try {
        // Reconnect report + merged push toast (deadline batch): take the
        // armed baseline first (awaits loader fetches so their diffs land),
        // then fold it into whichever banner this run earns. Consumed even
        // on a plain push run so a stale arm can never fire twice.
        val armed = repo.takeReconnectReport()
        var mergedDetail = ""
        if (pushed > 0) {
            // Merged sync toast (0.92.31): capture pre-fetch net before the
            // force fetch replaces it, so the push banner can also report
            // what arrived from the server while offline. The armed
            // baseline (captured at the restore instant) wins when present.
            val accountsBefore = armed?.accountsBefore ?: repo.cachedAccounts()
            repo.staleAccounts()
            var netPart: String? = null
            try {
                val fresh = repo.accounts(force = true)
                // Per-currency net move (single-currency text is
                // byte-identical to the old gross-sum line).
                netPart = accountsBefore?.let { LedgerRepo.netChangeText(it, fresh) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Disk copy stays as fallback; AppRoot's reload retries.
            }
            // Month id-diff detail (the pull banner's machinery) over the
            // months this run touched. Skipped when anything conflicted: a
            // month refetch would overwrite the optimistic row the
            // ConflictSheet shows as "Yours" — same guard as the bus bump's
            // pushed-only rule in spirit. Armed loader diffs first, then
            // this run's own forced fetch for touched months not yet
            // recorded. Computed BEFORE the bump so the shared in-flight
            // fetch reports its detail here, not to an AppRoot loader.
            val monthDetail = if (conflicts == 0) {
                val armedForAffected = armed?.monthDetails?.entries
                    ?.filter { it.key in affectedMonths }?.map { it.value }.orEmpty()
                val fetched = affectedMonths
                    .filter { armed?.monthDetails?.containsKey(it) != true }
                    .mapNotNull { key ->
                        try {
                            val parts = key.split("-")
                            repo.monthWithChange(parts[0].toInt(), parts[1].toInt(), force = true)
                                .detail.takeIf { it.isNotBlank() }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            null
                        }
                    }
                    .distinct()
                (armedForAffected + fetched).distinct().joinToString(" \u00b7 ")
            } else {
                ""
            }
            // Wording (owner): with no server-side diff the net move is our
            // own push echoed back \u2014 drop it. Net earns its place only
            // alongside a server arrival.
            mergedDetail = buildList {
                if (monthDetail.isNotBlank()) {
                    add(monthDetail)
                    netPart?.let { add(it) }
                }
            }.joinToString(" \u00b7 ")
            // Post-push refresh (0.92.30): balances are the server's
            // arithmetic, so a completed push must refetch them \u2014 nulling the
            // cache alone left Home stale until a manual pull (the reconnect
            // refresh races this push and usually captures pre-push truth).
            // The mirror write emits accountsFlow on every screen regardless
            // of which repo instance pushed; the bus bump makes AppRoot
            // invalidate + bump refresh for the month side. Pushed-only:
            // on conflict a month refetch would overwrite the optimistic row
            // the ConflictSheet shows as "Yours".
            LedgerBus.bump()
        } else if (conflicts == 0 && armed != null) {
            // Empty-queue reconnect (deadline batch): the loaders already
            // fetched silently \u2014 report what actually moved instead of
            // reserving "New changes" for pull-to-refresh. Nothing moved
            // \u2192 nothing said (mergedDetail stays blank, gate below).
            var netPart: String? = null
            try {
                val fresh = repo.accounts(force = true)
                netPart = armed.accountsBefore?.let { LedgerRepo.netChangeText(it, fresh) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Loaders already surface their own failure state.
            }
            val monthDetail = armed.monthDetails.values.distinct().joinToString(" \u00b7 ")
            mergedDetail = buildList {
                if (monthDetail.isNotBlank()) add(monthDetail)
                netPart?.let { add(it) }
            }.joinToString(" \u00b7 ")
        }
        if (pushed > 0 || conflicts > 0 || mergedDetail.isNotBlank()) {
            // Title + body like every other toast (0.94.6, owner): the detail
            // rides the body's second line instead of being mashed into the
            // single-line title where it ellipsised away.
            val changesWord = { n: Int -> if (n == 1) "change" else "changes" }
            val title = when {
                pushed > 0 && conflicts > 0 ->
                    "Synced $pushed ${changesWord(pushed)} · $conflicts ${changesWord(conflicts)} need review"
                pushed > 0 -> "Synced $pushed ${changesWord(pushed)}"
                conflicts > 0 -> "$conflicts ${changesWord(conflicts)} need${if (conflicts == 1) "s" else ""} review"
                else -> "New changes"
            }
            repo.syncNotice?.invoke(SyncNotice(title = title, detail = mergedDetail))
        }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Report/refresh must never mask a successful push or leave the
            // sync in a broken state.
        }
        pushed
    }

    private suspend fun pushAccountModify(op: PendingOpEntity): Outcome {
        var cur = op.copy(state = PendingState.PUSHING.name, error = null)
        dao.update(cur)
        val body = JSONObject(cur.payloadJson)
        try {
            repo.api.accountModify(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OfflineException) {
            dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
            return Outcome.STOP
        } catch (e: Throwable) {
            if (e is java.io.IOException) {
                // Unknown outcome: accountModify is a full replace, so a
                // resend is idempotent when the first request did not land.
                try {
                    repo.api.accountModify(body)
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: OfflineException) {
                    dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
                    return Outcome.STOP
                } catch (e2: Throwable) {
                    if (isRetryableServerFailure(e2)) {
                        parkUnreachable(cur)
                        return Outcome.STOP
                    }
                    markFailed(cur, e2)
                    return Outcome.FAILED
                }
            } else if (isRetryableServerFailure(e)) {
                parkUnreachable(cur)
                return Outcome.STOP
            } else {
                markFailed(cur, e)
                return Outcome.FAILED
            }
        }
        dao.delete(scopeKey, cur.opId)
        return Outcome.DONE
    }

    private suspend fun pushCreate(op: PendingOpEntity): Outcome {
        var cur = op.copy(state = PendingState.PUSHING.name, error = null)
        dao.update(cur)
        val photos = photosFromJson(cur.photosJson).toMutableList()
        val uploaded = uploadPhotos(cur, photos)
        if (uploaded == null) {
            // uploadPhotos already persisted the right state (PENDING or FAILED).
            return if (dao.forTx(scopeKey, cur.txId)?.state == PendingState.FAILED.name) Outcome.FAILED else Outcome.STOP
        }
        cur = uploaded
        photos.clear(); photos.addAll(photosFromJson(cur.photosJson))
        val body = JSONObject(cur.payloadJson)
        body.put("pictureIds", JSONArray().apply {
            resolvePictureIds(payloadPictureIds(body), photos.mapNotNull { p -> p.uploadedId?.let { p.tempId to it } }.toMap())
                .forEach { put(it.toString()) }
        })
        val result = try {
            repo.api.createTransaction(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OfflineException) {
            throw e
        } catch (e: Throwable) {
            if (e is java.io.IOException) {
                // Unknown outcome: the create may have landed. Verified
                // dedupe: resending the same clientSessionId replays the
                // same transaction id instead of duplicating.
                try {
                    repo.api.createTransaction(body)
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: OfflineException) {
                    throw e2
                } catch (e2: Throwable) {
                    if (isRetryableServerFailure(e2)) {
                        parkUnreachable(cur)
                        return Outcome.STOP
                    }
                    markFailed(cur, e2)
                    return Outcome.FAILED
                }
            } else if (isRetryableServerFailure(e)) {
                parkUnreachable(cur)
                return Outcome.STOP
            } else {
                markFailed(cur, e)
                return Outcome.FAILED
            }
        }
        val serverId = result.optString("id").toLongOrNull()
        if (serverId == null || serverId <= 0L) {
            // Unexpected response; park as PENDING so a deduped resend can
            // recover (clientSessionId makes the retry safe).
            dao.update(cur.copy(state = PendingState.PENDING.name, error = "Server returned no transaction id"))
            return Outcome.STOP
        }
        // Remap temp -> server row (rich fetch, same as putServerTx's).
        // The create already landed (deduped by clientSessionId), so a
        // reconciliation failure must NOT strand the op in PUSHING or
        // discard the temp row: park PENDING and retry — the next push
        // resends the same clientSessionId and gets the same id back.
        try {
            val rich = repo.parseTx(repo.api.transactionGet(serverId), repo.store.token)
            if (rich.id == serverId) {
                val tempYm = repo.mirror.txMonth(scopeKey, cur.txId) ?: repo.monthKeyOf(rich)
                AmountMotion.expectChange()
                // Insert real row before removing the temp row so a mid-swap
                // failure never leaves the user with neither row visible.
                repo.mirror.putTx(scopeKey, repo.monthKeyOf(rich), rich)
                if (cur.txId != rich.id) repo.mirror.removeTx(scopeKey, cur.txId)
                repo.dropMonthCache(tempYm)
                repo.dropMonthCache(repo.monthKeyOf(rich))
            }
            deletePhotoFiles(photos, keep = emptySet())
            dao.delete(scopeKey, cur.opId)
            return Outcome.DONE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (isRetryableServerFailure(e)) parkUnreachable(cur)
            else dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
            return Outcome.STOP
        }
    }

    private suspend fun pushUpdate(op: PendingOpEntity): Outcome {
        var cur = op.copy(state = PendingState.PUSHING.name, error = null)
        dao.update(cur)
        if (cur.force == 0) {
            when (val fetched = fetchServerTxResult(cur.txId)) {
                is ServerTxFetch.Gone -> {
                    dao.update(cur.copy(state = PendingState.CONFLICT.name, error = "Server copy is gone"))
                    return Outcome.CONFLICT
                }
                is ServerTxFetch.Failed -> {
                    // Transient fetch failure is not a conflict: park PENDING
                    // and stop this run; a server-down/gateway error also arms
                    // the retry loop so the queue does not stall on reconnect.
                    if (isRetryableServerFailure(fetched.error)) parkUnreachable(cur)
                    else dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
                    return Outcome.STOP
                }
                is ServerTxFetch.Found -> {
                    val base = txFromQueueJson(cur.baseJson)
                    if (base != null && repo.comparableOne(fetched.tx) != repo.comparableOne(base)) {
                        dao.update(cur.copy(state = PendingState.CONFLICT.name, error = "Changed on the server"))
                        return Outcome.CONFLICT
                    }
                }
            }
        }
        val photos = photosFromJson(cur.photosJson).toMutableList()
        val uploaded = uploadPhotos(cur, photos)
        if (uploaded == null) {
            // uploadPhotos already persisted the right state (PENDING or FAILED).
            return if (dao.forTx(scopeKey, cur.txId)?.state == PendingState.FAILED.name) Outcome.FAILED else Outcome.STOP
        }
        cur = uploaded
        photos.clear(); photos.addAll(photosFromJson(cur.photosJson))
        val body = JSONObject(cur.payloadJson)
        body.put("pictureIds", JSONArray().apply {
            resolvePictureIds(payloadPictureIds(body), photos.mapNotNull { p -> p.uploadedId?.let { p.tempId to it } }.toMap())
                .forEach { put(it.toString()) }
        })
        body.put("id", cur.txId.toString())
        val result = try {
            repo.api.modifyTransaction(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OfflineException) {
            throw e
        } catch (e: Throwable) {
            if (e is java.io.IOException) {
                // Unknown outcome: fingerprint first (modify is a full
                // replace, so a resend is idempotent when it didn't land).
                val server = (fetchServerTxResult(cur.txId) as? ServerTxFetch.Found)?.tx
                val intended = repo.mirror.readTx(scopeKey, cur.txId)
                if (server != null && intended != null && repo.comparableOne(server) == repo.comparableOne(intended)) {
                    deletePhotoFiles(photos, keep = emptySet())
                    dao.delete(scopeKey, cur.opId)
                    return Outcome.DONE
                }
                try {
                    repo.api.modifyTransaction(body)
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: OfflineException) {
                    throw e2
                } catch (e2: Throwable) {
                    if (isRetryableServerFailure(e2)) {
                        parkUnreachable(cur)
                        return Outcome.STOP
                    }
                    markFailed(cur, e2)
                    return Outcome.FAILED
                }
            } else if (isRetryableServerFailure(e)) {
                parkUnreachable(cur)
                return Outcome.STOP
            } else {
                markFailed(cur, e)
                return Outcome.FAILED
            }
        }
        repo.putServerTx(result)
        deletePhotoFiles(photos, keep = emptySet())
        dao.delete(scopeKey, cur.opId)
        return Outcome.DONE
    }

    private suspend fun pushDelete(op: PendingOpEntity): Outcome {
        var cur = op.copy(state = PendingState.PUSHING.name, error = null)
        dao.update(cur)
        if (cur.force == 0) {
            when (val fetched = fetchServerTxResult(cur.txId)) {
                // Already gone server-side is the desired end state.
                is ServerTxFetch.Gone -> {
                    dao.delete(scopeKey, cur.opId)
                    return Outcome.DONE
                }
                is ServerTxFetch.Failed -> {
                    if (isRetryableServerFailure(fetched.error)) parkUnreachable(cur)
                    else dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
                    return Outcome.STOP
                }
                is ServerTxFetch.Found -> {
                    val base = txFromQueueJson(cur.baseJson)
                    if (base != null && repo.comparableOne(fetched.tx) != repo.comparableOne(base)) {
                        dao.update(cur.copy(state = PendingState.CONFLICT.name, error = "Changed on the server"))
                        return Outcome.CONFLICT
                    }
                }
            }
        }
        return try {
            repo.api.deleteTransaction(cur.txId)
            dao.delete(scopeKey, cur.opId)
            Outcome.DONE
        } catch (e: CancellationException) {
            throw e
        } catch (e: OfflineException) {
            dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
            Outcome.STOP
        } catch (e: Throwable) {
            if (isRetryableServerFailure(e)) {
                parkUnreachable(cur)
                return Outcome.STOP
            }
            when (val fetched = fetchServerTxResult(cur.txId)) {
                // The delete errored but the row is verifiably gone: landed.
                is ServerTxFetch.Gone -> {
                    dao.delete(scopeKey, cur.opId)
                    Outcome.DONE
                }
                is ServerTxFetch.Found -> {
                    markFailed(cur, e)
                    Outcome.FAILED
                }
                // Unknown whether it landed: park PENDING, never drop blind.
                is ServerTxFetch.Failed -> {
                    if (isRetryableServerFailure(fetched.error)) {
                        parkUnreachable(cur)
                    } else {
                        dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
                    }
                    Outcome.STOP
                }
            }
        }
    }

    /**
     * Uploads each not-yet-uploaded local photo, persisting its server id
     * after every upload. Returns the updated op, or null to stop the run
     * (offline / IO failure — op stays PENDING for the next trigger).
     */
    private suspend fun uploadPhotos(op: PendingOpEntity, photos: MutableList<PendingPhoto>): PendingOpEntity? {
        var cur = op
        for (i in photos.indices) {
            val photo = photos[i]
            if (photo.uploadedId != null) continue
            val bytes = try {
                File(photo.file).readBytes()
            } catch (e: Throwable) {
                dao.update(cur.copy(state = PendingState.FAILED.name, error = "Photo file missing"))
                return null
            }
            val result = try {
                withContext(Dispatchers.IO) { repo.api.uploadTransactionPicture(bytes, photo.session) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // OfflineException and IO both mean "try again next trigger";
                // a plain refusal also parks as PENDING (retry is cheap and
                // the file/session are stable) — FAILED is reserved above.
                if (isRetryableServerFailure(e)) parkUnreachable(cur)
                else dao.update(cur.copy(state = PendingState.PENDING.name, error = null))
                return null
            }
            val uploadedId = result.optString("pictureId").toLongOrNull()
            if (uploadedId == null) {
                dao.update(cur.copy(state = PendingState.FAILED.name, error = "Photo upload returned no id"))
                return null
            }
            photos[i] = photo.copy(uploadedId = uploadedId)
            cur = cur.copy(photosJson = photosToJson(photos))
            dao.update(cur)
        }
        return cur
    }

    private suspend fun parkUnreachable(op: PendingOpEntity) {
        serverDown = true
        dao.update(op.copy(state = PendingState.PENDING.name, error = null))
        scheduleRetry()
    }

    private fun markFailed(op: PendingOpEntity, e: Throwable) {
        dao.update(op.copy(state = PendingState.FAILED.name, error = FriendlyError.of(e)))
    }

    private suspend fun dropCreate(tempId: Long) {
        val op = dao.forTx(scopeKey, tempId) ?: run {
            AmountMotion.expectChange()
            repo.mirror.removeTx(scopeKey, tempId)
            return
        }
        deletePhotoFiles(photosFromJson(op.photosJson), keep = emptySet())
        dao.delete(scopeKey, op.opId)
        // Already-uploaded pictures of a folded create are orphaned server-side;
        // forget their cached bytes like a normal delete does.
        repo.mirror.readTx(scopeKey, tempId)?.pictures?.forEach { pic ->
            if (pic.id > 0) runCatching {
                io.github.osamaxz0.ezbooknative.core.PictureStore.forget(repo.ctx, scopeKey, pic.id)
            }
        }
        AmountMotion.expectChange()
        repo.mirror.removeTx(scopeKey, tempId)
    }

    private fun deletePhotoFiles(photos: List<PendingPhoto>, keep: Set<String>) {
        photos.forEach { p -> if (p.file !in keep) runCatching { File(p.file).delete() } }
    }

    private fun payloadPictureIds(body: JSONObject): List<Long> {
        val arr = body.optJSONArray("pictureIds") ?: return emptyList()
        return List(arr.length()) { i -> arr.optString(i).toLongOrNull() ?: 0L }
    }

    private fun photosToJson(photos: List<PendingPhoto>): String {
        val arr = JSONArray()
        photos.forEach { p ->
            arr.put(
                JSONObject()
                    .put("tempId", p.tempId)
                    .put("file", p.file)
                    .put("session", p.session)
                    .put("uploadedId", p.uploadedId ?: JSONObject.NULL),
            )
        }
        return arr.toString()
    }

    private fun photosFromJson(s: String): List<PendingPhoto> = runCatching {
        val arr = JSONArray(s)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PendingPhoto(
                tempId = o.optLong("tempId"),
                file = o.optString("file"),
                session = o.optString("session"),
                uploadedId = if (o.isNull("uploadedId")) null else o.optLong("uploadedId").takeIf { it > 0 },
            )
        }
    }.getOrDefault(emptyList())

    /** Full-row snapshot for conflict compares. Pictures keep id + originalUrl only. */
    private fun Tx.toQueueJson(): String {
        val o = JSONObject()
            .put("id", id).put("type", type).put("time", time)
            .put("timeSequenceId", timeSequenceId).put("utcOffset", utcOffset)
            .put("sourceAmount", sourceAmount)
            .put("destinationAmount", destinationAmount ?: JSONObject.NULL)
            .put("categoryId", categoryId ?: JSONObject.NULL)
            .put("categoryName", categoryName ?: JSONObject.NULL)
            .put("comment", comment).put("editable", editable)
            .put("accountName", accountName ?: JSONObject.NULL)
            .put("destinationAccountName", destinationAccountName ?: JSONObject.NULL)
            .put("sourceAccountId", sourceAccountId ?: JSONObject.NULL)
            .put("destinationAccountId", destinationAccountId ?: JSONObject.NULL)
            // Per-side currencies ride the snapshot too: comparableOne
            // keeps them (they change what an amount means), so a base
            // rebuilt without them would false-conflict against every
            // server row. Old snapshots lack the keys → null, as before.
            .put("sourceCurrency", sourceCurrency ?: JSONObject.NULL)
            .put("destinationCurrency", destinationCurrency ?: JSONObject.NULL)
            .put("latitude", latitude ?: JSONObject.NULL)
            .put("longitude", longitude ?: JSONObject.NULL)
            .put("tags", JSONArray().apply { tags.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("hidden", it.hidden)) } })
            .put("pictures", JSONArray().apply { pictures.forEach { put(JSONObject().put("id", it.id).put("originalUrl", it.originalUrl)) } })
        return o.toString()
    }

    private fun txFromQueueJson(s: String): Tx? = runCatching {
        if (s.isBlank()) return null
        val o = JSONObject(s)
        fun longOrNull(k: String): Long? = if (o.isNull(k)) null else o.optLong(k)
        fun strOrNull(k: String): String? = if (o.isNull(k)) null else o.optString(k).ifBlank { null }
        val tags = o.optJSONArray("tags")?.let { arr ->
            List(arr.length()) { i ->
                val t = arr.getJSONObject(i)
                TxTag(t.optLong("id"), t.optString("name"), t.optBoolean("hidden", false))
            }
        }.orEmpty()
        val pictures = o.optJSONArray("pictures")?.let { arr ->
            List(arr.length()) { i ->
                val p = arr.getJSONObject(i)
                val originalUrl = p.optString("originalUrl")
                val url = when {
                    originalUrl.startsWith("/") -> "file://$originalUrl"
                    else -> repo.api.pictureUrl(originalUrl, repo.store.token)
                }
                TxPicture(p.optLong("id"), originalUrl, url ?: originalUrl)
            }
        }.orEmpty()
        Tx(
            id = o.optLong("id"), type = o.optInt("type"), time = o.optLong("time"),
            timeSequenceId = o.optLong("timeSequenceId"), utcOffset = o.optInt("utcOffset"),
            sourceAmount = o.optLong("sourceAmount"), destinationAmount = longOrNull("destinationAmount"),
            categoryId = longOrNull("categoryId"), categoryName = strOrNull("categoryName"), categoryColor = null,
            accountName = strOrNull("accountName"), destinationAccountName = strOrNull("destinationAccountName"),
            sourceAccountId = longOrNull("sourceAccountId"), destinationAccountId = longOrNull("destinationAccountId"),
            sourceCurrency = strOrNull("sourceCurrency"), destinationCurrency = strOrNull("destinationCurrency"),
            comment = o.optString("comment"), editable = o.optBoolean("editable", true),
            latitude = if (o.isNull("latitude")) null else o.optDouble("latitude"),
            longitude = if (o.isNull("longitude")) null else o.optDouble("longitude"),
            tags = tags, pictures = pictures,
        )
    }.getOrNull()
}
