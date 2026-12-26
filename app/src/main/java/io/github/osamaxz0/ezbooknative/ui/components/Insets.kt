package io.github.osamaxz0.ezbooknative.ui.components

import android.view.View
import android.view.ViewParent
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Bottom/side clearance for a floating sheet or dialog card: the navigation
 * bar plus the IME, on every side the system reports them.
 *
 * `imePadding()` alone is bottom-only, and a landscape IME (or a 3-button
 * navigation bar in landscape) docks to a side - the padding then never
 * appears where the obstruction actually is. Top is deliberately excluded:
 * sheets are bottom-anchored and an IME never covers from the top.
 */
@Composable
fun Modifier.navAndImePadding(): Modifier =
    windowInsetsPadding(
        WindowInsets.navigationBars.union(WindowInsets.ime)
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
    )

@Suppress("DEPRECATION")
private fun setLegacyImeResize(window: android.view.Window) {
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
}

/**
 * Makes a Compose [androidx.compose.ui.window.Dialog]'s window resize for the
 * IME.
 *
 * A dialog is its own window and does not inherit the activity's
 * `adjustResize`; with the default (non-resizing) soft-input mode the system
 * consumes the IME insets for panning, so `imePadding()`/`navAndImePadding()`
 * inside the dialog measure zero and a footer can sit behind the keyboard.
 * Call this once inside the dialog content (it is a no-op in the activity
 * window). Pairs with `DialogProperties(decorFitsSystemWindows = false)`.
 */
@Composable
fun DialogImeResize() {
    val view = LocalView.current
    // SideEffect + a delayed reapply, the same shape the photo viewer uses for
    // its window fixes: the Dialog wrapper applies its own window attributes
    // when it shows, after the first composition.
    fun apply() {
        var p: ViewParent? = view.parent
        while (p is View) {
            val w = (p as? DialogWindowProvider)?.window
            if (w != null) {
                // SOFT_INPUT_ADJUST_RESIZE is deprecated in API 30: from R on, the
                // dialog already runs decorFitsSystemWindows=false and Compose's IME
                // insets (navAndImePadding) handle the keyboard. Pre-R has no
                // edge-to-edge inset resizing for this dialog, so it still needs this.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) setLegacyImeResize(w)
                return
            }
            p = p.parent
        }
    }
    androidx.compose.runtime.SideEffect { apply() }
    LaunchedEffect(view) {
        kotlinx.coroutines.delay(60)
        apply()
    }
}
