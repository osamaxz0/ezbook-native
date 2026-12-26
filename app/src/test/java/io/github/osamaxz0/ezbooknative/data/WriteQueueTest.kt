package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.osamaxz0.ezbooknative.data.db.PendingOpEntity

class WriteQueueTest {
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
