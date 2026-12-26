package io.github.osamaxz0.ezbooknative.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

/**
 * The local mirror: one SQLite file holding the last month/account snapshots
 * the server returned, per scope.
 *
 * It is a **cache**, and every design choice follows from that:
 *
 * - **No destructive fallback from v5 on.** The file is a cache except for
 *   `local:*` scopes, which are the user's ledger (v5), so a drop is allowed
 *   only *from* the pre-v5 versions (v1–v4 held cache only — dropping those
 *   costs one refetch). From v5 a missing migration throws at open, with the
 *   file intact, instead of erasing a local ledger. **Every future bump needs
 *   a real `Migration`** (or another way to preserve `local:*` rows);
 *   `LedgerSchemaGuardTest` fails the build if an entity changes without a
 *   version bump, and `exportSchema` keeps the JSON a migration is written
 *   against.
 * - `allowMainThreadQueries` — the screen composition path
 *   (`LedgerRepo.monthOrDisk`) paints the first frame synchronously, and it
 *   used to do a full-month JSON parse there (up to ~1 s). An indexed read of a
 *   few hundred rows is sub-millisecond after the file is warm; [get] is
 *   warmed on a background thread from [io.github.osamaxz0.ezbooknative.EbApp] so the
 *   file open never lands in a frame.
 * - One process-wide instance, guarded by [instance]; callers go through [get]
 *   so a [closeAndDelete] (clear cache) is transparent to anything holding a
 *   reference.
 */
@Database(
    entities = [
        TxEntity::class,
        TxTagEntity::class,
        TxPictureEntity::class,
        AccountEntity::class,
        MetaEntity::class,
    ],
    // v4 (full multi-currency): tx.sourceCurrency/destinationCurrency.
    // v5 (serverless): account.initialBalanceMinor, and `local:*` scopes became
    // user data rather than cache. v5 is the last version a drop is allowed
    // from, and only for the versions below it (see the class doc); the offline
    // write queue lives in its own DB and is untouched.
    // FUTURE BUMPS MUST MIGRATE, never destructively wipe local:* scopes.
    version = LedgerDb.SCHEMA_VERSION,
    // Exported (app/schemas/<db>/<version>.json, checked in) so the next bump
    // has a schema to write a Migration against. See LedgerSchemaGuardTest.
    exportSchema = true,
)
abstract class LedgerDb : RoomDatabase() {

    abstract fun dao(): LedgerDao

    companion object {
        /** Room schema version; also recorded in backup manifests (0.99.2). */
        const val SCHEMA_VERSION = 5

        private const val NAME = "ledger-mirror.db"

        @Volatile
        private var instance: LedgerDb? = null

        /** The process-wide mirror, opened on first use. */
        fun get(ctx: Context): LedgerDb =
            instance ?: synchronized(this) {
                instance ?: build(ctx.applicationContext).also { instance = it }
            }

        /**
         * True once the file has been opened at least once — lets the warm-up
         * log say whether it actually did the work.
         */
        val isOpen: Boolean get() = instance?.isOpen == true

        private fun build(app: Context): LedgerDb =
            Room.databaseBuilder(app, LedgerDb::class.java, NAME)
                .allowMainThreadQueries()
                // Drop allowed only from the cache-only versions: no `local:*`
                // row can exist below v5. From v5 up there is no fallback, so a
                // version bump without a Migration throws at open — loudly, and
                // with the file (and the user's local ledger) intact — instead
                // of silently wiping it.
                .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4)
                .build()

        /**
         * Drops the whole mirror (Settings → Clear local cache).
         *
         * **Serverless warning:** this deletes `local:*` ledgers too — they
         * are user data in this file now. It must NOT be used by the
         * clear-cache path (`clearLedgerCaches` deletes non-local scopes
         * only); retained for a deliberate full wipe.
         *
         * Closing first matters: deleting a file under an open connection leaves
         * the WAL behind and the delete can fail on some devices. `instance` is
         * nulled so the next [get] builds a fresh, empty database instead of
         * handing out a closed one.
         */
        fun closeAndDelete(ctx: Context) {
            synchronized(this) {
                val db = instance
                instance = null
                runCatching { db?.close() }
                val app = ctx.applicationContext
                listOf("", "-wal", "-shm").forEach { suffix ->
                    runCatching { File(app.getDatabasePath(NAME).path + suffix).delete() }
                }
            }
        }

        /** Bytes on disk (database + WAL/SHM), for the storage inventory. */
        fun sizeBytes(ctx: Context): Long {
            val base = ctx.applicationContext.getDatabasePath(NAME)
            return listOf("", "-wal", "-shm").sumOf { suffix ->
                File(base.path + suffix).let { if (it.exists()) it.length() else 0L }
            }
        }
    }
}
