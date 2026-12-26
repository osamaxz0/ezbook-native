// Adapted from opencode-mobile :feature:media (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Sources: MediaPresentation.kt (MediaZoomSources registry, MediaZoomSourceNode, MediaThumbnail
// hide, MediaViewerController open/drag/close/settle/predictive-back, MediaViewerHost single-loop
// dismissDrag, StatusBarEffect, MediaPredictiveBackHandler). Stripped: Store/DI presenter, dark
// theme wrapper, video, documents nested-scroll, drawing hand-off, badges, Tunable/MotionRole
// system (hard springs from MotionConstants defaults). Slice 2 adds pinch/pan/
// double-tap zoom via MediaZoom.kt, arbitrated inside the same one gesture loop;
// multi-photo paging (A3, PhotoPaging.kt) is a fourth mode in that same loop.
// Locked decisions: D1 TalkBack = cross-fade + chrome always visible + bars stay; D2 stills never
// auto-hide chrome; D3 tap toggles chrome only; D4 bars hide with chrome, restored on dispose.
package io.github.osamaxz0.ezbooknative.ui.media

import android.app.Activity
import android.view.View
import android.view.ViewParent
import android.view.Window
import androidx.compose.runtime.SideEffect
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Build
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.PhotoPage
import io.github.osamaxz0.ezbooknative.core.PhotoTarget
import io.github.osamaxz0.ezbooknative.core.loadPhotoBytes
import io.github.osamaxz0.ezbooknative.core.rememberReduceMotion
import io.github.osamaxz0.ezbooknative.core.rememberTalkBackEnabled
import io.github.osamaxz0.ezbooknative.core.savePhoto
import io.github.osamaxz0.ezbooknative.core.sharePhoto
import io.github.osamaxz0.ezbooknative.ui.icons.Download
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

// MARK: - Sources

/**
 * The views the photo viewer flies out of and back into. Thumbnails register their layout
 * coordinates by picture id; lookups check the media the source shows now. A UI registry, only
 * touched on the main thread.
 */
@Stable
class PhotoZoomSources internal constructor() {
    /** A registered view. */
    class Source internal constructor() {
        /** The first is the media this view shows. */
        var mediaIDs: List<String> = emptyList()
            internal set
        internal var coordinates: LayoutCoordinates? = null
        internal var cornerRadius: Dp = 0.dp
        internal var density: Float = 1f

        /** Its exact frame in the window, unclipped. */
        val windowRect: Rect?
            get() {
                val coordinates = coordinates?.takeIf { it.isAttached } ?: return null
                val origin = coordinates.positionInWindow()
                return Rect(origin, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
            }

        /** On screen: a view scrolled out of sight is no place to land. */
        internal val isOnScreen: Boolean
            get() {
                val coordinates = coordinates?.takeIf { it.isAttached } ?: return false
                val visible = coordinates.boundsInWindow()
                return visible.width > 0f && visible.height > 0f
            }

        /** Nothing of it clipped away, so the media can land on all of it. */
        internal val isFullyVisible: Boolean
            get() {
                val coordinates = coordinates?.takeIf { it.isAttached } ?: return false
                val visible = coordinates.boundsInWindow()
                val area = coordinates.size.width.toFloat() * coordinates.size.height
                return area > 0f && visible.width * visible.height >= area * 0.98f
            }

        val cornerRadiusPx: Float get() = cornerRadius.value * density
    }

    private val sources = LinkedHashSet<Source>()

    /** The media up full screen. */
    var hiddenID: String? by mutableStateOf(null)
        private set

    internal fun add(source: Source) {
        sources.add(source)
    }

    internal fun remove(source: Source) {
        sources.remove(source)
    }

    fun isHidden(id: String): Boolean = hiddenID == id

    fun hide(id: String?) {
        if (id == hiddenID) return
        hiddenID = id
    }

    /** The on-screen view showing [id]. */
    fun view(id: String?): Source? {
        if (id == null) return null
        val candidates = sources.filter { it.mediaIDs.contains(id) && it.isOnScreen }
        return candidates.firstOrNull { it.mediaIDs.firstOrNull() == id } ?: candidates.firstOrNull()
    }

    companion object {
        /** The process's one registry. */
        val shared: PhotoZoomSources = PhotoZoomSources()
    }
}

private class PhotoSourceElement(
    val ids: List<String>,
    val cornerRadius: Dp,
) : ModifierNodeElement<PhotoSourceNode>() {
    override fun create() = PhotoSourceNode(ids, cornerRadius)

    override fun update(node: PhotoSourceNode) {
        node.source.mediaIDs = ids
        node.source.cornerRadius = cornerRadius
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "photoSource"
        properties["ids"] = ids
    }

    override fun equals(other: Any?) =
        other is PhotoSourceElement && other.ids == ids && other.cornerRadius == cornerRadius

    override fun hashCode() = ids.hashCode() * 31 + cornerRadius.hashCode()
}

private class PhotoSourceNode(
    ids: List<String>,
    cornerRadius: Dp,
) : Modifier.Node(), GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    val source = PhotoZoomSources.Source().also {
        it.mediaIDs = ids
        it.cornerRadius = cornerRadius
    }

    override fun onAttach() {
        PhotoZoomSources.shared.add(source)
    }

    override fun onDetach() {
        PhotoZoomSources.shared.remove(source)
        source.coordinates = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        source.coordinates = coordinates
        source.density = currentValueOf(LocalDensity).density
    }
}

/**
 * Marks a thumbnail the full-screen viewer zooms out of and back into, so the flight can start
 * and land on exactly its frame and shape. The thumbnail leaves the sheet (alpha 0) while its
 * photo is up full screen.
 */
fun Modifier.photoSource(id: String, cornerRadius: Dp = 12.dp): Modifier =
    this.then(PhotoSourceElement(listOf(id), cornerRadius))

// MARK: - Placement

/** Where the viewer draws media laid out at a frame: scaled by [scale] about the origin, moved by [offset], clipped to [clip]. */
internal class MediaPlacement(
    val scale: Float,
    val offset: Offset,
    val clip: Rect?,
    val radius: Float,
    val alpha: Float,
)

/** A rounded rectangle anywhere in the image layer, for a clip smaller than the layer itself. */
private class MediaClipShape(private val rect: RoundRect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(rect)

    override fun equals(other: Any?) = other is MediaClipShape && other.rect == rect

    override fun hashCode() = rect.hashCode()
}

// Hard springs (MotionConstants defaults, made literal): open Surface ζ1.0 ≈204, fly-home
// ζ1.0 ≈273, spring-back ζ0.9 ≈247, fallback-close ζ1.0 ≈439; backdrop dim tween 320 EaseOut.
private val OpenSpring = spring<Float>(dampingRatio = 1.0f, stiffness = 204f, visibilityThreshold = 0.0005f)
private val HomeSpring = spring<Float>(dampingRatio = 1.0f, stiffness = 273f, visibilityThreshold = 0.0005f)
private val SpringBackSpec = spring<Float>(dampingRatio = 0.9f, stiffness = 247f, visibilityThreshold = 0.0005f)
private val AwaySpring = spring<Float>(dampingRatio = 1.0f, stiffness = 439f, visibilityThreshold = 0.0005f)

/**
 * Drives one photo presentation. The image keeps its own layout (the fitted resting frame); the
 * motion is a transform of it: the drag's (`x → dragScale · x + dragOffset`), carried [progress]
 * of the way onto [home] and clipped to its shape. Under Reduce Motion / Effects off / TalkBack
 * it cross-fades instead, and a drag down fades it out.
 */
