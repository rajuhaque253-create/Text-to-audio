package com.example.audio

import com.example.domain.model.SrtCue
import java.util.Locale

object SrtFormatter {
    fun formatTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val millis = clamped % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    fun parseTimestamp(text: String): Long? {
        val clean = text.trim().replace('.', ',')
        val match = Regex("^(\\d{1,2}):(\\d{2}):(\\d{2}),(\\d{3})$").matchEntire(clean) ?: return null
        val (h, m, s, ms) = match.destructured
        return h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()
    }

    fun toSrtString(cues: List<SrtCue>): String {
        if (cues.isEmpty()) return ""
        return cues.mapIndexed { idx, cue ->
            "${idx + 1}\n${formatTimestamp(cue.startMs)} --> ${formatTimestamp(cue.endMs)}\n${cue.text.trim()}"
        }.joinToString("\n\n") + "\n"
    }

    fun parseSrtString(raw: String): List<SrtCue> {
        val blocks = raw.replace("\r\n", "\n").trim().split(Regex("\n{2,}"))
        val parsed = mutableListOf<SrtCue>()
        blocks.forEachIndexed { idx, block ->
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.size >= 2) {
                val timeLineIndex = lines.indexOfFirst { it.contains("-->") }
                if (timeLineIndex >= 0) {
                    val parts = lines[timeLineIndex].split("-->")
                    if (parts.size == 2) {
                        val start = parseTimestamp(parts[0])
                        val end = parseTimestamp(parts[1])
                        val text = lines.drop(timeLineIndex + 1).joinToString("\n").trim()
                        if (start != null && end != null && end > start && text.isNotEmpty()) {
                            parsed.add(
                                SrtCue(
                                    index = idx + 1,
                                    startMs = start,
                                    endMs = end,
                                    text = text,
                                    isEstimatedTiming = false,
                                )
                            )
                        }
                    }
                }
            }
        }
        return parsed
    }

    /**
     * Builds SRT cues from actual measured audio chunk durations.
     * Note: Exact word-level forced alignment is not available without a forced aligner,
     * so each cue maps directly to the real measured start/end timestamps of each synthesized chunk.
     */
    fun buildFromChunkTimings(
        chunkTexts: List<String>,
        chunkDurationsMs: List<Long>,
        pauseBetweenChunksMs: Long,
    ): List<SrtCue> {
        if (chunkTexts.isEmpty() || chunkTexts.size != chunkDurationsMs.size) return emptyList()
        val cues = mutableListOf<SrtCue>()
        var cursorMs = 0L
        chunkTexts.forEachIndexed { idx, text ->
            val duration = chunkDurationsMs[idx].coerceAtLeast(350L)
            val start = cursorMs
            val end = cursorMs + duration
            cues.add(
                SrtCue(
                    index = idx + 1,
                    startMs = start,
                    endMs = end,
                    text = text.trim(),
                    isEstimatedTiming = false,
                )
            )
            cursorMs = end + pauseBetweenChunksMs
        }
        return cues
    }
}
