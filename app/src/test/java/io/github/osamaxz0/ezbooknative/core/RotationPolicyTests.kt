package io.github.osamaxz0.ezbooknative.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.92.25 BREAK-1 regression: the portrait pin must not be requested
 * against a landscape display whose rotation is locked (auto-rotate off)
 * — the system answers such a request with size-compat letterbox bounds
 * (crushed column) instead of rotating. Multi-window/desktop windows are
 * never pinned. The ordinary phone lock is unchanged.
 */
class RotationPolicyTests {

    @Test
    fun phonePortraitDisplayIsPinned() {
        assertTrue(
            shouldPinPortrait(
                smallestScreenWidthDp = 360,
                landscapeDisplay = false,
                autoRotateOff = false,
                inMultiWindow = false,
            ),
        )
    }

    @Test
    fun phoneColdLaunchHeldLandscapeWithAutoRotateStillPins() {
        // Auto-rotate on: the request rotates the real phone back to
        // portrait, so P2 (Nov 19) behavior is preserved.
        assertTrue(
            shouldPinPortrait(
                smallestScreenWidthDp = 360,
                landscapeDisplay = true,
                autoRotateOff = false,
                inMultiWindow = false,
            ),
        )
    }

    @Test
    fun lockedLandscapeDisplayIsNotPinned() {
        // BREAK-1 repro state: landscape display (sw444) + rotation
        // locked landscape (auto-rotate off) -> no pin, landscape layout.
        assertFalse(
            shouldPinPortrait(
                smallestScreenWidthDp = 444,
                landscapeDisplay = true,
                autoRotateOff = true,
                inMultiWindow = false,
            ),
        )
    }

    @Test
    fun tabletSmallestWidthIsNeverPinned() {
        assertFalse(
            shouldPinPortrait(
                smallestScreenWidthDp = 600,
                landscapeDisplay = false,
                autoRotateOff = false,
                inMultiWindow = false,
            ),
        )
        assertFalse(
            shouldPinPortrait(
                smallestScreenWidthDp = 683,
                landscapeDisplay = true,
                autoRotateOff = true,
                inMultiWindow = false,
            ),
        )
    }

    @Test
    fun multiWindowIsNeverPinned() {
        assertFalse(
            shouldPinPortrait(
                smallestScreenWidthDp = 337,
                landscapeDisplay = false,
                autoRotateOff = false,
                inMultiWindow = true,
            ),
        )
    }

    // ── Tablet rail gate (0.92.27): rail only in landscape-shaped
    // windows at least 600dp wide; pill everywhere else. ──

    @Test
    fun railInWideLandscapeWindow() {
        assertTrue(useNavRail(windowWidthDp = 1214, windowHeightDp = 682))
    }

    @Test
    fun railAtExactWidthBoundaryLandscape() {
        assertTrue(useNavRail(windowWidthDp = 600, windowHeightDp = 599))
    }

    @Test
    fun pillInPortraitEvenWhenWide() {
        assertFalse(useNavRail(windowWidthDp = 682, windowHeightDp = 1214))
    }

    @Test
    fun pillBelowWidthBoundaryEvenLandscape() {
        // E.g. a snap-half freeform window (sw337dp class): narrow
        // enough that the bottom pill is the right chrome.
        assertFalse(useNavRail(windowWidthDp = 599, windowHeightDp = 360))
    }

    @Test
    fun pillInSquareWindow() {
        assertFalse(useNavRail(windowWidthDp = 600, windowHeightDp = 600))
    }

    @Test
    fun railInWideShortWindowAnyDeviceClass() {
        // Locked-landscape phone / desktop wide-short window: height
        // is the scarce resource there too, so the rail still wins.
        assertTrue(useNavRail(windowWidthDp = 640, windowHeightDp = 360))
    }

    @Test
    fun justBelowTabletBoundaryStillPins() {
        assertTrue(
            shouldPinPortrait(
                smallestScreenWidthDp = 599,
                landscapeDisplay = false,
                autoRotateOff = false,
                inMultiWindow = false,
            ),
        )
    }
}
