package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_history")
data class AudioHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceText: String,
    val languageCode: String,
    val languageLabelBn: String,
    val voiceId: String,
    val voiceNameBn: String,
    val styleLabelBn: String,
    val qualityLabelBn: String,
    val wavFilePath: String,
    val mp3FilePath: String,
    val durationMs: Long,
    val waveformCsv: String,
    val srtContent: String,
    val isPlaceholderDemo: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_voice_samples")
data class CustomVoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val filePath: String,
    val durationMs: Long,
    val sourceType: String, // "RECORDED" or "UPLOADED"
    val consentConfirmed: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
)
