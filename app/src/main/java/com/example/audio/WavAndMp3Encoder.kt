package com.example.audio

import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.GetAudio
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Parse
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.VbrMode
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class DecodedPcm(
    val sampleRate: Int,
    val channels: Int,
    val samples: ShortArray,
) {
    val durationMs: Long
        get() = if (sampleRate > 0 && channels > 0) {
            (samples.size.toLong() * 1000L) / (sampleRate.toLong() * channels.toLong())
        } else 0L
}

object WavAndMp3Encoder {

    fun readWav(file: File): DecodedPcm {
        val bytes = file.readBytes()
        if (bytes.size < 44) {
            return DecodedPcm(24000, 1, ShortArray(0))
        }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 12
        var channels = 1
        var sampleRate = 24000
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            val bodyStart = offset + 8
            if (chunkId == "fmt " && bodyStart + 16 <= bytes.size) {
                channels = buf.getShort(bodyStart + 2).toInt().and(0xFFFF)
                sampleRate = buf.getInt(bodyStart + 4)
                bitsPerSample = buf.getShort(bodyStart + 14).toInt().and(0xFFFF)
            } else if (chunkId == "data") {
                dataOffset = bodyStart
                dataSize = chunkSize.coerceAtMost(bytes.size - bodyStart).coerceAtLeast(0)
                break
            }
            val paddedSize = if (chunkSize % 2 == 1) chunkSize + 1 else chunkSize
            offset = bodyStart + paddedSize.coerceAtLeast(0)
        }

        if (dataOffset < 0 || dataSize <= 0 || bitsPerSample != 16) {
            return DecodedPcm(sampleRate, channels.coerceAtLeast(1), ShortArray(0))
        }

