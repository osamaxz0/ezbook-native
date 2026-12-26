package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * The pull-to-refresh spinner, and nothing else.
 *
 * This used to carry a ✓/✗ flourish after the refresh finished. That is gone:
 * the result is now reported by the in-app banner (see [RefreshBox]), which can
 * say *what* happened instead of only that something did, and which lands in
 * the same slot as every other message in the app. The flourish was also the
 * single most fragile code in the project — `PullToRefreshModifierNode.update`
 * drives `distanceFraction` to 0 the instant `isRefreshing` turns false, so a
 * result disc derived from it faded to alpha 0 inside the settle and took
 * 0.47 → 0.54 to work around. Not deriving anything from that value is the fix
 * that makes the problem impossible.
 *
 * Still custom rather than `PullToRefreshDefaults.Indicator`, for one
 * load-bearing reason: the indicator must never attach
 * `Modifier.pullToRefresh`. That modifier installs the nested-scroll gesture
 * node that *drives* a refresh, so putting it on the indicator made the
 * indicator scroll itself into the pulled state on composition — the spinner
 * sat at full extension and never left (the 0.49 regression). The gesture node
 * lives on `PullToRefreshBox`; this only reads [PullToRefreshState].
 */
@Composable
fun RefreshIndicator(
    state: PullToRefreshState,
    modifier: Modifier = Modifier,
) {
    val pull = state.distanceFraction.coerceIn(0f, 1f)
    val offsetMax = with(LocalDensity.current) { OffsetMaxDp.toPx() }

    Box(
        modifier = modifier.graphicsLayer {
            translationY = pull * offsetMax
            alpha = pull
        },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(Disc),
            shape = PullToRefreshDefaults.indicatorShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = PullToRefreshDefaults.Elevation,
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Spinner),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Travel of the indicator across the pull, matching the stock indicator. */
private val OffsetMaxDp = 40.dp

/** Matches the stock indicator's disc so the two are geometrically identical. */
private val Disc = 40.dp
private val Spinner = 22.dp
