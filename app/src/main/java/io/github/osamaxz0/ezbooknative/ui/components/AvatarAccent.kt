package io.github.osamaxz0.ezbooknative.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.graphics.Color
import coil3.BitmapImage
import coil3.Image
import coil3.toBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val HUE_BINS = 24
private const val SAMPLE_SIZE = 32

// Tier 1: the "real colour" gate — a pixel must be at least this saturated for
// its hue to count as the picture's colour.
private const val SAT_VIVID_GATE = 0.18
// Tier 2: any chromatic pixel at all. Kept so hazy / washed-out photos still
// contribute a hue instead of falling back to the theme colour.
private const val SAT_ANY_GATE = 0.0

private fun hueOf(r: Double, g: Double, b: Double, mx: Double, mn: Double, delta: Double): Double {
    val h = when (mx) {
        r -> 60.0 * (((g - b) / delta) % 6.0)
        g -> 60.0 * (((b - r) / delta) + 2.0)
        else -> 60.0 * (((r - g) / delta) + 4.0)
    }
    return if (h < 0.0) h + 360.0 else h
}

private fun hsvToRgb(h: Double, s: Double, v: Double): Triple<Int, Int, Int> {
    val c = v * s
    val hh = (h % 360.0 + 360.0) % 360.0 / 60.0
    val x = c * (1.0 - abs(hh % 2.0 - 1.0))
    val m = v - c
    val (r1, g1, b1) = when (hh.toInt()) {
        0 -> Triple(c, x, 0.0)
        1 -> Triple(x, c, 0.0)
        2 -> Triple(0.0, c, x)
        3 -> Triple(0.0, x, c)
        4 -> Triple(x, 0.0, c)
        else -> Triple(c, 0.0, x)
    }
    fun channel(value: Double): Int = ((value + m) * 255.0).toInt().coerceIn(0, 255)
    return Triple(channel(r1), channel(g1), channel(b1))
}

/**
 * A hue cluster averaged over a subset of the pixels: the weighted-centre
 * colour (r,g,b in 0..1) plus the total weight that backed it.
 */
private data class HueResult(val r: Double, val g: Double, val b: Double, val weight: Double)

