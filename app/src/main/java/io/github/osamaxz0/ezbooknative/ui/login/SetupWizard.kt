package io.github.osamaxz0.ezbooknative.ui.login

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.osamaxz0.ezbooknative.core.AvatarStore
import io.github.osamaxz0.ezbooknative.core.ProfileCache
import io.github.osamaxz0.ezbooknative.data.Api
import io.github.osamaxz0.ezbooknative.data.DEFAULT_LOCAL_LEDGER_NAME
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.attachToken
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.data.backup.RestoreResult
import io.github.osamaxz0.ezbooknative.data.localScopeKey
import io.github.osamaxz0.ezbooknative.data.renameAccount
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronRight
import io.github.osamaxz0.ezbooknative.ui.settings.CurrencyPickerList
import io.github.osamaxz0.ezbooknative.ui.settings.PaletteDot
import io.github.osamaxz0.ezbooknative.ui.settings.ThemePicker
import io.github.osamaxz0.ezbooknative.ui.settings.currencyOptions
import io.github.osamaxz0.ezbooknative.ui.settings.decodeAvatarSource
import io.github.osamaxz0.ezbooknative.ui.settings.encodeAvatarPng
import io.github.osamaxz0.ezbooknative.ui.settings.AvatarCropDialog
import io.github.osamaxz0.ezbooknative.ui.settings.rememberRestoreBackupLauncher
import io.github.osamaxz0.ezbooknative.ui.theme.SeedPalettes
import io.github.osamaxz0.ezbooknative.ui.theme.ThemeMode
import io.github.osamaxz0.ezbooknative.data.isLocalProfile
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.unit.IntOffset
import io.github.osamaxz0.ezbooknative.ui.components.NoticeBannerHost
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

/**
 * First-run predicate for the setup wizard.
 *
 * AppRoot's sign-in gate is `store.isSignedIn()` (a non-blank token, or an
 * active local profile). The wizard wraps that gate for brand-new installs
 * only: signed out **and** no usable saved profile remains. A returning
 * user who signed out keeps the bare [LoginScreen] byte-identically — a
 * profile with accounts (or a local ledger) still exists, so they land on
 * the bare login.
 *
 * Empty server shells (URL saved but no signed-in accounts) do NOT count as
 * a usable profile: after deleting the last real ledger/account they would
 * otherwise trap the user on the bare server prompt instead of the wizard.
 */
internal fun isFirstRunWizard(signedIn: Boolean, profiles: List<io.github.osamaxz0.ezbooknative.data.ServerProfile>): Boolean =
    !signedIn && profiles.none { it.isLocalProfile() || it.accounts.isNotEmpty() }

/**
 * True when a restore finished without a local ledger but left a tokenless
 * server profile behind (server-only backup, or settings+servers): the
 * wizard cannot finish as "signed in", so AppRoot should hand over to the
 * sign-in screen, which explains the restored profile is signed out.
 */
internal fun restoreNeedsSignIn(
    result: RestoreResult,
    profiles: List<io.github.osamaxz0.ezbooknative.data.ServerProfile>,
): Boolean {
    if (result.ledgerRestored) return false
    if (result.serversAdded > 0) return true
    return profiles.any { p ->
        !p.isLocalProfile() && p.accounts.isNotEmpty() && p.accounts.all { it.token.isBlank() }
    }
}

/** How the user will keep their ledger: a server, or this device only. */
internal enum class SetupMode { Server, Local }

/** One wizard page. Server and local flows share the first two pages. */
internal enum class WizardStep { Mode, Welcome, Server, SignIn, Profile, LocalLedger }

/**
 * The page list for [mode]: the mode choice always comes first, then the
 * shared welcome/appearance page, then either the server probe + sign-in +
 * profile pages or the single local-ledger page.
 */
internal fun wizardStepsFor(mode: SetupMode): List<WizardStep> = when (mode) {
    SetupMode.Server -> listOf(
        WizardStep.Mode, WizardStep.Welcome, WizardStep.Server, WizardStep.SignIn,
        WizardStep.Profile,
    )
    SetupMode.Local -> listOf(
        WizardStep.Mode, WizardStep.Welcome, WizardStep.LocalLedger,
    )
}

