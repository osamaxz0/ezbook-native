package io.github.osamaxz0.ezbooknative.ui.manage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import io.github.osamaxz0.ezbooknative.ui.icons.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.core.ICON_TYPE_USER_CUSTOM
import io.github.osamaxz0.ezbooknative.core.idLong
import io.github.osamaxz0.ezbooknative.data.Api
import io.github.osamaxz0.ezbooknative.data.LedgerMirror
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.EmptyState
import io.github.osamaxz0.ezbooknative.ui.components.overlayScrim
import io.github.osamaxz0.ezbooknative.ui.components.rememberOverlayBlur
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import io.github.osamaxz0.ezbooknative.ui.components.parseServerColor
import io.github.osamaxz0.ezbooknative.ui.icons.CATEGORY_ICONS
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowEnter
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowExit
import io.github.osamaxz0.ezbooknative.ui.theme.transformOriginFromAnchor
import io.github.osamaxz0.ezbooknative.ui.components.AnchoredDialog
import io.github.osamaxz0.ezbooknative.ui.components.anchorBoundsInScreen
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton
import androidx.compose.runtime.withFrameNanos

/** Transaction-category type codes (upstream: 1 income, 2 expense, 3 transfer). */
private const val CAT_TYPE_INCOME = 1
private const val CAT_TYPE_EXPENSE = 2
private const val CAT_TYPE_TRANSFER = 3

/** Upstream default category icon (src/consts/icon.ts DEFAULT_CATEGORY_ICON_ID). */
private const val CATEGORY_DEFAULT_ICON = "1"

private val CATEGORY_TYPE_NAMES = mapOf(
    CAT_TYPE_INCOME to "Income",
    CAT_TYPE_EXPENSE to "Expense",
    CAT_TYPE_TRANSFER to "Transfer",
)

/** The exact palette the web editor offers (upstream src/consts/color.ts); 6-char hex, no #. */
private val SWATCH_HEXES = listOf(
    "000000", "8e8e93", "ff3b30", "ff2d55", "ff6b22", "ff9500",
    "ffcc00", "cddc39", "009688", "4cd964", "5ac8fa", "2196f3",
    "673ab7", "9c27b0",
)

/**
 * Turns the upstream category errors (pkg/api/transaction_categories.go) into
 * sentences instead of raw "API 400 not allow to change …" strings.
 */
private fun friendlyCatError(t: Throwable, local: Boolean = false): String {
    // Offline edits say so plainly (deadline batch): the transport text
    // ("Can't connect to the server…") reads like a server fault. A local
    // (serverless) scope is always "online" to itself — never tell it to
    // reconnect.
    if (!local && !NetState.validated) return "You're offline \u2014 reconnect to save category changes."
    // A dead connection is not a category rule; say that instead of echoing the
    // transport text.
    if (FriendlyError.isNetwork(t)) return FriendlyError.of(t)
    val raw = t.message ?: return "Something went wrong."
    val msg = raw.replace(Regex("^API \\d+\\s*"), "")
    return when {
        msg.contains("not allow to change primary", ignoreCase = true) ->
            "The server can't turn a primary category into a sub-category."
        msg.contains("not allow to change secondary", ignoreCase = true) ->
            "The server can't turn a sub-category into a primary category."
        msg.contains("different type", ignoreCase = true) ->
            "A sub-category can only move to a primary of the same type (income / expense / transfer)."
        msg.contains("parent transaction category not found", ignoreCase = true) ->
            "That parent category no longer exists. Pick another one."
        msg.contains("cannot add to secondary", ignoreCase = true) ->
            "Only primary categories can hold sub-categories."
        msg.contains("nothing will be updated", ignoreCase = true) ->
            "Nothing changed, so the server had nothing to save."
        msg.contains("name required", ignoreCase = true) -> "Give the category a name."
        else -> msg
    }
}

/**
 * Ids are parsed by `core.JsonIds.idLong` (imported below): the upstream API
 * serialises every id as a JSON *string*, and Android's `optLong` parses a
 * string through `Double.parseDouble`, which rounds 19-digit snowflakes into
 * 512-wide buckets. That collapsed every category onto one id, so every edit
 * addressed the wrong row (→ "can't turn a primary into a sub-category" on
 * save) and the parent picker always resolved to the first category.
 */

data class CatRow(
    val id: Long,
    val name: String,
    val type: Int,
    val parentId: Long,
    val color: String?,
    val icon: String,
    val iconType: Int = 0,
    val iconUrl: String? = null,
    val comment: String,
    val hidden: Boolean,
    val displayOrder: Int = 0,
    val subs: List<CatRow>,
)

data class TagRow(
    val id: Long,
    val name: String,
    val groupId: Long,
    val hidden: Boolean,
)

/** Everything the Manage dialog renders, loaded as one unit. */
internal data class ManageData(
    val income: List<CatRow>,
    val expense: List<CatRow>,
    val transfer: List<CatRow>,
    val tags: List<TagRow>,
    /**
     * Sections ("income"/"expense"/"transfer"/"tags") with NO data source at
     * load time (network failed and nothing on disk to fall back to, 0.94.6).
     * Those tabs show a per-section Couldn't-load EmptyState instead of one
     * dialog-wide error nuking the sections that DID load.
     */
    val failedSections: Set<String> = emptySet(),
)

/**
 * Process-lived snapshot of the Manage lists, keyed by Api.cacheKey (connection
 * + token). Populated when the dialog first opens and kept stale-while-reval-
 * idate: later opens render instantly from here while a fresh load runs behind
 * them. Invalidated on every mutation by the dialog itself, so a stale entry
 * never lives longer than one open-close cycle.
 */
internal object CategoryCache {
    private val entries = HashMap<String, ManageData>()

    fun get(key: String): ManageData? = synchronized(entries) { entries[key] }

    fun put(key: String, data: ManageData) = synchronized(entries) { entries[key] = data }

    /**
     * Disk seed (deadline batch): raw per-type result JSON + tags array in
     * mirror meta — the rich tree Manage needs, which the flattened
     * picker cache (cats_*) cannot reconstruct. All four keys must be
     * present; missing sections seed empty + failed (below) and the dialog\n     * shows per-section states instead of one all-or-nothing error.\n     */
    fun loadFromDisk(api: Api, mirror: LedgerMirror?, scopeKey: String?): ManageData? {
        if (mirror == null || scopeKey == null) return null
        val income = diskCats(api, mirror, scopeKey, CAT_TYPE_INCOME)
        val expense = diskCats(api, mirror, scopeKey, CAT_TYPE_EXPENSE)
        val transfer = diskCats(api, mirror, scopeKey, CAT_TYPE_TRANSFER)
        val tags = diskTags(api, mirror, scopeKey)
        val failed = buildSet {
            if (income == null) add("income")
            if (expense == null) add("expense")
            if (transfer == null) add("transfer")
            if (tags == null) add("tags")
        }
        // Partial seed (0.94.6): one missing section no longer bricks the
        // whole offline open \u2014 present sections paint, missing ones mark
        // failed and get their own Couldn't-load state. Only a total miss
        // (nothing ever fetched) seeds nothing.
        if (failed.size == 4) return null
        return ManageData(
            income.orEmpty(), expense.orEmpty(), transfer.orEmpty(), tags.orEmpty(),
            failedSections = failed,
        )
    }

