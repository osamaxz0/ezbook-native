package io.github.osamaxz0.ezbooknative.ui.quickadd

import org.junit.Assert.assertEquals
import org.junit.Test

class MergePrefillTest {
    private val base = QuickAddBaseline(
        type = 3, amountText = "10.00", destAmountText = "", sourceAcc = 1L, destAcc = null,
        category = 5L, note = "old", dateText = "2027-01-01", timeText = "10:00",
        selectedTagIds = emptyList(), locFix = null, pictures = emptyList(),
    )
    private val server = base.copy(note = "server", category = 6L, selectedTagIds = listOf(9L))

    @Test
    fun untouchedFormTakesServerValues() {
        assertEquals(server, mergePrefill(base, base, server))
    }

    @Test
    fun touchedFieldsSurviveAndStayDirty() {
        val typed = base.copy(note = "typed", amountText = "12.00")
        val merged = mergePrefill(typed, base, server)
        assertEquals(server.copy(note = "typed", amountText = "12.00"), merged)
    }
}
