package io.github.osamaxz0.ezbooknative.ui.settings

import android.content.Context
import androidx.compose.ui.draw.clip
import io.github.osamaxz0.ezbooknative.ui.login.LocalLedgerStep
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.ui.icons.Logout
import io.github.osamaxz0.ezbooknative.ui.icons.Visibility
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import io.github.osamaxz0.ezbooknative.ui.icons.ExpandMore
import io.github.osamaxz0.ezbooknative.ui.icons.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.osamaxz0.ezbooknative.core.ProfileCache
import io.github.osamaxz0.ezbooknative.core.ServerUrl
import io.github.osamaxz0.ezbooknative.data.Api
import io.github.osamaxz0.ezbooknative.data.ServerAccount
import io.github.osamaxz0.ezbooknative.data.ServerProfile
import io.github.osamaxz0.ezbooknative.data.Tokens
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.UserProfile
import io.github.osamaxz0.ezbooknative.data.addAccountToProfile
import io.github.osamaxz0.ezbooknative.data.addServer
import io.github.osamaxz0.ezbooknative.data.applyConnection
import io.github.osamaxz0.ezbooknative.data.attachToken
import io.github.osamaxz0.ezbooknative.data.defaultAccountLabel
import io.github.osamaxz0.ezbooknative.data.LedgerMirror
import io.github.osamaxz0.ezbooknative.data.clearLocalScope
import io.github.osamaxz0.ezbooknative.data.deleteAccount
import io.github.osamaxz0.ezbooknative.data.deleteProfile
import io.github.osamaxz0.ezbooknative.data.isLocal
import io.github.osamaxz0.ezbooknative.data.localScopeKey
import io.github.osamaxz0.ezbooknative.data.renameLocalLedgerMeta
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.data.renameAccount
import io.github.osamaxz0.ezbooknative.data.renameProfile
import io.github.osamaxz0.ezbooknative.data.switchToAccount
import io.github.osamaxz0.ezbooknative.data.switchToProfile
import io.github.osamaxz0.ezbooknative.data.updateAccountToken
import io.github.osamaxz0.ezbooknative.data.parseUserProfile
import io.github.osamaxz0.ezbooknative.ui.components.CookieAvatar
import io.github.osamaxz0.ezbooknative.ui.components.accentColorFromImage
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.SectionHeader
import io.github.osamaxz0.ezbooknative.ui.components.overlayScrim
import io.github.osamaxz0.ezbooknative.ui.twoFactorRetryMessage
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton
import io.github.osamaxz0.ezbooknative.ui.components.AnchoredDialog
import io.github.osamaxz0.ezbooknative.ui.components.anchorBoundsInScreen
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus
import io.github.osamaxz0.ezbooknative.ui.components.DialogImeResize
import io.github.osamaxz0.ezbooknative.ui.components.navAndImePadding
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowEnter
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowExit
import io.github.osamaxz0.ezbooknative.ui.theme.transformOriginFromAnchor
import androidx.compose.runtime.withFrameNanos

/**
 * Settings section for every saved server and its accounts. A profile is one
 * ezBookkeeping instance; it can hold several accounts (API tokens) for
 * different users on that same instance. One flat list — the active server is
 * marked, not duplicated in a separate summary card.
 */
