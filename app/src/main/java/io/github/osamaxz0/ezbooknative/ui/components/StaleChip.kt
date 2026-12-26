package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed

/**
 * One line that tells the truth about what is on screen.
 *
 * Two states, never merged:
 *  - **refreshing**: cached data is shown and a request is in flight.
 *  - **failed**: cached data is shown and the last request failed, so it says so
 *    instead of pretending it is still trying.
 *
 * Live data draws nothing. The old UI only spoke *after* a failure, so for the
 * whole window where it was quietly retrying, the screen showed stale numbers
 * with no indication at all.
 *
 * It is drawn as a banner — rules either side of the text, filling the width —
 * because that is the layout it sits in: the first item of a list whose cards
 * are full-width. A bare line of small text there looked like a stray label
 * that belonged to the card below it.
 *
 * Since 0.103.0 the in-flight state draws the Material 3 wavy progress line
 * under its label in that same slot (frozen when the motion gate is off);
 * the rules-either-side banner is what the failure state keeps.
 */
/**
 * Whether [StaleChip] would draw for this state.
 *
 * Callers that insert a layout slot for the chip (a LazyColumn `item`, a
 * Box row, …) must gate on this, not on their own state: a slot that exists
 * while the chip draws nothing reserves the list gap and withdraws it again
 * when the state settles — an invisible item moving the list. Item
 * existence and visible content must stay one and the same.
 *
 * Must match [StaleChip]'s early returns exactly; keep the two together.
 */
fun staleChipVisible(
    showingCache: Boolean,
    refreshing: Boolean,
    error: String?,
): Boolean = showingCache && (error != null || refreshing)

@Composable
fun StaleChip(
    showingCache: Boolean,
    refreshing: Boolean,
    error: String?,
    modifier: Modifier = Modifier,
    // "Syncing…", not "Loading…" and not "refreshing": whenever this shows,
    // the data is already on screen and is being reconciled with the server.
    // Nothing is being loaded and nothing is missing — the words have to match
    // that or the user reads a spinner over a full list as a bug.
    refreshingText: String = "Syncing\u2026",
    failedText: String = "Offline \u00b7 showing saved data",
    serverUnreachableText: String = "Can't reach the server \u00b7 showing saved data",
) {
    if (!showingCache) return
    // The screen has saved data, so that is the fact worth reporting — not the
    // transport error that caused it. Leading with the error made three tabs
    // tell three different stories about one situation. The failure is still
    // what happened, so it rides along as the reason.
    // "Offline" is the phone's state, not the request's (F10/R5-01): with a
    // validated network the origin may simply be unreachable, and calling that
    // Offline is a lie. The two stay separate words.
    val noNetwork = !NetState.validated
    val reason = when {
        error == null -> null
        noNetwork -> "$failedText \u00b7 last sync failed"
        else -> "$serverUnreachableText \u00b7 last sync failed"
    }
    val text = when {
        reason != null -> reason
        refreshing -> refreshingText
        else -> return
    }
    // 0.103.0 (owner): a reconciliation in flight is the M3 wavy progress
    // line under its label. The failure line stays plain text: it is a fact
    // to read, not motion.
    if (error == null) SyncLine(text, modifier) else Banner(text, modifier)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SyncLine(
    text: String,
    modifier: Modifier = Modifier,
) {
    // The app scheme's primary: it follows the Settings palette (or Dynamic
    // color when that is on) instead of the device's wallpaper-derived scheme.
    val wave = MaterialTheme.colorScheme.primary
    // Same quietness as the old rules for the words; the wave carries the
    // colour. The line is a note, not a headline.
    val ink = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val motion = rememberMotionAllowed()
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            // The indicator's own progress semantics are cleared: the text
            // is the whole message, and a progress bar would add "0%" /
            // "100%" claims this line does not make.
            .clearAndSetSemantics { contentDescription = text },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            textAlign = TextAlign.Center,
            // One line, like the old banner: a long error sentence
            // ellipsises instead of pushing the list down.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        val fraction = syncFraction(text)
        // M3 does not animate between progress values by itself: without this
        // every "n/N" step teleported the wave head forward. The M3 spec is
        // only played when motion is allowed; the gated straight bar takes
        // the raw value (no motion at all).
        val animatedFraction by animateFloatAsState(
            targetValue = fraction ?: 0f,
            animationSpec = WavyProgressIndicatorDefaults.ProgressAnimationSpec,
            label = "syncFraction",
        )
        when {
            // A known count (e.g. "Syncing months 2/4…") fills the bar to
            // that share. Motion on: the determinate wavy form, which travels
            // at a constant speed — calm, no accelerating pulse.
            fraction != null && motion -> LinearWavyProgressIndicator(
                progress = { animatedFraction },
                color = wave,
                modifier = Modifier.fillMaxWidth(),
            )
            // Gate off (motion-gate rules, owner's call
            // Dec 22 2026): the straight determinate bar, track and end dot
            // included, exactly like the M3 classic indicator.
            fraction != null -> LinearProgressIndicator(
                progress = { fraction },
                color = wave,
                modifier = Modifier.fillMaxWidth(),
            )
            // No count to show: the indeterminate wave while motion is on…
            motion -> LinearWavyProgressIndicator(
                color = wave,
                modifier = Modifier.fillMaxWidth(),
            )
            // …and a plain rule when it is off. The wave shape without its
            // motion read as "stuck"; a straight line reads as a quiet
            // status. Drawn directly — the determinate wavy indicator
            // animates its amplitude in even at fixed progress.
            else -> StaticLine(wave)
        }
    }
}

