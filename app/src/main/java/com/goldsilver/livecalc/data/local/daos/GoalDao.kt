package com.goldsilver.livecalc.data.local.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.goldsilver.livecalc.data.local.entities.GoalContributionEntity
import com.goldsilver.livecalc.data.local.entities.GoalWithContributions
import com.goldsilver.livecalc.data.local.entities.GoldGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    @Transaction
    @Query("SELECT * FROM gold_goals WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis DESC")
    fun getActiveGoalsWithContributionsFlow(): Flow<List<GoalWithContributions>>

    @Transaction
    @Query("SELECT * FROM gold_goals WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis DESC")
    suspend fun getActiveGoalsWithContributions(): List<GoalWithContributions>

    @Query("SELECT COUNT(*) FROM gold_goals")
    suspend fun countAllGoals(): Int

    // Must stay @Upsert: INSERT OR REPLACE deletes the goal first, which cascades to its savings history.
    @Upsert
    suspend fun upsertGoal(goal: GoldGoalEntity)

    @Upsert
    suspend fun upsertGoals(goals: List<GoldGoalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(contribution: GoalContributionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributions(contributions: List<GoalContributionEntity>)

    @Transaction
    suspend fun insertGoalsAndContributions(
        goals: List<GoldGoalEntity>,
        contributions: List<GoalContributionEntity>
    ) {
        if (goals.isNotEmpty()) upsertGoals(goals)
        if (contributions.isNotEmpty()) insertContributions(contributions)
    }

    @Query("UPDATE gold_goals SET deletedAtMillis = :deletedAtMillis WHERE id = :goalId")
    suspend fun softDeleteGoal(goalId: String, deletedAtMillis: Long)

    @Query("UPDATE gold_goals SET deletedAtMillis = NULL WHERE id = :goalId")
    suspend fun restoreGoal(goalId: String)

    @Query("DELETE FROM gold_goals WHERE id = :goalId AND deletedAtMillis IS NOT NULL")
    suspend fun purgeSoftDeletedGoal(goalId: String)

    @Query("DELETE FROM gold_goals WHERE deletedAtMillis IS NOT NULL")
    suspend fun purgeAllSoftDeletedGoals()

    @Query("DELETE FROM goal_contributions WHERE id = :contributionId")
    suspend fun deleteContributionById(contributionId: String)
}
