package io.github.osamaxz0.ezbooknative.data.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupArchiveTests {
    @get:Rule val tmp = TemporaryFolder()

    private val pass = "hunter2 hunter2".toCharArray()
    // Incompressible, and bigger than one crypto block, so a mid-file cut lands inside it.
    private val photoA = ByteArray(70_000).also { java.util.Random(7).nextBytes(it) }
    private val photoB = byteArrayOf(1, 2, 3)

    private fun account(id: Long) = BackupAccount(
        id = id, ord = id.toInt(), name = "Cash $id", currency = "EGP", initialBalanceMinor = 12_500,
        isAsset = true, isLiability = false, hidden = false, parentName = null, parentId = null,
        category = 1, comment = null, type = 1, color = "#ff8800", iconId = "1", iconType = 1,
    )

    private fun tx(id: Long, type: Int = 3) = BackupTx(
        id = id, ym = "2026-12", type = type, time = 1_797_000_000L + id, timeSequenceId = id * 1000,
        utcOffset = 120, sourceAmount = -4_550, destinationAmount = null, categoryId = 7,
        categoryName = "Food", categoryColor = "#00aa00", categoryIconId = "5", categoryIconType = 1,
        accountName = "Cash 1", accountColor = null, accountIconId = null, accountIconType = 0,
        destinationAccountName = null, destinationAccountColor = null, destinationAccountIconId = null,
        destinationAccountIconType = 0, sourceAccountId = 1, destinationAccountId = null,
        sourceCurrency = "EGP", destinationCurrency = null, comment = "lunch \u201Cwith\u201D \u00E9\u4E2D",
        editable = true, latitude = 31.2001, longitude = 29.9187,
    )

    private fun ledger() = BackupLedger(
        name = "My ledger", currency = "EGP",
        accounts = listOf(account(1), account(2)),
        transactions = listOf(tx(1), tx(2, type = 2)),
        tags = listOf(BackupTag(1, 10, "work", false), BackupTag(2, 11, "trip", true)),
        pictures = listOf(
            BackupPicture(1, -123L, "0001.jpg"),
            BackupPicture(1, -124L, "0002.jpg"),
            BackupPicture(2, -125L, null), // bytes were already gone at export
        ),
        meta = linkedMapOf("local_name" to "My ledger", "currency" to "EGP", "cats_3" to "[{\"id\":7}]"),
    )

    private fun settings() = BackupSettings(
        prefs = listOf(
            BackupPref("haptics", BackupPref.TYPE_BOOL, true),
            BackupPref("theme_index", BackupPref.TYPE_INT, 3),
            BackupPref("big", BackupPref.TYPE_LONG, 5_000_000_000L),
            BackupPref("scale", BackupPref.TYPE_FLOAT, 1.5f),
            BackupPref("lang", BackupPref.TYPE_STRING, "ar"),
            BackupPref("set", BackupPref.TYPE_STRING_SET, listOf("a", "b")),
        ),
        profiles = listOf(BackupProfile("Home", "https://fin.example.dev", listOf("osama"))),
    )

    private fun manifest(l: BackupLedger?, s: BackupSettings?, formatVersion: Int = BackupFormat.CURRENT) =
        BackupManifest(
            formatVersion = formatVersion, appVersionName = "0.99.1", appVersionCode = 374, dbSchemaVersion = 5,
            createdAtMs = 1_797_000_000_000L, ledgerName = l?.name ?: "", currency = l?.currency ?: "",
            accountCount = l?.accounts?.size ?: 0, transactionCount = l?.transactions?.size ?: 0,
            tagCount = l?.tags?.size ?: 0, pictureCount = l?.pictures?.count { it.file != null } ?: 0,
            hasLedger = l != null, hasSettings = s != null,
        )

    private fun build(
        passphrase: CharArray?,
        l: BackupLedger? = ledger(),
        s: BackupSettings? = settings(),
        m: BackupManifest = manifest(l, s),
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        BackupArchiveWriter(bytes, passphrase, iterations = 1000).use { w ->
            w.writeManifest(m)
            if (l != null) w.writeLedger(l)
            if (s != null) w.writeSettings(s)
            if (l != null) {
                w.writePicture("0001.jpg", ByteArrayInputStream(photoA))
                w.writePicture("0002.jpg", ByteArrayInputStream(photoB))
            }
        }
        return bytes.toByteArray()
    }

    private fun read(file: ByteArray, passphrase: CharArray?) =
        BackupArchive.read(ByteArrayInputStream(file), passphrase, tmp.newFolder())

    private fun assertRoundTrip(passphrase: CharArray?) {
        val c = read(build(passphrase), passphrase)
        assertEquals(ledger(), c.ledger)
        assertEquals(settings(), c.settings)
        assertEquals(manifest(ledger(), settings()), c.manifest)
        assertEquals(setOf("0001.jpg", "0002.jpg"), c.pictureFiles.keys)
        assertArrayEquals(photoA, c.pictureFiles.getValue("0001.jpg").readBytes())
        assertArrayEquals(photoB, c.pictureFiles.getValue("0002.jpg").readBytes())
    }

    @Test fun plainRoundTrip() = assertRoundTrip(null)

    @Test fun encryptedRoundTrip() = assertRoundTrip(pass)

    @Test fun nullableFieldsSurviveTheJsonRoundTrip() {
        val c = read(build(null), null)
        val t = c.ledger!!.transactions[0]
        assertNull(t.destinationAmount)
        assertNull(t.accountColor)
        assertEquals(31.2001, t.latitude!!, 0.0)
        assertNull(c.ledger.accounts[0].comment)
        assertNull(c.ledger.pictures[2].file)
    }

    @Test fun manifestCanBeReadWithoutTheRest() {
        val m = BackupArchive.readManifest(ByteArrayInputStream(build(pass)), pass)
        assertEquals("My ledger", m.ledgerName)
        assertEquals(2, m.transactionCount)
        assertEquals(2, m.pictureCount)
    }

    @Test fun encryptedArchiveNeedsTheRightPassphrase() {
        val file = build(pass)
        try {
            read(file, null)
            fail("expected PassphraseRequiredException")
        } catch (e: PassphraseRequiredException) {
            // expected
        }
        try {
            read(file, "nope nope nope".toCharArray())
            fail("expected WrongPassphraseException")
        } catch (e: WrongPassphraseException) {
            // expected
        }
    }

    @Test fun ledgerlessSettingsOnlyArchiveRoundTrips() {
        val s = settings()
        val c = read(build(null, l = null, s = s), null)
        assertNull(c.ledger)
        assertEquals(s, c.settings)
        assertTrue(c.pictureFiles.isEmpty())
    }

    @Test fun newerFormatIsRefusedWithAClearMessage() {
        val file = build(null, m = manifest(ledger(), settings(), formatVersion = BackupFormat.CURRENT + 1))
        for (attempt in 0..1) {
            try {
                if (attempt == 0) read(file, null) else BackupArchive.readManifest(ByteArrayInputStream(file), null)
                fail("expected UnsupportedBackupException")
            } catch (e: UnsupportedBackupException) {
                assertTrue(e.message!!.contains("newer version"))
            }
        }
    }

    @Test fun manifestCountMismatchIsCorrupt() {
        val bad = manifest(ledger(), settings()).copy(transactionCount = 99)
        try {
            read(build(null, m = bad), null)
            fail("expected CorruptBackupException")
        } catch (e: CorruptBackupException) {
            assertTrue(e.message!!.contains("manifest"))
        }
    }

    @Test fun missingPhotoIsCorrupt() {
        // Ledger references 0001.jpg and 0002.jpg but only one is written.
        val l = ledger()
        val bytes = ByteArrayOutputStream()
        BackupArchiveWriter(bytes, null).use { w ->
            w.writeManifest(manifest(l, null))
            w.writeLedger(l)
            w.writePicture("0001.jpg", ByteArrayInputStream(photoA))
        }
        try {
            read(bytes.toByteArray(), null)
            fail("expected CorruptBackupException")
        } catch (e: CorruptBackupException) {
            assertTrue(e.message!!.contains("photos"))
        }
    }

    @Test fun traversalPictureNamesAreRejected() {
        for (evil in listOf("../evil.jpg", "..", "a/b.jpg", "a\\b.jpg", ".hidden", "a..b.jpg")) {
            val bytes = ByteArrayOutputStream()
            // Build a hostile zip by hand: valid manifest first, then the bad entry.
            ZipOutputStream(BackupCrypto.openWriter(bytes, null)).use { zip ->
                zip.putNextEntry(ZipEntry(BackupArchive.MANIFEST))
                zip.write(manifest(null, null).toJson().toString().toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(BackupArchive.PICTURES_DIR + evil))
                zip.write(byteArrayOf(1))
                zip.closeEntry()
            }
            val outDir = tmp.newFolder()
            try {
                BackupArchive.read(ByteArrayInputStream(bytes.toByteArray()), null, outDir)
                fail("expected rejection of \"$evil\"")
            } catch (e: CorruptBackupException) {
                // expected
            }
            assertEquals("nothing may be written for \"$evil\"", 0, outDir.listFiles()?.size ?: 0)
            assertFalse(java.io.File(outDir.parentFile, "evil.jpg").exists())
        }
    }

    @Test fun writerRefusesUnsafeAndDuplicateNames() {
        val w = BackupArchiveWriter(ByteArrayOutputStream(), null)
        w.writeManifest(manifest(null, null))
        try {
            w.writePicture("../x.jpg", ByteArrayInputStream(photoB))
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
        w.writePicture("ok.jpg", ByteArrayInputStream(photoB))
        try {
            w.writePicture("ok.jpg", ByteArrayInputStream(photoB))
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
        w.close()
    }

    @Test fun manifestMustComeFirst() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(BackupCrypto.openWriter(bytes, null)).use { zip ->
            zip.putNextEntry(ZipEntry(BackupArchive.LEDGER))
            zip.write(ledger().toJson().toString().toByteArray())
            zip.closeEntry()
        }
        try {
            read(bytes.toByteArray(), null)
            fail("expected CorruptBackupException")
        } catch (e: CorruptBackupException) {
            assertTrue(e.message!!.contains("manifest"))
        }
    }

    @Test fun truncatedArchivesFailCleanlyWithTypedErrors() {
        for (passphrase in listOf<CharArray?>(null, pass)) {
            val file = build(passphrase)
            // A plain zip is read front to back, so cutting only its trailing
            // central directory is harmless; encrypted files fail on any cut.
            val cuts = if (passphrase == null) listOf(file.size / 2) else listOf(10, 200, file.size / 2)
            for (cut in cuts) {
                try {
                    read(file.copyOf(file.size - cut), passphrase)
                    fail("expected a failure (cut $cut, encrypted=${passphrase != null})")
                } catch (e: IOException) {
                    assertTrue(
                        "untyped failure: ${e::class.java.name}",
                        e is CorruptBackupException || e is WrongPassphraseException,
                    )
                }
            }
        }
    }

    @Test fun nonBackupFileIsRejected() {
        try {
            read("just some text, not a backup".toByteArray(), null)
            fail("expected NotABackupException")
        } catch (e: NotABackupException) {
            // expected
        }
    }

    @Test fun ledgerAvatarRoundTripsAndMustExist() {
        val withAvatar = ledger().copy(avatar = "avatar.png")
        val bytes = ByteArrayOutputStream()
        BackupArchiveWriter(bytes, null).use { w ->
            w.writeManifest(manifest(withAvatar, null))
            w.writeLedger(withAvatar)
            w.writePicture("0001.jpg", ByteArrayInputStream(photoA))
            w.writePicture("0002.jpg", ByteArrayInputStream(photoB))
            w.writePicture("avatar.png", ByteArrayInputStream(byteArrayOf(9, 9)))
        }
        val c = read(bytes.toByteArray(), null)
        assertEquals("avatar.png", c.ledger!!.avatar)
        assertArrayEquals(byteArrayOf(9, 9), c.pictureFiles.getValue("avatar.png").readBytes())

        // Same ledger but the avatar entry was never written.
        val missing = ByteArrayOutputStream()
        BackupArchiveWriter(missing, null).use { w ->
            w.writeManifest(manifest(withAvatar, null))
            w.writeLedger(withAvatar)
            w.writePicture("0001.jpg", ByteArrayInputStream(photoA))
            w.writePicture("0002.jpg", ByteArrayInputStream(photoB))
        }
        try {
            read(missing.toByteArray(), null)
            fail("expected CorruptBackupException")
        } catch (e: CorruptBackupException) {
            assertTrue(e.message!!.contains("ledger picture"))
        }
    }

    @Test fun unknownEntriesFromANewerWriterAreIgnored() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(BackupCrypto.openWriter(bytes, null)).use { zip ->
            zip.putNextEntry(ZipEntry(BackupArchive.MANIFEST))
            zip.write(manifest(null, null).toJson().toString().toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("future-thing.json"))
            zip.write("{}".toByteArray())
            zip.closeEntry()
        }
        val c = read(bytes.toByteArray(), null)
        assertNotNull(c.manifest)
        assertNull(c.ledger)
    }
}
