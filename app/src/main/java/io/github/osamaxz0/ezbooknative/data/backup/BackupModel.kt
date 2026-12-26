package io.github.osamaxz0.ezbooknative.data.backup

import org.json.JSONArray
import org.json.JSONObject

/**
 * The data model of a backup archive (0.99.1) — plain Kotlin classes with
 * their own JSON mapping, deliberately independent of the Room entities so
 * the file format does not move when the mirror schema does. The mapping
 * between these classes and the DB rows lives in the export/restore engine
 * (0.99.2). Format design notes: backup & restore.
 *
 * Rules the model encodes:
 * - **Balances are not stored.** [BackupAccount] carries only the opening
 *   balance; restore recomputes balances from it.
 * - **Photos are referenced by archive entry name**, never by absolute path
 *   ([BackupPicture.file]); the old on-device path means nothing elsewhere.
 * - **No secrets.** [BackupProfile] is URL + label + username only.
 */

/** Current archive format. Bump only for a change old readers cannot ignore. */
object BackupFormat {
    const val CURRENT = 1

    /**
     * Version gate: a newer format is refused with a clear message; an older
     * one is upgraded by a migration step here when one ever exists (none yet).
     */
    fun check(m: BackupManifest) {
        if (m.formatVersion > CURRENT) {
            throw UnsupportedBackupException(
                "This backup was made by a newer version of the app (backup format " +
                    "${m.formatVersion}, this app reads up to ${CURRENT}). Update the app to restore it.",
            )
        }
        if (m.formatVersion < 1) throw CorruptBackupException("The backup manifest is damaged")
    }
}

data class BackupManifest(
    val formatVersion: Int,
    val appVersionName: String,
    val appVersionCode: Int,
    /** Room mirror schema version at export time (informational). */
    val dbSchemaVersion: Int,
    val createdAtMs: Long,
    val ledgerName: String,
    val currency: String,
    val accountCount: Int,
    val transactionCount: Int,
    val tagCount: Int,
    /** Photos actually present in the archive. */
    val pictureCount: Int,
    val hasLedger: Boolean,
    val hasSettings: Boolean,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("formatVersion", formatVersion)
        .put("appVersionName", appVersionName)
        .put("appVersionCode", appVersionCode)
        .put("dbSchemaVersion", dbSchemaVersion)
        .put("createdAtMs", createdAtMs)
        .put("ledgerName", ledgerName)
        .put("currency", currency)
        .put("accountCount", accountCount)
        .put("transactionCount", transactionCount)
        .put("tagCount", tagCount)
        .put("pictureCount", pictureCount)
        .put("hasLedger", hasLedger)
        .put("hasSettings", hasSettings)

    companion object {
        fun fromJson(j: JSONObject): BackupManifest {
            if (!j.has("formatVersion")) throw CorruptBackupException("The backup manifest is damaged")
            return BackupManifest(
                formatVersion = j.getInt("formatVersion"),
                appVersionName = j.optString("appVersionName", ""),
                appVersionCode = j.optInt("appVersionCode", 0),
                dbSchemaVersion = j.optInt("dbSchemaVersion", 0),
                createdAtMs = j.optLong("createdAtMs", 0L),
                ledgerName = j.optString("ledgerName", ""),
                currency = j.optString("currency", ""),
                accountCount = j.optInt("accountCount", 0),
                transactionCount = j.optInt("transactionCount", 0),
                tagCount = j.optInt("tagCount", 0),
                pictureCount = j.optInt("pictureCount", 0),
                hasLedger = j.optBoolean("hasLedger", true),
                hasSettings = j.optBoolean("hasSettings", false),
            )
        }
    }
}

