package io.github.osamaxz0.ezbooknative.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * All queries are scoped. `scope` is `"$profileId:$accountId"` (or the
 * `baseUrl|tokenHash` fallback), so one database can hold several servers or
 * users without leaking rows between them — the same rule the old
 * `SharedPreferences` cache used. A query without a scope filter would show
 * another account's data, which is exactly the bug class this table exists to
 * avoid.
 *
 * Methods are deliberately **not** `suspend`: the synchronous `monthOrDisk`
 * path paints a screen's first frame during composition, and Room's blocking
 * implementation is what makes that possible without touching a dozen
 * composables. The database is a small local cache (a few hundred rows) and
 * every read is indexed — [LedgerDb] enables `allowMainThreadQueries` on that
 * basis, and callers on IO keep using the same methods.
 */
@Dao
abstract class LedgerDao {

    // ── transactions ────────────────────────────────────────────────────────

    /**
     * `id DESC` is not decoration: `time` has one-second resolution, so rows
     * sharing a second were ordered arbitrarily and Room re-emits the month on
     * every write to `tx` — they reshuffled on refresh and on unrelated writes,
     * which the list drew as rows glitching over each other (A6). Since
     * 0.90.22 the server's `timeSequenceId` (transaction time in ms +
     * sub-second counter, verified against `by_month` on the demo account)
     * breaks same-second ties; `id DESC` remains only for rows a flat
     * response left with seq 0.
     */
    @Query("SELECT * FROM tx WHERE scope = :scope AND ym = :ym ORDER BY time DESC, timeSequenceId DESC, id DESC")
    abstract fun month(scope: String, ym: String): List<TxEntity>

    /**
     * The same rows as [month], observed. Room re-emits whenever the `tx`
     * table changes, so a write on one screen reaches every other screen
     * showing the same scope+month without a manual refetch.
     *
     * `tx_tag` / `tx_picture` have no flow of their own: their parents change
     * inside the same [replaceMonth] transaction, which invalidates this
     * query too, so one emission covers all three tables.
     */
    @Query("SELECT * FROM tx WHERE scope = :scope AND ym = :ym ORDER BY time DESC, timeSequenceId DESC, id DESC")
    abstract fun monthFlow(scope: String, ym: String): Flow<List<TxEntity>>

    /** Month buckets holding rows for the scope (startup-sync enumeration). */
    @Query("SELECT DISTINCT ym FROM tx WHERE scope = :scope")
    abstract fun monthKeys(scope: String): List<String>

    @Query("SELECT COUNT(*) FROM tx WHERE scope = :scope AND ym = :ym")
    abstract fun monthCount(scope: String, ym: String): Int

    /**
     * Every row in the scope, all months (serverless balance recompute +
     * category-reference checks). Server scopes never call this — their
     * balances are the server's, not a sum over cached months.
     */
    @Query("SELECT * FROM tx WHERE scope = :scope ORDER BY time DESC, timeSequenceId DESC, id DESC")
    abstract fun allTx(scope: String): List<TxEntity>

    /** Tag children of [allTx]'s rows, joined the same scoped way. */
    @Query(
        "SELECT t.* FROM tx_tag t INNER JOIN tx x ON x.scope = t.scope AND x.id = t.txId " +
            "WHERE t.scope = :scope"
    )
    abstract fun allScopeTags(scope: String): List<TxTagEntity>

    /** Picture children of [allTx]'s rows, joined the same scoped way. */
    @Query(
        "SELECT p.* FROM tx_picture p INNER JOIN tx x ON x.scope = p.scope AND x.id = p.txId " +
            "WHERE p.scope = :scope"
    )
    abstract fun allScopePictures(scope: String): List<TxPictureEntity>

    /** Rows referencing one category (local category-delete guard). */
    @Query("SELECT COUNT(*) FROM tx WHERE scope = :scope AND categoryId = :catId")
    abstract fun txCountByCategory(scope: String, catId: Long): Int

