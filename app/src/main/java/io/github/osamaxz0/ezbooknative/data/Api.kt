package io.github.osamaxz0.ezbooknative.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.Time
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.OfflineException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.osamaxz0.ezbooknative.core.Debug
import java.util.UUID

/**
 * Verdict from [Api.probeInstance] — the connection test behind stage 1 of the
 * two-stage login. It answers "is this an ezBookkeeping server at all?" before
 * the user is asked for any credentials.
 */
enum class ProbeResult {
    /** Answered like an ezBookkeeping instance — just without a token yet. */
    Confirmed,

    /** Something answered, but not with this API's signature. */
    NotEzBookkeeping,

    /** Nothing answered (bad host, no network, timeout). */
    Unreachable,
}

/**
 * Parses an API response body. Proxy/gateway error pages (Cloudflare
 * 503s and friends) are HTML, not JSON - parsing them threw a raw
 * JSONException that could vanish into a background coroutine with
 * nothing shown to the user (bug-hunt F5). Fail with a plain,
 * user-readable error instead.
 *
 * File-private top level on purpose: both the class and its
 * companion/static call paths parse response bodies.
 */
class ServerUnavailableException(message: String) : RuntimeException(message)

private fun parseJsonResponse(code: Int, text: String): JSONObject = try {
    JSONObject(text)
} catch (_: org.json.JSONException) {
    throw ServerUnavailableException(
        if (code in 200..299) "The server returned an unexpected non-JSON response."
        else "API $code (the server returned a non-JSON error page)",
    )
}

/** Pure verdict for the pre-push reachability probe's version response. */
internal fun isEzBookkeepingAlive(code: Int, body: String): Boolean {
    val j = runCatching { JSONObject(body) }.getOrNull() ?: return false
    return j.optInt("errorCode", 0) == 202012 || (code == 200 && j.has("result"))
}

class Api {
    private val baseUrl: String
    private val token: String?

    // Primary store-backed constructor (used elsewhere).
    constructor(store: TokenStore) : this(store.baseUrl, store.token)

    constructor(baseUrl: String, token: String?) {
        this.baseUrl = baseUrl.trim().trimEnd('/')
        var t = token?.trim()?.takeIf { it.isNotEmpty() }
        this.token = t
    }

    /** Stable identity for process-lived caches keyed to the connection. */
    val cacheKey: String get() = "$baseUrl|${token ?: "-"}"

