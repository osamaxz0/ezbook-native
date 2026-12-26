package io.github.osamaxz0.ezbooknative.data.db

import androidx.room.Entity
import androidx.room.Index

/**
 * One stored transaction.
 *
 * This is a **cache**, not a source of truth: the server's `by_month` response
 * is the truth and a whole month is replaced in one transaction whenever it is
 * fetched. That is why there are no migrations worth writing (see
 * [LedgerDb]) and why `ym` is stored instead of derived.
 *
 * `ym` is the month the server **returned the row in**, not the month its
 * timestamp falls into. The server buckets by the client timezone header while
 * `Tx.local` buckets by the transaction's own `utcOffset`; for a row created in
 * another timezone those disagree, and deriving `ym` locally would file it
 * under a month the server never sent.
 *
 * Icon *URLs* are deliberately not stored: `Api.iconUrl` embeds the sign-in
 * token, and a stored token rots after a re-login. The id + type are stored and
 * the URL is rebuilt on read.
 */
@Entity(
    tableName = "tx",
    primaryKeys = ["scope", "id"],
    indices = [Index("scope", "ym", "time", "timeSequenceId"), Index("scope", "time", "timeSequenceId")],
)
data class TxEntity(
    val scope: String,
    val id: Long,
    val ym: String,
    val type: Int,
    val time: Long,
    /** Server ordering key (DB v2, 0.90.22) — see `Tx.timeSequenceId`. */
    val timeSequenceId: Long,
    val utcOffset: Int,
    val sourceAmount: Long,
    val destinationAmount: Long?,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColor: String?,
    val categoryIconId: String?,
    val categoryIconType: Int,
    val accountName: String?,
    val accountColor: String?,
    val accountIconId: String?,
    val accountIconType: Int,
    val destinationAccountName: String?,
    val destinationAccountColor: String?,
    val destinationAccountIconId: String?,
    val destinationAccountIconType: Int,
    /** Server account ids (DB v3, 0.92.21) — offline-edit prefill by id. */
    val sourceAccountId: Long?,
    val destinationAccountId: Long?,
    /**
     * Per-side currency codes (DB v4, full multi-currency): the amounts
     * are minor units of these currencies. Parsed from the nested
     * account objects' `currency`; null when the row carried none.
     * Grouping by these columns is what stops Range totals from
     * summing minor units of different currencies together.
     */
    val sourceCurrency: String?,
    val destinationCurrency: String?,
    val comment: String,
    val editable: Boolean,
    val latitude: Double?,
    val longitude: Double?,
)

/** A transaction's tags, as the server reported them in the month response. */
@Entity(
    tableName = "tx_tag",
    primaryKeys = ["scope", "txId", "tagId"],
    indices = [Index("scope", "txId")],
)
data class TxTagEntity(
    val scope: String,
    val txId: Long,
    val tagId: Long,
    val name: String,
    val hidden: Boolean,
)

/**
 * A transaction picture. Only the `originalUrl` is stored, **with its
 * `token=` query parameter stripped** — the server re-mints that value on every
 * response and it expires, so a stored one is both stale and a secret sitting
 * in plain text on disk. The signed URL is rebuilt on read with the current
 * sign-in token, exactly like the JSON parse path does.
 */
@Entity(
    tableName = "tx_picture",
    primaryKeys = ["scope", "txId", "pictureId"],
    indices = [Index("scope", "txId")],
)
data class TxPictureEntity(
    val scope: String,
    val txId: Long,
    val pictureId: Long,
    val originalUrl: String,
)

/**
 * A cached account row. `ord` keeps the server's order (parents followed by
 * their sub-accounts) so a cold start paints the same list it painted live.
 *
 * Serverless exception (DB v5): a `local:<ledgerId>` scope is **not** a
 * cache — it is the ledger itself, and [initialBalanceMinor] is the
 * authoritative opening balance balances are recomputed from. In server
 * scopes it is always 0 and never read for arithmetic (balances stay the
 * server's there; see `LedgerRepo`'s serverless section).
 */
@Entity(tableName = "account", primaryKeys = ["scope", "id"])
data class AccountEntity(
    val scope: String,
    val id: Long,
    val ord: Int,
    val name: String,
    val currency: String,
    val balanceMinor: Long,
    val initialBalanceMinor: Long = 0L,
    val isAsset: Boolean,
    val isLiability: Boolean,
    val hidden: Boolean,
    val parentName: String?,
    val parentId: Long?,
    val category: Int,
    val comment: String?,
    val type: Int,
    val color: String?,
    val iconId: String?,
    val iconType: Int,
)

/**
 * One account's income/expense sums over a range (phase 3, 0.91.4).
 * [currency] is the group's source-currency code (full multi-currency:
 * sums are grouped by it, never across currencies); null = the rows in
 * this group carried no currency code.
 */
data class RangeAccountRow(
    val accountName: String?,
    val accountColor: String?,
    /** Account glyph for the Accounts-style row cell (0.91.8); type via MAX. */
    val accountIconId: String?,
    val accountIconType: Int = 0,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val currency: String? = null,
)

/** One category's income/expense sums over a range (0.91.7), per currency. */
data class RangeCategoryRow(
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColor: String?,
    val categoryIconId: String?,
    val categoryIconType: Int = 0,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val currency: String? = null,
)

/** One account's transfer net over a range (0.92.0) — display only. */
data class RangeTransferRow(
    val accountName: String?,
    val transferMinor: Long,
    val currency: String? = null,
)

/** Grand income/expense sums over a range (phase 3, 0.91.4), per currency. */
data class RangeTotalsRow(
    val incomeMinor: Long,
    val expenseMinor: Long,
    val currency: String? = null,
)

/** Per-scope bookkeeping: when a month was fetched, one-time migration flags. */
@Entity(tableName = "meta", primaryKeys = ["scope", "key"])
data class MetaEntity(
    val scope: String,
    val key: String,
    val value: String,
)

/**
 * Every row of one scope, read in a single transaction (0.99.2 backup export):
 * accounts, transactions, their tags and pictures, and the meta key/values.
 */
data class ScopeSnapshot(
    val accounts: List<AccountEntity>,
    val txs: List<TxEntity>,
    val tags: List<TxTagEntity>,
    val pictures: List<TxPictureEntity>,
    val meta: List<MetaEntity>,
)