    // ── cross-month search (phase 3, 0.91.0) ────────────────────────────────
    //
    // Observed like [monthFlow], but over every cached month, not one. The
    // screen keeps the blank-search month view untouched and switches the
    // list body to this stream only while the search box holds text.
    //
    // The match mirrors the old in-memory filter (comment / category /
    // account name) with two additions: the destination account name and tag
    // names — a transfer is only findable by where it went, and a tag-only
    // hit should not miss. LIKE is ASCII case-insensitive in SQLite; the
    // phone's own locale folding is close enough for a local cache search.
    // ORDER matches the month queries exactly, so ties and the seq break
    // behave identically across the seam.

    @Query(
        "SELECT * FROM tx WHERE scope = :scope AND (" +
            "comment LIKE '%' || :q || '%' OR " +
            "categoryName LIKE '%' || :q || '%' OR " +
            "accountName LIKE '%' || :q || '%' OR " +
            "destinationAccountName LIKE '%' || :q || '%' OR " +
            "id IN (SELECT txId FROM tx_tag WHERE scope = :scope AND name LIKE '%' || :q || '%')" +
            ") ORDER BY time DESC, timeSequenceId DESC, id DESC"
    )
    abstract fun searchFlow(scope: String, q: String): Flow<List<TxEntity>>

    /** Children of the search hits, joined so no id list has to be passed. */
    @Query(
        "SELECT t.* FROM tx_tag t INNER JOIN tx x ON x.scope = t.scope AND x.id = t.txId " +
            "WHERE t.scope = :scope AND (" +
            "x.comment LIKE '%' || :q || '%' OR x.categoryName LIKE '%' || :q || '%' OR " +
            "x.accountName LIKE '%' || :q || '%' OR x.destinationAccountName LIKE '%' || :q || '%' OR " +
            "x.id IN (SELECT txId FROM tx_tag WHERE scope = :scope AND name LIKE '%' || :q || '%'))"
    )
    abstract fun searchTags(scope: String, q: String): List<TxTagEntity>

    @Query(
        "SELECT p.* FROM tx_picture p INNER JOIN tx x ON x.scope = p.scope AND x.id = p.txId " +
            "WHERE p.scope = :scope AND (" +
            "x.comment LIKE '%' || :q || '%' OR x.categoryName LIKE '%' || :q || '%' OR " +
            "x.accountName LIKE '%' || :q || '%' OR x.destinationAccountName LIKE '%' || :q || '%' OR " +
            "x.id IN (SELECT txId FROM tx_tag WHERE scope = :scope AND name LIKE '%' || :q || '%'))"
    )
    abstract fun searchPictures(scope: String, q: String): List<TxPictureEntity>

    // ── range totals (phase 3, 0.91.4) ──────────────────────────────────────
    //
    // Observed like [searchFlow]: per-account income/expense sums over a
    // `time` (epoch seconds, inclusive) range, computed in SQL so the whole
    // cached history costs one indexed scan instead of loading N months of
    // rows into memory. Transfers (4, and the DB-only in-half 5) and balance
    // adjustments (1) are excluded — same convention as the in-memory
    // incomeTotal/expenseTotal.
    // A transfer's source account carries income-like money in, so counting
    // it on either side would double-count; adjustments are server
    // arithmetic, not user activity.
    //
    // `rangeTotals` is the grand total (one row); `rangeByAccount` groups by
    // the row's own account name — the name the mirror stored, so a rename
    // splits history across two rows until the month refetches. Acceptable
    // for a cache view; the coverage chip states the range honestly.

