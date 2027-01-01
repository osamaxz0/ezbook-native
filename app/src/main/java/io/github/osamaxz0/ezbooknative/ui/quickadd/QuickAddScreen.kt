package io.github.osamaxz0.ezbooknative.ui.quickadd

import android.Manifest
import androidx.compose.ui.graphics.graphicsLayer
import io.github.osamaxz0.ezbooknative.core.EffectsMode
import io.github.osamaxz0.ezbooknative.core.SHORT_WINDOW_HEIGHT_DP
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.Role
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TopAppBar
import coil3.compose.AsyncImage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.Rect
import io.github.osamaxz0.ezbooknative.ui.components.anchorBoundsInScreen
import io.github.osamaxz0.ezbooknative.ui.icons.CalculateIcon
import io.github.osamaxz0.ezbooknative.ui.icons.SwapHoriz
import io.github.osamaxz0.ezbooknative.ui.components.EzSegmentedTabs
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import org.json.JSONObject
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.FriendlyError
import io.github.osamaxz0.ezbooknative.core.OfflineException
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.data.PendingPhoto
import io.github.osamaxz0.ezbooknative.data.TxTag
import io.github.osamaxz0.ezbooknative.data.pendingPhotoDir
import io.github.osamaxz0.ezbooknative.data.isRetryableServerFailure
import io.github.osamaxz0.ezbooknative.core.ICON_TYPE_USER_CUSTOM
import io.github.osamaxz0.ezbooknative.core.Money
import io.github.osamaxz0.ezbooknative.core.Time
import io.github.osamaxz0.ezbooknative.core.idLong
import io.github.osamaxz0.ezbooknative.data.TagItem
import io.github.osamaxz0.ezbooknative.core.location.LocationFix
import io.github.osamaxz0.ezbooknative.core.location.LocationGrab
import io.github.osamaxz0.ezbooknative.core.location.formatCoordinates
import io.github.osamaxz0.ezbooknative.core.isRtlText
import io.github.osamaxz0.ezbooknative.data.Api
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.data.TxPicture
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.overlayHazeEffect
import io.github.osamaxz0.ezbooknative.ui.components.rememberHazeState
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

data class AccItem(
    val id: Long,
    val name: String,
    val currency: String,
    val hidden: Boolean,
    val balanceMinor: Long = 0L,
    val parentName: String? = null,
    val isLiability: Boolean = false,
    val color: String? = null,
    val iconId: String? = null,
    val iconType: Int = 0,
    val iconUrl: String? = null,
)
data class CatItem(val id: Long, val name: String, val parent: String? = null, val color: String? = null, val iconId: String? = null, val iconType: Int = 0, val iconUrl: String? = null, val parentIconId: String? = null, val parentIconType: Int = 0, val parentIconUrl: String? = null, val parentColor: String? = null) {
    val displayName: String get() = if (parent.isNullOrBlank()) name else "$parent / $name"
}

/** One transaction tag as returned by `/transaction/tags/list.json`. */

/** Snapshot of the form fields used for dirty detection (P3 discard confirm). */
internal data class QuickAddBaseline(
    val type: Int,
    val amountText: String,
    val destAmountText: String,
    val sourceAcc: Long?,
    val destAcc: Long?,
    val category: Long?,
    val note: String,
    val dateText: String,
    val timeText: String,
    val selectedTagIds: List<Long>,
    val locFix: LocationFix?,
    val pictures: List<TxPicture>,
)

/**
 * Lands a late `get.json` on a form the user may already have edited (2.0.4):
 * a field still equal to [base] takes the [server] value, a touched one stays.
 */
internal fun mergePrefill(
    current: QuickAddBaseline,
    base: QuickAddBaseline,
    server: QuickAddBaseline,
): QuickAddBaseline {
    fun <T> pick(get: (QuickAddBaseline) -> T): T = get(if (get(current) == get(base)) server else current)
    return QuickAddBaseline(
        type = pick { it.type },
        amountText = pick { it.amountText },
        destAmountText = pick { it.destAmountText },
        sourceAcc = pick { it.sourceAcc },
        destAcc = pick { it.destAcc },
        category = pick { it.category },
        note = pick { it.note },
        dateText = pick { it.dateText },
        timeText = pick { it.timeText },
        selectedTagIds = pick { it.selectedTagIds },
        locFix = pick { it.locFix },
        pictures = pick { it.pictures },
    )
}

/** Upstream `MaximumTagsCountOfTransaction`; the server rejects an 11th tag. */
private const val MAX_TAGS = 10
private const val MAX_PICTURE_COUNT = 10

/**
 * Vertical rhythm of the Add-sheet form (0.102.2) — one token set for every
 * gap so labels, controls, grids, chips and errors stay on the same system.
 *
 * - [QuickAddSectionGap]: between one section and the next in the scroll column
 * - [QuickAddGap]: label -> its control, grid -> chip, wrapped chip rows, and
 *   an error/notice under the control it belongs to
 */
private val QuickAddSectionGap = 18.dp
private val QuickAddGap = 8.dp

/** Which numeric field the mini calculator (0.101.0) is editing. */
private enum class CalcField { Amount, Received }

/**
 * EXIF orientation → matrix that bakes the rotation into the pixels, so the
 * stored JPEG is already upright. Table is ExifTool's: 1 normal, 2 mirror
 * H, 3 rot 180, 4 mirror V, 5 mirror H + rot 270 CW, 6 rot 90 CW, 7 mirror H
 * + rot 90 CW, 8 rot 270 CW.
 */
private fun exifOrientationMatrix(orientation: Int): android.graphics.Matrix? {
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

private fun compressPicture(ctx: android.content.Context, uri: Uri): ByteArray {
    val raw = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        ?: error("Could not read photo")
    var exifOrientation = 1
    ctx.contentResolver.openInputStream(uri)?.use { exifIn ->
        exifOrientation = androidx.exifinterface.media.ExifInterface(exifIn)
            .getAttributeInt(
                androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL,
            )
    }
    val matrix = exifOrientationMatrix(exifOrientation)
    val source = if (matrix != null) {
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        rotated
    } else {
        raw
    }
    val scale = minOf(1f, 1600f / maxOf(source.width, source.height).toFloat())
    val bitmap = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true,
        ).also { if (it !== source) source.recycle() }
    } else {
        source
    }
    return java.io.ByteArrayOutputStream().use { out ->
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) { "Could not encode photo" }
        bitmap.recycle()
        out.toByteArray()
    }
}

/**
 * One account row. `balance` arrives as a string of minor units and is what the
 * account picker previews against; sub-accounts inherit their parent's name so
 * the picker can say where they belong.
 */
private fun accItem(a: JSONObject, parentName: String?, iconUrlFor: (String?) -> String? = { null }): AccItem {
    val icon = a.optString("icon").ifBlank { null }
    val itype = a.optInt("iconType", 0)
    return AccItem(
        id = a.idLong(),
        name = a.getString("name"),
        currency = a.optString("currency", ""),
        hidden = a.optBoolean("hidden", false),
        balanceMinor = a.optString("balance", "0").toLongOrNull() ?: 0L,
        parentName = parentName,
        isLiability = a.optBoolean("isLiability", false),
        color = a.optString("color").ifBlank { null },
        iconId = icon,
        iconType = itype,
        iconUrl = if (itype == ICON_TYPE_USER_CUSTOM) iconUrlFor(icon) else null,
    )
}

