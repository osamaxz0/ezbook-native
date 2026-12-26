package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Full multi-currency pass: per-transaction currency resolution + grouping.
 * The rule under test everywhere: group by currency, never convert, and a
 * single-currency input reproduces the old gross totals exactly.
 */
class TxCurrencyTests {

    private fun tx(
        id: Long,
        type: Int,
        amount: Long,
        sourceCurrency: String? = null,
        destinationCurrency: String? = null,
        sourceAccountId: Long? = null,
        destinationAccountId: Long? = null,
    ) = Tx(
        id = id,
        type = type,
        time = 0L,
        utcOffset = 0,
        sourceAmount = amount,
        destinationAmount = if (type == Tx.TYPE_TRANSFER) amount else null,
        categoryId = 7L,
        categoryName = "Cat",
        categoryColor = null,
        accountName = "From",
        destinationAccountName = if (type == Tx.TYPE_TRANSFER) "To" else null,
        comment = "",
        editable = true,
        sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId,
        sourceCurrency = sourceCurrency,
        destinationCurrency = destinationCurrency,
    )

    // ── resolution chain: own → account join → fallback ────────────────────

    @Test
    fun ownCurrencyWinsOverJoinAndFallback() {
        val row = tx(1, Tx.TYPE_EXPENSE, 100, sourceCurrency = "usd", sourceAccountId = 9)
        assertEquals("USD", row.sourceCurrencyCode)
        assertEquals(
            "USD",
            row.effectiveSourceCurrency(mapOf(9L to "JPY"), fallback = "EGP"),
        )
    }

    @Test
    fun accountJoinFillsMissingCurrency() {
        val row = tx(1, Tx.TYPE_INCOME, 100, sourceAccountId = 9)
        assertEquals("", row.sourceCurrencyCode)
        assertEquals("JPY", row.effectiveSourceCurrency(mapOf(9L to "jpy")))
        assertEquals("JPY", row.withCurrenciesFrom(mapOf(9L to "JPY")).sourceCurrency)
    }

    @Test
    fun blankAndSentinelCodesAreUnknown() {
        assertEquals("", tx(1, Tx.TYPE_EXPENSE, 1, sourceCurrency = "---").sourceCurrencyCode)
        assertEquals("", tx(1, Tx.TYPE_EXPENSE, 1, sourceCurrency = "  ").sourceCurrencyCode)
        assertEquals("", tx(1, Tx.TYPE_EXPENSE, 1, sourceCurrency = "QWERTY").sourceCurrencyCode)
        assertNull(LedgerRepo.normalisedCode("---"))
        assertNull(LedgerRepo.normalisedCode(""))
        assertNull(LedgerRepo.normalisedCode(null))
        assertEquals("EUR", LedgerRepo.normalisedCode(" eur "))
    }

    @Test
    fun destinationSideResolvesIndependently() {
        val row = tx(
            1, Tx.TYPE_TRANSFER, 100,
            sourceCurrency = "USD", destinationCurrency = "JPY",
            sourceAccountId = 9, destinationAccountId = 10,
        )
        assertEquals("USD", row.effectiveSourceCurrency())
        assertEquals("JPY", row.effectiveDestinationCurrency(mapOf(10L to "EUR")))
    }

    @Test
    fun withCurrenciesFromLeavesKnownCodesAlone() {
        val row = tx(1, Tx.TYPE_EXPENSE, 1, sourceCurrency = "USD", sourceAccountId = 9)
        assertEquals("USD", row.withCurrenciesFrom(mapOf(9L to "JPY")).sourceCurrency)
    }

    // ── grouping ────────────────────────────────────────────────────────────

    @Test
    fun singleCurrencyMatchesOldGrossTotals() {
        val rows = listOf(
            tx(1, Tx.TYPE_INCOME, 500, sourceCurrency = "EGP"),
            tx(2, Tx.TYPE_EXPENSE, 300, sourceCurrency = "EGP"),
            tx(3, Tx.TYPE_TRANSFER, 900, sourceCurrency = "EGP"),
            tx(4, Tx.TYPE_ADJUST, 700, sourceCurrency = "EGP"),
        )
        val totals = LedgerRepo.txTotalsByCurrency(rows)
        assertEquals(1, totals.size)
        assertEquals("EGP", totals[0].currency)
        assertEquals(rows.incomeTotal(), totals[0].incomeMinor)
        assertEquals(rows.expenseTotal(), totals[0].expenseMinor)
        assertEquals(200L, totals[0].netMinor)
        assertEquals(2, totals[0].decimalPlace)
    }

    @Test
    fun multiCurrencyGroupsAndUsesOwnScales() {
        val rows = listOf(
            tx(1, Tx.TYPE_INCOME, 10_000, sourceCurrency = "USD"),
            tx(2, Tx.TYPE_EXPENSE, 2_500, sourceCurrency = "USD"),
            tx(3, Tx.TYPE_INCOME, 5_000, sourceCurrency = "JPY"),
            tx(4, Tx.TYPE_EXPENSE, 500, sourceCurrency = "JPY"),
        )
        val totals = LedgerRepo.txTotalsByCurrency(rows)
        assertEquals(listOf("JPY", "USD"), totals.map { it.currency })
        assertEquals(0, totals[0].decimalPlace)
        assertEquals(4_500L, totals[0].netMinor)
        assertEquals(2, totals[1].decimalPlace)
        assertEquals(7_500L, totals[1].netMinor)
    }

    @Test
    fun unknownCurrenciesFallBackAndSortLast() {
        val rows = listOf(
            tx(1, Tx.TYPE_INCOME, 100),
            tx(2, Tx.TYPE_INCOME, 200, sourceCurrency = "USD"),
        )
        // No fallback: the unknown bucket is "" (scale 2) and sorts last.
        val raw = LedgerRepo.txTotalsByCurrency(rows)
        assertEquals(listOf("USD", ""), raw.map { it.currency })
        assertEquals(100L, raw[1].incomeMinor)
        assertEquals(2, raw[1].decimalPlace)
        // With the ledger fallback the unknown rows join its bucket — one
        // group when everything else is that currency (byte-identical path).
        val joined = LedgerRepo.txTotalsByCurrency(rows, fallbackCurrency = "USD")
        assertEquals(listOf("USD"), joined.map { it.currency })
        assertEquals(300L, joined[0].incomeMinor)
    }

    @Test
    fun accountJoinGroupsRowsWithoutOwnCurrency() {
        val rows = listOf(
            tx(1, Tx.TYPE_EXPENSE, 1_000, sourceAccountId = 9),
            tx(2, Tx.TYPE_EXPENSE, 2_000, sourceAccountId = 10),
        )
        val totals = LedgerRepo.txTotalsByCurrency(
            rows,
            accountsById = mapOf(9L to "USD", 10L to "JPY"),
        )
        assertEquals(listOf("JPY", "USD"), totals.map { it.currency })
        assertEquals(2_000L, totals[0].expenseMinor)
        assertEquals(1_000L, totals[1].expenseMinor)
    }

    @Test
    fun emptyAndTransferOnlyListsHaveNoGroups() {
        assertTrue(LedgerRepo.txTotalsByCurrency(emptyList()).isEmpty())
        val transfers = listOf(tx(1, Tx.TYPE_TRANSFER, 900, sourceCurrency = "USD"))
        assertTrue(LedgerRepo.txTotalsByCurrency(transfers).isEmpty())
    }
}