    // Full multi-currency: every range sum groups by sourceCurrency, so
    // minor units of different currencies can never add up. The NULL
    // group (rows that carried no code) sorts last; single-currency
    // ranges emit exactly one group, as before.
    @Query(
        "SELECT " +
            "COALESCE(SUM(CASE WHEN type = 2 THEN sourceAmount ELSE 0 END), 0) AS incomeMinor, " +
            "COALESCE(SUM(CASE WHEN type = 3 THEN sourceAmount ELSE 0 END), 0) AS expenseMinor, " +
            "MAX(sourceCurrency) AS currency " +
            "FROM tx WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND type IN (2, 3) " +
            "GROUP BY sourceCurrency ORDER BY (sourceCurrency IS NULL), sourceCurrency"
    )
    abstract fun rangeTotalsFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeTotalsRow>>

    @Query(
        "SELECT accountName AS accountName, MAX(accountColor) AS accountColor, " +
            "MAX(accountIconId) AS accountIconId, MAX(accountIconType) AS accountIconType, " +
            "COALESCE(SUM(CASE WHEN type = 2 THEN sourceAmount ELSE 0 END), 0) AS incomeMinor, " +
            "COALESCE(SUM(CASE WHEN type = 3 THEN sourceAmount ELSE 0 END), 0) AS expenseMinor, " +
            "MAX(sourceCurrency) AS currency " +
            "FROM tx WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND type IN (2, 3) " +
            "GROUP BY accountName, sourceCurrency ORDER BY accountName, (sourceCurrency IS NULL), sourceCurrency"
    )
    abstract fun rangeByAccountFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeAccountRow>>

    /**
     * [rangeByAccountFlow] by category instead (0.91.7) — the grouped key is
     * `categoryId` (stable across renames, unlike account names); name/colour
     * come from `MAX(...)` over the group, mirroring how the month donut
     * picks a row's presentation. Sorted by the larger side's total so the
     * biggest category leads, like the donut's slices.
     */
    @Query(
        "SELECT categoryId AS categoryId, " +
            "MAX(categoryName) AS categoryName, MAX(categoryColor) AS categoryColor, " +
            "MAX(categoryIconId) AS categoryIconId, MAX(categoryIconType) AS categoryIconType, " +
            "COALESCE(SUM(CASE WHEN type = 2 THEN sourceAmount ELSE 0 END), 0) AS incomeMinor, " +
            "COALESCE(SUM(CASE WHEN type = 3 THEN sourceAmount ELSE 0 END), 0) AS expenseMinor, " +
            "MAX(sourceCurrency) AS currency " +
            "FROM tx WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND type IN (2, 3) " +
            "GROUP BY categoryId, sourceCurrency " +
            // Currency blocks first (magnitudes only compare within one
            // currency); single-currency ranges keep the old order.
            "ORDER BY (sourceCurrency IS NULL), sourceCurrency, " +
            "(COALESCE(SUM(CASE WHEN type = 2 THEN sourceAmount ELSE 0 END), 0) + " +
            "COALESCE(SUM(CASE WHEN type = 3 THEN sourceAmount ELSE 0 END), 0)) DESC"
    )
    abstract fun rangeByCategoryFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeCategoryRow>>

    /** Month buckets (ym) holding rows inside an epoch range — coverage. */
    @Query("SELECT DISTINCT ym FROM tx WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec")
    abstract fun rangeMonthKeys(scope: String, fromSec: Long, toSec: Long): List<String>

    // ── range drilldown (0.92.0) ────────────────────────────────────────────
    //
    // Observed like [searchFlow]: the transactions behind one Range row.
    // Predicate encoding (one query serves both tabs): `catId >= 0` matches
    // that category; `catId = -2` matches uncategorised (NULL) rows;
    // `catId = -1` with `acct != ''` matches an account on either side of a
    // transfer. Children reuse the search joins with the same predicate on
    // the parent row `x`.