    private fun diskCats(api: Api, mirror: LedgerMirror, scopeKey: String, type: Int): List<CatRow>? =
        runCatching {
            val raw = mirror.getMeta(scopeKey, "cats_manage_$type") ?: return@runCatching null
            val root = JSONObject(raw)
            val arr = root.optJSONArray(type.toString()) ?: return@runCatching null
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { parseCatRow(it, type, api) }
            }
        }.getOrNull() ?: reconstructCats(mirror, scopeKey, type)

    /** Flat picker-cache row (mirror meta "cats_<type>", LedgerRepo.cats_ pattern). */
    internal data class FlatCatItem(
        val id: Long,
        val name: String,
        val parent: String?,
        val color: String?,
        val iconId: String?,
        val iconType: Int,
    )

    /**
     * Rebuild the Manage tree from the flattened picker cache (0.94.6): the
     * cats_* list parents subs by NAME, so primaries are the parent-less rows
     * and subs hang off the same-named primary (orphans become primaries).
     * Lossy by construction (no comment/hidden/displayOrder/custom icon URL
     * in the flat cache) \u2014 a seed only; the online refresh replaces it whole.
     */
    internal fun catTreeFromFlat(items: List<FlatCatItem>, type: Int): List<CatRow> {
        fun row(item: FlatCatItem, parentId: Long, order: Int, subs: List<CatRow> = emptyList()) =
            CatRow(
                id = item.id, name = item.name, type = type, parentId = parentId,
                color = item.color, icon = item.iconId.orEmpty(), iconType = item.iconType,
                iconUrl = null, comment = "", hidden = false, displayOrder = order, subs = subs,
            )
        val primaries = items.filter { it.parent.isNullOrBlank() }
        val primaryNames = primaries.mapTo(HashSet()) { it.name }
        val orphans = items.filter { !it.parent.isNullOrBlank() && it.parent !in primaryNames }
        return (primaries + orphans).mapIndexed { pi, p ->
            val subs = items.filter { it.parent == p.name && p.name in primaryNames }
                .mapIndexed { si, s -> row(s, p.id, si) }
            row(p, 0, pi, subs)
        }
    }

    /**
     * Mirror-meta key of the flattened picker cache for a **server** category
     * type (1 income / 2 expense / 3 transfer). That cache is keyed by
     * *transaction* type (2 income / 3 expense / 4 transfer), so reading
     * `cats_<serverType>` directly shifts every tab by one: Income found
     * nothing, Expense showed the Income list, Transfer showed Expense.
     */
    internal fun flatMetaKey(serverType: Int): String =
        "cats_${LedgerRepo.txTypeForServerCatType(serverType)}"

    private fun reconstructCats(mirror: LedgerMirror, scopeKey: String, type: Int): List<CatRow>? =
        runCatching {
            val raw = mirror.getMeta(scopeKey, flatMetaKey(type)) ?: return@runCatching null
            val arr = JSONArray(raw)
            val items = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FlatCatItem(
                    id = o.optLong("id"), name = o.optString("name"),
                    parent = o.optString("parent").ifBlank { null },
                    color = o.optString("color").ifBlank { null },
                    iconId = o.optString("iconId").ifBlank { null },
                    iconType = o.optInt("iconType", 0),
                )
            }
            catTreeFromFlat(items, type)
        }.getOrNull()

    private fun diskTags(api: Api, mirror: LedgerMirror, scopeKey: String): List<TagRow>? =
        runCatching {
            val raw = mirror.getMeta(scopeKey, "tags_manage") ?: return@runCatching null
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                TagRow(
                    id = o.idLong("id"),
                    name = o.optString("name", ""),
                    groupId = o.idLong("groupId"),
                    hidden = o.optBoolean("hidden", false),
                )
            }
        }.getOrNull() ?: runCatching {
            // Picker cache ("tags" meta: id/name/hidden, no group) \u2014 a seed only.
            val raw = mirror.getMeta(scopeKey, "tags") ?: return@runCatching null
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                TagRow(
                    id = o.optLong("id"),
                    name = o.optString("name", ""),
                    groupId = 0L,
                    hidden = o.optBoolean("hidden", false),
                )
            }
        }.getOrNull()

    suspend fun load(
        api: Api,
        mirror: LedgerMirror? = null,
        scopeKey: String? = null,
        local: Boolean = false,
    ): ManageData {
        // Local scope (serverless): disk/meta is the only source — skip the
        // network entirely and never surface offline-style errors. Absent
        // meta is a legitimately EMPTY ledger (0.95.1 bench fix), never a
        // failure: fresh ledgers have written nothing yet.
        if (local) {
            return loadFromDisk(api, mirror, scopeKey)?.copy(failedSections = emptySet())
                ?: ManageData(emptyList(), emptyList(), emptyList(), emptyList())
        }
        suspend fun loadCats(type: Int): List<CatRow> = withContext(Dispatchers.IO) {
            try {
                val root = api.categories(type, -1L).getJSONObject("result")
                if (mirror != null && scopeKey != null) {
                    runCatching { mirror.putMeta(scopeKey, "cats_manage_$type", root.toString()) }
                }
                val arr = root.optJSONArray(type.toString()) ?: return@withContext emptyList()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    parseCatRow(o, type, api)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Per-section disk fallback (deadline batch): one bad type
                // no longer blanks the whole dialog.
                if (mirror != null && scopeKey != null) {
                    diskCats(api, mirror, scopeKey, type)?.let { return@withContext it }
                }
                throw e
            }
        }
        suspend fun loadTags(): List<TagRow> = withContext(Dispatchers.IO) {
            try {
                val arr = api.tags()
                if (mirror != null && scopeKey != null) {
                    runCatching { mirror.putMeta(scopeKey, "tags_manage", arr.toString()) }
                }
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    TagRow(
                        id = o.idLong("id"),
                        name = o.optString("name", ""),
                        groupId = o.idLong("groupId"),
                        hidden = o.optBoolean("hidden", false),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (mirror != null && scopeKey != null) {
                    diskTags(api, mirror, scopeKey)?.let { return@withContext it }
                }
                throw e
            }
        }
        // Per-section tolerance (0.94.6): a section whose network load failed
        // and that has no disk fallback lands in failedSections with an empty
        // list \u2014 the dialog paints the sections that worked instead of one
        // "can't connect" error over everything.
        val failed = mutableSetOf<String>()
        suspend fun sectionCats(type: Int, label: String): List<CatRow> = try {
            loadCats(type)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            failed += label
            (if (mirror != null && scopeKey != null) diskCats(api, mirror, scopeKey, type) else null)
                ?: emptyList()
        }
        val income = sectionCats(CAT_TYPE_INCOME, "income")
        val expense = sectionCats(CAT_TYPE_EXPENSE, "expense")
        val transfer = sectionCats(CAT_TYPE_TRANSFER, "transfer")
        val tagList = try {
            loadTags()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            failed += "tags"
            (if (mirror != null && scopeKey != null) diskTags(api, mirror, scopeKey) else null)
                ?: emptyList()
        }
        return ManageData(income, expense, transfer, tagList, failedSections = failed)
    }
}

