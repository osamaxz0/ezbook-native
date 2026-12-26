package io.github.osamaxz0.ezbooknative.data

import io.github.osamaxz0.ezbooknative.core.ProfileProbe
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.UUID

/**
 * Serverless (local-only) profile identity. A local ledger is stored as a
 * profile with id [LOCAL_PROFILE_ID] and url [LOCAL_BASE_URL], holding one
 * account per ledger whose id **is** the ledger id — so the repo scope
 * (`"$profileId:$accountId"`) comes out as `"local:<ledgerId>"` with no
 * special-casing anywhere a scope is built. Its token is blank by design.
 *
 * **URL-trimming hazard:** every URL normalisation in this file used to be
 * `trim().trimEnd('/')`, which mangles `"local://"` into `"local:"`.
 * [normalisedProfileUrl] is the one normaliser now; the sentinel (and a
 * legacy `"local:"`) always survives it.
 */
const val LOCAL_PROFILE_ID = "local"
const val LOCAL_BASE_URL = "local://"
const val LOCAL_USERNAME = "Local"

/** Trims a profile URL, preserving the serverless sentinel (see above). */
internal fun normalisedProfileUrl(raw: String): String {
    val t = raw.trim()
    return if (t == LOCAL_BASE_URL || t == "local:") LOCAL_BASE_URL else t.trimEnd('/')
}

/** True when this profile is a serverless local ledger (see [LOCAL_PROFILE_ID]). */
fun ServerProfile.isLocalProfile(): Boolean =
    id == LOCAL_PROFILE_ID || normalisedProfileUrl(url) == LOCAL_BASE_URL

/**
 * One sign-in on a server. ezBookkeeping lets a single instance host many
 * users, each with their own token, so a profile keeps a list of these and
 * exactly one of them is active at a time.
 *
 * Since 0.21 there is exactly **one** token per account: the type-1 sign-in
 * token from `POST /api/authorize.json`. It is used for API calls *and* for
 * media endpoints (avatars, transaction pictures, custom icons) passed as
 * `?token=`. The old separate type-8 API token is gone.
 */
data class ServerAccount(
    val id: String,
    val label: String,
    val token: String,
    /**
     * Server-side login name, persisted so a repeat sign-in can be recognised.
     *
     * There is **no user id anywhere**: the profile endpoint returns
     * `username`/`email` but no id, `result.user` from `/api/authorize.json`
     * has no id either, and the JWT `userTokenId` claim is a **token** id that
     * changes on every sign-in (verified against a live 2.2.0 server, Nov 24
     * 2026). Username is the only stable handle the server exposes.
     *
     * Null on accounts saved before 0.70 — those cannot be deduped until they
     * sign in once more, which is exactly when the value gets filled in.
     */
    val username: String? = null,
) {
    /**
     * JWT `exp` of [token] in epoch seconds, or null when it could not be
     * decoded. Used to decide when an opportunistic refresh is due and to
     * show a "sign in again" state, never as the sole authority — a 401 is.
     */
    val expiresAt: Long? get() = Tokens.jwtExpiresAt(token)

    /**
     * Identity used for duplicate detection.
     *
     * Keyed on the **username** when known, because that is the only stable
     * identity the server exposes (see [username]). Falls back to the token
     * string for accounts saved before 0.70 — those keep the old exact-match
     * behaviour instead of being wrongly collapsed together.
     *
     * Token equality alone was the original bug: every sign-in mints a fresh
     * token for the same user, so signing in twice added the same account twice.
     */
    val stableKey: String
        get() = username?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let { "u:$it" }
            // Short digest, not the raw token: the full 249-char JWT flooded
            // the probe log and made it unreadable.
            ?: "t:" + token.takeLast(24)

    /**
     * True when [other] is the same account, using every signal available.
     *
     * [stableKey] alone is not enough for accounts saved before 0.70: they have
     * no username, so their key is `t:<token>`, and every sign-in brings a new
     * token — meaning an old account can never match a new sign-in and a
     * duplicate is added. Their **label** was resolved from the account's own
     * display name at sign-in time, so comparing labels recovers most of them.
     *
     * Deliberately conservative: a label match only counts when *both* sides
     * have no stored username. Once either side knows its username, that is
     * authoritative and labels are ignored, so two genuinely different accounts
     * that happen to share a label are never merged.
     */
    fun matches(other: ServerAccount): Boolean {
        if (stableKey == other.stableKey) return true
        val mine = username?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        val theirs = other.username?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (mine != null || theirs != null) return false
        return label.trim().equals(other.label.trim(), ignoreCase = true)
    }

    /** True when [token] is within [withinSeconds] of expiry. */
    fun expiringWithin(withinSeconds: Long, now: Long = System.currentTimeMillis() / 1000L): Boolean =
        expiresAt?.let { it - now <= withinSeconds } ?: false

    /**
     * True when this account was saved by 0.20.x or earlier, i.e. before the
     * single-token change. Those accounts hold a type-8 API token: it still
     * works for API calls, but every media endpoint (avatar, pictures, custom
     * icons) rejects it with `401`, so the account must sign in once to
     * replace it with a type-1 sign-in token.
     *
     * Detected from the JWT `type` claim, not from expiry — both token kinds
     * are JWTs with an `exp`.
     */
    val needsRelogin: Boolean get() = Tokens.isLegacyApiToken(token)
}

