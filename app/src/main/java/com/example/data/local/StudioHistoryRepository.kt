package com.example.data.local

import com.example.audio.SrtFormatter
import com.example.domain.model.GeneratedAudioResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class StudioHistoryRepository(
    private val dao: StudioDao,
    private val placeholderNoticeBn: String,
) {
    val historyFlow: Flow<List<GeneratedAudioResult>> = dao.observeHistory().map { rows ->
        rows.map { entity ->
            GeneratedAudioResult(
                id = entity.id,
                title = entity.title,
                sourceText = entity.sourceText,
                languageCode = entity.languageCode,
                languageLabelBn = entity.languageLabelBn,
                voiceId = entity.voiceId,
                voiceNameBn = entity.voiceNameBn,
                styleLabelBn = entity.styleLabelBn,
                qualityLabelBn = entity.qualityLabelBn,
                wavFilePath = entity.wavFilePath,
                mp3FilePath = entity.mp3FilePath,
                durationMs = entity.durationMs,
                waveformPeaks = entity.waveformCsv
                    .split(",")
                    .mapNotNull { it.toFloatOrNull() }
                    .ifEmpty { List(48) { 0.25f } },
                srtCues = SrtFormatter.parseSrtString(entity.srtContent),
                isPlaceholderDemo = entity.isPlaceholderDemo,
                demoNoticeBn = placeholderNoticeBn,
                createdAt = entity.createdAt,
            )
        }
    }

    val customVoicesFlow: Flow<List<CustomVoiceEntity>> = dao.observeCustomVoices()

    suspend fun saveHistory(result: GeneratedAudioResult): Long = withContext(Dispatchers.IO) {
        val entity = AudioHistoryEntity(
            title = result.title,
            sourceText = result.sourceText,
            languageCode = result.languageCode,
            languageLabelBn = result.languageLabelBn,
            voiceId = result.voiceId,
            voiceNameBn = result.voiceNameBn,
            styleLabelBn = result.styleLabelBn,
            qualityLabelBn = result.qualityLabelBn,
            wavFilePath = result.wavFilePath,
            mp3FilePath = result.mp3FilePath,
            durationMs = result.durationMs,
            waveformCsv = result.waveformPeaks.joinToString(",") { "%.3f".format(it) },
            srtContent = SrtFormatter.toSrtString(result.srtCues),
            isPlaceholderDemo = result.isPlaceholderDemo,
            createdAt = result.createdAt,
        )
        dao.insertHistory(entity)
    }

    suspend fun updateSrt(id: Long, srtContent: String) {
        dao.updateHistorySrt(id, srtContent)
    }

    suspend fun deleteHistoryItem(item: GeneratedAudioResult) = withContext(Dispatchers.IO) {
        dao.deleteHistoryById(item.id)
        runCatching { File(item.wavFilePath).delete() }
        runCatching { File(item.mp3FilePath).delete() }
    }

    suspend fun clearAll(items: List<GeneratedAudioResult>) = withContext(Dispatchers.IO) {
        dao.clearAllHistory()
        items.forEach { item ->
            runCatching { File(item.wavFilePath).delete() }
            runCatching { File(item.mp3FilePath).delete() }
        }
    }

    suspend fun saveCustomVoice(
        name: String,
        filePath: String,
        durationMs: Long,
        sourceType: String,
        consentConfirmed: Boolean,
    ): Long {
        return dao.insertCustomVoice(
            CustomVoiceEntity(
                name = name,
                filePath = filePath,
                durationMs = durationMs,
                sourceType = sourceType,
                consentConfirmed = consentConfirmed,
            )
        )
    }

    suspend fun deleteCustomVoice(sample: CustomVoiceEntity) = withContext(Dispatchers.IO) {
        dao.deleteCustomVoiceById(sample.id)
        runCatching { File(sample.filePath).delete() }
    }
}
