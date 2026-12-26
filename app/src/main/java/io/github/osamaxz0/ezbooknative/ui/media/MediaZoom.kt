// Adapted from opencode-mobile :feature:media (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Source: ZoomableImagePage.kt MediaInsets / MediaZoomGeometry / MediaZoomState (slice 2).
// Stripped: handsOffToPager (no pager), onFrame/reportFrame (the controller owns the frame),
// fadingFrom cross-fade frames (single-Image rendering here: reduced-motion zoom snaps
// instantly instead — see animateTo), MotionRole/Tunable (hard settle spring ζ1.0 ≈247).
package io.github.osamaxz0.ezbooknative.ui.media

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.splineBasedDecay
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class MediaInsets(val top: Float, val left: Float, val bottom: Float, val right: Float) {
    companion object {
        val Zero = MediaInsets(0f, 0f, 0f, 0f)
    }
}

/**
 * Where a zoomable image sits and how far it zooms, in a page's units. The image lays out fitted at
 * zoom scale 1, so 1 is fit. Android works in pixels, so callers pass `displayScale = 1` with pixel
 * sizes. [MediaZoomGeometry.handsOffToPager] is dropped: this viewer has no pager.
 */
object MediaZoomGeometry {
    /** However small the image, it zooms at least this far. */
    const val smallestMaximumScale: Float = 4f

    /** A double tap on an image that nearly fills the page zooms this far. */
    const val doubleTapScale: Float = 2.5f

    /** The image fitted inside the page, whole. */
    fun fittedSize(image: Size, bounds: Size): Size {
        if (image.width <= 0 || image.height <= 0 || bounds.width <= 0 || bounds.height <= 0) return Size.Zero
        val scale = min(bounds.width / image.width, bounds.height / image.height)
        return Size(image.width * scale, image.height * scale)
    }

    /** Insets that centre content smaller than the page along that axis. */
    fun centeringInsets(content: Size, bounds: Size): MediaInsets {
        val horizontal = max((bounds.width - content.width) / 2, 0f)
        val vertical = max((bounds.height - content.height) / 2, 0f)
        return MediaInsets(top = vertical, left = horizontal, bottom = vertical, right = horizontal)
    }

    /** Far enough to see the image's pixels at twice their size on screen. */
    fun maximumScale(pixelSize: Size, fitted: Size, displayScale: Float): Float {
        if (fitted.width <= 0 || displayScale <= 0) return smallestMaximumScale
        val native = pixelSize.width / (fitted.width * displayScale)
        return max(smallestMaximumScale, native * 2)
    }

    /**
     * Like Photos: an image with bars around it zooms to fill the page; one that already
     * nearly fills it zooms in further.
     */
    fun doubleTapScale(fitted: Size, bounds: Size, maximum: Float): Float {
        if (fitted.width <= 0 || fitted.height <= 0) return 1f
        val fill = max(bounds.width / fitted.width, bounds.height / fitted.height)
        return min(max(fill, doubleTapScale), maximum)
    }

    /**
     * The part of the fitted image to zoom into: the page's shape at [scale], centred on
     * [point] but kept inside the image, and centred on the image along any axis where the
     * image is the smaller.
     */
    fun zoomRect(point: Offset, scale: Float, bounds: Size, content: Size): Rect {
        val size = Size(bounds.width / scale, bounds.height / scale)
        fun origin(point: Float, length: Float, content: Float): Float =
            if (length >= content) (content - length) / 2 else min(max(point - length / 2, 0f), content - length)
        val origin = Offset(origin(point.x, size.width, content.width), origin(point.y, size.height, content.height))
        return Rect(origin, size)
    }

    /**
     * The content offset that puts [point] (in zoomed content) in the middle of the page, kept
     * within the content's edges.
     */
    fun contentOffset(point: Offset, bounds: Size, content: Size, insets: MediaInsets): Offset {
        fun clamp(value: Float, low: Float, high: Float): Float = min(max(value, low), max(low, high))
        return Offset(
            clamp(point.x - bounds.width / 2, -insets.left, content.width - bounds.width + insets.right),
            clamp(point.y - bounds.height / 2, -insets.top, content.height - bounds.height + insets.bottom),
        )
    }
}

/**
 * Double-tap arbitration, decided inside the viewer's one gesture loop (no second tap
 * detector — the slice-1 invariant). A second tap counts as the double-tap half when it
 * starts within 300 ms of the previous tap's up and lands within 2× touch slop of it.
 */
