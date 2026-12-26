package io.github.osamaxz0.ezbooknative.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupRulesTests {

    // ── preferences ──────────────────────────────────────────────────────

    @Test fun exportNeverIncludesSecretsOrSecuritySettings() {
        val all = mapOf<String, Any?>(
            "token" to "ebk-1-secret",
            "server_profiles" to "[{\"accounts\":[{\"token\":\"x\"}]}]",
            "base_url" to "https://fin.example.dev",
            "active_profile_id" to "p",
            "active_account_id" to "a",
            "auto_lock_minutes" to 5,
            "shake_to_hide" to true,
            "last_bg_at" to 1L,
            "theme_mode" to 2,
            "amoled" to true,
        )
        val out = BackupRules.exportablePrefs(all)
        assertEquals(setOf("theme_mode", "amoled"), out.map { it.key }.toSet())
    }

    @Test fun exportDropsWhitelistedKeysWithTheWrongType() {
        val out = BackupRules.exportablePrefs(mapOf("theme_mode" to "dark", "amoled" to 1))
        assertTrue(out.isEmpty())
    }

    @Test fun restoreAppliesOnlyKnownKeysWithMatchingTypes() {
        val incoming = listOf(
            BackupPref("theme_mode", BackupPref.TYPE_INT, 1),
            BackupPref("amoled", BackupPref.TYPE_BOOL, true),
            BackupPref("token", BackupPref.TYPE_STRING, "stolen"),
            BackupPref("auto_lock_minutes", BackupPref.TYPE_INT, 0),
            BackupPref("theme_index", BackupPref.TYPE_BOOL, true), // right key, wrong type
            BackupPref("from_the_future", BackupPref.TYPE_INT, 9),
        )
        val ok = BackupRules.applicablePrefs(incoming)
        assertEquals(listOf("theme_mode", "amoled"), ok.map { it.key })
    }

    // ── servers ──────────────────────────────────────────────────────────

    @Test fun onlyHttpServersAreRestorable() {
        assertTrue(BackupRules.isRestorableServerUrl("https://fin.example.dev"))
        assertTrue(BackupRules.isRestorableServerUrl("  HTTP://10.0.0.5:8895/ "))
        assertFalse(BackupRules.isRestorableServerUrl("local://"))
        assertFalse(BackupRules.isRestorableServerUrl("file:///sdcard/x"))
        assertFalse(BackupRules.isRestorableServerUrl("javascript:alert(1)"))
        assertFalse(BackupRules.isRestorableServerUrl("https://"))
        assertFalse(BackupRules.isRestorableServerUrl(""))
    }

    @Test fun newProfilesSkipsSavedDuplicatesAndBadUrls() {
        val incoming = listOf(
            BackupProfile("Home", "https://fin.example.dev/", listOf("osama")),
            BackupProfile("Home again", "HTTPS://FIN.EXAMPLE.DEV", listOf("osama")), // dup inside the file
            BackupProfile("Work", "https://work.example.com", emptyList()),
            BackupProfile("Saved already", "https://saved.example.com", emptyList()),
            BackupProfile("Bad", "local://", emptyList()),
        )
        val added = BackupRules.newProfiles(incoming, listOf("https://saved.example.com/"))
        assertEquals(listOf("Home", "Work"), added.map { it.label })
    }

    // ── meta ─────────────────────────────────────────────────────────────

    @Test fun metaRestoreDropsStampsAndOddKeys() {
        val meta = mapOf(
            "local_name" to "Mine", "currency" to "EGP", "cats_manage_2" to "[]",
            "month_at_2026-12" to "123", "accounts_at" to "456",
            "bad key!" to "x", "" to "y",
        )
        assertEquals(setOf("local_name", "currency", "cats_manage_2"), BackupRules.restorableMeta(meta).keys)
    }

    // ── ledger consistency ───────────────────────────────────────────────

    @Test fun backupProfile_readsLegacySingleUsername() {
        val p = BackupProfile.fromJson(org.json.JSONObject("""{"label":"Home","url":"https://x","username":"osama"}"""))
        assertEquals(listOf("osama"), p.usernames)
    }

    @Test fun backupProfile_roundTripsMultipleUsernames() {
        val p = BackupProfile("Home", "https://x", listOf("osama", "alex"))
        val r = BackupProfile.fromJson(p.toJson())
        assertEquals(listOf("osama", "alex"), r.usernames)
    }

    private fun acct(id: Long) = BackupAccount(
        id, 0, "A$id", "EGP", 0, true, false, false, null, null, 1, null, 1, null, null, 0,
    )

    private fun tx(id: Long) = BackupTx(
        id, "2026-12", 3, 1L, 1L, 0, -100, null, null, null, null, null, 0, null, null, null, 0,
        null, null, null, 0, null, null, null, null, "", true, null, null,
    )

    private fun ledger(
        accounts: List<BackupAccount> = listOf(acct(1)),
        txs: List<BackupTx> = listOf(tx(1)),
        tags: List<BackupTag> = emptyList(),
        pics: List<BackupPicture> = emptyList(),
        avatar: String? = null,
    ) = BackupLedger("L", "EGP", accounts, txs, tags, pics, avatar, emptyMap())

    private fun assertCorrupt(l: BackupLedger) {
        try {
            BackupRules.validateLedger(l)
            fail("expected CorruptBackupException")
        } catch (e: CorruptBackupException) {
            assertTrue(e.message!!.contains("inconsistent"))
        }
    }

    @Test fun consistentLedgerPasses() {
        BackupRules.validateLedger(
            ledger(
                tags = listOf(BackupTag(1, 10, "t", false)),
                pics = listOf(BackupPicture(1, -1, "p1.jpg"), BackupPicture(1, -2, null)),
                avatar = "avatar.png",
            ),
        )
    }

    @Test fun duplicateIdsAreRejected() {
        assertCorrupt(ledger(accounts = listOf(acct(1), acct(1))))
        assertCorrupt(ledger(txs = listOf(tx(1), tx(1))))
        assertCorrupt(ledger(tags = listOf(BackupTag(1, 10, "a", false), BackupTag(1, 10, "b", false))))
        assertCorrupt(ledger(pics = listOf(BackupPicture(1, -1, "p1.jpg"), BackupPicture(1, -1, "p2.jpg"))))
    }

    @Test fun childrenOfMissingTransactionsAreRejected() {
        assertCorrupt(ledger(tags = listOf(BackupTag(99, 10, "t", false))))
        assertCorrupt(ledger(pics = listOf(BackupPicture(99, -1, "p1.jpg"))))
    }

    @Test fun aSharedPhotoFileIsRejected() {
        assertCorrupt(ledger(pics = listOf(BackupPicture(1, -1, "p1.jpg"), BackupPicture(1, -2, "p1.jpg"))))
        assertCorrupt(ledger(pics = listOf(BackupPicture(1, -1, "avatar.png")), avatar = "avatar.png"))
    }
}
