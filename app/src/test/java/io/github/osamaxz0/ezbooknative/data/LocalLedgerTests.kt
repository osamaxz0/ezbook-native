package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Serverless balances: `recomputeBalancesPure` rebuilds every balance
 * from the account's opening balance plus all transactions. Server mode
 * never calls it (balances are the server's arithmetic there) — these
 * tests pin the local arithmetic and the id-first account matching.
 */
class LocalLedgerTests {

    private fun acc(
        id: Long,
        name: String,
        initial: Long,
        balance: Long = 999_999L, // stale on purpose: recompute must overwrite
    ) = Account(
        id = id,
        name = name,
        currency = "USD",
        balanceMinor = balance,
        initialBalanceMinor = initial,
        isAsset = true,
        isLiability = false,
        hidden = false,
        parentName = null,
        type = 1,
    )

    private fun tx(
        id: Long,
        type: Int,
        sourceAmount: Long,
        destinationAmount: Long? = null,
        sourceAccountId: Long? = null,
        destinationAccountId: Long? = null,
        accountName: String? = null,
        destinationAccountName: String? = null,
    ) = Tx(
        id = id,
        type = type,
        time = 1_700_000_000L,
        utcOffset = 0,
        sourceAmount = sourceAmount,
        destinationAmount = destinationAmount,
        categoryId = null,
        categoryName = null,
        categoryColor = null,
        accountName = accountName,
        destinationAccountName = destinationAccountName,
        comment = "",
        editable = true,
        sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId,
    )

    private fun balances(accounts: List<Account>) =
        accounts.associate { it.id to it.balanceMinor }

    @Test
    fun incomeExpenseTransferAndAdjustFromInitial() {
        val accounts = listOf(acc(1, "Cash", 10_000), acc(2, "Bank", 5_000))
        val txs = listOf(
            tx(1, Tx.TYPE_INCOME, 2_500, sourceAccountId = 1),
            tx(2, Tx.TYPE_EXPENSE, 1_000, sourceAccountId = 1),
            // Transfer with differing destination amount (destination currency
            // is the ledger's own in local mode; differing amounts must hold).
            tx(3, Tx.TYPE_TRANSFER, 2_000, destinationAmount = 1_900, sourceAccountId = 1, destinationAccountId = 2),
            // Transfer without a destination amount falls back to the source.
            tx(4, Tx.TYPE_TRANSFER, 500, sourceAccountId = 2, destinationAccountId = 1),
            tx(5, Tx.TYPE_ADJUST, 300, sourceAccountId = 2),
            tx(6, Tx.TYPE_ADJUST, -500, sourceAccountId = 1),
            tx(7, 9, 99_999, sourceAccountId = 1), // unknown type: ignored
        )
        val out = balances(LedgerRepo.recomputeBalancesPure(accounts, txs))
        // Cash: 10000 +2500 -1000 -2000 +500 -500 = 9500
        assertEquals(9_500L, out[1])
        // Bank: 5000 +1900 -500 +300 = 6700
        assertEquals(6_700L, out[2])
    }

    @Test
    fun noTransactionsMeansOpeningBalance() {
        val out = LedgerRepo.recomputeBalancesPure(listOf(acc(1, "Cash", 42)), emptyList())
        assertEquals(42L, out.single().balanceMinor)
    }

    @Test
    fun idMatchBeatsNameAfterRename() {
        // Account 1 was renamed to "Wallet"; the stored row still carries
        // its old name "Cash" — which a different account (2) now owns.
        val accounts = listOf(acc(1, "Wallet", 0), acc(2, "Cash", 0))
        val txs = listOf(
            tx(1, Tx.TYPE_INCOME, 700, sourceAccountId = 1, accountName = "Cash"),
        )
        val out = balances(LedgerRepo.recomputeBalancesPure(accounts, txs))
        assertEquals(700L, out[1])
        assertEquals(0L, out[2])
    }

    @Test
    fun nameIsOnlyAFallbackWhenRowHasNoId() {
        val accounts = listOf(acc(1, "Cash", 100), acc(2, "Bank", 200))
        val txs = listOf(
            tx(1, Tx.TYPE_EXPENSE, 30, accountName = "Bank"),
        )
        val out = balances(LedgerRepo.recomputeBalancesPure(accounts, txs))
        assertEquals(100L, out[1])
        assertEquals(170L, out[2])
    }

    @Test
    fun deletedAccountIdMatchesNothing() {
        // The row's account was deleted (id 99 gone); a new account reusing
        // the name must not silently inherit its history's money.
        val accounts = listOf(acc(2, "Cash", 100))
        val txs = listOf(
            tx(1, Tx.TYPE_INCOME, 500, sourceAccountId = 99, accountName = "Cash"),
        )
        assertEquals(100L, balances(LedgerRepo.recomputeBalancesPure(accounts, txs))[2])
    }

    @Test
    fun rawTransferInType5MovesLikeATransfer() {
        val accounts = listOf(acc(1, "Cash", 1_000), acc(2, "Bank", 0))
        val txs = listOf(
            tx(1, 5, 700, sourceAccountId = 1, destinationAccountId = 2),
        )
        val out = balances(LedgerRepo.recomputeBalancesPure(accounts, txs))
        assertEquals(300L, out[1])
        assertEquals(700L, out[2])
    }

    @Test
    fun selfTransferNetsToTheAmountDifference() {
        val accounts = listOf(acc(1, "Cash", 1_000))
        val txs = listOf(
            tx(1, Tx.TYPE_TRANSFER, 400, destinationAmount = 350, sourceAccountId = 1, destinationAccountId = 1),
        )
        assertEquals(950L, balances(LedgerRepo.recomputeBalancesPure(accounts, txs))[1])
    }

    @Test
    fun freshLocalIdSkipsExistingAndStaysJsonSafe() {
        val existing = setOf(1_000L, 1_001L)
        val id = LedgerRepo.freshLocalId(existing, base = 1_000L)
        assertEquals(1_002L, id)
        // Below 2^53: numeric JSON caches reading ids via optLong can
        // never round one local id onto another.
        assertTrue(id < 9_007_199_254_740_992L)
        val generated = LedgerRepo.freshLocalId(emptySet())
        assertTrue(generated > 0L)
        assertTrue(generated < 9_007_199_254_740_992L)
    }

    @Test
    fun localScopeKeyShape() {
        assertTrue(LedgerRepo.isLocalScopeKey("local:123"))
        assertEquals("local:123", LedgerRepo.localScopeKey("123"))
        assertTrue(!LedgerRepo.isLocalScopeKey("profile-uuid:account-uuid"))
    }
}
