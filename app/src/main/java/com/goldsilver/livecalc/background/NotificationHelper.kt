package com.goldsilver.livecalc.background

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.goldsilver.livecalc.MainActivity
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.util.LocalizedContextProvider

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "price_alerts_channel"
        const val NOTIFICATION_ID = 1001

        /**
         * Updates the notification channel title & description whenever the user changes app language
         * so system notification settings reflect the chosen locale immediately.
         */
        fun refreshNotificationChannel(baseContext: Context, languageTag: String) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val localized = LocalizedContextProvider.createLocalizedContext(baseContext, languageTag)
                val name = localized.getString(R.string.price_alerts_channel_name)
                val descriptionText = localized.getString(R.string.price_alerts_channel_desc)
                val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = descriptionText
                }
                val manager = localized.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
        }
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.price_alerts_channel_name)
            val descriptionText = context.getString(R.string.price_alerts_channel_desc)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.createNotificationChannel(channel)
        }
    }

    fun showPriceAlertNotification(title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(NOTIFICATION_ID + (System.currentTimeMillis() % 10000).toInt(), builder.build())
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
