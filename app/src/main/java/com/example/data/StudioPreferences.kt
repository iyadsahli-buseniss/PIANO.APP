package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ScaleType
import com.example.model.SoundPatch
import com.example.model.VisualEngineMode
import com.example.model.VoicingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "klavia_studio_prefs")

data class StudioSettings(
    val soundPatch: SoundPatch = SoundPatch.CONCERT_GRAND,
    val visualMode: VisualEngineMode = VisualEngineMode.CASCADE,
    val scaleType: ScaleType = ScaleType.OFF,
    val voicingMode: VoicingMode = VoicingMode.SINGLE,
    val baseOctave: Int = 3,
    val visibleOctaves: Int = 2,
    val bpm: Int = 108,
    val sustainOn: Boolean = true,
    val showKeyLabels: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val motionIntensity: Float = 0.85f,
    val warmthFilter: Float = 0.72f
)

class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_PATCH = stringPreferencesKey("sound_patch")
        val VISUAL_MODE = stringPreferencesKey("visual_mode")
        val SCALE_TYPE = stringPreferencesKey("scale_type")
        val VOICING_MODE = stringPreferencesKey("voicing_mode")
        val BASE_OCTAVE = intPreferencesKey("base_octave")
        val VISIBLE_OCTAVES = intPreferencesKey("visible_octaves")
        val BPM = intPreferencesKey("bpm")
        val SUSTAIN_ON = booleanPreferencesKey("sustain_on")
        val SHOW_KEY_LABELS = booleanPreferencesKey("show_key_labels")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MOTION_INTENSITY = floatPreferencesKey("motion_intensity")
        val WARMTH_FILTER = floatPreferencesKey("warmth_filter")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            soundPatch = prefs[Keys.SOUND_PATCH]?.let { runCatching { SoundPatch.valueOf(it) }.getOrNull() }
                ?: SoundPatch.CONCERT_GRAND,
            visualMode = prefs[Keys.VISUAL_MODE]?.let { runCatching { VisualEngineMode.valueOf(it) }.getOrNull() }
                ?: VisualEngineMode.CASCADE,
            scaleType = prefs[Keys.SCALE_TYPE]?.let { runCatching { ScaleType.valueOf(it) }.getOrNull() }
                ?: ScaleType.OFF,
            voicingMode = prefs[Keys.VOICING_MODE]?.let { runCatching { VoicingMode.valueOf(it) }.getOrNull() }
                ?: VoicingMode.SINGLE,
            baseOctave = (prefs[Keys.BASE_OCTAVE] ?: 3).coerceIn(2, 5),
            visibleOctaves = (prefs[Keys.VISIBLE_OCTAVES] ?: 2).coerceIn(1, 3),
            bpm = (prefs[Keys.BPM] ?: 108).coerceIn(48, 200),
            sustainOn = prefs[Keys.SUSTAIN_ON] ?: true,
            showKeyLabels = prefs[Keys.SHOW_KEY_LABELS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            motionIntensity = (prefs[Keys.MOTION_INTENSITY] ?: 0.85f).coerceIn(0.2f, 1.0f),
            warmthFilter = (prefs[Keys.WARMTH_FILTER] ?: 0.72f).coerceIn(0.15f, 1.0f)
        )
    }

    suspend fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        context.studioDataStore.edit { prefs ->
            val current = StudioSettings(
                soundPatch = prefs[Keys.SOUND_PATCH]?.let { runCatching { SoundPatch.valueOf(it) }.getOrNull() }
                    ?: SoundPatch.CONCERT_GRAND,
                visualMode = prefs[Keys.VISUAL_MODE]?.let { runCatching { VisualEngineMode.valueOf(it) }.getOrNull() }
                    ?: VisualEngineMode.CASCADE,
                scaleType = prefs[Keys.SCALE_TYPE]?.let { runCatching { ScaleType.valueOf(it) }.getOrNull() }
                    ?: ScaleType.OFF,
                voicingMode = prefs[Keys.VOICING_MODE]?.let { runCatching { VoicingMode.valueOf(it) }.getOrNull() }
                    ?: VoicingMode.SINGLE,
                baseOctave = (prefs[Keys.BASE_OCTAVE] ?: 3).coerceIn(2, 5),
                visibleOctaves = (prefs[Keys.VISIBLE_OCTAVES] ?: 2).coerceIn(1, 3),
                bpm = (prefs[Keys.BPM] ?: 108).coerceIn(48, 200),
                sustainOn = prefs[Keys.SUSTAIN_ON] ?: true,
                showKeyLabels = prefs[Keys.SHOW_KEY_LABELS] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                motionIntensity = (prefs[Keys.MOTION_INTENSITY] ?: 0.85f).coerceIn(0.2f, 1.0f),
                warmthFilter = (prefs[Keys.WARMTH_FILTER] ?: 0.72f).coerceIn(0.15f, 1.0f)
            )
            val updated = transform(current)
            prefs[Keys.SOUND_PATCH] = updated.soundPatch.name
            prefs[Keys.VISUAL_MODE] = updated.visualMode.name
            prefs[Keys.SCALE_TYPE] = updated.scaleType.name
            prefs[Keys.VOICING_MODE] = updated.voicingMode.name
            prefs[Keys.BASE_OCTAVE] = updated.baseOctave
            prefs[Keys.VISIBLE_OCTAVES] = updated.visibleOctaves
            prefs[Keys.BPM] = updated.bpm
            prefs[Keys.SUSTAIN_ON] = updated.sustainOn
            prefs[Keys.SHOW_KEY_LABELS] = updated.showKeyLabels
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.MOTION_INTENSITY] = updated.motionIntensity
            prefs[Keys.WARMTH_FILTER] = updated.warmthFilter
        }
    }
}