data class BackupAccount(
    val id: Long,
    val ord: Int,
    val name: String,
    val currency: String,
    val initialBalanceMinor: Long,
    val isAsset: Boolean,
    val isLiability: Boolean,
    val hidden: Boolean,
    val parentName: String?,
    val parentId: Long?,
    val category: Int,
    val comment: String?,
    val type: Int,
    val color: String?,
    val iconId: String?,
    val iconType: Int,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("ord", ord).put("name", name).put("currency", currency)
        .put("initialBalanceMinor", initialBalanceMinor)
        .put("isAsset", isAsset).put("isLiability", isLiability).put("hidden", hidden)
        .put("parentName", parentName).put("parentId", parentId)
        .put("category", category).put("comment", comment).put("type", type)
        .put("color", color).put("iconId", iconId).put("iconType", iconType)

    companion object {
        fun fromJson(j: JSONObject) = BackupAccount(
            id = j.getLong("id"), ord = j.getInt("ord"), name = j.getString("name"),
            currency = j.getString("currency"),
            initialBalanceMinor = j.optLong("initialBalanceMinor", 0L),
            isAsset = j.optBoolean("isAsset"), isLiability = j.optBoolean("isLiability"),
            hidden = j.optBoolean("hidden"),
            parentName = j.strOrNull("parentName"), parentId = j.longOrNull("parentId"),
            category = j.optInt("category"), comment = j.strOrNull("comment"), type = j.optInt("type"),
            color = j.strOrNull("color"), iconId = j.strOrNull("iconId"), iconType = j.optInt("iconType"),
        )
    }
}

data class BackupTx(
    val id: Long,
    val ym: String,
    val type: Int,
    val time: Long,
    val timeSequenceId: Long,
    val utcOffset: Int,
    val sourceAmount: Long,
    val destinationAmount: Long?,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColor: String?,
    val categoryIconId: String?,
    val categoryIconType: Int,
    val accountName: String?,
    val accountColor: String?,
    val accountIconId: String?,
    val accountIconType: Int,
    val destinationAccountName: String?,
    val destinationAccountColor: String?,
    val destinationAccountIconId: String?,
    val destinationAccountIconType: Int,
    val sourceAccountId: Long?,
    val destinationAccountId: Long?,
    val sourceCurrency: String?,
    val destinationCurrency: String?,
    val comment: String,
    val editable: Boolean,
    val latitude: Double?,
    val longitude: Double?,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("ym", ym).put("type", type).put("time", time)
        .put("timeSequenceId", timeSequenceId).put("utcOffset", utcOffset)
        .put("sourceAmount", sourceAmount).put("destinationAmount", destinationAmount)
        .put("categoryId", categoryId).put("categoryName", categoryName)
        .put("categoryColor", categoryColor).put("categoryIconId", categoryIconId)
        .put("categoryIconType", categoryIconType)
        .put("accountName", accountName).put("accountColor", accountColor)
        .put("accountIconId", accountIconId).put("accountIconType", accountIconType)
        .put("destinationAccountName", destinationAccountName)
        .put("destinationAccountColor", destinationAccountColor)
        .put("destinationAccountIconId", destinationAccountIconId)
        .put("destinationAccountIconType", destinationAccountIconType)
        .put("sourceAccountId", sourceAccountId).put("destinationAccountId", destinationAccountId)
        .put("sourceCurrency", sourceCurrency).put("destinationCurrency", destinationCurrency)
        .put("comment", comment).put("editable", editable)
        .put("latitude", latitude).put("longitude", longitude)

    companion object {
        fun fromJson(j: JSONObject) = BackupTx(
            id = j.getLong("id"), ym = j.getString("ym"), type = j.getInt("type"),
            time = j.getLong("time"), timeSequenceId = j.optLong("timeSequenceId", 0L),
            utcOffset = j.optInt("utcOffset"), sourceAmount = j.getLong("sourceAmount"),
            destinationAmount = j.longOrNull("destinationAmount"),
            categoryId = j.longOrNull("categoryId"), categoryName = j.strOrNull("categoryName"),
            categoryColor = j.strOrNull("categoryColor"), categoryIconId = j.strOrNull("categoryIconId"),
            categoryIconType = j.optInt("categoryIconType"),
            accountName = j.strOrNull("accountName"), accountColor = j.strOrNull("accountColor"),
            accountIconId = j.strOrNull("accountIconId"), accountIconType = j.optInt("accountIconType"),
            destinationAccountName = j.strOrNull("destinationAccountName"),
            destinationAccountColor = j.strOrNull("destinationAccountColor"),
            destinationAccountIconId = j.strOrNull("destinationAccountIconId"),
            destinationAccountIconType = j.optInt("destinationAccountIconType"),
            sourceAccountId = j.longOrNull("sourceAccountId"),
            destinationAccountId = j.longOrNull("destinationAccountId"),
            sourceCurrency = j.strOrNull("sourceCurrency"),
            destinationCurrency = j.strOrNull("destinationCurrency"),
            comment = j.optString("comment", ""), editable = j.optBoolean("editable", true),
            latitude = j.doubleOrNull("latitude"), longitude = j.doubleOrNull("longitude"),
        )
    }
}

