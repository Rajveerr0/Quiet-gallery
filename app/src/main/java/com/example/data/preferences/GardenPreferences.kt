package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.GardenAtmosphere
import com.example.domain.model.MoonStyle
import com.example.domain.model.ParticleQuality
import com.example.domain.model.PeaceFlowerVariety
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gardenDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "quiet_gallery_preferences"
)

data class GardenSettings(
    val atmosphere: GardenAtmosphere = GardenAtmosphere.MIDNIGHT_LAVENDER,
    val moonStyle: MoonStyle = MoonStyle.CRESCENT,
    val lightingIntensity: Float = 0.75f,
    val particleDensity: Float = 0.7f,
    val particleQuality: ParticleQuality = ParticleQuality.BALANCED,
    val preferredFlowerVariety: PeaceFlowerVariety = PeaceFlowerVariety.LAVENDER_FLOWER,
    val firefliesEnabled: Boolean = true,
    val fallingPetalsEnabled: Boolean = true,
    val waterIntensity: Float = 0.7f,
    val reduceMotion: Boolean = false,
    val ambientSoundEnabled: Boolean = false, // Strictly OFF by default
    val musicVolume: Float = 0.35f
)

class GardenPreferencesRepository(private val context: Context) {

    private object Keys {
        val ATMOSPHERE = stringPreferencesKey("atmosphere")
        val MOON_STYLE = stringPreferencesKey("moon_style")
        val LIGHTING_INTENSITY = floatPreferencesKey("lighting_intensity")
        val PARTICLE_DENSITY = floatPreferencesKey("particle_density")
        val PARTICLE_QUALITY = stringPreferencesKey("particle_quality")
        val PREFERRED_FLOWER = stringPreferencesKey("preferred_flower")
        val FIREFLIES_ENABLED = booleanPreferencesKey("fireflies_enabled")
        val FALLING_PETALS_ENABLED = booleanPreferencesKey("falling_petals_enabled")
        val WATER_INTENSITY = floatPreferencesKey("water_intensity")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val AMBIENT_SOUND_ENABLED = booleanPreferencesKey("ambient_sound_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
    }

    val settingsFlow: Flow<GardenSettings> = context.gardenDataStore.data.map { prefs ->
        GardenSettings(
            atmosphere = prefs[Keys.ATMOSPHERE]?.let { name ->
                GardenAtmosphere.entries.firstOrNull { it.name == name }
            } ?: GardenAtmosphere.MIDNIGHT_LAVENDER,
            moonStyle = prefs[Keys.MOON_STYLE]?.let { name ->
                MoonStyle.entries.firstOrNull { it.name == name }
            } ?: MoonStyle.CRESCENT,
            lightingIntensity = prefs[Keys.LIGHTING_INTENSITY] ?: 0.75f,
            particleDensity = prefs[Keys.PARTICLE_DENSITY] ?: 0.7f,
            particleQuality = prefs[Keys.PARTICLE_QUALITY]?.let { name ->
                ParticleQuality.entries.firstOrNull { it.name == name }
            } ?: ParticleQuality.BALANCED,
            preferredFlowerVariety = prefs[Keys.PREFERRED_FLOWER]?.let { name ->
                PeaceFlowerVariety.entries.firstOrNull { it.name == name }
            } ?: PeaceFlowerVariety.LAVENDER_FLOWER,
            firefliesEnabled = prefs[Keys.FIREFLIES_ENABLED] ?: true,
            fallingPetalsEnabled = prefs[Keys.FALLING_PETALS_ENABLED] ?: true,
            waterIntensity = prefs[Keys.WATER_INTENSITY] ?: 0.7f,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            ambientSoundEnabled = prefs[Keys.AMBIENT_SOUND_ENABLED] ?: false,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.35f
        )
    }

    suspend fun setAtmosphere(atmosphere: GardenAtmosphere) {
        context.gardenDataStore.edit { it[Keys.ATMOSPHERE] = atmosphere.name }
    }

    suspend fun setMoonStyle(moonStyle: MoonStyle) {
        context.gardenDataStore.edit { it[Keys.MOON_STYLE] = moonStyle.name }
    }

    suspend fun setLightingIntensity(value: Float) {
        context.gardenDataStore.edit { it[Keys.LIGHTING_INTENSITY] = value.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setParticleDensity(value: Float) {
        context.gardenDataStore.edit { it[Keys.PARTICLE_DENSITY] = value.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setParticleQuality(quality: ParticleQuality) {
        context.gardenDataStore.edit { it[Keys.PARTICLE_QUALITY] = quality.name }
    }

    suspend fun setPreferredFlowerVariety(variety: PeaceFlowerVariety) {
        context.gardenDataStore.edit { it[Keys.PREFERRED_FLOWER] = variety.name }
    }

    suspend fun setFirefliesEnabled(enabled: Boolean) {
        context.gardenDataStore.edit { it[Keys.FIREFLIES_ENABLED] = enabled }
    }

    suspend fun setFallingPetalsEnabled(enabled: Boolean) {
        context.gardenDataStore.edit { it[Keys.FALLING_PETALS_ENABLED] = enabled }
    }

    suspend fun setWaterIntensity(value: Float) {
        context.gardenDataStore.edit { it[Keys.WATER_INTENSITY] = value.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setReduceMotion(reduce: Boolean) {
        context.gardenDataStore.edit { it[Keys.REDUCE_MOTION] = reduce }
    }

    suspend fun setAmbientSoundEnabled(enabled: Boolean) {
        context.gardenDataStore.edit { it[Keys.AMBIENT_SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.gardenDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0.0f, 1.0f) }
    }

    suspend fun resetPreferences() {
        context.gardenDataStore.edit { it.clear() }
    }
}
