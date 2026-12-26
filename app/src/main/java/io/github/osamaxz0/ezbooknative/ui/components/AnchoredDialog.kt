package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowEnter
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowExit
import io.github.osamaxz0.ezbooknative.ui.theme.transformOriginFromAnchor

/**
 * Capture bounds in screen coordinates (0.100.16): a custom Dialog lives in its
 * own window, so an anchor measured in root coordinates would be off by the
 * window's status-bar/centering offset. Window-local bounds plus the host
 * view's on-screen location give comparably measured screen rects for both the
 * activity-window trigger and the dialog-window surface; the offset cancels in
 * [transformOriginFromAnchor].
 */
@Composable
fun Modifier.anchorBoundsInScreen(onBounds: (Rect) -> Unit): Modifier {
    val view = LocalView.current
    val location = remember(view) { IntArray(2) }
    return onGloballyPositioned { coordinates ->
        view.getLocationOnScreen(location)
        val bounds = coordinates.boundsInWindow()
        onBounds(
            Rect(
                left = bounds.left + location[0],
                top = bounds.top + location[1],
                right = bounds.right + location[0],
                bottom = bounds.bottom + location[1],
            ),
        )
    }
}

/**
 * Full-screen custom Dialog with the slice-7 anchored grow-in (0.100.16,
 * audit slice 7). The window is modal already (Back + focus trap are the
 * Dialog's; no second scrim/pointer blocker is needed). Enter is scale 0.94 → 1
 * around the tapped control's origin on `springDefaultSpatial` + 200 ms fade;
 * exit is the matching `tween(200)` scale-down + fade. Gate OFF / TalkBack /
 * reduce-motion = plain 200 ms cross-fade, no scale.
 *
 * [content] receives a `close(after)` lambda that plays the exit before
 * running `after` — internal Close/pick/confirm actions must use it so the
 * parent state removal does not skip the exit animation.
 */
@Composable
fun AnchoredDialog(
    onDismissRequest: () -> Unit,
    anchor: Rect? = null,
    fallbackOrigin: TransformOrigin = TransformOrigin(0.5f, 0.5f),
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    ),
    content: @Composable (close: (after: () -> Unit) -> Unit) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val scope = rememberCoroutineScope()
    val motionAllowed = rememberMotionAllowed()

    LaunchedEffect(Unit) {
        // One frame lets the full-screen bounds measure before the enter
        // transition reads its transform origin.
        androidx.compose.runtime.withFrameNanos { }
        visible = true
    }

    val close: (after: () -> Unit) -> Unit = { after ->
        if (!closing) {
            closing = true
            visible = false
            scope.launch {
                delay(230)
                after()
            }
        }
    }

    val origin = transformOriginFromAnchor(anchor, bounds, fallbackOrigin)
    Dialog(
        onDismissRequest = { close(onDismissRequest) },
        properties = properties,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .anchorBoundsInScreen { bounds = it },
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = anchoredGrowEnter(motionAllowed, origin),
                exit = anchoredGrowExit(motionAllowed, origin),
            ) {
                content(close)
            }
        }
    }
}
