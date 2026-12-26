package io.github.osamaxz0.ezbooknative.data

import java.net.URLEncoder
import java.util.Base64

/**
 * Helpers around the account token.
 *
 * Since 0.21 an account carries exactly **one** token: the normal sign-in
 * token (server token type 1) issued by `POST /api/authorize.json`. It
 * authenticates everything — API calls, profile edits, avatars, transaction
 * pictures and custom icons. It lasts 30 days by default, so its JWT `exp`
 * claim is decoded here to know when an opportunistic refresh is due.
 *
 * 🔴 **Server 2.2.0+ issues an opaque token instead of a JWT**
 * (`ebk-<type>-<payload>`). The claims are encrypted and signed server-side, so
 * every `Jwt*`-style helper below returns null for those tokens. That is
 * expected, not corruption:
 *  - expiry is unknown → `TokenRefresh` refreshes on every start and lets the
 *    server throttle (see its KDoc);
 *  - username is unknown → the sign-in screens already take it from the
 *    `result.user` / `userProfile()` response and store it on the account;
 *  - `tokenType` is null → `isLegacyApiToken` is false, which is the safe
 *    direction (an opaque token is never a pre-0.21 API token).
 *
 * Legacy JWTs keep working until server 2.3.0, so both shapes are live.
 *
 * The old second token (type 8 "API token") is gone: it could never renew
 * itself and the server refuses it on media endpoints.
 */
object Tokens {

    /**
     * `exp` claim of a JWT in epoch seconds, or null when absent/unparsable —
     * including every opaque `ebk-…` token from server 2.2.0+.
     */
    fun jwtExpiresAt(token: String): Long? = runCatching {
        val payload = token.split(".").getOrNull(1) ?: return null
        val decoded = Base64.getUrlDecoder().decode(
            payload + "=".repeat((4 - payload.length % 4) % 4)
        )
        val json = org.json.JSONObject(String(decoded, Charsets.UTF_8))
        if (!json.has("exp")) null else json.getLong("exp")
    }.getOrNull()

    /**
     * Username claim used as the server's stable account identity.
     *
     * Null for opaque tokens (server 2.2.0+); the sign-in screens store the
     * username from the API response instead, so this is only the legacy path.
     */
    fun username(token: String): String? = runCatching {
        val payload = token.split(".").getOrNull(1) ?: return null
        val decoded = Base64.getUrlDecoder().decode(
            payload + "=".repeat((4 - payload.length % 4) % 4)
        )
        org.json.JSONObject(String(decoded, Charsets.UTF_8))
            .optString("username", "")
            .trim()
            .ifBlank { null }
    }.getOrNull()

    /**
     * Server token type from the JWT `type` claim: 1 = normal sign-in token,
     * 8 = API token. Null when the token is opaque or malformed — an opaque
     * 2.2.0+ token is never a legacy API token, so null is the safe answer.
     *
     * Used to spot accounts saved by 0.20.x and earlier, which stored a
     * type-8 token. Those tokens still authenticate API calls but are
     * rejected by every media endpoint (avatars, pictures), so such an account
     * must be asked to sign in once rather than silently showing a blank
     * avatar forever.
     */
    fun tokenType(token: String): Int? = runCatching {
        val payload = token.split(".").getOrNull(1) ?: return null
        val decoded = Base64.getUrlDecoder().decode(
            payload + "=".repeat((4 - payload.length % 4) % 4)
        )
        val json = org.json.JSONObject(String(decoded, Charsets.UTF_8))
        if (!json.has("type")) null else json.getInt("type")
    }.getOrNull()

    /**
     * The JWT `userTokenId` claim. This is per-token, not per-user; it changes
     * on each sign-in and must not be used as a stable account identity.
     */
    fun userId(token: String): String? = runCatching {
        val payload = token.split(".").getOrNull(1) ?: return null
        val decoded = Base64.getUrlDecoder().decode(
            payload + "=".repeat((4 - payload.length % 4) % 4)
        )
        org.json.JSONObject(String(decoded, Charsets.UTF_8))
            .optString("userTokenId", "")
            .trim()
            .ifBlank { null }
    }.getOrNull()

    /** Server type of an API token — media endpoints refuse it. */
    const val TYPE_API = 8

    /** True when [token] is a pre-0.21 API token and needs a fresh sign-in. */
    fun isLegacyApiToken(token: String): Boolean = tokenType(token) == TYPE_API
}

/** Appends `?token=` / `&token=` to [url], skipping when already present. */
fun attachToken(url: String, token: String?): String {
    if (token.isNullOrBlank() || url.contains("token=")) return url
    val sep = if (url.contains('?')) "&" else "?"
    return url + sep + "token=" + URLEncoder.encode(token, "UTF-8")
}
