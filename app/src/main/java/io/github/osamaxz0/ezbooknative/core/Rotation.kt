package io.github.osamaxz0.ezbooknative.core

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import android.view.WindowManager

/**
 * P2 — the app's rotation policy.
 *
 * Landscape is unusable in a phone-sized window: the Add sheet, the account
 * sheets and the floating bar are all built as a tall narrow column, and once
 * the keyboard is up the form has almost no room left. So a window whose
 * *smallest* width is below the 600 dp tablet breakpoint is pinned to portrait;
 * anything wider keeps the system default, which still respects the user's own
 * rotation lock.
 *
 * [android.content.res.Configuration.smallestScreenWidthDp] is the right
 * metric precisely because it ignores the current orientation — on a phone it
 * reads ~360 in both portrait and landscape, so the decision cannot flip (and
 * re-trigger itself in a loop) when the device turns.
 *
 * This has to be a runtime call: a manifest `android:screenOrientation` is a
 * single static enum and cannot be qualified by screen size. The alternative,
 * `configChanges` on the activity, only stops the recreate; it does not make
 * the form fit.
 *
 * **0.92.25 — two guards on the portrait pin.** The pin is a *request*: on a
 * real phone it rotates the display back to portrait. But when the display is
 * landscape-shaped AND auto-rotate is off (rotation locked landscape — a
 * locked phone turned sideways, a resized/derived display, a resized
 * desktop window), the system cannot honor the request by
 * rotating, so it falls back to size-compat: the activity is letterboxed
 * into portrait-aspect bounds inside the landscape display — a crushed
 * centred column with per-character text wrap (live-resize test, Dec 14
 * 2026, BREAK-1). In that state the landscape layout itself is fine (the
 * sheets scroll, footers pin), so the pin must not be requested. Same for
 * multi-window / desktop freeform: the window's bounds are the user's, an
 * orientation pin there can only letterbox. The phone lock is unchanged
 * everywhere the request can actually rotate the display — including a
 * cold launch held landscape with auto-rotate on.
 */
fun Activity.applyRotationPolicy() {
    requestedOrientation =
        if (shouldPinPortrait(
                smallestScreenWidthDp = resources.configuration.smallestScreenWidthDp,
                landscapeDisplay = isLandscapeDisplay(),
                autoRotateOff = isAutoRotateOff(),
                inMultiWindow = isInMultiWindowMode,
            )
        ) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            // Hand control back to the system explicitly, so a tablet is not
            // silently pinned to whatever the last device setting was.
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
}

/**
 * The portrait-pin predicate, pure so it is unit-testable without an
 * Activity. Pin only a phone-sized, single-window surface whose display
 * can actually rotate to portrait when asked.
 */
internal fun shouldPinPortrait(
    smallestScreenWidthDp: Int,
    landscapeDisplay: Boolean,
    autoRotateOff: Boolean,
    inMultiWindow: Boolean,
): Boolean =
    !inMultiWindow &&
        smallestScreenWidthDp < TABLET_SMALLEST_WIDTH_DP &&
        !(landscapeDisplay && autoRotateOff)

/**
 * 0.92.27 — tablet-landscape navigation rail gate (owner-approved,
 * enforced, no setting — same precedent as P2 above): a side rail
 * replaces the floating bottom pill only in a landscape-shaped window
 * at least 600 dp wide, where vertical space is the scarce resource
 * and the pill's height costs far more than the rail's width. Phones
 * (portrait-pinned below 600 dp smallest-width) and portrait windows
 * keep the pill. The user already chooses the layout by rotating or
 * resizing the window; a settings fork would duplicate that.
 */
internal fun useNavRail(windowWidthDp: Int, windowHeightDp: Int): Boolean =
    windowWidthDp >= TABLET_SMALLEST_WIDTH_DP && windowWidthDp > windowHeightDp

/**
 * Whether the *display* is currently landscape-shaped. Based on the
 * maximum window metrics (the display's own bounds), not the activity
 * configuration — size-compat may already have rewritten the latter into
 * portrait-aspect bounds by the time a crushed activity re-asks.
 */
private fun Activity.isLandscapeDisplay(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching {
            val bounds = getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            return bounds.width() > bounds.height()
        }
    }
    return resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
}

/**
 * Whether auto-rotate is off, i.e. the display orientation is user/host
 * locked and a portrait request cannot rotate it. A failed read keeps the
 * pre-0.92.25 behaviour (pin), never the reverse.
 */
private fun Activity.isAutoRotateOff(): Boolean =
    runCatching {
        Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
    }.getOrDefault(false)

/** The standard Android "smallest width" breakpoint for tablet layouts. */
internal const val TABLET_SMALLEST_WIDTH_DP = 600

/**
 * A window shorter than this (landscape phone, small freeform) cannot show a
 * full sheet or panel *and* the IME at once. Components use it to prefer
 * scrolling / a compact shape over auto-opening the keyboard (0.104.6).
 */
internal const val SHORT_WINDOW_HEIGHT_DP = 480
