package com.habitat.companion.v4.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.habitat.companion.v4.core.data.db.calendar.CalendarEventLinkDao
import com.habitat.companion.v4.core.data.db.calendar.CalendarEventLinkEntity
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineEntity
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperEventEntity
import com.habitat.companion.v4.core.data.db.proofs.ProofDao
import com.habitat.companion.v4.core.data.db.proofs.ProofRecordEntity
import com.habitat.companion.v4.core.data.db.tasks.SubtaskDao
import com.habitat.companion.v4.core.data.db.tasks.SubtaskEntity
import com.habitat.companion.v4.core.data.db.tasks.TaskDao
import com.habitat.companion.v4.core.data.db.tasks.TaskEntity
import com.habitat.companion.v4.core.data.db.timebank.TimeBankDao
import com.habitat.companion.v4.core.data.db.timebank.TimeBankLedgerEntity

/**
 * Single Room database ("habitat.db") for Habitat V4.
 * Explicit migrations 1->2, 2->3, 3->4, and 4->5 preserve all existing rows.
 * Destructive fallback is strictly forbidden.
 */
@Database(
    entities = [
        AppMetaEntity::class,
        TimeBankLedgerEntity::class,
        CurboxBaselineEntity::class,
        CurboxTamperEventEntity::class,
        ProofRecordEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        CalendarEventLinkEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class HabitatDatabase : RoomDatabase() {
    abstract fun appMetaDao(): AppMetaDao
    abstract fun timeBankDao(): TimeBankDao
    abstract fun curboxBaselineDao(): CurboxBaselineDao
    abstract fun curboxTamperDao(): CurboxTamperDao
    abstract fun proofDao(): ProofDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun calendarEventLinkDao(): CalendarEventLinkDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `proof_records` (
                        `id` TEXT NOT NULL,
                        `taskTitle` TEXT NOT NULL,
                        `tier` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `tagsCsv` TEXT NOT NULL,
                        `verdictNote` TEXT NOT NULL,
                        `awardedMinutes` INTEGER NOT NULL,
                        `photoPath` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `gradedAtEpochMs` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tasks` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `tagsCsv` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `dueEpochMs` INTEGER,
                        `hasDueTime` INTEGER NOT NULL,
                        `recurrenceRule` TEXT,
                        `suggestedTier` TEXT NOT NULL,
                        `isBumFiller` INTEGER NOT NULL,
                        `bumRoast` TEXT,
                        `status` TEXT NOT NULL,
                        `tasksOrgRemoteId` TEXT,
                        `linkedProofId` TEXT,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subtasks` (
                        `id` TEXT NOT NULL,
                        `parentTaskId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`parentTaskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_subtasks_parentTaskId` ON `subtasks` (`parentTaskId`)",
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `isFrog` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `aiProofRequired` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `sourceList` TEXT NOT NULL DEFAULT 'Local'")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `calendar_event_links` (
                        `linkId` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `calendarId` INTEGER NOT NULL,
                        `eventId` INTEGER NOT NULL,
                        `lastScheduledStartMs` INTEGER NOT NULL,
                        `lastScheduledEndMs` INTEGER NOT NULL,
                        `lastHash` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`linkId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_calendar_event_links_entityType_entityId` ON `calendar_event_links` (`entityType`, `entityId`)",
                )
            }
        }

        fun create(context: Context): HabitatDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                HabitatDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()
    }
}
