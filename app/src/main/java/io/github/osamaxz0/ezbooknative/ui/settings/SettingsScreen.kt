package io.github.osamaxz0.ezbooknative.ui.settings

import io.github.osamaxz0.ezbooknative.core.InstallSource
import io.github.osamaxz0.ezbooknative.core.RELEASES_URL
import io.github.osamaxz0.ezbooknative.core.installSource
import io.github.osamaxz0.ezbooknative.core.openFDroidListing
import io.github.osamaxz0.ezbooknative.core.openUrl
import androidx.activity.compose.BackHandler
import io.github.osamaxz0.ezbooknative.ui.components.overlayScrim
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.imePadding
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronLeft
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Close
import io.github.osamaxz0.ezbooknative.ui.icons.Article
import io.github.osamaxz0.ezbooknative.ui.icons.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import io.github.osamaxz0.ezbooknative.ui.icons.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import android.widget.Toast
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.TimePrefs
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.copyText
import io.github.osamaxz0.ezbooknative.core.shareText
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.isLocal
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.core.ProfileCache
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.clearLedgerCaches
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.ReportDialog
import io.github.osamaxz0.ezbooknative.ui.components.SectionHeader
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.ui.theme.SeedPalettes
import io.github.osamaxz0.ezbooknative.ui.theme.ThemeMode
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowEnter
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowExit
import io.github.osamaxz0.ezbooknative.ui.theme.transformOriginFromAnchor
import io.github.osamaxz0.ezbooknative.ui.components.anchorBoundsInScreen
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus
import io.github.osamaxz0.ezbooknative.ui.theme.springDefaultSpatial
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton
import androidx.compose.ui.layout.onGloballyPositioned