    @Query(
        "SELECT * FROM tx WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND (" +
            "(:catId = -2 AND categoryId IS NULL) OR " +
            "(:catId >= 0 AND categoryId = :catId) OR " +
            "(:catId = -1 AND :acct != '' AND (accountName = :acct OR destinationAccountName = :acct))" +
            ") ORDER BY time DESC, timeSequenceId DESC, id DESC"
    )
    abstract fun rangeTxFlow(
        scope: String, fromSec: Long, toSec: Long, catId: Long, acct: String,
    ): Flow<List<TxEntity>>

    @Query(
        "SELECT t.* FROM tx_tag t INNER JOIN tx x ON x.scope = t.scope AND x.id = t.txId " +
            "WHERE t.scope = :scope AND x.time BETWEEN :fromSec AND :toSec AND (" +
            "(:catId = -2 AND x.categoryId IS NULL) OR " +
            "(:catId >= 0 AND x.categoryId = :catId) OR " +
            "(:catId = -1 AND :acct != '' AND (x.accountName = :acct OR x.destinationAccountName = :acct)))"
    )
    abstract fun rangeTxTags(
        scope: String, fromSec: Long, toSec: Long, catId: Long, acct: String,
    ): List<TxTagEntity>

    @Query(
        "SELECT p.* FROM tx_picture p INNER JOIN tx x ON x.scope = p.scope AND x.id = p.txId " +
            "WHERE p.scope = :scope AND x.time BETWEEN :fromSec AND :toSec AND (" +
            "(:catId = -2 AND x.categoryId IS NULL) OR " +
            "(:catId >= 0 AND x.categoryId = :catId) OR " +
            "(:catId = -1 AND :acct != '' AND (x.accountName = :acct OR x.destinationAccountName = :acct)))"
    )
    abstract fun rangeTxPictures(
        scope: String, fromSec: Long, toSec: Long, catId: Long, acct: String,
    ): List<TxPictureEntity>

    // ── range drilldown, multi-category (roadmap #6) ──────────────────────
    //
    // Same span/order as [rangeTxFlow], predicate widened to a categoryId
    // list: the `IN` covers real ids, `includeUncategorised = 1` adds the
    // NULL-category group (which `IN` can never match). Callers guard the
    // degenerate empty-list case before reaching SQL.

    @Query(
        "SELECT * FROM tx WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND (" +
            "categoryId IN (:catIds) OR (:includeUncategorised = 1 AND categoryId IS NULL)" +
            ") ORDER BY time DESC, timeSequenceId DESC, id DESC"
    )
    abstract fun rangeTxFlowMulti(
        scope: String, fromSec: Long, toSec: Long, catIds: List<Long>, includeUncategorised: Int,
    ): Flow<List<TxEntity>>

    @Query(
        "SELECT t.* FROM tx_tag t INNER JOIN tx x ON x.scope = t.scope AND x.id = t.txId " +
            "WHERE t.scope = :scope AND x.time BETWEEN :fromSec AND :toSec AND (" +
            "x.categoryId IN (:catIds) OR (:includeUncategorised = 1 AND x.categoryId IS NULL))"
    )
    abstract fun rangeTxTagsMulti(
        scope: String, fromSec: Long, toSec: Long, catIds: List<Long>, includeUncategorised: Int,
    ): List<TxTagEntity>

    @Query(
        "SELECT p.* FROM tx_picture p INNER JOIN tx x ON x.scope = p.scope AND x.id = p.txId " +
            "WHERE p.scope = :scope AND x.time BETWEEN :fromSec AND :toSec AND (" +
            "x.categoryId IN (:catIds) OR (:includeUncategorised = 1 AND x.categoryId IS NULL))"
    )
    abstract fun rangeTxPicturesMulti(
        scope: String, fromSec: Long, toSec: Long, catIds: List<Long>, includeUncategorised: Int,
    ): List<TxPictureEntity>

