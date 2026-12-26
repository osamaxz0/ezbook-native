package io.github.osamaxz0.ezbooknative.data.backup

import org.json.JSONException
import org.json.JSONObject
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * The backup archive (0.99.1): a zip, optionally sealed by [BackupCrypto],
 * holding
 *
 * ```
 * manifest.json      always first — lets the UI preview without unpacking photos
 * ledger.json        the local ledger (BackupLedger)
 * settings.json      non-secret prefs + tokenless server profiles (optional)
 * pictures/<name>    receipt photos + the ledger avatar, named in ledger.json
 * ```
 *
 * Pure JVM apart from org.json, so it is unit tested without a device. Turning
 * DB rows into a [BackupLedger] and back is the 0.99.2 engine's job.
 */
object BackupArchive {
    const val MANIFEST = "manifest.json"
    const val LEDGER = "ledger.json"
    const val SETTINGS = "settings.json"
    const val PICTURES_DIR = "pictures/"

    /** Cap on any JSON entry — a decompression-bomb guard, far above real ledgers. */
    private const val MAX_JSON_BYTES = 256L * 1024 * 1024

    /** Cap on one photo entry (the app compresses photos to well under 1 MB). */
    private const val MAX_PICTURE_BYTES = 64L * 1024 * 1024

    private val PICTURE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,99}$")

    /** `pictures/<name>` is safe iff the name is one plain path segment. */
    fun isSafePictureName(name: String): Boolean =
        PICTURE_NAME.matches(name) && !name.contains("..")

    /** Archive entry name for a picture file name. */
    fun pictureEntry(name: String): String = PICTURES_DIR + name

    /** What [read] hands back. [pictureFiles] maps picture name → extracted file. */
    data class Contents(
        val manifest: BackupManifest,
        val ledger: BackupLedger?,
        val settings: BackupSettings?,
        val pictureFiles: Map<String, File>,
    )

    /**
     * Reads only the manifest (the first entry) — enough for the restore
     * preview. Still needs the passphrase for an encrypted file. The caller
     * owns and closes [input].
     */
    fun readManifest(input: InputStream, passphrase: CharArray?): BackupManifest {
        val zip = ZipInputStream(BackupCrypto.openReader(input, passphrase))
        try {
            val first = zip.nextEntry ?: throw CorruptBackupException("The backup is empty")
            if (first.name != MANIFEST) throw CorruptBackupException("The backup has no manifest")
            val manifest = parseManifest(readCapped(zip, MAX_JSON_BYTES))
            BackupFormat.check(manifest)
            return manifest
        } catch (e: ZipException) {
            throw CorruptBackupException("The backup file is damaged", e)
        } catch (e: EOFException) {
            throw CorruptBackupException("The backup file is cut short", e)
        }
    }

    /**
     * Reads and validates a whole archive, extracting photos into
     * [picturesDir] (created if needed). Nothing outside [picturesDir] is
     * ever written. Throws the typed exceptions of [BackupCrypto] /
     * [CorruptBackupException] / [UnsupportedBackupException]. The caller
     * owns and closes [input] and decides what to do with [picturesDir] on
     * failure (the restore engine stages into a temp dir and deletes it).
     */
    fun read(input: InputStream, passphrase: CharArray?, picturesDir: File): Contents {
        val zip = ZipInputStream(BackupCrypto.openReader(input, passphrase))
        var manifest: BackupManifest? = null
        var ledger: BackupLedger? = null
        var settings: BackupSettings? = null
        val pictures = LinkedHashMap<String, File>()
        try {
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val name = entry.name
                if (manifest == null) {
                    if (name != MANIFEST) throw CorruptBackupException("The backup has no manifest")
                    manifest = parseManifest(readCapped(zip, MAX_JSON_BYTES))
                    BackupFormat.check(manifest)
                    continue
                }
                when {
                    name == LEDGER -> ledger = parseLedger(readCapped(zip, MAX_JSON_BYTES))
                    name == SETTINGS -> settings = parseSettings(readCapped(zip, MAX_JSON_BYTES))
                    name.startsWith(PICTURES_DIR) -> {
                        val pic = name.removePrefix(PICTURES_DIR)
                        if (!isSafePictureName(pic)) {
                            throw CorruptBackupException("The backup contains an unsafe file name")
                        }
                        if (pic in pictures) throw CorruptBackupException("The backup lists a photo twice")
                        picturesDir.mkdirs()
                        val target = File(picturesDir, pic)
                        if (target.canonicalFile.parentFile != picturesDir.canonicalFile) {
                            throw CorruptBackupException("The backup contains an unsafe file name")
                        }
                        copyCapped(zip, target, MAX_PICTURE_BYTES)
                        pictures[pic] = target
                    }
                    else -> Unit // unknown entry from a newer writer: ignore
                }
            }
        } catch (e: ZipException) {
            throw CorruptBackupException("The backup file is damaged", e)
        } catch (e: EOFException) {
            throw CorruptBackupException("The backup file is cut short", e)
        }
        val m = manifest ?: throw CorruptBackupException("The backup is empty")
        validate(m, ledger, settings, pictures.keys)
        return Contents(m, ledger, settings, pictures)
    }

    private fun validate(
        m: BackupManifest,
        ledger: BackupLedger?,
        settings: BackupSettings?,
        pictureNames: Set<String>,
    ) {
        if (m.hasLedger != (ledger != null)) {
            throw CorruptBackupException("The backup contents do not match its manifest")
        }
        if (m.hasSettings != (settings != null)) {
            throw CorruptBackupException("The backup contents do not match its manifest")
        }
        if (ledger != null) {
            if (ledger.accounts.size != m.accountCount ||
                ledger.transactions.size != m.transactionCount ||
                ledger.tags.size != m.tagCount
            ) {
                throw CorruptBackupException("The backup contents do not match its manifest")
            }
            val referenced = ledger.pictures.mapNotNull { it.file }
            if (referenced.size != m.pictureCount || referenced.any { it !in pictureNames }) {
                throw CorruptBackupException("The backup is missing some photos")
            }
            if (ledger.avatar != null && ledger.avatar !in pictureNames) {
                throw CorruptBackupException("The backup is missing the ledger picture")
            }
        }
    }

    private fun parseManifest(text: String): BackupManifest = parse(text) { BackupManifest.fromJson(it) }
    private fun parseLedger(text: String): BackupLedger = parse(text) { BackupLedger.fromJson(it) }
    private fun parseSettings(text: String): BackupSettings = parse(text) { BackupSettings.fromJson(it) }

    private fun <T> parse(text: String, build: (JSONObject) -> T): T = try {
        build(JSONObject(text))
    } catch (e: JSONException) {
        throw CorruptBackupException("The backup contents are damaged", e)
    }

    private fun readCapped(input: InputStream, max: Long): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > max) throw CorruptBackupException("The backup contains an oversized entry")
            out.write(buf, 0, n)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun copyCapped(input: InputStream, target: File, max: Long) {
        var total = 0L
        try {
            target.outputStream().use { out ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > max) throw CorruptBackupException("The backup contains an oversized photo")
                    out.write(buf, 0, n)
                }
            }
        } catch (e: IOException) {
            target.delete()
            throw e
        }
    }
}

