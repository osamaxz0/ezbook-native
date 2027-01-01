package io.github.osamaxz0.ezbooknative.ui.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.osamaxz0.ezbooknative.ui.components.DisplayOrderOverlay
import io.github.osamaxz0.ezbooknative.ui.components.reorderItem
import io.github.osamaxz0.ezbooknative.ui.components.rememberReorderState
import io.github.osamaxz0.ezbooknative.ui.ezFeedback
import io.github.osamaxz0.ezbooknative.core.NetState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.osamaxz0.ezbooknative.ui.manage.DragGrip
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.data.Account
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.ui.components.AccountRow
import io.github.osamaxz0.ezbooknative.ui.components.AssetSummaryCard
import io.github.osamaxz0.ezbooknative.ui.components.EmptyState
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.SectionHeader
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronRight
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import androidx.compose.animation.core.snap
import io.github.osamaxz0.ezbooknative.ui.theme.springDefaultSpatial

/** Icon ids are numeric strings on the wire (iconType 0 = builtin default). */
internal const val ACCOUNT_ICON_TYPE_BUILTIN = 0

/** Upstream fixed default icon per account category (src/core/account.ts). */
internal val CATEGORY_DEFAULT_ICON: Map<Int, String> = mapOf(
    1 to "1",   // Cash
    2 to "100", // Checking Account
    3 to "100", // Credit Card
    4 to "500", // Virtual Account
    5 to "600", // Debt Account
    6 to "700", // Receivables
    7 to "800", // Investment Account
    8 to "100", // Savings Account
    9 to "110", // Certificate of Deposit
)

internal val CATEGORY_OPTIONS = listOf(
    1 to "Cash",
    2 to "Checking Account",
    3 to "Credit Card",
    4 to "Virtual Account",
    5 to "Debt Account",
    6 to "Receivables",
    7 to "Investment Account",
    8 to "Savings Account",
    9 to "Certificate of Deposit",
)

/** Preset color swatch row — the server stores a 6-char hex (no #). */
internal val SWATCH_HEXES = listOf(
    "88C0D0", "81A1C1", "5E81AC", "A3BE8C",
    "EBCB8B", "D08770", "BF616A", "B48EAD",
    "8FBCBB", "D8DEE9", "2E3440", "4C566A",
)

/**
 * Assets / liabilities list.
 *
 * The editor sheet itself is hosted by [io.github.osamaxz0.ezbooknative.ui.AppRoot]
 * (outside the Scaffold) so it draws over the floating bottom bar — this screen
 * only asks for it to open and reloads when it reports a change.
 */
