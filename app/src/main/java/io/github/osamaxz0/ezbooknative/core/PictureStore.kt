package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Persistent transaction-picture cache — bytes on disk, keyed by
 * (account scope, picture id).
 *
 * Why (0.90.48): the summary sheet re-minted fresh signed URLs via
 * `get.json` on *every* open (mirror URLs carry no usable token), then
 * Coil-loaded each one — one network round trip per open, and nothing at
 * all offline. Picture bytes for a given id are immutable server-side, so
 * they cache exactly like the avatar does ([AvatarStore]): disk bytes
 * render instantly, a background fetch re-stores only when the SHA-256
 * differs.
 *
 * Layout: `cacheDir/pictures/<sanitized-scope>/<pictureId>.bin` (+ `.json`
 * manifest with sha256 + tokenless url + fetch stamp). Nothing stores a
 * token or a signed URL — the signed URL is used once to fetch bytes and
 * then forgotten.
 */
object PictureStore {

    private fun dir(ctx: Context, scope: String): File =
        File(ctx.cacheDir, "pictures/${scope.replace(Regex("[^A-Za-z0-9._-]"), "_")}").apply { mkdirs() }

    private fun fileFor(ctx: Context, scope: String, pictureId: Long): File =
        File(dir(ctx, scope), "$pictureId.bin")

    private fun manifestFor(ctx: Context, scope: String, pictureId: Long): File =
        File(dir(ctx, scope), "$pictureId.json")

    data class Cached(
        val file: File,
        val sha256: String,
        val url: String,
        val fetchedAt: Long,
    )

    /** The cached picture, or null when nothing usable is stored. */
    fun read(ctx: Context, scope: String?, pictureId: Long): Cached? {
        if (scope.isNullOrBlank()) return null
        return runCatching {
            val manifest = manifestFor(ctx, scope, pictureId)
            if (!manifest.exists()) return null
            val j = JSONObject(manifest.readText())
            val file = fileFor(ctx, scope, pictureId)
            if (!file.exists() || file.length() == 0L) return null
            Cached(
                file = file,
                sha256 = j.optString("sha256", ""),
                url = j.optString("url", ""),
                fetchedAt = j.optLong("fetchedAt", 0L),
            )
        }.getOrNull()
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    /**
     * Store [bytes] iff they differ from what's cached. Returns true when
     * rewritten. Identical bytes only refresh the stamp.
     */
    fun store(ctx: Context, scope: String, pictureId: Long, bytes: ByteArray, url: String): Boolean {
        if (scope.isBlank() || bytes.isEmpty()) return false
        val hash = sha256Hex(bytes)
        val existing = read(ctx, scope, pictureId)
        val unchanged = existing != null && existing.sha256 == hash
        if (!unchanged) {
            val tmp = File(dir(ctx, scope), "$pictureId.bin.tmp")
            tmp.writeBytes(bytes)
            val target = fileFor(ctx, scope, pictureId)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
        runCatching {
            val j = JSONObject()
                .put("sha256", hash)
                .put("url", url)
                .put("fetchedAt", System.currentTimeMillis())
            manifestFor(ctx, scope, pictureId).writeText(j.toString())
        }
        return !unchanged
    }

    /** Drop one picture (its transaction was deleted). */
    fun forget(ctx: Context, scope: String?, pictureId: Long) {
        if (scope.isNullOrBlank()) return
        runCatching {
            fileFor(ctx, scope, pictureId).delete()
            manifestFor(ctx, scope, pictureId).delete()
        }
    }

    /** Drop every cached picture (Settings → clear cache). */
    fun clearAll(ctx: Context) {
        runCatching { File(ctx.cacheDir, "pictures").deleteRecursively() }
    }

    /** Bytes currently held (for the storage inventory). */
    fun totalBytes(ctx: Context): Long = runCatching {
        File(ctx.cacheDir, "pictures").walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}
