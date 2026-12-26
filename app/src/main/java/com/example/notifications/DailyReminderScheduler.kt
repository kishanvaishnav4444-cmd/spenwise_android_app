package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AppSettings
import com.example.ui.navigation.SpendWiseRoutes
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DailyReminderScheduler {

    const val CHANNEL_ID_SOUND = "spendwise_daily_reminders_sound_v3"
    const val CHANNEL_ID_SILENT = "spendwise_daily_reminders_silent_v3"
    const val CHANNEL_ID = CHANNEL_ID_SOUND
    private const val CUSTOM_CHANNEL_PREFIX = "spendwise_daily_reminders_custom_"
    const val ACTION_DAILY_REMINDER = "com.example.ACTION_SPENDWISE_DAILY_REMINDER"
    const val EXTRA_SLOT_INDEX = "slot_index"
    const val MAX_REMINDERS_PER_DAY = 4
    private const val REQUEST_CODE_BASE = 4100
    private const val NOTIFICATION_ID_BASE = 5100

    fun channelIdForSound(soundEnabled: Boolean, customSoundUri: String? = null): String {
        if (!soundEnabled) return CHANNEL_ID_SILENT
        val clean = customSoundUri?.trim().orEmpty()
        if (clean.isEmpty()) return CHANNEL_ID_SOUND
        val hash = clean.hashCode().toUInt().toString(16)
        return "$CUSTOM_CHANNEL_PREFIX$hash"
    }

    fun defaultTimesForCount(count: Int): List<String> = when (count.coerceIn(1, MAX_REMINDERS_PER_DAY)) {
        1 -> listOf("21:00")
        2 -> listOf("13:00", "21:00")
        3 -> listOf("09:30", "14:00", "21:00")
        else -> listOf("09:00", "13:00", "18:00", "21:30")
    }

    fun adjustTimesForCount(existingTimes: List<String>, newCount: Int): List<String> {
        val target = newCount.coerceIn(1, MAX_REMINDERS_PER_DAY)
        val defaults = defaultTimesForCount(target)
        if (existingTimes.size == target) return existingTimes
        if (existingTimes.size > target) return existingTimes.take(target)
        val merged = existingTimes.toMutableList()
        for (candidate in defaults) {
            if (merged.size >= target) break
            if (candidate !in merged) merged.add(candidate)
        }
        while (merged.size < target) {
            merged.add("21:00")
        }
        return merged.sorted()
    }

    fun parseHourMinute(timeStr: String): Pair<Int, Int>? {
        val parts = timeStr.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    fun formatHourMinute24(hour: Int, minute: Int): String =
        String.format(Locale.ENGLISH, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun formatTime12Hour(timeStr: String): String {
        val (h, m) = parseHourMinute(timeStr) ?: return timeStr
        return LocalTime.of(h, m).format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ): Long {
        var next = now
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return next.toInstant().toEpochMilli()
    }

    fun ensureNotificationChannel(context: Context, customSoundUri: String? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val defaultSoundUri = Uri.parse("android.resource://${context.packageName}/raw/sfx_notification")
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val soundChannel = NotificationChannel(
                    CHANNEL_ID_SOUND,
                    "Daily Expense Reminders (Default Sound)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Scheduled reminders to log expenses and income with the default SpendWise sound"
                    setSound(defaultSoundUri, audioAttrs)
                    enableVibration(true)
                }

                val silentChannel = NotificationChannel(
                    CHANNEL_ID_SILENT,
                    "Daily Expense Reminders (Silent)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Silent scheduled reminders to log expenses and income in SpendWise"
                    setSound(null, null)
                    enableVibration(false)
                }

                // Clean up obsolete channels so Android does not reuse older cached chime sounds
                listOf(
                    "spendwise_daily_reminders",
                    "spendwise_daily_reminders_sound_v2",
                    "spendwise_daily_reminders_silent_v2"
                ).forEach { oldId ->
                    runCatching { nm.deleteNotificationChannel(oldId) }
                }

                nm.createNotificationChannel(soundChannel)
                nm.createNotificationChannel(silentChannel)

                val activeCustomChannelId = if (!customSoundUri.isNullOrBlank()) {
                    channelIdForSound(soundEnabled = true, customSoundUri = customSoundUri)
                } else {
                    null
                }

                // Remove any stale custom-sound channels that no longer match the selected URI
                nm.notificationChannels.forEach { ch ->
                    if (ch.id.startsWith(CUSTOM_CHANNEL_PREFIX) && ch.id != activeCustomChannelId) {
                        runCatching { nm.deleteNotificationChannel(ch.id) }
                    }
                }

                if (activeCustomChannelId != null && !customSoundUri.isNullOrBlank()) {
                    val customUri = runCatching { Uri.parse(customSoundUri) }.getOrNull()
                    if (customUri != null) {
                        val customChannel = NotificationChannel(
                            activeCustomChannelId,
                            "Daily Expense Reminders (Custom Sound)",
                            NotificationManager.IMPORTANCE_DEFAULT
                        ).apply {
                            description = "Scheduled reminders using your custom SpendWise notification sound"
                            setSound(customUri, audioAttrs)
                            enableVibration(true)
                        }
                        nm.createNotificationChannel(customChannel)
                    }
                }
            }
        }
    }

    fun syncReminders(context: Context, settings: AppSettings) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext, settings.customNotificationSoundUri)
        cancelAllReminders(appContext)
        if (!settings.dailyReminderEnabled) return

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val activeTimes = adjustTimesForCount(settings.dailyReminderTimes, settings.dailyReminderCount)
        val now = ZonedDateTime.now(ZoneId.systemDefault())

        activeTimes.forEachIndexed { idx, timeStr ->
            val (hour, minute) = parseHourMinute(timeStr) ?: return@forEachIndexed
            val triggerMillis = computeNextTriggerMillis(hour, minute, now)
            val pi = buildAlarmPendingIntent(appContext, idx)
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            }
        }
    }

    fun cancelAllReminders(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (slot in 0 until MAX_REMINDERS_PER_DAY) {
            runCatching {
                val pi = buildAlarmPendingIntent(appContext, slot)
                alarmManager.cancel(pi)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun postReminderNotification(
        context: Context,
        slotIndex: Int = 0,
        isTest: Boolean = false,
        soundEnabled: Boolean = true,
        customSoundUri: String? = null
    ): Boolean {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return false
        ensureNotificationChannel(appContext, customSoundUri)

        val addIntent = Intent(appContext, MainActivity::class.java).apply {
            action = MainActivity.ACTION_WIDGET_ADD_TRANSACTION
            putExtra(MainActivity.EXTRA_NAV_DESTINATION, SpendWiseRoutes.ADD_TRANSACTION)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val addPendingIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_CODE_BASE + 100 + slotIndex,
            addIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "SpendWise Reminder Preview" else "Time to log today's spending"
        val body = if (isTest) {
            "Daily reminders are active! Tap to quickly add an expense or income."
        } else {
            "Have any expenses or income to record today? Keep your SpendWise balance up to date."
        }

        val resolvedSoundUri = if (!customSoundUri.isNullOrBlank()) {
            runCatching { Uri.parse(customSoundUri) }.getOrNull()
        } else {
            Uri.parse("android.resource://${appContext.packageName}/raw/sfx_notification")
        }
        val targetChannel = channelIdForSound(
            soundEnabled = soundEnabled,
            customSoundUri = if (resolvedSoundUri != null) customSoundUri else null
        )
        val builder = NotificationCompat.Builder(appContext, targetChannel)
            .setSmallIcon(R.drawable.ic_notification_spendwise)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(addPendingIntent)
            .addAction(R.drawable.ic_widget_add, "Add Transaction", addPendingIntent)

        if (soundEnabled && resolvedSoundUri != null) {
            builder.setSound(resolvedSoundUri)
        } else {
            builder.setSilent(true)
        }

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID_BASE + slotIndex, builder.build())
            true
        }.getOrDefault(false)
    }

    private fun buildAlarmPendingIntent(context: Context, slotIndex: Int): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
            putExtra(EXTRA_SLOT_INDEX, slotIndex)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BASE + slotIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