/**
 * A saved ezBookkeeping instance. [url] is the server root (no trailing
 * slash); [accounts] are the tokens minted for that instance.
 */
data class ServerProfile(
    val id: String,
    val name: String,
    val url: String,
    val accounts: List<ServerAccount> = emptyList(),
    val activeAccountId: String? = null,
) {
    fun activeAccount(): ServerAccount? =
        accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()

    fun account(id: String?): ServerAccount? = accounts.firstOrNull { it.id == id }

    /**
     * Usable as the active connection: a real token, or a local ledger
     * (token-less by design — this is what lets `adoptFirstUsable` fall
     * back to a local profile instead of signing the user out).
     */
    fun hasToken(): Boolean = accounts.any { it.token.isNotBlank() } || isLocalProfile()
}

/**
 * Serverless (on-device) ledger identity.
 *
 * A local ledger is stored as an ordinary [ServerProfile] so every existing
 * scoped-cache/scope derivation (`"$profileId:$accountId"`) keeps working:
 *
 * - profile id is always [LOCAL_PROFILE_ID] (`"local"`) — there is at most
 *   one local profile in the saved list;
 * - its single account's id is the ledger id, so the mirror scope is
 *   `"local:<ledgerId>"` (see [localScopeKey]);
 * - [ServerProfile.url] is the [LOCAL_PROFILE_URL] sentinel (`"local://"`;
 *   note the prefs writers trim trailing `/`, so after a save/load round
 *   trip it reads back as `"local:"` — identity checks must use
 *   [isLocal]/[LOCAL_PROFILE_ID], never url equality);
 * - the account's token is always blank (there is no server to sign in to).
 *
 * [TokenStore.createLocalProfile] is the only writer of this shape.
 */
const val LOCAL_PROFILE_URL: String = "local://"
const val DEFAULT_LOCAL_LEDGER_NAME: String = "My ledger"

/** True for the on-device profile (profile-id based; see [LOCAL_PROFILE_URL]). */
val ServerProfile.isLocal: Boolean get() = id == LOCAL_PROFILE_ID

/** Ledger name for a local profile: trimmed, falling back to the default. */
internal fun normalisedLocalLedgerName(name: String): String =
    name.trim().ifBlank { DEFAULT_LOCAL_LEDGER_NAME }

/** Currency code for a new local ledger: upper-cased, USD when blank. */
internal fun normalisedLocalCurrency(code: String): String =
    code.trim().uppercase(java.util.Locale.US).ifBlank { "USD" }

/**
 * The mirror scope of a local profile (`"local:<ledgerId>"`), or null for a
 * server profile / a local profile with no account row.
 */
