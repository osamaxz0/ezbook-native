package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.ezFeedback
import io.github.osamaxz0.ezbooknative.ui.theme.springFastSpatial

/**
 * M3 Expressive press squish (0.100.10, audit H7).
 *
 * Visual scale only: `graphicsLayer` never changes layout bounds, hit testing
 * or semantics bounds, so the 48 dp target stays put. Press state comes from
 * the button's own `InteractionSource` — no second `pointerInput`. The haptic
 * fires once on press-down through `ezFeedback` (so the Haptics switch
 * covers it). Gated by `rememberMotionAllowed()`: off / TalkBack /
 * reduce-motion snaps to 1 and emits no press haptic.
 */
@Composable
fun Modifier.pressSquish(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
): Modifier {
    val allowed = rememberMotionAllowed()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = allowed && enabled && pressed
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(active) {
        if (active) haptics.ezFeedback(HapticFeedbackType.TextHandleMove)
    }
    val squish by animateFloatAsState(
        targetValue = if (active) pressedScale else 1f,
        animationSpec = if (allowed) springFastSpatial() else snap(),
        label = "pressSquish",
    )
    return this.graphicsLayer {
        scaleX = squish
        scaleY = squish
    }
}

/**
 * Primary filled button with the press squish. Same Material3 Button surface,
 * disabled state and semantics; only the visual press scale + haptic are added.
 */
@Composable
fun SquishButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.pressSquish(interactionSource, enabled = enabled),
        enabled = enabled,
        shape = shape,
        interactionSource = interactionSource,
        content = content,
    )
}
