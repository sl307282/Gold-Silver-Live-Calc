package com.goldsilver.livecalc.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.goldsilver.livecalc.data.local.daos.AlertDao
import com.goldsilver.livecalc.data.local.daos.GoalDao
import com.goldsilver.livecalc.data.local.daos.RateDao
import com.goldsilver.livecalc.data.local.daos.SchemeDao
import com.goldsilver.livecalc.data.local.daos.VerificationDao
import com.goldsilver.livecalc.data.local.entities.AlertEntity
import com.goldsilver.livecalc.data.local.entities.GoalContributionEntity
import com.goldsilver.livecalc.data.local.entities.GoldGoalEntity
import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.data.local.entities.SchemeEntity
import com.goldsilver.livecalc.data.local.entities.SchemePaymentEntity
import com.goldsilver.livecalc.data.local.entities.VerificationEntity

@Database(
    entities = [
        RateEntity::class,
        AlertEntity::class,
        VerificationEntity::class,
        GoldGoalEntity::class,
        GoalContributionEntity::class,
        SchemeEntity::class,
        SchemePaymentEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun rateDao(): RateDao
    abstract fun alertDao(): AlertDao
    abstract fun verificationDao(): VerificationDao
    abstract fun goalDao(): GoalDao
    abstract fun schemeDao(): SchemeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE price_alerts ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gold_goals` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetGrams` REAL NOT NULL,
                        `purityCode` TEXT NOT NULL,
                        `targetYear` INTEGER NOT NULL,
                        `targetMonth` INTEGER NOT NULL,
                        `plannedMonthlyRupees` REAL NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `deletedAtMillis` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_contributions` (
                        `id` TEXT NOT NULL,
                        `goalId` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `amountInr` REAL NOT NULL,
                        `grams` REAL NOT NULL,
                        `ratePerGram` REAL NOT NULL,
                        `purityCode` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`goalId`) REFERENCES `gold_goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_goal_contributions_goalId` ON `goal_contributions` (`goalId`)"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE gold_goals ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'")
                db.execSQL("ALTER TABLE goal_contributions ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `jeweller_schemes` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `typeCode` TEXT NOT NULL,
                        `monthlyInr` REAL NOT NULL,
                        `instalments` INTEGER NOT NULL,
                        `bonusPercent` REAL NOT NULL,
                        `makingPercent` REAL NOT NULL,
                        `makingDiscountPercent` REAL NOT NULL,
                        `purityCode` TEXT NOT NULL,
                        `startEpochDay` INTEGER NOT NULL,
                        `isJoined` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `deletedAtMillis` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheme_payments` (
                        `id` TEXT NOT NULL,
                        `schemeId` TEXT NOT NULL,
                        `instalmentNumber` INTEGER NOT NULL,
                        `paidEpochDay` INTEGER NOT NULL,
                        `amountInr` REAL NOT NULL,
                        `ratePerGram` REAL NOT NULL,
                        `grams` REAL NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`schemeId`) REFERENCES `jeweller_schemes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_scheme_payments_schemeId_instalmentNumber` " +
                        "ON `scheme_payments` (`schemeId`, `instalmentNumber`)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gold_silver_calc_db"
                )
                    .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
