// Adapted from opencode-mobile :feature:media / core motion (MIT, Copyright (c) 2026 Anomaly) — see THIRD_PARTY_NOTICES.md.
// Sources: MotionFrameLoop.kt rememberReduceMotion/ReduceMotionSetting; FullscreenViewer.kt rememberTalkBackEnabled.
package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Android's Reduce Motion: Remove animations (animator duration scale 0). Live-updating. */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    val reduce = remember(context) { ReduceMotionSetting.state(context) }
    return reduce.value
}

/**
 * Remove animations for the whole app, kept current by one observer so rows don't each register
 * one. Main thread only.
 */
private object ReduceMotionSetting {
    private var resolver: android.content.ContentResolver? = null
    private var state: State<Boolean>? = null

    fun state(context: Context): State<Boolean> {
        val appResolver = (context.applicationContext ?: context).contentResolver
        val current = state
        // A new application (each Robolectric test has its own) gets its own observer.
        if (current != null && resolver === appResolver) return current
        val created = mutableStateOf(read(appResolver))
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                created.value = read(appResolver)
            }
        }
        appResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        resolver = appResolver
        state = created
        return created
    }

    private fun read(resolver: android.content.ContentResolver): Boolean =
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}

/**
 * The app's single motion gate: decorative/expressive motion is allowed only
 * when all three terms hold — [EffectsMode.enabled] (Effects On, or Auto with
 * battery saver off), [rememberReduceMotion] (animator duration scale != 0),
 * and [rememberTalkBackEnabled] (touch exploration off). When false, callers
 * follow the motion-gate rules: appearance surfaces cross-fade
 * 200 ms, layout-changing collapses swap instantly — no slide, scale, expand,
 * animateContentSize, lerped scheme, sliding pill, squish or spin.
 *
 * A MotionScheme (MaterialTheme.motionScheme) is a *spec*, never a gate.
 */
@Composable
fun rememberMotionAllowed(): Boolean =
    EffectsMode.enabled && !rememberReduceMotion() && !rememberTalkBackEnabled()

/** TalkBack (touch exploration) is on. Live-updating. */
@Composable
fun rememberTalkBackEnabled(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var enabled by remember { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}
