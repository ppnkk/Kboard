package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class ClipboardItem(
    val id: String,
    val text: String,
    val pinned: Boolean = false,
    val timestampMs: Long = 0L
)

@Immutable
data class LearnedWord(
    val word: String,
    val count: Int = 1,
    val lastUsedMs: Long = 0L
)

/**
 * Pure-Kotlin, zero-dependency serialization codec for on-device clipboard items and local learned
 * words. Handles arbitrary Myanmar Unicode, emojis, tabs, and multi-line strings safely.
 */
object LocalMemoryCodec {

    private const val FIELD_SEP = '\t'
    private const val RECORD_SEP = '\n'

    fun escape(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (val next = value[i + 1]) {
                    '\\' -> sb.append('\\')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> {
                        sb.append('\\')
                        sb.append(next)
                    }
                }
                i += 2
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    fun encodeClipboardItems(items: List<ClipboardItem>): String {
        if (items.isEmpty()) return ""
        return items.joinToString(RECORD_SEP.toString()) { item ->
            "${escape(item.id)}$FIELD_SEP${if (item.pinned) "1" else "0"}$FIELD_SEP${item.timestampMs}$FIELD_SEP${escape(item.text)}"
        }
    }

    fun decodeClipboardItems(raw: String?): List<ClipboardItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = ArrayList<ClipboardItem>()
        for (line in raw.split(RECORD_SEP)) {
            if (line.isBlank()) continue
            val parts = line.split(FIELD_SEP, limit = 4)
            if (parts.size < 4) continue
            val id = unescape(parts[0])
            val pinned = parts[1] == "1"
            val ts = parts[2].toLongOrNull() ?: 0L
            val text = unescape(parts[3])
            if (id.isNotBlank() && text.isNotBlank()) {
                result.add(ClipboardItem(id = id, text = text, pinned = pinned, timestampMs = ts))
            }
        }
        return sortClipboardItems(result)
    }

    fun sortClipboardItems(items: List<ClipboardItem>): List<ClipboardItem> =
        items.sortedWith(
            compareByDescending<ClipboardItem> { it.pinned }
                .thenByDescending { it.timestampMs }
        )

    fun encodeLearnedWords(words: List<LearnedWord>): String {
        if (words.isEmpty()) return ""
        return words.joinToString(RECORD_SEP.toString()) { item ->
            "${item.count}$FIELD_SEP${item.lastUsedMs}$FIELD_SEP${escape(item.word)}"
        }
    }

    fun decodeLearnedWords(raw: String?): List<LearnedWord> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = ArrayList<LearnedWord>()
        for (line in raw.split(RECORD_SEP)) {
            if (line.isBlank()) continue
            val parts = line.split(FIELD_SEP, limit = 3)
            if (parts.size < 3) continue
            val count = parts[0].toIntOrNull()?.coerceAtLeast(1) ?: 1
            val ts = parts[1].toLongOrNull() ?: 0L
            val word = unescape(parts[2])
            if (word.isNotBlank()) {
                result.add(LearnedWord(word = word, count = count, lastUsedMs = ts))
            }
        }
        return sortLearnedWords(result)
    }

    fun sortLearnedWords(words: List<LearnedWord>): List<LearnedWord> =
        words.sortedWith(
            compareByDescending<LearnedWord> { it.count }
                .thenByDescending { it.lastUsedMs }
        )

    /**
     * Validates whether a completed token is safe and useful to store in local word memory.
     * Excludes single characters, overly long strings, pure numbers, emails, and URLs.
     */
    fun normalizeLearnableWord(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.length < 2 || trimmed.length > 40) return null
        if (trimmed.any { it.isWhitespace() }) return null
        if (trimmed.contains("@") || trimmed.contains("://") || trimmed.contains("www.")) return null
        val hasLetterOrMyanmar = trimmed.any { ch ->
            ch.isLetter() || ch in '\u1000'..'\u102A'
        }
        if (!hasLetterOrMyanmar) return null
        // Skip strings containing mostly digits (e.g. OTPs, phone numbers, codes)
        val digitCount = trimmed.count { it.isDigit() || it in '\u1040'..'\u1049' }
        if (digitCount > 0 && digitCount * 2 >= trimmed.length) return null
        return trimmed
    }
}
