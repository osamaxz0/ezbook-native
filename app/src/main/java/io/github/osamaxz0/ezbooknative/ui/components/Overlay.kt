package io.github.osamaxz0.ezbooknative.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.theme.springDefaultSpatial
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronLeft
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Blur for whatever sits behind an in-composition overlay.
 *
 * `Modifier.blur` is a no-op below Android 12, so every overlay also dims its
 * background with [overlayScrim] — the panel has to stay readable on API 26.
 */
@Composable
fun rememberOverlayBlur(open: Boolean, radius: Dp = 20.dp): Dp {
    // EffectsMode is observable, so flipping the Settings switch while an overlay
    // is open animates the background back to sharp immediately.
    val enabled = EffectsMode.enabled
    return animateDpAsState(
        targetValue = if (open && enabled) radius else 0.dp,
        animationSpec = tween(240),
        label = "overlayBlur",
    ).value
}

@Composable
fun rememberHazeState(): HazeState = remember { HazeState() }

@Composable
fun Modifier.overlayHazeEffect(
    state: HazeState,
    open: Boolean,
    radius: Dp = 20.dp,
): Modifier {
    val enabled = EffectsMode.enabled
    val anim by animateDpAsState(
        targetValue = if (open && enabled) radius else 0.dp,
        animationSpec = tween(240),
        label = "overlayHazeBlur",
    )
    return if (anim <= 0.dp) {
        this
    } else {
        this.hazeEffect(state) {
            blurRadius = anim
            tints = emptyList()
            noiseFactor = 0f
        }
    }
}

/**
 * Overlay-panel accessibility (0.100.2): in-composition overlays are not
 * windows, so TalkBack could walk past them into the screen behind. Mark the
 * panel as a named traversal group and give it a focus target so opening it
 * moves accessibility focus into the pane. Use with a remembered
 * [FocusRequester] and request focus once the panel is visible.
 */
@Composable
fun rememberPanelFocus(visible: Boolean): FocusRequester {
    val requester = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) {
            // Wait one frame so the panel exists (AnimatedVisibility children
            // compose on the visibility flip) before requesting focus.
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
    }
    return requester
}

fun Modifier.panelAccessibility(title: String, requester: FocusRequester): Modifier =
    this
        .semantics {
            paneTitle = title
            isTraversalGroup = true
        }
        .focusRequester(requester)
        .focusable()

/** The dim layer drawn between blurred content and an overlay panel. */
@Composable
fun overlayScrim(visible: Boolean, dimAlpha: Float = 0.32f): Color =
    animateColorAsState(
        targetValue = if (visible) Color.Black.copy(alpha = dimAlpha) else Color.Transparent,
        animationSpec = tween(220),
        label = "overlayScrim",
    ).value

/**
 * A fixed header that the list scrolls underneath.
 *
 * Pass a [hazeState] to actually frost what is drawn behind it: the scrolling
 * container must then carry `Modifier.hazeSource(state)` so Haze can capture
 * it. Without one — or with blur switched off in Settings — the header falls
 * back to the original flat translucent surface, which is also what API 26–30
 * get when a RenderEffect cannot be created.
 */
@Composable
fun FrostedHeader(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
    hazeState: HazeState? = null,
    /**
     * Swallow taps that land on the header's own surface instead of letting
     * them reach the scrolling content behind it.
     *
     * Off by default because a host may *want* the pass-through — Home wraps
     * its whole header row in its own `clickable`, so every tap is already
     * consumed there. Opt in where the header has dead space above clickable
     * rows: that is Details, where a tap near the `<` / `>` arrows used to open
     * whatever transaction happened to be underneath.
     *
     * Real children are hit-tested first, so the arrows, the month label and
     * any trailing button keep working.
     */
    consumeTaps: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    val blurEnabled = EffectsMode.enabled
    // Non-null only when the caller wired a source *and* the user wants blur:
    // one local so the branch below needs no !!. 
    val haze = hazeState.takeIf { blurEnabled }
    val frosted = modifier
        .fillMaxWidth()
        .clip(shape)
        .then(
            if (consumeTaps) {
                Modifier.pointerInput(Unit) {
                    // An empty tap detector still reports the event as handled,
                    // which is all this needs to do.
                    detectTapGestures { }
                }
            } else {
                Modifier
            }
        )
    Box(
        if (haze != null) {
            frosted.hazeEffect(haze) {
                blurRadius = 28.dp
                // Translucent tint over the blur, so the header keeps the
                // page's own colour instead of turning grey. 0.82 → 0.92
                // (0.91.2): at 0.82, text scrolling under the header blurred
                // unevenly — row amounts frosted but day headers and
                // subtitles ghosted through legibly, reading as a bug
                // ("Fri, 11 Dec" behind "December"). The extra opacity
                // buries that ghosting while keeping the frosted colour;
                // the blur still softens what's behind.
                tints = listOf(HazeTint(surface.copy(alpha = 0.92f)))
                noiseFactor = 0.06f
                // Used when the platform cannot render a RenderEffect.
                fallbackTint = HazeTint(surface.copy(alpha = 0.95f))
            }
        } else {
            frosted.background(surface.copy(alpha = 0.95f))
        }
    ) {
        Column(content = content)
    }
}

