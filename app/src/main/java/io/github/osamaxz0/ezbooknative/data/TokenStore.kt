package io.github.osamaxz0.ezbooknative.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import io.github.osamaxz0.ezbooknative.core.EffectsMode

class TokenStore(internal val ctx: Context) {
    // One store per process, not per instance.
    //
    // Opening the encrypted file is expensive: MasterKey.Builder does keystore
    // round-trips and EncryptedSharedPreferences decrypts every key and value in
    // the file on create. TokenStore is constructed from composables (TimePrefs
    // resolves the clock format per transaction row), so the per-instance cost
    // multiplied by the number of visible rows — that is why the transaction
    // list was the slowest screen to draw. EncryptedSharedPreferences is
    // internally synchronised and every accessor below opens its own edit
    // transaction, so sharing the instance is safe.
    val prefs: SharedPreferences get() = shared(ctx.applicationContext)

    var baseUrl: String
        get() = prefs.getString("base_url", "") ?: ""
        // normalisedProfileUrl keeps the serverless sentinel ("local://")
        // intact where a plain trimEnd('/') would mangle it to "local:".
        set(v) { prefs.edit().putString("base_url", normalisedProfileUrl(v)).apply() }

    var token: String?
        get() = prefs.getString("token", null)
        set(v) { if (v.isNullOrBlank()) prefs.edit().remove("token").apply() else prefs.edit().putString("token", v).apply() }

    // Which saved server profile + account the connection above belongs to.
    // Kept alongside baseUrl/token so every existing repository call keeps
    // working while the Account section can switch between them.
    var activeProfileId: String?
        get() = prefs.getString("active_profile_id", null)
        set(v) { if (v.isNullOrBlank()) prefs.edit().remove("active_profile_id").apply() else prefs.edit().putString("active_profile_id", v).apply() }

    var activeAccountId: String?
        get() = prefs.getString("active_account_id", null)
        set(v) { if (v.isNullOrBlank()) prefs.edit().remove("active_account_id").apply() else prefs.edit().putString("active_account_id", v).apply() }

    var decimalPlace: Int = 2
    var defaultAccountId: Long = 0L
    var lastAccount: Long = 0L
    var lastCategory: Long = 0L

    // Auto-lock timeout in minutes (0 = disabled). This is a real preference:
    // MainActivity reads it on every start and locks the app when the timeout
    // has elapsed while it was in the background.
    var autoLockMinutes: Int
        get() = prefs.getInt("auto_lock_minutes", 0).coerceAtLeast(0)
        set(v) { prefs.edit().putInt("auto_lock_minutes", v.coerceAtLeast(0)).apply() }

    // Timestamp of last app backgrounding (millis)
    var lastBackgroundedAt: Long
        get() = prefs.getLong("last_bg_at", 0L)
        set(v) { prefs.edit().putLong("last_bg_at", v).apply() }

    // Theme preferences for the Expressive styling (Phase 2 wiring).
    // 0 = follow the device, 1 = always light, 2 = always dark.
    var themeMode: Int
        get() = prefs.getInt("theme_mode", 0).coerceIn(0, 2)
        set(v) { prefs.edit().putInt("theme_mode", v.coerceIn(0, 2)).apply() }

    // Time display preference. 0 = follow the device/user locale,
    // 1 = 24-hour, 2 = 12-hour. Canonical storage (responses) is always
    // `HH:mm` regardless of this.
    var timeFormatPref: Int
        get() = prefs.getInt("time_format_pref", 0).coerceIn(0, 2)
        set(v) { prefs.edit().putInt("time_format_pref", v.coerceIn(0, 2)).apply() }
    var themeIndex: Int
        get() = prefs.getInt("theme_index", 0)
        set(v) { prefs.edit().putInt("theme_index", v).apply() }
    var dynamicColor: Boolean
        get() = prefs.getBoolean("dynamic_color", true)
        set(v) { prefs.edit().putBoolean("dynamic_color", v).apply() }
    var amoledMode: Boolean
        get() = prefs.getBoolean("amoled", false)
        set(v) { prefs.edit().putBoolean("amoled", v).apply() }
    var useCustomFont: Boolean
        get() = prefs.getBoolean("use_custom_font", true)
        set(v) { prefs.edit().putBoolean("use_custom_font", v).apply() }
    var fontRond: Int
        get() = prefs.getInt("font_rond", 100)
        set(v) { prefs.edit().putInt("font_rond", v).apply() }
    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(v) { prefs.edit().putBoolean("haptics_enabled", v).apply() }

