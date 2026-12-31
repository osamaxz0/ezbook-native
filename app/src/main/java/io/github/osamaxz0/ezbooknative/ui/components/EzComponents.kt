package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Refresh
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronLeft
import io.github.osamaxz0.ezbooknative.ui.icons.Image
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronRight
import io.github.osamaxz0.ezbooknative.ui.icons.Inbox
import io.github.osamaxz0.ezbooknative.ui.icons.UnfoldMore
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import io.github.osamaxz0.ezbooknative.core.Perf
import android.provider.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.graphics.shapes.RoundedPolygon
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.core.PrivacyMode
import io.github.osamaxz0.ezbooknative.data.Account
import io.github.osamaxz0.ezbooknative.data.CurrencyTotals
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.PendingState
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.random.Random

@Composable
fun EzCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, ezExtra.cardBorder),
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        // Centre, not Top: TextButton enforces a 48 dp minimum touch height and
        // centres its label inside it, so a Top-aligned row put the title's
        // baseline at the top while the action floated ~13 dp lower.
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(start = if (icon != null) 26.dp else 0.dp, top = 2.dp),
                )
            }
        }
        if (action != null && onAction != null) {
            // Height pinned to the label line; the tall invisible 48 dp touch
            // box is what pushed the action below the title's baseline.
            val actionStyle = MaterialTheme.typography.labelLarge
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(IntrinsicSize.Min),
                ) {
                    Text(action, style = actionStyle)
                }
            }
        }
    }
}