internal fun localScopeKey(profile: ServerProfile?): String? {
    if (profile == null || !profile.isLocal) return null
    val accountId = profile.activeAccount()?.id?.takeIf { it.isNotBlank() } ?: return null
    return "$LOCAL_PROFILE_ID:$accountId"
}

/** Builds the local profile [TokenStore.createLocalProfile] persists. Pure. */
internal fun buildLocalProfile(name: String, ledgerId: String): ServerProfile {
    val ledgerName = normalisedLocalLedgerName(name)
    val account = ServerAccount(
        id = ledgerId,
        label = ledgerName,
        token = "",
        username = null,
    )
    return ServerProfile(
        id = LOCAL_PROFILE_ID,
        name = ledgerName,
        url = LOCAL_PROFILE_URL,
        accounts = listOf(account),
        activeAccountId = ledgerId,
    )
}

private fun newId(): String = UUID.randomUUID().toString()

/**
 * Fallback name for an account the user did not label.
 *
 * Prefers the `username` claim inside the token, so a first account reads
 * "alex" instead of the meaningless "Default" it used to get. Falls back to
 * "Account N" when the token is opaque or the claim is missing.
 */
fun defaultAccountLabel(token: String, ordinal: Int): String {
    return Tokens.username(token) ?: "Account $ordinal"
}

/** "finance.example.com" from a URL, used when the user does not name a server. */
fun defaultProfileName(url: String): String {
    val trimmed = url.trim().trimEnd('/')
    val host = runCatching { URI(trimmed).host }.getOrNull()
        ?: runCatching { URI("https://$trimmed").host }.getOrNull()
    return host?.takeIf { it.isNotBlank() }
        ?: trimmed.removePrefix("https://").removePrefix("http://").substringBefore('/')
}

fun TokenStore.loadProfiles(): List<ServerProfile> {
    val raw = prefs.getString("server_profiles", "[]") ?: "[]"
    val arr = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
    val out = mutableListOf<ServerProfile>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val url = normalisedProfileUrl(o.optString("url", ""))
        if (url.isBlank()) continue
        // The local profile's only account legitimately has a blank token;
        // dropping it here would orphan the ledger (and let the scope prune
        // delete its data), so the blank-token skip is server-only. Restored
        // server profiles also keep tokenless placeholder accounts (username
        // known, token not) so they show as "Needs sign in" instead of vanishing.
        val isLocalProfile = o.optString("id", "") == LOCAL_PROFILE_ID
        val accountsArr = o.optJSONArray("accounts") ?: JSONArray()
        val accounts = buildList {
            for (k in 0 until accountsArr.length()) {
                val a = accountsArr.optJSONObject(k) ?: continue
                val token = a.optString("token", "")
                val username = a.optString("username", "").ifBlank { null }
                if (token.isBlank() && !isLocalProfile && username == null) continue
                add(
                    ServerAccount(
                        id = a.optString("id", "").ifBlank { newId() },
                        label = a.optString("label", "").ifBlank { "Account" },
                        token = token,
                        username = username,
                    )
                )
            }
        }
        out.add(
            ServerProfile(
                id = o.optString("id", "").ifBlank { newId() },
                name = o.optString("name", "").ifBlank { defaultProfileName(url) },
                url = url,
                accounts = accounts,
                activeAccountId = o.optString("activeAccountId", "").ifBlank { null },
            )
        )
    }
    return out
}

fun TokenStore.saveProfiles(list: List<ServerProfile>) {
    val arr = JSONArray()
    list.forEach { p ->
        val o = JSONObject()
        o.put("id", p.id)
        o.put("name", p.name)
        o.put("url", normalisedProfileUrl(p.url))
        o.put("activeAccountId", p.activeAccountId ?: "")
        val accounts = JSONArray()
        p.accounts.forEach { a ->
            val ao = JSONObject()
                .put("id", a.id)
                .put("label", a.label)
                .put("token", a.token)
                .put("username", a.username ?: "")
            accounts.put(ao)
        }
        o.put("accounts", accounts)
        arr.put(o)
    }
    prefs.edit().putString("server_profiles", arr.toString()).apply()
}

