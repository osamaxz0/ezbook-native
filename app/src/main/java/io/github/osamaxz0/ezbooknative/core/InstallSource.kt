package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/**
 * Where this install came from (0.108.0). Used only by the About / update
 * dialog: F-Droid installs point at F-Droid (its client does the update
 * checking), everything else points at the GitHub Releases page. The app
 * never makes a network request to check for updates (no telemetry; no
 * phone-home), so this is the whole update story.
 *
 * Decided by installer package, not signature: with reproducible builds the
 * same signed APK ships from GitHub and F-Droid, so the signature cannot tell
 * the channels apart. Do NOT split this into build flavors - two flavors are
 * two different APKs and break the byte-for-byte F-Droid match.
 */
enum class InstallSource { FDROID, OTHER }

private val FDROID_CLIENTS = setOf(
    "org.fdroid.fdroid",
    "org.fdroid.basic",
    "com.looker.droidify",
    "com.machiav3lli.fdroid",
)

const val RELEASES_URL = "https://github.com/osamaxz0/ezbook-native/releases"

fun installerPackage(ctx: Context): String? = runCatching {
    if (Build.VERSION.SDK_INT >= 30) {
        ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        ctx.packageManager.getInstallerPackageName(ctx.packageName)
    }
}.getOrNull()

fun installSource(ctx: Context): InstallSource =
    if (installerPackage(ctx) in FDROID_CLIENTS) InstallSource.FDROID else InstallSource.OTHER

/** F-Droid deep link first, its web listing as the fallback. */
fun openFDroidListing(ctx: Context) {
    val deep = Intent(Intent.ACTION_VIEW, Uri.parse("fdroid.app:${ctx.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { ctx.startActivity(deep) }.isSuccess
    if (!opened) openUrl(ctx, "https://f-droid.org/packages/${ctx.packageName}/")
}