/** Dialog-hosted wrapper used from QuickAdd's empty category picker. */
@Composable
fun ManageDialog(
    api: Api,
    onDismiss: () -> Unit,
    mirror: LedgerMirror? = null,
    scopeKey: String? = null,
    repo: LedgerRepo? = null,
    anchor: Rect? = null,
) {
    val titleFocus = remember { FocusRequester() }
    AnchoredDialog(
        onDismissRequest = onDismiss,
        anchor = anchor,
        fallbackOrigin = TransformOrigin(0.5f, 1f),
    ) { close ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { titleFocus.requestFocus() }
        }
        ManageScreen(
            api = api,
            onDismiss = { close { onDismiss() } },
            mirror = mirror,
            scopeKey = scopeKey,
            repo = repo,
            insetStatusBar = false,
            titleFocusRequester = titleFocus,
        )
    }
}

/**
 * Full-screen manager for transaction categories and tags (0.97.0). Hosted by
 * AppRoot as a slide-from-bottom overlay exactly like AccountsScreen, so the
 * Settings row and the QuickAdd fallback share one layout and one header.
 */
@Composable
internal fun ManageScreen(
    api: Api,
    onDismiss: () -> Unit,
    mirror: LedgerMirror? = null,
    scopeKey: String? = null,
    repo: LedgerRepo? = null,
    pad: PaddingValues = PaddingValues(0.dp),
    insetStatusBar: Boolean = true,
    titleFocusRequester: FocusRequester? = null,
    /** Bumped by the host (nav-bar tap) to ask this screen to leave; the discard confirmation still applies. */
    leaveRequest: Int = 0,
    /** The user chose "Keep editing" after a host-requested leave. */
    onLeaveCancelled: () -> Unit = {},
) {
    // Local (serverless) scope: every mutation below branches to the repo's
    // local CRUD and the load path never touches the network.
    val isLocal = repo?.isLocalScope() == true
    val motionAllowed = rememberMotionAllowed()
    var tab by remember { mutableIntStateOf(0) }
    var catType by remember { mutableIntStateOf(CAT_TYPE_EXPENSE) }
    var reloadKey by remember { mutableIntStateOf(0) }

    // Stale-while-revalidate: the dialog opens instantly on cached rows and the
    // network pass runs behind them (spinner only when there is nothing to
    // show). Invalidated by every mutation (invalidate()); refreshed whenever
    // the dialog opens or a pull-to-refresh bumps reloadKey. No TTL.
    val cacheKey = remember { api.cacheKey }
    val memData = remember(cacheKey) { CategoryCache.get(cacheKey) }
    // Disk seed (deadline batch): cold-offline opens paint the last
    // fetched lists instead of spinner -> error -> "none yet".
    var data by remember {
        mutableStateOf(memData ?: CategoryCache.loadFromDisk(api, mirror, scopeKey))
    }
    var usedDiskSeed by remember { mutableStateOf(memData == null && data != null) }
    var loadFailed by remember { mutableStateOf(false) }
    var loadErr by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(data == null) }

    LaunchedEffect(reloadKey) {
        refreshing = true
        try {
            val fresh = CategoryCache.load(api, mirror, scopeKey, local = isLocal)
            CategoryCache.put(cacheKey, fresh)
            data = fresh
            // Any section the fresh load couldn't get (network or disk) means
            // part of what's on screen is saved data \u2014 say so (0.94.6).
            usedDiskSeed = fresh.failedSections.isNotEmpty()
            loadFailed = fresh.failedSections.isNotEmpty()
            loadErr = null
        } catch (t: Throwable) {
            // The dialog closing cancels this load; that must not surface as an
            // error (and must never print the cancellation's raw message).
            if (t is CancellationException) throw t
            // With cached data on screen a background failure stays quiet —
            // next mutation/pull retries it anyway.
            if (data == null) loadErr = FriendlyError.of(t) else loadFailed = true
        } finally {
            refreshing = false
        }
    }

    val catIncome = data?.income ?: emptyList()
    val catExpense = data?.expense ?: emptyList()
    val catTransfer = data?.transfer ?: emptyList()
    val tags = data?.tags ?: emptyList()
    val loading = refreshing && data == null

    fun invalidate() {
        reloadKey++
        // 0.109.2: tell every LedgerRepo instance (AppRoot's and QuickAdd's own
        // copy) that category/tag configuration changed, so pickers drop their
        // caches and the open Add sheet reloads instead of showing the old list.
        // The persisted picker cache is deliberately kept for offline saves;
        // online edits resync it from the server in AppRoot/QuickAdd.
        io.github.osamaxz0.ezbooknative.core.LedgerBus.bumpConfig()
    }

    var editingSheet by remember { mutableStateOf<EditingCat?>(null) }
    var tagSheet by remember { mutableStateOf<TagTarget?>(null) }
    val scope = rememberCoroutineScope()

    // Local display order (0.90.11): overrides keyed by group — "type" for
    // primaries, "type-parentId" for subs — holding category ids in the
    // wanted order. Seeded whole-group on first drag; cleared on reload.
    var orderOverrides by remember { mutableStateOf<Map<String, List<Long>>>(emptyMap()) }
    var orderSaving by remember { mutableStateOf(false) }
    var orderError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(data) { orderOverrides = emptyMap() }
    val density = LocalDensity.current

    fun orderedRows(type: Int, rows: List<CatRow>): List<CatRow> {
        val override = orderOverrides[type.toString()] ?: return rows
        val byId = rows.associateBy { it.id }
        val arranged = override.mapNotNull { byId[it] }
        val rest = rows.filter { it.id !in override.toSet() }
        return arranged + rest
    }

    fun orderedParent(type: Int, parent: CatRow): CatRow {
        val override = orderOverrides["$type-${parent.id}"] ?: return parent
        val byId = parent.subs.associateBy { it.id }
        val arranged = override.mapNotNull { byId[it] }
        val rest = parent.subs.filter { it.id !in override.toSet() }
        return if (arranged.isEmpty()) parent else parent.copy(subs = arranged + rest)
    }

    fun dirtyOrderGroups(): List<List<CatRow>> {
        val out = mutableListOf<List<CatRow>>()
        val typed = listOf(CAT_TYPE_INCOME to catIncome, CAT_TYPE_EXPENSE to catExpense, CAT_TYPE_TRANSFER to catTransfer)
        for ((type, rows) in typed) {
            val ordered = orderedRows(type, rows)
            if (ordered.map { it.id } != rows.map { it.id }) out += ordered
            for (p in rows) {
                val orderedP = orderedParent(type, p)
                if (orderedP.subs.map { it.id } != p.subs.map { it.id }) out += orderedP.subs
            }
        }
        return out
    }

    fun saveOrder() {
        val groups = dirtyOrderGroups()
        if (groups.isEmpty() || orderSaving) return
        orderSaving = true
        orderError = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val localRepo = repo?.takeIf { it.isLocalScope() }
                    for (group in groups) {
                        // Permute the group's existing displayOrder values among
                        // the new positions (keeps the server's numbering scheme).
                        val sortedOrders = group.map { it.displayOrder }.sorted()
                        val pairs = group.mapIndexed { idx, row -> row.id to sortedOrders[idx] }
                        if (localRepo != null) localRepo.localMoveCategories(pairs)
                        else api.categoryMove(pairs)
                    }
                }
                invalidate()
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                orderError = friendlyCatError(t, local = isLocal)
            } finally {
                orderSaving = false
            }
        }
    }

    val orderDirty = orderOverrides.isNotEmpty() && dirtyOrderGroups().isNotEmpty()

    // Leaving with an unsaved display order asks first, like the Add sheet's
    // discard confirmation (Back, the header arrow and a host nav-bar tap all
    // route through requestLeave). Category/tag edits save on their own sheet,
    // so the display order is the only unsaved state this screen holds.
    var discardConfirmOpen by remember { mutableStateOf(false) }
    fun requestLeave() {
        if (orderDirty) discardConfirmOpen = true else onDismiss()
    }
    var seenLeaveRequest by remember { mutableIntStateOf(leaveRequest) }
    LaunchedEffect(leaveRequest) {
        if (leaveRequest != seenLeaveRequest) {
            seenLeaveRequest = leaveRequest
            requestLeave()
        }
    }

    // Primary drag state (long-press the grip, drag past a neighbour's centre).
    var dragId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<Long, Float>() }

    fun onPrimaryDrag(type: Int, id: Long, dy: Float) {
        if (dragId != id) return
        val base = when (type) {
            CAT_TYPE_INCOME -> data?.income ?: emptyList()
            CAT_TYPE_EXPENSE -> data?.expense ?: emptyList()
            else -> data?.transfer ?: emptyList()
        }
        var current = orderedRows(type, base)
        var idx = current.indexOfFirst { it.id == id }
        if (idx < 0) return
        var acc = dragOffsetY + dy
        while (true) {
            val draggedH = itemHeights[id] ?: with(density) { 56.dp.toPx() }
            if (acc > 0f) {
                val next = current.getOrNull(idx + 1) ?: break
                val nh = itemHeights[next.id] ?: draggedH
                if (acc < (draggedH + nh) / 2f) break
                val ids = current.map { it.id }.toMutableList()
                val tmp = ids[idx]; ids[idx] = ids[idx + 1]; ids[idx + 1] = tmp
                orderOverrides = orderOverrides + (type.toString() to ids)
                current = ids.mapNotNull { cid -> current.firstOrNull { it.id == cid } }
                acc -= nh
                idx++
            } else if (acc < 0f) {
                val prev = current.getOrNull(idx - 1) ?: break
                val ph = itemHeights[prev.id] ?: draggedH
                if (acc > -(draggedH + ph) / 2f) break
                val ids = current.map { it.id }.toMutableList()
                val tmp = ids[idx]; ids[idx] = ids[idx - 1]; ids[idx - 1] = tmp
                orderOverrides = orderOverrides + (type.toString() to ids)
                current = ids.mapNotNull { cid -> current.firstOrNull { it.id == cid } }
                acc += ph
                idx--
            } else break
        }
        dragOffsetY = acc
    }

    // Blur the manage list behind an editor sheet, like AppRoot blurs the
    // Scaffold behind the account editor. The sheet Dialog's own window dim
    // cannot be disabled in this Compose version, so scrim+dim+blur stack.
    val sheetBlur = rememberOverlayBlur(editingSheet != null || tagSheet != null)

        Surface(
            modifier = Modifier.fillMaxSize().blur(sheetBlur),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxSize().padding(pad).imePadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(if (insetStatusBar) Modifier.statusBarsPadding() else Modifier)
                        .padding(
                            start = 8.dp,
                            end = 8.dp,
                            top = if (insetStatusBar) 10.dp else 44.dp,
                            bottom = 2.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { requestLeave() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        "Categories & Tags",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (titleFocusRequester != null) {
                                    Modifier
                                        .focusRequester(titleFocusRequester)
                                        .semantics { heading() }
                                        .focusable()
                                } else {
                                    Modifier
                                },
                            ),
                    )
                    IconButton(onClick = { invalidate() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                }

                SingleChoiceSegmentedButtonRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    SegmentedButton(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text("Categories") }
                    SegmentedButton(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text("Tags") }
                }

                // Horizontal type picker (web parity): one type's list at a time.
                if (tab == 0) {
                    SingleChoiceSegmentedButtonRow(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    ) {
                        listOf(CAT_TYPE_INCOME, CAT_TYPE_EXPENSE, CAT_TYPE_TRANSFER).forEachIndexed { i, t ->
                            SegmentedButton(
                                selected = catType == t,
                                onClick = { catType = t },
                                shape = SegmentedButtonDefaults.itemShape(index = i, count = 3),
                            ) { Text(CATEGORY_TYPE_NAMES[t] ?: "?") }
                        }
                    }
                }

                loadErr?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }

                if (usedDiskSeed && loadFailed && data != null) {
                    Text(
                        "Showing saved data \u2014 couldn't refresh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }

                if (loading && data == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    return@Column
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (tab == 0) {
                        val groups = listOf(
                            when (catType) {
                                CAT_TYPE_INCOME -> CAT_TYPE_INCOME to orderedRows(CAT_TYPE_INCOME, catIncome)
                                CAT_TYPE_TRANSFER -> CAT_TYPE_TRANSFER to orderedRows(CAT_TYPE_TRANSFER, catTransfer)
                                else -> CAT_TYPE_EXPENSE to orderedRows(CAT_TYPE_EXPENSE, catExpense)
                            },
                        )
                        groups.forEach { (type, rows) ->
                            val sectionKey = when (type) {
                                CAT_TYPE_INCOME -> "income"
                                CAT_TYPE_TRANSFER -> "transfer"
                                else -> "expense"
                            }
                            item(key = "header-$type") {
                                ManageSectionHeader(
                                    title = CATEGORY_TYPE_NAMES[type] ?: "?",
                                    countText = if (rows.sumOf { it.subs.size } > 0) {
                                        "${rows.size} primaries · ${rows.sumOf { it.subs.size }} subs"
                                    } else {
                                        "${rows.size}"
                                    },
                                    onAdd = { editingSheet = EditingCat(type = type, cat = null) },
                                )
                            }
                            if (rows.isEmpty()) {
                                item(key = "none-$type") {
                                    if (loadErr != null || data?.failedSections?.contains(sectionKey) == true) {
                                        EmptyState(
                                            title = "Couldn't load",
                                            message = "Check your connection, then retry.",
                                            action = "Retry",
                                            onAction = { invalidate() },
                                        )
                                    } else {
                                        EmptyState(
                                            title = "No categories yet",
                                            message = "Add one with the + above.",
                                        )
                                    }
                                }
                            }
                            itemsIndexed(rows, key = { i, row ->
                                // Occurrence-indexed by id: stable across reorders
                                // (a plain index key loses the dragged item's
                                // identity mid-drag), still unique if the server
                                // returns a duplicated id (0.9.2 crashed on that).
                                "p${type}-${row.id}-${rows.subList(0, i).count { it.id == row.id }}"
                            }) { _, row ->
                                Box(
                                    Modifier
                                        .onSizeChanged { itemHeights[row.id] = it.height.toFloat() }
                                        .then(
                                            if (dragId == row.id) {
                                                Modifier.offset { IntOffset(0, dragOffsetY.roundToInt()) }.zIndex(1f)
                                            } else Modifier,
                                        ),
                                ) {
                                    CategoryCard(
                                        row = orderedParent(type, row),
                                        onEdit = { editingSheet = EditingCat(type = type, cat = it) },
                                        onAddSub = { editingSheet = EditingCat(type = type, cat = null, underParent = it) },
                                        onReorderSubs = { ids ->
                                            orderOverrides = orderOverrides + ("$type-${row.id}" to ids)
                                        },
                                        dragHandle = {
                                            DragGrip(
                                                onDragStart = { dragId = row.id; dragOffsetY = 0f },
                                                onDrag = { dy -> onPrimaryDrag(type, row.id, dy) },
                                                onDragEnd = { dragId = null; dragOffsetY = 0f },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "tag-header") {
                            ManageSectionHeader(
                                title = "Tags",
                                countText = "${tags.size}",
                                onAdd = { tagSheet = TagTarget(tag = null) },
                            )
                        }
                        if (tags.isEmpty()) {
                            item(key = "tag-none") {
                                if (loadErr != null || data?.failedSections?.contains("tags") == true) {
                                    EmptyState(
                                        title = "Couldn't load",
                                        message = "Check your connection, then retry.",
                                        action = "Retry",
                                        onAction = { invalidate() },
                                    )
                                } else {
                                    EmptyState(
                                        title = "No tags yet",
                                        message = "Add one with the + above.",
                                    )
                                }
                            }
                        }
                        itemsIndexed(tags, key = { i, tag -> "t${tag.id}-$i" }) { _, tag ->
                            EzCard {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { tagSheet = TagTarget(tag = tag) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        tag.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (tag.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (tag.hidden) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            Icons.Rounded.VisibilityOff,
                                            contentDescription = "Hidden",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        "edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
                // Save Display Order (web parity): appears only when a drag
                // actually changed a group's order.
                AnimatedVisibility(
                    visible = orderDirty && tab == 0,
                    enter = if (motionAllowed) expandVertically() + fadeIn() else fadeIn(tween(200)),
                    exit = if (motionAllowed) shrinkVertically() + fadeOut() else fadeOut(tween(200)),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 8.dp,
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .navigationBarsPadding(),
                        ) {
                            if (orderError != null) {
                                Text(
                                    orderError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Display order changed",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                SquishButton(onClick = { saveOrder() }, enabled = !orderSaving) {
                                    if (orderSaving) CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                    else Text("Save Display Order")
                                }
                            }
                        }
                    }
                }
            }
        }

    // The sheets render in their own Dialog window. ManageDialog's window is
    // fullscreen, so a plain overlay composed after its content never stacked
    // above it — the form was up and running, just not visible or tappable.
    editingSheet?.let { target ->
        Dialog(
            onDismissRequest = { editingSheet = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            // A fresh composition per target: without this, Sheet A's field
            // state could be reused when the next tap only swaps the row.
            val targetKey = if (target.cat != null) {
                "cat-${target.cat.id}"
            } else {
                "new-${target.type}-${target.underParent?.id ?: 0L}"
            }
            key(targetKey) {
                CategoryFormSheet(
                    api = api,
                    repo = repo,
                    type = target.type,
                    cat = target.cat,
                    underParent = target.underParent,
                    parentOptions = data
                        ?.let { d ->
                            when (target.type) {
                                CAT_TYPE_INCOME -> d.income
                                CAT_TYPE_EXPENSE -> d.expense
                                else -> d.transfer
                            }
                        }
                        ?: emptyList(),
                    onClose = { editingSheet = null },
                    onChanged = { invalidate() },
                )
            }
        }
    }

    tagSheet?.let { target ->
        Dialog(
            onDismissRequest = { tagSheet = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            TagFormSheet(
                api = api,
                repo = repo,
                tag = target.tag,
                onClose = { tagSheet = null },
                onChanged = { invalidate() },
            )
        }
    }

    if (discardConfirmOpen) {
        AlertDialog(
            onDismissRequest = {
                discardConfirmOpen = false
                onLeaveCancelled()
            },
            title = { Text("Discard changes?") },
            text = { Text("The new display order hasn't been saved. Discard it?") },
            confirmButton = {
                TextButton(onClick = {
                    discardConfirmOpen = false
                    onDismiss()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = {
                    discardConfirmOpen = false
                    onLeaveCancelled()
                }) { Text("Keep editing") }
            },
        )
    }

    BackHandler(enabled = !discardConfirmOpen) { requestLeave() }
}

private data class EditingCat(
    val type: Int,
    val cat: CatRow?,
    val underParent: CatRow? = null,
)

private data class TagTarget(val tag: TagRow?)

private fun parseCatRow(o: JSONObject, type: Int, api: Api): CatRow {
    val subs = mutableListOf<CatRow>()
    val subArr = o.optJSONArray("subCategories")
    if (subArr != null) {
        for (j in 0 until subArr.length()) {
            val s = subArr.optJSONObject(j) ?: continue
            subs.add(parseCatRow(s, type, api))
        }
    }
    val icon = o.optString("icon", CATEGORY_DEFAULT_ICON).takeIf { it.isNotBlank() } ?: CATEGORY_DEFAULT_ICON
    val iconType = o.optInt("iconType", 0)
    return CatRow(
        id = o.idLong("id"),
        name = o.optString("name", ""),
        type = type,
        parentId = o.idLong("parentId"),
        color = o.optString("color").takeIf { it.isNotBlank() },
        icon = icon,
        iconType = iconType,
        iconUrl = if (iconType == ICON_TYPE_USER_CUSTOM) api.iconUrl(icon) else null,
        comment = o.optString("comment", ""),
        hidden = o.optBoolean("hidden", false),
        displayOrder = o.optInt("displayOrder", 0),
        subs = subs,
    )
}

@Composable
private fun ManageSectionHeader(title: String, countText: String, onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.weight(1f),
        )
        Text(
            countText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 2.dp),
        )
        IconButton(onClick = onAdd) {
            Icon(Icons.Rounded.Add, contentDescription = "Add $title")
        }
    }
}

@Composable
private fun CategoryCard(
    row: CatRow,
    onEdit: (CatRow) -> Unit,
    onAddSub: (CatRow) -> Unit,
    onReorderSubs: (List<Long>) -> Unit = {},
    dragHandle: (@Composable () -> Unit)? = null,
) {
    EzCard {
        // Keyed by id so the expand state follows the row if the list reorders.
        var open by rememberSaveable(row.id) { mutableStateOf(false) }
        val motionAllowed = rememberMotionAllowed()
        val chevronRotation by animateFloatAsState(
            targetValue = if (open) 180f else 0f,
            animationSpec = if (motionAllowed) spring(stiffness = Spring.StiffnessMediumLow) else snap(),
            label = "chevron",
        )
        // Sub-category drag (0.90.11): liveSubs mirrors row.subs until the
        // parent's override catches up via onReorderSubs.
        var liveSubs by remember(row.id, row.subs) { mutableStateOf(row.subs) }
        var dragSubId by remember(row.id) { mutableStateOf<Long?>(null) }
        var dragSubOffset by remember(row.id) { mutableFloatStateOf(0f) }
        val subHeights = remember(row.id) { mutableStateMapOf<Long, Float>() }

        fun onSubDrag(dy: Float) {
            val id = dragSubId ?: return
            var current = liveSubs
            var idx = current.indexOfFirst { it.id == id }
            if (idx < 0) return
            var acc = dragSubOffset + dy
            while (true) {
                val draggedH = subHeights[id] ?: 144f
                if (acc > 0f) {
                    val next = current.getOrNull(idx + 1) ?: break
                    val nh = subHeights[next.id] ?: draggedH
                    if (acc < (draggedH + nh) / 2f) break
                    val ids = current.map { it.id }.toMutableList()
                    val tmp = ids[idx]; ids[idx] = ids[idx + 1]; ids[idx + 1] = tmp
                    current = ids.mapNotNull { cid -> current.firstOrNull { it.id == cid } }
                    liveSubs = current
                    onReorderSubs(ids)
                    acc -= nh
                    idx++
                } else if (acc < 0f) {
                    val prev = current.getOrNull(idx - 1) ?: break
                    val ph = subHeights[prev.id] ?: draggedH
                    if (acc > -(draggedH + ph) / 2f) break
                    val ids = current.map { it.id }.toMutableList()
                    val tmp = ids[idx]; ids[idx] = ids[idx - 1]; ids[idx - 1] = tmp
                    current = ids.mapNotNull { cid -> current.firstOrNull { it.id == cid } }
                    liveSubs = current
                    onReorderSubs(ids)
                    acc += ph
                    idx--
                } else break
            }
            dragSubOffset = acc
        }
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onEdit(row) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorDot(row.color)
                Spacer(Modifier.width(8.dp))
                ServerIcon(
                    iconId = row.icon,
                    iconType = row.iconType,
                    customUrl = row.iconUrl,
                    kind = ServerIconKind.Category,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (row.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        // Two lines (B-04): on a phone the trailing chevron/+/
                        // drag handle leave the name column ~100 dp, and a
                        // single line cut real names to "Food & Dr…".
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (row.subs.isNotEmpty()) {
                        Text(
                            "${row.subs.size} sub-categories",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (row.hidden) {
                    Icon(
                        Icons.Rounded.VisibilityOff,
                        contentDescription = "Hidden",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                if (row.subs.isNotEmpty()) {
                    IconButton(onClick = { open = !open }) {
                        Icon(
                            Icons.Rounded.ExpandMore,
                            contentDescription = if (open) "Hide sub-categories of ${row.name}" else "Show sub-categories of ${row.name}",
                            modifier = Modifier.rotate(chevronRotation),
                        )
                    }
                }
                IconButton(onClick = { onAddSub(row) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add sub-category to ${row.name}")
                }
                dragHandle?.invoke()
            }

            AnimatedVisibility(
                visible = open && row.subs.isNotEmpty(),
                enter = if (motionAllowed) {
                    expandVertically(expandFrom = Alignment.Top) + fadeIn()
                } else {
                    fadeIn(tween(200))
                },
                exit = if (motionAllowed) {
                    shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                } else {
                    fadeOut(tween(200))
                },
            ) {
                Column(Modifier.padding(bottom = 6.dp)) {
                    liveSubs.forEach { sub ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .onSizeChanged { subHeights[sub.id] = it.height.toFloat() }
                                .then(
                                    if (dragSubId == sub.id) {
                                        Modifier.offset { IntOffset(0, dragSubOffset.roundToInt()) }.zIndex(1f)
                                    } else Modifier,
                                )
                                .heightIn(min = 48.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onEdit(sub) }
                                .padding(start = 44.dp, end = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ColorDot(sub.color, size = 16.dp)
                            Spacer(Modifier.width(10.dp))
                            ServerIcon(
                                iconId = sub.icon,
                                iconType = sub.iconType,
                                customUrl = sub.iconUrl,
                                kind = ServerIconKind.Category,
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                sub.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (sub.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (sub.hidden) {
                                Icon(
                                    Icons.Rounded.VisibilityOff,
                                    contentDescription = "Hidden",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            DragGrip(
                                onDragStart = { dragSubId = sub.id; dragSubOffset = 0f },
                                onDrag = { dy -> onSubDrag(dy) },
                                onDragEnd = { dragSubId = null; dragSubOffset = 0f },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(hex: String?, size: androidx.compose.ui.unit.Dp = 22.dp) {
    val color = parseServerColor(hex) ?: ezExtra.muted
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
    )
}

/** Long-press-drag grip for display-order reordering (web UI parity). */
@Composable
internal fun DragGrip(
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    Box(
        Modifier
            .size(width = 40.dp, height = 48.dp)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.y)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // Dot grip (web parity): no DragHandle glyph in icons-core.
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(3) {
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                }
            }
        }
    }
}

// ── category create / edit sheet ─────────────────────────────────────────────

/** Bottom-sheet style form; `underParent` set ⇒ creating a child of that row. */
@Composable
private fun CategoryFormSheet(
    api: Api,
    repo: LedgerRepo? = null,
    type: Int,
    cat: CatRow?,
    underParent: CatRow?,
    parentOptions: List<CatRow> = emptyList(),
    onClose: () -> Unit,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isEdit = cat != null
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf(cat?.name ?: "") }
    // "" means "no color picked" — the server requires a 6-hex color on every
    // save (upstream binding `required,len=6`), so a category created without
    // one gets the upstream default black on save, like the web editor.
    var colorHex by remember {
        mutableStateOf(cat?.color?.takeIf { it.isNotBlank() } ?: if (isEdit) "" else "000000")
    }
    var comment by remember { mutableStateOf(cat?.comment ?: "") }
    var hidden by remember { mutableStateOf(cat?.hidden ?: false) }
    var askDelete by remember { mutableStateOf(false) }
    // Icon: system glyphs come from the upstream grid; a user-uploaded icon is
    // preserved ("leave as is") unless a system glyph is picked, because the
    // server takes icon + iconType on every save — there is no omit.
    var iconId by remember { mutableStateOf(cat?.icon ?: CATEGORY_DEFAULT_ICON) }
    var keepCustomIcon by remember { mutableStateOf(cat?.iconType == ICON_TYPE_USER_CUSTOM) }
    var iconChanged by remember { mutableStateOf(false) }
    // Never auto-open the picker. It used to start open for every new category
    // and every new sub-category, so "add" appeared to jump straight into the
    // icon grid before anything could be typed.
    var iconPickerOpen by remember { mutableStateOf(false) }
    var iconPickerAnchor by remember { mutableStateOf<Rect?>(null) }

    // Parent assignment. Upstream hard-rejects moving a primary category
    // under ANY parent and promoting a sub back to primary (pkg/api/
    // transaction_categories.go) — only a sub can move between two parents.
    // So: primaries get a disabled control + helper text, subs a picker
    // restricted to same-type primaries.
    var parentId by remember { mutableStateOf(cat?.parentId ?: underParent?.id ?: 0L) }
    var parentOpen by remember { mutableStateOf(false) }

    // Same floating-card scaffold as the account editor (0.90.11): animated
    // scrim, spring slide-up, 28dp surfaceContainerHigh card inset 14dp.
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val motionAllowed = rememberMotionAllowed()
    val sheetOrigin = transformOriginFromAnchor(null, sheetBounds)
    val sheetTitle = when {
        isEdit && cat.parentId != 0L -> "Edit sub-category — ${cat.name.ifBlank { "..." }}"
        isEdit -> "Edit category — ${cat.name.ifBlank { "..." }}"
        underParent != null -> "New sub-category — under ${underParent.name}"
        else -> "New ${CATEGORY_TYPE_NAMES[type]?.lowercase() ?: ""} category"
    }
    LaunchedEffect(Unit) { visible = true }
    fun close() {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            onClose()
        }
    }

    BackHandler(enabled = !saving) { close() }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { if (!saving) close() },
        )
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            enter = anchoredGrowEnter(motionAllowed, sheetOrigin),
            exit = anchoredGrowExit(motionAllowed, sheetOrigin),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .anchorBoundsInScreen { sheetBounds = it }
                    .panelAccessibility(sheetTitle, panelFocus),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp,
            ) {
                Column {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            sheetTitle,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                        Text(
                            when {
                                isEdit && cat.parentId != 0L -> "${CATEGORY_TYPE_NAMES[type] ?: ""} · under ${parentOptions.firstOrNull { it.id == cat.parentId }?.name ?: "another category"}"
                                isEdit -> "${CATEGORY_TYPE_NAMES[type] ?: ""} · top level"
                                underParent != null -> "${CATEGORY_TYPE_NAMES[type] ?: ""} category · under ${underParent.name}"
                                else -> "Top-level ${CATEGORY_TYPE_NAMES[type]?.lowercase() ?: ""} category"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 14.dp)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {

                val biv1 = remember { BringIntoViewRequester() }

                val bivScope1 = rememberCoroutineScope()
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv1)
                    .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } }
                )

                // ── parent / level ───────────────────────────────────────────
                // No parent field when creating (top-level, or under the
                // parent whose row opened the sheet — context is in the
                // subtitle) or for primaries (the server forbids demoting
                // them). Only editing a sub can move it between same-type
                // primaries, so only subs get the picker.
                if (isEdit && cat.parentId != 0L) {
                    ExposedDropdownMenuBox(
                        expanded = parentOpen,
                        onExpandedChange = { if (!saving) parentOpen = it },
                    ) {
                        OutlinedTextField(
                            value = when {
                                parentId == 0L -> "Top level (none)"
                                else -> parentOptions.firstOrNull { it.id == parentId }?.name ?: "#$parentId"
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Under primary category") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true),
                        )
                        ExposedDropdownMenu(
                            expanded = parentOpen,
                            onDismissRequest = { parentOpen = false },
                        ) {
                            // (no "none" option: subs stay subs)
                            parentOptions.forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (p.hidden) "${p.name} (hidden)" else p.name,
                                            maxLines = 1,
                                        )
                                    },
                                    onClick = { parentId = p.id; parentOpen = false },
                                )
                            }
                        }
                    }
                    // "Top level (none)" is a valid choice at creation, so only
                    // warn when a real parent id cannot be resolved in this list.
                    if (parentId != 0L && parentOptions.none { it.id == parentId }) {
                        Text(
                            "This sub-category's current parent isn't in the ${CATEGORY_TYPE_NAMES[type]?.lowercase() ?: ""} list " +
                                "(the stored data has a mismatched parent). Pick a category above to repair it.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                FlowSix(SWATCH_HEXES.take(7), colorHex, onSelect = { colorHex = it })
                FlowSix(SWATCH_HEXES.drop(7), colorHex, onSelect = { colorHex = it })

                // Icon chip row — the mark is the current pick; "Choose" opens
                // the full-screen searchable picker.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ServerIcon(
                        iconId = iconId,
                        iconType = if (keepCustomIcon) ICON_TYPE_USER_CUSTOM else 0,
                        customUrl = if (keepCustomIcon) api.iconUrl(iconId) else null,
                        kind = ServerIconKind.Category,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Icon", style = MaterialTheme.typography.bodyMedium)
                        if (keepCustomIcon) {
                            Text(
                                "Uses an uploaded icon — picking one in the picker replaces it.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = { iconPickerOpen = true },
                        enabled = !saving,
                        modifier = Modifier.anchorBoundsInScreen { iconPickerAnchor = it },
                    ) {
                        Text("Choose")
                    }
                }

                val biv2 = remember { BringIntoViewRequester() }

                val bivScope2 = rememberCoroutineScope()
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comment") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv2)
                    .onFocusChanged { if (it.isFocused) bivScope2.launch {
                kotlinx.coroutines.delay(300)
                biv2.bringIntoView()
            } }
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Switch(checked = hidden, onCheckedChange = { hidden = it }, enabled = !saving)
                    Text("Hidden", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.weight(1f))
                    if (isEdit) {
                        TextButton(onClick = { askDelete = true }, enabled = !saving) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                // Dirty gate (0.92.36, bughunt #19): Save stays disabled until
                // something actually differs from the loaded category — the
                // save path already refused no-change submits by closing
                // silently, which read as a dead button.
                val gateIcon = if (iconChanged || !keepCustomIcon) iconId else cat?.icon ?: iconId
                val gateIconType = if (iconChanged || !keepCustomIcon) 0 else ICON_TYPE_USER_CUSTOM
                val gateColor = colorHex.ifBlank { cat?.color ?: "000000" }
                val unchangedNow = cat != null &&
                    name.trim() == cat.name &&
                    parentId == cat.parentId &&
                    gateIcon == cat.icon &&
                    gateIconType == (if (cat.iconType == ICON_TYPE_USER_CUSTOM) ICON_TYPE_USER_CUSTOM else 0) &&
                    gateColor.equals(cat.color ?: "", ignoreCase = true) &&
                    comment == cat.comment &&
                    hidden == cat.hidden

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { if (!saving) close() }, enabled = !saving) { Text("Cancel") }
                    SquishButton(
                        enabled = !saving && name.isNotBlank() && !unchangedNow,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            saving = true
                            error = null
                            scope.launch {
                                try {
                                    // A category's uploaded icon survives an edit
                                    // that never touched the icon picker; picking
                                    // a system glyph switches it to iconType 0.
                                    val icon = if (iconChanged || !keepCustomIcon) iconId else cat?.icon ?: iconId
                                    val iconType = if (iconChanged || !keepCustomIcon) 0 else ICON_TYPE_USER_CUSTOM
                                    val color = colorHex.ifBlank { cat?.color ?: "000000" }
                                    val trimmed = name.trim()
                                    val unchanged = cat != null &&
                                        trimmed == cat.name &&
                                        parentId == cat.parentId &&
                                        icon == cat.icon &&
                                        iconType == (if (cat.iconType == ICON_TYPE_USER_CUSTOM) ICON_TYPE_USER_CUSTOM else 0) &&
                                        color.equals(cat.color ?: "", ignoreCase = true) &&
                                        comment == cat.comment &&
                                        hidden == cat.hidden
                                    if (unchanged) {
                                        close()
                                        return@launch
                                    }
                                    withContext(Dispatchers.IO) {
                                        val localRepo = repo?.takeIf { it.isLocalScope() }
                                        if (cat != null) {
                                            val body = JSONObject()
                                                .put("id", cat.id.toString())
                                                .put("name", trimmed)
                                                // Primaries stay "0"; subs send the
                                                // stored parent unless the user picked
                                                // another same-type primary.
                                                .put("parentId", parentId.toString())
                                                .put("icon", icon)
                                                .put("iconType", iconType)
                                                .put("color", color)
                                                .put("comment", comment)
                                                .put("hidden", hidden)
                                            if (localRepo != null) localRepo.localModifyCategory(
                                                serverType = type, id = cat.id, name = trimmed,
                                                parentId = parentId, icon = icon, iconType = iconType,
                                                color = color, comment = comment, hidden = hidden,
                                            )
                                            else api.categoryModify(body)
                                        } else {
                                            val body = JSONObject()
                                                .put("name", trimmed)
                                                .put("type", type)
                                                .put("icon", iconId)
                                                .put("iconType", 0)
                                                .put("color", color)
                                                .put("comment", comment)
                                            if (parentId != 0L) body.put("parentId", parentId.toString())
                                            if (localRepo != null) localRepo.localAddCategory(
                                                serverType = type, parentId = parentId, name = trimmed,
                                                icon = iconId, iconType = 0, color = color,
                                                comment = comment, hidden = hidden,
                                            )
                                            else api.categoryAdd(body)
                                        }
                                    }
                                    onChanged()
                                    close()
                                } catch (t: Throwable) {
                                    error = friendlyCatError(t, local = repo?.isLocalScope() == true)
                                } finally {
                                    saving = false
                                }
                            }
                        },
                    ) {
                        if (saving) CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        else Text(if (isEdit) "Save" else "Add")
                    }
                }
                    }
                }
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Delete category?") },
            text = {
                Text(
                    "Categories still used by transactions or templates cannot be deleted — " +
                        "the server will refuse. Child categories go with the parent.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    val id = cat?.id ?: return@TextButton
                    saving = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                val localRepo = repo?.takeIf { it.isLocalScope() }
                                if (localRepo != null) localRepo.localDeleteCategory(id)
                                else api.categoryDelete(id)
                            }
                            onChanged()
                            close()
                        } catch (t: Throwable) {
                            saving = false
                            error = friendlyCatError(t, local = repo?.isLocalScope() == true)
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancel") } },
        )
    }

    if (iconPickerOpen) {
        IconPickerDialog(
            // An uploaded icon is "no system glyph selected" until a pick happens.
            currentId = if (keepCustomIcon) "" else iconId,
            onPick = { id ->
                iconId = id
                keepCustomIcon = false
                iconChanged = true
            },
            onDismiss = { iconPickerOpen = false },
            anchor = iconPickerAnchor,
        )
    }
}

// ── tag create / edit sheet ──────────────────────────────────────────────────

@Composable
private fun TagFormSheet(
    api: Api,
    repo: LedgerRepo? = null,
    tag: TagRow?,
    onClose: () -> Unit,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isEdit = tag != null
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf(tag?.name ?: "") }
    var hidden by remember { mutableStateOf(tag?.hidden ?: false) }
    var askDelete by remember { mutableStateOf(false) }

    // Same floating-card scaffold as the account editor (0.90.11).
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val motionAllowed = rememberMotionAllowed()
    val sheetOrigin = transformOriginFromAnchor(null, sheetBounds)
    val sheetTitle = if (isEdit) "Edit tag — ${tag.name.ifBlank { "..." }}" else "New tag"
    LaunchedEffect(Unit) { visible = true }
    fun close() {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            onClose()
        }
    }

    BackHandler(enabled = !saving) { close() }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { if (!saving) close() },
        )
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            enter = anchoredGrowEnter(motionAllowed, sheetOrigin),
            exit = anchoredGrowExit(motionAllowed, sheetOrigin),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .anchorBoundsInScreen { sheetBounds = it }
                    .panelAccessibility(sheetTitle, panelFocus),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp,
            ) {
                Column {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            sheetTitle,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                        Text(
                            if (isEdit)
                                "Hidden tags stay attached to their transactions but are not offered when tagging new ones."
                            else
                                "Attach tags to transactions to group and filter them.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 14.dp)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {

                val biv3 = remember { BringIntoViewRequester() }

                val bivScope3 = rememberCoroutineScope()
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv3)
                    .onFocusChanged { if (it.isFocused) bivScope3.launch {
                kotlinx.coroutines.delay(300)
                biv3.bringIntoView()
            } }
                )

                if (isEdit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = hidden, onCheckedChange = { hidden = it }, enabled = !saving)
                        Spacer(Modifier.width(10.dp))
                        Text("Hidden", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { if (!saving) close() }, enabled = !saving) { Text("Cancel") }
                    SquishButton(
                        enabled = !saving && name.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            saving = true
                            error = null
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        val localRepo = repo?.takeIf { it.isLocalScope() }
                                        if (tag != null) {
                                            if (hidden != tag.hidden) {
                                                if (localRepo != null) localRepo.localHideTag(tag.id, hidden)
                                                else api.tagHide(tag.id, hidden)
                                            }
                                            if (localRepo != null) {
                                                localRepo.localModifyTag(tag.id, name.trim(), tag.groupId)
                                            } else {
                                                api.tagModify(tag.id, name.trim(), tag.groupId)
                                            }
                                        } else {
                                            if (localRepo != null) localRepo.localAddTag(name.trim())
                                            else api.createTag(name.trim())
                                        }
                                    }
                                    onChanged()
                                    close()
                                } catch (t: Throwable) {
                                    if (t is kotlinx.coroutines.CancellationException) throw t
                                    // Same plain offline refusal as categories (0.94.7):
                                    // tag edits are online-only by decision (no queue).
                                    // A local scope is always online to itself.
                                    error = if (repo?.isLocalScope() == true) {
                                        FriendlyError.of(t, "The server rejected that.")
                                    } else if (!NetState.validated) {
                                        "You're offline \u2014 reconnect to save tag changes."
                                    } else {
                                        FriendlyError.of(t, "The server rejected that.")
                                    }
                                } finally {
                                    saving = false
                                }
                            }
                        },
                    ) {
                        if (saving) CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        else Text(if (isEdit) "Save" else "Add")
                    }
                    if (isEdit) {
                        TextButton(onClick = { askDelete = true }, enabled = !saving) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                    }
                }
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Delete tag?") },
            text = { Text("Transactions keep their history but lose the tag.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    val id = tag?.id ?: return@TextButton
                    saving = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                val localRepo = repo?.takeIf { it.isLocalScope() }
                                if (localRepo != null) localRepo.localDeleteTag(id)
                                else api.tagDelete(id)
                            }
                            onChanged()
                            close()
                        } catch (t: Throwable) {
                            saving = false
                            if (t is kotlinx.coroutines.CancellationException) throw t
                            error = if (repo?.isLocalScope() == true) {
                                FriendlyError.of(t, "Delete failed.")
                            } else if (!NetState.validated) {
                                "You're offline \u2014 reconnect to save tag changes."
                            } else {
                                FriendlyError.of(t, "Delete failed.")
                            }
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FlowSix(hexes: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        hexes.forEach { hex ->
            // Server hexes and our presets have mixed case; compare loosely.
            val isSel = hex.equals(selected, ignoreCase = true)
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(android.graphics.Color.parseColor("#$hex")))
                    .then(
                        if (isSel) {
                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onSelect(hex) },
            )
        }
    }
}
