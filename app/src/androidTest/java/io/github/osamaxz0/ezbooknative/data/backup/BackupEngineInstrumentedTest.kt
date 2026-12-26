package io.github.osamaxz0.ezbooknative.data.backup

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.github.osamaxz0.ezbooknative.data.LedgerMirror
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.db.AccountEntity
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb
import io.github.osamaxz0.ezbooknative.data.db.MetaEntity
import io.github.osamaxz0.ezbooknative.data.db.TxEntity
import io.github.osamaxz0.ezbooknative.data.db.TxPictureEntity
import io.github.osamaxz0.ezbooknative.data.db.TxTagEntity
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.data.isLocalProfile
import io.github.osamaxz0.ezbooknative.data.localScopeKey
import io.github.osamaxz0.ezbooknative.data.pendingPhotoDir
import io.github.osamaxz0.ezbooknative.data.saveProfiles
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class BackupEngineInstrumentedTest {

    private lateinit var ctx: Context
    private lateinit var store: TokenStore
    private lateinit var mirror: LedgerMirror
    private lateinit var scope: String
    private lateinit var profilesBackup: String
    private var activeProfileBackup: String? = null
    private var activeAccountBackup: String? = null
    private var baseUrlBackup: String = ""
    private var tokenBackup: String? = null
    private val createdFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
        store = TokenStore(ctx)
        mirror = LedgerMirror(ctx)
        scope = "local:test-${UUID.randomUUID()}"
        profilesBackup = store.prefs.getString("server_profiles", "[]") ?: "[]"
        activeProfileBackup = store.activeProfileId
        activeAccountBackup = store.activeAccountId
        baseUrlBackup = store.baseUrl
        tokenBackup = store.token
        BackupEngine.testFailRestoreScope = null
    }

    @After
    fun tearDown() {
        BackupEngine.testFailRestoreScope = null
        runCatching { LedgerDb.get(ctx).dao().deleteScope(scope) }
        runCatching {
            val before = org.json.JSONArray(profilesBackup)
            val beforeLocalIds = mutableSetOf<String>()
            for (i in 0 until before.length()) {
                val o = before.optJSONObject(i) ?: continue
                if (o.optString("id") != "local") continue
                val arr = o.optJSONArray("accounts") ?: continue
                for (k in 0 until arr.length()) {
                    arr.optJSONObject(k)?.optString("id")?.takeIf { it.isNotBlank() }?.let(beforeLocalIds::add)
                }
            }
            store.loadProfiles().filter { it.id == "local" }.forEach { p ->
                p.accounts.forEach { a ->
                    if (a.id !in beforeLocalIds) {
                        LedgerDb.get(ctx).dao().deleteScope("local:${a.id}")
                        io.github.osamaxz0.ezbooknative.core.AvatarStore.forget(ctx, "local:${a.id}")
                    }
                }
            }
            store.prefs.edit().putString("server_profiles", profilesBackup).apply()
            store.activeProfileId = activeProfileBackup
            store.activeAccountId = activeAccountBackup
            store.baseUrl = baseUrlBackup
            store.token = tokenBackup
        }
        createdFiles.forEach { runCatching { it.delete() } }
    }

    @Test
    fun exportVerifyWipeRestore_roundTripMatches() {
        val photo = File(pendingPhotoDir(ctx), "test-photo-${UUID.randomUUID()}.jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        }
        createdFiles += photo

        val accounts = listOf(
            AccountEntity(scope, 1L, 0, "Cash", "USD", 1000L, 1000L, true, false, false, null, null, 1, null, 1, null, null, 0),
            AccountEntity(scope, 2L, 1, "Card", "USD", -200L, -200L, true, true, false, null, null, 2, null, 2, null, null, 0),
        )
        val txs = listOf(
            TxEntity(scope, 10L, "2026-12", 3, 1766100000L, 0L, 0, -500L, null, 9L, "Food", "ff0000", "1", 1, "Cash", "00ff00", "2", 1, null, null, null, 0, 1L, null, "USD", null, "lunch", true, null, null),
            TxEntity(scope, 11L, "2026-12", 2, 1766101000L, 0L, 0, 2000L, null, 8L, "Salary", "0000ff", "3", 1, "Cash", "00ff00", "2", 1, null, null, null, 0, 1L, null, "USD", null, "pay", true, null, null),
        )
        val tags = listOf(TxTagEntity(scope, 10L, 77L, "food", false))
        val pictures = listOf(TxPictureEntity(scope, 10L, 5L, photo.absolutePath))
        val meta = listOf(MetaEntity(scope, "local_name", "Test ledger"), MetaEntity(scope, "currency", "USD"))

        LedgerDb.get(ctx).dao().restoreScope(scope, accounts, txs, tags, pictures, meta)
        mirror.writeAccounts(scope, LedgerRepo.recomputeBalancesPure(mirror.readAccounts(scope).orEmpty(), mirror.allTxs(scope)), touchStamp = false)

        val out = ByteArrayOutputStream()
        val summary = BackupEngine.export(
            ctx = ctx,
            store = store,
            ledgerScope = scope,
            includeSettings = false,
            passphrase = "pw".toCharArray(),
            out = out,
        )
        assertEquals(2, summary.transactions)
        assertEquals(1, summary.photos)
        assertEquals(0, summary.missingPhotos)

        val bytes = out.toByteArray()
        BackupEngine.verify(ByteArrayInputStream(bytes), "pw".toCharArray())

        LedgerDb.get(ctx).dao().deleteScope(scope)
        assertTrue(mirror.allTxs(scope).isEmpty())

        val beforeProfiles = store.loadProfiles()
        val result = BackupEngine.restore(
            ctx = ctx,
            store = store,
            input = ByteArrayInputStream(bytes),
            passphrase = "pw".toCharArray(),
            options = RestoreOptions(restoreLedger = true, restoreSettings = false),
        )
        assertTrue(result.ledgerRestored)
        assertEquals(2, result.transactions)
        assertEquals(1, result.photos)

        // restore goes into the active/new local profile scope
        val restoredProfile = store.loadProfiles().firstOrNull { it.isLocalProfile() }
        assertNotNull(restoredProfile)
        val restoredScope = localScopeKey(restoredProfile!!)
        assertNotNull(restoredScope)
        val rs = restoredScope!!
        createdFiles += File(pendingPhotoDir(ctx), "") // marker no-op

        val restoredAccounts = mirror.readAccounts(rs).orEmpty().sortedBy { it.id }
        val restoredTxs = mirror.allTxs(rs).sortedBy { it.id }
        val restoredPics = LedgerDb.get(ctx).dao().allScopePictures(rs)
        assertEquals(2, restoredAccounts.size)
        assertEquals(2, restoredTxs.size)
        assertEquals(1, restoredPics.size)

        // balances recomputed from opening + txs (Cash: 1000 - 500 + 2000 = 2500, Card: -200)
        assertEquals(listOf(2500L, -200L), restoredAccounts.map { it.balanceMinor })

        val restoredPhoto = File(restoredPics.single().originalUrl)
        createdFiles += restoredPhoto
        assertTrue(restoredPhoto.isFile)
        assertTrue(restoredPhoto.readBytes().contentEquals(byteArrayOf(1, 2, 3, 4, 5)))

        // cleanup restored local profile data
        runCatching { LedgerDb.get(ctx).dao().deleteScope(rs) }
    }

    @Test
    fun truncatedArchive_failsValidation() {
        val out = ByteArrayOutputStream()
        BackupEngine.export(ctx, store, ledgerScope = null, includeSettings = true, passphrase = null, out = out)
        val bytes = out.toByteArray()
        val truncated = bytes.copyOf((bytes.size / 2).coerceAtLeast(1))
        try {
            BackupEngine.restore(ctx, store, ByteArrayInputStream(truncated), null, RestoreOptions(restoreLedger = false, restoreSettings = true))
            fail("expected failure")
        } catch (_: Throwable) {
            // expected
        }
    }

    @Test
    fun restoreScopeFailure_keepsExistingDbState() {
        val photo = File(pendingPhotoDir(ctx), "test-photo-${UUID.randomUUID()}.jpg").apply { writeBytes(byteArrayOf(9, 9, 9)) }
        createdFiles += photo
        val accounts = listOf(AccountEntity(scope, 1L, 0, "Cash", "USD", 0L, 0L, true, false, false, null, null, 1, null, 1, null, null, 0))
        val txs = listOf(TxEntity(scope, 10L, "2026-12", 3, 1766100000L, 0L, 0, -100L, null, null, null, null, null, 0, "Cash", null, null, 0, null, null, null, 0, 1L, null, "USD", null, "", true, null, null))
        val pictures = listOf(TxPictureEntity(scope, 10L, 5L, photo.absolutePath))
        LedgerDb.get(ctx).dao().restoreScope(scope, accounts, txs, emptyList(), pictures, listOf(MetaEntity(scope, "local_name", "X"), MetaEntity(scope, "currency", "USD")))

        val out = ByteArrayOutputStream()
        BackupEngine.export(ctx, store, scope, false, null, out)
        val bytes = out.toByteArray()

        val beforePhotos = LedgerDb.get(ctx).dao().allScopePictures(scope).map { it.originalUrl }
        val beforeTxCount = mirror.allTxs(scope).size
        BackupEngine.testFailRestoreScope = { throw RuntimeException("boom") }
        try {
            BackupEngine.restore(ctx, store, ByteArrayInputStream(bytes), null, RestoreOptions(restoreLedger = true, restoreSettings = false))
            fail("expected")
        } catch (e: RuntimeException) {
            assertEquals("boom", e.message)
        }
        val afterPhotos = LedgerDb.get(ctx).dao().allScopePictures(scope).map { it.originalUrl }
        assertEquals(beforePhotos, afterPhotos)
        assertEquals(beforeTxCount, mirror.allTxs(scope).size)
        assertTrue(beforePhotos.all { File(it).isFile || it.isBlank() })
    }
}
