package com.habitat.companion.v4.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineEntity
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperEventEntity
import com.habitat.companion.v4.core.data.db.timebank.TimeBankDao
import com.habitat.companion.v4.core.data.db.timebank.TimeBankLedgerEntity

/**
 * Single Room database ("habitat.db") for Habitat V4.
 * Explicit MIGRATION_1_2 adds Slice 1 daughter tables without touching app_meta.
 * Destructive fallback is strictly forbidden.
 */
@Database(
    entities = [
        AppMetaEntity::class,
        TimeBankLedgerEntity::class,
        CurboxBaselineEntity::class,
        CurboxTamperEventEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class HabitatDatabase : RoomDatabase() {
    abstract fun appMetaDao(): AppMetaDao
    abstract fun timeBankDao(): TimeBankDao
    abstract fun curboxBaselineDao(): CurboxBaselineDao
    abstract fun curboxTamperDao(): CurboxTamperDao

    suspend fun <T> runInHabitatTransaction(block: suspend () -> T): T = withTransaction(block)

    companion object {
        const val DATABASE_NAME = "habitat.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `time_bank_ledger` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `deltaMinutes` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_time_bank_ledger_idempotencyKey` ON `time_bank_ledger` (`idempotencyKey`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `curbox_baselines` (
                        `groupKey` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `sha256Hash` TEXT NOT NULL,
                        `itemCount` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`groupKey`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `curbox_tamper_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupKey` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `detectedAtEpochMs` INTEGER NOT NULL,
                        `dismissed` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun create(context: Context): HabitatDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                HabitatDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
