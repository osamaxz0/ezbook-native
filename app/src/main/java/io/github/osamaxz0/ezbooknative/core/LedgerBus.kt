package io.github.osamaxz0.ezbooknative.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Cross-activity signal that the ledger changed outside the main window.
 *
 * The quick-add overlay writes through its own [io.github.osamaxz0.ezbooknative.data.LedgerRepo],
 * and `invalidate()` only clears that instance's in-memory caches. A running
 * MainActivity therefore has no way to notice a transaction added from the
 * overlay, so the overlay bumps [revision] and AppRoot invalidates + reloads
 * when it changes.
 */
object LedgerBus {
    var revision by mutableIntStateOf(0)
        private set

    fun bump() {
        revision++
    }

    /**
     * Configuration revision (0.109.2): bumped after any category or tag write
     * (Manage / local CRUD) so every LedgerRepo instance drops its picker
     * caches and the open Add sheet reloads its pickers.
     */
    var configRevision by mutableIntStateOf(0)
        private set

    fun bumpConfig() {
        configRevision++
    }

    /**
     * Account list revision (0.109.2): bumped after an account create / edit /
     * hide / delete so the Add sheet's account picker refreshes too.
     */
    var accountsRevision by mutableIntStateOf(0)
        private set

    fun bumpAccounts() {
        accountsRevision++
    }
}