@Composable
fun SettingsScreen(
    store: TokenStore,
    pad: PaddingValues,
    connectionVersion: Int,
    themeIndex: Int,
    themeMode: Int,
    dynamicColor: Boolean,
    amoledMode: Boolean,
    onPaletteChange: (Int) -> Unit,
    onThemeModeChange: (Int) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onOpenPalettePicker: () -> Unit,
    onConnectionChanged: () -> Unit,
    onSignOut: () -> Unit,
    onNotice: (NoticeInfo) -> Unit = {},
    repo: LedgerRepo? = null,
    onOpenGuide: () -> Unit = {},
    onOpenAccounts: (Rect?) -> Unit = {},
    onOpenManage: (Rect?) -> Unit = {},
    useCustomFont: Boolean = store.useCustomFont,
    onCustomFontChange: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val motionAllowed = rememberMotionAllowed()
    val version = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
    }.getOrNull() ?: "0.2"

    var showLockDialog by remember { mutableStateOf(false) }
    var lockAnchor by remember { mutableStateOf<Rect?>(null) }
    // TokenStore is not observable, so the row needs its own copy of the value
    // or the subtitle never changes after saving.
    var lockMinutes by remember { mutableStateOf(store.autoLockMinutes) }
    var pendingLockValue by remember { mutableStateOf(store.autoLockMinutes) }
    var showCrash by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var logAnchor by remember { mutableStateOf<Rect?>(null) }
    var showCredits by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var crashPresent by remember { mutableStateOf(Debug.readLastCrash(ctx) != null) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    val inventoryRepo = remember(ctx, store, repo) { repo ?: LedgerRepo(ctx, store) }
    val inventory = remember(inventoryRepo, connectionVersion) { inventoryRepo.cacheInventory() }
    // Clear-cache is scope-aware (0.95.0): it deletes server scopes only
    // and preserves local ledgers — the copy below says so when relevant.
    val hasLocalProfile = remember(store, connectionVersion) {
        store.loadProfiles().any { it.isLocal }
    }

    Box(Modifier.fillMaxSize().padding(pad)) {
    Column {
        Text(
            "Settings",
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AccountSection(
                store = store,
                connectionVersion = connectionVersion,
                onConnectionChanged = onConnectionChanged,
                onSignOut = onSignOut,
                onNotice = onNotice,
                onManageAccounts = onOpenAccounts,
                onManageCategories = onOpenManage,
            )

            SectionHeader(
                title = "Appearance",
                icon = Icons.Rounded.Settings,
                description = "Theme, palette, dynamic color and typography.",
            )
            val previewPalette = SeedPalettes.getOrElse(themeIndex) { SeedPalettes.first() }
            EzCard {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Theme", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Light, dark, or whatever the device is doing. This drives wallpaper colours and every color palette.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { i, mode ->
                            SegmentedButton(
                                selected = themeMode == i,
                                onClick = { onThemeModeChange(i) },
                                shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                            ) { Text(mode.label) }
                        }
                    }

                    // Dynamic color (wallpaper) owns the palette while on:
                    // the whole Color palette block folds away with the same
                    // expand/shrink + fade as the other collapsibles (motion
                    // gate OFF = instant swap) instead of leaving a dead
                    // section with a "disabled" caption.
                    AnimatedVisibility(
                        visible = !dynamicColor,
                        enter = if (motionAllowed) {
                            expandVertically(expandFrom = Alignment.Top) + fadeIn(tween(180))
                        } else {
                            androidx.compose.animation.EnterTransition.None
                        },
                        exit = if (motionAllowed) {
                            shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(tween(140))
                        } else {
                            androidx.compose.animation.ExitTransition.None
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                            Text("Color palette", style = MaterialTheme.typography.titleSmall)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPalettePicker() }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PaletteDot(previewPalette.seed, Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(previewPalette.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Text("Change", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    SettingSwitchRow(
                        label = "Dynamic color",
                        checked = dynamicColor,
                        onCheckedChange = onDynamicColorChange,
                    )
                    SettingSwitchRow(
                        label = "AMOLED (dark)",
                        checked = amoledMode,
                        onCheckedChange = onAmoledChange,
                    )
                    SettingSwitchRow(
                        label = "Google Sans Flex",
                        subtitle = "Custom font with IBM Plex Sans Arabic as the Arabic fallback.",
                        checked = useCustomFont,
                        onCheckedChange = onCustomFontChange,
                    )
                }
            }

            val hasAccelerometer = remember {
                ctx.getSystemService(android.hardware.SensorManager::class.java)
                    ?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) != null
            }

            SectionHeader(
                title = "Behaviour",
                icon = Icons.Rounded.Build,
                description = "Haptics, effects, time format and gestures.",
            )
            EzCard {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val hapticState = remember { mutableStateOf(store.hapticsEnabled) }
                    SettingSwitchRow(
                        label = "Haptics",
                        checked = hapticState.value,
                        onCheckedChange = { v ->
                            hapticState.value = v
                            store.hapticsEnabled = v
                            io.github.osamaxz0.ezbooknative.ui.EzHaptics.setEnabled(v)
                        },
                    )
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    Text("Effects", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Blur and animated numbers (the odometer). Auto drops both while battery saver is on.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Auto / On / Off, matching the Theme picker's segmented style.
                    val blurLabels = listOf("Auto", "On", "Off")
                    var effectsMode by remember { mutableStateOf(store.effectsMode) }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        blurLabels.forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = effectsMode == i,
                                onClick = {
                                    effectsMode = i
                                    store.effectsMode = i
                                    EffectsMode.mode = i
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = i, count = blurLabels.size),
                            ) { Text(label) }
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    Text("Time format", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "How transaction times and pickers render. Canonical storage is always 24-hour.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val labels = listOf("System", "24-hour", "12-hour")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        labels.forEachIndexed { i, lab ->
                            SegmentedButton(
                                selected = store.timeFormatPref == i,
                                onClick = {
                                    if (store.timeFormatPref != i) {
                                        store.timeFormatPref = i
                                        // Recreate alone didn't apply it: the resolved
                                        // flag is cached process-wide in TimePrefs
                                        // (0.92.15, bughunt #7).
                                        TimePrefs.invalidate()
                                        (ctx as? Activity)?.recreate()
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                            ) { Text(lab) }
                        }
                    }
                }
            }

            SectionHeader(
                title = "Security",
                icon = Icons.Rounded.Lock,
                description = "Auto-lock, shake to hide and session protection.",
            )
            EzCard {
                SettingRow(
                    icon = Icons.Rounded.Lock,
                    title = "Auto-lock app",
                    subtitle = when (lockMinutes) {
                        0 -> "Disabled"
                        1 -> "Locks after 1 minute in the background"
                        else -> "Locks after $lockMinutes minutes in the background"
                    },
                    onClick = {
                        pendingLockValue = lockMinutes
                        showLockDialog = true
                    },
                    modifier = Modifier.anchorBoundsInScreen { lockAnchor = it },
                )
                HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    // Caption rides the row's own subtitle column (the Google
                    // Sans Flex switch pattern): it stays left of the Switch
                    // instead of running underneath it, and there is no extra
                    // gap between the label and the explanation.
                    SettingSwitchRow(
                        label = "Shake to hide",
                        subtitle = if (hasAccelerometer) {
                            "Shake the device to instantly hide all amounts."
                        } else {
                            "No accelerometer is available on this device."
                        },
                        checked = store.shakeToHide && hasAccelerometer,
                        enabled = hasAccelerometer,
                        onCheckedChange = { v -> store.shakeToHide = v; (ctx as? Activity)?.recreate() },
                    )
                }
            }

            SectionHeader(
                title = "Storage",
                icon = Icons.Rounded.Storage,
                description = "Local cache and backups.",
            )
            EzCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Total cached", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(formatBytes(inventory.totalBytes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                SettingRow(
                    icon = Icons.Rounded.Storage,
                    title = "Clear local cache",
                    subtitle = if (hasLocalProfile) {
                        "Removes cached months and account data. A ledger kept only on this phone is never deleted by this."
                    } else {
                        "Removes cached months and account data. Your ledger is untouched."
                    },
                    onClick = { showClearCacheDialog = true },
                )
                HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                BackupSection(store = store, repo = repo, onRestored = onConnectionChanged, onNotice = onNotice)
            }

            SectionHeader(
                title = "Diagnostics",
                icon = Icons.Rounded.BugReport,
                description = "Crash reports and activity log.",
            )
            EzCard {
                SettingRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Last crash",
                    subtitle = if (crashPresent) "Captured · tap to view, copy or share" else "No crash recorded",
                    onClick = { showCrash = true },
                )
                HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                SettingRow(
                    icon = Icons.AutoMirrored.Rounded.Article,
                    title = "App log",
                    subtitle = "Recent activity from this run",
                    onClick = { showLog = true },
                    modifier = Modifier.anchorBoundsInScreen { logAnchor = it },
                )
                if (crashPresent) {
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    SettingRow(
                        icon = Icons.Rounded.Delete,
                        title = "Clear crash log",
                        subtitle = "Deletes the stored crash report",
                        onClick = {
                            Debug.clearLastCrash(ctx)
                            crashPresent = false
                            Toast.makeText(ctx, "Crash log cleared", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }

            SectionHeader(
                title = "About",
                icon = Icons.Rounded.Info,
                description = "Version and app details.",
            )
            EzCard {
                SettingRow(
                    icon = Icons.Rounded.Star,
                    title = "How it works",
                    subtitle = "A short guide to accounts, categories and screens",
                    onClick = onOpenGuide,
                )
                HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                SettingRow(
                    icon = Icons.Rounded.Favorite,
                    title = "Credits",
                    subtitle = "Libraries, fonts and thanks",
                    onClick = { showCredits = true },
                )
                HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                SettingRow(
                    icon = Icons.Rounded.Info,
                    title = "ezBookkeeping Native",
                    subtitle = "Version $version · English",
                    onClick = { showAbout = true },
                )
            }


        }
    }

    if (showAbout) {
        val fdroid = remember { installSource(ctx) == InstallSource.FDROID }
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("ezBookkeeping Native") },
            text = {
                Text(
                    if (fdroid) {
                        "Version $version\n\nInstalled from F-Droid. F-Droid checks for and installs updates."
                    } else {
                        "Version $version\n\nThe app never checks for updates by itself. New versions are on the GitHub Releases page."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAbout = false
                        if (fdroid) openFDroidListing(ctx) else openUrl(ctx, RELEASES_URL)
                    },
                ) { Text(if (fdroid) "Open in F-Droid" else "View releases") }
            },
            dismissButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } },
        )
    }

    if (showLockDialog) {
        AutoLockSheet(
            selected = pendingLockValue,
            onSelect = { pendingLockValue = it },
            onSave = {
                store.autoLockMinutes = pendingLockValue
                lockMinutes = pendingLockValue
            },
            onDismiss = { showLockDialog = false },
            anchor = lockAnchor,
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear local cache?") },
            text = {
                Text(
                    if (hasLocalProfile) {
                        // No figure promised here (F16): the total includes the
                        // local ledger's database, which this never deletes.
                        "Removes all cached server data. " +
                            "Server ledgers are untouched and re-fetched on next use; " +
                            "a ledger kept only on this phone lives outside this cache and is preserved."
                    } else {
                        "Removes all cached data (${formatBytes(inventory.totalBytes)}). Your ledger on the server is untouched; cached data is re-fetched on next use."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { clearLedgerCaches(ctx) }
                    runCatching { inventoryRepo.invalidate() }
                    runCatching { inventoryRepo.invalidateCategories() }
                    runCatching { ProfileCache.clear() }
                    runCatching { ProfileCache.clearAvatars(ctx) }
                    runCatching { ProfileCache.clearProfiles(ctx) }
                    runCatching { io.github.osamaxz0.ezbooknative.core.PictureStore.clearAll(ctx) }
                    showClearCacheDialog = false
                    Toast.makeText(ctx, "Cache cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") } },
        )
    }

    if (showCrash) {
        val text = Debug.readLastCrash(ctx) ?: "No crash has been recorded on this device."
        ReportDialog(
            title = "Last crash",
            text = text,
            onDismiss = { showCrash = false },
            onCopy = {
                if (copyText(ctx, "ezBookkeeping crash", text)) {
                    Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
                }
            },
            onShare = { shareText(ctx, "ezBookkeeping crash report", text) },
        )
    }

    if (showLog) {
        LogScreen(onDismiss = { showLog = false }, anchor = logAnchor)
    }
    // Page transition (0.94.5, owner: "add normal page anim"): the Credits
    // screen drills in from the right and slides back out, like a normal
    // page push — instant swap when Effects is off (the usual gate).
    // Credits rises from the bottom like Accounts and Categories (0.97.0) —
    // same enter/exit motion as the AppRoot overlays.
    AnimatedVisibility(
        visible = showCredits,
        enter = if (rememberMotionAllowed()) {
            slideInVertically(springDefaultSpatial()) { it } + fadeIn(tween(180))
        } else {
            fadeIn(tween(200))
        },
        exit = if (rememberMotionAllowed()) {
            slideOutVertically(tween(240, easing = FastOutLinearInEasing)) { it } + fadeOut(tween(160))
        } else {
            fadeOut(tween(200))
        },
    ) {
        CreditsScreen(version = version, onBack = { showCredits = false })
    }
    }
}


