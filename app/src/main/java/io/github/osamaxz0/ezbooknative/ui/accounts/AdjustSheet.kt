package io.github.osamaxz0.ezbooknative.ui.accounts

import androidx.activity.compose.BackHandler
import io.github.osamaxz0.ezbooknative.data.Tx
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.Time
import io.github.osamaxz0.ezbooknative.data.Account
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.ui.components.AmountText
import io.github.osamaxz0.ezbooknative.ui.components.navAndImePadding
import io.github.osamaxz0.ezbooknative.ui.components.overlayScrim
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

/**
 * Set an account's balance (type 1 adjustment).
 *
 * **Value override, not a signed delta.** The field takes the balance the
 * account should *have*; the adjustment the server receives is the difference.
 * The earlier design asked for a signed delta, which was unusable: Android's
 * decimal keypad has no minus key, so a negative amount could not be typed at
 * all. Typing the target balance needs no sign and cannot be misread.
 *
 * Adjustments are deliberately not part of the Add form. The server only accepts
 * one when nothing newer exists in that account — "balance modification
 * transaction cannot add when other transaction exists" — so there is no date
 * picker here: the adjustment is stamped at the current time and the sheet says
 * so, which makes that failure unreachable rather than merely warned about.
 *
 * The sheet stays sharp; the app behind it is blurred by `AppRoot`, which puts
 * `Modifier.blur(quickBlur)` on the Scaffold whenever any sheet is open. This
 * screen is in that list — see `quickBlur`.
 */
