package com.goldsilver.livecalc

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.goldsilver.livecalc.data.local.AppDatabase
import com.goldsilver.livecalc.goals.GoalPurity
import com.goldsilver.livecalc.goals.GoalStore
import com.goldsilver.livecalc.goals.GoldGoal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.YearMonth

/** Uses its own database and preference files, never the app's real ones. */
@RunWith(AndroidJUnit4::class)
class GoalStoreTest {

    private val dbName = "goal_store_test"
    private val prefsPrefix = "goal_store_test_"
    private val realContext: Context = ApplicationProvider.getApplicationContext()
    private val context = object : ContextWrapper(realContext) {
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            super.getSharedPreferences(prefsPrefix + name, mode)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val month = YearMonth.of(2030, 1)

    private fun openDatabase() = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
        .addMigrations(AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
        .build()

    private fun GoalStore.awaitGoal(condition: (GoldGoal) -> Boolean): GoldGoal = runBlocking {
        withTimeout(5_000) { goals.first { it.size == 1 && condition(it.single()) }.single() }
    }

    @Before
    fun deleteTestFiles() {
        realContext.deleteDatabase(dbName)
        realContext.deleteSharedPreferences(prefsPrefix + "gold_silver_prefs")
    }

    @After
    fun cleanUp() {
        scope.cancel()
        deleteTestFiles()
    }

    @Test
    fun everyKindOfEdit_keepsTheSavingsHistory() {
        val db = openDatabase()
        val store = GoalStore(db.goalDao(), context, scope)
        val id = store.createGoal("Wedding", 50.0, GoalPurity.GOLD_22K, month, 5_000.0, "INR").id
        store.awaitGoal { true }
        store.addContribution(id, 5_000.0, 0.5, 10_000.0, GoalPurity.GOLD_22K, "INR")
        val history = store.awaitGoal { it.contributions.size == 1 }.contributions

        store.updateGoalDetails(id, "Renamed", 60.0, GoalPurity.GOLD_22K, month, 6_000.0, "INR")
        assertEquals(history, store.awaitGoal { it.name == "Renamed" }.contributions)

        store.updatePlannedMonthly(id, 250.0, "AED")
        val replanned = store.awaitGoal { it.plannedMonthlyRupees == 250.0 }
        assertEquals("AED", replanned.currencyCode)
        assertEquals(history, replanned.contributions)

        store.updateTargetMonth(id, month.plusMonths(6))
        val moved = store.awaitGoal { it.targetMonth == 7 }
        assertEquals("AED", moved.currencyCode)
        assertEquals(history, moved.contributions)
        db.close()
    }

    @Test
    fun upgradeFromVersion7_keepsGoalsAndHistoryAsRupees() {
        openDatabase().apply {
            openHelper.writableDatabase
            close()
        }
        // Rebuild version 7: no scheme tables, and goal tables without a currency.
        SQLiteDatabase.openDatabase(realContext.getDatabasePath(dbName).path, null, SQLiteDatabase.OPEN_READWRITE).use {
            it.execSQL("DROP TABLE scheme_payments")
            it.execSQL("DROP TABLE jeweller_schemes")
            it.execSQL("ALTER TABLE gold_goals DROP COLUMN currencyCode")
            it.execSQL("ALTER TABLE goal_contributions DROP COLUMN currencyCode")
            it.execSQL("INSERT INTO gold_goals VALUES ('g1', 'Wedding', 50.0, '22K', 2030, 1, 5000.0, 1, NULL)")
            it.execSQL("INSERT INTO goal_contributions VALUES ('c1', 'g1', 1, 5000.0, 0.5, 10000.0, '22K')")
            it.version = 7
        }

        val db = openDatabase() // Room validates the migrated schema against the entities here.
        val goal = GoalStore(db.goalDao(), context, scope).awaitGoal { true }
        assertEquals("INR", goal.currencyCode)
        assertEquals(5_000.0, goal.plannedMonthlyRupees, 0.0)
        assertEquals("INR", goal.contributions.single().currencyCode)
        db.close()
    }
}
