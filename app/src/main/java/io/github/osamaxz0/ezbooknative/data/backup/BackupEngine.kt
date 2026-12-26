package io.github.osamaxz0.ezbooknative.data.backup

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import io.github.osamaxz0.ezbooknative.core.AmountMotion
import io.github.osamaxz0.ezbooknative.core.AvatarStore
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.StorageMigration
import io.github.osamaxz0.ezbooknative.data.LedgerMirror
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.ServerAccount
import io.github.osamaxz0.ezbooknative.data.ServerProfile
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.db.AccountEntity
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb
import io.github.osamaxz0.ezbooknative.data.db.MetaEntity
import io.github.osamaxz0.ezbooknative.data.db.TxEntity
import io.github.osamaxz0.ezbooknative.data.db.TxPictureEntity
import io.github.osamaxz0.ezbooknative.data.db.TxTagEntity
import io.github.osamaxz0.ezbooknative.data.defaultProfileName
import io.github.osamaxz0.ezbooknative.data.installLocalProfile
import io.github.osamaxz0.ezbooknative.data.isLocalProfile
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.data.normalisedProfileUrl
import io.github.osamaxz0.ezbooknative.data.pendingPhotoDir
import io.github.osamaxz0.ezbooknative.data.renameAccount
import io.github.osamaxz0.ezbooknative.data.renameProfile
import io.github.osamaxz0.ezbooknative.data.localScopeKey
import io.github.osamaxz0.ezbooknative.data.saveProfiles
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.CancellationException

/** Which parts of a backup a restore should apply. */
data class RestoreOptions(
    val restoreLedger: Boolean = true,
    val restoreSettings: Boolean = true,
)

/** What a restore did — for the confirmation line. */
data class RestoreResult(
    val ledgerRestored: Boolean,
    /** True when no local ledger existed and one was created from the backup. */
    val createdNewLedger: Boolean,
    val ledgerName: String,
    val accounts: Int,
    val transactions: Int,
    val photos: Int,
    /** Photos the backup listed but whose bytes were already gone at export time. */
    val missingPhotos: Int,
    val settingsApplied: Int,
    val serversAdded: Int,
)

/** What an export wrote — for the confirmation line. */
data class ExportSummary(
    val ledgerExported: Boolean,
    val transactions: Int,
    val photos: Int,
    /** Photo rows whose bytes were missing at export time (kept as null refs). */
    val missingPhotos: Int = 0,
    val settingsExported: Boolean,
    val encrypted: Boolean,
)

/**
 * Backup export and restore (0.99.2). Everything here is **blocking** and
 * must run on `Dispatchers.IO`. Archive format: [BackupArchive]; envelope:
 * [BackupCrypto]; the decisions that need no Android: [BackupRules].
 *
 * Scope of a backup: the **local (serverless) ledger** — the only data that
 * exists nowhere but this phone — plus non-secret settings and the list of
 * saved servers (URL, label, username; never a token). Server data is the
 * server's own backup problem and is not touched.
 *
 * Restore guarantees:
 * - The archive is fully read and validated (and photos staged on disk)
 *   before anything in the app changes.
 * - The ledger's rows are replaced in one DB transaction: all or nothing.
 * - Balances are never taken from the file: accounts are written with their
 *   opening balance and recomputed from the transactions by the same pure
 *   function the live ledger uses.
 * - Photos get fresh file names in `filesDir`; the previous ledger's photo
 *   files are deleted only after the new rows are committed.
 * - Nothing secret is restored; saved servers return signed out.
 */
object BackupEngine {

    private const val AVATAR_ENTRY = "avatar.png"
    private const val STAGING_DIR = "restore-staging"

    @Volatile internal var testFailRestoreScope: (() -> Unit)? = null

    // ── export ───────────────────────────────────────────────────────────

    /** The local ledger's scope for the saved local profile, or null when there is none. */
    fun localScope(store: TokenStore): String? =
        store.loadProfiles().firstOrNull { it.isLocalProfile() }?.let { localScopeKey(it) }

