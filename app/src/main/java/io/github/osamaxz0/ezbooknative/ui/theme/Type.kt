package io.github.osamaxz0.ezbooknative.ui.theme

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Material 3 Expressive type scale, adapted from Astra's Motion/Type patterns.
 *
 * 30 styles: 15 baseline (weight 500) + 15 *Emphasized* (weight 800). G-Sans Flex
 * renders both through the ROND + weight variable axes. Each weight gets its own
 * preloaded [FontFamily] whose typeface carries IBM Plex Sans Arabic as a glyph
 * fallback, so Arabic text (which G-Sans Flex does not cover) renders in Plex
 * while Latin stays Google Sans.
 *
 * Compose's [FontFamily] selects one font per weight/style and has no per-glyph
 * fallback, which is why the chain is built in [EzFonts] and bound per weight here.
 * API 26-28 cannot attach a custom fallback; those devices keep the system Arabic
 * font. When [useCustomFont] is off the system family is used as-is.
 */
private fun ezFlexFamily(context: Context, weight: Int, rond: Float): FontFamily =
    FontFamily(EzFonts.typeface(context, weight, rond))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun buildTypography(
    useCustomFont: Boolean,
    rond: Float,
    context: Context? = null,
): Typography {
    val familyFor: (FontWeight) -> FontFamily =
        if (useCustomFont && context != null) {
            { weight -> ezFlexFamily(context, weight.weight, rond) }
        } else {
            { _ -> FontFamily.Default }
        }

    fun style(
        weight: FontWeight,
        size: Int,
        lineHeight: Int,
        letterSpacing: Float = 0f,
    ) = TextStyle(
        fontFamily = familyFor(weight),
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
    )

    return Typography(
        displayLarge = style(FontWeight.ExtraBold, 57, 64, -0.25f),
        displayMedium = style(FontWeight.ExtraBold, 45, 52),
        displaySmall = style(FontWeight.ExtraBold, 36, 44),
        headlineLarge = style(FontWeight.ExtraBold, 32, 40),
        headlineMedium = style(FontWeight.Bold, 28, 36),
        headlineSmall = style(FontWeight.Bold, 24, 32),
        titleLarge = style(FontWeight.Bold, 22, 28),
        titleMedium = style(FontWeight.SemiBold, 16, 24, 0.15f),
        titleSmall = style(FontWeight.SemiBold, 14, 20, 0.1f),
        bodyLarge = style(FontWeight.Medium, 16, 24, 0.5f),
        bodyMedium = style(FontWeight.Medium, 14, 20, 0.25f),
        bodySmall = style(FontWeight.Medium, 12, 16, 0.4f),
        labelLarge = style(FontWeight.SemiBold, 14, 20, 0.1f),
        labelMedium = style(FontWeight.Medium, 12, 16, 0.5f),
        labelSmall = style(FontWeight.Medium, 11, 16, 0.5f),
        displayLargeEmphasized = style(FontWeight.ExtraBold, 57, 64, -0.25f),
        displayMediumEmphasized = style(FontWeight.ExtraBold, 45, 52),
        displaySmallEmphasized = style(FontWeight.ExtraBold, 36, 44),
        headlineLargeEmphasized = style(FontWeight.ExtraBold, 32, 40),
        headlineMediumEmphasized = style(FontWeight.ExtraBold, 28, 36),
        headlineSmallEmphasized = style(FontWeight.ExtraBold, 24, 32),
        titleLargeEmphasized = style(FontWeight.ExtraBold, 22, 28),
        titleMediumEmphasized = style(FontWeight.ExtraBold, 16, 24, 0.15f),
        titleSmallEmphasized = style(FontWeight.ExtraBold, 14, 20, 0.1f),
        bodyLargeEmphasized = style(FontWeight.ExtraBold, 16, 24, 0.5f),
        bodyMediumEmphasized = style(FontWeight.ExtraBold, 14, 20, 0.25f),
        bodySmallEmphasized = style(FontWeight.ExtraBold, 12, 16, 0.4f),
        labelLargeEmphasized = style(FontWeight.ExtraBold, 14, 20, 0.1f),
        labelMediumEmphasized = style(FontWeight.ExtraBold, 12, 16, 0.5f),
        labelSmallEmphasized = style(FontWeight.ExtraBold, 11, 16, 0.5f),
    )
}
