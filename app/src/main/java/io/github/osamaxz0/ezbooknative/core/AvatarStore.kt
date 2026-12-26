package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Persistent avatar (pfp) cache — bytes on disk, keyed by account scope.
 *
 * Why this exists (0.90.30): the profile itself was process-only
 * ([ProfileCache]), and the avatar image was a network [coil3] load whose
 * URL carries a rotating `?token=`, so Coil missed across restarts and the
 * Settings card spun on every cold start. Now the bytes live in app storage
 * (`cacheDir/avatar/<scope>.bin` + a `.json` manifest) and the card renders
 * from disk instantly; a background refetch compares SHA-256 and replaces
 * only when the picture actually changed.
 *
 * Scope is the mirror's own key (`"$profileId:$accountId"`, LedgerRepo's
 * `scopeKey`) — stable across token refreshes/sign-ins for the same account,
 * which is exactly what a file key needs. The fallback scope
 * (`baseUrl|tokenHash`) also works: it changes when the token rotates, and
 * the stale file is then simply never read again (pruned with the rest).
 *
 * Nothing here stores a token or a signed URL — only raw bytes, their hash,
 * the tokenless avatar URL, and the fetch stamp. The manifest is the source
 * of truth for freshness; a missing/corrupt manifest means "no cache".
 */
object AvatarStore {

    /** How long a cached picture is trusted before a background re-check (24h). */
    const val REFRESH_AFTER_MS: Long = 24L * 60 * 60 * 1000

    /** Disposable server-profile pictures — evictable, re-fetchable. */
    private fun dir(ctx: Context): File = File(ctx.cacheDir, "avatar").apply { mkdirs() }

    /**
     * A local (serverless) ledger's avatar is user data with no server copy
     * (0.99.0): `filesDir`, never touched by clear-cache or OS eviction.
     */
    private fun localDir(ctx: Context): File = File(ctx.filesDir, "avatar-local").apply { mkdirs() }

    private fun isLocal(scope: String): Boolean = scope.startsWith("local:")

    private fun dir(ctx: Context, scope: String): File =
        if (isLocal(scope)) localDir(ctx) else dir(ctx)

    private fun fileFor(ctx: Context, scope: String): File =
        File(dir(ctx, scope), sanitize(scope) + ".bin")

    private fun manifestFor(ctx: Context, scope: String): File =
        File(dir(ctx, scope), sanitize(scope) + ".json")

    /**
     * One-time move of local-scope files out of `cacheDir/avatar` (see
     * [StorageMigration]). True when nothing was left behind.
     */
    internal fun migrateLocalToFilesDir(ctx: Context): Boolean {
        val src = File(ctx.cacheDir, "avatar")
        val prefix = sanitize("local:")
        var ok = true
        src.listFiles()?.forEach { f ->
            if (f.isFile && f.name.startsWith(prefix)) {
                if (!StorageMigration.moveFile(f, File(localDir(ctx), f.name))) ok = false
            }
        }
        return ok
    }

    /** Scope chars are `profile:account` or a URL — keep filenames safe. */
    private fun sanitize(scope: String): String =
        scope.replace(Regex("[^A-Za-z0-9._-]"), "_")

    data class Cached(
        val file: File,
        /** SHA-256 hex of [file]'s bytes at store time. */
        val sha256: String,
        /** Tokenless avatar URL the bytes came from ("" when unknown). */
        val url: String,
        /** Epoch ms of the last successful fetch. */
        val fetchedAt: Long,
    ) {
        /** True once the stamp is older than [REFRESH_AFTER_MS] (or absent). */
        fun needsRefresh(now: Long = System.currentTimeMillis()): Boolean =
            fetchedAt <= 0L || now - fetchedAt > REFRESH_AFTER_MS
    }

    /** The cached picture for [scope], or null when nothing usable is stored. */
    fun read(ctx: Context, scope: String?): Cached? {
        if (scope.isNullOrBlank()) return null
        return runCatching {
            val manifest = manifestFor(ctx, scope)
            if (!manifest.exists()) return null
            val j = JSONObject(manifest.readText())
            val file = fileFor(ctx, scope)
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

    fun sha256Hex(file: File): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    /**
     * Store [bytes] for [scope] iff they differ from what is cached.
     * Returns true when the file was (re)written — i.e. the picture changed
     * (or there was no usable copy). An identical re-fetch only refreshes the
     * stamp, so the next re-check is a full interval away.
     */
    fun store(ctx: Context, scope: String, bytes: ByteArray, url: String): Boolean {
        if (scope.isBlank() || bytes.isEmpty()) return false
        val hash = sha256Hex(bytes)
        val existing = read(ctx, scope)
        val unchanged = existing != null && existing.sha256 == hash
        if (!unchanged) {
            val tmp = File(dir(ctx, scope), sanitize(scope) + ".bin.tmp")
            tmp.writeBytes(bytes)
            val target = fileFor(ctx, scope)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
        writeManifest(ctx, scope, hash, url, System.currentTimeMillis())
        return !unchanged
    }

    /** Refresh only the stamp (same bytes re-fetched) without touching the file. */
    fun touch(ctx: Context, scope: String, url: String, hash: String) {
        if (scope.isBlank()) return
        writeManifest(ctx, scope, hash, url, System.currentTimeMillis())
    }

    private fun writeManifest(ctx: Context, scope: String, hash: String, url: String, at: Long) {
        runCatching {
            val j = JSONObject()
                .put("sha256", hash)
                .put("url", url)
                .put("fetchedAt", at)
            manifestFor(ctx, scope).writeText(j.toString())
        }
    }

    /** Drop one scope's picture (account/server removed, avatar removed). */
    fun forget(ctx: Context, scope: String?) {
        if (scope.isNullOrBlank()) return
        runCatching {
            fileFor(ctx, scope).delete()
            manifestFor(ctx, scope).delete()
        }
    }

    /**
     * Drop every cached picture (Settings → clear cache). Local-ledger
     * avatars live in [localDir] and are deliberately left alone.
     */
    fun clearAll(ctx: Context) {
        runCatching { dir(ctx).listFiles()?.forEach { it.delete() } }
    }

    /** Bytes currently held (for the storage inventory). */
    fun totalBytes(ctx: Context): Long = runCatching {
        dir(ctx).listFiles()?.sumOf { it.length() } ?: 0L
    }.getOrDefault(0L)
}
