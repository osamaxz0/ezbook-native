package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import org.json.JSONObject
import java.io.File
import io.github.osamaxz0.ezbooknative.data.UserProfile

/**
 * Persistent profile-info cache — the object counterpart to [AvatarStore]
 * (deadline batch, from the Dec 15 offline audit).
 *
 * The profile *object* was process-only in [ProfileCache], so a cold
 * offline start (process death, no network) left Settings on "No profile
 * loaded" and the edit pen a silent no-op, even though the avatar
 * *picture* rendered from disk (0.90.30). Now the profile JSON persists
 * per account scope (`cacheDir/profile/<scope>.json`, same scope key as
 * the mirror/avatar): seeded into the entry on first touch, refreshed
 * once per session by [ProfileCache.ensure], skipped entirely offline
 * when a seed exists. The avatar URL is stored tokenless — a stored
 * `?token=` rots and is a secret, same rule as [AvatarStore].
 */
object ProfileStore {

    private fun dir(ctx: Context): File = File(ctx.cacheDir, "profile").apply { mkdirs() }

    private fun fileFor(ctx: Context, scope: String): File =
        File(dir(ctx), sanitize(scope) + ".json")

    private fun sanitize(scope: String): String =
        scope.replace(Regex("[^A-Za-z0-9._-]"), "_")

    /** Strip any `?token=`/`&token=` query param (signed URLs never persist). */
    private fun stripToken(url: String): String =
        url.replace(Regex("[?&]token=[^&]*"), "").trimEnd('?', '&')

    fun read(ctx: Context, scope: String?): UserProfile? {
        if (scope.isNullOrBlank()) return null
        return runCatching {
            val f = fileFor(ctx, scope)
            if (!f.exists()) return null
            fromJson(JSONObject(f.readText()))
        }.getOrNull()
    }

    fun store(ctx: Context, scope: String?, profile: UserProfile?) {
        if (scope.isNullOrBlank() || profile == null) return
        runCatching {
            val tmp = File(dir(ctx), sanitize(scope) + ".json.tmp")
            tmp.writeText(toJson(profile).toString())
            val target = fileFor(ctx, scope)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    fun forget(ctx: Context, scope: String?) {
        if (scope.isNullOrBlank()) return
        runCatching { fileFor(ctx, scope).delete() }
    }

    fun clearAll(ctx: Context) {
        runCatching { dir(ctx).listFiles()?.forEach { it.delete() } }
    }

    private fun toJson(p: UserProfile): JSONObject = JSONObject()
        .put("username", p.username)
        .put("email", p.email)
        .put("nickname", p.nickname)
        .put("avatar", stripToken(p.avatar))
        .put("avatarProvider", p.avatarProvider)
        .put("defaultAccountId", p.defaultAccountId)
        .put("defaultCurrency", p.defaultCurrency)
        .put("language", p.language)
        .put("firstDayOfWeek", p.firstDayOfWeek)
        .put("longTimeFormat", p.longTimeFormat)
        .put("shortTimeFormat", p.shortTimeFormat)
        .put("longDateFormat", p.longDateFormat)
        .put("shortDateFormat", p.shortDateFormat)
        .put("emailVerified", p.emailVerified)

    private fun fromJson(j: JSONObject): UserProfile = UserProfile(
        username = j.optString("username", ""),
        email = j.optString("email", ""),
        nickname = j.optString("nickname", ""),
        avatar = j.optString("avatar", ""),
        avatarProvider = j.optString("avatarProvider", ""),
        defaultAccountId = j.optString("defaultAccountId", "0"),
        defaultCurrency = j.optString("defaultCurrency", ""),
        language = j.optString("language", ""),
        firstDayOfWeek = j.optInt("firstDayOfWeek", 1),
        longTimeFormat = j.optInt("longTimeFormat", 0),
        shortTimeFormat = j.optInt("shortTimeFormat", 0),
        longDateFormat = j.optInt("longDateFormat", 0),
        shortDateFormat = j.optInt("shortDateFormat", 0),
        emailVerified = j.optBoolean("emailVerified", false),
    )
}
