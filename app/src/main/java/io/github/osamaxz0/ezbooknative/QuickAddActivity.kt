package io.github.osamaxz0.ezbooknative

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import io.github.osamaxz0.ezbooknative.ui.icons.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.LedgerBus
import io.github.osamaxz0.ezbooknative.core.LockGate
import io.github.osamaxz0.ezbooknative.core.applyRotationPolicy
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.ensureProfiles
import io.github.osamaxz0.ezbooknative.ui.EzHaptics
import io.github.osamaxz0.ezbooknative.ui.quickadd.QuickAddScreen
import io.github.osamaxz0.ezbooknative.ui.theme.EzBookTheme
import io.github.osamaxz0.ezbooknative.ui.theme.SeedPalettes
import io.github.osamaxz0.ezbooknative.ui.theme.resolveDarkTheme
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus

/**
 * The quick-add sheet as its own window.
 *
 * The launcher shortcut lands here instead of in [MainActivity] so adding a
 * transaction never has to push the whole app (and its ledger screens) to the
 * foreground. The window is translucent and draws its own scrim, so what sits
 * behind it is the home screen rather than anything of ours — which is also
 * why it has to be gated exactly like the app: the auto-lock rule, the theme
 * and the form are all shared, not copied.
 */
class QuickAddActivity : FragmentActivity() {

    lateinit var store: TokenStore

    /** True while the lock card covers the sheet. */
    private var locked by mutableStateOf(false)

    /** Sticky: once the user gets in, this window never re-locks itself. */
    private var unlockedHere = false

    /** The first prompt is automatic; afterwards only the button asks again. */
    private var autoPrompted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TokenStore(applicationContext)

        // Nothing to add to yet: hand off to the app, which owns the login.
        // isSignedIn() also counts an active local (serverless) ledger, so
        // the shortcut works tokenlessly (TokenStore.isLocalActive).
        if (!store.isSignedIn()) {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
            )
            finish()
            return
        }

        // The same start-up the app performs, so the sheet renders in the same
        // palette, font, blur mode and haptic setting as the rest of the UI.
        store.ensureProfiles()
        if (store.themeIndex !in SeedPalettes.indices) store.themeIndex = 0
        EzHaptics.setEnabled(store.hapticsEnabled)
        EffectsMode.mode = store.effectsMode
        EffectsMode.batterySaver = isBatterySaver()
        // A fresh window has no previous state, so only an outright "expired"
        // answer starts locked; "unchanged" means still inside the timeout.
        locked = LockGate.decide(this, store) == LockGate.Decision.Locked

        // Same rotation policy as the app: this window hosts the same Add sheet.
        applyRotationPolicy()
        enableEdgeToEdge()
        setContent {
            val dark = resolveDarkTheme(store.themeMode, isSystemInDarkTheme())
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            EzBookTheme(
                darkTheme = dark,
                dynamicColor = store.dynamicColor,
                themeIndex = store.themeIndex,
                amoledMode = store.amoledMode,
                useCustomFont = store.useCustomFont,
                fontRond = store.fontRond.toFloat(),
            ) {
                QuickAddOverlay(
                    store = store,
                    locked = locked && !unlockedHere,
                    onUnlock = { requestUnlock() },
                    onSaved = { LedgerBus.bump() },
                    onFinished = { finish() },
                )
            }
        }
    }

    /**
     * Same live re-evaluation as [MainActivity]: `configChanges` means a
     * resize/rotation recomposes in place with nothing re-running the
     * policy, so a window that crosses the 600dp/locked-landscape guards
     * mid-session would keep a stale pin (0.92.25).
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyRotationPolicy()
    }

    override fun onResume() {
        super.onResume()
        // Only the first prompt is automatic. A dismissed prompt leaves the
        // card up with its own button; re-prompting on every resume would also
        // fire after the photo picker returns.
        if (locked && !unlockedHere && !autoPrompted && !LockGate.isPrompting()) {
            autoPrompted = true
            requestUnlock()
        }
    }

    /**
     * This window never writes `lastBackgroundedAt` on stop. That timestamp is
     * what decides when [MainActivity] locks, and closing a quick-add sheet is
     * not the app going away — recording it here would make the app lock itself
     * after a transaction was added from the home screen.
     */
    private fun isBatterySaver(): Boolean =
        getSystemService(PowerManager::class.java)?.isPowerSaveMode == true

    private fun requestUnlock() {
        LockGate.request(this, store) { unlocked ->
            if (unlocked) {
                unlockedHere = true
                locked = false
            }
        }
    }
}

/**
 * The overlay itself: a scrim over the launcher with the quick-add sheet rising
 * over it, using the same motion and shape as the in-app Add tab.
 */
@Composable
private fun QuickAddOverlay(
    store: TokenStore,
    locked: Boolean,
    onUnlock: () -> Unit,
    onSaved: () -> Unit,
    onFinished: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var shown by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    // Entering is driven from the first frame so AnimatedVisibility actually
    // runs its enter transition (starting visible would snap into place).
    LaunchedEffect(Unit) { shown = true }

    var quickCloseNonce by remember { mutableStateOf(0) }
    val close: () -> Unit = {
        if (!closing) {
            closing = true
            shown = false
            // Let the exit transition play before the window goes away.
            scope.launch {
                delay(320)
                onFinished()
            }
        }
    }

    // Only while the lock card is up. With the form showing, QuickAddScreen
    // already owns Back (and stands aside for its own pickers), so a second,
    // always-on handler here would close the whole sheet from under them.
    BackHandler(enabled = locked) { close() }

    Box(
        Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = shown,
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
        val addPanelFocus = rememberPanelFocus(shown)
        AnimatedVisibility(
            visible = shown,
            enter = SheetMotion.enter(rememberMotionAllowed()),
                exit = SheetMotion.exit(rememberMotionAllowed()),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .panelAccessibility("Add transaction", addPanelFocus),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 18.dp,
            ) {
                if (locked) {
                    LockedSheet(onUnlock = onUnlock, onCancel = close)
                } else {
                    QuickAddScreen(
                        store = store,
                        // There is no session to end here; signing out belongs
                        // to the app, and this path never sees a 401 alone.
                        onSignOut = {},
                        onDone = { close() },
                        closeNonce = quickCloseNonce,
                        onSaved = { onSaved() },
                    )
                }
            }
        }
    }
}

/** The compact version of the app's lock screen, sized for the sheet. */
@Composable
private fun LockedSheet(onUnlock: () -> Unit, onCancel: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text("Locked", style = MaterialTheme.typography.headlineSmallEmphasized)
        Spacer(Modifier.height(8.dp))
        Text(
            "Confirm it's you to add a transaction.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        SquishButton(
            onClick = onUnlock,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.height(52.dp),
        ) {
            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Unlock", style = MaterialTheme.typography.labelLargeEmphasized)
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onCancel) {
            Text("Cancel", style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}
