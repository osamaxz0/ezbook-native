package io.github.osamaxz0.ezbooknative.data

import io.github.osamaxz0.ezbooknative.core.AmountMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.ICON_TYPE_USER_CUSTOM
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.OfflineException
import io.github.osamaxz0.ezbooknative.core.idLong
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb
import io.github.osamaxz0.ezbooknative.data.db.RangeAccountRow
import io.github.osamaxz0.ezbooknative.data.db.RangeCategoryRow
import io.github.osamaxz0.ezbooknative.data.db.RangeTotalsRow
import io.github.osamaxz0.ezbooknative.data.db.RangeTransferRow
import io.github.osamaxz0.ezbooknative.ui.quickadd.CatItem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap

data class Account(
    val id: Long,
    val name: String,
    val currency: String,
    val balanceMinor: Long,
    val isAsset: Boolean,
    val isLiability: Boolean,
    val hidden: Boolean,
    val parentName: String?,
    /** Id of the parent account when this row is a sub-account, else null. */
    val parentId: Long? = null,
    /** Optional category number (1..9) — what the modify call must echo. */
    val category: Int = 0,
    /** Optional note. Modify **wipes** it when the field is omitted, so edits always re-echo. */
    val comment: String? = null,
    val type: Int,
    val color: String? = null,
    val iconId: String? = null,
    val iconType: Int = 0,
    val iconUrl: String? = null,
    /**
     * Opening balance in minor units — **serverless only**. Server rows
     * always carry 0 here and it is never read in server mode (balances
     * are the server's); a local ledger starts here and every local
     * transaction moves it (see `recomputeBalancesPure`).
     */
    val initialBalanceMinor: Long = 0L,
) {
    val decimalPlace: Int get() = Money.decimalPlaceFor(currency)
    val balance: Money get() = Money(balanceMinor, decimalPlace)
}

/**
 * Assets/liabilities/net for ONE currency (multi-currency partial win):
 * accounts are only ever summed within their own currency — unlike minor
 * units of different currencies must never add up as if identical.
 * [liabilitiesMinor] is the positive display figure (`-sum(liability
 * balances)`, liability balances being negative), [netMinor] its
 * difference from assets. [decimalPlace] is this currency's own scale
 * ("" — blank/unknown codes — falls back to 2, exactly as
 * [Account.decimalPlace] always did).
 */
data class CurrencyTotals(
    val currency: String,
    val assetsMinor: Long,
    val liabilitiesMinor: Long,
) {
    val netMinor: Long get() = assetsMinor - liabilitiesMinor
    val decimalPlace: Int get() = Money.decimalPlaceFor(currency)
}

/**
 * Income/expense sums for ONE currency over a set of transactions (full
 * multi-currency pass). [currency] is the normalised grouping key (""
 * when nothing in the resolution chain knew one — sorts last, scale
 * falls back to 2 exactly as [CurrencyTotals] does). Transfers and
 * balance adjustments contribute to neither side, matching the old
 * gross `incomeTotal()`/`expenseTotal()` convention.
 */
data class TxCurrencyTotals(
    val currency: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
) {
    val netMinor: Long get() = incomeMinor - expenseMinor
    val decimalPlace: Int get() = Money.decimalPlaceFor(currency)
}

/**
 * A transaction tag as the server reports it on a transaction. The name is the
 * only part the row needs; the id is what modify.json sends back.
 */
data class TxTag(val id: Long, val name: String, val hidden: Boolean = false)

/**
 * A tag as the tag *list* reports it (picker + Manage reuse it, deadline
 * batch). Moved here from QuickAddScreen when tags gained the categories'
 * disk cache: the picker must seed offline, and a UI-private type can't
 * be persisted by the repo.
 */
data class TagItem(val id: Long, val name: String, val hidden: Boolean = false)

data class TxPicture(val id: Long, val originalUrl: String, val url: String)

data class Tx(
    val id: Long,
    val type: Int,
    val time: Long,
    /**
     * The server's ordering key (0.90.22): transaction time in milliseconds
     * plus a sub-second sequence counter, sent as a string-encoded int64.
     * Verified on the demo account — a backdated entry gets a low seq from
     * its own time and sorts last, exactly where `by_month` puts it. 0 when a
     * response shape omits it (flat save responses before enrichment).
     */
    val timeSequenceId: Long = 0,
    val utcOffset: Int,
    val sourceAmount: Long,
    val destinationAmount: Long?,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColor: String?,
    val categoryIconId: String? = null,
    val categoryIconType: Int = 0,
    val categoryIconUrl: String? = null,
    val accountName: String?,
    val accountColor: String? = null,
    val accountIconId: String? = null,
    val accountIconType: Int = 0,
    val accountIconUrl: String? = null,
    val destinationAccountName: String?,
    val destinationAccountColor: String? = null,
    val destinationAccountIconId: String? = null,
    val destinationAccountIconType: Int = 0,
    val destinationAccountIconUrl: String? = null,
    val comment: String,
    val editable: Boolean,
    /** Opt-in GPS fix stored with the transaction, or null when it has none. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    val tags: List<TxTag> = emptyList(),
    val pictures: List<TxPicture> = emptyList(),
    /**
     * Server account ids (0.92.21, offline write queue prerequisite — parked
     * Dec 9): names alone cannot re-identify the account after a rename or
     * with duplicate names, and an offline edit must prefill by id. Null on
     * rows parsed before ids were kept (mirror DB v3 stores them now).
     */
    val sourceAccountId: Long? = null,
    val destinationAccountId: Long? = null,
    /**
     * Per-side currency codes (full multi-currency pass): the amounts above
     * are minor units *of these currencies* — sourceAmount is in the source
     * account's currency, destinationAmount in the destination account's.
     * Upstream `TransactionInfoResponse` carries no top-level currency
     * fields (verified against v2.2.0 `pkg/models/transaction.go`); the codes
     * are parsed from the nested `sourceAccount.currency` /
     * `destinationAccount.currency` objects (present because every fetch is
     * untrimmed), with defensive top-level `sourceCurrencyCode` /
     * `sourceCurrency` spellings read first if a future server adds them.
     * Null when unknown (flat responses before enrichment, rows stored
     * before mirror DB v4) — callers then join by account id or fall back
     * to the ledger currency, never invent one. Never converted: grouping
     * by currency is the only arithmetic allowed across currencies.
     */
    val sourceCurrency: String? = null,
    val destinationCurrency: String? = null,
) {
    /** Normalised own source currency ("" = unknown) — see [LedgerRepo.currencyKey]. */
    val sourceCurrencyCode: String get() = LedgerRepo.currencyKey(sourceCurrency ?: "")

    /** Normalised own destination currency ("" = unknown). */
    val destinationCurrencyCode: String get() = LedgerRepo.currencyKey(destinationCurrency ?: "")

    /**
     * The currency [sourceAmount] is in, resolved own → account-join →
     * [fallback] (the ledger currency). Always normalised; "" only when
     * nothing in the chain knows one.
     */
    fun effectiveSourceCurrency(
        accountsById: Map<Long, String> = emptyMap(),
        fallback: String? = null,
    ): String =
        sourceCurrencyCode.ifBlank {
            LedgerRepo.currencyKey(sourceAccountId?.let { accountsById[it] } ?: "")
        }.ifBlank { LedgerRepo.currencyKey(fallback ?: "") }

    /** [effectiveSourceCurrency] for the destination side. */
    fun effectiveDestinationCurrency(
        accountsById: Map<Long, String> = emptyMap(),
        fallback: String? = null,
    ): String =
        destinationCurrencyCode.ifBlank {
            LedgerRepo.currencyKey(destinationAccountId?.let { accountsById[it] } ?: "")
        }.ifBlank { LedgerRepo.currencyKey(fallback ?: "") }

    /** This row with blank currency codes filled from [accountsById] (id → code). */
    fun withCurrenciesFrom(accountsById: Map<Long, String>): Tx {
        val src = sourceCurrencyCode.ifBlank {
            LedgerRepo.currencyKey(sourceAccountId?.let { accountsById[it] } ?: "")
        }
        val dst = destinationCurrencyCode.ifBlank {
            LedgerRepo.currencyKey(destinationAccountId?.let { accountsById[it] } ?: "")
        }
        return if (src == sourceCurrencyCode && dst == destinationCurrencyCode) this
        else copy(
            sourceCurrency = src.ifBlank { sourceCurrency },
            destinationCurrency = dst.ifBlank { destinationCurrency },
        )
    }

    val local: LocalDateTime
        get() = Instant.ofEpochSecond(time).atOffset(ZoneOffset.ofTotalSeconds(utcOffset * 60)).toLocalDateTime()

    val isIncome: Boolean get() = type == TYPE_INCOME
    val isExpense: Boolean get() = type == TYPE_EXPENSE
    val isTransfer: Boolean get() = type == TYPE_TRANSFER

    companion object {
        const val TYPE_ADJUST = 1
        const val TYPE_INCOME = 2
        const val TYPE_EXPENSE = 3
        const val TYPE_TRANSFER = 4

    }
}

/** Background-sync notice (0.94.6): title + body like the pull-to-refresh
 *  toast (RefreshBox), instead of one mashed title line that ellipsised. */
data class SyncNotice(val title: String, val detail: String = "")

/**
 * One cache for the whole app. Overview, Details, Statistics and Accounts all
 * read the same month/account snapshot so switching tabs does not re-fetch.
 */
/** Undo window for a deleted transaction (0.106.0): mirrors the banner's life. */
const val DELETE_UNDO_WINDOW_MS = 6_000L

/** A deferred delete the server refused after the undo window closed. */
data class TxDeleteFailure(val tx: Tx, val message: String)

private data class PendingDelete(
    val tx: Tx,
    val ym: String,
    val backup: Tx,
    var job: kotlinx.coroutines.Job? = null,
)

/**
 * Reorders each sibling level of a local category tree by `displayOrder`
 * (the JSON array is what Manage and the pickers read). Local display-order
 * saves update the field, so the array must follow or the saved order snaps
 * back on reload.
 */
internal fun reorderLocalCategoryTree(root: JSONObject, serverType: Int): JSONObject {
    fun resort(a: JSONArray): JSONArray {
        val indexed = (0 until a.length()).mapNotNull { idx ->
            a.optJSONObject(idx)?.let { node ->
                node.optJSONArray("subCategories")?.let { subs ->
                    node.put("subCategories", resort(subs))
                }
                node to idx
            }
        }
        val sorted = indexed.sortedWith(
            compareBy<Pair<JSONObject, Int>> { it.first.optInt("displayOrder", 0) }
                .thenBy { it.second },
        )
        return JSONArray().also { out -> sorted.forEach { out.put(it.first) } }
    }
    val arr = root.optJSONArray(serverType.toString()) ?: return root
    root.put(serverType.toString(), resort(arr))
    return root
}

class LedgerRepo(internal val ctx: android.content.Context, internal val store: TokenStore) {
    val api get() = Api(store)

    /**
     * Ledger data on disk. Months and accounts used to be JSON blobs inside
     * `ebk_cache`; a cold entry parsed a whole month on the main thread (up to
     * ~1 s, logged as `repo.monthOrDisk disk parse`). They now live in a SQLite
     * mirror and the prefs file keeps only the currency code and any blobs from
     * before the swap (imported lazily, see [importLegacyMonth]).
     */
    internal val mirror = LedgerMirror(
        ctx,
        iconUrl = { api.iconUrl(it) },
        pictureUrl = { api.pictureUrl(it, store.token) },
    )

    private val prefs = ctx.getSharedPreferences("ebk_cache", android.content.Context.MODE_PRIVATE)

    /**
     * Cache keys are scoped to the active profile + account. Without this a
     * month fetched from one server (or one user on a server) would be served
     * to the next after switching in Settings.
     */
    internal val scopeKey: String = run {
        val profile = store.activeProfileId
        val account = store.activeAccountId
        if (profile != null && account != null) "$profile:$account"
        else "${store.baseUrl}|${store.token?.hashCode() ?: 0}"
    }

    private fun scoped(key: String) = "$scopeKey|$key"

    /** Prefix for [AmountMotion] keys, so accounts never share a remembered figure. */
    val motionScope: String get() = scopeKey

    @Volatile
    private var accountsCache: List<Account>? = null

    private val monthCache = ConcurrentHashMap<String, List<Tx>>()
    /** In-flight month fetches, so concurrent callers share one request. */
    private val monthInFlight = ConcurrentHashMap<String, Deferred<MonthResult>>()

    /**
     * Categories per upstream type (1 income, 2 expense, 3 transfer), parsed
     * once and kept for the session. Quick-add used to re-fetch this every time
     * the sheet opened, which is why the picker sat empty for a round trip.
     */
    private val categoryCache = ConcurrentHashMap<Int, List<CatItem>>()
    /** Tags, memory layer over mirror meta "tags" (deadline batch, cats_ pattern). */
    @Volatile
    private var tagsCache: List<TagItem>? = null
    /** LedgerBus revisions this instance's caches were built from (0.109.2). */
    private var configSeenRevision = io.github.osamaxz0.ezbooknative.core.LedgerBus.configRevision
    private var accountsSeenRevision = io.github.osamaxz0.ezbooknative.core.LedgerBus.accountsRevision
    /** A month is considered fresh for this long before a silent re-fetch. */
    private val staleAfterMs = 60_000L

    // ── Offline write queue (0.92.21) ────────────────────────────────────
    // Queued writes live in their own DB (QueueDb) — user data, never cache.
    // The engine is the only writer of pending_op rows; this repo exposes
    // thin delegations so screens never learn the queue's shapes.

    internal val queueEngine: WriteQueueEngine by lazy { WriteQueueEngine(this) }

    // ── Deferred delete / undo (0.106.0) ────────────────────────────────
    // A delete removes the row from the mirror immediately and schedules the
    // real commit after DELETE_UNDO_WINDOW_MS. Undo restores the snapshot and
    // cancels the commit before anything leaves the device.
    private val deleteBg = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingDeletes = ConcurrentHashMap<Long, PendingDelete>()
    private val _deleteFailures = MutableSharedFlow<TxDeleteFailure>(extraBufferCapacity = 8)
    val deleteFailures: SharedFlow<TxDeleteFailure> = _deleteFailures

    /** Set by AppRoot: structured notice after a background sync run pushes. */
    @Volatile
    var syncNotice: ((SyncNotice) -> Unit)? = null

    internal fun dropMonthCache(ym: String) {
        monthCache.remove(ym)
    }

    internal fun staleAccounts() {
        accountsCache = null
    }

