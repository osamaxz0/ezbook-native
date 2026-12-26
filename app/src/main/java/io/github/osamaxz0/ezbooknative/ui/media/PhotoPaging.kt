// Multi-photo paging arbitration for the photo viewer (roadmap A3).
// Pure step/clamp/direction logic, extracted from the viewer's one gesture
// loop so the dismiss/pan/pinch/page partition is unit-testable without a
// device. The loop still owns the stream — this object only decides.
package io.github.osamaxz0.ezbooknative.ui.media

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

/**
 * Paging rules inside the existing single gesture loop:
 * - at fit (not zoomed), flight settled, a horizontal-dominant drag past
 *   slop claims Page; a swipe left is next, a swipe right is previous;
 * - pages clamp (no wrap): at an edge the same drag claims nothing and
 *   keeps the pre-paging behaviour (abandon → restore-if-interrupted);
 * - while zoomed a horizontal drag still pans (the loop claims Pan first);
 * - a downward-dominant drag at fit still dismisses — the two dominances
 *   are strict complements (`abs(x) > abs(y)` vs `y > abs(x)`), so an
 *   exactly-diagonal drag claims neither.
 */
internal object PhotoPaging {

    /** [index] clamped into `0 until count`; an empty gallery clamps to 0. */
    fun clampIndex(index: Int, count: Int): Int =
        if (count <= 0) 0 else index.coerceIn(0, count - 1)

    /** [index] moved by [delta], clamped — never wraps. */
    fun step(index: Int, delta: Int, count: Int): Int = clampIndex(index + delta, count)

    /** Whether stepping by [delta] from [index] actually changes the page. */
    fun canStep(index: Int, delta: Int, count: Int): Boolean =
        count > 1 && step(index, delta, count) != clampIndex(index, count)

    /** Swipe direction to page delta: finger left (`x < 0`) → next (+1). */
    fun direction(translation: Offset): Int = when {
        translation.x < 0f -> 1
        translation.x > 0f -> -1
        else -> 0
    }

    /** Strictly more sideways than vertical (and moving sideways at all). */
    fun isHorizontalDominant(translation: Offset): Boolean =
        translation.x != 0f && abs(translation.x) > abs(translation.y)

    /**
     * Whether a drag of [translation] may claim Page (or, at lift, commit
     * to a page). [flightSettled] is false while an open/spring-back flight
     * was interrupted by this gesture's down — paging waits for rest, so a
     * swipe caught mid-flight keeps the slice-1 restore behaviour.
     */
    fun shouldPage(
        currentIndex: Int,
        count: Int,
        translation: Offset,
        slop: Float,
        isZoomed: Boolean,
        flightSettled: Boolean,
        isLeaving: Boolean,
        shown: Boolean,
    ): Boolean {
        if (isLeaving || !shown || isZoomed || !flightSettled) return false
        if (count <= 1) return false
        if (translation.getDistance() <= slop) return false
        if (!isHorizontalDominant(translation)) return false
        return canStep(currentIndex, direction(translation), count)
    }

    /** Release-commit fraction of the page width (source pager snap point). */
    const val COMMIT_FRACTION = 0.3f

    /**
     * The step a released finger-follow drag commits to (0.94.2 — the
     * source's HorizontalPager feel adapted into our one loop): past
     * [COMMIT_FRACTION] of the page width in either direction, OR a fling
     * (velocity in px/s beyond [flingPxPerSec]) whose direction has a page.
     * Offset wins over velocity when both speak; an edge clamps to null
     * (spring back). Returns the signed step (+1 next / -1 previous).
     */
    fun pageCommitStep(
        offsetX: Float,
        velocityX: Float,
        pageWidthPx: Float,
        flingPxPerSec: Float,
        currentIndex: Int,
        count: Int,
    ): Int? {
        if (pageWidthPx <= 0f || count <= 1) return null
        val byOffset = when {
            offsetX < -COMMIT_FRACTION * pageWidthPx -> 1
            offsetX > COMMIT_FRACTION * pageWidthPx -> -1
            else -> 0
        }
        val byVelocity = when {
            velocityX < -flingPxPerSec -> 1
            velocityX > flingPxPerSec -> -1
            else -> 0
        }
        val step = if (byOffset != 0) byOffset else byVelocity
        return if (step != 0 && canStep(currentIndex, step, count)) step else null
    }

    /** What a new touch does to a running page job (the controller tracks which kind it is). */
    enum class PageTouchAction {
        /** A commit follow-through is in flight: land its page instantly, then start the new gesture there. */
        CompletePendingCommit,

        /** A spring-back is in flight: cancel it and reset to the current page, as before. */
        CancelSpringBack,

        /** No page job is running: nothing to interrupt. */
        None,
    }

    /**
     * The touch-down decision for a running page job. A tracked commit target
     * always wins — completing it instantly is what makes rapid successive
     * swipes advance monotonically (1/3 → 2/3 → 3/3) instead of each new touch
     * discarding the previous swipe's commit and snapping back to the page the
     * user started from. Only a spring-back (no commit target) may be cancelled.
     */
    fun touchAction(pendingCommitTarget: Int?, pageJobActive: Boolean): PageTouchAction = when {
        pendingCommitTarget != null -> PageTouchAction.CompletePendingCommit
        pageJobActive -> PageTouchAction.CancelSpringBack
        else -> PageTouchAction.None
    }

    /** The page a committed [translation] lands on, or null for no change. */
    fun pageTarget(
        currentIndex: Int,
        count: Int,
        translation: Offset,
        slop: Float,
        isZoomed: Boolean,
        flightSettled: Boolean,
        isLeaving: Boolean,
        shown: Boolean,
    ): Int? =
        if (shouldPage(currentIndex, count, translation, slop, isZoomed, flightSettled, isLeaving, shown)) {
            step(currentIndex, direction(translation), count)
        } else {
            null
        }
}