private fun dominantHue(pixels: IntArray, minSat: Double): HueResult? {
    if (pixels.isEmpty()) return null
    val weights = DoubleArray(HUE_BINS)
    val sumR = DoubleArray(HUE_BINS)
    val sumG = DoubleArray(HUE_BINS)
    val sumB = DoubleArray(HUE_BINS)

    for (p in pixels) {
        val a = (p ushr 24) and 0xFF
        if (a == 0) continue
        val r = ((p ushr 16) and 0xFF) / 255.0
        val g = ((p ushr 8) and 0xFF) / 255.0
        val b = (p and 0xFF) / 255.0
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val delta = mx - mn
        if (delta <= 0.0) continue
        val s = delta / mx
        if (s < minSat) continue
        val h = hueOf(r, g, b, mx, mn, delta)
        val bin = ((h / 360.0) * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
        // Respect partial transparency without discarding a faint but real
        // image colour. The final theme fallback is reserved for no visible
        // sample pixels at all.
        val w = s * s * mx * (a / 255.0)
        weights[bin] += w
        sumR[bin] += r * w
        sumG[bin] += g * w
        sumB[bin] += b * w
    }

    var bestBin = -1
    var bestWeight = 0.0
    for (i in 0 until HUE_BINS) {
        if (weights[i] > bestWeight) {
            bestWeight = weights[i]
            bestBin = i
        }
    }
    if (bestBin < 0 || bestWeight <= 0.0) return null

    // Average the winning hue bucket with its two circular neighbours so a
    // hue sitting on a bin edge does not skew towards one side.
    var totalW = 0.0
    var r = 0.0
    var g = 0.0
    var b = 0.0
    for (d in -1..1) {
        val i = Math.floorMod(bestBin + d, HUE_BINS)
        val factor = if (d == 0) 1.0 else 0.5
        totalW += weights[i] * factor
        r += sumR[i] * factor
        g += sumG[i] * factor
        b += sumB[i] * factor
    }
    if (totalW <= 0.0) return null
    return HueResult(r / totalW, g / totalW, b / totalW, totalW)
}

/**
 * Picks one accent colour out of an ARGB pixel sample. Two tiers, tried in
 * order:
 *
 *   1. **Vivid** — the strongest hue cluster among pixels at least
 *      [SAT_VIVID_GATE] saturated, clamped into a fully visible, saturated
 *      range. A red shirt, a green logo, anything with a real colour.
 *   2. **Muted** — the same, but over *any* chromatic pixel. A hazy grey-blue
 *      seascape has no vivid hue, but it does have a faint blue; this tier
 *      finds it and renders it as a subdued, still-visible tint.
 *
 * Neutral images retain a neutral outline. Only an empty or fully transparent
 * sample returns null so the caller falls back to the theme colour.
 *
 * Pure Kotlin (no android.graphics) so the choice is unit-testable.
 */
private fun neutralAccentArgb(pixels: IntArray): Int? {
    var brightnessTotal = 0.0
    var alphaTotal = 0.0
    for (p in pixels) {
        val alpha = ((p ushr 24) and 0xFF) / 255.0
        if (alpha <= 0.0) continue
        val r = ((p ushr 16) and 0xFF) / 255.0
        val g = ((p ushr 8) and 0xFF) / 255.0
        val b = (p and 0xFF) / 255.0
        brightnessTotal += ((r + g + b) / 3.0) * alpha
        alphaTotal += alpha
    }
    if (alphaTotal <= 0.0) return null

    // Neutral images still have real pixels. Keep their neutral character,
    // lifting/dimming only enough for the thin outline to remain visible.
    val value = (brightnessTotal / alphaTotal).coerceIn(0.55, 0.78)
    val (r, g, b) = hsvToRgb(0.0, 0.0, value)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

internal fun bestAccentArgb(pixels: IntArray): Int? {
    if (pixels.isEmpty()) return null

    val vivid = dominantHue(pixels, SAT_VIVID_GATE)
    // Try every chromatic pixel next, then preserve an achromatic sample as a
    // neutral outline. Theme primary is only the last resort for an empty or
    // fully transparent image.
    val source = vivid ?: dominantHue(pixels, SAT_ANY_GATE) ?: return neutralAccentArgb(pixels)

    val mx = max(source.r, max(source.g, source.b))
    val mn = min(source.r, min(source.g, source.b))
    val delta = mx - mn
    val h = if (delta <= 0.0) 0.0 else hueOf(source.r, source.g, source.b, mx, mn, delta)
    val s = if (mx <= 0.0) 0.0 else delta / mx

    // Keep the picture's hue but make a 2 dp outline read on both light and
    // dark surfaces. The muted tier gets a gentler push so a near-grey photo
    // becomes a subdued tint rather than a neon one.
    val outS = if (vivid != null) s.coerceIn(0.58, 0.95) else s.coerceIn(0.30, 0.55)
    val outV = if (vivid != null) mx.coerceIn(0.55, 0.82) else mx.coerceIn(0.52, 0.78)
    val (rr, gg, bb) = hsvToRgb(h, outS, outV)
    return (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
}

private fun accentColorFromBitmap(bitmap: Bitmap): Color? {
    if (bitmap.width <= 0 || bitmap.height <= 0) return null
    // 0.95.15 (owner: the outline ALWAYS fell back to the theme primary):
    // Coil's default bitmaps are Config.HARDWARE, and `Canvas(softwareBitmap)
    // .drawBitmap(hardwareBitmap)` throws "Software rendering doesn't support
    // hardware bitmaps". The catch below swallowed that and returned null,
    // so every image looked "empty" and the caller used the theme primary.
    // A hardware bitmap is copied to a software one first.
    var softCopy: Bitmap? = null
    return try {
        val source = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)?.also { softCopy = it } ?: return null
        } else {
            bitmap
        }
        val w = min(SAMPLE_SIZE, source.width).coerceAtLeast(1)
        val h = min(SAMPLE_SIZE, source.height).coerceAtLeast(1)
        val scaled = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            // Draw through a software bitmap so EXIF-rotated pictures and
            // odd configs sample without touching getPixel on the source.
            Canvas(scaled).drawBitmap(
                source,
                Rect(0, 0, source.width, source.height),
                Rect(0, 0, w, h),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            bestAccentArgb(pixels)?.let { Color(it) }
        } finally {
            scaled.recycle()
        }
    } catch (t: Throwable) {
        // Never swallow silently again: a failure here reads as "no accent".
        io.github.osamaxz0.ezbooknative.core.Debug.log("avatar-accent", t)
        null
    } finally {
        softCopy?.recycle()
    }
}

/**
 * Accent colour extracted from a loaded avatar image. Null only when there is
 * genuinely nothing to sample (empty, fully transparent, or perfectly neutral
 * pixels); even a hazy near-grey photo yields a muted tint.
 */
internal fun accentColorFromImage(image: Image): Color? = try {
    val bitmap = when (image) {
        is BitmapImage -> image.bitmap
        else -> image.toBitmap(SAMPLE_SIZE, SAMPLE_SIZE)
    }
    accentColorFromBitmap(bitmap)
} catch (_: Throwable) {
    null
}
