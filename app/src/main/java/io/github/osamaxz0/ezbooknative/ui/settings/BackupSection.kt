package io.github.osamaxz0.ezbooknative.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.backup.BackupEngine
import io.github.osamaxz0.ezbooknative.data.backup.BackupManifest
import io.github.osamaxz0.ezbooknative.data.backup.PassphraseRequiredException
import io.github.osamaxz0.ezbooknative.data.backup.RestoreOptions
import io.github.osamaxz0.ezbooknative.data.backup.RestoreResult
import io.github.osamaxz0.ezbooknative.data.backup.WrongPassphraseException
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb
import io.github.osamaxz0.ezbooknative.data.db.QueueDb
import io.github.osamaxz0.ezbooknative.data.isLocalProfile
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.ui.components.EzSegmentedTabs
import io.github.osamaxz0.ezbooknative.ui.components.NoticeInfo
import io.github.osamaxz0.ezbooknative.ui.components.overlayScrim
import io.github.osamaxz0.ezbooknative.ui.theme.LocalEzExtra
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowEnter
import io.github.osamaxz0.ezbooknative.ui.theme.anchoredGrowExit
import io.github.osamaxz0.ezbooknative.ui.theme.transformOriginFromAnchor
import io.github.osamaxz0.ezbooknative.ui.components.anchorBoundsInScreen
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus
import io.github.osamaxz0.ezbooknative.ui.components.DialogImeResize
import io.github.osamaxz0.ezbooknative.ui.components.navAndImePadding
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

private const val PREF_LAST_BACKUP_AT = "last_backup_at_ms"
private const val STALE_BACKUP_MS = 30L * 24 * 60 * 60 * 1000

@Composable
private fun BackupPopup(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    anchor: Rect? = null,
    content: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val ezExtra = LocalEzExtra.current
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var sheetBounds by remember { mutableStateOf(Rect.Zero) }
    val scrim = overlayScrim(visible)
    val panelFocus = rememberPanelFocus(visible)
    val motionAllowed = rememberMotionAllowed()
    val origin = transformOriginFromAnchor(anchor, sheetBounds)

    LaunchedEffect(Unit) { visible = true }

    fun close(after: (() -> Unit)? = null) {
        if (closing || !dismissEnabled) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            after?.invoke()
            onDismiss()
        }
    }

    BackHandler { if (dismissEnabled) close() }

    Dialog(
        onDismissRequest = { if (dismissEnabled) close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // The dialog window must resize for the IME or the footer sits behind
        // the keyboard (a dialog does not inherit the activity's adjustResize).
        DialogImeResize()
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Dismiss") {
                        if (dismissEnabled) close()
                    },
            )
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.align(Alignment.BottomCenter).navAndImePadding().padding(14.dp),
                enter = anchoredGrowEnter(motionAllowed, origin),
                exit = anchoredGrowExit(motionAllowed, origin),
            ) {
                // Cap the card so it never grows past the space above the IME:
                // with an unbounded height the header was the part that clipped
                // (the footer is pinned at the bottom of the card).
                BoxWithConstraints {
                    val cardMax = maxHeight * 0.96f
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .anchorBoundsInScreen { sheetBounds = it }
                            .panelAccessibility(title, panelFocus),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 18.dp,
                    ) {
                        Column(Modifier.heightIn(max = cardMax)) {
                            Column(
                                Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(title, style = MaterialTheme.typography.titleLargeEmphasized)
                                if (subtitle != null) {
                                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = ezExtra.cardBorder)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) { content() }
                            HorizontalDivider(color = ezExtra.cardBorder)
                            Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 16.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    actions()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusyBackupPopup(
    progress: String?,
    onCancel: (() -> Unit)?,
) {
    BackupPopup(
        title = "Working…",
        subtitle = progress,
        onDismiss = {},
        dismissEnabled = false,
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator()
                Text(progress ?: "Please wait…", style = MaterialTheme.typography.bodyMedium)
            }
        },
        actions = {
            if (onCancel != null) {
                TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            }
        },
    )
}

private fun backupNotice(
    title: String,
    detail: String = "",
    positive: Boolean = false,
    failed: Boolean = false,
) = NoticeInfo(
    title = title,
    detail = detail,
    positive = positive,
    negative = failed,
    icon = if (failed) Icons.Rounded.Warning else null,
)

private fun formatDate(ms: Long): String =
    SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(ms))

