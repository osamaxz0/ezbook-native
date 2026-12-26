package io.github.osamaxz0.ezbooknative.data.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Random

class BackupCryptoTests {
    private val pass = "correct horse battery staple".toCharArray()
    private val iterations = 1000 // production uses 600k; the header carries the count

    private fun payload(size: Int): ByteArray = ByteArray(size).also { Random(size.toLong()).nextBytes(it) }

    private fun seal(data: ByteArray, passphrase: CharArray? = pass): ByteArray {
        val bytes = ByteArrayOutputStream()
        BackupCrypto.openWriter(bytes, passphrase, iterations).use { it.write(data) }
        return bytes.toByteArray()
    }

    private fun open(file: ByteArray, passphrase: CharArray? = pass): ByteArray =
        BackupCrypto.openReader(ByteArrayInputStream(file), passphrase).readBytes()

    @Test fun plainRoundTrip() {
        for (size in listOf(0, 1, 100, BackupCrypto.CHUNK + 5)) {
            val data = payload(size)
            assertArrayEquals(data, open(seal(data, null), null))
        }
    }

    @Test fun encryptedRoundTripAcrossChunkBoundaries() {
        val c = BackupCrypto.CHUNK
        for (size in listOf(0, 1, c - 1, c, c + 1, 2 * c, 3 * c + 17)) {
            val data = payload(size)
            assertArrayEquals("size $size", data, open(seal(data)))
        }
    }

    @Test fun encryptedFileHidesThePayload() {
        val data = ByteArray(5000) { 'A'.code.toByte() }
        val file = seal(data)
        assertFalse(String(file, Charsets.ISO_8859_1).contains("AAAAAAAAAAAAAAAA"))
    }

    @Test fun twoSealsOfTheSameDataDiffer() {
        val data = payload(1000)
        assertFalse(seal(data).contentEquals(seal(data)))
    }

    @Test fun wrongPassphraseIsReportedAsSuch() {
        val file = seal(payload(1000))
        try {
            open(file, "wrong".toCharArray())
            fail("expected WrongPassphraseException")
        } catch (e: WrongPassphraseException) {
            // expected
        }
    }

    @Test fun missingPassphraseIsReportedAsSuch() {
        val file = seal(payload(10))
        try {
            open(file, null)
            fail("expected PassphraseRequiredException")
        } catch (e: PassphraseRequiredException) {
            // expected
        }
    }

    @Test fun unicodePassphraseIsNormalised() {
        // "é" as one code point vs "e" + combining acute: same passphrase after NFKC.
        val composed = "caf\u00e9".toCharArray()
        val decomposed = "cafe\u0301".toCharArray()
        val data = payload(300)
        assertArrayEquals(data, open(seal(data, composed), decomposed))
    }

    @Test fun tamperingInALaterBlockIsCorruptNotWrongPassphrase() {
        val c = BackupCrypto.CHUNK
        val file = seal(payload(3 * c))
        val bad = file.copyOf()
        bad[bad.size - 100] = (bad[bad.size - 100].toInt() xor 0x01).toByte()
        try {
            open(bad)
            fail("expected CorruptBackupException")
        } catch (e: CorruptBackupException) {
            // expected
        }
    }

    @Test fun tamperingWithTheHeaderIsRejected() {
        val file = seal(payload(500))
        val bad = file.copyOf()
        bad[6 + 4 + 3] = (bad[6 + 4 + 3].toInt() xor 0x01).toByte() // inside the salt
        try {
            open(bad)
            fail("expected a failure")
        } catch (e: WrongPassphraseException) {
            // salt change -> different key -> first block fails
        }
    }

    @Test fun truncationIsDetected() {
        val c = BackupCrypto.CHUNK
        val file = seal(payload(2 * c + 5))
        // Chop a few bytes off the end, and chop a whole trailing block.
        for (cut in listOf(20, c / 2, c + 16 + 5)) {
            try {
                open(file.copyOf(file.size - cut))
                fail("expected truncation to be detected (cut $cut)")
            } catch (e: CorruptBackupException) {
                // expected
            }
        }
    }

    @Test fun droppingExactlyTheLastFullBlockIsDetected() {
        val c = BackupCrypto.CHUNK
        val file = seal(payload(2 * c))
        val headerLen = 6 + 4 + 16 + 7
        val sealedBlock = c + 16
        // Remove the final block: what remains looks like a clean block boundary.
        val cut = file.copyOf(headerLen + sealedBlock)
        try {
            open(cut)
            fail("expected truncation to be detected")
        } catch (e: java.io.IOException) {
            // The surviving block was sealed as "not last", so its tag fails.
            // It is block 0, where a bad key and a bad block look the same.
            assertTrue(e is CorruptBackupException || e is WrongPassphraseException)
        }
    }

    @Test fun garbageIsNotABackup() {
        try {
            open(payload(64), null)
            fail("expected NotABackupException")
        } catch (e: NotABackupException) {
            // expected
        }
        try {
            open(ByteArray(0), null)
            fail("expected NotABackupException")
        } catch (e: NotABackupException) {
            // expected
        }
    }

    @Test fun newerEnvelopeVersionIsRefusedWithAClearError() {
        val file = seal(payload(10), null).copyOf()
        file[4] = 2
        try {
            open(file, null)
            fail("expected UnsupportedBackupException")
        } catch (e: UnsupportedBackupException) {
            assertTrue(e.message!!.contains("newer"))
        }
    }
}
