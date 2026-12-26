package io.github.osamaxz0.ezbooknative

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.LockGate
import io.github.osamaxz0.ezbooknative.core.applyRotationPolicy
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.ensureProfiles
import io.github.osamaxz0.ezbooknative.ui.AppRoot
import io.github.osamaxz0.ezbooknative.ui.EzHaptics
import io.github.osamaxz0.ezbooknative.ui.LockScreen
import io.github.osamaxz0.ezbooknative.ui.theme.EzBookTheme
import io.github.osamaxz0.ezbooknative.ui.theme.SeedPalettes
import io.github.osamaxz0.ezbooknative.ui.theme.resolveDarkTheme

class MainActivity : FragmentActivity() {
    lateinit var store: TokenStore

    /** True while the auto-lock screen covers the app. */
    private var locked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Turns "it feels frozen" into dropped-frame counts in the debug log.
        io.github.osamaxz0.ezbooknative.core.Perf.installFrameMetrics()
        store = TokenStore(applicationContext)
        // Fold the legacy single connection / saved-servers list into profiles.
        // Idempotent: it only runs once, then the legacy keys are gone.
        store.ensureProfiles()
        // Renew the sign-in token in the background when it is about to expire.
        // The type-1 token lasts 30 days; without this a working install would
        // quietly demand the password again every month. Failures are silent —
        // only a real 401 from the server signs anyone out.
        Thread {
            runCatching { io.github.osamaxz0.ezbooknative.data.TokenRefresh.maybeRefresh(store) }
        }.apply { isDaemon = true }.start()
        // The seed list shrank when the Nord palette was removed. Drop an index
        // that no longer exists instead of silently rendering a different one.
        if (store.themeIndex !in SeedPalettes.indices) store.themeIndex = 0
        io.github.osamaxz0.ezbooknative.ui.EzHaptics.setEnabled(store.hapticsEnabled)
        EffectsMode.mode = store.effectsMode
        EffectsMode.batterySaver = isBatterySaver()
        super.onCreate(savedInstanceState)
        // P2: pin a phone-sized window to portrait; tablets keep the system
        // default. See core/Rotation.kt for why this is a runtime call.
        applyRotationPolicy()
        enableEdgeToEdge()
        setContent {
            // Appearance lives in hoisted compose state so a palette/mode
            // change swaps the scheme in place (with a dip fade) instead of
            // recreating the activity and banging the user back to the home
            // tab. Persisted values stay in the store as the source of truth.
            var themeIndex by remember { mutableIntStateOf(store.themeIndex) }
            var themeMode by remember { mutableIntStateOf(store.themeMode) }
            var dynamicColor by remember { mutableStateOf(store.dynamicColor) }
            var amoledMode by remember { mutableStateOf(store.amoledMode) }
            var useCustomFont by remember { mutableStateOf(store.useCustomFont) }
            val fade = remember { Animatable(0f) }
            // The color the dip starts from: the OLD surface, so a dark→light
            // switch cross-fades (old dark fades over the new light content)
            // instead of flashing white for a frame.
            var fadeColor by remember { mutableStateOf<androidx.compose.ui.graphics.Color?>(null) }
            var lastSurface by remember { mutableStateOf<androidx.compose.ui.graphics.Color?>(null) }
            val scope = rememberCoroutineScope()
            fun dip() {
                scope.launch {
                    fade.snapTo(1f)
                    fade.animateTo(0f, tween(620, easing = FastOutSlowInEasing))
                }
            }
            val dark = resolveDarkTheme(themeMode, isSystemInDarkTheme())
            val view = LocalView.current
            // enableEdgeToEdge() only knows about the *system* theme; when the
            // user pins light/dark we have to re-assert the bar icon contrast
            // or the status bar icons vanish against the background.
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            EzBookTheme(
                darkTheme = dark,
                dynamicColor = dynamicColor,
                themeIndex = themeIndex,
                amoledMode = amoledMode,
                useCustomFont = useCustomFont,
                fontRond = store.fontRond.toFloat(),
            ) {
                val surfaceNow = MaterialTheme.colorScheme.surface
                SideEffect { lastSurface = surfaceNow }
                Box(Modifier.fillMaxSize()) {
                    Surface(Modifier.fillMaxSize()) {
                        // Locked content is not composed at all, so nothing from
                        // the ledger can be read (or screenshotted) behind it.
                        if (locked) LockScreen(onUnlock = { requestUnlock() }) else AppRoot(
                            store = store,
                            themeIndex = themeIndex,
                            themeMode = themeMode,
                            dynamicColor = dynamicColor,
                            amoledMode = amoledMode,
                            onPaletteChange = {
                                if (it != themeIndex) {
                                    fadeColor = lastSurface
                                    themeIndex = it
                                    store.themeIndex = it
                                    dip()
                                }
                            },
                            onThemeModeChange = {
                                if (it != themeMode) {
                                    fadeColor = lastSurface
                                    themeMode = it
                                    store.themeMode = it
                                    dip()
                                }
                            },
                            onDynamicColorChange = {
                                if (it != dynamicColor) {
                                    fadeColor = lastSurface
                                    dynamicColor = it
                                    store.dynamicColor = it
                                    dip()
                                }
                            },
                            onAmoledChange = {
                                if (it != amoledMode) {
                                    fadeColor = lastSurface
                                    amoledMode = it
                                    store.amoledMode = it
                                    dip()
                                }
                            },
                            useCustomFont = useCustomFont,
                            onCustomFontChange = {
                                if (it != useCustomFont) {
                                    fadeColor = lastSurface
                                    useCustomFont = it
                                    store.useCustomFont = it
                                    dip()
                                }
                            },
                        )
                    }
                    // Appearance dip: opaque snap over the swapped scheme,
                    // then a short reveal. Only composes while fading.
                    if (fade.value > 0.001f) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background((fadeColor ?: MaterialTheme.colorScheme.surface).copy(alpha = fade.value)),
                        )
                    }
                }
            }
        }
    }

    /** Blur's AUTO mode follows the system battery saver and nothing else. */
    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            EffectsMode.batterySaver = isBatterySaver()
        }
    }

    private var powerReceiverRegistered = false

    private fun isBatterySaver(): Boolean =
        getSystemService(PowerManager::class.java)?.isPowerSaveMode == true

    override fun onStart() {
        super.onStart()
        // Re-read on every start: the mode can change while the app is stopped,
        // and the broadcast below is only registered while we are visible.
        EffectsMode.batterySaver = isBatterySaver()
        ContextCompat.registerReceiver(
            this,
            powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        powerReceiverRegistered = true
        evaluateLock()
    }

    override fun onResume() {
        super.onResume()
        if (locked && !LockGate.isPrompting()) requestUnlock()
    }

    /**
     * The activity no longer recreates on configuration changes (see the
     * manifest), so nothing re-runs [applyRotationPolicy] on its own. That
     * matters for the dev-options "smallest width" override, which can flip the
     * policy without a relaunch. The call is idempotent — requesting the
     * orientation the activity already has does nothing — so this cannot loop.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyRotationPolicy()
    }

    override fun onStop() {
        if (powerReceiverRegistered) {
            unregisterReceiver(powerSaveReceiver)
            powerReceiverRegistered = false
        }
        super.onStop()
        // Rotating also stops the activity; that is not "leaving the app".
        if (!isChangingConfigurations && store.isSignedIn()) {
            store.lastBackgroundedAt = System.currentTimeMillis()
        }
    }

    /**
     * Applies the shared auto-lock rule. The timing decision itself lives in
     * [LockGate] so the quick-add overlay cannot drift from it.
     */
    private fun evaluateLock() {
        val decision = LockGate.decide(this, store)
        io.github.osamaxz0.ezbooknative.core.Debug.log("lock", "evaluateLock=$decision wasLocked=$locked")
        when (decision) {
            // Not enough idle time: keep whatever state we came in with.
            LockGate.Decision.Unchanged -> Unit
            LockGate.Decision.Unlocked -> locked = false
            LockGate.Decision.Locked -> locked = true
        }
    }

    private fun requestUnlock() {
        LockGate.request(this, store) { unlocked ->
            if (unlocked) locked = false
        }
    }
}
