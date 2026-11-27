package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.senoSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "seno_settings")

enum class GraphicsQuality { LOW, MEDIUM, HIGH }
enum class ControlHandedness { RIGHT_HANDED, LEFT_HANDED }

data class GameSettings(
    val language: AppLanguage = AppLanguage.EN,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val controlHandedness: ControlHandedness = ControlHandedness.RIGHT_HANDED,
    val joystickSensitivity: Float = 1.0f,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val bloodVfxIntensity: Float = 0.8f
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val HANDEDNESS = stringPreferencesKey("control_handedness")
        val SENSITIVITY = floatPreferencesKey("joystick_sensitivity")
        val SFX = booleanPreferencesKey("sfx_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val BLOOD_VFX = floatPreferencesKey("blood_vfx")
    }

    val settingsFlow: Flow<GameSettings> = context.senoSettingsDataStore.data.map { prefs ->
        GameSettings(
            language = enumValues<AppLanguage>().firstOrNull { it.name == prefs[Keys.LANGUAGE] } ?: AppLanguage.EN,
            graphicsQuality = enumValues<GraphicsQuality>().firstOrNull { it.name == prefs[Keys.GRAPHICS] } ?: GraphicsQuality.HIGH,
            controlHandedness = enumValues<ControlHandedness>().firstOrNull { it.name == prefs[Keys.HANDEDNESS] } ?: ControlHandedness.RIGHT_HANDED,
            joystickSensitivity = prefs[Keys.SENSITIVITY] ?: 1.0f,
            sfxEnabled = prefs[Keys.SFX] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: true,
            bloodVfxIntensity = prefs[Keys.BLOOD_VFX] ?: 0.8f
        )
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.senoSettingsDataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.senoSettingsDataStore.edit { it[Keys.GRAPHICS] = quality.name }
    }

    suspend fun setControlHandedness(handedness: ControlHandedness) {
        context.senoSettingsDataStore.edit { it[Keys.HANDEDNESS] = handedness.name }
    }

    suspend fun setJoystickSensitivity(value: Float) {
        context.senoSettingsDataStore.edit { it[Keys.SENSITIVITY] = value.coerceIn(0.5f, 1.8f) }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.senoSettingsDataStore.edit { it[Keys.SFX] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.senoSettingsDataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setBloodVfxIntensity(value: Float) {
        context.senoSettingsDataStore.edit { it[Keys.BLOOD_VFX] = value.coerceIn(0f, 1f) }
    }
}
