package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerState
import com.example.audio.RecordingState
import com.example.audio.SrtFormatter
import com.example.audio.StudioAudioPlayer
import com.example.audio.TextChunker
import com.example.audio.VoiceRecorderManager
import com.example.audio.WavAndMp3Encoder
import com.example.data.ai.AiSpeechRepository
import com.example.data.ai.PlaceholderAiSpeechRepository
import com.example.data.local.CustomVoiceEntity
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioHistoryRepository
import com.example.data.preferences.StudioPreferencesRepository
import com.example.data.preferences.StudioSettings
import com.example.domain.model.AudioQuality
import com.example.domain.model.ExportFormat
import com.example.domain.model.GeneratedAudioResult
import com.example.domain.model.GenerationProgress
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.SpeechStyle
import com.example.domain.model.SrtCue
import com.example.domain.model.StudioVoiceCatalog
import com.example.domain.model.VoiceGender
import com.example.domain.model.VoiceProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(val progress: GenerationProgress) : GenerationUiState
    data class Success(val result: GeneratedAudioResult) : GenerationUiState
    data class Error(val messageBn: String) : GenerationUiState
}

data class StudioEditorState(
    val title: String = "",
    val inputText: String = SpeechLanguage.BN_BD.sampleText,
    val selectedLanguage: SpeechLanguage = SpeechLanguage.BN_BD,
    val selectedGenderFilter: VoiceGender = VoiceGender.ALL,
    val selectedVoice: VoiceProfile = StudioVoiceCatalog.voices.first(),
    val selectedStyle: SpeechStyle = SpeechStyle.NATURAL,
    val selectedQuality: AudioQuality = AudioQuality.HIGH,
    val selectedFormat: ExportFormat = ExportFormat.MP3,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val previewingVoiceId: String? = null,
    val editableSrtCues: List<SrtCue> = emptyList(),
    val rawSrtText: String = "",
    val isSrtSheetVisible: Boolean = false,
    val statusBannerBn: String? = null,
    val errorBannerBn: String? = null,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val aiRepository: AiSpeechRepository = PlaceholderAiSpeechRepository(appContext)
    private val database = StudioDatabase.getInstance(appContext)
    private val historyRepository = StudioHistoryRepository(
        dao = database.studioDao(),
        placeholderNoticeBn = aiRepository.statusNoticeBn,
    )
    private val preferencesRepository = StudioPreferencesRepository(appContext)
    private val audioPlayer = StudioAudioPlayer(viewModelScope)
    private val voiceRecorder = VoiceRecorderManager(appContext, viewModelScope)

    val isLiveAiConfigured: Boolean = aiRepository.isLiveAiConfigured
    val aiStatusNoticeBn: String = aiRepository.statusNoticeBn

    private val _editorState = MutableStateFlow(StudioEditorState())
    val editorState: StateFlow<StudioEditorState> = _editorState.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    val playerState: StateFlow<AudioPlayerState> = audioPlayer.state
    val recordingState: StateFlow<RecordingState> = voiceRecorder.state

    val historyItems: StateFlow<List<GeneratedAudioResult>> = historyRepository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customVoices: StateFlow<List<CustomVoiceEntity>> = historyRepository.customVoicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StudioSettings> = preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private var generationJob: Job? = null
    private var lastRecordedFile: File? = null
    private var lastRecordedDurationMs: Long = 0L

    init {
        viewModelScope.launch {
            val saved = preferencesRepository.settingsFlow.first()
            _editorState.update {
                it.copy(
                    selectedLanguage = saved.defaultLanguage,
                    selectedVoice = StudioVoiceCatalog.byId(saved.defaultVoiceId),
                    selectedStyle = saved.defaultStyle,
                    selectedQuality = saved.defaultQuality,
                    selectedFormat = saved.defaultFormat,
                    speed = saved.defaultSpeed,
                    volume = saved.defaultVolume,
                    inputText = saved.defaultLanguage.sampleText,
                )
            }
            audioPlayer.setPlaybackSpeed(saved.defaultSpeed)
            audioPlayer.setVolume(saved.defaultVolume)
        }
    }

    fun updateTitle(title: String) {
        _editorState.update { it.copy(title = title) }
    }

    fun updateInputText(text: String) {
        _editorState.update { it.copy(inputText = text, errorBannerBn = null) }
    }

    fun clearInputText() {
        _editorState.update { it.copy(inputText = "", errorBannerBn = null) }
    }

    fun insertSampleText() {
        val sample = _editorState.value.selectedLanguage.sampleText
        _editorState.update { it.copy(inputText = sample, errorBannerBn = null) }
    }

    fun pasteFromClipboard() {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip: ClipData? = clipboard?.primaryClip
        val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(appContext)?.toString()
        if (pasted.isNullOrBlank()) {
            _editorState.update { it.copy(errorBannerBn = "ক্লিপবোর্ডে পেস্ট করার মতো কোনো লেখা নেই।") }
        } else {
            _editorState.update { it.copy(inputText = pasted, errorBannerBn = null) }
        }
    }

    fun selectLanguage(language: SpeechLanguage) {
        _editorState.update { state ->
            val currentTextIsSample = SpeechLanguage.entries.any { it.sampleText == state.inputText }
            state.copy(
                selectedLanguage = language,
                inputText = if (state.inputText.isBlank() || currentTextIsSample) language.sampleText else state.inputText,
            )
        }
    }

    fun selectGenderFilter(gender: VoiceGender) {
        _editorState.update { it.copy(selectedGenderFilter = gender) }
    }

    fun selectVoice(voice: VoiceProfile) {
        _editorState.update { it.copy(selectedVoice = voice) }
    }

    fun selectStyle(style: SpeechStyle) {
        _editorState.update { it.copy(selectedStyle = style) }
    }

    fun selectQuality(quality: AudioQuality) {
        _editorState.update { it.copy(selectedQuality = quality) }
    }

    fun selectFormat(format: ExportFormat) {
        _editorState.update { it.copy(selectedFormat = format) }
    }

    fun updateSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _editorState.update { it.copy(speed = clamped) }
        audioPlayer.setPlaybackSpeed(clamped)
    }

    fun updateVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _editorState.update { it.copy(volume = clamped) }
        audioPlayer.setVolume(clamped)
    }

    fun dismissBanners() {
        _editorState.update { it.copy(statusBannerBn = null, errorBannerBn = null) }
    }

    fun previewVoice(voice: VoiceProfile) {
        val language = _editorState.value.selectedLanguage
        viewModelScope.launch {
            _editorState.update { it.copy(previewingVoiceId = voice.id, errorBannerBn = null) }
            try {
                val previewDir = File(appContext.filesDir, "previews").apply { mkdirs() }
                val outWav = File(previewDir, "preview_${voice.id}.wav")
                aiRepository.previewVoice(voice, language, outWav)
                audioPlayer.loadAndPlay(
                    filePath = outWav.absolutePath,
                    title = "${voice.displayNameBn} — প্রিভিউ",
                    speed = 1.0f,
                    volume = _editorState.value.volume,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorState.update {
                    it.copy(errorBannerBn = "ভয়েস প্রিভিউ চালানো যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
                }
            } finally {
                _editorState.update { it.copy(previewingVoiceId = null) }
            }
        }
    }

    fun generateAudio() {
        val snapshot = _editorState.value
        val cleanedText = snapshot.inputText.trim()
        if (cleanedText.isEmpty()) {
            _editorState.update {
                it.copy(errorBannerBn = "অনুগ্রহ করে অডিও তৈরির জন্য কিছু টেক্সট লিখুন বা পেস্ট করুন।")
            }
            return
        }

        val chunks = TextChunker.splitPreservingParagraphs(cleanedText)
        if (chunks.isEmpty()) {
            _editorState.update { it.copy(errorBannerBn = "বৈধ টেক্সট পাওয়া যায়নি।") }
            return
        }

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            val total = chunks.size
            val chunkPcms = mutableListOf<ShortArray>()
            val chunkDurationsMs = mutableListOf<Long>()
            val tempDir = File(appContext.cacheDir, "tts_chunks_${System.currentTimeMillis()}").apply { mkdirs() }
            val pauseBetweenChunksMs = 260L

            try {
                for ((idx, chunk) in chunks.withIndex()) {
                    _generationState.value = GenerationUiState.Generating(
                        GenerationProgress(
                            currentChunk = idx + 1,
                            totalChunks = total,
                            currentChunkPreview = chunk.text.take(60),
                            statusTextBn = if (total > 1) {
                                "অংশ ${idx + 1}/$total তৈরি হচ্ছে (অনুচ্ছেদ ও বিরামচিহ্ন বজায় রেখে)..."
                            } else {
                                "ভয়েস অডিও তৈরি হচ্ছে..."
                            },
                        )
                    )

                    val chunkFile = File(tempDir, "chunk_$idx.wav")
                    val synth = synthesizeChunkWithRetry(
                        text = chunk.text,
                        language = snapshot.selectedLanguage,
                        voice = snapshot.selectedVoice,
                        style = snapshot.selectedStyle,
                        speed = snapshot.speed,
                        quality = snapshot.selectedQuality,
                        outFile = chunkFile,
                    )
                    val decoded = withContext(Dispatchers.IO) { WavAndMp3Encoder.readWav(synth.wavFile) }
                    val resampled = withContext(Dispatchers.IO) {
                        WavAndMp3Encoder.toMonoResampled(decoded, snapshot.selectedQuality.sampleRateHz)
                    }
                    chunkPcms.add(resampled)
                    val realDurationMs = if (resampled.isNotEmpty()) {
                        (resampled.size.toLong() * 1000L) / snapshot.selectedQuality.sampleRateHz.toLong()
                    } else synth.durationMs
                    chunkDurationsMs.add(realDurationMs)
                }

                _generationState.value = GenerationUiState.Generating(
                    GenerationProgress(
                        currentChunk = total,
                        totalChunks = total,
                        currentChunkPreview = "",
                        statusTextBn = "অডিও অংশগুলো জোড়া লাগানো ও MP3 এনকোডিং চলছে...",
                    )
                )

                val timestamp = System.currentTimeMillis()
                val audioDir = File(appContext.filesDir, "generated_audio").apply { mkdirs() }
                val wavFile = File(audioDir, "studio_$timestamp.wav")
                val mp3File = File(audioDir, "studio_$timestamp.mp3")

                val mergedSamples = withContext(Dispatchers.IO) {
                    val merged = WavAndMp3Encoder.concatenateChunks(
                        chunkPcms = chunkPcms,
                        sampleRate = snapshot.selectedQuality.sampleRateHz,
                        pauseBetweenChunksMs = pauseBetweenChunksMs,
                    )
                    WavAndMp3Encoder.writeWav(
                        file = wavFile,
                        sampleRate = snapshot.selectedQuality.sampleRateHz,
                        channels = 1,
                        samples = merged,
                    )
                    WavAndMp3Encoder.encodeMonoPcmToMp3(
                        samples = merged,
                        sampleRate = snapshot.selectedQuality.sampleRateHz,
                        bitrateKbps = snapshot.selectedQuality.mp3BitrateKbps,
                        outputFile = mp3File,
                    )
                    merged
                }

                val peaks = withContext(Dispatchers.Default) {
                    WavAndMp3Encoder.extractWaveformPeaks(mergedSamples, barCount = 64)
                }
                val durationMs = (mergedSamples.size.toLong() * 1000L) / snapshot.selectedQuality.sampleRateHz.toLong()
                val cues = SrtFormatter.buildFromChunkTimings(
                    chunkTexts = chunks.map { it.text },
                    chunkDurationsMs = chunkDurationsMs,
                    pauseBetweenChunksMs = pauseBetweenChunksMs,
                )

                val autoTitle = snapshot.title.trim().ifEmpty {
                    cleanedText.lineSequence().firstOrNull { it.isNotBlank() }?.take(38)?.trim()
                        ?: "স্টুডিও অডিও"
                }

                val resultWithoutId = GeneratedAudioResult(
                    id = 0L,
                    title = autoTitle,
                    sourceText = cleanedText,
                    languageCode = snapshot.selectedLanguage.bcp47,
                    languageLabelBn = snapshot.selectedLanguage.labelBn,
                    voiceId = snapshot.selectedVoice.id,
                    voiceNameBn = snapshot.selectedVoice.displayNameBn,
                    styleLabelBn = snapshot.selectedStyle.labelBn,
                    qualityLabelBn = snapshot.selectedQuality.labelBn,
                    wavFilePath = wavFile.absolutePath,
                    mp3FilePath = mp3File.absolutePath,
                    durationMs = durationMs,
                    waveformPeaks = peaks,
                    srtCues = cues,
                    isPlaceholderDemo = !isLiveAiConfigured,
                    demoNoticeBn = aiStatusNoticeBn,
                    createdAt = timestamp,
                )

                val savedId = historyRepository.saveHistory(resultWithoutId)
                val finalResult = resultWithoutId.copy(id = savedId)

                _generationState.value = GenerationUiState.Success(finalResult)
                _editorState.update {
                    it.copy(
                        editableSrtCues = cues,
                        rawSrtText = SrtFormatter.toSrtString(cues),
                        statusBannerBn = "অডিও তৈরি ও ইতিহাসে সংরক্ষণ সম্পন্ন হয়েছে (${cues.size}টি অংশ)।",
                        errorBannerBn = null,
                    )
                }

                val playablePath = if (snapshot.selectedFormat == ExportFormat.MP3 && mp3File.exists()) {
                    mp3File.absolutePath
                } else {
                    wavFile.absolutePath
                }
                audioPlayer.loadAndPlay(
                    filePath = playablePath,
                    title = finalResult.title,
                    speed = snapshot.speed,
                    volume = snapshot.volume,
                )
            } catch (e: CancellationException) {
                _generationState.value = GenerationUiState.Idle
                throw e
            } catch (e: Exception) {
                val msg = "অডিও তৈরিতে ত্রুটি হয়েছে: ${e.localizedMessage ?: "পুনরায় চেষ্টা করুন"}"
                _generationState.value = GenerationUiState.Error(msg)
                _editorState.update { it.copy(errorBannerBn = msg) }
            } finally {
                withContext(Dispatchers.IO) { tempDir.deleteRecursively() }
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _generationState.value = GenerationUiState.Idle
    }

    private suspend fun synthesizeChunkWithRetry(
        text: String,
        language: SpeechLanguage,
        voice: VoiceProfile,
        style: SpeechStyle,
        speed: Float,
        quality: AudioQuality,
        outFile: File,
    ) = try {
        aiRepository.synthesizeChunk(text, language, voice, style, speed, quality, outFile)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        delay(650L)
        aiRepository.synthesizeChunk(text, language, voice, style, speed, quality, outFile)
    }

    // Player controls
    fun togglePlayPause() = audioPlayer.togglePlayPause()
    fun stopAudio() = audioPlayer.stop()
    fun seekTo(ms: Long) = audioPlayer.seekTo(ms)

    fun playHistoryItem(item: GeneratedAudioResult) {
        val targetPath = when {
            File(item.mp3FilePath).exists() -> item.mp3FilePath
            File(item.wavFilePath).exists() -> item.wavFilePath
            else -> {
                _editorState.update { it.copy(errorBannerBn = "এই অডিও ফাইলটি ডিভাইসে পাওয়া যায়নি।") }
                return
            }
        }
        _generationState.value = GenerationUiState.Success(item)
        _editorState.update {
            it.copy(
                editableSrtCues = item.srtCues,
                rawSrtText = SrtFormatter.toSrtString(item.srtCues),
                errorBannerBn = null,
            )
        }
        audioPlayer.loadAndPlay(
            filePath = targetPath,
            title = item.title,
            speed = _editorState.value.speed,
            volume = _editorState.value.volume,
        )
    }

    fun deleteHistoryItem(item: GeneratedAudioResult) {
        viewModelScope.launch {
            if (playerState.value.activeFilePath == item.mp3FilePath ||
                playerState.value.activeFilePath == item.wavFilePath
            ) {
                audioPlayer.stop()
            }
            historyRepository.deleteHistoryItem(item)
            _editorState.update { it.copy(statusBannerBn = "ইতিহাস থেকে অডিও মুছে ফেলা হয়েছে।") }
        }
    }

    // SRT editing & export
    fun openSrtEditor() {
        val active = (_generationState.value as? GenerationUiState.Success)?.result
        if (active == null) {
            _editorState.update { it.copy(errorBannerBn = "সাবটাইটেল তৈরি করতে প্রথমে অডিও জেনারেট করুন।") }
            return
        }
        _editorState.update {
            val cues = it.editableSrtCues.ifEmpty { active.srtCues }
            it.copy(
                editableSrtCues = cues,
                rawSrtText = SrtFormatter.toSrtString(cues),
                isSrtSheetVisible = true,
            )
        }
    }

    fun closeSrtEditor() {
        _editorState.update { it.copy(isSrtSheetVisible = false) }
    }

    fun updateCueText(index: Int, newText: String) {
        _editorState.update { state ->
            val updated = state.editableSrtCues.mapIndexed { idx, cue ->
                if (idx == index) cue.copy(text = newText) else cue
            }
            state.copy(editableSrtCues = updated, rawSrtText = SrtFormatter.toSrtString(updated))
        }
        persistActiveSrt()
    }

    fun updateRawSrtText(raw: String) {
        val parsed = SrtFormatter.parseSrtString(raw)
        _editorState.update {
            it.copy(
                rawSrtText = raw,
                editableSrtCues = if (parsed.isNotEmpty()) parsed else it.editableSrtCues,
            )
        }
        if (parsed.isNotEmpty()) persistActiveSrt()
    }

    private fun persistActiveSrt() {
        val active = (_generationState.value as? GenerationUiState.Success)?.result ?: return
        val raw = _editorState.value.rawSrtText
        if (active.id > 0L && raw.isNotBlank()) {
            viewModelScope.launch {
                historyRepository.updateSrt(active.id, raw)
            }
        }
    }

    fun exportAudioToUri(sourceFilePath: String, destinationUri: Uri) {
        viewModelScope.launch {
            try {
                val src = File(sourceFilePath)
                if (!src.exists() || src.length() == 0L) {
                    _editorState.update { it.copy(errorBannerBn = "এক্সপোর্ট করার জন্য অডিও ফাইল পাওয়া যায়নি।") }
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        src.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Output stream unavailable")
                }
                _editorState.update { it.copy(statusBannerBn = "ফাইল সফলভাবে সংরক্ষিত হয়েছে।") }
            } catch (e: Exception) {
                _editorState.update {
                    it.copy(errorBannerBn = "ডাউনলোড ব্যর্থ হয়েছে: ${e.localizedMessage ?: "অনুমতি বা স্টোরেজ সমস্যা"}")
                }
            }
        }
    }

    fun exportSrtToUri(destinationUri: Uri) {
        viewModelScope.launch {
            try {
                val srt = _editorState.value.rawSrtText.ifBlank {
                    SrtFormatter.toSrtString(_editorState.value.editableSrtCues)
                }
                if (srt.isBlank()) {
                    _editorState.update { it.copy(errorBannerBn = "সংরক্ষণ করার মতো কোনো SRT সাবটাইটেল নেই।") }
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        out.write(srt.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }
                _editorState.update { it.copy(statusBannerBn = ".srt সাবটাইটেল ফাইল সফলভাবে ডাউনলোড হয়েছে।") }
            } catch (e: Exception) {
                _editorState.update {
                    it.copy(errorBannerBn = "SRT সংরক্ষণ করা যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
                }
            }
        }
    }

    // Custom Voice Studio
    fun hasMicPermission(): Boolean = voiceRecorder.hasMicPermission()

    fun startVoiceRecording() {
        val dir = File(appContext.filesDir, "custom_voices").apply { mkdirs() }
        val file = File(dir, "voice_rec_${System.currentTimeMillis()}.wav")
        lastRecordedFile = file
        lastRecordedDurationMs = 0L
        voiceRecorder.startRecording(file)
    }

    fun stopAndSaveVoiceRecording(name: String, consentConfirmed: Boolean) {
        viewModelScope.launch {
            val result = voiceRecorder.stopRecording()
            if (result == null) {
                _editorState.update { it.copy(errorBannerBn = "ভয়েস রেকর্ড সংরক্ষণ করা যায়নি।") }
                return@launch
            }
            val (file, durationMs) = result
            lastRecordedFile = file
            lastRecordedDurationMs = durationMs
            val cleanName = name.trim().ifEmpty { "আমার ভয়েস স্যাম্পল" }
            historyRepository.saveCustomVoice(
                name = cleanName,
                filePath = file.absolutePath,
                durationMs = durationMs,
                sourceType = "RECORDED",
                consentConfirmed = consentConfirmed,
            )
            _editorState.update {
                it.copy(statusBannerBn = "স্থানীয় ভয়েস রেকর্ডিং সংরক্ষিত হয়েছে। প্লেব্যাকের জন্য প্রস্তুত।")
            }
        }
    }

    fun importCustomVoiceSample(uri: Uri, name: String, consentConfirmed: Boolean) {
        viewModelScope.launch {
            try {
                val destDir = File(appContext.filesDir, "custom_voices").apply { mkdirs() }
                val fileName = queryDisplayName(uri) ?: "uploaded_sample_${System.currentTimeMillis()}.audio"
                val destFile = File(destDir, "${System.currentTimeMillis()}_$fileName")
                val durationMs = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output -> input.copyTo(output) }
                    } ?: error("ফাইল পড়া যায়নি")
                    extractMediaDurationMs(destFile)
                }
                val cleanName = name.trim().ifEmpty { fileName.substringBeforeLast('.') }
                historyRepository.saveCustomVoice(
                    name = cleanName,
                    filePath = destFile.absolutePath,
                    durationMs = durationMs,
                    sourceType = "UPLOADED",
                    consentConfirmed = consentConfirmed,
                )
                _editorState.update {
                    it.copy(statusBannerBn = "অডিও স্যাম্পল আপলোড ও সংরক্ষিত হয়েছে।")
                }
            } catch (e: Exception) {
                _editorState.update {
                    it.copy(errorBannerBn = "অডিও স্যাম্পল আপলোড করা যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
                }
            }
        }
    }

    fun playCustomVoiceSample(sample: CustomVoiceEntity) {
        audioPlayer.loadAndPlay(
            filePath = sample.filePath,
            title = "${sample.name} (স্থানীয় স্যাম্পল)",
            speed = 1.0f,
            volume = _editorState.value.volume,
        )
    }

    fun deleteCustomVoiceSample(sample: CustomVoiceEntity) {
        viewModelScope.launch {
            if (playerState.value.activeFilePath == sample.filePath) {
                audioPlayer.stop()
            }
            historyRepository.deleteCustomVoice(sample)
        }
    }

    // Settings persistence
    fun updateDefaultLanguage(language: SpeechLanguage) {
        viewModelScope.launch { preferencesRepository.updateDefaultLanguage(language) }
    }

    fun updateDefaultQuality(quality: AudioQuality) {
        viewModelScope.launch { preferencesRepository.updateDefaultQuality(quality) }
    }

    fun updateDefaultFormat(format: ExportFormat) {
        viewModelScope.launch { preferencesRepository.updateDefaultFormat(format) }
    }

    fun updateDefaultSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.updateDefaultSpeed(speed) }
    }

    fun updateAutoSrt(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateAutoSrt(enabled) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            audioPlayer.stop()
            historyRepository.clearAll(historyItems.value)
            _generationState.value = GenerationUiState.Idle
            _editorState.update { it.copy(statusBannerBn = "সব সংরক্ষিত ইতিহাস মুছে ফেলা হয়েছে।") }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return null
    }

    private fun extractMediaDurationMs(file: File): Long {
        return try {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            mmr.release()
            dur
        } catch (_: Exception) {
            0L
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
        voiceRecorder.release()
    }
}
