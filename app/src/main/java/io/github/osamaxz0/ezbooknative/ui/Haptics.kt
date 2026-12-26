package io.github.osamaxz0.ezbooknative.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.content.ContextCompat

object EzHaptics {
    @Volatile
    var enabled: Boolean = true
        private set

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    /**
     * One short privacy-toggle pulse. Uses ContextCompat.getSystemService (the
     * VIBRATOR_SERVICE constant is deprecated) and VibrationEffect (minSdk 26,
     * so no legacy vibrate(long) path is needed).
     */
    fun pulse(context: Context, durationMs: Long = 120L) {
        if (!enabled) return
        runCatching {
            val vibrator = ContextCompat.getSystemService(context, Vibrator::class.java) ?: return
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}

fun HapticFeedback.ezFeedback(type: HapticFeedbackType) {
    if (EzHaptics.enabled) performHapticFeedback(type)
}
