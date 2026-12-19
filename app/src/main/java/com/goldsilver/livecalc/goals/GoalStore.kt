package com.goldsilver.livecalc.goals

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.goldsilver.livecalc.data.local.AppDatabase
import com.goldsilver.livecalc.data.local.daos.GoalDao
import com.goldsilver.livecalc.data.local.entities.GoalContributionEntity
import com.goldsilver.livecalc.data.local.entities.GoalWithContributions
import com.goldsilver.livecalc.data.local.entities.GoldGoalEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.YearMonth
import java.util.UUID

/**
 * Room-backed store for Gold Goals and GoalContributions.
 * Automatically migrates any legacy SharedPreferences goals (`gold_goals_v1`) into Room once
 * so existing users lose no data on upgrade.
 */
class GoalStore(
    private val dao: GoalDao,
    context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    constructor(context: Context) : this(
        dao = AppDatabase.getDatabase(context).goalDao(),
        context = context
    )

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    init {
        scope.launch {
            dao.purgeAllSoftDeletedGoals()
            migrateLegacyPrefsIfNeeded()
        }
    }

    val goals: StateFlow<List<GoldGoal>> = dao.getActiveGoalsWithContributionsFlow()
        .map { rows -> rows.map(::mapToDomain) }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private suspend fun migrateLegacyPrefsIfNeeded() {
        if (prefs.getBoolean(KEY_MIGRATED_TO_ROOM, false)) return
        val raw = prefs.getString(KEY_GOALS_JSON, null)
        if (!raw.isNullOrBlank() && dao.countAllGoals() == 0) {
            val legacyGoals = runCatching {
                json.decodeFromString<List<GoldGoal>>(raw)
            }.getOrDefault(emptyList())
            if (legacyGoals.isNotEmpty()) {
                val goalEntities = legacyGoals.map { goal ->
                    GoldGoalEntity(
                        id = goal.id,
                        name = goal.name,
                        targetGrams = goal.targetGrams,
                        purityCode = goal.purity.code,
                        targetYear = goal.targetYear,
                        targetMonth = goal.targetMonth,
                        plannedMonthlyRupees = goal.plannedMonthlyRupees,
                        createdAtMillis = goal.createdAtMillis,
                        deletedAtMillis = null,
                        currencyCode = goal.currencyCode
                    )
                }
                val contributionEntities = legacyGoals.flatMap { goal ->
                    goal.contributions.map { c ->
                        GoalContributionEntity(
                            id = c.id,
                            goalId = goal.id,
                            timestampMillis = c.timestampMillis,
                            amountInr = c.amountInr,
                            grams = c.grams,
                            ratePerGram = c.ratePerGram,
                            purityCode = goal.purity.code,
                            currencyCode = c.currencyCode
                        )
                    }
                }
                dao.insertGoalsAndContributions(goalEntities, contributionEntities)
            }
        }
        prefs.edit().putBoolean(KEY_MIGRATED_TO_ROOM, true).apply()
    }

    private fun mapToDomain(item: GoalWithContributions): GoldGoal {
        val goalEntity = item.goal
        val goalPurity = GoalPurity.fromCode(goalEntity.purityCode)
        val sortedContribs = item.contributions
            .sortedByDescending { it.timestampMillis }
            .map { c ->
                GoalContribution(
                    id = c.id,
                    timestampMillis = c.timestampMillis,
                    amountInr = c.amountInr,
                    grams = c.grams,
                    ratePerGram = c.ratePerGram,
                    purity = GoalPurity.fromCode(c.purityCode),
                    currencyCode = c.currencyCode
                )
            }
        return GoldGoal(
            id = goalEntity.id,
            name = goalEntity.name,
            targetGrams = goalEntity.targetGrams,
            purity = goalPurity,
            targetYear = goalEntity.targetYear,
            targetMonth = goalEntity.targetMonth,
            plannedMonthlyRupees = goalEntity.plannedMonthlyRupees,
            contributions = sortedContribs,
            createdAtMillis = goalEntity.createdAtMillis,
            currencyCode = goalEntity.currencyCode
        )
    }

    fun createGoal(
        name: String,
        targetGrams: Double,
        purity: GoalPurity,
        targetMonth: YearMonth,
        plannedMonthlyRupees: Double,
        currencyCode: String
    ): GoldGoal {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val safeGrams = targetGrams.coerceAtLeast(0.01)
        val safeMonthly = plannedMonthlyRupees.coerceAtLeast(0.0)
        val trimmedName = name.trim()
        val entity = GoldGoalEntity(
            id = id,
            name = trimmedName,
            targetGrams = safeGrams,
            purityCode = purity.code,
            targetYear = targetMonth.year,
            targetMonth = targetMonth.monthValue,
            plannedMonthlyRupees = safeMonthly,
            createdAtMillis = now,
            deletedAtMillis = null,
            currencyCode = currencyCode
        )
        scope.launch {
            dao.upsertGoal(entity)
        }
        return GoldGoal(
            id = id,
            name = trimmedName,
            targetGrams = safeGrams,
            purity = purity,
            targetYear = targetMonth.year,
            targetMonth = targetMonth.monthValue,
            plannedMonthlyRupees = safeMonthly,
            contributions = emptyList(),
            createdAtMillis = now,
            currencyCode = currencyCode
        )
    }

    fun updateGoalDetails(
        goalId: String,
        name: String,
        targetGrams: Double,
        purity: GoalPurity,
        targetMonth: YearMonth,
        plannedMonthlyRupees: Double,
        currencyCode: String
    ) {
        val existing = goals.value.firstOrNull { it.id == goalId } ?: return
        val entity = GoldGoalEntity(
            id = existing.id,
            name = name.trim(),
            targetGrams = targetGrams.coerceAtLeast(0.01),
            purityCode = purity.code,
            targetYear = targetMonth.year,
            targetMonth = targetMonth.monthValue,
            plannedMonthlyRupees = plannedMonthlyRupees.coerceAtLeast(0.0),
            createdAtMillis = existing.createdAtMillis,
            deletedAtMillis = null,
            currencyCode = currencyCode
        )
        scope.launch {
            dao.upsertGoal(entity)
        }
    }

    fun updatePlannedMonthly(goalId: String, plannedMonthlyRupees: Double, currencyCode: String) {
        val existing = goals.value.firstOrNull { it.id == goalId } ?: return
        updateGoalDetails(
            goalId = existing.id,
            name = existing.name,
            targetGrams = existing.targetGrams,
            purity = existing.purity,
            targetMonth = existing.targetYearMonth,
            plannedMonthlyRupees = plannedMonthlyRupees,
            currencyCode = currencyCode
        )
    }

    fun updateTargetMonth(goalId: String, targetMonth: YearMonth) {
        val existing = goals.value.firstOrNull { it.id == goalId } ?: return
        updateGoalDetails(
            goalId = existing.id,
            name = existing.name,
            targetGrams = existing.targetGrams,
            purity = existing.purity,
            targetMonth = targetMonth,
            plannedMonthlyRupees = existing.plannedMonthlyRupees,
            currencyCode = existing.currencyCode
        )
    }

    fun softDeleteGoal(goalId: String) {
        scope.launch {
            dao.softDeleteGoal(goalId, System.currentTimeMillis())
        }
    }

    fun restoreGoal(goalId: String) {
        scope.launch {
            dao.restoreGoal(goalId)
        }
    }

    fun purgeSoftDeletedGoal(goalId: String) {
        scope.launch {
            dao.purgeSoftDeletedGoal(goalId)
        }
    }

    fun addContribution(
        goalId: String,
        amountInr: Double,
        grams: Double,
        ratePerGram: Double,
        purity: GoalPurity,
        currencyCode: String
    ) {
        if (grams <= 0.0 || !grams.isFinite()) return
        val entity = GoalContributionEntity(
            id = UUID.randomUUID().toString(),
            goalId = goalId,
            timestampMillis = System.currentTimeMillis(),
            amountInr = if (amountInr.isFinite() && amountInr > 0.0) amountInr else 0.0,
            grams = grams,
            ratePerGram = if (ratePerGram.isFinite() && ratePerGram > 0.0) ratePerGram else 0.0,
            purityCode = purity.code,
            currencyCode = currencyCode
        )
        scope.launch {
            dao.insertContribution(entity)
        }
    }

    fun deleteContribution(contributionId: String) {
        scope.launch {
            dao.deleteContributionById(contributionId)
        }
    }

    companion object {
        private const val PREFS_NAME = "gold_silver_prefs"
        private const val KEY_GOALS_JSON = "gold_goals_v1"
        private const val KEY_MIGRATED_TO_ROOM = "gold_goals_migrated_room_v1"
    }
}