/**
 * Makes the stored connection addressable as a profile. Also folds the old
 * `saved_servers` list (URL + single API key) into profiles so an upgrade does
 * not lose anything, then removes that legacy key.
 */
fun TokenStore.ensureProfiles() {
    var profiles = loadProfiles().toMutableList()

    val legacy = runCatching { loadSavedServers() }.getOrElse { emptyList() }
    if (legacy.isNotEmpty()) {
        legacy.forEach { s ->
            val url = s.url.trim().trimEnd('/')
            if (url.isBlank()) return@forEach
            val token = s.apiKey?.trim()?.takeIf { it.isNotBlank() }
            val existing = profiles.firstOrNull { it.url == url }
            if (existing == null) {
                val account = token?.let {
                    ServerAccount(
                        newId(),
                        defaultAccountLabel(it, 1),
                        it,
                        username = Tokens.username(it),
                    )
                }
                profiles += ServerProfile(
                    id = newId(),
                    name = defaultProfileName(url),
                    url = url,
                    accounts = listOfNotNull(account),
                    activeAccountId = account?.id,
                )
            } else if (token != null) {
                val incoming = ServerAccount(
                    id = "",
                    label = defaultAccountLabel(token, existing.accounts.size + 1),
                    token = token,
                    username = Tokens.username(token),
                )
                if (existing.accounts.none { it.token == token || it.matches(incoming) }) {
                    val account = incoming.copy(id = newId())
                    val updated = existing.copy(
                        accounts = existing.accounts + account,
                        activeAccountId = existing.activeAccountId ?: account.id,
                    )
                    profiles[profiles.indexOf(existing)] = updated
                }
            }
        }
        prefs.edit().remove("saved_servers").apply()
    }

    // normalisedProfileUrl: a plain trimEnd('/') would mangle the
    // serverless sentinel "local://" to "local:" and lose the match below.
    // The token reconcile inside is a no-op for a local profile (its token
    // is blank), and the active local account is re-selected by id.
    val url = normalisedProfileUrl(baseUrl)
    if (url.isNotBlank()) {
        val currentToken = token?.takeIf { it.isNotBlank() }
        val existing = profiles.firstOrNull { it.url == url }
        if (existing == null) {
            val account = currentToken?.let {
                ServerAccount(
                    newId(),
                    defaultAccountLabel(it, 1),
                    it,
                    username = Tokens.username(it),
                )
            }
            val profile = ServerProfile(
                id = newId(),
                name = defaultProfileName(url),
                url = url,
                accounts = listOfNotNull(account),
                activeAccountId = account?.id,
            )
            profiles += profile
            activeProfileId = profile.id
            activeAccountId = account?.id
        } else {
            var profile = existing
            var reconciledAccountId = activeAccountId
            if (currentToken != null) {
                val currentUsername = Tokens.username(currentToken)
                val activeAccount = profile.account(activeAccountId)
                    ?.takeIf { activeProfileId == profile.id }
                    ?.takeIf {
                        currentUsername == null || it.username.isNullOrBlank() ||
                            it.username.equals(currentUsername, ignoreCase = true)
                    }
                val sameUsername = currentUsername?.let { username ->
                    profile.accounts.firstOrNull {
                        it.username?.trim()?.equals(username, ignoreCase = true) == true
                    }
                }
                val sameToken = profile.accounts.firstOrNull { it.token == currentToken }
                // This token belongs to the active connection. Prefer the
                // known username record, then the active row (which also
                // upgrades pre-username accounts), then exact token equality.
                val account = sameUsername ?: activeAccount ?: sameToken
                if (account == null) {
                    val added = ServerAccount(
                        newId(),
                        defaultAccountLabel(currentToken, profile.accounts.size + 1),
                        currentToken,
                        username = currentUsername,
                    )
                    profile = profile.copy(
                        accounts = profile.accounts + added,
                        activeAccountId = added.id,
                    )
                    reconciledAccountId = added.id
                } else {
                    val updated = account.copy(
                        token = currentToken,
                        username = currentUsername ?: account.username,
                    )
                    // 0.77 could append this same active token a second time
                    // with a null username. Remove only exact-token copies;
                    // other saved accounts are left untouched.
                    profile = profile.copy(
                        accounts = profile.accounts.mapNotNull {
                            when {
                                it.id == updated.id -> updated
                                it.token == currentToken -> null
                                else -> it
                            }
                        },
                        activeAccountId = updated.id,
                    )
                    reconciledAccountId = updated.id
                }
                ProfileProbe.decision(
                    "ensureProfiles active account",
                    "matched=${account?.id ?: "new"} user=${ProfileProbe.incoming(currentUsername)} tokenCopies=" +
                        profile.accounts.count { it.token == currentToken },
                )
            }
            val chosen = profile.account(reconciledAccountId) ?: profile.activeAccount()
            if (chosen != null) profile = profile.copy(activeAccountId = chosen.id)
            profiles[profiles.indexOf(existing)] = profile
            activeProfileId = profile.id
            activeAccountId = chosen?.id
        }
    } else if (profiles.isNotEmpty() && activeProfileId == null) {
        val profile = profiles.first()
        activeProfileId = profile.id
        activeAccountId = profile.activeAccount()?.id
    }

    // Orphan adoption (0.99.8): a crash between a local-ledger DB swap and its
    // profile wiring, or a future backup/restore gap, can leave local scope rows
    // with no profile shell. Rebuild a minimal local profile so the data is
    // reachable instead of silently stranded. Only when no local profile exists.
    if (profiles.none { it.isLocal }) {
        runCatching {
            val dao = LedgerDb.get(ctx.applicationContext).dao()
            val orphan = dao.localScopes().firstOrNull { it.startsWith("local:") }
            val ledgerId = orphan?.removePrefix("local:")?.takeIf { it.isNotBlank() }
            if (ledgerId != null) {
                val name = dao.allMeta(orphan).firstOrNull { it.key == "local_name" }?.value.orEmpty().ifBlank { DEFAULT_LOCAL_LEDGER_NAME }
                val profile = buildLocalProfile(name, ledgerId)
                profiles += profile
                // Don't steal an active signed-in server session; only adopt as
                // active when there is no usable connection.
                if (activeProfileId == null && token.isNullOrBlank()) {
                    activeProfileId = profile.id
                    activeAccountId = profile.activeAccount()?.id
                }
            }
        }
    }

    saveProfiles(profiles)
    // Cache scopes for profiles that no longer exist would otherwise be counted
    // (and kept) forever. This also clears orphans left by earlier versions.
    pruneLedgerCaches()
}

