package io.github.osamaxz0.ezbooknative.core

/**
 * One server-URL normalizer for every place a user can type an address.
 *
 * Two paths used to disagree: `LoginScreen` had a local `normalize()` that
 * prefixed `https://`, while Settings' **Add server** dialog did a bare
 * `trimEnd('/')` and handed the result straight to OkHttp — so a bare
 * `finance.example.com` failed with `no protocol: finance.example.com/api/authorize.json`.
 * Keeping the rule in one function is the only way they cannot drift again.
 */
object ServerUrl {

    /** Path segment the app appends itself; stripped when a whole endpoint is pasted. */
    private const val AUTHORIZE_PATH = "/api/authorize.json"

    /**
     * Turns whatever was typed into a bare `scheme://host[:port]`.
     *
     * - blank in → blank out (callers treat that as "nothing entered")
     * - no scheme → `https://` (ezBookkeeping servers are TLS; the API layer
     *   has no way to fall back, so a bare host would otherwise reach OkHttp
     *   scheme-less and fail with an unreadable error)
     * - a pasted `…/api/authorize.json` is removed, since [io.github.osamaxz0.ezbooknative.data.Api]
     *   appends it — keeping it yields `…/api/authorize.json/api/authorize.json`
     * - trailing slashes dropped
     */
    fun normalize(raw: String): String {
        var u = raw.trim()
        if (u.isEmpty()) return ""
        // Mangled hosts were accepted verbatim and failed later as DNS
        // errors against garbage (bughunt #21). Validate structurally:
        // parseable URI, http/https scheme, a real host, sane port.
        // Invalid in → blank out, same as empty — callers already treat
        // blank as "nothing usable entered" and say so.
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://$u"
        u = u.trimEnd('/')
        if (u.endsWith(AUTHORIZE_PATH)) u = u.removeSuffix(AUTHORIZE_PATH).trimEnd('/')
        return if (isValidServerUrl(u)) u else ""
    }

    private fun isValidServerUrl(u: String): Boolean {
        if (u.any { it.isWhitespace() }) return false
        val uri = try {
            java.net.URI(u)
        } catch (e: Exception) {
            return false
        }
        if (uri.scheme != "http" && uri.scheme != "https") return false
        if (uri.host.isNullOrBlank()) return false
        val port = uri.port
        if (port != -1 && port !in 1..65535) return false
        return true
    }
}
