package io.github.osamaxz0.ezbooknative.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import io.github.osamaxz0.ezbooknative.core.ICON_TYPE_USER_CUSTOM
import io.github.osamaxz0.ezbooknative.data.db.AccountEntity
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb
import io.github.osamaxz0.ezbooknative.data.db.MetaEntity
import io.github.osamaxz0.ezbooknative.data.db.RangeAccountRow
import io.github.osamaxz0.ezbooknative.data.db.RangeCategoryRow
import io.github.osamaxz0.ezbooknative.data.db.RangeTotalsRow
import io.github.osamaxz0.ezbooknative.data.db.RangeTransferRow
import io.github.osamaxz0.ezbooknative.data.db.TxEntity
import io.github.osamaxz0.ezbooknative.data.db.TxPictureEntity
import io.github.osamaxz0.ezbooknative.data.db.TxTagEntity

/**
 * The local mirror's typed door: `Tx`/`Account` in, rows out, and back.
 *
 * `LedgerRepo` keeps its public surface (`month()`, `monthOrDisk()`,
 * `accounts()`, …) and delegates only the storage half here, so no screen had
 * to change when the cache moved out of `SharedPreferences`.
 *
 * Everything is scoped by `scope` (`"$profileId:$accountId"`, or the
 * `baseUrl|tokenHash` fallback) and the scope is always part of the query —
 * dropping it would serve one account's ledger to another.
 *
 * The two URL lambdas exist because neither kind of URL may be stored:
 * picture URLs carry an expiring `token=`, and icon URLs carry the sign-in
 * token too. Both are rebuilt on read from ids the rows do keep.
 */