    companion object {
        // ── Serverless (local-only) identity ───────────────────────────────
        //
        // A local ledger's scope is "local:<ledgerId>" (profileId "local",
        // accountId = ledgerId — see Profiles.kt `installLocalProfile`), so
        // it flows through every scoped read exactly like a server scope.
        // The `local:` prefix is also the protection boundary: cache
        // clearing and scope pruning must never delete these scopes.

        /** True when [scope] belongs to a serverless local ledger. */
        /**
         * Pure reorder: the top-level accounts named in [orderedIds] take the
         * slots those accounts held, in the wanted order (other top-level
         * accounts keep their slots); sub-accounts stay right after their
         * parent. Unknown ids are ignored.
         */
        fun reorderedAccounts(list: List<Account>, orderedIds: List<Long>): List<Account> {
            val top = list.filter { it.parentId == null }
            val byId = top.associateBy { it.id }
            val wanted = orderedIds.filter { it in byId }.distinct()
            if (wanted.size < 2) return list
            val slots = top.indices.filter { top[it].id in wanted }
            val newTop = top.toMutableList()
            slots.forEachIndexed { n, slot -> newTop[slot] = byId.getValue(wanted[n]) }
            val children = list.filter { it.parentId != null }.groupBy { it.parentId }
            val placed = HashSet<Long>()
            val out = ArrayList<Account>(list.size)
            for (a in newTop) {
                out.add(a)
                children[a.id]?.forEach { out.add(it); placed.add(it.id) }
            }
            list.filter { it.parentId != null && it.id !in placed }.forEach { out.add(it) }
            return out
        }

        fun isLocalScopeKey(scope: String): Boolean = scope.startsWith("local:")

        /** The mirror scope for one local ledger id. */
        fun localScopeKey(ledgerId: String): String = "local:${ledgerId.trim()}"

        /**
         * Writes a new local ledger's identity meta (`currency` — fixed at
         * creation, single-currency by design — and `local_name`) and
         * returns its scope. Call before `installLocalProfile`, on IO.
         * Amounts are minor units of this one currency throughout; there
         * is no conversion in a local ledger.
         */
        fun initLocalLedger(
            ctx: android.content.Context,
            ledgerId: String,
            name: String,
            currency: String,
        ): String {
            val scope = localScopeKey(ledgerId)
            val mirror = LedgerMirror(ctx.applicationContext)
            mirror.putMeta(scope, "currency", currency.trim().uppercase(java.util.Locale.US))
            mirror.putMeta(scope, "local_name", name.trim())
            return scope
        }

        /** The `local_name` meta for any scope, or null (wizard ledger lists). */
        fun localLedgerNameFor(ctx: android.content.Context, scope: String): String? =
            runCatching { LedgerMirror(ctx.applicationContext).getMeta(scope, "local_name") }
                .getOrNull()?.takeIf { it.isNotBlank() }

        /**
         * A fresh synthetic id for a local account/transaction/category/tag
         * (the app invents ids freely in serverless mode — there is no
         * server to mint them). Based on wall-clock millis ×1000 plus a
         * nano-time slice, bumped past every id in [existing]; the result
         * stays far below 2^53 so the numeric JSON caches that read ids
         * with `optLong` (the flattened `cats_*`/`tags` meta) can never
         * round two distinct local ids onto one another.
         */
        internal fun freshLocalId(
            existing: Set<Long>,
            base: Long = System.currentTimeMillis() * 1000L + (System.nanoTime() and 0x3FFL),
        ): Long {
            var id = base
            if (id <= 0L) id = 1L
            while (id in existing) id++
            return id
        }

        /**
         * Local balances from scratch: each account's [Account.initialBalanceMinor]
         * plus every transaction's movement. **Serverless only** — in
         * server mode this is never called, because balances there are
         * server arithmetic (conversion, hidden amounts, adjust rows) and
         * must not be guessed locally. A local ledger is single-currency
         * with no conversion, so plain minor-unit addition is exact.
         *
         * Movement per type (`sourceAmount` is signed for adjusts):
         * income +source to source; expense −source; transfer (4, and a
         * stray raw 5) −source / +(destinationAmount ?: sourceAmount);
         * adjust (1) +sourceAmount (the signed delta) to source.
         *
         * Account matching is **by id when the row carries one**: a rename
         * must not move history (rows keep the old name). Name matching is
         * only the fallback for rows with no id. An id that no longer
         * resolves (deleted account) matches nothing — the money stays
         * attributed to the gone account's history, never silently
         * re-attributed to a new account that reused the name.
         */
        /**
         * Per-account balance movement of ONE transaction, by account id
         * (same rules as [recomputeBalancesPure]). Used to project the net
         * assets after the offline write queue syncs (0.95.5); rows without
         * an account id contribute nothing — queued rows always carry ids.
         */
        internal fun txBalanceMovements(tx: Tx): Map<Long, Long> {
            val out = HashMap<Long, Long>()
            fun add(id: Long?, d: Long) { if (id != null) out[id] = (out[id] ?: 0L) + d }
            when (tx.type) {
                Tx.TYPE_INCOME -> add(tx.sourceAccountId, tx.sourceAmount)
                Tx.TYPE_EXPENSE -> add(tx.sourceAccountId, -tx.sourceAmount)
                Tx.TYPE_TRANSFER, 5 -> {
                    add(tx.sourceAccountId, -tx.sourceAmount)
                    add(tx.destinationAccountId, tx.destinationAmount ?: tx.sourceAmount)
                }
                Tx.TYPE_ADJUST -> add(tx.sourceAccountId, tx.sourceAmount)
                else -> Unit
            }
            return out
        }

        fun recomputeBalancesPure(accounts: List<Account>, txs: List<Tx>): List<Account> {
            val balances = accounts.map { it.id to it.initialBalanceMinor }.toMap().toMutableMap()
            fun resolve(id: Long?, name: String?): Long? = when {
                id != null -> id.takeIf { it in balances }
                !name.isNullOrBlank() -> accounts.firstOrNull { it.name == name }?.id
                else -> null
            }
            fun add(accountId: Long?, delta: Long) {
                if (accountId != null) balances[accountId] = (balances[accountId] ?: 0L) + delta
            }
            for (tx in txs) {
                val src = resolve(tx.sourceAccountId, tx.accountName)
                val dst = resolve(tx.destinationAccountId, tx.destinationAccountName)
                when (tx.type) {
                    Tx.TYPE_INCOME -> add(src, tx.sourceAmount)
                    Tx.TYPE_EXPENSE -> add(src, -tx.sourceAmount)
                    Tx.TYPE_TRANSFER, 5 -> {
                        add(src, -tx.sourceAmount)
                        add(dst, tx.destinationAmount ?: tx.sourceAmount)
                    }
                    Tx.TYPE_ADJUST -> add(src, tx.sourceAmount)
                    else -> Unit
                }
            }
            return accounts.map { it.copy(balanceMinor = balances[it.id] ?: it.initialBalanceMinor) }
        }

        /**
         * Server category type (1 income / 2 expense / 3 transfer — the
         * `cats_manage_<type>` meta key and Manage's `CAT_TYPE_*`) for a
         * transaction type (2/3/4), and back. The local category APIs take
         * the **server** type, like Manage does; [categories] takes the
         * transaction type, like it always has.
         */
        internal fun serverCatTypeForTxType(txType: Int): Int = when (txType) {
            Tx.TYPE_INCOME -> 1
            Tx.TYPE_TRANSFER -> 3
            else -> 2
        }

        internal fun txTypeForServerCatType(serverType: Int): Int = when (serverType) {
            1 -> Tx.TYPE_INCOME
            3 -> Tx.TYPE_TRANSFER
            else -> Tx.TYPE_EXPENSE
        }

        /**
         * Normalised grouping key for an account's currency: known codes
         * upper-cased; blank, the server's `"---"` sentinel and unknown codes
         * all collapse to "" (no fabricated label, scale falls back to 2 —
         * the same fallback [Account.decimalPlace] has always applied).
         */
        internal fun currencyKey(code: String): String {
            val c = code.trim().uppercase(java.util.Locale.US)
            return if (Money.isKnown(c)) c else ""
        }

        /**
         * A currency code worth storing, or null: blank, the server's
         * `"---"` sentinel and unknown codes all become null (never a
         * fabricated label — the same rule [currencyKey] applies, with
         * null instead of "" so a stored row can tell "unknown" apart).
         */
        internal fun normalisedCode(code: String?): String? =
            code?.trim()?.uppercase(java.util.Locale.US)?.takeIf { Money.isKnown(it) }

        /**
         * [list]'s income/expense sums grouped by each transaction's own
         * currency — the resolution chain of [Tx.effectiveSourceCurrency]
         * ([accountsById] joins a tx whose payload carried no nested
         * account, [fallbackCurrency] is the ledger code). Minor units of
         * different currencies are never summed together; there is no
         * conversion anywhere in this app by design. Single-currency
         * input yields exactly one group whose sums equal the old gross
         * `incomeTotal()`/`expenseTotal()`. Sorted by code, "" last.
         */
        fun txTotalsByCurrency(
            list: List<Tx>,
            accountsById: Map<Long, String> = emptyMap(),
            fallbackCurrency: String? = null,
        ): List<TxCurrencyTotals> {
            val byKey = LinkedHashMap<String, TxCurrencyTotals>()
            for (tx in list) {
                if (tx.type != Tx.TYPE_INCOME && tx.type != Tx.TYPE_EXPENSE) continue
                val key = tx.effectiveSourceCurrency(accountsById, fallbackCurrency)
                val prev = byKey[key] ?: TxCurrencyTotals(key, 0L, 0L)
                byKey[key] = prev.copy(
                    incomeMinor = prev.incomeMinor + if (tx.isIncome) tx.sourceAmount else 0L,
                    expenseMinor = prev.expenseMinor + if (tx.isExpense) tx.sourceAmount else 0L,
                )
            }
            return byKey.values.sortedWith(
                compareBy<TxCurrencyTotals> { it.currency.isEmpty() }.thenBy { it.currency },
            )
        }

        /**
         * Visible accounts grouped by currency (multi-currency partial win,
         * correctness only — no conversion anywhere). Hidden accounts are
         * out, as they always were from every total; an account that is
         * neither asset nor liability contributes to no group. Sorted by
         * currency code, the "" bucket last, so the order is deterministic
         * regardless of server list order.
         */
        fun totalsByCurrency(list: List<Account>): List<CurrencyTotals> {
            val byKey = LinkedHashMap<String, CurrencyTotals>()
            for (a in list) {
                if (a.hidden || (!a.isAsset && !a.isLiability)) continue
                val key = currencyKey(a.currency)
                val prev = byKey[key] ?: CurrencyTotals(key, 0L, 0L)
                byKey[key] = prev.copy(
                    assetsMinor = prev.assetsMinor + if (a.isAsset) a.balanceMinor else 0L,
                    liabilitiesMinor = prev.liabilitiesMinor + if (a.isLiability) -a.balanceMinor else 0L,
                )
            }
            return byKey.values.sortedWith(
                compareBy<CurrencyTotals> { it.currency.isEmpty() }.thenBy { it.currency },
            )
        }

        /**
         * "Net assets X → Y CUR" for the pull/push toasts — per currency
         * since the partial win. Single-currency output is byte-identical
         * to the old gross-sum line (same [Money.format] string path, so
         * the privacy mask still applies); multi-currency lists only the
         * currencies whose net moved, e.g. "Net assets EUR 1.00 → 2.00 ·
         * JPY 500 → 600". Null when no currency's net moved.
         */
        fun netChangeText(before: List<Account>, after: List<Account>): String? {
            val b = totalsByCurrency(before).associate { it.currency to it }
            val a = totalsByCurrency(after).associate { it.currency to it }
            val changed = (b.keys + a.keys)
                .filter { (b[it]?.netMinor ?: 0L) != (a[it]?.netMinor ?: 0L) }
                .sortedWith(compareBy<String> { it.isEmpty() }.thenBy { it })
            if (changed.isEmpty()) return null
            fun seg(key: String): String {
                val dp = (a[key] ?: b[key])!!.decimalPlace
                val from = Money(b[key]?.netMinor ?: 0L, dp).format()
                val to = Money(a[key]?.netMinor ?: 0L, dp).format()
                return if (key.isEmpty()) "$from → $to" else "$key $from → $to"
            }
            if (changed.size == 1) {
                val key = changed.single()
                val dp = (a[key] ?: b[key])!!.decimalPlace
                val from = Money(b[key]?.netMinor ?: 0L, dp).format()
                val to = Money(a[key]?.netMinor ?: 0L, dp).format()
                return "Net assets $from → $to" + if (key.isEmpty()) "" else " $key"
            }
            return "Net assets " + changed.joinToString(" · ") { seg(it) }
        }
    }

    // ── Serverless (local-only) CRUD ───────────────────────────────────────
    //
    // **Invariant scoping.** AGENTS.md's "balances are never adjusted
    // locally" (and this file's server comments repeating it) is a
    // **server-mode** rule: there, balances are server arithmetic —
    // conversion, hidden amounts, adjust rows — and a local guess would
    // be wrong money. A serverless ledger has no server, so that rule
    // cannot apply: the mirror **is** the ledger, and balances MUST be
    // maintained locally (from `initialBalanceMinor` + every transaction,
    // see `recomputeBalancesPure`). Nothing here runs in server mode —
    // every entry is guarded by [requireLocal], and the server entry
    // points branch on [isLocalScope] before touching any of this.
    //
    // All of these are blocking Room/meta writes: call off-main (the
    // suspend entry points below already hop to IO). Local scopes are
    // `local:<ledgerId>`; categories/tags use the same mirror-meta shapes
    // the server payloads use (`cats_manage_<serverType>`, `tags_manage`,
    // plus the flattened `cats_<txType>`/`tags` picker caches), so the
    // Manage disk-seed and QuickAdd picker code reads them unchanged.

    /** True when this repo's scope is a serverless local ledger. */
    fun isLocalScope(): Boolean = isLocalScopeKey(scopeKey)

    private fun requireLocal(op: String) {
        check(isLocalScopeKey(scopeKey)) { "$op is only available in a serverless (local) ledger" }
    }

    /** This ledger's name (`local_name` meta), or null outside local mode. */
    fun localLedgerName(): String? =
        runCatching { mirror.getMeta(scopeKey, "local_name") }.getOrNull()?.takeIf { it.isNotBlank() }

    /**
     * This ledger's single currency: the `currency` mirror meta written at
     * creation, falling back to the session [currency]. Null when neither
     * knows one (a ledger created without initLocalLedger).
     */
    fun localLedgerCurrency(): String? =
        runCatching { mirror.getMeta(scopeKey, "currency") }.getOrNull()
            ?.takeIf { Money.isKnown(it) }
            ?: currency

    /**
     * Recomputes every account balance from its opening balance plus all
     * transactions in the scope, writes the result back, and returns it.
     * Called after every local transaction/account write; also the read
     * path behind `accounts()` in local mode, so balances can never drift
     * from the rows. Blocking — call off-main.
     */
    fun recomputeBalances(): List<Account> {
        requireLocal("recomputeBalances")
        val base = mirror.readAccounts(scopeKey) ?: accountsCache ?: emptyList()
        val updated = recomputeBalancesPure(base, mirror.allTxs(scopeKey))
        if (updated != base) {
            AmountMotion.expectChange()
            mirror.writeAccounts(scopeKey, updated, touchStamp = false)
        }
        accountsCache = updated
        return updated
    }

