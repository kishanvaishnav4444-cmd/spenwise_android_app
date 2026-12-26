package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.preferences.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = SettingsDataStore(appContext).getSnapshot()
                when (action) {
                    DailyReminderScheduler.ACTION_DAILY_REMINDER -> {
                        if (settings.dailyReminderEnabled) {
                            val slot = intent.getIntExtra(DailyReminderScheduler.EXTRA_SLOT_INDEX, 0)
                            DailyReminderScheduler.postReminderNotification(
                                appContext,
                                slotIndex = slot,
                                soundEnabled = settings.notificationSoundEnabled,
                                customSoundUri = settings.customNotificationSoundUri
                            )
                            DailyReminderScheduler.syncReminders(appContext, settings)
                        }
                    }
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        if (settings.dailyReminderEnabled) {
                            DailyReminderScheduler.syncReminders(appContext, settings)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