class GoalsViewModel(private val store: GoalStore) : ViewModel() {

    val goals: StateFlow<List<GoldGoal>> = store.goals

    fun createGoal(
        name: String,
        targetGrams: Double,
        purity: GoalPurity,
        targetMonth: YearMonth,
        plannedMonthlyRupees: Double,
        currencyCode: String
    ): GoldGoal = store.createGoal(name, targetGrams, purity, targetMonth, plannedMonthlyRupees, currencyCode)

    fun updateGoal(
        goalId: String,
        name: String,
        targetGrams: Double,
        purity: GoalPurity,
        targetMonth: YearMonth,
        plannedMonthlyRupees: Double,
        currencyCode: String
    ) = store.updateGoalDetails(goalId, name, targetGrams, purity, targetMonth, plannedMonthlyRupees, currencyCode)

    fun updatePlannedMonthly(goalId: String, plannedMonthlyRupees: Double, currencyCode: String) =
        store.updatePlannedMonthly(goalId, plannedMonthlyRupees, currencyCode)

    fun updateTargetMonth(goalId: String, targetMonth: YearMonth) =
        store.updateTargetMonth(goalId, targetMonth)

    fun softDeleteGoal(goalId: String) = store.softDeleteGoal(goalId)

    fun restoreGoal(goalId: String) = store.restoreGoal(goalId)

    fun purgeSoftDeletedGoal(goalId: String) = store.purgeSoftDeletedGoal(goalId)

    fun addContribution(
        goalId: String,
        amountInr: Double,
        grams: Double,
        ratePerGram: Double,
        purity: GoalPurity,
        currencyCode: String
    ) = store.addContribution(goalId, amountInr, grams, ratePerGram, purity, currencyCode)

    fun deleteContribution(contributionId: String) =
        store.deleteContribution(contributionId)

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appContext = context.applicationContext
                val db = AppDatabase.getDatabase(appContext)
                return GoalsViewModel(GoalStore(db.goalDao(), appContext)) as T
            }
        }
    }
}