    /**
     * Creates a local account: fresh synthetic id, the ledger's currency,
     * `balance = initial = initialBalanceMinor`. Balances are then
     * recomputed (a pre-existing transaction naming this account joins it).
     */
    fun localAddAccount(
        name: String,
        category: Int = 0,
        comment: String? = null,
        hidden: Boolean = false,
        color: String? = null,
        iconId: String? = null,
        iconType: Int = 0,
        initialBalanceMinor: Long = 0L,
        isAsset: Boolean = true,
        isLiability: Boolean = false,
        parentId: Long? = null,
        parentName: String? = null,
        type: Int = 1,
        currency: String? = null,
    ): Account {
        requireLocal("localAddAccount")
        require(name.isNotBlank()) { "Give the account a name." }
        val prev = mirror.readAccounts(scopeKey) ?: accountsCache ?: emptyList()
        val account = Account(
            id = freshLocalId(prev.map { it.id }.toSet()),
            name = name.trim(),
            currency = currency?.trim()?.takeIf { it.isNotBlank() } ?: localLedgerCurrency() ?: "",
            balanceMinor = initialBalanceMinor,
            initialBalanceMinor = initialBalanceMinor,
            isAsset = isAsset,
            isLiability = isLiability,
            hidden = hidden,
            parentName = parentName,
            parentId = parentId,
            category = category,
            comment = comment?.takeIf { it.isNotBlank() },
            type = type,
            color = color?.takeIf { it.isNotBlank() },
            iconId = iconId?.takeIf { it.isNotBlank() },
            iconType = iconType,
            iconUrl = if (iconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(iconId) else null,
        )
        val next = prev + account
        mirror.writeAccounts(scopeKey, next, touchStamp = false)
        accountsCache = next
        return recomputeBalances().firstOrNull { it.id == account.id } ?: account
    }

    /**
     * Replaces one local account (matched by id) with [account] — pass a
     * `copy` of the stored row so its `initialBalanceMinor` carries over
     * (changing that field deliberately re-opens the account: balances
     * recompute from the new opening figure). Throws when the id is gone.
     */
    fun localModifyAccount(account: Account): Account {
        requireLocal("localModifyAccount")
        val prev = mirror.readAccounts(scopeKey) ?: accountsCache ?: emptyList()
        require(prev.any { it.id == account.id }) { "That account no longer exists." }
        val next = prev.map { if (it.id == account.id) account else it }
        AmountMotion.expectChange()
        mirror.writeAccounts(scopeKey, next, touchStamp = false)
        accountsCache = next
        return recomputeBalances().firstOrNull { it.id == account.id } ?: account
    }

    /**
     * Persists a new display order for the top-level accounts in
     * [orderedIds] (a subset, e.g. one Assets/Liabilities section, in the
     * wanted order). Mirror first so the list reorders at once; a server
     * scope then posts the whole top-level order and rolls the mirror back
     * if that fails. Call off-main.
     */
    fun moveAccounts(orderedIds: List<Long>) {
        val prev = mirror.readAccounts(scopeKey) ?: accountsCache ?: throw IllegalStateException("Accounts are not loaded yet.")
        val next = reorderedAccounts(prev, orderedIds)
        if (next.map { it.id } == prev.map { it.id }) return
        mirror.writeAccounts(scopeKey, next, touchStamp = false)
        accountsCache = next
        if (isLocalScope()) return
        try {
            val top = next.filter { it.parentId == null }
            if (!api.accountMove(top.mapIndexed { index, a -> a.id to index })) {
                throw IllegalStateException("The server did not accept the new order.")
            }
        } catch (t: Throwable) {
            mirror.writeAccounts(scopeKey, prev, touchStamp = false)
            accountsCache = prev
            throw t
        }
    }

    /**
     * Deletes one local account row. Transactions keep their history and
     * lose the link (their stored ids/names stay, matching nothing — the
     * same end state a server delete leaves until its refetch relabels).
     * Remaining balances recompute without it.
     */
    fun localDeleteAccount(id: Long) {
        requireLocal("localDeleteAccount")
        val prev = mirror.readAccounts(scopeKey) ?: accountsCache ?: emptyList()
        require(prev.any { it.id == id }) { "That account no longer exists." }
        val next = prev.filterNot { it.id == id }
        AmountMotion.expectChange()
        mirror.writeAccounts(scopeKey, next, touchStamp = false)
        accountsCache = next
        recomputeBalances()
    }

    /** Local-write normalisation: fresh id, transfer-in folded to transfer,
     *  ordering seq derived from the timestamp, ledger currency filled in. */
    private fun prepareLocalTx(tx: Tx, assignId: Boolean, existingIds: Set<Long>): Tx {
        val cur = localLedgerCurrency()
        return tx.copy(
            id = if (assignId && tx.id == 0L) freshLocalId(existingIds) else tx.id,
            type = if (tx.type == 5) Tx.TYPE_TRANSFER else tx.type,
            timeSequenceId = if (tx.timeSequenceId == 0L && tx.time > 0L) tx.time * 1000L else tx.timeSequenceId,
            sourceCurrency = tx.sourceCurrency ?: cur,
            destinationCurrency = tx.destinationCurrency ?: cur,
        )
    }

    /**
     * Stores one transaction locally (assigning a fresh id when `tx.id`
     * is 0), drops that month's memory cache, and recomputes balances.
     * The caller supplies the display fields (names/colours/icons) — the
     * row is stored as given, exactly like a server row would be.
     */
    fun localAddTransaction(tx: Tx): Tx {
        requireLocal("localAddTransaction")
        AmountMotion.expectChange()
        val row = prepareLocalTx(tx, assignId = true, mirror.allTxs(scopeKey).map { it.id }.toSet())
        val ym = monthKeyOf(row)
        mirror.putTx(scopeKey, ym, row)
        monthCache.remove(ym)
        recomputeBalances()
        return row
    }

    /**
     * Replaces one stored transaction (matched by id). A date edit that
     * crosses a month removes the row from its old bucket first, so no
     * ghost copy survives in the old month. Balances recompute.
     */
    fun localModifyTransaction(tx: Tx): Tx {
        requireLocal("localModifyTransaction")
        require(tx.id != 0L) { "localModifyTransaction needs a transaction id" }
        AmountMotion.expectChange()
        val row = prepareLocalTx(tx, assignId = false, emptySet())
        val newYm = monthKeyOf(row)
        val oldYm = mirror.txMonth(scopeKey, row.id)
        if (oldYm != null && oldYm != newYm) {
            mirror.removeTx(scopeKey, row.id)
            monthCache.remove(oldYm)
        }
        mirror.putTx(scopeKey, newYm, row)
        monthCache.remove(newYm)
        recomputeBalances()
        return row
    }

    /** Removes one transaction and recomputes balances. */
    fun localDeleteTransaction(id: Long) {
        requireLocal("localDeleteTransaction")
        AmountMotion.expectChange()
        val ym = mirror.txMonth(scopeKey, id)
        mirror.removeTx(scopeKey, id)
        if (ym != null) monthCache.remove(ym)
        recomputeBalances()
    }

    /**
     * Bulk-imports transactions into a local ledger (CSV import). Each row gets a
     * fresh local id, months are invalidated once, and balances recompute once.
     * No server writes.
     */
    fun localImportTransactions(txs: List<Tx>): Int {
        requireLocal("localImportTransactions")
        if (txs.isEmpty()) return 0
        AmountMotion.expectChange()
        val used = mirror.allTxs(scopeKey).map { it.id }.toMutableSet()
        val months = mutableSetOf<String>()
        for (tx in txs) {
            val row = prepareLocalTx(tx, assignId = true, used)
            used += row.id
            val ym = monthKeyOf(row)
            mirror.putTx(scopeKey, ym, row)
            months += ym
        }
        months.forEach { monthCache.remove(it) }
        recomputeBalances()
        return txs.size
    }

    /**
     * Repo-level save entry points (local branch). Server mode has no
     * equivalent here by design: QuickAdd saves through `Api` and hands
     * the response to [putServerTx] — these throw there rather than
     * silently inventing a server write. Returns the stored row.
     */
    suspend fun addTransaction(tx: Tx): Tx = withContext(Dispatchers.IO) {
        requireLocal("addTransaction")
        localAddTransaction(tx)
    }

    suspend fun modifyTransaction(tx: Tx): Tx = withContext(Dispatchers.IO) {
        requireLocal("modifyTransaction")
        localModifyTransaction(tx)
    }

    // ── local categories ───────────────────────────────────────────────────
    //
    // Authoritative store: mirror meta `cats_manage_<serverType>` holding
    // the server categories payload's `result` object verbatim (key =
    // server type as string → array of category objects with
    // `subCategories`), byte-shaped like Manage's disk seed. Every write
    // also rewrites the flattened picker cache `cats_<txType>` through
    // the same code `categories()` persists with, and reseeds memory.

    /** Flattened picker list for one **server** category type (1/2/3). */
    fun localCategories(serverType: Int): List<CatItem> {
        requireLocal("localCategories")
        syncConfigRevision()
        val txType = txTypeForServerCatType(serverType)
        val raw = mirror.getMeta(scopeKey, "cats_manage_$serverType")
        val list = if (raw != null) {
            runCatching { JSONObject(raw) }.getOrNull()
                ?.let { parseCategoryRoot(it, serverType) }
                ?: emptyList()
        } else {
            // No authoritative tree yet: serve the flattened cache if the
            // wizard seeded one, else an empty picker (never another
            // type's list — the 0.92.22 lesson).
            cachedCategories(txType) ?: emptyList()
        }
        categoryCache[txType] = list
        return list
    }

    private fun readLocalCategoryRoot(serverType: Int): JSONObject {
        val key = serverType.toString()
        val root = mirror.getMeta(scopeKey, "cats_manage_$serverType")
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?: JSONObject()
        if (root.optJSONArray(key) == null) root.put(key, JSONArray())
        return root
    }

    private fun writeLocalCategoryRoot(serverType: Int, root: JSONObject) {
        mirror.putMeta(scopeKey, "cats_manage_$serverType", root.toString())
        val txType = txTypeForServerCatType(serverType)
        val flat = parseCategoryRoot(root, serverType)
        categoryCache[txType] = flat
        persistFlattenedCategories(txType, flat)
    }

    /** One category node in the server payload shape (ids as strings). */
    private fun localCategoryNode(
        id: Long,
        serverType: Int,
        parentId: Long,
        name: String,
        icon: String?,
        iconType: Int,
        color: String?,
        comment: String?,
        hidden: Boolean,
        displayOrder: Int,
    ): JSONObject = JSONObject()
        .put("id", id.toString())
        .put("type", serverType)
        .put("parentId", parentId.toString())
        .put("name", name)
        .put("color", color ?: "")
        .put("icon", icon?.takeIf { it.isNotBlank() } ?: "1")
        .put("iconType", iconType)
        .put("comment", comment ?: "")
        .put("hidden", hidden)
        .put("displayOrder", displayOrder)
        .put("subCategories", JSONArray())

    private fun collectCategoryIds(node: JSONObject, into: MutableSet<Long>) {
        into += node.idLong()
        node.optJSONArray("subCategories")?.let { subs ->
            for (i in 0 until subs.length()) {
                subs.optJSONObject(i)?.let { collectCategoryIds(it, into) }
            }
        }
    }

    private fun allLocalCategoryIds(): Set<Long> {
        val out = mutableSetOf<Long>()
        for (t in 1..3) {
            val arr = readLocalCategoryRoot(t).optJSONArray(t.toString()) ?: continue
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { collectCategoryIds(it, out) }
            }
        }
        return out
    }

    /** (array holding the node, its index there, its parent node or null). */
    private fun locateCategory(
        arr: JSONArray,
        id: Long,
        parent: JSONObject? = null,
    ): Triple<JSONArray, Int, JSONObject?>? {
        for (i in 0 until arr.length()) {
            val node = arr.optJSONObject(i) ?: continue
            if (node.idLong() == id) return Triple(arr, i, parent)
            node.optJSONArray("subCategories")?.let { subs ->
                locateCategory(subs, id, node)?.let { return it }
            }
        }
        return null
    }

    private fun arrayWithout(arr: JSONArray, index: Int): JSONArray {
        val out = JSONArray()
        for (i in 0 until arr.length()) if (i != index) out.put(arr.get(i))
        return out
    }

    private fun findTopLevelCategory(arr: JSONArray, id: Long): JSONObject? {
        for (i in 0 until arr.length()) {
            val node = arr.optJSONObject(i) ?: continue
            if (node.idLong() == id) return node
        }
        return null
    }

    /**
     * Appends a category (top-level, or under [parentId]) to the local
     * tree and returns its node. [serverType] is 1 income / 2 expense /
     * 3 transfer, like Manage's `CAT_TYPE_*`.
     */
    fun localAddCategory(
        serverType: Int,
        parentId: Long = 0L,
        name: String,
        icon: String? = null,
        iconType: Int = 0,
        color: String? = null,
        comment: String? = null,
        hidden: Boolean = false,
    ): JSONObject {
        requireLocal("localAddCategory")
        require(serverType in 1..3) { "Unknown category type $serverType" }
        require(name.isNotBlank()) { "Give the category a name." }
        val root = readLocalCategoryRoot(serverType)
        val arr = root.getJSONArray(serverType.toString())
        val target: JSONArray = if (parentId == 0L) {
            arr
        } else {
            val parent = findTopLevelCategory(arr, parentId)
                ?: throw IllegalArgumentException("That parent category no longer exists. Pick another one.")
            parent.optJSONArray("subCategories") ?: JSONArray().also { parent.put("subCategories", it) }
        }
        val node = localCategoryNode(
            freshLocalId(allLocalCategoryIds()), serverType, parentId, name.trim(),
            icon, iconType, color, comment, hidden, target.length(),
        )
        target.put(node)
        writeLocalCategoryRoot(serverType, root)
        return node
    }

    /**
     * Updates one category node in place (null arguments keep the stored
     * value; a parent's sub-categories always survive). [parentId] moves
     * the node between top level and parents, appending it to the new
     * sibling group. Returns the updated node.
     */
    fun localModifyCategory(
        serverType: Int,
        id: Long,
        name: String? = null,
        parentId: Long? = null,
        icon: String? = null,
        iconType: Int? = null,
        color: String? = null,
        comment: String? = null,
        hidden: Boolean? = null,
    ): JSONObject {
        requireLocal("localModifyCategory")
        require(serverType in 1..3) { "Unknown category type $serverType" }
        if (name != null) require(name.isNotBlank()) { "Give the category a name." }
        val root = readLocalCategoryRoot(serverType)
        val key = serverType.toString()
        val arr = root.getJSONArray(key)
        val (srcArr, idx, srcParent) = locateCategory(arr, id)
            ?: throw IllegalArgumentException("That category no longer exists.")
        val node = srcArr.getJSONObject(idx)
        if (name != null) node.put("name", name.trim())
        if (icon != null) node.put("icon", icon.ifBlank { "1" })
        if (iconType != null) node.put("iconType", iconType)
        if (color != null) node.put("color", color)
        if (comment != null) node.put("comment", comment)
        if (hidden != null) node.put("hidden", hidden)
        val oldParent = node.idLong("parentId")
        val newParent = parentId ?: oldParent
        if (newParent != oldParent) {
            require(newParent != id) { "A category can't be its own parent." }
            // Detach first; nothing is persisted until the write at the
            // end, so a bad target below leaves the stored tree intact.
            val detached = arrayWithout(srcArr, idx)
            if (srcParent == null) root.put(key, detached) else srcParent.put("subCategories", detached)
            val topArr = root.getJSONArray(key)
            val target: JSONArray = if (newParent == 0L) {
                topArr
            } else {
                val parent = findTopLevelCategory(topArr, newParent)
                    ?: throw IllegalArgumentException("That parent category no longer exists. Pick another one.")
                parent.optJSONArray("subCategories") ?: JSONArray().also { parent.put("subCategories", it) }
            }
            node.put("parentId", newParent.toString())
            node.put("displayOrder", target.length())
            target.put(node)
        }
        writeLocalCategoryRoot(serverType, root)
        return node
    }

