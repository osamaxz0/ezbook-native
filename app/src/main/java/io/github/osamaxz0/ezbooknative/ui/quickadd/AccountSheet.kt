package io.github.osamaxz0.ezbooknative.ui.quickadd

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import io.github.osamaxz0.ezbooknative.ui.icons.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.ui.components.AmountText
import io.github.osamaxz0.ezbooknative.ui.components.parseServerColor
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus

/** Which side of the transaction the picker is filling. */
enum class AccountSlot { Source, Destination }

/**
 * Read-only outlined field that ellipsizes a long single-line value instead of
 * clipping it. Material3's OutlinedTextField hard-clips its inner text, so
 * this mirrors its BasicTextField + DecorationBox body with a Text in the
 * input slot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EllipsizedOutlinedField(
    value: String,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = OutlinedTextFieldDefaults.colors()
    val textStyle = LocalTextStyle.current.copy(
        color = colors.textColor(enabled = true, isError = false, focused = false),
    )
    val labelTopPad = with(LocalDensity.current) {
        MaterialTheme.typography.bodySmall.lineHeight.toDp() / 2
    }
    BasicTextField(
        value = value,
        onValueChange = {},
        modifier = modifier
            .padding(top = labelTopPad)
            .defaultMinSize(
                minWidth = OutlinedTextFieldDefaults.MinWidth,
                minHeight = OutlinedTextFieldDefaults.MinHeight,
            ),
        enabled = true,
        readOnly = true,
        textStyle = textStyle,
        interactionSource = interactionSource,
        singleLine = true,
        decorationBox = { _ ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = {
                    Text(
                        text = value,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = textStyle,
                    )
                },
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                label = label,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                colors = colors,
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = false,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = MaterialTheme.shapes.large,
                    )
                },
            )
        },
    )
}

/**
 * Account field — the same read-only [OutlinedTextField] + transparent tap
 * catcher as [CategoryField], so the two rows of the form line up exactly.
 */
