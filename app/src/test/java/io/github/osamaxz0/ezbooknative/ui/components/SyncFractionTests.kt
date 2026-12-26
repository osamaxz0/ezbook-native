package io.github.osamaxz0.ezbooknative.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncFractionTests {

    @Test
    fun `parses a trailing count`() {
        assertEquals(0.5f, syncFraction("Syncing months 2/4\u2026")!!, 1e-6f)
        assertEquals(0.75f, syncFraction("Syncing months 3/4\u2026")!!, 1e-6f)
        assertEquals(1f, syncFraction("Syncing months 4/4\u2026")!!, 1e-6f)
        assertEquals(0f, syncFraction("Syncing months 0/4\u2026")!!, 1e-6f)
    }

    @Test
    fun `ellipsis is optional`() {
        assertEquals(0.5f, syncFraction("Syncing months 2/4")!!, 1e-6f)
    }

    @Test
    fun `lines without a count stay indeterminate`() {
        assertNull(syncFraction("Syncing\u2026"))
        assertNull(syncFraction("Syncing accounts\u2026"))
        assertNull(syncFraction("Syncing months\u2026"))
        assertNull(syncFraction("Syncing changes\u2026"))
        assertNull(syncFraction("1 change waiting to sync"))
        assertNull(syncFraction("4 changes couldn't sync"))
    }

    @Test
    fun `dates never read as progress`() {
        assertNull(syncFraction("Synced on 12/31/2026"))
        assertNull(syncFraction("Synced on 31/12/2026"))
    }

    @Test
    fun `invalid counts are refused`() {
        assertNull(syncFraction("Syncing months 5/4\u2026"))
        assertNull(syncFraction("Syncing months 2/0\u2026"))
    }
}
