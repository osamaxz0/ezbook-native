package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb
import io.github.osamaxz0.ezbooknative.data.db.QueueDb
import java.io.File

/**
 * One-time move of user-owned media out of `cacheDir` (0.99.0).
 *
 * Offline/local-ledger receipt photos (`pending-queue/`) and the local
 * ledger's avatar used to live in `cacheDir`, which the OS may evict and
 * Android's "Clear cache" wipes — so a local ledger could silently lose its
 * photos. They now live in `filesDir`, which only an uninstall (or the
 * user) removes. This is the prerequisite for backup/restore: a backup can
 * only be trusted to contain photos that were not already gone.
 *
 * What moves, and what stores its path:
 * - the photo files in `pending-queue/` → `filesDir/pending-queue/`. The absolute path is
 *   persisted in `tx_picture.originalUrl` (mirror DB) and inside
 *   `pending_op.photosJson/payloadJson/baseJson` (queue DB), so both are
 *   rewritten with a literal prefix swap. org.json escapes `/` as `\/`, so
 *   the queue columns are rewritten in both spellings.
 * - local-scope avatar files → `filesDir/avatar-local/` ([AvatarStore]); no
 *   path is stored for avatars (callers get the `File` from `read()`).
 *
 * Idempotent and crash-safe: files move one at a time (rename, copy fallback),
 * the DB rewrites are literal prefix swaps that match nothing the second
 * time, and the done-flag is set only after everything succeeded, so an
 * interrupted run simply repeats.
 */
object StorageMigration {
    private const val PREFS = "ebk_migrations"
    private const val KEY_MEDIA_V1 = "media_to_filesdir_v1"

    fun runIfNeeded(ctx: Context) {
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MEDIA_V1, false)) return
        val ok = runCatching { migrateMedia(app) }
            .onFailure { Debug.log("migration", it) }
            .getOrDefault(false)
        if (ok) prefs.edit().putBoolean(KEY_MEDIA_V1, true).apply()
    }

    private fun migrateMedia(ctx: Context): Boolean {
        val oldDir = File(ctx.cacheDir, "pending-queue")
        val newDir = File(ctx.filesDir, "pending-queue").apply { mkdirs() }
        var allMoved = true
        oldDir.listFiles()?.forEach { f ->
            if (f.isFile && !moveFile(f, File(newDir, f.name))) allMoved = false
        }
        // Rewrite stored paths even when nothing moved: a photo evicted before
        // this version is dangling either way, and the old prefix must not
        // survive anywhere once the new directory is the only valid one.
        val oldPrefix = oldDir.absolutePath
        val newPrefix = newDir.absolutePath
        if (oldPrefix != newPrefix) {
            LedgerDb.get(ctx).dao().rewritePicturePrefix(oldPrefix, newPrefix, oldPrefix.length)
            val q = QueueDb.get(ctx).queueDao()
            q.rewritePathPrefix(oldPrefix, newPrefix)
            q.rewritePathPrefix(jsonEscaped(oldPrefix), jsonEscaped(newPrefix))
        }
        if (!AvatarStore.migrateLocalToFilesDir(ctx)) allMoved = false
        if (allMoved) oldDir.delete() // only succeeds when empty
        return allMoved
    }

    /** `/a/b` → `\/a\/b`, how org.json spells a path inside a JSON string. */
    internal fun jsonEscaped(path: String): String = path.replace("/", "\\/")

    /** Rename, else copy-then-delete. False leaves the source untouched. */
    internal fun moveFile(from: File, to: File): Boolean {
        if (to.exists()) { // a prior interrupted run already copied it
            from.delete()
            return true
        }
        if (from.renameTo(to)) return true
        return runCatching {
            from.copyTo(to, overwrite = false)
            from.delete()
            true
        }.getOrElse {
            runCatching { to.delete() }
            false
        }
    }
}
