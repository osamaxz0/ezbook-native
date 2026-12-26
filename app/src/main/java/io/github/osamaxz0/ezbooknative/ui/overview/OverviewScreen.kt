package io.github.osamaxz0.ezbooknative.ui.overview

import io.github.osamaxz0.ezbooknative.core.AmountMotion
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import io.github.osamaxz0.ezbooknative.ui.icons.CalendarMonth
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import io.github.osamaxz0.ezbooknative.ui.icons.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.layout.onSizeChanged
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.PendingState
import io.github.osamaxz0.ezbooknative.ui.components.AmountText
import io.github.osamaxz0.ezbooknative.ui.components.EmptyState
import io.github.osamaxz0.ezbooknative.ui.components.AssetSummaryCard
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.FrostedHeader
import io.github.osamaxz0.ezbooknative.ui.EzHaptics
import io.github.osamaxz0.ezbooknative.ui.components.MonthPickerOverlay
import io.github.osamaxz0.ezbooknative.ui.components.RefreshBox
import io.github.osamaxz0.ezbooknative.ui.components.rememberPullFlingBehavior
import io.github.osamaxz0.ezbooknative.ui.components.RefreshOutcome
import io.github.osamaxz0.ezbooknative.ui.components.RefreshResult
import io.github.osamaxz0.ezbooknative.ui.components.rememberHazeState
import io.github.osamaxz0.ezbooknative.ui.components.rememberOverlayBlur
import io.github.osamaxz0.ezbooknative.ui.components.SectionHeader
import io.github.osamaxz0.ezbooknative.ui.components.ErrorBanner
import io.github.osamaxz0.ezbooknative.ui.components.StaleChip
import io.github.osamaxz0.ezbooknative.ui.components.staleChipVisible
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.TxRow
import io.github.osamaxz0.ezbooknative.ui.components.typeLabel
import io.github.osamaxz0.ezbooknative.ui.components.currencySuffix
import io.github.osamaxz0.ezbooknative.ui.components.deletedTxLine
import androidx.compose.material.icons.rounded.Warning
import io.github.osamaxz0.ezbooknative.ui.transactions.TxDetailSheet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.core.PrivacyMode
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.OfflineException
import io.github.osamaxz0.ezbooknative.core.Money
import java.time.LocalDate
import java.time.YearMonth

/** Saveable YearMonth for the month picker target (0.92.14, bughunt #4). */
private val YearMonthSaver = listSaver(
    save = { listOf(it.year, it.monthValue) },
    restore = { YearMonth.of(it[0], it[1]) },
)

