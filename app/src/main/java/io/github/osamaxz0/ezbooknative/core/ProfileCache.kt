package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.osamaxz0.ezbooknative.data.Api
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.UserProfile
import io.github.osamaxz0.ezbooknative.data.attachToken

/**
 * Cache for the signed-in account's profile (and avatar picture).
 *
 * The profile *object* is process-lived: composed screens die on every tab
 * hop, so a screen-local `remember` refetched every time Settings was
 * reopened; this object survives the whole app session instead. The avatar
 * *bytes* are persistent since 0.90.30 ([AvatarStore]) — they survive
 * process death, so the Settings card renders the picture from disk
 * instantly on a cold start, before any network round trip.
 *
 * Invalidation policy: mutations only — a profile edit / avatar upload /
 * remove seeds the new value here (and rewrites the stored picture);
 * navigation never revalidates. The one timed exception is the avatar
 * re-check in [refreshAvatar]: after [AvatarStore.REFRESH_AFTER_MS] the
 * warm-up refetches the picture, SHA-256-compares it, and replaces the
 * stored bytes only when they actually changed (hashes equal → only the
 * stamp moves). Each token gets its own entry; the disk picture is keyed
 * by account scope instead (stable across token rotation).
 *
 * Reads are Compose states, so any composable reading an entry recomposes
 * when the fetch lands.
 */
object ProfileCache {

    class Entry {
        var profile by mutableStateOf<UserProfile?>(null)
        var avatarRev by mutableIntStateOf(0)
        /**
         * The stored avatar picture ([AvatarStore]) for this entry's scope,
         * loaded from disk on first touch (0.90.30). Null = nothing cached.
         * Compose state, so a background replace recomposes the card.
         */
        var cachedAvatar by mutableStateOf<AvatarStore.Cached?>(null)
        /**
         * True while a fetch for this token is in flight — and, deliberately,
         * from the moment the entry is created.
         *
         * A brand-new entry has never been fetched, so "not loading" would be a
         * lie: the reader would render "no profile" for the frame or two before
         * [ensure] starts, and the caption would flicker on every first visit.
         * Starting at `true` means the first composition shows the spinner and
         * [ensure] is the only thing that can settle it.
         */
        var loading by mutableStateOf(true)
        /**
         * True once this entry's profile came from the network (or a login /
         * edit seed) *this session*. A disk seed does not set it: a seeded
         * entry still earns one refresh per session (deadline batch), and
         * only that refresh persisting is what turns "fetched" on. Plain
         * var — nothing in composition reads it.
         */
        var fetchedInSession: Boolean = false
    }

    /**
     * Observable on purpose. A plain map made the first visit to Settings
     * render "No profile loaded": the composable looked the entry up before
     * [ensure] had created it, there was nothing to observe, so the entry
     * appearing (and then filling in) never triggered a recomposition. The
     * screen only corrected itself the next time something else recomposed it
     * — which is why it looked like it needed a few tab hops.
     */
    private val entries = mutableStateMapOf<String, Entry>()

    /** Read-only lookup: null when this token has never been touched. */
    fun entry(token: String?): Entry? = token?.let { entries[it] }

    /**
     * The live entry for [token], created on first use.
     *
     * Call this instead of [entry] from a composable. [entry] returns null
     * before the first fetch and the caller captured that null in its
     * composition snapshot, so a later [ensure] filling the same entry was
     * invisible to it — the profile card stayed on "No profile loaded" until
     * something unrelated forced a recomposition. Holding the Entry object
     * itself makes every read below a normal Compose state read.
     */
    fun getOrPutEntry(token: String): Entry = entries.getOrPut(token) { Entry() }