/** Makes [profile] + [account] the connection every repository call uses. */
fun TokenStore.applyConnection(profile: ServerProfile, account: ServerAccount) {
    baseUrl = profile.url
    token = account.token.takeIf { it.isNotBlank() }
    activeProfileId = profile.id
    activeAccountId = account.id
    val list = loadProfiles().map {
        if (it.id == profile.id) it.copy(activeAccountId = account.id) else it
    }
    saveProfiles(list)
}

fun TokenStore.switchToProfile(profileId: String): ServerProfile? {
    val profile = loadProfiles().firstOrNull { it.id == profileId } ?: return null
    val account = profile.activeAccount() ?: return profile
    applyConnection(profile, account)
    return profile
}

fun TokenStore.switchToAccount(profileId: String, accountId: String): ServerProfile? {
    val profile = loadProfiles().firstOrNull { it.id == profileId } ?: return null
    val account = profile.account(accountId) ?: return null
    applyConnection(profile, account)
    return profile
}

/**
 * Adds a server, or an account to an existing server when the URL already
 * exists. The new account becomes active. Returns the resulting profile.
 */
/**
 * Merges a re-sign-in into the account it matched.
 *
 * The fresh [token] always wins: a backup restore keeps tokenless
 * "Needs sign in" placeholders, and preserving their empty token left the
 * profile unusable ("No profile loaded") even though the sign-in itself
 * succeeded. A repeat sign-in is also exactly when a pre-0.70 account learns
 * its [username], so that gets filled in rather than staying undeduped.
 */