@Composable
fun OverviewScreen(
    repo: LedgerRepo,
    pad: androidx.compose.foundation.layout.PaddingValues,
    onOpenDetails: () -> Unit,
    onOpenAccount: (io.github.osamaxz0.ezbooknative.data.Account) -> Unit,
    onEditTransaction: (io.github.osamaxz0.ezbooknative.data.Tx) -> Unit,
    onAdd: () -> Unit,
    onOpenAccounts: (androidx.compose.ui.geometry.Rect?) -> Unit = {},
    reloadToken: Int = 0,
    /** Startup-sync progress from AppRoot (0.90.22) — shown in the chip slot. */
    startupSyncText: String? = null,
    /** Offline-queue line from AppRoot (0.92.21) — same chip slot. */
    queueText: String? = null,
    queueFailed: Boolean = false,
    /** True while this tab's month picker is up — AppRoot owns the blur layer. */
    overlayOpen: Boolean = false,
    overlayToggle: (Boolean) -> Unit = {},
    onMonthClick: ((Int, Int, (Int, Int) -> Unit) -> Unit)? = null,
    /** Fired once the first load finishes, so a host can start a warm-up. */
    onSettled: () -> Unit = {},
    /** Confirmation banner + cross-tab refresh after a write (delete here). */
    onSaved: (NoticeInfo) -> Unit = {},
    /** In-app banner for a refresh that failed — same host as save/delete. */
    onNotice: (NoticeInfo) -> Unit = {},
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val refreshState = rememberPullToRefreshState()
    val scope = rememberCoroutineScope()

    var pickerOpen by remember { mutableStateOf(false) }
    var selectedTx by remember { mutableStateOf<io.github.osamaxz0.ezbooknative.data.Tx?>(null) }
    // Offline-queue markers per row (0.92.21).
    var pendingByTx by remember(repo) { mutableStateOf<Map<Long, PendingState>>(emptyMap()) }
    LaunchedEffect(repo) { repo.pendingFlow().collect { pendingByTx = it } }
    // What the queue will do to balances once it syncs (display only): drives
    // the italic "after sync" figure beside the dimmed net assets (0.95.5).
    var queuedDeltas by remember(repo) { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    // Blur behind the month picker AND the transaction info sheet (0.90.26),
    // like the account editor sheets blur the list behind them.
    val blur = rememberOverlayBlur(pickerOpen || selectedTx != null, radius = 20.dp)
    var confirmDelete by remember { mutableStateOf<io.github.osamaxz0.ezbooknative.data.Tx?>(null) }
    // In-flight deletes (0.90.43): same dimmed-row treatment as Details.
    var deletingIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val today = remember { LocalDate.now() }
    val ctx = LocalContext.current
    // Clock format for the delete banner's stamp (cached per process).
    val is24h = remember { io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(ctx) }
    // A reconciliation in flight while figures are on screen. Raised only by a
    // write elsewhere (`reloadToken` moving) and by the delete below, never by a
    // tab entry or a month switch — those have visible feedback of their own and
    // a line appearing there is the "list moving" flash 0.88.x removed.
    // A depth, not a flag: a delete raises it and its own success then raises
    // it again via the reload it triggers, and each side lowers only its own.
    var syncDepth by remember { mutableIntStateOf(0) }
    val syncing = syncDepth > 0
    // The `refreshKey` value a write-triggered reload is owed. The token effect
    // sets it when it bumps the key; the loader claims (and clears) it when it
    // starts, so exactly one loader run lowers the depth for that bump — and a
    // cancelled run lowers it in `finally` instead of leaking it when a second
    // write restarts the loader.
    var pendingSyncKey by remember { mutableIntStateOf(-1) }
    // Set by a successful delete just before it raises the banner (which bumps
    // `reloadToken`). The reload that bump triggers *adopts* the delete's sync
    // share instead of adding its own, so the depth never crosses zero between
    // the delete's `finally` and the reload's increment — that crossing was a
    // 2-frame chip dropout (list jumps up, chip back, list jumps down) on
    // every Home delete, measured frame-by-frame on a screen recording.
    var transferSync by remember { mutableStateOf(false) }
    // The token this screen has already reconciled for. Comparing against the
    // value the token effect saw tells a write apart from the same effect firing
    // for any other reason.
    var seenToken by remember { mutableIntStateOf(reloadToken) }
    val currentYm = remember(today) { YearMonth.from(today) }
    // Saveable (0.92.14): Home reopens on the month the user left it on
    // across tab switches (bughunt #4) via the tab holder restore.
    var selectedYm by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(currentYm) }
    var accounts by remember { mutableStateOf(repo.cachedAccounts() ?: emptyList()) }
    var txs by remember { mutableStateOf(repo.monthOrDisk(selectedYm.year, selectedYm.monthValue) ?: emptyList()) }
    var loading by remember { mutableStateOf(accounts.isEmpty() && txs.isEmpty()) }
    // Phase 2 — live mirror reads. Any write to the month/account tables (a
    // save/delete landing, the warm-up fetch, another screen's refresh) is
    // pushed into these states here, so the screen no longer relies on being
    // the one that performed the fetch. The network loaders below still assign
    // their result for the immediate frame; the collector then confirms it.
    val accountsStream = remember(repo) { repo.accountsFlow() }
    LaunchedEffect(accountsStream) { accountsStream.collect { accounts = it } }
    val monthStream = remember(repo, selectedYm) { repo.monthFlow(selectedYm.year, selectedYm.monthValue) }
    // Hold-locally while a delete is in flight (0.90.43): same rule as
    // Details — keep showing the pre-delete list with the pending row dimmed
    // until the server answers (mirror row is already gone underneath).
    LaunchedEffect(monthStream) {
        monthStream.collect { latest ->
            if (deletingIds.isEmpty()) txs = latest
        }
    }
    // True while the painted numbers came from disk rather than this session's
    // network. Drives the "showing saved data" chip.
    var showingCache by remember { mutableStateOf(false) }
    // Nothing was on screen when the fetch started: an error then is the whole
    // state, not a note about saved figures.
    var hadSavedData by remember { mutableStateOf(true) }
    // (selectedYm declared above)
    LaunchedEffect(repo, reloadToken) {
        if (reloadToken != seenToken) {
            seenToken = reloadToken
            val nextKey = refreshKey + 1
            refreshKey = nextKey
            pendingSyncKey = nextKey
            // Adopt a just-succeeded delete's share if one is waiting (see
            // `transferSync`); the loader's claimed decrement then covers it.
            if (transferSync) transferSync = false else syncDepth++
        }
    }
    LaunchedEffect(repo, refreshKey, selectedYm) {
        // Claim the write-triggered reload this run owes, if any. Cleared here
        // so a restart of this same effect (month switch mid-flight) cannot
        // lower the depth a second time; the `finally` below lowers it once,
        // whether this run finishes or is cancelled.
        val writeTriggered = pendingSyncKey == refreshKey && refreshKey != 0
        if (writeTriggered) pendingSyncKey = -1
        try {
        val hadAccounts = repo.cachedAccounts() != null
        val hadMonth = repo.hasCachedMonth(selectedYm.year, selectedYm.monthValue)
        hadSavedData = hadAccounts || hadMonth
        loading = !hadSavedData
        // Only *while something is missing* is the painted data saved data, so
        // this must stay quiet on a warm screen. It used to be `!loading`, i.e.
        // "a cache exists", which is true of every warm reload — so after a write
        // (`repo.invalidate()` then `closeQuick()` bumping refreshKey) or a tab
        // switch (Home remounts, same effect), it flashed the "Showing saved
        // data · refreshing…" line for the length of the round trip, pushing the
        // Recent transactions section down 51px and pulling it back. That flash
        // was the "list moving". Nothing missing, nothing to say.
        showingCache = loading
        error = null
        var failure: String? = null
        try { accounts = repo.accounts(force = refreshKey > 0) } catch (e: Throwable) {
            if (e is CancellationException) throw e
            failure = FriendlyError.of(e, "Could not load accounts.")
        }
        try { txs = repo.month(selectedYm.year, selectedYm.monthValue, force = refreshKey > 0) } catch (e: Throwable) {
            if (e is CancellationException) throw e
            if (failure == null) failure = FriendlyError.of(e)
        }
        error = repo.lastError ?: failure
        loading = false
        // The fetch is in. A success has nothing to report, so the line goes away
        // for good; a failure keeps the chip up, where it now reads "Offline ·
        // showing saved data" from `error` instead of claiming to still refresh.
        showingCache = failure != null || repo.lastError != null
        // Fires on every completed load; the host decides whether it still
        // cares (AppRoot arms its warm-up once per session).
        onSettled()
        } finally {
            // Lower only this run's own claim. On failure the chip falls back
            // to the offline line from `error`; on cancellation this still
            // runs, so a restarted loader cannot inherit a stuck "Syncing…".
            if (writeTriggered) syncDepth--
        }
    }

    LaunchedEffect(repo, pendingByTx, txs, accounts) {
        queuedDeltas = if (pendingByTx.isEmpty()) emptyMap() else runCatching { repo.projectedBalanceDeltas() }.getOrDefault(emptyMap())
    }
    val projectedAccounts = if (queuedDeltas.isEmpty()) accounts else accounts.map { a ->
        queuedDeltas[a.id]?.let { a.copy(balanceMinor = a.balanceMinor + it) } ?: a
    }
    val projectedNet = projectedAccounts.filter { it.isAsset && !it.hidden }.sumOf { it.balanceMinor } +
        projectedAccounts.filter { it.isLiability && !it.hidden }.sumOf { it.balanceMinor }
    val assets = accounts.filter { it.isAsset && !it.hidden }.sumOf { it.balanceMinor }
    val liabilities = -accounts.filter { it.isLiability && !it.hidden }.sumOf { it.balanceMinor }
    val net = assets - liabilities
    val dp = repo.decimalPlace
    // Account-id → currency join (full multi-currency) for rows whose
    // payload carried no code of their own; the live accounts state is
    // already on screen here, so this is a derivation, not a read.
    val accountCurrencies = remember(accounts) { accounts.associate { it.id to it.currency } }
    val recent = txs.take(5)
    val headerText = if (selectedYm == currentYm) {
        today.format(
            io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter("EEEE, d MMMM"),
        )
    } else {
        selectedYm.atDay(1).format(
            io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter("MMMM yyyy"),
        )
    }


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
                    // Net-assets before/after (0.90.9): balances are the
                    // server's integers, so the diff is exact — and a pull is
                    // the moment the user asked what changed.
                    val accountsBefore = accounts
                    var netAfterText: String? = null
                    try {
                        val fresh = repo.accounts(force = true)
                        accounts = fresh
                        // Per-currency net move (single-currency text is
                        // byte-identical to the old gross-sum line).
                        netAfterText = if (dp != null) LedgerRepo.netChangeText(accountsBefore, fresh) else null
                    } catch (e: Throwable) {
                        if (e is CancellationException) throw e
                        failure = FriendlyError.of(e, "Could not load accounts.")
                    }
                    try {
                        val result = repo.monthWithChange(selectedYm.year, selectedYm.monthValue, force = true)
                        txs = result.list
                        changed = result.changed
                        monthDetail = result.detail
                    } catch (e: Throwable) {
                        if (e is CancellationException) throw e
                        if (failure == null) failure = FriendlyError.of(e)
                    }
                    error = repo.lastError ?: failure
                    val netPart = netAfterText
                    val detail = buildList {
                        if (monthDetail.isNotBlank()) add(monthDetail)
                        netPart?.let { add(it) }
                    }.joinToString(" · ")
                    when {
                        failure != null || repo.lastError != null ->
                            RefreshResult(RefreshOutcome.Failed, error ?: "")
                        changed || netPart != null -> RefreshResult(RefreshOutcome.Changed, detail)
                        else -> RefreshResult(RefreshOutcome.Nothing)
                    }
                },
                onNotice = onNotice,
            ) {
                // Blur the whole scrolling area (list + header reads through
                // the frosting) so the picker sits over real blur, like 0.12.
                Box(Modifier.fillMaxSize()) {
                    if (loading && accounts.isEmpty() && txs.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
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
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            item {
                                Column {
                                Box(Modifier.fillMaxWidth()) {
                                    if (dp == null) {
                                        // No currency yet, so no scale. Drawing at
                                        // a guessed scale printed the net assets
                                        // without its decimal point and then
                                        // swapped it in a frame later; the ledger
                                        // reaches here for one round trip on a
                                        // cold start.
                                        NetAssetsPlaceholder()
                                    } else {
                                        AssetSummaryCard(
                                            netMinor = net,
                                            netMotionKey = "home|${repo.motionScope}",
                                            netReady = accounts.isNotEmpty(),
                                            // Queued offline writes don't move balances
                                            // (server-authoritative): dim + note until
                                            // they sync, numbers untouched.
                                            netStale = pendingByTx.isNotEmpty(),
                                            projectedNetMinor = projectedNet.takeIf { queuedDeltas.isNotEmpty() },
                                            projectedByCurrency = if (queuedDeltas.isEmpty()) emptyList()
                                            else LedgerRepo.totalsByCurrency(projectedAccounts),
                                            assetsMinor = assets,
                                            liabilitiesMinor = liabilities,
                                            decimalPlace = dp,
                                            currency = repo.currency,
                                            // Grouped per currency; the card only
                                            // leaves its odometer path when this
                                            // list spans currencies.
                                            byCurrency = LedgerRepo.totalsByCurrency(accounts),
                                            accounts = accounts.filter { !it.hidden },
                                            onAccountClick = onOpenAccount,
                                            onOpenAccounts = onOpenAccounts,
                                        )
                                    }
                                    val haptics = LocalHapticFeedback.current
                                    IconButton(
                                        onClick = {
                                            PrivacyMode.toggle()
                                            io.github.osamaxz0.ezbooknative.ui.EzHaptics.pulse(ctx)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .semantics { contentDescription = "Privacy" },
                                    ) {
                                        // A plate behind the icon, matching the
                                        // account dots below: without it the eye
                                        // floated over the card as bare glyph
                                        // and did not read as a button.
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
                                        ) {
                                            Icon(
                                                if (PrivacyMode.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                                modifier = Modifier.padding(8.dp).size(20.dp),
                                            )
                                        }
                                    }
                                }
                                // Cached figures on screen while the refresh runs, or
                                // after it failed — say so instead of presenting stale
                                // balances as live. One line covers both states.
                                // `syncing` bypasses the `showingCache` gate on
                                // purpose: on a warm screen `showingCache` is false
                                // (nothing is missing), but a post-write
                                // reconciliation is still in flight and still has to
                                // say so — gating on it made Home sync silently.
                                // Merged into this item (0.90.7) so it can expand/
                                // shrink smoothly: Recent transactions below slide
                                // down/up with it instead of jumping when a
                                // conditional list item inserts/removes.
                                AnimatedVisibility(
                                    visible = syncing || startupSyncText != null || queueText != null || staleChipVisible(showingCache, syncing, error) || error != null,
                                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
                                ) {
                                    Column {
                                        Spacer(Modifier.height(14.dp))
                                        if (syncing || startupSyncText != null || queueText != null || staleChipVisible(showingCache, syncing, error)) {
                                            StaleChip(
                                                showingCache = true,
                                                refreshing = syncing || startupSyncText != null || (queueText != null && !queueFailed),
                                                // A retry after a failure is a sync, not
                                                // another failure: the offline line is
                                                // only the truth when nothing is in
                                                // flight.
                                                error = if (syncing || startupSyncText != null || (queueText != null && !queueFailed)) null else if (queueFailed) queueText else error,
                                                refreshingText = startupSyncText ?: queueText ?: "Syncing\u2026",
                                            )
                                        } else if (error != null) {
                                            // With saved data on screen the banner speaks
                                            // for the screen and keeps the failure as its
                                            // reason; with nothing painted, the failure is
                                            // the headline and there is no saved state to
                                            // claim.
                                            if (hadSavedData) {
                                                StaleChip(
                                                    showingCache = true,
                                                    refreshing = syncing,
                                                    error = if (syncing) null else error,
                                                )
                                            } else {
                                                ErrorBanner(error!!)
                                            }
                                        }
                                    }
                                }
                                }
                            }
                            if (dp != null && txs.isEmpty() && !loading) {
                                item {
                                    EmptyState(
                                        title = "No transactions yet",
                                        message = "Tap + to add your first one.",
                                    )
                                }
                            }
                            if (dp != null && txs.isNotEmpty()) {
                                item {
                                    SectionHeader(
                                        "Recent transactions",
                                        action = "See all",
                                        onAction = onOpenDetails,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    EzCard {
                                        recent.forEachIndexed { index, tx ->
                                            // The card spans days, and a bare clock time
                                            // says nothing about which one.
                                            TxRow(tx, dp, repo.currency, onClick = { selectedTx = tx }, dayLabel = true, deleting = tx.id in deletingIds, pending = pendingByTx[tx.id], accountCurrencies = accountCurrencies, showCurrencyCode = repo.cachedAccounts()?.let { LedgerRepo.totalsByCurrency(it).size > 1 } ?: false)
                                            if (index != recent.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(start = 72.dp, end = 18.dp),
                                                    color = ezExtra.cardBorder.copy(alpha = 0.7f),
                                                )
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
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                                .clickable(onClickLabel = "Pick month") { pickerOpen = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                headerText,
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { pickerOpen = true },
                                modifier = Modifier.semantics { contentDescription = "Pick month" },
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Month picker is rendered by AppRoot outside the blur source
        // (like the add sheet), so the card stays sharp and the app behind
        // is blurred.

        // Same detail menu as Details: info + Edit / Delete / Close, not a
        // direct jump into the editor.
        if (pickerOpen) {
            MonthPickerOverlay(
                year = selectedYm.year,
                month = selectedYm.monthValue,
                onSelect = { y, m -> selectedYm = YearMonth.of(y, m) },
                onClose = { pickerOpen = false },
                bottomInset = pad.calculateBottomPadding(),
            )
        }
    selectedTx?.let { tx ->
            TxDetailSheet(
                tx = tx,
                repository = repo,
                onDismiss = { selectedTx = null },
                onEdit = {
                    selectedTx = null
                    if (tx.editable) onEditTransaction(tx)
                },
                onDelete = {
                    selectedTx = null
                    confirmDelete = tx
                },
            )
        }

        confirmDelete?.let { tx ->
            AlertDialog(
                onDismissRequest = { confirmDelete = null },
                title = { Text("Delete transaction?") },
                text = {
                    // Tx's own currency when known (full multi-currency),
                    // ledger scale/code as fallback — unchanged when equal.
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
                                    // Soft delete (0.106.0): mirror row leaves now;
                                    // the server/queue/local commit waits for the
                                    // undo window so the banner can cancel it.
                                    repo.deleteTransaction(tx)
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
                                } catch (e: Throwable) {
                                    if (e is CancellationException) throw e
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
}

@Composable
private fun NetAssetsPlaceholder() {
    // Same shell as AssetSummaryCard's headline block — primaryContainer, the
    // "Net assets" label, then one bar where the figure goes — so the card does
    // not change size or colour between this and the real one.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            Text(
                "Net assets",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .width(148.dp)
                    .height(28.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)),
            )
        }
    }
}

@Composable
private fun AccountBalanceCard(netMinor: Long, accounts: List<io.github.osamaxz0.ezbooknative.data.Account>, decimalPlace: Int, currency: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large, shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            AmountText(
                minor = netMinor,
                decimalPlace = decimalPlace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
