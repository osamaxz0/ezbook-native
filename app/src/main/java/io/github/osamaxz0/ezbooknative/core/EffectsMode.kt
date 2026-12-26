package io.github.osamaxz0.ezbooknative.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * App-wide switch for the visual effects: blur *and* the odometer roll
 * (0.90.31 — the pair share one gate; the Settings row is now just
 * "Effects").
 *
 * Three preferences:
 *  - [AUTO] (default) — blurred, except while the device is in battery saver.
 *  - [ON] — always blurred, battery saver included.
 *  - [OFF] — never blurred, solid backgrounds instead.
 *
 * The persisted value lives in [io.github.osamaxz0.ezbooknative.data.TokenStore.effectsMode]
 * (prefs key `effects_mode`; the pre-0.90.33 `blur_mode` key is read once as a
 * migration source, then deleted — single-user app, no reason to keep the old
 * name alive);
 * [batterySaver] is fed by `MainActivity` from `PowerManager.isPowerSaveMode`
 * plus its change broadcast. Both are observable, so flipping either repaints
 * the whole composition immediately instead of waiting for an activity
 * recreate.
 *
 * Deliberately *not* driven by animation scale or dropped frames: the system
 * cannot tell which frames were slowed down by the blur, so auto-switching on
 * jank would flap between the two looks instead of settling.
 */
object EffectsMode {
    const val AUTO = 0
    const val ON = 1
    const val OFF = 2

    /** Preference, one of [AUTO], [ON], [OFF]. */
    var mode by mutableStateOf(AUTO)

    /** True while the system reports battery saver. Only consulted in [AUTO]. */
    var batterySaver by mutableStateOf(false)

    /** The value every blur and odometer call site reads. */
    val enabled: Boolean
        get() = when (mode) {
            ON -> true
            OFF -> false
            else -> !batterySaver
        }
}
