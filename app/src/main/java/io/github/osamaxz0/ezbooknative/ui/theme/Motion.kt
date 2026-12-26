package io.github.osamaxz0.ezbooknative.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset

// Material 3 Expressive motion physics adapted from Astra's Motion.kt.
object ExpressiveSprings {
    val fastSpatial: SpringSpec<Float> = spring(dampingRatio = 0.6f, stiffness = 800f)
    val defaultSpatial: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 380f)
    val slowSpatial: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 200f)
    val fastEffects: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 3800f)
    val defaultEffects: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1600f)
    val slowEffects: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 800f)

    /** Nav-bar label grow/shrink (0.100.7, the Metrolist floating-nav numbers). */
    val navLabel: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 700f)
}

inline fun <reified T> springFastSpatial(): SpringSpec<T> = spring(dampingRatio = 0.6f, stiffness = 800f)
inline fun <reified T> springDefaultSpatial(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)
inline fun <reified T> springSlowSpatial(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 200f)
inline fun <reified T> springFastEffects(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 3800f)
inline fun <reified T> springDefaultEffects(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 1600f)
inline fun <reified T> springSlowEffects(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 800f)

/** Nav-bar label grow/shrink (0.100.7). */
inline fun <reified T> springNavLabel(): SpringSpec<T> = spring(dampingRatio = 0.9f, stiffness = 700f)

/**
 * The one place the sheet / overlay-panel motion lives (0.100.1, plan §5 item 1).
 * `allowed` is `rememberMotionAllowed()` — the only motion gate; a MotionScheme
 * is a spec, never a gate. Gate OFF follows plan §8 D2: appearance surfaces
 * cross-fade 200 ms and nothing slides or scales.
 */
object SheetMotion {
    const val GATE_FADE_MS = 200

    @Composable
    fun enter(allowed: Boolean): EnterTransition =
        if (allowed) {
            slideInVertically(animationSpec = springDefaultSpatial<IntOffset>()) { it } +
                fadeIn(tween(180))
        } else {
            fadeIn(tween(GATE_FADE_MS))
        }

    @Composable
    fun exit(allowed: Boolean): ExitTransition =
        if (allowed) {
            slideOutVertically(
                animationSpec = tween(230, easing = FastOutLinearInEasing),
            ) { it } + fadeOut(tween(180))
        } else {
            fadeOut(tween(GATE_FADE_MS))
        }

    /** Inner picker-check / step pops: 0.92 scale on defaultSpatial, never the 0.6/520 spring. */
    @Composable
    fun popEnter(allowed: Boolean): EnterTransition =
        if (allowed) {
            scaleIn(initialScale = 0.92f, animationSpec = springDefaultSpatial<Float>()) +
                fadeIn(tween(120))
        } else {
            fadeIn(tween(GATE_FADE_MS))
        }

    @Composable
    fun popExit(allowed: Boolean): ExitTransition =
        if (allowed) {
            scaleOut(tween(120)) + fadeOut(tween(90))
        } else {
            fadeOut(tween(GATE_FADE_MS))
        }
}

/**
 * Transform origin (fraction of the container bounds) for an anchored grow-in
 * from a tapped rect (0.100.9/0.100.15). Both rects must be in the same
 * (root/window) coordinate space; the origin is clamped inside the container's
 * own bounds. Falls back to [fallback] when the anchor is unknown or the
 * container has not been measured yet.
 */
fun transformOriginFromAnchor(
    anchorBounds: Rect?,
    containerBounds: Rect,
    fallback: TransformOrigin = TransformOrigin(0.5f, 1f),
): TransformOrigin {
    if (anchorBounds == null || containerBounds.width <= 0f || containerBounds.height <= 0f) {
        return fallback
    }
    val ox = ((anchorBounds.center.x - containerBounds.left) / containerBounds.width).coerceIn(0f, 1f)
    val oy = ((anchorBounds.center.y - containerBounds.top) / containerBounds.height).coerceIn(0f, 1f)
    return TransformOrigin(ox, oy)
}

/** Add-sheet grow-in origin (0.100.9), clamped to the sheet bounds. */
fun addSheetTransformOrigin(addBounds: Rect?, sheetBounds: Rect): TransformOrigin =
    transformOriginFromAnchor(addBounds, sheetBounds, TransformOrigin(0.5f, 1f))

/**
 * Anchored popover/overlay grow-in (0.100.15, audit slice 7): scale 0.94 → 1
 * around the tapped control's origin on the spatial spring + 200 ms fade;
 * gate OFF is a plain 200 ms fade (no scale).
 */
fun anchoredGrowEnter(allowed: Boolean, origin: TransformOrigin): EnterTransition =
    if (allowed) {
        scaleIn(
            initialScale = 0.94f,
            transformOrigin = origin,
            animationSpec = springDefaultSpatial<Float>(),
        ) + fadeIn(tween(200))
    } else {
        fadeIn(tween(200))
    }

fun anchoredGrowExit(allowed: Boolean, origin: TransformOrigin): ExitTransition =
    if (allowed) {
        scaleOut(
            targetScale = 0.94f,
            transformOrigin = origin,
            animationSpec = tween(200),
        ) + fadeOut(tween(160))
    } else {
        fadeOut(tween(200))
    }

object EzMotion {
    val fastSpatial: SpringSpec<Float> get() = ExpressiveSprings.fastSpatial
    val defaultSpatial: SpringSpec<Float> get() = ExpressiveSprings.defaultSpatial
    val slowSpatial: SpringSpec<Float> get() = ExpressiveSprings.slowSpatial
    val fastEffects: SpringSpec<Float> get() = ExpressiveSprings.fastEffects
    val defaultEffects: SpringSpec<Float> get() = ExpressiveSprings.defaultEffects
    val slowEffects: SpringSpec<Float> get() = ExpressiveSprings.slowEffects
}