    /**
     * Returns the cached profile, fetching it over IO the first time this
     * token is seen (or when [force] is set — used after an edit to be safe).
     * Never re-fetches merely because it was called again with data present.
     */
    suspend fun ensure(
        store: TokenStore,
        token: String?,
        force: Boolean = false,
        ctx: Context? = null,
        scope: String? = null,
    ): UserProfile? {
        if (token.isNullOrBlank()) return null
        val e = entries.getOrPut(token) { Entry() }
        if (e.fetchedInSession && !force) return e.profile
        // Offline with anything seeded (disk or login): settle instantly
        // instead of burning the full GET timeouts to fail into the same
        // value we already hold.
        if (e.profile != null && !force && !NetState.validated) {
            e.loading = false
            return e.profile
        }
        e.loading = true
        try {
            val fetched = withContext(Dispatchers.IO) { Api(store).userProfile() }
            e.profile = fetched
            e.fetchedInSession = true
            if (ctx != null && scope != null) {
                withContext(Dispatchers.IO) { ProfileStore.store(ctx, scope, fetched) }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Keep whatever is already seeded. A token that has never
            // produced a profile stays null, so the card says so honestly
            // instead of spinning forever. fetchedInSession stays false,
            // so the next ensure (Settings re-entry / warm-up) retries.
        } finally {
            e.loading = false
        }
        return e.profile
    }

    /**
     * Seed the profile a caller already fetched, so the Settings card is filled
     * on its very first composition.
     *
     * Sign-in and add-an-account both call `users/profile/get.json` to validate
     * the token before persisting it, and then threw the result away — Settings
     * paid for the same 180 ms request again the first time it was opened. The
     * caller hands over the profile it already has; the card renders instantly
     * and [ensure] sees a populated entry and skips the network entirely.
     */
    fun seed(token: String?, profile: UserProfile?, ctx: Context? = null, scope: String? = null) {
        if (token.isNullOrBlank() || profile == null) return
        val e = entries.getOrPut(token) { Entry() }
        if (e.profile == null) e.profile = profile
        // The caller just fetched this (login / add-account validation), so
        // it counts as this session's fetch; persist when we know the scope.
        e.fetchedInSession = true
        e.loading = false
        if (ctx != null && scope != null) ProfileStore.store(ctx, scope, e.profile)
    }

    /** Drop every cached profile (used when a server or account is removed). */
    fun forget(token: String?) {
        if (token.isNullOrBlank()) return
        entries.remove(token)
    }

    /** Number of profile entries currently held in memory (process-lived). */
    fun inventoryCount(): Int = entries.size

    /** Drop every cached profile (used when clearing the local cache). */
    fun clear() {
        entries.clear()
    }

    /** Pure-cache reader for legacy call sites that want the plain value. */
    fun profile(token: String?): UserProfile? = entry(token)?.profile

    /** Seed an authoritative value (profile edit / avatar write). */
    fun applySaved(
        token: String?,
        profile: UserProfile?,
        bumpAvatar: Boolean = false,
        ctx: Context? = null,
        scope: String? = null,
    ) {
        if (token.isNullOrBlank()) return
        val e = entries.getOrPut(token) { Entry() }
        e.profile = profile ?: e.profile
        if (profile != null) e.fetchedInSession = true
        if (bumpAvatar) e.avatarRev++
        if (ctx != null && scope != null) ProfileStore.store(ctx, scope, e.profile)
    }

    /** Bust the avatar URL after upload/remove. */
    fun bumpAvatar(token: String?) {
        if (token.isNullOrBlank()) return
        entries.getOrPut(token) { Entry() }.avatarRev++
    }

    // ── Persistent avatar picture (0.90.30) ────────────────────────────────
    // The disk picture is keyed by *scope*, not token: scopes survive token
    // refreshes and re-sign-ins (LedgerRepo derives it from profile+account
    // ids), while entries above are per-token. Callers pass the scope they
    // already compute (`repo.motionScope`); Settings derives the same from
    // the token store's active ids.

    /** Load [scope]'s stored picture into [token]'s entry (once). */
    fun loadCachedAvatar(ctx: Context, token: String?, scope: String?) {
        if (token.isNullOrBlank() || scope.isNullOrBlank()) return
        val e = entries.getOrPut(token) { Entry() }
        if (e.cachedAvatar == null) {
            e.cachedAvatar = AvatarStore.read(ctx, scope)
        }
    }

    /**
     * Seed [token]'s entry from [scope]'s stored profile JSON (once), so a
     * cold offline start paints the card from disk (deadline batch). A
     * network-seeded entry always wins — this only fills an empty slot.
     */
    fun loadCachedProfile(ctx: Context, token: String?, scope: String?) {
        if (token.isNullOrBlank() || scope.isNullOrBlank()) return
        val e = entries.getOrPut(token) { Entry() }
        if (e.profile == null) {
            e.profile = ProfileStore.read(ctx, scope)
        }
    }

    /** Drop [scope]'s stored profile JSON + its entry (account/server removed). */
    fun forgetProfile(ctx: Context, token: String?, scope: String?) {
        ProfileStore.forget(ctx, scope)
        if (!token.isNullOrBlank()) entries.remove(token)
    }

    /** Drop every stored profile JSON (Settings \u2192 clear cache). */
    fun clearProfiles(ctx: Context) {
        ProfileStore.clearAll(ctx)
        entries.values.forEach {
            it.profile = null
            it.fetchedInSession = false
        }
    }

    /**
     * Fetch the avatar picture for [token]/[scope] and store it iff the bytes
     * changed (SHA-256 compare inside [AvatarStore.store]).
     *
     * This is the owner's "timeout refetch + compare hashes" rule made
     * concrete: call it when the cached copy is stale
     * ([AvatarStore.Cached.needsRefresh]) or missing; it is a no-op while
     * fresh unless [force]. Failures keep whatever is on disk (the caller
     * shows the cached picture regardless). Returns true when the stored
     * picture changed and the entry was bumped.
     */
    suspend fun refreshAvatar(
        ctx: Context,
        store: TokenStore,
        token: String?,
        scope: String?,
        force: Boolean = false,
    ): Boolean {
        if (token.isNullOrBlank() || scope.isNullOrBlank()) return false
        val e = entries.getOrPut(token) { Entry() }
        if (e.cachedAvatar == null) loadCachedAvatar(ctx, token, scope)
        val cached = e.cachedAvatar
        if (cached != null && !force && !cached.needsRefresh()) return false
        val avatarUrl = e.profile?.avatar?.takeIf { it.isNotBlank() && it.startsWith("http") }
            ?: return false
        val signed = attachToken(avatarUrl, token)
        val bytes = try {
            withContext(Dispatchers.IO) { Api(store).fetchBytes(signed) }
        } catch (_: Throwable) {
            return false
        }
        if (bytes.isEmpty()) return false
        val changed = withContext(Dispatchers.IO) {
            AvatarStore.store(ctx, scope, bytes, avatarUrl)
        }
        if (changed) {
            e.cachedAvatar = AvatarStore.read(ctx, scope)
            e.avatarRev++
        } else if (cached != null) {
            // Same picture: only the stamp moved.
            e.cachedAvatar = AvatarStore.read(ctx, scope)
        }
        return changed
    }

    /** Drop [scope]'s stored picture and clear it from [token]'s entry. */
    fun forgetAvatar(ctx: Context, token: String?, scope: String?) {
        AvatarStore.forget(ctx, scope)
        if (!token.isNullOrBlank()) {
            entries[token]?.cachedAvatar = null
        }
    }

    /** Drop every stored avatar picture (Settings → clear cache). */
    fun clearAvatars(ctx: Context) {
        AvatarStore.clearAll(ctx)
        entries.values.forEach { it.cachedAvatar = null }
    }
}