internal fun mergeSignedInAccount(
    existing: ServerAccount,
    label: String,
    token: String,
    username: String?,
): ServerAccount = existing.copy(
    label = label.ifBlank { existing.label },
    token = token,
    username = username?.trim()?.ifBlank { null } ?: existing.username,
)

fun TokenStore.addServer(
    name: String,
    url: String,
    accountLabel: String,
    accountToken: String,
    username: String? = null,
): ServerProfile? {
    val normalizedUrl = url.trim().trimEnd('/')
    val normalizedToken = accountToken.trim()
    if (normalizedUrl.isBlank() || normalizedToken.isBlank()) return null

    val list = loadProfiles().toMutableList()
    ProfileProbe.dump("addServer BEFORE (incoming url=${ProfileProbe.incoming(normalizedUrl)})", list)
    val index = list.indexOfFirst { it.url == normalizedUrl }
    ProfileProbe.decision("addServer profile match", "index=$index of ${list.size}")
    if (index < 0) {
        list.forEachIndexed { i, p ->
            if (p.url != normalizedUrl) {
                ProfileProbe.decision("  no match [$i]", "stored=${ProfileProbe.incoming(p.url)}")
            }
        }
    }
    val profile: ServerProfile
    if (index >= 0) {
        val existing = list[index]
        val incoming = ServerAccount(
            id = "",
            label = accountLabel.ifBlank { defaultAccountLabel(normalizedToken, 1) },
            token = normalizedToken,
            username = username,
        )
        ProfileProbe.dump("addServer BEFORE id=${existing.id}", listOf(existing))
        val duplicate = existing.accounts.firstOrNull { it.matches(incoming) }
        existing.accounts.forEach { a ->
            ProfileProbe.compare(incoming, a, a.matches(incoming))
        }
        ProfileProbe.decision(
            "addServer duplicate",
            duplicate?.let { "FOUND id=${it.id} label=${it.label}" } ?: "NONE -> will create a new account",
        )
        val account = duplicate?.let {
            mergeSignedInAccount(it, accountLabel, normalizedToken, username)
        }
            ?: ServerAccount(
                id = newId(),
                label = accountLabel.ifBlank { "Account ${existing.accounts.size + 1}" },
                token = normalizedToken,
                username = username?.trim()?.ifBlank { null },
            )
        profile = existing.copy(
            accounts = if (duplicate != null) existing.accounts.map { if (it.id == account.id) account else it }
            else existing.accounts + account,
            activeAccountId = account.id,
        )
        list[index] = profile
    } else {
        val account = ServerAccount(
            id = newId(),
            label = accountLabel.ifBlank { defaultAccountLabel(normalizedToken, 1) },
            token = normalizedToken,
            username = username?.trim()?.ifBlank { null },
        )
        profile = ServerProfile(
            id = newId(),
            name = name.ifBlank { defaultProfileName(normalizedUrl) },
            url = normalizedUrl,
            accounts = listOf(account),
            activeAccountId = account.id,
        )
        list += profile
    }
    saveProfiles(list)
    ProfileProbe.dump("addServer AFTER write", loadProfiles())
    profile.activeAccount()?.let { applyConnection(profile, it) }
    return profile
}

