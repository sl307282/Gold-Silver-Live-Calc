package com.goldsilver.livecalc.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.goldsilver.livecalc.GoldSilverApplication
import kotlinx.coroutines.flow.first

class RateUpdateWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as GoldSilverApplication
        val prefsRepo = app.userPrefsRepository
        prefsRepo.prefsLoaded.first { it }
        val prefs = prefsRepo.userPrefs.value

        if (!prefs.alertsEnabled) {
            BootReceiver.cancelBackgroundWork(applicationContext)
            return Result.success()
        }

        val database = com.goldsilver.livecalc.data.local.AppDatabase.getDatabase(applicationContext)
        val activeAlerts = database.alertDao().getActiveAlerts()
        if (activeAlerts.isEmpty()) {
            // Notifications are sent only if at least one active price alert exists
            return Result.success()
        }

        val repository = app.repository
        repository.firebaseDatabaseUrl = prefs.firebaseDatabaseUrl

        // Fetch rates (updates database and automatically triggers alert checks)
        val fetchResult = repository.fetchRates(prefs.currencyCode)

        return if (fetchResult.isSuccess) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
