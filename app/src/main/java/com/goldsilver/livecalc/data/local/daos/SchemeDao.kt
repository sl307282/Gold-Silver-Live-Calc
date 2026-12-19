package com.goldsilver.livecalc.data.local.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.goldsilver.livecalc.data.local.entities.SchemeEntity
import com.goldsilver.livecalc.data.local.entities.SchemePaymentEntity
import com.goldsilver.livecalc.data.local.entities.SchemeWithPayments
import kotlinx.coroutines.flow.Flow

@Dao
interface SchemeDao {

    @Transaction
    @Query("SELECT * FROM jeweller_schemes WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis DESC")
    fun getActiveSchemesFlow(): Flow<List<SchemeWithPayments>>

    // Must stay @Upsert: INSERT OR REPLACE deletes the parent row first, which cascades to its payments.
    @Upsert
    suspend fun upsertScheme(scheme: SchemeEntity)

    /** A second payment for the same instalment is ignored (unique index), so double taps are harmless. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPayment(payment: SchemePaymentEntity)

    @Query("DELETE FROM scheme_payments WHERE id = :paymentId")
    suspend fun deletePayment(paymentId: String)

    @Query("UPDATE jeweller_schemes SET deletedAtMillis = :deletedAtMillis WHERE id = :schemeId")
    suspend fun softDeleteScheme(schemeId: String, deletedAtMillis: Long)

    @Query("UPDATE jeweller_schemes SET deletedAtMillis = NULL WHERE id = :schemeId")
    suspend fun restoreScheme(schemeId: String)

    @Query("DELETE FROM jeweller_schemes WHERE deletedAtMillis IS NOT NULL")
    suspend fun purgeSoftDeletedSchemes()
}
