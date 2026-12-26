package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import io.github.osamaxz0.ezbooknative.core.PrivacyMode
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.ui.EzHaptics
import io.github.osamaxz0.ezbooknative.ui.icons.CollapseContent
import io.github.osamaxz0.ezbooknative.ui.icons.Visibility
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.unit.IntSize

/**
 * The net/income/expenses summary card, shared by Details (month totals)
 * and Stats Range (0.91.8) so both are the same card — same colours, same
 * odometer, same tile-fly filter behaviour, same privacy eye. Extracted
 * verbatim from TransactionsScreen's MonthSummary; labels are the only
 * parameterisation (Details: "this month" / "· filtered"; Range: "in
 * range").
 */

/**
 * The month totals are deliberately *not* another list card: no border, no row
 * layout, a large net figure on a tonal surface. The transaction list directly
 * below is all bordered rows, and these used to read as part of it.
 *
 * The type filter flies the card (0.90.27): picking Expense/Income sends that
 * sub-tile travelling diagonally up into the headline slot — at its exact
 * size, nothing resizes (the earlier shared-bounds stretch clipped text) —
 * while the other tile and the net figure leave; returning to All reverses
 * the flight. The tiles (and the flown headline) are tappable shortcuts, so
 * the segmented picker above the card is not the only way in or out.
 *
 * Odometer (0.90.27): there is exactly one [RollingAmount] per figure, kept at
 * a stable composition position across states, so a filter switch re-keys it
 * and it rolls from the previous figure. The amount travels with its tile
 * because it's the same composable instance in both slots.
 */
