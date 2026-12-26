package io.github.osamaxz0.ezbooknative.ui.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import io.github.osamaxz0.ezbooknative.core.ICON_TYPE_USER_CUSTOM
import io.github.osamaxz0.ezbooknative.ui.components.parseServerColor
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.manage.IconPickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.OfflineException
import io.github.osamaxz0.ezbooknative.data.Account
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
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
import io.github.osamaxz0.ezbooknative.ui.components.anchorBoundsInScreen

/**
 * Account create/edit form, drawn as the same floating card every other picker
 * uses: slide up from the screen bottom, scrim behind, tap-outside or Back
 * closes it.
 *
 * It is hosted from [io.github.osamaxz0.ezbooknative.ui.AppRoot]'s outer Box — outside
 * the Scaffold — so it clears the floating bottom bar and sits above it, exactly
 * like the palette picker and the quick-add sheet. It stays a plain overlay (no
 * dialog window, no sheet state) so the screen underneath can stay composed and
 * merely blurred.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditorSheet(
    repo: LedgerRepo,
    edit: Account?,
    onClose: () -> Unit,
    onChanged: () -> Unit,
    onAdjust: (Account) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(1) }
    var colorHex by remember { mutableStateOf<String?>(null) }
    var comment by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") } // create only
    var hidden by remember { mutableStateOf(false) }
    // Icon (0.92.37, owner): follows Type's default glyph until explicitly
    // picked here. An uploaded custom icon (iconType 1) is preserved
    // untouched unless a glyph pick replaces it \u2014 same contract as the
    // category editor's picker.
    var iconId by remember { mutableStateOf(CATEGORY_DEFAULT_ICON[1] ?: "1") }
    var iconId0 by remember { mutableStateOf(CATEGORY_DEFAULT_ICON[1] ?: "1") }
    var iconType0 by remember { mutableIntStateOf(0) }
    var iconPicked by remember { mutableStateOf(false) }
    var iconPickerOpen by remember { mutableStateOf(false) }
    var iconPickerAnchor by remember { mutableStateOf<Rect?>(null) }

    // Seed straight from the row the list already has, so the form is usable on
    // the first frame. The detail request below only exists to obtain the raw
    // object (sub-account echo + icon); it never blanks what is on screen.
    LaunchedEffect(edit) {
        val e = edit ?: return@LaunchedEffect
        name = e.name
        category = e.category.takeIf { it in 1..9 } ?: 1
        colorHex = e.color
        comment = e.comment.orEmpty()
        hidden = e.hidden
        val seededIcon = e.iconId?.takeIf { it.isNotBlank() }
            ?: (CATEGORY_DEFAULT_ICON[e.category.takeIf { it in 1..9 } ?: 1] ?: "1")
        iconId = seededIcon
        iconId0 = seededIcon
        iconType0 = e.iconType
    }

    // Edit mode: the raw parent object (comment/icon echo + subAccounts echo).
    var raw by remember { mutableStateOf<JSONObject?>(null) }
    var detailFailed by remember { mutableStateOf(false) }
    // Type-1 accounts need nothing from the detail call: name, category, colour,
    // comment and hidden all live on the row, and the icon is derived from the
    // category. Only groups (type 2) must echo their sub-accounts.
    val needsDetail = edit != null && edit.type == 2 && !repo.isLocalScope()
    LaunchedEffect(edit) {
        val e = edit ?: return@LaunchedEffect
        raw = null
        detailFailed = false
        if (!needsDetail) return@LaunchedEffect
        try {
            val r = withContext(Dispatchers.IO) {
                repo.api.accountGet(e.id)
            }
            raw = r
            name = r.optString("name", e.name)
            category = r.optInt("category", e.category).takeIf { it in 1..9 } ?: e.category
            colorHex = r.optString("color").takeIf { it.isNotBlank() }
            comment = r.optString("comment")
            hidden = r.optBoolean("hidden", false)
            r.optString("icon").takeIf { it.isNotBlank() }?.let {
                iconId = it
                iconId0 = it
                iconType0 = r.optInt("iconType", iconType0)
            }
        } catch (e2: Throwable) {
            // Keep the row-derived values; saving a group is the only thing that
            // genuinely needs the echo, and the button says so.
            detailFailed = true
        }
    }

    var askDelete by remember { mutableStateOf(false) }
    val isEdit = edit != null
    val isType2 = isEdit && edit.type == 2
    val busy = saving || (needsDetail && raw == null)

    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val sheetTitle = if (isType2) "Edit group — ${name.ifBlank { "..." }}" else if (isEdit) "Edit account" else "New account"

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

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Bounded sheet height (0.92.15, bughunt #8): without it the sheet
        // wrapped its full content height past the window at short heights
        // and Cancel/Save (then at the scroll end) were clipped slivers.
        // Same 92% cap as ProfileEditSheet; the footer below is pinned.
        val cardMax = maxHeight * 0.92f
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { if (!busy) close() },
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            enter = SheetMotion.enter(rememberMotionAllowed()),
                exit = SheetMotion.exit(rememberMotionAllowed()),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().panelAccessibility(sheetTitle, panelFocus),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp,
            ) {
                Column(Modifier.heightIn(max = cardMax)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            sheetTitle,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                        Text(
                            if (isType2)
                                "Sub-accounts in this group are kept as-is. Rename or recolor the group here; edit sub-accounts in the web app."
                            else
                                "Type sets the account kind (asset or liability) and its icon — pick the closest.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 14.dp)
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // category picker (read-only field + menu, same idiom as CategoryField)
                        var catExpanded by remember { mutableStateOf(false) }
                        Box(Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = CATEGORY_OPTIONS.firstOrNull { it.first == category }?.second ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Type") },
                                singleLine = true,
                                enabled = !saving,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clickable(
                                        onClickLabel = "Select category",
                                        role = Role.Button,
                                    ) { if (!busy) catExpanded = true },
                            )
                            DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                                CATEGORY_OPTIONS.forEach { (id, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontWeight = if (id == category) FontWeight.SemiBold else null) },
                                        onClick = {
                                            category = id
                                            if (!iconPicked) iconId = CATEGORY_DEFAULT_ICON[id] ?: "1"
                                            catExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        // Icon row (0.92.37): preview + picker, mirroring the
                        // category editor's contract.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val iconTint = parseServerColor(colorHex)
                                ?: MaterialTheme.colorScheme.primary
                            Surface(
                                shape = CircleShape,
                                color = iconTint.copy(alpha = 0.14f),
                                modifier = Modifier.size(48.dp),
                            ) {
                                ServerIcon(
                                    iconId = iconId,
                                    iconType = if (iconPicked) ACCOUNT_ICON_TYPE_BUILTIN else iconType0,
                                    customUrl = if (iconPicked) null else edit?.iconUrl,
                                    kind = ServerIconKind.Account,
                                    tint = iconTint,
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Icon", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    if (!iconPicked && iconType0 == ICON_TYPE_USER_CUSTOM) {
                                        "Uploaded icon \u2014 picking a glyph replaces it."
                                    } else {
                                        "Follows Type until you pick one."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = { iconPickerOpen = true },
                                enabled = !saving,
                                modifier = Modifier.anchorBoundsInScreen { iconPickerAnchor = it },
                            ) {
                                Text("Change")
                            }
                        }
                        if (iconPickerOpen) {
                            IconPickerDialog(
                                kind = ServerIconKind.Account,
                                currentId = if (!iconPicked && iconType0 == ICON_TYPE_USER_CUSTOM) "" else iconId,
                                onPick = { picked ->
                                    iconId = picked
                                    iconPicked = true
                                    iconPickerOpen = false
                                },
                                onDismiss = { iconPickerOpen = false },
                                anchor = iconPickerAnchor,
                            )
                        }

                        val biv1 = remember { BringIntoViewRequester() }

                        val bivScope1 = rememberCoroutineScope()
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv1)
                            .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } }
                        )

                        // color swatches (two resolved rows of six)
                        FlowSix(SWATCH_HEXES.take(6), colorHex, onSelect = { colorHex = it })
                        FlowSix(SWATCH_HEXES.drop(6), colorHex, onSelect = { colorHex = it })

                        val biv2 = remember { BringIntoViewRequester() }

                        val bivScope2 = rememberCoroutineScope()
                        OutlinedTextField(
                            value = comment,
                            onValueChange = { comment = it },
                            label = { Text("Comment") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv2)
                            .onFocusChanged { if (it.isFocused) bivScope2.launch {
                kotlinx.coroutines.delay(300)
                biv2.bringIntoView()
            } }
                        )

                        if (!isEdit) {
                            val cur = repo.currency
                            val biv3 = remember { BringIntoViewRequester() }
                            val bivScope3 = rememberCoroutineScope()
                            OutlinedTextField(
                                value = balance,
                                onValueChange = { balance = it },
                                label = { Text("Current balance (optional)") },
                                supportingText = { if (!cur.isNullOrBlank()) Text("Currency $cur") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv3)
                                .onFocusChanged { if (it.isFocused) bivScope3.launch {
                kotlinx.coroutines.delay(300)
                biv3.bringIntoView()
            } }
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Switch(checked = hidden, onCheckedChange = { hidden = it }, enabled = !saving)
                            Text("Hidden", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.weight(1f))
                            if (isEdit) {
                                TextButton(onClick = { askDelete = true }, enabled = !saving) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        // Adjusting a balance is not an edit of the account record,
                        // so it is its own entry rather than part of Save. It only
                        // exists for saved accounts: a new one has no balance yet.
                        if (isEdit) {
                            FilledTonalButton(
                                onClick = { onAdjust(edit) },
                                enabled = !saving && !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Set balance")
                            }
                        }

                    }

                    // Pinned footer (0.92.15, bughunt #8): error + dirty + action
                    // row live OUTSIDE the scroll column (QuickAdd 0.90.18
                    // pattern), so Cancel/Save stay reachable at any height.
                    HorizontalDivider(color = ezExtra.cardBorder)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 16.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                        // A save that changes nothing is rejected by the server
                        // ("nothing will be updated"), so it is refused here rather
                        // than surfacing a 400 for an action that did what was asked.
                        // Only meaningful in edit mode; creating always writes.
                        val dirty = run {
                            val e = edit ?: return@run true
                            val r = raw
                            name.trim() != e.name ||
                                category != (e.category.takeIf { it in 1..9 } ?: 1) ||
                                comment != e.comment.orEmpty() ||
                                hidden != e.hidden ||
                                colorHex != (r?.optString("color")?.takeIf { it.isNotBlank() } ?: e.color) ||
                                iconId != iconId0
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { if (!busy) close() }, enabled = !saving) { Text("Cancel") }
                            SquishButton(
                                enabled = !busy && name.isNotBlank() && !saving && dirty,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    saving = true
                                    error = null
                                    scope.launch {
                                        var optimisticPrev: List<Account>? = null
                                        try {
                                            val color = colorHex ?: SWATCH_HEXES[0]
                                            if (isEdit) {
                                                val r = raw
                                                val body = JSONObject()
                                                    .put("id", edit.id.toString())
                                                    .put("name", name.trim())
                                                    .put("category", category)
                                                    .put("icon", if (iconPicked) iconId else (r?.optString("icon")?.takeIf { it.isNotBlank() } ?: iconId0.ifBlank { CATEGORY_DEFAULT_ICON[category] ?: "1" }))
                                                    .put("iconType", if (iconPicked) ACCOUNT_ICON_TYPE_BUILTIN else iconType0)
                                                    .put("color", color)
                                                    .put("comment", comment) // omitted = wiped, always echo
                                                    .put("hidden", hidden)
                                                if (isType2) {
                                                    val subs = JSONArray()
                                                    val arr = r?.optJSONArray("subAccounts") ?: JSONArray()
                                                    for (i in 0 until arr.length()) subs.put(subEchoRaw(arr.getJSONObject(i)))
                                                    body.put("subAccounts", subs)
                                                }
                                                // Optimistic edit (phase 4 rest): patch the mirror with the
                                                // exact values being sent (no balance involved), then call.
                                                // Offline (or raced offline) the full modify body queues
                                                // and pushes before transaction ops on reconnect; any real
                                                // failure restores the snapshot in catch below.
                                                val updated = edit.copy(
                                                    name = name.trim(),
                                                    category = category,
                                                    comment = comment,
                                                    hidden = hidden,
                                                    color = color,
                                                    iconId = if (iconPicked) iconId else (r?.optString("icon")?.takeIf { it.isNotBlank() } ?: iconId0.ifBlank { CATEGORY_DEFAULT_ICON[category] ?: "1" }),
                                                    iconType = if (iconPicked) ACCOUNT_ICON_TYPE_BUILTIN else iconType0,
                                                    iconUrl = if (iconPicked) null else edit.iconUrl,
                                                )
                                                optimisticPrev = withContext(Dispatchers.IO) {
                                                    repo.patchAccountInMirror(updated)
                                                }
                                                withContext(Dispatchers.IO) {
                                                    if (repo.isLocalScope()) {
                                                        repo.localModifyAccount(updated)
                                                    } else if (!NetState.validated) {
                                                        repo.queueAccountModify(edit.id, body)
                                                    } else {
                                                        try {
                                                            repo.api.accountModify(body)
                                                        } catch (off: OfflineException) {
                                                            repo.queueAccountModify(edit.id, body)
                                                        }
                                                    }
                                                }
                                                // Once the edit is queued or accepted there
                                                // is nothing left to roll back later.
                                                optimisticPrev = null
                                            } else {
                                                val cur = repo.currency
                                                val body = JSONObject()
                                                    .put("name", name.trim())
                                                    .put("category", category)
                                                    .put("type", 1)
                                                    .put("icon", iconId.ifBlank { CATEGORY_DEFAULT_ICON[category] ?: "1" })
                                                    .put("iconType", ACCOUNT_ICON_TYPE_BUILTIN)
                                                    .put("color", color)
                                                    .put("currency", cur)
                                                if (comment.isNotBlank()) body.put("comment", comment.trim())
                                                val parsed = Money.parse(balance, repo.decimalPlace ?: 2)
                                                if (balance.trim().isNotBlank()) {
                                                    if (parsed == null) throw IllegalStateException("Balance is not a number.")
                                                    // Server contract (probed on demo
                                                    // 2026-12-15, bughunt #12): balance is
                                                    // a minor-units string and REQUIRES
                                                    // balanceTime (epoch sec) alongside —
                                                    // without it the create is rejected
                                                    // with "account balance time is not
                                                    // set", which is why new-account +
                                                    // initial balance always failed. The
                                                    // raw typed text ("100.00") also went
                                                    // out verbatim instead of minor units.
                                                    body.put("balance", parsed.minor.toString())
                                                    body.put("balanceTime", System.currentTimeMillis() / 1000)
                                                }
                                                withContext(Dispatchers.IO) {
                                                    if (repo.isLocalScope()) {
                                                        repo.localAddAccount(
                                                            name = name.trim(),
                                                            category = category,
                                                            comment = comment.trim().ifBlank { null },
                                                            hidden = hidden,
                                                            color = color,
                                                            iconId = iconId.ifBlank { CATEGORY_DEFAULT_ICON[category] ?: "1" },
                                                            iconType = ACCOUNT_ICON_TYPE_BUILTIN,
                                                            initialBalanceMinor = parsed?.minor ?: 0L,
                                                            isAsset = category !in setOf(3, 5),
                                                            isLiability = category in setOf(3, 5),
                                                        )
                                                    } else {
                                                        repo.api.accountAdd(body)
                                                    }
                                                }
                                            }
                                            onChanged()
                                            close()
                                        } catch (e: Throwable) {
                                            if (e is kotlinx.coroutines.CancellationException) {
                                                optimisticPrev?.let { prev ->
                                                    withContext(NonCancellable + Dispatchers.IO) { repo.restoreAccountsInMirror(prev) }
                                                }
                                                throw e
                                            }
                                            optimisticPrev?.let { prev ->
                                                withContext(Dispatchers.IO) { repo.restoreAccountsInMirror(prev) }
                                            }
                                            error = FriendlyError.of(e, "The server rejected that.")
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                            ) {
                                if (saving) CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                else Text(if (isEdit) "Save" else "Add")
                            }
                        }

                        if (isType2 && raw == null) {
                            Text(
                                if (detailFailed) "Could not load this group's sub-accounts — saving is disabled."
                                else "Loading group…",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (detailFailed) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Delete account?") },
            text = {
                Text(
                    if (isType2) "Deleting this group also deletes its sub-accounts. Transactions keep their history but lose the link."
                    else "Transactions keep their history but lose the link to this account.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    val id = edit?.id ?: return@TextButton
                    saving = true
                    scope.launch {
                        var optimisticPrev: List<Account>? = null
                        try {
                            // Local: no optimistic removal \u2014 the repo delete
                            // requires the row to exist (integration note).
                            optimisticPrev = if (repo.isLocalScope()) null else withContext(Dispatchers.IO) {
                                repo.removeAccountFromMirror(id, includeChildren = edit.type == 2)
                            }
                            withContext(Dispatchers.IO) {
                                if (repo.isLocalScope()) repo.localDeleteAccount(id)
                                else repo.api.accountDelete(id)
                            }
                            onChanged()
                            close()
                        } catch (e: Throwable) {
                            if (e is kotlinx.coroutines.CancellationException) {
                                optimisticPrev?.let { prev ->
                                    withContext(NonCancellable + Dispatchers.IO) { repo.restoreAccountsInMirror(prev) }
                                }
                                throw e
                            }
                            optimisticPrev?.let { prev ->
                                withContext(Dispatchers.IO) { repo.restoreAccountsInMirror(prev) }
                            }
                            error = FriendlyError.of(e, "Delete failed.")
                        } finally {
                            saving = false
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Strips fields the modify endpoint rejects, keeping a faithful echo of a
 *  sub-account (balance changes are refused; the rest must be re-sent as-is). */
private fun subEchoRaw(raw: JSONObject): JSONObject {
    val o = JSONObject()
    for (k in listOf("id", "name", "category", "type", "icon", "iconType", "color", "currency", "comment", "hidden")) {
        if (raw.has(k)) o.put(k, raw.get(k))
    }
    return o
}

@Composable
private fun FlowSix(hexes: List<String>, selected: String?, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        hexes.forEach { hex ->
            val isSel = hex == selected
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(android.graphics.Color.parseColor("#$hex")))
                    .then(
                        if (isSel) {
                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onSelect(hex) },
            )
        }
    }
}
