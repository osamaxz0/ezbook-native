package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalProfileTests {

    // ── Gotcha: the local profile's account has a BLANK token by design.
    // loadProfiles used to skip blank-token accounts, which would have
    // orphaned the ledger on the first reload (and let the scope prune
    // delete its data). buildLocalProfile pins the shape that exception
    // keys on: profile id "local", account id = the ledger id.
    // ────────────────────────────────────────────────────────────────────

    @Test
    fun `local profile shape - id local, one tokenless account, active`() {
        val profile = buildLocalProfile("  Household  ", "ledger-123")

        assertEquals(LOCAL_PROFILE_ID, profile.id)
        assertEquals("local", profile.id)
        assertEquals(LOCAL_PROFILE_URL, profile.url)
        assertEquals("Household", profile.name)
        assertEquals(1, profile.accounts.size)

        val account = profile.accounts.single()
        assertEquals("ledger-123", account.id)
        assertEquals("Household", account.label)
        assertEquals("", account.token)
        assertNull(account.username)
        assertEquals("ledger-123", profile.activeAccountId)
        assertEquals(account, profile.activeAccount())
    }

    @Test
    fun `local scope is local-colon-ledgerId`() {
        val profile = buildLocalProfile("Household", "ledger-123")
        assertEquals("local:ledger-123", localScopeKey(profile))
    }

    @Test
    fun `blank ledger name falls back to the default`() {
        assertEquals(DEFAULT_LOCAL_LEDGER_NAME, buildLocalProfile("", "x").name)
        assertEquals(DEFAULT_LOCAL_LEDGER_NAME, buildLocalProfile("   ", "x").name)
        assertEquals("My ledger", DEFAULT_LOCAL_LEDGER_NAME)
        assertEquals("", buildLocalProfile("  ", "x").accounts.single().token)
    }

    @Test
    fun `only the local profile id counts as local`() {
        val server = ServerProfile(
            id = "uuid-server",
            name = "fin",
            url = "https://fin.example",
            accounts = listOf(ServerAccount(id = "a1", label = "alex", token = "tok")),
            activeAccountId = "a1",
        )
        assertFalse(server.isLocal)
        assertNull(localScopeKey(server))
        assertNull(localScopeKey(null))
        assertTrue(buildLocalProfile("Mine", "l1").isLocal)
    }

    @Test
    fun `currency normalisation trims, uppercases and defaults blank to USD`() {
        assertEquals("EGP", normalisedLocalCurrency(" egp "))
        assertEquals("USD", normalisedLocalCurrency(""))
        assertEquals("USD", normalisedLocalCurrency("   "))
    }
}