data class BackupTag(val txId: Long, val tagId: Long, val name: String, val hidden: Boolean) {
    fun toJson(): JSONObject = JSONObject()
        .put("txId", txId).put("tagId", tagId).put("name", name).put("hidden", hidden)

    companion object {
        fun fromJson(j: JSONObject) = BackupTag(
            j.getLong("txId"), j.getLong("tagId"), j.getString("name"), j.optBoolean("hidden"),
        )
    }
}

/**
 * A transaction photo. [file] is the archive entry name under `pictures/`,
 * or null when the bytes were already gone at export time (the row is kept
 * so the transaction still shows that it had a photo).
 */
data class BackupPicture(val txId: Long, val pictureId: Long, val file: String?) {
    fun toJson(): JSONObject = JSONObject()
        .put("txId", txId).put("pictureId", pictureId).put("file", file)

    companion object {
        fun fromJson(j: JSONObject) = BackupPicture(
            j.getLong("txId"), j.getLong("pictureId"), j.strOrNull("file"),
        )
    }
}

data class BackupLedger(
    val name: String,
    val currency: String,
    val accounts: List<BackupAccount>,
    val transactions: List<BackupTx>,
    val tags: List<BackupTag>,
    val pictures: List<BackupPicture>,
    /** Archive entry name (under `pictures/`) of the ledger avatar, or null. */
    val avatar: String? = null,
    /**
     * The ledger's meta key/values (display name, currency, category and tag
     * trees). Freshness stamps (`month_at_*`, `accounts_at`) are not carried —
     * the exporter filters them.
     */
    val meta: Map<String, String>,
) {
    fun toJson(): JSONObject {
        val metaJson = JSONObject()
        for ((k, v) in meta) metaJson.put(k, v)
        return JSONObject()
            .put("name", name).put("currency", currency)
            .put("accounts", JSONArray().also { a -> accounts.forEach { a.put(it.toJson()) } })
            .put("transactions", JSONArray().also { a -> transactions.forEach { a.put(it.toJson()) } })
            .put("tags", JSONArray().also { a -> tags.forEach { a.put(it.toJson()) } })
            .put("pictures", JSONArray().also { a -> pictures.forEach { a.put(it.toJson()) } })
            .put("avatar", avatar)
            .put("meta", metaJson)
    }

    companion object {
        fun fromJson(j: JSONObject): BackupLedger {
            val metaJson = j.optJSONObject("meta") ?: JSONObject()
            val meta = LinkedHashMap<String, String>()
            val keys = metaJson.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                meta[k] = metaJson.getString(k)
            }
            return BackupLedger(
                name = j.optString("name", ""), currency = j.optString("currency", ""),
                accounts = j.objects("accounts").map { BackupAccount.fromJson(it) },
                transactions = j.objects("transactions").map { BackupTx.fromJson(it) },
                tags = j.objects("tags").map { BackupTag.fromJson(it) },
                pictures = j.objects("pictures").map { BackupPicture.fromJson(it) },
                avatar = j.strOrNull("avatar"),
                meta = meta,
            )
        }
    }
}

