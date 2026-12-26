package io.github.osamaxz0.ezbooknative.data.backup

/**
 * The pure decisions of backup/restore (0.99.2): what is allowed into a
 * backup, what a restore will accept, and whether a ledger is internally
 * consistent. No Android classes, so they are unit tested on the JVM.
 */
internal object BackupRules {

    /**
     * The only preferences a backup carries. A **whitelist**, because the same
     * encrypted prefs file also holds the sign-in token, the saved profiles
     * with their tokens, and the active connection — none of which may ever
     * reach a backup file. Security settings (auto-lock timeout, shake to
     * hide) are left out on purpose: restoring an old file must never silently
     * weaken them.
     */
    val PREF_SPEC: Map<String, String> = linkedMapOf(
        "theme_mode" to BackupPref.TYPE_INT,
        "time_format_pref" to BackupPref.TYPE_INT,
        "theme_index" to BackupPref.TYPE_INT,
        "dynamic_color" to BackupPref.TYPE_BOOL,
        "amoled" to BackupPref.TYPE_BOOL,
        "use_custom_font" to BackupPref.TYPE_BOOL,
        "font_rond" to BackupPref.TYPE_INT,
        "haptics_enabled" to BackupPref.TYPE_BOOL,
        "effects_mode" to BackupPref.TYPE_INT,
        "nav_hidden" to BackupPref.TYPE_BOOL,
    )

    /** Preferences to write into a backup, from a `SharedPreferences.getAll()` map. */
    fun exportablePrefs(all: Map<String, *>): List<BackupPref> {
        val out = ArrayList<BackupPref>()
        for ((key, type) in PREF_SPEC) {
            val v = all[key] ?: continue
            val ok = when (type) {
                BackupPref.TYPE_BOOL -> v is Boolean
                BackupPref.TYPE_INT -> v is Int
                else -> false
            }
            if (ok) out += BackupPref(key, type, v)
        }
        return out
    }

    /**
     * The subset of [prefs] a restore will apply: known key, matching type.
     * Anything else (an unknown key from a newer app, a tampered type, a key
     * like `token` that is not whitelisted) is dropped.
     */
    fun applicablePrefs(prefs: List<BackupPref>): List<BackupPref> =
        prefs.filter { p ->
            PREF_SPEC[p.key] == p.type && when (p.type) {
                BackupPref.TYPE_BOOL -> p.value is Boolean
                BackupPref.TYPE_INT -> p.value is Int
                else -> false
            }
        }

    /** `http(s)://…` only — a backup must not smuggle in `local://`, `file://`, … */
    fun isRestorableServerUrl(raw: String): Boolean {
        val u = raw.trim().lowercase()
        return (u.startsWith("http://") && u.length > 7) || (u.startsWith("https://") && u.length > 8)
    }

    private fun urlKey(raw: String): String = raw.trim().trimEnd('/').lowercase()

    /**
     * The saved servers a restore adds: restorable URL, not already saved
     * (compared without case or trailing slash), and no duplicates inside the
     * file itself.
     */
    fun newProfiles(incoming: List<BackupProfile>, existingUrls: Collection<String>): List<BackupProfile> {
        val seen = existingUrls.mapTo(HashSet()) { urlKey(it) }
        val out = ArrayList<BackupProfile>()
        for (p in incoming) {
            if (!isRestorableServerUrl(p.url)) continue
            if (seen.add(urlKey(p.url))) out += p
        }
        return out
    }

    /** Meta rows that are freshness stamps, not ledger content. */
    fun isStampKey(key: String): Boolean = key.startsWith("month_at_") || key == "accounts_at"

    private val META_KEY = Regex("^[A-Za-z0-9_.:-]{1,64}$")

    /** Meta entries a restore will write: sane key, not a stamp. */
    fun restorableMeta(meta: Map<String, String>): Map<String, String> =
        meta.filterKeys { META_KEY.matches(it) && !isStampKey(it) }

    /**
     * Internal consistency of a ledger: unique ids, and every tag/picture
     * pointing at a transaction that exists. A backup written by this app
     * always satisfies it, so a violation means damage or tampering.
     */
    fun validateLedger(l: BackupLedger) {
        fun fail(what: String): Nothing = throw CorruptBackupException("The backup is inconsistent: $what")
        if (l.accounts.map { it.id }.toSet().size != l.accounts.size) fail("duplicate accounts")
        val txIds = HashSet<Long>()
        for (t in l.transactions) if (!txIds.add(t.id)) fail("duplicate transactions")
        val tagKeys = HashSet<Pair<Long, Long>>()
        for (t in l.tags) {
            if (t.txId !in txIds) fail("a tag points at a missing transaction")
            if (!tagKeys.add(t.txId to t.tagId)) fail("duplicate tags")
        }
        val picKeys = HashSet<Pair<Long, Long>>()
        val files = HashSet<String>()
        for (p in l.pictures) {
            if (p.txId !in txIds) fail("a photo points at a missing transaction")
            if (!picKeys.add(p.txId to p.pictureId)) fail("duplicate photos")
            val f = p.file
            if (f != null && !files.add(f)) fail("a photo file is used twice")
        }
        l.avatar?.let { if (it in files) fail("the ledger picture is also a photo") }
    }
}
