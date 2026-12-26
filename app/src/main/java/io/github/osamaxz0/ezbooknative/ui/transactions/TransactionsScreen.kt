package io.github.osamaxz0.ezbooknative.ui.transactions

import io.github.osamaxz0.ezbooknative.ui.components.RollingAmount
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.animateContentSize
import io.github.osamaxz0.ezbooknative.core.AmountMotion
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.SHORT_WINDOW_HEIGHT_DP
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import io.github.osamaxz0.ezbooknative.ui.icons.FilterList
import io.github.osamaxz0.ezbooknative.ui.icons.CollapseContent
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronLeft
import io.github.osamaxz0.ezbooknative.ui.icons.Visibility
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import io.github.osamaxz0.ezbooknative.ui.icons.Image
import io.github.osamaxz0.ezbooknative.ui.icons.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.Perf
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.PhotoPage
import io.github.osamaxz0.ezbooknative.core.PhotoTarget
import io.github.osamaxz0.ezbooknative.core.PictureStore
import io.github.osamaxz0.ezbooknative.core.writePhotoToUri
import io.github.osamaxz0.ezbooknative.ui.media.LocalPhotoPresenter
import io.github.osamaxz0.ezbooknative.ui.media.PhotoZoomSources
import io.github.osamaxz0.ezbooknative.ui.media.photoSource
import io.github.osamaxz0.ezbooknative.core.isRtlText
import io.github.osamaxz0.ezbooknative.core.location.formatCoordinates
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.PendingState
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.data.TxPicture
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.OfflineException
import io.github.osamaxz0.ezbooknative.core.PrivacyMode
import io.github.osamaxz0.ezbooknative.data.expenseTotal
import io.github.osamaxz0.ezbooknative.data.incomeTotal
import io.github.osamaxz0.ezbooknative.ui.components.AmountText
import io.github.osamaxz0.ezbooknative.ui.components.CategoryBadge
import io.github.osamaxz0.ezbooknative.ui.components.currencySuffix
import io.github.osamaxz0.ezbooknative.ui.components.deletedTxLine
import io.github.osamaxz0.ezbooknative.ui.components.DayGroupCard
import io.github.osamaxz0.ezbooknative.ui.components.DayPickerOverlay
import io.github.osamaxz0.ezbooknative.ui.components.EmptyState
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.FrostedHeader
import io.github.osamaxz0.ezbooknative.ui.components.MonthHeader
import io.github.osamaxz0.ezbooknative.ui.components.MonthPickerOverlay
import io.github.osamaxz0.ezbooknative.ui.components.rememberHazeState
import io.github.osamaxz0.ezbooknative.ui.components.RefreshBox
import io.github.osamaxz0.ezbooknative.ui.components.rememberPullFlingBehavior
import io.github.osamaxz0.ezbooknative.ui.components.RefreshOutcome
import io.github.osamaxz0.ezbooknative.ui.components.RefreshResult
import io.github.osamaxz0.ezbooknative.ui.components.rememberOverlayBlur
import io.github.osamaxz0.ezbooknative.ui.components.NetSummaryCard
import io.github.osamaxz0.ezbooknative.ui.components.TxRow
import io.github.osamaxz0.ezbooknative.ui.components.rangeCoverageText
import io.github.osamaxz0.ezbooknative.data.DrillRequest
import io.github.osamaxz0.ezbooknative.data.RangeCoverage
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.typeLabel
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.ui.components.EzSegmentedTabs
import io.github.osamaxz0.ezbooknative.ui.components.InfoChip
import io.github.osamaxz0.ezbooknative.ui.components.StaleChip
import io.github.osamaxz0.ezbooknative.ui.components.staleChipVisible
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.withFrameNanos
import io.github.osamaxz0.ezbooknative.ui.theme.springDefaultSpatial
import androidx.compose.ui.unit.IntOffset
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    repo: LedgerRepo,
    pad: PaddingValues,
    reloadToken: Int,
    /** Startup-sync progress from AppRoot (0.90.22) — shown in the chip slot. */
    startupSyncText: String? = null,
    /** Offline-queue line from AppRoot (0.92.21) — same chip slot. */
    queueText: String? = null,
    queueFailed: Boolean = false,
    /** True while the month picker is up — AppRoot owns the blur layer. */
    overlayOpen: Boolean = false,
    onOverlayOpen: (Boolean) -> Unit = {},
    onMonthClick: ((Int, Int, (Int, Int) -> Unit) -> Unit)? = null,
    onEdit: (Tx) -> Unit,
    onSaved: (NoticeInfo) -> Unit = {},
    onNotice: (NoticeInfo) -> Unit = {},
    /** Range drilldown (0.92.0): Stats row tap, scoped span + predicate. */
    drill: DrillRequest? = null,
    onClearDrill: () -> Unit = {},
    /** Drilldown header back (0.92.5): AppRoot returns to Stats Range. */
    onBackFromDrill: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    // Clock format for the delete banner's stamp (cached per process).
    val is24h = remember { io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(ctx) }
    // Saveable (0.92.14): the tab holder restores these across tab switches,
    // so Details reopens on the month the user left it on (bughunt #4) —
    // plain remember reset it to the current month on every return.
    var year by rememberSaveable { mutableIntStateOf(LocalDate.now().year) }
    var month by rememberSaveable { mutableIntStateOf(LocalDate.now().monthValue) }
    // Exact-day filter inside the displayed month (0L = unset on that
    // end), saveable like Statistics' range endpoints. Declared before
    // stepTo() because a month switch resets it there.
    var dayFromDay by rememberSaveable { mutableLongStateOf(0L) }
    var dayToDay by rememberSaveable { mutableLongStateOf(0L) }
    var dayPickerOpen by remember { mutableStateOf(false) }
    var dayPickTarget by remember { mutableIntStateOf(0) }
    // Directional month transition (0.90.42): sign of the absolute month
    // index change, set by stepTo() BEFORE the month mutates, so Dec -> Jan
    // (next year) is forward and a picker jump follows the target's place.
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
        // Exact-day filter (roadmap open item): scoped to the displayed
        // month, so a month switch drops it rather than filtering the new
        // month by the old month's days.
        dayFromDay = 0L
        dayToDay = 0L
    }
    // Seed from the repo's *memory* cache only.
    //
    // This ran `repo.monthOrDisk(...)` three times here (plus once more in the
    // load effect), and every call could do a full JSON parse of the month on the
    // main thread. That is what left the previous tab frozen on screen for ~1 s
    // and then snapped Details in with no animation: composition cannot finish
    // until it returns, so no frame is produced while the old screen is still
    // the last one painted.
    //
    // The memory path is O(1) and cannot block. Anything colder is picked up by
    // the effect below, off the main thread.
    val memMonth = remember { repo.monthFromMemory(year, month) }
    var txs by remember { mutableStateOf(memMonth ?: emptyList()) }
    var loading by remember { mutableStateOf(memMonth == null) }
    // "Syncing…" is a *reconciliation*, not a load: the rows are on screen and
    // are being checked against the server. Only two things raise it — a reload
    // triggered by a write somewhere in the app (`reloadToken` moving) and the
    // delete handler below. A tab entry or a month switch must stay silent: a
    // chip on those is the "list moving" flash the 0.88.x line spent five
    // versions removing.
    var syncDepth by remember { mutableIntStateOf(0) }
    val syncing = syncDepth > 0
    // The token this screen has already loaded for. Comparing against the value
    // the loader was composed with tells a write-triggered reload apart from the
    // same loader running for any other reason.
    var seenToken by remember { mutableIntStateOf(reloadToken) }
    // Set by a successful delete just before it raises the banner (which bumps
    // `reloadToken`). The reload that bump triggers *adopts* the delete's sync
    // share instead of adding its own, so the depth never crosses zero between
    // the delete's `finally` and the reload's increment — that crossing was a
    // 2-frame chip dropout on every delete, measured frame-by-frame on a
    // screen recording (add never showed it: no competing decrement).
    var transferSync by remember { mutableStateOf(false) }
    // In-flight deletes (0.90.43): rows stay visible, dimmed with a
    // "Deleting…" mark, until the server answers — the mirror write still
    // happens first underneath, this is purely presentational. Declared here
    // (above the collector) so the hold below can read it.
    var deletingIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    // Phase 2 — live mirror read: a write that lands in the month's rows
    // updates this list without the screen having to refetch (the loader below
    // still does for the network, and its result paints the same frame).
    val monthStream = remember(repo, year, month) { repo.monthFlow(year, month) }
    // Hold-locally while a delete is in flight (0.90.43): the mirror row is
    // already gone (mirror-first delete), but the screen keeps showing the
    // pre-delete list with the pending row dimmed until the server answers.
    // `deletingIds` is declared below; the collector reads it via snapshot
    // state so the hold engages on the same frame the confirm lands.
    LaunchedEffect(monthStream) {
        monthStream.collect { latest ->
            if (deletingIds.isEmpty()) txs = latest
        }
    }
    // Offline-queue markers per row (0.92.21).
    var pendingByTx by remember(repo) { mutableStateOf<Map<Long, PendingState>>(emptyMap()) }
    LaunchedEffect(repo) { repo.pendingFlow().collect { pendingByTx = it } }
    // Painted from disk while the refresh is in flight, or after it failed.
    var showingCache by remember { mutableStateOf(memMonth != null) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var showFilter by remember { mutableStateOf(false) }
    var typeFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    // Details ordering (roadmap #5): one saveable state shared by the
    // month view, search results and the range drilldown. Stored as an
    // ordinal (the typeFilter idiom) so it survives process death.
    var sortOrdinal by rememberSaveable { mutableIntStateOf(DetailsSort.NEWEST_FIRST.ordinal) }
    // Per-currency expanded set (0.94.12, owner pic): multi cards default
    // compact; each card's pill expands ONLY that card (csv saveable).
    var expandedCurrenciesCsv by rememberSaveable { mutableStateOf("") }
    val detailsSort = DetailsSort.fromOrdinal(sortOrdinal)
    var selected by remember { mutableStateOf<Tx?>(null) }
    var confirmDelete by remember { mutableStateOf<Tx?>(null) }
    var monthPicker by remember { mutableStateOf(false) }
    // Blur behind the month picker AND the transaction info sheet (0.90.26),
    // like the account editor sheets blur the list behind them. The hoisted
    // `overlayOpen` param is included (0.91.1): it was plumbed from AppRoot
    // but never read here, so any future hoisted picker would not blur.
    val blur = rememberOverlayBlur(monthPicker || dayPickerOpen || overlayOpen || selected != null, radius = 20.dp)
    LaunchedEffect(monthPicker) { onOverlayOpen(monthPicker) }
    val refreshState = rememberPullToRefreshState()

    LaunchedEffect(repo, year, month, reloadToken) {
        // A write elsewhere in the app (`reloadToken` moved) reconciles rows the
        // user did not ask to reload, so that is the one run that announces
        // itself. A tab entry or a month switch has visible feedback of its own;
        // a line there is the "list moving" flash the 0.88.x line removed.
        val tokenChanged = reloadToken != seenToken
        seenToken = reloadToken
        // Adopt a just-succeeded delete's share if one is waiting (see
        // `transferSync`); this run's `finally` decrement then covers it.
        val takeTransfer = transferSync
        val writeTriggered = tokenChanged || takeTransfer
        if (takeTransfer) transferSync = false else if (tokenChanged) syncDepth++
        // The single disk read for this screen, and it happens here rather than
        // during composition. `monthOrDisk` is synchronous and parses JSON, so it
        // is moved onto IO; the frame is already on screen by the time it lands.
        val cached = withContext(Dispatchers.IO) {
            Perf.timed("perf", "TransactionsScreen cold disk read") { repo.monthOrDisk(year, month) }
        }
        if (cached != null) txs = cached
        loading = txs.isEmpty()
        // Painting a cached month means the numbers are not this session's yet.
        showingCache = repo.hasCachedMonth(year, month)
        error = null
        try {
            txs = repo.month(year, month)
            if (repo.monthIsStale(year, month)) {
                runCatching { repo.month(year, month, force = true) }.getOrNull()?.let { txs = it }
            }
            // Read AFTER the stale refetch (0.90.46): reading before it missed
            // a failure in the refetch itself — lastError was set but the
            // loader's `error` stayed null, and `finally` then cleared
            // showingCache too, so stale data painted with no line at all.
            error = repo.lastError
        } catch (e: Throwable) {
            // A cancelled load (tab switch, reload restart) is not a network
            // failure; showing its message would print Compose's internal
            // "coroutine scope left the composition" text.
            if (e is CancellationException) throw e
            error = FriendlyError.of(e)
        } finally {
            loading = false
            if (writeTriggered) syncDepth--
            if (error == null) showingCache = false
        }
    }

    // Cross-month search (phase 3, 0.91.0): the box used to filter only the
    // open month in memory. With text in it, results now come from the mirror
    // across every cached month (:searchFlow) — the type filter still applies
    // on top, in memory, exactly as before. Debounced so each keystroke does
    // not restart the query; a blank box is the untouched month view.
    var hits by remember { mutableStateOf<List<Tx>?>(null) }
    LaunchedEffect(search) {
        val q = search.trim()
        if (q.isBlank()) {
            hits = null
        } else {
            kotlinx.coroutines.delay(200)
            if (search.trim() != q) return@LaunchedEffect
            try {
                hits = repo.searchFlow(q).first()
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                hits = emptyList()
            }
        }
    }
    // Range drilldown (0.92.0): a Stats row tap lands here scoped to a
    // span + predicate. The summary card totals the drill hits (labels
    // name the predicate); clearing returns to the plain month view.
    var drillHits by remember { mutableStateOf<List<Tx>?>(null) }
    var drillCoverage by remember { mutableStateOf<RangeCoverage?>(null) }
    LaunchedEffect(drill) {
        if (drill == null) {
            drillHits = null
            drillCoverage = null
            return@LaunchedEffect
        }
        typeFilter = drill.sideType
        try {
            drillHits = repo.rangeTxFlow(drill.fromSec, drill.toSec, drill.categoryId, drill.accountName, drill.categoryIds).first()
            drillCoverage = repo.rangeCoverage(drill.fromSec, drill.toSec)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            drillHits = emptyList()
            drillCoverage = null
        }
    }
    val drilling = drill != null && drillHits != null
    val searching = !drilling && search.isNotBlank() && hits != null
    val dayFrom = if (dayFromDay > 0L) LocalDate.ofEpochDay(dayFromDay) else null
    val dayTo = if (dayToDay > 0L) LocalDate.ofEpochDay(dayToDay) else null
    // The exact-day filter scopes the month view (and intersects search
    // hits). A drilldown-opened Details ignores it entirely — the span
    // predicate wins — so a day range picked in the month view never
    // silently narrows a Range drilldown; it resumes when the drill clears.
    val dayFiltering = !drilling && (dayFrom != null || dayTo != null)
    val shown = remember(txs, hits, drillHits, searching, drilling, typeFilter, dayFrom, dayTo) {
        val base = when {
            drilling -> drillHits!!
            searching -> hits!!
            else -> txs
        }
        // The Transfer tab also catches a raw transfer-in (5) row: parsed and
        // mirrored rows are normalized to 4, this keeps any stray 5 included.
        val typed = if (typeFilter == null) base else base.filter {
            if (typeFilter == Tx.TYPE_TRANSFER) it.isTransfer else it.type == typeFilter
        }
        if (drilling) typed else typed.inDayRange(dayFrom, dayTo)
    }
    // Ordering (roadmap #5): pure in-memory sort of the already-loaded
    // rows — a month is a few hundred entries, so this never blocks
    // composition the way a disk/network read would. Summary totals below
    // are computed from `shown`, so sorting can never change the figures.
    // Date sorts keep day cards; amount sorts flatten (see DetailsSort).
    val sortedShown = remember(shown, detailsSort) { shown.sortedForDetails(detailsSort) }
    val grouped = remember(sortedShown, detailsSort) { sortedShown.groupedByDayForDetails(detailsSort) }
    // Coverage for the search (0.91.0): the mirror only holds months that
    // were opened on this device, so a search that misses a never-cached
    // month must say so instead of silently returning fewer rows.
    // Recomputed when the open month's rows change too (F2): opening another
    // month caches it without bumping reloadToken, so the coverage chip used
    // to name a stale set while searching.
    val cachedMonths = remember(repo, reloadToken, txs) { repo.cachedMonthKeys() }
    // Account-id → currency join (full multi-currency): rows whose
    // payload carried no currency of their own resolve through here,
    // ahead of the ledger-currency fallback. Cached list only — the
    // same synchronous seed Overview paints from.
    val accountCurrencies = remember(repo, reloadToken) {
        repo.cachedAccounts().orEmpty().associate { it.id to it.currency }
    }
    val dp = repo.decimalPlace
    val income = shown.incomeTotal()
    val expense = shown.expenseTotal()
    // Per-currency totals for the summary card: consulted only when the
    // shown rows span more than one currency (single-currency keeps the
    // one gross card above, byte-identical).
    val txTotals = remember(shown, accountCurrencies, repo.currency) {
        LedgerRepo.txTotalsByCurrency(shown, accountCurrencies, repo.currency)
    }
    // Keyboard up? (0.91.2) — drives the summary card's collapse above. A
    // floating keyboard reports ~0 inset, so this stays false there and the
    // card stays — correct: a floating keyboard isn't covering the list.
    var imeVisible by remember { mutableStateOf(false) }
    // 0.100.4: gate + tokenize the header blocks; a11y focus redirects on
    // collapse (→ search field) and on filter-panel open/close (audit slice 2).
    val headerMotionAllowed = rememberMotionAllowed()
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val filterButtonFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            withFrameNanos { }
            runCatching { searchFocus.requestFocus() }
        }
    }
    // Short window (landscape phone, small freeform): at 427 dp of height the
    // filter panel and the IME cannot share the screen, so opening the panel
    // must not auto-open the keyboard and hide it (B-16, Dec 23 bug hunt). The
    // panel itself is height-capped and scrollable below, so a deliberate tap
    // on the search field still keeps every control reachable.
    val shortWindow = LocalConfiguration.current.screenHeightDp < SHORT_WINDOW_HEIGHT_DP
    var lastShowFilter by remember { mutableStateOf(showFilter) }
    LaunchedEffect(showFilter, shortWindow) {
        val changed = showFilter != lastShowFilter
        lastShowFilter = showFilter
        if (!changed) return@LaunchedEffect
        withFrameNanos { }
        if (showFilter && !shortWindow) runCatching { searchFocus.requestFocus() }
        else if (!showFilter) runCatching { filterButtonFocus.requestFocus() }
    }
    val imeDensity = LocalDensity.current
    // Read in composition (WindowInsets.ime is composable-only here): the
    // value recomposes this screen as the keyboard animates, which is all
    // the flag needs — it does not drive layout directly.
    val imeBottomNow = WindowInsets.ime.getBottom(imeDensity)
    LaunchedEffect(imeBottomNow) { imeVisible = imeBottomNow > 0 }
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
            RefreshBox(
                state = refreshState,
                modifier = Modifier.fillMaxSize(),
                indicatorTopPadding = headerHeight + 8.dp,
                onRefresh = {
                    AmountMotion.expectChange()
                    var failure: String? = null
                    var changed = false
                    var monthDetail = ""
                    try {
                        if (drill != null) {
                            // Drilldown refresh (0.92.0): re-read the span
                            // hits, not the month underneath.
                            drillHits = repo.rangeTxFlow(drill.fromSec, drill.toSec, drill.categoryId, drill.accountName, drill.categoryIds).first()
                            drillCoverage = repo.rangeCoverage(drill.fromSec, drill.toSec)
                        } else {
                            val result = repo.monthWithChange(year, month, force = true)
                            txs = result.list
                            error = repo.lastError
                            changed = result.changed
                            monthDetail = result.detail
                            failure = error
                        }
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
                // The list is the Haze *source*; the FrostedHeader drawn above
                // it owns the effect, so only what scrolls under the header is
                // blurred and the header's own content stays sharp.
                Box(Modifier.fillMaxSize()) {
                    // Directional month transition (0.90.42): the list body
                    // slides by navDir (absolute month-index sign) while the
                    // header stays put (it *is* the control). Each page
                    // snapshots its rows at entry so the exiting page doesn't
                    // repaint with the new month's data mid-slide (the loader
                    // flips `txs` underneath). Scroll resets per page.
                    val monthIndex = year * 12 + month
                    AnimatedContent(
                        targetState = monthIndex,
                        transitionSpec = {
                            if (!EffectsMode.enabled || navDir == 0) {
                                (fadeIn(tween(120)) togetherWith fadeOut(tween(120))) using
                                    SizeTransform(clip = false) { _, _ -> tween(120) }
                            } else {
                                val d = navDir
                                (slideInHorizontally(
                                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 340f),
                                    initialOffsetX = { it * d },
                                ) + fadeIn(tween(160))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = spring(dampingRatio = 0.9f, stiffness = 340f),
                                        targetOffsetX = { -it * d },
                                    ) + fadeOut(tween(140))) using
                                    SizeTransform(clip = false) { _, _ ->
                                        spring(dampingRatio = 0.9f, stiffness = 340f)
                                    }
                            }
                        },
                        label = "details-month",
                    ) { pageIndex ->
                        // Live reads, no snapshot (0.90.42 fix): freezing at
                        // entry stranded the entering page on the OLD month
                        // (the loader lands after entry). The exiting page
                        // repainting mid-slide is cosmetic; showing the wrong
                        // month stuck is a bug. remember(pageIndex) only keys
                        // the scroll state below.
                        val pageShown = shown
                        val pageSorted = sortedShown
                        val pageGrouped = grouped
                        val pageLoading = loading
                        val listState = rememberLazyListState()
                        // Keyboard (0.91.1, fluid): top padding tracks the
                        // header's live measured height via snapshotFlow, so
                        // when the summary card collapses (Expense/Income
                        // fly-up) the list's start edge follows it frame by
                        // frame — no frozen snapshot, no gap. The IME inset
                        // is deliberately NOT reserved anywhere in Details:
                        // MainActivity is adjustResize, so the window already
                        // shrinks by the keyboard height as it animates up,
                        // and any in-app IME reservation (ancestor imePadding
                        // squashed the header tiles; list imePadding shrank
                        // the viewport a second time) double-counts it — the
                        // dead strip grew in step with the keyboard rising.
                        // With a floating keyboard the inset is ~0 and the
                        // search field stays visible regardless. Scrolling
                        // to top on filter change keeps the first card in
                        // view above the (possibly docked) keyboard.
                        var liveHeaderHeight by remember {
                            mutableStateOf(0.dp)
                        }
                        LaunchedEffect(Unit) {
                            snapshotFlow { headerHeight }.collect { liveHeaderHeight = it }
                        }
                        LaunchedEffect(typeFilter, detailsSort, dayFromDay, dayToDay) {
                            listState.scrollToItem(0)
                        }
                        LazyColumn(
                            flingBehavior = rememberPullFlingBehavior(),
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(headerHaze),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                // Cards live in the list now (0.94.11): flush under
                                // the header \u2014 the old +6 stacked on header spacers
                                // into the gap the owner flagged (0.94.13).
                                top = liveHeaderHeight,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Net summary cards in the list (0.94.11, owner):
                            // scroll away with the page; month bar + filter panel
                            // stay pinned in the frosted header above.
                            item(key = "summary-cards") {
                                // A transfer's "in" always equals its "out", so a net
                                // figure is meaningless there — hide the whole card
                                // rather than showing a number that means nothing.
                                // No currency yet means no scale, so there is
                                // nothing trustworthy to summarise yet.
                                // The card animates in/out (0.90.27): it slides up
                                // and shrinks away while the list below flows up
                                // into the freed space, and reverses on return.
                                // Expenses/Income keep the card mounted and morph
                                // it (see NetSummaryCard) instead of hiding it.
                                AnimatedVisibility(
                                    // While the keyboard is up the summary card
                                    // collapses (0.91.2): you're typing a search,
                                    // not reading totals, and the freed height is
                                    // what keeps the first results visible above
                                    // a docked keyboard. Returns when it drops.
                                    visible = typeFilter != Tx.TYPE_TRANSFER && dp != null && !imeVisible,
                                    enter = if (headerMotionAllowed) {
                                        slideInVertically(
                                            animationSpec = springDefaultSpatial<IntOffset>(),
                                            initialOffsetY = { -it / 2 },
                                        ) + expandVertically(
                                            animationSpec = springDefaultSpatial(),
                                            expandFrom = Alignment.Top,
                                        ) + fadeIn(tween(160))
                                    } else {
                                        EnterTransition.None
                                    },
                                    exit = if (headerMotionAllowed) {
                                        slideOutVertically(
                                            animationSpec = tween(220),
                                            targetOffsetY = { -it / 2 },
                                        ) + shrinkVertically(
                                            animationSpec = tween(220),
                                            shrinkTowards = Alignment.Top,
                                        ) + fadeOut(tween(150))
                                    } else {
                                        ExitTransition.None
                                    },
                                ) {
                                    Column(Modifier.animateContentSize()) {
                                        // Multi-currency (full pass): rows spanning
                                        // currencies get one summary card per
                                        // currency at its own scale — never one
                                        // mixed total. One currency (or none)
                                        // keeps the single gross card exactly.
                                        if (txTotals.size > 1) {
                                            val expandedSet = expandedCurrenciesCsv.split(",").filter { it.isNotBlank() }.toSet()

                                            txTotals.forEachIndexed { index, group ->
                                                if (index > 0) Spacer(Modifier.height(10.dp))
                                                val code = group.currency.ifBlank { "?" }
                                                NetSummaryCard(
                                                    income = group.incomeMinor,
                                                    expense = group.expenseMinor,
                                                    decimalPlace = if (group.currency.isBlank()) dp ?: 2 else group.decimalPlace,
                                                    currency = group.currency.ifBlank { repo.currency },
                                                    motionKey = "details|${repo.motionScope}|$year-$month|$search|days:$dayFromDay-$dayToDay|${drill?.let { "${it.categoryId}/${it.categoryIds}/${it.accountName}/${it.fromSec}-${it.toSec}/${it.sideType}" } ?: ""}|${group.currency.ifBlank { "?" }}",
                                                    ready = !loading,
                                                    filterType = typeFilter,
                                                    netLabel = when {
                                                        drilling -> "Net · ${drill.title}"
                                                        searching || dayFiltering -> "Net · filtered"
                                                        else -> "Net this month"
                                                    },
                                                    incomeLabel = when {
                                                        drilling -> "Income · ${drill.title}"
                                                        searching || dayFiltering -> "Income · filtered"
                                                        else -> "Income this month"
                                                    },
                                                    expenseLabel = when {
                                                        drilling -> "Expenses · ${drill.title}"
                                                        searching || dayFiltering -> "Expenses · filtered"
                                                        else -> "Expenses this month"
                                                    },
                                                    lockSide = drilling && drill.sideType != null,
                                                    compact = code !in expandedSet,
                                                    onToggleCompact = {
                                                        expandedCurrenciesCsv = if (code in expandedSet) {
                                                            (expandedSet - code).joinToString(",")
                                                        } else {
                                                            (expandedSet + code).joinToString(",")
                                                        }
                                                    },
                                                    onFilter = { typeFilter = it },
                                                )
                                            }
                                        } else {
                                        NetSummaryCard(
                                            income = income,
                                            expense = expense,
                                            decimalPlace = dp ?: 2,
                                            currency = repo.currency,
                                            motionKey = "details|${repo.motionScope}|$year-$month|$search|days:$dayFromDay-$dayToDay|${drill?.let { "${it.categoryId}/${it.categoryIds}/${it.accountName}/${it.fromSec}-${it.toSec}/${it.sideType}" } ?: ""}",
                                            ready = !loading,
                                            filterType = typeFilter,
                                            netLabel = when {
                                                drilling -> "Net · ${drill.title}"
                                                searching || dayFiltering -> "Net · filtered"
                                                else -> "Net this month"
                                            },
                                            incomeLabel = when {
                                                drilling -> "Income · ${drill.title}"
                                                searching || dayFiltering -> "Income · filtered"
                                                else -> "Income this month"
                                            },
                                            expenseLabel = when {
                                                drilling -> "Expenses · ${drill.title}"
                                                searching || dayFiltering -> "Expenses · filtered"
                                                else -> "Expenses this month"
                                            },
                                            lockSide = drilling && drill.sideType != null,
                                            onFilter = { typeFilter = it },
                                        )
                                        }
                                    }
                                }
                            }
                            if (pageShown.isEmpty() && !pageLoading) {
                                item(key = "empty") {
                                    EmptyState(
                                        title = when {
                                            drilling -> "Nothing for this yet"
                                            search.isBlank() && typeFilter == null && !dayFiltering -> "No transactions this month"
                                            else -> "No matches"
                                        },
                                        message = when {
                                            drilling -> "No transactions match this in the span."
                                            search.isBlank() && typeFilter == null && !dayFiltering ->
                                                "Add one with the + button, or pick another month."
                                            else -> "Try a different search or filter."
                                        },
                                    )
                                }
                            }
                            // Rows need a scale; until the currency is known the
                            // amounts stay off-screen rather than drawing at a
                            // guessed scale and swapping a frame later.
                            dp?.let { scale ->
                                if (detailsSort.isAmountSort) {
                                    // Amount sorts flatten into ONE card (no day
                                    // separators — the order is by amount, so a
                                    // day heading would lie). One LazyColumn item
                                    // holding the whole card, like a day card:
                                    // never per-row AnimatedVisibility.
                                    item(key = "flat-amount") {
                                        FlatAmountCard(
                                            txs = pageSorted,
                                            sort = detailsSort,
                                            decimalPlace = scale,
                                            currency = repo.currency,
                                            onTxClick = { selected = it },
                                            deletingIds = deletingIds,
                                            pendingByTx = pendingByTx,
                                            accountCurrencies = accountCurrencies,
                                        )
                                    }
                                } else {
                                    pageGrouped.forEach { (date, dayTxs) ->
                                        item(key = date.toString()) {
                                            DayGroupCard(
                                                date = date,
                                                txs = dayTxs,
                                                decimalPlace = scale,
                                                currency = repo.currency,
                                                onTxClick = { selected = it },
                                                deletingIds = deletingIds,
                                                pendingByTx = pendingByTx,
                                                accountCurrencies = accountCurrencies,
                                            )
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
                        // Rows below are clickable, so a stray tap in the dead
                        // space around the month arrows used to open whatever
                        // transaction sat under the header.
                        consumeTaps = true,
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            if (drilling) {
                                // Drilldown owns the top bar (0.92.2): back
                                // chevron + predicate + span in place of the
                                // month navigator, so December-over-Sep–Dec
                                // never misleads. Mirrors Range in Stats.
                                val spanLabel = remember(drill) {
                                    val fromDate = Instant.ofEpochSecond(drill.fromSec)
                                        .atZone(ZoneId.systemDefault()).toLocalDate()
                                    val toDate = Instant.ofEpochSecond(drill.toSec)
                                        .atZone(ZoneId.systemDefault()).toLocalDate()
                                    val fmtM = DateTimeFormatter.ofPattern("MMM yyyy")
                                    val fmtS = DateTimeFormatter.ofPattern("MMM")
                                    val fmtD = DateTimeFormatter.ofPattern("d MMM yyyy")
                                    if (fromDate.dayOfMonth == 1 &&
                                        toDate.dayOfMonth == toDate.lengthOfMonth()) {
                                        if (fromDate.year == toDate.year) {
                                            "${fromDate.format(fmtS)}–${toDate.format(fmtS)} ${fromDate.year}"
                                        } else {
                                            "${fromDate.format(fmtM)} – ${toDate.format(fmtM)}"
                                        }
                                    } else {
                                        "${fromDate.format(DateTimeFormatter.ofPattern("d MMM"))} – ${toDate.format(fmtD)}"
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth().statusBarsPadding().padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { onBackFromDrill(); typeFilter = null }) {
                                        Icon(
                                            Icons.Rounded.ChevronLeft,
                                            contentDescription = "Back to range totals",
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            drill.title,
                                            style = MaterialTheme.typography.titleMediumEmphasized,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            spanLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    // Same filter/sort panel as the month view
                                    // (roadmap #5): the drilldown header replaced
                                    // the MonthHeader (and its filter icon), so
                                    // without this button sorting would be
                                    // unreachable from a drilldown. Inside the
                                    // panel the drilldown shows Sort only.
                                    IconButton(
                                        modifier = Modifier
                                            .focusRequester(filterButtonFocus)
                                            .semantics { contentDescription = if (showFilter) "Hide filters" else "Filters" },
                                        onClick = {
                                            showFilter = !showFilter
                                            if (!showFilter) search = ""
                                        },
                                    ) {
                                        Icon(
                                            Icons.Rounded.FilterList,
                                            contentDescription = null,
                                            tint = if (search.isNotBlank() || typeFilter != null || detailsSort != DetailsSort.NEWEST_FIRST) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                            // Header: shared MonthHeader, identical to the Statistics tab.
                            MonthHeader(
                                modifier = Modifier.statusBarsPadding(),
                                year = year,
                                month = month,
                                onPrev = { if (month == 1) stepTo(year - 1, 12) else stepTo(year, month - 1) },
                                onNext = { if (month == 12) stepTo(year + 1, 1) else stepTo(year, month + 1) },
                                onMonthClick = { monthPicker = true },
                                trailing = {
                                    IconButton(
                                        modifier = Modifier
                                            .focusRequester(filterButtonFocus)
                                            .semantics { contentDescription = if (showFilter) "Hide filters" else "Filters" },
                                        onClick = {
                                            showFilter = !showFilter
                                            if (!showFilter) search = ""
                                        },
                                    ) {
                                        Icon(
                                            Icons.Rounded.FilterList,
                                            contentDescription = null,
                                            tint = if (search.isNotBlank() || typeFilter != null || detailsSort != DetailsSort.NEWEST_FIRST || dayFromDay > 0L || dayToDay > 0L) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                            }

                            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                                // The filter panel drops out of the header: it grows
                                // downward from the filter icon's edge and collapses
                                // back into it, so the icon reads as the thing that
                                // produced it rather than the panel just appearing.
                                AnimatedVisibility(
                                    visible = showFilter,
                                    enter = if (headerMotionAllowed) {
                                        expandVertically(
                                            animationSpec = springDefaultSpatial(),
                                            expandFrom = Alignment.Top,
                                        ) + fadeIn(tween(160))
                                    } else {
                                        EnterTransition.None
                                    },
                                    exit = if (headerMotionAllowed) {
                                        shrinkVertically(
                                            animationSpec = tween(200, easing = FastOutLinearInEasing),
                                            shrinkTowards = Alignment.Top,
                                        ) + fadeOut(tween(130))
                                    } else {
                                        ExitTransition.None
                                    },
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    // Short windows (B-16): the panel is capped to the
                                    // height left below the month bar and scrolls inside
                                    // itself, so with the IME up (a deliberate search tap)
                                    // every control stays reachable instead of being
                                    // clipped under the keyboard. Tall windows: maxHeight
                                    // is large, the cap never bites, layout unchanged.
                                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                                        val panelMaxHeight = (maxHeight - 8.dp).coerceAtLeast(96.dp)
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            // Translucent so the frosted header behind it
                                            // stays visible instead of reading as a flat
                                            // opaque block pasted over the blur.
                                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = panelMaxHeight)
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(12.dp),
                                            ) {
                                            // Search + type filter are month-view
                                            // controls. In a drilldown the span
                                            // predicate owns the list (and a locked
                                            // side owns the card), so the panel
                                            // there carries Sort only (roadmap #5).
                                            if (!drilling) {
                                            val biv1 = remember { BringIntoViewRequester() }
                                            val bivScope1 = rememberCoroutineScope()
                                            OutlinedTextField(
                                                value = search,
                                                onValueChange = { search = it },
                                                placeholder = { Text("Search transactions") },
                                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                                trailingIcon = {
                                                    if (search.isNotEmpty()) {
                                                        IconButton(onClick = { search = "" }) {
                                                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                                        }
                                                    }
                                                },
                                                singleLine = true,
                                                shape = MaterialTheme.shapes.large,
                                                modifier = Modifier.fillMaxWidth()
                                                    .focusRequester(searchFocus)
                                                    .bringIntoViewRequester(biv1)
                                                .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } }
                                            )

                                            Spacer(Modifier.height(8.dp))
                                            // One switcher instead of four chips — the
                                            // same control Manage uses, so the app has
                                            // one way of saying "pick one of these".
                                            EzSegmentedTabs(
                                                labels = listOf("All", "Expense", "Income", "Transfer"),
                                                selectedIndex = when (typeFilter) {
                                                    null -> 0
                                                    Tx.TYPE_EXPENSE -> 1
                                                    Tx.TYPE_INCOME -> 2
                                                    else -> 3
                                                },
                                                onSelect = { index ->
                                                    typeFilter = when (index) {
                                                        1 -> Tx.TYPE_EXPENSE
                                                        2 -> Tx.TYPE_INCOME
                                                        3 -> Tx.TYPE_TRANSFER
                                                        else -> null
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            )

                                            Spacer(Modifier.height(12.dp))
                                            // Exact-day range inside the displayed
                                            // month. The picker is clamped to this
                                            // month (selectableMonths below); the
                                            // two ends clamp each other like Range.
                                            Text(
                                                "Days",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            val dayFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                DayFilterChip(
                                                    label = "From",
                                                    value = dayFrom?.format(dayFmt) ?: "Any day",
                                                    onClick = { dayPickTarget = 0; dayPickerOpen = true },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                DayFilterChip(
                                                    label = "To",
                                                    value = dayTo?.format(dayFmt) ?: "Any day",
                                                    onClick = { dayPickTarget = 1; dayPickerOpen = true },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (dayFrom != null || dayTo != null) {
                                                TextButton(
                                                    onClick = {
                                                        AmountMotion.expectChange()
                                                        dayFromDay = 0L
                                                        dayToDay = 0L
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) { Text("Clear days") }
                                            }
                                            } // !drilling

                                            Spacer(Modifier.height(12.dp))
                                            // Sort (roadmap #5): the same segmented
                                            // idiom as the type filter above, shared
                                            // by the month view, search results and
                                            // drilldowns. Amount sorts flatten the
                                            // day cards into one card (see DetailsSort).
                                            Text(
                                                "Sort by",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            EzSegmentedTabs(
                                                labels = DetailsSort.entries.map { it.label },
                                                selectedIndex = detailsSort.ordinal,
                                                onSelect = { sortOrdinal = it },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            }
                                        }
                                    }
                                }
                                // Net cards moved INTO the LazyColumn (0.94.11,
                                // owner): they scroll with the page now; the block
                                // lives verbatim as list item 0 below (same motion,
                                // filter, odometer, collapse behaviours).
                                // Air above the chip slot (0.94.14): was 16dp and,
                                // with the cards gone from the header, read as a
                                // void between month row and first card. 6dp now.
                                Spacer(Modifier.height(6.dp))
                                // One line for every reconciliation, same words as
                                // Home: a fetch in flight while rows are already on
                                // screen (a cold month, a write elsewhere, a delete)
                                // and a fetch that failed. The hand-rolled spinner
                                // said "Loading…" over rows that were already there,
                                // which read as a bug — nothing is being loaded, the
                                // rows are on screen and being checked against the
                                // server.
                                val chipBusy = loading || syncing || startupSyncText != null || (queueText != null && !queueFailed)
                                // Always composed in the header column, animated
                                // in/out (0.90.7): expanding/shrinking here grows
                                // the header, whose measured height already pushes
                                // the list below down/up — no slot jump either way.
                                AnimatedVisibility(
                                    visible = chipBusy || queueText != null || staleChipVisible(showingCache, false, error) || error != null,
                                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
                                ) {
                                    if (chipBusy || queueText != null || staleChipVisible(showingCache, false, error)) {
                                        StaleChip(
                                            showingCache = true,
                                            refreshing = chipBusy,
                                            // A fetch in flight is a sync, not another
                                            // failure: the offline line is only the
                                            // truth when nothing is in flight.
                                            error = if (chipBusy) null else if (queueFailed) queueText else error,
                                            refreshingText = startupSyncText ?: queueText ?: "Syncing\u2026",
                                            // Room under the line before the net
                                            // card (owner, Dec 23): 5 dp read as
                                            // glued to it.
                                            modifier = Modifier.padding(bottom = 10.dp),
                                        )
                                    } else if (error != null) {
                                        Text(
                                            error!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                        )
                                    }
                                }
                                // Coverage chip (0.91.2): a fact about the
                                // search, in the header's persistent slot
                                // beside the StaleChip — same animated
                                // expand/fade, own invocation. It used to be
                                // list item 0, where the live-height lag
                                // painted it over the status area.
                                AnimatedVisibility(
                                    visible = searching,
                                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
                                ) {
                                    InfoChip(searchCoverageLine(cachedMonths))
                                }
                                // Drilldown chip (0.92.0): predicate + span
                                // coverage, X returns to the month view.
                                // Coverage only, full width (0.92.2): the
                                // predicate lives in the header bar now, and
                                // the old ✕-beside-chip row (48dp touch target)
                                // padded dead air above/below the text and
                                // squeezed it into truncating sooner.
                                AnimatedVisibility(
                                    visible = drilling,
                                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
                                ) {
                                    InfoChip(rangeCoverageText(drillCoverage))
                                }
                                // (trailing header spacer removed 0.94.14 \u2014 gap)
                            }
                        }
                    }
                }
            }
        }
    }

    // Month picker is rendered by AppRoot outside the blur source.

    selected?.let { tx ->
        TxDetailSheet(
            tx = tx,
            repository = repo,
            onDismiss = { selected = null },
            onEdit = {
                selected = null
                if (tx.editable) onEdit(tx)
            },
            onDelete = {
                selected = null
                confirmDelete = tx
            },
        )
    }

    if (monthPicker) {
        MonthPickerOverlay(
            year = year,
            month = month,
            onSelect = { y, m -> stepTo(y, m) },
            onClose = { monthPicker = false },
            bottomInset = pad.calculateBottomPadding(),
        )
    }

    if (dayPickerOpen) {
        // Exact-day picker clamped to the displayed month: every other
        // month is unselectable in the overlay, and the pick is clamped
        // again here so the filter can never leave the month on screen.
        val monthStart = LocalDate.of(year, month, 1)
        DayPickerOverlay(
            date = if (dayPickTarget == 0) {
                dayFrom ?: monthStart
            } else {
                dayTo ?: monthStart
            },
            selectableMonths = setOf("$year-$month"),
            singleMonth = true,
            onSelect = { picked ->
                AmountMotion.expectChange()
                val clamped = picked.coerceIn(monthStart, monthStart.withDayOfMonth(monthStart.lengthOfMonth()))
                if (dayPickTarget == 0) {
                    dayFromDay = clamped.toEpochDay()
                    if (dayToDay > 0L && dayToDay < clamped.toEpochDay()) dayToDay = clamped.toEpochDay()
                } else {
                    dayToDay = clamped.toEpochDay()
                    if (dayFromDay > 0L && dayFromDay > clamped.toEpochDay()) dayFromDay = clamped.toEpochDay()
                }
            },
            onClose = { dayPickerOpen = false },
            bottomInset = pad.calculateBottomPadding(),
        )
    }
    confirmDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete transaction?") },
            text = {
                // The tx's own currency when known (full multi-currency);
                // the ledger scale/code remain the fallback, so the
                // single-currency dialog is unchanged.
                val txCode = tx.effectiveSourceCurrency(accountCurrencies, repo.currency)
                val scale = txCode.takeIf { it.isNotBlank() }?.let { Money.decimalPlaceOrNull(it) } ?: dp
                if (scale == null) {
                    Text(tx.categoryName ?: typeLabel(tx.type))
                } else {
                    AmountText(
                        minor = tx.sourceAmount,
                        decimalPlace = scale,
                        prefix = "${tx.categoryName ?: typeLabel(tx.type)} · ",
                        suffix = currencySuffix(txCode.ifBlank { repo.currency }),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        maxLines = 3,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = null
                        deletingIds = deletingIds + tx.id
                        scope.launch {
                            try {
                                Debug.log("transactions", "delete id=${tx.id}")
                                // Soft delete (0.106.0): mirror row leaves now;
                                // the server/queue/local commit waits for the
                                // undo window so the banner can cancel it.
                                repo.deleteTransaction(tx)
                                // A snapshot search list does not observe the
                                // mirror; drop the hit now (a refusal restores
                                // it on the next keystroke).
                                hits = hits?.filter { it.id != tx.id }
                                drillHits = drillHits?.filter { it.id != tx.id }
                                onNotice(
                                    NoticeInfo(
                                        title = "Transaction deleted",
                                        detail = deletedTxLine(tx, is24h),
                                        positive = false,
                                        negative = true,
                                        amountMinor = tx.sourceAmount,
                                        amountDp = tx.effectiveSourceCurrency(accountCurrencies, repo.currency)
                                            .takeIf { it.isNotBlank() }
                                            ?.let { Money.decimalPlaceFor(it) } ?: dp ?: 2,
                                        amountCurrency = tx.effectiveSourceCurrency(accountCurrencies, repo.currency)
                                            .ifBlank { repo.currency },
                                        undoTxId = tx.id,
                                        durationMs = io.github.osamaxz0.ezbooknative.data.DELETE_UNDO_WINDOW_MS,
                                    ),
                                )
                                Debug.log("transactions", "deleted id=${tx.id} ok")
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                Debug.log("transactions", "delete id=${tx.id} failed ${e::class.simpleName}: ${e.message}")
                                onNotice(
                                    NoticeInfo(
                                        title = "Delete failed",
                                        detail = "${deletedTxLine(tx, is24h)} \u2014 " + FriendlyError.of(e, "Delete failed"),
                                        positive = false,
                                        negative = true,
                                        icon = Icons.Rounded.Warning,
                                    ),
                                )
                            } finally {
                                deletingIds = deletingIds - tx.id
                            }
                        }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

/** From/To endpoint chip for the exact-day filter — RangeEndpointChip's idiom. */
@Composable
private fun DayFilterChip(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Fill steps UP from the panel: this chip sits on a surfaceContainerLow
    // panel, where the Range chip's Low fill (drawn on the screen background)
    // would vanish into it (owner A15 look, 0.94.1).
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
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
 * The flattened amount-sorted list (roadmap #5): one card, no day
 * separators — day headings would contradict an amount order. Rows keep
 * their usual subtitle, led with the calendar day (`dayLabel`) because in
 * a flat cross-month/search list time-of-day alone cannot identify a row.
 * Mirrors [DayGroupCard]'s chrome (header row, dividers, probe-free rows)
 * without its date/net header semantics.
 */
@Composable
private fun FlatAmountCard(
    txs: List<Tx>,
    sort: DetailsSort,
    decimalPlace: Int,
    currency: String?,
    onTxClick: (Tx) -> Unit,
    deletingIds: Set<Long> = emptySet(),
    pendingByTx: Map<Long, PendingState> = emptyMap(),
    accountCurrencies: Map<Long, String> = emptyMap(),
) {
    EzCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when (sort) {
                    DetailsSort.AMOUNT_HIGH_TO_LOW -> "Largest amounts first"
                    DetailsSort.AMOUNT_LOW_TO_HIGH -> "Smallest amounts first"
                    else -> "By amount"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${txs.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(color = ezExtra.cardBorder)
        val multiCcy = LedgerRepo.txTotalsByCurrency(txs, accountCurrencies, currency).size > 1
        txs.forEachIndexed { index, tx ->
            TxRow(
                tx, decimalPlace, currency,
                onClick = { onTxClick(tx) },
                deleting = tx.id in deletingIds,
                pending = pendingByTx[tx.id],
                dayLabel = true,
                accountCurrencies = accountCurrencies,
                showCurrencyCode = multiCcy,
            )
            if (index != txs.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 72.dp, end = 18.dp),
                    color = ezExtra.cardBorder.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/**
 * What a cross-month search (0.91.0) can see: only months this device has
 * opened are in the mirror. Says so plainly instead of silently missing
 * never-cached months — opening one loads it and it joins the next search.
 */
private fun searchCoverageLine(months: List<String>): String {
    if (months.isEmpty()) return "No cached months to search yet — open a month to load it."
    val fmt = java.time.format.DateTimeFormatter.ofPattern("MMM yyyy")
    // Numeric sort (0.91.2): the raw "yyyy-M" strings sort lexicographically,
    // which puts "2026-10" before "2026-9" — the coverage line read
    // "(Oct 2026 – Sep 2026)". Year*12+month is the true order.
    val keys = months.mapNotNull { ym ->
        runCatching {
            val parts = ym.split("-")
            parts[0].toInt() * 12 + parts[1].toInt()
        }.getOrNull()
    }.sorted()
    // Inverse of year*12+month with month in 1..12: December's key ends in
    // 0 mod 12, so plain /12 and %12 gave month 0 and crashed (0.91.2
    // shipped broken; fixed in 0.91.3).
    val labels = keys.map { key ->
        java.time.YearMonth.of((key - 1) / 12, (key - 1) % 12 + 1).format(fmt)
    }
    return if (labels.size == 1) {
        "Searching 1 cached month (${labels.single()})"
    } else {
        "Searching ${labels.size} cached months (${labels.first()} – ${labels.last()})"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TxDetailSheet(
    tx: Tx,
    repository: LedgerRepo,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val dp = repository.decimalPlace
    // Per-side currencies (full multi-currency): headline + Received each
    // draw at their own side's scale/code — a transfer crossing
    // currencies has two different amounts in two different currencies.
    // Resolution: tx's own code → account join → ledger code; identical
    // to the old repo.currency rendering when they all agree.
    val sheetAccountCurrencies = remember(repository, tx.id) {
        repository.cachedAccounts().orEmpty().associate { it.id to it.currency }
    }
    val srcCode = tx.effectiveSourceCurrency(sheetAccountCurrencies, repository.currency)
    val srcScale = srcCode.takeIf { it.isNotBlank() }?.let { Money.decimalPlaceOrNull(it) } ?: dp
    val dstCode = tx.effectiveDestinationCurrency(sheetAccountCurrencies, repository.currency)
    val dstScale = dstCode.takeIf { it.isNotBlank() }?.let { Money.decimalPlaceOrNull(it) } ?: dp
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Bytes awaiting a 26–28 SAF destination. Held here rather than inside the
    // viewer because the viewer closes when the picker takes over the screen.
    var saveDocPending by remember { mutableStateOf<ByteArray?>(null) }
    // The AppRoot presenter (0.92.17) renders the viewer above the Scaffold; this sheet only
    // requests it, and registers its SAF hand-off so the host's Save reaches the launcher below.
    // Captured here in the sheet body (outside the dialog content) so the closure still works
    // when invoked from inside the ModalBottomSheet dialog window (0.92.18).
    val photoPresenter = LocalPhotoPresenter.current
    SideEffect {
        photoPresenter?.onSavePick = { bytes, _ -> saveDocPending = bytes }
    }
    // Offline-queue status for this row (0.92.21): the queued op (if any)
    // drives the status block below the photos; refreshed on every change.
    val pendingOp by produceState<io.github.osamaxz0.ezbooknative.data.db.PendingOpEntity?>(null, tx.id, repository) {
        value = repository.pendingOp(tx.id)
        repository.pendingFlow().collect { value = repository.pendingOp(tx.id) }
    }
    var showConflict by remember(tx.id) { mutableStateOf(false) }
    var showDiscardConfirm by remember(tx.id) { mutableStateOf(false) }
    // Fresh picture URLs on open (0.90.16): mirror rows rebuild URLs with the
    // sign-in token, which the media endpoint rejects — it needs the derived
    // picture token only a rich fetch mints.
    var freshPics by remember(tx.id) { mutableStateOf(tx.pictures) }
    LaunchedEffect(tx.id) {
        if (tx.pictures.isNotEmpty()) {
            freshPics = repository.freshPictures(tx)
        }
    }
    // Cached picture bytes (0.90.48): thumbnails render from disk instantly
    // (no network wait, works offline); the fresh-URL fetch above still runs
    // for the viewer/save path, and bytes are (re)stored from it in the
    // background — replaced only when the SHA-256 differs.
    var cachedFiles by remember(tx.id) {
        mutableStateOf(tx.pictures.associate { pic ->
            pic.id to PictureStore.read(ctx, repository.motionScope, pic.id)?.file
        })
    }
    LaunchedEffect(freshPics, tx.id) {
        freshPics.forEach { pic ->
            runCatching {
                val bytes = withContext(Dispatchers.IO) { repository.fetchPictureBytes(pic.url) }
                if (bytes != null && bytes.isNotEmpty()) {
                    val changed = withContext(Dispatchers.IO) {
                        PictureStore.store(ctx, repository.motionScope, pic.id, bytes, pic.originalUrl)
                    }
                    if (changed) {
                        cachedFiles = cachedFiles +
                            (pic.id to PictureStore.read(ctx, repository.motionScope, pic.id)?.file)
                    }
                }
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        // Close via the sheet's own hide (0.90.44): calling onDismiss
        // directly unmounted the sheet instantly — an abrupt pop with no
        // settle, unlike scrim-tap/back which animate through sheetState.
        val closeAnimated: () -> Unit = {
            scope.launch {
                runCatching { sheetState.hide() }
                onDismiss()
            }
        }
        // Actions are pinned below the scrolling detail body (0.104.6, B-15):
        // in a short landscape window the body fills the sheet, and Edit /
        // Delete / Close used to end up below the fold with no scroll hint.
        Column(
            Modifier
                .fillMaxWidth()
                // imePadding BEFORE the scroll split: shrink both the scroll
                // viewport and the pinned footer above the IME, rather than
                // padding the scrollable content.
                .imePadding(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    // fill = false: a short body keeps the sheet wrapped to its
                    // content; a tall one takes the space left over the pinned
                    // footer and scrolls inside it.
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(tx)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        tx.categoryName ?: typeLabel(tx.type),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                srcScale?.let { scale ->
                    AmountText(
                        tx.sourceAmount,
                        scale,
                        prefix = if (tx.sourceAmount != 0L && tx.isIncome) "+" else if (tx.sourceAmount != 0L && tx.isExpense) "-" else "",
                        color = when {
                            tx.isIncome -> ezExtra.income
                            tx.isExpense -> ezExtra.expense
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    srcCode.ifBlank { repository.currency }.takeIf { !it.isNullOrBlank() }?.let { code ->
                        Text(
                            code,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = ezExtra.cardBorder)
                Spacer(Modifier.height(16.dp))

                DetailLine("Type", typeLabel(tx.type))
                DetailLine(
                    "Date",
                    tx.local.format(
                        io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter(
                            "EEEE, d MMM yyyy · " +
                                io.github.osamaxz0.ezbooknative.core.TimePrefs.pattern(
                                    io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(ctx),
                                ),
                        ),
                    ),
                )
                DetailLine("Account", tx.accountName ?: "—")
                if (tx.isTransfer) {
                    DetailLine("To", tx.destinationAccountName ?: "—")
                    if (dstScale != null) tx.destinationAmount?.let {
                        DetailAmountLine("Received", it, dstScale, dstCode.ifBlank { repository.currency })
                    }
                }
                if (tx.categoryName != null) DetailLine("Category", tx.categoryName)
                if (tx.tags.isNotEmpty()) {
                    DetailLine("Tags", tx.tags.joinToString("   ") { it.name })
                }
                if (tx.comment.isNotBlank()) DetailLine("Note", tx.comment, rtl = isRtlText(tx.comment))
                if (freshPics.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Photos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        freshPics.forEachIndexed { tappedIndex, picture ->
                            // Loading state drives a spinner on top of the fallback
                            // glyph. Without it an empty tile is indistinguishable
                            // from a picture that will never arrive.
                            // Keyed by picture id (0.90.50): keying by URL reset
                            // this to true when the fresh-URL mint landed, and if
                            // Coil then served the disk file from memory without
                            // re-firing onSuccess, the spinner never cleared.
                            // A cached file starts settled — disk paint is fast
                            // and must not spin behind a scrim at all.
                            val cachedFile = cachedFiles[picture.id]
                            var loading by remember(picture.id, cachedFile) {
                                mutableStateOf(cachedFile == null)
                            }
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .photoSource(picture.id.toString(), cornerRadius = 12.dp)
                                    .graphicsLayer {
                                        alpha = if (PhotoZoomSources.shared.isHidden(picture.id.toString())) 0f else 1f
                                    }
                                    .clickable {
                                        // The whole gallery, opening on the tapped photo (paging,
                                        // A3): every picture's target + thumbnail source id, so
                                        // the viewer can page between them and a close from any
                                        // page lands on that page's thumbnail above.
                                        // No local fallback host (0.92.18): a viewer hosted inside this
                                        // sheet would render in the activity window, i.e. UNDER the
                                        // sheet's dialog window. AppRoot always provides the presenter
                                        // (both callers compose inside its CompositionLocalProvider).
                                        photoPresenter?.present?.invoke(
                                            freshPics.map { pic ->
                                                val f = cachedFiles[pic.id]
                                                PhotoPage(
                                                    target = if (f != null) PhotoTarget.File(f) else PhotoTarget.Url(pic.url),
                                                    sourceId = pic.id.toString(),
                                                )
                                            },
                                            tappedIndex,
                                            "tx-${tx.id}",
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                // Shown when the URL cannot be authenticated (API-token
                                // accounts have no media token) or fails to load.
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(28.dp),
                                )
                                AsyncImage(
                                    // Disk copy first (0.90.48): instant + offline;
                                    // the signed URL only before the first fetch.
                                    model = cachedFiles[picture.id] ?: picture.url,
                                    contentDescription = "Transaction photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    onLoading = { loading = true },
                                    onSuccess = { loading = false },
                                    onError = { loading = false },
                                )
                                if (loading) {
                                    // A translucent scrim keeps the spinner legible
                                    // over whatever part of the image has arrived.
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                pendingOp?.let { op ->
                    val pState = runCatching { PendingState.valueOf(op.state) }.getOrDefault(PendingState.PENDING)
                    val bad = pState == PendingState.FAILED || pState == PendingState.CONFLICT
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = ezExtra.cardBorder)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (bad) Icons.Rounded.Warning else Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (pState) {
                                PendingState.PENDING -> "Waiting to sync"
                                PendingState.PUSHING -> "Syncing…"
                                PendingState.FAILED -> "Couldn't sync"
                                PendingState.CONFLICT -> "Changed on the server too"
                            },
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    op.error?.takeIf { it.isNotBlank() }?.let { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pState == PendingState.CONFLICT) {
                            SquishButton(onClick = { showConflict = true }) { Text("Review change") }
                        } else {
                            OutlinedButton(onClick = { repository.triggerSync() }) { Text("Sync now") }
                        }
                        TextButton(onClick = { showDiscardConfirm = true }) {
                            Text("Discard queued change", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                val lat = tx.latitude
                val lng = tx.longitude
                if (lat != null && lng != null) {
                    LocationDetailLine(lat, lng) { openInMaps(ctx, lat, lng) }
                }

                Spacer(Modifier.height(12.dp))
            }
            // Pinned actions (0.104.6, B-15): always on screen, never below the
            // body's scroll fold.
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp, bottom = 28.dp),
            ) {
                if (tx.editable) {
                    SquishButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit transaction")
                    }
                }
                Spacer(Modifier.height(if (tx.editable) 10.dp else 0.dp))
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.width(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = closeAnimated, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard queued change?") },
            text = { Text("Your offline change to this transaction will be thrown away. The server copy (or lack of one) stays as it is.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        scope.launch {
                            repository.discardPending(tx.id)
                            onDismiss()
                        }
                    },
                ) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Keep") }
            },
        )
    }
    if (showConflict) {
        ConflictSheet(tx = tx, repository = repository, onDismiss = { showConflict = false })
    }
    // 26–28 only. ACTION_CREATE_DOCUMENT returns a document URI that is
    // writable, so the bytes the viewer already fetched are written straight to
    // it once the user picks a destination. On API 29+ MediaStore handles the
    // save and this launcher is never fired.
    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg"),
    ) { uri ->
        val pending = saveDocPending
        saveDocPending = null
        if (uri != null && pending != null) {
            scope.launch {
                val ok = writePhotoToUri(ctx, uri, pending)
                Toast.makeText(
                    ctx,
                    if (ok) "Photo saved" else "Could not save the photo",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    LaunchedEffect(saveDocPending) {
        if (saveDocPending != null) {
            createDoc.launch("ezbook-${System.currentTimeMillis()}.jpg")
        }
    }
}

/**
 * Offline-queue conflict resolution (0.92.21): the queued edit/delete was
 * based on a server copy that has since changed. Shows mine vs server side
 * by side (differing fields flagged) and lets the owner pick the winner.
 * Creates never conflict; a gone server copy offers discard/recreate-by-discard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConflictSheet(
    tx: Tx,
    repository: LedgerRepo,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dp = repository.decimalPlace ?: 2
    var server by remember(tx.id) { mutableStateOf<Tx?>(null) }
    var loaded by remember(tx.id) { mutableStateOf(false) }
    LaunchedEffect(tx.id) {
        server = repository.fetchServerTx(tx.id)
        loaded = true
    }
    // "Yours" is the queued write, never the mirror row (F7): by the time a
    // conflict is reviewed the mirror may already hold the server copy (a
    // reconnect refetch replaced the optimistic row), which made both columns
    // read the same. The queue payload is what "Keep mine" will push, so it is
    // what the owner must see.
    val op by produceState<io.github.osamaxz0.ezbooknative.data.db.PendingOpEntity?>(null, tx.id, repository) {
        value = repository.pendingOp(tx.id)
    }
    val isDelete = op?.kind == "DELETE"
    val preview = remember(op?.opId, op?.payloadJson) { queuedPreview(op?.payloadJson) }
    // The op's base snapshot names the ids the payload itself only carries as
    // numbers - used only when the payload still points at that same id.
    val base = remember(op?.opId, op?.baseJson) {
        op?.baseJson?.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }
    }
    fun baseStr(key: String): String? =
        base?.let { if (!it.has(key) || it.isNull(key)) null else it.optString(key).ifBlank { null } }
    fun baseId(key: String): Long? =
        base?.let { if (!it.has(key) || it.isNull(key)) null else it.optString(key).toLongOrNull() }
    val accounts = remember(repository) { repository.cachedAccounts().orEmpty() }
    val cats = remember(repository, preview?.type) {
        preview?.type?.let { repository.cachedCategories(it) }.orEmpty()
    }
    fun resolvedName(id: Long?, cached: String?, baseKey: String, baseNameKey: String): String? = when {
        id == null -> null
        cached != null -> cached
        id == baseId(baseKey) -> baseStr(baseNameKey)
        else -> null
    }
    val mineCategory = resolvedName(
        preview?.categoryId,
        cats.firstOrNull { it.id == preview?.categoryId }?.displayName,
        "categoryId",
        "categoryName",
    )
    val mineAccount = resolvedName(
        preview?.sourceAccountId,
        accounts.firstOrNull { it.id == preview?.sourceAccountId }?.name,
        "sourceAccountId",
        "accountName",
    )
    val mineDestination = resolvedName(
        preview?.destinationAccountId,
        accounts.firstOrNull { it.id == preview?.destinationAccountId }?.name,
        "destinationAccountId",
        "destinationAccountName",
    )
    @Composable
    fun fieldRow(label: String, mineText: String, serverText: String, differ: Boolean) {
        Spacer(Modifier.height(10.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                mineText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (differ) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                serverText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (differ) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                if (isDelete) "Deleted offline, changed on server" else "Changed in two places",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isDelete) {
                    "You deleted this while offline, but the server copy changed since."
                } else {
                    "Your offline version and the server copy both changed. Pick which one wins."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            if (!loaded) {
                CircularProgressIndicator(Modifier.size(28.dp))
            } else {
                Row(Modifier.fillMaxWidth()) {
                    Text("Yours", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("Server", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                }
                val srv = server
                val mineAmount = preview?.amountMinor
                val mineDestAmount = preview?.destinationAmountMinor
                val mineAmountText = when {
                    isDelete -> "Deleted"
                    mineAmount == null -> "—"
                    mineDestAmount != null && mineDestAmount != mineAmount ->
                        "${Money(mineAmount, dp).format()} → ${Money(mineDestAmount, dp).format()}"
                    else -> Money(mineAmount, dp).format()
                }
                val serverAmountText = when {
                    srv == null -> "Gone"
                    srv.destinationAmount != null && srv.destinationAmount != srv.sourceAmount ->
                        "${Money(srv.sourceAmount, dp).format()} → ${Money(srv.destinationAmount, dp).format()}"
                    else -> Money(srv.sourceAmount, dp).format()
                }
                fieldRow(
                    "Amount",
                    mineAmountText,
                    serverAmountText,
                    isDelete || mineAmount != srv?.sourceAmount || mineDestAmount != srv?.destinationAmount,
                )
                fieldRow(
                    "Category",
                    when {
                        isDelete -> "Deleted"
                        preview == null -> "—"
                        preview.categoryId == null -> "None"
                        else -> mineCategory ?: "Category #${preview.categoryId}"
                    },
                    // Both columns through the same cached list: equal ids must
                    // read equally, or a shared category looks like a diff.
                    cats.firstOrNull { it.id == srv?.categoryId }?.displayName
                        ?: srv?.categoryName ?: "Gone",
                    isDelete || preview?.categoryId != srv?.categoryId,
                )
                val mineAccountText = when {
                    isDelete -> "Deleted"
                    preview == null -> "—"
                    preview.sourceAccountId == null -> "None"
                    mineDestination != null -> "${mineAccount ?: "#${preview.sourceAccountId}"} → $mineDestination"
                    else -> mineAccount ?: "Account #${preview.sourceAccountId}"
                }
                val serverAccountText = when {
                    srv == null -> "Gone"
                    srv.destinationAccountName != null -> "${srv.accountName ?: "?"} → ${srv.destinationAccountName}"
                    else -> srv.accountName ?: "?"
                }
                fieldRow(
                    "Account",
                    mineAccountText,
                    serverAccountText,
                    isDelete || preview?.sourceAccountId != srv?.sourceAccountId ||
                        preview?.destinationAccountId != srv?.destinationAccountId,
                )
                fieldRow(
                    "Comment",
                    if (isDelete) "Deleted" else preview?.comment?.ifBlank { "—" } ?: "—",
                    srv?.comment?.ifBlank { "Gone" } ?: "Gone",
                    isDelete || (preview?.comment ?: "") != (srv?.comment ?: ""),
                )
                fieldRow(
                    "Photos",
                    if (isDelete) "Deleted" else preview?.pictureCount?.toString() ?: "—",
                    srv?.pictures?.size?.toString() ?: "Gone",
                    isDelete || preview?.pictureCount != srv?.pictures?.size,
                )
                if (srv == null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "The server copy is gone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            SquishButton(
                onClick = {
                    scope.launch {
                        repository.resolveConflict(tx.id, true, server)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (isDelete) "Delete anyway" else "Keep mine") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        repository.resolveConflict(tx.id, false, server)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (isDelete) "Keep server row" else "Use server version") }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Decide later") }
        }
    }
}

/**
 * Full-screen photo with pinch-to-zoom, double-tap-to-zoom and one-finger pan.
 *
 * Hand-rolled rather than pulled from a library (`graphics-transform`): the
 * whole interaction is a scale + offset pair under `detectTransformGestures`,
 * and a new dependency here would need its own decompile-and-verify pass.
 *
 * The dismissable scrim sits *below* the image and the image consumes its own
 * pointer input, so a pan does not close the viewer — only a tap outside the
 * picture does.
 */
@Composable
private fun DetailLine(label: String, value: String, rtl: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = if (rtl) TextDirection.Rtl else TextDirection.Ltr),
            // Explicit Left/Right, not Start/End: End resolves to the *opposite*
            // side of an RTL paragraph, which pushed Arabic notes back to the left.
            textAlign = if (rtl) TextAlign.Right else TextAlign.Left,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Coordinates are shown exactly as captured — no reverse geocoding, so there is
 * nothing to be wrong or out of date. Tapping hands the point to the device's
 * map app.
 */
@Composable
private fun LocationDetailLine(
    latitude: Double,
    longitude: Double,
    onOpen: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Location",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp),
        )
        Text(
            formatCoordinates(latitude, longitude),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Rounded.Map,
            contentDescription = "Open in maps",
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun openInMaps(ctx: android.content.Context, latitude: Double, longitude: Double) {
    val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

@Composable
private fun DetailAmountLine(
    label: String,
    minor: Long,
    decimalPlace: Int,
    currency: String?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp),
        )
        AmountText(
            minor = minor,
            decimalPlace = decimalPlace,
            suffix = currencySuffix(currency),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
    }
}