    /**
     * Per-account transfer net over a range (0.92.0): money out of the source
     * account counts negative, money into the destination positive (missing
     * destination amount falls back to the source amount — same-currency
     * transfers). Shown muted on account rows only; never in the totals.
     * Type 5 is included defensively: rows are normalized to 4 on the way
     * in, but this query reads the stored type directly.
     */
    @Query(
        "SELECT accountName AS accountName, SUM(delta) AS transferMinor, MAX(currency) AS currency FROM (" +
            "SELECT accountName AS accountName, -sourceAmount AS delta, sourceCurrency AS currency FROM tx " +
            "WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND type IN (4) AND accountName IS NOT NULL " +
            "UNION ALL " +
            "SELECT destinationAccountName AS accountName, COALESCE(destinationAmount, sourceAmount) AS delta, " +
            "COALESCE(destinationCurrency, sourceCurrency) AS currency FROM tx " +
            "WHERE scope = :scope AND time BETWEEN :fromSec AND :toSec AND type IN (4) AND destinationAccountName IS NOT NULL" +
            ") GROUP BY accountName"
    )
    abstract fun rangeTransfersFlow(scope: String, fromSec: Long, toSec: Long): Flow<List<RangeTransferRow>>

    /** Children of the month's rows, joined so no id list has to be passed. */
    @Query(
        "SELECT t.* FROM tx_tag t INNER JOIN tx x ON x.scope = t.scope AND x.id = t.txId " +
            "WHERE t.scope = :scope AND x.ym = :ym"
    )
    abstract fun monthTags(scope: String, ym: String): List<TxTagEntity>

    @Query(
        "SELECT p.* FROM tx_picture p INNER JOIN tx x ON x.scope = p.scope AND x.id = p.txId " +
            "WHERE p.scope = :scope AND x.ym = :ym"
    )
    abstract fun monthPictures(scope: String, ym: String): List<TxPictureEntity>

    // ── one row at a time (phase 4) ─────────────────────────────────────────

    @Query("SELECT * FROM tx WHERE scope = :scope AND id = :id")
    abstract fun oneTx(scope: String, id: Long): TxEntity?

    @Query("SELECT * FROM tx_tag WHERE scope = :scope AND txId = :id")
    abstract fun txTags(scope: String, id: Long): List<TxTagEntity>

    @Query("SELECT * FROM tx_picture WHERE scope = :scope AND txId = :id")
    abstract fun txPictures(scope: String, id: Long): List<TxPictureEntity>

    @Query("DELETE FROM tx_tag WHERE scope = :scope AND txId = :id")
    abstract fun deleteTxTags(scope: String, id: Long)

    @Query("DELETE FROM tx_picture WHERE scope = :scope AND txId = :id")
    abstract fun deleteTxPictures(scope: String, id: Long)

    @Query("DELETE FROM tx WHERE scope = :scope AND id = :id")
    abstract fun deleteTx(scope: String, id: Long)

    /**
     * One row in, atomically — the optimistic write path.
     *
     * `add`/`modify` rewrite the row **and** its tag/picture sets wholesale on
     * the server, so replacing the children here is the mirror half of that
     * contract; merging them would leave a removed tag on screen.
     *
     * The primary key is `(scope, id)`, so an edit that moves a transaction to
     * another month replaces the old row instead of leaving a copy behind.
     */
    @Transaction
    open fun upsertTx(
        scope: String,
        row: TxEntity,
        tags: List<TxTagEntity>,
        pictures: List<TxPictureEntity>,
    ) {
        deleteTxTags(scope, row.id)
        deleteTxPictures(scope, row.id)
        insertTx(listOf(row))
        if (tags.isNotEmpty()) insertTags(tags)
        if (pictures.isNotEmpty()) insertPictures(pictures)
    }

    @Transaction
    open fun removeTx(scope: String, id: Long) {
        deleteTxTags(scope, id)
        deleteTxPictures(scope, id)
        deleteTx(scope, id)
    }

    @Query("DELETE FROM tx_tag WHERE scope = :scope AND txId IN (SELECT id FROM tx WHERE scope = :scope AND ym = :ym)")
    abstract fun deleteMonthTags(scope: String, ym: String)

