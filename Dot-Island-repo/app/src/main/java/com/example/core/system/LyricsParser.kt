package com.example.core.system

import com.example.domain.model.TimedLyricLine
import java.net.URLEncoder

data class ParsedLyrics(
    val hasSyncedTimestamps: Boolean,
    val lines: List<TimedLyricLine>,
    val fullText: String,
)

data class LyricsWindow(
    val previousLine: String? = null,
    val currentLine: String? = null,
    val nextLine: String? = null,
    val activeIndex: Int = -1,
)

/**
 * Parses `.lrc` time-synced lyrics (`[mm:ss.xx]`) or plain multi-line lyrics into structured
 * `TimedLyricLine` items and computes a 3-line display window (previous, current, next).
 */
object LyricsParser {

    private val lrcTagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(
        rawCandidates: List<String?>,
        title: String = "",
        artist: String = "",
        album: String = "",
    ): ParsedLyrics? {
        val raw = rawCandidates
            .asSequence()
            .mapNotNull { it?.trim() }
            .firstOrNull { candidate ->
                candidate.length >= 3 &&
                    !candidate.equals(title.trim(), ignoreCase = true) &&
                    !candidate.equals(artist.trim(), ignoreCase = true) &&
                    !candidate.equals(album.trim(), ignoreCase = true)
            } ?: return null

        val lines = extractTimedLines(raw)
        if (lines.isEmpty()) return null
        val hasSynced = isTimedFormat(lines)
        val fullText = lines.joinToString("\n") { it.text }.ifBlank { raw }
        return ParsedLyrics(
            hasSyncedTimestamps = hasSynced,
            lines = lines,
            fullText = fullText,
        )
    }

    fun extractTimedLines(rawText: String?): List<TimedLyricLine> {
        if (rawText.isNullOrBlank()) return emptyList()
        val timedResults = mutableListOf<TimedLyricLine>()
        val plainResults = mutableListOf<TimedLyricLine>()

        rawText.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isBlank()) return@forEach

            val matches = lrcTagRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val cleanedText = lrcTagRegex.replace(trimmed, "").trim()
                if (cleanedText.isNotBlank()) {
                    matches.forEach { match ->
                        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = match.groupValues.getOrNull(3).orEmpty()
                        val millis = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        val timestampMs = (minutes * 60_000L) + (seconds * 1000L) + millis
                        timedResults += TimedLyricLine(timestampMs = timestampMs, text = cleanedText)
                    }
                }
            } else if (!trimmed.startsWith("[")) {
                plainResults += TimedLyricLine(timestampMs = null, text = trimmed)
            }
        }

        return if (timedResults.isNotEmpty()) {
            timedResults.sortedBy { it.timestampMs ?: 0L }
        } else {
            plainResults
        }
    }

    fun isTimedFormat(lines: List<TimedLyricLine>): Boolean =
        lines.any { it.timestampMs != null }

    fun windowAroundPosition(
        lines: List<TimedLyricLine>,
        positionMs: Long,
        hasSyncedTimestamps: Boolean = isTimedFormat(lines),
    ): LyricsWindow {
        if (lines.isEmpty()) return LyricsWindow()

        val currentIdx = if (hasSyncedTimestamps) {
            val activeIdx = lines.indexOfLast { (it.timestampMs ?: Long.MAX_VALUE) <= positionMs }
            if (activeIdx >= 0) activeIdx else 0
        } else {
            0
        }

        val prev = lines.getOrNull(currentIdx - 1)?.text
        val curr = lines.getOrNull(currentIdx)?.text
        val next = lines.getOrNull(currentIdx + 1)?.text
        return LyricsWindow(
            previousLine = prev,
            currentLine = curr,
            nextLine = next,
            activeIndex = currentIdx,
        )
    }

    fun buildLyricsSearchUrl(title: String, artist: String): String {
        val query = listOf(title.trim(), artist.trim(), "lyrics")
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query.replace(" ", "+"))
        return "https://www.google.com/search?q=$encoded"
    }
}
