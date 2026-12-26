package io.github.osamaxz0.ezbooknative.core

import android.os.SystemClock
import android.util.Log

/**
 * Timing helpers for the motion/performance log.
 *
 * Two problems these exist to solve, both of which cost real debugging time:
 *
 * 1. **Probes that measure themselves instead of the thing.** The original
 *    `TabMotionProbe` timed the tab *transition*, so it reported 78 ms to
 *    "settled" while the list underneath was still composing and the user saw a
 *    full second of frozen screen. A probe is only useful if it instruments the
 *    exact work that is slow.
 *
 * 2. **Silent main-thread work.** A full-month JSON parse during composition
 *    blocks the frame entirely — the old screen stays painted, then the new one
 *    appears with no animation. Nothing in the app logged that, so it looked like
 *    "the animation is slow" rather than "composition never finished".
 *
 * Everything here is cheap enough to leave in a release build: `SystemClock`
 * reads and one `Debug.log` per measurement.
 */
object Perf {

    /** Default warn threshold in ms — one 60 Hz frame. Must be public for inline. */
    const val DEFAULT_SLOW_MS = 16L

    /**
     * Times [block] and logs it when it exceeds [warnAboveMs].
     *
     * Logged to the in-app debug log (Settings → Debug / Diagnostics) so a slow
     * path on a device that is not attached to adb is still visible. The name
     * should identify the *work*, not the caller — "repo.monthOrDisk parse", not
     * "Details". A log line is useless if it does not say what was slow.
     */
    inline fun <T> timed(
        tag: String,
        name: String,
        warnAboveMs: Long = DEFAULT_SLOW_MS,
        block: () -> T,
    ): T {
        val start = SystemClock.elapsedRealtimeNanos()
        try {
            return block()
        } finally {
            val ms = (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000
            if (ms >= warnAboveMs) {
                Debug.log(tag, "$name took ${ms}ms${if (onMainThread()) " ON MAIN THREAD" else ""}")
            }
        }
    }

    /** True when running on the process's main (UI) thread. */
    fun onMainThread(): Boolean = android.os.Looper.myLooper() == android.os.Looper.getMainLooper()

    /**
     * Manual stopwatch for spans that cross a frame boundary.
     *
     * `timed {}` only works for a single synchronous block. "Tap → the list is
     * actually on screen" crosses composition, layout, draw and often a coroutine,
     * so it needs a start stamp kept somewhere and a finish that reads it later.
     */
    class Span(private val tag: String, private val name: String) {
        private val startedAt = SystemClock.elapsedRealtimeNanos()

        fun elapsedMs(): Long = (SystemClock.elapsedRealtimeNanos() - startedAt) / 1_000_000

        /** Logs the span once; safe to call repeatedly (both paths may fire). */
        fun finish(detail: String = "") {
            if (logged) return
            logged = true
            val ms = elapsedMs()
            Debug.log(tag, "$name ${ms}ms${if (detail.isBlank()) "" else " · $detail"}${if (onMainThread()) " (main)" else ""}")
        }

        private var logged = false
    }

    fun span(tag: String, name: String): Span = Span(tag, name)

    /**
     * Installs a frame-skip reporter.
     *
     * When the main thread is blocked, Android cannot produce a frame. That is
     * the exact symptom of a long parse during composition: the previous screen
     * stays visible, then everything appears at once. Counting dropped frames
     * turns "feels frozen" into a number.
     *
     * Call once from `MainActivity.onCreate`.
     */
    fun installFrameMetrics() {
        if (frameTicker != null) return
        val frame = object : android.view.Choreographer.FrameCallback {
            private var lastFrame = 0L
            private var worstGap = 0L
            private var startedAt = 0L
            private var skips = 0

            override fun doFrame(frameTimeNanos: Long) {
                if (lastFrame != 0L) {
                    val gapMs = (frameTimeNanos - lastFrame) / 1_000_000
                    // A 60 Hz frame is ~16 ms; treat anything over 2 frames as a
                    // skip so normal jitter does not spam the log.
                    if (gapMs > 33) {
                        skips++
                        if (gapMs > worstGap) worstGap = gapMs
                    }
                }
                lastFrame = frameTimeNanos
                if (startedAt == 0L) startedAt = frameTimeNanos
                // Report at most once every 2 s, and only when there was a real
                // stall; a per-frame log would be the whole log file.
                if (frameTimeNanos - startedAt > 2_000_000_000L) {
                    if (skips > 0) {
                        Debug.log("jank", "frame stalls: $skips over 2s, worst ${worstGap}ms")
                    }
                    skips = 0
                    worstGap = 0
                    startedAt = frameTimeNanos
                }
                android.view.Choreographer.getInstance().postFrameCallback(this)
            }
        }
        frameTicker = frame
        android.view.Choreographer.getInstance().postFrameCallback(frame)
    }

    private var frameTicker: android.view.Choreographer.FrameCallback? = null

    /** Logs a one-line summary of where a screen entered and left composition. */
    fun log(tag: String, message: String) = Debug.log(tag, message)
}
