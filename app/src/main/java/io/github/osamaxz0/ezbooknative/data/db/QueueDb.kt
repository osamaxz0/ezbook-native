package io.github.osamaxz0.ezbooknative.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * One queued offline write (0.92.21). Queued writes are **user data**, not
 * cache: this lives in its own database file (`ledger-queue.db`) precisely so
 * the mirror's destructive migrations and Settings → Clear local cache can
 * never drop them. Schema changes here need real migrations (no destructive
 * fallback) — or an export/import of the rows, never a silent wipe.
 *
 * [payloadJson] is the exact API body for CREATE/UPDATE (with negative
 * placeholder picture ids for not-yet-uploaded local photos, resolved at
 * push time, and a stable `clientSessionId` for CREATE dedupe). [baseJson]
 * is the server row the UPDATE/DELETE was based on, for the reconnect
 * conflict compare. [photosJson] is `[{tempId, file, session, uploadedId}]`.
 * [force] skips the conflict compare (owner chose "keep mine").
 */
@Entity(
    tableName = "pending_op",
    indices = [Index("scope", "txId"), Index("scope", "createdAt")],
)
data class PendingOpEntity(
    @PrimaryKey(autoGenerate = true) val opId: Long = 0,
    val scope: String,
    val kind: String,
    val txId: Long,
    val payloadJson: String,
    val baseJson: String,
    val clientSessionId: String,
    val state: String,
    val error: String? = null,
    val force: Int = 0,
    val createdAt: Long,
    val photosJson: String = "[]",
)

@Dao
interface QueueDao {
    @Query("SELECT * FROM pending_op WHERE scope = :scope ORDER BY opId ASC")
    fun flow(scope: String): Flow<List<PendingOpEntity>>

    @Query("SELECT * FROM pending_op WHERE scope = :scope ORDER BY opId ASC")
    fun all(scope: String): List<PendingOpEntity>

    @Query("SELECT COUNT(*) FROM pending_op WHERE scope = :scope")
    fun count(scope: String): Int

    @Query("SELECT * FROM pending_op WHERE scope = :scope AND txId = :txId ORDER BY opId ASC LIMIT 1")
    fun forTx(scope: String, txId: Long): PendingOpEntity?

    @Insert
    fun insert(op: PendingOpEntity): Long

    @Update
    fun update(op: PendingOpEntity)

    @Query("DELETE FROM pending_op WHERE scope = :scope AND opId = :opId")
    fun delete(scope: String, opId: Long)

    @Query("DELETE FROM pending_op WHERE scope = :scope AND txId = :txId")
    fun deleteForTx(scope: String, txId: Long)

    /**
     * Literal substring swap of a photo directory path across every queued
     * op's JSON columns (0.99.0 cacheDir → filesDir move). Callers run it
     * for both the raw path and its `\/`-escaped JSON spelling.
     */
    @Query(
        "UPDATE pending_op SET photosJson = REPLACE(photosJson, :oldPrefix, :newPrefix), " +
            "payloadJson = REPLACE(payloadJson, :oldPrefix, :newPrefix), " +
            "baseJson = REPLACE(baseJson, :oldPrefix, :newPrefix)"
    )
    fun rewritePathPrefix(oldPrefix: String, newPrefix: String)
}

@Database(
    entities = [PendingOpEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class QueueDb : RoomDatabase() {
    abstract fun queueDao(): QueueDao

    companion object {
        private const val NAME = "ledger-queue.db"

        @Volatile
        private var instance: QueueDb? = null

        fun get(ctx: Context): QueueDb =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    ctx.applicationContext, QueueDb::class.java, NAME,
                )
                    .allowMainThreadQueries()
                    .build()
                    .also { instance = it }
            }
    }
}