/**
 * Auto-lock timeout picker, built on the ProfileEditSheet pattern (0.98.1,
 * owner): a full-screen Dialog window with a manual scrim, spring slide-up
 * card, pinned Cancel/Save footer — same entrance/exit as the profile editor
 * instead of the old AlertDialog.
 */
@Composable
private fun AutoLockSheet(
    selected: Int,
    onSelect: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    anchor: Rect? = null,
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val motionAllowed = rememberMotionAllowed()
    val origin = transformOriginFromAnchor(anchor, sheetBounds)

    LaunchedEffect(Unit) { visible = true }

    fun close(after: (() -> Unit)? = null) {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            after?.invoke()
            onDismiss()
        }
    }

    BackHandler { close() }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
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
                    .imePadding()
                    .padding(14.dp),
                enter = anchoredGrowEnter(motionAllowed, origin),
                exit = anchoredGrowExit(motionAllowed, origin),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .anchorBoundsInScreen { sheetBounds = it }
                        .panelAccessibility("Auto-lock", panelFocus),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 18.dp,
                ) {
                    Column {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text("Auto-lock", style = MaterialTheme.typography.titleLargeEmphasized)
                            Text(
                                "How long the app can sit in the background before it asks for your fingerprint or device PIN.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(color = ezExtra.cardBorder)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            listOf(0, 1, 2, 5, 10, 15, 30).forEach { mins ->
                                val isSelected = selected == mins
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else Color.Transparent,
                                        )
                                        .clickable(role = Role.RadioButton) { onSelect(mins) }
                                        .padding(horizontal = 10.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        if (mins == 0) "Disabled" else if (mins == 1) "1 minute" else "$mins minutes",
                                        style = if (isSelected) MaterialTheme.typography.bodyLargeEmphasized
                                        else MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ezExtra.cardBorder)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 16.dp)
                                .navigationBarsPadding(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TextButton(onClick = { close() }, enabled = !closing) { Text("Cancel") }
                                SquishButton(
                                    onClick = { close { onSave() } },
                                    enabled = !closing,
                                    modifier = Modifier.weight(1f),
                                ) { Text("Save") }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A label+switch row where the WHOLE row toggles (polish wave): previously
 * only the ~52dp thumb was tappable, unlike every SettingRow below whose
 * whole row is the target. The row owns the toggle ([Role.Switch]); the
 * Switch itself is display-only so TalkBack lands on one control.
 */
@Composable
private fun SettingSwitchRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var idx = 0
    while (value >= 1024 && idx < units.lastIndex) {
        value /= 1024
        idx++
    }
    return if (idx == 0) "$bytes B" else String.format("%.1f %s", value, units[idx])
}

/** A palette's color dot: the seed color in a ring, so pale seeds stay legible. */
@Composable
internal fun PaletteDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape),
    )
}

