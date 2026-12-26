package io.github.osamaxz0.ezbooknative.ui.transactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.osamaxz0.ezbooknative.data.Tx
import java.time.LocalDate

/**
 * roadmap #5: Details ordering. Date sorts keep day cards (directional);
 * amount sorts flatten by absolute amount regardless of sign/type.
 */
class DetailsSortTests {

    private fun tx(id: Long, time: Long, amount: Long, seq: Long = 0): Tx = Tx(
        id = id,
        type = Tx.TYPE_EXPENSE,
        time = time,
        timeSequenceId = seq,
        utcOffset = 0,
        sourceAmount = amount,
        destinationAmount = null,
        categoryId = 1L,
        categoryName = "Cat",
        categoryColor = null,
        accountName = "Main",
        destinationAccountName = null,
        comment = "",
        editable = true,
    )

    // 2026-12-01T10:00Z-ish anchors; only relative order matters.
    private val t0 = 1796112000L // 2026-12-01 00:00 UTC approx
    private fun day(day: Long) = t0 + day * 86400L

    private val rows = listOf(
        tx(id = 1, time = day(2) + 3600, amount = 500),
        // Same second as id 1, higher seq: newest-first puts it ahead.
        tx(id = 2, time = day(2) + 3600, amount = 9000, seq = 7),
        tx(id = 3, time = day(0) + 7200, amount = 500),
        tx(id = 4, time = day(1) + 60, amount = 42),
    )

    @Test
    fun newestFirstUsesTimeSeqIdChain() {
        assertEquals(listOf(2L, 1L, 4L, 3L), rows.sortedForDetails(DetailsSort.NEWEST_FIRST).map { it.id })
    }

    @Test
    fun oldestFirstReversesTheChain() {
        assertEquals(listOf(3L, 4L, 1L, 2L), rows.sortedForDetails(DetailsSort.OLDEST_FIRST).map { it.id })
    }

    @Test
    fun amountHighToLowByAbsoluteValueNewestTieBreak() {
        assertEquals(listOf(2L, 1L, 3L, 4L), rows.sortedForDetails(DetailsSort.AMOUNT_HIGH_TO_LOW).map { it.id })
    }

    @Test
    fun amountLowToHighByAbsoluteValueNewestTieBreak() {
        assertEquals(listOf(4L, 1L, 3L, 2L), rows.sortedForDetails(DetailsSort.AMOUNT_LOW_TO_HIGH).map { it.id })
    }

    @Test
    fun amountSortIgnoresSign() {
        val income = tx(id = 9, time = day(1), amount = 800).copy(type = Tx.TYPE_INCOME)
        val mixed = rows + income
        assertEquals(9L, mixed.sortedForDetails(DetailsSort.AMOUNT_HIGH_TO_LOW)[1].id)
    }

    @Test
    fun dateSortsGroupByDayInSelectableDirection() {
        val newest = rows.groupedByDayForDetails(DetailsSort.NEWEST_FIRST)
        assertEquals(
            listOf(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)),
            newest.keys.toList(),
        )
        assertEquals(listOf(2L, 1L), newest.values.first().map { it.id })

        val oldest = rows.groupedByDayForDetails(DetailsSort.OLDEST_FIRST)
        assertEquals(newest.keys.toList().reversed(), oldest.keys.toList())
        assertEquals(listOf(1L, 2L), oldest[LocalDate.of(2026, 12, 3)].orEmpty().map { it.id })
    }

    @Test
    fun amountSortHasNoDayGroups() {
        assertTrue(rows.groupedByDayForDetails(DetailsSort.AMOUNT_HIGH_TO_LOW).isEmpty())
        assertTrue(rows.groupedByDayForDetails(DetailsSort.AMOUNT_LOW_TO_HIGH).isEmpty())
    }

    @Test
    fun dayRangeKeepsInclusiveEndsAndOpenEnds() {
        val dec2 = LocalDate.of(2026, 12, 2)
        val dec3 = LocalDate.of(2026, 12, 3)
        // inDayRange is a filter: input order is preserved (sorting is separate).
        assertEquals(listOf(1L, 2L, 4L), rows.inDayRange(dec2, dec3).map { it.id })
        assertEquals(listOf(1L, 2L, 3L, 4L), rows.inDayRange(null, dec3).map { it.id })
        assertEquals(listOf(1L, 2L), rows.inDayRange(dec3, null).map { it.id })
        assertEquals(rows, rows.inDayRange(null, null))
    }

    @Test
    fun unknownOrdinalFallsBackToNewest() {
        assertEquals(DetailsSort.NEWEST_FIRST, DetailsSort.fromOrdinal(99))
        assertEquals(DetailsSort.NEWEST_FIRST, DetailsSort.fromOrdinal(-1))
    }
}
