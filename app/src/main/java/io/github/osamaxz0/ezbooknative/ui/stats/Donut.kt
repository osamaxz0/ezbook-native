package io.github.osamaxz0.ezbooknative.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.launch

private val RestStroke = 22.dp
private val SelectedStroke = 30.dp
private val DimmedStroke = 17.dp
private val TouchReach = 22.dp
private const val GAP_DEG = 1.6f
private const val DIMMED_ALPHA = 0.3f
private val Corner = 3.5.dp

internal data class Segment(val key: String, val color: Color, val sweep: Float)

/** One ring-to-ring change. Fresh Animatables per change: no stale first frame. */
internal class RingChange(
    private val from: Map<String, Float>,
    private val to: List<Segment>,
    val order: List<Segment>,
    morphing: Boolean,
    revealing: Boolean,
) {
    val morph = Animatable(if (morphing) 0f else 1f)
    val reveal = Animatable(if (revealing) 0f else 1f)
    private val target = to.associate { it.key to it.sweep }

    /** Sweeps in [order] right now. Both ends sum to 360, so every step does. */
    fun sweepsNow(): List<Float> {
        val t = morph.value
        if (t >= 1f) return order.map { target[it.key] ?: 0f }
        return order.map {
            val a = from[it.key] ?: 0f
            a + ((target[it.key] ?: 0f) - a) * t
        }
    }

    /** What is on screen, as the starting point of the next change. */
    fun snapshot(): List<Segment> =
        order.zip(sweepsNow()) { segment, sweep -> segment.copy(sweep = sweep) }
            .filter { it.sweep > 0f }
}

internal class RingMemory {
    var last: RingChange? = null
}

/**
 * An annular sector with slightly rounded corners, built into [path]. A stroked
 * arc can only end flat or half-round. Angles are canvas degrees.
 */
private fun softSector(
    path: Path,
    center: Offset,
    inner: Float,
    outer: Float,
    start: Float,
    sweep: Float,
    corner: Float,
) {
    fun point(radius: Float, deg: Float): Offset {
        val rad = Math.toRadians(deg.toDouble())
        return Offset(center.x + radius * cos(rad).toFloat(), center.y + radius * sin(rad).toFloat())
    }
    fun circle(radius: Float) = Rect(center, radius)

    // Shrinks on slivers, so the two corners of an edge never cross.
    val round = minOf(
        corner,
        (outer - inner) / 2f,
        Math.toRadians(sweep.toDouble()).toFloat() * inner / 2f,
    )
    val outerTrim = Math.toDegrees((round / outer).toDouble()).toFloat()
    val innerTrim = Math.toDegrees((round / inner).toDouble()).toFloat()
    val end = start + sweep

    fun curve(control: Offset, to: Offset) = path.quadraticTo(control.x, control.y, to.x, to.y)
    fun line(to: Offset) = path.lineTo(to.x, to.y)

    path.reset()
    path.arcTo(circle(outer), start + outerTrim, sweep - outerTrim * 2f, true)
    curve(point(outer, end), point(outer - round, end))
    line(point(inner + round, end))
    curve(point(inner, end), point(inner, end - innerTrim))
    path.arcTo(circle(inner), end - innerTrim, -(sweep - innerTrim * 2f), false)
    curve(point(inner, start), point(inner + round, start))
    line(point(outer - round, start))
    curve(point(outer, start), point(outer, start + outerTrim))
    path.close()
}

/**
 * Pressable donut.
 *
 * - A new ring (first show, other month or mode) sweeps round clockwise.
 * - A ring sharing slices in the same order (refresh, hidden category) morphs.
 * - The selected slice swells while the rest thin and dim, each on its own
 *   spring, so selecting, switching and clearing all animate.
 *
 * [animate] false (Effects off) draws the same states with no motion.
 *
 * [memory] lives above the LazyColumn (0.90.39): the donut composes inside a
 * list item, so anything `remember`ed *here* dies when it scrolls off-screen
 * — and the sweep-in reveal replayed on every scroll back. The screen owns
 * the memory; the sweep plays once per process, later rings morph from the
 * remembered snapshot.
 */