/**
 * Color-palette picker.
 *
 * Deliberately **not** a `ModalBottomSheet` or a full-screen `Dialog`: like
 * the transaction category picker it is an in-composition overlay drawn on top
 * of the still-composed app (scrimmed), so it reads as a popup — no dialog
 * window, no sheet state. It is rendered by AppRoot above the Scaffold, so
 * the panel anchors to the true screen bottom and covers the floating bar,
 * exactly like the quick-add sheet.
 */
@Composable
internal fun ThemePicker(
    selected: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val scrim by animateColorAsState(
        targetValue = if (visible) Color.Black.copy(alpha = 0.32f) else Color.Transparent,
        animationSpec = tween(220),
        label = "paletteScrim",
    )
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
        // Resolved here: inside the panel's Column the BoxWithConstraintsScope
        // receiver is shadowed by ColumnScope, so maxHeight is not reachable.
        val panelMaxHeight = maxHeight * 0.60f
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
                modifier = Modifier.fillMaxWidth().panelAccessibility("Color palettes", panelFocus),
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
                            "Color palettes",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { close() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = panelMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                    ) {
                        SeedPalettes.forEachIndexed { i, p ->
                            PaletteRow(
                                name = p.name,
                                seed = p.seed,
                                selected = i == selected,
                                onClick = { onSelect(i); close() },
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

/** One palette row in [ThemePicker]: color dot, name, animated check. */
@Composable
private fun PaletteRow(
    name: String,
    seed: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(180),
        label = "paletteRowBg",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(role = Role.RadioButton) { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PaletteDot(seed, Modifier.size(32.dp))
        Text(
            name,
            style = MaterialTheme.typography.bodyLargeEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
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
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