    /**
     * Real server-reachability check before the offline queue pushes anything
     * (2.0.1). VALIDATED only proves the phone reached the internet; a dead
     * origin, tunnel error page or non-JSON gateway is not reachable. Short
     * timeouts and no auth: the version endpoint is public.
     */
    fun serverReachable(): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            val c = (URL("$baseUrl/api/v1/systems/version.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
            }
            conn = c
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.readText() ?: ""
            isEzBookkeepingAlive(code, text)
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    fun call(method: String, path: String, body: JSONObject? = null): JSONObject {
        val started = System.nanoTime()
        var conn: HttpURLConnection? = null
        try {
            if (body != null) requireOnline()
            val u = URL(baseUrl + path)
            val c = (u.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                // Writes fail fast (0.90.20); reads keep the longer budget.
                connectTimeout = if (body != null) 8000 else 12000
                readTimeout = if (body != null) 12000 else 20000
                // Only when a token exists \u2014 the old unconditional set sent
                // a literal "Bearer null" on pre-auth calls (deadline hygiene).
                token?.let { setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                }
                setRequestProperty("X-Timezone-Offset", Time.headerOffset())
                setRequestProperty("X-Timezone-Name", Time.zoneName())
            }
            if (body != null) {
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            conn = c
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.readText() ?: ""
            val j = parseJsonResponse(code, text)
            if (code !in 200..299 || (j.has("success") && !j.getBoolean("success"))) {
                throw RuntimeException("API $code ${j.optString("errorMessage", text.take(200))}")
            }
            return j
        } finally {
            conn?.disconnect()
            // [perf] ring-buffer timings — visible in Settings → Debug log with
            // the "perf" tag filter. Grounding for perceived-slowness reports
            // before anyone ships a guessed "fix".
            val ms = (System.nanoTime() - started) / 1_000_000
            Debug.log("perf", "$method ${path.substringBefore('?')} = $ms ms" + if (body != null) " (body)" else "")
        }
    }

    data class DownloadedFile(val bytes: ByteArray, val fileName: String, val contentType: String?)

    /**
     * Raw authenticated GET for file endpoints (e.g. data export) that return
     * bytes instead of the usual JSON envelope. On error we still parse the
     * server's JSON error body when present.
     */
    fun download(path: String): DownloadedFile {
        val started = System.nanoTime()
        var conn: HttpURLConnection? = null
        try {
            val c = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 60000
                token?.let { setRequestProperty("Authorization", "Bearer $it") }
                setRequestProperty("X-Timezone-Offset", Time.headerOffset())
                setRequestProperty("X-Timezone-Name", Time.zoneName())
            }
            conn = c
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            val contentType = c.contentType
            if (code !in 200..299) {
                val msg = runCatching {
                    JSONObject(bytes.toString(Charsets.UTF_8)).optString("errorMessage", "")
                }.getOrDefault("").ifBlank { "HTTP $code" }
                throw RuntimeException("API $code $msg".trim())
            }
            // A server-side gate may still answer with a JSON error envelope.
            if (contentType?.contains("json", ignoreCase = true) == true) {
                runCatching {
                    val j = JSONObject(bytes.toString(Charsets.UTF_8))
                    if (j.has("success") && !j.getBoolean("success")) {
                        throw RuntimeException("API $code ${j.optString("errorMessage", "Export failed")}")
                    }
                }.getOrElse { if (it is RuntimeException) throw it }
            }
            val name = parseContentDispositionFilename(c.getHeaderField("Content-Disposition"))
                ?: path.substringAfterLast('/').substringBefore('?').ifBlank { "export" }
            return DownloadedFile(bytes, name, contentType)
        } finally {
            conn?.disconnect()
            val ms = (System.nanoTime() - started) / 1_000_000
            Debug.log("perf", "GET ${path.substringBefore('?')} = $ms ms (download)")
        }
    }

    private fun parseContentDispositionFilename(header: String?): String? {
        if (header.isNullOrBlank()) return null
        // RFC 5987: filename*=UTF-8''...
        val star = Regex("""filename\*\s*=\s*UTF-8''([^;]+)""", RegexOption.IGNORE_CASE)
            .find(header)?.groupValues?.getOrNull(1)
        val raw = star ?: Regex("""filename\s*=\s*"?([^";]+)"?""", RegexOption.IGNORE_CASE)
            .find(header)?.groupValues?.getOrNull(1)
        return raw?.let { runCatching { URLDecoder.decode(it.trim(), "UTF-8") }.getOrDefault(it.trim()) }
            ?.takeIf { it.isNotBlank() }
    }

    /**
     * URL for a user-uploaded icon. The endpoint lives outside `/api/v1` and
     * authenticates through the query-string token middleware.
     */
    fun iconUrl(iconId: String?): String? {
        val id = iconId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val suffix = token?.let { "?token=" + URLEncoder.encode(it, "UTF-8") }.orEmpty()
        return "$baseUrl/icons/${URLEncoder.encode(id, "UTF-8")}.png$suffix"
    }

    fun profile(): JSONObject = call("GET", "/api/v1/users/profile/get.json").getJSONObject("result")

    fun userProfile(): UserProfile = parseUserProfile(
        call("GET", "/api/v1/users/profile/get.json").getJSONObject("result"),
    )

    fun dataStatistics(): JSONObject = call("GET", "/api/v1/data/statistics.json").getJSONObject("result")

    /** ezBookkeeping server-side transaction export (CSV/TSV). Raw file bytes, not JSON. */
    fun exportTransactions(fileType: String): DownloadedFile {
        val type = fileType.lowercase().trim()
        require(type == "csv" || type == "tsv") { "Unsupported export type: $fileType" }
        return download("/api/v1/data/export.$type")
    }
    fun accounts(visibleOnly: Boolean = true): org.json.JSONArray =
        call("GET", "/api/v1/accounts/list.json?visibleOnly=$visibleOnly").getJSONArray("result")
    fun categories(type: Int, parentId: Long = -1): org.json.JSONObject =
        call("GET", "/api/v1/transaction/categories/list.json?type=$type&parent_id=$parentId")
    fun tags(): org.json.JSONArray =
        call("GET", "/api/v1/transaction/tags/list.json").getJSONArray("result")
    /** Creates a tag in the default group and returns its info object. */
    fun createTag(name: String): JSONObject =
        call(
            "POST",
            "/api/v1/transaction/tags/add.json",
            JSONObject().put("groupId", "0").put("name", name),
        ).getJSONObject("result")
    fun createTransaction(body: JSONObject) = call("POST", "/api/v1/transactions/add.json", body).getJSONObject("result")

    fun uploadTransactionPicture(
        jpeg: ByteArray,
        clientSessionId: String = UUID.randomUUID().toString(),
    ): JSONObject {
        requireOnline()
        val boundary = "----ezbook" + UUID.randomUUID().toString().replace("-", "")
        val url = URL(baseUrl + "/api/v1/transaction/pictures/upload.json")
        val c = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            token?.let { setRequestProperty("Authorization", "Bearer $it") }
            setRequestProperty("X-Timezone-Offset", Time.headerOffset())
            setRequestProperty("X-Timezone-Name", Time.zoneName())
        }
        val pre = (
            "--$boundary\r\n" +
                "Content-Disposition: form-data; name=\"picture\"; filename=\"image.jpg\"\r\n" +
                "Content-Type: image/jpeg\r\n\r\n"
            ).toByteArray(Charsets.UTF_8)
        val session = (
            "\r\n--$boundary\r\n" +
                "Content-Disposition: form-data; name=\"clientSessionId\"\r\n\r\n" +
                clientSessionId
            ).toByteArray(Charsets.UTF_8)
        val post = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
        c.setFixedLengthStreamingMode(pre.size + jpeg.size + session.size + post.size)
        c.outputStream.use {
            it.write(pre)
            it.write(jpeg)
            it.write(session)
            it.write(post)
        }
        val code = c.responseCode
        val text = (if (code in 200..299) c.inputStream else c.errorStream)
            ?.bufferedReader()?.readText() ?: ""
        val response = parseJsonResponse(code, text)
        if (code !in 200..299 || (response.has("success") && !response.getBoolean("success"))) {
            throw RuntimeException("API $code ${response.optString("errorMessage", text.take(200))}")
        }
        return response.getJSONObject("result")
    }