@Composable
fun AccountSection(
    store: TokenStore,
    connectionVersion: Int,
    onConnectionChanged: () -> Unit,
    onSignOut: () -> Unit,
    /**
     * Shows the app's own confirmation banner. Used instead of a system Toast,
     * which is easy to miss and unlike every other confirmation in the app.
     */
    onNotice: (NoticeInfo) -> Unit = {},
    /** Opens the accounts list (same screen as tapping Net assets on Home). */
    onManageAccounts: (androidx.compose.ui.geometry.Rect?) -> Unit = {},
    /** Opens the categories & tags manager; the row lives in the profile card. */
    onManageCategories: (androidx.compose.ui.geometry.Rect?) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val motionAllowed = rememberMotionAllowed()
    val manageAccountsBounds = remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(1) }
    val manageCategoriesBounds = remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(1) }
    var refresh by remember { mutableIntStateOf(0) }
    val profiles = remember(connectionVersion, refresh) { store.loadProfiles() }

    val activeProfile = profiles.firstOrNull { it.id == store.activeProfileId }
        ?: profiles.firstOrNull { it.url.trimEnd('/') == store.baseUrl.trimEnd('/') }
    val activeAccount = activeProfile?.account(store.activeAccountId)
        ?: activeProfile?.activeAccount()
    val activeIsLocal = activeProfile?.isLocal == true

    // Session-long profile cache: only the first visit per token hits the API,
    // edits seed the cache directly. Tab hops therefore never refetch.
    //
    // The entry is taken with getOrPutEntry, not entry(): a read-only lookup
    // returns null before the first fetch, and a null captured here would stay
    // stale for this composition even after ensure() filled it in — that is
    // what left the card on "No profile loaded" until an unrelated state change
    // (or a tab hop) forced a recomposition.
    // Blank for the local profile's tokenless account: no profile fetch
    // (and no empty-token cache entry) for an on-device ledger.
    val pcToken = activeAccount?.token?.takeIf { it.isNotBlank() }
    val pcEntry = remember(pcToken) {
        pcToken?.let { ProfileCache.getOrPutEntry(it) }
    }
    LaunchedEffect(pcToken) {
        // ensure() is a no-op when the entry already has data.
        ProfileCache.ensure(store, pcToken)
    }
    // Persistent avatar picture (0.90.30): load the stored bytes into the
    // entry so the card paints from disk on the first frame, then fetch once
    // the profile (and its avatar URL) is known — the fetch stores the bytes
    // only when the SHA-256 differs from what's cached.
    val avatarScope = remember(activeProfile?.id, activeAccount?.id) {
        val p = activeProfile?.id
        val a = activeAccount?.id
        if (p != null && a != null) "$p:$a" else null
    }
    val avatarCtx = LocalContext.current
    LaunchedEffect(pcToken, avatarScope) {
        ProfileCache.loadCachedAvatar(avatarCtx, pcToken, avatarScope)
        // Disk-seeded profile (deadline batch): paints cold-offline, then
        // ensure() refreshes once per session / persists the result.
        ProfileCache.loadCachedProfile(avatarCtx, pcToken, avatarScope)
        ProfileCache.ensure(store, pcToken, ctx = avatarCtx, scope = avatarScope)
    }
    LaunchedEffect(pcEntry?.profile?.avatar, pcToken, avatarScope) {
        if (pcEntry?.profile?.avatar.isNullOrBlank()) return@LaunchedEffect
        ProfileCache.refreshAvatar(avatarCtx, store, pcToken, avatarScope)
    }
    val userProfile = pcEntry?.profile
    // A fresh entry starts loading, so the spinner shows from the first frame
    // instead of flashing the empty caption. `?: true` only matters when there
    // is no token at all, in which case the card is not rendered anyway.
    val userProfileLoading = pcEntry?.loading ?: (pcToken != null)

    // Local ledger currency (mirror meta, seeded at creation) for the
    // "On this device" captions; null until the read lands / when absent.
    var localCurrency by remember { mutableStateOf<String?>(null) }
    val localMetaScope = remember(profiles) { localScopeKey(profiles.firstOrNull { it.isLocal }) }
    LaunchedEffect(localMetaScope) {
        localCurrency = null
        if (localMetaScope != null) {
            localCurrency = try {
                withContext(Dispatchers.IO) {
                    LedgerMirror(avatarCtx).getMeta(localMetaScope, "currency")
                }?.takeIf { it.isNotBlank() }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        }
    }

    // Local profile photo + currency (0.95.2, owner): the ledger's avatar
    // lives in AvatarStore under its scope (no server round-trip); currency
    // is editable only until the first transaction exists (after that the
    // stored amounts would silently reinterpret).
    var showLocalProfileEdit by remember { mutableStateOf(false) }
    var profileEditAnchor by remember { mutableStateOf<Rect?>(null) }
    var connectionAnchor by remember { mutableStateOf<Rect?>(null) }
    var localAvatarFile by remember { mutableStateOf<java.io.File?>(null, neverEqualPolicy()) }
    LaunchedEffect(localMetaScope, connectionVersion, refresh) {
        localAvatarFile = if (localMetaScope != null) {
            try {
                withContext(Dispatchers.IO) { io.github.osamaxz0.ezbooknative.core.AvatarStore.read(avatarCtx, localMetaScope)?.file }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        } else null
    }
    // Local profile editor (0.95.5, owner): the SAME ProfileEditSheet the server
    // profile uses (scrim + spring slide, avatar-on-top, Details, pinned
    // Cancel/Save) in its local flavour — Ledger name, photo, currency; no
    // email/password. Photo applies immediately, like the server sheet.
    if (showLocalProfileEdit && activeIsLocal) {
        val localProfile = profiles.firstOrNull { it.isLocal }
        val scopeNow = localMetaScope
        if (localProfile != null && scopeNow != null) {
            ProfileEditSheet(
                store = store,
                account = null,
                shapeSeed = localProfile.id,
                profile = UserProfile(
                    nickname = localProfile.name,
                    defaultCurrency = localCurrency ?: "USD",
                ),
                onDismiss = { showLocalProfileEdit = false },
                onSaved = {
                    showLocalProfileEdit = false
                    refresh++
                },
                onAvatarSaved = {},
                anchor = profileEditAnchor,
                local = LocalProfileEditor(
                    avatarFile = localAvatarFile,
                    hasTransactions = {
                        withContext(Dispatchers.IO) { LedgerMirror(avatarCtx).allTxs(scopeNow).isNotEmpty() }
                    },
                    storeAvatar = { png ->
                        withContext(Dispatchers.IO) {
                            io.github.osamaxz0.ezbooknative.core.AvatarStore.store(avatarCtx, scopeNow, png, "")
                            io.github.osamaxz0.ezbooknative.core.AvatarStore.read(avatarCtx, scopeNow)?.file
                        }.also { localAvatarFile = it }
                    },
                    removeAvatar = {
                        withContext(Dispatchers.IO) {
                            io.github.osamaxz0.ezbooknative.core.AvatarStore.forget(avatarCtx, scopeNow)
                        }
                        localAvatarFile = null
                    },
                    save = { name, currency ->
                        store.renameProfile(localProfile.id, name, localProfile.url)
                        localProfile.activeAccount()?.let { store.renameAccount(localProfile.id, it.id, name) }
                        val currencyChanged = currency != (localCurrency ?: "USD")
                        val applied = withContext(Dispatchers.IO) {
                            renameLocalLedgerMeta(avatarCtx, scopeNow, name)
                            if (currencyChanged) {
                                val mirror = LedgerMirror(avatarCtx)
                                // Locked once a transaction exists (the sheet blocks the picker
                                // too); with none, relabelling accounts is exact.
                                if (mirror.allTxs(scopeNow).isEmpty()) {
                                    mirror.putMeta(scopeNow, "currency", currency)
                                    mirror.readAccounts(scopeNow)?.let { accts ->
                                        mirror.writeAccounts(scopeNow, accts.map { it.copy(currency = currency) }, touchStamp = false)
                                    }
                                    true
                                } else false
                            } else false
                        }
                        if (applied) {
                            localCurrency = currency
                            onConnectionChanged()
                        }
                    },
                ),
            )
        }
    }

    var showServerDialog by remember { mutableStateOf(false) }
    // Add-instance mode choice (0.95.3, owner): the wizard's first step,
    // reused here so a local ledger can be created after setup too.
    var showInstanceDialog by remember { mutableStateOf(false) }
    var instanceMode by remember { mutableStateOf<String?>(null) }
    val launchRestore = rememberRestoreBackupLauncher(
        store = store,
        onRestored = {
            refresh++
            onConnectionChanged()
        },
        onNotice = onNotice,
    )
    var showProfileEdit by remember { mutableStateOf(false) }
    var addAccountFor by remember { mutableStateOf<String?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var deleteProfileTarget by remember { mutableStateOf<ServerProfile?>(null) }
    var deleteAccountTarget by remember { mutableStateOf<Pair<String, ServerAccount>?>(null) }
    var renameProfileTarget by remember { mutableStateOf<ServerProfile?>(null) }
    var renameAccountTarget by remember { mutableStateOf<Pair<String, ServerAccount>?>(null) }
    var expandedId by rememberSaveable { mutableStateOf(activeProfile?.id) }

    val up = userProfile
    if (activeAccount != null) {
        EzCard {
            Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Cached picture first (0.90.30): the stored file paints
                // instantly with no network; the signed URL is only the
                // fallback before the first fetch lands.
                val cachedAvatarFile = pcEntry?.cachedAvatar?.file ?: localAvatarFile
                val avatarUrl = if (cachedAvatarFile == null) {
                    up?.avatar?.takeIf { it.isNotBlank() && it.startsWith("http") }
                        ?.let { attachToken(it, activeAccount.token) }
                        ?.let { val rev = pcEntry.avatarRev; if (rev > 0) "$it&r=r$rev" else it }
                } else null
                // Outline colour picked from the picture itself; the theme
                // primary is only used when there are no visible pixels.
                var avatarAccent by remember(cachedAvatarFile, avatarUrl) { mutableStateOf<Color?>(null) }
                // Cookie avatar (0.95.8): the same per-profile shape as the
                // editor sheet, picture inside an image-derived outline.
                CookieAvatar(
                    seed = activeProfile?.id ?: activeAccount.id,
                    modifier = Modifier.size(42.dp),
                    outlineColor = avatarAccent,
                ) {
                    if (cachedAvatarFile != null) {
                        AsyncImage(
                            model = coil3.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                .data(cachedAvatarFile)
                                .memoryCacheKey("${cachedAvatarFile.absolutePath}:${cachedAvatarFile.lastModified()}")
                                .diskCacheKey("${cachedAvatarFile.absolutePath}:${cachedAvatarFile.lastModified()}")
                                .build(),
                            contentDescription = "Profile avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onSuccess = { avatarAccent = accentColorFromImage(it.result.image) },
                        )
                    } else if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Profile avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onSuccess = { avatarAccent = accentColorFromImage(it.result.image) },
                        )
                    } else if (userProfileLoading && up == null) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        // Was a literal "?" placeholder, which is what the
                        // card showed while the profile was still loading and
                        // then — because the stale null never recomposed —
                        // stayed on screen. The initial is used when the
                        // profile is known, the spinner handles the rest.
                        Text(
                            when {
                                activeIsLocal ->
                                    activeProfile.name.firstOrNull()?.uppercase() ?: "·"
                                up != null -> up.initial
                                else -> "·"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        when {
                            activeIsLocal -> activeProfile.name
                            up != null -> up.displayName.ifBlank { "Profile" }
                            else -> "Profile"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activeIsLocal) {
                        // No server profile to fetch: the ledger name above
                        // plus where it lives is the whole story here.
                        Text(
                            "On this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (up != null) {
                        if (up.username.isNotBlank()) Text("Username: ${up.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (up.email.isNotBlank()) Text("Email: ${up.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (up.defaultCurrency.isNotBlank()) Text("Currency: ${up.defaultCurrency}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (!userProfileLoading) {
                        // Reached only when the first fetch has finished and it
                        // still produced nothing (offline, rejected token). The
                        // in-flight case shows the spinner above.
                        Text(
                            if (!NetState.validated) "No profile saved on this device" else "No profile loaded",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // An account carried over from 0.20.x holds a token the server
                    // refuses on media endpoints, so its avatar can never load.
                    // Say so instead of leaving a silent blank circle.
                    val legacyToken = !activeIsLocal && activeAccount.needsRelogin
                    if (legacyToken) {
                        Text(
                            "Photo can't load until you sign in again — this account predates the one-token update.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                // Profile editor pencil (0.95.4, owner): server profiles open
                // ProfileEditSheet; a local ledger opens the local editor
                // below (name/photo/currency) — same entry point, same icon.
                IconButton(
                    onClick = {
                    if (activeIsLocal) {
                        showLocalProfileEdit = true
                    } else if (up == null) {
                        onNotice(
                            NoticeInfo(
                                title = if (!NetState.validated) "You're offline" else "Couldn't load profile",
                                detail = if (!NetState.validated) {
                                    "Profile details aren't saved on this device yet — reconnect to edit them."
                                } else {
                                    "Try reopening Settings."
                                },
                                positive = false,
                                negative = true,
                                icon = Icons.Rounded.Warning,
                            ),
                        )
                    } else {
                        showProfileEdit = true
                    }
                    },
                    modifier = Modifier.anchorBoundsInScreen { profileEditAnchor = it },
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit profile",
                    )
                }
            }
            HorizontalDivider(
                color = ezExtra.cardBorder.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { manageAccountsBounds[0] = it.boundsInRoot() }
                    .clickable { onManageAccounts(manageAccountsBounds[0]) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Manage accounts", style = MaterialTheme.typography.titleSmall)
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(
                color = ezExtra.cardBorder.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { manageCategoriesBounds[0] = it.boundsInRoot() }
                    .clickable { onManageCategories(manageCategoriesBounds[0]) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Manage categories & tags", style = MaterialTheme.typography.titleSmall)
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    SectionHeader(
        title = "Instances",
        icon = Icons.Rounded.AccountCircle,
        description = "Accounts, profiles and sign-out.",
        action = "Add instance",
        onAction = { showInstanceDialog = true },
    )

    if (profiles.isEmpty()) {
        EzCard {
            Text(
                "No servers saved yet. Add one to start.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            )
        }
    }

    profiles.forEach { profile ->
        val isActive = profile.id == activeProfile?.id
        val expanded = expandedId == profile.id
        val chevron by animateFloatAsState(
            if (expanded) 180f else 0f,
            animationSpec = if (motionAllowed) spring(visibilityThreshold = 0.01f) else snap(),
            label = "chevron",
        )

        EzCard {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            // Already the active server: the tap only expands
                            // its account list. Switching to itself used to
                            // fire onConnectionChanged anyway — resetting the
                            // repo, forcing Home, and flashing a false
                            // "Syncing…" chip for a reload nothing needed
                            // (0.90.23).
                            //
                            // Tapping the card switches to that server and
                            // opens its account list.
                            //
                            // It used to also null the token when the profile
                            // had no accounts, intending to "point the login
                            // screen at it" — but that flips AppRoot to the
                            // login screen, which has no way back, so a stray
                            // tap stranded the app. Empty profiles are now
                            // deleted when their last account goes, but this
                            // stays defensive: never drop a working connection.
                            if (isActive) {
                                expandedId = profile.id
                                return@clickable
                            }
                            if (profile.accounts.isNotEmpty()) {
                                store.switchToProfile(profile.id)
                            } else {
                                store.baseUrl = profile.url
                            }
                            expandedId = profile.id
                            refresh++
                            onConnectionChanged()
                        }
                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isActive) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Active server",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            if (profile.isLocal) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        "On this device",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            } else if (!profile.hasToken()) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        "Needs sign in",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (profile.isLocal) {
                            // No server URL exists to show (the stored value
                            // is the local:// sentinel); say where it lives.
                            Text(
                                "Stored only on this phone",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                profile.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${profile.accounts.size} ${if (profile.accounts.size == 1) "account" else "accounts"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (profile.isLocal) {
                        // One ledger per local profile: there is no account
                        // list to expand, so the trailing action is the
                        // ledger's delete bin (0.95.7, owner).
                        IconButton(onClick = { deleteProfileTarget = profile }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete ${profile.name}",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        IconButton(onClick = { expandedId = if (expanded) null else profile.id }) {
                            Icon(
                                Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse accounts" else "Expand accounts",
                                modifier = Modifier.rotate(chevron),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !profile.isLocal && expanded,
                    enter = if (motionAllowed) fadeIn() + expandVertically() else fadeIn(tween(200)),
                    exit = if (motionAllowed) fadeOut() + shrinkVertically() else fadeOut(tween(200)),
                ) {
                    Column {
                        HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                        profile.accounts.forEach { account ->
                            val accountActive = isActive && account.id == activeAccount?.id
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                // Active row highlight removed (0.95.4, owner pic):
                                // the full-width tint bar read as a smear. The
                                // "Active" pill + header check carry the state.
                                color = MaterialTheme.colorScheme.surface,
                                onClick = {
                                    // A restored tokenless placeholder: sign in,
                                    // don't "switch" to a blank token (which would
                                    // sign the user out of the app).
                                    if (account.token.isBlank() && !profile.isLocal) {
                                        connectionAnchor = null
                                        addAccountFor = profile.id
                                        expandedId = profile.id
                                    } else if (!accountActive) {
                                        // Already-active account: a no-op tap must
                                        // not reset the connection (0.90.23) — see
                                        // the profile card above.
                                        store.switchToAccount(profile.id, account.id)
                                        refresh++
                                        onConnectionChanged()
                                    }
                                },
                            ) {
                                Row(
                                    // Min height = a server row's (48 dp IconButton + 4 + 4):
                                    // the local row has no buttons and was only ~36 dp, so
                                    // its press highlight was a narrower strip (owner pic).
                                    Modifier
                                        .heightIn(min = 56.dp)
                                        .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        account.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (accountActive && account.token.isNotBlank()) {
                                        // Same pill as the profile card's "On this device".
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                    } else if (account.token.isBlank() && !profile.isLocal) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                "Needs sign in",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    // The local account row is read-only:
                                    // the ledger is renamed/deleted as a
                                    // whole from the footer below.
                                    if (!profile.isLocal) {
                                        IconButton(onClick = { renameAccountTarget = profile.id to account }) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Rename ${account.label}",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(onClick = { deleteAccountTarget = profile.id to account }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete ${account.label}",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (profile.accounts.isEmpty()) {
                            Text(
                                "Signed out. Add an account to sign in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                            )
                        }
                        HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Rename lives in the profile editor for local (0.95.4);
                            // server profiles keep the footer Rename.
                            if (!profile.isLocal) {
                                TextButton(onClick = { renameProfileTarget = profile }) {
                                    Text("Rename")
                                }
                            }
                            if (!profile.isLocal) {
                                TextButton(
                                    onClick = {
                                    addAccountFor = profile.id
                                    expandedId = profile.id
                                },
                                    modifier = Modifier.anchorBoundsInScreen { connectionAnchor = it },
                                ) {
                                    Text("Add account")
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { deleteProfileTarget = profile }) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (isActive && !profile.isLocal) {
                            HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    activeAccount?.let {
                                        if (it.token.isBlank()) "Not signed in" else "Signed in as ${it.label}"
                                    } ?: "Not signed in",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(
                                    onClick = { showSignOutConfirm = true },
                                    enabled = activeAccount?.token?.isNotBlank() == true,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sign out")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInstanceDialog) {
        Dialog(onDismissRequest = { showInstanceDialog = false; instanceMode = null }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                when (instanceMode) {
                    "local" -> Box(Modifier.fillMaxWidth().heightIn(max = 640.dp)) {
                        LocalLedgerStep(
                            store = store,
                            onCreated = {
                                showInstanceDialog = false
                                instanceMode = null
                                expandedId = io.github.osamaxz0.ezbooknative.data.LOCAL_PROFILE_ID
                                refresh++
                                onConnectionChanged()
                            },
                            onCancel = { instanceMode = null },
                        )
                    }
                    else -> Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Add instance", style = MaterialTheme.typography.titleLargeEmphasized)
                        Text(
                            "Pick how this ledger is kept. You can add the other kind later in Settings without losing either.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            onClick = {
                                showInstanceDialog = false
                                showServerDialog = true
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().anchorBoundsInScreen { connectionAnchor = it },
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Connect to a server", style = MaterialTheme.typography.titleSmallEmphasized)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Sign in to your ezBookkeeping server. Your data syncs and is available on your other devices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        val hasLocalInstance = profiles.any { it.isLocal }
                        Surface(
                            onClick = { instanceMode = "local" },
                            enabled = !hasLocalInstance,
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    "On this device only",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = if (hasLocalInstance) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (hasLocalInstance) {
                                        "You already have a ledger on this phone. Delete it first to create a new one."
                                    } else {
                                        "No server, no account. Your ledger stays on this phone, in a single currency."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                showInstanceDialog = false
                                instanceMode = null
                                launchRestore()
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Restore from a backup", style = MaterialTheme.typography.titleSmallEmphasized)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Load an ezBookkeeping backup file (.ezbk).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = { showInstanceDialog = false }) { Text("Cancel") }
                    }
                }
            }
        }
    }

    if (showServerDialog) {
        ConnectionDialog(
            title = "Add server",
            initialUrl = "",
            initialName = "",
            initialLabel = "",
            anchor = connectionAnchor,
            onDismiss = { showServerDialog = false },
            onSave = { name, url, label, username, password, ask2fa, cancel, done, fail ->
                scope.launch {
                    try {
                        // One shared rule for both dialogs: a bare host gets
                        // https://, and a pasted /api/authorize.json is dropped.
                        // The Add-server dialog used to do only trimEnd('/'),
                        // which failed with "no protocol: <host>/api/authorize.json".
                        val normalized = ServerUrl.normalize(url)
                        if (normalized.isBlank()) {
                            fail("Enter the server address.")
                            return@launch
                        }
                        // Probe first (deadline hygiene): a typo'd address
                        // gets the login flow's plain verdict instead of an
                        // HTTP error from a sign-in attempt against a
                        // non-ezBookkeeping host.
                        val verdict = withContext(Dispatchers.IO) { Api.probeInstance(normalized) }
                        if (verdict != io.github.osamaxz0.ezbooknative.data.ProbeResult.Confirmed) {
                            fail(
                                if (verdict == io.github.osamaxz0.ezbooknative.data.ProbeResult.NotEzBookkeeping) {
                                    "That address is not an ezBookkeeping server."
                                } else {
                                    "Could not reach that address \u2014 check it and your connection."
                                },
                            )
                            return@launch
                        }
                        val signInToken: String
                        // Shared helper: retries mint a fresh pre-auth token,
                        // because a pre-auth token is single-use and a failed
                        // 2FA attempt spends it (this is what made a mistyped
                        // code return 401 forever).
                        val auth = withContext(Dispatchers.IO) {
                            signInWith2FARetry(normalized, username, password, ask2fa)
                        } ?: run { cancel(); return@launch }
                        signInToken = auth.optString("token", "").trim()
                        if (signInToken.isBlank()) throw IllegalStateException("Sign-in did not return a token.")
                        io.github.osamaxz0.ezbooknative.core.ProfileProbe.decision("addServer STEP", "token len=${signInToken.length}, calling check.profile()")
                        val check = Api(normalized, signInToken)
                        withContext(Dispatchers.IO) { check.profile() }
                        io.github.osamaxz0.ezbooknative.core.ProfileProbe.decision("addServer STEP", "profile() ok, calling userProfile()")
                        val profileResult = runCatching {
                            withContext(Dispatchers.IO) { check.userProfile() }
                        }
                        io.github.osamaxz0.ezbooknative.core.ProfileProbe.decision(
                            "addServer userProfile",
                            profileResult.fold(
                                onSuccess = { p ->
                                    "username=" + io.github.osamaxz0.ezbooknative.core.ProfileProbe.incoming(p.username) +
                                        " nickname=" + io.github.osamaxz0.ezbooknative.core.ProfileProbe.incoming(p.nickname)
                                },
                                onFailure = { e ->
                                    "THREW ${e::class.java.simpleName}: ${e.message}"
                                },
                            ),
                        )
                        val userProfile = profileResult.getOrNull()
                        // Empty label → name it after the account itself.
                        val resolvedLabel = if (label.isBlank()) {
                            userProfile?.displayName?.ifBlank { userProfile.username }?.trim().orEmpty()
                                .ifBlank { defaultAccountLabel(signInToken, 1) }
                        } else label
                        val profile = store.addServer(
                            name,
                            normalized,
                            resolvedLabel,
                            signInToken,
                            username = userProfile?.username,
                        )
                        val account = profile?.activeAccount()
                        if (profile != null && account != null) {
                            store.applyConnection(profile, account)
                            expandedId = profile.id
                            refresh++
                            onConnectionChanged()
                            // Say what actually happened. A repeat sign-in joins
                            // the existing server instead of adding a second copy,
                            // and used to look identical to adding a new one.
                            val accountsBefore = profiles.firstOrNull { it.id == profile.id }?.accounts?.size ?: 0
                            val existed = profile.accounts.size <= accountsBefore
                            onNotice(
                                NoticeInfo(
                                    title = if (existed) "Account updated" else "Server added",
                                    detail = if (existed) {
                                        "${userProfile?.username ?: account.label} was already on ${profile.name}"
                                    } else {
                                        "${account.label} · ${profile.name}"
                                    },
                                    positive = true,
                                    negative = false,
                                )
                            )
                            done()
                        } else {
                            fail("URL and token are required.")
                        }
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        fail(FriendlyError.of(e, "Could not reach that server."))
                    }
                }
            },
        )
    }

    if (showProfileEdit && !activeIsLocal && activeAccount != null && up != null) {
        ProfileEditSheet(
            store = store,
            account = activeAccount,
            shapeSeed = activeProfile?.id ?: activeAccount.id,
            profile = up,
            onDismiss = { showProfileEdit = false },
            onSaved = { saved ->
                ProfileCache.applySaved(pcToken, saved, ctx = avatarCtx, scope = avatarScope)
                showProfileEdit = false
                refresh++
            },
            anchor = profileEditAnchor,
            onAvatarSaved = { saved ->
                ProfileCache.applySaved(pcToken, saved, bumpAvatar = true, ctx = avatarCtx, scope = avatarScope)
                // Keep the stored picture in step: a removed avatar clears
                // the disk copy; a new one is fetched below by the effect
                // keyed on profile.avatar (bytes land via refreshAvatar).
                if (saved.avatar.isBlank()) {
                    ProfileCache.forgetAvatar(avatarCtx, pcToken, avatarScope)
                }
            },
        )
    }

    addAccountFor?.let { profileId ->
        val profile = profiles.firstOrNull { it.id == profileId }
        ConnectionDialog(
            title = "Add account",
            initialUrl = profile?.url.orEmpty(),
            initialName = profile?.name.orEmpty(),
            initialLabel = "",
            hideNameAndUrl = true,
            anchor = connectionAnchor,
            onDismiss = { addAccountFor = null },
            onSave = { _, url, label, username, password, ask2fa, cancel, done, fail ->
                scope.launch {
                    try {
                        // One shared rule for both dialogs: a bare host gets
                        // https://, and a pasted /api/authorize.json is dropped.
                        // The Add-server dialog used to do only trimEnd('/'),
                        // which failed with "no protocol: <host>/api/authorize.json".
                        val normalized = ServerUrl.normalize(url)
                        if (normalized.isBlank()) {
                            fail("Enter the server address.")
                            return@launch
                        }
                        // Probe first (deadline hygiene): a typo'd address
                        // gets the login flow's plain verdict instead of an
                        // HTTP error from a sign-in attempt against a
                        // non-ezBookkeeping host.
                        val verdict = withContext(Dispatchers.IO) { Api.probeInstance(normalized) }
                        if (verdict != io.github.osamaxz0.ezbooknative.data.ProbeResult.Confirmed) {
                            fail(
                                if (verdict == io.github.osamaxz0.ezbooknative.data.ProbeResult.NotEzBookkeeping) {
                                    "That address is not an ezBookkeeping server."
                                } else {
                                    "Could not reach that address \u2014 check it and your connection."
                                },
                            )
                            return@launch
                        }
                        val signInToken: String
                        // See the Add-server dialog: a pre-auth token is
                        // single-use, so retries re-authenticate for a new one.
                        val auth = withContext(Dispatchers.IO) {
                            signInWith2FARetry(normalized, username, password, ask2fa)
                        } ?: run { cancel(); return@launch }
                        signInToken = auth.optString("token", "").trim()
                        if (signInToken.isBlank()) throw IllegalStateException("Sign-in did not return a token.")
                        val check = Api(normalized, signInToken)
                        withContext(Dispatchers.IO) { check.profile() }
                        val userProfile = runCatching {
                            withContext(Dispatchers.IO) { check.userProfile() }
                        }.getOrNull()
                        // Empty label → name it after the account itself.
                        val resolvedLabel = if (label.isBlank()) {
                            userProfile?.displayName?.ifBlank { userProfile.username }?.trim().orEmpty()
                                .ifBlank { defaultAccountLabel(signInToken, (profile?.accounts?.size ?: 0) + 1) }
                        } else label
                        io.github.osamaxz0.ezbooknative.core.ProfileProbe.decision(
                            "addAccount userProfile",
                            if (userProfile == null) "NULL (fetch failed)" else
                                "username=" + io.github.osamaxz0.ezbooknative.core.ProfileProbe.incoming(userProfile.username) +
                                    " nickname=" + io.github.osamaxz0.ezbooknative.core.ProfileProbe.incoming(userProfile.nickname),
                        )
                        val updated = store.addAccountToProfile(
                            profileId,
                            resolvedLabel,
                            signInToken,
                            username = userProfile?.username,
                        )
                        val account = updated?.activeAccount()
                        if (updated != null && account != null) {
                            // Same as sign-in: the profile was already fetched to
                            // name the account, so seed the card with it instead
                            // of letting Settings request it twice.
                            ProfileCache.seed(account.token, userProfile, avatarCtx, "$profileId:${account.id}")
                            store.applyConnection(updated, account)
                            expandedId = profileId
                            refresh++
                            onConnectionChanged()
                            // Same feedback as Add server — this path used to
                            // close silently, so a repeat sign-in was invisible.
                            val before = profiles.firstOrNull { it.id == profileId }?.accounts?.size ?: 0
                            val existed = updated.accounts.size <= before
                            onNotice(
                                NoticeInfo(
                                    title = if (existed) "Account updated" else "Account added",
                                    detail = if (existed) {
                                        "${userProfile?.username ?: account.label} was already on ${updated.name}"
                                    } else {
                                        "${account.label} · ${updated.name}"
                                    },
                                    positive = true,
                                    negative = false,
                                )
                            )
                            done()
                        } else {
                            fail("A token is required.")
                        }
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        fail(FriendlyError.of(e, "Could not sign in with those credentials."))
                    }
                }
            },
        )
    }

    renameProfileTarget?.let { target ->
        PromptDialog(
            title = if (target.isLocal) "Rename ledger" else "Rename server",
            label = if (target.isLocal) "Ledger name" else "Server name",
            initial = target.name,
            supporting = if (target.isLocal) "On this device" else target.url,
            confirmLabel = "Save",
            onDismiss = { renameProfileTarget = null },
            onConfirm = { name ->
                if (target.isLocal) {
                    // A blank name would fall back to the sentinel URL in
                    // renameProfile; keep the current name instead. The
                    // account label and the local_name meta follow so all
                    // three names stay the same string.
                    val effective = name.trim().ifBlank { target.name }
                    store.renameProfile(target.id, effective, target.url)
                    target.activeAccount()?.let { store.renameAccount(target.id, it.id, effective) }
                    localScopeKey(target)?.let { localScope ->
                        scope.launch(Dispatchers.IO) {
                            renameLocalLedgerMeta(avatarCtx, localScope, effective)
                        }
                    }
                } else {
                    store.renameProfile(target.id, name, target.url)
                }
                renameProfileTarget = null
                refresh++
            },
        )
    }

    renameAccountTarget?.let { (profileId, account) ->
        PromptDialog(
            title = "Rename account",
            label = "Account label",
            initial = account.label,
            supporting = profiles.firstOrNull { it.id == profileId }?.url,
            confirmLabel = "Save",
            onDismiss = { renameAccountTarget = null },
            onConfirm = { label ->
                store.renameAccount(profileId, account.id, label)
                renameAccountTarget = null
                refresh++
            },
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign out?") },
            text = { Text("This forgets the token for ${activeAccount?.label ?: "this account"}. The server stays saved, so you can sign back in with a new token.") },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirm = false
                    store.signOut()
                    refresh++
                    onSignOut()
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") } },
        )
    }

    deleteProfileTarget?.let { target ->
        val isActive = target.id == activeProfile?.id
        // A local ledger is the only copy — no server fallback — so deleting
        // it requires typing its name (owner, Dec 18 2026).
        var deleteTyped by remember(target.id) { mutableStateOf("") }
        val deleteConfirmed = !target.isLocal ||
            deleteTyped.trim().equals(target.name.trim(), ignoreCase = true)
        AlertDialog(
            onDismissRequest = { deleteProfileTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (target.isLocal) {
                            "Permanently deletes this ledger and everything " +
                                "stored for it on this phone. There is no server " +
                                "copy to fall back on, and this cannot be undone." +
                                if (isActive) " You will be signed out." else ""
                        } else {
                            "Removes the server and all ${target.accounts.size} saved " +
                                "${if (target.accounts.size == 1) "account" else "accounts"}. " +
                                "The ledger on the server is untouched." +
                                if (isActive) " You will be signed out." else ""
                        },
                    )
                    if (target.isLocal) {
                        Text(
                            "Tip: export a backup first in Settings → Backup & restore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Type the ledger name to confirm.",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        OutlinedTextField(
                            value = deleteTyped,
                            onValueChange = { deleteTyped = it },
                            singleLine = true,
                            placeholder = { Text(target.name) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = deleteConfirmed,
                    onClick = {
                    // Stored picture goes with the profile (0.90.30).
                    target.accounts.forEach { a ->
                        ProfileCache.forgetAvatar(avatarCtx, a.token, "${target.id}:${a.id}")
                        ProfileCache.forgetProfile(avatarCtx, a.token, "${target.id}:${a.id}")
                    }
                    if (target.isLocal) {
                        // Wipe the ledger's own rows first (the delete's
                        // scope prune only drops tx/account scopes, and a
                        // fresh ledger may hold meta only).
                        localScopeKey(target)?.let { localScope ->
                            scope.launch(Dispatchers.IO) {
                                clearLocalScope(avatarCtx, localScope)
                            }
                        }
                    }
                    store.deleteProfile(target.id)
                    deleteProfileTarget = null
                    refresh++
                    if (isActive) onConnectionChanged()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteProfileTarget = null }) { Text("Cancel") } },
        )
    }

    deleteAccountTarget?.let { (profileId, account) ->
        val isActiveAccount = profileId == activeProfile?.id && account.id == activeAccount?.id
        val siblings = profiles.firstOrNull { it.id == profileId }
            ?.accounts?.count { it.id != account.id } ?: 0
        AlertDialog(
            onDismissRequest = { deleteAccountTarget = null },
            title = { Text("Delete ${account.label}?") },
            text = {
                Text(
                    "Forgets this account's token and removes it from the list." +
                        if (siblings > 0) {
                            " The server and its other accounts stay saved; the ledger is untouched." +
                                if (isActiveAccount) " You will be switched to another account." else ""
                        } else {
                            // Removing the last account used to leave an empty
                            // server card behind, with no hint that it could not
                            // sign in — and tapping it stranded the app on the
                            // login screen. Say what happens instead.
                            " This is the last account on this server, so the server is " +
                                "removed too." +
                                if (isActiveAccount) " You will be signed out of this account." else ""
                        },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    // Stored picture goes with the account (0.90.30).
                    ProfileCache.forgetAvatar(avatarCtx, account.token, "$profileId:${account.id}")
                    ProfileCache.forgetProfile(avatarCtx, account.token, "$profileId:${account.id}")
                    store.deleteAccount(profileId, account.id)
                    // Last one out takes the server with it. deleteProfile
                    // already re-points the connection at another saved account
                    // when one exists, so this cannot sign the user out by force.
                    if (siblings == 0) {
                        store.deleteProfile(profileId)
                        expandedId = null
                    }
                    deleteAccountTarget = null
                    refresh++
                    if (isActiveAccount || siblings == 0) onConnectionChanged()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteAccountTarget = null }) { Text("Cancel") } },
        )
    }
}

/**
 * Local-ledger flavour of [ProfileEditSheet] (0.95.5): the sheet is the same;
 * these hooks replace the server calls (no token, no email, no password).
 */
private class LocalProfileEditor(
    val avatarFile: java.io.File?,
    val hasTransactions: suspend () -> Boolean,
    /** Stores the cropped PNG and returns the new stored file. */
    val storeAvatar: suspend (ByteArray) -> java.io.File?,
    val removeAvatar: suspend () -> Unit,
    val save: suspend (name: String, currency: String) -> Unit,
)

/**
 * Profile editor, built to move like [AccountEditorSheet]: it owns a dimmed
 * scrim, springs up from the bottom, slides away on close and answers Back.
 *
 * The [Dialog] wrapper is not decoration. This section is composed inside
 * Settings' `verticalScroll` column, where a `Box(fillMaxSize)` child gets an
 * unbounded height constraint and collapses to nothing; a dialog window gives
 * the card a real height to measure against and an overlay to live in.
 *
 * Every write carries the account's *normal* sign-in token — an account that
 * lost its token is blocked up front with a real explanation instead of a bare
 * server 401.
 */
@Composable
private fun ProfileEditSheet(
    store: TokenStore,
    account: ServerAccount?,
    /** Stable per-profile seed for the cookie avatar silhouette (0.95.8). */
    shapeSeed: String,
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSaved: (UserProfile) -> Unit,
    onAvatarSaved: (UserProfile) -> Unit,
    anchor: Rect? = null,
    local: LocalProfileEditor? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var localAvatar by remember { mutableStateOf(local?.avatarFile, neverEqualPolicy()) }
    val scope = rememberCoroutineScope()
    var nickname by remember { mutableStateOf(profile.nickname) }
    var email by remember { mutableStateOf(profile.email) }
    var currency by remember { mutableStateOf(profile.defaultCurrency) }
    var newPassword by remember { mutableStateOf("") }
    var oldPassword by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var avatarBusy by remember { mutableStateOf(false) }
    // Applied-immediately note (0.92.37, owner): crop-confirm uploads and
    // Remove apply at once, outside Save/Cancel — with Save still greyed
    // that read as "nothing happened". The caption makes the contract
    // explicit until the next photo action.
    var avatarNote by remember { mutableStateOf<String?>(null) }
    // Picked-but-uncropped avatar source (0.92.36, bughunt #14): picking a
    // photo now opens the cropper; confirming there is the deliberate apply
    // point (the old flow uploaded the raw pick instantly, sideways EXIF
    // and all, outside the sheet's Save/Cancel contract).
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    // The currency list replaces the form in place rather than opening a second
    // overlay: a dropdown of ~180 ISO codes is unusable, and a nested popup on
    // top of a modal is the sort of thing that ends up unreachable.
    var pickingCurrency by remember { mutableStateOf(false) }
    var currencyQuery by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }

    // Since 0.21 there is one token per account, so any signed-in account
    // that still has a token can edit its own profile and photos.
    val normal = account?.token.orEmpty()
    val canEdit = local != null || normal.isNotBlank()

    val dirty = nickname.trim() != profile.nickname ||
        email.trim() != profile.email ||
        (currency.trim() != profile.defaultCurrency && currency.isNotBlank()) ||
        (newPassword.isNotBlank() && oldPassword.isNotBlank())

    // ── the same entrance/exit every other sheet in the app uses ─────────────
    // Own animated scrim + spring slide, NOT a static scrim: this is what makes
    // the profile editor move identically to the account editor instead of
    // appearing.
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val motionAllowed = rememberMotionAllowed()
    val sheetOrigin = transformOriginFromAnchor(anchor, sheetBounds)

    LaunchedEffect(Unit) { visible = true }

    fun close(after: (() -> Unit)? = null) {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            after?.invoke()
            onDismiss()
        }
    }

    fun dismissOrBack() {
        if (busy || avatarBusy) return
        if (pickingCurrency) pickingCurrency = false else close()
    }

    BackHandler(enabled = !busy) { dismissOrBack() }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!canEdit) {
            error = "Sign in again to change the photo."
            return@rememberLauncherForActivityResult
        }
        error = null
        avatarNote = null
        scope.launch {
            try {
                cropSource = withContext(Dispatchers.IO) { decodeAvatarSource(context, uri) }
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error = FriendlyError.of(e, "Could not read the selected image.")
            }
        }
    }

    // Crop-confirmed upload: the cropper's confirm is the apply point.
    fun uploadAvatarBitmap(cropped: Bitmap) {
        avatarBusy = true
        error = null
        scope.launch {
            try {
                val png = withContext(Dispatchers.IO) { encodeAvatarPng(cropped) }
                if (local != null) {
                    localAvatar = local.storeAvatar(png)
                } else {
                    val res = withContext(Dispatchers.IO) { Api(store).updateAvatar(normal, png) }
                    val avUrl = res.optString("avatar", "")
                    onAvatarSaved(if (avUrl.isNotBlank()) profile.copy(avatar = avUrl) else profile)
                }
                avatarNote = "Photo saved \u2014 applies immediately, no need to press Save." 

            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error = FriendlyError.of(e, "Could not upload the photo.")
            }
            avatarBusy = false
        }
    }

    fun save() {
        busy = true
        error = null
        scope.launch {
            try {
                if (local != null) {
                    val name = nickname.trim().ifBlank { profile.nickname }
                    local.save(name, currency.trim().ifBlank { profile.defaultCurrency })
                    close { onSaved(profile.copy(nickname = name, defaultCurrency = currency.trim())) }
                    return@launch
                }
                val changes = mutableListOf<Pair<String, Any>>()
                if (nickname.trim() != profile.nickname) changes += "nickname" to nickname.trim()
                if (email.trim() != profile.email) changes += "email" to email.trim()
                if (currency.trim() != profile.defaultCurrency && currency.isNotBlank()) {
                    changes += "defaultCurrency" to currency.trim()
                }
                val changingPw = newPassword.isNotBlank()
                if (changingPw) {
                    changes += "password" to newPassword
                    changes += "oldPassword" to oldPassword
                }
                val res = withContext(Dispatchers.IO) {
                    Api(store).updateProfile(normal, *changes.toTypedArray())
                }
                if (changingPw) {
                    // A password change revokes every token. The server hands
                    // back a fresh sign-in token in the same response — store it
                    // and the app keeps working without asking for the password
                    // again.
                    val newTok = res.optString("newToken", "").trim()
                    if (newTok.isBlank()) {
                        throw IllegalStateException(
                            "Password changed, but the server returned no new sign-in token. Sign in again.",
                        )
                    }
                    if (account != null) {
                        val pid = store.activeProfileId ?: return@launch
                        store.updateAccountToken(pid, account.id, newTok)
                    }
                }
                val updated = res.optJSONObject("user")
                    ?.let { parseUserProfile(it) }
                    ?: profile
                // Close first so the card slides away, then hand the result up —
                // the account editor animates out on save too.
                close { onSaved(updated) }
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error = FriendlyError.of(e, "Could not save the profile.")
            } finally {
                busy = false
            }
        }
    }

    // A Dialog window, not a plain overlay: this section is composed inside
    // Settings' `verticalScroll` column, where a `Box(fillMaxSize)` child gets an
    // unbounded height constraint and collapses. This Compose version's
    // `DialogProperties` has no `dimAmount` parameter, so the system dialog
    // dim stacks on top of the manual `overlayScrim` below — acceptable; the
    // scrim alpha can be tuned later if it reads too dark.
    Dialog(
        onDismissRequest = { dismissOrBack() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        DialogImeResize()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Cap the card so a long form scrolls inside it; short content still
            // wraps its content like the account editor does.
            val cardMax = maxHeight * 0.92f
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrim)
                    .clickable(
                        onClickLabel = "Dismiss",
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { dismissOrBack() },
            )

            AnimatedVisibility(
                visible = visible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navAndImePadding()
                    .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                enter = anchoredGrowEnter(motionAllowed, sheetOrigin),
                exit = anchoredGrowExit(motionAllowed, sheetOrigin),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .anchorBoundsInScreen { sheetBounds = it }
                        .panelAccessibility("Edit profile", panelFocus),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 18.dp,
                ) {
                    Column(Modifier.heightIn(max = cardMax)) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text("Edit profile", style = MaterialTheme.typography.titleLargeEmphasized)
                            Text(
                                if (pickingCurrency) {
                                    "Search by code or name."
                                } else if (local != null) {
                                    "Ledger name, photo and currency."
                                } else {
                                    "Nickname, email and the currency new accounts start in."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(color = ezExtra.cardBorder)

                        if (pickingCurrency) {
                            CurrencyPickerList(
                                selected = currency,
                                query = currencyQuery,
                                onQuery = { currencyQuery = it },
                                onBack = { pickingCurrency = false },
                                onPick = {
                                    currency = it
                                    pickingCurrency = false
                                    currencyQuery = ""
                                },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 22.dp, end = 22.dp, top = 14.dp)
                                    .padding(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // ── avatar ────────────────────────────────────
                                // Centred, with the buttons on their own row:
                                // beside a thumbnail inside a dialog's ~280 dp
                                // "Change photo" and "Remove" had ~90 dp each and
                                // wrapped onto two lines.
                                Column(
                                    Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val editorCached = if (local != null) localAvatar else ProfileCache.entry(normal)?.cachedAvatar?.file
                                    val avatarUrl = if (editorCached != null) null else {
                                        profile.avatar.takeIf { it.isNotBlank() && it.startsWith("http") }
                                            ?.let { attachToken(it, normal) }
                                    }
                                    var avatarAccent by remember(editorCached, avatarUrl) { mutableStateOf<Color?>(null) }
                                    Box(contentAlignment = Alignment.Center) {
                                        // Cookie avatar (0.95.8): same shape as
                                        // the card above, picture inside an
                                        // image-derived outline (0.95.10).
                                        CookieAvatar(
                                            seed = shapeSeed,
                                            modifier = Modifier.size(72.dp),
                                            outlineColor = avatarAccent,
                                        ) {
                                            // Disk copy first when one is stored
                                            // (0.90.30): the editor opens on the
                                            // picture already, no network wait.
                                            if (editorCached != null) {
                                                AsyncImage(
                                                    model = coil3.request.ImageRequest.Builder(context)
                                                        .data(editorCached)
                                                        .memoryCacheKey("${editorCached.absolutePath}:${editorCached.lastModified()}")
                                                        .diskCacheKey("${editorCached.absolutePath}:${editorCached.lastModified()}")
                                                        .build(),
                                                    contentDescription = "Profile avatar",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                    onSuccess = { avatarAccent = accentColorFromImage(it.result.image) },
                                                )
                                            } else if (avatarUrl != null) {
                                                AsyncImage(
                                                    model = avatarUrl,
                                                    contentDescription = "Profile avatar",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                    onSuccess = { avatarAccent = accentColorFromImage(it.result.image) },
                                                )
                                            } else {
                                                Text(
                                                    profile.initial,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                            }
                                        }
                                        if (avatarBusy) {
                                            CircularProgressIndicator(Modifier.size(72.dp), strokeWidth = 2.dp)
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedButton(
                                            onClick = { pickImage.launch("image/*") },
                                            enabled = !avatarBusy && !busy && canEdit,
                                        ) {
                                            val hasPhoto = if (local != null) localAvatar != null else profile.avatar.isNotBlank()
                                            Text(if (!hasPhoto) "Add photo" else "Change photo")
                                        }
                                        if (if (local != null) localAvatar != null else profile.avatar.isNotBlank()) {
                                            TextButton(
                                                onClick = {
                                                    scope.launch {
                                                        avatarBusy = true
                                                        error = null
                                                        avatarNote = null
                                                        try {
                                                            if (local != null) {
                                                                local.removeAvatar()
                                                                localAvatar = null
                                                            } else {
                                                                withContext(Dispatchers.IO) { Api(store).removeAvatar(normal) }
                                                                onAvatarSaved(profile.copy(avatar = ""))
                                                            }
                                                            avatarNote = "Photo removed \u2014 applies immediately, no need to press Save."
                                                        } catch (e: Throwable) {
                                                            if (e is kotlinx.coroutines.CancellationException) throw e
                                                            error = FriendlyError.of(e, "Could not remove the photo.")
                                                        }
                                                        avatarBusy = false
                                                    }
                                                },
                                                enabled = !avatarBusy && !busy && canEdit,
                                            ) {
                                                Text("Remove", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    avatarNote?.let { note ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                SectionHeader("Details")
                                OutlinedTextField(
                                    value = nickname,
                                    onValueChange = { nickname = it },
                                    label = { Text(if (local != null) "Ledger name" else "Nickname") },
                                    singleLine = true,
                                    enabled = canEdit && !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (local == null) {
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text("Email") },
                                        singleLine = true,
                                        enabled = canEdit && !busy,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                // Read-only field + list, the same idiom as the
                                // category picker above. It used to be free text,
                                // so a typo became an unrenderable code: amount
                                // scaling comes from the ISO code and an unknown
                                // one silently fell back to two decimals.
                                Box(Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = currency,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Currency") },
                                        placeholder = { Text("Not set") },
                                        supportingText = if (local != null) {
                                            { Text("Locks after the first transaction.") }
                                        } else null,
                                        singleLine = true,
                                        enabled = canEdit && !busy,
                                        trailingIcon = {
                                            Icon(Icons.Rounded.ExpandMore, contentDescription = null)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Box(
                                        Modifier
                                            .matchParentSize()
                                            .clickable(
                                                onClickLabel = "Choose currency",
                                                role = Role.Button,
                                            ) {
                                                if (canEdit && !busy) {
                                                    if (local != null) {
                                                        // Same lock as before: stored amounts would
                                                        // silently reinterpret once any exist.
                                                        scope.launch {
                                                            if (local.hasTransactions()) {
                                                                error = "Currency locks once transactions exist."
                                                            } else {
                                                                error = null
                                                                currencyQuery = ""
                                                                pickingCurrency = true
                                                            }
                                                        }
                                                    } else {
                                                        currencyQuery = ""
                                                        pickingCurrency = true
                                                    }
                                                }
                                            },
                                    )
                                }

                                if (local == null) {
                                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.6f))
                                    SectionHeader("Password")
                                    // The copy follows the state, because the field
                                    // shown follows the state: the current-password
                                    // box does not exist until a new password is
                                    // typed, and "both fields" over one visible box
                                    // read as a bug.
                                    Text(
                                        if (newPassword.isBlank()) {
                                            "Leave empty to keep your current password. Changing it signs out every " +
                                                "other device; this app stays signed in."
                                        } else {
                                            "Enter your current password to confirm. Other devices get signed out; " +
                                                "this app stays signed in."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    val secretTransform = if (showSecret) VisualTransformation.None else PasswordVisualTransformation()
                                    // KeyboardType.Password on every secret field
                                    // (0.91.5): without it the IME treats the input
                                    // as plain text and echoes the password in its
                                    // suggestion strip / learns it — masking alone
                                    // does not tell the keyboard anything.
                                    OutlinedTextField(
                                        value = newPassword,
                                        onValueChange = { newPassword = it },
                                        label = { Text("New password") },
                                        placeholder = { Text("leave blank to keep") },
                                        visualTransformation = secretTransform,
                                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                                        ),
                                        trailingIcon = {
                                            IconButton(onClick = { showSecret = !showSecret }) {
                                                Icon(
                                                    if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (showSecret) "Hide password" else "Show password",
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        enabled = canEdit && !busy,
                                        // NewPassword (0.91.6): managers offer to
                                        // generate/store a fresh credential here.
                                        modifier = Modifier.semantics { contentType = ContentType.NewPassword }
                                            .fillMaxWidth(),
                                    )
                                    AnimatedVisibility(
                                        visible = newPassword.isNotBlank(),
                                        enter = if (motionAllowed) fadeIn() + expandVertically() else fadeIn(tween(200)),
                                        exit = if (motionAllowed) fadeOut() + shrinkVertically() else fadeOut(tween(200)),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            OutlinedTextField(
                                                value = oldPassword,
                                                onValueChange = { oldPassword = it },
                                                label = { Text("Current password") },
                                                supportingText = { Text("Required to change the password.") },
                                                visualTransformation = secretTransform,
                                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                                                ),
                                                singleLine = true,
                                                enabled = canEdit && !busy,
                                                modifier = Modifier.semantics { contentType = ContentType.Password }
                                                    .fillMaxWidth(),
                                            )
                                        }
                                    }
                                }

                            }

                            // Pinned footer (0.92.15, bughunt #8): error + note +
                            // Cancel/Save live OUTSIDE the scroll column
                            // (QuickAdd 0.90.18 pattern), so they stay reachable
                            // at short heights instead of clipping at the fold.
                            HorizontalDivider(color = ezExtra.cardBorder)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 16.dp)
                                    .navigationBarsPadding(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                error?.let {
                                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                if (!canEdit) {
                                    Text(
                                        "This account has no token any more — sign in again to edit the profile.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                // Same row as the account editor's: Cancel on the
                                // left, the primary action filling the rest.
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    TextButton(onClick = { if (!busy) close() }, enabled = !busy) { Text("Cancel") }
                                    SquishButton(
                                        enabled = !busy && !avatarBusy && canEdit && dirty,
                                        modifier = Modifier.weight(1f),
                                        onClick = { save() },
                                    ) {
                                        if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                        else Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    cropSource?.let { bmp ->
        AvatarCropDialog(
            bitmap = bmp,
            onCancel = { cropSource = null },
            onConfirm = { cropped ->
                cropSource = null
                uploadAvatarBitmap(cropped)
            },
        )
    }
}

/**
 * The currency codes ezBookkeeping itself accepts, mirrored from upstream:
 * `src/consts/currency.ts` (`ALL_CURRENCIES`, compiled from the SIX ISO 4217
 * list-one + Unicode CLDR supplemental data) and the server validator's
 * `AllCurrencyNames` (`pkg/validators/currency.go`). There is no server
 * currency endpoint (probed on a live 2.2.0 server: `/api/v1/currencies.json`,
 * `/currencies/list.json`, `/currency/list.json` all 404), so the app
 * embeds the same list instead of `java.util.Currency`'s — Java also
 * returns obsolete redenominations (ZWN/ZWR/BYR…) and funds codes
 * (USN/USS, XAU…) that ezBookkeeping neither offers nor accepts. Refresh
 * this set when upstream's list changes. Display names still come from
 * Java for the surviving codes.
 */
private val UPSTREAM_CURRENCY_CODES: Set<String> = setOf(
    "AED", "AFN", "ALL", "AMD", "ANG", "AOA", "ARS", "AUD",
    "AWG", "AZN", "BAM", "BBD", "BDT", "BGN", "BHD", "BIF",
    "BMD", "BND", "BOB", "BRL", "BSD", "BTN", "BWP", "BYN",
    "BZD", "CAD", "CDF", "CHF", "CLP", "CNY", "COP", "CRC",
    "CUC", "CUP", "CVE", "CZK", "DJF", "DKK", "DOP", "DZD",
    "EGP", "ERN", "ETB", "EUR", "FJD", "FKP", "GBP", "GEL",
    "GHS", "GIP", "GMD", "GNF", "GTQ", "GYD", "HKD", "HNL",
    "HTG", "HUF", "IDR", "ILS", "INR", "IQD", "IRR", "ISK",
    "JMD", "JOD", "JPY", "KES", "KGS", "KHR", "KMF", "KPW",
    "KRW", "KWD", "KYD", "KZT", "LAK", "LBP", "LKR", "LRD",
    "LSL", "LYD", "MAD", "MDL", "MGA", "MKD", "MMK", "MNT",
    "MOP", "MRU", "MUR", "MVR", "MWK", "MXN", "MYR", "MZN",
    "NAD", "NGN", "NIO", "NOK", "NPR", "NZD", "OMR", "PAB",
    "PEN", "PGK", "PHP", "PKR", "PLN", "PYG", "QAR", "RON",
    "RSD", "RUB", "RWF", "SAR", "SBD", "SCR", "SDG", "SEK",
    "SGD", "SHP", "SLE", "SOS", "SRD", "SSP", "STN", "SVC",
    "SYP", "SZL", "THB", "TJS", "TMT", "TND", "TOP", "TRY",
    "TTD", "TWD", "TZS", "UAH", "UGX", "USD", "UYU", "UZS",
    "VED", "VES", "VND", "VUV", "WST", "XAF", "XCD", "XCG",
    "XOF", "XPF", "XSU", "YER", "ZAR", "ZMW", "ZWG", "ZWL",
)

/**
 * The currency list (code to display name), shared with the setup wizard's
 * local-ledger page so both pickers offer exactly the same currencies.
 */
internal fun currencyOptions(): List<Pair<String, String>> = runCatching {
    java.util.Currency.getAvailableCurrencies()
        .map { c ->
            c.currencyCode to runCatching { c.getDisplayName(java.util.Locale.ENGLISH) }
                .getOrDefault(c.currencyCode)
        }
        .filter { it.first in UPSTREAM_CURRENCY_CODES }
        .sortedBy { it.second }
}.getOrElse { emptyList() }

@Composable
internal fun CurrencyPickerList(
    selected: String,
    query: String,
    onQuery: (String) -> Unit,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val all = remember { currencyOptions() }
    val filtered = remember(query, all) {
        val q = query.trim().lowercase(java.util.Locale.ROOT)
        if (q.isBlank()) all
        else all.filter {
            it.first.lowercase(java.util.Locale.ROOT).contains(q) ||
                it.second.lowercase(java.util.Locale.ROOT).contains(q)
        }
    }
    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            label = { Text("Search currencies") },
            placeholder = { Text("EGP, pound, euro…") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 8.dp),
        )
        if (filtered.isEmpty()) {
            Text(
                "No currency matches “${query.trim()}”.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
            )
        } else {
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(filtered, key = { it.first }) { (code, name) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(code) }
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            code,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            modifier = Modifier.width(52.dp),
                        )
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (code == selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Current currency",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                }
            }
        }
        // The picker needs its own way out; Cancel/Back live in the form below,
        // which is not composed while the list is up.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("Back") }
        }
    }
}

/** Decodes [uri] and re-encodes it as a PNG no larger than [maxSide]. */
/** EXIF rotation matrix for avatar decode (same table as QuickAdd's compressPicture). */
private fun avatarExifMatrix(orientation: Int): android.graphics.Matrix? {
    val m = android.graphics.Matrix()
    return when (orientation) {
        2 -> m.apply { postScale(-1f, 1f) }
        3 -> m.apply { postRotate(180f) }
        4 -> m.apply { postScale(1f, -1f) }
        5 -> m.apply { postScale(-1f, 1f); postRotate(270f) }
        6 -> m.apply { postRotate(90f) }
        7 -> m.apply { postScale(-1f, 1f); postRotate(90f) }
        8 -> m.apply { postRotate(270f) }
        else -> null
    }
}

/**
 * Decode a picked photo for the cropper: EXIF-upright (the old
 * downscalePng ignored orientation, so rotated phone photos uploaded
 * sideways), long edge sampled to ≤1600px so crop maths stays cheap.
 */
internal fun decodeAvatarSource(context: Context, uri: Uri): Bitmap {
    val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("Could not read the selected image.")
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
    var sample = 1
    val largest = maxOf(opts.outWidth, opts.outHeight)
    while (largest / (sample * 2) >= 1600) sample *= 2
    val decoded = BitmapFactory.decodeByteArray(
        raw, 0, raw.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
    ) ?: throw IllegalStateException("The selected file is not an image the app can read.")
    val orientation = runCatching {
        androidx.exifinterface.media.ExifInterface(java.io.ByteArrayInputStream(raw))
            .getAttributeInt(
                androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL,
            )
    }.getOrDefault(androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL)
    val matrix = avatarExifMatrix(orientation)
    return if (matrix != null) {
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        rotated
    } else {
        decoded
    }
}

/** Encode the cropped square for upload: ≤512px PNG under the 1 MB ceiling. */
internal fun encodeAvatarPng(src: Bitmap): ByteArray {
    val dst = if (maxOf(src.width, src.height) > 512) {
        val scale = 512f / maxOf(src.width, src.height)
        Bitmap.createScaledBitmap(
            src,
            (src.width * scale).toInt().coerceAtLeast(1),
            (src.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        src
    }
    val out = java.io.ByteArrayOutputStream()
    dst.compress(Bitmap.CompressFormat.PNG, 100, out)
    if (out.size() > 1_048_576) {
        throw IllegalStateException("The encoded photo is over 1 MB — pick a smaller one.")
    }
    return out.toByteArray()
}

/**
 * Square avatar cropper (0.92.36, bughunt #14): Android has no built-in
 * crop API (the legacy ACTION_CROP intent is OEM-dependent and mostly
 * gone), so this is a small dedicated surface — drag to position, pinch
 * to zoom, confirm applies. One gesture handler owns the viewport; the
 * crop rect is the inverse of the draw transform at confirm time.
 */
@Composable
internal fun AvatarCropDialog(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
    anchor: Rect? = null,
) {
    var transform by remember(bitmap) { mutableStateOf(AvatarCropTransform()) }
    val image = remember(bitmap) { bitmap.asImageBitmap() }

    fun resizeViewport(viewportPx: Int) {
        transform = resizeAvatarCropTransform(
            bitmap.width,
            bitmap.height,
            transform,
            viewportPx,
        )
    }

    fun applyGesture(centroid: Offset, pan: Offset, zoom: Float) {
        val viewport = transform.viewportPx.toFloat()
        val currentScale = transform.scale
        if (viewport <= 0f || currentScale <= 0f) return
        val cover = maxOf(viewport / bitmap.width, viewport / bitmap.height)
        val newScale = (currentScale * zoom).coerceIn(cover, cover * 5f)
        val ratio = newScale / currentScale
        val minX = viewport - bitmap.width * newScale
        val minY = viewport - bitmap.height * newScale
        transform = transform.copy(
            scale = newScale,
            offsetX = (centroid.x - (centroid.x - transform.offsetX) * ratio + pan.x)
                .coerceIn(minX, 0f),
            offsetY = (centroid.y - (centroid.y - transform.offsetY) * ratio + pan.y)
                .coerceIn(minY, 0f),
        )
    }

    val viewportPx = transform.viewportPx
    val scale = transform.scale
    val titleFocus = remember { FocusRequester() }
    AnchoredDialog(
        onDismissRequest = onCancel,
        anchor = anchor,
        fallbackOrigin = TransformOrigin(0.5f, 0.5f),
    ) { close ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { titleFocus.requestFocus() }
        }
        val titleModifier = Modifier
            .focusRequester(titleFocus)
            .semantics { heading() }
            .focusable()
        val cancelNow: () -> Unit = { close { onCancel() } }
        val confirmNow: () -> Unit = {
            val v = viewportPx.toFloat()
            val side = (v / scale).toInt()
                .coerceAtMost(minOf(bitmap.width, bitmap.height))
            val left = (-transform.offsetX / scale).toInt()
                .coerceIn(0, bitmap.width - side)
            val top = (-transform.offsetY / scale).toInt()
                .coerceIn(0, bitmap.height - side)
            val cropped = Bitmap.createBitmap(bitmap, left, top, side, side)
            close { onConfirm(cropped) }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.94f)),
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                val landscape = maxWidth > maxHeight
                val viewportSide = if (landscape) {
                    minOf(maxHeight - 48.dp, maxWidth * 0.62f)
                } else {
                    minOf(maxWidth - 40.dp, maxHeight - 150.dp)
                }.coerceAtLeast(160.dp)

                if (landscape) {
                    Row(
                        Modifier.align(Alignment.Center).padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        AvatarCropViewport(
                            bitmap = bitmap,
                            image = image,
                            transform = transform,
                            modifier = Modifier.size(viewportSide),
                            onViewportSizeChanged = ::resizeViewport,
                            onTransformGesture = ::applyGesture,
                        )
                        CropControls(
                            enabled = scale > 0f && viewportPx > 0,
                            onCancel = cancelNow,
                            onConfirm = confirmNow,
                            titleModifier = titleModifier,
                        )
                    }
                } else {
                    Column(
                        Modifier.align(Alignment.Center).padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Crop photo",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = titleModifier,
                        )
                        AvatarCropViewport(
                            bitmap = bitmap,
                            image = image,
                            transform = transform,
                            modifier = Modifier.size(viewportSide),
                            onViewportSizeChanged = ::resizeViewport,
                            onTransformGesture = ::applyGesture,
                        )
                        CropInstructions()
                        CropActions(
                            enabled = scale > 0f && viewportPx > 0,
                            onCancel = cancelNow,
                            onConfirm = confirmNow,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarCropViewport(
    bitmap: Bitmap,
    image: androidx.compose.ui.graphics.ImageBitmap,
    transform: AvatarCropTransform,
    modifier: Modifier,
    onViewportSizeChanged: (Int) -> Unit,
    onTransformGesture: (Offset, Offset, Float) -> Unit,
) {
    val currentOnTransformGesture by rememberUpdatedState(onTransformGesture)
    Box(
        modifier
            .onSizeChanged { onViewportSizeChanged(it.width) }
            .pointerInput(bitmap) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    currentOnTransformGesture(centroid, pan, zoom)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val v = size.width
            if (transform.scale > 0f) {
                drawImage(
                    image,
                    dstOffset = IntOffset(
                        transform.offsetX.roundToInt(),
                        transform.offsetY.roundToInt(),
                    ),
                    dstSize = IntSize(
                        (bitmap.width * transform.scale).roundToInt(),
                        (bitmap.height * transform.scale).roundToInt(),
                    ),
                )
            }
            drawRoundRect(
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                topLeft = Offset.Zero,
                size = Size(v, v),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
            for (f in listOf(1f / 3f, 2f / 3f)) {
                drawLine(
                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.28f),
                    Offset(v * f, 0f),
                    Offset(v * f, v),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.28f),
                    Offset(0f, v * f),
                    Offset(v, v * f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }
}

@Composable
private fun CropControls(
    enabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    titleModifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Crop photo",
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = androidx.compose.ui.graphics.Color.White,
            modifier = titleModifier,
        )
        CropInstructions()
        CropActions(enabled, onCancel, onConfirm)
    }
}

@Composable
private fun CropInstructions() {
    Text(
        "Drag to position · Pinch to zoom",
        style = MaterialTheme.typography.bodySmall,
        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f),
    )
}

@Composable
private fun CropActions(
    enabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onCancel) {
            Text("Cancel", color = androidx.compose.ui.graphics.Color.White)
        }
        SquishButton(enabled = enabled, onClick = onConfirm) {
            Text("Use photo")
        }
    }
}

/** Small single-field dialog used for renaming servers and accounts. */
@Composable
private fun PromptDialog(
    title: String,
    label: String,
    initial: String,
    supporting: String? = null,
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val biv6 = remember { BringIntoViewRequester() }
                val bivScope6 = rememberCoroutineScope()
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv6)
                    .onFocusChanged { if (it.isFocused) bivScope6.launch {
                kotlinx.coroutines.delay(300)
                biv6.bringIntoView()
            } }
                )
                supporting?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            SquishButton(
                enabled = value.isNotBlank(),
                onClick = { onConfirm(value.trim()) },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/**
 * Shared add dialog for a server or an account. Validation runs against the
 * server before anything is written, so a bad URL or password never becomes a
 * saved profile.
 *
 * One sign-in method: username + password (optional 2FA). The password is used
 * once and never stored; what is kept is the type-1 sign-in token the server
 * returns, which since 0.21 is the only token an account has. The old "paste
 * an API token" mode is gone — those tokens expired for good after ~395 days
 * and could never renew themselves.
 */
@Composable
private fun ConnectionDialog(
    title: String,
    initialUrl: String,
    initialName: String,
    initialLabel: String,
    hideNameAndUrl: Boolean = false,
    anchor: Rect? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        url: String,
        label: String,
        username: String,
        password: String,
        /** Asked when the password sign-in reports `need2FA`. Resumes with the
         *  code (6-digit TOTP or 11-char recovery code), or null to abort. */
        ask2fa: suspend (String?) -> String?,
        /** Aborts the whole save and closes the dialog (used when 2FA is cancelled). */
        cancel: () -> Unit,
        done: () -> Unit,
        fail: (String) -> Unit,
    ) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var url by remember { mutableStateOf(initialUrl) }
    var label by remember { mutableStateOf(initialLabel) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Discard warning (0.91.7): same P3 pattern as QuickAdd — a filled form
    // must not vanish on Back/scrim/Cancel without asking. Dirty = any field
    // differs from how the dialog opened (username/password start blank).
    var discardConfirmOpen by remember { mutableStateOf(false) }
    val dirty = name != initialName || url != initialUrl || label != initialLabel ||
        username.isNotBlank() || password.isNotBlank()

    // ── 2FA continuation stage ───────────────────────────────────────────────
    // Non-null while the password flow is suspended waiting for a code; the
    // dialog flips to a verify field and the primary button completes it.
    var pending2fa by remember { mutableStateOf<CompletableDeferred<String?>?>(null) }
    var twoFACode by remember { mutableStateOf("") }
    val awaiting2fa = pending2fa != null

    // ── the same entrance/exit every other sheet in the app uses ─────────────
    // Own animated scrim + spring slide, mirroring ProfileEditSheet above:
    // every exit route below goes through dismissNow() so the card slides
    // away (230 ms) before the parent removes it, instead of vanishing.
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val motionAllowed = rememberMotionAllowed()
    val sheetOrigin = transformOriginFromAnchor(anchor, sheetBounds)

    LaunchedEffect(Unit) { visible = true }

    fun dismissNow() {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            onDismiss()
        }
    }

    /** The AlertDialog `onDismissRequest` logic, verbatim: a pending 2FA
     *  completes with null (the resumed flow then closes via cancel2fa),
     *  a busy save ignores dismiss, a dirty form asks first. */
    fun requestDismiss() {
        if (closing) return
        val d = pending2fa
        when {
            d != null -> d.complete(null)
            busy -> Unit // mid-flight: ignore, as before
            dirty -> discardConfirmOpen = true
            else -> dismissNow()
        }
    }

    val ask2fa: suspend (String?) -> String? = { retryMessage ->
        val d = CompletableDeferred<String?>()
        twoFACode = ""
        error = retryMessage
        pending2fa = d
        val code = d.await()
        pending2fa = null
        code
    }
    val cancel2fa: () -> Unit = {
        pending2fa = null
        busy = false
        dismissNow()
    }

    // Disabled while the discard confirm is up: that window owns Back then,
    // and this handler must not immediately reopen it.
    BackHandler(enabled = !discardConfirmOpen) { requestDismiss() }

    if (discardConfirmOpen) {
        AlertDialog(
            onDismissRequest = { discardConfirmOpen = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Discard them?") },
            confirmButton = {
                TextButton(onClick = { discardConfirmOpen = false; dismissNow() }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { discardConfirmOpen = false }) { Text("Keep editing") }
            },
        )
    }

    // A Dialog window, not a plain overlay: this section is composed inside
    // Settings' `verticalScroll` column, where a `Box(fillMaxSize)` child gets an
    // unbounded height constraint and collapses. This Compose version's
    // `DialogProperties` has no `dimAmount` parameter, so the system dialog
    // dim stacks on top of the manual `overlayScrim` below — acceptable; the
    // scrim alpha can be tuned later if it reads too dark. (Same accepted
    // limitation as ProfileEditSheet, which this scaffold mirrors.)
    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        DialogImeResize()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Cap the card so a long form scrolls inside it; short content still
            // wraps its content like the account editor does.
            val cardMax = maxHeight * 0.92f
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrim)
                    .clickable(
                        onClickLabel = "Dismiss",
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { requestDismiss() },
            )

            AnimatedVisibility(
                visible = visible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navAndImePadding()
                    .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                enter = anchoredGrowEnter(motionAllowed, sheetOrigin),
                exit = anchoredGrowExit(motionAllowed, sheetOrigin),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .anchorBoundsInScreen { sheetBounds = it }
                        .panelAccessibility(if (awaiting2fa) "Two-factor authentication" else title, panelFocus),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 18.dp,
                ) {
                    Column(Modifier.heightIn(max = cardMax)) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                        ) {
                            Text(
                                if (awaiting2fa) "Two-factor authentication" else title,
                                style = MaterialTheme.typography.titleLargeEmphasized,
                            )
                        }
                        HorizontalDivider(color = ezExtra.cardBorder)

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(start = 22.dp, end = 22.dp, top = 14.dp)
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (awaiting2fa) {
                                val biv7 = remember { BringIntoViewRequester() }
                                val bivScope7 = rememberCoroutineScope()
                                OutlinedTextField(
                                    value = twoFACode,
                                    onValueChange = { twoFACode = it.filter { ch -> !ch.isWhitespace() } },
                                    label = { Text(if (twoFACode.length > 6) "Recovery code" else "Authenticator code") },
                                    supportingText = {
                                        Text(
                                            if (twoFACode.length > 6) "11-character recovery code"
                                            else "6-digit code from your authenticator app — a recovery code also works",
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv7)
                                    .onFocusChanged { if (it.isFocused) bivScope7.launch {
                            kotlinx.coroutines.delay(300)
                            biv7.bringIntoView()
                        } }
                                )
                                Text(
                                    error ?: "The server asked for a second factor. Enter the code to finish signing in.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (error == null) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.error,
                                )
                            } else {
                                if (!hideNameAndUrl) {
                                    val biv8 = remember { BringIntoViewRequester() }
                                    val bivScope8 = rememberCoroutineScope()
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text("Server name (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv8)
                                        .onFocusChanged { if (it.isFocused) bivScope8.launch {
                            kotlinx.coroutines.delay(300)
                            biv8.bringIntoView()
                        } }
                                    )
                                    val biv9 = remember { BringIntoViewRequester() }
                                    val bivScope9 = rememberCoroutineScope()
                                    OutlinedTextField(
                                        value = url,
                                        onValueChange = { url = it },
                                        label = { Text("Server URL") },
                                        placeholder = { Text("https://your.ezbookkeeping.server") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv9)
                                        .onFocusChanged { if (it.isFocused) bivScope9.launch {
                            kotlinx.coroutines.delay(300)
                            biv9.bringIntoView()
                        } }
                                    )
                                } else {
                                    Text(
                                        url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                val biv10 = remember { BringIntoViewRequester() }
                                val bivScope10 = rememberCoroutineScope()
                                OutlinedTextField(
                                    value = label,
                                    onValueChange = { label = it },
                                    label = { Text("Account label") },
                                    placeholder = { Text(if (username.isNotBlank()) username.trim() else "named from your profile") },
                                    supportingText = { Text("Optional — leave empty to use your profile name.") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv10)
                                    .onFocusChanged { if (it.isFocused) bivScope10.launch {
                            kotlinx.coroutines.delay(300)
                            biv10.bringIntoView()
                        } }
                                )
                                val biv11 = remember { BringIntoViewRequester() }
                                val bivScope11 = rememberCoroutineScope()
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text("Username") },
                                    singleLine = true,
                                    modifier = Modifier.semantics { contentType = ContentType.Username }
                                        .fillMaxWidth().bringIntoViewRequester(biv11)
                                    .onFocusChanged { if (it.isFocused) bivScope11.launch {
                            kotlinx.coroutines.delay(300)
                            biv11.bringIntoView()
                        } }
                                )
                                val biv12 = remember { BringIntoViewRequester() }
                                val bivScope12 = rememberCoroutineScope()
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text("Password") },
                                    // Masked unless the toggle says otherwise — the button
                                    // only flips `showSecret`, so the transform has to read
                                    // it (a hardcoded PasswordVisualTransformation here is
                                    // what made the toggle look dead).
                                    visualTransformation = if (showSecret) VisualTransformation.None
                                        else PasswordVisualTransformation(),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                                    ),
                                    trailingIcon = {
                                        IconButton(onClick = { showSecret = !showSecret }) {
                                            Icon(
                                                if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showSecret) "Hide password" else "Show password",
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.semantics { contentType = ContentType.Password }
                                        .fillMaxWidth().bringIntoViewRequester(biv12)
                                    .onFocusChanged { if (it.isFocused) bivScope12.launch {
                            kotlinx.coroutines.delay(300)
                            biv12.bringIntoView()
                        } }
                                )
                                error?.let {
                                    // A failed connect must not sit below the fold (bug-hunt
                                    // F14): bring the message into view as soon as it appears.
                                    val errBiv = remember { BringIntoViewRequester() }
                                    LaunchedEffect(it) { errBiv.bringIntoView() }
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.bringIntoViewRequester(errBiv),
                                    )
                                }
                            }
                        }

                        // Pinned footer, outside the scroll column (the
                        // ProfileEditSheet pattern): Cancel on the left, the
                        // primary action filling the rest. The callbacks and
                        // enabled rules are the old AlertDialog slots', with
                        // `!closing` added so the 230 ms exit slide cannot
                        // re-submit.
                        HorizontalDivider(color = ezExtra.cardBorder)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 16.dp)
                                .navigationBarsPadding(),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TextButton(
                                    onClick = { requestDismiss() },
                                ) { Text(if (awaiting2fa) "Cancel sign-in" else "Cancel") }

                                if (awaiting2fa) {
                                    SquishButton(
                                        enabled = !closing &&
                                            twoFACode.trim().let { it.length == 6 || it.length == 11 },
                                        onClick = { pending2fa?.complete(twoFACode.trim()) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Verify")
                                    }
                                } else {
                                    SquishButton(
                                        enabled = !busy && !closing && (hideNameAndUrl || url.isNotBlank()) &&
                                            username.isNotBlank() && password.isNotBlank(),
                                        onClick = {
                                            busy = true
                                            error = null
                                            onSave(
                                                name,
                                                url,
                                                label,
                                                username.trim(),
                                                password,
                                                ask2fa,
                                                cancel2fa,
                                                { busy = false; dismissNow() },
                                                { message -> busy = false; pending2fa = null; error = message },
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                        else Text("Connect")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


/**
 * Completes a password sign-in that may require a second factor.
 *
 * 🔴 **A pre-auth token is single-use.** It is consumed by the first
 * `/api/2fa/authorize.json` call — including a *failed* one — so re-sending it
 * with a corrected code returns `401 passcode is invalid` no matter how right
 * the code is. That made a mistyped 6-digit code unrecoverable inside the
 * dialog: every retry was rejected until the whole dialog was reopened.
 *
 * So each attempt starts from a **fresh** password sign-in, which mints a new
 * pre-auth token. Costs one extra request per retry and is the only way a retry
 * can succeed.
 *
 * @param ask2fa suspends for the code; returns null to abort.
 * @return the finished sign-in `result` object, or null when the user backs out.
 */
internal suspend fun signInWith2FARetry(
    serverUrl: String,
    loginName: String,
    password: String,
    ask2fa: suspend (String?) -> String?,
): org.json.JSONObject? {
    var pending = Api.authorizeLogin(serverUrl, loginName, password)
    if (!pending.optBoolean("need2FA", false)) return pending
    var retryMessage: String? = null

    while (true) {
        val preToken = pending.optString("token", "").trim()
        if (preToken.isBlank()) throw IllegalStateException("Sign-in did not return a token.")
        val code = ask2fa(retryMessage) ?: return null
        retryMessage = null
        try {
            return if (code.length > 6) {
                Api.authorizeByRecoveryCode(serverUrl, preToken, code)
            } else {
                Api.authorize2FA(serverUrl, preToken, code)
            }
        } catch (e: Throwable) {
            // The pre-auth token is spent by this failed attempt, so a retry
            // with the same one would 401 forever. Start over from the
            // password to mint a fresh one.
            io.github.osamaxz0.ezbooknative.core.ProfileProbe.decision(
                "2fa retry",
                "attempt failed (${e.message}) -> re-authenticating for a fresh pre-auth token",
            )
            pending = try {
                Api.authorizeLogin(serverUrl, loginName, password)
            } catch (renewError: Throwable) {
                throw IllegalStateException(
                    twoFactorRetryMessage(code, e, challengeRenewed = false),
                    renewError,
                )
            }
            if (!pending.optBoolean("need2FA", false)) return pending
            retryMessage = twoFactorRetryMessage(code, e, challengeRenewed = true)
        }
    }
}