internal object DoubleTapMath {
    const val windowMs: Long = 300L

    fun isDoubleTap(previousUpMs: Long, previousPos: Offset, downMs: Long, pos: Offset, slop: Float): Boolean {
        if (previousUpMs < 0L) return false
        val dt = downMs - previousUpMs
        if (dt < 0L || dt > windowMs) return false
        return (pos - previousPos).getDistance() <= slop * 2f
    }
}

/** Hard settle spring (source Motion.settle: ζ1.0, stiffness ≈247), made literal. */
private val SettleZoomSpec = spring<Float>(dampingRatio = 1.0f, stiffness = 247f, visibilityThreshold = 0.0005f)

/**
 * One photo's zoom: a scroll view's zoom scale and content offset, with the image fitted at
 * scale 1 and centred by insets. A plain object owning per-frame motion; the viewer drives
 * it from the one gesture loop. Here the "page" is the resting frame (the 16 dp-inset fit),
 * so scale 1 is exactly the slice-1 resting frame.
 */
@Stable
class MediaZoomState internal constructor(pixelSize: Size) {
    var pixelSize: Size = pixelSize
        private set

    var zoomScale by mutableFloatStateOf(1f)
        private set
    var contentOffset by mutableStateOf(Offset.Zero)
        private set

    /** The page size the image was last fitted to. */
    private var laidOutSize by mutableStateOf(Size.Zero)
    private var fitted by mutableStateOf(Size.Zero)
    var maximumZoomScale = MediaZoomGeometry.smallestMaximumScale
        private set
    private val minimumZoomScale = 1f

    private var animation: Job? = null

    val isZoomed: Boolean get() = zoomScale > minimumZoomScale + 0.01f

    /** Which drives accessibility. */
    var zoomedForAccessibility by mutableStateOf(false)
        private set

    val bounds: Size get() = laidOutSize
    val contentSize: Size get() = Size(fitted.width * zoomScale, fitted.height * zoomScale)
    val contentInset: MediaInsets get() = MediaZoomGeometry.centeringInsets(contentSize, laidOutSize)

    /** Where the image is drawn in the page: fitted, or where a zoom has it. */
    val imageFrame: Rect
        get() = Rect(Offset(-contentOffset.x, -contentOffset.y), contentSize)

    /** The encoded pixel size arrived/changed (header bounds, then bitmap fallback): refit the max. */
    fun updatePixelSize(size: Size) {
        if (size == pixelSize) return
        pixelSize = size
        if (fitted.width > 0) {
            maximumZoomScale = MediaZoomGeometry.maximumScale(pixelSize = size, fitted = fitted, displayScale = 1f)
            if (zoomScale > maximumZoomScale) {
                zoomScale = maximumZoomScale
            }
        }
    }

    /** Fit when the page size changes. */
    fun layout(size: Size) {
        if (size != laidOutSize) fit(size)
    }

    /**
     * Fits the image to the page, keeping a zoom's scale and the point in the middle of the
     * screen across a size change, like a rotation.
     */
    private fun fit(size: Size) {
        if (size.width <= 0 || size.height <= 0) return
        val content = contentSize
        val keep: Pair<Float, Offset>? = if (isZoomed && content.width > 0 && content.height > 0) {
            zoomScale to Offset(
                (contentOffset.x + laidOutSize.width / 2) / content.width,
                (contentOffset.y + laidOutSize.height / 2) / content.height,
            )
        } else {
            null
        }
        animation?.cancel()
        laidOutSize = size
        zoomScale = 1f
        fitted = MediaZoomGeometry.fittedSize(pixelSize, size)
        maximumZoomScale = MediaZoomGeometry.maximumScale(
            pixelSize = pixelSize,
            fitted = fitted,
            displayScale = 1f,
        )
        if (keep != null) zoomScale = min(keep.first, maximumZoomScale)
        contentOffset = if (keep != null) {
            MediaZoomGeometry.contentOffset(
                point = Offset(keep.second.x * contentSize.width, keep.second.y * contentSize.height),
                bounds = size,
                content = contentSize,
                insets = contentInset,
            )
        } else {
            Offset(-contentInset.left, -contentInset.top)
        }
        reportZoom()
    }

    private fun reportZoom() {
        zoomedForAccessibility = isZoomed
    }

