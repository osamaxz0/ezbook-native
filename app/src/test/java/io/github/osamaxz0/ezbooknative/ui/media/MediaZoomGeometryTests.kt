// Adapted from opencode-mobile :feature:media (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Source: MediaZoomGeometryTests.kt. Ported against the ported MediaZoomGeometry/MediaZoomState
// in MediaZoom.kt; dropped: handsOffToPager (no pager), the Store-driven FullscreenViewerFeatureTests
// (no Store here), and onFrame frame reporting (asserted via imageFrame directly).
package io.github.osamaxz0.ezbooknative.ui.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

/** Android passes pixel sizes with `displayScale = 1`; the geometry is unit-free. */
class MediaZoomGeometryTests {

    private val page = Size(440f, 956f)

    /** CGPoint equality: `-0` equals `0` (Compose's `Offset` compares bits). */
    private fun assertPoint(expected: Offset, actual: Offset) {
        assertTrue("expected $expected but was $actual", expected.x == actual.x && expected.y == actual.y)
    }

    private fun close(a: Size, b: Size): Boolean = abs(a.width - b.width) < 0.001f && abs(a.height - b.height) < 0.001f

    @Test
    fun itsFrameStaysTogetherThroughZoomAndRotation() {
        val zoom = MediaZoomState(Size(1920f, 1080f))
        zoom.layout(Size(320f, 640f))
        assertTrue(close(Size(320f, 180f), zoom.imageFrame.size))
        assertPoint(Offset(160f, 320f), zoom.imageFrame.center)

        zoom.pinch(2f, Offset(160f, 320f), Offset.Zero)
        assertTrue(close(Size(640f, 360f), zoom.imageFrame.size))
        zoom.layout(Size(640f, 320f))
        assertEquals(2f, zoom.zoomScale, 0f)
        assertPoint(Offset(320f, 160f), zoom.imageFrame.center)
    }

    @Test
    fun fitsTheWholeImageInsideThePage() {
        // Landscape: as wide as the page.
        assertTrue(close(MediaZoomGeometry.fittedSize(Size(120f, 90f), page), Size(440f, 330f)))
        // A tall screenshot: as tall as the page.
        assertTrue(close(MediaZoomGeometry.fittedSize(Size(1000f, 4000f), page), Size(239f, 956f)))
        assertEquals(Size.Zero, MediaZoomGeometry.fittedSize(Size.Zero, page))
        assertEquals(Size.Zero, MediaZoomGeometry.fittedSize(Size(10f, 10f), Size.Zero))
    }

    @Test
    fun centresContentSmallerThanThePage() {
        val insets = MediaZoomGeometry.centeringInsets(content = Size(440f, 330f), bounds = page)
        assertEquals(MediaInsets(top = 313f, left = 0f, bottom = 313f, right = 0f), insets)
        // Zoomed past the page along both axes: no insets, the edges are the image's.
        assertEquals(MediaInsets.Zero, MediaZoomGeometry.centeringInsets(content = Size(1300f, 1000f), bounds = page))
        // Pinched below fit, it stays centred.
        val pinched = MediaZoomGeometry.centeringInsets(content = Size(220f, 165f), bounds = page)
        assertEquals(MediaInsets(top = 395.5f, left = 110f, bottom = 395.5f, right = 110f), pinched)
    }

    @Test
    fun zoomsFarEnoughToSeeThePixels() {
        // A 12 MP photo on a 3× screen: one image pixel per screen pixel at
        // about 3×, so it zooms to twice that.
        val fitted = Size(440f, 330f)
        assertTrue(abs(MediaZoomGeometry.maximumScale(pixelSize = Size(4032f, 3024f), fitted = fitted, displayScale = 3f) - 6.109f) < 0.01f)
        // A small image still zooms a useful way.
        assertEquals(MediaZoomGeometry.smallestMaximumScale, MediaZoomGeometry.maximumScale(pixelSize = Size(120f, 90f), fitted = fitted, displayScale = 3f))
        assertEquals(MediaZoomGeometry.smallestMaximumScale, MediaZoomGeometry.maximumScale(pixelSize = Size(120f, 90f), fitted = Size.Zero, displayScale = 3f))
    }

    @Test
    fun doubleTapFillsThePageOrZoomsFurther() {
        // Bars above and below: zoom until it fills the page's height.
        val landscape = MediaZoomGeometry.doubleTapScale(fitted = Size(440f, 330f), bounds = page, maximum = 6f)
        assertTrue(abs(landscape - 956f / 330f) < 0.001f)
        // Already fills it: zoom in a set amount.
        assertEquals(MediaZoomGeometry.doubleTapScale, MediaZoomGeometry.doubleTapScale(fitted = Size(440f, 900f), bounds = page, maximum = 6f))
        // Never past the maximum.
        assertEquals(6f, MediaZoomGeometry.doubleTapScale(fitted = Size(440f, 40f), bounds = page, maximum = 6f))
    }

