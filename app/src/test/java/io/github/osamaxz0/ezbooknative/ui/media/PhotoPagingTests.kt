package io.github.osamaxz0.ezbooknative.ui.media

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Multi-photo paging arbitration (A3): the pure step/clamp/dominance rules the
 * viewer's one gesture loop applies. Device feel (swipe paging, pinch) is not
 * covered here — see the commit notes; this pins the partition against the
 * owner-signed-off dismiss/pan behaviour.
 */
class PhotoPagingTests {

    private val slop = 18f

    private fun shouldPage(
        current: Int = 0,
        count: Int = 3,
        translation: Offset,
        isZoomed: Boolean = false,
        flightSettled: Boolean = true,
        isLeaving: Boolean = false,
        shown: Boolean = true,
    ): Boolean = PhotoPaging.shouldPage(
        currentIndex = current,
        count = count,
        translation = translation,
        slop = slop,
        isZoomed = isZoomed,
        flightSettled = flightSettled,
        isLeaving = isLeaving,
        shown = shown,
    )

    private fun pageTarget(
        current: Int = 0,
        count: Int = 3,
        translation: Offset,
    ): Int? = PhotoPaging.pageTarget(
        currentIndex = current,
        count = count,
        translation = translation,
        slop = slop,
        isZoomed = false,
        flightSettled = true,
        isLeaving = false,
        shown = true,
    )

    @Test
    fun clampIndexKeepsEveryIndexInsideTheGallery() {
        assertEquals(0, PhotoPaging.clampIndex(-1, 3))
        assertEquals(2, PhotoPaging.clampIndex(2, 3))
        assertEquals(2, PhotoPaging.clampIndex(9, 3))
        assertEquals(0, PhotoPaging.clampIndex(2, 0))
        assertEquals(0, PhotoPaging.clampIndex(0, 1))
    }

    @Test
    fun stepClampsAtBothEdgesWithoutWrapping() {
        assertEquals(0, PhotoPaging.step(0, -1, 3))
        assertEquals(1, PhotoPaging.step(0, 1, 3))
        assertEquals(2, PhotoPaging.step(2, 1, 3))
        assertEquals(1, PhotoPaging.step(2, -1, 3))
        assertEquals(0, PhotoPaging.step(0, 1, 1))
        assertFalse(PhotoPaging.canStep(0, -1, 3))
        assertTrue(PhotoPaging.canStep(0, 1, 3))
        assertFalse(PhotoPaging.canStep(2, 1, 3))
        assertFalse("a single photo has no step", PhotoPaging.canStep(0, 1, 1))
        assertFalse(PhotoPaging.canStep(0, -1, 0))
    }

    @Test
    fun swipeLeftIsNextAndSwipeRightIsPrevious() {
        assertEquals(1, PhotoPaging.direction(Offset(-100f, 10f)))
        assertEquals(-1, PhotoPaging.direction(Offset(100f, -10f)))
        assertEquals(0, PhotoPaging.direction(Offset(0f, 50f)))
        assertEquals(1, pageTarget(current = 0, translation = Offset(-120f, 20f)))
        assertEquals(0, pageTarget(current = 1, translation = Offset(120f, -20f)))
        assertEquals(2, pageTarget(current = 1, translation = Offset(-120f, 0f)))
    }

    @Test
    fun pagingClaimsOnlyPastSlopAndOnlyHorizontalDominant() {
        assertFalse("inside slop is a tap", shouldPage(translation = Offset(-10f, 0f)))
        assertFalse("exactly at slop does not claim", shouldPage(translation = Offset(-slop, 0f)))
        assertTrue(shouldPage(translation = Offset(-40f, 10f)))
        // Downward-dominant stays the dismiss drag's, never a page.
        assertFalse(shouldPage(translation = Offset(-10f, 120f)))
        assertFalse(shouldPage(translation = Offset(10f, 120f)))
        // Exactly diagonal claims neither mode (strict dominances).
        assertFalse(shouldPage(translation = Offset(-60f, 60f)))
        assertFalse(shouldPage(translation = Offset(0f, 0f)))
    }

    @Test
    fun pagingNeverClaimsWhileZoomedLeavingHiddenOrMidFlight() {
        // While zoomed a horizontal drag pans instead (the loop claims Pan first).
        assertFalse(shouldPage(translation = Offset(-120f, 0f), isZoomed = true))
        assertFalse("a committed close swallows every touch", shouldPage(translation = Offset(-120f, 0f), isLeaving = true))
        assertFalse(shouldPage(translation = Offset(-120f, 0f), shown = false))
        // A swipe caught mid-open-flight restores to rest on the same page.
        assertFalse(shouldPage(translation = Offset(-120f, 0f), flightSettled = false))
        assertNull(
            PhotoPaging.pageTarget(
                currentIndex = 0, count = 3, translation = Offset(-120f, 0f), slop = slop,
                isZoomed = true, flightSettled = true, isLeaving = false, shown = true,
            ),
        )
    }