@Composable
internal fun Donut(
    slices: List<StatSlice>,
    selectedKey: String?,
    animate: Boolean,
    onSliceTap: (String) -> Unit,
    modifier: Modifier = Modifier,
    memory: RingMemory = remember { RingMemory() },
) {
    val target = remember(slices) {
        slices.zip(DonutMath.sweeps(slices.map { it.total })) { slice, sweep ->
            Segment(slice.key, slice.color, sweep)
        }
    }

    // Show-once gate (0.90.39): the sweep-in reveal plays only for the first
    // ring in this process. Scrolling off-screen disposes this composition
    // but not `memory` (screen-owned), so coming back morphs from the
    // snapshot instead of re-sweeping; genuine new rings morph too.
    val change = remember(target, memory) {
        val old = memory.last?.snapshot().orEmpty()
        val oldKeys = old.map { it.key }
        val newKeys = target.map { it.key }
        val firstShow = memory.last == null
        val morphing = animate && (DonutMath.canMorph(oldKeys, newKeys) || !firstShow)
        val order = if (morphing) {
            val byKey = (old + target).associateBy { it.key }
            DonutMath.mergedOrder(oldKeys, newKeys).map { byKey.getValue(it) }
        } else {
            target
        }
        RingChange(
            from = old.associate { it.key to it.sweep },
            to = target,
            order = order,
            morphing = morphing,
            revealing = animate && !morphing,
        ).also { memory.last = it }
    }
    LaunchedEffect(change, animate) {
        if (!animate) {
            change.morph.snapTo(1f)
            change.reveal.snapTo(1f)
            return@LaunchedEffect
        }
        launch { change.morph.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }
        launch { change.reveal.animateTo(1f, tween(850, easing = FastOutSlowInEasing)) }
    }

    // Per slice: 0 at rest, 1 selected, -1 pushed back by another's selection.
    val emphasis = remember { HashMap<String, Animatable<Float, AnimationVector1D>>() }
    change.order.forEach { emphasis.getOrPut(it.key) { Animatable(0f) } }
    LaunchedEffect(selectedKey, change, animate) {
        emphasis.forEach { (key, value) ->
            val goal = when (selectedKey) {
                null -> 0f
                key -> 1f
                else -> -1f
            }
            launch {
                if (animate) {
                    value.animateTo(goal, spring(dampingRatio = 0.65f, stiffness = 380f))
                } else {
                    value.snapTo(goal)
                }
            }
        }
    }

    val track = MaterialTheme.colorScheme.surfaceVariant
    val tap by rememberUpdatedState(onSliceTap)
    val path = remember { Path() }

    Canvas(
        modifier.pointerInput(change) {
            detectTapGestures { offset ->
                val dx = offset.x - size.width / 2f
                val dy = offset.y - size.height / 2f
                val ring = minOf(size.width, size.height) / 2f - SelectedStroke.toPx() / 2f
                // Only the ring selects; the hole belongs to the centre.
                if (abs(sqrt(dx * dx + dy * dy) - ring) <= TouchReach.toPx()) {
                    var deg = Math.toDegrees(atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
                    if (deg < 0f) deg += 360f
                    val index = DonutMath.hit(change.sweepsNow(), deg)
                    change.order.getOrNull(index)?.let { tap(it.key) }
                }
            }
        },
    ) {
        // Inset by the widest stroke so the swollen slice stays inside.
        val inset = SelectedStroke.toPx() / 2f
        val topLeft = Offset(inset, inset)
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val rest = RestStroke.toPx()

        if (change.order.isEmpty()) {
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(rest))
            return@Canvas
        }

        val shown = change.reveal.value
        val revealed = 360f * shown
        // A slight turn into place while the ring draws itself.
        val origin = -90f - 40f * (1f - shown)
        val sweeps = change.sweepsNow()
        val gap = if (change.order.size > 1) GAP_DEG else 0f
        var start = 0f
        change.order.forEachIndexed { i, segment ->
            val from = start + gap / 2f
            val to = minOf(start + sweeps[i] - gap / 2f, revealed)
            start += sweeps[i]
            if (to <= from) return@forEachIndexed

            val e = emphasis[segment.key]?.value ?: 0f
            val width = if (e >= 0f) {
                rest + (SelectedStroke.toPx() - rest) * e
            } else {
                rest + (rest - DimmedStroke.toPx()) * e
            }
            val alpha = 1f + (1f - DIMMED_ALPHA) * e.coerceIn(-1f, 0f)
            val color = segment.color.copy(alpha = alpha)
            if (to - from >= 359.9f) {
                // A lone category is a closed ring: no ends to round.
                drawArc(color, 0f, 360f, false, topLeft, arcSize, style = Stroke(width))
            } else {
                // Soft corners, not round caps: caps overhang the slice and
                // pile into blobs where small slices meet.
                val radius = arcSize.width / 2f
                softSector(
                    path = path,
                    center = center,
                    inner = radius - width / 2f,
                    outer = radius + width / 2f,
                    start = origin + from,
                    sweep = to - from,
                    corner = Corner.toPx(),
                )
                drawPath(path, color)
            }
        }
    }
}
