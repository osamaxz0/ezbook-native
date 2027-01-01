package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.osamaxz0.ezbooknative.data.db.PendingOpEntity

class WriteQueueTest {
    private fun tx(id: Long, time: Long, comment: String = ""): Tx = Tx(
        id = id,
        type = Tx.TYPE_EXPENSE,
        time = time,
        timeSequenceId = 0,
        utcOffset = 0,
        sourceAmount = id * 100,
        destinationAmount = null,
        categoryId = 1L,
        categoryName = "Cat",
        categoryColor = null,
        accountName = "Main",
        destinationAccountName = null,
        comment = comment,
        editable = true,
    )

    @Test
    fun `pending rows survive a stale server month and keep newest-first order`() {
        val server = listOf(tx(1, 1000), tx(2, 3000), tx(3, 2000))
        val updated = tx(2, 3000, "edited")
        val created = tx(-7, 2500, "pending")
        val merged = mergePendingMonth(
            server = server,
            upserts = listOf(updated, created),
            deletedIds = setOf(3L),
            monthKeyOf = { "2026-12" },
            ym = "2026-12",
        )
        assertEquals(listOf(2L, -7L, 1L), merged.map { it.id })
        assertEquals("edited", merged.first().comment)
    }

    @Test
    fun `queued month move removes the row from its old month`() {
        val merged = mergePendingMonth(
            server = listOf(tx(1, 1000), tx(2, 2000)),
            upserts = emptyList(),
            deletedIds = setOf(2L),
            monthKeyOf = { "2026-12" },
            ym = "2026-12",
        )
        assertEquals(listOf(1L), merged.map { it.id })
    }

    @Test
    fun `upsert from another month is not included here`() {
        val merged = mergePendingMonth(
            server = listOf(tx(1, 1000)),
            upserts = listOf(tx(9, 9000, "next-month")),
            deletedIds = emptySet(),
            monthKeyOf = { row -> if (row.comment == "next-month") "2027-1" else "2026-12" },
            ym = "2026-12",
        )
        assertEquals(listOf(1L), merged.map { it.id })
    }

    @Test
    fun `server-down and gateway failures are retryable not permanent`() {
        assertTrue(isRetryableServerFailure(java.io.IOException("down")))
        assertTrue(isRetryableServerFailure(ServerUnavailableException("non-json")))
        assertTrue(isRetryableServerFailure(RuntimeException("API 502 bad gateway")))
        assertFalse(isRetryableServerFailure(RuntimeException("API 400 bad request")))
    }

    @Test
    fun `local placeholders resolve to uploaded ids in order`() {
        assertEquals(
            listOf(11L, 42L, 12L, 43L),
            resolvePictureIds(listOf(11L, -5L, 12L, -9L), mapOf(-5L to 42L, -9L to 43L)),
        )
    }

    @Test
    fun `unresolved placeholders pass through for the server to refuse`() {
        assertEquals(listOf(-1L, 7L), resolvePictureIds(listOf(-1L, 7L), emptyMap()))
    }

    @Test
    fun `empty payload stays empty`() {
        assertEquals(emptyList<Long>(), resolvePictureIds(emptyList(), mapOf(-1L to 3L)))
    }

    @Test
    fun `account edits push before transaction ops preserving order`() {
        fun op(id: Long, kind: String) = PendingOpEntity(
            opId = id, scope = "s", kind = kind, txId = if (kind == OP_ACCOUNT_MODIFY) -id else id,
            payloadJson = "{}", baseJson = "", clientSessionId = "c$id",
            state = "PENDING", createdAt = id,
        )
        val ops = listOf(
            op(1, "CREATE"),
            op(2, OP_ACCOUNT_MODIFY),
            op(3, "UPDATE"),
            op(4, OP_ACCOUNT_MODIFY),
            op(5, "DELETE"),
        )
        assertEquals(
            listOf(2L, 4L, 1L, 3L, 5L),
            accountOpsFirst(ops).map { it.opId },
        )
    }
}