/**
 * The progress fraction a sync line names, if it names one:
 * `"Syncing months 3/5…"` -> 0.6. Only a count at the END of the line counts
 * (`n/N` before the optional ellipsis), so dates or odd text can never be
 * read as progress. Pure; unit-tested in `SyncFractionTests`.
 */
internal fun syncFraction(text: String): Float? {
    val m = Regex("(?<![\\d/])(\\d+)\\s*/\\s*(\\d+)\\s*\\u2026?$").find(text) ?: return null
    val done = m.groupValues[1].toIntOrNull() ?: return null
    val total = m.groupValues[2].toIntOrNull() ?: return null
    if (total <= 0 || done < 0 || done > total) return null
    return done.toFloat() / total
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StaticLine(color: Color) {
    val stroke = WavyProgressIndicatorDefaults.linearIndicatorStroke
    val height = WavyProgressIndicatorDefaults.LinearContainerHeight
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val centerY = size.height / 2f
        drawLine(
            color = color,
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun Banner(
    text: String,
    modifier: Modifier = Modifier,
) {
    // Same faintness as the rules: quiet enough not to compete with the numbers,
    // strong enough to read as deliberate.
    val ink = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Row(
        // 5 dp a side, measured: 8 dp put 26 dp of visible air on Home, which
        // reads as a floating rule rather than a note. The banner's own line box
        // already carries ~15 dp, so this lands near 16-22 dp depending on the
        // screen, and the rest of the balance is set by each host's spacers.
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Rule(Modifier.weight(1f))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            textAlign = TextAlign.Center,
            // One line at the width the rules leave; a long error sentence
            // ellipsises rather than wrapping and turning the banner into a
            // block that pushes the whole list down on entry.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Rule(Modifier.weight(1f))
    }
}

/**
 * The [StaleChip] layout for a message that *is* the state of the screen (nothing
 * saved to fall back on): never claims saved data, because there is none.
 */
@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    Banner(message, modifier)
}

/**
 * Same rules-either-side layout, different invocation (0.91.2): a fact about
 * what is on screen that is neither a sync state nor an error — e.g. which
 * cached months a cross-month search can see. [StaleChip] keeps its
 * sync/failure semantics; this one just states a thing, in the same voice.
 * Callers animate its slot (persistent container, expand/fade) exactly like
 * the chip's — never a conditional LazyColumn item.
 */
@Composable
fun InfoChip(message: String, modifier: Modifier = Modifier) {
    Banner(message, modifier)
}

/**
 * What a range figure can honestly claim (0.91.4, shared 0.92.0): the
 * cached span inside the picked range, plus span months never opened on
 * this device (named, so a partial total never poses as complete).
 */
fun rangeCoverageText(coverage: io.github.osamaxz0.ezbooknative.data.RangeCoverage?): String {
    if (coverage == null) return "Range totals"
    val fmt = java.time.format.DateTimeFormatter.ofPattern("MMM yyyy")
    val fmtShort = java.time.format.DateTimeFormatter.ofPattern("MMM")
    fun keyOf(ym: String): Int {
        val p = ym.split("-")
        return p[0].toInt() * 12 + p[1].toInt()
    }
    fun ymOf(key: Int): java.time.YearMonth =
        java.time.YearMonth.of((key - 1) / 12, (key - 1) % 12 + 1)
    fun label(ym: String): String = ymOf(keyOf(ym)).format(fmt)
    // "Sep–Dec 2026" for a same-year run, full "May 2026 – Jan 2027" across years.
    fun rangeLabel(a: Int, b: Int): String {
        val ya = ymOf(a); val yb = ymOf(b)
        return if (ya.year == yb.year) {
            "${ya.format(fmtShort)}–${yb.format(fmtShort)} ${ya.year}"
        } else {
            "${ya.format(fmt)} – ${yb.format(fmt)}"
        }
    }
    // Contiguous runs compressed (0.92.2): the chip is one line by design
    // (Banner ellipsises), so "May, Jun, Jul, Aug 2026" pushed the whole
    // missing-list off-screen mid-word. Runs + a count fallback keep the
    // sentence truthful AND visible.
    fun runsText(keys: List<Int>): String {
        val runs = mutableListOf<Pair<Int, Int>>()
        for (k in keys) {
            val last = runs.lastOrNull()
            if (last != null && k == last.second + 1) runs[runs.size - 1] = last.first to k
            else runs.add(k to k)
        }
        return runs.joinToString(", ") { (a, b) -> if (a == b) label(ymOf(a).toString()) else rangeLabel(a, b) }
    }
    val cached = coverage.cachedInRange
    val base = when {
        cached.isEmpty() -> "No cached months in this range"
        cached.size == 1 -> "1 cached month (${label(cached.single())})"
        else -> "${cached.size} cached months (${rangeLabel(keyOf(cached.first()), keyOf(cached.last()))})"
    }
    val missingKeys = coverage.missingInRange.map { keyOf(it) }.sorted()
    if (missingKeys.isEmpty()) return base
    if (missingKeys.size == 1) return "$base · not on this device: ${label(ymOf(missingKeys.single()).toString())}"
    val full = "$base · ${missingKeys.size} missing (${runsText(missingKeys)})"
    return if (full.length <= 68) full else "$base · ${missingKeys.size} missing"
}

/**
 * Span label for drilldown surfaces (0.92.3): month-aligned spans read as
 * months ("Sep-Dec 2026"), day-precise spans as dates ("3 Oct - 19 Nov 2026").
 */
fun spanLabelText(fromSec: Long, toSec: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val from = java.time.Instant.ofEpochSecond(fromSec).atZone(zone).toLocalDate()
    val to = java.time.Instant.ofEpochSecond(toSec).atZone(zone).toLocalDate()
    val fmtM = java.time.format.DateTimeFormatter.ofPattern("MMM yyyy")
    val fmtS = java.time.format.DateTimeFormatter.ofPattern("MMM")
    val fmtD = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
    return if (from.dayOfMonth == 1 && to.dayOfMonth == to.lengthOfMonth()) {
        if (from.year == to.year) "${from.format(fmtS)}–${to.format(fmtS)} ${from.year}"
        else "${from.format(fmtM)} – ${to.format(fmtM)}"
    } else {
        "${from.format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))} – ${to.format(fmtD)}"
    }
}

@Composable
private fun Rule(modifier: Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f),
    )
}