    fun removeUnusedTransactionPicture(id: Long) {
        call(
            "POST",
            "/api/v1/transaction/pictures/remove_unused.json",
            JSONObject().put("id", id.toString()),
        )
    }

    // ── Account CRUD (F5) ────────────────────────────────────────────────────

    fun accountGet(id: Long): JSONObject =
        call("GET", "/api/v1/accounts/get.json?id=$id").getJSONObject("result")

    fun accountAdd(body: JSONObject): JSONObject =
        call("POST", "/api/v1/accounts/add.json", body).getJSONObject("result")

    /** Modify must carry the **full** subAccounts echo for type-2 accounts —
     *  anything omitted is treated as "remove it". Balance cannot change here
     *  (the server rejects it) and a missing `comment` wipes the stored one. */
    fun accountModify(body: JSONObject): JSONObject =
        call("POST", "/api/v1/accounts/modify.json", body).getJSONObject("result")

    fun accountHide(id: Long, hidden: Boolean) {
        call("POST", "/api/v1/accounts/hide.json", JSONObject().put("id", id.toString()).put("hidden", hidden))
    }

    /** Deleting a parent also deletes its sub-accounts (verified upstream). */
    fun accountDelete(id: Long) {
        call("POST", "/api/v1/accounts/delete.json", JSONObject().put("id", id.toString()))
    }