    // MARK: Offsets

    private fun offsetRange(scale: Float): Pair<Offset, Offset> {
        val content = Size(fitted.width * scale, fitted.height * scale)
        val insets = MediaZoomGeometry.centeringInsets(content, laidOutSize)
        val low = Offset(-insets.left, -insets.top)
        val high = Offset(
            max(-insets.left, content.width - laidOutSize.width + insets.right),
            max(-insets.top, content.height - laidOutSize.height + insets.bottom),
        )
        return low to high
    }

    private fun clamped(offset: Offset, scale: Float): Offset {
        val (low, high) = offsetRange(scale)
        return Offset(offset.x.coerceIn(low.x, high.x), offset.y.coerceIn(low.y, high.y))
    }

    private fun set(scale: Float, offset: Offset) {
        zoomScale = scale
        contentOffset = offset
        reportZoom()
    }

    // MARK: Gestures

    internal fun stopAnimation() {
        animation?.cancel()
        animation = null
    }

    /**
     * Adopts an in-flight transform (a dismiss drag / interrupted flight folded by the
     * controller) as the zoom state, unclamped: the pinch that took over continues from
     * exactly what was on screen. The controller clears its own drag transform after.
     */
    internal fun adopt(scale: Float, offset: Offset) {
        stopAnimation()
        set(scale, offset)
    }

    /** A pinch about [centroid] (page coordinates); past either limit with resistance. */
    internal fun pinch(rawScale: Float, centroid: Offset, pan: Offset) {
        val scale = rubberScale(rawScale)
        val origin = Offset(-contentOffset.x, -contentOffset.y)
        val ratio = scale / zoomScale
        val newOrigin = Offset(
            centroid.x - (centroid.x - origin.x) * ratio + pan.x,
            centroid.y - (centroid.y - origin.y) * ratio + pan.y,
        )
        set(scale, clamped(Offset(-newOrigin.x, -newOrigin.y), scale))
    }

    private fun rubberScale(raw: Float): Float = when {
        raw > maximumZoomScale -> maximumZoomScale * (raw / maximumZoomScale).pow(0.35f)
        raw < minimumZoomScale -> minimumZoomScale * (raw / minimumZoomScale).pow(0.35f)
        else -> raw
    }

    /**
     * Pans to [rawOffset] (the finger's unbounded offset), rubber-banding past the content's
     * edges. An axis the content doesn't overflow stays put, as a scroll view without
     * `alwaysBounce…` locks it.
     */
    internal fun pan(rawOffset: Offset) {
        val (low, high) = offsetRange(zoomScale)
        fun band(value: Float, low: Float, high: Float, dimension: Float): Float = when {
            high <= low -> low
            value < low -> low - rubber(low - value, dimension)
            value > high -> high + rubber(value - high, dimension)
            else -> value
        }
        set(zoomScale, Offset(band(rawOffset.x, low.x, high.x, laidOutSize.width), band(rawOffset.y, low.y, high.y, laidOutSize.height)))
    }

    /** UIScrollView's rubber band: `(1 − 1 / (x × 0.55 / d + 1)) × d`. */
    private fun rubber(excess: Float, dimension: Float): Float {
        if (dimension <= 0) return 0f
        return (1 - 1 / (excess * 0.55f / dimension + 1)) * dimension
    }

    /** Release after a pan under reduced motion / effects off: flush to the edges, no spring. */
    internal fun clampInstant() {
        set(zoomScale, clamped(contentOffset, zoomScale))
    }

    /** Release after a pinch: back within the limits, about [focus]. Reduced motion snaps. */
    internal fun settleZoom(scope: CoroutineScope, focus: Offset, reducesMotion: Boolean) {
        val target = zoomScale.coerceIn(minimumZoomScale, maximumZoomScale)
        val ratio = if (zoomScale > 0f) target / zoomScale else 1f
        val origin = Offset(-contentOffset.x, -contentOffset.y)
        val newOrigin = Offset(focus.x - (focus.x - origin.x) * ratio, focus.y - (focus.y - origin.y) * ratio)
        animateTo(scope, target, clamped(Offset(-newOrigin.x, -newOrigin.y), target), crossFade = reducesMotion)
    }