@Stable
internal class PhotoViewerController(
    private val sourceIds: List<String>,
    initialIndex: Int,
    val reducesMotion: Boolean,
    val talkBack: Boolean,
    private val scope: CoroutineScope,
    private val density: Density,
    private val onDismissed: () -> Unit,
) {
    /** Where the media flies to (open: from): a source's live frame, or a fixed one when there's nowhere to land. */
    private class Home(
        val source: PhotoZoomSources.Source?,
        val frame: Rect,
        val radius: Float,
        /** The source shows this very media, so nothing needs to fade. */
        val showsMedia: Boolean,
    )

    /** The host's size in its own coordinates (sources are in window coordinates). */
    var bounds by mutableStateOf(Rect.Zero)
    var originInWindow = Offset.Zero
    /** The encoded image's pixel size (orientation-adjusted), for the resting fit. */
    var pixelSize: Size? by mutableStateOf(null)

    /**
     * Host-supplied pixel size per page index (the pre-decoded neighbour bitmap's
     * dimensions), consulted by [applyPage] so the flip seeds the NEW page's pixel
     * size in the same snapshot batch as the index change. Without it the landed
     * page's first frame(s) had `pixelSize == null`, and [restingFrame] falls back
     * to the full bounds — a stretched `FillBounds` flash before the header read
     * landed (the landing flash, owner on 0.94.4). Null (no cache entry) keeps the
     * old drop-to-null behaviour; the host's header/stand-in path then refills it
     * before that page's bitmap is assigned.
     */
    var pagePixelSizeProvider: ((Int) -> Size?)? = null

    /** Slice-2 zoom/pan state. Its "page" is the resting frame, so scale 1 == slice-1 rest. */
    val zoom = MediaZoomState(Size.Zero)

    val isZoomed: Boolean get() = zoom.isZoomed

    // MARK: Paging (multi-photo galleries; a single photo is a 1-page gallery)

    /** The page on screen. Observable: the host reloads bitmaps and the chrome dots follow it. */
    var currentIndex by mutableIntStateOf(PhotoPaging.clampIndex(initialIndex, sourceIds.size))
        private set

    /**
     * Finger-follow paging (0.94.2, owner: the commit-at-lift swap "doesn't
     * actually swipe"): during a Page drag the current page translates by
     * this many px and the neighbour ([pageDragTargetIndex], -1 = none)
     * slides in from its edge — the opencode-mobile HorizontalPager feel
     * (pageSpacing snap, ±1 neighbours decoded) adapted into our one loop
     * and single-Image host instead of restructuring the flight/zoom host
     * around a foundation Pager. Release commits or springs back.
     */
    var pageDragOffsetX by mutableFloatStateOf(0f)
        private set
    var pageDragTargetIndex by mutableIntStateOf(-1)
        private set
    private var pageJob: Job? = null

    /**
     * The pending commit's target page, set when a release commit launches its
     * follow-through animation and cleared when it lands, cancels, or is
     * completed early. Its presence distinguishes a COMMIT job (a touch must
     * land it instantly — see [PhotoPaging.touchAction]) from a spring-BACK job
     * (a touch may cancel it freely). Plain field: no UI reads it.
     */
    private var pageCommitTarget: Int? = null

    /**
     * Lands a pending commit NOW instead of letting its follow-through finish:
     * cancels the job and flips to its target in this same batch, so the new
     * gesture starts from the new page. Returns false when nothing was pending
     * (or the flip was refused, offsets reset as the job's own landing path does).
     */
    private fun applyPendingPageCommit(): Boolean {
        val target = pageCommitTarget ?: return false
        pageCommitTarget = null
        pageJob?.cancel()
        if (isLeaving || !shown || !applyPage(target)) {
            pageDragOffsetX = 0f
            pageDragTargetIndex = -1
            return false
        }
        return true
    }

    /**
     * A touch taking over from a running page job: complete a pending commit
     * instantly (rapid successive swipes then advance monotonically — each new
     * touch lands the previous swipe instead of discarding it and snapping
     * back), or cancel a spring-back and reset to the current page. The offset
     * reset is idempotent in the non-commit branches (no frame can paint
     * between the reset and the new gesture's first write).
     */
    private fun interruptPageJobOnTouch() {
        when (PhotoPaging.touchAction(pageCommitTarget, pageJob?.isActive == true)) {
            PhotoPaging.PageTouchAction.CompletePendingCommit -> applyPendingPageCommit()
            PhotoPaging.PageTouchAction.CancelSpringBack,
            PhotoPaging.PageTouchAction.None -> {
                pageJob?.cancel()
                pageDragOffsetX = 0f
                pageDragTargetIndex = -1
            }
        }
    }

    val pageCount: Int get() = sourceIds.size

    /** The current page's thumbnail id: the flight source and the hidden thumbnail follow the page. */
    val currentSourceId: String?
        get() = sourceIds.getOrNull(currentIndex) ?: sourceIds.firstOrNull()

    /** A flight is settled when none is running and this gesture's down didn't fold one. */
    private val flightSettled: Boolean
        get() = !interruptedFlight && motionJob?.isActive != true && pageJob?.isActive != true

    /**
     * Whether a drag of [translation] may claim paging in the gesture loop.
     * Pure rules in [PhotoPaging.shouldPage]; the loop claims Pan first while
     * zoomed and Dismiss only on a downward-dominant drag, so the modes partition.
     */
    fun shouldBeginPage(translation: Offset, slop: Float): Boolean =
        PhotoPaging.shouldPage(
            currentIndex = currentIndex,
            count = pageCount,
            translation = translation,
            slop = slop,
            isZoomed = zoom.isZoomed,
            flightSettled = flightSettled,
            isLeaving = isLeaving,
            shown = shown,
        )

    /**
     * Finish an interrupted open/spring-back flight instantly AT REST (0.94.4):
     * a touch that catches the flight mid-run used to lock paging out for
     * seconds (settle() marks interruptedFlight, every following swipe aborted
     * and re-sprung). For a horizontal Page claim the flight simply ends here —
     * the finger already owns the photo — instead of stranding the gesture.
     * Dismiss/tap paths keep their fold-and-restore behaviour untouched.
     */
    private fun finishFlightAtRest() {
        motionJob?.cancel()
        backdropJob?.cancel()
        // A pending page commit lands first (never discarded by this finish);
        // a spring-back is simply cancelled.
        interruptPageJobOnTouch()
        home = null
        progress = 0f
        dragScale = 1f
        dragOffset = Offset.Zero
        dragRadius = 0f
        backdropAlpha = 1f
        if (reducesMotion) viewAlpha = 1f
        chromeHiddenMotion = false
        interruptedFlight = false
        shown = true
        draggingNow = true
    }

    /**
     * Whether this gesture may claim Page NOW (0.94.4): horizontal-dominant past
     * slop at fit — including a gallery EDGE (the page follows with resistance
     * and springs back, like the source pager's overscroll, instead of the
     * drag being refused outright) and including right after a touch settled
     * the open flight (finished instantly above). Zoom/leave/auth gates stay.
     */
    fun tryBeginPage(total: Offset, slop: Float): Boolean {
        if (isLeaving || zoom.isZoomed || pageCount <= 1) return false
        if (total.getDistance() <= slop) return false
        if (!PhotoPaging.isHorizontalDominant(total)) return false
        if (interruptedFlight || motionJob?.isActive == true) finishFlightAtRest()
        return shown && !isLeaving
    }

    /** A Page drag moved: the current page follows the finger past slop. */
    fun pageDragChanged(totalX: Float, slop: Float) {
        if (reducesMotion || isLeaving || !shown || pageCount <= 1) {
            pageDragOffsetX = 0f
            pageDragTargetIndex = -1
            return
        }
        // Normally settle() at this gesture's down already landed any commit
        // from before it; complete (never cancel) one here too, so this drag's
        // first move cannot eat a still-pending commit. A spring-back cancels.
        interruptPageJobOnTouch()
        val raw = when {
            abs(totalX) <= slop -> 0f
            totalX > 0f -> totalX - slop
            else -> totalX + slop
        }
        val dir = when {
            raw < 0f -> 1
            raw > 0f -> -1
            else -> 0
        }
        val target = if (dir != 0 && PhotoPaging.canStep(currentIndex, dir, pageCount)) {
            PhotoPaging.step(currentIndex, dir, pageCount)
        } else {
            -1
        }
        // Edge resistance (no neighbour that way): the page drags at ~1/3,
        // like the source pager's overscroll feel.
        pageDragOffsetX = if (target == -1 && dir != 0) raw * 0.35f else raw
        pageDragTargetIndex = target
    }

    /** Spring the followed page back to centre (cancelled/abandoned paging). */
    fun pageDragCancelled() {
        if (reducesMotion || pageDragOffsetX == 0f) {
            pageCommitTarget = null
            pageDragOffsetX = 0f
            pageDragTargetIndex = -1
            return
        }
        pageCommitTarget = null
        pageJob?.cancel()
        pageJob = scope.launch {
            val from = pageDragOffsetX
            animate(from, 0f, animationSpec = spring(dampingRatio = 1f, stiffness = 300f)) { v, _ ->
                pageDragOffsetX = v
            }
            pageDragOffsetX = 0f
            pageDragTargetIndex = -1
            draggingNow = false
        }
    }

    /**
     * A paging drag lifted: commit by distance/velocity ([PhotoPaging.pageCommitStep]),
     * animating the follow-through to a full page width before the index flips
     * (so the neighbour lands exactly where the current page was). Reduced
     * motion keeps the pre-0.94.2 instant commit. No commit = spring back.
     */
    fun pageEnded(total: Offset, slop: Float, velocityX: Float) {
        if (reducesMotion) {
            pageDragOffsetX = 0f
            pageDragTargetIndex = -1
            val target = PhotoPaging.pageTarget(
                currentIndex = currentIndex,
                count = pageCount,
                translation = total,
                slop = slop,
                isZoomed = zoom.isZoomed,
                flightSettled = flightSettled,
                isLeaving = isLeaving,
                shown = shown,
            )
            if (target != null) goToPage(target)
            return
        }
        val width = bounds.width
        val flingPx = with(density) { 300.dp.toPx() }
        val step = PhotoPaging.pageCommitStep(pageDragOffsetX, velocityX, width, flingPx, currentIndex, pageCount)
        if (step == null || width <= 0f) {
            pageDragCancelled()
            return
        }
        val target = currentIndex + step
        val exitX = if (step > 0) -width else width
        pageJob?.cancel()
        // Tracked from launch: a touch-down during this follow-through lands
        // the commit instantly (applyPendingPageCommit) instead of discarding
        // it — spam-swiping then advances 1/3 → 2/3 → 3/3, never back to 1/3.
        pageCommitTarget = target
        pageJob = scope.launch {
            val from = pageDragOffsetX
            animate(from, exitX, animationSpec = tween(220, easing = EaseOut)) { v, _ ->
                pageDragOffsetX = v
            }
            // 0.94.3: commit from INSIDE the job. goToPage() refuses while pageJob is
            // active (flightSettled), and this IS pageJob, so the commit was always
            // refused and the offset reset to 0 — the page slid across and snapped back
            // to the first photo. applyPage() skips that self-check; the offset/target
            // reset happens inside it, in the same frame as the index flip.
            pageCommitTarget = null
            if (isLeaving || !shown || !applyPage(target)) {
                pageDragOffsetX = 0f
                pageDragTargetIndex = -1
            }
        }
    }

    /**
     * Changes the page: zoom returns to fit, the pixel size is seeded from the
     * new page's pre-decoded bitmap via [pagePixelSizeProvider] in this same
     * batch (null only on a cache miss, where the host refills it from the new
     * page's header/stand-in before painting that bitmap), the new page's
     * thumbnail becomes the hidden flight source, and the user's chrome choice
     * is kept untouched — only the transient motion hide clears. Refused
     * mid-flight or while leaving: the committed/opening flight is never folded
     * by a page change (the gesture loop's swallow-while-leaving rule applies
     * equally here). Returns whether the page changed (accessibility actions
     * report this).
     */
    fun goToPage(index: Int): Boolean {
        if (isLeaving || !flightSettled) return false
        return applyPage(index)
    }

    /** The page change itself, without the settled-flight guard (the paging commit job calls it from within [pageJob]). */
    private fun applyPage(index: Int): Boolean {
        val target = PhotoPaging.clampIndex(index, pageCount)
        if (target == currentIndex) return false
        pageCommitTarget = null
        // Resolved before any state write below, so the new page's pixel size
        // lands in the same snapshot batch as the index flip — there is no
        // frame with pixelSize == null (restingFrame's full-bounds fallback).
        val nextPixelSize = pagePixelSizeProvider?.invoke(target)
        motionJob?.cancel()
        backdropJob?.cancel()
        zoom.resetZoom()
        zoom.stopAnimation()
        pixelSize = nextPixelSize
        dragScale = 1f
        dragOffset = Offset.Zero
        dragRadius = 0f
        draggingNow = false
        pageJob?.cancel()
        pageDragOffsetX = 0f
        pageDragTargetIndex = -1
        home = null
        progress = 0f
        currentIndex = target
        PhotoZoomSources.shared.hide(currentSourceId)
        chromeHiddenMotion = false
        return true
    }

    fun pageBy(delta: Int): Boolean = goToPage(PhotoPaging.step(currentIndex, delta, pageCount))

    /** Accessibility Previous/Next photo actions (only offered with more than one page). */
    fun previousPageAction(): Boolean = pageBy(-1)

    fun nextPageAction(): Boolean = pageBy(1)

    /** Sets the pixel size and the zoom state's maximum together (header size wins over bitmap fallback). */
    fun setPixelSize(size: Size) {
        if (pixelSize == size) return
        pixelSize = size
        zoom.updatePixelSize(size)
    }

    private var lastTapUpMs = -1L
    private var lastTapPos = Offset.Zero

    var backdropAlpha by mutableFloatStateOf(if (reducesMotion) 1f else 0f)
    /** Reduce Motion: the whole viewer's opacity. */
    var viewAlpha by mutableFloatStateOf(if (reducesMotion) 0f else 1f)
    var isLeaving by mutableStateOf(false)
        private set

    /** The user's chrome choice: tap toggles it. Stills never auto-hide it (D2). */
    var chromeVisibleUser by mutableStateOf(true)
    /** Transient motion hide: during the open flight, a drag, and the close. */
    var chromeHiddenMotion by mutableStateOf(false)
        private set

    private var shown by mutableStateOf(reducesMotion)
    private var dragScale by mutableFloatStateOf(1f)
    private var dragOffset by mutableStateOf(Offset.Zero)
    private var dragRadius by mutableFloatStateOf(0f)
    private var progress by mutableFloatStateOf(0f)
    private var home: Home? by mutableStateOf(null)
    private var draggingNow by mutableStateOf(false)
    /** A touch settled a running flight: its folded transform + transient chrome hide must be
     *  unwound to rest by [restoreToRest] (tap or abandoned gesture), or the photo strands
     *  mid-transform with no chrome (0.92.18). */
    private var interruptedFlight = false

    private var finished = false
    private var motionJob: Job? = null
    private var backdropJob: Job? = null

    // A drag: the point of the media under the finger, where the finger was, and how far down it already was.
    private var dragAnchor = Offset.Zero
    private var dragFinger = Offset.Zero
    private var dragStartDistance = 0f
    private var lastFadeDistance = 0f

    /** Whether the system bars hide: with the chrome (D4), never under TalkBack, restored while leaving. */
    fun statusBarHidden(): Boolean {
        if (talkBack || isLeaving) return false
        if (!chromeHiddenMotion && chromeVisibleUser) return false
        // While dragging, once the session shows through past half, the bars come back (source).
        if (draggingNow && backdropAlpha <= 0.5f) return false
        return true
    }

    /** Light icons over the dark room; the session's own once it shows through. */
    fun statusBarLight(): Boolean = backdropAlpha > 0.5f

    // MARK: Placement

    /** Where the image rests: fitted to the host (16 dp inset), centred. */
    fun restingFrame(): Rect {
        val bounds = bounds
        if (bounds.width <= 0f || bounds.height <= 0f) return bounds
        val size = pixelSize ?: return bounds
        val inset = with(density) { 16.dp.toPx() }
        // Shared with the paging neighbour's frame (restingFrameForSize): one fit
        // rule, so the neighbour at shift 0 and the landed page coincide exactly.
        return restingFrameForSize(size, bounds, inset)
    }

    /**
     * The frame the image is laid out at: the resting frame at exact fit (byte-identical to
     * slice 1), else the zoom state's frame translated into host coordinates. Zoom operates
     * on the image fitted into [restingFrame], so its page frame is that rect.
     */
    fun effectiveFrame(): Rect {
        val rest = restingFrame()
        if (zoom.zoomScale == 1f && !zoom.isZoomed) return rest
        val zf = zoom.imageFrame
        if (zf.width <= 0f || zf.height <= 0f) return rest
        return Rect(rest.topLeft + zf.topLeft, zf.size)
    }

    private fun dragged(rect: Rect): Rect = Rect(
        rect.left * dragScale + dragOffset.x,
        rect.top * dragScale + dragOffset.y,
        rect.right * dragScale + dragOffset.x,
        rect.bottom * dragScale + dragOffset.y,
    )

    /**
     * [placement] of [effective] re-expressed relative to the resting frame, for rendering:
     * the Image always lays out at the resting frame (which fits the host, so the parent
     * never coerces its size) and both flight/drag and zoom ride in its graphicsLayer —
     * a zoomed layout frame larger than the host would be clamped by the parent Box.
     * At fit effective == resting, so this is [placement] unchanged (byte-identical).
     */
    fun composedPlacement(effective: Rect): MediaPlacement {
        val rest = restingFrame()
        val p = placement(effective)
        if (effective == rest || rest.width <= 0f) return p
        val scale = p.scale * (effective.width / rest.width)
        val drawnLeft = effective.left * p.scale + p.offset.x
        val drawnTop = effective.top * p.scale + p.offset.y
        return MediaPlacement(
            scale,
            Offset(drawnLeft - rest.left * scale, drawnTop - rest.top * scale),
            p.clip, p.radius, p.alpha,
        )
    }

    /** Where media laid out at [frame] is drawn now. */
    fun placement(frame: Rect): MediaPlacement {
        if (!shown) return MediaPlacement(1f, Offset.Zero, null, 0f, alpha = 0f)
        val drawn = dragged(frame)
        val visible = drawn.intersect(dragged(bounds))
        val home = home
        if (home == null) {
            // At exact fit with no drag radius there is no clip (slice-1 byte-identical);
            // while zoomed (scale != 1) the image is clipped to the host bounds.
            val clip = if (dragRadius > 0.5f || zoom.zoomScale != 1f) visible else null
            return MediaPlacement(dragScale, dragOffset, clip, dragRadius, alpha = 1f)
        }
        val p = progress
        val target = homeFrame(home)
        val image = lerp(drawn, cover(frame.size, target), p)
        val scale = image.width / max(frame.width, 1f)
        val offset = Offset(image.left - frame.left * scale, image.top - frame.top * scale)
        val alpha = if (home.showsMedia) 1f else (1 - p).coerceIn(0f, 1f)
        return MediaPlacement(scale, offset, lerp(visible, target, p), dragRadius + (home.radius - dragRadius) * p, alpha)
    }

    private fun homeFrame(home: Home): Rect = home.source?.let(::sourceFrame) ?: home.frame

    private fun sourceFrame(source: PhotoZoomSources.Source): Rect? =
        source.windowRect?.translate(-originInWindow.x, -originInWindow.y)

    /** [size] scaled to fill [target], centred on it. */
    private fun cover(size: Size, target: Rect): Rect {
        val scale = max(target.width / max(size.width, 1f), target.height / max(size.height, 1f))
        val width = size.width * scale
        val height = size.height * scale
        val top = target.center.y - height / 2
        return Rect(Offset(target.center.x - width / 2, top), Size(width, height))
    }

    /** The current page's thumbnail source: the flight follows the page on screen. */
    private val source: PhotoZoomSources.Source? get() = PhotoZoomSources.shared.view(currentSourceId)

    /** The source, if it's fully on screen; else a fixed frame about [from]: [scale]d and dropped by [drop]. */
    private fun homeFor(source: PhotoZoomSources.Source?, from: Rect, scale: Float, drop: Float): Home {
        val frame = source?.takeIf { it.isFullyVisible }?.let(::sourceFrame)
        if (source != null && frame != null) {
            val showsMedia = source.mediaIDs.firstOrNull() == currentSourceId
            return Home(source, frame, source.cornerRadiusPx, showsMedia)
        }
        val size = Size(from.width * scale, from.height * scale)
        val fallback = Rect(Offset(from.center.x - size.width / 2, from.center.y - size.height / 2 + drop), size)
        return Home(null, fallback, 0f, showsMedia = false)
    }

    /** Folds a flight caught midway into the drag, so a drag or a close carries on from what's on screen. */
    fun settle() {
        val wasFlying = motionJob?.isActive == true
        motionJob?.cancel()
        // A touch interrupts running animations — but a paging COMMIT is
        // completed instantly, never discarded: cancelling the follow-through
        // here reset the offset to the page the user started from, so swiping
        // again before the 220 ms animation landed always snapped back and
        // rapid swipes could never advance (owner: "resisting trying to come
        // back"). A spring-BACK job is cancelled and reset, as before.
        interruptPageJobOnTouch()
        // Single writer for the backdrop: whoever claims the photo next (drag, spring-back,
        // close) drives backdropAlpha from here. Without this a close's fade tween keeps
        // writing toward 0 while a restore springs it back to 1.
        backdropJob?.cancel()
        val home = home
        if (home != null) {
            val frame = effectiveFrame()
            val placed = placement(frame)
            dragScale = placed.scale
            dragOffset = placed.offset
            dragRadius = max(placed.radius, 0f)
            this.home = null
            progress = 0f
        }
        if (wasFlying) {
            // A touch caught a flight (open or spring-back) mid-run. The folded transform
            // persists and the flight's chromeHiddenMotion would strand true (the open job
            // that clears it was just cancelled): remember the interruption so the
            // gesture's tap/abandon path restores to rest instead of toggling chrome over a
            // stranded photo (0.92.18). A CLOSE is never caught here since 0.92.23 — the
            // gesture loop swallows every touch while isLeaving, so an exit is committed,
            // not cancellable/re-runnable; isLeaving is deliberately left alone.
            interruptedFlight = true
        }
    }

    /**
     * Ends an interrupted flight at rest: the photo springs (or fades) back to its resting
     * frame and the chrome returns to the user's choice. Called by a tap after a settle
     * caught a flight, and when a gesture that settled a flight ends unclaimed.
     */
    fun restoreToRest() {
        if (!interruptedFlight) return
        interruptedFlight = false
        if (reducesMotion) {
            isLeaving = false
            val alpha = viewAlpha
            motionJob?.cancel()
            motionJob = scope.launch {
                animate(alpha, 1f, animationSpec = tween(200, easing = EaseInOut)) { v, _ -> viewAlpha = v }
            }
            chromeHiddenMotion = false
        } else {
            springBack(Velocity.Zero)
        }
    }

    /** Ends an interrupted flight if one is pending (abandoned-gesture path). */
    fun restoreIfInterrupted() {
        if (interruptedFlight) restoreToRest()
    }

    /** A tap: mid-flight aftermath restores to rest; at rest it toggles the chrome. */
    fun tapChrome() {
        if (talkBack) return
        if (interruptedFlight) {
            restoreToRest()
        } else {
            chromeVisibleUser = !chromeVisibleUser
        }
    }

    // MARK: Zoom taps (slice 2, inside the one gesture loop)

    /**
     * A tap lift at [pointHost]: the first tap toggles chrome immediately (slice-1 feel);
     * a second tap within [DoubleTapMath] of the first is a double-tap zoom at this tap's
     * position — and the chrome ends VISIBLE (the first toggle is undone by forcing
     * [chromeVisibleUser] true), so a double tap at fit never ends with chrome hidden.
     * While zoomed, a double tap zooms back out to fit (chrome likewise forced visible).
     */
    fun onTapGesture(pointHost: Offset, downMs: Long, upMs: Long, slop: Float) {
        if (!DoubleTapMath.isDoubleTap(lastTapUpMs, lastTapPos, downMs, pointHost, slop)) {
            lastTapUpMs = upMs
            lastTapPos = pointHost
            tapChrome()
            return
        }
        lastTapUpMs = -1L
        if (interruptedFlight) {
            // A flight was settled by this gesture pair: restoring to rest wins over zooming.
            restoreToRest()
            return
        }
        val pagePoint = pointHost - restingFrame().topLeft
        if (zoom.isZoomed) {
            zoom.zoomOut(scope, reducesMotion)
        } else {
            zoom.zoomIn(scope, pagePoint, reducesMotion)
        }
        chromeVisibleUser = true
        chromeHiddenMotion = false
    }

    /** Accessibility zoom-in about the centre of what's on screen (source custom action). */
    fun zoomInAtCentreAction() {
        zoom.zoomInAtCentre(scope, reducesMotion)
    }

    /** Accessibility zoom-out to fit (source custom action). */
    fun zoomOutAction() {
        zoom.zoomOut(scope, reducesMotion)
    }

    /**
     * A second finger takes the stream into a pinch. Whatever transform a dismiss drag (or a
     * flight settle() folded at down) is holding is adopted into the zoom state — position
     * continuous, chrome visibility preserved (no toggle, no stranded-restore) — and the
     * controller's drag transform is cleared so placement does not apply it twice. The
     * interrupted-flight marker is cleared: pinch takeover is a claim, not an abandon.
     */
    fun pinchTakeover() {
        motionJob?.cancel()
        backdropJob?.cancel()
        // Same rule as settle(): a pending commit lands first, a spring-back cancels.
        interruptPageJobOnTouch()
        if (dragScale != 1f || dragOffset != Offset.Zero || dragRadius != 0f || backdropAlpha != 1f) {
            val rest = restingFrame()
            val drawn = dragged(rest)
            zoom.adopt(dragScale, Offset(-(drawn.left - rest.left), -(drawn.top - rest.top)))
            dragScale = 1f
            dragOffset = Offset.Zero
            dragRadius = 0f
            backdropAlpha = 1f
        }
        if (reducesMotion) viewAlpha = 1f
        interruptedFlight = false
        draggingNow = false
        // chromeHiddenMotion deliberately preserved during the pinch; release clears it.
    }

    /** Centroid pinch in host coordinates, converted to the zoom page (resting frame). */
    fun pinchChanged(rawScale: Float, centroidHost: Offset, pan: Offset) {
        zoom.pinch(rawScale, centroidHost - restingFrame().topLeft, pan)
    }

    fun pinchEnded(focusHost: Offset) {
        draggingNow = false
        zoom.settleZoom(scope, focusHost - restingFrame().topLeft, reducesMotion)
        chromeHiddenMotion = false
    }

    fun panChanged(rawOffset: Offset) {
        zoom.pan(rawOffset)
    }

    fun panEnded(fingerVelocity: Offset) {
        draggingNow = false
        zoom.fling(scope, fingerVelocity, density, reducesMotion)
        chromeHiddenMotion = false
    }

    // MARK: Open

    /** The presentation runs once the content has laid out. */
    fun open() {
        // The opening flight lands at fit: any prior zoom is reset before it starts.
        zoom.resetZoom()
        if (reducesMotion) {
            shown = true
            interruptedFlight = false
            PhotoZoomSources.shared.hide(currentSourceId)
            motionJob = scope.launch {
                animate(viewAlpha, 1f, animationSpec = tween(200, easing = EaseInOut)) { v, _ -> viewAlpha = v }
            }
            return
        }
        if (shown) return
        val from = restingFrame()
        home = homeFor(source, from, scale = 0.94f, drop = 0f)
        progress = 1f
        shown = true
        interruptedFlight = false
        PhotoZoomSources.shared.hide(currentSourceId)
        chromeHiddenMotion = true
        backdropJob = scope.launch {
            animate(backdropAlpha, 1f, animationSpec = tween(320, easing = EaseOut)) { v, _ -> backdropAlpha = v }
        }
        motionJob = scope.launch {
            springRun(OpenSpring, 0f) { p ->
                progress = 1 - p
                // Chrome joins once the photo has mostly filled the screen, not at landing (owner, 0.92.19).
                if (progress <= 0.4f) chromeHiddenMotion = false
            }
            home = null
            progress = 0f
            chromeHiddenMotion = false
        }
    }

    // MARK: Drag

    private val drag: MediaDismissDrag get() = MediaDismissDrag(screenHeight = bounds.height)

    /** Down and steeper than sideways; never while leaving or before shown, and only at fit
     *  (zoomScale <= 1.01): while zoomed a downward drag pans, never dismisses (slice 2). */
    fun shouldBegin(translation: Offset): Boolean {
        if (isLeaving || !shown || zoom.isZoomed) return false
        return translation.y > abs(translation.x)
    }

    /** The media shrinks about the finger, so the spot it holds stays under it, and rounds toward its source. */
    fun dragBegan(anchor: Offset) {
        if (reducesMotion) {
            motionJob?.cancel()
            lastFadeDistance = 0f
            draggingNow = true
            return
        }
        settle()
        backdropJob?.cancel()
        dragAnchor = Offset((anchor.x - dragOffset.x) / dragScale, (anchor.y - dragOffset.y) / dragScale)
        dragFinger = anchor
        dragStartDistance = drag.distance(atScale = dragScale)
        draggingNow = true
        chromeHiddenMotion = true
    }

    fun dragChanged(translation: Offset) {
        if (reducesMotion) {
            fadeChanged(max(0f, translation.y))
            return
        }
        val distance = translation.y + dragStartDistance
        val scale = drag.scale(distance)
        dragScale = scale
        dragOffset = Offset(
            dragFinger.x + translation.x - dragAnchor.x * scale,
            dragFinger.y + translation.y - dragAnchor.y * scale,
        )
        dragRadius = drag.cornerRadius(distance, toward = source?.cornerRadiusPx ?: with(density) { 12.dp.toPx() })
        backdropAlpha = drag.backdropAlpha(distance)
    }

    /** [velocity] in px/s. */
    fun dragEnded(translation: Offset, velocity: Velocity) {
        draggingNow = false
        if (reducesMotion) {
            fadeEnded(max(0f, translation.y), velocity.y)
            return
        }
        val distance = translation.y + dragStartDistance
        if (MediaDismissDrag.dismisses(toDp(distance), toDp(velocity.y))) close(velocity) else springBack(velocity)
    }

    private fun springBack(velocity: Velocity) {
        draggingNow = false
        interruptedFlight = false
        backdropJob?.cancel()
        val rest = effectiveFrame()
        val scale = dragScale
        val offset = dragOffset
        val radius = dragRadius
        val backdrop = backdropAlpha
        val speed = springVelocity(velocity, dragged(rest), rest)
        chromeHiddenMotion = false
        motionJob?.cancel()
        motionJob = scope.launch {
            springRun(SpringBackSpec, speed) { p ->
                dragScale = scale + (1 - scale) * p
                dragOffset = offset * (1 - p)
                dragRadius = radius * (1 - p)
                backdropAlpha = backdrop + (1 - backdrop) * p
            }
            dragScale = 1f
            dragOffset = Offset.Zero
            dragRadius = 0f
        }
    }

    // region Predictive back (Android only)

    /** Whether a predictive back gesture is previewing the dismissal (see [backBegan]). */
    private var backPreviewing = false

    /**
     * A predictive back gesture began: it drives the same drag as a pull down, a little way
     * ([backProgressed]). Returns false when nothing previews (already leaving); the commit
     * still closes.
     */
    fun backBegan(): Boolean {
        // While zoomed the preview is refused (source behaviour); the commit still closes.
        if (isLeaving || !shown || zoom.isZoomed) return false
        dragBegan(bounds.center)
        backPreviewing = true
        return true
    }

    /** [progress] 0..1 from the platform; [fromRightEdge] shifts the media toward the left. */
    fun backProgressed(progress: Float, fromRightEdge: Boolean) {
        if (!backPreviewing) return
        val side = if (fromRightEdge) -1f else 1f
        dragChanged(
            Offset(
                x = side * progress * bounds.width * MediaBackPreview.SIDEWAYS,
                y = progress * drag.range * MediaBackPreview.DOWN,
            ),
        )
    }

    /** The gesture (or a button) committed: the media goes away from wherever it is. */
    fun backCommitted() {
        backPreviewing = false
        close()
    }

    /** The gesture was abandoned: the media springs back to rest. */
    fun backCancelled() {
        if (!backPreviewing) return
        backPreviewing = false
        if (reducesMotion) fadeEnded(distance = 0f, velocity = 0f) else springBack(Velocity.Zero)
    }

    // endregion

    private fun toDp(px: Float): Float = px / density.density

    // MARK: Close

    /**
     * Home into the source, carrying a release's [velocity]. With nowhere to land, media carries
     * on down and fades, shrinking to 0.8 and dropping a quarter of the screen. The source is
     * the CURRENT page's thumbnail ([source] follows [currentIndex]): closing from a paged-to
     * page lands on that page's thumbnail when it is fully on screen (the presenting sheet
     * stays composed underneath, so its registered rect is live); when that thumbnail is
     * scrolled out or clipped, [homeFor] keeps its existing centre fallback — the flight
     * shrinks/drops to the fitted centre and fades, exactly as a close with no source did.
     */
    fun close(velocity: Velocity = Velocity.Zero, flyHome: Boolean = true) {
        if (isLeaving) return
        isLeaving = true
        draggingNow = false
        if (reducesMotion) {
            fadeOut()
            return
        }
        settle()
        // settle() may have just interrupted an open flight (clearing isLeaving): this
        // close is deliberate, so re-assert leaving and drop any interruption marker.
        isLeaving = true
        interruptedFlight = false
        backdropJob?.cancel()
        // The dim clears as soon as the exit starts, not when the flight lands (owner):
        // an independent fast tween from the current value, launched now — not tied to
        // flight progress. (0.92.19's progress-linked p/0.45 curve had no visible effect
        // because the layer the owner saw was the Dialog WINDOW's own dim, zeroed in
        // AppRoot; this tween now drives the only remaining dim, the backdrop box.)
        // settle()/springBack()/dragBegan cancel backdropJob, so a restored close
        // springs the backdrop back to 1 with no competing writer.
        val backdrop = backdropAlpha
        backdropJob = scope.launch {
            animate(backdrop, 0f, animationSpec = tween(160, easing = EaseOut)) { v, _ -> backdropAlpha = v }
        }
        // Close while zoomed flies home from the zoomed frame (slice-2 choice): the zoom
        // state is left untouched and placement() lerps from the effective frame, so the
        // flight starts exactly where the photo is on screen. At fit this is the resting frame.
        val rest = effectiveFrame()
        val from = dragged(rest)
        val target = homeFor(if (flyHome) source else null, from, scale = 0.8f, drop = bounds.height * 0.25f)
        val lands = target.source != null
        if (!lands) PhotoZoomSources.shared.hide(null)
        chromeHiddenMotion = true
        val speed = if (lands) springVelocity(velocity, from, homeFrame(target)) else 0f
        val spec = if (lands) HomeSpring else AwaySpring
        home = target
        progress = 0f
        motionJob = scope.launch {
            springRun(spec, speed) { p ->
                progress = p
            }
            finishHome()
        }
    }

    // MARK: Reduce Motion

    private fun fadeChanged(distance: Float) {
        lastFadeDistance = distance
        viewAlpha = 1 - (1 - drag.backdropAlpha(distance)) * 0.7f
        chromeHiddenMotion = toDp(distance) > 12f
    }

    private fun fadeEnded(distance: Float, velocity: Float) {
        draggingNow = false
        if (MediaDismissDrag.dismisses(toDp(distance), toDp(velocity))) {
            close()
        } else {
            val alpha = viewAlpha
            motionJob?.cancel()
            motionJob = scope.launch {
                animate(alpha, 1f, animationSpec = tween(200, easing = EaseInOut)) { v, _ -> viewAlpha = v }
            }
            chromeHiddenMotion = false
            interruptedFlight = false
        }
    }

    private fun fadeOut() {
        val alpha = viewAlpha
        motionJob?.cancel()
        motionJob = scope.launch {
            animate(alpha, 0f, animationSpec = tween(200, easing = EaseInOut)) { v, _ -> viewAlpha = v }
            finish()
        }
    }

    // MARK: Lifecycle

    /**
     * The thumbnail comes back under the landed media. A thumbnail redraws on its next frame, so
     * the viewer stays two frames longer: never a frame with neither on screen.
     */
    private suspend fun finishHome() {
        PhotoZoomSources.shared.hide(null)
        repeat(2) { withFrameNanos { } }
        finish()
    }

    private fun finish() {
        if (finished) return
        finished = true
        PhotoZoomSources.shared.hide(null)
        onDismissed()
    }

    fun disposed() {
        motionJob?.cancel()
        backdropJob?.cancel()
        zoom.stopAnimation()
        if (PhotoZoomSources.shared.hiddenID == currentSourceId) PhotoZoomSources.shared.hide(null)
    }

    // MARK: Animation

    /** One curve of progress 0 → 1 for every property. */
    private suspend fun springRun(spec: androidx.compose.animation.core.AnimationSpec<Float>, velocity: Float, update: (Float) -> Unit) {
        animate(0f, 1f, initialVelocity = velocity, animationSpec = spec) { value, _ -> update(value) }
        update(1f)
    }

    /** A spring's initial velocity, in units of the distance to travel. */
    private fun springVelocity(velocity: Velocity, frame: Rect, target: Rect): Float {
        val dx = target.center.x - frame.center.x
        val dy = target.center.y - frame.center.y
        val length = dx * dx + dy * dy
        if (length <= 1f) return 0f
        return min(max((velocity.x * dx + velocity.y * dy) / length, 0f), 8f)
    }

    private fun lerp(a: Rect, b: Rect, p: Float): Rect = Rect(
        a.left + (b.left - a.left) * p,
        a.top + (b.top - a.top) * p,
        a.right + (b.right - a.right) * p,
        a.bottom + (b.bottom - a.bottom) * p,
    )
}

