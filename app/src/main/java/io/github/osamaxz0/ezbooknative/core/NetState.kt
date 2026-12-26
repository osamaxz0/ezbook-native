package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.UnknownHostException

/** Thrown before a write is attempted while no validated network is reported. */
class OfflineException(message: String = "You're offline — nothing was sent.") : UnknownHostException(message)

/**
 * OS connectivity truth (0.90.20), fed by physical-network callbacks
 * (Wi-Fi/cellular/ethernet only) — no polling, no traffic. The *default*
 * network is deliberately not tracked: with a VPN (Tailscale) up it is the
 * VPN interface, which keeps reporting validated after the underlying link
 * drops (0.90.21). [validated] requires `NET_CAPABILITY_VALIDATED`
 * (the internet is actually reachable, not just Wi-Fi associated); unknown at
 * process start reads as offline (default-deny) until the first callback or
 * seed lands. VALIDATED only proves the *phone* reached the internet — the
 * server origin may still be down, so "no internet" and "request failed
 * while online" stay separate states (the failure chip covers the latter).
 *
 * Registered once from `EbApp`; callbacks arrive on the main thread.
 */
object NetState {
    var validated by mutableStateOf(false)
        private set

    /** Fired once per false→true transition: the reconnect resync trigger. */
    @Volatile var onRestored: (() -> Unit)? = null

    private var registered = false

    // Physical networks currently reporting VALIDATED (main-thread confined:
    // registration and every callback run on the main handler).
    private val validatedNetworks = mutableSetOf<Network>()

    @Synchronized
    fun register(ctx: Context) {
        if (registered) return
        registered = true
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return
        val transports = listOf(
            NetworkCapabilities.TRANSPORT_WIFI,
            NetworkCapabilities.TRANSPORT_CELLULAR,
            NetworkCapabilities.TRANSPORT_ETHERNET,
        )
        // Seed first: state is right even if callback registration then fails.
        seedValidatedNetworks(cm)
        updateValidated(validatedNetworks.isNotEmpty())
        val handler = Handler(Looper.getMainLooper())
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                // A VPN network's capabilities carry its underlying transports,
                // so it can match a physical request and stay "validated"
                // after the radio drops — exclude VPN outright (0.90.21 r3).
                if (!caps.isPhysical()) {
                    Log.d("NetState", "ignore non-physical $network")
                    return
                }
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                ) {
                    validatedNetworks += network
                } else {
                    validatedNetworks -= network
                }
                Log.d("NetState", "caps $network validated=${caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)} set=$validatedNetworks")
                updateValidated(validatedNetworks.isNotEmpty())
            }

            override fun onLost(network: Network) {
                validatedNetworks -= network
                Log.d("NetState", "lost $network set=$validatedNetworks")
                updateValidated(validatedNetworks.isNotEmpty())
            }
        }
        // ONE request with all physical transports (OR semantics). The round-1
        // per-transport registrations re-used one callback object, which
        // Android rejects as a duplicate registration — detection died both
        // ways (0.90.21 round 2).
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .also { b -> transports.forEach { b.addTransportType(it) } }
            .build()
        try {
            cm.registerNetworkCallback(req, cb, handler)
            Log.d("NetState", "registered physical callback, validated=$validated")
        } catch (t: Throwable) {
            Log.e("NetState", "registerNetworkCallback failed", t)
        }
    }

    /**
     * getAllNetworks() is deprecated in API 35 because polling is discouraged, and
     * there is no synchronous replacement that also lists non-default physical
     * networks while a VPN is active (activeNetwork would be the VPN, which we
     * deliberately exclude). This runs once at startup to seed before the
     * callback takes over; all later updates are callback-driven.
     */
    @Suppress("DEPRECATION")
    private fun seedValidatedNetworks(cm: ConnectivityManager) {
        for (n in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(n) ?: continue
            if (caps.isPhysical() &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            ) {
                validatedNetworks += n
            }
        }
    }

    private fun NetworkCapabilities.isPhysical(): Boolean =
        !hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
            (hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))

    private fun updateValidated(v: Boolean) {
        val was = validated
        validated = v
        Log.d("NetState", "validated $was -> $v")
        if (!was && v) onRestored?.invoke()
    }
}
