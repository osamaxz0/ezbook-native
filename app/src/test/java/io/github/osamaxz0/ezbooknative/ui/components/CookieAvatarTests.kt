package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class CookieAvatarTests {

    private val allShapes = listOf(
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie12Sided,
    )

    @Test
    fun `every cookie shape fits inside its normalized box`() {
        for (shape in allShapes) {
            val m = cookieRingMetrics(shape)
            assertTrue("min radius positive", m.minRadius > 0f)
            assertTrue("max radius >= min radius", m.maxRadius >= m.minRadius)
            // Normalized shapes sit in 0..1, so the farthest point is at most
            // sqrt(2)/2 from the centre and the ring is never empty.
            assertTrue("max radius sane", m.maxRadius <= 0.75f)
        }
    }

    @Test
    fun `cookie shape for seed is stable and deterministic`() {
        assertEquals(cookieShapeFor("wolly"), cookieShapeFor("wolly"))
        assertEquals(cookieShapeFor("osama"), cookieShapeFor("osama"))
    }

    @Test
    fun `symmetry angle is per-shape and settling snaps to a multiple`() {
        assertEquals(60f, cookieSymmetryDegrees(6), 0.001f)
        assertEquals(40f, cookieSymmetryDegrees(9), 0.001f)
        assertEquals(30f, cookieSymmetryDegrees(12), 0.001f)
        for (sides in intArrayOf(6, 7, 9, 12)) {
            val step = cookieSymmetryDegrees(sides)
            val settled = settleCookieAngle(17.3f, sides)
            val k = settled / step
            assertEquals("settled on a symmetry multiple", k, kotlin.math.round(k), 0.0001f)
            assertEquals(0f, settleCookieAngle(0f, sides), 0.001f)
        }
    }

    @Test
    fun `every seed resolves to one of the four sides`() {
        for (seed in 0..200) {
            assertTrue(cookieSidesFor("seed-$seed") in setOf(6, 7, 9, 12))
        }
    }

    @Test
    fun `cookie4 is no longer in the rotation`() {
        // 0.98.0: Cookie4Sided was dropped because its lobes left an uneven gap
        // around a circular photo. No seed may resolve to it.
        val cookie4 = MaterialShapes.Cookie4Sided
        for (seed in 0..200) {
            assertFalse(cookieShapeFor("seed-$seed") == cookie4)
        }
    }
}