    @Test
    fun edgesAndSinglePhotoClaimNothing() {
        assertFalse("previous from the first page", shouldPage(current = 0, translation = Offset(120f, 0f)))
        assertFalse("next from the last page", shouldPage(current = 2, translation = Offset(-120f, 0f)))
        assertFalse("one photo is the old viewer", shouldPage(count = 1, translation = Offset(-120f, 0f)))
        assertFalse(shouldPage(count = 0, translation = Offset(-120f, 0f)))
        assertNull(pageTarget(current = 2, translation = Offset(-120f, 0f)))
        assertNull(pageTarget(current = 0, count = 1, translation = Offset(-120f, 0f)))
    }

    @Test
    fun aReversedDragPagesByItsFinalDirection() {
        // Claimed by an early leftward move, lifted rightward past slop: the lift
        // decision re-reads the accumulated translation, so it goes previous.
        assertEquals(0, pageTarget(current = 1, translation = Offset(90f, 5f)))
        // ...but a drag that comes back under slop by lift commits nothing.
        assertNull(pageTarget(current = 1, translation = Offset(-5f, 90f)))
    }
    // --- finger-follow release decision (0.94.2) ---

    @Test fun commit_pastFractionNext() {
        assertEquals(1, PhotoPaging.pageCommitStep(-500f, 0f, 1000f, 1200f, currentIndex = 1, count = 5))
    }

    @Test fun commit_pastFractionPrevious() {
        assertEquals(-1, PhotoPaging.pageCommitStep(500f, 0f, 1000f, 1200f, currentIndex = 1, count = 5))
    }

    @Test fun commit_smallOffsetSpringsBack() {
        assertNull(PhotoPaging.pageCommitStep(-200f, 0f, 1000f, 1200f, currentIndex = 1, count = 5))
    }

    @Test fun commit_flingTurnsPageDespiteSmallOffset() {
        assertEquals(1, PhotoPaging.pageCommitStep(-80f, -3000f, 1000f, 1200f, currentIndex = 1, count = 5))
        assertEquals(-1, PhotoPaging.pageCommitStep(80f, 3000f, 1000f, 1200f, currentIndex = 1, count = 5))
    }

    @Test fun commit_offsetWinsOverOpposingVelocity() {
        assertEquals(1, PhotoPaging.pageCommitStep(-600f, 3000f, 1000f, 1200f, currentIndex = 1, count = 5))
    }

    @Test fun commit_clampsAtEdges() {
        assertNull(PhotoPaging.pageCommitStep(-600f, -3000f, 1000f, 1200f, currentIndex = 4, count = 5))
        assertNull(PhotoPaging.pageCommitStep(600f, 3000f, 1000f, 1200f, currentIndex = 0, count = 5))
    }

    @Test fun commit_needsWidthAndPages() {
        assertNull(PhotoPaging.pageCommitStep(-600f, -3000f, 0f, 1200f, currentIndex = 0, count = 5))
        assertNull(PhotoPaging.pageCommitStep(-600f, -3000f, 1000f, 1200f, currentIndex = 0, count = 1))
    }

    // --- touch-down vs a running page job (spam-swipe resistance, owner) ---

    @Test fun touchDuringCommitCompletesItInstantly() {
        // A tracked commit target always wins, job active or not: the touch
        // lands that page and starts the new gesture from it, so successive
        // rapid swipes advance 1/3 -> 2/3 -> 3/3 instead of snapping back.
        assertEquals(
            PhotoPaging.PageTouchAction.CompletePendingCommit,
            PhotoPaging.touchAction(pendingCommitTarget = 1, pageJobActive = true),
        )
        assertEquals(
            PhotoPaging.PageTouchAction.CompletePendingCommit,
            PhotoPaging.touchAction(pendingCommitTarget = 2, pageJobActive = false),
        )
        assertEquals(
            PhotoPaging.PageTouchAction.CompletePendingCommit,
            PhotoPaging.touchAction(pendingCommitTarget = 0, pageJobActive = true),
        )
    }

    @Test fun touchDuringSpringBackCancelsIt() {
        assertEquals(
            PhotoPaging.PageTouchAction.CancelSpringBack,
            PhotoPaging.touchAction(pendingCommitTarget = null, pageJobActive = true),
        )
    }

    @Test fun touchWithNoPageJobDoesNothing() {
        assertEquals(
            PhotoPaging.PageTouchAction.None,
            PhotoPaging.touchAction(pendingCommitTarget = null, pageJobActive = false),
        )
    }

}
