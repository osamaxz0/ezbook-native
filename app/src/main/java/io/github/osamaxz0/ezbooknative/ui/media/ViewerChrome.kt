// Adapted from opencode-mobile :feature:media (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Source: ViewerChrome.kt (scrims, systemBarsIgnoringVisibility union displayCutout insets,
// AnimatedVisibility fade + slide height/8). Stripped: no title/detail, seek bar,
// movie play button, or auto-hide (locked decisions D2/D7). Multi-photo paging (A3) adds
// a 1/N counter on the bottom bar (owner, 0.94.4 — numbers, not dots).
package io.github.osamaxz0.ezbooknative.ui.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val scrimTop = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.28f), Color.Transparent))
private val scrimBottom = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f), Color.Black.copy(alpha = 0.7f)))

/**
 * Bars on soft gradients that come and go together on a tap. Close sits at the left of the top
 * bar; [actions] (Share + Save) are spread evenly along the bottom bar. Under Reduce Motion (or
 * Effects off / TalkBack cross-fade) the bars fade only, no slide. With more than one photo,
 * a "1/N" counter sits bottom-centre on the bottom gradient above the actions row
 * animation, so it hides and shows with the chrome. Purely visual: the accessible
 * "Photo X of N" lives on the image's semantics (see the host).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxScope.PhotoViewerChrome(
    visible: Boolean,
    fadeOnly: Boolean,
    onClose: () -> Unit,
    pageIndex: Int = 0,
    pageCount: Int = 1,
    actions: @Composable () -> Unit,
) {
    val safe = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    val fadeInSpec = fadeIn(tween(200))
    val fadeOutSpec = fadeOut(tween(200))
    val topEnter = if (fadeOnly) fadeInSpec else fadeInSpec + slideInVertically(tween(220)) { -it / 8 }
    val topExit = if (fadeOnly) fadeOutSpec else fadeOutSpec + slideOutVertically(tween(220)) { -it / 8 }
    val bottomEnter = if (fadeOnly) fadeInSpec else fadeInSpec + slideInVertically(tween(220)) { it / 8 }
    val bottomExit = if (fadeOnly) fadeOutSpec else fadeOutSpec + slideOutVertically(tween(220)) { it / 8 }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        AnimatedVisibility(visible, enter = topEnter, exit = topExit, modifier = Modifier.align(Alignment.TopCenter)) {
            Box(Modifier.fillMaxWidth().background(scrimTop)) {
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(safe).padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
        }
        AnimatedVisibility(visible, enter = bottomEnter, exit = bottomExit, modifier = Modifier.align(Alignment.BottomCenter)) {
            Column(
                Modifier.fillMaxWidth().background(scrimBottom).windowInsetsPadding(safe).padding(top = 36.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (pageCount > 1) {
                    Text(
                        "${pageIndex + 1}/$pageCount",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            }
        }
    }
}
