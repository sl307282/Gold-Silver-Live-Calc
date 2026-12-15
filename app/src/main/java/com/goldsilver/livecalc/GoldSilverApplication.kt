package com.goldsilver.livecalc

import android.app.Application
import com.goldsilver.livecalc.audio.RateSpeaker
import com.goldsilver.livecalc.background.BootReceiver
import com.goldsilver.livecalc.data.local.AppDatabase
import com.goldsilver.livecalc.data.preferences.UserPreferencesRepository
import com.goldsilver.livecalc.data.repository.MetalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GoldSilverApplication : Application() {

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var userPrefsRepository: UserPreferencesRepository
        private set

    lateinit var repository: MetalRepository
        private set

    val rateSpeaker: RateSpeaker by lazy { RateSpeaker(this) }

    override fun onCreate() {
        super.onCreate()

        userPrefsRepository = UserPreferencesRepository(
            context = this,
            appScope = appScope
        )

        val database = AppDatabase.getDatabase(this)
        repository = MetalRepository(
            context = this,
            rateDao = database.rateDao(),
            alertDao = database.alertDao(),
            verificationDao = database.verificationDao(),
            userPrefsRepository = userPrefsRepository
        )

        // Schedule or cancel WorkManager rate updates once persisted preferences finish loading
        appScope.launch {
            userPrefsRepository.prefsLoaded.first { it }
            val prefs = userPrefsRepository.userPrefs.value
            repository.firebaseDatabaseUrl = prefs.firebaseDatabaseUrl
            com.goldsilver.livecalc.background.NotificationHelper.refreshNotificationChannel(
                this@GoldSilverApplication,
                prefs.languageTag
            )
            if (prefs.alertsEnabled) {
                BootReceiver.scheduleBackgroundWork(this@GoldSilverApplication)
            } else {
                BootReceiver.cancelBackgroundWork(this@GoldSilverApplication)
            }
        }
    }
}
