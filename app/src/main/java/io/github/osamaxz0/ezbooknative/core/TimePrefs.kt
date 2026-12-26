package io.github.osamaxz0.ezbooknative.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import io.github.osamaxz0.ezbooknative.data.TokenStore
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimePrefs {
    const val SYSTEM = 0
    const val TWENTY_FOUR = 1
    const val TWELVE = 2

    /**
     * Resolved 24-hour flag, cached for the process.
     *
     * Every transaction row calls this while it composes; the uncached version
     * read the preference file and then asked the system through
     * `DateFormat.is24HourFormat`, which is a binder round-trip. Cached here so
     * a list of rows costs one lookup, not one per row. The clock format is
     * invalidated whenever the system reports a time or timezone change.
     */
    @Volatile private var is24h: Boolean? = null
    @Volatile private var receiverInstalled = false

    /** Drop the cached resolution (0.92.15, bughunt #7): the pref writer calls
     * this so a format change applies in this process, not only after restart
     * or a system time/timezone broadcast. */
    fun invalidate() {
        is24h = null
    }

    fun resolved24h(ctx: Context): Boolean {
        is24h?.let { return it }
        val resolved = when (TokenStore(ctx).timeFormatPref) {
            TWENTY_FOUR -> true
            TWELVE -> false
            else -> DateFormat.is24HourFormat(ctx)
        }
        installInvalidation(ctx.applicationContext)
        is24h = resolved
        return resolved
    }

    private fun installInvalidation(app: Context) {
        if (receiverInstalled) return
        synchronized(this) {
            if (receiverInstalled) return
            runCatching {
                app.registerReceiver(
                    object : BroadcastReceiver() {
                        override fun onReceive(c: Context?, i: Intent?) {
                            is24h = null
                        }
                    },
                    IntentFilter().apply {
                        addAction(Intent.ACTION_TIME_CHANGED)
                        addAction(Intent.ACTION_TIMEZONE_CHANGED)
                        addAction(Intent.ACTION_LOCALE_CHANGED)
                    },
                )
            }
            receiverInstalled = true
        }
    }

    fun pattern(is24: Boolean): String =
        if (is24) "HH:mm" else "h:mm a"

    /**
     * `DateTimeFormatter.ofPattern` parses the pattern and builds a new
     * formatter on every call, and the transaction list did that once per
     * visible row on every recomposition. Compiled formatters are immutable and
     * thread-safe, so they are cached per pattern; the cache is dropped if the
     * process locale changes.
     */
    private val formatters = java.util.concurrent.ConcurrentHashMap<String, DateTimeFormatter>()

    @Volatile private var locale: Locale = Locale.getDefault()

    fun formatter(pattern: String): DateTimeFormatter {
        val current = Locale.getDefault()
        if (current !== locale) {
            formatters.clear()
            locale = current
        }
        return formatters.getOrPut(pattern) { DateTimeFormatter.ofPattern(pattern, current) }
    }

    /**
     * Render a canonical `HH:mm` value (what [pattern] outputs in 24-hour
     * mode) in the user's preferred clock format. Falls back to the input.
     */
    fun display(ctx: Context, canonical: String): String =
        runCatching {
            java.time.LocalTime.parse(canonical.trim())
                .format(formatter(pattern(resolved24h(ctx))))
        }.getOrDefault(canonical)
}