private fun relativeAge(ms: Long, now: Long = System.currentTimeMillis()): String {
    val days = ((now - ms) / (24L * 60 * 60 * 1000)).coerceAtLeast(0)
    return when {
        days <= 0 -> "today"
        days == 1L -> "1 day ago"
        days < 30 -> "$days days ago"
        days < 60 -> "about a month ago"
        else -> "${days / 30} months ago"
    }
}

/**
 * Reusable SAF restore flow shared by [BackupSection] in Settings (0.99.3)
 * and the setup wizard's Mode step (0.99.4).
 *
 * Returns a lambda that opens the document picker. Passphrase prompt,
 * manifest preview, typed-name replacement confirmation, and the IO restore
 * dialog are rendered by this composable.
 */
@Composable
fun rememberRestoreBackupLauncher(
    store: TokenStore,
    onRestored: (RestoreResult) -> Unit = {},
    anchor: Rect? = null,
    onNotice: (NoticeInfo) -> Unit = {},
): () -> Unit {
    val ctx = LocalContext.current
    fun notify(title: String, detail: String = "", positive: Boolean = false, failed: Boolean = false) =
        onNotice(backupNotice(title, detail, positive, failed))
    val scope = rememberCoroutineScope()

    val profiles = store.loadProfiles()
    val localProfile = profiles.firstOrNull { it.isLocalProfile() }
    val localScope = BackupEngine.localScope(store)
    val existingLedgerName = localProfile?.name?.takeIf { it.isNotBlank() } ?: "Local ledger"

    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var restoreManifest by remember { mutableStateOf<BackupManifest?>(null) }
    var restorePassphrase by remember { mutableStateOf("") }
    var showPassphrasePrompt by remember { mutableStateOf(false) }
    var passphraseError by remember { mutableStateOf<String?>(null) }
    var restoreLedgerChecked by remember { mutableStateOf(true) }
    var restoreSettingsChecked by remember { mutableStateOf(true) }
    var confirmLedgerName by remember { mutableStateOf("") }
    var restoreError by remember { mutableStateOf<String?>(null) }
    var localNewestTxMs by remember { mutableStateOf<Long?>(null) }
    var localTxCount by remember { mutableStateOf(0) }
    var localPendingOps by remember { mutableStateOf(0) }

    fun previewUri(uri: Uri, pass: CharArray?) {
        busy = true
        progress = "Reading backup…"
        passphraseError = null
        job = scope.launch {
            try {
                val manifest = withContext(Dispatchers.IO) {
                    val input = ctx.contentResolver.openInputStream(uri)
                        ?: error("Could not open the selected file")
                    input.use { BackupEngine.preview(it, pass) }
                }
                val (newest, count) = withContext(Dispatchers.IO) {
                    val scopeKey = localScope
                    if (scopeKey == null) (null to 0) else {
                        val dao = LedgerDb.get(ctx).dao()
                        dao.maxTxTime(scopeKey) to dao.txCount(scopeKey)
                    }
                }
                // tx.time is epoch SECONDS; the preview formats and compares in ms
                // (a seconds value rendered as ms showed "Jan 21, 1970" and made the
                // older-backup warning impossible to trigger).
                localNewestTxMs = newest?.times(1000L)
                localTxCount = count
                localPendingOps = withContext(Dispatchers.IO) {
                    localScope?.let { QueueDb.get(ctx).queueDao().count(it) } ?: 0
                }
                restoreUri = uri
                restoreManifest = manifest
                restoreLedgerChecked = manifest.hasLedger
                restoreSettingsChecked = manifest.hasSettings
                confirmLedgerName = ""
                showPassphrasePrompt = false
                restoreError = null
            } catch (e: CancellationException) {
                if (busy) notify("Cancelled")
            } catch (_: PassphraseRequiredException) {
                restoreUri = uri
                showPassphrasePrompt = true
                passphraseError = null
            } catch (_: WrongPassphraseException) {
                restoreUri = uri
                showPassphrasePrompt = true
                passphraseError = "Wrong passphrase, or the file is damaged."
            } catch (e: Throwable) {
                notify("Couldn't read backup", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
            } finally {
                busy = false
                progress = null
                job = null
            }
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        restorePassphrase = ""
        previewUri(uri, null)
    }

    if (busy) {
        BusyBackupPopup(progress = progress, onCancel = { job?.cancel() })
    }

    if (showPassphrasePrompt && restoreUri != null) {
        val uri = restoreUri!!
        BackupPopup(
            title = "Encrypted backup",
            subtitle = "This backup is protected by a passphrase.",
            onDismiss = { showPassphrasePrompt = false },
            anchor = anchor,
            content = {
                Text("Enter the passphrase used to encrypt this backup.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = restorePassphrase,
                    onValueChange = { restorePassphrase = it },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = passphraseError != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                passphraseError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            actions = {
                TextButton(onClick = { showPassphrasePrompt = false }) { Text("Cancel") }
                SquishButton(
                    onClick = { previewUri(uri, restorePassphrase.toCharArray()) },
                    enabled = restorePassphrase.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) { Text("Unlock") }
            },
        )
    }

    val manifest = restoreManifest
    val activeUri = restoreUri
    if (manifest != null && activeUri != null && !showPassphrasePrompt) {
        val hasLedger = manifest.hasLedger
        val willReplaceExisting = hasLedger && restoreLedgerChecked && localScope != null
        val nameConfirmed = !willReplaceExisting || confirmLedgerName.trim() == existingLedgerName.trim()
        val canRestore = ((hasLedger && restoreLedgerChecked) || (manifest.hasSettings && restoreSettingsChecked)) && nameConfirmed
        val dateText = formatDate(manifest.createdAtMs)
        val backupOlder = willReplaceExisting && localNewestTxMs != null && manifest.createdAtMs < (localNewestTxMs ?: 0L)

        BackupPopup(
            title = "Restore backup",
            subtitle = "Created $dateText",
            onDismiss = { restoreManifest = null },
            anchor = anchor,
            content = {
                if (hasLedger) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = restoreLedgerChecked,
                            onCheckedChange = { restoreLedgerChecked = it },
                        )
                        Text(
                            "${manifest.ledgerName.ifBlank { "Local ledger" }} (${manifest.accountCount} accts, ${manifest.transactionCount} tx, ${manifest.pictureCount} photos)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (manifest.hasSettings) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = restoreSettingsChecked,
                            onCheckedChange = { restoreSettingsChecked = it },
                        )
                        Text("Settings & saved servers (no tokens)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (willReplaceExisting && localNewestTxMs != null) {
                    val msg = "Current ledger: newest entry ${formatDate(localNewestTxMs!!)}, $localTxCount transactions."
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (backupOlder) {
                        Text(
                            "This backup is older than your current ledger. Restoring it can remove newer transactions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (localPendingOps > 0) {
                    Text(
                        "$localPendingOps unsynced ${if (localPendingOps == 1) "change is" else "changes are"} waiting to sync. Restoring does not cancel them - they may still be sent to the server later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (willReplaceExisting) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "This replaces \"$existingLedgerName\". A safety copy of the current ledger will be saved on this device before restoring. Type its name to confirm:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedTextField(
                        value = confirmLedgerName,
                        onValueChange = { confirmLedgerName = it },
                        label = { Text(existingLedgerName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                restoreError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            actions = {
                TextButton(onClick = { restoreManifest = null }) { Text("Cancel") }
                SquishButton(
                    enabled = canRestore,
                    onClick = {
                        val pass = restorePassphrase.takeIf { it.isNotEmpty() }?.toCharArray()
                        val opts = RestoreOptions(
                            restoreLedger = hasLedger && restoreLedgerChecked,
                            restoreSettings = manifest.hasSettings && restoreSettingsChecked,
                        )
                        restoreManifest = null
                        busy = true
                        progress = "Restoring…"
                        job = scope.launch {
                            try {
                                val res = withContext(Dispatchers.IO) {
                                    val input = ctx.contentResolver.openInputStream(activeUri)
                                        ?: error("Could not open the selected file")
                                    input.use {
                                        BackupEngine.restore(
                                            ctx = ctx,
                                            store = store,
                                            input = it,
                                            passphrase = pass,
                                            options = opts,
                                            onProgress = { p -> progress = p },
                                            isCancelled = { !coroutineContext[kotlinx.coroutines.Job]!!.isActive },
                                        )
                                    }
                                }
                                val msg = buildString {
                                    append("Restored")
                                    if (res.ledgerRestored) append(": ${res.transactions} tx, ${res.photos} photos")
                                    if (res.settingsApplied > 0) append(", ${res.settingsApplied} settings")
                                    if (res.serversAdded > 0) append(", ${res.serversAdded} servers (signed out)")
                                }
                                notify("Backup restored", msg, positive = true)
                                onRestored(res)
                            } catch (e: CancellationException) {
                                notify("Restore cancelled", "Nothing was changed.")
                            } catch (e: Throwable) {
                                restoreError = e.message ?: e::class.simpleName
                                restoreManifest = manifest
                                notify("Restore failed", restoreError ?: "Unknown error", failed = true)
                            } finally {
                                pass?.fill('\u0000')
                                busy = false
                                progress = null
                                job = null
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Restore") }
            },
        )
    }

    return {
        if (!busy) openLauncher.launch(arrayOf("*/*"))
    }
}

/**
 * Backup & restore section in Settings (0.99.3).
 *
 * Uses [BackupEngine] on `Dispatchers.IO` with SAF document pickers so no
 * storage permissions are needed. Exporting a local ledger includes its
 * accounts (opening balance only), transactions, tags, photos, avatar and
 * meta; settings are whitelisted and server profiles are tokenless.
 */
@Composable
fun BackupSection(
    store: TokenStore,
    repo: LedgerRepo? = null,
    onRestored: () -> Unit = {},
    onNotice: (NoticeInfo) -> Unit = {},
) {
    val ctx = LocalContext.current
    // Outcomes speak through the app's one notice slot (the top banner), not a
    // system toast: the banner lives in the app's hierarchy (TalkBack announces
    // it, privacy mode masks it) and cannot outlive the screen.
    fun notify(title: String, detail: String = "", positive: Boolean = false, failed: Boolean = false) =
        onNotice(backupNotice(title, detail, positive, failed))
    val scope = rememberCoroutineScope()
    val ezExtra = LocalEzExtra.current

    val profiles = store.loadProfiles()
    val localProfile = profiles.firstOrNull { it.isLocalProfile() }
    val localScope = BackupEngine.localScope(store)
    val existingLedgerName = localProfile?.name?.takeIf { it.isNotBlank() } ?: "Local ledger"
    val activeRepo = remember(repo, ctx, store) { repo ?: LedgerRepo(ctx, store) }
    val activeIsLocal = activeRepo.isLocalScope()

    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }

    // Export state
    var showExportDialog by remember { mutableStateOf(false) }
    var exportIncludeLedger by remember { mutableStateOf(localScope != null) }
    var exportIncludeSettings by remember { mutableStateOf(true) }
    var exportPassphrase by remember { mutableStateOf("") }
    var exportPassphraseConfirm by remember { mutableStateOf("") }
    var pendingExportPass by remember { mutableStateOf<CharArray?>(null) }
    var pendingExportLedger by remember { mutableStateOf(false) }
    var pendingExportSettings by remember { mutableStateOf(true) }
    var pendingQueueCount by remember { mutableStateOf(0) }
    var missingPhotos by remember { mutableStateOf(0) }
    var lastBackupAt by remember { mutableStateOf(store.prefs.getLong(PREF_LAST_BACKUP_AT, 0L).takeIf { it > 0L }) }
    var exportAnchor by remember { mutableStateOf<Rect?>(null) }
    var restoreAnchor by remember { mutableStateOf<Rect?>(null) }
    var verifyAnchor by remember { mutableStateOf<Rect?>(null) }
    var serverExportAnchor by remember { mutableStateOf<Rect?>(null) }
    var importAnchor by remember { mutableStateOf<Rect?>(null) }

    val launchRestore = rememberRestoreBackupLauncher(
        store = store,
        onRestored = {
            lastBackupAt = store.prefs.getLong(PREF_LAST_BACKUP_AT, 0L).takeIf { it > 0L }
            onRestored()
        },
        anchor = restoreAnchor,
        onNotice = onNotice,
    )

    val signedInServer = !store.baseUrl.isNullOrBlank() && !store.token.isNullOrBlank()
    var showServerExportDialog by remember { mutableStateOf(false) }
    var serverExportType by remember { mutableStateOf("csv") }
    var pendingServerExportType by remember { mutableStateOf("csv") }
    val serverExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/*"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val type = pendingServerExportType
        busy = true
        progress = "Exporting from server…"
        job = scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    io.github.osamaxz0.ezbooknative.data.Api(store).exportTransactions(type)
                }
                withContext(Dispatchers.IO) {
                    val out = ctx.contentResolver.openOutputStream(uri)
                        ?: error("Could not open the selected file for writing")
                    out.use { it.write(file.bytes) }
                }
                notify(
                    "Server export saved",
                    "${file.fileName}, ${file.bytes.size} bytes",
                    positive = true,
                )
            } catch (e: CancellationException) {
                notify("Export cancelled", "Nothing was saved.")
            } catch (e: Throwable) {
                notify("Server export failed", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
            } finally {
                busy = false
                progress = null
                job = null
            }
        }
    }

    var importPreview by remember { mutableStateOf<io.github.osamaxz0.ezbooknative.data.import.EzBookkeepingCsvImport.Preview?>(null) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var importFileName by remember { mutableStateOf<String?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val r = activeRepo
        if (!r.isLocalScope()) {
            notify("Can't import here", "Switch to a local ledger first.")
            return@rememberLauncherForActivityResult
        }
        val name = runCatching {
            ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
        busy = true
        progress = "Reading file…"
        job = scope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val input = ctx.contentResolver.openInputStream(uri) ?: error("Could not open the selected file")
                    input.use { io.github.osamaxz0.ezbooknative.data.import.EzBookkeepingCsvImport.parse(it, name) }
                }
                if (parsed.isEmpty()) {
                    notify("Nothing to import", "No transactions were found in that file.")
                } else {
                    val preview = withContext(Dispatchers.IO) {
                        io.github.osamaxz0.ezbooknative.data.import.EzBookkeepingCsvImport.preview(r, parsed)
                    }
                    importUri = uri
                    importFileName = name
                    importPreview = preview
                }
            } catch (e: CancellationException) {
                notify("Cancelled")
            } catch (e: Throwable) {
                notify("Couldn't read file", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
            } finally {
                busy = false
                progress = null
                job = null
            }
        }
    }

    // Verify backup
    var verifyUri by remember { mutableStateOf<Uri?>(null) }
    var verifyPass by remember { mutableStateOf("") }
    var showVerifyPassPrompt by remember { mutableStateOf(false) }
    var verifyPassError by remember { mutableStateOf<String?>(null) }
    val verifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        verifyUri = uri
        verifyPass = ""
        verifyPassError = null
        showVerifyPassPrompt = false
        busy = true
        progress = "Verifying backup…"
        job = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val input = ctx.contentResolver.openInputStream(uri) ?: error("Could not open the selected file")
                    input.use { BackupEngine.verify(it, null) }
                }
                notify("Backup verified", "The file can be read and decrypted.", positive = true)
            } catch (e: CancellationException) {
                notify("Verification cancelled")
            } catch (_: PassphraseRequiredException) {
                showVerifyPassPrompt = true
            } catch (_: WrongPassphraseException) {
                showVerifyPassPrompt = true
                verifyPassError = "Wrong passphrase, or the file is damaged."
            } catch (e: Throwable) {
                notify("Backup check failed", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
            } finally {
                busy = false
                progress = null
                job = null
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val pass = pendingExportPass
        pendingExportPass = null
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        progress = "Exporting…"
        job = scope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    val out = ctx.contentResolver.openOutputStream(uri)
                        ?: error("Could not open the selected file for writing")
                    out.use {
                        BackupEngine.export(
                            ctx = ctx,
                            store = store,
                            ledgerScope = if (pendingExportLedger) localScope else null,
                            includeSettings = pendingExportSettings,
                            passphrase = pass,
                            out = it,
                            onProgress = { p -> progress = p },
                            isCancelled = { !coroutineContext[kotlinx.coroutines.Job]!!.isActive },
                        )
                    }
                }
                // Verify after write.
                progress = "Verifying backup…"
                withContext(Dispatchers.IO) {
                    val input = ctx.contentResolver.openInputStream(uri)
                        ?: error("Could not reopen the backup for verification")
                    input.use { BackupEngine.verify(it, pass) }
                }
                val now = System.currentTimeMillis()
                store.prefs.edit().putLong(PREF_LAST_BACKUP_AT, now).apply()
                lastBackupAt = now
                val parts = buildList {
                    if (summary.ledgerExported) add("${summary.transactions} tx, ${summary.photos} photos")
                    if (summary.missingPhotos > 0) add("${summary.missingPhotos} missing photos skipped")
                    if (summary.settingsExported) add("settings")
                    if (summary.encrypted) add("encrypted")
                    add("verified")
                }
                notify("Backup saved", parts.joinToString(", "), positive = true)
            } catch (e: CancellationException) {
                notify("Export cancelled", "Nothing was saved.")
            } catch (e: Throwable) {
                notify("Export failed", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
            } finally {
                pass?.fill('\u0000')
                busy = false
                progress = null
                job = null
            }
        }
    }

    val lastBackupLine = lastBackupAt?.let { ts ->
        val age = relativeAge(ts)
        val stale = (System.currentTimeMillis() - ts) > STALE_BACKUP_MS
        "Last backup $age" + if (stale) " — consider making a fresh backup." else "."
    } ?: "No backup made yet."

    SettingRow(
        icon = Icons.Rounded.Share,
        title = "Export backup",
        subtitle = if (localScope != null) {
            "Save your local ledger, photos, and settings to a file. $lastBackupLine"
        } else {
            "Save your settings and server list (no tokens). $lastBackupLine"
        },
        onClick = {
            if (!busy) {
                exportIncludeLedger = localScope != null
                exportIncludeSettings = true
                exportPassphrase = ""
                exportPassphraseConfirm = ""
                pendingQueueCount = 0
                missingPhotos = 0
                showExportDialog = true
                scope.launch {
                    if (repo != null) {
                        pendingQueueCount = runCatching { repo.pendingQueueCount() }.getOrDefault(0)
                    }
                    val scopeKey = localScope
                    if (scopeKey != null) {
                        missingPhotos = runCatching { withContext(Dispatchers.IO) { BackupEngine.missingPhotoCount(ctx, scopeKey) } }.getOrDefault(0)
                    }
                }
            }
        },
        modifier = Modifier.anchorBoundsInScreen { exportAnchor = it },
    )
    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
    SettingRow(
        icon = Icons.Rounded.Refresh,
        title = "Restore from backup",
        subtitle = "Load an ezBookkeeping backup file (.ezbk).",
        onClick = launchRestore,
        modifier = Modifier.anchorBoundsInScreen { restoreAnchor = it },
    )
    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
    SettingRow(
        icon = Icons.Rounded.Done,
        title = "Verify backup",
        subtitle = "Check that a backup file can be read and decrypted (nothing is changed).",
        onClick = { if (!busy) verifyLauncher.launch(arrayOf("*/*")) },
        modifier = Modifier.anchorBoundsInScreen { verifyAnchor = it },
    )
    if (signedInServer) {
        HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
        SettingRow(
            icon = Icons.Rounded.Share,
            title = "Export server data (CSV/TSV)",
            subtitle = "Download this server's transactions as an ezBookkeeping CSV or TSV file. This does not change your local backup.",
            onClick = { if (!busy) { serverExportType = "csv"; showServerExportDialog = true } },
            modifier = Modifier.anchorBoundsInScreen { serverExportAnchor = it },
        )
    }
    if (activeIsLocal) {
        HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
        SettingRow(
            icon = Icons.Rounded.Refresh,
            title = "Import CSV/TSV into local ledger",
            subtitle = "Import an ezBookkeeping CSV/TSV file into \"$existingLedgerName\". Nothing is sent to any server.",
            onClick = { if (!busy) importLauncher.launch(arrayOf("text/*", "text/csv", "text/tab-separated-values", "text/comma-separated-values", "application/*")) },
            modifier = Modifier.anchorBoundsInScreen { importAnchor = it },
        )
    }

    if (busy) {
        BusyBackupPopup(progress = progress, onCancel = { job?.cancel() })
    }

    if (showVerifyPassPrompt && verifyUri != null) {
        val uri = verifyUri!!
        BackupPopup(
            title = "Encrypted backup",
            subtitle = "Enter the passphrase to verify this backup.",
            onDismiss = { showVerifyPassPrompt = false; verifyUri = null },
            anchor = verifyAnchor,
            content = {
                OutlinedTextField(
                    value = verifyPass,
                    onValueChange = { verifyPass = it },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = verifyPassError != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                verifyPassError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            },
            actions = {
                TextButton(onClick = { showVerifyPassPrompt = false; verifyUri = null }) { Text("Cancel") }
                SquishButton(
                    onClick = {
                        val pass = verifyPass.toCharArray()
                        showVerifyPassPrompt = false
                        busy = true
                        progress = "Verifying backup…"
                        job = scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    val input = ctx.contentResolver.openInputStream(uri) ?: error("Could not open the selected file")
                                    input.use { BackupEngine.verify(it, pass) }
                                }
                                notify("Backup verified", "The file can be read and decrypted.", positive = true)
                            } catch (e: CancellationException) {
                                notify("Verification cancelled")
                            } catch (_: WrongPassphraseException) {
                                verifyPassError = "Wrong passphrase, or the file is damaged."
                                showVerifyPassPrompt = true
                            } catch (e: Throwable) {
                                notify("Backup check failed", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
                            } finally {
                                pass.fill('\u0000')
                                busy = false
                                progress = null
                                job = null
                            }
                        }
                    },
                    enabled = verifyPass.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) { Text("Verify") }
            },
        )
    }

    val preview = importPreview
    if (preview != null) {
        BackupPopup(
            title = "Import into local ledger",
            subtitle = importFileName ?: "ezBookkeeping CSV/TSV",
            onDismiss = { importPreview = null; importUri = null },
            dismissEnabled = !busy,
            anchor = importAnchor,
            content = {
                Text("${preview.validRows} transactions ready to import (${preview.totalRows} rows, ${preview.invalidRows} skipped/invalid).", style = MaterialTheme.typography.bodyMedium)
                if (preview.transferRows > 0) Text("${preview.transferRows} transfers.", style = MaterialTheme.typography.bodySmall)
                if (preview.newAccounts.isNotEmpty()) Text("New accounts: ${preview.newAccounts.take(8).joinToString(", ")}${if (preview.newAccounts.size > 8) "…" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (preview.newCategories.isNotEmpty()) Text("New categories: ${preview.newCategories.take(8).joinToString(", ")}${if (preview.newCategories.size > 8) "…" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (preview.newTags.isNotEmpty()) Text("New tags: ${preview.newTags.take(8).joinToString(", ")}${if (preview.newTags.size > 8) "…" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                preview.warnings.forEach { w ->
                    Text(w, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (preview.invalidRows > 0) {
                    // Name the rows, not just the count (F15): every skipped row
                    // carries its line number and first reason; 8 fit, the rest
                    // are summarized.
                    val bad = preview.rows.filter { it.errors.isNotEmpty() }
                    if (bad.isNotEmpty()) {
                        val lines = bad.take(8).map { "Line ${it.line}: ${it.errors.first()}" }
                        val more = if (bad.size > 8) "\n…and ${bad.size - 8} more" else ""
                        Text(
                            lines.joinToString("\n") + more,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            actions = {
                TextButton(onClick = { importPreview = null; importUri = null }) { Text("Cancel") }
                SquishButton(
                    enabled = preview.validRows > 0 && !busy,
                    onClick = {
                        val r = activeRepo
                        val uri = importUri
                        val name = importFileName
                        if (!r.isLocalScope() || uri == null) {
                            notify("No ledger selected", "Pick a local ledger to import into.")
                            return@SquishButton
                        }
                        importPreview = null
                        busy = true
                        progress = "Importing…"
                        job = scope.launch {
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    val rows = ctx.contentResolver.openInputStream(uri)?.use {
                                        io.github.osamaxz0.ezbooknative.data.import.EzBookkeepingCsvImport.parse(it, name)
                                    } ?: error("Could not open the selected file")
                                    io.github.osamaxz0.ezbooknative.data.import.EzBookkeepingCsvImport.importIntoLocal(r, rows)
                                }
                                val msg = buildString {
                                    append("Imported ${result.imported} transactions")
                                    if (result.createdAccounts > 0) append(", ${result.createdAccounts} accounts")
                                    if (result.createdCategories > 0) append(", ${result.createdCategories} categories")
                                    if (result.createdTags > 0) append(", ${result.createdTags} tags")
                                    if (result.skipped > 0) append(" (${result.skipped} skipped)")
                                }
                                notify("Import finished", msg, positive = true)
                                onRestored()
                            } catch (e: CancellationException) {
                                notify("Import cancelled")
                            } catch (e: Throwable) {
                                notify("Import failed", e.message ?: e::class.simpleName ?: "Unknown error", failed = true)
                            } finally {
                                busy = false
                                progress = null
                                job = null
                                importUri = null
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Import") }
            },
        )
    }

    if (showServerExportDialog) {
        BackupPopup(
            title = "Export server data",
            subtitle = "Download transactions from the signed-in server.",
            onDismiss = { showServerExportDialog = false },
            anchor = serverExportAnchor,
            content = {
                Text(
                    "Exports this server account's transactions as an ezBookkeeping ${serverExportType.uppercase()} file. Photos and app-only settings are not included.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // One format at a time: the app's M3 Expressive segmented
                // control (owner, Dec 23 2026), not a checklist.
                EzSegmentedTabs(
                    labels = listOf("CSV", "TSV"),
                    selectedIndex = if (serverExportType == "tsv") 1 else 0,
                    onSelect = { serverExportType = if (it == 1) "tsv" else "csv" },
                    modifier = Modifier.fillMaxWidth(),
                    labelStyle = MaterialTheme.typography.labelMedium,
                )
                Text(
                    "CSV opens in spreadsheets; TSV is safer when values contain commas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            actions = {
                TextButton(onClick = { showServerExportDialog = false }) { Text("Cancel") }
                SquishButton(
                    onClick = {
                        showServerExportDialog = false
                        pendingServerExportType = serverExportType
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        serverExportLauncher.launch("ezbookkeeping-transactions-$stamp.$serverExportType")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Save file") }
            },
        )
    }

    if (showExportDialog) {
        val passMismatch = exportPassphrase.isNotEmpty() && exportPassphrase != exportPassphraseConfirm
        val nothingSelected = !exportIncludeLedger && !exportIncludeSettings
        BackupPopup(
            title = "Export backup",
            subtitle = "Save a copy of your data to a file.",
            onDismiss = { showExportDialog = false },
            anchor = exportAnchor,
            content = {
                if (pendingQueueCount > 0) {
                    Text(
                        "$pendingQueueCount change${if (pendingQueueCount == 1) " is" else "s are"} still waiting to sync. Sync first so the backup captures your latest data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (missingPhotos > 0 && exportIncludeLedger) {
                    Text(
                        "$missingPhotos photo${if (missingPhotos == 1) " is" else "s are"} missing on this device and won't be included in the backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (localScope != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = exportIncludeLedger,
                            onCheckedChange = { exportIncludeLedger = it },
                        )
                        Text("Local ledger ($existingLedgerName)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = exportIncludeSettings,
                        onCheckedChange = { exportIncludeSettings = it },
                    )
                    Text("Settings & saved servers (no tokens)", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = exportPassphrase,
                    onValueChange = { exportPassphrase = it },
                    label = { Text("Passphrase (optional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (exportPassphrase.isNotEmpty()) {
                    OutlinedTextField(
                        value = exportPassphraseConfirm,
                        onValueChange = { exportPassphraseConfirm = it },
                        label = { Text("Confirm passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = passMismatch,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "A lost passphrase cannot be recovered. Store it somewhere safe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancel") }
                SquishButton(
                    enabled = !nothingSelected && !passMismatch,
                    onClick = {
                        showExportDialog = false
                        pendingExportLedger = exportIncludeLedger && localScope != null
                        pendingExportSettings = exportIncludeSettings
                        pendingExportPass = exportPassphrase.takeIf { it.isNotEmpty() }?.toCharArray()
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        exportLauncher.launch("ezbook-backup-$stamp.ezbk")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Choose file") }
            },
        )
    }
}