/**
 * Writes a backup archive to [out]. Call order is enforced: the manifest
 * first, then the ledger, then settings (optional), then photos. [close]
 * finishes the zip and the encryption and closes [out].
 */
class BackupArchiveWriter(
    out: OutputStream,
    passphrase: CharArray?,
    iterations: Int = BackupCrypto.DEFAULT_ITERATIONS,
) : Closeable {
    private val zip = ZipOutputStream(BackupCrypto.openWriter(out, passphrase, iterations))
    private var stage = 0 // 0 nothing, 1 manifest, 2 ledger, 3 settings, 4 pictures
    private val pictureNames = HashSet<String>()

    fun writeManifest(manifest: BackupManifest) {
        check(stage == 0) { "manifest must be first" }
        putJson(BackupArchive.MANIFEST, manifest.toJson())
        stage = 1
    }

    fun writeLedger(ledger: BackupLedger) {
        check(stage == 1) { "ledger comes right after the manifest" }
        putJson(BackupArchive.LEDGER, ledger.toJson())
        stage = 2
    }

    fun writeSettings(settings: BackupSettings) {
        check(stage in 1..2) { "settings come before photos" }
        putJson(BackupArchive.SETTINGS, settings.toJson())
        stage = 3
    }

    /** Copies [source] into `pictures/<name>`. [name] must pass [BackupArchive.isSafePictureName]. */
    fun writePicture(name: String, source: InputStream) {
        check(stage >= 1) { "manifest must be first" }
        require(BackupArchive.isSafePictureName(name)) { "unsafe picture name" }
        require(pictureNames.add(name)) { "duplicate picture name" }
        zip.putNextEntry(ZipEntry(BackupArchive.pictureEntry(name)))
        source.copyTo(zip)
        zip.closeEntry()
        stage = 4
    }

    private fun putJson(entry: String, json: JSONObject) {
        zip.putNextEntry(ZipEntry(entry))
        zip.write(json.toString().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    override fun close() {
        zip.close()
    }
}
