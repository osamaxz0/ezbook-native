package io.github.osamaxz0.ezbooknative.ui.transactions

import org.json.JSONObject

/**
 * A queued offline write as the conflict review sheet's "Yours" column shows
 * it (F7). At review time the mirror row can already hold the *server* copy
 * (a reconnect refetch replaced the optimistic row), so the payload from
 * `ledger-queue.db` is the only authoritative source of what the owner
 * actually changed - and it is exactly what "Keep mine" pushes.
 */
internal data class QueuedPreview(
    val type: Int?,
    val amountMinor: Long?,
    val destinationAmountMinor: Long?,
    val categoryId: Long?,
    val sourceAccountId: Long?,
    val destinationAccountId: Long?,
    val comment: String?,
    val pictureCount: Int?,
    val time: Long?,
)

/**
 * Parses a queued UPDATE payload (the exact modify.json body built by the Add
 * sheet). Absent fields stay null - the payload is a full replace, so a null
 * means the key was not sent, never a zero. Returns null for an absent or
 * unparseable payload (DELETE ops queue `{}`).
 */
internal fun queuedPreview(payloadJson: String?): QueuedPreview? {
    val o = payloadJson?.takeIf { it.isNotBlank() }
        ?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return null
    fun long(key: String): Long? = if (!o.has(key) || o.isNull(key)) null else o.optLong(key)
    fun id(key: String): Long? =
        if (!o.has(key) || o.isNull(key)) null else o.optString(key).toLongOrNull()
    fun text(key: String): String? =
        if (!o.has(key) || o.isNull(key)) null else o.optString(key)

    return QueuedPreview(
        type = if (o.has("type")) o.optInt("type") else null,
        amountMinor = long("sourceAmount"),
        destinationAmountMinor = long("destinationAmount"),
        categoryId = id("categoryId"),
        sourceAccountId = id("sourceAccountId"),
        destinationAccountId = id("destinationAccountId"),
        comment = text("comment"),
        pictureCount = o.optJSONArray("pictureIds")?.length(),
        time = long("time"),
    )
}
