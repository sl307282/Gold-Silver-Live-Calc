package com.goldsilver.livecalc

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.goldsilver.livecalc.data.local.AppDatabase
import com.goldsilver.livecalc.data.local.entities.GoalContributionEntity
import com.goldsilver.livecalc.data.local.entities.GoldGoalEntity
import com.goldsilver.livecalc.data.local.entities.SchemeEntity
import com.goldsilver.livecalc.data.local.entities.SchemePaymentEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Uses its own database file, never the app's real one. */
@RunWith(AndroidJUnit4::class)
class SchemeDatabaseTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "scheme_database_test"

    private val scheme = SchemeEntity(
        "s1", "Shop", "CASH_BONUS", 5_000.0, 11, 100.0, 12.0, 0.0, "22K", 20_000L, true, 1L
    )

    private fun payment(id: String, number: Int) =
        SchemePaymentEntity(id, "s1", number, 20_000L, 5_000.0, 0.0, 0.0)

    private fun open() = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
        .addMigrations(AppDatabase.MIGRATION_8_9)
        .build()

    @Before
    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration8To9_keepsGoalsAndCreatesSchemeTables() = runBlocking {
        open().apply {
            goalDao().upsertGoal(GoldGoalEntity("g1", "Wedding", 50.0, "22K", 2030, 1, 5_000.0, 1L, currencyCode = "AED"))
            goalDao().insertContribution(GoalContributionEntity("c1", "g1", 1L, 5_000.0, 0.5, 10_000.0, "22K"))
            close()
        }
        // Version 8 is version 9 without the scheme tables.
        SQLiteDatabase.openDatabase(context.getDatabasePath(dbName).path, null, SQLiteDatabase.OPEN_READWRITE).use {
            it.execSQL("DROP TABLE scheme_payments")
            it.execSQL("DROP TABLE jeweller_schemes")
            it.version = 8
        }

        val db = open() // Room validates the migrated schema against the entities here.
        val goal = db.goalDao().getActiveGoalsWithContributions().single()
        assertEquals("Wedding", goal.goal.name)
        assertEquals("AED", goal.goal.currencyCode)
        assertEquals(1, goal.contributions.size)
        db.schemeDao().upsertScheme(scheme)
        assertEquals(1, db.schemeDao().getActiveSchemesFlow().first().size)
        db.close()
    }

    @Test
    fun editingAScheme_keepsItsPayments() = runBlocking {
        val db = open()
        val dao = db.schemeDao()
        dao.upsertScheme(scheme)
        dao.insertPayment(payment("p1", 1))
        dao.upsertScheme(scheme.copy(name = "Renamed"))
        val saved = dao.getActiveSchemesFlow().first().single()
        assertEquals("Renamed", saved.scheme.name)
        assertEquals(1, saved.payments.size)
        db.close()
    }

    @Test
    fun duplicateInstalmentIsIgnored_andDeleteCanBeUndoneUntilPurged() = runBlocking {
        val db = open()
        val dao = db.schemeDao()
        dao.upsertScheme(scheme)
        dao.insertPayment(payment("p1", 1))
        dao.insertPayment(payment("p2", 1))
        dao.softDeleteScheme("s1", 5L)
        assertTrue(dao.getActiveSchemesFlow().first().isEmpty())
        dao.restoreScheme("s1")
        assertEquals(listOf("p1"), dao.getActiveSchemesFlow().first().single().payments.map { it.id })
        dao.softDeleteScheme("s1", 6L)
        dao.purgeSoftDeletedSchemes()
        dao.restoreScheme("s1")
        assertTrue(dao.getActiveSchemesFlow().first().isEmpty())
        db.close()
    }
}