    /**
     * Removes a category and its sub-categories (the server soft-deletes
     * the same set). Fails — like the server — while any transaction in
     * the scope still references the category or one of its children.
     */
    fun localDeleteCategory(id: Long) {
        requireLocal("localDeleteCategory")
        val txs = mirror.allTxs(scopeKey)
        for (serverType in 1..3) {
            val root = readLocalCategoryRoot(serverType)
            val key = serverType.toString()
            val arr = root.optJSONArray(key) ?: continue
            val (srcArr, idx, srcParent) = locateCategory(arr, id) ?: continue
            val doomed = mutableSetOf<Long>()
            collectCategoryIds(srcArr.getJSONObject(idx), doomed)
            if (txs.any { it.categoryId != null && it.categoryId in doomed }) {
                throw IllegalStateException(
                    "This category is still used by transactions and can't be deleted."
                )
            }
            val kept = arrayWithout(srcArr, idx)
            if (srcParent == null) root.put(key, kept) else srcParent.put("subCategories", kept)
            writeLocalCategoryRoot(serverType, root)
            return
        }
        throw IllegalArgumentException("That category no longer exists.")
    }

    /**
     * Applies (id → displayOrder) pairs across all local trees — the
     * `Api.categoryMove` shape. Unknown ids fail before anything writes.
     */
    fun localMoveCategories(newDisplayOrders: List<Pair<Long, Int>>) {
        requireLocal("localMoveCategories")
        val wanted = newDisplayOrders.toMap()
        if (wanted.isEmpty()) return
        val unknown = wanted.keys - allLocalCategoryIds()
        require(unknown.isEmpty()) { "Unknown category id(s): ${unknown.joinToString()}" }
        for (serverType in 1..3) {
            val root = readLocalCategoryRoot(serverType)
            val arr = root.optJSONArray(serverType.toString()) ?: continue
            var changed = false
            fun apply(a: JSONArray) {
                for (i in 0 until a.length()) {
                    val node = a.optJSONObject(i) ?: continue
                    wanted[node.idLong()]?.let { node.put("displayOrder", it); changed = true }
                    node.optJSONArray("subCategories")?.let { apply(it) }
                }
            }
            apply(arr)
            // The JSON array itself is what Manage and the pickers read, so
            // reorder each sibling level by the updated displayOrder (local
            // saves had updated the field but left the array order untouched).
            reorderLocalCategoryTree(root, serverType)
            if (changed) writeLocalCategoryRoot(serverType, root)
        }
    }

    // ── local tags ─────────────────────────────────────────────────────────
    //
    // Authoritative store: mirror meta `tags_manage` in the server
    // tags-list shape (id/groupId as strings). Every write also rewrites
    // the flattened picker cache `tags` via the existing `persistTags`.

