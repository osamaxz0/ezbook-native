package io.github.osamaxz0.ezbooknative.data.backup

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * The passphrase did not open the file. AES-GCM cannot tell a wrong key from a
 * damaged first block, so the message says both.
 */
class WrongPassphraseException : IOException("Wrong passphrase, or the backup file is damaged")

/** The file is encrypted and no passphrase was supplied. */
class PassphraseRequiredException : IOException("This backup is encrypted")

/** The bytes are not a backup file at all. */
class NotABackupException : IOException("This is not an ezBookkeeping backup file")

/** A backup made by a newer app/format than this one understands. */
class UnsupportedBackupException(message: String) : IOException(message)

/** The file is a backup but its contents are damaged or inconsistent. */
class CorruptBackupException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Backup file envelope (0.99.1): optional passphrase encryption around the
 * zip payload. Pure JVM (`javax.crypto`), no Android classes, so it is unit
 * tested on the plain JVM.
 *
 * ```
 * plain:     "EZBK" | ver u8 = 1 | kind u8 = 0 | <zip bytes>
 * encrypted: "EZBK" | ver u8 = 1 | kind u8 = 1 | iterations u32 BE
 *            | salt[16] | noncePrefix[7] | chunk*
 * ```
 *
 * Encryption is **chunked AES-256-GCM** (a STREAM construction): the payload
 * is cut into 64 KiB blocks, each sealed on its own, so neither side ever
 * holds the whole archive in memory (a ledger with hundreds of photos is
 * tens of MB, and Android's GCM implementation buffers a whole message).
 * Each block's nonce is `noncePrefix(7) | blockIndex u32 BE | lastFlag u8`
 * and the whole header is the AAD, so blocks cannot be reordered, dropped
 * from the end (truncation flips the last-flag and fails the tag) or spliced
 * between files. The key is PBKDF2-HMAC-SHA256 over the NFKC-normalised
 * passphrase with a random 16-byte salt; the iteration count is stored in the
 * header so it can be raised later without a format bump.
 *
 * A lost passphrase means a lost backup — there is deliberately no recovery.
 */
object BackupCrypto {
    private val MAGIC = byteArrayOf(0x45, 0x5A, 0x42, 0x4B) // "EZBK"
    const val ENVELOPE_VERSION = 1
    private const val KIND_PLAIN = 0
    private const val KIND_ENCRYPTED = 1

    /** Plaintext bytes per sealed block. */
    const val CHUNK = 64 * 1024
    private const val TAG_BYTES = 16
    private const val SALT_BYTES = 16
    private const val PREFIX_BYTES = 7
    private const val SEALED = CHUNK + TAG_BYTES

    /** Production PBKDF2 cost (OWASP 2023 figure for PBKDF2-HMAC-SHA256). */
    const val DEFAULT_ITERATIONS = 600_000
    private const val MAX_ITERATIONS = 10_000_000

    private val random = SecureRandom()

    /**
     * Writes the envelope header to [out] and returns the stream the zip
     * payload goes into. With a null/empty [passphrase] the payload is stored
     * as-is behind a 6-byte header. Closing the returned stream finishes the
     * last block and closes [out].
     */
    fun openWriter(
        out: OutputStream,
        passphrase: CharArray?,
        iterations: Int = DEFAULT_ITERATIONS,
    ): OutputStream {
        if (passphrase == null || passphrase.isEmpty()) {
            out.write(MAGIC)
            out.write(ENVELOPE_VERSION)
            out.write(KIND_PLAIN)
            return out
        }
        require(iterations in 1..MAX_ITERATIONS) { "bad iteration count" }
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val prefix = ByteArray(PREFIX_BYTES).also { random.nextBytes(it) }
        val header = ByteArray(MAGIC.size + 2 + 4 + SALT_BYTES + PREFIX_BYTES)
        var p = 0
        MAGIC.copyInto(header, p); p += MAGIC.size
        header[p++] = ENVELOPE_VERSION.toByte()
        header[p++] = KIND_ENCRYPTED.toByte()
        putInt(header, p, iterations); p += 4
        salt.copyInto(header, p); p += SALT_BYTES
        prefix.copyInto(header, p)
        out.write(header)
        val key = deriveKey(passphrase, salt, iterations)
        return EncryptingStream(out, key, prefix, header)
    }

    /**
     * Reads the envelope header from [input] and returns the stream of zip
     * payload bytes. Throws [NotABackupException], [UnsupportedBackupException],
     * [PassphraseRequiredException]; a wrong passphrase surfaces as
     * [WrongPassphraseException] from the first read.
     */
    fun openReader(input: InputStream, passphrase: CharArray?): InputStream {
        val head = ByteArray(MAGIC.size + 2)
        if (readFully(input, head, 0, head.size) < head.size) throw NotABackupException()
        for (i in MAGIC.indices) if (head[i] != MAGIC[i]) throw NotABackupException()
        val version = head[MAGIC.size].toInt() and 0xFF
        if (version > ENVELOPE_VERSION) {
            throw UnsupportedBackupException(
                "This backup was made by a newer version of the app. Update the app to open it.",
            )
        }
        when (head[MAGIC.size + 1].toInt() and 0xFF) {
            KIND_PLAIN -> return input
            KIND_ENCRYPTED -> Unit
            else -> throw CorruptBackupException("Unknown backup encryption type")
        }
        if (passphrase == null || passphrase.isEmpty()) throw PassphraseRequiredException()
        val rest = ByteArray(4 + SALT_BYTES + PREFIX_BYTES)
        if (readFully(input, rest, 0, rest.size) < rest.size) {
            throw CorruptBackupException("The backup file is cut short")
        }
        val iterations = getInt(rest, 0)
        if (iterations < 1 || iterations > MAX_ITERATIONS) {
            throw CorruptBackupException("The backup header is damaged")
        }
        val salt = rest.copyOfRange(4, 4 + SALT_BYTES)
        val prefix = rest.copyOfRange(4 + SALT_BYTES, rest.size)
        val header = head + rest
        val key = deriveKey(passphrase, salt, iterations)
        return DecryptingStream(input, key, prefix, header)
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val normalised = Normalizer.normalize(String(passphrase), Normalizer.Form.NFKC).toCharArray()
        val spec = PBEKeySpec(normalised, salt, iterations, 256)
        try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(bytes, "AES")
        } catch (e: GeneralSecurityException) {
            throw IOException("Could not derive the backup key", e)
        } finally {
            spec.clearPassword()
            normalised.fill('\u0000')
        }
    }

    private fun nonce(prefix: ByteArray, counter: Long, last: Boolean): ByteArray {
        val n = ByteArray(12)
        prefix.copyInto(n, 0)
        putInt(n, PREFIX_BYTES, counter.toInt())
        n[11] = if (last) 1 else 0
        return n
    }

    private fun putInt(dst: ByteArray, at: Int, v: Int) {
        dst[at] = (v ushr 24).toByte()
        dst[at + 1] = (v ushr 16).toByte()
        dst[at + 2] = (v ushr 8).toByte()
        dst[at + 3] = v.toByte()
    }

    private fun getInt(src: ByteArray, at: Int): Int =
        ((src[at].toInt() and 0xFF) shl 24) or
            ((src[at + 1].toInt() and 0xFF) shl 16) or
            ((src[at + 2].toInt() and 0xFF) shl 8) or
            (src[at + 3].toInt() and 0xFF)

    /** Reads up to [len] bytes, stopping only at end of stream. Returns the count. */
    private fun readFully(input: InputStream, buf: ByteArray, off: Int, len: Int): Int {
        var total = 0
        while (total < len) {
            val n = input.read(buf, off + total, len - total)
            if (n < 0) break
            total += n
        }
        return total
    }

    private class EncryptingStream(
        private val out: OutputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
        private val aad: ByteArray,
    ) : OutputStream() {
        private val buf = ByteArray(CHUNK)
        private var filled = 0
        private var counter = 0L
        private var closed = false

        override fun write(b: Int) {
            write(byteArrayOf(b.toByte()), 0, 1)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            check(!closed) { "stream closed" }
            var o = off
            var left = len
            while (left > 0) {
                // A full buffer is only sealed once more data arrives, so the
                // final block (possibly a full one) is always sealed as last.
                if (filled == CHUNK) seal(last = false)
                val take = minOf(left, CHUNK - filled)
                System.arraycopy(b, o, buf, filled, take)
                filled += take
                o += take
                left -= take
            }
        }

        private fun seal(last: Boolean) {
            if (counter > 0xFFFFFFFFL) throw IOException("The backup is too large to encrypt")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BYTES * 8, nonce(prefix, counter, last)))
            cipher.updateAAD(aad)
            out.write(cipher.doFinal(buf, 0, filled))
            filled = 0
            counter++
        }

        override fun flush() {
            out.flush()
        }

        override fun close() {
            if (closed) return
            closed = true
            try {
                seal(last = true)
                out.flush()
            } finally {
                out.close()
            }
        }
    }

    private class DecryptingStream(
        private val input: InputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
        private val aad: ByteArray,
    ) : InputStream() {
        private val sealedBuf = ByteArray(SEALED)
        private var lookahead = -1
        private var plain = ByteArray(0)
        private var pos = 0
        private var counter = 0L
        private var done = false

        override fun read(): Int {
            val one = ByteArray(1)
            val n = read(one, 0, 1)
            return if (n < 0) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (pos >= plain.size) {
                if (done) return -1
                nextChunk()
            }
            val n = minOf(len, plain.size - pos)
            System.arraycopy(plain, pos, b, off, n)
            pos += n
            return n
        }

        private fun nextChunk() {
            var have = 0
            if (lookahead >= 0) {
                sealedBuf[0] = lookahead.toByte()
                have = 1
                lookahead = -1
            }
            have += readFully(input, sealedBuf, have, SEALED - have)
            var last = have < SEALED
            if (!last) {
                val peek = input.read()
                if (peek < 0) last = true else lookahead = peek
            }
            if (have < TAG_BYTES) throw CorruptBackupException("The backup file is cut short")
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BYTES * 8, nonce(prefix, counter, last)))
                cipher.updateAAD(aad)
                plain = cipher.doFinal(sealedBuf, 0, have)
            } catch (e: GeneralSecurityException) {
                if (counter == 0L) throw WrongPassphraseException()
                throw CorruptBackupException("The backup file is damaged or cut short", e)
            }
            pos = 0
            counter++
            if (last) done = true
        }

        override fun close() {
            input.close()
        }
    }
}