/** Repository account → picker row. The repo already parsed icons and sub-accounts. */
private fun io.github.osamaxz0.ezbooknative.data.Account.toAccItem(): AccItem = AccItem(
    id = id,
    name = name,
    currency = currency,
    hidden = hidden,
    balanceMinor = balanceMinor,
    parentName = parentName,
    isLiability = isLiability,
    color = color,
    iconId = iconId,
    iconType = iconType,
    iconUrl = iconUrl,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddScreen(
    store: TokenStore,
    onSignOut: () -> Unit,
    /**
     * Sheet finished. `true` only after a successful save; every discard
     * path (X, Back, scrim tap, Discard button) passes `false` so the host
     * does not invalidate/refetch for a close that changed nothing.
     */
    onDone: (Boolean) -> Unit,
    editId: Long? = null,
    /**
     * The row being edited, when the caller already has it. Its pictures seed
     * the form immediately (before the `get.json` round trip) and act as the
     * fallback if the response omits them. `modify.json` **replaces** whatever
     * set it is sent, so starting the form from an empty list would delete the
     * transaction's photos on save.
     */
    editTx: Tx? = null,
    onSaved: (NoticeInfo) -> Unit = {},
    /**
     * The row the server answered `add`/`modify` with, handed to the host so the
     * local mirror can be patched without waiting for the month refetch. The
     * response itself is flat (ids only, no nested names) — the host enriches
     * it by id before writing, and writes nothing if it stays incomplete.
     * Optional — a save is still correct without a listener; it just lands
     * with the refetch instead.
     */
    onServerRow: suspend (JSONObject) -> Unit = {},
    /**
     * Share-to-app prefill (0.92.11): amount/note handed over by
     * `ShareActivity` via `PrefillHolder`, consumed by AppRoot and seeded
     * into the fresh form below an edit prefill (an edit always wins — the
     * share path forces `editId`/`editTx` null anyway). Null on every
     * other open path, including the `QuickAddActivity` shortcut.
     */
    initialAmount: String? = null,
    initialNote: String? = null,
    // Incremented by the host's background scrim tap; observed here so the
    // discard confirmation applies to that close path too (not just X / Back).
    closeNonce: Int = 0,
    /**
     * Host-level opener for the categories manager (0.97.0). AppRoot hosts it
     * as the same bottom overlay Accounts uses; when null (QuickAddActivity),
     * the local Dialog fallback below still works.
     */
    onOpenManage: (() -> Unit)? = null,
    /**
     * Host-level opener for the accounts screen. AppRoot hosts it as the
     * same bottom overlay; null when there is no host (QuickAddActivity).
     */
    onOpenAccounts: (() -> Unit)? = null,
    /**
     * Bumped by the host when an in-sheet Accounts screen closes, so the
     * account picker reloads a list that may have just changed. 0 elsewhere.
     */
    accountsRefresh: Int = 0,
) {
    val api = Api(store)
    val ctx = LocalContext.current
    val focusManager = LocalFocusManager.current
    val repo = remember(ctx, store) { LedgerRepo(ctx, store) }
    // Serverless scope: photos stay local files, saves go straight to the
    // repo's local writes (no upload, no write queue), and the loaders
    // treat the caches as authoritative instead of offline fallbacks.
    val localScope = repo.isLocalScope()
    // Short window (landscape phone, small freeform): the 64 dp top bar and
    // the section gaps are a large share of a form viewport that is already
    // only a couple of hundred dp tall, so compact them (0.104.6, B-13).
    val shortWindow = LocalConfiguration.current.screenHeightDp < SHORT_WINDOW_HEIGHT_DP
    // Edit prefill: seed everything the row already carries so the form opens
    // populated instead of empty for a network round trip. `get.json` then
    // only refreshes in the background.
    val editRow = editTx
    // Date/time from the row (its own utcOffset), not "now".
    val editDateText = editRow?.let {
        val ldt = it.local
        ldt.toLocalDate().toString()
    }
    val editTimeText = editRow?.let {
        it.local.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    var accounts by remember { mutableStateOf<List<AccItem>>(repo.cachedAccounts()?.map { it.toAccItem() } ?: emptyList()) }
    var cats by remember { mutableStateOf<List<CatItem>>(emptyList()) }
    // A raw transfer-in (5) edit row opens as the transfer (4) it is — the
    // server rejects type 5 on modify, and no chip/select logic knows a 5.
    var type by remember { mutableStateOf(editRow?.type ?: 3) }
    // rememberSaveable on the typed fields (R3-04): the sheet is restored
    // after process death, but its draft used to come back empty.
    var amountText by rememberSaveable {
        mutableStateOf(
            editRow?.let {
                // mask=false: a form input must never contain the privacy
                // mask glyphs, or editing corrupts the amount.
                // A not-yet-known currency seeds at 2; the effect below
                // re-formats once the account's real scale arrives.
                Money(it.sourceAmount, repo.decimalPlace ?: 2)
                    .format(grouped = false, mask = false)
            } ?: initialAmount ?: ""
        )
    }
    // Destination amount (full multi-currency): only shown/used when a
    // transfer crosses currencies — same-currency transfers keep sending
    // destinationAmount == sourceAmount exactly as before (the server
    // requires equality there, and allows unequal amounts only across
    // currencies). Seeded from the edit row; re-formatted at the
    // destination account's own scale once accounts land, like amountText.
    var destAmountText by rememberSaveable {
        mutableStateOf(
            editRow?.destinationAmount?.let {
                Money(it, repo.decimalPlace ?: 2).format(grouped = false, mask = false)
            } ?: ""
        )
    }
    var destTouched by remember { mutableStateOf(false) }
    // Mini calculator (0.101.0): opened from the amount/received trailing
    // button, transient expression, applies only the rounded number.
    var calcTarget by remember { mutableStateOf<CalcField?>(null) }
    var calcAnchor by remember { mutableStateOf<Rect?>(null) }
    var amountFieldRect by remember { mutableStateOf(Rect.Zero) }
    var destFieldRect by remember { mutableStateOf(Rect.Zero) }
    // Preselect from what is already known (0.92.21): the accounts effect below
    // dies offline before it can preselect, which left Save disabled on a
    // perfectly usable cached list. Edit rows seed by persisted account id,
    // creates by the remembered account, then the first cached account.
    var sourceAcc by remember {
        mutableStateOf(
            editRow?.sourceAccountId?.takeIf { id -> accounts.any { it.id == id } }
                ?: store.lastAccount.takeIf { id -> id != 0L && accounts.any { it.id == id && !it.hidden } }
                ?: accounts.firstOrNull { !it.hidden }?.id,
        )
    }
    var destAcc by remember {
        mutableStateOf(
            editRow?.destinationAccountId?.takeIf { id -> accounts.any { it.id == id } }
                ?: if (editRow == null) {
                    accounts.filter { !it.hidden }.lastOrNull { it.id != sourceAcc }?.id
                } else null,
        )
    }
    var category by remember { mutableStateOf(editRow?.categoryId?.takeIf { it > 0 }) }
    var note by rememberSaveable { mutableStateOf(editRow?.comment ?: initialNote ?: "") }
    var dateText by rememberSaveable { mutableStateOf(editDateText ?: LocalDate.now().toString()) }
    var timeText by rememberSaveable {
        mutableStateOf(editTimeText ?: LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
    }
    var datePickerOpen by remember { mutableStateOf(false) }
    var timePickerOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    // Failures from the data this form needs (accounts, categories, the edit
    // prefill), kept apart from [msg] — which reports something the user did.
    // The distinction matters: a successful load proves the server is back, so
    // it may clear this line, while it must not wipe a save error.
    var loadError by remember { mutableStateOf<String?>(null) }
    // Bumped by the Retry action to re-run the edit prefill (the others re-key
    // on accRefresh / catRefresh).
    var prefillNonce by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(editId != null) }
    var pickerOpen by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    var accountPicker by remember { mutableStateOf<AccountSlot?>(null) }
    // Seeded from the disk cache + the edit row's own tags (deadline
    // batch): offline, the picker and the selected chips must render
    // before any network round trip — previously allTags started empty
    // and an offline edit hid its own selected tags.
    var allTags by remember {
        mutableStateOf(
            (repo.cachedTags().orEmpty() +
                editRow?.tags.orEmpty().map { TagItem(it.id, it.name, it.hidden) })
                .distinctBy { it.id },
        )
    }
    var tagRefresh by remember { mutableIntStateOf(0) }
    var tagsFailed by remember { mutableStateOf(false) }
    var selectedTagIds by remember { mutableStateOf(editRow?.tags.orEmpty().map { it.id }) }
    var tagPromptOpen by remember { mutableStateOf(false) }
    var locFix by remember {
        mutableStateOf(
            editRow?.let {
                val la = it.latitude
                val lo = it.longitude
                if (la != null && lo != null && (la != 0.0 || lo != 0.0)) LocationFix(la, lo) else null
            }
        )
    }
    // Offline queue (0.92.21): one stable dedupe session per form save, and
    // one stable upload session per offline-picked photo (tempId -> session).
    val saveSession = remember { UUID.randomUUID().toString() }
    val localPhotoSessions = remember { mutableStateMapOf<Long, String>() }
    var locBusy by remember { mutableStateOf(false) }
    var locError by remember { mutableStateOf<String?>(null) }
    var pictures by remember { mutableStateOf(editRow?.pictures.orEmpty()) }
    var leavingIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var catRefresh by remember { mutableIntStateOf(0) }
    var accRefresh by remember { mutableIntStateOf(0) }
    var lastCatType by remember { mutableIntStateOf(-1) }
    // Types already re-fetched from the server since this sheet opened. The
    // persisted picker cache is painted first, but it has no expiry and no
    // other invalidation survives a process restart, so an edit made anywhere
    // else (web app, another device, a Manage save the process never got to
    // clean up after) would otherwise stay on screen forever.
    val catsRevalidated = remember { mutableSetOf<Int>() }
    // 0.109.2: cross-instance invalidation. Manage (Settings or the in-sheet
    // dialog) bumps these revisions after category/tag/account writes; bumping
    // the existing refresh keys force-reloads the pickers while the manual-
    // refresh branches prune dead ids and leave typed input alone.
    val configRev = io.github.osamaxz0.ezbooknative.core.LedgerBus.configRevision
    val accountsRev = io.github.osamaxz0.ezbooknative.core.LedgerBus.accountsRevision
    var seenConfigRev by remember { mutableIntStateOf(configRev) }
    var seenAccountsRev by remember { mutableIntStateOf(accountsRev) }
    LaunchedEffect(configRev) {
        if (configRev != seenConfigRev) {
            seenConfigRev = configRev
            catRefresh++
            tagRefresh++
        }
    }
    LaunchedEffect(accountsRev) {
        if (accountsRev != seenAccountsRev) {
            seenAccountsRev = accountsRev
            accRefresh++
        }
    }
    var prefillMinor by remember {
        // Seeded from the row so the amount formats as soon as accounts arrive,
        // without waiting for `get.json`.
        mutableStateOf(editRow?.sourceAmount)
    }
    var amountReady by remember { mutableStateOf(editRow != null) }
    var prefillDestMinor by remember { mutableStateOf(editRow?.destinationAmount) }
    var destAmountReady by remember {
        mutableStateOf(editRow != null && editRow.destinationAmount != null)
    }
    var existingPictureIds by remember { mutableStateOf(editRow?.pictures.orEmpty().mapTo(mutableSetOf()) { it.id }) }
    var pictureBusy by remember { mutableStateOf(false) }
    var pictureError by remember { mutableStateOf<String?>(null) }
    var confirmLocationSave by remember { mutableStateOf(false) }
    // P3: discard confirmation. `discardConfirmOpen` participates in overlayOpen so
    // Back is swallowed while the dialog is up. `baseline` is the settled snapshot
    // of the form; `prefilling` guards async writes so they never read as edits.
    var discardConfirmOpen by remember { mutableStateOf(false) }
    var baseline by remember { mutableStateOf<QuickAddBaseline?>(null) }
    var prefilling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Multi-select since 0.94.2 (owner: the picker "only selects one picture
    // so I gotta select add photo" per photo). GetMultipleContents keeps the
    // same system picker; each pick is decoded/uploaded in order and the
    // batch stops at MAX_PICTURE_COUNT (leftovers are reported, not dropped
    // silently). One failure does not sink the rest of the batch.
    val picturePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents(),
    ) { uris: List<Uri> ->
        if (uris.isEmpty() || pictureBusy || pictures.size >= MAX_PICTURE_COUNT) return@rememberLauncherForActivityResult
        pictureBusy = true
        pictureError = null
        scope.launch {
            var added = 0
            var dropped = 0
            var firstError: String? = null
            try {
                for (uri in uris) {
                    if (pictures.size >= MAX_PICTURE_COUNT) {
                        dropped++
                        continue
                    }
                    try {
                        val jpeg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            compressPicture(ctx, uri)
                        }
                        if (NetState.validated && !localScope) {
                            val currentApi = Api(store)
                            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                currentApi.uploadTransactionPicture(jpeg)
                            }
                            val id = result.optString("pictureId", "0").toLongOrNull()
                                ?: error("Upload returned an invalid picture id")
                            val originalUrl = result.optString("originalUrl")
                            val url = currentApi.pictureUrl(originalUrl, store.token)
                                ?: error("Upload returned an invalid picture URL")
                            pictures = pictures + TxPicture(id, originalUrl, url)
                        } else {
                            // Offline queue (0.92.21): hold the bytes locally under a
                            // negative temp picture id; the queued op uploads it (with
                            // this stable session id) when it pushes.
                            val file = File(pendingPhotoDir(ctx), UUID.randomUUID().toString() + ".jpg")
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { file.writeBytes(jpeg) }
                            val tempId = -System.nanoTime()
                            localPhotoSessions[tempId] = UUID.randomUUID().toString()
                            pictures = pictures + TxPicture(tempId, file.absolutePath, "file://" + file.absolutePath)
                        }
                        added++
                    } catch (t: Throwable) {
                        if (t is kotlinx.coroutines.CancellationException) throw t
                        if (firstError == null) firstError = FriendlyError.of(t, "Could not upload the photo.")
                        Debug.log("quickadd", t)
                    }
                }
                pictureError = when {
                    dropped > 0 -> "Photo limit reached \u2014 remove a photo to add another."
                    else -> firstError
                }
            } finally {
                pictureBusy = false
            }
        }
    }

    // A fix is only ever captured on an explicit tap, and a stored fix is never
    // replaced by the device's current position on its own.
    val grabLocation: () -> Unit = {
        if (!locBusy) {
            locBusy = true; locError = null
            scope.launch {
                try {
                    val fix = LocationGrab.oneShot(ctx)
                    if (fix != null) {
                        locFix = fix
                        Debug.log("quickadd", "location fix ${formatCoordinates(fix.latitude, fix.longitude)} ${fix.accuracyLabel ?: ""}")
                    } else {
                        locError = "No location fix yet. Check that location is on."
                    }
                } catch (t: Throwable) {
                    if (t is kotlinx.coroutines.CancellationException) throw t
                    locError = FriendlyError.of(t, "Could not get your location.")
                    Debug.log("quickadd", t)
                } finally { locBusy = false }
            }
        }
    }
    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) grabLocation() else locError = "Location permission denied."
    }
    val requestLocation: () -> Unit = {
        if (LocationGrab.hasAny(ctx)) {
            grabLocation()
        } else {
            locPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    // Snapshot of the current form, used for dirty detection.
    fun currentSnapshot(): QuickAddBaseline = QuickAddBaseline(
        type = type,
        amountText = amountText,
        destAmountText = destAmountText,
        sourceAcc = sourceAcc,
        destAcc = destAcc,
        category = category,
        note = note,
        dateText = dateText,
        timeText = timeText,
        selectedTagIds = selectedTagIds,
        locFix = locFix,
        pictures = pictures,
    )
    val dirty = baseline != null && !prefilling && currentSnapshot() != baseline
    // Any picker (or the discard dialog) swallows Back while it is up.
    val overlayOpen = pickerOpen || accountPicker != null || tagPromptOpen || discardConfirmOpen || calcTarget != null
    BackHandler(enabled = !overlayOpen) {
        if (dirty) discardConfirmOpen = true else onDone(false)
    }
    // Host scrim tap → same discard logic as Back / X.
    LaunchedEffect(closeNonce) {
        if (closeNonce == 0) return@LaunchedEffect
        if (discardConfirmOpen) return@LaunchedEffect
        if (dirty) discardConfirmOpen = true else onDone(false)
    }
    // Cache-first accounts: the picker must be populated on open, not after a
    // round trip. The cached list paints instantly; the network refresh lands
    // behind it (and `get.json` still confirms source/destination ids when
    // editing, since the row itself carries only account names).
    // Re-keyed on accRefresh so the empty-state "Refresh" button can reload
    // without re-running the prefill (which would clobber the user's selection),
    // and on accountsRefresh so the in-sheet Accounts screen's changes land
    // when it closes (0.104.6, B-11). `accountsSeeded` keeps that second path on
    // the manual-refresh branch: only the very first load prefills/snapshots.
    var accountsSeeded by remember { mutableStateOf(false) }
    // First online open per sheet re-fetches the account list behind the
    // already-painted cached list, matching the category revalidation.
    var accountsRevalidated by remember { mutableStateOf(false) }
    LaunchedEffect(accRefresh, accountsRefresh) {
        val initial = !accountsSeeded
        accountsSeeded = true
        // Settle the seeded form before any network wait (2.0.4): with the
        // server unreachable the fetch hangs, and a null baseline kept Save
        // disabled and later swallowed whatever was typed meanwhile.
        if (initial && baseline == null) baseline = currentSnapshot()
        try {
            // Offline with a cached list, the form is already seeded from it
            // (0.92.21) — a network attempt can only fail into a loadError
            // over a working form. Use the cache; a manual Refresh still tries.
            val cachedList = if (initial && (!NetState.validated || localScope)) {
                repo.cachedAccounts()
            } else null
            val revalidate = !accountsRevalidated && NetState.validated
            val list = cachedList?.map { it.toAccItem() }
                ?: repo.accounts(force = accRefresh > 0 || revalidate).map { it.toAccItem() }
            accountsRevalidated = true
            prefilling = true
            accounts = list
            val sourceBefore = sourceAcc
            val destBefore = destAcc
            if (initial) {
                if (editId == null) {
                    // Auto-pick only visible accounts: a hidden account left in
                    // store.lastAccount (or as the list tail) must never become
                    // a default source/destination for a new transaction.
                    val visible = list.filter { !it.hidden }
                    val visibleIds = visible.mapTo(mutableSetOf()) { it.id }
                    val remembered = store.lastAccount.takeIf { id -> id != 0L && id in visibleIds }
                    if (sourceAcc == null || sourceAcc !in visibleIds) {
                        sourceAcc = remembered ?: visible.firstOrNull()?.id
                    }
                    if (destAcc == null || destAcc !in visibleIds || destAcc == sourceAcc) {
                        destAcc = visible.lastOrNull { it.id != sourceAcc }?.id
                    }
                } else if (editRow != null) {
                    // Prefer the row's persisted account ids (0.92.21); fall
                    // back to name matching for rows stored before ids were
                    // kept. `get.json` below still confirms when reachable.
                    val srcId = editRow.sourceAccountId
                    val dstId = editRow.destinationAccountId
                    if (sourceAcc == null && srcId != null && list.any { it.id == srcId }) sourceAcc = srcId
                    if (destAcc == null && dstId != null && list.any { it.id == dstId }) destAcc = dstId
                    val srcName = editRow.accountName
                    val dstName = editRow.destinationAccountName
                    if (sourceAcc == null && srcName != null) sourceAcc = list.firstOrNull { it.name == srcName }?.id
                    if (destAcc == null && dstName != null) destAcc = list.firstOrNull { it.name == dstName }?.id
                }
                Debug.log("quickadd", "accounts loaded=${list.size} source=$sourceAcc dest=$destAcc")
            } else {
                // Manual refresh: don't re-prefill. Just prune account ids that no
                // longer exist so a deleted account can't be saved against.
                if (sourceAcc != null && list.none { it.id == sourceAcc }) sourceAcc = null
                if (destAcc != null && list.none { it.id == destAcc }) destAcc = null
                Debug.log("quickadd", "accounts refreshed=${list.size}")
            }
            loadError = null
            // Settle only what this effect itself changed (0.92.26, 2.0.4):
            // a preselect or a pruned dead id. Anything picked or typed while
            // the fetch was in flight stays dirty.
            baseline = baseline?.let {
                it.copy(
                    sourceAcc = if (sourceAcc != sourceBefore) sourceAcc else it.sourceAcc,
                    destAcc = if (destAcc != destBefore) destAcc else it.destAcc,
                )
            }
            prefilling = false
        } catch (t: Throwable) {
            prefilling = false
            if (t is kotlinx.coroutines.CancellationException) throw t
            // A failed refresh over a usable cached list is not a form error:
            // Save still works (and queues offline by design). Only surface
            // the failure when there is nothing to pick an account from.
            if (accounts.isEmpty()) loadError = FriendlyError.of(t)
            Debug.log("quickadd", t)
        }
    }

    var tagsRevalidated by remember { mutableStateOf(false) }
    LaunchedEffect(tagRefresh) {
        // Offline with a cached list the seed stands — no network attempt
        // that can only fail into an empty-looking picker (deadline batch).
        if (tagRefresh == 0 && (!NetState.validated || localScope) && repo.cachedTags() != null) {
            return@LaunchedEffect
        }
        try {
            val revalidate = !tagsRevalidated && NetState.validated
            allTags = repo.tags(force = tagRefresh > 0 || revalidate)
            tagsRevalidated = true
            tagsFailed = false
            Debug.log("quickadd", "tags loaded=${allTags.size}")
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            // Tags are optional for saving, but an empty cache + failed
            // fetch must not masquerade as "no tags exist" (three-way
            // empty state below).
            if (allTags.isEmpty()) tagsFailed = true
            Debug.log("quickadd", t)
        }
    }

    // Cancellable on type change: a stale fetch for the previous type can no
    // longer land after the prefill and prune the category it just set, which
    // left Save disabled until the user re-picked. keyed on catRefresh too so
    // the manage dialog can force a reload after adding a category.
    LaunchedEffect(type, catRefresh) {
        // A manual refresh (catRefresh bumped) keeps the same type, so it must
        // not re-baseline — otherwise the dirty flag would be wiped. A type
        // change settles only type+category into the baseline (0.92.26): the
        // category prune for the new type must not read as a user edit, but
        // text typed under the old type stays dirty — a full snapshot here
        // captured it and silently bypassed the P3 discard confirm.
        val manualRefresh = catRefresh > 0 && type == lastCatType
        lastCatType = type
        // Expense, income and transfer only — an adjustment is never opened here.
        if (type !in setOf(2, 3, 4)) {
            prefilling = true
            cats = emptyList(); category = null
            if (!manualRefresh) baseline = baseline?.copy(type = type, category = category)
            prefilling = false
            return@LaunchedEffect
        }
        // Paint whatever is already known before touching the network, so the
        // picker opens populated instead of empty for a round trip. A type
        // with no cache must clear the previous list (0.92.22): Income used
        // to keep showing Expense categories offline, and the picker would
        // select a category the server rejects for that transaction type.
        cats = repo.cachedCategories(type) ?: emptyList()
        // Prune a category the list does not hold, and settle a type switch.
        // A category the user picked stays dirty (2.0.4).
        fun settleCategory(list: List<CatItem>) {
            val before = category
            // An empty list means nothing was fetched: pruning then would wipe
            // a valid edit prefill and save with no category at all.
            if (category != null && list.isNotEmpty() && list.none { it.id == category }) category = null
            if (!manualRefresh) {
                baseline = baseline?.let {
                    val own = it.type != type || category != before
                    it.copy(type = type, category = if (own) category else it.category)
                }
            }
        }
        // Serverless scope: the seeded cache above is the whole list — there
        // is no server to refresh from, so settle the baseline and stop.
        if (localScope) {
            prefilling = true
            if (!manualRefresh) baseline = baseline?.copy(type = type, category = category)
            prefilling = false
            return@LaunchedEffect
        }
        if (cats.isNotEmpty()) settleCategory(cats)
        // Transfers need a real TRANSFER (type 3) category: the server rejects a
        // transfer whose category is missing, deleted, or of another type.
        val ct = when (type) {
            2 -> 1
            4 -> 3
            else -> 2
        }
        try {
            // Stale-while-revalidate: the cached list above is already on
            // screen; the first online open per type re-fetches behind it.
            val revalidate = type !in catsRevalidated && NetState.validated
            val list = repo.categories(
                type,
                force = catRefresh > 0 || revalidate || repo.cachedCategories(type) == null,
            )
            catsRevalidated += type
            prefilling = true
            cats = list
            settleCategory(list)
            loadError = null
            Debug.log("quickadd", "categories type=$ct loaded=${list.size}")
            prefilling = false
        } catch (t: Throwable) {
            prefilling = false
            if (t is kotlinx.coroutines.CancellationException) throw t
            // `cats` was seeded from this type's cache above; only a genuine
            // no-cache failure (nothing to pick, Save blocked) is an error.
            if (cats.isEmpty()) loadError = FriendlyError.of(t)
            Debug.log("quickadd", t)
        }
    }

    LaunchedEffect(editId, prefillNonce) {
        // Pending creates (negative ids, 0.92.21) exist only locally — the
        // seeded editRow IS the truth; a get.json round trip would just error.
        if (editId == null || editId < 0) return@LaunchedEffect
        // Offline edit: same reasoning — the seeded row is fully editable and
        // queues on save; the refresh attempt would only paint a loadError.
        // A local scope has no get.json to refresh from, either.
        if ((!NetState.validated || localScope) && editRow != null) return@LaunchedEffect
        try {
            val t = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { api.transactionGet(editId) }
            prefilling = true
            // What the user sees now; merged with the server values below.
            val current = currentSnapshot()
            // A type switch settles into the baseline (0.92.26), so compare
            // with the row: a switched type keeps its own category too.
            val typeSwitched = editRow != null && type != editRow.type
            val base = baseline ?: current
            type = t.optInt("type", 3)
            sourceAcc = t.optString("sourceAccountId", "0").toLongOrNull()?.takeIf { it > 0 } ?: sourceAcc
            destAcc = t.optString("destinationAccountId", "").toLongOrNull()
            // Formatted later, once the account (and its real currency/dp) is
            // known: formatting here guesses dp=2 whenever the accounts fetch
            // hasn't landed yet, and a non-2-decimal currency then never
            // re-parses → Save stuck disabled.
            prefillMinor = t.optLong("sourceAmount", 0)
            prefillDestMinor = if (t.has("destinationAmount") && !t.isNull("destinationAmount")) {
                t.optLong("destinationAmount", 0)
            } else null
            // Transfers keep a category — a transfer with no valid type-3
            // category is rejected with "transaction category not found".
            category = t.optString("categoryId", "").toLongOrNull()?.takeIf { it > 0 }
            note = t.optString("comment", "")
            // Editing must not silently re-date the transaction to "now".
            val epoch = t.optLong("time", 0L)
            if (epoch > 0L) {
                val off = t.optInt("utcOffset", Time.offsetMinutes())
                val ldt = Instant.ofEpochSecond(epoch)
                    .atOffset(ZoneOffset.ofTotalSeconds(off * 60))
                    .toLocalDateTime()
                dateText = ldt.toLocalDate().toString()
                timeText = ldt.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
            }
            // The tag set is replaced wholesale by modify.json, so the existing
            // ids must be loaded and resent or the save wipes them.
            val tagArr = t.optJSONArray("tags")
            selectedTagIds = if (tagArr == null) {
                emptyList()
            } else {
                List(tagArr.length()) { i -> tagArr.getJSONObject(i).idLong() }
            }
            // `get.json?with_pictures=true` returns the current set, and that is
            // the freshest source. The row handed in by the caller is the
            // fallback for a response that omits the key (older server builds).
            // Whichever is used must be resent: `modify.json` replaces the whole
            // set, so an empty list here deletes every photo on save.
            val fromRow = editTx?.pictures.orEmpty()
            val pictureArr = t.optJSONArray("pictures")
            pictures = if (pictureArr == null && fromRow.isNotEmpty()) {
                fromRow
            } else if (pictureArr == null) {
                emptyList()
            } else {
                buildList {
                    for (i in 0 until pictureArr.length()) {
                        val p = pictureArr.optJSONObject(i) ?: continue
                        val id = p.optString("pictureId", "0").toLongOrNull() ?: continue
                        val originalUrl = p.optString("originalUrl")
                        api.pictureUrl(originalUrl, store.token)?.let {
                            add(TxPicture(id, originalUrl, it))
                        }
                    }
                }
            }
            existingPictureIds = pictures.mapTo(mutableSetOf()) { it.id }
            // A stored fix is resent as-is; it is never replaced by the device's
            // current position. No geoLocation in the response means none stored.
            val geo = t.optJSONObject("geoLocation")
            locFix = geo?.let {
                val la = it.optDouble("latitude", 0.0)
                val lo = it.optDouble("longitude", 0.0)
                if (la != 0.0 || lo != 0.0) LocationFix(la, lo) else null
            }
            Debug.log("quickadd", "edit prefill tags=${selectedTagIds.size} geo=${locFix != null}")
            Debug.log("quickadd", "edit prefilled id=$editId type=$type src=$sourceAcc dst=$destAcc cat=${t.optString("categoryId")} category=${category} minor=$prefillMinor accounts=${accounts.size} tags=${selectedTagIds.size} hasPictures=${pictures.size}")
            loadError = null
            editing = true
            // `get.json` does not write the amount fields (their one-time
            // format effects do), so the server side of those is [base].
            val server = currentSnapshot().copy(
                amountText = base.amountText,
                destAmountText = base.destAmountText,
            )
            val merged = mergePrefill(current, base, server)
            type = if (typeSwitched) current.type else merged.type
            category = if (typeSwitched) current.category else merged.category
            amountText = merged.amountText
            destAmountText = merged.destAmountText
            sourceAcc = merged.sourceAcc
            destAcc = merged.destAcc
            note = merged.note
            dateText = merged.dateText
            timeText = merged.timeText
            selectedTagIds = merged.selectedTagIds
            locFix = merged.locFix
            pictures = merged.pictures
            baseline = server
            prefilling = false
        } catch (t: Throwable) {
            prefilling = false
            if (t is kotlinx.coroutines.CancellationException) throw t
            // With a seeded row the form stays editable/savable (the save
            // path reports real failures); only a row-less open needs the
            // error line when prefill can't land.
            if (editRow == null) loadError = FriendlyError.of(t)
            Debug.log("quickadd", t)
        }
    }

    // Reconnect: resync the picker lists from the server (cached copies stay
    // on screen until the fresh ones land) and retry a failed loader once so
    // a loadError from a genuinely missing cache clears itself instead of
    // sticking until Retry (0.92.29). Accounts/categories settle only their
    // own baseline fields (0.92.26), but a prefill re-run would clobber typed
    // edits — only when clean.
    var wasValidated by remember { mutableStateOf(NetState.validated) }
    LaunchedEffect(NetState.validated) {
        val nowValidated = NetState.validated
        if (nowValidated && !wasValidated) {
            loadError = null
            accRefresh++
            catRefresh++
            tagRefresh++
            if (!dirty) prefillNonce++
        } else if (nowValidated && loadError != null) {
            loadError = null
            accRefresh++
            catRefresh++
            if (!dirty) prefillNonce++
        }
        wasValidated = nowValidated
    }

    // The row-seeded amount already used `repo.currency` for its decimal
    // places. Once the source account's real currency is known, re-format
    // exactly once with that dp — but never touch the field again afterwards,
    // so a user who starts typing before the accounts land isn't clobbered.
    LaunchedEffect(accounts, prefillMinor, sourceAcc) {
        val minor = prefillMinor
        if (minor != null && accounts.isNotEmpty()) {
            // Both sides come from the same resolution rule, so "different
            // scale" can only mean different currencies, never "unknown" vs
            // "unknown".
            val cur = accounts.firstOrNull { it.id == sourceAcc }?.currency.orEmpty()
            val wantDp = Money.decimalPlaceFor(cur)
            val haveDp = repo.decimalPlace ?: 2
            if (!amountReady || wantDp != haveDp) {
                prefilling = true
                amountText = Money(minor, wantDp).format(grouped = false, mask = false)
                amountReady = true
                // Settle only the reformatted amount (0.92.26), never a full
                // snapshot — anything typed in the meantime stays dirty.
                baseline = baseline?.copy(amountText = amountText)
                prefilling = false
            }
        }
    }

    // Same one-time re-format for the destination amount at the
    // destination account's own scale (edit prefill only — creates have
    // no stored destination amount to re-format; the mirror effect below
    // seeds those from the source amount until the user edits them).
    LaunchedEffect(accounts, prefillDestMinor, destAcc) {
        val minor = prefillDestMinor
        if (minor != null && accounts.isNotEmpty()) {
            val cur = accounts.firstOrNull { it.id == destAcc }?.currency.orEmpty()
            val wantDp = Money.decimalPlaceFor(cur)
            val haveDp = repo.decimalPlace ?: 2
            if (!destAmountReady || wantDp != haveDp) {
                prefilling = true
                destAmountText = Money(minor, wantDp).format(grouped = false, mask = false)
                destAmountReady = true
                baseline = baseline?.copy(destAmountText = destAmountText)
                prefilling = false
            }
        }
    }

    val acc = accounts.firstOrNull { it.id == sourceAcc }
    // Empty until the account list arrives — never a guessed code, so the
    // amount field simply shows no unit rather than the wrong one.
    val accCurrency = acc?.currency.orEmpty()
    val dp = Money.decimalPlaceFor(accCurrency)
    val parsed = remember(amountText, dp) { Money.parse(amountText, dp) }
    // Amount validation (0.92.12, bughunt findings 2+3): the field's regex
    // already restricts input to digits/one dot/leading minus, so a parse
    // failure here is either too many decimals or Long overflow — say
    // which, in the field, instead of silently disabling Save. Zero and
    // negative amounts parse fine but are never valid in this form (the
    // type carries the sign; adjustments, which may be signed, live in
    // AdjustSheet and are untouched). Merely incomplete input (empty,
    // "-", ".") shows no error — it is still being typed.
    val amountHasDigit = amountText.any { it.isDigit() }
    val amountProblem: String? = when {
        !amountHasDigit -> null
        parsed == null -> {
            val frac = amountText.substringAfter(".", "")
            if (frac.length > dp) "Use at most $dp decimal ${if (dp == 1) "place" else "places"}"
            else "Amount is too large"
        }
        parsed.minor <= 0 -> "Amount must be greater than 0"
        else -> null
    }

    // Cross-currency transfer (full multi-currency): both accounts known
    // and their normalised codes differ. Only then is the destination
    // amount editable — upstream requires equal amounts for same-currency
    // transfers but accepts an unequal destinationAmount across
    // currencies (services/transactions.go, v2.2.0). Blank/unknown codes
    // never count as "cross": the old equal-amounts path stands.
    val dstAccItem = accounts.firstOrNull { it.id == destAcc }
    val dstCurrency = dstAccItem?.currency.orEmpty()
    val dstDp = Money.decimalPlaceFor(dstCurrency)
    val srcKey = LedgerRepo.currencyKey(accCurrency)
    val dstKey = LedgerRepo.currencyKey(dstCurrency)
    val crossCurrency = type == 4 && destAcc != null && destAcc != sourceAcc &&
        srcKey.isNotEmpty() && dstKey.isNotEmpty() && srcKey != dstKey
    val parsedDest = remember(destAmountText, dstDp) { Money.parse(destAmountText, dstDp) }
    val destProblem: String? = when {
        !crossCurrency -> null
        destAmountText.none { it.isDigit() } -> null
        parsedDest == null -> {
            val frac = destAmountText.substringAfter(".", "")
            if (frac.length > dstDp) "Use at most $dstDp decimal ${if (dstDp == 1) "place" else "places"}"
            else "Amount is too large"
        }
        parsedDest.minor <= 0 -> "Amount must be greater than 0"
        else -> null
    }

    // A different destination account is a different editing session for
    // the Received amount: forget the touched flag so the seed mirrors
    // the source amount at the new account's scale again.
    LaunchedEffect(destAcc) { destTouched = false }

    // Seed (never convert): until the user edits Received themselves, it
    // mirrors the source figure re-parsed at the destination scale — an
    // explicit editable starting point, not an exchange-rate claim.
    // Edit prefills (prefillDestMinor != null) are never overwritten.
    LaunchedEffect(parsed?.minor, dstDp, crossCurrency, destTouched, prefillDestMinor) {
        val minor = parsed?.minor
        if (crossCurrency && !destTouched && prefillDestMinor == null && minor != null && minor > 0) {
            prefilling = true
            destAmountText = Money(minor, dstDp).format(grouped = false, mask = false)
            baseline = baseline?.copy(destAmountText = destAmountText)
            prefilling = false
        }
    }

    // The pickers are overlays, not another screen: the form stays composed
    // underneath and gets blurred + dimmed while a menu is up. Haze does the
    // real blur — `Modifier.blur` is a no-op below API 31.
    val hazeState = rememberHazeState()

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
            topBar = {
                if (shortWindow) {
                    // Compact bar: same controls, half the vertical cost.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { if (dirty) discardConfirmOpen = true else onDone(false) },
                            modifier = Modifier.semantics { contentDescription = "Close" },
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (editing) "Edit transaction" else "New transaction",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    TopAppBar(
                        title = { Text(if (editing) "Edit transaction" else "New transaction") },
                        navigationIcon = {
                            IconButton(
                                onClick = { if (dirty) discardConfirmOpen = true else onDone(false) },
                                modifier = Modifier.semantics { contentDescription = "Close" },
                            ) { Icon(Icons.Rounded.Close, contentDescription = null) }
                        },
                        // This form is a bottom sheet now, so it starts below the
                        // status bar: the default inset would double-pad it.
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    )
                }
            },
        ) { pad ->
                // Transfers need a distinct destination (the server rejects a
                // transfer to the same account) and a real TRANSFER category;
                // income/expense need a category.
                // Gated on the P3 `dirty` flag in edit mode: with the form still
                // equal to the loaded row the button stays grayed out — the
                // server would answer 400 "nothing will be updated", and a
                // disabled button is what that state actually is.
                val canSave = !busy && parsed != null && parsed.minor > 0 && sourceAcc != null &&
                    category != null &&
                    (!editing || dirty) &&
                    (type != 4 || (destAcc != null && destAcc != sourceAcc)) &&
                    (!crossCurrency || (parsedDest != null && parsedDest.minor > 0))
                val doSave: () -> Unit = doSave@{
                    if (busy) return@doSave
                    val amount = parsed?.takeIf { it.minor > 0 } ?: return@doSave
                    busy = true; msg = null
                    scope.launch {
                        // Offline queue (0.92.21): filled once the body exists so
                        // the catch path (raced offline mid-save) can queue the
                        // exact same save instead of losing the form.
                        var pendingBody: JSONObject? = null
                        var pendingTz = 0
                        var pendingTime = 0L
                        var pendingAmount = 0L
                        var pendingDestAmount = 0L
                        // Latched once the save has gone through: the sheet is closing
                        // and a second tap must never start another save (a local save
                        // has no server-side session dedupe - double-tap created two rows).
                        var saved = false
                        suspend fun queueSaveOrMsg() {
                            val body = pendingBody ?: error("no save body")
                            val locals = pictures.filter { it.id < 0 }.map { pic ->
                                PendingPhoto(
                                    pic.id, pic.originalUrl,
                                    localPhotoSessions[pic.id] ?: UUID.randomUUID().toString(),
                                )
                            }
                            fun optimisticRow(id: Long, presentation: Tx?): Tx {
                                val srcAcc = accounts.firstOrNull { it.id == sourceAcc }
                                val dstAcc = accounts.firstOrNull { it.id == destAcc }
                                val cat = cats.firstOrNull { it.id == category }
                                val tagSource = if (allTags.isNotEmpty()) {
                                    allTags
                                } else {
                                    presentation?.tags.orEmpty().map { TagItem(it.id, it.name, it.hidden) }
                                }
                                return Tx(
                                    id = id, type = type, time = pendingTime,
                                    timeSequenceId = presentation?.timeSequenceId ?: 0,
                                    utcOffset = pendingTz, sourceAmount = pendingAmount,
                                    destinationAmount = if (type == 4) pendingDestAmount else null,
                                    categoryId = category,
                                    categoryName = cat?.displayName ?: presentation?.categoryName,
                                    categoryColor = cat?.color ?: presentation?.categoryColor,
                                    categoryIconId = cat?.iconId ?: presentation?.categoryIconId,
                                    categoryIconType = cat?.iconType ?: presentation?.categoryIconType ?: 0,
                                    categoryIconUrl = cat?.iconUrl ?: presentation?.categoryIconUrl,
                                    accountName = srcAcc?.name ?: presentation?.accountName,
                                    accountColor = srcAcc?.color ?: presentation?.accountColor,
                                    accountIconId = srcAcc?.iconId ?: presentation?.accountIconId,
                                    accountIconType = srcAcc?.iconType ?: presentation?.accountIconType ?: 0,
                                    accountIconUrl = srcAcc?.iconUrl ?: presentation?.accountIconUrl,
                                    destinationAccountName = dstAcc?.name ?: presentation?.destinationAccountName,
                                    destinationAccountColor = dstAcc?.color ?: presentation?.destinationAccountColor,
                                    destinationAccountIconId = dstAcc?.iconId ?: presentation?.destinationAccountIconId,
                                    destinationAccountIconType = dstAcc?.iconType ?: presentation?.destinationAccountIconType ?: 0,
                                    destinationAccountIconUrl = dstAcc?.iconUrl ?: presentation?.destinationAccountIconUrl,
                                    comment = note, editable = true,
                                    latitude = locFix?.latitude, longitude = locFix?.longitude,
                                    tags = tagSource.filter { it.id in selectedTagIds }
                                        .map { TxTag(it.id, it.name, it.hidden) },
                                    pictures = pictures,
                                    sourceAccountId = sourceAcc,
                                    destinationAccountId = if (type == 4) destAcc else null,
                                    sourceCurrency = LedgerRepo.normalisedCode(srcAcc?.currency),
                                    destinationCurrency = LedgerRepo.normalisedCode(dstAcc?.currency),
                                )
                            }
                            val queuedTitle: String
                            when {
                                editing && editId != null && editId < 0 -> {
                                    repo.queueReplaceCreate(editId, body, locals, optimisticRow(editId, editRow))
                                    queuedTitle = "Saved on this device"
                                }
                                editing -> {
                                    val base = repo.mirror.readTx(repo.scopeKey, editId!!) ?: editRow
                                        ?: error("Edited row not found")
                                    repo.queueUpdate(base, body, locals, optimisticRow(editId, base))
                                    queuedTitle = "Saved on this device"
                                }
                                else -> {
                                    repo.queueCreate(body, saveSession, locals) { tid -> optimisticRow(tid, null) }
                                    queuedTitle = "Added on this device"
                                }
                            }
                            store.lastAccount = sourceAcc!!
                            if (category != null) store.lastCategory = category!!
                            val catName = cats.firstOrNull { it.id == category }?.displayName
                            val detail = buildList {
                                catName?.let { add(it) }
                                acc?.name?.let { add(it) }
                                if (type == 4) accounts.firstOrNull { it.id == destAcc }?.name?.let { add("→ $it") }
                            }.joinToString("  ·  ")
                            onSaved(
                                NoticeInfo(
                                    title = queuedTitle,
                                    detail = if (detail.isNotEmpty()) "$detail · syncs when online" else "Syncs when online",
                                    positive = type == 2,
                                    amountMinor = pendingAmount,
                                    amountDp = dp,
                                    amountCurrency = accCurrency,
                                ),
                            )
                            onDone(true)
                            saved = true
                        }
                        try {
                            val tzOff = Time.offsetMinutes()
                            val parsedTime: Long = try {
                                val ldate = LocalDate.parse(dateText.trim().ifBlank { LocalDate.now().toString() })
                                val ltime = LocalTime.parse(timeText.trim().ifBlank { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) })
                                val ldt = LocalDateTime.of(ldate, ltime)
                                ldt.toEpochSecond(ZoneOffset.ofTotalSeconds(tzOff * 60))
                            } catch (e: Exception) {
                                msg = "Bad date/time format (use YYYY-MM-DD and HH:mm)."; busy = false; throw e
                            }
                            val body = JSONObject().apply {
                                put("type", type)
                                val cId = category
                                // Omitted means "no category" server-side. Transfers
                                // require a TRANSFER category, income/expense require
                                // their own type.
                                if (cId != null) put("categoryId", cId.toString())
                                put("time", parsedTime)
                                put("utcOffset", tzOff)
                                put("sourceAccountId", sourceAcc.toString())
                                put("sourceAmount", amount.minor)
                                if (type == 4) {
                                    put("destinationAccountId", destAcc.toString())
                                    // Cross-currency: the user's Received figure
                                    // at the destination's scale. Same-currency:
                                    // equal amounts, exactly as before (the
                                    // server requires it there).
                                    put(
                                        "destinationAmount",
                                        if (crossCurrency) parsedDest?.minor ?: amount.minor else amount.minor,
                                    )
                                }
                                put("comment", note)
                                // Always send the full set: modify.json replaces it,
                                // and an empty array deliberately clears the tags.
                                val tagIdsOut = org.json.JSONArray()
                                selectedTagIds.forEach { tagIdsOut.put(it.toString()) }
                                put("tagIds", tagIdsOut)
                                val pictureIds = org.json.JSONArray()
                                pictures.forEach { pictureIds.put(it.id.toString()) }
                                put("pictureIds", pictureIds)
                                put("hideAmount", false)
                                // Omitted geoLocation is how the server is told to
                                // forget a stored point; never send 0,0 instead.
                                locFix?.let { fix ->
                                    put(
                                        "geoLocation",
                                        JSONObject()
                                            .put("latitude", fix.latitude)
                                            .put("longitude", fix.longitude),
                                    )
                                }
                                if (editing) put("id", editId.toString())
                                // Stable per-form dedupe session (0.92.21): a
                                // retry of this same save replays, never duplicates.
                                if (!editing) put("clientSessionId", saveSession)
                            }
                            pendingBody = body; pendingTz = tzOff; pendingTime = parsedTime; pendingAmount = amount.minor
                            pendingDestAmount = if (crossCurrency) {
                                parsedDest?.minor ?: amount.minor
                            } else {
                                amount.minor
                            }
                            if (!localScope &&
                                (!NetState.validated || (editing && editId != null && editId < 0))
                            ) {
                                queueSaveOrMsg()
                                return@launch
                            }
                            val savedRow = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                if (localScope) {
                                    // Serverless (storage agent's typed core): build the
                                    // Tx from form state (optimisticRow's fields, inlined
                                    // \u2014 that helper is scoped to the queue path) and
                                    // write it locally; no server row to patch back.
                                    val srcAcc = accounts.firstOrNull { it.id == sourceAcc }
                                    val dstAcc = accounts.firstOrNull { it.id == destAcc }
                                    val cat = cats.firstOrNull { it.id == category }
                                    val localTx = Tx(
                                        id = if (editing) editId ?: 0 else 0, type = type, time = pendingTime,
                                        timeSequenceId = editRow?.timeSequenceId ?: 0,
                                        utcOffset = pendingTz, sourceAmount = pendingAmount,
                                        destinationAmount = if (type == 4) pendingDestAmount else null,
                                        categoryId = category,
                                        categoryName = cat?.displayName ?: editRow?.categoryName,
                                        categoryColor = cat?.color ?: editRow?.categoryColor,
                                        categoryIconId = cat?.iconId ?: editRow?.categoryIconId,
                                        categoryIconType = cat?.iconType ?: editRow?.categoryIconType ?: 0,
                                        categoryIconUrl = cat?.iconUrl ?: editRow?.categoryIconUrl,
                                        accountName = srcAcc?.name ?: editRow?.accountName,
                                        accountColor = srcAcc?.color ?: editRow?.accountColor,
                                        accountIconId = srcAcc?.iconId ?: editRow?.accountIconId,
                                        accountIconType = srcAcc?.iconType ?: editRow?.accountIconType ?: 0,
                                        accountIconUrl = srcAcc?.iconUrl ?: editRow?.accountIconUrl,
                                        destinationAccountName = dstAcc?.name ?: editRow?.destinationAccountName,
                                        destinationAccountColor = dstAcc?.color ?: editRow?.destinationAccountColor,
                                        destinationAccountIconId = dstAcc?.iconId ?: editRow?.destinationAccountIconId,
                                        destinationAccountIconType = dstAcc?.iconType ?: editRow?.destinationAccountIconType ?: 0,
                                        destinationAccountIconUrl = dstAcc?.iconUrl ?: editRow?.destinationAccountIconUrl,
                                        comment = note, editable = true,
                                        latitude = locFix?.latitude, longitude = locFix?.longitude,
                                        tags = allTags.filter { it.id in selectedTagIds }
                                            .map { TxTag(it.id, it.name, it.hidden) },
                                        pictures = pictures,
                                        sourceAccountId = sourceAcc,
                                        destinationAccountId = if (type == 4) destAcc else null,
                                        sourceCurrency = LedgerRepo.normalisedCode(srcAcc?.currency),
                                        destinationCurrency = LedgerRepo.normalisedCode(dstAcc?.currency),
                                    )
                                    if (editing) repo.modifyTransaction(localTx) else repo.addTransaction(localTx)
                                    null
                                } else if (editing) {
                                    api.modifyTransaction(body)
                                } else {
                                    api.createTransaction(body)
                                }
                            }
                            // The response is the stored row, so the mirror gets it
                            // now: the open list, the totals and the other tabs are
                            // right on the way out of the sheet rather than after
                            // the month refetch. A patch that fails to parse is not
                            // a failed save — the refetch still lands the row.
                            // (Local saves return null here: repo already wrote rows.)
                            if (savedRow != null) runCatching { onServerRow(savedRow) }
                            store.lastAccount = sourceAcc!!
                            if (category != null) store.lastCategory = category!!
                            val cur = accCurrency
                            val catName = cats.firstOrNull { it.id == category }?.displayName
                            val detail = buildList {
                                catName?.let { add(it) }
                                acc?.name?.let { add(it) }
                                if (type == 4) accounts.firstOrNull { it.id == destAcc }?.name?.let { add("→ $it") }
                            }.joinToString("  ·  ")
                            Debug.log("quickadd", "saved type=$type amount=${amount.minor} category=$category editing=$editing")
                            onSaved(
                                NoticeInfo(
                                    title = if (editing) "Transaction updated" else "Transaction added",
                                    detail = detail,
                                    positive = type == 2,
                                    amountMinor = amount.minor,
                                    amountDp = dp,
                                    amountCurrency = cur,
                                ),
                            )
                            onDone(true)
                            saved = true
                        } catch (t: Throwable) {
                            if (pendingBody != null && !localScope &&
                                !(editing && editId != null && editId < 0) &&
                                (t is OfflineException || isRetryableServerFailure(t))
                            ) {
                                // Offline / server unreachable (including a dead
                                // server while the phone still has internet): queue
                                // the exact same save. Real validation refusals
                                // (4xx) are not retryable and surface to the user.
                                runCatching { queueSaveOrMsg() }
                                    .onFailure { msg = FriendlyError.of(it) }
                            } else {
                                msg = FriendlyError.of(t)
                            }
                            Debug.log("quickadd", "save failed: ${t::class.simpleName}: ${t.message}")
                            Debug.log("quickadd", t)
                        } finally { if (!saved) busy = false }
                    }
                }
            Column(
                Modifier
                    .padding(pad)
                    .fillMaxSize()
                    // imePadding before the scroll/footer split: it shrinks the
                    // whole sheet (scroll viewport + pinned footer) above the
                    // IME, not just the scrollable area behind the keyboard.
                    .imePadding(),
            ) {
            val formScroll = rememberScrollState()
            val formCanScroll by remember { derivedStateOf { formScroll.canScrollForward } }
            val formFadeColor = MaterialTheme.colorScheme.surface
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(formScroll)
                    // Scroll affordance (B-10): content continues under this
                    // edge, so the next field fades out instead of ending
                    // half-clipped above the pinned Save footer.
                    .drawWithContent {
                        drawContent()
                        if (formCanScroll) {
                            val fade = 20.dp.toPx()
                            drawRect(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, formFadeColor),
                                    startY = size.height - fade,
                                    endY = size.height,
                                ),
                                topLeft = Offset(0f, size.height - fade),
                                size = Size(size.width, fade),
                            )
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = if (shortWindow) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (shortWindow) 12.dp else QuickAddSectionGap),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(QuickAddGap)) {
                    Text("Type", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    EzSegmentedTabs(
                        labels = listOf("Expense", "Income", "Transfer"),
                        selectedIndex = when (type) {
                            2 -> 1
                            4 -> 2
                            else -> 0
                        },
                        onSelect = { index ->
                            val next = when (index) {
                                1 -> 2
                                2 -> 4
                                else -> 3
                            }
                            type = next
                            category = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        labelStyle = MaterialTheme.typography.labelMedium,
                    )
                }
                // Balance adjustments are NOT a transaction type in this form.
                // The server only accepts an adjustment as the account's
                // newest transaction, so it is started from the account
                // itself (AdjustSheet), where the time is pinned to now.

                val biv1 = remember { BringIntoViewRequester() }

                val bivScope1 = rememberCoroutineScope()
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        // A comma is a decimal point to half the world; it used
                        // to be dropped silently, keeping "12" from "12,50"
                        // (R3-03).
                        val it = raw.replace(',', '.')
                        if (it.matches(Regex("^-?\\d*\\.?\\d*$"))) amountText = it
                    },
                    label = { Text("Amount") },
                    isError = amountProblem != null,
                    supportingText = amountProblem?.let { problem -> { Text(problem) } },
                    suffix = if (accCurrency.isBlank()) null else ({ Text(accCurrency, style = MaterialTheme.typography.labelLarge) }),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                calcAnchor = amountFieldRect.takeIf { it != Rect.Zero }
                                calcTarget = CalcField.Amount
                            },
                            modifier = Modifier.semantics { contentDescription = "Open calculator" },
                        ) {
                            Icon(CalculateIcon, contentDescription = null)
                        }
                    },
                    textStyle = MaterialTheme.typography.headlineSmall,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                        .anchorBoundsInScreen { amountFieldRect = it }
                        .bringIntoViewRequester(biv1)
                    .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } }
                )

                // Received amount — cross-currency transfers only. The
                // destination figure is the user's own number at the
                // destination account's scale; nothing is converted.
                if (crossCurrency) {
                    OutlinedTextField(
                        value = destAmountText,
                        onValueChange = { raw ->
                            // Comma decimal, same as Amount (R3-03).
                            val it = raw.replace(',', '.')
                            if (it.matches(Regex("^-?\\d*\\.?\\d*$"))) {
                                destAmountText = it
                                destTouched = true
                            }
                        },
                        label = { Text("Received") },
                        isError = destProblem != null,
                        supportingText = destProblem?.let { problem -> { Text(problem) } },
                        suffix = if (dstCurrency.isBlank()) null else ({ Text(dstCurrency, style = MaterialTheme.typography.labelLarge) }),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    calcAnchor = destFieldRect.takeIf { it != Rect.Zero }
                                    calcTarget = CalcField.Received
                                },
                                modifier = Modifier.semantics { contentDescription = "Open calculator" },
                            ) {
                                Icon(CalculateIcon, contentDescription = null)
                            }
                        },
                        textStyle = MaterialTheme.typography.headlineSmall,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .anchorBoundsInScreen { destFieldRect = it },
                    )
                }

                // Account section: one full-width field for expense/income;
                // switching to transfer shrinks it into "From" while the swap
                // button and "To" slot open smoothly on the right (motion
                // gate OFF = instant swap).
                val accountMotion = rememberMotionAllowed()
                val transferReveal by animateFloatAsState(
                    targetValue = if (type == 4) 1f else 0f,
                    animationSpec = if (accountMotion) {
                        spring(dampingRatio = 0.9f, stiffness = 380f)
                    } else {
                        snap()
                    },
                    label = "accountTransferReveal",
                )
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val reveal = transferReveal.coerceIn(0f, 1f)
                    val swapSize = 36.dp
                    val field = (maxWidth - swapSize) / 2
                    val swapSlot = swapSize * reveal
                    val toSlot = field * reveal
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f)) {
                            AccountField(
                                accounts = accounts,
                                selected = sourceAcc,
                                label = if (type == 4) "From" else "Account",
                                onOpen = {
                                    Debug.log("quickadd", "open account picker slot=Source (${accounts.size} loaded)")
                                    accountPicker = AccountSlot.Source
                                },
                            )
                        }
                        if (reveal > 0.001f) {
                            // Swap occupies its own slot between the equal
                            // halves; the slot, button scale and alpha all ease
                            // with the reveal so it never jumps or gets dragged
                            // to the right edge on the way out.
                            IconButton(
                                onClick = {
                                    val from = sourceAcc
                                    val to = destAcc
                                    if (from != null && to != null) {
                                        sourceAcc = to
                                        destAcc = from
                                        destTouched = false
                                    }
                                },
                                modifier = Modifier
                                    .width(swapSlot)
                                    .height(swapSize)
                                    .graphicsLayer {
                                        alpha = reveal
                                        val s = 0.65f + 0.35f * reveal
                                        scaleX = s
                                        scaleY = s
                                    },
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "Swap From and To",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (reveal > 0.001f) {
                            // Lay the destination field out at the closing
                            // slot width instead of sliding a wider field
                            // behind a clip: the outline, label and value
                            // stay whole at every frame (no half-drawn border
                            // or clipped letters) while the field opens from
                            // the right edge.
                            Box(
                                Modifier
                                    .width(toSlot)
                                    .graphicsLayer { alpha = reveal },
                            ) {
                                AccountField(
                                    accounts = accounts,
                                    selected = destAcc,
                                    label = "To",
                                    onOpen = {
                                        Debug.log("quickadd", "open account picker slot=Destination")
                                        accountPicker = AccountSlot.Destination
                                    },
                                )
                            }
                        }
                    }
                }

                if (type in setOf(2, 3, 4)) {
                    CategoryField(
                        cats = cats,
                        selected = category,
                        onOpen = {
                            Debug.log("quickadd", "open category picker (${cats.size} loaded)")
                            pickerOpen = true
                        },
                    )
                }

                // Equal 50/50 split, matching the From/To account row.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        OutlinedTextField(value = dateText, onValueChange = {}, readOnly = true, label = { Text("Date") }, placeholder = { Text("Tap to pick") }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().clearAndSetSemantics { }, singleLine = true)
                        Box(Modifier.matchParentSize().clickable(onClickLabel = "Pick date", role = Role.Button) { datePickerOpen = true }.semantics { contentDescription = "Date: $dateText" })
                    }
                    Box(Modifier.weight(1f)) {
                        val timeCtx = LocalContext.current
                        val timeShown = io.github.osamaxz0.ezbooknative.core.TimePrefs.display(timeCtx, timeText)
                        OutlinedTextField(
                            value = timeShown,
                            onValueChange = {}, readOnly = true, label = { Text("Time") },
                            placeholder = {
                                Text(if (io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(timeCtx)) "HH:mm" else "h:mm a")
                            },
                            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().clearAndSetSemantics { }, singleLine = true,
                        )
                        Box(Modifier.matchParentSize().clickable(onClickLabel = "Pick time", role = Role.Button) { timePickerOpen = true }.semantics { contentDescription = "Time: $timeShown" })
                    }
                }

                if (datePickerOpen) {
                    // DatePickerState millis are the UTC-midnight of a date by
                    // contract: the widget converts them to the local zone for
                    // display. Local-zoned midnight (atStartOfDay(systemDefault))
                    // is off by the UTC offset and painted as the wrong day —
                    // yesterday in UTC+3. Epoch-day × 86400000 is always
                    // UTC-midnight.
                    val initMillis = runCatching {
                        java.time.LocalDate.parse(dateText.ifBlank { java.time.LocalDate.now().toString() })
                            .toEpochDay() * 86_400_000L
                    }.getOrNull() ?: LocalDate.now().toEpochDay() * 86_400_000L
                    val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
                    DatePickerDialog(
                        onDismissRequest = { datePickerOpen = false },
                        confirmButton = {
                            TextButton(onClick = {
                                state.selectedDateMillis?.let { ms ->
                                    // Inverse of the UTC-midnight contract above —
                                    // never reroute this through the local zone or
                                    // the off-by-one comes back on confirm.
                                    dateText = LocalDate.ofEpochDay(ms / 86_400_000L).toString()
                                }
                                datePickerOpen = false
                            }) { Text("OK") }
                        },
                        dismissButton = {
                            TextButton(onClick = { datePickerOpen = false }) { Text("Cancel") }
                        },
                    ) { DatePicker(state) }
                }

                if (timePickerOpen) {
                    val ctx = LocalContext.current
                    val current = runCatching { LocalTime.parse(timeText.trim()) }.getOrDefault(LocalTime.now())
                    val state = rememberTimePickerState(
                        initialHour = current.hour,
                        initialMinute = current.minute,
                        is24Hour = io.github.osamaxz0.ezbooknative.core.TimePrefs.resolved24h(ctx),
                    )
                    AlertDialog(
                        onDismissRequest = { timePickerOpen = false },
                        confirmButton = {
                            TextButton(onClick = {
                                timeText = LocalTime.of(state.hour, state.minute).format(
                                    DateTimeFormatter.ofPattern("HH:mm")
                                )
                                timePickerOpen = false
                            }) { Text("OK") }
                        },
                        dismissButton = {
                            TextButton(onClick = { timePickerOpen = false }) { Text("Cancel") }
                        },
                        text = {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TimePicker(state = state)
                            }
                        },
                    )
                }

                // The label lives outside the field on purpose. A text field derives
                // its text direction from LocalLayoutDirection, so flipping the field
                // is the only reliable way to make the typed text RTL — but that also
                // moves an internal label to the right edge. Keeping "Note" outside
                // pins it to the left while only the input area is flipped.
                Column(verticalArrangement = Arrangement.spacedBy(QuickAddGap)) {
                    Text(
                        "Note",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtlText(note)) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    ) {
                        val biv2 = remember { BringIntoViewRequester() }
                        val bivScope2 = rememberCoroutineScope()
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv2)
                            .onFocusChanged { if (it.isFocused) bivScope2.launch {
                kotlinx.coroutines.delay(300)
                biv2.bringIntoView()
            } }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(QuickAddGap)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Photos",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${pictures.size}/$MAX_PICTURE_COUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Photo grid (0.94.3, owner look): five across so the 10-photo cap
                // fills exactly two rows (was fixed 88dp tiles: 3+3+3+stray),
                // rounded like the detail-sheet tiles, tiles animate in on add
                // and shrink/fade out on delete (the FlowRow itself animates its
                // height). Effects Off = instant, like the odometer gate.
                val photoEffects = EffectsMode.enabled
                val removePictureNow: (TxPicture) -> Unit = { picture ->
                    scope.launch {
                        if (!localScope && picture.id !in existingPictureIds) {
                            runCatching {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    api.removeUnusedTransactionPicture(picture.id)
                                }
                            }.onFailure { Debug.log("quickadd", it) }
                        }
                        pictures = pictures.filterNot { it.id == picture.id }
                        leavingIds = leavingIds - picture.id
                    }
                }
                // The photo block is ONE child of the 18 dp-spaced Column (0.95.6):
                // its height — the gap from the header, the grid, the gap to the
                // chip — lives in an animated container, so deleting the last tile
                // eases the extra space out instead of collapsing it in a single
                // frame (0.95.5 dropped the empty block outright; that jump was the
                // side effect). With no photos the container measures 0 and the
                // header keeps its single 18 dp gap to the chip.
                Column {
                    Column(
                        Modifier.animateContentSize(
                            animationSpec = if (photoEffects) tween(200) else snap(),
                        ),
                    ) {
                        if (pictures.isNotEmpty()) {
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val tile = (maxWidth - 32.dp) / 5
                                FlowRow(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(QuickAddGap),
                                    verticalArrangement = Arrangement.spacedBy(QuickAddGap),
                                ) {
                                    pictures.forEach { picture ->
                                        val isLeaving = picture.id in leavingIds
                                        Box(Modifier.size(tile)) {
                                            var thumbLoading by remember(picture.id) { mutableStateOf(true) }
                                            val tileAnim = remember(picture.id) { Animatable(if (photoEffects) 0f else 1f) }
                                            LaunchedEffect(picture.id, isLeaving) {
                                                if (isLeaving) {
                                                    if (photoEffects) tileAnim.animateTo(0f, tween(180))
                                                    removePictureNow(picture)
                                                } else if (photoEffects) {
                                                    tileAnim.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 380f))
                                                }
                                            }
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .graphicsLayer {
                                                        val sc = 0.85f + 0.15f * tileAnim.value
                                                        scaleX = sc
                                                        scaleY = sc
                                                        alpha = tileAnim.value
                                                    },
                                            ) {
                                                AsyncImage(
                                                    model = picture.url,
                                                    contentDescription = "Transaction photo",
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                    onLoading = { thumbLoading = true },
                                                    onSuccess = { thumbLoading = false },
                                                    onError = { thumbLoading = false },
                                                )
                                                if (thumbLoading) {
                                                    Box(
                                                        Modifier
                                                            .fillMaxSize()
                                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(20.dp),
                                                            strokeWidth = 2.dp,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    // The limit message clears the moment a photo
                                                    // goes (owner, 0.94.3), then the tile animates out.
                                                    pictureError = null
                                                    leavingIds = leavingIds + picture.id
                                                },
                                                modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove photo")
                                            }
                                        }
                                    }
                                }
                            }
                            // One consistent [QuickAddGap] between grid and chip,
                            // inside the animated block so the last-tile delete eases
                            // the extra space out with the grid.
                            Spacer(Modifier.height(QuickAddGap))
                        }
                    }
                    // Always under the grid (owner, 0.94.3) — never trailing the last
                    // tile mid-row.
                    AssistChip(
                        onClick = { picturePicker.launch("image/*") },
                        enabled = !pictureBusy && pictures.size < MAX_PICTURE_COUNT,
                        label = { Text(if (pictureBusy) "Uploading\u2026" else "Add photos") },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    )
                }
                pictureError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                }

                // Tags: modify.json replaces the whole set, so this row is the only
                // place the selection can change. A hidden tag stays selectable only
                // when the transaction already carries it.
                Column(verticalArrangement = Arrangement.spacedBy(QuickAddGap)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tags",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${selectedTagIds.size}/$MAX_TAGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(QuickAddGap),
                    verticalArrangement = Arrangement.spacedBy(QuickAddGap),
                ) {
                    val shownTags = allTags.filter { !it.hidden || it.id in selectedTagIds }
                    shownTags.forEach { tag ->
                        val on = tag.id in selectedTagIds
                        FilterChip(
                            selected = on,
                            enabled = on || selectedTagIds.size < MAX_TAGS,
                            onClick = {
                                selectedTagIds = when {
                                    on -> selectedTagIds - tag.id
                                    selectedTagIds.size >= MAX_TAGS -> selectedTagIds
                                    else -> selectedTagIds + tag.id
                                }
                            },
                            label = { Text(tag.name) },
                            leadingIcon = if (on) {
                                {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else null,
                        )
                    }
                    AssistChip(
                        onClick = { tagPromptOpen = true },
                        enabled = selectedTagIds.size < MAX_TAGS,
                        label = { Text("New tag") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                    )
                }
                if (selectedTagIds.size >= MAX_TAGS) {
                    Text(
                        "Tag limit reached \u2014 deselect one to pick another.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (allTags.isEmpty()) {
                    if (tagsFailed) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                if (!NetState.validated && !localScope) {
                                    "Couldn't load tags \u2014 you're offline."
                                } else {
                                    "Couldn't load tags."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { tagsFailed = false; tagRefresh++ }) { Text("Retry") }
                        }
                    } else {
                        Text(
                            "No tags yet \u2014 create one to group transactions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                }

                if (tagPromptOpen) {
                    var newTagName by remember(tagPromptOpen) { mutableStateOf("") }
                    var tagBusy by remember(tagPromptOpen) { mutableStateOf(false) }
                    // Local error (0.92.36, bughunt #13): failures used to land
                    // in the sheet-level `msg`, which renders in the pinned
                    // footer BEHIND this dialog — invisible until dismissed.
                    var tagError by remember(tagPromptOpen) { mutableStateOf<String?>(null) }
                    AlertDialog(
                        onDismissRequest = { if (!tagBusy) tagPromptOpen = false },
                        title = { Text("New tag") },
                        text = {
                            Column {
                            val biv3 = remember { BringIntoViewRequester() }
                            val bivScope3 = rememberCoroutineScope()
                            OutlinedTextField(
                                value = newTagName,
                                onValueChange = { newTagName = it; tagError = null },
                                label = { Text("Tag name") },
                                singleLine = true,
                                enabled = !tagBusy,
                                modifier = Modifier.bringIntoViewRequester(biv3)
                                .onFocusChanged { if (it.isFocused) bivScope3.launch {
                kotlinx.coroutines.delay(300)
                biv3.bringIntoView()
            } }
                            )
                            tagError?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                enabled = newTagName.isNotBlank() && !tagBusy,
                                onClick = {
                                    val name = newTagName.trim()
                                    tagBusy = true
                                    scope.launch {
                                        try {
                                            val created = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                if (localScope) {
                                                    repo.localAddTag(name)
                                                } else {
                                                    val o = api.createTag(name)
                                                    TagItem(o.idLong(), o.optString("name", name), false)
                                                }
                                            }
                                            repo.cacheTagItem(created)
                                            allTags = allTags + created
                                            if (selectedTagIds.size < MAX_TAGS) {
                                                selectedTagIds = selectedTagIds + created.id
                                            }
                                            tagPromptOpen = false
                                        } catch (e: Throwable) {
                                            if (e is kotlinx.coroutines.CancellationException) throw e
                                            tagError = FriendlyError.of(e, "Could not create the tag.")
                                            Debug.log("quickadd", e)
                                        } finally { tagBusy = false }
                                    }
                                },
                            ) { Text("Create") }
                        },
                        dismissButton = {
                            TextButton(enabled = !tagBusy, onClick = { tagPromptOpen = false }) { Text("Cancel") }
                        },
                    )
                }

                // Location: opt-in, one fix per explicit tap. A stored fix is
                // resent untouched; clearing it is what the server reads as "none".
                Column(verticalArrangement = Arrangement.spacedBy(QuickAddGap)) {
                Text("Location", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val fix = locFix
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (fix == null) {
                        AssistChip(
                            onClick = requestLocation,
                            enabled = !locBusy,
                            label = { Text(if (locBusy) "Locating…" else "Add location") },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                        )
                    } else {
                        AssistChip(
                            onClick = requestLocation,
                            enabled = !locBusy,
                            label = { Text(formatCoordinates(fix.latitude, fix.longitude)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
                            },
                        )
                        fix.accuracyLabel?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { locFix = null; locError = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear location", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                // Bring-into-view on arrival (0.92.36, bughunt #18): the error
                // sits at the very end of the scroll column, under the pinned
                // footer’s fold — without scrolling to it, a failed fix
                // looked like nothing happened.
                val locErrBiv = remember { BringIntoViewRequester() }
                LaunchedEffect(locError) {
                    if (locError != null) locErrBiv.bringIntoView()
                }
                locError?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.bringIntoViewRequester(locErrBiv),
                    )
                }
                }


                // Raw transport text ("Unable to resolve host ...") used to sit
                // here until the sheet was closed, even after the network came
                // back. It is a sentence now, it clears as soon as a load
                // succeeds, and it can be retried without rebuilding the form.
                loadError?.let {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                loadError = null
                                accRefresh++
                                catRefresh++
                                prefillNonce++
                            },
                        ) { Text("Retry") }
                    }
                }

                }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                // Save error in the pinned footer (0.90.18): the footer grows
                // upward into the scroll viewport when a message appears, so
                // the button's screen position never moves and there is no
                // reserved empty gap when there is no error. The busy spinner
                // lives only in the button.
                var lastMsg by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(msg) { if (msg != null) lastMsg = msg }
                val footerMotionAllowed = io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed()
                AnimatedVisibility(
                    visible = msg != null,
                    enter = if (footerMotionAllowed) {
                        expandVertically() + fadeIn()
                    } else {
                        fadeIn(tween(200))
                    },
                    exit = if (footerMotionAllowed) {
                        shrinkVertically() + fadeOut()
                    } else {
                        fadeOut(tween(200))
                    },
                ) {
                    // Exit keeps this composed after msg clears (retry sets it
                    // null first) — render the last message, never msg!!.
                    val shown = msg ?: lastMsg
                    if (shown != null) {
                        Text(
                            shown,
                            color = if (shown.contains("saved")) ezExtra.income else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                SquishButton(
                    enabled = canSave,
                    onClick = {
                        // Saving while a fix is still fetching would silently
                        // drop the location the user just asked for.
                        if (locBusy) confirmLocationSave = true else doSave()
                    },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (editing) "Save changes" else "Save transaction", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
                if (confirmLocationSave) {
                    AlertDialog(
                        onDismissRequest = {
                            if (!locBusy) confirmLocationSave = false
                        },
                        title = { Text("Location is still fetching") },
                        text = { Text("Add now without the location, or wait for the fix?") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmLocationSave = false
                                doSave()
                            }) { Text("Add without location") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmLocationSave = false }) { Text("Wait") }
                        },
                    )
                }
            }
        }

        // Blur layer for the form: sibling above the Scaffold, reading its
        // capture. On the Scaffold itself it would blur the window behind it.
        Box(
            Modifier
                .fillMaxSize()
                .overlayHazeEffect(hazeState, overlayOpen),
        )

        if (discardConfirmOpen) {
            AlertDialog(
                onDismissRequest = { discardConfirmOpen = false },
                title = { Text("Discard changes?") },
                text = { Text("You have unsaved changes. Discard them?") },
                confirmButton = {
                    TextButton(onClick = { discardConfirmOpen = false; onDone(false) }) { Text("Discard") }
                },
                dismissButton = {
                    TextButton(onClick = { discardConfirmOpen = false }) { Text("Keep editing") }
                },
            )
        }

        calcTarget?.let { target ->
            AmountCalculatorDialog(
                initial = if (target == CalcField.Received) destAmountText else amountText,
                decimalPlace = if (target == CalcField.Received) dstDp else dp,
                currency = if (target == CalcField.Received) dstCurrency else accCurrency,
                anchor = calcAnchor,
                onApply = { value ->
                    if (target == CalcField.Received) {
                        destAmountText = value
                        destTouched = true
                    } else {
                        amountText = value
                    }
                    calcTarget = null
                },
                onDismiss = { calcTarget = null },
            )
        }

        if (pickerOpen) {
            CategoryPicker(
                cats = cats,
                selected = category,
                onSelect = {
                    category = it
                    Debug.log("quickadd", "category selected id=$it")
                },
                onClose = { pickerOpen = false },
                onOpenManage = {
                    if (onOpenManage != null) onOpenManage() else showManage = true
                },
                onRefresh = { catRefresh++ },
            )
        }

        if (showManage) {
            io.github.osamaxz0.ezbooknative.ui.manage.ManageDialog(
                api = api,
                mirror = repo.mirror,
                scopeKey = repo.scopeKey,
                repo = repo,
                onDismiss = {
                    showManage = false
                    catRefresh++
                },
            )
        }


        accountPicker?.let { slot ->
            AccountPicker(
                accounts = accounts,
                selected = if (slot == AccountSlot.Source) sourceAcc else destAcc,
                amountMinor = parsed?.minor,
                type = type,
                slot = slot,
                title = when (slot) {
                    AccountSlot.Source -> if (type == 4) "From account" else "Account"
                    AccountSlot.Destination -> "To account"
                },
                onSelect = {
                    if (slot == AccountSlot.Source) sourceAcc = it else destAcc = it
                    Debug.log("quickadd", "account selected slot=$slot id=$it")
                },
                onClose = { accountPicker = null },
                onRefresh = { accRefresh++ },
                serverless = localScope,
                onOpenManage = onOpenAccounts?.let { open ->
                    {
                        accountPicker = null
                        open()
                    }
                },
            )
        }
    }
}