    /**
     * Persists the display order of an account sibling group (web UI parity:
     * Save Display Order posts the reordered list). [newDisplayOrders] is
     * (account id, displayOrder) per row.
     */
    fun accountMove(newDisplayOrders: List<Pair<Long, Int>>): Boolean {
        val arr = JSONArray()
        newDisplayOrders.forEach { (id, order) ->
            arr.put(JSONObject().put("id", id.toString()).put("displayOrder", order))
        }
        return call(
            "POST",
            "/api/v1/accounts/move.json",
            JSONObject().put("newDisplayOrders", arr),
        ).optBoolean("result", false)
    }

    // ── Category CRUD (F6) ───────────────────────────────────────────────────

    fun categoryAdd(body: JSONObject): JSONObject =
        call("POST", "/api/v1/transaction/categories/add.json", body).getJSONObject("result")

    fun categoryModify(body: JSONObject): JSONObject =
        call("POST", "/api/v1/transaction/categories/modify.json", body).getJSONObject("result")

    /** Soft-deletes (parent + its sub-categories). Fails when a transaction or
     *  template still references the category or any of its children. */
    fun categoryDelete(id: Long) {
        call("POST", "/api/v1/transaction/categories/delete.json", JSONObject().put("id", id.toString()))
    }

    /**
     * Persists a sibling group's display order in one call (web UI parity:
     * its Save Display Order posts the whole reordered sibling list).
     * [newDisplayOrders] is (category id, displayOrder) per row — verified
     * against the demo account: partial lists apply, full lists reorder.
     */
    fun categoryMove(newDisplayOrders: List<Pair<Long, Int>>): Boolean {
        val arr = JSONArray()
        newDisplayOrders.forEach { (id, order) ->
            arr.put(JSONObject().put("id", id.toString()).put("displayOrder", order))
        }
        return call(
            "POST",
            "/api/v1/transaction/categories/move.json",
            JSONObject().put("newDisplayOrders", arr),
        ).optBoolean("result", false)
    }

    // ── Tag CRUD (F6) ────────────────────────────────────────────────────────

    /** GroupId must be echoed as a string; tags created by the app sit in group 0. */
    fun tagModify(id: Long, name: String, groupId: Long = 0): JSONObject =
        call(
            "POST",
            "/api/v1/transaction/tags/modify.json",
            JSONObject().put("id", id.toString()).put("groupId", groupId.toString()).put("name", name.trim()),
        ).getJSONObject("result")

    fun tagHide(id: Long, hidden: Boolean) {
        call("POST", "/api/v1/transaction/tags/hide.json", JSONObject().put("id", id.toString()).put("hidden", hidden))
    }

    fun tagDelete(id: Long) {
        call("POST", "/api/v1/transaction/tags/delete.json", JSONObject().put("id", id.toString()))
    }

