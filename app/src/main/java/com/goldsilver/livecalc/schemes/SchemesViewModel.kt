package com.goldsilver.livecalc.schemes

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.goldsilver.livecalc.GoldSilverApplication
import com.goldsilver.livecalc.data.local.AppDatabase
import com.goldsilver.livecalc.data.local.daos.SchemeDao
import com.goldsilver.livecalc.data.local.entities.SchemeEntity
import com.goldsilver.livecalc.data.local.entities.SchemePaymentEntity
import com.goldsilver.livecalc.data.local.entities.SchemeWithPayments
import com.goldsilver.livecalc.data.preferences.UserPreferencesRepository
import com.goldsilver.livecalc.goals.GoalPurity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** Writes run in [writeScope] (the application scope) so leaving the screen never drops one. */
class SchemesViewModel(
    private val dao: SchemeDao,
    private val prefsRepository: UserPreferencesRepository,
    private val writeScope: CoroutineScope
) : ViewModel() {

    /** Null until the first database read, so the empty state does not flash. */
    val schemes: StateFlow<List<JewellerScheme>?> = dao.getActiveSchemesFlow()
        .map { rows -> rows.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val editedSettings = MutableStateFlow<ComparisonSettings?>(null)

    val comparisonSettings: StateFlow<ComparisonSettings> =
        combine(prefsRepository.userPrefs, editedSettings) { prefs, edited -> edited ?: prefs.schemeComparison }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                prefsRepository.userPrefs.value.schemeComparison
            )

    fun updateComparisonSettings(settings: ComparisonSettings) {
        editedSettings.value = settings
        writeScope.launch { prefsRepository.setSchemeComparison { editedSettings.value ?: settings } }
    }

    init {
        // Schemes deleted in an earlier visit, whose undo option is gone.
        purgeDeleted()
    }

    fun createScheme(terms: SchemeTerms): String {
        val id = UUID.randomUUID().toString()
        val entity = terms.toEntity(id, System.currentTimeMillis())
        writeScope.launch { dao.upsertScheme(entity) }
        return id
    }

    fun updateScheme(scheme: JewellerScheme, terms: SchemeTerms) {
        writeScope.launch { dao.upsertScheme(terms.toEntity(scheme.id, scheme.createdAtMillis)) }
    }

    fun recordPayment(
        schemeId: String,
        instalmentNumber: Int,
        paidOn: LocalDate,
        amountInr: Double,
        ratePerGram: Double?
    ) {
        val entity = SchemePaymentEntity(
            id = UUID.randomUUID().toString(),
            schemeId = schemeId,
            instalmentNumber = instalmentNumber,
            paidEpochDay = paidOn.toEpochDay(),
            amountInr = amountInr,
            ratePerGram = ratePerGram ?: 0.0,
            grams = if (ratePerGram != null && ratePerGram > 0.0) amountInr / ratePerGram else 0.0
        )
        writeScope.launch { dao.insertPayment(entity) }
    }

    fun deletePayment(paymentId: String) {
        writeScope.launch { dao.deletePayment(paymentId) }
    }

    fun softDeleteScheme(schemeId: String) {
        writeScope.launch { dao.softDeleteScheme(schemeId, System.currentTimeMillis()) }
    }

    fun restoreScheme(schemeId: String) {
        writeScope.launch { dao.restoreScheme(schemeId) }
    }

    private fun purgeDeleted() {
        writeScope.launch { dao.purgeSoftDeletedSchemes() }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = context.applicationContext as GoldSilverApplication
                return SchemesViewModel(
                    AppDatabase.getDatabase(app).schemeDao(), app.userPrefsRepository, app.appScope
                ) as T
            }
        }
    }
}

private fun SchemeTerms.toEntity(id: String, createdAtMillis: Long) = SchemeEntity(
    id = id,
    name = name,
    typeCode = type.name,
    monthlyInr = monthlyInr,
    instalments = instalments,
    bonusPercent = bonusPercent,
    makingPercent = makingPercent,
    makingDiscountPercent = makingDiscountPercent,
    purityCode = purity.code,
    startEpochDay = startDate.toEpochDay(),
    isJoined = isJoined,
    createdAtMillis = createdAtMillis
)

private fun SchemeWithPayments.toDomain() = JewellerScheme(
    id = scheme.id,
    terms = SchemeTerms(
        name = scheme.name,
        type = SchemeType.fromCode(scheme.typeCode),
        monthlyInr = scheme.monthlyInr,
        instalments = scheme.instalments,
        bonusPercent = scheme.bonusPercent,
        makingPercent = scheme.makingPercent,
        makingDiscountPercent = scheme.makingDiscountPercent,
        purity = GoalPurity.fromCode(scheme.purityCode),
        startDate = LocalDate.ofEpochDay(scheme.startEpochDay),
        isJoined = scheme.isJoined
    ),
    payments = payments.sortedByDescending { it.instalmentNumber }.map {
        SchemePayment(
            id = it.id,
            instalmentNumber = it.instalmentNumber,
            paidOn = LocalDate.ofEpochDay(it.paidEpochDay),
            amountInr = it.amountInr,
            ratePerGram = it.ratePerGram,
            grams = it.grams
        )
    },
    createdAtMillis = scheme.createdAtMillis
)
