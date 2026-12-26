package io.github.osamaxz0.ezbooknative.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.abs
import io.github.osamaxz0.ezbooknative.ui.ezFeedback
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronLeft
import io.github.osamaxz0.ezbooknative.ui.icons.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.CancellationException
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.AmountMotion
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.ui.components.AmountText
import io.github.osamaxz0.ezbooknative.ui.components.RollingAmount
import io.github.osamaxz0.ezbooknative.ui.components.AmountText
import io.github.osamaxz0.ezbooknative.ui.components.EmptyState
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.currencySuffix
import io.github.osamaxz0.ezbooknative.ui.components.FrostedHeader
import io.github.osamaxz0.ezbooknative.ui.components.MonthHeader
import io.github.osamaxz0.ezbooknative.ui.components.DayPickerOverlay
import io.github.osamaxz0.ezbooknative.ui.components.MonthPickerOverlay
import io.github.osamaxz0.ezbooknative.ui.components.RefreshBox
import io.github.osamaxz0.ezbooknative.ui.components.rememberPullFlingBehavior
import io.github.osamaxz0.ezbooknative.ui.components.RefreshOutcome
import io.github.osamaxz0.ezbooknative.ui.components.RefreshResult
import io.github.osamaxz0.ezbooknative.ui.components.rememberHazeState
import io.github.osamaxz0.ezbooknative.ui.components.rememberOverlayBlur
import io.github.osamaxz0.ezbooknative.ui.components.parseCategoryColor
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.components.EzSegmentedTabs
import io.github.osamaxz0.ezbooknative.ui.components.InfoChip
import io.github.osamaxz0.ezbooknative.ui.components.NetSummaryCard
import io.github.osamaxz0.ezbooknative.ui.components.parseServerColor
import io.github.osamaxz0.ezbooknative.ui.components.rangeCoverageText
import io.github.osamaxz0.ezbooknative.ui.components.spanLabelText
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import androidx.compose.foundation.layout.FlowRow
import io.github.osamaxz0.ezbooknative.data.DrillRequest
import io.github.osamaxz0.ezbooknative.data.multiCategorySideType
import io.github.osamaxz0.ezbooknative.ui.components.StaleChip
import io.github.osamaxz0.ezbooknative.ui.components.staleChipVisible
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset

data class StatSlice(
    val key: String,
    val name: String,
    val total: Long,
    val color: Color,
    val iconId: String? = null,
    val iconType: Int = 0,
    val iconUrl: String? = null,
    /** Resolved currency of this slice's rows ("" = ledger fallback). */
    val currency: String = "",
)

private val Palette = listOf(
    Color(0xFFC2703A),
    Color(0xFF3D7E72),
    Color(0xFF8E5BA6),
    Color(0xFFC0554D),
    Color(0xFF4F79B8),
    Color(0xFFB08A2E),
    Color(0xFF6E8B4A),
    Color(0xFF9C6B57),
)