class LedgerMirror(
    private val ctx: Context,
    private val iconUrl: (String?) -> String? = { null },
    private val pictureUrl: (String?) -> String? = { null },
) {

    private val dao get() = LedgerDb.get(ctx).dao()

    // ── months ──────────────────────────────────────────────────────────────

    /**
     * The stored month, or null when it was never fetched.
     *
     * A month that the server returned with zero transactions is stored as
     * *state* (the `month_at_` meta row) rather than as rows, so it reads back
     * as an empty list — not as a cache miss. Without that distinction an empty
     * month would look uncached on every visit and re-request on every frame
     * that asked.
     */
    fun readMonth(scope: String, ym: String): List<Tx>? {
        if (monthFetchedAt(scope, ym) == 0L && dao.monthCount(scope, ym) == 0) return null
        val tags = dao.monthTags(scope, ym).groupBy { it.txId }
        val pictures = dao.monthPictures(scope, ym).groupBy { it.txId }
        return dao.month(scope, ym).map { row ->
            row.toTx(tags[row.id].orEmpty(), pictures[row.id].orEmpty())
        }
    }

    fun hasMonth(scope: String, ym: String): Boolean =
        monthFetchedAt(scope, ym) != 0L || dao.monthCount(scope, ym) > 0

    /**
     * [readMonth] as a live stream.
     *
     * `TxEntity`'s parent key is `(scope, id)`, which `@Relation` cannot join
     * on (it takes one parent column), so the children are read per emission
     * through their own indexed queries — the scope filter stays explicit in
     * every join, the same rule the suspend path follows.
     *
     * An empty list is not distinguishable from "never fetched" here; callers
     * that need that distinction still use [hasMonth].
     */
    fun monthFlow(scope: String, ym: String): Flow<List<Tx>> =
        dao.monthFlow(scope, ym)
            .map { rows ->
                val tags = dao.monthTags(scope, ym).groupBy { it.txId }
                val pictures = dao.monthPictures(scope, ym).groupBy { it.txId }
                rows.map { row ->
                    row.toTx(tags[row.id].orEmpty(), pictures[row.id].orEmpty())
                }
            }
            .flowOn(Dispatchers.IO)

    /**
     * Cross-month search (phase 3, 0.91.0): every cached month's rows whose
     * comment / category / account / destination-account / tag names contain
     * [query], newest first. Served entirely from the mirror — a month that
     * was never opened is not in it and cannot be searched (the screen shows
     * the coverage). Children are read per emission through the same scoped
     * joins as [monthFlow]; the tag subquery stays four-part scoped.
     */
    fun searchFlow(scope: String, query: String): Flow<List<Tx>> {
        val q = query.trim()
        return dao.searchFlow(scope, q)
            .map { rows ->
                val tags = dao.searchTags(scope, q).groupBy { it.txId }
                val pictures = dao.searchPictures(scope, q).groupBy { it.txId }
                rows.map { row ->
                    row.toTx(tags[row.id].orEmpty(), pictures[row.id].orEmpty())
                }
            }
            .flowOn(Dispatchers.IO)
    }

    /**
     * Range totals (phase 3, 0.91.4): grand income/expense sums over an
     * epoch-seconds range, observed. Amounts stay in minor units for the
     * caller to format — the mirror knows nothing about currency scale.
     */
    fun rangeTotalsFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeTotalsRow>> =
        dao.rangeTotalsFlow(scope, fromSec, toSec).flowOn(Dispatchers.IO)

    /** [rangeTotalsFlow] grouped by account name. */
    fun rangeByAccountFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeAccountRow>> =
        dao.rangeByAccountFlow(scope, fromSec, toSec).flowOn(Dispatchers.IO)

    /** [rangeTotalsFlow] grouped by category (0.91.7), biggest first. */
    fun rangeByCategoryFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeCategoryRow>> =
        dao.rangeByCategoryFlow(scope, fromSec, toSec).flowOn(Dispatchers.IO)

    /**
     * Drilldown rows (0.92.0): transactions in [fromSec]..[toSec] for one
     * category (`catId >= 0`, or -2 = uncategorised) or one account
     * (`catId = -1`, `acct` matched on either side). Observed like
     * [searchFlow]; children per emission through the scoped joins.
     */
    fun rangeTxFlow(
        scope: String, fromSec: Long, toSec: Long, catId: Long, acct: String,
    ): Flow<List<Tx>> =
        dao.rangeTxFlow(scope, fromSec, toSec, catId, acct)
            .map { rows ->
                val tags = dao.rangeTxTags(scope, fromSec, toSec, catId, acct).groupBy { it.txId }
                val pictures = dao.rangeTxPictures(scope, fromSec, toSec, catId, acct).groupBy { it.txId }
                rows.map { row ->
                    row.toTx(tags[row.id].orEmpty(), pictures[row.id].orEmpty())
                }
            }
            .flowOn(Dispatchers.IO)

    /**
     * Multi-category drilldown rows (roadmap #6): [rangeTxFlow]'s span and
     * order with an `IN` predicate. [catIds] holds the non-null ids;
     * [includeUncategorised] adds the NULL-category group. An empty id list
     * with no uncategorised group matches nothing by construction, so it
     * short-circuits instead of emitting an empty SQL `IN ()`.
     */
    fun rangeTxFlowMulti(
        scope: String, fromSec: Long, toSec: Long, catIds: List<Long>, includeUncategorised: Boolean,
    ): Flow<List<Tx>> {
        if (catIds.isEmpty() && !includeUncategorised) return kotlinx.coroutines.flow.flowOf(emptyList())
        val uncat = if (includeUncategorised) 1 else 0
        return dao.rangeTxFlowMulti(scope, fromSec, toSec, catIds, uncat)
            .map { rows ->
                val tags = dao.rangeTxTagsMulti(scope, fromSec, toSec, catIds, uncat).groupBy { it.txId }
                val pictures = dao.rangeTxPicturesMulti(scope, fromSec, toSec, catIds, uncat).groupBy { it.txId }
                rows.map { row ->
                    row.toTx(tags[row.id].orEmpty(), pictures[row.id].orEmpty())
                }
            }
            .flowOn(Dispatchers.IO)
    }

    /** Per-account transfer nets over a range (0.92.0) — display only. */
    fun rangeTransfersFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeTransferRow>> =
        dao.rangeTransfersFlow(scope, fromSec, toSec).flowOn(Dispatchers.IO)

    /** Month buckets holding rows inside the range — the coverage half. */
    fun rangeMonthKeys(scope: String, fromSec: Long, toSec: Long): List<String> =
        dao.rangeMonthKeys(scope, fromSec, toSec)

    fun monthFetchedAt(scope: String, ym: String): Long =
        dao.meta(scope, monthKey(ym))?.toLongOrNull() ?: 0L

    /** Replaces one scope+month atomically and stamps the fetch time. */
    fun writeMonth(scope: String, ym: String, txs: List<Tx>, at: Long = System.currentTimeMillis()) {
        val txRows = txs.map { it.toEntity(scope, ym) }
        val tagRows = txs.flatMap { tx ->
            tx.tags.map { TxTagEntity(scope, tx.id, it.id, it.name, it.hidden) }
        }
        val pictureRows = txs.flatMap { tx ->
            tx.pictures.map {
                // Stored without the token: rebuilt on read from the live one.
                TxPictureEntity(scope, tx.id, it.id, stripPictureToken(it.originalUrl))
            }
        }
        dao.replaceMonth(scope, ym, txRows, tagRows, pictureRows)
        dao.putMeta(MetaEntity(scope, monthKey(ym), at.toString()))
    }

    /** Per-scope meta kv (categories disk cache, 0.92.21). Null when absent. */
    fun getMeta(scope: String, key: String): String? = dao.meta(scope, key)

    /** Writes one meta value. Dies with the cache on clear — by design below. */
    fun putMeta(scope: String, key: String, value: String) =
        dao.putMeta(MetaEntity(scope, key, value))

    /** Drops one meta key (flattened picker caches invalidated after an edit). */
    fun deleteMeta(scope: String, key: String) = dao.deleteMeta(scope, key)

    fun clearMonth(scope: String, ym: String) {
        dao.replaceMonth(scope, ym, emptyList(), emptyList(), emptyList())
        dao.deleteMeta(scope, monthKey(ym))
    }

    /**
     * Every transaction in [scope] across all months, with children —
     * the serverless balance-recompute input (`LedgerRepo.recomputeBalances`).
     * Ordering matches the month queries; order does not affect sums.
     */
    fun allTxs(scope: String): List<Tx> {
        val tags = dao.allScopeTags(scope).groupBy { it.txId }
        val pictures = dao.allScopePictures(scope).groupBy { it.txId }
        return dao.allTx(scope).map { row ->
            row.toTx(tags[row.id].orEmpty(), pictures[row.id].orEmpty())
        }
    }

    // ── one row (phase 4) ───────────────────────────────────────────────────

    /** One stored row with its children, or null when the mirror has none. */
    fun readTx(scope: String, id: Long): Tx? {
        val row = dao.oneTx(scope, id) ?: return null
        return row.toTx(dao.txTags(scope, id), dao.txPictures(scope, id))
    }

    /**
     * Writes one transaction — the optimistic path.
     *
     * The `month_at_` stamp is deliberately untouched: one row says nothing
     * about whether the rest of the month is fresh, and stamping it would make
     * a partial month look like a complete fetch to [hasMonth].
     */
    fun putTx(scope: String, ym: String, tx: Tx) {
        dao.upsertTx(
            scope = scope,
            row = tx.toEntity(scope, ym),
            tags = tx.tags.map { TxTagEntity(scope, tx.id, it.id, it.name, it.hidden) },
            pictures = tx.pictures.map {
                // Same rule as a month write: the token is never stored.
                TxPictureEntity(scope, tx.id, it.id, stripPictureToken(it.originalUrl))
            },
        )
    }

    /** Removes one row and its children. */
    fun removeTx(scope: String, id: Long) = dao.removeTx(scope, id)

    /** The month bucket a stored row sits in, or null when it is not stored. */
    fun txMonth(scope: String, id: Long): String? = dao.oneTx(scope, id)?.ym

    // ── accounts ────────────────────────────────────────────────────────────

    fun readAccounts(scope: String): List<Account>? {
        val rows = dao.accounts(scope)
        return if (rows.isEmpty()) null else rows.map { it.toAccount() }
    }

    /** [readAccounts] as a live stream; empty means "none stored". */
    fun accountsFlow(scope: String): Flow<List<Account>> =
        dao.accountsFlow(scope)
            .map { rows -> rows.map { it.toAccount() } }
            .flowOn(Dispatchers.IO)

    fun writeAccounts(scope: String, accounts: List<Account>, touchStamp: Boolean = true) {
        dao.replaceAccounts(scope, accounts.mapIndexed { index, a -> a.toEntity(scope, index) })
        // Freshness stamp (0.90.22): startup sync refreshes the account list
        // only when this is older than the repo's staleness window.
        // Optimistic patches (phase 4 rest) pass touchStamp=false: an
        // unconfirmed local write must not suppress the next real sync.
        if (touchStamp) {
            dao.putMeta(MetaEntity(scope, ACCOUNTS_KEY, System.currentTimeMillis().toString()))
        }
    }

    /** When the stored account list was fetched, or 0 if never stamped. */
    fun accountsFetchedAt(scope: String): Long =
        dao.meta(scope, ACCOUNTS_KEY)?.toLongOrNull() ?: 0L

    /**
     * Every month bucket this scope holds rows for, with its fetch stamp
     * (0 = rows without a stamp, e.g. written one row at a time).
     *
     * Stamp-only (empty) months are deliberately NOT included (0.90.40):
     * startup sync enumerating them refetched months the user opened once
     * and found empty (Aug/Sep 2026) on every launch — "Syncing months
     * X/5" for a 3-month account. An empty month needs no sync; if a
     * transaction ever lands there it arrives via its own write path or
     * the next time that month is opened.
     */
    fun storedMonths(scope: String): Map<String, Long> {
        val stamps = dao.monthStamps(scope).mapNotNull { row ->
            row.key.removePrefix("month_at_").let { ym ->
                ym to (row.value.toLongOrNull() ?: 0L)
            }
        }.toMap()
        return dao.monthKeys(scope).associateWith { stamps[it] ?: 0L }
    }

    // ── lifecycle ───────────────────────────────────────────────────────────

    fun clearScope(scope: String) = dao.deleteScope(scope)

    fun clearEverything() = dao.wipe()

    /**
     * Drops scopes that belong to no saved account.
     *
     * The old prefs cache needed the same prune (`TokenStore.pruneLedgerCaches`)
     * or a deleted server/account left its months behind forever. This is the
     * mirror half of that job.
     */
    fun pruneScopes(live: Set<String>) {
        val stored = (dao.scopesWithTx() + dao.scopesWithAccounts() + dao.scopesWithMeta()).toSet()
        // Serverless scopes are user data, never orphans: a `local:*` scope
        // is kept even if its profile row is (temporarily) absent from
        // [live], so a prune can never erase a local ledger.
        stored.forEach { if (it !in live && !it.startsWith("local:")) dao.deleteScope(it) }
    }

    /**
     * Deletes every **non-local** scope (Settings → Clear local cache).
     * `local:*` scopes — authoritative ledgers, not cache — are never
     * touched; see `clearLedgerCaches`.
     */
    fun clearNonLocalScopes() {
        val stored = (dao.scopesWithTx() + dao.scopesWithAccounts() + dao.scopesWithMeta()).toSet()
        stored.forEach { if (!it.startsWith("local:")) dao.deleteScope(it) }
    }

    /**
     * Reclaims the pages [clearNonLocalScopes] freed. SQLite keeps deleted
     * pages in the file, so without this "Total cached" barely moved after
     * Clear local cache even though the rows were gone (F16). Blocking IO:
     * call off the main thread.
     */
    fun vacuum() {
        runCatching {
            LedgerDb.get(ctx).openHelper.writableDatabase.execSQL("VACUUM")
        }
    }

    fun inventory(): MirrorInventory = MirrorInventory(
        months = dao.storedMonthCount(),
        transactions = dao.transactionCount(),
        accounts = dao.accountCount(),
        bytes = LedgerDb.sizeBytes(ctx),
    )

    // ── mapping ─────────────────────────────────────────────────────────────

    private fun monthKey(ym: String) = "month_at_$ym"

    private companion object {
        const val ACCOUNTS_KEY = "accounts_at"
    }

    private fun Tx.toEntity(scope: String, ym: String) = TxEntity(
        scope = scope,
        id = id,
        ym = ym,
        type = type,
        time = time,
        timeSequenceId = timeSequenceId,
        utcOffset = utcOffset,
        sourceAmount = sourceAmount,
        destinationAmount = destinationAmount,
        categoryId = categoryId,
        categoryName = categoryName,
        categoryColor = categoryColor,
        categoryIconId = categoryIconId,
        categoryIconType = categoryIconType,
        accountName = accountName,
        accountColor = accountColor,
        accountIconId = accountIconId,
        accountIconType = accountIconType,
        destinationAccountName = destinationAccountName,
        destinationAccountColor = destinationAccountColor,
        destinationAccountIconId = destinationAccountIconId,
        destinationAccountIconType = destinationAccountIconType,
        sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId,
        sourceCurrency = sourceCurrency,
        destinationCurrency = destinationCurrency,
        comment = comment,
        editable = editable,
        latitude = latitude,
        longitude = longitude,
    )

    private fun TxEntity.toTx(tags: List<TxTagEntity>, pictures: List<TxPictureEntity>) = Tx(
        id = id,
        // Stored rows are API-normalized on write; normalize again on read so
        // a stray raw transfer-in (5) can never reach a screen unmapped.
        type = type,
        time = time,
        timeSequenceId = timeSequenceId,
        utcOffset = utcOffset,
        sourceAmount = sourceAmount,
        destinationAmount = destinationAmount,
        categoryId = categoryId,
        categoryName = categoryName,
        categoryColor = categoryColor,
        categoryIconId = categoryIconId,
        categoryIconType = categoryIconType,
        categoryIconUrl = customIcon(categoryIconId, categoryIconType),
        accountName = accountName,
        accountColor = accountColor,
        accountIconId = accountIconId,
        accountIconType = accountIconType,
        accountIconUrl = customIcon(accountIconId, accountIconType),
        destinationAccountName = destinationAccountName,
        destinationAccountColor = destinationAccountColor,
        destinationAccountIconId = destinationAccountIconId,
        destinationAccountIconType = destinationAccountIconType,
        destinationAccountIconUrl = customIcon(destinationAccountIconId, destinationAccountIconType),
        sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId,
        sourceCurrency = sourceCurrency,
        destinationCurrency = destinationCurrency,
        comment = comment,
        editable = editable,
        latitude = latitude,
        longitude = longitude,
        tags = tags.map { TxTag(it.tagId, it.name, it.hidden) },
        // A stored URL that cannot be signed again is dropped rather than
        // handed to Coil as a broken link — same rule as the JSON parse path.
        pictures = pictures.mapNotNull { pic ->
            // Local pending-queue photos (0.92.21): originalUrl is the
            // absolute file path; served to Coil as file:// until the op
            // pushes and the row is remapped to the server picture.
            val url = if (pic.originalUrl.startsWith("/")) {
                "file://${pic.originalUrl}"
            } else {
                pictureUrl(pic.originalUrl)
            }
            url?.let { TxPicture(pic.pictureId, pic.originalUrl, it) }
        },
    )

    private fun customIcon(id: String?, type: Int): String? =
        if (type == ICON_TYPE_USER_CUSTOM) iconUrl(id) else null

    private fun Account.toEntity(scope: String, ord: Int) = AccountEntity(
        scope = scope,
        id = id,
        ord = ord,
        name = name,
        currency = currency,
        balanceMinor = balanceMinor,
        initialBalanceMinor = initialBalanceMinor,
        isAsset = isAsset,
        isLiability = isLiability,
        hidden = hidden,
        parentName = parentName,
        parentId = parentId,
        category = category,
        comment = comment,
        type = type,
        color = color,
        iconId = iconId,
        iconType = iconType,
    )

    private fun AccountEntity.toAccount() = Account(
        id = id,
        name = name,
        currency = currency,
        balanceMinor = balanceMinor,
        initialBalanceMinor = initialBalanceMinor,
        isAsset = isAsset,
        isLiability = isLiability,
        hidden = hidden,
        parentName = parentName,
        parentId = parentId,
        category = category,
        comment = comment,
        type = type,
        color = color,
        iconId = iconId,
        iconType = iconType,
        iconUrl = customIcon(iconId, iconType),
    )
}

/** What the mirror currently holds, for Settings → Storage. */
data class MirrorInventory(
    val months: Int,
    val transactions: Int,
    val accounts: Int,
    val bytes: Long,
)
