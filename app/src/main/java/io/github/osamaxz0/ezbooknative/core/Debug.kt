package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tiny in-app log + crash reporter.
 *
 * Why: a crash on a phone that is not on adb is invisible. Every uncaught
 * exception is written to `filesDir/crashes/last_crash.txt` together with the
 * last few hundred log lines, the app version and the device model, and is then
 * shown on the next launch (and any time from Settings → Debug).
 *
 * Keep [log] calls cheap: the buffer is a fixed-size ring in memory.
 */
object Debug {

    private const val TAG = "EzBook"
    private const val MAX_LINES = 2000
    private const val MAX_CRASH_FILES = 10
    private const val PREFS = "ebk_debug"
    private const val KEY_SEEN = "crash_seen_at"

    private val lines = ArrayDeque<String>()
    private val lock = Any()

    @Volatile
    private var installed = false

    // ---------------------------------------------------------------- logging

    fun log(tag: String, message: String) {
        Log.v(TAG, "[$tag] $message")
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        synchronized(lock) {
            lines.addLast("$stamp [$tag] $message")
            while (lines.size > MAX_LINES) lines.removeFirst()
        }
    }

    fun log(tag: String, t: Throwable) {
        log(tag, "${t::class.java.simpleName}: ${t.message}\n${t.stackTraceToString()}")
    }

    fun recent(): String = synchronized(lock) {
        if (lines.isEmpty()) "(no log lines yet)" else lines.joinToString("\n")
    }

    /**
     * Recent log with shake-sensor lines dropped.
     *
     * shake verdicts used to log at 50 Hz and would flood the 2000-line ring
     * buffer, evicting every useful line right before a crash — so crash
     * reports could be ~2000 shake lines + zero context. Crash reports
     * therefore exclude the tag; the Log screen (tag chips) can still show it.
     */
    fun recentExcludingShake(): String = synchronized(lock) {
        if (lines.isEmpty()) "(no log lines yet)"
        else lines.filter { !it.contains(" [shake] ") }.joinToString("\n")
    }

    /** Immutable copy of the ring buffer, oldest first. */
    fun snapshot(): List<String> = synchronized(lock) { lines.toList() }

    fun lineCount(): Int = synchronized(lock) { lines.size }

    /** Drops everything held in memory. Stored crash reports are untouched. */
    fun clear() {
        synchronized(lock) { lines.clear() }
    }

    // ------------------------------------------------------------- crash files

    private fun crashDir(ctx: Context): File =
        File(ctx.filesDir, "crashes").apply { runCatching { mkdirs() } }

    fun lastCrashFile(ctx: Context): File = File(crashDir(ctx), "last_crash.txt")

    fun readLastCrash(ctx: Context): String? =
        lastCrashFile(ctx).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }

    /**
     * Crash files on disk, newest first — `last_crash.txt` (the one the
     * next-launch dialog reads) plus the timestamped `crash-*.txt` history the
     * pruner caps at [MAX_CRASH_FILES].
     */
    fun crashFiles(ctx: Context): List<File> {
        val last = lastCrashFile(ctx)
        val history = crashDir(ctx).listFiles { f -> f.isFile && f.name.startsWith("crash-") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        return (if (last.isFile) listOf(last) else emptyList()) + history
    }

    /** Reads one crash file, or null when it vanished or is unreadable. */
    fun readCrash(file: File): String? =
        file.takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }

    fun clearLastCrash(ctx: Context) {
        runCatching { lastCrashFile(ctx).delete() }
        markSeen(ctx)
    }

    /** The last crash, but only if the user has not dismissed it yet. */
    fun unseenCrash(ctx: Context): String? {
        val f = lastCrashFile(ctx)
        if (!f.isFile) return null
        val seen = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_SEEN, 0L)
        if (f.lastModified() <= seen) return null
        return runCatching { f.readText() }.getOrNull()
    }

    fun markSeen(ctx: Context) {
        val f = lastCrashFile(ctx)
        val stamp = if (f.isFile) f.lastModified() else System.currentTimeMillis()
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_SEEN, stamp).apply()
    }

    // ------------------------------------------------------------- installation

    fun install(ctx: Context) {
        if (installed) return
        installed = true
        val app = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrash(app, thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
        log("app", "logger ready · ${versionName(app)} (${versionCode(app)}) · " +
            "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
    }

    fun versionName(ctx: Context): String = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
    }.getOrNull() ?: "?"

    fun versionCode(ctx: Context): Long = runCatching {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrNull() ?: 0L

    private fun writeCrash(app: Context, thread: Thread, throwable: Throwable) {
        val trace = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
        val text = buildString {
            appendLine("ezBookkeeping native — crash report")
            appendLine("time    : ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())}")
            appendLine("version : ${versionName(app)} (${versionCode(app)})")
            appendLine("device  : ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            // threadId() is API 33+; fall back to the deprecated id() below it.
            @Suppress("DEPRECATION")
            val tid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) thread.threadId() else thread.id
            appendLine("thread  : ${thread.name} (id $tid)")
            appendLine()
            appendLine("---- stack trace ----")
            appendLine(trace.trimEnd())
            appendLine()
            appendLine("---- recent log (shake sensor lines excluded) ----")
            appendLine(recentExcludingShake())
        }
        lastCrashFile(app).writeText(text)
        runCatching {
            File(crashDir(app), "crash-${System.currentTimeMillis()}.txt").writeText(text)
        }
        prune(crashDir(app))
        Log.e(TAG, "crash captured", throwable)
    }

    private fun prune(dir: File) {
        runCatching {
            dir.listFiles { f -> f.isFile && f.name.startsWith("crash-") }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(MAX_CRASH_FILES)
                ?.forEach { it.delete() }
        }
    }
}