/** One persisted preference, typed so restore writes the same SharedPreferences type back. */
data class BackupPref(val key: String, val type: String, val value: Any) {
    fun toJson(): JSONObject {
        val v: Any = if (type == TYPE_STRING_SET) {
            JSONArray().also { a -> (value as List<*>).forEach { a.put(it) } }
        } else value
        return JSONObject().put("key", key).put("type", type).put("value", v)
    }

    companion object {
        const val TYPE_BOOL = "bool"
        const val TYPE_INT = "int"
        const val TYPE_LONG = "long"
        const val TYPE_FLOAT = "float"
        const val TYPE_STRING = "string"
        const val TYPE_STRING_SET = "stringSet"

        fun fromJson(j: JSONObject): BackupPref {
            val key = j.getString("key")
            val type = j.getString("type")
            val value: Any = when (type) {
                TYPE_BOOL -> j.getBoolean("value")
                TYPE_INT -> j.getInt("value")
                TYPE_LONG -> j.getLong("value")
                TYPE_FLOAT -> j.getDouble("value").toFloat()
                TYPE_STRING -> j.getString("value")
                TYPE_STRING_SET -> {
                    val arr = j.getJSONArray("value")
                    (0 until arr.length()).map { arr.getString(it) }
                }
                else -> throw CorruptBackupException("Unknown setting type \"$type\"")
            }
            return BackupPref(key, type, value)
        }
    }
}

/**
 * A saved server, minus every secret: restore sends the user back to sign-in.
 *
 * [usernames] preserves the account identities (one per signed-in account on
 * that server) so restore can recreate tokenless "needs sign in" placeholders.
 * Old backups wrote a single [username]; [fromJson] reads both for compat.
 */
data class BackupProfile(
    val label: String,
    val url: String,
    val usernames: List<String> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("label", label)
        .put("url", url)
        .put("username", usernames.firstOrNull().orEmpty())
        .put("usernames", JSONArray().also { a -> usernames.forEach { a.put(it) } })

    companion object {
        fun fromJson(j: JSONObject): BackupProfile {
            val list = j.optJSONArray("usernames")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    arr.optString(i, "").trim().ifBlank { null }
                }
            } ?: emptyList()
            val single = j.optString("username", "").trim()
            val usernames = when {
                list.isNotEmpty() -> list
                single.isNotEmpty() -> listOf(single)
                else -> emptyList()
            }
            return BackupProfile(j.optString("label", ""), j.getString("url"), usernames)
        }
    }
}

data class BackupSettings(
    val prefs: List<BackupPref>,
    val profiles: List<BackupProfile>,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("prefs", JSONArray().also { a -> prefs.forEach { a.put(it.toJson()) } })
        .put("profiles", JSONArray().also { a -> profiles.forEach { a.put(it.toJson()) } })

    companion object {
        fun fromJson(j: JSONObject) = BackupSettings(
            prefs = j.objects("prefs").map { BackupPref.fromJson(it) },
            profiles = j.objects("profiles").map { BackupProfile.fromJson(it) },
        )
    }
}

// ── tiny org.json helpers (absent and JSON-null both read as null) ────────────

private fun JSONObject.strOrNull(name: String): String? =
    if (has(name) && !isNull(name)) getString(name) else null

private fun JSONObject.longOrNull(name: String): Long? =
    if (has(name) && !isNull(name)) getLong(name) else null

private fun JSONObject.doubleOrNull(name: String): Double? =
    if (has(name) && !isNull(name)) getDouble(name) else null

private fun JSONObject.objects(name: String): List<JSONObject> {
    val arr = optJSONArray(name) ?: return emptyList()
    return (0 until arr.length()).map { arr.getJSONObject(it) }
}