@Composable
fun AccountsScreen(
    repo: LedgerRepo,
    pad: PaddingValues,
    onBack: (() -> Unit)? = null,
    onEditAccount: (Account?) -> Unit = {},
    reloadToken: Int = 0,
) {
    var accounts by remember { mutableStateOf(repo.cachedAccounts() ?: emptyList()) }
    var loading by remember { mutableStateOf(accounts.isEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var hiddenExpanded by rememberSaveable { mutableStateOf(false) }
    // D2: layout-changing expand/collapse swaps instantly under gate OFF.
    val motionAllowed = rememberMotionAllowed()
    // Phase 2 — live mirror read: an account write (editor, adjust, another
    // screen's fetch) updates this list without the assignment below.
    val accountsStream = remember(repo) { repo.accountsFlow() }
    LaunchedEffect(accountsStream) { accountsStream.collect { accounts = it } }

    LaunchedEffect(repo, reloadToken) {
        if (reloadToken > 0) refreshKey++
    }

    LaunchedEffect(repo, refreshKey) {
        // Keep whatever is already on screen; the spinner below only shows when
        // there is genuinely nothing to paint.
        accounts = repo.cachedAccounts() ?: accounts
        loading = accounts.isEmpty()
        error = null
        try {
            accounts = repo.accounts(force = refreshKey > 0)
        } catch (e: Throwable) {
            // Compose cancels this loader whenever the screen leaves the
            // composition or the effect restarts; that is control flow, not a
            // failure. The old catch-all printed its raw "The coroutine scope
            // left the composition" message under the net-assets card.
            if (e is CancellationException) throw e
            error = FriendlyError.of(e, "Could not load accounts.")
        } finally {
            loading = false
        }
    }

    // Hidden accounts are out of the everyday lists *and* out of every total —
    // the web app behaves the same way, and "assets" that are parked out of
    // sight should not quietly inflate the number on the card.
    val visible = accounts.filter { !it.hidden }
    val hiddenAccounts = accounts.filter { it.hidden }
    // Display-order editing (flat lists only: sub-accounts keep their parent's
    // block, so reordering is offered when no sub-account exists).
    val canReorder = accounts.none { it.parentId != null }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
    // The new order is STAGED here while dragging and only sent (server or
    // local ledger) when Done is pressed, like Manage categories' Save. A
    // failed save keeps the staged order on screen with ONE error line.
    var orderOverrides by remember { mutableStateOf<Map<Boolean, List<Long>>>(emptyMap()) }
    var orderError by remember { mutableStateOf<String?>(null) }
    var orderSaving by remember { mutableStateOf(false) }
    var dragSection by remember { mutableStateOf<Boolean?>(null) }
    val reorderScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(accounts) { if (!orderSaving && !reorderMode) orderOverrides = emptyMap() }
    if (!canReorder && reorderMode) reorderMode = false

    fun arranged(list: List<Account>, asset: Boolean): List<Account> {
        val override = orderOverrides[asset] ?: return list
        val byId = list.associateBy { it.id }
        return override.mapNotNull { byId[it] } + list.filter { it.id !in override.toSet() }
    }

    val baseAssets = visible.filter { it.isAsset }
    val baseLiabilities = visible.filter { it.isLiability }
    fun sectionOf(id: Long): Boolean? = when {
        baseAssets.any { it.id == id } -> true
        baseLiabilities.any { it.id == id } -> false
        else -> null
    }

    val listState = rememberLazyListState()
    val reorder = rememberReorderState(
        listState = listState,
        isTarget = { key -> key is Long && dragSection != null && sectionOf(key) == dragSection },
        onMove = { from, to ->
            val asset = dragSection
            if (asset != null && from is Long && to is Long) {
                val ids = arranged(if (asset) baseAssets else baseLiabilities, asset).map { it.id }
                if (from in ids && to in ids) {
                    val moved = ids.toMutableList()
                    moved.remove(from)
                    moved.add(moved.indexOf(to).let { at -> if (ids.indexOf(from) < ids.indexOf(to)) at + 1 else at }, from)
                    orderOverrides = orderOverrides + (asset to moved)
                }
            }
        },
        onTick = { haptics.ezFeedback(HapticFeedbackType.TextHandleMove) },
    )

    val orderDirty = orderOverrides.any { (asset, ids) ->
        ids != (if (asset) baseAssets else baseLiabilities).map { it.id }
    }

    var discardConfirmOpen by remember { mutableStateOf(false) }
    fun requestLeave() {
        if (orderDirty) discardConfirmOpen = true else onBack?.invoke()
    }
    // This screen is an overlay over the tab host (opened from Home's
    // net-worth card), not a tab. Without this, the system back gesture fell
    // through to the activity and closed the app. Every other overlay in the
    // app already handles back; this one was the only one missing it.
    // Only when a back action exists — AccountsScreen is also reachable in a
    // mode with no onBack, where consuming back would trap the user.
    BackHandler(enabled = onBack != null) { requestLeave() }

    fun saveOrder() {
        if (orderSaving) return
        if (!orderDirty) { reorderMode = false; orderOverrides = emptyMap(); return }
        orderSaving = true
        orderError = null
        reorderScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    for ((asset, ids) in orderOverrides) {
                        if (ids != (if (asset) baseAssets else baseLiabilities).map { it.id }) repo.moveAccounts(ids)
                    }
                }
                orderOverrides = emptyMap()
                reorderMode = false
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                // Staged order stays so the user can retry or cancel.
                orderError = FriendlyError.of(t, "Could not save the new order.")
            } finally {
                orderSaving = false
            }
        }
    }

    fun startReorder() {
        orderError = null
        if (!repo.isLocalScope() && !NetState.validated) {
            orderError = "You're offline, so the order can't be saved. Reconnect and try again."
            return
        }
        reorderMode = true
    }

    val assets = arranged(baseAssets, true)
    val liabilities = arranged(baseLiabilities, false)
    val assetsTotal = assets.sumOf { it.balanceMinor }
    val liabilitiesTotal = -liabilities.sumOf { it.balanceMinor }
    val net = assetsTotal - liabilitiesTotal
    val dp = repo.decimalPlace
    val chevron by animateFloatAsState(
        if (hiddenExpanded) 90f else 0f,
        animationSpec = if (motionAllowed) spring(visibilityThreshold = 0.01f) else snap(),
        label = "hidden-chevron",
    )

    Column(Modifier.fillMaxSize().padding(pad)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = if (onBack != null) 8.dp else 20.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = { requestLeave() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Text(
                "Accounts",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (canReorder && accounts.size > 1) {
                if (reorderMode) {
                    FilledTonalIconButton(
                        onClick = { orderOverrides = emptyMap(); orderError = null; reorderMode = false },
                        enabled = !orderSaving,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel reorder")
                    }
                    Spacer(Modifier.width(4.dp))
                    FilledIconButton(onClick = { saveOrder() }, enabled = !orderSaving) {
                        if (orderSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = "Save display order")
                        }
                    }
                } else {
                    TextButton(onClick = { startReorder() }) { Text("Reorder") }
                }
            }
            if (!reorderMode) {
                IconButton(onClick = { onEditAccount(null) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add account")
                }
                IconButton(onClick = { refreshKey++ }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                }
            }
        }

        if (loading && accounts.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp, top = 10.dp,
                bottom = if (orderDirty) 128.dp else 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Same rule as Home: no currency yet means no scale, and a guessed
            // scale is the swap this card used to show on a cold start.
            dp?.let { scale ->
                item {
                    AssetSummaryCard(
                        netMinor = net,
                        assetsMinor = assetsTotal,
                        liabilitiesMinor = liabilitiesTotal,
                        decimalPlace = scale,
                        currency = repo.currency,
                        // Grouped per currency; the card only leaves its
                        // single-figure path when this list spans currencies.
                        byCurrency = LedgerRepo.totalsByCurrency(visible),
                    )
                }
            }

            if (error != null) {
                item {
                    Text(
                        error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            orderError?.takeIf { it != error && !orderDirty }?.let { msg ->
                item {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            if (accounts.isEmpty() && !loading) {
                item {
                    EzCard {
                        EmptyState(
                            title = "No accounts",
                            message = if (repo.isLocalScope()) {
                                "Tap + to create one."
                            } else {
                                "Tap + to create one, or the web app for multi-sub accounts."
                            },
                        )
                    }
                }
            }

            if (assets.isNotEmpty()) {
                item { SectionHeader("Assets") }
                items(assets, key = { it.id }) { account ->
                    EzCard(modifier = reorderItem(reorder, account.id)) {
                        AccountRow(
                            account = account,
                            onClick = if (reorderMode) null else ({ onEditAccount(account) }),
                            trailing = if (reorderMode) {
                                {
                                    DragGrip(
                                        onDragStart = { dragSection = true; reorder.start(account.id) },
                                        onDrag = { dy -> reorder.drag(dy) },
                                        onDragEnd = { reorder.end() },
                                    )
                                }
                            } else null,
                        )
                    }
                }
            }

            if (liabilities.isNotEmpty()) {
                item {
                    Column {
                        Spacer(Modifier.height(2.dp))
                        SectionHeader("Liabilities")
                    }
                }
                items(liabilities, key = { it.id }) { account ->
                    EzCard(modifier = reorderItem(reorder, account.id)) {
                        AccountRow(
                            account = account,
                            onClick = if (reorderMode) null else ({ onEditAccount(account) }),
                            trailing = if (reorderMode) {
                                {
                                    DragGrip(
                                        onDragStart = { dragSection = false; reorder.start(account.id) },
                                        onDrag = { dy -> reorder.drag(dy) },
                                        onDragEnd = { reorder.end() },
                                    )
                                }
                            } else null,
                        )
                    }
                }
            }

            if (hiddenAccounts.isNotEmpty()) {
                item {
                    Column {
                        Spacer(Modifier.height(2.dp))
                        EzCard(
                            modifier = Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = if (motionAllowed) springDefaultSpatial() else snap(),
                            ),
                        ) {
                            Column(Modifier.animateContentSize(
                                animationSpec = if (motionAllowed) springDefaultSpatial() else snap(),
                            )) {
                                // Collapsed by default: hidden accounts are out of
                                // the way by design, so the section must not push
                                // the real lists down. The rows stay inside the card
                                // and un-hiding is one tap.
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { hiddenExpanded = !hiddenExpanded }
                                        .padding(horizontal = 18.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Hidden accounts",
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        hiddenAccounts.size.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = if (hiddenExpanded) "Hide" else "Show hidden accounts",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp).rotate(chevron),
                                    )
                                }
                                AnimatedVisibility(
                                    visible = hiddenExpanded,
                                    enter = if (motionAllowed) {
                                        expandVertically(
                                            animationSpec = springDefaultSpatial(),
                                            expandFrom = Alignment.Top,
                                        ) + fadeIn(tween(180))
                                    } else {
                                        fadeIn(tween(SheetMotion.GATE_FADE_MS))
                                    },
                                    exit = if (motionAllowed) {
                                        shrinkVertically(
                                            animationSpec = tween(230, easing = FastOutLinearInEasing),
                                            shrinkTowards = Alignment.Top,
                                        ) + fadeOut(tween(160))
                                    } else {
                                        fadeOut(tween(SheetMotion.GATE_FADE_MS))
                                    },
                                ) {
                                    Column {
                                        hiddenAccounts.forEachIndexed { index, account ->
                                            HorizontalDivider(
                                                color = ezExtra.cardBorder.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(horizontal = 18.dp),
                                            )
                                            AccountRow(account = account, onClick = { onEditAccount(account) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }            }
        }

            DisplayOrderOverlay(
                visible = orderDirty,
                error = orderError,
                saving = orderSaving,
                motionAllowed = motionAllowed,
                onReset = { orderOverrides = emptyMap(); orderError = null },
                onSave = { saveOrder() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                saveLabel = "Save order",
            )
        }
    }

    if (discardConfirmOpen) {
        AlertDialog(
            onDismissRequest = { discardConfirmOpen = false },
            title = { Text("Discard changes?") },
            text = { Text("Your new display order hasn't been saved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        discardConfirmOpen = false
                        orderOverrides = emptyMap()
                        orderError = null
                        reorderMode = false
                        onBack?.invoke()
                    },
                ) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { discardConfirmOpen = false }) { Text("Keep editing") }
            },
        )
    }
}
