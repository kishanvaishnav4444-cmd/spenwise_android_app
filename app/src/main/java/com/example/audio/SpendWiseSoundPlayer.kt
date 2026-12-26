package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.SoundPool
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import com.example.domain.model.AppSettings

enum class AppSoundEffect {
    EXPENSE_DEBIT,
    INCOME_CREDIT,
    ACTION_SAVE,
    DELETE,
    BUDGET_WARNING,
    NOTIFICATION
}

/**
 * Plays SpendWise's built-in default sounds (SoundPool) and user-selected custom audio/ringtone
 * URIs (MediaPlayer) for expenses, income, and reminder notifications.
 * If a custom URI becomes unavailable or fails to play, falls back smoothly to the built-in sound.
 */
class SpendWiseSoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val soundPool: SoundPool?
    private val soundIds = mutableMapOf<AppSoundEffect, Int>()
    private val loadedIds = mutableSetOf<Int>()
    private var activeMediaPlayer: MediaPlayer? = null

    private val sonificationAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    init {
        soundPool = runCatching {
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(sonificationAttrs)
                .build()
        }.getOrNull()

        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedIds.add(sampleId)
            }
        }

        soundPool?.let { pool ->
            val rawMap = mapOf(
                AppSoundEffect.EXPENSE_DEBIT to R.raw.sfx_expense_debit,
                AppSoundEffect.INCOME_CREDIT to R.raw.sfx_income_credit,
                AppSoundEffect.ACTION_SAVE to R.raw.sfx_action_save,
                AppSoundEffect.DELETE to R.raw.sfx_delete,
                AppSoundEffect.BUDGET_WARNING to R.raw.sfx_budget_warning,
                AppSoundEffect.NOTIFICATION to R.raw.sfx_notification
            )
            rawMap.forEach { (effect, resId) ->
                runCatching {
                    val id = pool.load(appContext, resId, 1)
                    if (id != 0) soundIds[effect] = id
                }
            }
        }
    }

    fun isEffectEnabled(effect: AppSoundEffect, settings: AppSettings): Boolean = when (effect) {
        AppSoundEffect.EXPENSE_DEBIT, AppSoundEffect.INCOME_CREDIT -> settings.transactionSoundsEnabled
        AppSoundEffect.ACTION_SAVE, AppSoundEffect.DELETE, AppSoundEffect.BUDGET_WARNING -> settings.actionSoundsEnabled
        AppSoundEffect.NOTIFICATION -> settings.notificationSoundEnabled
    }

    fun customUriFor(effect: AppSoundEffect, settings: AppSettings): String? = when (effect) {
        AppSoundEffect.EXPENSE_DEBIT -> settings.customExpenseSoundUri
        AppSoundEffect.INCOME_CREDIT -> settings.customIncomeSoundUri
        AppSoundEffect.NOTIFICATION -> settings.customNotificationSoundUri
        else -> null
    }?.takeIf { it.isNotBlank() }

    fun play(effect: AppSoundEffect, settings: AppSettings) {
        if (!isEffectEnabled(effect, settings)) return
        val customUri = customUriFor(effect, settings)
        if (customUri != null && playCustomUri(customUri)) {
            return
        }
        playRaw(effect)
    }

    fun playPreview(effect: AppSoundEffect, customUri: String? = null) {
        if (!customUri.isNullOrBlank() && playCustomUri(customUri)) {
            return
        }
        playRaw(effect)
    }

    private fun playCustomUri(uriString: String): Boolean {
        stopActiveMediaPlayer()
        return runCatching {
            val uri = Uri.parse(uriString)
            val player = MediaPlayer().apply {
                setAudioAttributes(sonificationAttrs)
                setDataSource(appContext, uri)
                setVolume(0.95f, 0.95f)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                    true
                }
                prepare()
                start()
            }
            activeMediaPlayer = player
            true
        }.getOrDefault(false)
    }

    private fun playRaw(effect: AppSoundEffect) {
        val pool = soundPool ?: return
        val sampleId = soundIds[effect] ?: return
        if (sampleId !in loadedIds) return
        val volume = when (effect) {
            AppSoundEffect.EXPENSE_DEBIT, AppSoundEffect.INCOME_CREDIT -> 0.85f
            AppSoundEffect.NOTIFICATION -> 0.80f
            AppSoundEffect.BUDGET_WARNING -> 0.72f
            AppSoundEffect.ACTION_SAVE -> 0.60f
            AppSoundEffect.DELETE -> 0.65f
        }
        runCatching {
            pool.play(sampleId, volume, volume, 1, 0, 1.0f)
        }
    }

    private fun stopActiveMediaPlayer() {
        val current = activeMediaPlayer ?: return
        activeMediaPlayer = null
        runCatching {
            if (current.isPlaying) current.stop()
            current.release()
        }
    }

    fun release() {
        stopActiveMediaPlayer()
        runCatching {
            soundPool?.release()
        }
        soundIds.clear()
        loadedIds.clear()
    }

    companion object {
        fun resolveSoundDisplayName(context: Context, uriString: String?): String {
            if (uriString.isNullOrBlank()) return "Default"
            val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return "Custom sound"

            // Try RingtoneManager title first (works cleanly for system tones)
            val ringtoneTitle = runCatching {
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)
            }.getOrNull()?.takeIf { it.isNotBlank() }

            // Try Document/SAF display name for picked audio files
            val fileName = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()?.takeIf { it.isNotBlank() }

            val chosen = fileName ?: ringtoneTitle ?: return "Custom sound"
            return chosen.substringBeforeLast('.').ifBlank { chosen }
        }
    }
}

val LocalSpendWiseSoundPlayer = staticCompositionLocalOf<SpendWiseSoundPlayer?> { null }
