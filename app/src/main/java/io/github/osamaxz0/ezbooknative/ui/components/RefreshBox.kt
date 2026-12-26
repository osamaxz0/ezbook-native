package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * How a finished pull-to-refresh should be reported.
 *
 * [Nothing] is the important one — a pull that returned exactly what was already
 * on screen should stay silent, or the app starts claiming something happened
 * every time the user pulls.
 */
enum class RefreshOutcome { Nothing, Changed, Failed }

/**
 * Fling behavior for pull-to-refresh lists (0.92.36): delegates faithfully
 * to the platform spline default, but is deliberately NOT the internal
 * default type. Foundation suppresses the wheel-stop pre-fling for the
 * default behavior (`shouldBeTriggeredByMouseWheel` is literally
 * `this !is ScrollableDefaultFlingBehavior`), so with the stock behavior
 * a mouse-wheel burst at the top pins `distanceFraction` ≥ 1 forever —
 * the indicator spins, no refresh ever starts, nothing resets it
 * (mouse-device report; touch always fires pre-fling on
 * release and cannot pin). Through this wrapper a wheel stop dispatches
 * the release like a touch lift: past threshold it really refreshes,
 * below it hides and resets. Touch fling feel is unchanged — same
 * delegate underneath.
 */
@Composable
fun rememberPullFlingBehavior(): FlingBehavior {
    val delegate = ScrollableDefaults.flingBehavior()
    return remember(delegate) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float =
                with(delegate) { performFling(initialVelocity) }
        }
    }
}

/**
 * What a refresh reports back.
 *
 * [detail] carries the reason on failure (the screens already have the friendly
 * error text in hand) and, on Changed, a what-changed summary when the screen
 * computed one (month diff counts, net-assets move — 0.90.9).
 */
data class RefreshResult(
    val outcome: RefreshOutcome,
    val detail: String = "",
)

/**
 * A [PullToRefreshBox] that reports its outcome through the app's banner.
 *
 * This owns the whole choreography so the three screens cannot drift: they
 * return a [RefreshResult] and never build the message themselves. Before this,
 * each screen duplicated the same `when { failure -> … }` block, and Details
 * silently never showed its failure banner at all because the host was not
 * passing `onNotice` through.
 *
 * The notice is emitted *after* `refreshing` goes false, so the spinner has
 * already started its settle when the banner arrives rather than competing with
 * it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshBox(
    state: PullToRefreshState,
    onRefresh: suspend () -> RefreshResult,
    onNotice: (NoticeInfo) -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopPadding: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    // `remember`, not `rememberSaveable`: if the process is killed mid-refresh
    // a restored `refreshing = true` would be a spinner with no coroutine left
    // to ever clear it.
    var refreshing by remember { mutableStateOf(false) }
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val currentOnNotice by rememberUpdatedState(onNotice)
    val scope = rememberCoroutineScope()

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            // PullToRefreshBox calls this from a gesture callback, so it must
            // not suspend here — that would stall the indicator's settle
            // animation. The composition scope also means a refresh is
            // cancelled if the screen leaves composition, which is correct.
            // Flag flips synchronously (0.92.36): Material proceeds to its
            // refreshing animation as soon as onRefresh returns, and a flag
            // set inside the async launch could let a fast finisher hide the
            // spinner early.
            refreshing = true
            scope.launch {
                val result = try {
                    currentOnRefresh()
                } catch (e: CancellationException) {
                    refreshing = false
                    throw e
                }
                refreshing = false
                result.toNotice()?.let(currentOnNotice)
            }
        },
        state = state,
        modifier = modifier,
        indicator = {
            RefreshIndicator(
                state = state,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = indicatorTopPadding),
            )
        },
    ) {
        content()
    }
}

/**
 * The banner copy for a finished refresh, or `null` when there is nothing worth
 * saying.
 */
private fun RefreshResult.toNotice(): NoticeInfo? = when (outcome) {
    RefreshOutcome.Nothing -> null
    // Deliberately not "Refreshed": the user pulled, so they know a refresh
    // happened. The only news is that the data underneath actually moved —
    // and "changes" covers deletions and edits, which "data" read as new rows.
    RefreshOutcome.Changed -> NoticeInfo(
        title = "New changes",
        detail = detail,
        positive = true,
        icon = Icons.Rounded.Refresh,
    )
    RefreshOutcome.Failed -> NoticeInfo(
        title = "Couldn't refresh",
        detail = detail.ifBlank { "The server did not return any data." },
        positive = false,
        negative = true,
        icon = Icons.Rounded.Refresh,
    )
}
