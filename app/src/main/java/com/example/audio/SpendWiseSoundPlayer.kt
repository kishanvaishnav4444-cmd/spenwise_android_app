package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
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
 * Plays SpendWise's fixed default chime sounds using SoundPool.
 * No custom sound selection is exposed — users simply toggle categories ON or OFF in Settings.
 */
class SpendWiseSoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val soundPool: SoundPool?
    private val soundIds = mutableMapOf<AppSoundEffect, Int>()
    private val loadedIds = mutableSetOf<Int>()

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = runCatching {
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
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

    fun play(effect: AppSoundEffect, settings: AppSettings) {
        if (!isEffectEnabled(effect, settings)) return
        playRaw(effect)
    }

    fun playPreview(effect: AppSoundEffect) {
        playRaw(effect)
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

    fun release() {
        runCatching {
            soundPool?.release()
        }
        soundIds.clear()
        loadedIds.clear()
    }
}

val LocalSpendWiseSoundPlayer = staticCompositionLocalOf<SpendWiseSoundPlayer?> { null }