// MARK: - Presenter

/**
 * The presenter of the [PhotoViewerHost] above this content, or `null` outside one (the source's
 * `LocalMediaPresenter` shape). AppRoot owns the presenter's state and renders the host above the
 * Scaffold, so the floating bottom bar cannot draw over the viewer's chrome; the presenting sheet
 * stays composed underneath, intact on return. [onSavePick] is set by the presenting sheet
 * (its API 26–28 SAF launcher state lives there).
 */
@Stable
class PhotoPresenter {
    /**
     * Presents a gallery: [pages] in order, opening on [startIndex]. [galleryKey]
     * identifies the gallery (the presenting transaction) and keys the controller,
     * so a different gallery never inherits another's page/zoom state. A one-photo
     * gallery behaves exactly as the old single-photo presentation did.
     */
    var present: ((pages: List<PhotoPage>, startIndex: Int, galleryKey: String) -> Unit)? = null
    var onSavePick: ((ByteArray, String) -> Unit)? = null
}

val LocalPhotoPresenter = staticCompositionLocalOf<PhotoPresenter?> { null }

// MARK: - Host

/**
 * The presented photo viewer: a black backdrop and the image with its chrome above it, over the
 * whole window. One pointer loop owns the stream (Initial pass): down settles any flight, a
 * downward-dominant drag past slop claims the dismissal drag at fit, an unclaimed short tap toggles the
 * chrome (D3, never under TalkBack per D1), a second finger transitions into pinch zoom (slice 2);
 * while zoomed one finger pans and dismissal drag is disabled. Back dismisses
 * (predictive where the platform offers it); Close goes home. Stills never auto-hide chrome (D2).
 *
 * [pages] is the whole gallery, opening on [startIndex]; [galleryKey] identifies it and keys
 * the controller. At fit, a horizontal-dominant drag past slop pages prev/next instead
 * (clamped, no wrap — see [PhotoPaging]); the page swap is instant in every motion mode
 * (no flight/slide, so reduced-motion gating needs no second path) and resets zoom to fit
 * while keeping the chrome choice. One page behaves exactly as before paging existed.
 */