    // Effects (blur + odometer): EffectsMode.AUTO / ON / OFF.
    // Migration: the pre-0.90.33 keys (`blur_mode`, and the even older
    // `blur_enabled` boolean) are read once as the source, then removed on
    // first write — so an existing preference survives the rename.
    var effectsMode: Int
        get() = prefs.getInt(
            "effects_mode",
            prefs.getInt(
                "blur_mode",
                if (prefs.getBoolean("blur_enabled", true)) EffectsMode.AUTO else EffectsMode.OFF,
            ),
        )
        set(v) {
            prefs.edit()
                .putInt("effects_mode", v)
                .remove("blur_mode")
                .remove("blur_enabled")
                .apply()
        }
    var navHidden: Boolean
        get() = prefs.getBoolean("nav_hidden", false)
        set(v) { prefs.edit().putBoolean("nav_hidden", v).apply() }

    /**
     * True when the active profile is the on-device (serverless) ledger.
     * Keyed on the persisted active ids only — no profile-list read — so it
     * is safe on hot paths (lock gate, background timestamp).
     */
    fun isLocalActive(): Boolean =
        activeProfileId == LOCAL_PROFILE_ID && !activeAccountId.isNullOrBlank()

    /**
     * True when the active connection is a serverless local ledger: its
     * sentinel URL is active, or (URL not yet written) its profile id is.
     * (Storage agent's check, kept alongside [isLocalActive] \u2014 integration.)
     */
    fun isLocalConnection(): Boolean =
        normalisedProfileUrl(baseUrl) == LOCAL_BASE_URL ||
            (baseUrl.isBlank() && activeProfileId == LOCAL_PROFILE_ID)

    /**
     * The app's signed-in gate. A tokenless local ledger counts as signed
     * in: every caller (AppRoot gate, QuickAddActivity, lock gate,
     * background timestamp) goes through here, so local entry is unlocked
     * everywhere a server session is without forking any of those checks.
     */
    fun isSignedIn(): Boolean = !token.isNullOrBlank() || isLocalActive() || isLocalConnection()

    /**
     * Creates the on-device ledger profile (see [buildLocalProfile] for the
     * exact shape), makes it active, and seeds the mirror meta the local
     * repo reads (`local_name` / `currency` under scope `"local:<ledgerId>"`).
     *
     * Replaces any existing local profile (there is at most one); server
     * profiles are untouched, so switching back later keeps the local data.
     * The meta write is a blocking DB call — call from `Dispatchers.IO`.
     */
    fun createLocalProfile(name: String, currencyCode: String): ServerProfile {
        val profile = buildLocalProfile(name, java.util.UUID.randomUUID().toString())
        val currency = normalisedLocalCurrency(currencyCode)
        val list = loadProfiles().filterNot { it.id == LOCAL_PROFILE_ID } + profile
        saveProfiles(list)
        val account = profile.activeAccount()
            ?: error("buildLocalProfile always creates its account")
        applyConnection(profile, account)
        val scope = localScopeKey(profile)
        if (scope != null) {
            seedLocalLedgerMeta(ctx.applicationContext, scope, profile.name, currency)
        }
        return profile
    }