/** Header label for [step] (the "Step n of m · …" line). */
internal fun wizardStepTitle(step: WizardStep): String = when (step) {
    WizardStep.Mode -> "Getting started"
    WizardStep.Welcome -> "Welcome"
    WizardStep.Server -> "Your server"
    WizardStep.SignIn -> "Sign in"
    WizardStep.Profile -> "Your profile"
    WizardStep.LocalLedger -> "Your ledger"
}

/** Restores a saveable mode name; anything unknown means the server flow. */
internal fun setupModeOf(name: String?): SetupMode =
    SetupMode.entries.firstOrNull { it.name == name } ?: SetupMode.Server

/**
 * The currency a new local ledger starts in: the device currency when the
 * picker list carries it, else USD, else the list's first entry.
 */
internal fun defaultLocalCurrency(
    options: List<Pair<String, String>>,
    deviceCode: String?,
): String {
    val device = deviceCode?.trim()?.uppercase(java.util.Locale.US)
    if (device != null && options.any { it.first == device }) return device
    if (options.any { it.first == "USD" }) return "USD"
    return options.firstOrNull()?.first ?: "USD"
}

/**
 * First-time setup wizard.
 *
 * Step 1: how the ledger will be kept — "Connect to a server" (the original
 * flow, unchanged) or "On this device only" (serverless). The choice picks
 * the remaining pages (see [wizardStepsFor]); the step count/labels follow.
 * Step 2: welcome + appearance (the same theme-mode / AMOLED setters the
 * Settings Appearance card uses, via AppRoot's hoisted callbacks).
 * Server mode steps 3–4: server address then sign-in — one [LoginScreen]
 * instance whose `wizardStage` flips (1 = probe, 2 = credentials), so its
 * remembered URL/credentials survive back-and-forth navigation the same way
 * its internal stage flip always has.
 * Local mode step 3: name + single-currency picker, then
 * [TokenStore.createLocalProfile] and straight into the app.
 */
