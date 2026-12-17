package com.example.audio

import com.example.domain.model.TextChunk

object TextChunker {
    private const val DEFAULT_MAX_CHARS = 280

    fun splitPreservingParagraphs(
        rawText: String,
        maxCharsPerChunk: Int = DEFAULT_MAX_CHARS,
    ): List<TextChunk> {
        val normalized = rawText.replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) return emptyList()

        val paragraphs = normalized
            .split(Regex("\n+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val chunks = mutableListOf<TextChunk>()
        var chunkIndex = 0

        paragraphs.forEachIndexed { pIndex, paragraph ->
            if (paragraph.length <= maxCharsPerChunk) {
                chunks.add(TextChunk(index = chunkIndex++, paragraphIndex = pIndex, text = paragraph))
            } else {
                val sentences = splitIntoSentences(paragraph)
                val current = StringBuilder()
                for (sentence in sentences) {
                    if (sentence.length > maxCharsPerChunk) {
                        if (current.isNotEmpty()) {
                            chunks.add(TextChunk(index = chunkIndex++, paragraphIndex = pIndex, text = current.toString().trim()))
                            current.clear()
                        }
                        val words = sentence.split(Regex("\\s+"))
                        val wordBuf = StringBuilder()
                        for (word in words) {
                            if (wordBuf.length + word.length + 1 > maxCharsPerChunk && wordBuf.isNotEmpty()) {
                                chunks.add(TextChunk(index = chunkIndex++, paragraphIndex = pIndex, text = wordBuf.toString().trim()))
                                wordBuf.clear()
                            }
                            if (wordBuf.isNotEmpty()) wordBuf.append(' ')
                            wordBuf.append(word)
                        }
                        if (wordBuf.isNotEmpty()) {
                            chunks.add(TextChunk(index = chunkIndex++, paragraphIndex = pIndex, text = wordBuf.toString().trim()))
                        }
                    } else if (current.length + sentence.length + 1 > maxCharsPerChunk && current.isNotEmpty()) {
                        chunks.add(TextChunk(index = chunkIndex++, paragraphIndex = pIndex, text = current.toString().trim()))
                        current.clear()
                        current.append(sentence)
                    } else {
                        if (current.isNotEmpty()) current.append(' ')
                        current.append(sentence)
                    }
                }
                if (current.isNotEmpty()) {
                    chunks.add(TextChunk(index = chunkIndex++, paragraphIndex = pIndex, text = current.toString().trim()))
                }
            }
        }
        return chunks
    }

    private fun splitIntoSentences(paragraph: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        for (ch in paragraph) {
            sb.append(ch)
            if (ch == '।' || ch == '.' || ch == '!' || ch == '?' || ch == '؟' || ch == '。') {
                val candidate = sb.toString().trim()
                if (candidate.isNotEmpty()) {
                    result.add(candidate)
                }
                sb.clear()
            }
        }
        val tail = sb.toString().trim()
        if (tail.isNotEmpty()) result.add(tail)
        return result
    }

    fun countParagraphs(rawText: String): Int {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\n+")).count { it.isNotBlank() }
    }

    fun countWords(rawText: String): Int {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }
}