@Composable
fun AdjustSheet(
    repo: LedgerRepo,
    account: Account,
    onClose: () -> Unit,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var balanceText by remember {
        mutableStateOf(Money(account.balanceMinor, account.decimalPlace).format(grouped = false, mask = false))
    }
    var note by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val scrim = overlayScrim(visible)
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

    BackHandler(enabled = !saving) { close() }

    val dp = account.decimalPlace
    val typed = remember(balanceText, dp) { Money.parse(balanceText, dp) }
    // The server receives this difference; zero means "nothing to post", which
    // the server rejects with 400 ("nothing will be updated").
    val deltaMinor = typed?.let { it.minor - account.balanceMinor }
    val changed = deltaMinor != null && deltaMinor != 0L

    Box(Modifier.fillMaxSize()) {
        // The app behind this sheet is blurred by its host — `AppRoot` applies
        // `Modifier.blur(quickBlur)` to the Scaffold whenever a sheet is open.
        // The sheet itself must stay sharp, so there is deliberately no haze
        // capture here: putting one around the sheet blurred the sheet.
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { if (!saving) close() },
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Navigation bar + IME on every side they occupy: the bar is at
                // the bottom in portrait but at a side in landscape, and a
                // landscape IME docks to a side too (bottom-only imePadding
                // measured zero there - bug-hunt B-06).
                .navAndImePadding()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            enter = SheetMotion.enter(rememberMotionAllowed()),
                exit = SheetMotion.exit(rememberMotionAllowed()),
        ) {
            // Bounded height (the AccountEditorSheet pattern): with the IME open
            // on a short screen an unbounded sheet wraps past the window and
            // the confirm button is clipped by the card edge, so taps on it do
            // nothing. The fields scroll; the action row stays pinned.
            BoxWithConstraints {
                val cardMax = maxHeight * 0.94f
                Surface(
                    modifier = Modifier.fillMaxWidth().panelAccessibility("Set balance", panelFocus),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 18.dp,
                ) {
                    Column(Modifier.heightIn(max = cardMax)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Set balance", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    account.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { if (!saving) close() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                            }
                        }
                        HorizontalDivider(color = ezExtra.cardBorder)

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 22.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Current balance, stated before the field so the
                            // number being replaced is never a guess.
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Current balance",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                AmountText(
                                    minor = account.balanceMinor,
                                    decimalPlace = dp,
                                    suffix = if (account.currency.isBlank()) "" else " ${account.currency}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            val biv1 = remember { BringIntoViewRequester() }

                            val bivScope1 = rememberCoroutineScope()
                            OutlinedTextField(
                                value = balanceText,
                                onValueChange = {
                                    if (it.matches(Regex("^\\d*\\.?\\d*$"))) balanceText = it
                                },
                                label = { Text("New balance") },
                                suffix = if (account.currency.isBlank()) null else ({
                                    Text(account.currency, style = MaterialTheme.typography.labelLarge)
                                }),
                                textStyle = MaterialTheme.typography.headlineSmall,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv1)
                                    .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } },
                                enabled = !saving,
                            )

                            // What will actually be posted. Stated as a delta so
                            // the direction is explicit even though the input is
                            // an absolute balance.
                            val delta = deltaMinor
                            if (delta != null && delta != 0L) {
                                val sign = if (delta > 0) "+" else ""
                                val color = if (delta > 0) ezExtra.income else ezExtra.expense
                                Text(
                                    "Adjustment $sign${Money(delta, dp).format(grouped = false, mask = false)} " +
                                        if (delta > 0) "(balance goes up)" else "(balance goes down)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = color,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else if (delta == 0L) {
                                Text(
                                    "Same as the current balance — nothing to post.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            val biv2 = remember { BringIntoViewRequester() }

                            val bivScope2 = rememberCoroutineScope()
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("Note (optional)") },
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv2)
                                    .onFocusChanged { if (it.isFocused) bivScope2.launch {
                kotlinx.coroutines.delay(300)
                biv2.bringIntoView()
            } },
                                enabled = !saving,
                            )

                            Text(
                                "Adjustments are always posted at the current time — " +
                                    "the server only accepts one when nothing newer exists in this account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        HorizontalDivider(color = ezExtra.cardBorder)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            error?.let {
                                Text(
                                    it,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }

                            SquishButton(
                                // A no-change save is rejected by the server with
                                // 400, so it is refused here instead.
                                enabled = !saving && changed,
                                onClick = {
                                    val deltaValue = deltaMinor ?: return@SquishButton
                                    saving = true
                                    error = null
                                    scope.launch {
                                        try {
                                            val body = JSONObject().apply {
                                                put("type", 1)
                                                // No categoryId: the server rejects
                                                // an adjustment that carries one.
                                                put("time", System.currentTimeMillis() / 1000)
                                                put("utcOffset", Time.offsetMinutes())
                                                put("sourceAccountId", account.id.toString())
                                                put("sourceAmount", deltaValue)
                                                put("comment", note.trim())
                                                put("hideAmount", false)
                                            }
                                            withContext(Dispatchers.IO) {
                                                if (repo.isLocalScope()) {
                                                    repo.addTransaction(
                                                        Tx(
                                                            id = 0, type = 1,
                                                            time = System.currentTimeMillis() / 1000,
                                                            utcOffset = Time.offsetMinutes(),
                                                            sourceAmount = deltaValue, destinationAmount = null,
                                                            categoryId = null, categoryName = null,
                                                            categoryColor = null, categoryIconId = null,
                                                            categoryIconType = 0, categoryIconUrl = null,
                                                            accountName = account.name, accountColor = account.color,
                                                            accountIconId = account.iconId, accountIconType = account.iconType,
                                                            accountIconUrl = account.iconUrl,
                                                            destinationAccountName = null, destinationAccountColor = null,
                                                            destinationAccountIconId = null, destinationAccountIconType = 0,
                                                            destinationAccountIconUrl = null,
                                                            comment = note.trim(), editable = true,
                                                            sourceAccountId = account.id,
                                                        ),
                                                    )
                                                } else {
                                                    repo.api.createTransaction(body)
                                                }
                                            }
                                            repo.invalidate()
                                            val now = java.time.YearMonth.now()
                                            repo.invalidateMonth(now.year, now.monthValue)
                                            onChanged()
                                            close()
                                        } catch (e: Throwable) {
                                            if (e is kotlinx.coroutines.CancellationException) throw e
                                            error = FriendlyError.of(e, "The server rejected that.")
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                            ) {
                                if (saving) {
                                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Set balance")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
