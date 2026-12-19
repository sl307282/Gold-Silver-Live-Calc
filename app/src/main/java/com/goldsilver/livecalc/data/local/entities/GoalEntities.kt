package com.goldsilver.livecalc.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "gold_goals")
data class GoldGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetGrams: Double,
    val purityCode: String,
    val targetYear: Int,
    val targetMonth: Int,
    /** In [currencyCode]; the column name predates multi-currency goals. */
    val plannedMonthlyRupees: Double,
    val createdAtMillis: Long,
    val deletedAtMillis: Long? = null,
    @ColumnInfo(defaultValue = "INR") val currencyCode: String = "INR"
)

@Entity(
    tableName = "goal_contributions",
    foreignKeys = [
        ForeignKey(
            entity = GoldGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["goalId"])]
)
data class GoalContributionEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val timestampMillis: Long,
    /** In [currencyCode], like [ratePerGram]; the column name predates multi-currency goals. */
    val amountInr: Double,
    val grams: Double,
    val ratePerGram: Double,
    val purityCode: String,
    @ColumnInfo(defaultValue = "INR") val currencyCode: String = "INR"
)

data class GoalWithContributions(
    @Embedded val goal: GoldGoalEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "goalId"
    )
    val contributions: List<GoalContributionEntity>
)
