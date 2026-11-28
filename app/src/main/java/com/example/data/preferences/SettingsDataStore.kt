package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.spendWiseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "spendwise_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_timestamp_millis")
    }

    val settingsFlow: Flow<AppSettings> = context.spendWiseDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            dateFormat = prefs[Keys.DATE_FORMAT]
                ?.let { runCatching { DateFormatOption.valueOf(it) }.getOrNull() }
                ?: DateFormatOption.DD_MM_YYYY,
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                ?.let { runCatching { FirstDayOfWeekOption.valueOf(it) }.getOrNull() }
                ?: FirstDayOfWeekOption.MONDAY,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP_MILLIS]
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.spendWiseDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDateFormat(format: DateFormatOption) {
        context.spendWiseDataStore.edit { it[Keys.DATE_FORMAT] = format.name }
    }

    suspend fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        context.spendWiseDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = option.name }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setLastBackupTimestamp(millis: Long) {
        context.spendWiseDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun applyRestoredSettings(settings: AppSettings) {
        context.spendWiseDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.DATE_FORMAT] = settings.dateFormat.name
            prefs[Keys.FIRST_DAY_OF_WEEK] = settings.firstDayOfWeek.name
            // Preserve current device's biometric setting for safety if device doesn't have lock enrolled,
            // or apply only non-lock preferences plus last backup timestamp.
            if (settings.lastBackupTimestampMillis != null) {
                prefs[Keys.LAST_BACKUP_MILLIS] = settings.lastBackupTimestampMillis
            }
        }
    }

    suspend fun resetAll() {
        context.spendWiseDataStore.edit { it.clear() }
    }
}