    /**
     * Writes a backup to [out] (closed when done). [ledgerScope] null means a
     * settings-only backup. [passphrase] null/empty means unencrypted.
     */
    fun export(
        ctx: Context,
        store: TokenStore,
        ledgerScope: String?,
        includeSettings: Boolean,
        passphrase: CharArray?,
        out: OutputStream,
        now: Long = System.currentTimeMillis(),
        onProgress: ((String) -> Unit)? = null,
        isCancelled: (() -> Boolean)? = null,
    ): ExportSummary {
        require(ledgerScope != null || includeSettings) { "Nothing to back up" }
        require(ledgerScope == null || LedgerRepo.isLocalScopeKey(ledgerScope)) { "Only a local ledger can be backed up" }
        val app = ctx.applicationContext

        var ledger: BackupLedger? = null
        var missingPhotos = 0
        // Photo files to stream after the JSON entries: archive name → file.
        val photoFiles = LinkedHashMap<String, File>()
        if (ledgerScope != null) {
            val snap = LedgerDb.get(app).dao().snapshotScope(ledgerScope)
            val txIds = snap.txs.mapTo(HashSet()) { it.id }
            val meta = LinkedHashMap<String, String>()
            snap.meta.sortedBy { it.key }.forEach { if (!BackupRules.isStampKey(it.key)) meta[it.key] = it.value }

            val pictures = ArrayList<BackupPicture>()
            var n = 0
            val totalPics = snap.pictures.count { it.txId in txIds }
            var scanned = 0
            for (p in snap.pictures) {
                if (p.txId !in txIds) continue
                if (isCancelled?.invoke() == true) throw CancellationException("Export cancelled")
                scanned++
                if (scanned % 25 == 0 || scanned == totalPics) onProgress?.invoke("Preparing photos $scanned/$totalPics…")
                val path = p.originalUrl
                val f = if (path.startsWith("/")) File(path) else null
                val name = if (f != null && f.isFile) "p${++n}.jpg" else null
                if (name != null) photoFiles[name] = f!! else if (path.isNotBlank()) missingPhotos++
                pictures += BackupPicture(p.txId, p.pictureId, name)
            }
            val avatarFile = AvatarStore.read(app, ledgerScope)?.file?.takeIf { it.isFile }
            if (avatarFile != null) photoFiles[AVATAR_ENTRY] = avatarFile

            val name = meta["local_name"].orEmpty().ifBlank { "My ledger" }
            val currency = meta["currency"].orEmpty().ifBlank { snap.accounts.firstOrNull()?.currency.orEmpty() }
            ledger = BackupLedger(
                name = name,
                currency = currency,
                accounts = snap.accounts.map { it.toBackup() },
                transactions = snap.txs.map { it.toBackup() },
                tags = snap.tags.filter { it.txId in txIds }.map { BackupTag(it.txId, it.tagId, it.name, it.hidden) },
                pictures = pictures,
                avatar = if (avatarFile != null) AVATAR_ENTRY else null,
                meta = meta,
            )
        }

        val settings = if (includeSettings) {
            val servers = store.loadProfiles().filterNot { it.isLocalProfile() }.map { p ->
                val names = p.accounts.mapNotNull { it.username?.trim()?.takeIf { u -> u.isNotBlank() } }
                    .distinct()
                BackupProfile(
                    label = p.name,
                    url = normalisedProfileUrl(p.url),
                    usernames = names,
                )
            }
            BackupSettings(BackupRules.exportablePrefs(store.prefs.all), servers)
        } else null

        val (versionName, versionCode) = appVersion(app)
        val photoCount = ledger?.pictures?.count { it.file != null } ?: 0
        val manifest = BackupManifest(
            formatVersion = BackupFormat.CURRENT,
            appVersionName = versionName,
            appVersionCode = versionCode,
            dbSchemaVersion = LedgerDb.SCHEMA_VERSION,
            createdAtMs = now,
            ledgerName = ledger?.name.orEmpty(),
            currency = ledger?.currency.orEmpty(),
            accountCount = ledger?.accounts?.size ?: 0,
            transactionCount = ledger?.transactions?.size ?: 0,
            tagCount = ledger?.tags?.size ?: 0,
            pictureCount = photoCount,
            hasLedger = ledger != null,
            hasSettings = settings != null,
        )

        onProgress?.invoke("Writing backup…")
        BackupArchiveWriter(out, passphrase).use { w ->
            if (isCancelled?.invoke() == true) throw CancellationException("Export cancelled")
            w.writeManifest(manifest)
            ledger?.let { w.writeLedger(it) }
            settings?.let { w.writeSettings(it) }
            var done = 0
            for ((name, file) in photoFiles) {
                if (isCancelled?.invoke() == true) throw CancellationException("Export cancelled")
                done++
                if (done % 10 == 0 || done == photoFiles.size) onProgress?.invoke("Writing photos $done/${photoFiles.size}…")
                FileInputStream(file).use { w.writePicture(name, it) }
            }
        }
        return ExportSummary(
            ledgerExported = ledger != null,
            transactions = ledger?.transactions?.size ?: 0,
            photos = photoCount,
            missingPhotos = missingPhotos,
            settingsExported = settings != null,
            encrypted = passphrase != null && passphrase.isNotEmpty(),
        )
    }

