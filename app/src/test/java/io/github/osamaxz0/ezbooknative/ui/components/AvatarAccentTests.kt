package io.github.osamaxz0.ezbooknative.ui.components

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class AvatarAccentTests {

    private fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a shl 24) or (r shl 16) or (g shl 8) or b

    private fun red(c: Int) = (c ushr 16) and 0xFF
    private fun green(c: Int) = (c ushr 8) and 0xFF
    private fun blue(c: Int) = c and 0xFF

    @Test
    fun `only empty or fully transparent images have no accent`() {
        assertNull(bestAccentArgb(intArrayOf()))
        assertNull(bestAccentArgb(intArrayOf(argb(0, 255, 0, 0), argb(0, 0, 0, 0))))
    }

    @Test
    fun `neutral image keeps a neutral outline instead of using theme fallback`() {
        val c = bestAccentArgb(
            intArrayOf(
                argb(255, 0, 0, 0),
                argb(255, 128, 128, 128),
                argb(255, 255, 255, 255),
            ),
        )
        assertNotNull(c)
        assertTrue(red(c!!) == green(c) && green(c) == blue(c))
    }

    @Test
    fun `partially transparent color still counts as a real image color`() {
        val c = bestAccentArgb(intArrayOf(argb(1, 230, 30, 40)))
        assertNotNull(c)
        assertTrue(red(c!!) > green(c) && red(c) > blue(c))
    }

    @Test
    fun `red picture yields a vivid red outline`() {
        val out = bestAccentArgb(IntArray(40) { argb(255, 220, 40, 40) })
        assertNotNull(out)
        val c = out!!
        assertTrue(red(c) > green(c) && red(c) > blue(c))
        assertTrue(((c ushr 24) and 0xFF) == 0xFF)
    }

    @Test
    fun `small vivid patch beats a large muted background`() {
        val pixels = ArrayList<Int>()
        repeat(200) { pixels += argb(255, 180, 160, 140) }
        repeat(20) { pixels += argb(255, 20, 220, 40) }
        val c = bestAccentArgb(pixels.toIntArray())
        assertNotNull(c)
        assertTrue(green(c!!) > red(c) && green(c) > blue(c))
    }

    @Test
    fun `pastel picture is pushed into a visible range`() {
        val c = bestAccentArgb(IntArray(40) { argb(255, 255, 250, 180) })
        assertNotNull(c)
        val maxChannel = max(red(c!!), max(green(c), blue(c)))
        assertTrue(maxChannel <= 212)
        assertTrue(maxChannel >= 140)
    }

    @Test
    fun `mostly grey with a little colour still finds the colour`() {
        val pixels = IntArray(100) { argb(255, 120, 120, 120) } +
            IntArray(5) { argb(255, 30, 90, 230) }
        val c = bestAccentArgb(pixels)
        assertNotNull(c)
        assertTrue(blue(c!!) > red(c) && blue(c) > green(c))
    }

    @Test
    fun `hazy grey-blue photo yields a muted blue, not the theme fallback`() {
        // No pixel reaches the 0.18 vivid gate (max s ≈ 0.10), but the blue
        // tint is the dominant hue — it must still produce a colour.
        val pixels = IntArray(100) { argb(255, 90, 95, 100) } +
            IntArray(5) { argb(255, 70, 80, 90) }
        val c = bestAccentArgb(pixels)
        assertNotNull(c)
        assertTrue(blue(c!!) > green(c) && green(c) >= red(c))
        // Muted tier: gentler than the vivid clamp (s capped at 0.55, v at 0.78)
        val maxChannel = max(red(c), max(green(c), blue(c)))
        assertTrue(maxChannel <= 200)
    }
}
