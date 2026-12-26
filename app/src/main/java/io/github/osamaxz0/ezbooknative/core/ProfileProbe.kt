package io.github.osamaxz0.ezbooknative.core

import io.github.osamaxz0.ezbooknative.data.ServerAccount
import io.github.osamaxz0.ezbooknative.data.ServerProfile

/**
 * TEMPORARY probe (0.74) for the duplicate-account bug.
 *
 * Three fixes were written against guesses about the stored data and none
 * worked, so this exists to make the real state observable instead of inferred.
 * Keep every line short: it goes into the same ring buffer as the rest of the
 * app log, and a dump that scrolls past the buffer cannot be read back.
 *
 * **Delete this file and every ProfileProbe call once the bug is closed.**
 */
object ProfileProbe {

    private const val MAX_ACCS = 8

    /** Inserts visible markers so leading/trailing whitespace cannot hide. */
    private fun mark(s: String?): String = if (s == null) "null" else ">$s<(${s.length})"

    /** Public form for call sites that dump a bare URL. */
    fun incoming(s: String?): String = mark(s)

    private fun tok(t: String?): String =
        if (t.isNullOrEmpty()) "empty" else "${t.length}ch:${t.take(6)}…"

    fun dump(label: String, profiles: List<ServerProfile>) {
        Debug.log("probe", "── $label: ${profiles.size} profile(s)")
        if (profiles.isEmpty()) {
            Debug.log("probe", "   (none)")
            return
        }
        profiles.forEachIndexed { i, p ->
            Debug.log(
                "probe",
                "  [$i] id=${p.id} url=${mark(p.url)} name=${mark(p.name)} accts=${p.accounts.size}",
            )
            p.accounts.take(MAX_ACCS).forEachIndexed { k, a ->
                Debug.log(
                    "probe",
                    "     [$k] id=${a.id} label=${mark(a.label)} user=${mark(a.username)} " +
                        "tok=${tok(a.token)} key=${a.stableKey}",
                )
            }
            if (p.accounts.size > MAX_ACCS) {
                Debug.log("probe", "     … +${p.accounts.size - MAX_ACCS} more")
            }
        }
    }

    /** One line per decision, carrying the exact values it was made on. */
    fun decision(what: String, detail: String) {
        Debug.log("probe", "  => $what: $detail")
    }

    /** Why [a] and [b] did or did not match, field by field. */
    fun compare(incoming: ServerAccount, existing: ServerAccount, result: Boolean) {
        Debug.log(
            "probe",
            "  ~~ match=$result incoming{label=${mark(incoming.label)},user=${mark(incoming.username)}} " +
                "vs existing{label=${mark(existing.label)},user=${mark(existing.username)}} " +
                "keys=${incoming.stableKey} / ${existing.stableKey}",
        )
    }
}