fun TokenStore.addAccountToProfile(
    profileId: String,
    label: String,
    token: String,
    username: String? = null,
): ServerProfile? {
    val normalizedToken = token.trim()
    if (normalizedToken.isBlank()) return null
    val list = loadProfiles().toMutableList()
    val index = list.indexOfFirst { it.id == profileId }
    if (index < 0) return null
    val existing = list[index]
    // The label is resolved from the account's own profile before this is
    // called, so Seed it onto the incoming account too — that is what lets an
    // old account (which has no stored username) still be recognised.
    val incoming = ServerAccount(
        id = "",
        label = label.ifBlank { defaultAccountLabel(normalizedToken, 1) },
        token = normalizedToken,
        username = username,
    )
    ProfileProbe.dump("addAccountToProfile BEFORE id=$profileId", listOf(existing))
    val duplicate = existing.accounts.firstOrNull { it.matches(incoming) }
    existing.accounts.forEach { a ->
        ProfileProbe.compare(incoming, a, a.matches(incoming))
    }
    ProfileProbe.decision(
        "addAccountToProfile duplicate",
        duplicate?.let { "FOUND id=${it.id} label=${it.label}" } ?: "NONE -> will create a new account",
    )
    val account = duplicate?.let {
        mergeSignedInAccount(it, label, normalizedToken, username)
    }
        ?: ServerAccount(
            id = newId(),
            label = label.ifBlank { "Account ${existing.accounts.size + 1}" },
            token = normalizedToken,
            username = username?.trim()?.ifBlank { null },
        )
    val profile = existing.copy(
        accounts = if (duplicate != null) existing.accounts.map { if (it.id == account.id) account else it }
        else existing.accounts + account,
        activeAccountId = account.id,
    )
    list[index] = profile
    saveProfiles(list)
    ProfileProbe.dump("addAccountToProfile AFTER write", loadProfiles())
    return profile
}

/** Replaces the sign-in token of one account (after a refresh or a password change). */
fun TokenStore.updateAccountToken(
    profileId: String,
    accountId: String,
    newToken: String,
): ServerProfile? {
    val normalized = newToken.trim()
    if (normalized.isBlank()) return null
    val list = loadProfiles().toMutableList()
    val index = list.indexOfFirst { it.id == profileId }
    if (index < 0) return null
    val existing = list[index]
    val updated = existing.accounts.map {
        if (it.id == accountId) it.copy(token = normalized) else it
    }
    list[index] = existing.copy(accounts = updated)
    saveProfiles(list)
    if (activeProfileId == profileId && activeAccountId == accountId) {
        token = normalized
    }
    return list[index]
}

/**
 * Applies a freshly issued token to the currently active account. Used by the
 * opportunistic refresh path.
 */
fun TokenStore.updateActiveAccountToken(newToken: String): Boolean {
    val profileId = activeProfileId ?: return false
    val accountId = activeAccountId ?: return false
    return updateAccountToken(profileId, accountId, newToken) != null
}


fun TokenStore.renameProfile(profileId: String, name: String, url: String): ServerProfile? {
    val normalizedUrl = url.trim().trimEnd('/')
    if (normalizedUrl.isBlank()) return null
    val list = loadProfiles().toMutableList()
    val index = list.indexOfFirst { it.id == profileId }
    if (index < 0) return null
    val profile = list[index].copy(
        name = name.ifBlank { defaultProfileName(normalizedUrl) },
        url = normalizedUrl,
    )
    list[index] = profile
    saveProfiles(list)
    return profile
}

fun TokenStore.deleteProfile(profileId: String) {
    val list = loadProfiles().filterNot { it.id == profileId }
    saveProfiles(list)
    if (activeProfileId == profileId) {
        // Another saved server may still be usable; keep the app signed in
        // rather than dumping the user on the login screen.
        if (!adoptFirstUsable()) {
            baseUrl = ""
            token = null
            activeProfileId = null
            activeAccountId = null
            clearBgTimestamp()
        }
    }
    // Drop this server's cached months immediately, so Storage stops counting
    // a server that was just removed.
    pruneLedgerCaches()
}

/**
 * Points the connection at the first saved account that still has a token.
 * Used when the active server/account is deleted so the app keeps working.
 * With no token-bearing profile left, falls back to the local profile (when
 * one is saved) so deleting the last server does not strand a user who also
 * keeps an on-device ledger. Server-only lists behave exactly as before.
 */
