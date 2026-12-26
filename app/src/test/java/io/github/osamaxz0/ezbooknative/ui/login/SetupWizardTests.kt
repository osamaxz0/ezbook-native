package io.github.osamaxz0.ezbooknative.ui.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.osamaxz0.ezbooknative.data.ServerAccount
import io.github.osamaxz0.ezbooknative.data.ServerProfile

class SetupWizardTests {

    private fun serverProfile(accounts: Int = 0) = ServerProfile(
        id = "p1",
        name = "Server",
        url = "https://fin.example.com",
        accounts = List(accounts) { i -> ServerAccount(id = "a$i", label = "A$i", token = "t$i") },
        activeAccountId = if (accounts > 0) "a0" else null,
    )

    private fun localProfile() = ServerProfile(
        id = "local",
        name = "My ledger",
        url = "local://",
        accounts = listOf(ServerAccount(id = "l1", label = "My ledger", token = "")),
        activeAccountId = "l1",
    )

    @Test
    fun `brand-new install signed out with no profiles gets the wizard`() {
        assertTrue(isFirstRunWizard(signedIn = false, profiles = emptyList()))
    }

    @Test
    fun `signed-out returning user keeps the bare login`() {
        assertFalse(isFirstRunWizard(signedIn = false, profiles = listOf(serverProfile(accounts = 1))))
        assertFalse(isFirstRunWizard(signedIn = false, profiles = listOf(localProfile())))
    }

    @Test
    fun `signed-in user never gets the wizard`() {
        assertFalse(isFirstRunWizard(signedIn = true, profiles = emptyList()))
        assertFalse(isFirstRunWizard(signedIn = true, profiles = listOf(serverProfile(accounts = 1))))
    }

    @Test
    fun `empty server shell does not trap user on bare login`() {
        // Regression: deleting the last local ledger left a stale server
        // profile with no accounts; the wizard should show, not the bare
        // server prompt.
        assertTrue(isFirstRunWizard(signedIn = false, profiles = listOf(serverProfile(accounts = 0))))
    }

    // ── Gotcha (0.94.x): the wizard's mode choice only exists on the FIRST
    // run. A returning user (profiles saved, signed out) keeps the bare
    // login — the local/server choice must never ambush them, and a local
    // profile counts as a saved profile for this predicate.
    // ─────────────────────────────────────────────────────────────────────

    @Test
    fun `server mode ends on the profile page after sign-in`() {
        assertEquals(
            listOf(
                WizardStep.Mode,
                WizardStep.Welcome,
                WizardStep.Server,
                WizardStep.SignIn,
                WizardStep.Profile,
            ),
            wizardStepsFor(SetupMode.Server),
        )
    }

    @Test
    fun `local mode drops the server pages and ends at the local ledger`() {
        assertEquals(
            listOf(WizardStep.Mode, WizardStep.Welcome, WizardStep.LocalLedger),
            wizardStepsFor(SetupMode.Local),
        )
    }

    @Test
    fun `mode choice is the first step in both flows`() {
        assertEquals(WizardStep.Mode, wizardStepsFor(SetupMode.Server).first())
        assertEquals(WizardStep.Mode, wizardStepsFor(SetupMode.Local).first())
    }

    @Test
    fun `every step has a header title`() {
        WizardStep.entries.forEach { step ->
            assertTrue(wizardStepTitle(step).isNotBlank())
        }
        assertEquals("Getting started", wizardStepTitle(WizardStep.Mode))
        assertEquals("Your profile", wizardStepTitle(WizardStep.Profile))
        assertEquals("Your ledger", wizardStepTitle(WizardStep.LocalLedger))
    }

    @Test
    fun `unknown or missing saved mode falls back to the server flow`() {
        assertEquals(SetupMode.Server, setupModeOf(null))
        assertEquals(SetupMode.Server, setupModeOf(""))
        assertEquals(SetupMode.Server, setupModeOf("nonsense"))
        assertEquals(SetupMode.Local, setupModeOf(SetupMode.Local.name))
        assertEquals(SetupMode.Server, setupModeOf(SetupMode.Server.name))
    }

    @Test
    fun `default local currency prefers the device currency when offered`() {
        val options = listOf("EGP" to "Egyptian pound", "USD" to "US dollar")
        assertEquals("EGP", defaultLocalCurrency(options, "EGP"))
        assertEquals("EGP", defaultLocalCurrency(options, "egp"))
    }

    @Test
    fun `default local currency falls back to USD then to the first option`() {
        val options = listOf("EGP" to "Egyptian pound", "USD" to "US dollar")
        assertEquals("USD", defaultLocalCurrency(options, "JPY"))
        assertEquals("USD", defaultLocalCurrency(options, null))
        assertEquals("EGP", defaultLocalCurrency(listOf("EGP" to "Egyptian pound"), "JPY"))
        assertEquals("USD", defaultLocalCurrency(emptyList(), "JPY"))
    }
}
