package io.github.osamaxz0.ezbooknative.data

import org.json.JSONArray
import org.json.JSONObject

/** A saved server configuration for quick login. */
data class SavedServer(
    val url: String,
    val apiKey: String? = null,
)

/** Persistence helpers for saved servers. */
fun TokenStore.loadSavedServers(): List<SavedServer> {
    val raw = prefs.getString("saved_servers", "[]") ?: "[]"
    val arr = JSONArray(raw)
    val out = mutableListOf<SavedServer>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val url = o.optString("url", "").trimEnd('/')
        if (url.isBlank()) continue
        out.add(SavedServer(url, o.optString("api_key", "").ifBlank { null }))
    }
    return out
}

fun TokenStore.saveSavedServers(list: List<SavedServer>) {
    val arr = JSONArray()
    list.forEach { s ->
        val o = JSONObject()
        o.put("url", s.url)
        o.put("api_key", s.apiKey ?: "")
        arr.put(o)
    }
    prefs.edit().putString("saved_servers", arr.toString()).apply()
}

fun TokenStore.addSavedServer(server: SavedServer) {
    val cur = loadSavedServers().toMutableList()
    val idx = cur.indexOfFirst { it.url.trimEnd('/') == server.url.trimEnd('/') }
    val normalized = server.copy(url = server.url.trimEnd('/'))
    if (idx >= 0) cur[idx] = normalized else cur.add(normalized)
    saveSavedServers(cur)
}

fun TokenStore.removeSavedServer(url: String) {
    val cur = loadSavedServers().filterNot { it.url.trimEnd('/') == url.trimEnd('/') }
    saveSavedServers(cur)
}

fun TokenStore.findSavedServer(url: String): SavedServer? {
    return loadSavedServers().firstOrNull { it.url.trimEnd('/') == url.trimEnd('/') }
}