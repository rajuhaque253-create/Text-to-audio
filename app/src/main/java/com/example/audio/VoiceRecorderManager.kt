package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class RecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val liveLevel: Float = 0f,
    val errorMessageBn: String? = null,
)

class VoiceRecorderManager(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var recordedSamples: ShortArray = ShortArray(0)
    private var targetOutFile: File? = null

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun startRecording(outWavFile: File) {
        if (!hasMicPermission()) {
            _state.update {
                it.copy(errorMessageBn = "মাইক্রোফোন ব্যবহারের অনুমতি প্রয়োজন।")
            }
            return
        }
        if (_state.value.isRecording) return

        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        } catch (se: SecurityException) {
            _state.update { it.copy(errorMessageBn = "মাইক্রোফোন অনুমতি পাওয়া যায়নি।") }
            return
        } catch (e: Exception) {
            _state.update { it.copy(errorMessageBn = "মাইক্রোফোন চালু করা যায়নি।") }
            return
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            _state.update { it.copy(errorMessageBn = "এই ডিভাইসে মাইক্রোফোন ইনিশিয়ালাইজ করা যায়নি।") }
            return
        }

        audioRecord = recorder
        targetOutFile = outWavFile
        _state.value = RecordingState(isRecording = true, elapsedMs = 0L, liveLevel = 0f, errorMessageBn = null)

        recordJob = scope.launch(Dispatchers.IO) {
            val pcmBytes = ByteArrayOutputStream()
            val readBuf = ShortArray(minBuf / 2)
            val startTime = System.currentTimeMillis()
            try {
                recorder.startRecording()
                while (isActive && _state.value.isRecording) {
                    val read = recorder.read(readBuf, 0, readBuf.size)
                    if (read > 0) {
                        val bb = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val sample = readBuf[i]
                            bb.putShort(sample)
                            val norm = sample / 32768.0
                            sumSq += norm * norm
                        }
                        pcmBytes.write(bb.array())
                        val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                        _state.update {
                            it.copy(
                                elapsedMs = System.currentTimeMillis() - startTime,
                                liveLevel = (rms * 3.2f).coerceIn(0.05f, 1f),
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessageBn = "রেকর্ডিংয়ের সময় ত্রুটি ঘটেছে।") }
            } finally {
                try {
                    recorder.stop()
                } catch (_: Exception) {
                }
                recorder.release()
                audioRecord = null

                val raw = pcmBytes.toByteArray()
                val shortCount = raw.size / 2
                val shorts = ShortArray(shortCount)
                ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
                recordedSamples = shorts
                if (shortCount > 0) {
                    outWavFile.parentFile?.mkdirs()
                    WavAndMp3Encoder.writeWav(outWavFile, sampleRate, 1, shorts)
                }
            }
        }
    }

    suspend fun stopRecording(): Pair<File, Long>? {
        if (!_state.value.isRecording) return null
        val elapsed = _state.value.elapsedMs
        _state.update { it.copy(isRecording = false, liveLevel = 0f) }
        recordJob?.join()
        recordJob = null
        val file = targetOutFile ?: return null
        if (!file.exists() || file.length() <= 44L) return null
        val durationMs = if (recordedSamples.isNotEmpty()) {
            (recordedSamples.size.toLong() * 1000L) / 16000L
        } else elapsed
        return file to durationMs
    }

    fun release() {
        _state.update { it.copy(isRecording = false) }
        recordJob?.cancel()
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }
}