@Composable
fun AssetSummaryCard(
    netMinor: Long,
    assetsMinor: Long,
    liabilitiesMinor: Long,
    decimalPlace: Int,
    currency: String?,
    /**
     * Per-currency totals for the same accounts (multi-currency partial
     * win). Empty or a single entry keeps the classic single-figure card
     * byte-identical ([netMinor]/[assetsMinor]/[liabilitiesMinor] at
     * [decimalPlace], odometer included); more than one entry switches to
     * static per-currency net lines — minor units of different currencies
     * are never summed, and [RollingAmount] is single-figure by design.
     */
    byCurrency: List<CurrencyTotals> = emptyList(),
    modifier: Modifier = Modifier,
    accounts: List<Account> = emptyList(),
    onAccountClick: ((Account) -> Unit)? = null,
    onOpenAccounts: ((Rect?) -> Unit)? = null,
    /** Non-null makes the net figure roll on change; see [RollingAmount]. */
    netMotionKey: String? = null,
    netReady: Boolean = true,
    /**
     * Queued offline writes are waiting (server profile): balances are never
     * adjusted locally, so the net figure is stale until they sync. The figure
     * dims (animated) and a small note says so; it never changes the numbers.
     */
    netStale: Boolean = false,
    /** Net after the queue syncs (single-figure card); shown italic beside the dimmed figure. */
    projectedNetMinor: Long? = null,
    /** Per-currency nets after the queue syncs (multi-currency card). */
    projectedByCurrency: List<CurrencyTotals> = emptyList(),
) {
    // The accounts line stays *inside* the tinted Surface: outside it, the card's
    // rounded corners stop above the strip and it reads as a bar stuck underneath
    // instead of part of the card. It is separated by hairline rules and a barely
    // visible scrim rather than a solid block, so the card keeps one colour.
    var expanded by rememberSaveable { mutableStateOf(false) }
    val multiCurrency = byCurrency.size > 1
    // 0.100.15: bounds of the tappable net-assets area, handed to the overlay
    // so its grow-in originates from the card the user tapped.
    val openAccountsBounds = remember { arrayOfNulls<Rect>(1) }
    // Dim transition (0.95.5): motion gate OFF falls back to the 200 ms
    // appearance cross-fade (D2) instead of the full tween.
    val motionAllowed = rememberMotionAllowed()
    val netAlpha by animateFloatAsState(
        targetValue = if (netStale) 0.45f else 1f,
        animationSpec = if (motionAllowed) tween(350) else tween(200),
        label = "netStaleAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (onOpenAccounts != null) {
                            Modifier
                                .onGloballyPositioned { openAccountsBounds[0] = it.boundsInRoot() }
                                .clickable(onClickLabel = "Open accounts") {
                                    onOpenAccounts(openAccountsBounds[0])
                                }
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Net assets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    AnimatedVisibility(
                        visible = netStale,
                        enter = if (motionAllowed) fadeIn(tween(350)) else fadeIn(tween(200)),
                        exit = if (motionAllowed) fadeOut(tween(250)) else fadeOut(tween(200)),
                    ) {
                        Text(
                            "Updates after sync",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.padding(start = 8.dp),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    // No chevron here: the whole card already opens Accounts, and
                    // the Accounts strip below has its own disclosure affordance.
                    // A third signpost is what made this row read as confusing.
                }
                Spacer(Modifier.height(6.dp))
                if (multiCurrency) {
                    // One static line per currency (AmountText keeps the
                    // privacy mask per figure; no odometer across currencies).
                    Column {
                        byCurrency.forEachIndexed { index, t ->
                            if (index > 0) Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                AmountText(
                                    minor = t.netMinor,
                                    decimalPlace = t.decimalPlace,
                                    style = amountHeadlineStyle(t.netMinor, t.decimalPlace),
                                    modifier = Modifier.weight(1f, fill = false).alpha(netAlpha),
                                )
                                // The "" bucket has no code of its own; fall
                                // back to the ledger code, else print none —
                                // a placeholder would mislabel the figure.
                                val code = t.currency.ifBlank { currency.orEmpty() }
                                if (code.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        code,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(bottom = 3.dp).alpha(netAlpha),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                val after = projectedByCurrency.firstOrNull { it.currency == t.currency }
                                ProjectedNet(
                                    visible = netStale && after != null && after.netMinor != t.netMinor,
                                    minor = after?.netMinor ?: t.netMinor,
                                    decimalPlace = after?.decimalPlace ?: t.decimalPlace,
                                )
                            }
                        }
                    }
                } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    if (netMotionKey != null) {
                        RollingAmount(
                            minor = netMinor,
                            decimalPlace = decimalPlace,
                            motionKey = netMotionKey,
                            ready = netReady,
                            style = amountHeadlineStyle(netMinor, decimalPlace),
                            modifier = Modifier.weight(1f, fill = false).alpha(netAlpha),
                        )
                    } else {
                        AmountText(
                            minor = netMinor,
                            decimalPlace = decimalPlace,
                            style = amountHeadlineStyle(netMinor, decimalPlace),
                            modifier = Modifier.weight(1f, fill = false).alpha(netAlpha),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    // No code yet means no ledger data has arrived; printing a
                    // placeholder here would label the total with a currency the
                    // ledger may not even use.
                    if (!currency.isNullOrBlank()) {
                        Text(
                            currency,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 3.dp).alpha(netAlpha),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    ProjectedNet(
                        visible = netStale && projectedNetMinor != null && projectedNetMinor != netMinor,
                        minor = projectedNetMinor ?: netMinor,
                        decimalPlace = decimalPlace,
                    )
                }
                }
                // No liabilities → the Assets figure just repeats the headline
                // (net = assets − 0), so the whole pair row hides (0.92.35,
                // owner). Animated so the first liability's arrival grows the
                // card instead of jumping it. Zero-balance liability accounts
                // still show in the expanded strip below either way.
                AnimatedVisibility(
                    visible = if (multiCurrency) {
                        byCurrency.any { it.liabilitiesMinor != 0L }
                    } else {
                        liabilitiesMinor != 0L
                    },
                    enter = if (motionAllowed) expandVertically() + fadeIn() else fadeIn(tween(200)),
                    exit = if (motionAllowed) shrinkVertically() + fadeOut() else fadeOut(tween(200)),
                ) {
                    if (multiCurrency) {
                        // Compact pairs (0.94.7, owner: the card got huge): only
                        // currencies WITH liabilities get a block — a zero-liability
                        // currency's Assets just repeats its net headline (the
                        // 0.92.35 rule, per currency) — and the code folds into the
                        // Assets label instead of taking its own line.
                        Column {
                            byCurrency.filter { it.liabilitiesMinor != 0L }
                                .forEachIndexed { index, t ->
                                    Spacer(Modifier.height(if (index == 0) 18.dp else 12.dp))
                                    val code = t.currency.ifBlank { currency.orEmpty() }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        SummaryPair(
                                            label = if (code.isNotBlank()) "$code Assets" else "Assets",
                                            valueMinor = t.assetsMinor,
                                            decimalPlace = t.decimalPlace,
                                            modifier = Modifier.weight(1f),
                                        )
                                        BoxDivider()
                                        SummaryPair(
                                            label = "Liabilities",
                                            valueMinor = t.liabilitiesMinor,
                                            decimalPlace = t.decimalPlace,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                        }
                    } else {
                    Column {
                        Spacer(Modifier.height(18.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SummaryPair(
                                label = "Assets",
                                valueMinor = assetsMinor,
                                decimalPlace = decimalPlace,
                                motionKey = netMotionKey?.let { "$it|assets" },
                                ready = netReady,
                                modifier = Modifier.weight(1f),
                            )
                            BoxDivider()
                            SummaryPair(
                                label = "Liabilities",
                                valueMinor = liabilitiesMinor,
                                decimalPlace = decimalPlace,
                                motionKey = netMotionKey?.let { "$it|liabilities" },
                                ready = netReady,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                val rule = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                HorizontalDivider(color = rule)
                AccountsStrip(
                    accounts = accounts,
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                )
                HorizontalDivider(color = rule)
                AnimatedVisibility(
                    visible = expanded,
                    enter = if (motionAllowed) expandVertically() + fadeIn() else fadeIn(tween(200)),
                    exit = if (motionAllowed) shrinkVertically() + fadeOut() else fadeOut(tween(200)),
                ) {
                    // A whisper of the content colour gives the open list its own
                    // plane without introducing a second palette.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.05f)),
                    ) {
                        accounts.forEachIndexed { index, account ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = rule.copy(alpha = 0.09f),
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                            }
                            AccountMiniRow(
                                account = account,
                                // In a multi-currency strip each row already
                                // draws at its own account's scale; the code
                                // is what tells them apart. Single-currency
                                // strips stay exactly as they were.
                                showCurrency = multiCurrency,
                                onClick = onAccountClick?.let { cb -> { cb(account) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Header of the accounts list: how many there are, their icons, and a chevron
 * that turns as the list opens. The whole row toggles the expansion.
 */
@Composable
private fun AccountsStrip(
    accounts: List<Account>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    // Five dots plus the "+N" chip fit on the narrowest phone without clipping.
    val maxDots = 5
    val shown = accounts.take(maxDots)
    val overflow = accounts.size - shown.size
    val label = MaterialTheme.colorScheme.onPrimaryContainer
    val subtle = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
    val motionAllowed = rememberMotionAllowed()
    val chevron by animateFloatAsState(
        if (expanded) 90f else 0f,
        animationSpec = if (motionAllowed) spring(visibilityThreshold = 0.01f) else snap(),
        label = "accounts-chevron",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (accounts.size == 1) "1 Account" else "${accounts.size} Accounts",
            style = MaterialTheme.typography.labelLarge,
            color = label.copy(alpha = 0.9f),
            maxLines = 1,
        )
        Spacer(Modifier.width(10.dp))
        // One plate behind all the dots: server colours are arbitrary, so the
        // icons get a background of their own instead of sitting straight on
        // the card's container colour.
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        ) {
            Row(
                Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                shown.forEach { account -> AccountDot(account = account, onClick = null) }
            }
        }
        if (overflow > 0) {
            Spacer(Modifier.width(6.dp))
            Text(
                "+$overflow",
                style = MaterialTheme.typography.labelMedium,
                color = subtle,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = if (expanded) "Hide accounts" else "Show accounts",
            tint = subtle,
            modifier = Modifier.size(18.dp).rotate(chevron),
        )
    }
}

@Composable
private fun AccountMiniRow(account: Account, showCurrency: Boolean = false, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        ) {
            androidx.compose.foundation.layout.Box(Modifier.padding(3.dp)) {
                AccountDot(account = account, onClick = null)
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            account.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        AmountText(
            minor = account.balanceMinor,
            decimalPlace = account.decimalPlace,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        if (showCurrency && account.currency.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(
                account.currency,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun AccountDot(account: Account, onClick: (() -> Unit)?) {
    val serverColor = remember(account.color) { parseServerColor(account.color) }
    val iconTint = serverColor ?: if (account.isLiability) ezExtra.expense else ezExtra.income
    val background = serverColor?.copy(alpha = 0.20f)
        ?: iconTint.copy(alpha = 0.14f)
    Surface(
        modifier = Modifier
            .size(24.dp)
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        shape = CircleShape,
        color = background,
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.35f)),
    ) {
        ServerIcon(
            iconId = account.iconId,
            iconType = account.iconType,
            customUrl = account.iconUrl,
            kind = ServerIconKind.Account,
            tint = iconTint,
            modifier = Modifier.fillMaxSize().padding(5.dp),
        )
    }
}

@Composable
private fun BoxDivider() {
    androidx.compose.foundation.layout.Box(
        Modifier
            .padding(horizontal = 16.dp)
            .width(1.dp)
            .height(34.dp)
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f))
    )
}

@Composable
private fun SummaryPair(
    label: String,
    valueMinor: Long,
    decimalPlace: Int,
    modifier: Modifier = Modifier,
    motionKey: String? = null,
    ready: Boolean = true,
) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
        )
        Spacer(Modifier.height(2.dp))
        // Rolls with the net headline when the caller gave it a motion key
        // (Home); static where it didn't (Accounts) — same gate as the net.
        if (motionKey != null) {
            RollingAmount(
                minor = valueMinor,
                decimalPlace = decimalPlace,
                motionKey = motionKey,
                ready = ready,
                style = MaterialTheme.typography.titleMedium,
            )
        } else {
            AmountText(
                minor = valueMinor,
                decimalPlace = decimalPlace,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** One period row: label + date range on the left, income above expense on the right. */
@Composable
fun PeriodRow(
    title: String,
    subtitle: String,
    incomeMinor: Long,
    expenseMinor: Long,
    decimalPlace: Int,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    minor = incomeMinor,
                    decimalPlace = decimalPlace,
                    prefix = if (incomeMinor != 0L) "+" else "",
                    color = ezExtra.income,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(3.dp))
                AmountText(
                    minor = expenseMinor,
                    decimalPlace = decimalPlace,
                    prefix = if (expenseMinor != 0L) "-" else "",
                    color = ezExtra.expense,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp),
                color = ezExtra.cardBorder,
            )
        }
    }
}

@Composable
fun MonthStepper(
    year: Int,
    month: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onMonthClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPrev,
            // Label on the button node itself: a description on the child
            // icon leaves the clickable unlabeled in the semantics tree.
            modifier = Modifier.semantics { contentDescription = "Previous month" },
        ) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
        }
        // The label itself opens the month picker. The little unfold glyph is
        // the same "this opens a chooser" hint the category field uses.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = if (onMonthClick != null) {
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClickLabel = "Pick month", onClick = onMonthClick)
                    .clearAndSetSemantics {
                        contentDescription = "${Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())} $year"
                        role = Role.Button
                        onClick(label = "Pick month") { onMonthClick(); true }
                    }
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            } else {
                Modifier
            },
        ) {
            Text(
                Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault()),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    year.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (onMonthClick != null) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        IconButton(
            onClick = onNext,
            modifier = Modifier.semantics { contentDescription = "Next month" },
        ) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
        }
    }
}

/**
 * The one and only month header.
 *
 * Details and Statistics both use this so their month control and trailing
 * action button can never drift apart again: identical paddings, stepper on the
 * left, [trailing] pinned to the right edge.
 */
@Composable
fun MonthHeader(
    year: Int,
    month: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onMonthClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                MonthStepper(
                    year = year,
                    month = month,
                    onPrev = onPrev,
                    onNext = onNext,
                    onMonthClick = onMonthClick,
                )
            }
            trailing?.invoke()
        }
    }
}

private const val MASK_INLINE_ID = "privacy-mask"

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MaskGlyph(shape: RoundedPolygon, size: Dp, color: Color) {
    Box(
        Modifier
            .size(size)
            .clip(shape.toShape())
            .background(color),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaskGlyphRow(shapes: List<RoundedPolygon>, glyph: Dp, gap: Dp, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shapes.forEach { MaskGlyph(it, glyph, color) }
    }
}

/**
 * The unit that trails an amount: " EGP" once the ledger's accounts have told
 * us the code, and nothing at all before that.
 *
 * A placeholder code here (the old "EGP" default) is worse than a blank one —
 * it labels every row in a currency the ledger may not use, and on a first
 * launch it is on screen before any account has loaded.
 */
fun currencySuffix(code: String?): String = if (code.isNullOrBlank()) "" else " $code"

/**
 * Italic "after sync" figure beside the dimmed net assets (0.95.5): what the
 * net will be once queued offline writes push. Fades in/out with the dim.
 */
@Composable
private fun RowScope.ProjectedNet(visible: Boolean, minor: Long, decimalPlace: Int) {
    val motionAllowed = rememberMotionAllowed()
    AnimatedVisibility(
        visible = visible,
        enter = if (motionAllowed) fadeIn(tween(350)) else fadeIn(tween(200)),
        exit = if (motionAllowed) fadeOut(tween(250)) else fadeOut(tween(200)),
    ) {
        Row(
            Modifier.padding(start = 10.dp, bottom = 3.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                "\u2192",
                style = MaterialTheme.typography.labelLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
            Spacer(Modifier.width(4.dp))
            AmountText(
                minor = minor,
                decimalPlace = decimalPlace,
                style = MaterialTheme.typography.labelLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
        }
    }
}

/**
 * An amount that can be masked without losing its surrounding text. When
 * privacy mode is on, the number is replaced by four actual Material 3
 * expressive shapes rendered as inline content; the prefix and suffix stay as
 * normal text so labels like "-12.00 EGP" still read correctly.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AmountText(
    minor: Long,
    decimalPlace: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = "",
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleSmallEmphasized,
    fontWeight: FontWeight? = FontWeight.ExtraBold,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    if (!PrivacyMode.hidden) {
        Text(
            prefix + Money(minor, decimalPlace).format(mask = false) + suffix,
            modifier = modifier,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
        )
        return
    }

    // A random salt per amount instance: equal values in different places
    // (transaction row, asset card, statistics total) get different masks.
    // It is keyed to the session seed and the value, so the cover stays put
    // across recompositions/polls but reshuffles whenever privacy is re-enabled.
    val seed = PrivacyMode.sessionSeed
    val salt = remember(seed, minor, decimalPlace) { Random.nextLong() }
    val shapes = remember(seed, minor, decimalPlace, salt) {
        PrivacyMode.maskShapes(minor, decimalPlace, salt)
    }
    val resolvedColor = if (color == Color.Unspecified) LocalContentColor.current else color
    val fontSize = if (style.fontSize == TextUnit.Unspecified) 16f else style.fontSize.value
    val glyphUnit = (fontSize * 0.72f).sp
    val gapUnit = (fontSize * 0.16f).sp
    val widthUnit = (fontSize * 0.72f * shapes.size +
        fontSize * 0.16f * (shapes.size - 1).coerceAtLeast(0)).sp
    val density = LocalDensity.current
    val glyphDp = with(density) { glyphUnit.toDp() }
    val gapDp = with(density) { gapUnit.toDp() }

    val annotated = remember(prefix, suffix) {
        buildAnnotatedString {
            append(prefix)
            appendInlineContent(MASK_INLINE_ID, alternateText = "\u2022\u2022\u2022\u2022")
            append(suffix)
        }
    }
    val inline = remember(shapes, glyphDp, gapDp, resolvedColor) {
        mapOf(
            MASK_INLINE_ID to InlineTextContent(
                placeholder = Placeholder(
                    width = widthUnit,
                    height = glyphUnit,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
            ) {
                MaskGlyphRow(shapes, glyphDp, gapDp, resolvedColor)
            },
        )
    }
    Text(
        text = annotated,
        inlineContent = inline,
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
    )
}

/**
 * Headline style for one money figure that shares its row with a currency
 * code: steps down as the formatted number gets longer, so a 14-digit amount
 * fits instead of clipping (Home) or squeezing the code into a one-letter
 * column (Details, R3-01). Thresholds are character counts of the visible
 * figure, sign included.
 */
@Composable
fun amountHeadlineStyle(minor: Long, decimalPlace: Int, prefix: String = ""): androidx.compose.ui.text.TextStyle {
    val chars = prefix.length + Money(minor, decimalPlace).format(mask = false).length
    return when {
        chars <= 12 -> MaterialTheme.typography.headlineMedium
        chars <= 16 -> MaterialTheme.typography.titleLarge
        else -> MaterialTheme.typography.titleMedium
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Inbox,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(64.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
fun CategoryBadge(tx: Tx, modifier: Modifier = Modifier) {
    // Transfers and balance adjustments have no category row on the server, so
    // they carry the source account's icon and colour instead.
    val categoryIcon = tx.categoryName != null
    val tint = parseCategoryColor(
        if (categoryIcon) tx.categoryColor else tx.accountColor
    ) ?: MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.size(40.dp),
        shape = CircleShape,
        color = tint.copy(alpha = 0.14f),
    ) {
        ServerIcon(
            iconId = if (categoryIcon) tx.categoryIconId else tx.accountIconId,
            iconType = if (categoryIcon) tx.categoryIconType else tx.accountIconType,
            customUrl = if (categoryIcon) tx.categoryIconUrl else tx.accountIconUrl,
            kind = if (categoryIcon) ServerIconKind.Category else ServerIconKind.Account,
            tint = tint,
            modifier = Modifier.fillMaxSize().padding(9.dp),
        )
    }
}

@Composable
fun TxRow(
    tx: Tx,
    decimalPlace: Int,
    currency: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // In-flight delete (0.90.43): row dims, clicks dead, "Deleting…" footer.
    deleting: Boolean = false,
    // Lead the secondary line with when the transaction happened (Today /
    // Yesterday / "Mon, 8 Dec") instead of the clock time. Used by the Overview
    // card, where rows span days; the Details list is scoped to one month and
    // already has date separators, so it keeps the time-first line.
    dayLabel: Boolean = false,
    // Offline queue state for this row (0.92.21): null = synced, no mark.
    pending: PendingState? = null,
    /**
     * Account-id → currency-code join for rows whose payload carried no
     * currency of their own (full multi-currency). The tx's own code
     * wins; this map is next; the [currency] argument (ledger code) is
     * the fallback — resolution order only, no conversion ever.
     */
    accountCurrencies: Map<Long, String> = emptyMap(),
    /** Multi-currency lists (0.94.12, owner): tiny code under the amount
     *  ("-61 / JPY"), no border/padding change — rides the existing
     *  second-line slot in the amount column. */
    showCurrencyCode: Boolean = false,
) {
    // Own-currency resolution (full multi-currency): a row drawn at the
    // ledger's scale under the ledger's code is wrong for any tx in
    // another currency (JPY minor units at 2dp). Single-currency rows
    // resolve to exactly the passed pair — byte-identical to before.
    val ownCode = tx.effectiveSourceCurrency(accountCurrencies)
    val rowCurrency = ownCode.ifBlank { currency }
    val rowDecimalPlace = if (ownCode.isNotBlank()) Money.decimalPlaceFor(ownCode) else decimalPlace
    val amountColor = when {
        tx.isIncome -> ezExtra.income
        tx.isExpense -> ezExtra.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val prefix = when {
        tx.isIncome && tx.sourceAmount != 0L -> "+"
        tx.isExpense && tx.sourceAmount != 0L -> "-"
        else -> ""
    }
    val ctxLocal = LocalContext.current
    val is24 = remember(ctxLocal) { io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(ctxLocal) }
    Surface(
        onClick = onClick,
        enabled = !deleting,
        color = Color.Transparent,
        // One node for the whole row: without merging, the clickable itself
        // carries no text and the row reads as an unlabeled button.
        modifier = modifier.fillMaxWidth().alpha(if (deleting) 0.38f else 1f).semantics(mergeDescendants = true) {},
    ) {
        Column {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryBadge(tx)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tx.categoryName ?: typeLabel(tx.type),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                // Status cluster rides the subtitle line (0.92.24): pending/picture
                // marks used to add their own padded rows below it (~36 dp on a
                // pending+photo row, and the list jumped when the queue pushed).
                // Now the text ellipsizes into weight(1f) and the glyphs sit
                // right-aligned in the dead space at the line's end, before the
                // amount column: pending = refresh glyph only, failed/conflict =
                // warning glyph + short word, pictures = image glyph + count.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        subtitle(tx, rowCurrency, is24, dayLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (pending != null && !deleting) {
                        val attention = pending == PendingState.FAILED || pending == PendingState.CONFLICT
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (attention) Icons.Filled.Warning else Icons.Rounded.Refresh,
                            // Icon-only for PENDING/PUSHING, so the glyph carries the
                            // words for TalkBack; FAILED/CONFLICT print theirs beside it.
                            contentDescription = when (pending) {
                                PendingState.PENDING -> "Pending sync"
                                PendingState.PUSHING -> "Syncing"
                                else -> null
                            },
                            tint = if (attention) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(14.dp),
                        )
                        if (attention) {
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (pending == PendingState.FAILED) "Sync failed" else "Review needed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                            )
                        }
                        if (tx.pictures.isNotEmpty()) Spacer(Modifier.width(8.dp))
                    }
                    if (tx.pictures.isNotEmpty()) {
                        // No pending mark before it: keep the same 6 dp breathing
                        // room the weighted text gets before the pending glyph.
                        if (pending == null || deleting) Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = if (tx.pictures.size == 1) "Has 1 photo"
                            else "Has ${tx.pictures.size} photos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${tx.pictures.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    tx.sourceAmount,
                    rowDecimalPlace,
                    color = amountColor,
                    prefix = prefix,
                    style = MaterialTheme.typography.titleSmall,
                )
                if (showCurrencyCode && !rowCurrency.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        rowCurrency + if (tx.isTransfer) " ⇄" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (tx.isTransfer) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "⇄",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (deleting) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, end = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Deleting…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        }
    }
}

@Composable
fun AccountRow(
    account: Account,
    onClick: (() -> Unit)? = null,
    /** Optional end slot after the balance (the reorder grip). */
    trailing: (@Composable () -> Unit)? = null,
) {
    val serverColor = remember(account.color) { parseServerColor(account.color) }
    val content: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconTint = serverColor ?: if (account.isLiability) ezExtra.expense else ezExtra.income
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (serverColor != null) serverColor.copy(alpha = 0.18f) else if (account.isLiability) {
                    ezExtra.expense.copy(alpha = 0.12f)
                } else {
                    ezExtra.income.copy(alpha = 0.12f)
                },
            ) {
                ServerIcon(
                    iconId = account.iconId,
                    iconType = account.iconType,
                    customUrl = account.iconUrl,
                    kind = ServerIconKind.Account,
                    tint = iconTint,
                    modifier = Modifier.fillMaxSize().padding(9.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    account.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    listOfNotNull(
                        if (account.isLiability) "Liability" else "Asset",
                        account.currency.takeIf { it.isNotBlank() },
                        account.parentName?.let { "under $it" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(14.dp))
            AmountText(
                account.balanceMinor,
                account.decimalPlace,
                color = if (account.isLiability) ezExtra.expense else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
            )
            trailing?.invoke()
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) { content() }
    } else {
        content()
    }
}


/**
 * Logs the first frame in which this card's rows reach the screen.
 *
 * Measures the card's own draw, not the tab transition — conflating the two is
 * what hid the Details stall for several builds. Only logs above
 * [SLOW_CARD_MS] so a 30-card month does not flood the log.
 */
@Composable
private fun CardDrawProbe(rowCount: Int) {
    val createdAt = remember { SystemClock.elapsedRealtimeNanos() }
    val reported = remember { booleanArrayOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.dp)
            .drawWithContent {
                if (!reported[0] && rowCount > 0) {
                    reported[0] = true
                    val ms = (SystemClock.elapsedRealtimeNanos() - createdAt) / 1_000_000
                    if (ms > SLOW_CARD_MS) {
                        Perf.log("perf", "day card ($rowCount rows) drew after ${ms}ms")
                    }
                }
                drawContent()
            },
    )
}

/** Only report cards slower than this. */
private const val SLOW_CARD_MS = 80

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayGroupCard(
    date: LocalDate,
    txs: List<Tx>,
    decimalPlace: Int,
    currency: String?,
    onTxClick: (Tx) -> Unit,
    /** Ids with a delete in flight (0.90.43) — those rows dim + disable. */
    deletingIds: Set<Long> = emptySet(),
    /** Offline-queue state per transaction id (0.92.21). */
    pendingByTx: Map<Long, PendingState> = emptyMap(),
    /** Account-id → currency join for the day net + rows (full multi-currency). */
    accountCurrencies: Map<Long, String> = emptyMap(),
) {
    val dayGroups = LedgerRepo.txTotalsByCurrency(txs, accountCurrencies, currency)
    EzCard {
        Row(
            Modifier
                .fillMaxWidth()
                // Multi-day sub-line sits right below (0.94.13): bottom padding
                // shrinks 12->4dp so date->nets isn't a-inch gap; single-currency
                // day header keeps the original 12dp.
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = if (dayGroups.size > 1) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                date.format(io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter("EEE, d MMM")),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            // Day net grouped by currency (full multi-currency): one
            // mixed sum of unlike minor units would be a meaningless
            // figure, so a multi-currency day prints one signed line per
            // currency at its own scale. A single-currency day takes the
            // exact old path (one gross sum, one AmountText).
            if (dayGroups.size > 1) {
// (stacked nets replaced by the sub-line below)
                        } else {
                val dayNet = txs.sumOf { t ->
                    when (t.type) {
                        Tx.TYPE_INCOME -> t.sourceAmount
                        Tx.TYPE_EXPENSE -> -t.sourceAmount
                        else -> 0L
                    }
                }
                AmountText(
                    kotlin.math.abs(dayNet),
                    // One known currency for the whole day draws at its
                    // own scale (identical to [decimalPlace] when it is
                    // the ledger's own — the single-currency case).
                    dayGroups.singleOrNull()?.currency?.takeIf { it.isNotBlank() }
                        ?.let { Money.decimalPlaceFor(it) } ?: decimalPlace,
                    prefix = if (dayNet > 0) "+" else if (dayNet < 0) "-" else "",
                    color = if (dayNet > 0) ezExtra.income else if (dayNet < 0) ezExtra.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        if (dayGroups.size > 1) {
            // Day nets sub-line (0.94.12, owner option A): one muted row inside
            // the card instead of a stack inflating the header row.
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                dayGroups.forEachIndexed { index, g ->
                    if (index > 0) {
                        Text(
                            "·",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val net = g.netMinor
                    val gDp = if (g.currency.isBlank()) decimalPlace else g.decimalPlace
                    AmountText(
                        kotlin.math.abs(net),
                        if (net == 0L) maxOf(gDp, 2) else gDp,
                        prefix = if (net > 0) "+" else if (net < 0) "-" else "",
                        suffix = currencySuffix(g.currency.ifBlank { currency }),
                        color = if (net > 0) ezExtra.income else if (net < 0) ezExtra.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        HorizontalDivider(color = ezExtra.cardBorder)
        CardDrawProbe(rowCount = txs.size)
        txs.forEachIndexed { index, tx ->
            TxRow(
                tx, decimalPlace, currency,
                onClick = { onTxClick(tx) },
                deleting = tx.id in deletingIds,
                pending = pendingByTx[tx.id],
                accountCurrencies = accountCurrencies,
                showCurrencyCode = dayGroups.size > 1,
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

fun typeLabel(type: Int): String = when (type) {
    Tx.TYPE_INCOME -> "Income"
    Tx.TYPE_EXPENSE -> "Expense"
    // 5 is the transfer-in DB row; it displays as the transfer it belongs to.
    Tx.TYPE_TRANSFER -> "Transfer"
    else -> "Balance adjustment"
}

/**
 * The line under a delete banner: what was deleted and when, so a row that has
 * just vanished can still be identified.
 *
 * Deliberately absolute rather than the row's "Today"/"Yesterday" label: the
 * banner is gone in 3.4 s and is read again from a screenshot, where "Today"
 * says nothing. The account is included because the same category and amount
 * exist in several accounts.
 */
fun deletedTxLine(tx: Tx, is24h: Boolean): String {
    val day = tx.local.toLocalDate()
    val today = LocalDate.now()
    val date = day.format(
        io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter(
            if (day.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy",
        ),
    )
    val time = tx.local.format(
        io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter(
            io.github.osamaxz0.ezbooknative.core.TimePrefs.pattern(is24h),
        ),
    )
    val bits = mutableListOf(tx.categoryName ?: typeLabel(tx.type), date, time)
    when {
        tx.isTransfer -> {
            tx.accountName?.let { bits.add(it) }
            tx.destinationAccountName?.let { bits.add("\u2192 $it") }
        }
        else -> tx.accountName?.let { bits.add(it) }
    }
    return bits.joinToString(" \u00b7 ")
}

private fun subtitle(tx: Tx, currency: String?, is24h: Boolean, dayLabel: Boolean = false): String {
    val bits = mutableListOf<String>()
    val time = tx.local.format(io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter(io.github.osamaxz0.ezbooknative.core.TimePrefs.pattern(is24h)))
    if (dayLabel) {
        // Calendar day taken from the transaction's own offset (tx.local), not
        // from its UTC instant: a row saved at 00:30 server time is that day,
        // even when the phone is an hour behind. "Today" is the device's date,
        // because that is the day the person reading it is living in.
        val day = tx.local.toLocalDate()
        val today = LocalDate.now()
        when {
            day == today -> {
                bits.add("Today")
                bits.add(time)
            }
            day == today.minusDays(1) -> bits.add("Yesterday")
            // Year only when it is actually ambiguous.
            else -> bits.add(
                day.format(
                    io.github.osamaxz0.ezbooknative.core.TimePrefs.formatter(
                        if (day.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy",
                    ),
                ),
            )
        }
    } else {
        bits.add(time)
    }
    when {
        tx.isTransfer -> {
            tx.accountName?.let { bits.add(it) }
            tx.destinationAccountName?.let { bits.add("→ $it") }
        }
        else -> tx.accountName?.let { bits.add(it) }
    }
    if (tx.comment.isNotBlank()) bits.add(tx.comment)
    // Tags left the row subtitle in 0.92.24 (owner): they crowded out the note
    // on the one line; the full set lives in the transaction sheet.
    if (bits.size == 1 && !currency.isNullOrBlank()) bits.add(currency)
    return bits.joinToString(" · ")
}

fun parseCategoryColor(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return runCatching {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> null
        }
    }.getOrNull()
}

fun parseServerColor(code: String?): androidx.compose.ui.graphics.Color? {
    if (code.isNullOrBlank()) return null
    val hex = code.trim().trimStart('#')
    if (hex.length != 6) return null
    return try { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor("#$hex")) } catch (_: Throwable) { null }
}
