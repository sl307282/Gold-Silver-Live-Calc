package com.goldsilver.livecalc.data.local.entities

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "jeweller_schemes")
data class SchemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val typeCode: String,
    val monthlyInr: Double,
    val instalments: Int,
    val bonusPercent: Double,
    val makingPercent: Double,
    val makingDiscountPercent: Double,
    val purityCode: String,
    val startEpochDay: Long,
    val isJoined: Boolean,
    val createdAtMillis: Long,
    val deletedAtMillis: Long? = null
)

@Entity(
    tableName = "scheme_payments",
    foreignKeys = [
        ForeignKey(
            entity = SchemeEntity::class,
            parentColumns = ["id"],
            childColumns = ["schemeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["schemeId", "instalmentNumber"], unique = true)]
)
data class SchemePaymentEntity(
    @PrimaryKey val id: String,
    val schemeId: String,
    val instalmentNumber: Int,
    val paidEpochDay: Long,
    val amountInr: Double,
    val ratePerGram: Double,
    val grams: Double
)

data class SchemeWithPayments(
    @Embedded val scheme: SchemeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "schemeId"
    )
    val payments: List<SchemePaymentEntity>
)
