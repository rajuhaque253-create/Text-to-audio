package com.example

import com.example.audio.SrtFormatter
import com.example.audio.TextChunker
import com.example.audio.WavAndMp3Encoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class StudioCoreUnitTest {
    @Test
    fun textChunker_preservesParagraphOrderAndPunctuation() {
        val text = "প্রথম অনুচ্ছেদ। দ্বিতীয় বাক্য!\n\n" +
            "দ্বিতীয় অনুচ্ছেদ অনেক বড় একটি লেখা যেখানে একাধিক বাক্য রয়েছে। " +
            "এটি যেন সঠিকভাবে বিভক্ত হয় এবং বিরামচিহ্ন বজায় রাখে। " +
            "তৃতীয় বাক্য এখানে যুক্ত করা হলো যাতে চাঙ্কিং পরীক্ষা করা যায়।"

        val chunks = TextChunker.splitPreservingParagraphs(text, maxCharsPerChunk = 90)
        assertTrue(chunks.size >= 3)
        assertEquals(0, chunks.first().paragraphIndex)
        assertTrue(chunks.last().paragraphIndex >= 1)
        assertEquals(2, TextChunker.countParagraphs(text))
    }

    @Test
    fun srtFormatter_roundTripsCues() {
        val cues = SrtFormatter.buildFromChunkTimings(
            chunkTexts = listOf("হ্যালো স্টুডিও", "বাংলা ভয়েস টেস্ট"),
            chunkDurationsMs = listOf(1500L, 2200L),
            pauseBetweenChunksMs = 250L,
        )
        assertEquals(2, cues.size)
        assertEquals(0L, cues[0].startMs)
        assertEquals(1500L, cues[0].endMs)
        assertEquals(1750L, cues[1].startMs)
        assertEquals(3950L, cues[1].endMs)

        val srtText = SrtFormatter.toSrtString(cues)
        val parsed = SrtFormatter.parseSrtString(srtText)
        assertEquals(2, parsed.size)
        assertEquals("বাংলা ভয়েস টেস্ট", parsed[1].text)
    }

    @Test
    fun wavAndMp3Encoder_encodesValidMp3Frames() {
        val sampleRate = 24000
        val samples = ShortArray(sampleRate) { i ->
            (sin(2.0 * PI * 440.0 * i / sampleRate) * 12000).roundToInt().toShort()
        }
        val tmpWav = File.createTempFile("studio_test_", ".wav")
        val tmpMp3 = File.createTempFile("studio_test_", ".mp3")
        try {
            WavAndMp3Encoder.writeWav(tmpWav, sampleRate, 1, samples)
            val decoded = WavAndMp3Encoder.readWav(tmpWav)
            assertEquals(sampleRate, decoded.sampleRate)
            assertEquals(samples.size, decoded.samples.size)

            WavAndMp3Encoder.encodeMonoPcmToMp3(decoded.samples, sampleRate, 128, tmpMp3)
            val mp3Bytes = tmpMp3.readBytes()
            assertTrue("MP3 should be non-empty", mp3Bytes.size > 1000)
            // Verify MPEG frame sync bits (0xFF followed by 0xE0..0xFF)
            val hasSync = (0 until mp3Bytes.size - 1).any { idx ->
                (mp3Bytes[idx].toInt() and 0xFF) == 0xFF &&
                    (mp3Bytes[idx + 1].toInt() and 0xE0) == 0xE0
            }
            assertTrue("MP3 must contain valid MPEG frame sync header", hasSync)
        } finally {
            tmpWav.delete()
            tmpMp3.delete()
        }
    }
}
