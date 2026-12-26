package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random
import io.github.osamaxz0.ezbooknative.core.AmountMotion
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.PrivacyMode

/** Lets the add sheet and banner get moving before the digits do. */
private const val ROLL_DELAY_MS = 350L

private data class Frame(
    val value: Long,
    val roll: Boolean = false,
    val up: Boolean = true,
    /** The figure being rolled from/to while a length-changing roll is set up. */
    val from: Long? = null,
    val to: Long? = null,
    /** Whether digits or mask shapes are showing in this frame (0.90.25). */
    val hidden: Boolean = false,
    val fromHidden: Boolean = false,
    val toHidden: Boolean = false,
)

/** One slot's content: a real character, a privacy-mask shape, or empty. */
private sealed interface SlotContent {
    data class Chr(val ch: Char) : SlotContent
    data class Shape(val index: Int) : SlotContent
    data object Blank : SlotContent
}

private class KeyHolder {
    var key: String? = null
}

/**
 * [AmountText] whose changed digits roll: upwards when the figure grows,
 * downwards when it shrinks. When it may roll is [AmountMotion]'s call.
 *
 * @param motionKey identifies what the figure *means* (account, month, filter).
 *   A new key on a live card swaps instantly — unless [rollOnKeyChange] is set,
 *   for cards whose figure *becomes* another figure by user action (Details'
 *   filter takeover): then the old frame stays as the roll source.
 * @param ready false while the figure is still loading.
 */
