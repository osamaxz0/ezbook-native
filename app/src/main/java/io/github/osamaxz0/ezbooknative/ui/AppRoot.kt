package io.github.osamaxz0.ezbooknative.ui

import android.os.Build
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.outlined.Settings
import io.github.osamaxz0.ezbooknative.ui.icons.PieChart
import io.github.osamaxz0.ezbooknative.ui.icons.ReceiptLong
import io.github.osamaxz0.ezbooknative.ui.icons.Visibility
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import io.github.osamaxz0.ezbooknative.data.Account
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.PendingState
import io.github.osamaxz0.ezbooknative.data.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.first
import io.github.osamaxz0.ezbooknative.core.PrivacyMode
import io.github.osamaxz0.ezbooknative.core.SHORT_WINDOW_HEIGHT_DP
import io.github.osamaxz0.ezbooknative.core.useNavRail
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.LedgerBus
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.PrefillHolder
import io.github.osamaxz0.ezbooknative.core.copyText
import io.github.osamaxz0.ezbooknative.core.shareText
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.ui.accounts.AccountsScreen
import io.github.osamaxz0.ezbooknative.ui.theme.fullRoundedShape
import io.github.osamaxz0.ezbooknative.ui.theme.springDefaultEffects
import io.github.osamaxz0.ezbooknative.ui.theme.springDefaultSpatial
import io.github.osamaxz0.ezbooknative.ui.login.LoginScreen
import io.github.osamaxz0.ezbooknative.ui.login.SetupWizardScreen
import io.github.osamaxz0.ezbooknative.ui.login.isFirstRunWizard
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.ui.overview.OverviewScreen
import io.github.osamaxz0.ezbooknative.ui.quickadd.QuickAddScreen
import io.github.osamaxz0.ezbooknative.ui.components.ReportDialog
import io.github.osamaxz0.ezbooknative.ui.components.NoticeBannerHost
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.overlayHazeEffect
import io.github.osamaxz0.ezbooknative.ui.components.rememberHazeState
import io.github.osamaxz0.ezbooknative.ui.components.rememberOverlayBlur
import androidx.compose.ui.draw.blur
import io.github.osamaxz0.ezbooknative.ui.settings.SettingsScreen
import io.github.osamaxz0.ezbooknative.ui.stats.StatisticsScreen
import io.github.osamaxz0.ezbooknative.core.PhotoPage
import io.github.osamaxz0.ezbooknative.core.ProfileCache
import io.github.osamaxz0.ezbooknative.ui.media.LocalPhotoPresenter
import io.github.osamaxz0.ezbooknative.ui.media.PhotoPresenter
import io.github.osamaxz0.ezbooknative.ui.media.PhotoViewerHost
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import java.time.LocalDate
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus
import io.github.osamaxz0.ezbooknative.ui.theme.springNavLabel
import io.github.osamaxz0.ezbooknative.ui.theme.springFastEffects
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.border
import io.github.osamaxz0.ezbooknative.ui.theme.springFastSpatial
import io.github.osamaxz0.ezbooknative.ui.theme.addSheetTransformOrigin
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowEnter
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowExit
import io.github.osamaxz0.ezbooknative.ui.theme.transformOriginFromAnchor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn

private enum class Tab(val label: String, val icon: ImageVector) {
    Overview("Overview", Icons.Rounded.Home),
    Details("Details", Icons.AutoMirrored.Rounded.ReceiptLong),
    Statistics("Statistics", Icons.Rounded.PieChart),
    Settings("Settings", Icons.Rounded.Settings),
}

private object ShakeThresholds {
    // Sampling and filter coefficients.
    const val SAMPLING_DELAY = android.hardware.SensorManager.SENSOR_DELAY_GAME // ~50 Hz
    const val GRAVITY_ALPHA = 0.08f
    const val FLAT_GRAVITY_EPSILON = 0.80f

    // Detection thresholds.
    const val DEAD_BAND = 5.5f                     // m/s^2 on the dominant axis (relative to gravity)
    const val REQUIRED_REVERSALS = 3                 // number of accepted direction changes (first excursion sets 0)
    const val MIN_SWING_PEAK = 8.5f                 // m/s^2 per swing to count as a real swing
    const val MIN_SWINGS = 2                        // at least this many swings in the burst must reach MIN_SWING_PEAK
    const val FLAT_LINEAR_LIMIT = 2.5f              // m/s^2; quiet motion on all axes means "flat / still"
    const val MIN_REVERSAL_GAP_MS = 90L
    const val MAX_REVERSAL_GAP_MS = 400L
    const val COOLDOWN_MS = 2000L
}

private class ShakeState {
    @Volatile var lastTrigger = 0L
    var gravityX = 0f
    var gravityY = 0f
    var gravityZ = android.hardware.SensorManager.GRAVITY_EARTH
    var gravityKnown = false
    var linearX = 0f
    var linearY = 0f
    var linearZ = 0f
    var linearMag = 0f
    var lastReversal = 0L
    var lastSign = 0
    var reversalCount = 0
    var currentSwingPeak = 0f
    var qualifiedSwings = 0
    var near = false
    var registered = false
    var usedFusedSource = false

    /**
     * Base verdict of the last line actually written to Debug ("VALID",
     * "veto:flat", ...). Shake evaluated at ~50 Hz; logging every sample
     * floods the ring buffer and the crash report, so a line is only written
     * when the verdict STATE changes — full detail is on that one line.
     */
    var lastLoggedVerdict = ""
}

private fun ShakeState.process(ctx: android.content.Context?, lx: Float, ly: Float, lz: Float): Boolean {
    val nowMs = System.currentTimeMillis()
    val linearMag = kotlin.math.sqrt(lx * lx + ly * ly + lz * lz)
    var reason = "accepted"
    if (near) {
        reversalCount = 0; lastSign = 0; currentSwingPeak = 0f; qualifiedSwings = 0; lastReversal = 0L
        reason = "veto:near"
    } else {
        val isFlat = Math.abs(gravityZ - android.hardware.SensorManager.GRAVITY_EARTH) < ShakeThresholds.FLAT_GRAVITY_EPSILON &&
            Math.abs(lx) < ShakeThresholds.FLAT_LINEAR_LIMIT &&
            Math.abs(ly) < ShakeThresholds.FLAT_LINEAR_LIMIT &&
            Math.abs(lz) < ShakeThresholds.FLAT_LINEAR_LIMIT
        if (isFlat) {
            reversalCount = 0; lastSign = 0; currentSwingPeak = 0f; qualifiedSwings = 0; lastReversal = 0L
            reason = "veto:flat"
        } else {
            if (linearMag > currentSwingPeak) currentSwingPeak = linearMag
            linearX = lx; linearY = ly; linearZ = lz; this.linearMag = linearMag

            val dominantRaw = if (Math.abs(lx) >= Math.abs(ly) && Math.abs(lx) >= Math.abs(lz)) lx
                else if (Math.abs(ly) >= Math.abs(lz)) ly else lz
            val sign = when {
                dominantRaw > ShakeThresholds.DEAD_BAND -> 1
                dominantRaw < -ShakeThresholds.DEAD_BAND -> -1
                else -> 0
            }
            val gap = if (lastReversal == 0L) -1L else (nowMs - lastReversal)
            var tooFast = false
            var tooSlow = false
            if (sign != 0) {
                if (lastSign != 0 && sign != lastSign) {
                    if (gap in 1 until ShakeThresholds.MIN_REVERSAL_GAP_MS) {
                        tooFast = true
                        reason = "veto:too-fast (${gap}ms < ${ShakeThresholds.MIN_REVERSAL_GAP_MS}ms)"
                    } else if (gap > ShakeThresholds.MAX_REVERSAL_GAP_MS) {
                        tooSlow = true
                        // Finalise the swing that just ended, then start a new burst.
                        if (currentSwingPeak >= ShakeThresholds.MIN_SWING_PEAK) qualifiedSwings++
                        // qualifiedSwings is reset because the old burst no longer counts.
                        reversalCount = 1
                        currentSwingPeak = linearMag
                        lastReversal = nowMs
                        lastSign = sign
                        qualifiedSwings = 0
                        reason = "reset:too-slow (${gap}ms > ${ShakeThresholds.MAX_REVERSAL_GAP_MS}ms)"
                    } else {
                        if (currentSwingPeak >= ShakeThresholds.MIN_SWING_PEAK) qualifiedSwings++
                        reversalCount++
                        currentSwingPeak = linearMag
                        lastReversal = nowMs
                        lastSign = sign
                        reason = "reversal accepted"
                    }
                } else if (lastSign == 0 || lastReversal == 0L) {
                    lastReversal = nowMs
                    lastSign = sign
                    reason = "first-excursion"
                } else {
                    lastSign = sign
                }
            }
            if (sign == 0) reason = if (reason == "accepted" || reason == "first-excursion") "dead-band" else reason
            // Staleness reset: a burst that went quiet is discarded on the next event.
            if (lastReversal != 0L && (nowMs - lastReversal) > ShakeThresholds.MAX_REVERSAL_GAP_MS) {
                reversalCount = 0; lastSign = 0; currentSwingPeak = 0f; qualifiedSwings = 0; lastReversal = 0L
                reason = "veto:expired (${nowMs - lastReversal}ms > ${ShakeThresholds.MAX_REVERSAL_GAP_MS}ms)"
            }
            val enoughReversals = reversalCount >= ShakeThresholds.REQUIRED_REVERSALS
            val swingsWithPeak = qualifiedSwings + (if (currentSwingPeak >= ShakeThresholds.MIN_SWING_PEAK) 1 else 0)
            val enoughSwings = swingsWithPeak >= ShakeThresholds.MIN_SWINGS
            val cooldownOk = (nowMs - lastTrigger) >= ShakeThresholds.COOLDOWN_MS

            val verdictReason = when {
                tooFast -> reason
                reason.startsWith("veto:expired") -> reason
                tooSlow -> reason
                !cooldownOk -> "veto:cooldown (${nowMs - lastTrigger}ms < ${ShakeThresholds.COOLDOWN_MS}ms)"
                !enoughReversals -> "veto:insufficient-reversals ($reversalCount < ${ShakeThresholds.REQUIRED_REVERSALS})"
                !enoughSwings -> "veto:peak-too-low ($swingsWithPeak swings >= ${ShakeThresholds.MIN_SWING_PEAK}, need ${ShakeThresholds.MIN_SWINGS})"
                else -> "VALID"
            }
            val shakeLine =
                "lin=%.2f swingPeak=%.2f rev=%d qual=%d swings=%d gap=%d near=%b flat=%b cooldownOk=%b verdict=%s".format(
                    linearMag, currentSwingPeak, reversalCount, qualifiedSwings, swingsWithPeak, gap, near, isFlat, cooldownOk, verdictReason)
            val verdictBase = verdictReason.substringBefore(" (")
            if (verdictBase != lastLoggedVerdict) {
                lastLoggedVerdict = verdictBase
                io.github.osamaxz0.ezbooknative.core.Debug.log("shake", shakeLine)
            }
            if (verdictReason == "VALID") {
                lastTrigger = nowMs
                reversalCount = 0; lastSign = 0; currentSwingPeak = 0f; qualifiedSwings = 0; lastReversal = 0L
                return true
            }
            return false
        }
    }
    run {
        val base = reason.substringBefore(" (")
        if (base != lastLoggedVerdict) {
            lastLoggedVerdict = base
            io.github.osamaxz0.ezbooknative.core.Debug.log(
                "shake",
                "lin=%.2f swingPeak=%.2f rev=%d near=%b verdict=%s".format(
                    linearMag, currentSwingPeak, reversalCount, near, reason),
            )
        }
    }
    return false
}

