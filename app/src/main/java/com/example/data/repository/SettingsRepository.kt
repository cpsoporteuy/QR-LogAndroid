package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CameraPreference
import com.example.data.model.QrSettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qrLogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "qrlog_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CAMERA_PREF = stringPreferencesKey("camera_preference")
        val AUTO_ROTATE = booleanPreferencesKey("auto_rotate")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SECURITY_WARNINGS = booleanPreferencesKey("security_warnings")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val AUTO_COPY = booleanPreferencesKey("auto_copy")
        val CONTINUOUS_SCAN = booleanPreferencesKey("continuous_scan")
    }

    val settingsFlow: Flow<QrSettings> = context.qrLogDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.SYSTEM

        val camera = prefs[Keys.CAMERA_PREF]?.let { name ->
            CameraPreference.entries.firstOrNull { it.name == name }
        } ?: CameraPreference.BACK

        QrSettings(
            themeMode = theme,
            cameraPreference = camera,
            autoRotate = prefs[Keys.AUTO_ROTATE] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            securityWarnings = prefs[Keys.SECURITY_WARNINGS] ?: true,
            saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            autoCopy = prefs[Keys.AUTO_COPY] ?: false,
            continuousScan = prefs[Keys.CONTINUOUS_SCAN] ?: false
        )
    }

    suspend fun updateSettings(settings: QrSettings) {
        context.qrLogDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.CAMERA_PREF] = settings.cameraPreference.name
            prefs[Keys.AUTO_ROTATE] = settings.autoRotate
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.SECURITY_WARNINGS] = settings.securityWarnings
            prefs[Keys.SAVE_HISTORY] = settings.saveHistory
            prefs[Keys.AUTO_COPY] = settings.autoCopy
            prefs[Keys.CONTINUOUS_SCAN] = settings.continuousScan
        }
    }

    suspend fun resetDefaults() {
        updateSettings(QrSettings())
    }
}