@Composable
fun RollingAmount(
    minor: Long,
    decimalPlace: Int,
    motionKey: String,
    ready: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    /** Static leading sign/label (e.g. "+" / "-"), like [AmountText]'s. */
    prefix: String = "",
    color: Color = Color.Unspecified,
    /**
     * Roll across a [motionKey] change instead of swapping: the previous
     * frame (already on screen) is the roll source. For figures that become
     * another figure by user action, e.g. Details' filter takeover.
     */
    rollOnKeyChange: Boolean = false,
) {
    // Effects gate (0.90.31): the odometer shares the blur switch — Off (or
    // Auto in battery saver) means figures swap instantly, exactly like the
    // frosted headers go solid. Read as state so flipping repaints live.
    val effectsOn = EffectsMode.enabled
    // Privacy mode is a frame dimension (0.90.25), not a delegate swap: the
    // first four digit wheels roll into mask shapes, overflow digit wheels
    // and all punctuation roll out to blank — the same machinery as a
    // length-changing roll. AmountText keeps the instant 4-glyph swap.
    val holder = remember { KeyHolder() }
    var frame by remember {
        mutableStateOf(
            Frame(
                AmountMotion.rollFrom(motionKey, minor) ?: minor,
                hidden = PrivacyMode.hidden,
            )
        )
    }
    LaunchedEffect(motionKey, minor, ready, PrivacyMode.hidden) {
        val switched = holder.key != null && holder.key != motionKey
        // A meaning change normally forgets the new key (instant swap). With
        // rollOnKeyChange *and effects on*, keep the old frame on screen as
        // the roll source and arm the new key, so the roll below starts from
        // what's shown. Effects off: plain forget (instant swap).
        if (switched && rollOnKeyChange && effectsOn) {
            AmountMotion.forget(motionKey)
            // Seed with the magnitude when the new figure carries its sign as
            // a prefix: rolling FROM a negative net under a "+" / "-" prefix
            // would render "+-714.41" / "--714.41" for a frame.
            val seed = if (prefix.isNotEmpty()) kotlin.math.abs(frame.value) else frame.value
            AmountMotion.saw(motionKey, seed)
            AmountMotion.expectRoll(motionKey)
        } else if (switched) {
            AmountMotion.forget(motionKey)
        }
        holder.key = motionKey
        if (!ready) {
            // Hold a remembered figure through a reload so it can roll after.
            // On a roll-on-switch, that held figure IS the old frame — leave
            // it alone so the roll can start from it.
            if ((switched && !(rollOnKeyChange && effectsOn)) || !AmountMotion.knows(motionKey)) {
                frame = Frame(minor, hidden = PrivacyMode.hidden)
            }
            return@LaunchedEffect
        }
        val from = if (effectsOn) AmountMotion.rollFrom(motionKey, minor) else null
        val privacyChanged = effectsOn && frame.hidden != PrivacyMode.hidden
        if (from != null || privacyChanged) {
            val fromValue = from ?: minor
            val fromHidden = frame.hidden
            // Unhiding rolls up into the digits; hiding rolls down into the
            // mask. A simultaneous value change keeps the value's direction.
            val up = if (from != null) minor > from else !PrivacyMode.hidden
            // Anticipation frame already carries both lengths and both
            // privacy sides (0.90.24/25), so slots that only exist on one
            // side mount empty here and have an initial state to roll from.
            frame = Frame(
                fromValue,
                hidden = fromHidden,
                from = fromValue,
                to = minor,
                fromHidden = fromHidden,
                toHidden = PrivacyMode.hidden,
            )
            delay(ROLL_DELAY_MS)
            frame = Frame(
                minor,
                roll = true,
                up = up,
                hidden = PrivacyMode.hidden,
                from = fromValue,
                to = minor,
                fromHidden = fromHidden,
                toHidden = PrivacyMode.hidden,
            )
        } else if (frame.value != minor || frame.hidden != PrivacyMode.hidden) {
            frame = Frame(minor, hidden = PrivacyMode.hidden)
        }
        AmountMotion.saw(motionKey, minor)
    }

    val full = Money(frame.value, decimalPlace).format(mask = false)
    // Natural per-digit widths (no fixed slots, no `tnum`): at rest the
    // headline renders digit-for-digit like AmountText — fixed slots made
    // narrow digits (1) uniformly wide and spaced differently from the
    // sub-figures below (0.90.10 rounds 2-3). Mid-roll width changes glide
    // via AnimatedContent's size animation instead of shuffling in one frame.
    //
    // Positions are counted from the right (units = 0) across BOTH frames of
    // a roll (0.90.24): a digit keeps its identity when the length changes,
    // a leading digit that only exists on one side rolls in/out against an
    // empty placeholder instead of popping, and the sign/separators animate
    // with the digits instead of swapping instantly. At rest the two frames
    // are the same string, so there is no padding and no width change.
    //
    // Privacy (0.90.25) is the same machinery with shape targets: the first
    // four DIGIT places (rightmost) become mask shapes, further digit places
    // and all punctuation roll out to blank, and a figure with fewer than
    // four digits grows an entering shape slot — so the mask is always the
    // same 4 glyphs AmountText shows, arrived at by rolling.
    val salt = remember(PrivacyMode.sessionSeed, minor, decimalPlace) { Random.nextLong() }
    val shapes = remember(PrivacyMode.sessionSeed, minor, decimalPlace, salt) {
        PrivacyMode.maskShapes(minor, decimalPlace, salt)
    }
    val anticipating = frame.from != null && !frame.roll
    val dimAlpha by animateFloatAsState(
        targetValue = if (anticipating) 0.35f else 1f,
        animationSpec = tween(120),
        label = "roll-dim",
    )
    val resolvedColor = if (color == Color.Unspecified) LocalContentColor.current else color
    val density = LocalDensity.current
    val fontSizeSp = if (style.fontSize == TextUnit.Unspecified) 16f else style.fontSize.value
    val glyphDp = with(density) { (fontSizeSp * 0.72f).sp.toDp() }
    val lineDp = with(density) {
        (if (style.lineHeight == TextUnit.Unspecified) fontSizeSp * 1.25f else style.lineHeight.value).sp.toDp()
    }
    // Digit place (digits only, from right) per char index of `full`;
    // -1 for separators/sign, which always roll out when hidden.
    val digitPlaces = IntArray(full.length) { -1 }
    var digitPlaceCounter = 0
    for (i in full.indices.reversed()) {
        if (full[i].isDigit()) {
            digitPlaces[i] = digitPlaceCounter
            digitPlaceCounter++
        }
    }
    val totalDigits = digitPlaceCounter
    val otherFull = (if (frame.roll) frame.from else frame.to)
        ?.let { Money(it, decimalPlace).format(mask = false) }
    val hiddenEither = frame.hidden || frame.fromHidden || frame.toHidden
    val minSlots = if (hiddenEither) full.length + maxOf(0, 4 - totalDigits) else 0
    val count = maxOf(full.length, otherFull?.length ?: 0, minSlots)
    // A number reads left to right even in a right-to-left layout.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier
                // Anticipation dim (0.92.10): while the roll is armed but
                // not yet moving (the delay before digits start), the old
                // figure dims instead of sitting crisp — the wait reads as
                // "changing" rather than stuck. <500ms by construction.
                .graphicsLayer {
                    alpha = dimAlpha
                }
                // Stable height (0.91.1): the row is pinned to the style's
                // line height, so a roll can never change how tall the
                // figure measures. Bare Text digits measure by glyph font
                // metrics ("0" vs "1,901.00" differ), and AnimatedContent's
                // size animation mid-roll let a tile keep a stretched
                // height after rapid filter switches. Pinned here so every
                // call site gets it — Home, Details, Stats alike.
                .height(lineDp)
                .clipToBounds()
                .clearAndSetSemantics {
                    text = AnnotatedString(
                        if (frame.hidden) prefix + PrivacyMode.maskFor(minor, decimalPlace, salt)
                        else prefix + full
                    )
                },
        ) {
            if (prefix.isNotEmpty()) {
                Box(
                    Modifier.height(lineDp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        prefix,
                        style = style,
                        color = color,
                        fontWeight = fontWeight,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            for (slot in 0 until count) {
                val fromRight = count - 1 - slot
                val idx = full.length - 1 - fromRight
                val target: SlotContent = if (!frame.hidden) {
                    if (idx >= 0) SlotContent.Chr(full[idx]) else SlotContent.Blank
                } else {
                    val dp = when {
                        idx >= 0 -> digitPlaces[idx]
                        // Padding slot left of the string: digit places beyond
                        // the most significant digit (the entering 4th shape
                        // of a short figure).
                        else -> totalDigits + (fromRight - full.length)
                    }
                    if (dp in 0..3) SlotContent.Shape(dp) else SlotContent.Blank
                }
                key(fromRight) {
                    AnimatedContent(
                        targetState = target,
                        transitionSpec = {
                            if (!frame.roll) {
                                (EnterTransition.None togetherWith ExitTransition.None) using null
                            } else {
                                val sign = if (frame.up) 1 else -1
                                // Every digit moves differently: higher
                                // places start later (units settle first),
                                // longer rolls take longer. Shapes, blanks
                                // and non-digits count as 0 for distance.
                                fun SlotContent.digitOrZero(): Int =
                                    (this as? SlotContent.Chr)?.ch?.digitToIntOrNull() ?: 0
                                val dist = kotlin.math.abs(
                                    targetState.digitOrZero() - initialState.digitOrZero(),
                                ).coerceAtLeast(1)
                                val duration = 350 + dist * 55
                                val delayMs = fromRight * 60
                                val slide = tween<androidx.compose.ui.unit.IntOffset>(
                                    durationMillis = duration,
                                    delayMillis = delayMs,
                                    easing = FastOutSlowInEasing,
                                )
                                val fade = tween<Float>(
                                    durationMillis = duration,
                                    delayMillis = delayMs,
                                    easing = FastOutSlowInEasing,
                                )
                                (slideInVertically(slide) { it * sign } + fadeIn(fade)) togetherWith
                                    (slideOutVertically(slide) { -it * sign } + fadeOut(fade))
                            }
                        },
                        label = "digit",
                    ) { shown ->
                        when (shown) {
                            is SlotContent.Chr -> Box(
                                Modifier.height(lineDp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    shown.ch.toString(),
                                    style = style,
                                    color = color,
                                    fontWeight = fontWeight,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            is SlotContent.Shape -> Box(
                                // Same inter-glyph gap as AmountText's mask row
                                // (0.16em), trailing-free on the rightmost glyph
                                // so the currency suffix doesn't shift.
                                Modifier.height(lineDp).width(
                                    with(density) {
                                        (fontSizeSp * if (shown.index > 0) 0.88f else 0.72f).sp.toDp()
                                    }
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                MaskGlyph(shapes[shown.index], glyphDp, resolvedColor)
                            }
                            SlotContent.Blank -> Text("")
                        }
                    }
                }
            }
        }
    }
}
