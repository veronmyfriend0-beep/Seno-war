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

enum class GraphicsQuality { LOW, MEDIUM, HIGH, ULTRA }
enum class ControlHandedness { RIGHT_HANDED, LEFT_HANDED }
enum class HudLayoutPreset { DEFAULT, CLAW, COMPACT }

data class GameSettings(
    val language: AppLanguage = AppLanguage.AR,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val controlHandedness: ControlHandedness = ControlHandedness.RIGHT_HANDED,
    val joystickSensitivity: Float = 1.0f,
    val controlOpacity: Float = 0.86f,
    val controlScale: Float = 1.0f,
    val controlLayoutPreset: HudLayoutPreset = HudLayoutPreset.DEFAULT,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val bloodVfxIntensity: Float = 0.8f,
    val voiceVolume: Float = 1.0f,
    val aimAssist: Boolean = true,
    val cameraSmoothing: Float = 0.85f,
    val pendingCallsign: String = "",
    val preferredMode: String = "BATTLE_ROYALE",
    val preferredMapId: String = "desert_battlefield",
    val acceptedTerms: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val HANDEDNESS = stringPreferencesKey("control_handedness")
        val SENSITIVITY = floatPreferencesKey("joystick_sensitivity")
        val CONTROL_OPACITY = floatPreferencesKey("control_opacity")
        val CONTROL_SCALE = floatPreferencesKey("control_scale")
        val CONTROL_LAYOUT_PRESET = stringPreferencesKey("control_layout_preset")
        val SFX = booleanPreferencesKey("sfx_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val BLOOD_VFX = floatPreferencesKey("blood_vfx")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val AIM_ASSIST = booleanPreferencesKey("aim_assist")
        val CAMERA_SMOOTHING = floatPreferencesKey("camera_smoothing")
        val PENDING_CALLSIGN = stringPreferencesKey("pending_callsign")
        val PREFERRED_MODE = stringPreferencesKey("preferred_mode")
        val PREFERRED_MAP_ID = stringPreferencesKey("preferred_map_id")
        val ACCEPTED_TERMS = booleanPreferencesKey("accepted_terms")
    }

    val settingsFlow: Flow<GameSettings> = context.senoSettingsDataStore.data.map { prefs ->
        GameSettings(
            language = enumValues<AppLanguage>().firstOrNull { it.name == prefs[Keys.LANGUAGE] } ?: AppLanguage.AR,
            graphicsQuality = enumValues<GraphicsQuality>().firstOrNull { it.name == prefs[Keys.GRAPHICS] } ?: GraphicsQuality.HIGH,
            controlHandedness = enumValues<ControlHandedness>().firstOrNull { it.name == prefs[Keys.HANDEDNESS] } ?: ControlHandedness.RIGHT_HANDED,
            joystickSensitivity = prefs[Keys.SENSITIVITY] ?: 1.0f,
            controlOpacity = prefs[Keys.CONTROL_OPACITY] ?: 0.86f,
            controlScale = (prefs[Keys.CONTROL_SCALE] ?: 1.0f).coerceIn(0.75f, 1.35f),
            controlLayoutPreset = enumValues<HudLayoutPreset>().firstOrNull { it.name == prefs[Keys.CONTROL_LAYOUT_PRESET] } ?: HudLayoutPreset.DEFAULT,
            sfxEnabled = prefs[Keys.SFX] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: true,
            bloodVfxIntensity = prefs[Keys.BLOOD_VFX] ?: 0.8f,
            voiceVolume = prefs[Keys.VOICE_VOLUME] ?: 1.0f,
            aimAssist = prefs[Keys.AIM_ASSIST] ?: true,
            cameraSmoothing = prefs[Keys.CAMERA_SMOOTHING] ?: 0.85f,
            pendingCallsign = prefs[Keys.PENDING_CALLSIGN] ?: "",
            preferredMode = prefs[Keys.PREFERRED_MODE] ?: "BATTLE_ROYALE",
            preferredMapId = prefs[Keys.PREFERRED_MAP_ID] ?: "desert_battlefield",
            acceptedTerms = prefs[Keys.ACCEPTED_TERMS] ?: true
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

    suspend fun setControlOpacity(value: Float) {
        context.senoSettingsDataStore.edit { it[Keys.CONTROL_OPACITY] = value.coerceIn(0.35f, 1.0f) }
    }

    suspend fun setControlScale(value: Float) {
        context.senoSettingsDataStore.edit { it[Keys.CONTROL_SCALE] = value.coerceIn(0.75f, 1.35f) }
    }

    suspend fun setControlLayoutPreset(preset: HudLayoutPreset) {
        context.senoSettingsDataStore.edit { it[Keys.CONTROL_LAYOUT_PRESET] = preset.name }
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

    suspend fun setVoiceVolume(value: Float) {
        context.senoSettingsDataStore.edit { it[Keys.VOICE_VOLUME] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setAimAssist(enabled: Boolean) {
        context.senoSettingsDataStore.edit { it[Keys.AIM_ASSIST] = enabled }
    }

    suspend fun setCameraSmoothing(value: Float) {
        context.senoSettingsDataStore.edit { it[Keys.CAMERA_SMOOTHING] = value.coerceIn(0.4f, 1.0f) }
    }

    suspend fun setPendingCallsign(callsign: String) {
        context.senoSettingsDataStore.edit { it[Keys.PENDING_CALLSIGN] = callsign.trim().take(20) }
    }

    suspend fun setPreferredModeAndMap(modeWireKey: String, mapId: String) {
        context.senoSettingsDataStore.edit {
            it[Keys.PREFERRED_MODE] = modeWireKey
            it[Keys.PREFERRED_MAP_ID] = mapId
        }
    }

    suspend fun setAcceptedTerms(accepted: Boolean) {
        context.senoSettingsDataStore.edit { it[Keys.ACCEPTED_TERMS] = accepted }
    }
}
