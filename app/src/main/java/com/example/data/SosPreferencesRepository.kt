package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.signal.BeaconColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sosDataStore: DataStore<Preferences> by preferencesDataStore(name = "sos_beacon_prefs")

data class SosPreferences(
    val unitDurationMs: Int = 200,
    val strobeHz: Int = 6,
    val torchStrength: Int = 1,
    val screenSyncEnabled: Boolean = false,
    val audioToneEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val customMessage: String = "HELP",
    val loopCustomMorse: Boolean = true,
    val beaconColor: BeaconColor = BeaconColor.RED
)

class SosPreferencesRepository(private val context: Context) {

    private object Keys {
        val UNIT_DURATION_MS = intPreferencesKey("unit_duration_ms")
        val STROBE_HZ = intPreferencesKey("strobe_hz")
        val TORCH_STRENGTH = intPreferencesKey("torch_strength")
        val SCREEN_SYNC = booleanPreferencesKey("screen_sync")
        val AUDIO_TONE = booleanPreferencesKey("audio_tone")
        val HAPTICS = booleanPreferencesKey("haptics")
        val CUSTOM_MESSAGE = stringPreferencesKey("custom_message")
        val LOOP_CUSTOM_MORSE = booleanPreferencesKey("loop_custom_morse")
        val BEACON_COLOR = intPreferencesKey("beacon_color")
    }

    val preferencesFlow: Flow<SosPreferences> = context.sosDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val colorOrdinal = prefs[Keys.BEACON_COLOR] ?: BeaconColor.RED.ordinal
            val beaconColor = BeaconColor.entries.getOrElse(colorOrdinal) { BeaconColor.RED }
            SosPreferences(
                unitDurationMs = (prefs[Keys.UNIT_DURATION_MS] ?: 200).coerceIn(100, 400),
                strobeHz = (prefs[Keys.STROBE_HZ] ?: 6).coerceIn(1, 15),
                torchStrength = (prefs[Keys.TORCH_STRENGTH] ?: 1).coerceAtLeast(1),
                screenSyncEnabled = prefs[Keys.SCREEN_SYNC] ?: false,
                audioToneEnabled = prefs[Keys.AUDIO_TONE] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                customMessage = prefs[Keys.CUSTOM_MESSAGE] ?: "HELP",
                loopCustomMorse = prefs[Keys.LOOP_CUSTOM_MORSE] ?: true,
                beaconColor = beaconColor
            )
        }

    suspend fun updateUnitDurationMs(ms: Int) {
        context.sosDataStore.edit { it[Keys.UNIT_DURATION_MS] = ms.coerceIn(100, 400) }
    }

    suspend fun updateStrobeHz(hz: Int) {
        context.sosDataStore.edit { it[Keys.STROBE_HZ] = hz.coerceIn(1, 15) }
    }

    suspend fun updateTorchStrength(level: Int) {
        context.sosDataStore.edit { it[Keys.TORCH_STRENGTH] = level.coerceAtLeast(1) }
    }

    suspend fun updateScreenSync(enabled: Boolean) {
        context.sosDataStore.edit { it[Keys.SCREEN_SYNC] = enabled }
    }

    suspend fun updateAudioTone(enabled: Boolean) {
        context.sosDataStore.edit { it[Keys.AUDIO_TONE] = enabled }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.sosDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun updateCustomMessage(message: String) {
        context.sosDataStore.edit { it[Keys.CUSTOM_MESSAGE] = message.take(24) }
    }

    suspend fun updateLoopCustomMorse(loop: Boolean) {
        context.sosDataStore.edit { it[Keys.LOOP_CUSTOM_MORSE] = loop }
    }

    suspend fun updateBeaconColor(color: BeaconColor) {
        context.sosDataStore.edit { it[Keys.BEACON_COLOR] = color.ordinal }
    }
}