/**
 * Month picker, drawn as the same floating card the category picker uses:
 * slide up from the bottom, scrim behind, tap-outside or Back closes it.
 *
 * It deliberately stays a plain overlay (no dialog window, no sheet state) so
 * the tab underneath can stay composed and merely blurred.
 */
@Composable
fun MonthPickerOverlay(
    year: Int,
    month: Int,
    onSelect: (year: Int, month: Int) -> Unit,
    onClose: () -> Unit,
    /**
     * Height of the app's own bottom bar, already including the system
     * navigation-bar inset — i.e. `PaddingValues.calculateBottomPadding()`
     * from the host Scaffold.
     *
     * The overlay fills the Scaffold's content slot, which spans the whole
     * screen *underneath* the bottom bar, so anchoring the card to the bottom
     * without this lands the last month row behind the bar. There is no
     * default on purpose: a new call site must think about it.
     */
    bottomInset: Dp,
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var pickYear by remember { mutableIntStateOf(year) }
    // Deeper than the shared 0.32 (0.91.1): the picker floats over a live
    // list, and at 0.32 the rows behind it read as content "pushed" behind
    // the card rather than a dimmed background. blur() on the tab does the
    // rest; this stops the bleed-through reading as a layout bug.
    val scrim = overlayScrim(visible, dimAlpha = 0.45f)
    val panelFocus = rememberPanelFocus(visible)

    LaunchedEffect(Unit) { visible = true }

    fun close() {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            onClose()
        }
    }

    BackHandler(enabled = true) { close() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Short windows (F11/B-14, 0.104.6): the card is anchored to the
        // bottom; taller than the screen it was clipped at the top with no
        // way to reach the lost rows. Cap it and scroll the grid instead.
        val cardMaxHeight = (maxHeight - bottomInset - 28.dp).coerceAtLeast(120.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { close() },
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = bottomInset + 14.dp,
                ),
            enter = SheetMotion.enter(rememberMotionAllowed()),
                exit = SheetMotion.exit(rememberMotionAllowed()),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = cardMaxHeight).panelAccessibility("Select month", panelFocus),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp,
            ) {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Select month",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { close() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { pickYear-- }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year")
                        }
                        Text(
                            pickYear.toString(),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { pickYear++ }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
                        }
                    }

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 12.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        (1..12).chunked(3).forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                row.forEach { m ->
                                    MonthCell(
                                        label = Month.of(m).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                        active = pickYear == year && m == month,
                                        onClick = {
                                            onSelect(pickYear, m)
                                            close()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                // The last row is always full (12 months / 3), but
                                // keep the grid honest if that ever changes.
                                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact-day sibling of [MonthPickerOverlay] for range endpoints: same shell,
 * month step first, then the day grid slides in (0.92.10).
 */
@Composable
fun DayPickerOverlay(
    date: java.time.LocalDate,
    onSelect: (java.time.LocalDate) -> Unit,
    onClose: () -> Unit,
    bottomInset: Dp,
    /** "yyyy-M" keys with cached rows; empty = everything selectable. */
    selectableMonths: Set<String> = emptySet(),
    /** Tapped an uncached month/day (0.92.10): grayed cells route here. */
    onBlockedMonth: ((Int, Int) -> Unit)? = null,
    /** Within-month filter (Details, 0.94.6): open straight on the day grid of
     *  the one selectable month \u2014 no month step, no month navigation. */
    singleMonth: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    // Two-step (0.92.10): month step first, then the day grid slides in
    // with day 1 as the starting cursor.
    var step by remember { mutableIntStateOf(if (singleMonth) 1 else 0) }
    var displayed by remember { mutableStateOf(date.withDayOfMonth(1)) }
    var cursor by remember { mutableStateOf(date) }
    val scrim = overlayScrim(visible, dimAlpha = 0.45f)
    val motionAllowed = rememberMotionAllowed()
    val panelFocus = rememberPanelFocus(visible)

    LaunchedEffect(Unit) { visible = true }

    fun close() {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            onClose()
        }
    }

    BackHandler(enabled = true) { close() }

    fun isSelectable(d: java.time.LocalDate): Boolean =
        selectableMonths.isEmpty() || "${d.year}-${d.monthValue}" in selectableMonths

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Short windows (F11/B-14, 0.104.6): cap the card to what fits and
        // scroll the grids, so days 21-31 / late months are reachable.
        val cardMaxHeight = (maxHeight - bottomInset - 28.dp).coerceAtLeast(120.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { close() },
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = bottomInset + 14.dp,
                ),
            enter = SheetMotion.enter(rememberMotionAllowed()),
                exit = SheetMotion.exit(rememberMotionAllowed()),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = cardMaxHeight).panelAccessibility(
                    if (step == 0) "Select month" else "Select day",
                    panelFocus,
                ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp,
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (motionAllowed) {
                            val dir = if (targetState == 1) 1 else -1
                            (slideInHorizontally(
                                animationSpec = springDefaultSpatial<androidx.compose.ui.unit.IntOffset>(),
                                initialOffsetX = { dir * it },
                            ) + fadeIn(tween(160))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(180, easing = FastOutLinearInEasing),
                                    targetOffsetX = { -dir * it },
                                ) + fadeOut(tween(140))) using
                                androidx.compose.animation.SizeTransform(clip = false)
                        } else {
                            fadeIn(tween(SheetMotion.GATE_FADE_MS)) togetherWith
                                fadeOut(tween(SheetMotion.GATE_FADE_MS)) using
                                androidx.compose.animation.SizeTransform(clip = false)
                        }
                    },
                    label = "day-picker-step",
                ) { shownStep ->
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (shownStep == 0) "Select month" else "Select day",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { close() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)

                    if (shownStep == 0) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { displayed = displayed.minusYears(1) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year")
                            }
                            Text(
                                displayed.year.toString(),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { displayed = displayed.plusYears(1) }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
                            }
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            (1..12).chunked(3).forEach { row ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    row.forEach { m ->
                                        val cellDate = displayed.withMonth(m)
                                        val selectable = isSelectable(cellDate)
                                        MonthCell(
                                            label = Month.of(m).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                            active = displayed.year == date.year && displayed.monthValue == m,
                                            enabled = selectable,
                                            onClick = {
                                                if (selectable) {
                                                    displayed = displayed.withMonth(m)
                                                    cursor = displayed.withDayOfMonth(1)
                                                    step = 1
                                                } else {
                                                    onBlockedMonth?.invoke(displayed.year, m)
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                                }
                            }
                        }
                    } else {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!singleMonth) {
                                IconButton(onClick = { step = 0 }) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Back to months")
                                }
                            }
                            Text(
                                displayed.format(
                                    java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy"),
                                ),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            if (!singleMonth) {
                                IconButton(onClick = { displayed = displayed.minusMonths(1) }) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                                }
                                IconButton(onClick = { displayed = displayed.plusMonths(1) }) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                                }
                            }
                        }
                        val first = displayed
                        val firstDow = (first.dayOfWeek.value + 6) % 7 // Monday-first columns.
                        val cells = mutableListOf<java.time.LocalDate?>().apply {
                            repeat(firstDow) { add(null) }
                            for (d in 1..first.lengthOfMonth()) add(first.withDayOfMonth(d))
                            while (size % 7 != 0) add(null)
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { label ->
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            cells.chunked(7).forEach { week ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    week.forEach { cell ->
                                        if (cell == null) {
                                            Box(Modifier.weight(1f).height(42.dp))
                                        } else {
                                            val selectable = isSelectable(cell)
                                            MonthCell(
                                                label = cell.dayOfMonth.toString(),
                                                active = cell == cursor,
                                                enabled = selectable,
                                                onClick = {
                                                    if (selectable) {
                                                        onSelect(cell)
                                                        close()
                                                    } else {
                                                        onBlockedMonth?.invoke(cell.year, cell.monthValue)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MonthCell(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Grayed + routed to the blocked handler by callers (0.92.10). */
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (active && enabled) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (active && enabled) MaterialTheme.colorScheme.onPrimary
        else if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLargeEmphasized,
            )
        }
    }
}