    // ── preview / verify ─────────────────────────────────────────────────

    /**
     * Reads just the manifest (counts, ledger name, backup date) for the
     * restore preview. Also the early place a wrong passphrase shows up.
     */
    fun preview(input: InputStream, passphrase: CharArray?): BackupManifest =
        BackupArchive.readManifest(input, passphrase)

    /**
     * Fully decrypts and validates an archive (manifest, ledger/settings JSON,
     * every photo entry) without applying anything. Use for "Verify backup".
     */
    fun verify(input: InputStream, passphrase: CharArray?) {
        val staging = File.createTempFile("ebk-verify-", ".dir")
        staging.delete()
        staging.mkdirs()
        try {
            BackupArchive.read(input, passphrase, File(staging, "pictures"))
        } finally {
            staging.deleteRecursively()
        }
    }

    /** Photo rows in [ledgerScope] whose files are missing now (export warning). */
    fun missingPhotoCount(ctx: Context, ledgerScope: String): Int {
        val snap = LedgerDb.get(ctx.applicationContext).dao().snapshotScope(ledgerScope)
        val txIds = snap.txs.mapTo(HashSet()) { it.id }
        return snap.pictures.count { p ->
            p.txId in txIds && p.originalUrl.isNotBlank() && !File(p.originalUrl).isFile
        }
    }

    /** One rolling pre-restore safety copy in app-private storage (keeps last 1). */
    fun safetyCopyBeforeRestore(ctx: Context, store: TokenStore, ledgerScope: String): File? {
        val dir = File(ctx.filesDir, "backup-safety").apply { mkdirs() }
        val tmp = File(dir, "pre-restore.ezbk.tmp")
        val out = File(dir, "pre-restore.ezbk")
        return runCatching {
            tmp.outputStream().use { os ->
                export(ctx, store, ledgerScope = ledgerScope, includeSettings = false, passphrase = null, out = os)
            }
            if (!tmp.renameTo(out)) {
                out.delete()
                if (!tmp.renameTo(out)) throw java.io.IOException("Could not finalize safety copy")
            }
            out
        }.onFailure {
            Debug.log("backup", it)
            runCatching { tmp.delete() }
        }.getOrNull()
    }

    // ── restore ──────────────────────────────────────────────────────────