    /**
     * Release after a pan: decelerates with momentum and, like a scroll view, bounces when the
     * momentum meets an edge (out past it with the speed it had, then back flush); a release
     * already past an edge springs back. Each axis the content overflows moves on its own.
     * Reduced motion / effects off: flush instantly, no decay.
     */
    internal fun fling(scope: CoroutineScope, velocity: Offset, density: Density, reducesMotion: Boolean) {
        if (reducesMotion) {
            clampInstant()
            return
        }
        val inside = clamped(contentOffset, zoomScale)
        if (inside != contentOffset) {
            animateTo(scope, zoomScale, inside, crossFade = false)
            return
        }
        val (low, high) = offsetRange(zoomScale)
        animation?.cancel()
        animation = scope.launch {
            val decay = splineBasedDecay<Float>(density)
            var x = contentOffset.x
            var y = contentOffset.y
            suspend fun axis(start: Float, speed: Float, low: Float, high: Float, apply: (Float) -> Unit) {
                if (high <= low || speed == 0f) return
                val animatable = Animatable(start)
                animatable.updateBounds(low, high)
                val result = animatable.animateDecay(speed, decay) { apply(value) }
                if (result.endReason != AnimationEndReason.BoundReached) return
                // The bounce: out past the edge with the momentum left, then back flush.
                val edge = animatable.value
                animatable.updateBounds(Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY)
                animatable.animateTo(edge, SettleZoomSpec, initialVelocity = result.endState.velocity) { apply(value) }
            }
            coroutineScope {
                launch { axis(x, -velocity.x, low.x, high.x) { x = it; set(zoomScale, Offset(x, y)) } }
                launch { axis(y, -velocity.y, low.y, high.y) { y = it; set(zoomScale, Offset(x, y)) } }
            }
        }
    }

    // MARK: Zooming

    /** Zooms in about [point], in page coordinates. */
    internal fun zoomIn(scope: CoroutineScope, point: Offset, reducesMotion: Boolean) {
        if (laidOutSize.width <= 0 || fitted.width <= 0) return
        val inImage = Offset((point.x + contentOffset.x) / zoomScale, (point.y + contentOffset.y) / zoomScale)
        val scale = MediaZoomGeometry.doubleTapScale(fitted = fitted, bounds = laidOutSize, maximum = maximumZoomScale)
        val rect = MediaZoomGeometry.zoomRect(point = inImage, scale = scale, bounds = laidOutSize, content = fitted)
        // UIScrollView `zoom(to:)`: the rect fills the page.
        val target = min(laidOutSize.width / rect.width, laidOutSize.height / rect.height).coerceIn(minimumZoomScale, maximumZoomScale)
        val offset = clamped(Offset(rect.left * target, rect.top * target), target)
        animateTo(scope, target, offset, crossFade = reducesMotion)
    }

    internal fun zoomInAtCentre(scope: CoroutineScope, reducesMotion: Boolean) {
        val frame = imageFrame
        zoomIn(scope, frame.center, reducesMotion)
    }

    internal fun zoomOut(scope: CoroutineScope, reducesMotion: Boolean) {
        val insets = MediaZoomGeometry.centeringInsets(fitted, laidOutSize)
        animateTo(scope, minimumZoomScale, Offset(-insets.left, -insets.top), crossFade = reducesMotion)
    }

    /** Pages left behind return to fit. */
    fun resetZoom() {
        if (zoomScale == minimumZoomScale) return
        stopAnimation()
        val insets = MediaZoomGeometry.centeringInsets(fitted, laidOutSize)
        set(minimumZoomScale, Offset(-insets.left, -insets.top))
    }

    /**
     * The scroll view's own zoom animation, which a touch interrupts. Under reduce motion the
     * source cross-fades two frames; this host draws one Image, so the reduced path snaps
     * straight to the target here (documented slice-2 choice) — gestures still work.
     */
    private fun animateTo(scope: CoroutineScope, scale: Float, offset: Offset, crossFade: Boolean) {
        animation?.cancel()
        if (crossFade) {
            set(scale, offset)
            return
        }
        val startScale = zoomScale
        val startOffset = contentOffset
        animation = scope.launch {
            animate(0f, 1f, animationSpec = SettleZoomSpec) { p, _ ->
                set(
                    startScale + (scale - startScale) * p,
                    Offset(startOffset.x + (offset.x - startOffset.x) * p, startOffset.y + (offset.y - startOffset.y) * p),
                )
            }
        }
    }
}