@Composable
fun NetSummaryCard(
    income: Long,
    expense: Long,
    decimalPlace: Int,
    currency: String?,
    motionKey: String,
    ready: Boolean,
    /** Tx.TYPE_EXPENSE / Tx.TYPE_INCOME when filtered, null for All. */
    filterType: Int?,
    /** Labels for the three states (0.91.8): Details passes the month /
     *  filtered-search wording; Range passes its own ("in range"). */
    netLabel: String,
    incomeLabel: String,
    expenseLabel: String,
    /** True when the side is locked (single-category drilldown, 0.92.4):
     *  the collapse pill back to All is hidden — the header back is the
     *  exit, and the other tile would only ever read 0.00. */
    lockSide: Boolean = false,
    /**
     * Per-card compact toggle (0.94.12, owner pic): multi-currency cards
     * default to the filtered layout (label + net figure + pill, no tiles);
     * this card's pill expands ONLY it to the full tiles layout and back.
     * Null toggle = no pill (single-currency card unchanged).
     */
    compact: Boolean = false,
    onToggleCompact: (() -> Unit)? = null,
    onFilter: (Int?) -> Unit,
) {
    // Zero reads "0.00" in every currency (0.94.8, owner): a bare "0" next
    // to other currencies' "0.00" read as a formatting bug. Zero minor units
    // are zero at any scale, so widening only zero to >=2dp is exact.
    fun dpFor(minor: Long): Int = if (minor == 0L) maxOf(decimalPlace, 2) else decimalPlace
    val motionAllowed = rememberMotionAllowed()
    val tileSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val pillSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val net = income - expense
    // Transfer hides the whole card at the call site; while it slides away the
    // last shown state holds, so the exit never pops back to Net mid-slide.
    var heldState by remember { mutableIntStateOf(0) }
    val wanted = when (filterType) {
        Tx.TYPE_INCOME -> 1
        Tx.TYPE_EXPENSE -> 2
        Tx.TYPE_TRANSFER -> heldState
        else -> 0
    }
    LaunchedEffect(filterType) {
        if (filterType != Tx.TYPE_TRANSFER) heldState = wanted
    }
    val shownLabel = when (wanted) {
        1 -> incomeLabel
        2 -> expenseLabel
        else -> netLabel
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        // Slightly translucent so the frosted header reads through the summary
        // instead of the card looking like an opaque slab inside the blur.
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
    ) {
        Box {
            Column(
                Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 18.dp,
                    // Expanded+toggle (0.94.14): reserve a strip under the tiles
                    // so the BottomEnd button clears them instead of touching.
                    bottom = if (onToggleCompact != null && !compact) 52.dp else 18.dp,
                ),
            ) {
                Text(
                    shownLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                // The ONE headline figure: a single unconditional call at a
                // stable position, so the instance (and its frame) carries
                // across states. Switching states only re-keys it — and
                // rollOnKeyChange makes that roll instead of swap. Net has no
                // prefix/colour; a flown tile keeps its own.
                // Magnitude only — Money.format adds "-" for negatives itself,
                // so the prefix below supplies the sign (income "+", expenses
                // "-"), exactly like the tiles did. Signed here AND prefixed
                // would render "--7,455.41".
                val headlineMinor = when (wanted) {
                    1 -> income
                    2 -> expense
                    else -> net
                }
                val headlineKey = when (wanted) {
                    1 -> "$motionKey|income-headline"
                    2 -> "$motionKey|expense-headline"
                    else -> "$motionKey|net-headline"
                }
                val headlinePrefix = when (wanted) {
                    1 -> if (income != 0L) "+" else ""
                    2 -> if (expense != 0L) "-" else ""
                    else -> ""
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    // The privacy eye is an overlay in this corner: keep the
                    // figure out from under it (R3-01).
                    modifier = Modifier.padding(end = 44.dp),
                ) {
                    RollingAmount(
                        minor = headlineMinor,
                        decimalPlace = dpFor(headlineMinor),
                        motionKey = headlineKey,
                        ready = ready,
                        style = amountHeadlineStyle(headlineMinor, dpFor(headlineMinor), headlinePrefix),
                        // No sign on zero (0.92.15, bughunt #9): a filtered
                        // empty month read +0.00 / -0.00.
                        prefix = headlinePrefix,
                        color = when (wanted) {
                            1 -> ezExtra.income
                            2 -> ezExtra.expense
                            else -> Color.Unspecified
                        },
                        rollOnKeyChange = true,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // No unit until the accounts tell us the ledger's currency.
                    if (!currency.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            currency,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                // Filtered state (0.90.29): no spacer under the headline — the
                // symmetric 18dp top/bottom padding centres the label+amount
                // block vertically (middle-left: horizontally left as always,
                // vertically centred). The bottom-anchored pill then sits 8dp
                // below the eye, its own 4dp inset matching the eye's.
                // The sub-figures: present on All, gone when one flies up into
                // the headline (0.90.27). The whole row collapses/expands as
                // one — no empty slots, no landing pads — so the card shrinks
                // to fit the headline instead of keeping dead space.
                androidx.compose.animation.AnimatedVisibility(
                    visible = wanted == 0 && !compact,
                    enter = if (motionAllowed) {
                        expandVertically(
                            animationSpec = tileSpatial,
                            expandFrom = Alignment.Top,
                        ) + fadeIn(tween(140))
                    } else {
                        fadeIn(tween(200))
                    },
                    exit = if (motionAllowed) {
                        shrinkVertically(
                            animationSpec = tween(200),
                            shrinkTowards = Alignment.Top,
                        ) + fadeOut(tween(140))
                    } else {
                        fadeOut(tween(200))
                    },
                ) {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            // Equal heights (0.91.1): a Row sizes each child to
                            // its own content, so a tile whose odometer was
                            // mid-roll measured taller ("0.00" vs a full
                            // figure) and kept it. RollingAmount itself is now
                            // height-pinned (see ui/components/RollingAmount),
                            // so both tiles' contents measure identically and
                            // the tiles match by construction. (fillMaxHeight
                            // here was tried and reverted: the parent height
                            // is the whole screen, so the tiles stretched to
                            // fill it.)
                        ) {
                            NetMiniStat(
                                label = "Income",
                                color = ezExtra.income,
                                onClick = { onFilter(Tx.TYPE_INCOME) },
                                onClickLabel = "Show income only",
                                modifier = Modifier.weight(1f),
                            ) {
                                RollingAmount(
                                    minor = income,
                                    decimalPlace = dpFor(income),
                                    motionKey = "$motionKey|income",
                                    ready = ready,
                                    style = MaterialTheme.typography.titleMedium,
                                    prefix = if (income != 0L) "+" else "",
                                    color = ezExtra.income,
                                    // Rolls on month switch too (0.90.41): the
                                    // motion key embeds the month, so a switch
                                    // re-keys and this rolls from what's shown.
                                    rollOnKeyChange = true,
                                )
                            }
                            NetMiniStat(
                                label = "Expenses",
                                color = ezExtra.expense,
                                onClick = { onFilter(Tx.TYPE_EXPENSE) },
                                onClickLabel = "Show expenses only",
                                modifier = Modifier.weight(1f),
                            ) {
                                RollingAmount(
                                    minor = expense,
                                    decimalPlace = dpFor(expense),
                                    motionKey = "$motionKey|expense",
                                    ready = ready,
                                    style = MaterialTheme.typography.titleMedium,
                                    prefix = if (expense != 0L) "-" else "",
                                    color = ezExtra.expense,
                                    rollOnKeyChange = true,
                                )
                            }
                        }
                    }
                }
            }

            // Privacy eye OVERLAY (0.90.26): absolute in BoxScope like Home's
            // card eye — zero layout impact on label, figure, or card height.
            val ctx = LocalContext.current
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
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (PrivacyMode.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Back-to-All (0.90.27): filtered tile's way home, directly
            // under the privacy eye — same 40dp circle, mirrored into the
            // bottom corner so its inset matches the eye's at any card height.
            // CollapseContent is
            // the vendored corner-bracket glyph; the segmented picker's "All"
            // still works too. Fades/scales in late (delayed past the tile's
            // flight) so it doesn't pop in before the morph reads.
            // Back-to-All (0.90.27): filtered tile's way home, directly
            // under the privacy eye \u2014 same 40dp circle, mirrored into the
            // bottom corner so its inset matches the eye's at any card height.
            // CollapseContent is
            // the vendored corner-bracket glyph; the segmented picker's "All"
            // still works too. Fades/scales in late (delayed past the tile's
            // flight) so it doesn't pop in before the morph reads.
            if (wanted != 0 && !lockSide) {
                val pillAlpha = remember(wanted) { Animatable(0f) }
                LaunchedEffect(wanted, motionAllowed) {
                    if (!motionAllowed) {
                        pillAlpha.snapTo(1f)
                        return@LaunchedEffect
                    }
                    pillAlpha.snapTo(0f)
                    kotlinx.coroutines.delay(260)
                    pillAlpha.animateTo(
                        1f,
                        pillSpatial,
                    )
                }
                Surface(
                    onClick = { onFilter(null) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .semantics { contentDescription = "Show all" }
                        .graphicsLayer {
                            alpha = pillAlpha.value
                            val s = 0.7f + 0.3f * pillAlpha.value
                            scaleX = s
                            scaleY = s
                        },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                ) {
                    Box(
                        Modifier.size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.CollapseContent,
                            contentDescription = "Show all",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Compact toggle button (0.94.12/0.94.14, owner): BottomEnd in
            // BOTH states, same CollapseContent glyph, same 40dp \u2014 compact
            // sits in the headline's empty right corner (owner pic), expanded
            // sits in the reserved bottom strip the padding above creates.
            if (wanted == 0 && onToggleCompact != null) {
                Surface(
                    onClick = onToggleCompact,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .semantics {
                            contentDescription = if (compact) "Expand summary" else "Minimize summary"
                        },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                ) {
                    Box(
                        Modifier.size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.CollapseContent,
                            contentDescription = if (compact) "Expand summary" else "Minimize summary",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun NetMiniStat(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    /** Tappable shortcut to this type's filter (0.90.27). */
    onClick: () -> Unit,
    onClickLabel: String,
    /** The figure — supplied by the caller so it keeps its identity (and
     *  its odometer's seen-value) across the tile's flight (0.90.27). */
    amount: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = onClickLabel },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .background(color, CircleShape),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            amount()
        }
    }
}

