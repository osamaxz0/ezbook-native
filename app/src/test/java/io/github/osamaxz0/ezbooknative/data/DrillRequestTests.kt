package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * roadmap #6 card-state rule: same-side multi-category selections lock
 * to that side (pill hidden in Details); a mixed income+expense selection
 * opens on All with sub-figures. An explicit Range side tile wins, as it
 * does for the single-category tap (0.92.3).
 */
class DrillRequestTests {

    @Test
    fun mixedSidesOpenOnAll() {
        assertNull(multiCategorySideType(hasIncome = true, hasExpense = true, explicitSide = null))
    }

    @Test
    fun sameSideLocksToThatSide() {
        assertEquals(Tx.TYPE_INCOME, multiCategorySideType(hasIncome = true, hasExpense = false, explicitSide = null))
        assertEquals(Tx.TYPE_EXPENSE, multiCategorySideType(hasIncome = false, hasExpense = true, explicitSide = null))
    }

    @Test
    fun explicitSideTileWins() {
        assertEquals(
            Tx.TYPE_INCOME,
            multiCategorySideType(hasIncome = true, hasExpense = true, explicitSide = Tx.TYPE_INCOME),
        )
    }

    @Test
    fun emptySelectionOpensOnAll() {
        assertNull(multiCategorySideType(hasIncome = false, hasExpense = false, explicitSide = null))
    }
}