        val sampleCount = dataSize / 2
        val shorts = ShortArray(sampleCount)
        val dataBuf = ByteBuffer.wrap(bytes, dataOffset, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            shorts[i] = dataBuf.getShort()
        }
        return DecodedPcm(
            sampleRate = sampleRate.coerceAtLeast(8000),
            channels = channels.coerceIn(1, 2),
            samples = shorts,
        )
    }

    fun writeWav(file: File, sampleRate: Int, channels: Int, samples: ShortArray) {
        val dataBytes = samples.size * 2
        val byteRate = sampleRate * channels * 2
        val blockAlign = (channels * 2).toShort()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(16.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcmBuffer.putShort(s)
        }

        BufferedOutputStream(FileOutputStream(file)).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
        }
    }

    fun toMonoResampled(pcm: DecodedPcm, targetSampleRate: Int): ShortArray {
        if (pcm.samples.isEmpty()) return ShortArray(0)
        val mono = if (pcm.channels == 1) {
            pcm.samples
        } else {
            val frames = pcm.samples.size / pcm.channels
            ShortArray(frames) { idx ->
                val l = pcm.samples[idx * 2].toInt()
                val r = pcm.samples[idx * 2 + 1].toInt()
                ((l + r) / 2).toShort()
            }
        }
        if (pcm.sampleRate == targetSampleRate || mono.size < 2) return mono

        val ratio = pcm.sampleRate.toDouble() / targetSampleRate.toDouble()
        val outLen = ((mono.size - 1) / ratio).roundToInt().coerceAtLeast(1)
        return ShortArray(outLen) { i ->
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, mono.size - 2)
            val frac = srcPos - idx0
            val interpolated = mono[idx0] * (1.0 - frac) + mono[idx0 + 1] * frac
            interpolated.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    fun concatenateChunks(
        chunkPcms: List<ShortArray>,
        sampleRate: Int,
        pauseBetweenChunksMs: Long,
    ): ShortArray {
        val pauseSamples = ((sampleRate * pauseBetweenChunksMs) / 1000L).toInt().coerceAtLeast(0)
        val totalSamples = chunkPcms.sumOf { it.size } +
            (if (chunkPcms.size > 1) (chunkPcms.size - 1) * pauseSamples else 0)
        if (totalSamples <= 0) return ShortArray(0)

        val merged = ShortArray(totalSamples)
        var cursor = 0
        chunkPcms.forEachIndexed { idx, arr ->
            arr.copyInto(merged, destinationOffset = cursor)
            cursor += arr.size
            if (idx < chunkPcms.lastIndex && pauseSamples > 0) {
                cursor += pauseSamples
            }
        }
        return merged
    }

    fun extractWaveformPeaks(samples: ShortArray, barCount: Int = 64): List<Float> {
        if (samples.isEmpty() || barCount <= 0) {
            return List(barCount.coerceAtLeast(1)) { 0.12f }
        }
        val bucketSize = (samples.size / barCount).coerceAtLeast(1)
        val rawPeaks = FloatArray(barCount)
        var maxPeak = 1f
        for (b in 0 until barCount) {
            val start = b * bucketSize
            val end = if (b == barCount - 1) samples.size else ((b + 1) * bucketSize).coerceAtMost(samples.size)
            var peak = 0
            for (i in start until end) {
                val amp = abs(samples[i].toInt())
                if (amp > peak) peak = amp
            }
            rawPeaks[b] = peak.toFloat()
            maxPeak = max(maxPeak, peak.toFloat())
        }
        return rawPeaks.map { value ->
            (value / maxPeak).coerceIn(0.08f, 1.0f)
        }
    }

    /**
     * Encodes 16-bit mono PCM samples into a genuine MPEG-1 Layer III (.mp3) file using LAME (jump3r).
     */
    fun encodeMonoPcmToMp3(
        samples: ShortArray,
        sampleRate: Int,
        bitrateKbps: Int,
        outputFile: File,
    ) {
        val lame = Lame()
        val ga = GainAnalysis()
        val bs = BitStream()
        val p = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val parse = Parse()
        val gaud = GetAudio()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()

        lame.setModules(ga, bs, p, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        p.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, lame.enc.psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        gaud.setModules(parse, mpg)
        parse.setModules(ver, id3, p)
        mpg.setModules(intf, common)
        intf.setModules(vbr, common)

        val gfp = lame.lame_init()
        try {
            gfp.num_channels = 1
            gfp.in_samplerate = sampleRate
            gfp.out_samplerate = sampleRate
            gfp.mode = MPEGMode.MONO
            gfp.VBR = VbrMode.vbr_off
            gfp.brate = if (sampleRate < 32000 && bitrateKbps > 160) 128 else bitrateKbps
            gfp.quality = 2
            id3.id3tag_init(gfp)
            gfp.write_id3tag_automatic = false
            gfp.findReplayGain = false

            val initStatus = lame.lame_init_params(gfp)
            require(initStatus >= 0) { "LAME initialization failed with code $initStatus" }

            val chunkSize = 8192
            val mp3Buf = ByteArray((chunkSize * 1.25 + 7200).toInt())
            val pcm32 = IntArray(chunkSize)

            BufferedOutputStream(FileOutputStream(outputFile)).use { out ->
                var offset = 0
                while (offset < samples.size) {
                    val count = (samples.size - offset).coerceAtMost(chunkSize)
                    for (i in 0 until count) {
                        pcm32[i] = samples[offset + i].toInt() shl 16
                    }
                    val encodedBytes = lame.lame_encode_buffer_int(
                        gfp,
                        pcm32,
                        pcm32,
                        count,
                        mp3Buf,
                        0,
                        mp3Buf.size,
                    )
                    if (encodedBytes < 0) {
                        throw IllegalStateException("MP3 encoding failed with code $encodedBytes")
                    }
                    if (encodedBytes > 0) {
                        out.write(mp3Buf, 0, encodedBytes)
                    }
                    offset += count
                }
                val flushed = lame.lame_encode_flush(gfp, mp3Buf, 0, mp3Buf.size)
                if (flushed > 0) {
                    out.write(mp3Buf, 0, flushed)
                }
            }
        } finally {
            lame.lame_close(gfp)
        }
    }
}
