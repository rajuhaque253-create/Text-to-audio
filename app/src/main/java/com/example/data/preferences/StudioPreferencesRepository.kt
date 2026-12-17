package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AudioQuality
import com.example.domain.model.ExportFormat
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.SpeechStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studio_settings"
)

data class StudioSettings(
    val defaultLanguage: SpeechLanguage = SpeechLanguage.BN_BD,
    val defaultVoiceId: String = "bn_ananya_natural",
    val defaultStyle: SpeechStyle = SpeechStyle.NATURAL,
    val defaultQuality: AudioQuality = AudioQuality.HIGH,
    val defaultFormat: ExportFormat = ExportFormat.MP3,
    val defaultSpeed: Float = 1.0f,
    val defaultVolume: Float = 1.0f,
    val autoGenerateSrt: Boolean = true,
)

class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_LANGUAGE = stringPreferencesKey("default_language")
        val DEFAULT_VOICE_ID = stringPreferencesKey("default_voice_id")
        val DEFAULT_STYLE = stringPreferencesKey("default_style")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DEFAULT_VOLUME = floatPreferencesKey("default_volume")
        val AUTO_SRT = booleanPreferencesKey("auto_srt")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            defaultLanguage = SpeechLanguage.fromBcp47(prefs[Keys.DEFAULT_LANGUAGE] ?: "bn-BD"),
            defaultVoiceId = prefs[Keys.DEFAULT_VOICE_ID] ?: "bn_ananya_natural",
            defaultStyle = SpeechStyle.fromId(prefs[Keys.DEFAULT_STYLE] ?: "natural"),
            defaultQuality = AudioQuality.fromId(prefs[Keys.DEFAULT_QUALITY] ?: "high"),
            defaultFormat = ExportFormat.fromExtension(prefs[Keys.DEFAULT_FORMAT] ?: "mp3"),
            defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            defaultVolume = (prefs[Keys.DEFAULT_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            autoGenerateSrt = prefs[Keys.AUTO_SRT] ?: true,
        )
    }

    suspend fun updateDefaultLanguage(language: SpeechLanguage) {
        context.studioDataStore.edit { it[Keys.DEFAULT_LANGUAGE] = language.bcp47 }
    }

    suspend fun updateDefaultVoice(voiceId: String) {
        context.studioDataStore.edit { it[Keys.DEFAULT_VOICE_ID] = voiceId }
    }

    suspend fun updateDefaultStyle(style: SpeechStyle) {
        context.studioDataStore.edit { it[Keys.DEFAULT_STYLE] = style.id }
    }

    suspend fun updateDefaultQuality(quality: AudioQuality) {
        context.studioDataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.id }
    }

    suspend fun updateDefaultFormat(format: ExportFormat) {
        context.studioDataStore.edit { it[Keys.DEFAULT_FORMAT] = format.extension }
    }

    suspend fun updateDefaultSpeed(speed: Float) {
        context.studioDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateAutoSrt(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SRT] = enabled }
    }
}
