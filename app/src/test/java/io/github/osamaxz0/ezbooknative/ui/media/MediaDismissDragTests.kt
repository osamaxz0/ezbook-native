// Adapted from opencode-mobile :feature:media (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Source: MediaDismissDragTests.kt. Tests 1–4 and the controls assertion of 6 are ported against
// the ported pure math in PhotoBitmaps.kt; the source's Store-driven half of test 6 and its
// dark-room test 5 are adapted to the pure helpers this app actually uses
// (controlsAreVisible / photoViewerIsDarkRoom) — no Store/DI exists here to port against.
package io.github.osamaxz0.ezbooknative.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MediaDismissDragTests {

    private val drag = MediaDismissDrag(screenHeight = 900f)

    @Test
    fun shrinksAndRevealsTheSessionAsItIsPulledDown() {
        assertEquals(1f, drag.scale(0f))
        assertEquals(1f, drag.backdropAlpha(0f))
        assertEquals(0.8f, drag.scale(225f), 0.00001f)
        assertEquals(0.5f, drag.backdropAlpha(225f))
        assertEquals(MediaDismissDrag.minimumScale, drag.scale(450f), 0.00001f)
        assertEquals(0f, drag.backdropAlpha(450f))
        // Past the range it holds; above the start it doesn't grow.
        assertEquals(MediaDismissDrag.minimumScale, drag.scale(2000f), 0.00001f)
        assertEquals(1f, drag.scale(-100f))
        assertEquals(1f, drag.backdropAlpha(-100f))
    }

    @Test
    fun roundsTowardTheThumbnailWithTheScale() {
        assertEquals(0f, drag.cornerRadius(0f, toward = 14f))
        assertEquals(7f, drag.cornerRadius(225f, toward = 14f))
        assertEquals(14f, drag.cornerRadius(450f, toward = 14f))
        assertEquals(14f, drag.cornerRadius(2000f, toward = 14f))
        assertEquals(0f, drag.cornerRadius(-50f, toward = 14f))
        // The radius follows the scale, so where the image is, its shape is too.
        for (distance in listOf(0f, 60f, 180f, 300f, 450f)) {
            val shrunk = (1 - drag.scale(distance)) / (1 - MediaDismissDrag.minimumScale)
            assertTrue(abs(drag.cornerRadius(distance, toward = 20f) - 20 * shrunk) < 0.0001f)
        }
    }

    @Test
    fun aCaughtSpringBackContinuesFromItsScale() {
        for (distance in listOf(0f, 90f, 300f, 450f)) {
            assertTrue("$distance", abs(drag.distance(atScale = drag.scale(distance)) - distance) < 0.001f)
        }
    }

    @Test
    fun letsGoPastTheDistanceOrWithAFlickDismisses() {
        assertFalse(MediaDismissDrag.dismisses(distance = 70f, velocity = 0f))
        assertTrue(MediaDismissDrag.dismisses(distance = 200f, velocity = 0f))
        assertTrue(MediaDismissDrag.dismisses(distance = 40f, velocity = 1200f))
        assertFalse("Flicked back up, it stays", MediaDismissDrag.dismisses(distance = 200f, velocity = -600f))
    }

    /** The rule the host applies: a photo viewer is always a dark room. */
    @Test
    fun photoViewerRunsInTheDarkRoom() {
        assertTrue(photoViewerIsDarkRoom())
    }

    @Test
    fun viewerControlsHideFromAccessibilityUntilRevealedOrTalkBackRuns() {
        assertFalse(controlsAreVisible(isShowingControls = false, voiceOver = false, chromeHidden = false))
        assertTrue(controlsAreVisible(isShowingControls = true, voiceOver = false, chromeHidden = false))
        assertTrue(controlsAreVisible(isShowingControls = false, voiceOver = true, chromeHidden = false))
        assertFalse(controlsAreVisible(isShowingControls = true, voiceOver = true, chromeHidden = true))
    }
}
