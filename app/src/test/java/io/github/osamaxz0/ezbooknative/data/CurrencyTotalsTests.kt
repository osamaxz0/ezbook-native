package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import io.github.osamaxz0.ezbooknative.core.PrivacyMode

/**
 * Multi-currency partial win: totals group by currency, never sum across
 * currencies; the single-currency case must match the old gross sums and
 * the old "Net assets X → Y CUR" toast text exactly.
 */
class CurrencyTotalsTests {

    @Before
    fun unmask() {
        PrivacyMode.hidden = false
    }

    private fun acc(
        id: Long,
        currency: String,
        balanceMinor: Long,
        isAsset: Boolean = true,
        isLiability: Boolean = false,
        hidden: Boolean = false,
    ) = Account(
        id = id,
        name = "a$id",
        currency = currency,
        balanceMinor = balanceMinor,
        isAsset = isAsset,
        isLiability = isLiability,
        hidden = hidden,
        parentName = null,
        type = 1,
    )

    @Test
    fun singleCurrencyMatchesOldGrossSums() {
        val list = listOf(
            acc(1, "USD", 10_000),
            acc(2, "USD", 5_000),
            acc(3, "USD", -3_000, isAsset = false, isLiability = true),
        )
        val totals = LedgerRepo.totalsByCurrency(list)
        assertEquals(1, totals.size)
        assertEquals("USD", totals[0].currency)
        assertEquals(15_000L, totals[0].assetsMinor)
        assertEquals(3_000L, totals[0].liabilitiesMinor)
        assertEquals(12_000L, totals[0].netMinor)
        assertEquals(2, totals[0].decimalPlace)
    }

    @Test
    fun multiCurrencyGroupsAndUsesOwnScales() {
        val list = listOf(
            acc(1, "USD", 123_456),
            acc(2, "JPY", 5_000),
            acc(3, "USD", -23_456, isAsset = false, isLiability = true),
        )
        val totals = LedgerRepo.totalsByCurrency(list)
        assertEquals(listOf("JPY", "USD"), totals.map { it.currency })
        val jpy = totals[0]
        assertEquals(0, jpy.decimalPlace)
        assertEquals(5_000L, jpy.netMinor)
        val usd = totals[1]
        assertEquals(123_456L, usd.assetsMinor)
        assertEquals(23_456L, usd.liabilitiesMinor)
        assertEquals(100_000L, usd.netMinor)
        assertEquals(2, usd.decimalPlace)
    }

    @Test
    fun hiddenAndNeitherKindAreExcluded() {
        val list = listOf(
            acc(1, "USD", 10_000),
            acc(2, "EUR", 99_000, hidden = true),
            acc(3, "EUR", 77_000, isAsset = false, isLiability = false),
        )
        val totals = LedgerRepo.totalsByCurrency(list)
        assertEquals(listOf("USD"), totals.map { it.currency })
        assertEquals(10_000L, totals[0].netMinor)
    }

    @Test
    fun blankAndUnknownCodesCollapseToEmptyBucketLast() {
        val list = listOf(
            acc(1, "", 700),
            acc(2, "---", 300),
            acc(3, "usd", 100),
        )
        val totals = LedgerRepo.totalsByCurrency(list)
        // Known code normalised to upper case; "" bucket sorts last at dp 2.
        assertEquals(listOf("USD", ""), totals.map { it.currency })
        assertEquals(1_000L, totals[1].netMinor)
        assertEquals(2, totals[1].decimalPlace)
    }

    @Test
    fun emptyListHasNoGroups() {
        assertTrue(LedgerRepo.totalsByCurrency(emptyList()).isEmpty())
    }

    @Test
    fun netChangeTextSingleCurrencyIsOldExactString() {
        val before = listOf(acc(1, "USD", 10_000))
        val after = listOf(acc(1, "USD", 15_000))
        assertEquals(
            "Net assets 100.00 → 150.00 USD",
            LedgerRepo.netChangeText(before, after),
        )
    }

    @Test
    fun netChangeTextNullWhenNothingMoved() {
        val list = listOf(acc(1, "USD", 10_000), acc(2, "JPY", 500))
        assertNull(LedgerRepo.netChangeText(list, list))
    }

    @Test
    fun netChangeTextMultiListsOnlyMovedCurrenciesAlphabetically() {
        val before = listOf(
            acc(1, "USD", 10_000),
            acc(2, "EUR", 100),
            acc(3, "JPY", 500),
        )
        val after = listOf(
            acc(1, "USD", 10_000),
            acc(2, "EUR", 200),
            acc(3, "JPY", 600),
        )
        assertEquals(
            "Net assets EUR 1.00 → 2.00 · JPY 500 → 600",
            LedgerRepo.netChangeText(before, after),
        )
    }

    @Test
    fun netChangeTextNewCurrencyStartsFromZero() {
        val after = listOf(acc(1, "USD", 250))
        assertEquals(
            "Net assets 0.00 → 2.50 USD",
            LedgerRepo.netChangeText(emptyList(), after),
        )
    }
}
