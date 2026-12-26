package io.github.osamaxz0.ezbooknative.core

import org.json.JSONObject

/**
 * Reads an ezBookkeeping id.
 *
 * The server serialises every id as a JSON **string** (`json:"id,string"`)
 * because the values are 64-bit and do not fit in JavaScript's safe integer
 * range.
 *
 * Android's `org.json` converts a numeric *string* to Long through
 * `Double.parseDouble`, which rounds at 2^53. Up at 3.8e18 a double step is
 * 512, so ids that differ by a handful collapse onto the same Long:
 * 3846187278321844227 / …228 / …230 all became one value. That is why every
 * predefined category looked selected at once and picking any of them resolved
 * to the first one ("Food & Drink / Food"). Custom categories have ids far
 * apart, so they were the only ones that behaved.
 *
 * Always parse ids with this helper — never with `getLong` / `optLong`.
 */
fun JSONObject.idLong(key: String = "id"): Long {
    val raw = opt(key) ?: return 0L
    return when (raw) {
        is Number -> raw.toLong()
        is String -> raw.trim().toLongOrNull() ?: 0L
        else -> 0L
    }
}