    @Query("DELETE FROM tx_picture WHERE scope = :scope AND txId IN (SELECT id FROM tx WHERE scope = :scope AND ym = :ym)")
    abstract fun deleteMonthPictures(scope: String, ym: String)

    @Query("DELETE FROM tx WHERE scope = :scope AND ym = :ym")
    abstract fun deleteMonthTx(scope: String, ym: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun insertTx(rows: List<TxEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun insertTags(rows: List<TxTagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun insertPictures(rows: List<TxPictureEntity>)

    /**
     * The unit of sync: replace one scope+month atomically. `by_month` returns
     * a whole month, so a delete-then-insert handles edits **and** deletes
     * without any tombstone stream — the server exposes none.
     */
    @Transaction
    open fun replaceMonth(
        scope: String,
        ym: String,
        txs: List<TxEntity>,
        tags: List<TxTagEntity>,
        pictures: List<TxPictureEntity>,
    ) {
        deleteMonthTags(scope, ym)
        deleteMonthPictures(scope, ym)
        deleteMonthTx(scope, ym)
        if (txs.isNotEmpty()) insertTx(txs)
        if (tags.isNotEmpty()) insertTags(tags)
        if (pictures.isNotEmpty()) insertPictures(pictures)
    }

    // ── accounts ────────────────────────────────────────────────────────────

    @Query("SELECT * FROM account WHERE scope = :scope ORDER BY ord ASC")
    abstract fun accounts(scope: String): List<AccountEntity>

    /** [accounts], observed — see [monthFlow]. */
    @Query("SELECT * FROM account WHERE scope = :scope ORDER BY ord ASC")
    abstract fun accountsFlow(scope: String): Flow<List<AccountEntity>>

    @Query("DELETE FROM account WHERE scope = :scope")
    abstract fun deleteAccounts(scope: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun insertAccounts(rows: List<AccountEntity>)

    @Transaction
    open fun replaceAccounts(scope: String, rows: List<AccountEntity>) {
        deleteAccounts(scope)
        if (rows.isNotEmpty()) insertAccounts(rows)
    }

    // ── meta ────────────────────────────────────────────────────────────────

    @Query("SELECT value FROM meta WHERE scope = :scope AND key = :key")
    abstract fun meta(scope: String, key: String): String?

    /** Every `month_at_<ym>` stamp for the scope (startup-sync enumeration). */
    @Query("SELECT * FROM meta WHERE scope = :scope AND key LIKE 'month_at_%'")
    abstract fun monthStamps(scope: String): List<MetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun putMeta(row: MetaEntity)

    @Query("DELETE FROM meta WHERE scope = :scope AND key = :key")
    abstract fun deleteMeta(scope: String, key: String)

    // ── scope lifecycle ─────────────────────────────────────────────────────

    @Query("SELECT DISTINCT scope FROM tx")
    abstract fun scopesWithTx(): List<String>

    @Query("SELECT DISTINCT scope FROM account")
    abstract fun scopesWithAccounts(): List<String>

    /** Scopes holding anything in `meta` (a ledger with meta but no rows yet). */
    @Query("SELECT DISTINCT scope FROM meta")
    abstract fun scopesWithMeta(): List<String>

    @Query("DELETE FROM tx WHERE scope = :scope")
    abstract fun deleteScopeTx(scope: String)

    @Query("DELETE FROM tx_tag WHERE scope = :scope")
    abstract fun deleteScopeTags(scope: String)

    @Query("DELETE FROM tx_picture WHERE scope = :scope")
    abstract fun deleteScopePictures(scope: String)

    /**
     * Literal directory-prefix swap on stored local photo paths (0.99.0
     * cacheDir → filesDir move). Exact `substr` compare, not LIKE, so path
     * characters are never wildcards; matches nothing on a second run.
     */
    @Query(
        "UPDATE tx_picture SET originalUrl = :newPrefix || substr(originalUrl, :oldLen + 1) " +
            "WHERE substr(originalUrl, 1, :oldLen + 1) = :oldPrefix || '/'"
    )
    abstract fun rewritePicturePrefix(oldPrefix: String, newPrefix: String, oldLen: Int)

    @Query("DELETE FROM account WHERE scope = :scope")
    abstract fun deleteScopeAccounts(scope: String)

    @Query("DELETE FROM meta WHERE scope = :scope")
    abstract fun deleteScopeMeta(scope: String)

    /** Every meta row of one scope (backup export filters the freshness stamps). */
    @Query("SELECT * FROM meta WHERE scope = :scope")
    abstract fun allMeta(scope: String): List<MetaEntity>

    /** One consistent read of a whole scope (0.99.2 backup export). */
    @Transaction
    open fun snapshotScope(scope: String): ScopeSnapshot = ScopeSnapshot(
        accounts = accounts(scope),
        txs = allTx(scope),
        tags = allScopeTags(scope),
        pictures = allScopePictures(scope),
        meta = allMeta(scope),
    )

    /**
     * Replaces everything in [scope] with the given rows, all-or-nothing
     * (0.99.2 backup restore): a failure anywhere rolls the whole scope back
     * to what it was.
     */
    @Transaction
    open fun restoreScope(
        scope: String,
        accounts: List<AccountEntity>,
        txs: List<TxEntity>,
        tags: List<TxTagEntity>,
        pictures: List<TxPictureEntity>,
        meta: List<MetaEntity>,
    ) {
        deleteScope(scope)
        if (accounts.isNotEmpty()) insertAccounts(accounts)
        if (txs.isNotEmpty()) insertTx(txs)
        if (tags.isNotEmpty()) insertTags(tags)
        if (pictures.isNotEmpty()) insertPictures(pictures)
        meta.forEach { putMeta(it) }
    }

    @Transaction
    open fun deleteScope(scope: String) {
        deleteScopeTags(scope)
        deleteScopePictures(scope)
        deleteScopeTx(scope)
        deleteScopeAccounts(scope)
        deleteScopeMeta(scope)
    }

    // ── inventory / clear ───────────────────────────────────────────────────

    @Query("SELECT COUNT(DISTINCT scope || '|' || ym) FROM tx")
    abstract fun storedMonthCount(): Int

    @Query("SELECT COUNT(*) FROM tx")
    abstract fun transactionCount(): Int

    @Query("SELECT COUNT(*) FROM account")
    abstract fun accountCount(): Int

    @Query("SELECT MAX(time) FROM tx WHERE scope = :scope")
    abstract fun maxTxTime(scope: String): Long?

    @Query("SELECT COUNT(*) FROM tx WHERE scope = :scope")
    abstract fun txCount(scope: String): Int

    /** Distinct local-ledger scopes present in the mirror (orphan-adoption safety net). */
    @Query("SELECT DISTINCT scope FROM meta WHERE scope LIKE 'local:%'" +
        " UNION SELECT DISTINCT scope FROM account WHERE scope LIKE 'local:%'" +
        " UNION SELECT DISTINCT scope FROM tx WHERE scope LIKE 'local:%'")
    abstract fun localScopes(): List<String>

    @Query("DELETE FROM tx")
    abstract fun wipeTx()

    @Query("DELETE FROM tx_tag")
    abstract fun wipeTags()

    @Query("DELETE FROM tx_picture")
    abstract fun wipePictures()

    @Query("DELETE FROM account")
    abstract fun wipeAccounts()

    @Query("DELETE FROM meta")
    abstract fun wipeMeta()

    @Transaction
    open fun wipe() {
        wipeTags()
        wipePictures()
        wipeTx()
        wipeAccounts()
        wipeMeta()
    }
}
