package io.github.osamaxz0.ezbooknative.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * One GPS fix, as captured on an explicit tap. Nothing in this file starts a
 * location read on its own: the caller decides when to ask.
 */
data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val provider: String? = null,
) {
    /** "±12 m", or null when the provider did not report an accuracy. */
    val accuracyLabel: String?
        get() = accuracyMeters
            ?.takeIf { it.isFinite() && it >= 0f }
            ?.let { "±${it.toInt()} m" }
}

/** "51.50722, -0.12750" — five decimals is about a metre. */
fun formatCoordinates(latitude: Double, longitude: Double): String =
    String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

/**
 * Framework-only location capture (no play-services-location, which would add
 * a ~100 MB dependency for a single one-shot fix).
 *
 * A fresh fix is requested first. Only when that times out do we fall back to
 * the newest last-known fix, so a tap never silently returns a stale position
 * unless the device genuinely cannot produce a new one.
 */
object LocationGrab {
    private const val GPS_TIMEOUT_MS = 9_000L
    private const val NETWORK_TIMEOUT_MS = 6_000L

    fun hasFine(ctx: Context): Boolean = granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)

    fun hasCoarse(ctx: Context): Boolean = granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun hasAny(ctx: Context): Boolean = hasFine(ctx) || hasCoarse(ctx)

    private fun granted(ctx: Context, permission: String): Boolean =
        ctx.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    /**
     * Returns a fix, or null when permission is missing, location is off, or no
     * provider answers in time.
     *
     * Caller must hold ACCESS_COARSE_LOCATION or ACCESS_FINE_LOCATION. A coarse
     * grant cannot use GPS on modern Android, so only the network provider is
     * attempted in that case.
     */
    @SuppressLint("MissingPermission")
    suspend fun oneShot(ctx: Context): LocationFix? {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val fine = hasFine(ctx)
        if (!fine && !hasCoarse(ctx)) return null

        val providers = buildList {
            if (fine) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { enabled(lm, it) }

        for (provider in providers) {
            val timeout = if (provider == LocationManager.GPS_PROVIDER) {
                GPS_TIMEOUT_MS
            } else {
                NETWORK_TIMEOUT_MS
            }
            val loc = withTimeoutOrNull(timeout) { current(ctx, lm, provider) }
            if (loc != null) return loc.toFix(provider)
        }

        return lastKnown(lm, providers)
    }

    private fun enabled(lm: LocationManager, provider: String): Boolean =
        runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)

    private fun lastKnown(lm: LocationManager, providers: List<String>): LocationFix? {
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) best = loc
        }
        return best?.toFix(best.provider)
    }

    private fun Location.toFix(provider: String?): LocationFix =
        LocationFix(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            provider = provider ?: this.provider,
        )

    private suspend fun current(
        ctx: Context,
        lm: LocationManager,
        provider: String,
    ): Location? = suspendCancellableCoroutine { cont ->
        val cancel = CancellationSignal()
        LocationManagerCompat.getCurrentLocation(lm, provider, cancel, ctx.mainExecutor) { loc ->
            if (cont.isActive) cont.resume(loc)
        }
        cont.invokeOnCancellation { cancel.cancel() }
    }
}
