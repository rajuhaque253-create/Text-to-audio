package com.example.data.ai

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.audio.WavAndMp3Encoder
import com.example.domain.model.AudioQuality
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.SpeechStyle
import com.example.domain.model.VoiceProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class ChunkSynthesisResult(
    val wavFile: File,
    val durationMs: Long,
    val isPlaceholderDemo: Boolean,
    val engineLabelBn: String,
)

/**
 * Single AI Speech synthesis interface.
 * When Firebase AI Logic is enabled, this interface is backed by Gemini Speech Generation.
 * Because Firebase setup was declined, PlaceholderAiSpeechRepository is active and clearly marks
 * all generated audio as sample/placeholder output requiring Firebase.
 */
interface AiSpeechRepository {
    val isLiveAiConfigured: Boolean
    val statusNoticeBn: String

    suspend fun synthesizeChunk(
        text: String,
        language: SpeechLanguage,
        voice: VoiceProfile,
        style: SpeechStyle,
        speed: Float,
        quality: AudioQuality,
        outWavFile: File,
    ): ChunkSynthesisResult

    suspend fun previewVoice(
        voice: VoiceProfile,
        language: SpeechLanguage,
        outWavFile: File,
    ): ChunkSynthesisResult
}

class PlaceholderAiSpeechRepository(
    private val context: Context,
) : AiSpeechRepository {

    override val isLiveAiConfigured: Boolean = false

    override val statusNoticeBn: String =
        "AI ভয়েস জেনারেশনের জন্য Firebase সক্রিয় করা প্রয়োজন — বর্তমানে নমুনা/প্লেসহোল্ডার মোডে চলছে।"

    override suspend fun synthesizeChunk(
        text: String,
        language: SpeechLanguage,
        voice: VoiceProfile,
        style: SpeechStyle,
        speed: Float,
        quality: AudioQuality,
        outWavFile: File,
    ): ChunkSynthesisResult = withContext(Dispatchers.IO) {
        outWavFile.parentFile?.mkdirs()

        // Try Android's built-in on-device TextToSpeech engine first if a voice pack is installed,
        // still explicitly marked as placeholder/sample mode for Gemini AI studio features.
        val ttsRendered = tryOnDeviceTtsSynthesis(
            text = text,
            language = language,
            pitch = (voice.pitchMultiplier * style.pitchOffset).coerceIn(0.6f, 1.6f),
            speechRate = (speed * style.rateFactor).coerceIn(0.5f, 2.0f),
            outFile = outWavFile,
        )

        if (ttsRendered && outWavFile.exists() && outWavFile.length() > 100L) {
            val decoded = WavAndMp3Encoder.readWav(outWavFile)
            if (decoded.samples.isNotEmpty()) {
                return@withContext ChunkSynthesisResult(
                    wavFile = outWavFile,
                    durationMs = decoded.durationMs,
                    isPlaceholderDemo = true,
                    engineLabelBn = "নমুনা অফলাইন TTS (Firebase AI প্রয়োজন)",
                )
            }
        }

        // Fallback deterministic studio cadence tone synthesizer when device/emulator has no TTS voice pack
        val samples = synthesizeDemoCadencePcm(
            text = text,
            sampleRate = quality.sampleRateHz,
            baseFreqHz = voice.baseToneHz * style.pitchOffset,
            speed = (speed * style.rateFactor).coerceIn(0.5f, 2.0f),
        )
        WavAndMp3Encoder.writeWav(outWavFile, quality.sampleRateHz, 1, samples)
        val durationMs = (samples.size.toLong() * 1000L) / quality.sampleRateHz.toLong()
        ChunkSynthesisResult(
            wavFile = outWavFile,
            durationMs = durationMs,
            isPlaceholderDemo = true,
            engineLabelBn = "নমুনা ডেমো সিন্থেসাইজার (Firebase AI প্রয়োজন)",
        )
    }

    override suspend fun previewVoice(
        voice: VoiceProfile,
        language: SpeechLanguage,
        outWavFile: File,
    ): ChunkSynthesisResult {
        val sampleLine = when (language) {
            SpeechLanguage.BN_BD, SpeechLanguage.BN_IN ->
                "নমস্কার, আমি ${voice.displayNameBn}। এটি নমুনা ভয়েস প্রিভিউ।"
            SpeechLanguage.HI_IN ->
                "नमस्ते, यह एक नमूना आवाज़ प्रीव्यू है।"
            else ->
                "Hello, this is a sample voice preview for ${voice.displayNameBn}."
        }
        return synthesizeChunk(
            text = sampleLine,
            language = language,
            voice = voice,
            style = SpeechStyle.NATURAL,
            speed = 1.0f,
            quality = AudioQuality.STANDARD,
            outWavFile = outWavFile,
        )
    }

    private suspend fun tryOnDeviceTtsSynthesis(
        text: String,
        language: SpeechLanguage,
        pitch: Float,
        speechRate: Float,
        outFile: File,
    ): Boolean {
        return withTimeoutOrNull(4_500L) {
            val initDeferred = CompletableDeferred<Int>()
            val synthDeferred = CompletableDeferred<Boolean>()
            var tts: TextToSpeech? = null

            withContext(Dispatchers.Main) {
                tts = TextToSpeech(context.applicationContext) { status ->
                    initDeferred.complete(status)
                }
            }

            try {
                val initStatus = initDeferred.await()
                if (initStatus != TextToSpeech.SUCCESS) return@withTimeoutOrNull false

                val engine = tts ?: return@withTimeoutOrNull false
                val locale = Locale.forLanguageTag(language.bcp47)
                val langSupport = withContext(Dispatchers.Main) {
                    engine.setLanguage(locale)
                }
                if (langSupport == TextToSpeech.LANG_MISSING_DATA ||
                    langSupport == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    return@withTimeoutOrNull false
                }

                val utteranceId = UUID.randomUUID().toString()
                engine.setPitch(pitch)
                engine.setSpeechRate(speechRate)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId) synthDeferred.complete(true)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId) synthDeferred.complete(false)
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId) synthDeferred.complete(false)
                    }
                })

                val result = withContext(Dispatchers.Main) {
                    engine.synthesizeToFile(text, Bundle(), outFile, utteranceId)
                }
                if (result != TextToSpeech.SUCCESS) return@withTimeoutOrNull false
                synthDeferred.await()
            } finally {
                withContext(Dispatchers.Main) {
                    tts?.stop()
                    tts?.shutdown()
                }
            }
        } ?: false
    }

    private fun synthesizeDemoCadencePcm(
        text: String,
        sampleRate: Int,
        baseFreqHz: Float,
        speed: Float,
    ): ShortArray {
        val wordCount = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(3)
        val rawDurationSec = ((wordCount * 0.36f) / speed).coerceIn(1.4f, 12.0f)
        val totalSamples = (rawDurationSec * sampleRate).toInt().coerceAtLeast(sampleRate)
        val samples = ShortArray(totalSamples)

        val syllableSamples = (sampleRate * (0.22f / speed)).toInt().coerceAtLeast(1600)
        val gapSamples = (syllableSamples * 0.18f).toInt()
        val tones = floatArrayOf(1.0f, 1.122f, 1.26f, 0.944f, 1.189f, 1.059f)

        var cursor = 0
        var step = 0
        while (cursor < totalSamples) {
            val freq = baseFreqHz * tones[step % tones.size]
            val activeLen = (syllableSamples - gapSamples).coerceAtMost(totalSamples - cursor)
            for (i in 0 until activeLen) {
                val t = i.toDouble() / sampleRate.toDouble()
                val progress = i.toFloat() / activeLen.toFloat()
                val envelope = when {
                    progress < 0.12f -> progress / 0.12f
                    progress > 0.78f -> ((1f - progress) / 0.22f).coerceAtLeast(0f)
                    else -> 1f
                }
                val fundamental = sin(2.0 * PI * freq * t)
                val harmonic2 = 0.32 * sin(2.0 * PI * freq * 2.0 * t)
                val harmonic3 = 0.14 * sin(2.0 * PI * freq * 3.0 * t)
                val value = (fundamental + harmonic2 + harmonic3) * 0.28 * envelope
                samples[cursor + i] = (value * Short.MAX_VALUE).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            cursor += syllableSamples
            step++
        }
        return samples
    }
}