    /**
     * Signs out of the active account and forgets its token. The server
     * profile itself (and any other accounts on it) stays saved so signing
     * back in only needs the token, not the URL again.
     *
     * A no-op while a local ledger is active: there is no token to forget
     * and no sign-out concept — deleting the local profile is the way out.
     */
    fun signOut() {
        if (isLocalActive()) return
        val profileId = activeProfileId
        val accountId = activeAccountId
        if (profileId != null && accountId != null) {
            val profiles = loadProfiles().map { profile ->
                if (profile.id != profileId) profile
                else profile.copy(accounts = profile.accounts.filterNot { it.id == accountId })
            }
            saveProfiles(profiles)
        }
        token = null
        activeAccountId = null
        clearBgTimestamp()
    }

    fun clearBgTimestamp() { prefs.edit().remove("last_bg_at").apply() }

    /**
     * Drops ledger cache scopes that belong to no saved account.
     *
     * Cache keys live in a separate `ebk_cache` prefs file and are scoped as
     * `"$profileId:$accountId|key"`, so deleting a server or an account used to
     * leave its cached months behind forever: the Storage screen kept counting
     * profiles that no longer existed and the only way to reclaim the space was
     * "Clear local cache". Pruning here keeps the inventory honest.
     *
     * Called from [ensureProfiles] (every start) and from [deleteProfile] /
     * [deleteAccount]. The signed-in fallback scope (`baseUrl|tokenHash`, used
     * when no profile/account ids exist yet) is kept as long as a token is
     * present, so a live session never loses its cache to a prune.
     */
    fun pruneLedgerCaches() {
        val live = HashSet<String>()
        loadProfiles().forEach { profile ->
            profile.accounts.forEach { account -> live += "${profile.id}:${account.id}" }
        }
        token?.takeIf { it.isNotBlank() }?.let { live += "$baseUrl|${it.hashCode()}" }

        val cache = ctx.getSharedPreferences("ebk_cache", Context.MODE_PRIVATE)
        val stranded = cache.all.keys.filter { key ->
            val split = key.lastIndexOf('|')
            if (split < 0) {
                true
            } else {
                val scope = key.substring(0, split)
                // `local:*` prefs (ledger currency above all) are ledger
                // data, not cache: never prune them, live set or not.
                scope !in live && !scope.startsWith("local:")
            }
        }
        if (stranded.isNotEmpty()) {
            val editor = cache.edit()
            stranded.forEach { editor.remove(it) }
            editor.apply()
        }
        // The months themselves now live in the SQLite mirror, not in this prefs
        // file, so pruning the prefs keys alone would keep counting (and
        // keeping) a deleted server's data. Same live set, second store. Never
        // fatal: a mirror that cannot be opened must not break sign-in.
        runCatching { LedgerMirror(ctx.applicationContext).pruneScopes(live) }
    }

    var shakeToHide: Boolean
        get() = prefs.getBoolean("shake_to_hide", false)
        set(v) { prefs.edit().putBoolean("shake_to_hide", v).apply() }

    // No custom theming here: app follows Android wallpaper colors (matches system default theming).

    private companion object {
        @Volatile private var cached: SharedPreferences? = null

        // security-crypto 1.1.0 deprecates MasterKey and EncryptedSharedPreferences
        // as a whole (the library has no AndroidX-maintained replacement yet). The
        // encrypted store is still the only supported way to read existing user
        // tokens; keeping this suppresses the deprecation with that known reason.
        @Suppress("DEPRECATION")
        fun shared(app: Context): SharedPreferences {
            cached?.let { return it }
            synchronized(this) {
                cached?.let { return it }
                val opened = try {
                    val mk = MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
                    EncryptedSharedPreferences.create(
                        app, "ebk_store", mk,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                    )
                } catch (_: Throwable) {
                    app.getSharedPreferences("ebk_store", Context.MODE_PRIVATE)
                }
                cached = opened
                return opened
            }
        }
    }
}