    @Test
    fun doubleTapZoomsAboutTheTapKeptInsideTheImage() {
        val content = Size(440f, 900f)
        // In the middle: centred on the tap.
        val middle = MediaZoomGeometry.zoomRect(Offset(220f, 450f), scale = 2f, bounds = page, content = content)
        assertEquals(Rect(Offset(110f, 211f), Size(220f, 478f)), middle)
        // Near a corner: slid back inside, so no empty space shows.
        val corner = MediaZoomGeometry.zoomRect(Offset(10f, 890f), scale = 2f, bounds = page, content = content)
        assertEquals(Rect(Offset(0f, 422f), Size(220f, 478f)), corner)
        // Taller than the image at that scale: centred on the image vertically.
        val short = MediaZoomGeometry.zoomRect(Offset(400f, 10f), scale = 2f, bounds = page, content = Size(440f, 330f))
        assertEquals(Rect(Offset(220f, -74f), Size(220f, 478f)), short)
    }

    @Test
    fun keepsAPointCentredWithinTheEdges() {
        val content = Size(1320f, 990f)
        val offset = MediaZoomGeometry.contentOffset(Offset(660f, 495f), bounds = page, content = content, insets = MediaInsets.Zero)
        assertPoint(Offset(440f, 17f), offset)
        // A point near an edge can't pull empty space in.
        val edge = MediaZoomGeometry.contentOffset(Offset(1300f, 0f), bounds = page, content = content, insets = MediaInsets.Zero)
        assertPoint(Offset(880f, 0f), edge)
        // Narrower than the page: held by its centring inset.
        val narrow = MediaZoomGeometry.contentOffset(
            Offset(0f, 500f),
            bounds = page,
            content = Size(300f, 1200f),
            insets = MediaInsets(top = 0f, left = 70f, bottom = 0f, right = 70f),
        )
        assertPoint(Offset(-70f, 22f), narrow)
    }

    @Test
    fun isZoomedOnlyPastTheThreshold() {
        val zoom = MediaZoomState(Size(1920f, 1080f))
        zoom.layout(page)
        assertFalse(zoom.isZoomed)
        zoom.pinch(1.005f, Offset(220f, 478f), Offset.Zero)
        assertFalse("1.005 is within the 1.01 threshold", zoom.isZoomed)
        zoom.pinch(1.5f, Offset(220f, 478f), Offset.Zero)
        assertTrue(zoom.isZoomed)
        assertTrue(zoom.zoomedForAccessibility)
    }

    @Test
    fun pinchPastTheMaximumRubberBandsInsteadOfJumping() {
        val zoom = MediaZoomState(Size(4032f, 3024f))
        zoom.layout(page)
        val max = zoom.maximumZoomScale
        zoom.pinch(max * 4f, Offset(220f, 478f), Offset.Zero)
        // Rubber: past the max, but only by the 0.35-power resistance.
        assertTrue("scale ${zoom.zoomScale} should exceed max $max", zoom.zoomScale > max)
        assertEquals(max * 4f.pow(0.35f), zoom.zoomScale, 0.001f)
    }

    @Test
    fun panAtFitStaysPutOnLockedAxes() {
        val zoom = MediaZoomState(Size(1920f, 1080f))
        zoom.layout(page)
        val atFit = zoom.contentOffset
        zoom.pan(atFit + Offset(500f, -500f))
        assertEquals(atFit, zoom.contentOffset)
    }

    @Test
    fun resetZoomReturnsToExactFit() {
        val zoom = MediaZoomState(Size(1920f, 1080f))
        zoom.layout(page)
        zoom.pinch(2.5f, Offset(220f, 478f), Offset.Zero)
        assertTrue(zoom.isZoomed)
        zoom.resetZoom()
        assertEquals(1f, zoom.zoomScale, 0f)
        assertFalse(zoom.isZoomed)
        assertFalse(zoom.zoomedForAccessibility)
    }

    @Test
    fun doubleTapNeedsTheWindowAndTheSpot() {
        val slop = 18f
        assertFalse(DoubleTapMath.isDoubleTap(-1L, Offset.Zero, 100L, Offset.Zero, slop))
        assertTrue(DoubleTapMath.isDoubleTap(1000L, Offset(100f, 100f), 1150L, Offset(110f, 105f), slop))
        assertFalse("past the 300 ms window", DoubleTapMath.isDoubleTap(1000L, Offset(100f, 100f), 1400L, Offset(100f, 100f), slop))
        assertFalse("too far from the first tap", DoubleTapMath.isDoubleTap(1000L, Offset(100f, 100f), 1150L, Offset(300f, 100f), slop))
    }
}
