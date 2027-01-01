package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed

/**
 * Drag-to-reorder for a [LazyListState] list (2.0.2 rework).
 *
 * The old per-screen drag math swapped neighbours incrementally and kept a
 * running offset, so any drift (row spacing, a row re-measuring, a swap
 * landing a frame late) made the row stick or jump, and dragging DOWN lost
 * it first. This works from absolute positions instead: the finger's
 * position decides which row the dragged one now covers, read from the lazy
 * list's own layout, so there is nothing to drift.
 *
 * - The dragged row follows the finger exactly ([translationFor]) whatever
 *   reorders underneath it, lifts (scale + shadow) and settles back with a
 *   spring on release.
 * - Other rows slide into place with `Modifier.animateItem()` (see
 *   [reorderItem]) instead of jumping.
 * - Dragging near the top/bottom edge scrolls the list, so a row can travel
 *   the whole list.
 *
 * Keys are whatever the list uses as item keys; [isTarget] says which keys
 * may be swapped with (headers and footers are not), [onMove] is told to move
 * [from] onto the slot of [to] and should reorder its data; [onTick] is the
 * haptic hook.
 */
@Stable
class ReorderState internal constructor(
    val listState: LazyListState,
    private val scope: CoroutineScope,
    private val edgePx: Float,
    private val isTarget: () -> (Any) -> Boolean,
    private val onMove: () -> (Any, Any) -> Unit,
    private val onTick: () -> Unit,
    private val onDropped: () -> Unit,
    private val motion: () -> Boolean,
) {
    /** Key of the row being dragged, or null. */
    var draggingKey by mutableStateOf<Any?>(null)
        private set

    private var settleKey by mutableStateOf<Any?>(null)
    private val settle = Animatable(0f)

    private var startOffset = 0
    private var delta by mutableStateOf(0f)
    private var lastMoveOffset = Int.MIN_VALUE
    private var scrollJob: Job? = null
    private var settleJob: Job? = null

    private fun info(key: Any) = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    /** Vertical translation (px) to apply to the row with [key]. */
    fun translationFor(key: Any): Float {
        if (key == draggingKey) {
            val current = info(key)?.offset ?: return 0f
            return startOffset + delta - current
        }
        return if (key == settleKey) settle.value else 0f
    }

    fun isDragging(key: Any) = key == draggingKey

    fun isSettling(key: Any) = key == settleKey

    fun start(key: Any) {
        val item = info(key) ?: return
        settleJob?.cancel()
        settleKey = null
        draggingKey = key
        startOffset = item.offset
        delta = 0f
        lastMoveOffset = Int.MIN_VALUE
        onTick()
        scrollJob?.cancel()
        scrollJob = scope.launch { edgeScrollLoop() }
    }

    fun drag(dy: Float) {
        if (draggingKey == null) return
        delta += dy
        checkSwap()
    }

    fun end() {
        val key = draggingKey ?: return
        val from = translationFor(key)
        scrollJob?.cancel()
        draggingKey = null
        settleKey = key
        settleJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (!motion()) {
                settle.snapTo(0f)
                if (settleKey == key) settleKey = null
                return@launch
            }
            settle.snapTo(from)
            settle.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
            if (settleKey == key) settleKey = null
        }
        onDropped()
    }

    private fun checkSwap() {
        val key = draggingKey ?: return
        val item = info(key) ?: return
        // The list re-lays out a frame after a move; swapping again before it
        // did would bounce the row straight back.
        if (item.offset == lastMoveOffset) return
        val centre = startOffset + delta + item.size / 2f
        val canTarget = isTarget()
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key != key && canTarget(it.key) && centre >= it.offset && centre < it.offset + it.size
        } ?: return
        lastMoveOffset = item.offset
        onMove()(key, target.key)
        onTick()
    }

    private suspend fun edgeScrollLoop() {
        while (scope.isActive && draggingKey != null) {
            withFrameNanos { }
            val key = draggingKey ?: break
            val item = info(key) ?: continue
            val layout = listState.layoutInfo
            val top = startOffset + delta
            val bottom = top + item.size
            val speed = when {
                bottom > layout.viewportEndOffset - edgePx ->
                    ((bottom - (layout.viewportEndOffset - edgePx)) / edgePx).coerceIn(0f, 1f) * MAX_SCROLL_PX
                top < layout.viewportStartOffset + edgePx ->
                    -((layout.viewportStartOffset + edgePx - top) / edgePx).coerceIn(0f, 1f) * MAX_SCROLL_PX
                else -> 0f
            }
            if (speed != 0f) {
                val consumed = listState.scrollBy(speed)
                if (consumed != 0f) checkSwap()
            }
        }
    }

    private companion object {
        const val MAX_SCROLL_PX = 24f
    }
}

@Composable
fun rememberReorderState(
    listState: LazyListState,
    isTarget: (Any) -> Boolean,
    onMove: (from: Any, to: Any) -> Unit,
    onTick: () -> Unit = {},
    onDropped: () -> Unit = {},
): ReorderState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val edge = with(density) { 72.dp.toPx() }
    val motionNow by rememberUpdatedState(rememberMotionAllowed())
    val isTargetNow by rememberUpdatedState(isTarget)
    val onMoveNow by rememberUpdatedState(onMove)
    val onTickNow by rememberUpdatedState(onTick)
    val onDroppedNow by rememberUpdatedState(onDropped)
    return remember(listState, scope, edge) {
        ReorderState(
            listState = listState,
            scope = scope,
            edgePx = edge,
            isTarget = { isTargetNow },
            onMove = { onMoveNow },
            onTick = { onTickNow() },
            onDropped = { onDroppedNow() },
            motion = { motionNow },
        )
    }
}

/**
 * Per-row modifier for a reorderable row: follows the finger with a lift
 * (scale + shadow) while dragged, springs back on release, and lets the other
 * rows animate their placement when the order changes.
 */
@Composable
fun LazyItemScope.reorderItem(state: ReorderState, key: Any): Modifier {
    val dragging = state.isDragging(key)
    val motion = rememberMotionAllowed()
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium) else snap(),
        label = "reorder-lift",
    )
    val shadow = with(LocalDensity.current) { 14.dp.toPx() }
    val animatePlacement = motion && !dragging && !state.isSettling(key)
    return Modifier
        .zIndex(if (dragging) 1f else 0f)
        .then(if (animatePlacement) Modifier.animateItem() else Modifier)
        .graphicsLayer {
            translationY = state.translationFor(key)
            val s = if (motion) 1f + 0.035f * lift else 1f
            scaleX = s
            scaleY = s
            shadowElevation = if (motion) shadow * lift else 0f
            shape = RoundedCornerShape(20.dp)
            clip = false
        }
}