@Composable
fun AppRoot(
    store: TokenStore,
    themeIndex: Int = store.themeIndex,
    themeMode: Int = store.themeMode,
    dynamicColor: Boolean = store.dynamicColor,
    amoledMode: Boolean = store.amoledMode,
    onPaletteChange: (Int) -> Unit = { store.themeIndex = it },
    onThemeModeChange: (Int) -> Unit = { store.themeMode = it },
    onDynamicColorChange: (Boolean) -> Unit = { store.dynamicColor = it },
    onAmoledChange: (Boolean) -> Unit = { store.amoledMode = it },
    useCustomFont: Boolean = store.useCustomFont,
    onCustomFontChange: (Boolean) -> Unit = { store.useCustomFont = it },
) {
    val ctx = LocalContext.current
    // Recreated on every connection switch so the in-memory caches (accounts,
    // months) can never leak between servers or accounts.
    var connectionEpoch by remember { mutableIntStateOf(0) }
    val repo = remember(store, connectionEpoch) { LedgerRepo(ctx, store) }
    val context = ctx

    val signed = remember { mutableStateOf(store.isSignedIn()) }
    // A server-only backup restore from the wizard leaves a tokenless saved
    // server and no session: leave the wizard for the bare sign-in screen
    // (which explains the restored profile is signed out) instead of falling
    // back to the wizard's first step.
    var restoreNeedsSignIn by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(Tab.Overview) }
    val haptics = LocalHapticFeedback.current

    // Set once Home has completed its first load. The warm-up below waits on it.
    var homeSettled by remember { mutableStateOf(false) }

    // Startup-sync progress (0.90.22): "Syncing n/N…" while the warm-up below
    // refreshes stale mirror months/accounts; null when idle. Passed into
    // each tab's StaleChip slot — one line, the same slot as every other sync.
    var startupSyncText by remember { mutableStateOf<String?>(null) }

    // Offline-queue line for the tabs' chip slots (0.92.21): one line, same
    // slot as every other sync state. Failed/conflict reads as the chip's
    // error state; pending while must-sync shows as refreshing.
    var pendingByTx by remember(repo) { mutableStateOf<Map<Long, PendingState>>(emptyMap()) }
    LaunchedEffect(repo) { repo.pendingFlow().collect { pendingByTx = it } }
    val pendingCount = pendingByTx.size
    val failedCount = pendingByTx.values.count { it == PendingState.FAILED || it == PendingState.CONFLICT }
    val queueText: String? = when {
        pendingByTx.isEmpty() -> null
        pendingByTx.values.any { it == PendingState.PUSHING } -> "Syncing changes…"
        failedCount > 0 -> if (failedCount == 1) "1 change couldn't sync" else "$failedCount changes couldn't sync"
        repo.serverDown -> if (pendingCount == 1) "Server unreachable \u00b7 1 change waiting" else "Server unreachable \u00b7 $pendingCount changes waiting"
        !NetState.validated -> if (pendingCount == 1) "1 change waiting to sync" else "$pendingCount changes waiting to sync"
        else -> "Syncing changes…"
    }
    val queueFailed = failedCount > 0 && pendingByTx.values.none { it == PendingState.PUSHING }
    LaunchedEffect(pendingByTx, NetState.validated) {
        if (NetState.validated && pendingByTx.values.any { it == PendingState.PENDING }) repo.triggerSync()
    }

    // ── Warm-up + startup sync: refresh the rest of the mirror ──────────────
    // Every tab fetches lazily on first composition, so switching to Details or
    // Statistics always opened onto a spinner, and the Settings profile was a
    // cold ~2 s fetch because nothing ever called ProfileCache.ensure().
    //
    // Startup sync (0.90.22) generalises the old current-month/accounts warm:
    // after Home settles (its loader has just fetched the current month +
    // accounts, stamping both fresh), refresh every *stale* cached month and
    // the account list if it went stale, counting "Syncing n/N" in the chip
    // slot. Months never cached are NOT fetched — that is unbounded and would
    // be the resource hog this avoids; they load on first visit as before.
    //
    // Scoped to the connection: a sign-out or server switch cancels it (key
    // includes `repo` and `signed.value`).
    LaunchedEffect(repo, signed.value) {
        if (!signed.value) return@LaunchedEffect
        // Wait for Home to finish its first paint before adding load.
        val settled = withTimeoutOrNull(15_000) {
            snapshotFlow { homeSettled }.first { it }
        }
        if (settled == null) return@LaunchedEffect
        try {
            // A local (serverless) ledger has no server to reconcile
            // against; its repo surface owns any local seeding instead.
            if (!store.isLocalActive()) {
                repo.startupSync { startupSyncText = it }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Per-item failures are already swallowed in the repo; this is
            // only the enumeration itself failing (e.g. DB unreadable).
        } finally {
            startupSyncText = null
        }
        yield()
        // Persistent avatar picture (0.90.30): seed the entry from disk so
        // Settings paints the pfp instantly, then run the timed re-check —
        // refetch + SHA-256 compare, replacing the stored bytes only when
        // they changed. Scope mirrors LedgerRepo's scopeKey derivation.
        // Skipped for a local ledger: no account, no avatar, no token.
        if (!store.isLocalActive() && !store.isLocalConnection()) runCatching {
            val scope = run {
                val p = store.activeProfileId
                val a = store.activeAccountId
                if (p != null && a != null) "$p:$a"
                else "${store.baseUrl}|${store.token?.hashCode() ?: 0}"
            }
            ProfileCache.loadCachedProfile(ctx, store.token, scope)
            ProfileCache.ensure(store, store.token, ctx = ctx, scope = scope)
            ProfileCache.loadCachedAvatar(ctx, store.token, scope)
            ProfileCache.refreshAvatar(ctx, store, store.token, scope)
        }
    }

    if (store.shakeToHide) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(store) {
            val sensorManager = context.getSystemService(android.hardware.SensorManager::class.java)
            // When TYPE_LINEAR_ACCELERATION exists it is the primary motion source;
            // the manual gravity high-pass path is used as a fallback otherwise.
            val hasLinearAccel = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_LINEAR_ACCELERATION) != null
            val hasGravitySensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY) != null
            val accelSensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
            val linearSensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_LINEAR_ACCELERATION)
            val gravitySensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY)
            val proximitySensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_PROXIMITY)

            val state = ShakeState()

            val listener = object : android.hardware.SensorEventListener {
                override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                    val e = event ?: return
                    when (e.sensor.type) {
                        android.hardware.Sensor.TYPE_PROXIMITY -> {
                            state.near = e.values[0] < e.sensor.maximumRange
                            if (state.near) { state.reversalCount = 0; state.lastSign = 0; state.currentSwingPeak = 0f; state.qualifiedSwings = 0 }
                            return
                        }
                        android.hardware.Sensor.TYPE_GRAVITY -> {
                            state.gravityX = e.values[0]; state.gravityY = e.values[1]; state.gravityZ = e.values[2]; state.gravityKnown = true
                            return
                        }
                        android.hardware.Sensor.TYPE_ACCELEROMETER -> {
                            val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
                            // Keep a gravity estimate even when TYPE_GRAVITY exists.
                            if (!hasGravitySensor) {
                                val gx = state.gravityX * (1f - ShakeThresholds.GRAVITY_ALPHA) + x * ShakeThresholds.GRAVITY_ALPHA
                                val gy = state.gravityY * (1f - ShakeThresholds.GRAVITY_ALPHA) + y * ShakeThresholds.GRAVITY_ALPHA
                                val gz = state.gravityZ * (1f - ShakeThresholds.GRAVITY_ALPHA) + z * ShakeThresholds.GRAVITY_ALPHA
                                state.gravityX = gx; state.gravityY = gy; state.gravityZ = gz; state.gravityKnown = true
                            }
                            if (!hasLinearAccel) {
                                val lx = x - state.gravityX; val ly = y - state.gravityY; val lz = z - state.gravityZ
                                if (state.process(context, lx, ly, lz)) {
                                    PrivacyMode.toggle()
                                    io.github.osamaxz0.ezbooknative.ui.EzHaptics.pulse(context)
                                }
                            }
                            return
                        }
                        android.hardware.Sensor.TYPE_LINEAR_ACCELERATION -> {
                            if (hasLinearAccel) {
                                if (state.process(context, e.values[0], e.values[1], e.values[2])) {
                                    PrivacyMode.toggle()
                                    io.github.osamaxz0.ezbooknative.ui.EzHaptics.pulse(context)
                                }
                            }
                            return
                        }
                    }
                }
                override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
            }

            fun registerSensors() {
                if (state.registered) return
                sensorManager?.let { sm ->
                    proximitySensor?.let { sm.registerListener(listener, it, android.hardware.SensorManager.SENSOR_DELAY_UI) }
                    if (hasLinearAccel) {
                        linearSensor?.let { sm.registerListener(listener, it, ShakeThresholds.SAMPLING_DELAY) }
                        // Keep accelerometer only for the gravity estimate when no fused gravity sensor.
                        if (!hasGravitySensor) accelSensor?.let { sm.registerListener(listener, it, ShakeThresholds.SAMPLING_DELAY) }
                        gravitySensor?.let { sm.registerListener(listener, it, ShakeThresholds.SAMPLING_DELAY) }
                    } else {
                        accelSensor?.let { sm.registerListener(listener, it, ShakeThresholds.SAMPLING_DELAY) }
                    }
                    state.usedFusedSource = hasLinearAccel
                    state.registered = true
                }
            }
            fun unregisterSensors() {
                if (!state.registered) return
                sensorManager?.unregisterListener(listener)
                state.registered = false
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> registerSensors()
                    Lifecycle.Event.ON_PAUSE -> unregisterSensors()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) registerSensors()

            onDispose {
                unregisterSensors()
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    // Every message in the app funnels through this one slot: saves, deletes,
    // refresh results and privacy-mode changes. `NoticeBannerHost` dismisses it
    // after 3.4 s, so there is no second timer to keep in sync.
    var notice by remember { mutableStateOf<NoticeInfo?>(null) }
    val undoScope = rememberCoroutineScope()
    // Deferred-delete failures (0.106.0): the commit runs after the undo
    // window, so a server refusal lands here rather than in a screen coroutine.
    LaunchedEffect(repo) {
        repo.deleteFailures.collect { f ->
            notice = NoticeInfo(
                title = "Delete failed",
                detail = "${io.github.osamaxz0.ezbooknative.ui.components.deletedTxLine(f.tx, io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(ctx))} \u2014 ${f.message}",
                positive = false,
                negative = true,
                icon = Icons.Rounded.Warning,
            )
        }
    }
    // Live banner height (animated by its expand/shrink): the Scaffold pads
    // its top by this much, so the banner takes layout space — content below
    // slides down as it arrives and back up as it leaves (0.90.5).
    var bannerHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    // While a banner shows, padding tracks its measured height exactly (no
    // lag — chasing a moving target with animateDpAsState lagged the
    // push-down by a beat, 0.90.14). When it hides, padding animates home
    // even if onSizeChanged never fires its final 0 after a lock/unlock
    // (the 0.90.12 stranded-strip fix, kept).
    val bannerPad = remember { Animatable(0f) }
    LaunchedEffect(notice, bannerHeight) {
        if (notice != null) {
            bannerPad.snapTo(bannerHeight.value)
        } else if (bannerPad.value != 0f) {
            bannerPad.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(PrivacyMode.toggleCount) {
        if (PrivacyMode.toggleCount > 0) {
            notice = NoticeInfo(
                title = if (PrivacyMode.hidden) "Privacy mode on" else "Privacy mode off",
                detail = if (PrivacyMode.hidden) "All values are hidden." else "Values visible again.",
                positive = true,
            )
        }
    }
    var showAccounts by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    // A nav-bar tap while Manage is open asks Manage to leave (it owns the
    // discard confirmation for an unsaved display order); the tab is applied
    // once Manage actually closes, and dropped if the user keeps editing.
    var pendingTabAfterManage by remember { mutableStateOf<Tab?>(null) }
    var manageLeaveRequest by remember { mutableIntStateOf(0) }
    // 0.100.15: anchor bounds for the Accounts/Manage grow-in (tapped control
    // and overlay surface, both in root coordinates) and the shared gate.
    var accountsAnchor by remember { mutableStateOf<Rect?>(null) }
    var manageAnchor by remember { mutableStateOf<Rect?>(null) }
    var accountsOverlayBounds by remember { mutableStateOf<Rect?>(null) }
    var manageOverlayBounds by remember { mutableStateOf<Rect?>(null) }
    val overlayMotionAllowed = rememberMotionAllowed()
    val accountsOrigin = transformOriginFromAnchor(accountsAnchor, accountsOverlayBounds ?: Rect.Zero)
    val manageOrigin = transformOriginFromAnchor(manageAnchor, manageOverlayBounds ?: Rect.Zero)
    // 0.100.17: both AppRoot-hosted overlays are in-composition panes (not
    // Dialog windows), so they need the same paneTitle / traversal group /
    // focus-on-open treatment as the 0.100.2 overlay panels.
    val accountsPanelFocus = rememberPanelFocus(showAccounts)
    val managePanelFocus = rememberPanelFocus(showManage)
    // Saveable, not plain `remember`: MainActivity declares no `configChanges`,
    // so a rotation destroys and recreates the activity, and a plain remember
    // took the open Add sheet down with it (B3). Same reason for `editId`
    // below — otherwise a rotated edit would come back as a blank new form.
    var showQuick by rememberSaveable { mutableStateOf(false) }
    // B-11 (0.104.6): the Accounts screen opened from the Add sheet's empty
    // account picker is hosted INSIDE the Add sheet, above the form. The
    // AppRoot-hosted overlay draws in the Scaffold content slot, i.e. UNDER
    // the sheet, so it used to be invisible until the sheet closed.
    var accountsOverQuick by remember { mutableStateOf(false) }
    // 0.100.9: Add-sheet grow-in origin = the Add destination's rect in root
    // coordinates; sheet bounds measured while open (clamped by the helper).
    var addButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var addSheetBounds by remember { mutableStateOf<Rect?>(null) }
    // The account editor sheet, hosted out here so it draws over the floating
    // bar instead of inside the Accounts screen's Scaffold slot.
    var sheetAccount by remember { mutableStateOf<Account?>(null) }
    var showAccountSheet by remember { mutableStateOf(false) }
    // Usage guide (0.96): shown once after the wizard finishes, and re-openable
    // from Settings → About → How it works. Page state lives here so it survives
    // the guide hiding under the real AccountEditorSheet on its account page.
    var guideVisible by remember { mutableStateOf(false) }
    var guidePage by remember { mutableIntStateOf(0) }
    var guideOpeningAccount by remember { mutableStateOf(false) }
    var guideAccountAdded by remember { mutableStateOf(false) }
    // The account being adjusted. Separate from the editor host: adjusting is a
    // transaction, not an edit of the account record, and the two must never be
    // stacked on top of each other.
    var adjustAccount by remember { mutableStateOf<Account?>(null) }
    var accountsReload by remember { mutableIntStateOf(0) }
    // Bumped when the Add sheet's in-sheet Accounts screen closes, so the
    // sheet's account picker reloads the list that may have just changed.
    var quickAccountsRefresh by remember { mutableIntStateOf(0) }
    // Saveable: see showQuick. `editTx` deliberately stays a plain remember —
    // it is only a fast path for list-only fields, and QuickAddScreen refetches
    // the row (pictures included) from the server as soon as it has the id.
    var editId by rememberSaveable { mutableStateOf<Long?>(null) }
    // The full row being edited, so the form can carry its photos (and any
    // other list-only fields) without a second round trip.
    var editTx by remember { mutableStateOf<Tx?>(null) }
    // Share-to-app prefill (0.92.11): filled by the pending-share effect below and
    // handed to QuickAddScreen as seeds; cleared in closeQuick so a later
    // manual Add never inherits a stale share.
    var shareAmount by remember { mutableStateOf<String?>(null) }
    var shareNote by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    // Offline honesty (0.90.20): reconnect refreshes the visible tab's data
    // (the resync trigger startup sync will reuse); going offline banners
    // immediately instead of after a request finally fails.
    var configResyncNonce by remember { mutableIntStateOf(0) }
    DisposableEffect(repo) {
        NetState.onRestored = {
            // A reconnect clears the last failure before the reloaders read it
            // again (F10): a cached read never touches the network, so it would
            // otherwise re-paint the pre-reconnect error forever.
            repo.clearLastError()
            repo.armReconnectReport()
            refresh++
            configResyncNonce++
            repo.triggerSync()
        }
        onDispose { NetState.onRestored = null }
    }
    // Reconnect: resync the picker configuration lists (accounts, categories,
    // tags) from the server alongside the month reload above.
    LaunchedEffect(repo, configResyncNonce) {
        if (configResyncNonce == 0) return@LaunchedEffect
        if (signed.value && !store.isLocalActive() && NetState.validated) {
            withContext(Dispatchers.IO) { repo.resyncConfigLists() }
        }
    }
    // Background queue pushes report back through the one notice slot (0.92.21).
    LaunchedEffect(repo) {
        repo.syncNotice = { n ->
            notice = NoticeInfo(
                title = n.title,
                detail = n.detail,
                positive = true,
                icon = if (n.title.startsWith("New changes")) Icons.Rounded.Refresh else null,
            )
        }
    }
    // Post-push refresh (0.92.30): a completed queue push bumps LedgerBus —
    // whoever's engine pushed, AppRoot invalidates + reloads so balances and
    // months settle on post-push server truth instead of the pre-push fetch
    // that raced it on reconnect. Also finally wires the bus for saves made
    // from QuickAddActivity, which bump it with no reader until now.
    LaunchedEffect(LedgerBus.revision) {
        if (LedgerBus.revision == 0) return@LaunchedEffect
        repo.invalidate()
        refresh++
    }
    // Online category/tag edits resync the picker lists from the server; the
    // persisted cache is kept when offline so queued saves stay usable.
    var seenConfigRevision by remember { mutableIntStateOf(LedgerBus.configRevision) }
    LaunchedEffect(LedgerBus.configRevision) {
        val rev = LedgerBus.configRevision
        if (rev == seenConfigRevision) return@LaunchedEffect
        seenConfigRevision = rev
        if (signed.value && !store.isLocalActive() && NetState.validated) {
            withContext(Dispatchers.IO) { repo.resyncCategoriesAndTags() }
        }
    }
    // Same for account edits: refresh the account picker list from the server
    // when online, keeping the mirror copy as the offline fallback.
    var seenAccountsRevision by remember { mutableIntStateOf(LedgerBus.accountsRevision) }
    LaunchedEffect(LedgerBus.accountsRevision) {
        val rev = LedgerBus.accountsRevision
        if (rev == seenAccountsRevision) return@LaunchedEffect
        seenAccountsRevision = rev
        if (signed.value && !store.isLocalActive() && NetState.validated) {
            withContext(Dispatchers.IO) { repo.resyncAccounts() }
        }
    }
    LaunchedEffect(NetState.validated) {
        // A local ledger never syncs, so going offline changes nothing for it.
        if (!NetState.validated && !store.isLocalActive()) {
            notice = NoticeInfo(
                title = "You're offline",
                detail = "Changes save on this device and sync when you're back online.",
                positive = false,
                negative = true,
                icon = Icons.Rounded.Warning,
            )
        }
    }

    if (!signed.value) {
        val onSignedIn: () -> Unit = {
            signed.value = true
            connectionEpoch++
            refresh++
        }
        // First-run only (no saved profiles): the setup wizard wraps the
        // same LoginScreen stages. Returning users (profiles exist) keep
        // the bare login below, unchanged.
        val savedProfiles = store.loadProfiles()
        if (!restoreNeedsSignIn && isFirstRunWizard(signedIn = signed.value, profiles = savedProfiles)) {
            SetupWizardScreen(
                store = store,
                themeMode = themeMode,
                amoledMode = amoledMode,
                themeIndex = themeIndex,
                dynamicColor = dynamicColor,
                onThemeModeChange = onThemeModeChange,
                onAmoledChange = onAmoledChange,
                onPaletteChange = onPaletteChange,
                onDynamicColorChange = onDynamicColorChange,
                onSignedIn = {
                    onSignedIn()
                    guidePage = 0
                    guideVisible = true
                },
                onRestoredFromBackup = onSignedIn,
                onRestoreNeedsSignIn = { restoreNeedsSignIn = true },
            )
        } else {
            LoginScreen(store, onSignedIn)
        }
        return
    }

    // Share-to-app (0.92.11): peek at the holder's snapshot state — never
    // destructively consume. ShareActivity fully covers this activity, so
    // the composition is disposed and re-entered around it (warm shares
    // died exactly there: seeds in plain remember were gone on re-entry);
    // the holder survives that cycle, and this effect re-firing on
    // re-entry is what reopens the sheet. Cleared in closeQuick. Behind
    // the sign-in gate, so a signed-out share waits for login. An empty
    // share opens nothing.
    val pendingAmount = PrefillHolder.amount
    val pendingNote = PrefillHolder.note
    LaunchedEffect(pendingAmount, pendingNote) {
        Debug.log("share", "pending hasAmount=${pendingAmount != null} noteBlank=${pendingNote.isNullOrBlank()}")
        if (pendingAmount != null || !pendingNote.isNullOrBlank()) {
            shareAmount = pendingAmount
            shareNote = pendingNote
            editId = null
            editTx = null
            showQuick = true
            Debug.log("share", "sheet open requested")
        }
    }

    // A crash from a previous run is surfaced once, before anything else, so it
    // cannot be missed and can be shared straight away.
    var crashReport by remember { mutableStateOf(Debug.unseenCrash(ctx)) }
    crashReport?.let { report ->
        ReportDialog(
            title = "Last crash",
            text = report,
            onDismiss = {
                Debug.markSeen(ctx)
                crashReport = null
            },
            onCopy = { copyText(ctx, "Crash report", report) },
            onShare = { shareText(ctx, "ezBookkeeping crash report", report) },
        )
    }

    // The Add/Edit sheet and the palette picker rise from the screen bottom
    // over the floating bar; the app behind them is blurred the same way the
    // category picker blurs the form.
    var showPalettePicker by remember { mutableStateOf(false) }
    // Incremented when the quick-add scrim is tapped; QuickAddScreen observes it
    // so the discard confirmation covers the background-tap close path too.
    var quickCloseNonce by remember { mutableStateOf(0) }

    fun closeQuick(saved: Boolean) {
        Debug.log("share", "closeQuick saved=$saved seeds=${shareAmount != null}/${shareNote != null}")
        // editId is deliberately NOT cleared here: the sheet animates out while
        // still composed, and blanking it would flash an empty form on the way.
        // Every path that opens the sheet sets editId explicitly first.
        showQuick = false
        accountsOverQuick = false
        // The share seeds die with the sheet that consumed them.
        shareAmount = null
        shareNote = null
        PrefillHolder.clear()
        // Only a save changed anything. A discard must not invalidate or bump
        // `refresh`: that forced a full accounts+month refetch (and a second
        // of "Syncing…" on Home) for closing a sheet that never saved.
        if (saved) {
            repo.invalidate()
            refresh++
        }
    }

    // Real backdrop blur (Haze) — `Modifier.blur` does nothing below API 31.
    // v0.20.1: revert to 0.12 blur architecture. Haze source on the Scaffold
    // was added after 0.12 and captures inner Modifier.blur content, so tab
    // blurs stopped rendering even though the card sheet (outside the source)
    // still blurred. Tabs use Modifier.blur locally as in 0.12; sheets keep
    // Haze (proven working). Do NOT touch this without retesting on-device.
    val hazeState = rememberHazeState()
    val quickBlur = rememberOverlayBlur(
        showQuick || showPalettePicker || showAccountSheet || adjustAccount != null,
    )

    // ── Shift diagnostic was here: removed once the cause was known ─
    // The "list moving" on sheet close / tab switch was `showingCache` flashing
    // in OverviewScreen, not layout drift. Probes are gone; do not re-add them
    // without a fresh measurement plan.
    var tabOverlayOpen by remember { mutableStateOf(false) }
    // Range drilldown (0.92.0): Stats row tap -> Details scoped view.
    // Cleared on leaving the Details tab (below) or via its chip's X.
    var detailsDrill by remember { mutableStateOf<io.github.osamaxz0.ezbooknative.data.DrillRequest?>(null) }
    // NOTE (0.91.1): the hoisted month picker that used to live here was
    // dead code — `monthPickerTarget` was written by all three tabs and
    // read by nothing; each tab renders its own local MonthPickerOverlay
    // (AppRoot comment at the quick-add layer says the same). Deleted;
    // `tabOverlayOpen` remains as the blur signal AppRoot passes down.
    // Photo viewer presenter (0.92.17): the host is rendered in the outer Box below, above the
    // Scaffold, so the floating bottom bar cannot draw over its chrome. TxDetailSheet presents
    // through the CompositionLocal; the sheet stays composed underneath, intact on return.
    val photoPresenter = remember { PhotoPresenter() }
    // The presented gallery (multi-photo paging, A3): every page's target + thumbnail
    // source id, the page to open on, and the gallery's key. A one-photo gallery is
    // the old single-photo presentation; paging/clamping lives in the viewer.
    var photoPages by remember { mutableStateOf<List<PhotoPage>?>(null) }
    var photoStartIndex by remember { mutableIntStateOf(0) }
    var photoGalleryKey by remember { mutableStateOf<String?>(null) }
    SideEffect {
        photoPresenter.present = { pages, startIndex, galleryKey ->
            photoPages = pages
            photoStartIndex = startIndex
            photoGalleryKey = galleryKey
        }
    }
    // Tablet-landscape rail (0.92.27, owner-approved, enforced — no
    // setting): the side rail replaces the floating pill only in
    // landscape-shaped windows at least 600dp wide. See useNavRail.
    val useRail = rememberUseNavRail()
    // Rail vs camera cutout (0.92.34): the camera sits centred on the
    // physical top edge, so in landscape it lands mid-height on the left or
    // right edge. In the cutout-left rotation it can bite the rail pill's
    // left edge — and under a DPI override that triggers the rail on a
    // phone it can reach the icon column. Claim the horizontal cutout
    // inset (the tab screens already honour it) and feed it to the
    // Scaffold/banner start pads so content tracks the shifted pill.
    // LTR literal: supportsRtl="false", start is always left.
    val railCutoutStart = if (useRail) {
        with(LocalDensity.current) {
            WindowInsets.displayCutout.getLeft(density, LayoutDirection.Ltr).toDp()
        }
    } else 0.dp
    // 0.100.14: one adaptive rail width feeds the rail, the Scaffold start pad
    // and the banner offset so content tracks a large-font rail.
    val navRailWidth = navRailWidthFor(LocalDensity.current.fontScale)
    val applyTab: (Tab) -> Unit = { dest ->
        tab = dest
        if (dest != Tab.Details) detailsDrill = null
        showAccounts = false
        showAccountSheet = false
    }
    val onSelectTab: (Tab) -> Unit = { dest ->
        if (showManage) {
            // Manage is an overlay above the tabs: closing it (through its
            // own discard confirmation) is part of switching tabs, otherwise
            // it stays stacked over the destination.
            pendingTabAfterManage = dest
            manageLeaveRequest++
        } else {
            applyTab(dest)
        }
    }
    val onAddTab: () -> Unit = {
        editId = null
        // editTx carries the edited row's photos into the form.
        // Leaving it set would seed a brand-new transaction with
        // the previous one's pictures (and save them onto it).
        editTx = null
        showQuick = true
    }
    Box(Modifier.fillMaxSize()) {
      CompositionLocalProvider(LocalPhotoPresenter provides photoPresenter) {
        // Rail as a Box sibling, NOT a Row split: a RowScope implicit
        // receiver around the Scaffold makes the sheets' in-flow
        // AnimatedVisibility calls ambiguous in this Compose version
        // (same trap as the reverted in-flow banner host, 0.90.5).
        // The Scaffold is start-padded past the rail instead.
        if (useRail) {
          EzNavRail(
              selected = tab,
              onSelect = onSelectTab,
              onAdd = onAddTab,
              width = navRailWidth,
              onAddBounds = { addButtonBounds = it },
          )
        }
        Scaffold(
            modifier = Modifier
                // Push-down for the banner (0.90.5): its animated height pads
                // the Scaffold top, so the tabs slide down as it arrives and
                // back up as it leaves. Padding — not imePadding — and the
                // banner height is the only thing feeding it, so sheet
                // open/close still cannot shift the Recent transactions list.
                .padding(start = if (useRail) navRailWidth + navRailMargin + railCutoutStart else 0.dp, top = bannerPad.value.dp)
                // Blur only. The Scaffold must NOT take imePadding: the Add sheet
                // is a sibling above it and applies its own insets, so any inset
                // change here re-measures the whole Scaffold and shifts the
                // Recent transactions list when the sheet opens or closes.
                .blur(quickBlur),
            bottomBar = {
                if (useRail) {
                    // No pill in rail mode: claim only the navigation-bar
                    // inset so `pad` keeps the same bottom contract the
                    // pill's measured height used to feed (0.92.27).
                    Spacer(Modifier.fillMaxWidth().navigationBarsPadding())
                } else {
                    EzFloatingBar(selected = tab, onSelect = onSelectTab, onAdd = onAddTab, onAddBounds = { addButtonBounds = it })
                }
            },
        ) { pad ->
            Box(Modifier.fillMaxSize()) {
                // Hoisted out of transitionSpec: the M3 Expressive motion specs
                // are what make tab switches feel like the rest of the system.
                val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                // 0.100.3 gate drift: the tab slide was ungated (scheme only).
                val tabMotionAllowed = rememberMotionAllowed()
                // Motion log: one timestamp per switch, written in
                // transitionSpec and read by the probe inside the content.
                val switchStart = remember { longArrayOf(0L) }
                // Retained per-tab saveables (0.92.8): MUST live outside the
                // AnimatedContent content lambda — inside, every page entry
                // made a fresh holder whose saved map died with the page,
                // so Stats recomposed from defaults on every tab switch.
                val tabStateHolder = rememberSaveableStateHolder()
                AnimatedContent(
                    targetState = tab,
                    label = "tab",
                    transitionSpec = {
                        // Stamped here so the motion log measures from the frame
                        // the tab actually changed, which is the same frame the
                        // incoming screen starts composing.
                        switchStart[0] = System.nanoTime()
                        // Tabs are ordered left-to-right, so a higher ordinal
                        // always means "moved right": the new page comes in from
                        // that side and the old one leaves the other way.
                        if (tabMotionAllowed) {
                            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (
                                slideInHorizontally(spatial) { w -> dir * (w / 4) } + fadeIn(effects)
                            ) togetherWith (
                                slideOutHorizontally(spatial) { w -> -dir * (w / 4) } + fadeOut(effects)
                            )
                        } else {
                            // D2: gate OFF = 200 ms cross-fade only, no slide.
                            fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                        }
                    },
                ) { current ->
                    tabStateHolder.SaveableStateProvider(current) {
                    when (current) {
                        Tab.Overview -> OverviewScreen(
                            repo = repo,
                            pad = pad,
                            overlayOpen = tabOverlayOpen,
                            overlayToggle = { tabOverlayOpen = it },
                            onSettled = { homeSettled = true },
                            onOpenDetails = { tab = Tab.Details },
                            onOpenAccount = { account: Account ->
                                sheetAccount = account
                                showAccountSheet = true
                            },
                            onOpenAccounts = { rect ->
                                accountsAnchor = rect
                                showAccounts = true
                            },
                            onEditTransaction = { tx: Tx ->
                                if (tx.editable) {
                                    editId = tx.id
                                    editTx = tx
                                    showQuick = true
                                }
                            },
                            onAdd = {
                                editId = null
                                editTx = null
                                showQuick = true
                            },
                            reloadToken = refresh,
                            startupSyncText = startupSyncText,
                            queueText = queueText,
                            queueFailed = queueFailed,
                            onSaved = { notice = it; refresh++ },
                            onNotice = { notice = it },
                        )
                        Tab.Details -> TransactionsScreenHost(
                            repo = repo,
                            pad = pad,
                            reload = refresh,
                            drill = detailsDrill,
                            onClearDrill = { detailsDrill = null },
                            onBackFromDrill = {
                                detailsDrill = null
                                tab = Tab.Statistics
                            },
                            startupSyncText = startupSyncText,
                            queueText = queueText,
                            queueFailed = queueFailed,
                            overlayOpen = tabOverlayOpen,
                            onOverlayOpen = { tabOverlayOpen = it },
                            onEdit = { tx: Tx ->
                                if (tx.editable) {
                                    editId = tx.id
                                    editTx = tx
                                    showQuick = true
                                }
                            },
                            onSaved = { notice = it; refresh++ },
                            // Was missing entirely, so Details' "Couldn't
                            // refresh" banner could never appear — `onNotice`
                            // defaulted to {} and nothing said so.
                            onNotice = { notice = it },
                        )
                        Tab.Statistics -> StatisticsScreen(
                            repo,
                            pad,
                            reloadToken = refresh,
                            startupSyncText = startupSyncText,
                            queueText = queueText,
                            queueFailed = queueFailed,
                            overlayOpen = tabOverlayOpen,
                            onOverlayOpen = { tabOverlayOpen = it },
                            onNotice = { notice = it },
                            onDrill = { req ->
                                detailsDrill = req
                                tab = Tab.Details
                            },
                        )
                        Tab.Settings -> SettingsScreen(
                            store = store,
                            repo = repo,
                            pad = pad,
                            connectionVersion = connectionEpoch,
                            themeIndex = themeIndex,
                            themeMode = themeMode,
                            dynamicColor = dynamicColor,
                            amoledMode = amoledMode,
                            onPaletteChange = onPaletteChange,
                            onThemeModeChange = onThemeModeChange,
                            onDynamicColorChange = onDynamicColorChange,
                            onAmoledChange = onAmoledChange,
                            onOpenPalettePicker = { showPalettePicker = true },
                            onOpenGuide = {
                                guidePage = 0
                                guideVisible = true
                            },
                            onOpenAccounts = { rect ->
                                accountsAnchor = rect
                                showAccounts = true
                            },
                            onOpenManage = { rect ->
                                manageAnchor = rect
                                showManage = true
                            },
                            useCustomFont = useCustomFont,
                            onCustomFontChange = onCustomFontChange,
                            onConnectionChanged = {
                                connectionEpoch++
                                signed.value = store.isSignedIn()
                                tab = Tab.Overview
                                refresh++
                            },
                            onSignOut = {
                                signed.value = false
                            },
                            onNotice = { notice = it },
                        )
                    }
                    // Draws last in the frame, so it reports once the incoming
                    // screen has actually been painted.
                    TabMotionProbe(
                        label = current.label,
                        startedAt = switchStart[0],
                        running = { transition.isRunning },
                    )
                    }
                }

                AnimatedVisibility(
                    visible = showAccounts,
                    enter = anchoredGrowEnter(overlayMotionAllowed, accountsOrigin),
                    exit = anchoredGrowExit(overlayMotionAllowed, accountsOrigin),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { accountsOverlayBounds = it.boundsInRoot() }
                            .panelAccessibility("Accounts", accountsPanelFocus),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        AccountsScreen(
                            repo = repo,
                            pad = pad,
                            onBack = { showAccounts = false },
                            onEditAccount = { account ->
                                sheetAccount = account
                                showAccountSheet = true
                            },
                            reloadToken = accountsReload,
                        )
                    }
                }

                // Categories & Tags (0.97.0): identical placement and motion to
                // Accounts — inside the Scaffold content slot, respecting `pad`
                // (the floating bar / rail inset), spring up from the bottom.
                AnimatedVisibility(
                    visible = showManage,
                    enter = anchoredGrowEnter(overlayMotionAllowed, manageOrigin),
                    exit = anchoredGrowExit(overlayMotionAllowed, manageOrigin),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { manageOverlayBounds = it.boundsInRoot() }
                            .panelAccessibility("Categories & Tags", managePanelFocus),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        io.github.osamaxz0.ezbooknative.ui.manage.ManageScreen(
                            api = io.github.osamaxz0.ezbooknative.data.Api(store),
                            mirror = repo.mirror,
                            scopeKey = repo.scopeKey,
                            repo = repo,
                            pad = pad,
                            onDismiss = {
                                showManage = false
                                pendingTabAfterManage?.let(applyTab)
                                pendingTabAfterManage = null
                            },
                            leaveRequest = manageLeaveRequest,
                            onLeaveCancelled = { pendingTabAfterManage = null },
                        )
                    }
                }
            }
        }
      }

        // v0.20.1: no Haze effect here — tabs and sheets both blur via
        // Modifier.blur (0.12 pattern, proven on both devices). Month picker
        // is rendered locally in each tab, like 0.12.
        // The Add tab rises from the bottom over the blurred app: same motion as
        // the category picker, but tall enough to hold the whole form.
        Box(
            Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // The drag gesture was removed, but the enter/exit motion is the
            // animation the user expects: the sheet must still rise from the
            // bottom, not pop in. Restored from the 0.22.0 spec.
            AnimatedVisibility(
                visible = showQuick,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(160)),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = "Dismiss",
                        ) { quickCloseNonce++ },
                )
            }
            val addPanelFocus = rememberPanelFocus(showQuick)
            val addMotionAllowed = rememberMotionAllowed()
            val addOrigin = addSheetTransformOrigin(addButtonBounds, addSheetBounds ?: Rect.Zero)
            AnimatedVisibility(
                visible = showQuick,
                enter = if (addMotionAllowed) {
                    scaleIn(
                        initialScale = 0.94f,
                        transformOrigin = addOrigin,
                        animationSpec = springDefaultSpatial<Float>(),
                    ) + fadeIn(tween(200))
                } else {
                    fadeIn(tween(200))
                },
                exit = if (addMotionAllowed) {
                    scaleOut(
                        targetScale = 0.94f,
                        transformOrigin = addOrigin,
                        animationSpec = tween(200),
                    ) + fadeOut(tween(160))
                } else {
                    fadeOut(tween(200))
                },
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.92f)
                        .onGloballyPositioned { addSheetBounds = it.boundsInRoot() }
                        .panelAccessibility("Add transaction", addPanelFocus),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 18.dp,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        QuickAddScreen(
                            store,
                            onSignOut = {
                                store.token = null
                                signed.value = false
                            },
                            onDone = { saved -> closeQuick(saved) },
                            closeNonce = quickCloseNonce,
                            editId = editId,
                            editTx = editTx,
                            initialAmount = shareAmount,
                            initialNote = shareNote,
                            onSaved = { notice = it; refresh++ },
                            onServerRow = { row -> repo.putServerTx(row) },
                            // B-11: host Accounts inside this sheet (above it),
                            // not in the Scaffold slot it would be hidden under.
                            onOpenAccounts = { accountsOverQuick = true },
                            accountsRefresh = quickAccountsRefresh,
                        )
                        // In-sheet Accounts host (B-11): same screen as the
                        // AppRoot overlay, drawn over the form so "Manage
                        // accounts" from the empty account picker is visible
                        // immediately. The form stays composed underneath and
                        // comes back untouched on Back.
                        AnimatedVisibility(
                            visible = accountsOverQuick,
                            enter = anchoredGrowEnter(overlayMotionAllowed, TransformOrigin(0.5f, 1f)),
                            exit = anchoredGrowExit(overlayMotionAllowed, TransformOrigin(0.5f, 1f)),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .panelAccessibility("Accounts", rememberPanelFocus(accountsOverQuick)),
                                color = MaterialTheme.colorScheme.background,
                            ) {
                                Box(Modifier.fillMaxSize().navigationBarsPadding()) {
                                    AccountsScreen(
                                        repo = repo,
                                        pad = PaddingValues(0.dp),
                                        onBack = { accountsOverQuick = false; quickAccountsRefresh++ },
                                        onEditAccount = { account ->
                                            sheetAccount = account
                                            showAccountSheet = true
                                        },
                                        reloadToken = accountsReload,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Kept composed for the whole session: mounting it only when `notice`
        // becomes non-null makes AnimatedVisibility start in its visible state,
        // which is why the banner used to pop in with no motion.
        //
        // Top, status-bar cleared — the pre-0.51 placement, restored now that
        // the ✓/✗ flourish it collided with is gone. After a pull the user is
        // already looking here, and this is where the flourish used to sit, so
        // refresh results land where the eye already is. One host, one slot:
        // a second host at the same alignment could draw on top of this one.
        NoticeBannerHost(
            info = notice,
            onDismiss = { notice = null },
            onUndo = { info ->
                val txId = info.undoTxId
                if (txId != null) {
                    undoScope.launch {
                        val restored = runCatching { repo.undoDelete(txId) }.getOrDefault(false)
                        notice = if (restored) {
                            NoticeInfo(
                                title = "Transaction restored",
                                detail = info.detail,
                                positive = true,
                                amountMinor = info.amountMinor,
                                amountDp = info.amountDp,
                                amountCurrency = info.amountCurrency,
                            )
                        } else {
                            NoticeInfo(
                                title = "Couldn't undo",
                                detail = "The delete already went through.",
                                positive = false,
                                negative = true,
                                icon = Icons.Rounded.Warning,
                            )
                        }
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                // Rail mode: keep the banner off the rail (0.92.27).
                .padding(start = if (useRail) navRailWidth + navRailMargin + railCutoutStart + 16.dp else 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                // Report the banner's animated height so the Scaffold's top
                // padding above pushes the tabs down exactly as far as the
                // banner currently reaches (0.90.5) — and no further.
                .onSizeChanged { bannerHeight = with(density) { it.height.toDp() } },
        )
        // Drawn last in the outer Box, so it sits over the floating bottom
        // bar and the panel anchors to the true screen bottom — same layer
        // as the quick-add sheet, not inside the Scaffold content slot.
        if (showPalettePicker) {
            io.github.osamaxz0.ezbooknative.ui.settings.ThemePicker(
                selected = themeIndex,
                onSelect = {
                    showPalettePicker = false
                    onPaletteChange(it)
                },
                onClose = { showPalettePicker = false },
            )
        }
        // Usage guide: fullscreen overlay above the tabs, below sheets. Page 1's
        // real Add account sheet draws above the hidden guide; closing it
        // returns to the guide, advancing if an account was saved.
        io.github.osamaxz0.ezbooknative.ui.guide.UsageGuideHost(
            store = store,
            visible = guideVisible,
            page = guidePage,
            onPageChange = { guidePage = it },
            onOpenAddAccount = {
                guideOpeningAccount = true
                guideAccountAdded = false
                guideVisible = false
                sheetAccount = null
                showAccountSheet = true
            },
            onDismiss = {
                guideVisible = false
                guidePage = 0
                guideOpeningAccount = false
                guideAccountAdded = false
            },
        )
        // Same layer: the account editor rises over the floating bar too.
        if (showAccountSheet) {
            io.github.osamaxz0.ezbooknative.ui.accounts.AccountEditorSheet(
                repo = repo,
                edit = sheetAccount,
                onClose = {
                    showAccountSheet = false
                    if (guideOpeningAccount) {
                        guideOpeningAccount = false
                        if (guideAccountAdded) {
                            guideAccountAdded = false
                            guidePage = (guidePage + 1)
                                .coerceAtMost(io.github.osamaxz0.ezbooknative.ui.guide.USAGE_GUIDE_PAGE_COUNT - 1)
                        }
                        guideVisible = true
                    }
                },
                onChanged = {
                    repo.invalidate()
                    // 0.109.2: the Add sheet's account picker must refresh after
                    // any account create/edit/hide/delete, in every repo copy.
                    LedgerBus.bumpAccounts()
                    refresh++
                    accountsReload++
                    if (guideOpeningAccount) guideAccountAdded = true
                },
                onAdjust = { account ->
                    // Close the editor first so the two sheets never overlap;
                    // the adjust sheet is the one that should be on top.
                    showAccountSheet = false
                    adjustAccount = account
                },
            )
        }
        adjustAccount?.let { account ->
            io.github.osamaxz0.ezbooknative.ui.accounts.AdjustSheet(
                repo = repo,
                account = account,
                onClose = { adjustAccount = null },
                onChanged = {
                    repo.invalidate()
                    LedgerBus.bumpAccounts()
                    refresh++
                    accountsReload++
                },
            )
        }
        // Photo viewer, drawn last in the outer Box: over the Scaffold, the floating bottom
        // bar, and the presenting sheet (which stays composed underneath). Hosted in its own
        // full-screen Dialog (0.92.18): the restored ModalBottomSheet draws in a dialog
        // window, which always sits above the activity window — an activity-window host
        // rendered UNDER the sheet, centre photo and all. The dialog window stacks above
        // the sheet's; the viewer owns back/gestures (dismiss flags off, see below).
        photoPages?.takeIf { it.isNotEmpty() }?.let { pages ->
            photoGalleryKey?.let { galleryKey ->
                Dialog(
                    onDismissRequest = { photoPages = null; photoGalleryKey = null },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                        dismissOnBackPress = false,
                        dismissOnClickOutside = false,
                    ),
                ) {
                    // The viewer dialog window must not dim what is under it: Compose's
                    // Dialog sets FLAG_DIM_BEHIND with the theme dimAmount, which darkens
                    // the presenting sheet for the viewer's whole life and only clears when
                    // this window is removed — after the close flight lands (owner, on
                    // 0.92.19: the exit dim "only goes away when the anim finishes"). The
                    // in-window backdrop box is the viewer's only dim; zero the window's.
                    // (ui 1.12.1 has no LocalDialogWindowProvider, and LocalView here is the
                    // inner AndroidComposeView, not the DialogLayout — walk up to the
                    // DialogWindowProvider ancestor. Delayed reapply: the Dialog wrapper
                    // applies its own window attrs when it shows, after our SideEffect.)
                    val viewerView = LocalView.current
                    fun viewerDialogWindow(): android.view.Window? {
                        var p: android.view.ViewParent? = viewerView.parent
                        while (p is android.view.View) {
                            (p as? DialogWindowProvider)?.window?.let { return it }
                            p = p.parent
                        }
                        return null
                    }
                    // (0.92.33) Also zero the window's EXIT animation: the
                    // platform default (fade + upward transform on the dying
                    // surface) played over the already-landed thumbnail and
                    // read as a ghost copy drifting up off it (owner A15
                    // recordings, frame-verified: ghost appears after a clean
                    // aligned frame, fades over ~8 frames). Enter keeps its
                    // platform fade-in; finishHome's 2-frame hold stays — the
                    // frames exonerate it, it prevents a neither-layer flash.
                    fun applyViewerWindowFixes() {
                        viewerDialogWindow()?.let { w ->
                            w.setDimAmount(0f)
                            w.attributes = w.attributes.apply {
                                windowAnimations = io.github.osamaxz0.ezbooknative.R.style.ViewerWindowAnimations
                            }
                        }
                    }
                    SideEffect { applyViewerWindowFixes() }
                    LaunchedEffect(viewerView) {
                        kotlinx.coroutines.delay(60)
                        applyViewerWindowFixes()
                    }
                    PhotoViewerHost(
                        pages = pages,
                        startIndex = photoStartIndex,
                        galleryKey = galleryKey,
                        onDismiss = { photoPages = null; photoGalleryKey = null },
                        onPickSaveLocation = { bytes, name -> photoPresenter.onSavePick?.invoke(bytes, name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionsScreenHost(
    repo: LedgerRepo,
    pad: PaddingValues,
    reload: Int,
    startupSyncText: String? = null,
    queueText: String? = null,
    queueFailed: Boolean = false,
    drill: io.github.osamaxz0.ezbooknative.data.DrillRequest? = null,
    onClearDrill: () -> Unit = {},
    onBackFromDrill: () -> Unit = {},
    overlayOpen: Boolean,
    onOverlayOpen: (Boolean) -> Unit,
    onMonthClick: ((Int, Int, (Int, Int) -> Unit) -> Unit)? = null,
    onEdit: (Tx) -> Unit,
    onSaved: (NoticeInfo) -> Unit,
    onNotice: (NoticeInfo) -> Unit = {},
) {
    io.github.osamaxz0.ezbooknative.ui.transactions.TransactionsScreen(
        repo = repo,
        pad = pad,
        reloadToken = reload,
        startupSyncText = startupSyncText,
        queueText = queueText,
        queueFailed = queueFailed,
        overlayOpen = overlayOpen,
        onOverlayOpen = onOverlayOpen,
        drill = drill,
        onClearDrill = onClearDrill,
        onBackFromDrill = onBackFromDrill,
        onMonthClick = onMonthClick,
        onEdit = onEdit,
        onSaved = onSaved,
        onNotice = onNotice,
    )
}

@Composable
private fun EzBottomBar(selected: Tab, onSelect: (Tab) -> Unit, onAdd: () -> Unit) {
    androidx.compose.material3.NavigationBar {
        NavigationBarItem(
            selected = selected == Tab.Overview,
            onClick = { onSelect(Tab.Overview) },
            icon = { Icon(Tab.Overview.icon, contentDescription = Tab.Overview.label) },
            label = { Text(Tab.Overview.label) },
            alwaysShowLabel = true,
        )
        NavigationBarItem(
            selected = selected == Tab.Details,
            onClick = { onSelect(Tab.Details) },
            icon = { Icon(Tab.Details.icon, contentDescription = Tab.Details.label) },
            label = { Text(Tab.Details.label) },
            alwaysShowLabel = true,
        )
        NavigationBarItem(
            selected = false,
            onClick = onAdd,
            icon = { Icon(Icons.Rounded.Add, contentDescription = "Add") },
            label = { Text("Add") },
            alwaysShowLabel = true,
        )
        NavigationBarItem(
            selected = selected == Tab.Statistics,
            onClick = { onSelect(Tab.Statistics) },
            icon = { Icon(Tab.Statistics.icon, contentDescription = Tab.Statistics.label) },
            label = { Text(Tab.Statistics.label) },
            alwaysShowLabel = true,
        )
        NavigationBarItem(
            selected = selected == Tab.Settings,
            onClick = { onSelect(Tab.Settings) },
            icon = { Icon(Tab.Settings.icon, contentDescription = Tab.Settings.label) },
            label = { Text(Tab.Settings.label) },
            alwaysShowLabel = true,
        )
    }
}

@Composable
private fun BarItem(
    tab: Tab,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = tab == selected
    val tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .clickable { onSelect(tab) }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        ) {
            Icon(
                tab.icon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .size(22.dp),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            tab.label,
            style = MaterialTheme.typography.labelMediumEmphasized,
            fontSize = 10.5.sp,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private val navDests = listOf(
    BarDest("Home", Icons.Rounded.Home, Icons.Outlined.Home, false),
    BarDest("Details", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, false),
    BarDest("Add", Icons.Rounded.Add, Icons.Rounded.Add, true),
    BarDest("Stats", Icons.Filled.PieChart, Icons.Outlined.PieChart, false),
    BarDest("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, false),
)

@Composable
private fun NavDestinationItem(
    dest: BarDest,
    isSelected: Boolean,
    showHighlight: Boolean,
    labelAlpha: Float,
    motionAllowed: Boolean,
    modifier: Modifier = Modifier,
    onActivate: () -> Unit,
) {
    val iconTint by animateColorAsState(
        targetValue = if (showHighlight) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (motionAllowed) springDefaultEffects<Color>() else snap(),
        label = "nav_icon_tint",
    )
    Row(
        modifier = modifier
            .clip(fullRoundedShape())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onActivate() }
            // 0.100.0/0.100.7: one node per destination, named once; Selected comes
            // from the committed tab, never the drag highlight. Placed AFTER clickable
            // so it clears clickable's merged semantics while pointer handling stays.
            .clearAndSetSemantics {
                contentDescription = dest.label
                role = if (dest.isAdd) Role.Button else Role.Tab
                if (!dest.isAdd) {
                    set(SemanticsProperties.Selected, isSelected)
                }
                onClick(label = dest.label) { onActivate(); true }
            }
            .heightIn(min = if (isSelected) 56.dp else 48.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = if (isSelected) 20.dp else 0.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (showHighlight) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp),
        )
        AnimatedVisibility(
            visible = isSelected,
            enter = if (motionAllowed) {
                expandHorizontally(springNavLabel<IntSize>()) +
                    fadeIn(springFastEffects<Float>())
            } else {
                EnterTransition.None
            },
            exit = if (motionAllowed) {
                shrinkHorizontally(springNavLabel<IntSize>()) +
                    fadeOut(springFastEffects<Float>())
            } else {
                ExitTransition.None
            },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { alpha = labelAlpha },
            ) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (showHighlight) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                    // One line, shrunk to fit (F8/B-02): maxLines 2 wrapped
                    // "Settings" mid-word ("Settin / gs") at large font scales
                    // and grew the pill; autoSize keeps the whole word.
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(8.sp, 14.sp),
                )
            }
        }
    }
}

/**
 * Landscape rail destination (0.100.12, owner report): icon above label,
 * compact column item — the portrait bar's icon+label pill was too wide for
 * the rail and read as "obese". Same one-node cleared semantics as the bar.
 */
@Composable
private fun RailDestinationItem(
    dest: BarDest,
    isSelected: Boolean,
    motionAllowed: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onActivate: () -> Unit,
) {
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (motionAllowed) springDefaultEffects<Color>() else snap(),
        label = "rail_icon_tint",
    )
    Column(
        modifier = modifier
            .clip(fullRoundedShape())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onActivate() }
            .clearAndSetSemantics {
                contentDescription = dest.label
                role = if (dest.isAdd) Role.Button else Role.Tab
                if (!dest.isAdd) {
                    set(SemanticsProperties.Selected, isSelected)
                }
                onClick(label = dest.label) { onActivate(); true }
            }
            .defaultMinSize(minWidth = 48.dp, minHeight = if (compact) 40.dp else 48.dp)
            .padding(horizontal = 4.dp, vertical = if (compact) 2.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (isSelected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = dest.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            // Same single-line fit as the bar (F8/B-02): the rail is 88 dp
            // wide, so at large font scales the label shrinks instead of
            // wrapping mid-word.
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(7.sp, 12.sp),
        )
    }
}

@Composable
private fun EzFloatingBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    onAdd: () -> Unit,
    onAddBounds: (Rect) -> Unit = {},
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val dests = navDests
    val motionAllowed = rememberMotionAllowed()

    var itemRects by remember { mutableStateOf<Map<Int, androidx.compose.ui.unit.IntRect>>(emptyMap()) }
    var dragX by remember { mutableStateOf<Float?>(null) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var lastDragHapticIndex by remember { mutableStateOf<Int?>(null) }

    fun nearestIndex(x: Float): Int? =
        itemRects.minByOrNull { (_, r) -> kotlin.math.abs((r.left + r.width / 2f) - x) }?.key

    LaunchedEffect(selected) {
        if (dragIndex != null && barIndexOf(selected) == dragIndex) dragIndex = null
    }

    val selectedIndex = barIndexOf(selected)
    val highlightIndex = dragIndex ?: selectedIndex
    val pillSpec = if (motionAllowed) springDefaultSpatial<Float>() else snap()
    // 0.100.8 indicator micro-motion: a 0.92→1 pulse on the pill itself (never
    // the clickable item) when the committed selection lands. Gate off snaps.
    val pillScale = remember { Animatable(1f) }
    var lastSelectedIndex by remember { mutableStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex, motionAllowed) {
        if (!motionAllowed) {
            lastSelectedIndex = selectedIndex
            pillScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (selectedIndex != lastSelectedIndex) {
            lastSelectedIndex = selectedIndex
            pillScale.snapTo(0.92f)
            pillScale.animateTo(1f, springFastSpatial())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            // The Scaffold's bottomBar slot does not apply system insets to a
            // custom bar (only NavigationBar does that for itself), so this has
            // to be claimed here.
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .shadow(8.dp, fullRoundedShape())
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, fullRoundedShape()),
            shape = fullRoundedShape(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                val currentRect = itemRects[highlightIndex]
                val minLeftPx = itemRects.values.minOfOrNull { it.left }?.toFloat() ?: 0f
                val maxRightPx = itemRects.values.maxOfOrNull { it.right }?.toFloat() ?: 0f
                val pillWidthPx by animateFloatAsState(
                    targetValue = (currentRect?.width ?: 0).toFloat(),
                    animationSpec = pillSpec,
                    label = "pill_width",
                )
                val pillHeightPx by animateFloatAsState(
                    targetValue = (currentRect?.height ?: 0).toFloat(),
                    animationSpec = pillSpec,
                    label = "pill_height",
                )
                val pillLeftPx by animateFloatAsState(
                    targetValue = dragX?.let {
                        (it - pillWidthPx / 2f).coerceIn(minLeftPx, (maxRightPx - pillWidthPx).coerceAtLeast(minLeftPx))
                    } ?: (currentRect?.left ?: 0).toFloat(),
                    animationSpec = pillSpec,
                    label = "pill_left",
                )
                val pillTopPx by animateFloatAsState(
                    targetValue = (currentRect?.top ?: 0).toFloat(),
                    animationSpec = pillSpec,
                    label = "pill_top",
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillLeftPx.roundToInt(), pillTopPx.roundToInt()) }
                        .size(with(density) { pillWidthPx.toDp() }, with(density) { pillHeightPx.toDp() })
                        .graphicsLayer {
                            scaleX = pillScale.value
                            scaleY = pillScale.value
                        }
                        .clip(fullRoundedShape())
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    dragX = offset.x
                                    val index = nearestIndex(offset.x)
                                    dragIndex = index
                                    lastDragHapticIndex = index
                                },
                                onHorizontalDrag = { change, _ ->
                                    dragX = change.position.x
                                    val index = nearestIndex(change.position.x)
                                    if (index != lastDragHapticIndex) {
                                        lastDragHapticIndex = index
                                        haptics.ezFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    dragIndex = index
                                },
                                onDragEnd = {
                                    dragX?.let { x ->
                                        val index = nearestIndex(x)
                                        index?.let { idx ->
                                            val dest = dests.getOrNull(idx)
                                            if (dest != null && dest.isAdd) onAdd() else tabForBarIndex(idx)?.let(onSelect)
                                        }
                                    }
                                    dragX = null
                                    dragIndex = null
                                    lastDragHapticIndex = null
                                },
                                onDragCancel = {
                                    dragX = null
                                    dragIndex = null
                                    lastDragHapticIndex = null
                                },
                            )
                        },
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dests.forEachIndexed { index, dest ->
                        val busy = highlightIndex == index
                        val isCurrent = !dest.isAdd && tabForBarIndex(index) == selected
                        val activate: () -> Unit = {
                            haptics.ezFeedback(HapticFeedbackType.LongPress)
                            if (dest.isAdd) onAdd() else tabForBarIndex(index)?.let(onSelect)
                        }
                        NavDestinationItem(
                            dest = dest,
                            isSelected = isCurrent,
                            showHighlight = busy,
                            // D8: visual collapse only while dragging (motion only).
                            labelAlpha = if (motionAllowed && dragIndex != null) 0f else 1f,
                            motionAllowed = motionAllowed,
                            onActivate = activate,
                            modifier = Modifier.onGloballyPositioned {
                                val bounds = it.boundsInParent()
                                itemRects = itemRects + (index to IntRect(
                                    bounds.left.toInt(),
                                    bounds.top.toInt(),
                                    bounds.right.toInt(),
                                    bounds.bottom.toInt(),
                                ))
                                if (dest.isAdd) onAddBounds(it.boundsInRoot())
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Whether the navigation rail (vs the floating pill) applies to the
 * current window, re-evaluated on every configuration change. Window
 * bounds come from `currentWindowMetrics` (the window, not the
 * display — freeform/split windows must gate on their own size);
 * pre-API-30 falls back to the activity configuration, which is the
 * window size in multi-window mode there too.
 */
@Composable
private fun rememberUseNavRail(): Boolean {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    return remember(config.screenWidthDp, config.screenHeightDp, config.densityDpi) {
        val (wDp, hDp) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = context.getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
            val scale = config.densityDpi / 160f
            (bounds.width() / scale).toInt() to (bounds.height() / scale).toInt()
        } else {
            config.screenWidthDp to config.screenHeightDp
        }
        useNavRail(wDp, hDp)
    }
}

/** Rail base width and its floating margin off the start edge (0.100.12/14). */
private val navRailBaseWidth = 88.dp
private val navRailMargin = 16.dp

/**
 * Rail width grows with the system font scale (0.100.14, owner request) so a
 * 12 sp "Settings" label stays on one line at large font sizes. Density
 * independent (dp); clamped at +1.5× font scale so the rail can't eat the
 * screen. At 1× = 88 dp, at 2× = 124 dp.
 */
internal fun navRailWidthFor(fontScale: Float): Dp {
    val extra = (fontScale - 1f).coerceIn(0f, 1.5f)
    return navRailBaseWidth + 36.dp * extra
}

/**
 * Rail container corner radius (0.100.11/12): a full capsule on a tall narrow
 * rail clipped the selected pill (76 dp end radius), and the 152 dp rail was
 * too wide once labels moved under the icons (owner report). 28 dp keeps the
 * floating rounded look on the compact 88 dp rail.
 */
private val navRailShapeRadius = 28.dp

/**
 * Tablet-landscape navigation rail (0.92.27, restyled 0.92.28): the
 * pill's destinations and colours, stood upright — as a floating
 * capsule like the bottom bar (owner: not a full-height side band),
 * vertically centred, 16dp off the left/start edge. The right edge
 * keeps the scrollbars, and start is the Material rail convention.
 * Enforced by window shape (see [useNavRail]); there is no setting.
 */
@Composable
private fun EzNavRail(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    onAdd: () -> Unit,
    width: Dp,
    onAddBounds: (Rect) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val motionAllowed = rememberMotionAllowed()
    var itemRects by remember { mutableStateOf<Map<Int, androidx.compose.ui.unit.IntRect>>(emptyMap()) }
    val selectedIndex = barIndexOf(selected)
    val railSpec = if (motionAllowed) springDefaultSpatial<Float>() else snap()
    val density = LocalDensity.current
    val pillScale = remember { Animatable(1f) }
    var lastSelectedIndex by remember { mutableStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex, motionAllowed) {
        if (!motionAllowed) {
            lastSelectedIndex = selectedIndex
            pillScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (selectedIndex != lastSelectedIndex) {
            lastSelectedIndex = selectedIndex
            pillScale.snapTo(0.92f)
            pillScale.animateTo(1f, springFastSpatial())
        }
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxHeight()
            // Cutout inset BEFORE the fixed width (0.92.34): padding after
            // width() would shrink the box and clip the pill; before it,
            // total width grows by the inset and the pill shifts clear.
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .width(width + navRailMargin)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = navRailMargin, bottom = navRailMargin),
    ) {
        // Short windows (B-12/F12): at 360 dp of height the five destinations
        // do not fit and the rail clipped its last item (Settings) against the
        // edge. Compact the item paddings as soon as the space is genuinely
        // tight; a tall landscape rail is untouched. Labels keep wrapping (two
        // lines allowed) - identity is never traded for a few dp.
        val compactRail = maxHeight < 340.dp
        val railShape = RoundedCornerShape(navRailShapeRadius)
        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = navRailMargin)
                .width(width)
                .shadow(8.dp, railShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, railShape),
            shape = railShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    // 0.100.13: padding belongs on this shared parent, not on the
                    // Column — item boundsInParent are relative to the Column's
                    // content origin, so padding inside the Column shifted the
                    // pill 8 dp up/left of the selected item.
                    .padding(vertical = if (compactRail) 4.dp else 8.dp, horizontal = 8.dp),
            ) {
                val currentRect = itemRects[selectedIndex]
                val pillLeftPx by animateFloatAsState(
                    targetValue = (currentRect?.left ?: 0).toFloat(),
                    animationSpec = railSpec,
                    label = "rail_pill_left",
                )
                val pillTopPx by animateFloatAsState(
                    targetValue = (currentRect?.top ?: 0).toFloat(),
                    animationSpec = railSpec,
                    label = "rail_pill_top",
                )
                val pillWidthPx by animateFloatAsState(
                    targetValue = (currentRect?.width ?: 0).toFloat(),
                    animationSpec = railSpec,
                    label = "rail_pill_width",
                )
                val pillHeightPx by animateFloatAsState(
                    targetValue = (currentRect?.height ?: 0).toFloat(),
                    animationSpec = railSpec,
                    label = "rail_pill_height",
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillLeftPx.roundToInt(), pillTopPx.roundToInt()) }
                        .size(with(density) { pillWidthPx.toDp() }, with(density) { pillHeightPx.toDp() })
                        .graphicsLayer {
                            scaleX = pillScale.value
                            scaleY = pillScale.value
                        }
                        .clip(fullRoundedShape())
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactRail) 0.dp else 4.dp),
                ) {
                    navDests.forEachIndexed { index, dest ->
                        val isCurrent = !dest.isAdd && tabForBarIndex(index) == selected
                        val activate: () -> Unit = {
                            haptics.ezFeedback(HapticFeedbackType.LongPress)
                            if (dest.isAdd) onAdd() else tabForBarIndex(index)?.let(onSelect)
                        }
                        RailDestinationItem(
                            dest = dest,
                            isSelected = isCurrent,
                            motionAllowed = motionAllowed,
                            compact = compactRail,
                            onActivate = activate,
                            modifier = Modifier.fillMaxWidth().onGloballyPositioned {
                                val bounds = it.boundsInParent()
                                itemRects = itemRects + (index to IntRect(
                                    bounds.left.toInt(),
                                    bounds.top.toInt(),
                                    bounds.right.toInt(),
                                    bounds.bottom.toInt(),
                                ))
                                if (dest.isAdd) onAddBounds(it.boundsInRoot())
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun barIndexOf(tab: Tab): Int = when (tab) {
    Tab.Overview -> 0
    Tab.Details -> 1
    Tab.Statistics -> 3
    Tab.Settings -> 4
}

private fun tabForBarIndex(idx: Int): Tab? = when (idx) {
    0 -> Tab.Overview
    1 -> Tab.Details
    3 -> Tab.Statistics
    4 -> Tab.Settings
    else -> null
}

private data class BarDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isAdd: Boolean,
)

/**
 * How far the Add sheet must be dragged down before releasing it closes, in
 * pixels. One stop only — an intermediate "collapsed" position was tried and
 * removed: it needed a second swipe to finish the job.
 */
// (AppRootMonthPickerTarget deleted in 0.91.1 — see the note at
// `tabOverlayOpen`: the hoisted picker was write-only dead code.)

/**
 * Motion log for a tab switch, kept so a slow switch can be measured instead of
 * guessed at.
 *
 * "first draw" is the delay until the incoming screen paints its first frame —
 * that is what the eye reads as the switch being late. "settled" is when the
 * slide finished. The gap between them is the slide itself: a large gap with a
 * small first draw means the motion is fine and the screen was just slow to
 * build.
 *
 * The probe draws last in the content box, so the timestamp is taken after the
 * screen's own draw has run. A probe left over from the outgoing screen also
 * exists during a switch; it painted for an earlier timestamp, and comparing the
 * two stops it from logging a "settled" line for a switch it had no part in.
 */
@Composable
private fun TabMotionProbe(label: String, startedAt: Long, running: () -> Boolean) {
    val paintedFor = remember { longArrayOf(0L) }
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                if (paintedFor[0] == 0L && startedAt != 0L) {
                    paintedFor[0] = startedAt
                    Debug.log(
                        "motion",
                        "$label: first draw ${(System.nanoTime() - startedAt) / 1_000_000}ms after tap",
                    )
                }
            },
    )
    LaunchedEffect(label) {
        snapshotFlow { running() }.first { !it }
        if (paintedFor[0] != 0L && paintedFor[0] == startedAt) {
            Debug.log(
                "motion",
                "$label: settled in ${(System.nanoTime() - startedAt) / 1_000_000}ms",
            )
        }
    }
}
