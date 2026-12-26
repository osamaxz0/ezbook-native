package io.github.osamaxz0.ezbooknative.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.osamaxz0.ezbooknative.R

/**
 * Monospace faces for the diagnostic screens (app log, crash reports).
 *
 * JetBrains Mono, bundled at two weights only — Regular for body text and
 * SemiBold for the log tag column — because each TTF costs ~275 KB of APK and
 * nothing else in the app renders monospace. The upstream release ships 16
 * weights; adding more is a matter of dropping the TTF into `res/font` and
 * extending the chain below.
 */
val EzMono: FontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
)
