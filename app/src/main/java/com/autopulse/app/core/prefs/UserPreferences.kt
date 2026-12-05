package com.autopulse.app.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autopulse.app.core.model.AppLanguage
import com.autopulse.app.core.model.StatsPeriod
import com.autopulse.app.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "autopulse_prefs")

data class UserSettings(
    val activeVehicleId: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val defaultPeriod: StatsPeriod = StatsPeriod.MONTH,
    val backupReminderEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = false,
    val autoBackupTreeUri: String? = null,
    val lastBackupAt: Long = 0L,
    val reminderNotificationsEnabled: Boolean = true,
)

class UserPreferences(private val context: Context) {

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            activeVehicleId = p[KEY_ACTIVE_VEHICLE] ?: 0L,
            themeMode = p[KEY_THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            language = p[KEY_LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.SYSTEM,
            defaultPeriod = p[KEY_PERIOD]?.let { runCatching { StatsPeriod.valueOf(it) }.getOrNull() } ?: StatsPeriod.MONTH,
            backupReminderEnabled = p[KEY_BACKUP_REMINDER] ?: true,
            autoBackupEnabled = p[KEY_AUTO_BACKUP_ENABLED] ?: false,
            autoBackupTreeUri = p[KEY_AUTO_BACKUP_URI],
            lastBackupAt = p[KEY_LAST_BACKUP] ?: 0L,
            reminderNotificationsEnabled = p[KEY_NOTIFICATIONS] ?: true,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setActiveVehicle(id: Long) {
        context.dataStore.edit { it[KEY_ACTIVE_VEHICLE] = id }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = lang.name }
    }

    suspend fun setDefaultPeriod(period: StatsPeriod) {
        context.dataStore.edit { it[KEY_PERIOD] = period.name }
    }

    suspend fun setBackupReminder(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BACKUP_REMINDER] = enabled }
    }

    suspend fun setAutoBackup(enabled: Boolean, treeUri: String? = null) {
        context.dataStore.edit {
            it[KEY_AUTO_BACKUP_ENABLED] = enabled
            if (treeUri != null) it[KEY_AUTO_BACKUP_URI] = treeUri
        }
    }

    suspend fun clearAutoBackupFolder() {
        context.dataStore.edit {
            it[KEY_AUTO_BACKUP_ENABLED] = false
            it.remove(KEY_AUTO_BACKUP_URI)
        }
    }

    suspend fun recordBackupNow(nowMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[KEY_LAST_BACKUP] = nowMs }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    private companion object {
        val KEY_ACTIVE_VEHICLE = longPreferencesKey("active_vehicle_id")
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_PERIOD = stringPreferencesKey("default_period")
        val KEY_BACKUP_REMINDER = booleanPreferencesKey("backup_reminder")
        val KEY_AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val KEY_AUTO_BACKUP_URI = stringPreferencesKey("auto_backup_tree_uri")
        val KEY_LAST_BACKUP = longPreferencesKey("last_backup_at")
        val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
    }
}