    /**
     * Restores from [input] (closed by the caller). Throws the typed errors of
     * [BackupArchive.read] before touching any app data; once it starts
     * writing, the ledger swap is atomic.
     *
     * With [RestoreOptions.restoreLedger] and an existing local ledger, that
     * ledger's data is replaced in place (the caller must already have asked
     * the user for the typed-name confirmation). With none, a new local ledger
     * is created from the backup and becomes the active connection.
     */
    fun restore(
        ctx: Context,
        store: TokenStore,
        input: InputStream,
        passphrase: CharArray?,
        options: RestoreOptions = RestoreOptions(),
        onProgress: ((String) -> Unit)? = null,
        isCancelled: (() -> Boolean)? = null,
    ): RestoreResult {
        val app = ctx.applicationContext
        val staging = File(app.filesDir, STAGING_DIR)
        staging.deleteRecursively()
        staging.mkdirs()
        try {
            onProgress?.invoke("Reading backup…")
            val c = BackupArchive.read(input, passphrase, File(staging, "pictures"))
            val ledger = c.ledger?.takeIf { options.restoreLedger }
            val settings = c.settings?.takeIf { options.restoreSettings }
            if (ledger == null && settings == null) {
                throw CorruptBackupException("There is nothing in this backup to restore")
            }
            ledger?.let { BackupRules.validateLedger(it) }
            if (isCancelled?.invoke() == true) throw CancellationException("Restore cancelled")

            var result = RestoreResult(
                ledgerRestored = false, createdNewLedger = false, ledgerName = "",
                accounts = 0, transactions = 0, photos = 0, missingPhotos = 0,
                settingsApplied = 0, serversAdded = 0,
            )
            if (ledger != null) result = restoreLedger(app, store, ledger, c.pictureFiles, result, onProgress, isCancelled)
            if (isCancelled?.invoke() == true) throw CancellationException("Restore cancelled")
            if (settings != null) result = restoreSettings(store, settings, result)
            return result
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun restoreLedger(
        app: Context,
        store: TokenStore,
        ledger: BackupLedger,
        staged: Map<String, File>,
        base: RestoreResult,
        onProgress: ((String) -> Unit)? = null,
        isCancelled: (() -> Boolean)? = null,
    ): RestoreResult {
        val existing: ServerProfile? = store.loadProfiles().firstOrNull { it.isLocalProfile() }
        val existingScope = existing?.let { localScopeKey(it) }
        val ledgerId = if (existingScope != null) existingScope.removePrefix("local:") else UUID.randomUUID().toString()
        val scope = LedgerRepo.localScopeKey(ledgerId)
        val createdNew = existingScope == null

        // Rolling safety copy before replacing an existing ledger (keeps last 1).
        if (!createdNew) {
            safetyCopyBeforeRestore(app, store, scope)
        }

        val dao = LedgerDb.get(app).dao()
        val photoDir = pendingPhotoDir(app)

        // Old photo files of the ledger being replaced — deleted only after the swap commits.
        val oldPhotoPaths = if (createdNew) emptyList() else
            dao.allScopePictures(scope).map { it.originalUrl }.filter { it.startsWith("/") }

        // 1) Move staged photos into their final home under fresh names. Nothing in
        //    the DB refers to them yet, so a failure here leaves the app unchanged
        //    (the moved files are removed again).
        val placed = ArrayList<File>()
        val pictureRows = ArrayList<TxPictureEntity>()
        var missing = 0
        try {
            val totalPics = ledger.pictures.size
            var donePics = 0
            for (p in ledger.pictures) {
                if (isCancelled?.invoke() == true) throw CancellationException("Restore cancelled")
                val src = p.file?.let { staged[it] }
                if (src == null) { missing++; continue }
                val dest = File(photoDir, UUID.randomUUID().toString() + ".jpg")
                if (!StorageMigration.moveFile(src, dest)) throw java.io.IOException("Could not store a restored photo")
                placed += dest
                pictureRows += TxPictureEntity(scope, p.txId, p.pictureId, dest.absolutePath)
                donePics++
                if (donePics % 10 == 0 || donePics == totalPics) onProgress?.invoke("Restoring photos $donePics/$totalPics…")
            }

            if (isCancelled?.invoke() == true) throw CancellationException("Restore cancelled")
            // 2) Atomic swap of the scope's rows.
            onProgress?.invoke("Applying ledger…")
            val meta = LinkedHashMap(BackupRules.restorableMeta(ledger.meta))
            meta.putIfAbsent("local_name", ledger.name.ifBlank { "My ledger" })
            meta.putIfAbsent("currency", ledger.currency)
            AmountMotion.expectChange()
            testFailRestoreScope?.invoke()
            dao.restoreScope(
                scope = scope,
                accounts = ledger.accounts.map { it.toEntity(scope) },
                txs = ledger.transactions.map { it.toEntity(scope) },
                tags = ledger.tags.map { TxTagEntity(scope, it.txId, it.tagId, it.name, it.hidden) },
                pictures = pictureRows,
                meta = meta.map { (k, v) -> MetaEntity(scope, k, v) },
            )
        } catch (t: Throwable) {
            placed.forEach { runCatching { it.delete() } }
            throw t
        }

        // 3) Balances come from the opening balances + transactions, never from the file.
        runCatching {
            val mirror = LedgerMirror(app)
            val accounts = mirror.readAccounts(scope).orEmpty()
            mirror.writeAccounts(scope, LedgerRepo.recomputeBalancesPure(accounts, mirror.allTxs(scope)), touchStamp = false)
        }.onFailure { Debug.log("backup", it) } // self-heals: local accounts() recomputes on read

        // 4) Profile wiring.
        val name = ledger.name.ifBlank { "My ledger" }
        if (createdNew) {
            store.installLocalProfile(ledgerId, name)
        } else {
            existing.let { p ->
                store.renameProfile(p.id, name, p.url)
                p.activeAccount()?.let { store.renameAccount(p.id, it.id, name) }
            }
        }

        // 5) Avatar, then cleanup of the replaced ledger's old photo files.
        val avatarSrc = ledger.avatar?.let { staged[it] }
        if (avatarSrc != null) {
            runCatching { AvatarStore.store(app, scope, avatarSrc.readBytes(), "") }.onFailure { Debug.log("backup", it) }
        } else {
            AvatarStore.forget(app, scope)
        }
        val canonicalDir = runCatching { photoDir.canonicalFile }.getOrNull()
        for (path in oldPhotoPaths) {
            val f = File(path)
            // Only ever delete inside the app's own photo directory.
            if (canonicalDir != null && runCatching { f.canonicalFile.parentFile == canonicalDir }.getOrDefault(false)) {
                runCatching { f.delete() }
            }
        }

        return base.copy(
            ledgerRestored = true,
            createdNewLedger = createdNew,
            ledgerName = name,
            accounts = ledger.accounts.size,
            transactions = ledger.transactions.size,
            photos = pictureRows.size,
            missingPhotos = missing,
        )
    }

    private fun restoreSettings(store: TokenStore, s: BackupSettings, base: RestoreResult): RestoreResult {
        val prefs = BackupRules.applicablePrefs(s.prefs)
        val current = store.loadProfiles()
        val add = BackupRules.newProfiles(s.profiles, current.map { it.url })
        if (prefs.isEmpty() && add.isEmpty()) return base

        // Compute first, then apply: prefs are written before profile save so a
        // failure mid-way leaves prefs applied but no new profiles (harmless) —
        // never a half-mutated profile list. Callers get a failure and can retry.
        val previousProfiles = current
        if (prefs.isNotEmpty()) {
            val edit = store.prefs.edit()
            for (p in prefs) when (p.type) {
                BackupPref.TYPE_BOOL -> edit.putBoolean(p.key, p.value as Boolean)
                BackupPref.TYPE_INT -> edit.putInt(p.key, p.value as Int)
            }
            edit.apply()
        }
        try {
            if (add.isNotEmpty()) {
                // Signed out by construction: tokenless placeholder accounts
                // keep the known username/profile name visible ("Needs sign in")
                // without restoring any secret.
                val created = add.map {
                    val usernames = it.usernames.map { u -> u.trim() }.filter { u -> u.isNotBlank() }.distinct()
                    val accounts = usernames.map { u ->
                        ServerAccount(
                            id = UUID.randomUUID().toString(),
                            label = u,
                            token = "",
                            username = u,
                        )
                    }
                    ServerProfile(
                        id = UUID.randomUUID().toString(),
                        name = it.label.ifBlank { defaultProfileName(it.url) },
                        url = normalisedProfileUrl(it.url),
                        accounts = accounts,
                        activeAccountId = accounts.firstOrNull()?.id,
                    )
                }
                store.saveProfiles(previousProfiles + created)
            }
        } catch (t: Throwable) {
            // Best-effort rollback of the profile list; prefs already applied.
            runCatching { store.saveProfiles(previousProfiles) }
            throw t
        }
        return base.copy(settingsApplied = prefs.size, serversAdded = add.size)
    }

    // ── mapping ──────────────────────────────────────────────────────────

    private fun appVersion(app: Context): Pair<String, Int> = runCatching {
        val info = app.packageManager.getPackageInfo(app.packageName, 0)
        (info.versionName ?: "") to PackageInfoCompat.getLongVersionCode(info).toInt()
    }.getOrDefault("" to 0)

    private fun AccountEntity.toBackup() = BackupAccount(
        id = id, ord = ord, name = name, currency = currency, initialBalanceMinor = initialBalanceMinor,
        isAsset = isAsset, isLiability = isLiability, hidden = hidden, parentName = parentName,
        parentId = parentId, category = category, comment = comment, type = type, color = color,
        iconId = iconId, iconType = iconType,
    )

    /** Balances are deliberately dropped: restore recomputes them. */
    private fun BackupAccount.toEntity(scope: String) = AccountEntity(
        scope = scope, id = id, ord = ord, name = name, currency = currency,
        balanceMinor = initialBalanceMinor, initialBalanceMinor = initialBalanceMinor,
        isAsset = isAsset, isLiability = isLiability, hidden = hidden, parentName = parentName,
        parentId = parentId, category = category, comment = comment, type = type, color = color,
        iconId = iconId, iconType = iconType,
    )

    private fun TxEntity.toBackup() = BackupTx(
        id = id, ym = ym, type = type, time = time, timeSequenceId = timeSequenceId, utcOffset = utcOffset,
        sourceAmount = sourceAmount, destinationAmount = destinationAmount, categoryId = categoryId,
        categoryName = categoryName, categoryColor = categoryColor, categoryIconId = categoryIconId,
        categoryIconType = categoryIconType, accountName = accountName, accountColor = accountColor,
        accountIconId = accountIconId, accountIconType = accountIconType,
        destinationAccountName = destinationAccountName, destinationAccountColor = destinationAccountColor,
        destinationAccountIconId = destinationAccountIconId,
        destinationAccountIconType = destinationAccountIconType, sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId, sourceCurrency = sourceCurrency,
        destinationCurrency = destinationCurrency, comment = comment, editable = editable,
        latitude = latitude, longitude = longitude,
    )

    private fun BackupTx.toEntity(scope: String) = TxEntity(
        scope = scope, id = id, ym = ym, type = type, time = time, timeSequenceId = timeSequenceId,
        utcOffset = utcOffset, sourceAmount = sourceAmount, destinationAmount = destinationAmount,
        categoryId = categoryId, categoryName = categoryName, categoryColor = categoryColor,
        categoryIconId = categoryIconId, categoryIconType = categoryIconType, accountName = accountName,
        accountColor = accountColor, accountIconId = accountIconId, accountIconType = accountIconType,
        destinationAccountName = destinationAccountName, destinationAccountColor = destinationAccountColor,
        destinationAccountIconId = destinationAccountIconId,
        destinationAccountIconType = destinationAccountIconType, sourceAccountId = sourceAccountId,
        destinationAccountId = destinationAccountId, sourceCurrency = sourceCurrency,
        destinationCurrency = destinationCurrency, comment = comment, editable = editable,
        latitude = latitude, longitude = longitude,
    )
}