@Composable
fun PhotoViewerHost(
    pages: List<PhotoPage>,
    startIndex: Int,
    galleryKey: String,
    onDismiss: () -> Unit,
    onPickSaveLocation: (bytes: ByteArray, suggestedName: String) -> Unit,
) {
    if (pages.isEmpty()) return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val slop = LocalViewConfiguration.current.touchSlop
    val talkBack = rememberTalkBackEnabled()
    val systemReduce = rememberReduceMotion()
    val effectsEnabled = EffectsMode.enabled
    val reducesMotion = !effectsEnabled || systemReduce || talkBack
    val currentDismissed by rememberUpdatedState(onDismiss)

    // Keyed by gallery: a different gallery must not inherit this one's page/zoom/flight
    // state. Page changes inside one gallery mutate the controller (observed below) and
    // deliberately do NOT recreate it — the gesture loop keeps its pointerInput.
    val controller = remember(galleryKey) {
        PhotoViewerController(
            sourceIds = pages.map { it.sourceId },
            initialIndex = startIndex,
            reducesMotion = reducesMotion,
            talkBack = talkBack,
            scope = scope,
            density = density,
            onDismissed = { currentDismissed() },
        )
    }
    // The page on screen (recomposes on a paging change): its target drives the bitmap
    // pipeline, Save/Share bytes and the "Photo X of N" description below.
    val currentIndex = controller.currentIndex
    val target = pages.getOrNull(currentIndex)?.target ?: pages.first().target
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current

    // --- Save / Share pipeline (moved verbatim from the old PhotoViewerDialog) ---
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    // Image bytes are fetched once per viewer session and reused by both Save
    // and Share, so a 4 MB receipt is not downloaded twice.
    var bytes by remember { mutableStateOf<ByteArray?>(null) }
    val fileName = remember(target.tag()) { "ezbook-${System.currentTimeMillis()}.jpg" }

    suspend fun fetch(): ByteArray? = bytes ?: loadPhotoBytes(ctx, target.model())?.also { bytes = it }

    fun doShare() {
        if (busy) return
        busy = true
        scope.launch {
            val data = fetch()
            val ok = data != null && sharePhoto(ctx, data, fileName)
            busy = false
            note = if (ok) null else "Could not prepare the photo"
        }
    }

    fun doSave() {
        if (busy) return
        busy = true
        scope.launch {
            val data = fetch()
            if (data == null) {
                busy = false
                note = "Could not load the photo"
                return@launch
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val name = savePhoto(ctx, target, data, fileName)
                busy = false
                note = if (name != null) "Saved to Pictures/ezBookkeeping" else "Could not save the photo"
            } else {
                // 26–28 cannot write the gallery without an external-storage
                // permission this app does not hold, so the user picks a
                // destination and the bytes are handed over with it.
                busy = false
                onPickSaveLocation(data, fileName)
            }
        }
    }

    // --- Bitmaps: stand-in first paint, then the full decode swapped in place ---
    val neighbourCache = remember(controller) { mutableStateMapOf<Int, Bitmap>() }
    // Same-batch pixel-size seeding for a page flip (see the provider's doc):
    // a plain field read by applyPage at flip time, so the landed page's very
    // first frame already fits at the new page's aspect. Reassigned per
    // composition; the closure reads the live cache map.
    controller.pagePixelSizeProvider = { idx ->
        neighbourCache[idx]?.let { Size(it.width.toFloat(), it.height.toFloat()) }
    }
    var retryKey by remember { mutableIntStateOf(0) }
    // Keyed by page (0.94.4): a flip gets the NEW page's bitmap state in the same
    // composition, pre-seeded with the pre-decoded neighbour \u2014 the old page's
    // bitmap can never paint one frame at offset 0 (the landing flash), and the
    // landed page paints sharp immediately instead of a blurry stand-in pop.
    var standInBitmap by remember(currentIndex, retryKey) { mutableStateOf(neighbourCache[currentIndex]) }
    var fullBitmap by remember(currentIndex, retryKey) { mutableStateOf<Bitmap?>(null) }
    var failedWithoutStandIn by remember { mutableStateOf(false) }
    // Full decode cap raised for slice-2 zoom: a screen-sized decode pixelates under pinch
    // (slice 1's cap was the screen long edge). 2048 px bounds the bitmap deliberately —
    // worst case a square 2048×2048 ARGB_8888 decode is ~16 MB held with allowHardware(false)
    // (no second GPU copy), and receipts are usually landscape (2048×~1500 ≈ 12 MB); the
    // 512 px stand-in adds ~1 MB. 4096 would quadruple that for little visible gain on a
    // phone screen, so the cap is the guard against large receipts, not the screen size.
    val fullMaxPx = 2048
    // Keyed by page as well as target: a page change reruns the whole stand-in → full
    // pipeline for the new page (and clears the previous page's stand-in and the
    // Save/Share byte cache, which are per-photo). The header pixel size is read
    // before either bitmap is assigned, so the new page paints already fitted.
    // Fallback same-frame pixel size for a flip to a pre-decoded page whose
    // cache entry landed after applyPage read the provider: the header read in
    // the effect below lands a frame later, which painted one stretched frame.
    // (The provider normally seeds it in the flip batch itself; this only runs
    // while pixelSize is still null.)
    val cachedForIndex = neighbourCache[currentIndex]
    SideEffect {
        if (controller.pixelSize == null) {
            cachedForIndex?.let { controller.setPixelSize(Size(it.width.toFloat(), it.height.toFloat())) }
        }
    }
    LaunchedEffect(target, currentIndex, retryKey) {
        failedWithoutStandIn = false
        bytes = null
        note = null
        // Bounds-only pixel size (header read, EXIF-adjusted) so the fit is stable
        // across the stand-in → full swap. ensureActive() after every await: a
        // flip relaunches this effect, and a cancelled stale run must never write
        // the old page's size/bitmaps over the new page's first frames.
        photoPixelSize(target.model())?.let {
            ensureActive()
            controller.setPixelSize(it)
        }
        // A page reached by swiping was already decoded as a neighbour: paint it at once
        // (no blank/blurry pop-in after the slide lands); the full decode swaps in below.
        // Pixel size first, bitmap second, so no frame ever paints a bitmap at the
        // full-bounds fallback frame.
        neighbourCache[currentIndex]?.let { cached ->
            if (controller.pixelSize == null) {
                controller.setPixelSize(Size(cached.width.toFloat(), cached.height.toFloat()))
            }
            standInBitmap = cached
        }
        // Stand-in: the cached thumbnail file at ~512px, painted as soon as it decodes.
        var standIn: Bitmap? = standInBitmap
        if (standIn == null) {
            (target as? PhotoTarget.File)?.let { fileTarget ->
                val loaded = loadPhotoBitmap(ctx, fileTarget.file, maxLongEdge = 512)
                if (loaded != null) {
                    ensureActive()
                    if (controller.pixelSize == null) {
                        controller.setPixelSize(Size(loaded.width.toFloat(), loaded.height.toFloat()))
                    }
                    standIn = loaded
                    standInBitmap = loaded
                }
            }
        }
        val full = loadPhotoBitmap(ctx, target.model(), maxLongEdge = fullMaxPx)
        if (full != null) {
            ensureActive()
            if (controller.pixelSize == null) {
                controller.setPixelSize(Size(full.width.toFloat(), full.height.toFloat()))
            }
            fullBitmap = full
            failedWithoutStandIn = false
        } else if (standIn == null && standInBitmap == null) {
            failedWithoutStandIn = true
        } else {
            note = "Full photo unavailable — showing preview"
        }
    }
    val displayedBitmap = fullBitmap ?: standInBitmap

    // Neighbour page bitmap for the finger-follow drag (0.94.2): like the
    // source, only the selected page and its ±1 neighbours hold pixels.
    // Keyed by the revealed neighbour; stand-in first, full decode swapped in.
    var neighbourBitmap by remember { mutableStateOf<Bitmap?>(null) }
    // Which page neighbourBitmap belongs to: a drag reversal (or the flip's
    // target reset) must never paint the previous direction's bitmap for one
    // frame under the new direction's shift.
    var neighbourBitmapFor by remember { mutableIntStateOf(-1) }
    val neighbourIndex = controller.pageDragTargetIndex
    // 0.94.3: ±1 neighbours are decoded as soon as a page settles, not when the drag
    // starts — decoding on the first move left a black gap beside the sliding page
    // (the swipe looked stiff/empty) and the committed page popped in blurry.
    LaunchedEffect(currentIndex, pages.size) {
        val keep = setOf(currentIndex - 1, currentIndex, currentIndex + 1)
        neighbourCache.keys.toList().filter { it !in keep }.forEach { neighbourCache.remove(it) }
        for (idx in listOf(currentIndex + 1, currentIndex - 1)) {
            if (idx !in pages.indices || neighbourCache.containsKey(idx)) continue
            val t = pages[idx].target
            loadPhotoBitmap(ctx, t.model(), maxLongEdge = 1536)?.let { neighbourCache[idx] = it }
        }
    }
    LaunchedEffect(neighbourIndex) {
        neighbourBitmap = null
        neighbourBitmapFor = -1
        val idx = controller.pageDragTargetIndex
        if (idx < 0) return@LaunchedEffect
        neighbourCache[idx]?.let {
            neighbourBitmap = it
            neighbourBitmapFor = idx
            return@LaunchedEffect
        }
        val nTarget = pages.getOrNull(idx)?.target ?: return@LaunchedEffect
        // Whatever this drag decoded goes into the cache under its own index:
        // if the drag commits, the flip seeds the landed page (bitmap + pixel
        // size via the provider) from it instead of flashing black/spinner.
        (nTarget as? PhotoTarget.File)?.let { fileTarget ->
            val loaded = loadPhotoBitmap(ctx, fileTarget.file, maxLongEdge = 512)
            if (loaded != null) {
                neighbourCache[idx] = loaded
                if (controller.pageDragTargetIndex == idx) {
                    neighbourBitmap = loaded
                    neighbourBitmapFor = idx
                }
            }
        }
        val full = loadPhotoBitmap(ctx, nTarget.model(), maxLongEdge = fullMaxPx)
        if (full != null) {
            neighbourCache[idx] = full
            if (controller.pageDragTargetIndex == idx) {
                neighbourBitmap = full
                neighbourBitmapFor = idx
            }
        }
    }

    LaunchedEffect(controller) {
        keyboard?.hide()
        focus.clearFocus(force = true)
        snapshotFlow { controller.bounds }.first { it.width > 0f && it.height > 0f }
        // One frame for the resting layout, and a brief wait for the pixel size so the
        // flight starts from the fitted frame rather than the whole bounds.
        withFrameNanos { }
        withTimeoutOrNull(250) { snapshotFlow { controller.pixelSize }.first { it != null } }
        controller.open()
    }
    DisposableEffect(controller) { onDispose { controller.disposed() } }
    // The zoom page is the resting frame: keep its fit current as bounds/pixel size change
    // (rotation while zoomed preserves scale + screen-centre point inside fit()).
    val zoomPageSize = controller.restingFrame().size
    val zoomPixelSize = controller.pixelSize
    LaunchedEffect(zoomPageSize, zoomPixelSize) {
        controller.zoom.updatePixelSize(zoomPixelSize ?: Size.Zero)
        controller.zoom.layout(zoomPageSize)
    }
    // Back previews the dismissal as a short pull down; the commit puts the media away.
    PhotoPredictiveBackHandler(
        enabled = !controller.isLeaving,
        onStarted = { controller.backBegan() },
        onProgressed = { progress, fromRightEdge -> controller.backProgressed(progress, fromRightEdge) },
        onCancelled = { controller.backCancelled() },
        onInvoked = { controller.backCommitted() },
    )
    StatusBarEffect(controller)

    val chromeVisible = controlsAreVisible(controller.chromeVisibleUser, talkBack, controller.chromeHiddenMotion)

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                controller.originInWindow = coordinates.positionInWindow()
                val size = coordinates.size
                val rect = Rect(Offset.Zero, Size(size.width.toFloat(), size.height.toFloat()))
                if (controller.bounds != rect) controller.bounds = rect
            }
            .graphicsLayer { alpha = controller.viewAlpha }
            .semantics { paneTitle = "Transaction photo" },
    ) {
        // The gesture stream lives on this layer only: the chrome (a sibling drawn after it)
        // keeps its buttons. One loop, Initial pass — no second tap detector anywhere.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(controller, talkBack) {
                    photoGestureLoop(controller, slop)
                },
        ) {
            if (photoViewerIsDarkRoom()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = controller.backdropAlpha }
                        .background(Color.Black),
                )
            }
            // Finger-follow neighbour (0.94.2): drawn UNDER the current page,
            // shifted in from its edge by the drag offset — it is revealed as
            // the current page slides away, exactly like a HorizontalPager page.
            val nIdx = controller.pageDragTargetIndex
            val nBitmap = neighbourCache[nIdx]
                ?: neighbourBitmap.takeIf { neighbourBitmapFor == nIdx }
            if (nBitmap != null && nIdx in pages.indices && pages.size > 1 && !controller.reducesMotion) {
                val w = controller.bounds.width
                val shift = if (nIdx > currentIndex) w + controller.pageDragOffsetX else -w + controller.pageDragOffsetX
                // Drawn at its own resting frame (16 dp inset fit from its bitmap's
                // aspect, FillBounds like the main page) and translated by the same
                // shift the commit animation ends at 0 with — so at the landing flip
                // the main page occupies the identical frame. The old full-bounds
                // Fit drew the neighbour larger/edge-to-edge and it visibly shrank
                // into the inset frame on landing (the landing flash).
                val nFrame = restingFrameForSize(
                    Size(nBitmap.width.toFloat(), nBitmap.height.toFloat()),
                    controller.bounds,
                    with(density) { 16.dp.toPx() },
                )
                Image(
                    bitmap = nBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .offset { IntOffset(nFrame.left.roundToInt(), nFrame.top.roundToInt()) }
                        .size(with(density) { nFrame.width.toDp() }, with(density) { nFrame.height.toDp() })
                        .graphicsLayer { translationX = shift },
                )
            }
            val bitmap = displayedBitmap
            val pageOffsetX = controller.pageDragOffsetX
            if (bitmap != null) {
                // The Image lays out at the resting frame; composedPlacement() folds the
                // zoom/flight/drag transform into its graphicsLayer relative to that frame
                // (at fit: restingFrame() + placement() exactly, slice-1 unchanged).
                val frame = controller.restingFrame()
                val placement = controller.composedPlacement(controller.effectiveFrame())
                val zoomedA11y = controller.zoom.zoomedForAccessibility
                // Paging semantics ride the image node (the gesture layer's focusable
                // content): "Photo X of N" replaces the plain description in a gallery,
                // and Previous/Next are offered only when that step exists (clamped).
                val pageDescription =
                    if (pages.size > 1) "Photo ${currentIndex + 1} of ${pages.size}" else "Transaction photo"
                val canGoPrevious = PhotoPaging.canStep(currentIndex, -1, pages.size)
                val canGoNext = PhotoPaging.canStep(currentIndex, 1, pages.size)
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = pageDescription,
                    contentScale = ContentScale.FillBounds,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .semantics {
                            role = Role.Image
                            if (zoomedA11y) stateDescription = "Zoomed in"
                            customActions = buildList {
                                if (zoomedA11y) {
                                    add(CustomAccessibilityAction("Zoom out") { controller.zoomOutAction(); true })
                                } else {
                                    add(CustomAccessibilityAction("Zoom in") { controller.zoomInAtCentreAction(); true })
                                }
                                if (canGoPrevious) {
                                    add(CustomAccessibilityAction("Previous photo") { controller.previousPageAction() })
                                }
                                if (canGoNext) {
                                    add(CustomAccessibilityAction("Next photo") { controller.nextPageAction() })
                                }
                            }
                        }
                        .offset { IntOffset(frame.left.roundToInt(), frame.top.roundToInt()) }
                        .size(with(density) { frame.width.toDp() }, with(density) { frame.height.toDp() })
                        .graphicsLayer {
                            scaleX = placement.scale
                            scaleY = placement.scale
                            translationX = placement.offset.x + frame.left * (placement.scale - 1f) + pageOffsetX
                            translationY = placement.offset.y + frame.top * (placement.scale - 1f)
                            transformOrigin = TransformOrigin(0f, 0f)
                            val clip = placement.clip
                            if (clip != null && placement.scale > 0f) {
                                val local = Rect(
                                    (clip.left - placement.offset.x) / placement.scale - frame.left,
                                    (clip.top - placement.offset.y) / placement.scale - frame.top,
                                    (clip.right - placement.offset.x) / placement.scale - frame.left,
                                    (clip.bottom - placement.offset.y) / placement.scale - frame.top,
                                )
                                shape = MediaClipShape(RoundRect(local, CornerRadius((placement.radius / placement.scale).coerceAtLeast(0f))))
                                this.clip = true
                            } else {
                                shape = RectangleShape
                                this.clip = false
                            }
                            alpha = placement.alpha
                        },
                )
            }
        }
        if (failedWithoutStandIn && displayedBitmap == null) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Photo unavailable", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                SquishButton(onClick = { failedWithoutStandIn = false; retryKey++ }) { Text("Retry") }
            }
        } else if (displayedBitmap == null) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        if (busy) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.align(Alignment.Center).size(36.dp),
            )
        }
        PhotoViewerChrome(
            visible = chromeVisible,
            fadeOnly = controller.reducesMotion,
            onClose = { controller.close() },
            pageIndex = currentIndex,
            pageCount = pages.size,
        ) {
            IconButton(onClick = ::doShare, enabled = !busy) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color.White)
            }
            IconButton(onClick = ::doSave, enabled = !busy) {
                Icon(Icons.Rounded.Download, contentDescription = "Save", tint = Color.White)
            }
        }
        note?.let { text ->
            LaunchedEffect(text) {
                kotlinx.coroutines.delay(1900)
                note = null
            }
            Text(
                text,
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

private enum class PhotoGestureMode { Undecided, Dismiss, Page, Pan, Pinch }

/**
 * The one gesture loop (slice 1 restored-path invariants + slice-2 zoom arbitration in the
 * same loop — no second pointerInput/detectTapGestures anywhere, the 0.82.1 lesson). On the
 * Initial pass: a close in progress swallows the whole gesture untouched (0.92.23 — a close
 * is committed, see below); otherwise down settles any running flight and stops any zoom
 * animation; modes are arbitrated here:
 * - Undecided: an unclaimed short tap toggles chrome (or double-taps to zoom, decided by
 *   the controller at lift); past slop, at fit a downward-dominant drag claims Dismiss
 *   (slice-1 behaviour) and a horizontal-dominant drag claims Page (multi-photo paging,
 *   fit + flight settled only), while zoomed any direction claims Pan. At fit one finger
 *   never pans/zooms. A second finger promotes any claim (including Page) into Pinch.
 * - Dismiss (fit only): the slice-1 shrink-drag, consumed.
 * - Page (fit, multi-photo only): the page FOLLOWS the finger (0.94.2 — finger-translated
 *   current page + neighbour sliding in, source HorizontalPager feel inside this loop);
 *   the lift commits by distance/velocity or springs back ([PhotoPaging.pageCommitStep]) —
 *   at a gallery edge the drag claims nothing and keeps the old abandon path.
 * - Pan (zoomed): rubber-banded pan of the remaining finger, fling on release.
 * - Pinch: a second finger transitions whatever claim exists into a pinch — NOT slice 1's
 *   cancel/end-the-drag: [PhotoViewerController.pinchTakeover] folds the current transform
 *   into the zoom state, preserves chrome visibility, and clears the interrupted-flight
 *   marker, so the finally below settles the pinch instead of restoring. Lifting one
 *   finger converts Pinch back to Pan with the remaining finger (source behaviour).
 * Buttons are siblings after this layer, and nothing is consumed before a claim, so their
 * taps are untouched.
 */
private suspend fun PointerInputScope.photoGestureLoop(
    controller: PhotoViewerController,
    slop: Float,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // A close is committed the moment it starts (0.92.23). Swallow the whole gesture
        // and let the exit flight land untouched: settling it here used to fold the running
        // close into the drag (interruptedFlight, isLeaving = false), and the next downward
        // drag re-claimed Dismiss from the already-shrunk frame — touching mid-exit
        // visibly restarted the exit. Opening and spring-backs stay grabbable, as before.
        if (controller.isLeaving) {
            swallowGesture()
            return@awaitEachGesture
        }
        // No leaving early-return (0.92.18): settle() interrupts a running *open* (or
        // spring-back) flight, and the tap/abandon paths below restore to rest — the viewer
        // reopens instead of stranding. At rest settle() is a fold of nothing.
        controller.settle()
        controller.zoom.stopAnimation()
        var tracker = VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        var mode = PhotoGestureMode.Undecided
        var primaryId = down.id
        var total = Offset.Zero
        var anchor = Offset.Zero
        var translation = Offset.Zero
        var rawOffset = controller.zoom.contentOffset
        var rawScale = controller.zoom.zoomScale
        var focus = down.position
        var ended = false
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) {
                    val up = event.changes.firstOrNull { it.id == primaryId } ?: event.changes.firstOrNull()
                    val upPos = up?.position ?: down.position
                    val upMs = up?.uptimeMillis ?: down.uptimeMillis
                    when (mode) {
                        PhotoGestureMode.Dismiss -> {
                            ended = true
                            controller.dragEnded(translation, tracker.calculateVelocity())
                        }
                        PhotoGestureMode.Pan -> {
                            ended = true
                            val v = tracker.calculateVelocity()
                            controller.panEnded(Offset(v.x, v.y))
                        }
                        PhotoGestureMode.Pinch -> {
                            ended = true
                            controller.pinchEnded(focus)
                        }
                        PhotoGestureMode.Page -> {
                            ended = true
                            controller.pageEnded(total, slop, tracker.calculateVelocity().x)
                        }
                        PhotoGestureMode.Undecided -> {
                            if (total.getDistance() < slop && upMs - down.uptimeMillis < 600L) {
                                ended = true
                                controller.onTapGesture(upPos, down.uptimeMillis, upMs, slop)
                            }
                        }
                    }
                    return@awaitEachGesture
                }
                if (pressed.size >= 2) {
                    if (mode != PhotoGestureMode.Pinch) {
                        controller.pinchTakeover()
                        mode = PhotoGestureMode.Pinch
                        rawScale = controller.zoom.zoomScale
                        tracker = VelocityTracker()
                    }
                    val zoomFactor = event.calculateZoom()
                    focus = event.calculateCentroid(useCurrent = true)
                    val panDelta = focus - event.calculateCentroid(useCurrent = false)
                    rawScale *= zoomFactor
                    controller.pinchChanged(rawScale, focus, panDelta)
                    event.changes.forEach { it.consume() }
                    continue
                }
                val change = pressed.first()
                when (mode) {
                    PhotoGestureMode.Pinch -> {
                        // One finger lifted from a pinch: carry on as a pan with the survivor.
                        mode = PhotoGestureMode.Pan
                        primaryId = change.id
                        rawOffset = controller.zoom.contentOffset
                        tracker = VelocityTracker()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (controller.isZoomed) {
                            rawOffset -= change.positionChange()
                            controller.panChanged(rawOffset)
                        }
                        change.consume()
                    }
                    PhotoGestureMode.Pan -> {
                        if (change.id == primaryId) {
                            tracker.addPosition(change.uptimeMillis, change.position)
                            if (controller.isZoomed) {
                                rawOffset -= change.positionChange()
                                controller.panChanged(rawOffset)
                            }
                            change.consume()
                        }
                    }
                    PhotoGestureMode.Dismiss -> {
                        if (change.id == primaryId) {
                            tracker.addPosition(change.uptimeMillis, change.position)
                            // Claimed: consumed before anything underneath sees it.
                            event.changes.forEach { it.consume() }
                            translation = change.position - anchor
                            controller.dragChanged(translation)
                        }
                    }
                    PhotoGestureMode.Page -> {
                        if (change.id == primaryId) {
                            tracker.addPosition(change.uptimeMillis, change.position)
                            // Claimed paging: consumed and FOLLOWED — the page
                            // translates with the finger (0.94.2); the lift
                            // commits/springs from offset+velocity.
                            total += change.positionChange()
                            controller.pageDragChanged(total.x, slop)
                            change.consume()
                        }
                    }
                    PhotoGestureMode.Undecided -> {
                        if (change.id != primaryId) {
                            // The original finger lifted while another stayed down without a
                            // pinch event: follow the survivor, stay undecided.
                            primaryId = change.id
                            tracker = VelocityTracker()
                            tracker.addPosition(change.uptimeMillis, change.position)
                        } else {
                            if (change.isConsumed) return@awaitEachGesture
                            tracker.addPosition(change.uptimeMillis, change.position)
                            total += change.positionChange()
                            if (total.getDistance() > slop) {
                                if (controller.isZoomed) {
                                    mode = PhotoGestureMode.Pan
                                    rawOffset = controller.zoom.contentOffset
                                    change.consume()
                                } else if (controller.tryBeginPage(total, slop)) {
                                    // Horizontal-dominant at fit, flight settled, a page
                                    // exists that way: claim Page (checked before Dismiss;
                                    // the dominances are strict complements, so order
                                    // between them cannot steal a downward drag).
                                    mode = PhotoGestureMode.Page
                                    change.consume()
                                } else if (controller.shouldBegin(total)) {
                                    change.consume()
                                    anchor = change.position
                                    mode = PhotoGestureMode.Dismiss
                                    controller.dragBegan(anchor)
                                } else {
                                    // No claim yet (diagonal still resolving, or a
                                    // settled-flight gate): KEEP tracking instead of
                                    // aborting the gesture (0.94.4) — the next events
                                    // decide Page vs Dismiss by dominant axis.
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            if (!ended) {
                when (mode) {
                    PhotoGestureMode.Dismiss -> controller.dragEnded(translation, Velocity.Zero)
                    // Abandoned mid-pinch/pan: settle/flush in place, never stranded and
                    // never a dismiss/spring-back — pinch takeover cleared interruptedFlight.
                    PhotoGestureMode.Pinch -> controller.pinchEnded(focus)
                    PhotoGestureMode.Pan -> controller.panEnded(Offset.Zero)
                    // Abandoned paging never changes the page; like Undecided it still
                    // owes a stranded interrupted flight its restore (unreachable in
                    // practice — paging requires a settled flight — but kept airtight).
                    PhotoGestureMode.Page -> {
                        controller.pageDragCancelled()
                        controller.restoreIfInterrupted()
                    }
                    PhotoGestureMode.Undecided -> {
                        // Unclaimed end (horizontal, consumed): a tap already restored via
                        // tapChrome (flag cleared, no-op here); anything else that settled a
                        // flight must still end at rest, never stranded (0.92.18).
                        controller.restoreIfInterrupted()
                    }
                }
            }
        }
    }
}

/**
 * Consumes every pointer event of the current gesture until the last finger lifts, without
 * touching controller state (0.92.23). Used while a close flight is running so no tap, drag
 * or pinch can fold or re-run the committed exit.
 */
private suspend fun AwaitPointerEventScope.swallowGesture() {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        var pressed = false
        event.changes.forEach { change ->
            if (change.pressed) pressed = true
            change.consume()
        }
        if (!pressed) return
    }
}

/**
 * The dark room's status bar: light icons over the black backdrop, the session's own once it
 * shows through, hidden while the chrome is hidden (never under TalkBack). When the viewer goes
 * the bar follows the appearance it opened over.
 */
@Composable
private fun StatusBarEffect(controller: PhotoViewerController) {
    val activity = LocalContext.current.findActivity() ?: return
    val window = activity.window
    // The insets controller of the window THIS view is in (0.92.18): inside the viewer
    // Dialog that's the dialog window — the activity window's controller doesn't hide
    // the bars the focused dialog window shows. Falls back to the activity window.
    val view = LocalView.current
    val dialogWindow = remember(view) {
        var p: ViewParent? = view.parent
        var found: Window? = null
        while (p is View) {
            val w = (p as? DialogWindowProvider)?.window
            if (w != null) { found = w; break }
            p = p.parent
        }
        found
    }
    val targetWindow = dialogWindow ?: window
    val insets = remember(targetWindow) {
        WindowCompat.getInsetsController(targetWindow, targetWindow.decorView)
    }
    val initialLight = remember(targetWindow) { insets.isAppearanceLightStatusBars }
    val light = controller.statusBarLight()
    val hidden = controller.statusBarHidden()
    LaunchedEffect(light, hidden) {
        insets.isAppearanceLightStatusBars = if (light) false else initialLight
        insets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) insets.hide(WindowInsetsCompat.Type.systemBars()) else insets.show(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(insets) {
        onDispose {
            insets.isAppearanceLightStatusBars = initialLight
            insets.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * Back dismisses the viewer, with the platform's press progress where it exists (API 34+
 * animation callback, API 33 plain callback, API 26–32 compose BackHandler). Registered at
 * overlay priority, so it wins over the sheet's own back handling while the viewer is up.
 */
@Composable
internal fun PhotoPredictiveBackHandler(
    enabled: Boolean,
    onStarted: () -> Boolean,
    onProgressed: (progress: Float, fromRightEdge: Boolean) -> Unit,
    onCancelled: () -> Unit,
    onInvoked: () -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        val currentOnInvoked by rememberUpdatedState(onInvoked)
        BackHandler(enabled = enabled) { currentOnInvoked() }
        return
    }
    // Register on THIS window's dispatcher (the view's), not the activity's (0.92.18):
    // the host now sits in its own Dialog window above the sheet's, and back events
    // route to the focused window — the activity dispatcher never saw them.
    val view = LocalView.current
    val currentOnStarted by rememberUpdatedState(onStarted)
    val currentOnProgressed by rememberUpdatedState(onProgressed)
    val currentOnCancelled by rememberUpdatedState(onCancelled)
    val currentOnInvoked by rememberUpdatedState(onInvoked)
    DisposableEffect(view, enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        // Android 13 reports no gesture progress to apps, so back there only dismisses.
        val callback = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            OnBackInvokedCallback { currentOnInvoked() }
        } else object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) {
                currentOnStarted()
            }

            override fun onBackProgressed(backEvent: BackEvent) {
                currentOnProgressed(backEvent.progress, backEvent.swipeEdge == BackEvent.EDGE_RIGHT)
            }

            override fun onBackCancelled() {
                currentOnCancelled()
            }

            override fun onBackInvoked() {
                currentOnInvoked()
            }
        }
        val dispatcher = view.findOnBackInvokedDispatcher() ?: return@DisposableEffect onDispose { }
        dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback)
        onDispose { dispatcher.unregisterOnBackInvokedCallback(callback) }
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
