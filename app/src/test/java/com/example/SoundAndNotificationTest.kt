package com.example

import com.example.domain.model.AppSettings
import com.example.notifications.DailyReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundAndNotificationTest {

    @Test
    fun defaultAppSettingsEnableAllDefaultSounds() {
        val settings = AppSettings()
        assertTrue(settings.transactionSoundsEnabled)
        assertTrue(settings.actionSoundsEnabled)
        assertTrue(settings.notificationSoundEnabled)
    }

    @Test
    fun notificationChannelSelectionFollowsSoundToggle() {
        assertEquals(
            DailyReminderScheduler.CHANNEL_ID_SOUND,
            DailyReminderScheduler.channelIdForSound(soundEnabled = true)
        )
        assertEquals(
            DailyReminderScheduler.CHANNEL_ID_SILENT,
            DailyReminderScheduler.channelIdForSound(soundEnabled = false)
        )
        assertNotEquals(
            DailyReminderScheduler.CHANNEL_ID_SOUND,
            DailyReminderScheduler.CHANNEL_ID_SILENT
        )
    }
}
