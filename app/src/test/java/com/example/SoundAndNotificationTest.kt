package com.example

import com.example.domain.model.AppSettings
import com.example.notifications.DailyReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundAndNotificationTest {

    @Test
    fun defaultAppSettingsEnableAllDefaultSoundsWithNoCustomOverrides() {
        val settings = AppSettings()
        assertTrue(settings.transactionSoundsEnabled)
        assertTrue(settings.actionSoundsEnabled)
        assertTrue(settings.notificationSoundEnabled)
        assertNull(settings.customExpenseSoundUri)
        assertNull(settings.customIncomeSoundUri)
        assertNull(settings.customNotificationSoundUri)
    }

    @Test
    fun notificationChannelSelectionFollowsSoundToggleAndCustomUri() {
        assertEquals(
            DailyReminderScheduler.CHANNEL_ID_SOUND,
            DailyReminderScheduler.channelIdForSound(soundEnabled = true)
        )
        assertEquals(
            DailyReminderScheduler.CHANNEL_ID_SILENT,
            DailyReminderScheduler.channelIdForSound(soundEnabled = false)
        )
        assertEquals(
            DailyReminderScheduler.CHANNEL_ID_SILENT,
            DailyReminderScheduler.channelIdForSound(
                soundEnabled = false,
                customSoundUri = "content://media/external/audio/123"
            )
        )

        val customA = DailyReminderScheduler.channelIdForSound(
            soundEnabled = true,
            customSoundUri = "content://media/external/audio/123"
        )
        val customB = DailyReminderScheduler.channelIdForSound(
            soundEnabled = true,
            customSoundUri = "content://media/external/audio/456"
        )
        assertNotEquals(DailyReminderScheduler.CHANNEL_ID_SOUND, customA)
        assertNotEquals(DailyReminderScheduler.CHANNEL_ID_SILENT, customA)
        assertNotEquals(customA, customB)
        assertEquals(
            customA,
            DailyReminderScheduler.channelIdForSound(
                soundEnabled = true,
                customSoundUri = "content://media/external/audio/123"
            )
        )
    }
}
