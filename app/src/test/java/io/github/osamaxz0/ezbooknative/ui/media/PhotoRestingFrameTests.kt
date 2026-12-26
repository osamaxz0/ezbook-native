package io.github.osamaxz0.ezbooknative.ui.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The resting frame shared by the landed page and the paging neighbour: fitted
 * inside the 16 dp inset, centred. The neighbour is drawn through this during a
 * page drag and the main page through the same rule after the flip, so at the
 * landing shift of 0 the two frames coincide — a change here must not make the
 * landed image jump scale or position (the 0.94.4+ landing flash).
 */
class PhotoRestingFrameTests {

    private val bounds = Rect(Offset.Zero, Size(1080f, 2400f))
    private val inset = 48f // 16 dp at density 3

    @Test
    fun landscapePhotoFitsTheInsetBoxCentred() {
        // 4:3 landscape in a 984x2304 inset box: width-limited, 984x738, centred.
        val frame = restingFrameForSize(Size(1536f, 1152f), bounds, inset)
        assertEquals(Rect(Offset(48f, 831f), Size(984f, 738f)), frame)
    }

    @Test
    fun portraitPhotoFitsTheInsetBoxCentred() {
        // 3:4 portrait: 984x1312 (scale 0.854166), centred vertically.
        val frame = restingFrameForSize(Size(1152f, 1536f), bounds, inset)
        assertEquals(48f, frame.left, 0.001f)
        assertEquals(984f, frame.width, 0.001f)
        assertEquals(1312f, frame.height, 0.001f)
        assertEquals(544f, frame.top, 0.001f)
    }

    @Test
    fun downscaledAndOriginalSizesOfOnePhotoLandOnTheSameFrame() {
        // The neighbour paints from the 1536px decode, the landed page refits
        // from the header size: same aspect, same frame, no landing jump.
        val decoded = restingFrameForSize(Size(1536f, 1152f), bounds, inset)
        val header = restingFrameForSize(Size(4032f, 3024f), bounds, inset)
        assertEquals(decoded, header)
    }

    @Test
    fun unusableInputsFallBackToBounds() {
        assertEquals(bounds, restingFrameForSize(Size.Zero, bounds, inset))
        assertEquals(Rect.Zero, restingFrameForSize(Size(100f, 100f), Rect.Zero, inset))
    }
}
