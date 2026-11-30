package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lifeVistaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "life_vista_settings"
)

enum class MapVisualStyle(val label: String) {
    VECTOR_ATLAS("Vector Atlas"),
    SATELLITE_GRID("Satellite Terrain"),
    NIGHT_TRANSIT("Midnight Transit")
}

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val textScale: Float = 1.0f,
    val simulationSpeed: Int = 1,
    val notificationsEnabled: Boolean = true,
    val worldProgressionEnabled: Boolean = true,
    val mapStyle: MapVisualStyle = MapVisualStyle.VECTOR_ATLAS,
    val musicEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val audioVolume: Float = 0.7f,
    val reducedMotion: Boolean = false,
    val screenReaderHints: Boolean = true,
    val highContrast: Boolean = false,
    val hapticsEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val SIM_SPEED = intPreferencesKey("sim_speed")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val WORLD_PROGRESSION = booleanPreferencesKey("world_progression")
        val MAP_STYLE = stringPreferencesKey("map_style")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val SCREEN_READER_HINTS = booleanPreferencesKey("screen_reader_hints")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val settings: Flow<UserSettings> = context.lifeVistaDataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.entries.firstOrNull {
                it.name == (prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            } ?: ThemeMode.DARK,
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            simulationSpeed = prefs[Keys.SIM_SPEED] ?: 1,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            worldProgressionEnabled = prefs[Keys.WORLD_PROGRESSION] ?: true,
            mapStyle = MapVisualStyle.entries.firstOrNull {
                it.name == (prefs[Keys.MAP_STYLE] ?: MapVisualStyle.VECTOR_ATLAS.name)
            } ?: MapVisualStyle.VECTOR_ATLAS,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            soundEffectsEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            audioVolume = prefs[Keys.AUDIO_VOLUME] ?: 0.7f,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            screenReaderHints = prefs[Keys.SCREEN_READER_HINTS] ?: true,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.lifeVistaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTextScale(scale: Float) {
        context.lifeVistaDataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.3f) }
    }

    suspend fun setSimulationSpeed(speed: Int) {
        context.lifeVistaDataStore.edit { it[Keys.SIM_SPEED] = speed.coerceIn(1, 5) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setWorldProgressionEnabled(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.WORLD_PROGRESSION] = enabled }
    }

    suspend fun setMapStyle(style: MapVisualStyle) {
        context.lifeVistaDataStore.edit { it[Keys.MAP_STYLE] = style.name }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun setAudioVolume(volume: Float) {
        context.lifeVistaDataStore.edit { it[Keys.AUDIO_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setReducedMotion(reduced: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.REDUCED_MOTION] = reduced }
    }

    suspend fun setScreenReaderHints(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.SCREEN_READER_HINTS] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.lifeVistaDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }
}