@Composable
fun SetupWizardScreen(
    store: TokenStore,
    themeMode: Int,
    amoledMode: Boolean,
    themeIndex: Int = 0,
    dynamicColor: Boolean = true,
    onThemeModeChange: (Int) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onPaletteChange: (Int) -> Unit = {},
    onDynamicColorChange: (Boolean) -> Unit = {},
    onSignedIn: () -> Unit,
    onRestoredFromBackup: () -> Unit = onSignedIn,
    onRestoreNeedsSignIn: () -> Unit = {},
) {
    // Saveable so a process death mid-wizard resumes on the same step with
    // the same mode (the probed URL rides along and re-seeds LoginScreen's
    // stage 2).
    var modeName by rememberSaveable { mutableStateOf(SetupMode.Server.name) }
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    var probedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var navDir by remember { mutableIntStateOf(1) }
    var showPalettePicker by remember { mutableStateOf(false) }
    var wizardNotice by remember { mutableStateOf<NoticeInfo?>(null) }
    // 0.100.3: three-part gate (Effects Off / reduce-motion / TalkBack).
    val animate = rememberMotionAllowed()
    val stepSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()

    val mode = setupModeOf(modeName)
    val steps = wizardStepsFor(mode)
    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]

    fun goTo(index: Int) {
        val target = index.coerceIn(0, steps.lastIndex)
        navDir = if (target >= safeIndex) 1 else -1
        stepIndex = target
    }

    val launchRestore = rememberRestoreBackupLauncher(
        store = store,
        onRestored = { res ->
            when {
                res.ledgerRestored -> onRestoredFromBackup()
                restoreNeedsSignIn(res, store.loadProfiles()) -> onRestoreNeedsSignIn()
            }
        },
        onNotice = { wizardNotice = it },
    )

    BackHandler(enabled = safeIndex > 0) { goTo(safeIndex - 1) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    // Wizard pages are scrollable but run to the screen edge:
                    // without this, the primary button of a tall step sits
                    // under the navigation bar (bug-hunt F4/B-01), and in
                    // landscape the bar is on a side.
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (safeIndex > 0) {
                        TextButton(onClick = { goTo(safeIndex - 1) }) { Text("← Back") }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                    Text(
                        "Step ${safeIndex + 1} of ${steps.size} · ${wizardStepTitle(step)}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedContent(
                    targetState = step,
                    // Keep the step area above the keyboard: the sign-in step's
                    // password field was reachable but its page could not
                    // scroll clear of the IME (bug-hunt F3).
                    modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
                    contentKey = { s ->
                        // Server + SignIn share ONE LoginScreen instance so the
                        // typed URL/credentials survive stepping between them.
                        if (s == WizardStep.Server || s == WizardStep.SignIn) "auth" else s
                    },
                    transitionSpec = {
                        if (!animate) {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                        } else {
                            val forward = navDir >= 0
                            (slideInHorizontally(
                                animationSpec = stepSpatial,
                            ) { w -> if (forward) w else -w } + fadeIn(tween(220)))
                                .togetherWith(
                                    slideOutHorizontally(tween(180)) { w ->
                                        if (forward) -w / 4 else w / 4
                                    } + fadeOut(tween(160)),
                                )
                        }
                    },
                    label = "wizardStep",
                ) { current ->
                    when (current) {
                        WizardStep.Mode -> ModeStep(
                            selected = mode,
                            onSelect = { modeName = it.name },
                            onContinue = { goTo(safeIndex + 1) },
                            onRestoreBackup = launchRestore,
                        )

                        WizardStep.Welcome -> WelcomeStep(
                            mode = mode,
                            themeMode = themeMode,
                            amoledMode = amoledMode,
                            themeIndex = themeIndex,
                            dynamicColor = dynamicColor,
                            onThemeModeChange = onThemeModeChange,
                            onAmoledChange = onAmoledChange,
                            onDynamicColorChange = onDynamicColorChange,
                            onOpenPalettePicker = { showPalettePicker = true },
                            onContinue = { goTo(safeIndex + 1) },
                        )

                        WizardStep.LocalLedger -> LocalLedgerStep(
                            store = store,
                            onCreated = onSignedIn,
                        )

                        // LoginScreen's wizardStage contract (1 = probe-only,
                        // 2 = credentials-only) is unchanged; the wizard maps
                        // its own indices onto it here. Sign-in lands on the
                        // Profile step instead of finishing (0.96).
                        WizardStep.Server, WizardStep.SignIn -> LoginScreen(
                            store = store,
                            onSignedIn = {
                                val idx = steps.indexOf(WizardStep.Profile)
                                goTo(if (idx >= 0) idx else safeIndex + 1)
                            },
                            wizardStage = if (current == WizardStep.Server) 1 else 2,
                            initialProbedUrl = probedUrl,
                            onProbed = { url ->
                                probedUrl = url
                                goTo(steps.indexOf(WizardStep.SignIn))
                            },
                            onBackToServer = { goTo(steps.indexOf(WizardStep.Server)) },
                        )

                        WizardStep.Profile -> WizardProfileStep(
                            store = store,
                            onDone = onSignedIn,
                        )
                    }
                }
            }
            if (showPalettePicker) {
                ThemePicker(
                    selected = themeIndex,
                    onSelect = {
                        showPalettePicker = false
                        onPaletteChange(it)
                    },
                    onClose = { showPalettePicker = false },
                )
            }
            NoticeBannerHost(
                info = wizardNotice,
                onDismiss = { wizardNotice = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun ModeStep(
    selected: SetupMode,
    onSelect: (SetupMode) -> Unit,
    onContinue: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "How will you use ezBookkeeping?",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(
                    "Pick how your ledger is kept. You can add a server later " +
                        "in Settings — choosing on-this-device now does not " +
                        "lock you out of one.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )

                ModeChoiceCard(
                    title = "Connect to a server",
                    body = "Sign in to your ezBookkeeping server. Your data " +
                        "syncs and is available on your other devices.",
                    selected = selected == SetupMode.Server,
                    onClick = { onSelect(SetupMode.Server) },
                )
                ModeChoiceCard(
                    title = "On this device only",
                    body = "No server, no account. Your ledger stays on " +
                        "this phone, in a single currency. Nothing syncs " +
                        "anywhere — if the phone is lost, the ledger goes " +
                        "with it.",
                    selected = selected == SetupMode.Local,
                    onClick = { onSelect(SetupMode.Local) },
                )

                SquishButton(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Continue") }
                OutlinedButton(
                    onClick = onRestoreBackup,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Restore from a backup") }
            }
        }
    }
}

@Composable
private fun ModeChoiceCard(
    title: String,
    body: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val motionAllowed = rememberMotionAllowed()
    val container by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = if (motionAllowed) tween(220) else androidx.compose.animation.core.snap(),
        label = "modeCardBg",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = container,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    // Selected card is primaryContainer (light in dark theme):
                    // onSurfaceVariant washed out to invisible (0.95.4).
                    // Match the container's content color.
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Selected",
                    // primary is near-white in dark theme \u2014 invisible on the
                    // light selected container; onPrimaryContainer is its pair.
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    mode: SetupMode,
    themeMode: Int,
    amoledMode: Boolean,
    themeIndex: Int,
    dynamicColor: Boolean,
    onThemeModeChange: (Int) -> Unit,
    onAmoledChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onOpenPalettePicker: () -> Unit,
    onContinue: () -> Unit,
) {
    val previewPalette = SeedPalettes.getOrElse(themeIndex) { SeedPalettes.first() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Welcome to ezBookkeeping",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(
                    if (mode == SetupMode.Local) {
                        "Your ledger will live on this phone alone. Pick how " +
                            "it looks, then name your ledger — you can change " +
                            "the appearance any time in Settings."
                    } else {
                        "This app connects to your ezBookkeeping server. " +
                            "Pick how it looks, then add your server and sign in — " +
                            "you can change the appearance any time in Settings."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )

                HorizontalDivider()

                Text(
                    "Theme",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.align(Alignment.Start),
                )
                Text(
                    "Light, dark, or whatever the device is doing. This drives wallpaper colours and every color palette.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = themeMode == i,
                            onClick = { onThemeModeChange(i) },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        ) { Text(m.label) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "AMOLED (dark)",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = amoledMode, onCheckedChange = onAmoledChange)
                }

                HorizontalDivider()

                Text(
                    "Color palette",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.align(Alignment.Start),
                )
                if (dynamicColor) {
                    Text(
                        "Wallpaper (dynamic) colors are on — color palette picker disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Start),
                    )
                } else {
                    Row(
                        modifier = Modifier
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Dynamic color",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = dynamicColor, onCheckedChange = onDynamicColorChange)
                }

                SquishButton(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Continue") }
                Text(
                    if (mode == SetupMode.Local) {
                        "Next you'll name your ledger and pick its currency."
                    } else {
                        "Next you'll enter your server address."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Local-mode final page: ledger name + the one currency, then creation.
 *
 * The currency list is the Settings profile editor's own
 * ([currencyOptions] / [CurrencyPickerList], same ISO set, same search UI);
 * a local ledger is single-currency by construction.
 */
@Composable
internal fun LocalLedgerStep(
    store: TokenStore,
    onCreated: () -> Unit,
    /** Settings reuse (0.95.3): a Cancel back to the mode choice. */
    onCancel: (() -> Unit)? = null,
) {
    var name by rememberSaveable { mutableStateOf(DEFAULT_LOCAL_LEDGER_NAME) }
    val ctx = LocalContext.current
    var avatarPng by remember { mutableStateOf<ByteArray?>(null) }
    var avatarBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var cropSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var avatarBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { decodeAvatarSource(ctx, uri) } }
                    .onSuccess { cropSource = it }
            }
        }
    }
    val options = remember { currencyOptions() }
    var currency by rememberSaveable {
        mutableStateOf(
            defaultLocalCurrency(
                options,
                runCatching {
                    java.util.Currency.getInstance(java.util.Locale.getDefault()).currencyCode
                }.getOrNull(),
            ),
        )
    }
    var pickingCurrency by remember { mutableStateOf(false) }
    var currencyQuery by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    cropSource?.let { bmp ->
        AvatarCropDialog(
            bitmap = bmp,
            onCancel = { cropSource = null },
            onConfirm = { cropped ->
                cropSource = null
                scope.launch {
                    avatarBusy = true
                    val png = withContext(Dispatchers.IO) { encodeAvatarPng(cropped) }
                    avatarBmp = cropped
                    avatarPng = png
                    avatarBusy = false
                }
            },
        )
        return
    }

    if (pickingCurrency) {
        CurrencyPickerList(
            selected = currency,
            query = currencyQuery,
            onQuery = { currencyQuery = it },
            onBack = { pickingCurrency = false },
            onPick = {
                currency = it
                pickingCurrency = false
                currencyQuery = ""
            },
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    val currencyName = options.firstOrNull { it.first == currency }?.second ?: currency

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Your ledger on this device",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(
                    "Give it a name and pick its currency. Everything is " +
                        "stored on this phone only — you can connect a server " +
                        "later in Settings without losing this ledger.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )

                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = avatarBmp
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Ledger photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "L",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { pickImage.launch("image/*") },
                            enabled = !avatarBusy && !creating,
                        ) { Text(if (avatarPng == null) "Add photo" else "Change photo") }
                        if (avatarPng != null) {
                            TextButton(
                                onClick = { avatarPng = null; avatarBmp = null },
                                enabled = !avatarBusy && !creating,
                            ) { Text("Remove") }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ledger name") },
                    supportingText = { Text("Shown in Settings.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    "Currency",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.align(Alignment.Start),
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickingCurrency = true }
                        // The clickable row carries the label; the chevron is
                        // decoration (it is not a button of its own).
                        .semantics { contentDescription = "Change currency: $currency $currencyName" },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            currency,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            modifier = Modifier.width(52.dp),
                        )
                        Text(
                            currencyName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    "One currency for the whole ledger.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start),
                )

                if (error != null) {
                    Text(
                        error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.align(Alignment.Start),
                    )
                }

                SquishButton(
                    enabled = !creating,
                    onClick = {
                        creating = true
                        error = null
                        scope.launch {
                            try {
                                // createLocalProfile writes mirror meta —
                                // blocking DB work, off the main thread.
                                withContext(Dispatchers.IO) {
                                    val created = store.createLocalProfile(name, currency)
                                    val png = avatarPng
                                    val scopeKey = localScopeKey(created)
                                    if (png != null && scopeKey != null) {
                                        AvatarStore.store(ctx, scopeKey, png, "")
                                    }
                                }
                                onCreated()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (t: Throwable) {
                                creating = false
                                error = "Couldn't create the ledger. Try again."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (creating) "Creating…" else "Create ledger") }
                if (onCancel != null) {
                    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                }
                Text(
                    "Deleting this ledger in Settings permanently removes " +
                        "the data stored on this phone.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Server-mode final page (0.96): shows the account's profile picture fetched
 * from the server and lets the user change/remove it and set the app account
 * label — the field moved out of the sign-in step. Finishing calls [onDone],
 * which enters the app.
 */
@Composable
private fun WizardProfileStep(
    store: TokenStore,
    onDone: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val token = store.token
    val profileId = store.activeProfileId
    val accountId = store.activeAccountId
    val accountScope = if (profileId != null && accountId != null) "$profileId:$accountId" else null
    val account = remember {
        store.loadProfiles().firstOrNull { it.id == profileId }?.account(accountId)
    }
    var label by rememberSaveable { mutableStateOf(account?.label.orEmpty()) }
    var displayName by remember { mutableStateOf("") }
    var avatarFile by remember { mutableStateOf<java.io.File?>(null) }
    var avatarUrl by remember { mutableStateOf("") }
    var avatarRev by remember { mutableIntStateOf(0) }
    var avatarBusy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var cropSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    if (profileId == null || accountId == null) {
        LaunchedEffect(Unit) { onDone() }
        return
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { decodeAvatarSource(ctx, uri) } }
                    .onSuccess { cropSource = it }
                    .onFailure { error = FriendlyError.of(it, "Could not read the selected image.") }
            }
        }
    }

    LaunchedEffect(token, accountScope) {
        if (token.isNullOrBlank() || accountScope == null) return@LaunchedEffect
        ProfileCache.getOrPutEntry(token)
        ProfileCache.loadCachedAvatar(ctx, token, accountScope)
        ProfileCache.loadCachedProfile(ctx, token, accountScope)
        val prof = try {
            ProfileCache.ensure(store, token, ctx = ctx, scope = accountScope)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            ProfileCache.entry(token)?.profile
        }
        if (prof != null) {
            displayName = prof.displayName
            avatarUrl = prof.avatar
            if (label.isBlank()) label = prof.displayName
        }
        ProfileCache.refreshAvatar(ctx, store, token, accountScope)
        avatarFile = AvatarStore.read(ctx, accountScope)?.file
        avatarRev++
    }

    fun uploadCropped(cropped: android.graphics.Bitmap) {
        if (token.isNullOrBlank() || accountScope == null) return
        avatarBusy = true
        error = null
        note = null
        scope.launch {
            try {
                val png = withContext(Dispatchers.IO) { encodeAvatarPng(cropped) }
                val res = withContext(Dispatchers.IO) { Api(store).updateAvatar(token, png) }
                val avUrl = res.optString("avatar", "")
                withContext(Dispatchers.IO) { AvatarStore.store(ctx, accountScope, png, avUrl) }
                val current = ProfileCache.entry(token)?.profile
                ProfileCache.applySaved(token, current?.copy(avatar = avUrl), bumpAvatar = true, ctx = ctx, scope = accountScope)
                ProfileCache.bumpAvatar(token)
                avatarUrl = avUrl
                avatarFile = AvatarStore.read(ctx, accountScope)?.file
                avatarRev++
                note = "Photo saved."
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                error = FriendlyError.of(t, "Could not upload the photo.")
            }
            avatarBusy = false
        }
    }

    cropSource?.let { bmp ->
        AvatarCropDialog(
            bitmap = bmp,
            onCancel = { cropSource = null },
            onConfirm = { cropped ->
                cropSource = null
                uploadCropped(cropped)
            },
        )
    }

    val hasPhoto = avatarFile != null || avatarUrl.isNotBlank()
    val initial = (displayName.ifBlank { label }).trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Your profile",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(
                    "This is your account on the server. Change the picture if you " +
                        "like, and name the account for this app.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    val file = avatarFile
                    val url = avatarUrl
                    if (avatarBusy) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                    } else if (file != null) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Profile photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else if (url.isNotBlank() && token != null) {
                        AsyncImage(
                            model = attachToken(url, token),
                            contentDescription = "Profile photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text(
                            initial,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickImage.launch("image/*") },
                        enabled = !avatarBusy && !saving,
                    ) { Text(if (hasPhoto) "Change photo" else "Add photo") }
                    if (hasPhoto) {
                        TextButton(
                            enabled = !avatarBusy && !saving,
                            onClick = {
                                if (token.isNullOrBlank() || accountScope == null) return@TextButton
                                avatarBusy = true
                                error = null
                                note = null
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) { Api(store).removeAvatar(token) }
                                        withContext(Dispatchers.IO) { AvatarStore.forget(ctx, accountScope) }
                                        ProfileCache.forgetAvatar(ctx, token, accountScope)
                                        val current = ProfileCache.entry(token)?.profile
                                        ProfileCache.applySaved(
                                            token,
                                            current?.copy(avatar = ""),
                                            bumpAvatar = true,
                                            ctx = ctx,
                                            scope = accountScope,
                                        )
                                        avatarUrl = ""
                                        avatarFile = null
                                        avatarRev++
                                        note = "Photo removed."
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (t: Throwable) {
                                        error = FriendlyError.of(t, "Could not remove the photo.")
                                    }
                                    avatarBusy = false
                                }
                            },
                        ) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                    }
                }
                note?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                HorizontalDivider()

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Account label") },
                    placeholder = { Text(displayName.ifBlank { "named from your profile" }) },
                    supportingText = { Text("How this account is named inside the app.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.align(Alignment.Start),
                    )
                }

                SquishButton(
                    enabled = !saving && !avatarBusy,
                    onClick = {
                        saving = true
                        if (label.trim().isNotBlank() && label.trim() != account?.label) {
                            store.renameAccount(profileId, accountId, label.trim())
                        }
                        onDone()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (saving) "Finishing…" else "Start using the app") }
            }
        }
    }
}
