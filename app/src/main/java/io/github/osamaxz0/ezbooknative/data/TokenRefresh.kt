package io.github.osamaxz0.ezbooknative.data

import android.util.Log
import io.github.osamaxz0.ezbooknative.core.ProfileCache

/**
 * Renews the sign-in token before it expires.
 *
 * The type-1 token lasts **30 days** by default (`TokenExpiredTime`), which is
 * far shorter than the ~395-day type-8 tokens the app used to hold. To keep a
 * working install from silently dying once a month, any active account whose
 * token is within [REFRESH_HORIZON_SECONDS] of expiry is renewed in the
 * background.
 *
 * ## Why this is not a plain "call refresh and save the result"
 *
 * `POST /api/v1/tokens/refresh.json` is throttled by the server
 * (`TokenMinRefreshInterval`, one day by default): when it decides the token is
 * too young it refreshes `last_seen` and returns a response **with no
 * `newToken` field at all**. That is a success, not a failure. Only a real
 * exception, or a declared-new token that is somehow blank, is a problem.
 *
 * ## Opaque tokens (server 2.2.0+)
 *
 * Since 2.2.0 the server issues an **opaque** token (`ebk-<type>-<payload>`)
 * instead of a JWT. The claims — including `exp` — are inside an encrypted,
 * signed blob, so [Tokens.jwtExpiresAt] returns null and there is no local
 * expiry to schedule against. `tokens/list.json` does not expose one either.
 * In that case a refresh is attempted on every app start and the server's own
 * throttle decides whether a new token is issued (at most once a day). That is
 * one extra request per start, and it is strictly safer than the old
 * expiry-gated path: the session is renewed continuously instead of only in the
 * last three days, so an install that is opened regularly never expires.
 *
 * ## What must never happen here
 *
 * A failed refresh must **not** sign the user out. Local expiry is a guess and
 * network errors are ordinary. The account stays usable until the server
 * actually answers `401`, which the API layer handles separately. This function
 * therefore swallows every failure and only logs it.
 */
object TokenRefresh {

    /** Refresh once the token is this close to expiry. */
    const val REFRESH_HORIZON_SECONDS: Long = 3L * 24 * 3600

    /**
     * Refreshes the active account's token when it is inside the horizon, or
     * when the token is opaque and its expiry cannot be read.
     *
     * Safe to call from anywhere that already does background work (app start,
     * opening Settings). It makes no request when a readable expiry is
     * comfortably in the future. An opaque token always attempts a refresh —
     * the server throttles issuance, so the cost is one request per start.
     *
     * @return true when a new token was issued and stored.
     */
    fun maybeRefresh(store: TokenStore): Boolean {
        val profile = store.loadProfiles().firstOrNull { it.id == store.activeProfileId } ?: return false
        val account = profile.account(store.activeAccountId) ?: profile.activeAccount() ?: return false
        val token = account.token
        if (token.isBlank()) return false
        val expiresAt = Tokens.jwtExpiresAt(token)
        val now = System.currentTimeMillis() / 1000L
        // A null expiry is an opaque 2.2.0+ token, not an error: refresh anyway
        // and let the server's TokenMinRefreshInterval throttle it.
        if (expiresAt != null && expiresAt - now > REFRESH_HORIZON_SECONDS) return false
        return refresh(store, profile, account)
    }

    /**
     * Forces a refresh attempt for one account, regardless of the horizon.
     * Used by "sign in again" affordances and by manual testing.
     */
    fun refresh(store: TokenStore, profile: ServerProfile, account: ServerAccount): Boolean {
        val fresh = try {
            Api.refreshToken(profile.url, account.token)
        } catch (t: Throwable) {
            Log.w("ezbk", "token refresh failed (keeping current token)", t)
            return false
        }
        // null = the server throttled us: the current token is still good.
        if (fresh == null) {
            Log.i("ezbk", "token refresh skipped by server (token still fresh)")
            return false
        }
        store.updateAccountToken(profile.id, account.id, fresh)
        // Cached profile data is keyed on the token; drop it so the next read
        // refetches instead of mixing old and new session state.
        ProfileCache.forget(account.token)
        Log.i("ezbk", "token refreshed")
        return true
    }
}