private fun TokenStore.adoptFirstUsable(): Boolean {
    val profiles = loadProfiles()
    val candidate = profiles.firstOrNull { it.hasToken() }
        ?: profiles.firstOrNull { it.isLocal }
        ?: return false
    val account = candidate.activeAccount() ?: return false
    applyConnection(candidate, account)
    return true
}

/** Renames one account without touching its token or the active selection. */
fun TokenStore.renameAccount(profileId: String, accountId: String, label: String): ServerProfile? {
    val list = loadProfiles().toMutableList()
    val index = list.indexOfFirst { it.id == profileId }
    if (index < 0) return null
    val existing = list[index]
    val account = existing.account(accountId) ?: return null
    val renamed = account.copy(label = label.trim().ifBlank { account.label })
    val profile = existing.copy(
        accounts = existing.accounts.map { if (it.id == accountId) renamed else it },
    )
    list[index] = profile
    saveProfiles(list)
    return profile
}

/**
 * Removes a single account and leaves the server (and its other accounts)
 * saved. When the removed account was the active one the connection moves to
 * the next remaining account, or is cleared when none is left — which is
 * exactly what signing out of that account means.
 */
fun TokenStore.deleteAccount(profileId: String, accountId: String) {
    val list = loadProfiles().toMutableList()
    val index = list.indexOfFirst { it.id == profileId }
    if (index < 0) return
    val existing = list[index]
    val accounts = existing.accounts.filterNot { it.id == accountId }
    val active = if (existing.activeAccountId == accountId) accounts.firstOrNull()?.id else existing.activeAccountId
    list[index] = existing.copy(accounts = accounts, activeAccountId = active)
    saveProfiles(list)
    if (activeProfileId == profileId && activeAccountId == accountId) {
        val next = accounts.firstOrNull { it.id == active }
        token = next?.token
        activeAccountId = next?.id
        if (next == null && !adoptFirstUsable()) {
            token = null
            activeAccountId = null
            clearBgTimestamp()
        }
    }
    // The removed account's cached months are unreachable now; do not keep
    // counting them in Storage.
    pruneLedgerCaches()
}

/**
 * Installs (or re-installs) one serverless local ledger as the single
 * `local` profile and makes it the active connection, so the repo scope
 * is `"local:<ledgerId>"`. The ledger's meta (name/currency) is written
 * separately, before this call — see `LedgerRepo.initLocalLedger`.
 *
 * Deliberately does NOT go through `addServer`/`addAccountToProfile`:
 * their duplicate detection keys on token/username (`ServerAccount.matches`),
 * which would collapse every token-less local account onto the first.
 * Identity here is the ledger id alone. Re-installing the same ledger id
 * replaces its account row (name refresh) instead of duplicating it.
 * Multiple ledgers coexist as accounts of the one local profile.
 */
fun TokenStore.installLocalProfile(ledgerId: String, name: String): ServerProfile {
    val id = ledgerId.trim()
    require(id.isNotBlank()) { "installLocalProfile: blank ledger id" }
    val account = ServerAccount(
        id = id,
        label = name.trim().ifBlank { "Local" },
        token = "",
        username = LOCAL_USERNAME,
    )
    val list = loadProfiles().toMutableList()
    val idx = list.indexOfFirst { it.isLocalProfile() }
    val profile = if (idx >= 0) {
        val existing = list[idx]
        existing.copy(
            name = name.trim().ifBlank { existing.name },
            url = LOCAL_BASE_URL,
            accounts = existing.accounts.filterNot { it.id == id } + account,
            activeAccountId = id,
        )
    } else {
        ServerProfile(
            id = LOCAL_PROFILE_ID,
            name = name.trim().ifBlank { "Local" },
            url = LOCAL_BASE_URL,
            accounts = listOf(account),
            activeAccountId = id,
        )
    }
    if (idx >= 0) list[idx] = profile else list += profile
    saveProfiles(list)
    applyConnection(profile, account)
    return profile
}