    private fun loadLocalTags(): Pair<List<TagItem>, MutableMap<Long, Long>> {
        val groups = mutableMapOf<Long, Long>()
        mirror.getMeta(scopeKey, "tags_manage")?.let { raw ->
            val list = runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    val item = TagItem(o.idLong(), o.optString("name"), o.optBoolean("hidden", false))
                    groups[item.id] = o.idLong("groupId")
                    item
                }
            }.getOrNull()
            if (list != null) return list to groups
        }
        val raw = mirror.getMeta(scopeKey, "tags") ?: return emptyList<TagItem>() to groups
        val list = runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TagItem(o.idLong(), o.optString("name"), o.optBoolean("hidden", false))
            }
        }.getOrNull() ?: emptyList()
        return list to groups
    }

    private fun persistLocalTags(list: List<TagItem>, groups: Map<Long, Long>) {
        val manage = JSONArray()
        list.forEach { tg ->
            manage.put(
                JSONObject()
                    .put("id", tg.id.toString()).put("name", tg.name)
                    .put("groupId", (groups[tg.id] ?: 0L).toString()).put("hidden", tg.hidden),
            )
        }
        mirror.putMeta(scopeKey, "tags_manage", manage.toString())
        persistTags(list)
        tagsCache = list
    }

    /** The local tag list: `tags_manage` when present, else the `tags` cache. */
    fun localTags(): List<TagItem> {
        requireLocal("localTags")
        syncConfigRevision()
        val (list, _) = loadLocalTags()
        tagsCache = list
        return list
    }

    fun localAddTag(name: String): TagItem {
        requireLocal("localAddTag")
        require(name.isNotBlank()) { "Give the tag a name." }
        val (list, groups) = loadLocalTags()
        val item = TagItem(freshLocalId(list.map { it.id }.toSet()), name.trim(), hidden = false)
        groups[item.id] = 0L
        persistLocalTags(list + item, groups)
        return item
    }

    fun localModifyTag(id: Long, name: String, groupId: Long = 0L): TagItem {
        requireLocal("localModifyTag")
        require(name.isNotBlank()) { "Give the tag a name." }
        val (list, groups) = loadLocalTags()
        val idx = list.indexOfFirst { it.id == id }
        require(idx >= 0) { "That tag no longer exists." }
        val updated = list[idx].copy(name = name.trim())
        groups[id] = groupId
        persistLocalTags(list.toMutableList().also { it[idx] = updated }, groups)
        return updated
    }

    fun localHideTag(id: Long, hidden: Boolean = true): TagItem {
        requireLocal("localHideTag")
        val (list, groups) = loadLocalTags()
        val idx = list.indexOfFirst { it.id == id }
        require(idx >= 0) { "That tag no longer exists." }
        val updated = list[idx].copy(hidden = hidden)
        persistLocalTags(list.toMutableList().also { it[idx] = updated }, groups)
        return updated
    }

    /**
     * Deletes a tag and strips it from every transaction carrying it
     * (transactions keep their history, lose the tag — Manage's wording
     * for the server delete).
     */
    fun localDeleteTag(id: Long) {
        requireLocal("localDeleteTag")
        val (list, groups) = loadLocalTags()
        require(list.any { it.id == id }) { "That tag no longer exists." }
        persistLocalTags(list.filterNot { it.id == id }, groups)
        for (tx in mirror.allTxs(scopeKey)) {
            if (tx.tags.any { it.id == id }) {
                val ym = mirror.txMonth(scopeKey, tx.id) ?: monthKeyOf(tx)
                mirror.putTx(scopeKey, ym, tx.copy(tags = tx.tags.filterNot { it.id == id }))
                monthCache.remove(ym)
            }
        }
    }

    /**
     * Home's net-assets arithmetic on an account list (0.92.31 merged toast).
     * Sums across currencies, so it is only meaningful for a single-currency
     * ledger — multi-currency callers use [totalsByCurrency]/[netChangeText].
     * Kept (delegating to the grouping) so the single-currency figure can
     * never drift from the per-currency one.
     */
    internal fun netOf(list: List<Account>): Long =
        totalsByCurrency(list).sumOf { it.netMinor }

    /** Queued-op state per transaction id (negative = pending create). */
    fun pendingFlow(): kotlinx.coroutines.flow.Flow<Map<Long, PendingState>> =
        queueEngine.pendingFlow()

    /**
     * Balance movement the still-to-push queue will cause once it syncs, per
     * account id (0.95.5): CREATE +effect(optimistic row), UPDATE
     * +effect(optimistic row) −effect(original base), DELETE −effect(base).
     * FAILED/CONFLICT ops are left out (they won't apply as queued). Empty
     * when nothing is queued. Display only — balances are never written.
     */
    suspend fun projectedBalanceDeltas(): Map<Long, Long> = queueEngine.projectedBalanceDeltas()

    /** Pushes every queued op in order. Safe to call redundantly. */
    suspend fun syncPending() = queueEngine.syncPending()

    /** True while the last reconnect sync found the server itself not answering (Compose state). */
    val serverDown: Boolean get() = queueEngine.serverDown

    /** Fire-and-forget sync trigger (reconnect, save-while-online folds). */
    fun triggerSync() = queueEngine.trigger()

    suspend fun queueCreate(
        payload: org.json.JSONObject,
        session: String,
        photos: List<PendingPhoto>,
        buildRow: (Long) -> Tx,
    ): Long = queueEngine.queueCreate(payload, session, photos, buildRow)

    /** Rewrites a pending create's payload + optimistic row (edit fold). */
    suspend fun queueReplaceCreate(tempId: Long, payload: org.json.JSONObject, photos: List<PendingPhoto>, row: Tx) =
        queueEngine.queueReplaceCreate(tempId, payload, photos, row)

    suspend fun queueUpdate(base: Tx, payload: org.json.JSONObject, photos: List<PendingPhoto>, optimistic: Tx) =
        queueEngine.queueUpdate(base, payload, photos, optimistic)

    suspend fun pendingOp(txId: Long): io.github.osamaxz0.ezbooknative.data.db.PendingOpEntity? = queueEngine.opFor(txId)

    /** Queues an offline account edit (full accountModify body; hide/unhide included). */
    suspend fun queueAccountModify(accountId: Long, body: org.json.JSONObject) =
        queueEngine.queueAccountModify(accountId, body)

    /** The server copy for conflict display, or null when it no longer exists. */
    suspend fun fetchServerTx(id: Long): Tx? = queueEngine.fetchServerTx(id)

    /** Number of queued offline writes for the active scope (0.99.5 backup nudge). */
    suspend fun pendingQueueCount(): Int = queueEngine.pendingCount()

    suspend fun resolveConflict(txId: Long, keepMine: Boolean, serverRow: Tx?) =
        queueEngine.resolveConflict(txId, keepMine, serverRow)

    suspend fun discardPending(txId: Long) = queueEngine.discard(txId)

    /** Set after a failed network call that was served from disk. */
    @Volatile
    var lastError: String? = null
        private set

    /**
     * Forgets the last failure on reconnect: the chip and the loaders read this
     * after a reload, and a cached-only read would otherwise keep reporting an
     * error that the restored network already answered (F10/R5-01).
     */
    fun clearLastError() {
        lastError = null
    }

    // Reconnect report (deadline batch): armed by AppRoot the instant the
    // validated network returns, consumed by the queue engine's completion.
    // While armed, fetchMonth records its diff detail per month and the
    // pre-restore net is the baseline — silent loader fetches therefore
    // feed one "New changes" report instead of landing silently. Startup
    // sync never arms (cold-start sync stays silent by design).
    @Volatile
    private var reconnectArmed: Boolean = false

    @Volatile
    private var reconnectAccountsBefore: List<Account>? = null

    private val reconnectDetails = ConcurrentHashMap<String, String>()

    /** Snapshot for the reconnect toast: armed baseline + per-month diffs, then disarm. */
    data class ReconnectReport(val accountsBefore: List<Account>?, val monthDetails: Map<String, String>)

    fun armReconnectReport() {
        reconnectAccountsBefore = cachedAccounts()?.let { it.toList() }
        reconnectDetails.clear()
        reconnectArmed = true
    }

    /**
     * Await any in-flight month fetches (the reconnect loaders') so their
     * recorded detail lands, then disarm and return the report. Null when
     * not armed — the common case costs one volatile read.
     */
    /** Drop an armed reconnect report after a failed probe so it cannot fire stale later. */
    fun disarmReconnectReport() {
        reconnectArmed = false
        reconnectAccountsBefore = null
        reconnectDetails.clear()
    }

    suspend fun takeReconnectReport(): ReconnectReport? {
        if (!reconnectArmed) return null
        monthInFlight.values.toList().forEach { job ->
            try {
                job.await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Throwable) {
                // A failed fetch recorded nothing; the report just lacks it.
            }
        }
        val report = ReconnectReport(reconnectAccountsBefore, reconnectDetails.toMap())
        reconnectArmed = false
        reconnectAccountsBefore = null
        reconnectDetails.clear()
        return report
    }

    @Volatile
    var fromCache: Boolean = false
        private set

    /**
     * The ledger's currency, or **null** when it is not known yet.
     *
     * There is no guessing here: a placeholder code would be rendered on every
     * row before the accounts arrive, and — worse — it would carry a *scale*
     * (an unknown code used to resolve to 2 fractional digits), so the big
     * number rendered at one scale and then swapped when the real accounts
     * landed. Null means "no money to draw": screens paint a placeholder until
     * this is known, and a null value is never persisted.
     *
     * A blank, the server's `"---"` parent-account sentinel, or a code Java does
     * not know all read back as null. The last known good code is remembered per
     * profile/account scope so a tab switch never blanks a populating screen.
     *
     * Full multi-currency: this ledger-wide code is now only a *fallback*
     * — `Tx` carries per-side currency codes (parsed from the nested
     * account objects; mirror DB v4) and every amount surface resolves
     * own → account-join → this code (`Tx.effectiveSourceCurrency`), and
     * totals group by currency via [txTotalsByCurrency] instead of
     * summing across currencies. Account balances never use this — they
     * format/group at each account's own currency (see [totalsByCurrency]).
     * No conversion anywhere: there are no exchange rates in this app.
     */
    @Volatile
    var currency: String? = prefs.getString(scoped("currency"), null)?.takeIf { Money.isKnown(it) }
        private set

    init {
        // Serverless: the ledger currency's authoritative home is the
        // mirror meta ("currency", see initLocalLedger); the prefs copy
        // above may be absent (fresh install, cache clear). Mirror wins
        // as the seed so the first frame already draws at the right scale.
        if (isLocalScope()) {
            runCatching { mirror.getMeta(scopeKey, "currency") }.getOrNull()
                ?.takeIf { Money.isKnown(it) }
                ?.let { currency = it }
        }
    }

    /**
     * The scale to draw amounts at, or null while [currency] is unknown.
     *
     * Callers must not substitute a default: a default *is* the swap this
     * property exists to prevent. Overview/Details/Statistics render a
     * placeholder line until this is non-null (one network round trip on a cold
     * start; instant when a cached account list supplied a currency).
     */
    val decimalPlace: Int? get() = currency?.let { Money.decimalPlaceOrNull(it) }

    /**
     * Records the ledger currency, ignoring anything unusable. Persisted so the
     * next cold start draws at the right scale before the network answers.
     */
    private fun seedCurrency(code: String) {
        if (!Money.isKnown(code) || code == currency) return
        currency = code
        prefs.edit().putString(scoped("currency"), code).apply()
    }

    suspend fun accounts(force: Boolean = false): List<Account> = withContext(Dispatchers.IO) {
        // Serverless: the mirror is the ledger — balances are recomputed
        // from opening balances + rows, never fetched (there is no server).
        if (isLocalScope()) {
            val out = recomputeBalances()
            localLedgerCurrency()?.let { seedCurrency(it) }
            out.firstOrNull { Money.isKnown(it.currency) }?.currency?.let { seedCurrency(it) }
            return@withContext out
        }
        syncAccountsRevision()
        if (!force) accountsCache?.let { return@withContext it }
        // Nothing in memory (cold start, or just after a write). Read the
        // last known list from disk for its currency — the first frame draws
        // the final scale instead of waiting for the round trip — but do
        // NOT store it in accountsCache (0.92.13): only a successful fetch
        // may fill the cache, or a failed fetch (or a composition-time
        // cachedAccounts() seed) would leave force=false callers serving
        // that stale list forever. Screens paint the disk copy themselves
        // via cachedAccounts()/accountsFlow while this fetch is in flight.
        val diskMem = if (!force && accountsCache == null) cachedAccountsFromDisk() else null
        diskMem?.firstOrNull { Money.isKnown(it.currency) }?.currency?.let { seedCurrency(it) }
        // A refetch that lands a different list must roll the figures it
        // moves (0.90.24): expectChange belongs on the fetch paths, not only
        // on writes/pulls, or startup-sync and cold-start corrections swap
        // silently. A pull already calling it is harmless (monotonic stamp).
        if (accountsCache != null || diskMem != null || mirror.readAccounts(scopeKey) != null) {
            AmountMotion.expectChange()
        }
        val arr = api.accounts(true)
        val out = mutableListOf<Account>()
        parseAccounts(arr, null, null, out)
        val found = out.firstOrNull { Money.isKnown(it.currency) }?.currency
        if (found != null) seedCurrency(found)
        accountsCache = out
        // Persist the parsed list: one parse path, and icon / token changes are
        // picked up on the next read (the rows store ids, not URLs).
        mirror.writeAccounts(scopeKey, out)
        forgetLegacyAccounts()
        out
    }

    /**
     * The account list as last written to disk, or null if there is none.
     *
     * Parsed through the same path as a live response, with the same per-scope
     * key as months and currency, so a different server or user can never be
     * served another's balances.
     */
    fun cachedAccountsFromDisk(): List<Account>? {
        mirror.readAccounts(scopeKey)?.let {
            forgetLegacyAccounts()
            return it
        }
        // First run after the storage swap: import the old prefs blob once, then
        // drop it so it stops sitting in memory.
        val raw = prefs.getString(scoped("accounts"), null) ?: return null
        val list = runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<Account>()
            parseAccounts(arr, null, null, out)
            out.ifEmpty { null }
        }.getOrNull() ?: return null
        runCatching {
            mirror.writeAccounts(scopeKey, list)
            prefs.edit().remove(scoped("accounts")).apply()
        }
        return list
    }

    suspend fun month(year: Int, month: Int, force: Boolean = false): List<Tx> = withContext(Dispatchers.IO) {
        fetchMonthResult(year, month, force).list
    }

    /**
     * The stored month, observed.
     *
     * Screens paint from this stream so a write that lands in the mirror — the
     * month fetch after a save/delete, the warm-up fetch, another screen's
     * refresh — reaches every screen showing the same scope+month without
     * each one polling or being manually told. The returned list is what the
     * mirror holds, so a month that was never fetched emits an empty list;
     * pair it with [hasCachedMonth] when that difference matters (the chip).
     */
    fun monthFlow(year: Int, month: Int): Flow<List<Tx>> =
        mirror.monthFlow(scopeKey, "$year-$month")

    /** The account list, observed — see [monthFlow]. */
    fun accountsFlow(): Flow<List<Account>> = mirror.accountsFlow(scopeKey)

    // ── optimistic account writes (db-mirror phase 4 rest) ─────────────────
    // Account EDIT carries no balance (name/category/comment/hidden/color/
    // icon), so it can patch the mirror before the network call and roll
    // back from the returned snapshot if the server refuses — same shape
    // as deleteTransaction. CREATE and ADJUST deliberately stay
    // network-first: a created account needs its server id, and an adjust
    // changes the balance, which is NEVER adjusted locally (AGENTS
    // invariant). All three are blocking Room writes: call off-main.
    // Returns the pre-patch list (null = no cached list / unknown id, i.e.
    // nothing was patched) so the caller can restore it verbatim.
    fun patchAccountInMirror(updated: Account): List<Account>? {
        val prev = mirror.readAccounts(scopeKey) ?: return null
        if (prev.none { it.id == updated.id }) return null
        AmountMotion.expectChange()
        mirror.writeAccounts(
            scopeKey,
            prev.map { if (it.id == updated.id) updated else it },
            touchStamp = false,
        )
        return prev
    }

    /** Mirror-first account delete; [includeChildren] for groups (type 2 serverside cascade). */
    fun removeAccountFromMirror(id: Long, includeChildren: Boolean = false): List<Account>? {
        val prev = mirror.readAccounts(scopeKey) ?: return null
        if (prev.none { it.id == id }) return null
        AmountMotion.expectChange()
        mirror.writeAccounts(
            scopeKey,
            prev.filterNot { it.id == id || (includeChildren && it.parentId == id) },
            touchStamp = false,
        )
        return prev
    }

    /** Roll back a patch/remove from its snapshot (failure path only). */
    fun restoreAccountsInMirror(prev: List<Account>) {
        mirror.writeAccounts(scopeKey, prev, touchStamp = false)
    }

    /**
     * Cross-month search (phase 3, 0.91.0), observed — see [monthFlow].
     * Covers only months this scope has cached; the screen shows that
     * coverage rather than silently missing never-opened months.
     */
    fun searchFlow(query: String): Flow<List<Tx>> = mirror.searchFlow(scopeKey, query)

    /** The cached month buckets a search can see, for the coverage line. */
    fun cachedMonthKeys(): List<String> = mirror.storedMonths(scopeKey).keys.sortedBy { ym ->
        // Numeric (0.92.1): lexicographic puts "2026-10" before "2026-9",
        // inverting first/last for every caller that treats ends as a span.
        val p = ym.split("-")
        (p.getOrNull(0)?.toIntOrNull() ?: 0) * 12 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
    }

    // ── range totals (phase 3, 0.91.4) ──────────────────────────────────────

    /**
     * Grand income/expense sums over [fromSec]..[toSec] (epoch seconds),
     * observed — one row per currency (full multi-currency: GROUP BY
     * sourceCurrency in the DAO, never a cross-currency sum).
     */
    fun rangeTotalsFlow(fromSec: Long, toSec: Long): Flow<List<RangeTotalsRow>> =
        mirror.rangeTotalsFlow(scopeKey, fromSec, toSec)

    /** [rangeTotalsFlow] grouped by account name. */
    fun rangeByAccountFlow(fromSec: Long, toSec: Long): Flow<List<RangeAccountRow>> =
        mirror.rangeByAccountFlow(scopeKey, fromSec, toSec)

    /** [rangeTotalsFlow] grouped by category (0.91.7), biggest first. */
    fun rangeByCategoryFlow(fromSec: Long, toSec: Long): Flow<List<RangeCategoryRow>> =
        mirror.rangeByCategoryFlow(scopeKey, fromSec, toSec)

    /** Per-account transfer nets over a range (0.92.0) — display only. */
    fun rangeTransfersFlow(fromSec: Long, toSec: Long): Flow<List<RangeTransferRow>> =
        mirror.rangeTransfersFlow(scopeKey, fromSec, toSec)

    /**
     * The transactions behind one Range row (0.92.0 drilldown): category
     * (`categoryId` set; null means the uncategorised group) or account
     * (matched on either side of a transfer). Encoded for the DAO's
     * sentinel scheme here so callers stay typed.
     */
    fun rangeTxFlow(
        fromSec: Long, toSec: Long, categoryId: Long?, accountName: String?,
        categoryIds: List<Long?>? = null,
    ): Flow<List<Tx>> {
        // Multi-category drilldown (roadmap #6): a typed id list — a null
        // entry is the uncategorised group — widened by the mirror's `IN`
        // query. Takes precedence over the single-category/account sentinels.
        if (categoryIds != null) {
            return mirror.rangeTxFlowMulti(
                scopeKey, fromSec, toSec,
                catIds = categoryIds.filterNotNull(),
                includeUncategorised = categoryIds.any { it == null },
            )
        }
        val (catId, acct) = when {
            categoryId != null -> categoryId to ""
            accountName != null -> -1L to accountName
            else -> -2L to ""
        }
        return mirror.rangeTxFlow(scopeKey, fromSec, toSec, catId, acct)
    }

    /**
     * Which months of the picked span are actually in the mirror, for the
     * coverage chip: cached buckets inside the range, and span months with
     * no rows (never opened, or opened-and-empty — either way they
     * contribute nothing, and only the never-opened ones are worth naming).
     */
    suspend fun rangeCoverage(fromSec: Long, toSec: Long): RangeCoverage =
        withContext(Dispatchers.IO) {
            val present = mirror.rangeMonthKeys(scopeKey, fromSec, toSec)
            val cached = cachedMonthKeys()
            val span = mutableListOf<String>()
            var cursor = java.time.Instant.ofEpochSecond(fromSec).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val end = java.time.Instant.ofEpochSecond(toSec).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            while (!cursor.isAfter(end)) {
                span.add("${cursor.year}-${cursor.monthValue}")
                cursor = cursor.plusMonths(1).withDayOfMonth(1)
            }
            RangeCoverage(
                cachedInRange = span.filter { it in present },
                missingInRange = span.filter { it !in cached },
            )
        }

    // ── writes into the mirror (phase 4) ────────────────────────────────────

    /**
     * The month a transaction belongs to, derived the way the server buckets
     * it: its own time at its own UTC offset.
     */
    internal fun monthKeyOf(tx: Tx): String {
        if (tx.time <= 0L) {
            val now = java.time.ZonedDateTime.now()
            return "${now.year}-${now.monthValue}"
        }
        val local = Instant.ofEpochSecond(tx.time).atOffset(ZoneOffset.ofTotalSeconds(tx.utcOffset * 60))
        return "${local.year}-${local.monthValue}"
    }

    /**
     * Writes the row the server just stored into the mirror.
     *
     * `add`/`modify` responses are **flat** — ids only, no nested
     * category/sourceAccount objects and no tags/pictures (verified against
     * the demo account; `by_month`/`get` rows are rich). Parsing one
     * directly wrote a nameless row ("Expense", wallet icon, no account)
     * that only a later month fetch could repair — and when that fetch lost
     * a cancellation race the bogus row stuck on screen. So an incomplete
     * parse is refetched by id via `get.json`; if it is *still* incomplete
     * nothing is written and the save-triggered month fetch brings the row.
     * Nothing is invented locally either way.
     *
     * The memory cache for that month is dropped so the next `monthOrDisk()`
     * reads the mirror instead of the pre-save list.
     */
    suspend fun putServerTx(row: JSONObject): Tx? = withContext(Dispatchers.IO) {
        // Serverless: there is no server to refetch a rich row from (and
        // no get.json to call). The parsed row is stored as-is (fresh id
        // when the payload carried none) and balances recompute — the
        // incomplete-parse refetch below is server-only.
        if (isLocalScope()) {
            AmountMotion.expectChange()
            try {
                localAddTransaction(parseTx(row, null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                null
            }
        } else putServerTxFromServer(row)
    }

    /** The server half of [putServerTx], unchanged (see its KDoc). */
    private suspend fun putServerTxFromServer(row: JSONObject): Tx? = withContext(Dispatchers.IO) {
        AmountMotion.expectChange()
        try {
            var tx = parseTx(row, store.token)
            // id 0 means the response had no id — nothing to key a row on.
            if (tx.id <= 0L) return@withContext null
            fun incomplete(t: Tx) =
                t.categoryName == null || t.accountName == null ||
                    (t.isTransfer && t.destinationAccountName == null)
            if (incomplete(tx)) {
                val rich = parseTx(api.transactionGet(tx.id), store.token)
                if (rich.id == tx.id) tx = rich
            }
            if (incomplete(tx)) {
                null
            } else {
                val ym = monthKeyOf(tx)
                mirror.putTx(scopeKey, ym, tx)
                monthCache.remove(ym)
                tx
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        }
    }

    /**
     * The transaction's pictures with fresh server-minted URLs (0.90.16).
     * Mirror rows carry stripped originalUrls rebuilt with the sign-in
     * token, which the media endpoint rejects — it only accepts the
     * per-request derived picture token a rich fetch (get/by_month) mints.
     * Falls back to [tx]'s own pictures on any failure.
     */
    suspend fun freshPictures(tx: Tx): List<TxPicture> = withContext(Dispatchers.IO) {
        // Serverless: picture URLs are already local (file://) — there is
        // no get.json to re-mint them from.
        if (isLocalScope()) return@withContext tx.pictures
        if (tx.pictures.isEmpty()) return@withContext tx.pictures
        try {
            val rich = parseTx(api.transactionGet(tx.id), store.token)
            rich.pictures.ifEmpty { tx.pictures }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            tx.pictures
        }
    }

    /**
     * Raw picture bytes for a signed URL (0.90.48) — the sheet stores them
     * via [io.github.osamaxz0.ezbooknative.core.PictureStore]. Null on any failure
     * (the cached copy, if any, keeps serving).
     */
    suspend fun fetchPictureBytes(signedUrl: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            api.fetchBytes(signedUrl)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        }
    }

    /**
     * Delete, mirror first.
     *
     * The row leaves the mirror before the request goes out, so the list is
     * already correct on the next frame instead of after the month refetch. The
     * server decides whether that stands: on failure the captured row goes back
     * in, which is exactly what the user was looking at, and the caller shows
     * the error as before.
     *
     * Account balances are deliberately **not** adjusted by hand — they are the
     * server's arithmetic (currency conversion, hidden amounts, adjust rows), so
     * the list is refetched rather than guessed. Dropping [accountsCache] is
     * only what makes that refetch happen.
     */
    suspend fun deleteTransaction(tx: Tx) = withContext(Dispatchers.IO) {
        val ym = mirror.txMonth(scopeKey, tx.id) ?: monthKeyOf(tx)
        val snapshot = mirror.readTx(scopeKey, tx.id) ?: tx
        if (isLocalScope()) {
            // Serverless: the mirror is the only copy. Remove now so the list
            // updates immediately; balances recompute on delete and on undo.
            localDeleteTransaction(tx.id)
        } else {
            AmountMotion.expectChange()
            mirror.removeTx(scopeKey, tx.id)
            monthCache.remove(ym)
        }
        val pending = PendingDelete(tx = tx, ym = ym, backup = snapshot)
        pendingDeletes.put(tx.id, pending)?.job?.cancel()
        pending.job = deleteBg.launch {
            delay(DELETE_UNDO_WINDOW_MS)
            if (pendingDeletes.remove(tx.id, pending)) commitDelete(pending)
        }
    }

    /**
     * Undo a pending delete (0.106.0) inside [DELETE_UNDO_WINDOW_MS]: restores
     * the mirror row and cancels the deferred server / queue / local commit.
     * Returns false when the window already closed and the commit started.
     */
    suspend fun undoDelete(txId: Long): Boolean = withContext(Dispatchers.IO) {
        val pending = pendingDeletes.remove(txId) ?: return@withContext false
        pending.job?.cancel()
        AmountMotion.expectChange()
        mirror.putTx(scopeKey, pending.ym, pending.backup)
        monthCache.remove(pending.ym)
        if (isLocalScope()) recomputeBalances()
        // Let screens reconcile with the restored row (search hits included).
        io.github.osamaxz0.ezbooknative.core.LedgerBus.bump()
        true
    }

    private suspend fun commitDelete(pending: PendingDelete) {
        val tx = pending.tx
        if (isLocalScope()) {
            // Row already gone and balances already recomputed at soft delete.
            io.github.osamaxz0.ezbooknative.core.LedgerBus.bump()
            return
        }
        try {
            if (tx.id < 0 || !NetState.validated) {
                queueEngine.queueDelete(pending.backup)
                accountsCache = null
                io.github.osamaxz0.ezbooknative.core.LedgerBus.bump()
                return
            }
            try {
                api.deleteTransaction(tx.id)
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                if (e is OfflineException) {
                    // Raced offline mid-flight: queue the delete from the
                    // captured snapshot instead of restoring only to delete.
                    queueEngine.queueDelete(pending.backup)
                    accountsCache = null
                    io.github.osamaxz0.ezbooknative.core.LedgerBus.bump()
                    return
                }
                restoreDeletedRow(pending)
                _deleteFailures.tryEmit(TxDeleteFailure(tx, FriendlyError.of(e, "Delete failed")))
                return
            }
            accountsCache = null
            // Cached picture bytes go with the row (0.90.48) — only after the
            // server accepts the delete, so undo keeps the thumbnails.
            runCatching {
                tx.pictures.forEach { pic ->
                    io.github.osamaxz0.ezbooknative.core.PictureStore.forget(ctx, scopeKey, pic.id)
                }
            }
            io.github.osamaxz0.ezbooknative.core.LedgerBus.bump()
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            restoreDeletedRow(pending)
            _deleteFailures.tryEmit(TxDeleteFailure(tx, FriendlyError.of(e, "Delete failed")))
        }
    }

    private suspend fun restoreDeletedRow(pending: PendingDelete) {
        AmountMotion.expectChange()
        mirror.putTx(scopeKey, pending.ym, pending.backup)
        monthCache.remove(pending.ym)
        if (isLocalScope()) recomputeBalances()
    }

    /**
     * [month] plus whether the fetch actually moved the data.
     *
     * Pull-to-refresh needs to tell "I pulled and something changed" from "I
     * pulled and the server said the same thing": only the first earns a ✓.
     * The comparison is over the serialized response, which is the same text
     * that gets cached, so a formatting-only difference cannot fake a change —
     * but it does mean "changed" means *byte-identical payload*, not "same
     * transactions re-serialized".
     */
    suspend fun monthWithChange(year: Int, month: Int, force: Boolean = false): MonthResult =
        withContext(Dispatchers.IO) { fetchMonthResult(year, month, force) }

    private suspend fun fetchMonthResult(year: Int, month: Int, force: Boolean): MonthResult =
        withContext(Dispatchers.IO) {
            val key = "$year-$month"
            // Serverless: the mirror is the truth — read it (empty month =
            // empty list, never a network error), no fetch to share.
            if (isLocalScope()) {
                val list = mirror.readMonth(scopeKey, key) ?: emptyList()
                monthCache[key] = list
                return@withContext MonthResult(list, changed = false)
            }
            if (!force) monthCache[key]?.let {
                // A cached month is not a change: nothing was fetched.
                return@withContext MonthResult(it, changed = false)
            }
            if (!force) {
                val stored = mirror.readMonth(scopeKey, key)
                if (stored != null) forgetLegacyMonth(key)
                (stored ?: importLegacyMonth(key))?.let { monthCache[key] = it }
            }
            // One in-flight fetch per month, shared by every caller.
            //
            // The background warm-up and a screen can ask for the same month at
            // the same time — tapping a tab while the warm-up is running used to
            // fire a *second* identical /by_month.json (with_pictures, a whole
            // month) and leave the user waiting on a duplicate download.
            val existing = monthInFlight[key]
            if (existing != null) {
                // Joiners get the full result incl. detail (deadline batch):
                // the starter-only delivery silently swallowed "New
                // changes" whenever a warm-up/loader fetch won the race.
                return@withContext existing.await()
            }
            val job: Deferred<MonthResult> = coroutineScope { async { fetchMonth(key, year, month) } }
            monthInFlight[key] = job
            try {
                job.await()
            } finally {
                monthInFlight.remove(key, job)
            }
        }


    /**
     * A month as data classes, minus the volatile part of picture URLs and
     * minus presentation-only fields (0.90.19).
     *
     * The picture endpoint authenticates with a `token=` query parameter that
     * the server re-derives on every response, so `originalUrl`/`url` change
     * even when nothing else did. Category/account colors and icons are the
     * same kind of change: recoloring a category would otherwise mark every
     * transaction in it "changed". Equality and the diff detail are the only
     * consumers of this projection — stored and displayed values keep their
     * real tokens/colors. Names stay in: a rename visibly relabels rows.
     */
    /** One row in [comparable] projection — the offline-queue conflict compare (0.92.21). */
    internal fun comparableOne(tx: Tx): Tx =
        tx.copy(
                categoryColor = null,
                categoryIconId = null,
                categoryIconType = 0,
                categoryIconUrl = null,
                accountColor = null,
                accountIconId = null,
                accountIconType = 0,
                accountIconUrl = null,
                destinationAccountColor = null,
                destinationAccountIconId = null,
                destinationAccountIconType = 0,
                destinationAccountIconUrl = null,
                pictures = tx.pictures.map { pic ->
                    pic.copy(
                        originalUrl = stripPictureToken(pic.originalUrl),
                        url = stripPictureToken(pic.url),
                    )
                },
            )

    private fun comparable(list: List<Tx>): List<Tx> =
        list.map { comparableOne(it) }.sortedBy { it.id }

    /** "+2 added · 1 changed · −1 removed" from two [comparable] lists, or "" on first load. */
    private fun monthDiffDetail(prev: List<Tx>?, next: List<Tx>): String {
        if (prev == null) return ""
        val prevById = prev.associateBy { it.id }
        val nextById = next.associateBy { it.id }
        val added = nextById.keys.count { it !in prevById }
        val removed = prevById.keys.count { it !in nextById }
        val changed = nextById.keys.count { id -> id in prevById && prevById[id] != nextById[id] }
        return buildList {
            if (added > 0) add("+$added added")
            if (changed > 0) add("$changed changed")
            if (removed > 0) add("−$removed removed")
        }.joinToString(" · ")
    }

    /** One month from the network, writing through to memory and disk. */
    private suspend fun fetchMonth(key: String, year: Int, month: Int): MonthResult = withContext(Dispatchers.IO) {
        try {
            // What this month held *before* the fetch — computed up front so
            // the odometer can be told a change is coming (0.90.24, see
            // accounts()). The mirror is the durable copy, so a memory-cache
            // miss after a tab switch does not read as "everything changed".
            val previous = monthCache[key] ?: mirror.readMonth(scopeKey, key)
            if (previous != null) AmountMotion.expectChange()
            val json = api.transactionsByMonth(year, month, trim = false)
            val pendingDeleteIds = pendingDeletes.keys.toSet()
            val list = io.github.osamaxz0.ezbooknative.core.Perf.timed(
                tag = "perf",
                name = "parseTransactions ${json.toString().length} chars",
                warnAboveMs = 8,
            ) { parseTransactions(json) }
                // Unsynced rows must survive a server refresh: without this the
                // fetch replaced the mirror month with the server's list, the
                // queued row vanished (until a cold start re-read it) and the
                // diff reported it as "-1 removed".
                .let { queueEngine.overlayPending(key, it) }
                // A soft-deleted row is still on the server until the undo window
                // commits; keep it hidden so refresh can't resurrect it mid-undo.
                .let { rows -> if (pendingDeleteIds.isEmpty()) rows else rows.filter { it.id !in pendingDeleteIds } }
            monthCache[key] = list
            mirror.writeMonth(scopeKey, key, list)
            // The mirror now owns this month; the pre-0.87 blob beside it is dead
            // weight (and the reason a freshly installed build kept ~1 MB of
            // month JSON in prefs).
            forgetLegacyMonth(key)
            lastError = null
            fromCache = false
            // `Tx` is a data class, so this compares every field — ids, amounts,
            // comments, tags, pictures — not just the count. Picture URLs are
            // the one field the server rewrites on every response (a fresh
            // `token=`), so the comparison runs on a projection that pins that
            // query value — otherwise a month holding any picture reports
            // "changed" on every pull.
            val prevComparable = previous?.let { comparable(it) }
            val newComparable = comparable(list)
            val changed = prevComparable == null || prevComparable != newComparable
            val detail = monthDiffDetail(prevComparable, newComparable)
            if (reconnectArmed && detail.isNotBlank()) {
                reconnectDetails[key] = detail
            }
            MonthResult(list, changed = changed, detail = detail)
        } catch (e: Throwable) {
            // A tab switch cancels the loading coroutine; that must never be
            // recorded as a network error — the repo outlives the screen and a
            // stranded lastError would surface on the next visit.
            if (e is CancellationException) throw e
            val list = mirror.readMonth(scopeKey, key) ?: throw e
            monthCache[key] = list
            lastError = FriendlyError.of(e)
            fromCache = true
            MonthResult(list, changed = false, detail = "")
        }
    }

    /**
     * Memory first, then disk. Screens call this synchronously on the first
     * frame, which is what stops the net-asset card rendering 0.00 on a cold
     * start while the network call is still in flight.
     *
     * Deliberately does NOT seed [accountsCache] from disk (0.92.13): this
     * runs during composition (Overview's initial state), so seeding here
     * poisoned the cache after a write nulled it while Home was disposed —
     * the loader's `accounts(force = false)` then early-returned the stale
     * disk list and never fetched, leaving Home balances stale after a
     * Details delete until a manual pull. [accounts] seeds its own local
     * copy for currency purposes and only caches on a successful fetch.
     */
    fun cachedAccounts(): List<Account>? {
        syncAccountsRevision()
        return accountsCache ?: cachedAccountsFromDisk()
    }

    /**
     * True when a month can be painted without the network — memory *or* disk.
     *
     * `cachedMonth()` is memory-only, so on a cold start it reports null even
     * though the month is on disk and about to be painted. Screens that used it
     * to decide "am I showing saved data?" therefore answered *no* while showing
     * saved data, and fell through to printing the raw network exception.
     */
    fun hasCachedMonth(year: Int, month: Int): Boolean =
        monthCache["$year-$month"] != null || mirror.hasMonth(scopeKey, "$year-$month")
    fun cachedMonth(year: Int, month: Int): List<Tx>? = monthCache["$year-$month"]

    /**
     * Memory first, then disk — the same disk read `month()` performs, exposed so
     * a screen can paint a previously-saved month on its very first frame.
     *
     * Without this, the first switch to a tab that had never been opened painted
     * nothing until the network answered, even though the month was on disk.
     */
    fun monthOrDisk(year: Int, month: Int): List<Tx>? {
        val key = "$year-$month"
        monthCache[key]?.let { return it }
        // This runs during composition, so it must not block a frame. It used to
        // parse the whole month's JSON here (up to ~1 s, four times per tab
        // entry). An indexed read of a month's rows is sub-millisecond; the
        // legacy prefs blob is imported at most once and is logged if it is
        // slow, so a regression cannot hide.
        return io.github.osamaxz0.ezbooknative.core.Perf.timed(
            tag = "perf",
            name = "repo.monthOrDisk sql read $key",
            warnAboveMs = 6,
        ) {
            val stored = mirror.readMonth(scopeKey, key)
            if (stored != null) forgetLegacyMonth(key)
            (stored ?: importLegacyMonth(key))?.also { monthCache[key] = it }
        }
    }

    /**
     * Drops the pre-0.87 account-list blob once the mirror has answered.
     *
     * Read-through import alone was not enough: a value the mirror already held
     * (fetched by this version) never entered the import path, so the old JSON
     * stayed in `ebk_cache` forever — the exact memory the swap was supposed to
     * reclaim. Observed right after 0.87.0 was installed: the account blob and
     * the `2026-10/11/12` month blobs still sat beside a fully populated mirror.
     */
    private fun forgetLegacyAccounts() {
        val stored = scoped("accounts")
        if (prefs.contains(stored)) prefs.edit().remove(stored).apply()
    }

    /** Same as [forgetLegacyAccounts], per month. */
    private fun forgetLegacyMonth(key: String) {
        val stored = scoped("tx_$key")
        if (prefs.contains(stored)) {
            prefs.edit().remove(stored).remove(scoped("tx_${key}_at")).apply()
        }
    }

    /**
     * Imports a month from the `SharedPreferences` blob this cache used to use,
     * then deletes the key.
     *
     * Read-through on purpose: the upgrade must not cost an offline user their
     * cached months, and doing it per month keeps the one-off cost on the screen
     * that was going to read that month anyway instead of a startup sweep.
     */
    private fun importLegacyMonth(key: String): List<Tx>? {
        val raw = prefs.getString(scoped("tx_$key"), null) ?: return null
        val list = runCatching { parseTransactions(JSONObject(raw)) }.getOrNull() ?: return null
        runCatching {
            mirror.writeMonth(scopeKey, key, list, at = prefs.getLong(scoped("tx_${key}_at"), 0L))
            prefs.edit().remove(scoped("tx_$key")).remove(scoped("tx_${key}_at")).apply()
        }
        return list
    }

    /**
     * Memory-only read, for use during composition.
     *
     * Never touches disk, so it cannot block a frame. Screens use this to paint
     * the first frame and ask for [monthOrDisk] later from a coroutine.
     */
    fun monthFromMemory(year: Int, month: Int): List<Tx>? = monthCache["$year-$month"]
    /**
     * Memory, then the on-disk mirror meta (0.92.21): an offline cold start
     * must still be able to save a queued create, which needs a category
     * list. Disk hits seed memory. Icon URLs are never persisted (they embed
     * the sign-in token) — rebuilt here like everywhere else.
     */
    fun cachedCategories(type: Int): List<CatItem>? {
        syncConfigRevision()
        categoryCache[type]?.let { return it }
        val raw = runCatching { mirror.getMeta(scopeKey, "cats_$type") }.getOrNull() ?: return null
        val list = runCatching {
            val arr = org.json.JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val iconId = o.optString("iconId").ifBlank { null }
                val iconType = o.optInt("iconType", 0)
                val pIconId = o.optString("parentIconId").ifBlank { null }
                val pIconType = o.optInt("parentIconType", 0)
                CatItem(
                    id = o.optLong("id"),
                    name = o.optString("name"),
                    parent = o.optString("parent").ifBlank { null },
                    color = o.optString("color").ifBlank { null },
                    iconId = iconId,
                    iconType = iconType,
                    iconUrl = if (iconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(iconId) else null,
                    parentIconId = pIconId,
                    parentIconType = pIconType,
                    parentIconUrl = if (pIconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(pIconId) else null,
                    parentColor = o.optString("parentColor").ifBlank { null },
                )
            }
        }.getOrNull() ?: return null
        categoryCache[type] = list
        return list
    }

    /** True when the month was fetched longer ago than [staleAfterMs]. */
    fun monthIsStale(year: Int, month: Int): Boolean {
        val key = "$year-$month"
        val at = mirror.monthFetchedAt(scopeKey, key)
            .takeIf { it != 0L }
            ?: prefs.getLong(scoped("tx_${key}_at"), 0L)
        return System.currentTimeMillis() - at > staleAfterMs
    }

    /**
     * Startup sync (0.90.22): refresh what the mirror holds that has gone
     * stale — the account list and every cached month — reporting
     * phase-labelled progress ("Syncing accounts…", then "Syncing months
     * n/N…", 0.90.26) so the caller can show it in the chip slot. Cold-start
     * screens already fetch the current month + accounts
     * themselves, so by the time this runs those stamps are fresh and drop
     * out; what's left is the rest of the mirror, which previously stayed
     * stale until each month was visited.
     *
     * Sequential on purpose (whole months against the tunnel origin), and
     * silent per item: a failure keeps the mirror's last good copy and the
     * open screen shows its own error state. Offline it doesn't start —
     * and stops between items if the validated network drops — instead of
     * burning a timeout per month; the reconnect resync covers the visible
     * tab, and the rest catches up next cold start.
     */
    suspend fun startupSync(onProgress: (String) -> Unit) =
        withContext(Dispatchers.IO) {
            // Serverless: nothing to sync with — and the queue engine /
            // category prefetch below must never run against a local scope.
            if (isLocalScope()) return@withContext
            if (!NetState.validated) return@withContext
            // Queued offline writes push first (0.92.21), so the stale-month
            // fetches below see the server truth including what we just sent.
            // Runs even when nothing is stale (the early return below).
            runCatching { syncPending() }
            // Picker configuration follows the server alongside the months:
            // refresh accounts, all three category lists and tags every
            // online startup. Failures keep the previous persisted cache.
            resyncConfigLists()
            val now = System.currentTimeMillis()
            val staleMonths = mirror.storedMonths(scopeKey)
                .filterValues { at -> at == 0L || now - at > staleAfterMs }
                .keys
                .mapNotNull { ym ->
                    val parts = ym.split("-")
                    val y = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                    val m = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                    y to m
                }
                .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
            // Accounts with no cached copy are Home loader's job (it fetches
            // them unconditionally on a cold cache); counting them here too
            // would double the request.
            val accountsAt = mirror.accountsFetchedAt(scopeKey)
            val includeAccounts = (accountsAt == 0L || now - accountsAt > staleAfterMs) &&
                mirror.readAccounts(scopeKey) != null
            if (!includeAccounts && staleMonths.isEmpty()) return@withContext
            if (includeAccounts) {
                onProgress("Syncing accounts\u2026")
                try {
                    accounts(force = true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Keep the stored list; Home shows its own error state.
                }
            }
            var doneMonths = 0
            for ((y, m) in staleMonths) {
                if (!NetState.validated) break
                doneMonths++
                onProgress(
                    if (staleMonths.size > 1) {
                        "Syncing months $doneMonths/${staleMonths.size}\u2026"
                    } else {
                        "Syncing months\u2026"
                    }
                )
                try {
                    month(y, m, force = true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // fetchMonth already falls back to the stored month when
                    // it has one; a rethrow here means nothing stored to keep.
                }
            }
        }

    /**
     * Force-refreshes the account list from the server after an online edit or
     * reconnect. Failures keep the previous mirror copy so offline saves still
     * have a usable picker.
     */
    suspend fun resyncAccounts() {
        if (isLocalScope() || !NetState.validated) return
        try {
            accounts(force = true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }

    /**
     * Force-refreshes all three category picker lists and tags from the server
     * after an online category/tag edit or reconnect. Per-list failures keep
     * the previous persisted cache; offline queued transactions stay usable.
     */
    suspend fun resyncCategoriesAndTags() {
        if (isLocalScope() || !NetState.validated) return
        for (type in listOf(2, 3, 4)) {
            if (!NetState.validated) break
            try {
                categories(type, force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        if (!NetState.validated) return
        try {
            tags(force = true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }

    /** Refreshes every picker configuration list (accounts, categories, tags). */
    suspend fun resyncConfigLists() {
        if (isLocalScope() || !NetState.validated) return
        resyncAccounts()
        resyncCategoriesAndTags()
    }

    /**
     * Categories for a transaction type, from memory first.
     *
     * `cache_only` lets a caller paint the picker synchronously from whatever is
     * already known (possibly nothing, on a genuinely cold start) and then ask
     * again with `force` to pick up changes made on the server.
     */
    suspend fun categories(type: Int, force: Boolean = false): List<CatItem> = withContext(Dispatchers.IO) {
        syncConfigRevision()
        // Serverless: the authoritative tree is local meta (see
        // localCategories); `force` is moot — local reads are always fresh.
        if (isLocalScope()) return@withContext localCategories(serverCatTypeForTxType(type))
        val key = serverCatTypeForTxType(type)
        if (!force) categoryCache[type]?.let { return@withContext it }
        val list = parseCategories(api.categories(key, -1L), key)
        categoryCache[type] = list
        persistFlattenedCategories(type, list)
        list
    }

    /**
     * Writes the flattened picker cache (`cats_<txType>` meta) for a
     * category list — the exact shape `cachedCategories` reads back
     * (icon URLs excluded). Shared by the server fetch above and every
     * local category write, so both stay byte-identical.
     */
    private fun persistFlattenedCategories(type: Int, list: List<CatItem>) {
        // Persist for offline cold starts (0.92.21) — icon URLs excluded.
        runCatching {
            val arr = org.json.JSONArray()
            list.forEach { c ->
                arr.put(
                    org.json.JSONObject()
                        .put("id", c.id).put("name", c.name)
                        .put("parent", c.parent ?: "")
                        .put("color", c.color ?: "")
                        .put("iconId", c.iconId ?: "").put("iconType", c.iconType)
                        .put("parentIconId", c.parentIconId ?: "").put("parentIconType", c.parentIconType)
                        .put("parentColor", c.parentColor ?: ""),
                )
            }
            mirror.putMeta(scopeKey, "cats_$type", arr.toString())
        }
    }

    /**
     * Cached tag list, memory then mirror meta — the categories pattern:
     * an offline cold start must still show the picker populated (and an
     * edit's selected chips visible). Disk hits seed memory.
     */
    fun cachedTags(): List<TagItem>? {
        syncConfigRevision()
        tagsCache?.let { return it }
        val raw = runCatching { mirror.getMeta(scopeKey, "tags") }.getOrNull() ?: return null
        val list = runCatching {
            val arr = org.json.JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TagItem(o.optLong("id"), o.optString("name"), o.optBoolean("hidden", false))
            }
        }.getOrNull() ?: return null
        tagsCache = list
        return list
    }

    suspend fun tags(force: Boolean = false): List<TagItem> = withContext(Dispatchers.IO) {
        syncConfigRevision()
        // Serverless: tags live in local meta (`tags_manage`/`tags`).
        if (isLocalScope()) return@withContext localTags()
        if (!force) tagsCache?.let { return@withContext it }
        val arr = api.tags()
        val list = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            TagItem(o.idLong(), o.optString("name"), o.optBoolean("hidden", false))
        }
        tagsCache = list
        persistTags(list)
        list
    }

    private fun persistTags(list: List<TagItem>) {
        runCatching {
            val arr = org.json.JSONArray()
            list.forEach { tg ->
                arr.put(
                    org.json.JSONObject()
                        .put("id", tg.id).put("name", tg.name).put("hidden", tg.hidden),
                )
            }
            mirror.putMeta(scopeKey, "tags", arr.toString())
        }
    }

    /** Fold a just-created tag into the cache so the next sheet sees it offline. */
    fun cacheTagItem(item: TagItem) {
        val cur = (tagsCache ?: cachedTags())?.toMutableList() ?: mutableListOf()
        if (cur.none { it.id == item.id }) {
            cur += item
            tagsCache = cur
            persistTags(cur)
        }
    }

    private fun parseCategories(c: JSONObject, key: Int): List<CatItem> {
        val root = c.optJSONObject("result") ?: return emptyList()
        return parseCategoryRoot(root, key)
    }

    /**
     * [parseCategories] over an already-unwrapped `result` root — the
     * shape stored in `cats_manage_<serverType>` meta, which is exactly
     * what the server's result object holds. Local category reads and
     * the flattened-cache rebuild share this with the server fetch so
     * picker flattening (hidden filtering, parents-with-subs as group
     * headers) can never drift between modes.
     */
    private fun parseCategoryRoot(root: JSONObject, key: Int): List<CatItem> {
        val list = mutableListOf<CatItem>()
        val arr2 = root.optJSONArray(key.toString()) ?: return emptyList()
        // ServerIcon resolves system glyphs from the category id, so every level
        // must carry its icon fields, not just the color.
        fun readIcon(o: JSONObject, id: String?): Triple<String?, Int, String?> {
            val t = o.optInt("iconType", 0)
            return Triple(id, t, if (t == ICON_TYPE_USER_CUSTOM) api.iconUrl(id) else null)
        }
        for (i in 0 until arr2.length()) {
            val c0 = arr2.getJSONObject(i)
            val (pIcon, pType, pUrl) = readIcon(c0, c0.optString("icon").ifBlank { null })
            val subs = c0.optJSONArray("subCategories")
            val hasSubs = subs != null && subs.length() > 0
            // Parents that have subcategories are group headers in the picker,
            // not selectable rows; only leaves can be picked. Hidden entries are
            // filtered exactly like the web UI.
            val c0Hidden = c0.optBoolean("hidden", false)
            val visible = mutableListOf<CatItem>()
            if (hasSubs) for (j in 0 until subs.length()) {
                val s = subs.getJSONObject(j)
                if (s.optBoolean("hidden", false)) continue
                val (icon, itype, iurl) = readIcon(s, s.optString("icon").ifBlank { null })
                visible.add(
                    CatItem(
                        s.idLong(), s.getString("name"), c0.getString("name"),
                        s.optString("color").ifBlank { null }, icon, itype, iurl, pIcon, pType, pUrl,
                        c0.optString("color").ifBlank { null },
                    ),
                )
            }
            when {
                hasSubs && visible.isNotEmpty() -> list.addAll(visible)
                !hasSubs && !c0Hidden ->
                    list.add(
                        CatItem(
                            c0.idLong(), c0.getString("name"), null,
                            c0.optString("color").ifBlank { null }, pIcon, pType, pUrl,
                        ),
                    )
            }
        }
        return list
    }

    /**
     * Drop everything after a write so every tab sees the change.
     *
     * The **on-disk** account list is deliberately kept: `invalidate()` is
     * followed by a refresh, and if that refresh fails the screens would fall
     * back to a cache that has just been emptied — the 0.00 bug, reintroduced by
     * its own fix. The stale copy is only replaced by the next successful fetch.
     */
    fun invalidate() {
        AmountMotion.expectChange()
        accountsCache = null
        monthCache.clear()
        // Categories are configuration, not ledger data: a transaction or
        // account write cannot change them, and dropping them just re-fetches
        // on the next sheet open.
    }

    fun invalidateCategories() {
        categoryCache.clear()
        tagsCache = null
    }

    /**
     * Cross-instance invalidation (0.109.2): Manage bumps LedgerBus.configRevision
     * after a category/tag write; every repo instance (AppRoot's and QuickAdd's
     * own copy) drops its memory caches so the open pickers reload. The
     * persisted flattened cache (`cats_*` / `tags`) is kept: offline queued
     * saves still need it, and online edits/reconnects overwrite it from server
     * truth via [resyncCategoriesAndTags].
     */
    private fun syncConfigRevision() {
        val rev = io.github.osamaxz0.ezbooknative.core.LedgerBus.configRevision
        if (configSeenRevision == rev) return
        configSeenRevision = rev
        categoryCache.clear()
        tagsCache = null
    }

    /** Drops the memory account list after an account write (0.109.2). */
    private fun syncAccountsRevision() {
        val rev = io.github.osamaxz0.ezbooknative.core.LedgerBus.accountsRevision
        if (accountsSeenRevision == rev) return
        accountsSeenRevision = rev
        accountsCache = null
    }

    fun invalidateMonth(year: Int, month: Int) {
        val key = "$year-$month"
        monthCache.remove(key)
        // A deleted transaction moves account balances, so the cached account
        // list is as stale as the month. `cachedAccounts()` still falls back to
        // the on-disk copy, so nulling this cannot reintroduce the 0.00 flash
        // while the forced refetch is in flight.
        accountsCache = null
        // The stored month is deliberately KEPT. Screens observe the mirror
        // (`monthFlow`), so clearing the rows here blanked every open list
        // until the forced refetch landed — a worse flash than the one this
        // used to prevent. The refetch replaces the month atomically, and a
        // failed refetch leaves the last good month on screen with the error
        // chip, which is what the screens showed before the swap too.
    }

    private fun parseAccounts(arr: JSONArray, parentId: Long?, parentName: String?, out: MutableList<Account>) {
        for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            val name = a.optString("name", "Account")
            val cur = a.optString("currency", "")
            val id = a.optString("id", "0").toLongOrNull() ?: 0L
            val iconId = a.optString("icon").ifBlank { null }
            val iconType = a.optInt("iconType", 0)
            out.add(
                Account(
                    id = id,
                    name = name,
                    currency = cur,
                    balanceMinor = a.optString("balance", "0").toLongOrNull() ?: 0L,
                    isAsset = a.optBoolean("isAsset", false),
                    isLiability = a.optBoolean("isLiability", false),
                    hidden = a.optBoolean("hidden", false),
                    parentName = parentName,
                    parentId = parentId,
                    category = a.optInt("category", 0),
                    comment = a.optString("comment").ifBlank { null },
                    type = a.optInt("type", 1),
                    color = a.optString("color").ifBlank { null },
                    iconId = iconId,
                    iconType = iconType,
                    iconUrl = if (iconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(iconId) else null,
                )
            )
            a.optJSONArray("subAccounts")?.let { parseAccounts(it, id, name, out) }
        }
    }

    private fun parseTransactions(j: JSONObject): List<Tx> {
        val items = j.optJSONObject("result")?.optJSONArray("items") ?: return emptyList()
        // Picture URLs authenticate with the account's sign-in token (the only
        // token there is since 0.21), resolved once per response so cached JSON
        // picks up a refreshed token.
        val signInToken = store.token
        val out = ArrayList<Tx>(items.length())
        for (i in 0 until items.length()) {
            out.add(parseTx(items.optJSONObject(i) ?: continue, signInToken))
        }
        // Same order the mirror's queries produce (`time DESC,
        // timeSequenceId DESC, id DESC`, 0.90.22), so a freshly fetched month
        // and the same month read back from disk cannot disagree — `time` is
        // only second-resolution, and the list drawing one order then the
        // other is the row-shuffle A6 saw. The seq is the server's real key
        // (time in ms + sub-second counter); id stays as the fallback for
        // rows whose seq a flat response didn't carry.
        return out.sortedWith(
            compareByDescending<Tx> { it.time }
                .thenByDescending { it.timeSequenceId }
                .thenByDescending { it.id }
        )
    }

    /**
     * One `TransactionInfoResponse` → [Tx].
     *
     * Split out for the single-row path: `add` / `modify` answer with the same
     * shape a month fetch uses, so the row the optimistic write stores is read
     * by exactly the code the list would have used. Nothing is synthesized
     * locally — ids, names, colours and amounts are the server's.
     */
    internal fun parseTx(t: JSONObject, signInToken: String?): Tx {
        val cat = t.optJSONObject("category")
        val acc = t.optJSONObject("sourceAccount")
        val dst = t.optJSONObject("destinationAccount")
        val catIconId = cat?.optString("icon")?.ifBlank { null }
        val catIconType = cat?.optInt("iconType", 0) ?: 0
        val accIconId = acc?.optString("icon")?.ifBlank { null }
        val accIconType = acc?.optInt("iconType", 0) ?: 0
        val dstIconId = dst?.optString("icon")?.ifBlank { null }
        val dstIconType = dst?.optInt("iconType", 0) ?: 0
        // The server omits geoLocation entirely for transactions without a
        // fix, so a missing object means "no location", not 0,0.
        val geo = t.optJSONObject("geoLocation")
        val latitude = geo?.optDouble("latitude", Double.NaN)?.takeUnless { it.isNaN() }
        val longitude = geo?.optDouble("longitude", Double.NaN)?.takeUnless { it.isNaN() }
        val tags = t.optJSONArray("tags")?.let { arr ->
            buildList {
                for (k in 0 until arr.length()) {
                    val tag = arr.optJSONObject(k) ?: continue
                    val tagName = tag.optString("name")
                    if (tagName.isBlank()) continue
                    add(TxTag(tag.optString("id", "0").toLongOrNull() ?: 0L, tagName, tag.optBoolean("hidden", false)))
                }
            }
        } ?: emptyList()
        val pictures = t.optJSONArray("pictures")?.let { arr ->
            buildList {
                for (k in 0 until arr.length()) {
                    val picture = arr.optJSONObject(k) ?: continue
                    val id = picture.optString("pictureId", "0").toLongOrNull() ?: continue
                    val originalUrl = picture.optString("originalUrl").trim()
                    val url = api.pictureUrl(originalUrl, signInToken) ?: continue
                    add(TxPicture(id, originalUrl, url))
                }
            }
        } ?: emptyList()
        return Tx(
            id = t.optString("id", "0").toLongOrNull() ?: 0L,
            // A raw 5 (transfer-in DB row) normalizes to the transfer type the
            type = t.optInt("type", Tx.TYPE_EXPENSE),
            time = t.optLong("time", 0L),
            timeSequenceId = t.optString("timeSequenceId", "0").toLongOrNull() ?: 0L,
            utcOffset = t.optInt("utcOffset", 0),
            sourceAmount = t.optLong("sourceAmount", 0L),
            destinationAmount = if (t.has("destinationAmount") && !t.isNull("destinationAmount")) {
                t.optLong("destinationAmount", 0L)
            } else null,
            categoryId = t.optString("categoryId", "").toLongOrNull(),
            categoryName = cat?.optString("name")?.ifBlank { null },
            categoryColor = cat?.optString("color")?.ifBlank { null },
            categoryIconId = catIconId,
            categoryIconType = catIconType,
            categoryIconUrl = if (catIconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(catIconId) else null,
            accountName = acc?.optString("name")?.ifBlank { null },
            accountColor = acc?.optString("color")?.ifBlank { null },
            accountIconId = accIconId,
            accountIconType = accIconType,
            accountIconUrl = if (accIconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(accIconId) else null,
            destinationAccountName = dst?.optString("name")?.ifBlank { null },
            destinationAccountColor = dst?.optString("color")?.ifBlank { null },
            destinationAccountIconId = dstIconId,
            destinationAccountIconType = dstIconType,
            destinationAccountIconUrl = if (dstIconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(dstIconId) else null,
            comment = t.optString("comment", ""),
            editable = t.optBoolean("editable", true),
            latitude = latitude,
            longitude = longitude,
            tags = tags,
            pictures = pictures,
            sourceAccountId = acc?.optString("id")?.toLongOrNull()?.takeIf { it > 0 }
                ?: t.optString("sourceAccountId", "").toLongOrNull()?.takeIf { it > 0 },
            destinationAccountId = dst?.optString("id")?.toLongOrNull()?.takeIf { it > 0 }
                ?: t.optString("destinationAccountId", "").toLongOrNull()?.takeIf { it > 0 },
            // Per-side currencies (Tx.sourceCurrency): upstream v2.2.0
            // `TransactionInfoResponse` has NO top-level currency fields —
            // the codes live on the nested account objects
            // (`sourceAccount.currency`, `AccountInfoResponse.currency`),
            // which every fetch here receives untrimmed. Defensive
            // top-level spellings are read first in case a future server
            // adds them; all null-safe, unknown codes stay null.
            sourceCurrency = normalisedCode(t.optString("sourceCurrencyCode"))
                ?: normalisedCode(t.optString("sourceCurrency"))
                ?: normalisedCode(acc?.optString("currency")),
            destinationCurrency = normalisedCode(t.optString("destinationCurrencyCode"))
                ?: normalisedCode(t.optString("destinationCurrency"))
                ?: normalisedCode(dst?.optString("currency")),
        )
    }

    /**
     * Inventory of everything this repository's shared prefs file holds, plus
     * the in-memory category cache. Disk keys are scoped as
     * `"$scopeKey|$key"` where [scopeKey] itself may contain `|` (the
     * fallback path embeds `baseUrl|hashCode`), so the scope/key split is
     * taken from the LAST `|` — never a naive `split("|")`.
     */
    fun cacheInventory(): LedgerCacheInventory {
        val mirrorStats = mirror.inventory()
        // Whatever the storage swap has not imported yet still counts: a user
        // who never opens a cached month should not see a Storage figure that
        // ignores the data sitting in `ebk_cache`.
        var legacyMonths = 0
        var legacyAccounts = 0
        var legacyBytes = 0L
        var currencyScopes = 0
        var currencyBytes = 0L
        for ((key, value) in prefs.all) {
            val idx = key.lastIndexOf('|')
            if (idx < 0) continue
            val name = key.substring(idx + 1)
            val size = when (value) {
                is String -> value.length * 2L
                is Long -> 8L
                is Int -> 4L
                is Boolean -> 1L
                is Float -> 4L
                else -> 0L
            }
            when {
                name == "accounts" -> { legacyAccounts++; legacyBytes += size }
                name == "currency" -> { currencyScopes++; currencyBytes += size }
                name.startsWith("tx_") && !name.endsWith("_at") -> { legacyMonths++; legacyBytes += size }
                else -> Unit
            }
        }
        val categoryCount = categoryCache.values.sumOf { it.size }
        // Disk picture bytes (0.90.49): the avatar + transaction pictures
        // live outside the mirror, so without these the Total under-reports
        // by exactly what the picture caches hold (clear-cache already
        // deletes them, so the figure dropped after clearing but never
        // matched before).
        val pictureBytes = io.github.osamaxz0.ezbooknative.core.AvatarStore.totalBytes(ctx) +
            io.github.osamaxz0.ezbooknative.core.PictureStore.totalBytes(ctx)
        return LedgerCacheInventory(
            accountScopes = mirrorStats.accounts,
            accountBytes = 0L,
            monthCount = mirrorStats.months + legacyMonths,
            monthBytes = mirrorStats.bytes,
            currencyScopes = currencyScopes,
            currencyBytes = currencyBytes,
            categoryCount = categoryCount,
            totalBytes = mirrorStats.bytes + legacyBytes + currencyBytes + pictureBytes,
            dbBytes = mirrorStats.bytes,
            transactionCount = mirrorStats.transactions,
            legacyMonths = legacyMonths,
            legacyAccounts = legacyAccounts,
        )
    }
}

/** A month fetch plus whether it moved the data (see [LedgerRepo.monthWithChange]). */
data class MonthResult(val list: List<Tx>, val changed: Boolean, val detail: String = "")

data class LedgerCacheInventory(
    val accountScopes: Int,
    val accountBytes: Long,
    val monthCount: Int,
    val monthBytes: Long,
    val currencyScopes: Int,
    val currencyBytes: Long,
    val categoryCount: Int,
    val totalBytes: Long,
    /** SQLite mirror file (database + WAL/SHM), the bulk of the figure above. */
    val dbBytes: Long = 0L,
    val transactionCount: Int = 0,
    /** Months still sitting in the pre-0.87 `ebk_cache` blobs. */
    val legacyMonths: Int = 0,
    val legacyAccounts: Int = 0,
)

fun List<Tx>.incomeTotal(): Long = filter { it.isIncome }.sumOf { it.sourceAmount }
fun List<Tx>.expenseTotal(): Long = filter { it.isExpense }.sumOf { it.sourceAmount }

/**
 * Coverage of a picked range (0.91.4): which span months hold rows in the
 * mirror, and which were never opened on this device (the ones worth
 * naming — an opened-and-empty month contributes nothing either way).
 */
data class RangeCoverage(
    val cachedInRange: List<String>,
    val missingInRange: List<String>,
)

/**
 * A Range-row tap (0.92.0): Stats sends Details to this span + predicate.
 * `sideType` carries the card's tile filter (Income/Expenses) when one is
 * active, so the drilldown opens on the same side the user was viewing.
 */
data class DrillRequest(
    val fromSec: Long,
    val toSec: Long,
    val categoryId: Long? = null,
    val accountName: String? = null,
    val title: String,
    val sideType: Int? = null,
    /**
     * Multi-category drilldown (roadmap #6): several Range categories at
     * once. A null entry is the uncategorised group. When set it wins over
     * [categoryId]/[accountName]; the single-category fields stay for the
     * one-row tap path.
     */
    val categoryIds: List<Long?>? = null,
)

/**
 * Card side for a multi-category drilldown (roadmap #6): an explicit side
 * tile in Range wins (the single-category rule, 0.92.3); otherwise a
 * same-side selection locks to that side (side-locked card, pill hidden),
 * and a mixed income+expense selection opens on All WITH sub-figures.
 */
fun multiCategorySideType(hasIncome: Boolean, hasExpense: Boolean, explicitSide: Int?): Int? =
    explicitSide ?: when {
        hasIncome && hasExpense -> null
        hasIncome -> Tx.TYPE_INCOME
        hasExpense -> Tx.TYPE_EXPENSE
        else -> null
    }

fun List<Tx>.inRange(from: LocalDate, to: LocalDate): List<Tx> =
    filter { val d = it.local.toLocalDate(); d >= from && d <= to }

/**
 * Removes every cached month/account for every server/account. In-memory caches
 * are dropped by recreating the repository (switching connection or restarting).
 *
 * Both halves have to go: the prefs file still holds the currency code (and any
 * not-yet-imported legacy blob), and the mirror holds the months themselves —
 * clearing only prefs would leave most of the bytes on disk and the Storage
 * figure lying.
 *
 * **Serverless scoping:** `local:*` scopes are user data, not cache, and
 * are never deleted here — neither their mirror rows nor their scoped
 * `ebk_cache` keys (the ledger currency lives in both). Every other
 * scope goes, per-scope via the DAO (the old whole-file delete would
 * erase local ledgers sharing the file). `LedgerDb.closeAndDelete` is
 * therefore no longer used by this path.
 */
fun clearLedgerCaches(ctx: android.content.Context) {
    val prefs = ctx.getSharedPreferences("ebk_cache", android.content.Context.MODE_PRIVATE)
    val editor = prefs.edit()
    var changed = false
    for (key in prefs.all.keys) {
        val idx = key.lastIndexOf('|')
        val scope = if (idx >= 0) key.substring(0, idx) else ""
        if (!scope.startsWith("local:")) {
            editor.remove(key)
            changed = true
        }
    }
    if (changed) editor.apply()
    runCatching { LedgerMirror(ctx.applicationContext).clearNonLocalScopes() }
    // Reclaim the freed pages so the Storage figure actually drops (F16).
    runCatching { LedgerMirror(ctx.applicationContext).vacuum() }
}

// ── Serverless (local) ledger scope helpers ───────────────────────────────
// The local profile's scope is "local:<ledgerId>" (see LOCAL_PROFILE_ID /
// localScopeKey in Profiles.kt). These are the entry-point side of that
// contract — creation seeding and deletion wiping — kept as top-level
// functions next to clearLedgerCaches so neither TokenStore nor Settings
// needs a LedgerRepo instance. All three are blocking DB calls guarded to
// local scopes only; call from Dispatchers.IO. The `local_name`/`currency`
// meta keys are the ones the local repo reads for display name / currency.

/** Seeds `local_name`, `currency` and the upstream default category tree
 *  (`cats_manage_<serverType>` + flattened `cats_<txType>`) for a freshly
 *  created local ledger (presets: see [PresetCategories]). */
internal fun seedLocalLedgerMeta(
    ctx: android.content.Context,
    scope: String,
    name: String,
    currency: String,
) {
    if (!scope.startsWith("local:")) return
    runCatching {
        val mirror = LedgerMirror(ctx.applicationContext)
        mirror.putMeta(scope, "local_name", name)
        mirror.putMeta(scope, "currency", currency)
        PresetCategories.metaPairs().forEach { (key, value) ->
            mirror.putMeta(scope, key, value)
        }
    }
}

/** Updates only the `local_name` meta key (ledger rename). */
internal fun renameLocalLedgerMeta(ctx: android.content.Context, scope: String, name: String) {
    if (!scope.startsWith("local:")) return
    runCatching { LedgerMirror(ctx.applicationContext).putMeta(scope, "local_name", name) }
}

/**
 * Wipes every mirror row of one local scope (transactions, tags, pictures,
 * accounts and meta). Used when the local profile is deleted — the profile
 * deletion's own scope prune only drops scopes holding transactions or
 * accounts, so a metadata-only ledger would otherwise linger.
 */
internal fun clearLocalScope(ctx: android.content.Context, scope: String) {
    if (!scope.startsWith("local:")) return
    runCatching { LedgerMirror(ctx.applicationContext).clearScope(scope) }
}
