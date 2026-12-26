package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.rememberReduceMotion
import io.github.osamaxz0.ezbooknative.core.rememberTalkBackEnabled
import kotlin.math.hypot
import kotlin.math.min
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect

/**
 * The M3 expressive cookie silhouettes (owner, 0.95.8): the profile picture is
 * a plain circle and the cookie outline slowly turns around it — the ring
 * floats outside the picture (0.98.0, owner: the Play-style outline never
 * touches the art). Cookie4Sided is left out: its deep lobes left an uneven
 * gap around a circular photo.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val COOKIE_SHAPES = listOf(
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Cookie7Sided,
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Cookie12Sided,
)

/** Sides per entry in [COOKIE_SHAPES] (order must match). */
private val COOKIE_SIDES = intArrayOf(6, 7, 9, 12)

private fun cookieShapeIndexFor(seed: String): Int =
    Math.floorMod(seed.hashCode(), COOKIE_SHAPES.size)

/** Stable cookie silhouette per profile (same seed -> same shape). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun cookieShapeFor(seed: String): RoundedPolygon =
    COOKIE_SHAPES[cookieShapeIndexFor(seed)]

/** Number of sides of the shape a seed resolves to (6/7/9/12). */
internal fun cookieSidesFor(seed: String): Int = COOKIE_SIDES[cookieShapeIndexFor(seed)]

/** Rotational symmetry period of an n-sided cookie silhouette. */
internal fun cookieSymmetryDegrees(sides: Int): Float = 360f / sides

/**
 * Snap [angle] to the nearest visually-identical orientation of an n-sided
 * cookie (a multiple of 360°/sides), so a stopped ring never sits visibly
 * asymmetric.
 */
internal fun settleCookieAngle(angle: Float, sides: Int): Float {
    val step = cookieSymmetryDegrees(sides)
    val normalized = ((angle % 360f) + 360f) % 360f
    val k = kotlin.math.round(normalized / step)
    return (k * step) % 360f
}

/** Geometry of a normalized cookie silhouette, measured from its bounds centre. */
internal data class CookieRingMetrics(
    val centerX: Float,
    val centerY: Float,
    val minRadius: Float,
    val maxRadius: Float,
)

/**
 * Measures a [RoundedPolygon] in its normalized 0..1 space: the bounds centre
 * and the nearest/farthest curve distance from it. The circular photo is sized
 * from [minRadius] so the scalloped ring never overlaps the picture; the ring
 * is scaled so [maxRadius] sits on the box edge.
 */
internal fun cookieRingMetrics(polygon: RoundedPolygon): CookieRingMetrics {
    val bounds = polygon.calculateBounds()
    val cx = (bounds[0] + bounds[2]) / 2f
    val cy = (bounds[1] + bounds[3]) / 2f
    var minR = Float.MAX_VALUE
    var maxR = 0f
    for (c in polygon.cubics) {
        val x0 = c.anchor0X
        val y0 = c.anchor0Y
        val x1 = c.control0X
        val y1 = c.control0Y
        val x2 = c.control1X
        val y2 = c.control1Y
        val x3 = c.anchor1X
        val y3 = c.anchor1Y
        for (i in 0..48) {
            val t = i / 48f
            val u = 1f - t
            val x = u * u * u * x0 + 3f * u * u * t * x1 + 3f * u * t * t * x2 + t * t * t * x3
            val y = u * u * u * y0 + 3f * u * u * t * y1 + 3f * u * t * t * y2 + t * t * t * y3
            val r = hypot(x - cx, y - cy)
            if (r < minR) minR = r
            if (r > maxR) maxR = r
        }
    }
    return CookieRingMetrics(cx, cy, minR, maxR)
}

/** Builds the cookie outline scaled into [size] (stroke inset so it stays inside the box). */
internal fun buildCookieRingPath(
    polygon: RoundedPolygon,
    metrics: CookieRingMetrics,
    size: Size,
    strokePx: Float,
): Path {
    val path = Path()
    val scale = (min(size.width, size.height) - strokePx) / (2f * metrics.maxRadius)
    val cx = size.width / 2f
    val cy = size.height / 2f
    fun px(x: Float) = cx + (x - metrics.centerX) * scale
    fun py(y: Float) = cy + (y - metrics.centerY) * scale
    var first = true
    for (c in polygon.cubics) {
        if (first) {
            path.moveTo(px(c.anchor0X), py(c.anchor0Y))
            first = false
        }
        path.cubicTo(
            px(c.control0X), py(c.control0Y),
            px(c.control1X), py(c.control1Y),
            px(c.anchor1X), py(c.anchor1Y),
        )
    }
    path.close()
    return path
}

/** Gap between the circular photo and the floating cookie ring. */
private val RING_GAP = 2.dp
/** Stroke width of the floating cookie ring. */
private val RING_STROKE = 2.dp

/**
 * Profile avatar: the picture is a plain circle, untouched, with the cookie
 * outline floating outside it as a stroke-only ring (0.98.0, owner — the
 * outline never clips the art). Only the ring turns (12 s per revolution);
 * the picture/initial inside stays upright. The shape is picked from [seed] so
 * a profile keeps the same cookie forever; Effects Off, Reduce Motion or
 * TalkBack freezes the ring upright. [outlineColor] is the image-derived
 * accent and falls back to the theme's primary only when no visible image
 * pixels exist.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookieAvatar(
    seed: String,
    modifier: Modifier = Modifier,
    outlineColor: Color? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val polygon = remember(seed) { cookieShapeFor(seed) }
    val metrics = remember(polygon) { cookieRingMetrics(polygon) }
    val backgroundColor = MaterialTheme.colorScheme.secondaryContainer
    val resolvedOutlineColor = outlineColor ?: MaterialTheme.colorScheme.primary
    val animate = rememberMotionAllowed()
    val sides = remember(seed) { cookieSidesFor(seed) }
    // Frame-stepped spin (0.100.6): advance the rotation at >=50 ms steps
    // (20 Hz) instead of per frame; the draw phase reads the state, so only
    // the layer redraws (no recomposition). On stop (gate off) snap to the
    // nearest symmetry angle — no settle motion under reduce-motion/TalkBack.
    val rotation = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(animate, sides) {
        if (!animate) {
            rotation.floatValue = settleCookieAngle(rotation.floatValue, sides)
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dtSec = (now - last) / 1_000_000_000f
            if (dtSec >= 0.05f) {
                last = now
                rotation.floatValue = (rotation.floatValue + dtSec * (360f / 12f)) % 360f
            }
        }
    }
    BoxWithConstraints(modifier) {
        val side: Dp = if (!maxHeight.value.isFinite()) maxWidth else min(maxWidth.value, maxHeight.value).dp
        val ringScale = (side - RING_STROKE) / (2f * metrics.maxRadius)
        // Photo circle = the ring's inner scallop edge minus the gap and half
        // the stroke; the ring then floats outside the picture untouched.
        val photoSide: Dp = ((ringScale * metrics.minRadius - RING_GAP - RING_STROKE / 2f) * 2f)
            .coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val strokePx = RING_STROKE.toPx()
                    val ringPath = buildCookieRingPath(polygon, metrics, size, strokePx)
                    onDrawWithContent {
                        drawContent()
                        rotate(degrees = rotation.floatValue, pivot = center) {
                            drawPath(
                                path = ringPath,
                                color = resolvedOutlineColor,
                                style = Stroke(width = strokePx),
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(photoSide)
                    .clip(CircleShape)
                    .background(backgroundColor),
                contentAlignment = contentAlignment,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = contentAlignment,
                    content = content,
                )
            }
        }
    }
}