@Composable
fun AccountField(
    accounts: List<AccItem>,
    selected: Long?,
    label: String,
    onOpen: () -> Unit,
) {
    val item = accounts.firstOrNull { it.id == selected }
    Box(Modifier.fillMaxWidth()) {
        EllipsizedOutlinedField(
            value = item?.name ?: "",
            label = { Text(label) },
            leadingIcon = if (item != null) {
                {
                    ServerIcon(
                        iconId = item.iconId,
                        iconType = item.iconType,
                        customUrl = item.iconUrl,
                        kind = ServerIconKind.Account,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else null,
            trailingIcon = { Icon(Icons.Rounded.UnfoldMore, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    onClickLabel = "Select account",
                    role = Role.Button,
                    onClick = onOpen,
                )
                // Announce the field and its current value on the node that
                // is actually clickable; the read-only text field below is
                // cleared so the two never double-speak.
                .semantics { contentDescription = "$label: ${item?.name ?: "none"}" },
        )
    }
}

/**
 * Balance change the pending amount would apply to this slot.
 *
 * Adjustment (1) carries a signed delta, so it adds as-is; income (2) adds,
 * expense (3) subtracts, and a transfer (4) leaves the source while landing on
 * the destination. Liabilities hold negative balances, so the same arithmetic
 * makes a credit-card purchase go further negative.
 */
private fun previewDelta(type: Int, slot: AccountSlot, amountMinor: Long?): Long? {
    if (amountMinor == null) return null
    return when (slot) {
        AccountSlot.Source -> when (type) {
            2 -> amountMinor
            3, 4 -> -amountMinor
            else -> amountMinor
        }
        AccountSlot.Destination -> amountMinor
    }
}

/**
 * Account picker — the category picker's twin: same floating card, same slide
 * up over a scrim, same in-composition overlay (never a dialog window).
 *
 * Each row carries the account's current balance, and when an amount has
 * already been typed it also previews the balance that would result from
 * saving, so the choice can be made before anything is written.
 */
@Composable
fun AccountPicker(
    accounts: List<AccItem>,
    selected: Long?,
    amountMinor: Long?,
    type: Int,
    slot: AccountSlot,
    title: String,
    onSelect: (Long) -> Unit,
    onClose: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    onOpenManage: (() -> Unit)? = null,
    /** Serverless ledger: there is no web app to send the user to. */
    serverless: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val scrim by animateColorAsState(
        targetValue = if (visible) Color.Black.copy(alpha = 0.32f) else Color.Transparent,
        animationSpec = tween(220),
        label = "accountScrim",
    )
    val delta = previewDelta(type, slot, amountMinor)
    val panelFocus = rememberPanelFocus(visible)

    LaunchedEffect(Unit) {
        visible = true
        // Same reason as CategoryPicker: the field that opened this sheet left
        // the IME up, and it would cover the account list.
        keyboard?.hide()
        focusManager.clearFocus()
    }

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
        // Resolved here: inside the panel's Column the BoxWithConstraintsScope
        // receiver is shadowed by ColumnScope, so maxHeight is not reachable.
        val panelMaxHeight = maxHeight * 0.68f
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
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            enter = SheetMotion.enter(rememberMotionAllowed()),
                exit = SheetMotion.exit(rememberMotionAllowed()),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().panelAccessibility(title, panelFocus),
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
                            title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        // Always available (not only on the empty list): a
                        // populated list can be just as out of date.
                        if (onRefresh != null) {
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh accounts")
                            }
                        }
                        IconButton(onClick = { close() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)

                    // Hidden accounts are not selectable, so they are not listed.
                    // The two hints below explain why an account is missing
                    // rather than leaving the user to guess (or read "No accounts
                    // yet" as data loss when every account happens to be hidden).
                    val shown = accounts.filter { !it.hidden }
                    val hiddenCount = accounts.count { it.hidden }

                    if (shown.isEmpty()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (hiddenCount > 0) {
                                Text(
                                    if (hiddenCount == 1) "Your only account is hidden"
                                    else "All your accounts are hidden",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    "You can't add new transactions to a hidden account. " +
                                        "To make a transaction on it, unhide it first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.size(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onRefresh?.invoke() }) {
                                        Text("Refresh")
                                    }
                                    if (onOpenManage != null) {
                                        TextButton(onClick = { onOpenManage() }) {
                                            Text("Manage accounts")
                                        }
                                    }
                                }
                            } else {
                                Text("No accounts yet", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    if (serverless) {
                                        "Add an account to get started."
                                    } else {
                                        "Add an account in the web app, then refresh."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.size(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onRefresh?.invoke() }) {
                                        Text("Refresh")
                                    }
                                    if (onOpenManage != null) {
                                        TextButton(onClick = { onOpenManage() }) {
                                            Text("Manage accounts")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = panelMaxHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(top = 6.dp),
                        ) {
                            shown.forEach { item ->
                                AccountPickRow(
                                    item = item,
                                    selected = item.id == selected,
                                    deltaMinor = delta,
                                    onClick = { onSelect(item.id); close() },
                                )
                            }
                            if (hiddenCount > 0) {
                                Text(
                                    "$hiddenCount account" + (if (hiddenCount == 1) "" else "s") +
                                        " hidden — you can't add new transactions to a hidden " +
                                        "account. To make a transaction on it, unhide it first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                            Spacer(Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountPickRow(
    item: AccItem,
    selected: Boolean,
    deltaMinor: Long?,
    onClick: () -> Unit,
) {
    val dp = Money.decimalPlaceFor(item.currency)
    val serverColor = remember(item.color) { parseServerColor(item.color) }
    val tint = serverColor ?: if (item.isLiability) ezExtra.expense else ezExtra.income
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(180),
        label = "accountRowBg",
    )
    val after = deltaMinor?.let { item.balanceMinor + it }
    val afterColor = when {
        deltaMinor == null || deltaMinor == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
        deltaMinor > 0 -> ezExtra.income
        else -> ezExtra.expense
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = tint.copy(alpha = 0.16f),
        ) {
            ServerIcon(
                iconId = item.iconId,
                iconType = item.iconType,
                customUrl = item.iconUrl,
                kind = ServerIconKind.Account,
                tint = tint,
                modifier = Modifier.fillMaxSize().padding(8.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                AnimatedVisibility(
                    visible = selected,
                    enter = SheetMotion.popEnter(rememberMotionAllowed()),
                    exit = SheetMotion.popExit(rememberMotionAllowed()),
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                listOfNotNull(
                    if (item.isLiability) "Liability" else "Asset",
                    item.currency,
                    item.parentName?.let { "under $it" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            AmountText(
                item.balanceMinor,
                dp,
                color = if (item.isLiability) ezExtra.expense else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
            )
            val motionAllowed = rememberMotionAllowed()
            AnimatedVisibility(
                visible = after != null,
                enter = if (motionAllowed) fadeIn(tween(140)) else fadeIn(tween(200)),
                exit = if (motionAllowed) fadeOut(tween(100)) else fadeOut(tween(200)),
            ) {
                after?.let {
                    AmountText(
                        minor = it,
                        decimalPlace = dp,
                        prefix = "→ ",
                        color = afterColor,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
