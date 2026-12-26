package io.github.osamaxz0.ezbooknative.ui.transactions

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * F7: the conflict sheet's "Yours" column reads the queued payload, not the
 * mirror row (which may already hold the server copy).
 */
class ConflictPreviewTests {

    private fun updatePayload(
        amount: Long = 1250,
        categoryId: Any? = "7",
        sourceAccountId: Any? = "3",
        destinationAccountId: Any? = null,
        destinationAmount: Long? = null,
        comment: String = "edited offline",
        pictureIds: List<String> = listOf("11", "-1"),
        type: Int = 3,
    ): String = JSONObject().apply {
        put("type", type)
        put("time", 1797983940L)
        put("utcOffset", 120)
        put("sourceAmount", amount)
        put("comment", comment)
        put("hideAmount", false)
        put("tagIds", JSONArray())
        put("pictureIds", JSONArray().apply { pictureIds.forEach { put(it) } })
        if (categoryId != null) put("categoryId", categoryId) else put("categoryId", JSONObject.NULL)
        if (sourceAccountId != null) put("sourceAccountId", sourceAccountId) else put("sourceAccountId", JSONObject.NULL)
        if (destinationAccountId != null) put("destinationAccountId", destinationAccountId)
        if (destinationAmount != null) put("destinationAmount", destinationAmount)
        put("id", "42")
    }.toString()

    @Test
    fun parsesAnExpenseUpdate() {
        val p = queuedPreview(updatePayload())!!
        assertEquals(3, p.type)
        assertEquals(1250L, p.amountMinor)
        assertNull(p.destinationAmountMinor)
        assertEquals(7L, p.categoryId)
        assertEquals(3L, p.sourceAccountId)
        assertEquals("edited offline", p.comment)
        assertEquals(2, p.pictureCount)
        assertEquals(1797983940L, p.time)
    }

    @Test
    fun parsesATransferUpdateWithItsDestination() {
        val p = queuedPreview(
            updatePayload(type = 4, destinationAccountId = "9", destinationAmount = 9150),
        )!!
        assertEquals(4, p.type)
        assertEquals(1250L, p.amountMinor)
        assertEquals(9L, p.destinationAccountId)
        assertEquals(9150L, p.destinationAmountMinor)
    }

    @Test
    fun numericIdsAndAmountsResolveLikeStringOnes() {
        val p = queuedPreview(updatePayload(amount = 999, categoryId = 7, sourceAccountId = 3))!!
        assertEquals(999L, p.amountMinor)
        assertEquals(7L, p.categoryId)
        assertEquals(3L, p.sourceAccountId)
    }

    @Test
    fun deletePayloadIsAllAbsent() {
        val p = queuedPreview("{}")!!
        assertNull(p.type)
        assertNull(p.amountMinor)
        assertNull(p.categoryId)
        assertNull(p.sourceAccountId)
        assertNull(p.comment)
        assertNull(p.pictureCount)
    }

    @Test
    fun blankAndMalformedPayloadsAreNull() {
        assertNull(queuedPreview(null))
        assertNull(queuedPreview(""))
        assertNull(queuedPreview("not json"))
    }
}
