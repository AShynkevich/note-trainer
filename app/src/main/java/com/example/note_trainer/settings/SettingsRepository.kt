package com.example.note_trainer.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.TimeSignature
import com.example.note_trainer.training.TrainingConfig
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "note_trainer_settings")

/** Persists [TrainingConfig] with DataStore. Small, synchronous-ish and enough for one screen. */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext

    suspend fun load(): TrainingConfig {
        val prefs = runCatching { appContext.settingsDataStore.data.first() }.getOrNull()
            ?: return TrainingConfig()

        return TrainingConfig(
            bpm = prefs[KEY_BPM] ?: TrainingConfig().bpm,
            sessionBars = prefs[KEY_SESSION_BARS] ?: TrainingConfig().sessionBars,
            timeSignature = prefs[KEY_METER]?.let(TimeSignature::parse) ?: TrainingConfig().timeSignature,
            octaves = prefs[KEY_OCTAVES].toIntSet() ?: TrainingConfig().octaves,
            durations = prefs[KEY_DURATIONS].toDurations() ?: TrainingConfig().durations,
            accidentals = prefs[KEY_ACCIDENTALS] ?: false,
            microphoneEnabled = prefs[KEY_MICROPHONE] ?: false,
            anyOctaveMatch = prefs[KEY_ANY_OCTAVE] ?: false,
            countInBars = prefs[KEY_COUNT_IN] ?: TrainingConfig().countInBars,
            instrument = prefs[KEY_INSTRUMENT]?.let { name ->
                Saxophone.entries.firstOrNull { it.name == name }
            } ?: Saxophone.ALTO,
        ).sanitized()
    }

    suspend fun save(config: TrainingConfig) {
        runCatching {
            appContext.settingsDataStore.edit { prefs ->
                prefs[KEY_BPM] = config.bpm
                prefs[KEY_SESSION_BARS] = config.sessionBars
                prefs[KEY_METER] = config.timeSignature.label
                prefs[KEY_OCTAVES] = config.octaves.sorted().joinToString(",")
                prefs[KEY_DURATIONS] = config.durations.joinToString(",") { it.name }
                prefs[KEY_ACCIDENTALS] = config.accidentals
                prefs[KEY_MICROPHONE] = config.microphoneEnabled
                prefs[KEY_ANY_OCTAVE] = config.anyOctaveMatch
                prefs[KEY_COUNT_IN] = config.countInBars
                prefs[KEY_INSTRUMENT] = config.instrument.name
            }
        }
    }

    private fun String?.toIntSet(): Set<Int>? = this
        ?.split(',')
        ?.mapNotNull { it.trim().toIntOrNull() }
        ?.toSet()
        ?.takeIf { it.isNotEmpty() }

    private fun String?.toDurations(): Set<NoteDuration>? = this
        ?.split(',')
        ?.mapNotNull { name -> NoteDuration.entries.firstOrNull { it.name == name.trim() } }
        ?.toSet()
        ?.takeIf { it.isNotEmpty() }

    private companion object {
        val KEY_BPM = intPreferencesKey("bpm")
        val KEY_SESSION_BARS = intPreferencesKey("session_bars")
        val KEY_METER = stringPreferencesKey("meter")
        val KEY_OCTAVES = stringPreferencesKey("octaves")
        val KEY_DURATIONS = stringPreferencesKey("durations")
        val KEY_ACCIDENTALS = booleanPreferencesKey("accidentals")
        val KEY_MICROPHONE = booleanPreferencesKey("microphone")
        val KEY_ANY_OCTAVE = booleanPreferencesKey("any_octave")
        val KEY_COUNT_IN = intPreferencesKey("count_in")
        val KEY_INSTRUMENT = stringPreferencesKey("instrument")
    }
}
