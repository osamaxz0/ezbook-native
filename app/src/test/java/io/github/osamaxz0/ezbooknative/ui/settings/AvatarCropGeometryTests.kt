package io.github.osamaxz0.ezbooknative.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarCropGeometryTests {

    @Test
    fun `initial transform fits bitmap and centers crop`() {
        val transform = resizeAvatarCropTransform(
            bitmapWidth = 1600,
            bitmapHeight = 900,
            previous = AvatarCropTransform(),
            viewportPx = 600,
        )

        assertEquals(600, transform.viewportPx)
        assertEquals(2f / 3f, transform.scale, 0.0001f)
        assertEquals(-233.333f, transform.offsetX, 0.01f)
        assertEquals(0f, transform.offsetY, 0.01f)
    }

    @Test
    fun `resizing viewport preserves zoom and crop center when possible`() {
        val initial = resizeAvatarCropTransform(
            bitmapWidth = 1600,
            bitmapHeight = 900,
            previous = AvatarCropTransform(),
            viewportPx = 900,
        )
        val zoomed = initial.copy(
            scale = initial.scale * 1.8f,
            offsetX = -initial.viewportPx * 0.42f,
            offsetY = -initial.viewportPx * 0.28f,
        )
        val oldCenterX = (zoomed.viewportPx / 2f - zoomed.offsetX) / zoomed.scale
        val oldCenterY = (zoomed.viewportPx / 2f - zoomed.offsetY) / zoomed.scale

        val resized = resizeAvatarCropTransform(1600, 900, zoomed, 420)

        val newCover = maxOf(420f / 1600, 420f / 900)
        val newCenterX = (resized.viewportPx / 2f - resized.offsetX) / resized.scale
        val newCenterY = (resized.viewportPx / 2f - resized.offsetY) / resized.scale
        assertEquals(1.8f, resized.scale / newCover, 0.0001f)
        assertEquals(oldCenterX, newCenterX, 0.01f)
        assertEquals(oldCenterY, newCenterY, 0.01f)
        assertTrue(resized.offsetX <= 0f)
        assertTrue(resized.offsetY <= 0f)
        assertTrue(resized.offsetX >= resized.viewportPx - 1600 * resized.scale - 0.01f)
        assertTrue(resized.offsetY >= resized.viewportPx - 900 * resized.scale - 0.01f)
    }

    @Test
    fun `unchanged viewport does not alter crop framing`() {
        val current = AvatarCropTransform(500, 0.8f, -100f, -40f)

        assertEquals(current, resizeAvatarCropTransform(1200, 800, current, 500))
    }
}