@Composable
fun StatisticsScreen(
    repo: LedgerRepo,
    pad: PaddingValues,
    reloadToken: Int = 0,
    /** Startup-sync progress from AppRoot (0.90.22) — shown in the chip slot. */
    startupSyncText: String? = null,
    /** Offline-queue line from AppRoot (0.92.21) — same chip slot. */
    queueText: String? = null,
    queueFailed: Boolean = false,
    /** True while this tab's month picker is up — AppRoot owns the blur layer. */
    overlayOpen: Boolean = false,
    onOverlayOpen: (Boolean) -> Unit = {},
    onMonthClick: ((Int, Int, (Int, Int) -> Unit) -> Unit)? = null,
    /** In-app banner for a refresh that failed — same host as save/delete. */
    onNotice: (NoticeInfo) -> Unit = {},
    /** Range row tap (0.92.0): AppRoot lands Details on the drilldown. */
    onDrill: (DrillRequest) -> Unit = {},
) {
    // Saveable (0.92.14): retained across tab switches via the holder,
    // like the Range state below — plain remember reset the month on
    // every return (bughunt #4).
    var year by rememberSaveable { mutableIntStateOf(LocalDate.now().year) }
    var month by rememberSaveable { mutableIntStateOf(LocalDate.now().monthValue) }
    // Directional month transition (0.90.42): sign of the absolute month
    // index change, set by stepTo() BEFORE the month mutates (Dec -> Jan is
    // forward; picker jumps follow the target's position).
    var navDir by remember { mutableIntStateOf(0) }
    fun stepTo(y: Int, m: Int) {
        AmountMotion.expectChange()
        val from = year * 12 + month
        val to = y * 12 + m
        navDir = when {
            to > from -> 1
            to < from -> -1
            else -> 0
        }
        year = y
        month = m
    }
    var txs by remember { mutableStateOf(repo.monthOrDisk(year, month) ?: emptyList()) }
    var loading by remember { mutableStateOf(repo.monthOrDisk(year, month) == null) }
    // Phase 2 — live mirror read: see TransactionsScreen. The loader below
    // still refreshes from the network; this collector makes any mirror write
    // (including one performed by another screen) visible here.
    val monthStream = remember(repo, year, month) { repo.monthFlow(year, month) }
    LaunchedEffect(monthStream) { monthStream.collect { txs = it } }
    // Painted from disk while the refresh is in flight, or after it failed.
    var showingCache by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var incomeMode by rememberSaveable { mutableStateOf(false) }
    // Category ids the user unchecked in the filter dialog. Kept across months
    // on purpose so the same view persists while browsing.
    var hidden by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Pressable donut selection (0.90.35): tapping a slice (or its list row)
    // pops it out and swaps the centre to that category; tapping the same
    // slice or the centre returns to the grand total.
    var selectedKey by remember { mutableStateOf<String?>(null) }
    // Screen-owned so scrolling the donut off-screen doesn't replay its
    // entrance (0.90.39): the list item disposes, this doesn't.
    val donutMemory = remember { RingMemory() }
    var showCatFilter by remember { mutableStateOf(false) }
    var monthPicker by remember { mutableStateOf(false) }
    // Range mode (phase 3, 0.91.4): totals over a picked month span instead
    // of the donut. Defaults to the whole cached span so first open answers
    // "all time on this device" without touching pickers.
    var rangeMode by rememberSaveable { mutableStateOf(false) }
    // Remembered across the session and process death (0.91.8): epoch-day
    // longs, rehydrated to month starts. First open still defaults to the
    // cached span via the effect below when nothing was ever picked.
    var rangeFromDay by rememberSaveable { mutableLongStateOf(0L) }
    var rangeToDay by rememberSaveable { mutableLongStateOf(0L) }
    // Seeded synchronously from the saveable days (0.92.7): the first
    // composition already holds the remembered span, so no restore effect
    // races the save effect (0.92.6's gate lost that race — saveable
    // `rangeRestored` was already true on return while from/to still held
    // this-month defaults).
    var rangeFrom by remember {
        mutableStateOf(
            if (rangeFromDay > 0L) LocalDate.ofEpochDay(rangeFromDay)
            else LocalDate.now().withDayOfMonth(1),
        )
    }
    var rangeTo by remember {
        mutableStateOf(
            if (rangeToDay > 0L) LocalDate.ofEpochDay(rangeToDay)
            else LocalDate.now().withDayOfMonth(1),
        )
    }
    // Foolproof span (0.92.1): an inverted pair swaps to a month-aligned
    // valid span instead of querying an empty BETWEEN. Called by the
    // preset, the picker clamps, and the save effect (covers restored
    // inverted saves from the lexicographic-sort bug).
    fun normalizeRange() {
        if (rangeTo.isBefore(rangeFrom)) {
            val a = rangeFrom
            val b = rangeTo
            rangeFrom = b.withDayOfMonth(1)
            rangeTo = a.withDayOfMonth(a.lengthOfMonth())
        }
    }
    // (No restore effect: seeding above reads the saveable days directly.)
    // Which endpoint the open picker is editing: 0 = from, 1 = to.
    var rangePickTarget by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) {
        val cached = repo.cachedMonthKeys()
        if (cached.isNotEmpty()) {
            val parse = { ym: String ->
                val p = ym.split("-")
                runCatching { LocalDate.of(p[0].toInt(), p[1].toInt(), 1) }.getOrNull()
            }
            // Only when nothing was ever picked (remembered days are 0):
            // first open defaults to the cached span.
            if (rangeFromDay == 0L) parse(cached.first())?.let { rangeFrom = it }
            if (rangeToDay == 0L) parse(cached.last())?.let { rangeTo = it.withDayOfMonth(it.lengthOfMonth()) }
        }
        if (rangeTo.isBefore(rangeFrom)) rangeTo = rangeFrom
    }
    LaunchedEffect(rangeFrom, rangeTo) {
        if (rangeTo.isBefore(rangeFrom)) {
            normalizeRange()
            return@LaunchedEffect // re-runs with the valid pair, then saves
        }
        rangeFromDay = rangeFrom.toEpochDay()
        rangeToDay = rangeTo.toEpochDay()
    }
    val rangeFromSec = rangeFrom.atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond()
    // rangeTo is the last INCLUDED day (0.92.0 presets are day-precise;
    // the month picker stores the picked month's last day).
    val rangeToSec = rangeTo.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond() - 1
    val cachedKeys = remember(repo, reloadToken) { repo.cachedMonthKeys() }
    fun applyRangePreset(preset: Int) {
        AmountMotion.expectChange()
        val today = LocalDate.now()
        when (preset) {
            0 -> {
                fun parse(ym: String?): LocalDate? {
                    if (ym == null) return null
                    val p = ym.split("-")
                    return runCatching { LocalDate.of(p[0].toInt(), p[1].toInt(), 1) }.getOrNull()
                }
                parse(cachedKeys.firstOrNull())?.let { rangeFrom = it }
                parse(cachedKeys.lastOrNull())?.let { rangeTo = it.withDayOfMonth(it.lengthOfMonth()) }
            }
            1 -> { rangeFrom = today.minusDays(29); rangeTo = today }
            2 -> {
                rangeFrom = today.withDayOfMonth(1).minusMonths(2)
                rangeTo = today.withDayOfMonth(today.lengthOfMonth())
            }
        }
        normalizeRange()
    }
    // Range view state owned by the screen, not RangePage (0.92.9): the
    // body's AnimatedContent disposes RangePage when leaving Range, and
    // its inner saveables did not restore on return (By-category flipped
    // back to By-account) even with the tab holder — screen-level state
    // survives because StatisticsScreen itself is never disposed in-tab.
    var rangeByCategory by rememberSaveable { mutableStateOf(false) }
    var rangeSideFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    var rangeTotals by remember { mutableStateOf<List<io.github.osamaxz0.ezbooknative.data.db.RangeTotalsRow>?>(null) }
    var rangeAccounts by remember { mutableStateOf<List<io.github.osamaxz0.ezbooknative.data.db.RangeAccountRow>>(emptyList()) }
    var rangeCategories by remember { mutableStateOf<List<io.github.osamaxz0.ezbooknative.data.db.RangeCategoryRow>>(emptyList()) }
    var rangeTransfers by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var rangeCoverage by remember { mutableStateOf<io.github.osamaxz0.ezbooknative.data.RangeCoverage?>(null) }
    LaunchedEffect(rangeMode, rangeFromSec, rangeToSec, reloadToken) {
        if (!rangeMode) return@LaunchedEffect
        try {
            rangeTotals = repo.rangeTotalsFlow(rangeFromSec, rangeToSec).first()
            rangeAccounts = repo.rangeByAccountFlow(rangeFromSec, rangeToSec).first()
            rangeCategories = repo.rangeByCategoryFlow(rangeFromSec, rangeToSec).first()
            rangeTransfers = repo.rangeTransfersFlow(rangeFromSec, rangeToSec).first()
                .mapNotNull { r -> r.accountName?.let { it to r.transferMinor } }.toMap()
            rangeCoverage = repo.rangeCoverage(rangeFromSec, rangeToSec)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            rangeTotals = null
            rangeAccounts = emptyList()
            rangeCategories = emptyList()
            rangeTransfers = emptyMap()
            rangeCoverage = null
        }
    }
    val blur = rememberOverlayBlur(monthPicker, radius = 20.dp)
    // Blur follows AppRoot's hoisted picker.
    LaunchedEffect(monthPicker) { onOverlayOpen(monthPicker) }

    val scope = rememberCoroutineScope()
    val refreshState = rememberPullToRefreshState()

    LaunchedEffect(repo, year, month, reloadToken) {
        // Paint the cached month first (if any) and only then refresh behind it.
        val cached = repo.monthOrDisk(year, month)
        if (cached != null) txs = cached
        loading = txs.isEmpty()
        showingCache = repo.hasCachedMonth(year, month)
        error = null
        try {
            txs = repo.month(year, month)
            if (repo.monthIsStale(year, month)) {
                runCatching { repo.month(year, month, force = true) }.getOrNull()?.let { txs = it }
            }
            // Read AFTER the stale refetch (0.90.46) — same hole as Details:
            // a refetch-only failure left `error` null and the chip silent
            // over stale data.
            error = repo.lastError
        } catch (e: Throwable) {
            // Same rule as Details: a cancelled load is control flow, not an
            // error to paint on screen.
            if (e is CancellationException) throw e
            error = FriendlyError.of(e)
        } finally {
            loading = false
            if (error == null) showingCache = false
        }
    }

    val dp = repo.decimalPlace
    val wanted = if (incomeMode) Tx.TYPE_INCOME else Tx.TYPE_EXPENSE
    // Account-id → currency join (full multi-currency) for the slice
    // grouping below; resolution falls back to the ledger code.
    val accountCurrencies = remember(repo, reloadToken) {
        repo.cachedAccounts().orEmpty().associate { it.id to it.currency }
    }
    val allSlices = remember(txs, incomeMode, accountCurrencies, repo.currency) {
        val wantedTxs = txs.filter { it.type == wanted }
        // Group by (currency, category): minor units of different
        // currencies never sum into one slice. Single-currency input
        // keeps the exact old keys/names/totals (one group per category,
        // no currency suffix anywhere).
        val currencies = wantedTxs
            .map { it.effectiveSourceCurrency(accountCurrencies, repo.currency) }
            .distinct()
        val multiCurrency = currencies.size > 1
        val byCategory = wantedTxs
            .groupBy { tx ->
                tx.effectiveSourceCurrency(accountCurrencies, repo.currency) to
                    (tx.categoryId ?: 0L)
            }
            .map { entry ->
                val currency = entry.key.first
                val categoryId = entry.key.second
                val list = entry.value
                val first = list.first()
                val baseName = first.categoryName ?: "Uncategorised"
                StatSlice(
                    key = if (multiCurrency) "$currency|$categoryId" else categoryId.toString(),
                    name = if (multiCurrency && currency.isNotBlank()) "$baseName · $currency" else baseName,
                    total = list.sumOf { it.sourceAmount },
                    color = parseCategoryColor(first.categoryColor) ?: Color.Unspecified,
                    iconId = first.categoryIconId,
                    iconType = first.categoryIconType,
                    iconUrl = first.categoryIconUrl,
                    currency = currency,
                )
            }
            .filter { it.total > 0 }
            .sortedByDescending { it.total }

        var colorIndex = 0
        assignColors(byCategory, colorIndex = { colorIndex++ })
    }
    // True when the month's wanted rows span currencies: the donut centre
    // then has no single honest grand total, and fractions are per-currency.
    val slicesMultiCurrency = remember(allSlices) {
        allSlices.map { it.currency }.distinct().size > 1
    }
    // Colours are assigned before filtering, so hiding a category never repaints
    // the ones that stay visible.
    val slices = remember(allSlices, hidden) { allSlices.filter { it.key !in hidden } }
    val total = slices.sumOf { it.total }

    // Selection follows the data: a hidden/absent slice clears it.
    LaunchedEffect(slices) {
        if (selectedKey != null && slices.none { it.key == selectedKey }) selectedKey = null
    }
    val selectedSlice = slices.firstOrNull { it.key == selectedKey }
    val effectsOn = rememberMotionAllowed()
    val spatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val spatialSize = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val haptics = LocalHapticFeedback.current

    // Haze state for the frosted header: the list below is the *source*, the
    // header draws the effect (see FrostedHeader).
    val headerHaze = rememberHazeState()
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .blur(blur)
                // Bottom only: the frosted header deliberately runs under the
                // status bar, so the Scaffold's top inset is not applied here.
                // Horizontal insets are still honoured (cutout / gesture bars
                // in landscape); they are zero in portrait.
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                )
                .padding(bottom = pad.calculateBottomPadding()),
        ) {
            // Pull-to-refresh wraps content
            RefreshBox(
                state = refreshState,
                modifier = Modifier.fillMaxSize(),
                indicatorTopPadding = headerHeight + 8.dp,
                onRefresh = {
                    var failure: String? = null
                    var changed = false
                    var monthDetail = ""
                    try {
                        val result = repo.monthWithChange(year, month, force = true)
                        txs = result.list
                        error = repo.lastError
                        changed = result.changed
                        monthDetail = result.detail
                        failure = error
                    } catch (e: Throwable) {
                        if (e is CancellationException) throw e
                        error = FriendlyError.of(e)
                        failure = error
                    }
                    when {
                        failure != null -> RefreshResult(RefreshOutcome.Failed, failure)
                        changed -> RefreshResult(RefreshOutcome.Changed, monthDetail)
                        else -> RefreshResult(RefreshOutcome.Nothing)
                    }
                },
                onNotice = onNotice,
            ) {
                // Blur the whole scrolling area (list + header reads through
                // the frosting) so the picker sits over real blur, like 0.12.
                Box(Modifier.fillMaxSize()) {
                    // One transition owner for the whole body (0.91.9): the
                    // loading spinner, Range page and month page are
                    // AnimatedContent states, so entering AND leaving Range
                    // slides both pages — the old if/else unmounted the
                    // month page instantly (a teleport). Into Range from the
                    // right; back out to the left.
                    val statsPage = when {
                        loading && txs.isEmpty() -> 0
                        rangeMode -> 1
                        else -> 2
                    }
                    AnimatedContent(
                        targetState = statsPage,
                        transitionSpec = {
                            if (!effectsOn || initialState == 0 || targetState == 0) {
                                (fadeIn(tween(200)) togetherWith fadeOut(tween(200))) using
                                    SizeTransform(clip = false) { _, _ -> tween(200) }
                            } else {
                                val dir = if (targetState == 1) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = spatialOffset,
                                    initialOffsetX = { dir * it },
                                ) + fadeIn(tween(160))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = spatialOffset,
                                        targetOffsetX = { -dir * (it / 4) },
                                    ) + fadeOut(tween(140))) using
                                    SizeTransform(clip = false) { _, _ ->
                                        spatialSize
                                    }
                            }
                        },
                        label = "stats-page",
                    ) { page ->
                    when (page) {
                        0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        1 -> RangePage(
                            totals = rangeTotals,
                            accounts = rangeAccounts,
                            categories = rangeCategories,
                            coverage = rangeCoverage,
                            transfers = rangeTransfers,
                            fromSec = rangeFromSec,
                            toSec = rangeToSec,
                            onDrill = onDrill,
                            byCategory = rangeByCategory,
                            onByCategoryChange = { rangeByCategory = it },
                            sideFilter = rangeSideFilter,
                            onSideFilterChange = { rangeSideFilter = it },
                            accountIcons = remember(repo, reloadToken) {
                                repo.cachedAccounts().orEmpty().associateBy { it.name }
                            },
                            decimalPlace = dp,
                            currency = repo.currency,
                            motionScope = repo.motionScope,
                            headerHaze = headerHaze,
                            headerHeight = headerHeight,
                        )
                        else -> {
                      // Directional month transition (0.90.42): list slides by
                      // navDir; each page snapshots its data at entry so the
                      // exiting page doesn't repaint mid-slide.
                      val monthIndex = year * 12 + month
                      AnimatedContent(
                        targetState = monthIndex,
                        transitionSpec = {
                            if (!effectsOn || navDir == 0) {
                                (fadeIn(tween(200)) togetherWith fadeOut(tween(200))) using
                                    SizeTransform(clip = false) { _, _ -> tween(200) }
                            } else {
                                val d = navDir
                                (slideInHorizontally(
                                    animationSpec = spatialOffset,
                                    initialOffsetX = { it * d },
                                ) + fadeIn(tween(160))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = spatialOffset,
                                        targetOffsetX = { -it * d },
                                    ) + fadeOut(tween(140))) using
                                    SizeTransform(clip = false) { _, _ ->
                                        spatialSize
                                    }
                            }
                        },
                        label = "stats-month",
                      ) { pageIndex ->
                        // Live reads (see Details note, 0.90.42): snapshots at
                        // entry froze the entering page on the old month.
                        val pageSlices = slices
                        val pageTotal = total
                        val pageShowingCache = showingCache
                        val pageLoading = loading
                        val pageError = error
                        LazyColumn(
                            flingBehavior = rememberPullFlingBehavior(),
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(headerHaze),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                // 14 rather than 10: measured at 10 the line sat
                                // 15 dp under the switcher's edge; the header's own
                                // spacer is 4 dp, so this lands the top gap at
                                // ~19 dp, matching the donut side.
                                top = headerHeight + 10.dp,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Gate the slot on whether the chip will actually
                            // draw a line, not on `showingCache`. On tab entry
                            // the month comes from disk, so `showingCache` is
                            // true while `loading` is false and no error has
                            // arrived — the chip drew nothing but its `item`
                            // still reserved a row, which is the "small gap
                            // under the toggle" that collapsed by itself about
                            // 300 ms later when the fetch landed.
                            // StaleChip merged into the donut item (0.90.7): the item
                            // is always composed, so the chip can expand/shrink
                            // smoothly instead of inserting/removing a LazyColumn
                            // row — no spacing jump on removal, and no
                            // always-present zero-height item leaving a phantom
                            // gap when hidden (the 0.87.1 bug at this very slot).
                            item {
                                Column {
                                    AnimatedVisibility(
                                        visible = startupSyncText != null || queueText != null || staleChipVisible(pageShowingCache, pageLoading, pageError) || pageError != null,
                                        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                        exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
                                    ) {
                                        Column {
                                            if (startupSyncText != null || queueText != null || staleChipVisible(pageShowingCache, pageLoading, pageError)) {
                                                StaleChip(
                                                    showingCache = true,
                                                    refreshing = pageLoading || startupSyncText != null || (queueText != null && !queueFailed),
                                                    error = if (startupSyncText != null || (queueText != null && !queueFailed)) null else if (queueFailed) queueText else pageError,
                                                    refreshingText = startupSyncText ?: queueText ?: "Syncing\u2026",
                                                )
                                            } else {
                                                pageError?.let { message ->
                                                    Text(
                                                        message,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(14.dp))
                                        }
                                    }
                                    // No currency yet means no scale: show the donut
                                    // without a figure rather than a guessed one that
                                    // swaps a frame later.
                                EzCard {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            // Swipe anywhere on the chart card to
                                            // step through categories; small ones
                                            // are hard to hit by tapping. Vertical
                                            // drags still scroll the list.
                                            .pointerInput(slices) {
                                                val stride = 32.dp.toPx()
                                                var travelled = 0f
                                                detectHorizontalDragGestures(
                                                    onDragStart = { travelled = 0f },
                                                ) { change, amount ->
                                                    change.consume()
                                                    travelled += amount
                                                    while (abs(travelled) >= stride) {
                                                        // Leftwards is next, like a carousel.
                                                        val delta = if (travelled < 0f) 1 else -1
                                                        travelled += delta * stride
                                                        val next = DonutMath.step(
                                                            count = slices.size,
                                                            current = slices.indexOfFirst { it.key == selectedKey },
                                                            delta = delta,
                                                        )
                                                        slices.getOrNull(next)?.let {
                                                            if (it.key != selectedKey) {
                                                                selectedKey = it.key
                                                                haptics.ezFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .padding(vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Donut(
                                                slices = pageSlices,
                                                selectedKey = selectedKey,
                                                animate = effectsOn,
                                                memory = donutMemory,
                                                onSliceTap = { key ->
                                                    selectedKey = if (selectedKey == key) null else key
                                                },
                                                modifier = Modifier.size(190.dp).semantics {
                                                    contentDescription =
                                                        if (pageSlices.isEmpty()) {
                                                            "Category chart. No data."
                                                        } else {
                                                            "Category chart. " +
                                                                (selectedSlice?.let { "Showing ${it.name}." } ?: "Showing total.") +
                                                                " Select a category in the list below to highlight it."
                                                        }
                                                },
                                            )
                                            // Centre: the tapped slice's name +
                                            // total, or the grand total. Counts
                                            // up on entrance and rolls between
                                            // the two (the odometer, own keys).
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClickLabel = "Show total",
                                                ) { selectedKey = null },
                                            ) {
                                                Crossfade(
                                                    targetState = selectedSlice?.name
                                                        ?: if (incomeMode) "Income" else "Expenses",
                                                    animationSpec = if (effectsOn) tween(180) else snap(),
                                                    label = "donut-title",
                                                ) { title ->
                                                    Text(
                                                        title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        // Shrink before breaking a
                                                        // word (F13): at font 2.0
                                                        // "Expenses" split into
                                                        // "Expense"/"s".
                                                        autoSize = TextAutoSize.StepBased(8.sp, 12.sp),
                                                        // Narrower than the hole, so a long
                                                        // name never runs onto the ring.
                                                        modifier = Modifier.widthIn(max = 108.dp),
                                                    )
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                // Multi-currency with nothing selected has no
                                                // single grand total to roll to — say so
                                                // instead of summing unlike minor units.
                                                // A selected slice (or the single-currency
                                                // month) draws at its own scale/code.
                                                if (slicesMultiCurrency && selectedSlice == null) {
                                                    Text(
                                                        "Multiple currencies",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        // Inside the hole (F13):
                                                        // it spilled across the
                                                        // ring at large fonts.
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        autoSize = TextAutoSize.StepBased(8.sp, 12.sp),
                                                        modifier = Modifier.widthIn(max = 112.dp),
                                                    )
                                                } else {
                                                    val centreCode = selectedSlice?.currency
                                                        ?.takeIf { it.isNotBlank() } ?: repo.currency
                                                    val centreScale = centreCode
                                                        ?.let { Money.decimalPlaceOrNull(it) } ?: dp
                                                    centreScale?.let { scale ->
                                                        RollingAmount(
                                                            minor = selectedSlice?.total ?: pageTotal,
                                                            decimalPlace = scale,
                                                            motionKey = "stats|${repo.motionScope}|$year-$month|$incomeMode|${selectedKey ?: "total"}",
                                                            ready = !loading,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            modifier = Modifier.padding(horizontal = 24.dp),
                                                            rollOnKeyChange = true,
                                                        )
                                                        centreCode?.let { code ->
                                                            Text(
                                                                code,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                            // Range entry (0.91.7): a quiet link under the donut
                            // instead of a second segmented switcher in the
                            // header — Range is a page, not a mode.
                            item {
                                EzCard(
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClickLabel = "Range totals",
                                    ) { rangeMode = true },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Range totals",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "All cached months \u2192",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            if (pageSlices.isEmpty()) {
                                item {
                                    EzCard {
                                        if (allSlices.isNotEmpty()) {
                                            EmptyState(
                                                title = "All categories hidden",
                                                message = "Turn a category back on in the filter.",
                                            )
                                        } else {
                                            EmptyState(
                                                title = if (incomeMode) "No income this month" else "No expenses this month",
                                                message = "Pick another month, or add a transaction.",
                                            )
                                        }
                                    }
                                }
                            }

                            // Selection filters the list too (0.90.36): with a
                            // slice picked, only its row stays; clearing the
                            // selection (tap again / centre) restores all.
                            val listedSlices = if (selectedKey != null) {
                                pageSlices.filter { it.key == selectedKey }
                            } else {
                                pageSlices
                            }
                            items(listedSlices, key = { it.key }) { slice ->
                                // Share of its own currency's total when the
                                // month spans currencies; of the grand total
                                // otherwise (unchanged single-currency path).
                                val fractionBase = if (slicesMultiCurrency) {
                                    pageSlices.filter { it.currency == slice.currency }.sumOf { it.total }
                                } else {
                                    pageTotal
                                }
                                val fraction = if (fractionBase > 0) slice.total.toFloat() / fractionBase.toFloat() else 0f
                                val isSelected = selectedKey == slice.key
                                EzCard(
                                    // indication = null (0.91.11): same fix as the
                                    // donut centre (0.90.39) — the default
                                    // indication painted a tinted rectangle on
                                    // accessibility focus over every row.
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClickLabel = if (isSelected) "Show total" else "Highlight ${slice.name}",
                                    ) { selectedKey = if (isSelected) null else slice.key },
                                ) {
                                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                modifier = Modifier.size(34.dp),
                                                shape = CircleShape,
                                                color = slice.color.copy(alpha = 0.14f),
                                            ) {
                                                ServerIcon(
                                                    iconId = slice.iconId,
                                                    iconType = slice.iconType,
                                                    customUrl = slice.iconUrl,
                                                    kind = ServerIconKind.Category,
                                                    tint = slice.color,
                                                    modifier = Modifier.fillMaxSize().padding(7.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                slice.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                percentText(fraction),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            progress = { fraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp),
                                            color = slice.color,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        // Slice's own scale/code when known; the
                                        // ledger pair remains the fallback.
                                        val sliceScale = slice.currency.takeIf { it.isNotBlank() }
                                            ?.let { Money.decimalPlaceOrNull(it) } ?: dp
                                        sliceScale?.let { scale ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                AmountText(
                                                    minor = slice.total,
                                                    decimalPlace = scale,
                                                    suffix = currencySuffix(slice.currency.ifBlank { repo.currency }),
                                                    style = MaterialTheme.typography.bodyMedium,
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

                    FrostedHeader(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
                        hazeState = headerHaze,
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            AnimatedContent(
                                targetState = rangeMode,
                                transitionSpec = {
                                    if (!effectsOn) {
                                        (fadeIn(tween(200)) togetherWith fadeOut(tween(200))) using
                                            SizeTransform(clip = false) { _, _ -> tween(200) }
                                    } else {
                                        val d = if (targetState) 1 else -1
                                        (fadeIn(tween(160)) + slideInVertically(
                                            animationSpec = spatialOffset,
                                        ) { d * it / 3 }) togetherWith
                                            (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -d * it / 3 }) using
                                            SizeTransform(clip = false) { _, _ ->
                                                spatialSize
                                            }
                                    }
                                },
                                label = "stats-header-top",
                            ) { inRange ->
                            if (inRange) {
                                // Range owns the header (0.91.8): back chevron +
                                // title in place of MonthHeader, so opening
                                // Range reads as one full-screen page, not a
                                // list swap under a month header.
                                Row(
                                    Modifier.fillMaxWidth().statusBarsPadding()
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { rangeMode = false }) {
                                        Icon(
                                            androidx.compose.material.icons.Icons.Rounded.ChevronLeft,
                                            contentDescription = "Back to month",
                                        )
                                    }
                                    Text(
                                        "Range totals",
                                        style = MaterialTheme.typography.titleMediumEmphasized,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            } else {
                            // Header: shared with Details, so both tabs line up exactly.
                            MonthHeader(
                                modifier = Modifier.statusBarsPadding(),
                                year = year,
                                month = month,
                                onPrev = { if (month == 1) stepTo(year - 1, 12) else stepTo(year, month - 1) },
                                onNext = { if (month == 12) stepTo(year + 1, 1) else stepTo(year, month + 1) },
                                onMonthClick = { monthPicker = true },
                                trailing = {
                                    IconButton(onClick = { showCatFilter = true }) {
                                        Icon(
                                            Icons.Rounded.FilterList,
                                            contentDescription = "Filter categories",
                                            tint = if (hidden.isNotEmpty()) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                            }
                            }
                            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                                // One switcher only (0.91.7): Range is its own
                                // page now (entered from the "Range totals" link
                                // under the donut), not a header mode — two
                                // stacked segmented rows read as one crammed
                                // block of four options.
                                if (!rangeMode) {
                                    // Same switcher as Details and Manage.
                                    EzSegmentedTabs(
                                        labels = listOf("Expenses", "Income"),
                                        selectedIndex = if (incomeMode) 1 else 0,
                                        onSelect = { incomeMode = it == 1 },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    RangeEndpoints(
                                        from = rangeFrom,
                                        to = rangeTo,
                                        onPick = { target ->
                                            rangePickTarget = target
                                            monthPicker = true
                                        },
                                        onPreset = { applyRangePreset(it) },
                                    )
                                }
                                // Deliberately small: the banner's own inset is the
                                // gap here. Reserving a spacer inside the header
                                // made the band under the switcher read as part of
                                // the header rather than as air around the line.
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }

        if (monthPicker) {
        if (rangeMode) {
            // Exact-day endpoint picker (0.92.8): from/to clamp each other so
            // the span can never invert.
            DayPickerOverlay(
                date = if (rangePickTarget == 0) rangeFrom else rangeTo,
                selectableMonths = cachedKeys.toSet(),
                onBlockedMonth = { y, m ->
                    val label = LocalDate.of(y, m, 1)
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy"))
                    onNotice(
                        NoticeInfo(
                            title = "Not downloaded yet",
                            detail = "$label isn't on this device — open it in Details first to include it here.",
                            positive = false,
                        ),
                    )
                },
                onSelect = { picked ->
                    AmountMotion.expectChange()
                    if (rangePickTarget == 0) {
                        rangeFrom = picked
                        if (rangeTo.isBefore(picked)) rangeTo = picked
                    } else {
                        rangeTo = picked
                        if (rangeFrom.isAfter(picked)) rangeFrom = picked
                    }
                },
                onClose = { monthPicker = false },
                bottomInset = pad.calculateBottomPadding(),
            )
        } else {
            MonthPickerOverlay(
                year = year,
                month = month,
                onSelect = { y, m -> stepTo(y, m) },
                onClose = { monthPicker = false },
                bottomInset = pad.calculateBottomPadding(),
            )
        }
    }

    if (showCatFilter) {
            CategoryFilterDialog(
                slices = allSlices,
                hidden = hidden,
                onToggle = { key ->
                    hidden = if (key in hidden) hidden - key else hidden + key
                },
                onShowAll = { hidden = emptySet() },
                onDismiss = { showCatFilter = false },
            )
        }
    }

    // Month picker is rendered by AppRoot outside the blur source.
}

/**
 * Share-of-total label (0.92.15, bughunt #15): one decimal place,
 * trailing ".0" trimmed ("20.4%", "20%", "0.8%"). Truncation (the old
 * `(fraction * 100).toInt()`) read 8.87% as 8% and 0.76% as 0%.
 */
private fun percentText(fraction: Float): String =
    String.format(java.util.Locale.US, "%.1f", fraction * 100f).removeSuffix(".0") + "%"

/**
 * Two-step map so categories without a server colour still get a distinct
 * palette entry, and categories with one keep it.
 */
private fun assignColors(
    items: List<StatSlice>,
    colorIndex: () -> Int,
): List<StatSlice> = items.map { slice ->
    if (slice.color == Color.Unspecified) slice.copy(color = Palette[colorIndex() % Palette.size]) else slice
}

/**
 * Category checklist for the donut and the list under it. Toggling is instant;
 * "Show all" clears whatever is hidden.
 */
@Composable
private fun CategoryFilterDialog(
    slices: List<StatSlice>,
    hidden: Set<String>,
    onToggle: (String) -> Unit,
    onShowAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Categories") },
        text = {
            if (slices.isEmpty()) {
                Text(
                    "Nothing to filter for this month.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Column(
                    Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    slices.forEach { slice ->
                        // One toggle owner for the whole row (polish wave):
                        // previously the row AND the checkbox both handled
                        // the same tap (double-toggle risk on the checkbox
                        // itself), on a sub-48dp target.
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = slice.key !in hidden,
                                    role = Role.Checkbox,
                                ) { onToggle(slice.key) }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = slice.key !in hidden,
                                onCheckedChange = null,
                            )
                            Surface(
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape,
                                color = slice.color.copy(alpha = 0.14f),
                            ) {
                                ServerIcon(
                                    iconId = slice.iconId,
                                    iconType = slice.iconType,
                                    customUrl = slice.iconUrl,
                                    kind = ServerIconKind.Category,
                                    tint = slice.color,
                                    modifier = Modifier.fillMaxSize().padding(5.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                slice.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            if (hidden.isNotEmpty()) {
                TextButton(onClick = onShowAll) { Text("Show all") }
            }
        },
    )
}

/**
 * From/To endpoint chips for Range mode (0.91.4). Tap either to open the
 * month picker on that endpoint; the picker clamps so from ≤ to always.
 */
@Composable
private fun RangeEndpoints(
    from: LocalDate,
    to: LocalDate,
    onPick: (Int) -> Unit,
    onPreset: (Int) -> Unit,
) {
    val fmtMonth = java.time.format.DateTimeFormatter.ofPattern("MMM yyyy")
    val fmtDay = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
    // Endpoints always show the exact day (0.92.10).
    fun spanLabel(d: LocalDate): String = d.format(fmtDay)
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RangeEndpointChip(
                label = "From",
                value = spanLabel(from),
                onClick = { onPick(0) },
                modifier = Modifier.weight(1f),
            )
            RangeEndpointChip(
                label = "To",
                value = spanLabel(to),
                onClick = { onPick(1) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        // Span presets (0.92.0): the common asks without the picker dance.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "30 days", "3 months").forEachIndexed { i, label ->
                FilterChip(
                    selected = false,
                    onClick = { onPreset(i) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }
    }
}

@Composable
private fun RangeEndpointChip(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Range totals page (0.91.4, redesigned 0.91.7/8): back row, coverage chip,
 * the shared [NetSummaryCard] (same card as Details — colours, odometer,
 * tile-fly filter, privacy eye), then By-account | By-category tabs.
 *
 * Tile taps (Income/Expenses) filter the list below to that side, like
 * Details' filter — and a row's zero side is never printed ("Out 0.00" on
 * a pure-expense category was noise the owner flagged). Glyph cells are
 * real [ServerIcon]s: categories from the row's stored icon id/type,
 * accounts via the cached account list joined by name (its iconUrl is the
 * only token-safe custom source; a renamed account falls back to the
 * default glyph until its months refetch).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RangePage(
    // One row per currency (full multi-currency); null = still loading.
    totals: List<io.github.osamaxz0.ezbooknative.data.db.RangeTotalsRow>?,
    accounts: List<io.github.osamaxz0.ezbooknative.data.db.RangeAccountRow>,
    categories: List<io.github.osamaxz0.ezbooknative.data.db.RangeCategoryRow>,
    coverage: io.github.osamaxz0.ezbooknative.data.RangeCoverage?,
    transfers: Map<String, Long>,
    fromSec: Long,
    toSec: Long,
    onDrill: (DrillRequest) -> Unit,
    byCategory: Boolean,
    onByCategoryChange: (Boolean) -> Unit,
    sideFilter: Int?,
    onSideFilterChange: (Int?) -> Unit,
    accountIcons: Map<String, io.github.osamaxz0.ezbooknative.data.Account>,
    decimalPlace: Int?,
    currency: String?,
    motionScope: String,
    headerHaze: dev.chrisbanes.haze.HazeState,
    headerHeight: androidx.compose.ui.unit.Dp,
) {
    val income = totals?.sumOf { it.incomeMinor } ?: 0L
    val expense = totals?.sumOf { it.expenseMinor } ?: 0L
    // Per-currency totals keyed by normalised code ("" = rows that
    // carried no code): the summary cards and every percentage below
    // read their own currency's base, never a cross-currency sum.
    fun currencyKeyOf(code: String?): String = LedgerRepo.currencyKey(code ?: "")
    val totalsByCurrency = (totals ?: emptyList()).associateBy { currencyKeyOf(it.currency) }
    val effectsOn = rememberMotionAllowed()
    val spatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    // byCategory/sideFilter are owned by StatisticsScreen now (0.92.9).
    // Confirm-before-teleport (0.92.3): row taps stage the drilldown here;
    // the dialog below fires it only on explicit confirm.
    var pendingDrill by remember { mutableStateOf<DrillRequest?>(null) }
    // Multi-category selection (roadmap #6): long-press a category row
    // enters selection mode (a plain tap still stages the single-row
    // confirm dialog, so the two gestures never collide); in the mode,
    // taps toggle and the action bar at the top of the list views the
    // combined set in Details. A null id is the uncategorised group.
    var selectionMode by remember { mutableStateOf(false) }
    var selectedCatIds by remember { mutableStateOf<Set<Long?>>(emptySet()) }
    val rangeHaptics = LocalHapticFeedback.current
    fun clearSelection() {
        selectionMode = false
        selectedCatIds = emptySet()
    }
    fun toggleCat(id: Long?) {
        selectedCatIds = if (id in selectedCatIds) selectedCatIds - id else selectedCatIds + id
    }
    // A new span or side tile redefines the rows, so a stale selection
    // must not carry into a different list.
    LaunchedEffect(fromSec, toSec, sideFilter) { clearSelection() }
    BackHandler(enabled = selectionMode) { clearSelection() }
    fun sideShown(incomeMinor: Long, expenseMinor: Long): Boolean = when (sideFilter) {
        Tx.TYPE_INCOME -> incomeMinor > 0
        Tx.TYPE_EXPENSE -> expenseMinor > 0
        else -> true
    }
    LazyColumn(
        flingBehavior = rememberPullFlingBehavior(),
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(headerHaze),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = headerHeight + 10.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                // Back/title live in the header (0.91.8 — Range owns the top
                // bar), so the page body starts at the coverage chip.
                InfoChip(rangeCoverageText(coverage))
                Spacer(Modifier.height(10.dp))
                // One summary card per currency at its own scale when the
                // range spans currencies; a single-currency range keeps
                // the one card exactly as before.
                if (totals != null && totals.size > 1) {
                    totals.forEachIndexed { index, group ->
                        if (index > 0) Spacer(Modifier.height(10.dp))
                        val code = currencyKeyOf(group.currency).ifBlank { currency }
                        NetSummaryCard(
                            income = group.incomeMinor,
                            expense = group.expenseMinor,
                            decimalPlace = code?.takeIf { it.isNotBlank() }
                                ?.let { Money.decimalPlaceFor(it) } ?: decimalPlace ?: 2,
                            currency = code,
                            motionKey = "stats-range|$motionScope|${currencyKeyOf(group.currency).ifBlank { "?" }}",
                            ready = true,
                            filterType = sideFilter,
                            netLabel = "Net in range",
                            incomeLabel = "Income in range",
                            expenseLabel = "Expenses in range",
                            onFilter = { onSideFilterChange(it) },
                        )
                    }
                } else {
                    // Single group (or still loading): its own code/scale
                    // when the group carries one — identical to the ledger
                    // pair when they agree, as in a single-currency ledger.
                    val group = totals?.firstOrNull()
                    val code = group?.let { currencyKeyOf(it.currency) }?.ifBlank { currency } ?: currency
                    NetSummaryCard(
                        income = group?.incomeMinor ?: 0L,
                        expense = group?.expenseMinor ?: 0L,
                        decimalPlace = code?.takeIf { it.isNotBlank() }
                            ?.let { Money.decimalPlaceFor(it) } ?: decimalPlace ?: 2,
                        currency = code,
                        motionKey = "stats-range|$motionScope",
                        ready = totals != null,
                        filterType = sideFilter,
                        netLabel = "Net in range",
                        incomeLabel = "Income in range",
                        expenseLabel = "Expenses in range",
                        onFilter = { onSideFilterChange(it) },
                    )
                }
                Spacer(Modifier.height(10.dp))
                EzSegmentedTabs(
                    labels = listOf("By account", "By category"),
                    selectedIndex = if (byCategory) 1 else 0,
                    onSelect = {
                        // Multi-select is a By-category concept; leaving
                        // the tab abandons it rather than leaving hidden
                        // state armed under the account list.
                        if (it != 1) clearSelection()
                        onByCategoryChange(it == 1)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                // Selection entry (0.109.0, polished 0.109.1): long-press
                // alone was invisible, so By category carries an explicit
                // Select button. The hint row and the selection action bar
                // share ONE animated slot (0 = neither, 1 = hint, 2 = bar)
                // so entering/cancelling selection never inserts a row
                // before the other has collapsed; the slot resizes with a
                // non-bouncing tween and cross-fades its content, which
                // keeps the header height stable instead of flashing.
                val selectSlot = when {
                    selectionMode -> 2
                    byCategory && categories.any { sideShown(it.incomeMinor, it.expenseMinor) } -> 1
                    else -> 0
                }
                AnimatedContent(
                    targetState = selectSlot,
                    transitionSpec = {
                        if (!effectsOn) {
                            (fadeIn(tween(200)) togetherWith fadeOut(tween(200))) using
                                SizeTransform(clip = false) { _, _ -> tween(200) }
                        } else {
                            (fadeIn(tween(180)) togetherWith fadeOut(tween(140))) using
                                SizeTransform(clip = false) { _, _ ->
                                    tween(220, easing = FastOutSlowInEasing)
                                }
                        }
                    },
                    label = "range-select-slot",
                    modifier = Modifier.fillMaxWidth(),
                ) { mode ->
                    when (mode) {
                        1 -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Long-press a category to select several",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f).padding(start = 4.dp),
                            )
                            TextButton(onClick = { selectionMode = true }) { Text("Select") }
                        }
                        2 -> Column {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedContent(
                                    targetState = selectedCatIds.size,
                                    transitionSpec = {
                                        if (!effectsOn) {
                                            fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                                        } else {
                                            val up = targetState > initialState
                                            (slideInVertically(tween(160)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(140))) togetherWith
                                                (slideOutVertically(tween(160)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(100)))
                                        }
                                    },
                                    label = "range-selected-count",
                                    modifier = Modifier.weight(1f),
                                ) { n ->
                                    Text(
                                        if (n == 0) "Select categories" else "$n selected",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
                                TextButton(onClick = { clearSelection() }) { Text("Cancel") }
                                TextButton(
                                    enabled = selectedCatIds.isNotEmpty(),
                                    onClick = {
                                        val chosen = categories.filter { it.categoryId in selectedCatIds }
                                        if (chosen.isNotEmpty()) {
                                            val names = chosen.map { it.categoryName ?: "Uncategorised" }
                                            val title = when (names.size) {
                                                1 -> names.single()
                                                2 -> names.joinToString(" + ")
                                                else -> "${names.first()} + ${names.size - 1} more"
                                            }
                                            val req = DrillRequest(
                                                fromSec = fromSec, toSec = toSec,
                                                categoryIds = chosen.map { it.categoryId },
                                                title = title,
                                                sideType = multiCategorySideType(
                                                    hasIncome = chosen.any { it.incomeMinor > 0 },
                                                    hasExpense = chosen.any { it.expenseMinor > 0 },
                                                    explicitSide = sideFilter,
                                                ),
                                            )
                                            clearSelection()
                                            onDrill(req)
                                        }
                                    },
                                ) { Text("View in Details") }
                            }
                        }
                        else -> Spacer(Modifier.height(0.dp))
                    }
                }
            }
        }
        item(key = "range-list") {
            AnimatedContent(
                targetState = byCategory,
                transitionSpec = {
                    if (!effectsOn) {
                        (fadeIn(tween(200)) togetherWith fadeOut(tween(200))) using
                            SizeTransform(clip = false) { _, _ -> tween(200) }
                    } else {
                        val dir = if (targetState) 1 else -1
                        (slideInHorizontally(
                            animationSpec = spatialOffset,
                            initialOffsetX = { dir * it },
                        ) + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = spatialOffset,
                                targetOffsetX = { -dir * it },
                            ) + fadeOut(tween(140))) using
                            SizeTransform(clip = false) { _, _ ->
                                tween(220, easing = FastOutSlowInEasing)
                            }
                    }
                },
                label = "range-tab",
            ) { cat ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (cat) {
            val listed = categories.filter { sideShown(it.incomeMinor, it.expenseMinor) }
            if (listed.isEmpty()) {
                EzCard {
                    EmptyState(
                        title = "Nothing in this range",
                        message = "Open a month in the span, or widen the range.",
                    )
                }
            }
            listed.forEach { row ->
                val shown = when (sideFilter) {
                    Tx.TYPE_INCOME -> row.incomeMinor
                    Tx.TYPE_EXPENSE -> row.expenseMinor
                    else -> maxOf(row.incomeMinor, row.expenseMinor)
                }
                // Percentages are shares of the row's OWN currency total
                // (full multi-currency); a single-currency range has one
                // group, so these are the old grand bases unchanged.
                val rowKey = currencyKeyOf(row.currency)
                val groupTotals = totalsByCurrency[rowKey]
                val pctBase = when (sideFilter) {
                    Tx.TYPE_INCOME -> groupTotals?.incomeMinor ?: income
                    Tx.TYPE_EXPENSE -> groupTotals?.expenseMinor ?: expense
                    else -> (groupTotals?.incomeMinor ?: income) + (groupTotals?.expenseMinor ?: expense)
                }
                val rowScale = rowKey.takeIf { it.isNotBlank() }
                    ?.let { Money.decimalPlaceFor(it) } ?: decimalPlace
                val fraction = if (pctBase > 0) shown.toFloat() / pctBase.toFloat() else 0f
                val catColor = parseCategoryColor(row.categoryColor) ?: Color.Unspecified
                EzCard(
                    // Drilldown (0.92.0): tap lands Details on this category
                    // in this span. indication = null as everywhere in Stats.
                    // Multi-select (roadmap #6): combinedClickable keeps
                    // the plain tap exactly as before (stage the confirm
                    // dialog) while a long-press enters selection mode —
                    // in the mode, taps toggle instead of drilling.
                    modifier = Modifier.combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = if (selectionMode) {
                            "Toggle ${row.categoryName ?: "Uncategorised"}"
                        } else {
                            "Transactions for ${row.categoryName ?: "Uncategorised"}"
                        },
                        onClick = {
                            if (selectionMode) {
                                toggleCat(row.categoryId)
                            } else {
                                // Auto-side (0.92.3): a category is one-sided by
                                // nature — open Details on that side's filtered
                                // card (headline only, no sub-figure tiles), unless
                                // the user already picked a side tile above.
                                val autoSide = when {
                                    sideFilter != null -> sideFilter
                                    row.incomeMinor > 0 && row.expenseMinor == 0L -> Tx.TYPE_INCOME
                                    row.expenseMinor > 0 && row.incomeMinor == 0L -> Tx.TYPE_EXPENSE
                                    else -> null
                                }
                                pendingDrill = DrillRequest(
                                    fromSec = fromSec, toSec = toSec,
                                    categoryId = row.categoryId,
                                    title = row.categoryName ?: "Uncategorised",
                                    sideType = autoSide,
                                )
                            }
                        },
                        onLongClick = {
                            if (!selectionMode) {
                                selectionMode = true
                                selectedCatIds = setOf(row.categoryId)
                                rangeHaptics.ezFeedback(HapticFeedbackType.LongPress)
                            } else {
                                toggleCat(row.categoryId)
                            }
                        },
                    ),
                ) {
                    // Selected tint (0.109.0): the Surface clips this to the
                    // card shape; colour fades in 200 ms either gate state
                    // (appearance change, not motion).
                    val picked = row.categoryId in selectedCatIds
                    val tint by animateColorAsState(
                        if (selectionMode && picked) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(200),
                        label = "range-row-tint",
                    )
                    Column(Modifier.background(tint).padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The checkbox slot grows from 0 to 40 dp and the
                            // box fades with it, so the row content glides right
                            // instead of jumping. A non-bouncing spring: the
                            // spatial scheme overshoots past 0/40 and made the
                            // card jitter/flash on cancel. The slot stays
                            // composed at 0 dp (clipped) so crossing zero never
                            // pops a node. Gate off = instant. A fixed few rows,
                            // no AnimatedVisibility per row.
                            val slot by animateDpAsState(
                                if (selectionMode) 40.dp else 0.dp,
                                animationSpec = if (effectsOn) {
                                    spring(dampingRatio = 1f, stiffness = 700f)
                                } else {
                                    snap()
                                },
                                label = "range-check-slot",
                            )
                            Box(
                                modifier = Modifier
                                    .width(slot)
                                    .clipToBounds()
                                    .graphicsLayer { alpha = (slot / 40.dp).coerceIn(0f, 1f) },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Checkbox(
                                    checked = picked,
                                    onCheckedChange = { toggleCat(row.categoryId) },
                                    modifier = Modifier.requiredWidth(40.dp),
                                )
                            }
                            Surface(
                                modifier = Modifier.size(34.dp),
                                shape = CircleShape,
                                color = (if (catColor == Color.Unspecified) MaterialTheme.colorScheme.surfaceVariant else catColor).copy(alpha = 0.14f),
                            ) {
                                ServerIcon(
                                    iconId = row.categoryIconId,
                                    iconType = row.categoryIconType,
                                    customUrl = null,
                                    kind = ServerIconKind.Category,
                                    tint = if (catColor == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else catColor,
                                    modifier = Modifier.fillMaxSize().padding(7.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                // Same category in two currencies is two rows;
                                // the code suffix says which money it is.
                                (row.categoryName ?: "Uncategorised") +
                                    if ((totals?.size ?: 0) > 1 && rowKey.isNotBlank()) " · $rowKey" else "",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                percentText(fraction),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = if (catColor == Color.Unspecified) MaterialTheme.colorScheme.primary else catColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        RangeSideFigures(row.incomeMinor, row.expenseMinor, rowScale)
                    }
                }
            }
        } else {
            val listed = accounts.filter { sideShown(it.incomeMinor, it.expenseMinor) }
            if (listed.isEmpty()) {
                EzCard {
                    EmptyState(
                        title = "Nothing in this range",
                        message = "Open a month in the span, or widen the range.",
                    )
                }
            }
            listed.forEach { row ->
                val net = row.incomeMinor - row.expenseMinor
                val acct = row.accountName?.let { accountIcons[it] }
                val acctColor = parseServerColor(acct?.color ?: row.accountColor)
                // The row's own currency (full multi-currency): grouped
                // row code first, then the joined account's, then the
                // ledger pair — identical when they all agree.
                val rowKeyA = currencyKeyOf(row.currency)
                    .ifBlank { acct?.currency?.let { currencyKeyOf(it) }.orEmpty() }
                val rowScaleA = rowKeyA.takeIf { it.isNotBlank() }
                    ?.let { Money.decimalPlaceFor(it) } ?: decimalPlace
                EzCard(
                    modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        onClickLabel = "Transactions for ${row.accountName ?: "Account"}",
                    ) {
                        pendingDrill = DrillRequest(
                            fromSec = fromSec, toSec = toSec,
                            accountName = row.accountName,
                            title = row.accountName ?: "Account",
                            sideType = sideFilter,
                        )
                    },
                ) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = (acctColor ?: MaterialTheme.colorScheme.surfaceVariant).copy(alpha = 0.18f),
                            ) {
                                ServerIcon(
                                    iconId = acct?.iconId ?: row.accountIconId,
                                    iconType = acct?.iconType ?: row.accountIconType,
                                    customUrl = acct?.iconUrl,
                                    kind = ServerIconKind.Account,
                                    tint = acctColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxSize().padding(9.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                row.accountName ?: "Account",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            rowScaleA?.let { scale ->
                                AmountText(
                                    minor = kotlin.math.abs(net),
                                    decimalPlace = scale,
                                    prefix = if (net > 0) "+" else if (net < 0) "-" else "",
                                    // Net sign colour (0.91.11): + in the income
                                    // colour, − in the expense colour — the same
                                    // pair the summary tiles use. Zero stays plain.
                                    color = when {
                                        net > 0 -> ezExtra.income
                                        net < 0 -> ezExtra.expense
                                        else -> Color.Unspecified
                                    },
                                    suffix = currencySuffix(rowKeyA.ifBlank { currency }),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        RangeSideFigures(row.incomeMinor, row.expenseMinor, rowScaleA)
                        val tNet = transfers[row.accountName ?: ""] ?: 0L
                        if (rowScaleA != null && tNet != 0L) {
                            Spacer(Modifier.height(4.dp))
                            // Transfers (0.92.0): muted, account rows only —
                            // never folded into the totals above.
                            AmountText(
                                // Sign sits on the number, not the word
                                // (0.92.1): negative formats carry their own
                                // minus; positive gets an explicit +.
                                minor = tNet,
                                decimalPlace = rowScaleA,
                                prefix = if (tNet > 0) "Transfers +" else "Transfers ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = null,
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
    // Confirm before teleporting (0.92.3): a misclicked row must not strand
    // the user in Details wondering where they landed.
    pendingDrill?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingDrill = null },
            title = { Text(req.title) },
            text = {
                Text(
                    "View its transactions in Details for ${spanLabelText(req.fromSec, req.toSec)}" +
                        when (req.sideType) {
                            Tx.TYPE_INCOME -> " (income only)"
                            Tx.TYPE_EXPENSE -> " (expenses only)"
                            else -> ""
                        } + "?",
                )
            },
            confirmButton = {
                TextButton(onClick = { pendingDrill = null; onDrill(req) }) { Text("View transactions") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDrill = null }) { Text("Cancel") }
            },
        )
    }

}

/** In/Out figures for a range row — a zero side is not printed (0.91.8). */
@Composable
private fun RangeSideFigures(
    incomeMinor: Long,
    expenseMinor: Long,
    decimalPlace: Int?,
) {
    // AmountText, never Money.format() strings (0.91.9): the string path
    // masks with the Unicode fallback glyphs — emoji-like next to the real
    // MaterialShapes polygons every other amount surface draws. Zero sides
    // stay unprinted (0.91.8).
    val dp = decimalPlace ?: return
    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        if (incomeMinor > 0) {
            AmountText(
                minor = incomeMinor,
                decimalPlace = dp,
                prefix = "In ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = null,
            )
        }
        if (expenseMinor > 0) {
            AmountText(
                minor = expenseMinor,
                decimalPlace = dp,
                prefix = "Out ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = null,
            )
        }
    }
}