    suspend fun deleteTransaction(id: Long): JSONObject = withContext(Dispatchers.IO) {
        val body = JSONObject().put("id", id.toString())
        Debug.log("api", "deleteTransaction id=$id body=id try 1")
        try {
            val response = call("POST", "/api/v1/transactions/delete.json", body)
            Debug.log("api", "deleteTransaction pass-string response=${response.toString().take(200)}")
            response
        } catch (e: Throwable) {
            Debug.log("api", "deleteTransaction body-as-string failed: $e")
            val body2 = JSONObject().put("id", id)
            Debug.log("api", "retrying body=id numeric")
            val response2 = call("POST", "/api/v1/transactions/delete.json", body2)
            Debug.log("api", "deleteTransaction numeric response=${response2.toString().take(200)}")
            response2
        }
    }
    fun transactionsByMonth(year: Int, month: Int, trim: Boolean = true): org.json.JSONObject =
        call("GET", "/api/v1/transactions/list/by_month.json?year=$year&month=$month&with_pictures=true&trim_account=$trim&trim_category=$trim&trim_tag=$trim")
    /**
     * `with_pictures=true` is required to receive the `pictures` array —
     * without it the server omits the field entirely (verified live). The edit
     * form needs it because `modify.json` replaces the picture set wholesale,
     * so saving a form with no known pictures would delete the transaction's
     * photos.
     */
    fun transactionGet(id: Long): org.json.JSONObject =
        call("GET", "/api/v1/transactions/get.json?id=$id&with_pictures=true")
            .getJSONObject("result")
    fun modifyTransaction(body: JSONObject) =
        call("POST", "/api/v1/transactions/modify.json", body).getJSONObject("result")

    // ── Auth / profile (single sign-in token) ───────────────────────────────

    companion object {
        /** Instant refusal for writes while no validated network is reported (0.90.20). */
        private fun requireOnline() {
            if (!NetState.validated) throw OfflineException()
        }
        /**
         * Stage-1 connection test: is this address an ezBookkeeping instance?
         *
         * Hits an endpoint that needs no credentials and answers `400` with
         * `errorCode 202012 / "token is empty"` on a real instance — so it
         * proves the host *and* that it speaks this API, without a login.
         * Any other shaped answer (a normal 200 page, a different error code,
         * an HTML front page) is treated as "not ezBookkeeping".
         */
        fun probeInstance(serverUrl: String): ProbeResult {
            val base = serverUrl.trim().trimEnd('/')
            if (base.isEmpty()) return ProbeResult.Unreachable
            val c = try {
                (URL("$base/api/v1/systems/version.json").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 12000
                    setRequestProperty("Accept", "application/json")
                }
            } catch (t: Throwable) {
                return ProbeResult.Unreachable
            }
            return try {
                val code = c.responseCode
                val stream = if (code in 200..299) c.inputStream else c.errorStream
                val text = stream?.bufferedReader()?.readText() ?: ""
                val j = runCatching { JSONObject(text) }.getOrNull()
                when {
                    // The signature answer: this instance, we just have no token.
                    j?.optInt("errorCode", 0) == 202012 -> ProbeResult.Confirmed
                    // A working token on a live instance also counts.
                    code == 200 && j?.has("result") == true -> ProbeResult.Confirmed
                    else -> ProbeResult.NotEzBookkeeping
                }
            } catch (t: Throwable) {
                ProbeResult.Unreachable
            } finally {
                runCatching { c.disconnect() }
            }
        }

        /**
         * Renews the sign-in token. Returns the new token, or `null` when the
         * server declined to issue one because the current token is younger
         * than its refresh window (default 1 day).
         *
         * 🔴 `null` means **"no renewal needed yet", not failure.** Inside the
         * throttle window the server returns `{user, ...}` with no `newToken`
         * at all; callers must keep using the current token in that case.
         * Only a thrown exception is a real failure.
         */
        fun refreshToken(serverUrl: String, currentToken: String): String? {
            val res = rawJsonCallStatic(
                "POST",
                serverUrl.trim().trimEnd('/') + "/api/v1/tokens/refresh.json",
                JSONObject(),
                currentToken,
            ).optJSONObject("result")
            val fresh = res?.optString("newToken", "")?.trim().orEmpty()
            return fresh.takeIf { it.isNotEmpty() }
        }

        fun authorizeLogin(serverUrl: String, loginName: String, password: String): JSONObject =
            rawJsonCallStatic(
                "POST",
                serverUrl.trim().trimEnd('/') + "/api/authorize.json",
                JSONObject().put("loginName", loginName.trim()).put("password", password),
                null,
            ).getJSONObject("result")

        /**
         * Completes a **two-factor** password sign-in: the pre-auth JWT returned
         * as `result.token` when the first call said `need2FA` is exchanged for
         * the final normal token using the authenticator code (always 6 chars —
         * the server binding is `len=6`).
         */
        fun authorize2FA(serverUrl: String, preAuthToken: String, passcode: String): JSONObject =
            rawJsonCallStatic(
                "POST",
                serverUrl.trim().trimEnd('/') + "/api/2fa/authorize.json",
                JSONObject().put("passcode", passcode),
                preAuthToken,
            ).getJSONObject("result")

        /** Same exchange but with an 11-char recovery code instead of a TOTP. */
        fun authorizeByRecoveryCode(serverUrl: String, preAuthToken: String, recoveryCode: String): JSONObject =
            rawJsonCallStatic(
                "POST",
                serverUrl.trim().trimEnd('/') + "/api/2fa/recovery.json",
                JSONObject().put("recoveryCode", recoveryCode),
                preAuthToken,
            ).getJSONObject("result")

        private fun rawJsonCallStatic(method: String, url: String, body: JSONObject?, token: String?): JSONObject {
            if (body != null) requireOnline()
            var conn: HttpURLConnection? = null
            try {
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = if (body != null) 8000 else 12000
                readTimeout = if (body != null) 12000 else 20000
                token?.let { setRequestProperty("Authorization", "Bearer $it") }
                setRequestProperty("X-Timezone-Offset", Time.headerOffset())
                setRequestProperty("X-Timezone-Name", Time.zoneName())
                if (body != null) {
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                }
            }
            if (body != null) {
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.readText() ?: ""
            val j = parseJsonResponse(code, text)
            if (code !in 200..299 || (j.has("success") && !j.getBoolean("success"))) {
                throw RuntimeException("API $code ${j.optString("errorMessage", text.take(200))}")
            }
            conn = c
            return j
            } finally {
                conn?.disconnect()
            }
        }
    }

