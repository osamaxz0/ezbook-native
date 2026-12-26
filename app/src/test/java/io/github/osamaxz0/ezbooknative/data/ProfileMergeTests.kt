package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileMergeTests {

    // ── Gotcha: a restored backup keeps tokenless "Needs sign in" shells.
    // Re-signing in matched the placeholder (stableKey is the username) but
    // the merge kept its EMPTY token, so the profile loaded nothing
    // ("No profile loaded") while the server calls themselves succeeded.
    // The fresh token must always win.
    // ────────────────────────────────────────────────────────────────────

    @Test
    fun `re-sign-in into a tokenless placeholder keeps its identity but takes the fresh token`() {
        val placeholder = ServerAccount(
            id = "a1",
            label = "demo_maya",
            token = "",
            username = "demo_maya",
        )

        val merged = mergeSignedInAccount(placeholder, label = "", token = "fresh", username = "demo_maya")

        assertEquals("a1", merged.id)
        assertEquals("demo_maya", merged.label)
        assertEquals("fresh", merged.token)
        assertEquals("demo_maya", merged.username)
    }

    @Test
    fun `a repeat sign-in replaces the stored token and the label`() {
        val existing = ServerAccount(id = "a1", label = "me", token = "old", username = "me")

        val merged = mergeSignedInAccount(existing, label = "New label", token = "new", username = null)

        assertEquals("New label", merged.label)
        assertEquals("new", merged.token)
        assertEquals("me", merged.username) // a null username keeps the known one
    }

    @Test
    fun `blank label and username do not erase stored values`() {
        val existing = ServerAccount(id = "a1", label = "me", token = "old", username = "me")

        val merged = mergeSignedInAccount(existing, label = "  ", token = "new", username = "  ")

        assertEquals("me", merged.label)
        assertEquals("me", merged.username)
        assertEquals("new", merged.token)
    }
}
