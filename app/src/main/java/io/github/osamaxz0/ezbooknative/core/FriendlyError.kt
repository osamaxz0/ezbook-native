package io.github.osamaxz0.ezbooknative.core

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Turn a throwable into something worth showing a person.
 *
 * Raw exception text is implementation detail: `Unable to resolve host
 * "finance.example.com": No address associated with hostname` is both too long and
 * not actionable — it tells the user a DNS name failed, not that the phone is
 * offline or the server is unreachable. Equally, a JSON parse failure on an
 * HTML error page ("Value !DOCTYPE of type java.lang.String cannot be
 * converted to JSONObject") leaks internals — the translations below keep
 * only what a person can act on.
 *
 * Genuine server messages pass through with sentence hygiene (0.92.16):
 * capitalized, terminated, and with known fragments rewritten (the
 * credential failure arrives as "login name or password is wrong").
 * The API's own errors (e.g. "Transaction category cannot be blank") are
 * written for humans and are more useful than any generic wording this
 * could substitute.
 */
object FriendlyError {

    /** Host/DNS and connection failures — no reachable server at all. */
    fun isNetwork(t: Throwable): Boolean =
        t is UnknownHostException ||
            t is java.net.ConnectException ||
            t is java.net.NoRouteToHostException ||
            t is java.net.PortUnreachableException ||
            t is SocketTimeoutException ||
            t is SSLException ||
            t is java.io.IOException

    /**
     * @param fallback used when the throwable carries no usable message.
     */
    fun of(t: Throwable, fallback: String = "Could not reach the server."): String {
        if (isNetwork(t)) return when (t) {
            is UnknownHostException ->
                "Can't connect to the server — check your connection."
            is SocketTimeoutException ->
                "The server took too long to answer."
            is SSLException ->
                "Secure connection failed — check the server's certificate."
            else ->
                "Can't reach the server — check your connection."
        }
        val raw = t.message?.trim().orEmpty()
        if (raw.isEmpty()) return sentence(fallback)
        // A raw hostname-resolution string can also arrive wrapped (e.g. inside
        // a generic IOException), so match on content as well as type.
        if (raw.contains("Unable to resolve host", ignoreCase = true) ||
            raw.contains("No address associated with hostname", ignoreCase = true)
        ) {
            return "Can't connect to the server — check your connection."
        }
        // Non-JSON response (HTML error/down page from the edge or a proxy):
        // the JSON parser's complaint names the body ("Value !DOCTYPE …")
        // and internal types — say what happened instead.
        if (t is org.json.JSONException ||
            raw.contains("cannot be converted to JSONObject", ignoreCase = true) ||
            raw.contains("Value !DOCTYPE", ignoreCase = true) ||
            raw.startsWith("<!DOCTYPE", ignoreCase = true) ||
            raw.startsWith("<html", ignoreCase = true)
        ) {
            return "The server replied with something unexpected — it may be down. Try again in a moment."
        }
        // The transport prefixes server messages with "API <code> ". The code is
        // for the log; the message is what the user needs.
        val stripped = raw.replaceFirst(Regex("^API \\d{3} "), "").trim()
        if (stripped.isEmpty()) return sentence(fallback)
        // Server phrasings we rewrite outright (0.92.16): the credential
        // failure arrives as a lowercase fragment ("login name or password
        // is wrong") that reads like a schoolkid wrote it.
        if (stripped.contains("login name or password", ignoreCase = true)) {
            return "Username or password is incorrect."
        }
        return sentence(stripped)
    }

    /** Sentence hygiene for passthrough text: capitalize the first letter and
     * terminate the sentence, so a raw lowercase server fragment doesn't
     * reach the user as-is. Internal casing is untouched. */
    private fun sentence(s: String): String {
        val capitalized = s.replaceFirstChar { it.uppercaseChar().toString() }
        return if (capitalized.lastOrNull()?.isLetterOrDigit() == true) "$capitalized." else capitalized
    }
}
