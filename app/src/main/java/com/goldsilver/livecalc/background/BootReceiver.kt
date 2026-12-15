package com.goldsilver.livecalc.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.goldsilver.livecalc.GoldSilverApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            val app = context.applicationContext as GoldSilverApplication
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app.userPrefsRepository.prefsLoaded.first { it }
                    if (app.userPrefsRepository.userPrefs.value.alertsEnabled) {
                        scheduleBackgroundWork(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        fun scheduleBackgroundWork(context: Context) {
            val workRequest = PeriodicWorkRequestBuilder<RateUpdateWorker>(24, TimeUnit.HOURS)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "rate_update_work",
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }

        fun cancelBackgroundWork(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("rate_update_work")
        }
    }
}