    /**
     * Updates the profile with only [changes] (fields left out mean no change).
     * Requires a **normal** token — an API token is rejected here. Returns the
     * result — `user` (nested) and a `newToken` that is present only when the
     * password has just been changed (all existing tokens are revoked then).
     */
    fun updateProfile(normalToken: String, vararg changes: Pair<String, Any>): JSONObject =
        rawJsonCall(
            "POST",
            baseUrl + "/api/v1/users/profile/update.json",
            JSONObject().apply { changes.forEach { (k, v) -> put(k, v) } },
            normalToken,
        ).getJSONObject("result")

    /**
     * Uploads an avatar: multipart body with a single `avatar` file field,
     * PNG bytes below 512px. Requires a normal token. The result is *flat*
     * (unlike profile update) and carries the new absolute `avatar` URL.
     */
    fun updateAvatar(normalToken: String, png: ByteArray): JSONObject {
        requireOnline()
        val boundary = "----ezbook" + java.util.UUID.randomUUID().toString().replace("-", "")
        val url = URL(baseUrl + "/api/v1/users/avatar/update.json")
        val c = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $normalToken")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Authorization", "Bearer $normalToken")
            setRequestProperty("X-Timezone-Offset", Time.headerOffset())
            setRequestProperty("X-Timezone-Name", Time.zoneName())
        }
        val pre = ("--$boundary\r\n" +
            "Content-Disposition: form-data; name=\"avatar\"; filename=\"avatar.png\"\r\n" +
            "Content-Type: image/png\r\n\r\n").toByteArray(Charsets.UTF_8)
        val post = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
        c.setFixedLengthStreamingMode(pre.size + png.size + post.size)
        c.outputStream.use {
            it.write(pre); it.write(png); it.write(post); it.flush()
        }
        val code = c.responseCode
        val text = (if (code in 200..299) c.inputStream else c.errorStream)
            ?.bufferedReader()?.readText() ?: ""
        val j = parseJsonResponse(code, text)
        if (code !in 200..299 || (j.has("success") && !j.getBoolean("success"))) {
            throw RuntimeException("API $code ${j.optString("errorMessage", text.take(200))}")
        }
        return j.getJSONObject("result")
    }

    /** Removes the avatar (normal token). Returns the flat result. */
    fun removeAvatar(normalToken: String): JSONObject =
        rawJsonCall(
            "POST",
            baseUrl + "/api/v1/users/avatar/remove.json",
            JSONObject(),
            normalToken,
        ).getJSONObject("result")

    /**
     * Absolute URL for a transaction picture. The picture endpoint only
     * accepts a **normal sign-in token (type 1)** passed as `?token=` — an
     * API token (type 8) gets `401`. Since 0.21 the account token *is* that
     * type-1 token, so callers pass it straight through.
     */
    fun pictureUrl(url: String?, signInToken: String?): String? {
        val u = url?.trim().orEmpty()
        if (u.isEmpty()) return null
        // Local photos (offline queue temp creates, future serverless
        // ledgers) persist as file:// URIs: pass through untouched for
        // Coil — no token to attach, nothing to strip. (roadmap,
        // "file:// photo pass-through" prerequisite.)
        if (u.startsWith("file://")) return u
        return if (u.startsWith("http")) attachToken(u, signInToken) else null
    }

    /**
     * Raw GET for binary bodies (the avatar picture, 0.90.30). [url] must
     * already carry everything it needs (`?token=` attached by the caller —
     * the persistent cache stores bytes + hash, never the signed URL).
     * Read timeouts like other reads; disconnects in `finally` (the hygiene
     * [call] still owes, done properly here from the start).
     */
    fun fetchBytes(url: String): ByteArray {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 20000
        }
        try {
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            if (code !in 200..299) {
                throw RuntimeException("HTTP $code")
            }
            return bytes
        } finally {
            c.disconnect()
        }
    }

    /** Raw JSON request used by the auth flows that run before a token exists. */
    private fun rawJsonCall(method: String, url: String, body: JSONObject?, token: String?): JSONObject {
        if (body != null) requireOnline()
        var conn: HttpURLConnection? = null
        try {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = if (body != null) 8000 else 12000
            readTimeout = if (body != null) 12000 else 20000
            token?.let { setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            setRequestProperty("X-Timezone-Offset", Time.headerOffset())
            setRequestProperty("X-Timezone-Name", Time.zoneName())
        }
        if (body != null) {
            c.outputStream.use { it.write(body.toString().toByteArray()) }
        }
        conn = c
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.readText() ?: ""
        val j = parseJsonResponse(code, text)
        if (code !in 200..299 || (j.has("success") && !j.getBoolean("success"))) {
            throw RuntimeException("API $code ${j.optString("errorMessage", text.take(200))}")
        }
        return j
        } finally {
            conn?.disconnect()
        }
    }
}

/** Builds a [UserProfile] from a profile/get `result` object, or the nested
 *  `result.user` returned by profile update / avatar endpoints. */
fun parseUserProfile(r: JSONObject): UserProfile = UserProfile(
    username = r.optString("username", ""),
    email = r.optString("email", ""),
    nickname = r.optString("nickname", ""),
    avatar = r.optString("avatar", ""),
    avatarProvider = r.optString("avatarProvider", ""),
    defaultAccountId = r.optString("defaultAccountId", "0"),
    defaultCurrency = r.optString("defaultCurrency", ""),
    language = r.optString("language", ""),
    firstDayOfWeek = r.optInt("firstDayOfWeek", 1),
    longTimeFormat = r.optInt("longTimeFormat", 0),
    shortTimeFormat = r.optInt("shortTimeFormat", 0),
    longDateFormat = r.optInt("longDateFormat", 0),
    shortDateFormat = r.optInt("shortDateFormat", 0),
    emailVerified = r.optBoolean("emailVerified", false),
)