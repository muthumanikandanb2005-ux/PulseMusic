package org.pulsemusic.lyrics.parser

import com.manikandan.domain.extension.decodeHtmlEntities
import org.pulsemusic.lyrics.domain.Lyrics

private fun parseLrcOffsetMs(lines: List<String>): Long {
    val offsetRegex = Regex("""\[offset:\s*([+-]?\d+)\s*\]""", RegexOption.IGNORE_CASE)
    for (line in lines) {
        val match = offsetRegex.find(line.trim())
        if (match != null) {
            return match.groupValues[1].toLongOrNull() ?: 0L
        }
    }
    return 0L
}

private fun shiftRichSyncWordTimestamps(content: String, lrcOffsetMs: Long): String {
    if (lrcOffsetMs == 0L) return content
    val wordTsRegex = Regex("""<(\d{1,2}):(\d{2})[.:](\d{2,3})>""")
    return wordTsRegex.replace(content) { match ->
        val min = match.groupValues[1].toLongOrNull() ?: 0L
        val sec = match.groupValues[2].toLongOrNull() ?: 0L
        val fracStr = match.groupValues[3]
        val fracMs = if (fracStr.length == 3) fracStr.toLongOrNull() ?: 0L else (fracStr.toLongOrNull() ?: 0L) * 10L
        val rawMs = min * 60_000L + sec * 1000L + fracMs
        // Per LRC specification: positive [offset:+N] makes lyrics appear N ms earlier (subtract N ms).
        val shifted = (rawMs - lrcOffsetMs).coerceAtLeast(0L)
        "<${formatMsToLrc(shifted)}>"
    }
}

fun parseSyncedLyrics(data: String): Lyrics {
    if (data.isBlank()) {
        return Lyrics(
            lyrics =
                Lyrics.LyricsX(
                    lines = emptyList(),
                    syncType = "LINE_SYNCED",
                ),
        )
    }
    val timestampRegex = Regex("\\[(\\d{1,2}):(\\d{2})[.:](\\d{2,3})\\]")
    val lines = data.lines()
    val lrcOffsetMs = parseLrcOffsetMs(lines)
    val linesLyrics = ArrayList<Lyrics.LyricsX.Line>()
    lines.forEach { line ->
        val trimmed = line.trim()
        if (trimmed.startsWith("[ti:", ignoreCase = true) || trimmed.startsWith("[ar:", ignoreCase = true) ||
            trimmed.startsWith("[al:", ignoreCase = true) || trimmed.startsWith("[by:", ignoreCase = true) ||
            trimmed.startsWith("[offset:", ignoreCase = true) || trimmed.startsWith("[re:", ignoreCase = true) ||
            trimmed.startsWith("[ve:", ignoreCase = true) || trimmed.startsWith("[length:", ignoreCase = true)
        ) {
            return@forEach
        }
        val matches = timestampRegex.findAll(trimmed).toList()
        if (matches.isNotEmpty()) {
            val rawContent = timestampRegex.replace(trimmed, "").trim()
            val content = if (rawContent.isBlank()) "♫" else rawContent
            val decoded = shiftRichSyncWordTimestamps(decodeHtmlEntities(content), lrcOffsetMs)
            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val milliStr = match.groupValues[3]
                val milliseconds = if (milliStr.length == 2) {
                    (milliStr.toLongOrNull() ?: 0L) * 10L
                } else {
                    milliStr.toLongOrNull() ?: 0L
                }
                val timeInMillis = (minutes * 60_000L + seconds * 1000L + milliseconds - lrcOffsetMs).coerceAtLeast(0L)
                linesLyrics.add(
                    Lyrics.LyricsX.Line(
                        endTimeMs = "0",
                        startTimeMs = timeInMillis.toString(),
                        syllables = listOf(),
                        words = decoded,
                    ),
                )
            }
        }
    }
    if (linesLyrics.isEmpty()) {
        return parseUnsyncedLyrics(data)
    }
    linesLyrics.sortBy { it.startTimeMs.toLongOrNull() ?: 0L }
    for (i in linesLyrics.indices) {
        val current = linesLyrics[i]
        val startMs = current.startTimeMs.toLongOrNull() ?: 0L
        val nextStart = if (i + 1 < linesLyrics.size) {
            linesLyrics[i + 1].startTimeMs.toLongOrNull() ?: (startMs + 4000L)
        } else {
            startMs + 4000L
        }
        linesLyrics[i] = current.copy(endTimeMs = nextStart.toString())
    }
    val hasRichSync = linesLyrics.any { it.words?.contains(Regex("""<\d{1,2}:\d{2}""")) == true }
    return Lyrics(
        lyrics =
            Lyrics.LyricsX(
                lines = linesLyrics,
                syncType = if (hasRichSync) "RICH_SYNCED" else "LINE_SYNCED",
            ),
    )
}

fun parseRichSyncLyrics(data: String): Lyrics {
    // Unescape JSON string if needed (remove quotes and replace \n with actual newlines)
    val unescapedData =
        data
            .trim()
            .removePrefix("\"")
            .removeSuffix("\"")
            .replace("\\\\", "\\")
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")

    // Handle different line separators (Unix \n, Windows \r\n, Mac \r)
    val lines = unescapedData.lines()
    val lrcOffsetMs = parseLrcOffsetMs(lines)
    val lyricsLines =
        lines.filter { line ->
            line.isNotBlank() && !line.trim().startsWith("[offset:", ignoreCase = true)
        }

    // Regex to match [MM:SS.mm] or [MM:SS:mm] format (flexible with 1-2 digits for minutes)
    val regex = Regex("\\[(\\d{1,2}):(\\d{2})[.:](\\d{2,3})\\](.+)")
    // Strip a leading voice marker (e.g. "v1:", "v2:") that some lyrics
    // providers prepend before the first word timestamp, so it doesn't leak
    // into the word content and stick to the first word.
    val voiceMarkerRegex = Regex("""^v\d+:""")
    val linesLyrics = ArrayList<Lyrics.LyricsX.Line>()

    lyricsLines.forEachIndexed { index, line ->
        val matchResult = regex.matchEntire(line.trim())
        if (matchResult != null) {
            val minutes = matchResult.groupValues[1].toLongOrNull() ?: 0L
            val seconds = matchResult.groupValues[2].toLongOrNull() ?: 0L
            val centiseconds = matchResult.groupValues[3].toLongOrNull() ?: 0L

            // Convert to milliseconds
            // If centiseconds has 3 digits (milliseconds), use directly
            // If 2 digits (centiseconds), multiply by 10
            val millisPart = if (matchResult.groupValues[3].length == 3) centiseconds else centiseconds * 10
            val timeInMillis = (minutes * 60_000L + seconds * 1000L + millisPart - lrcOffsetMs).coerceAtLeast(0L)

            // Keep the rich sync content as-is (with <MM:SS.mm> word format)
            val content =
                shiftRichSyncWordTimestamps(
                    matchResult.groupValues[4]
                        .trimStart()
                        .replace(voiceMarkerRegex, "")
                        .trimStart(),
                    lrcOffsetMs,
                )

            if (content.isNotBlank()) {
                linesLyrics.add(
                    Lyrics.LyricsX.Line(
                        endTimeMs = "0",
                        startTimeMs = timeInMillis.toString(),
                        syllables = listOf(),
                        words = content,
                    ),
                )
            }
        } else {
            if (index < 3) { // Only log first 3 failed matches to avoid spam
                println("[parseRichSyncLyrics] Line $index failed to match: '${line.take(100)}'")
            }
        }
    }

    println("[parseRichSyncLyrics] Parsed ${linesLyrics.size} lines successfully")

    return Lyrics(
        lyrics =
            Lyrics.LyricsX(
                lines = linesLyrics,
                syncType = "RICH_SYNCED",
            ),
    )
}

/**
 * Parse TTML (Timed Text Markup Language) lyrics from BetterLyrics.
 * Supports both line-synced and word-by-word synced lyrics.
 *
 * TTML format: `<p begin="M:SS.mmm" end="M:SS.mmm">` contains `<span begin="..." end="...">word</span>`
 * If spans with timing exist → word-by-word (RICH_SYNCED)
 * If no spans → line-synced (LINE_SYNCED)
 */
fun parseTtmlLyrics(data: String): Lyrics {
    val linesLyrics = ArrayList<Lyrics.LyricsX.Line>()
    var hasWordTiming = false

    // Match each <p ...>...</p> element (use [\s\S] instead of . with DOT_MATCHES_ALL)
    val pRegex = Regex("""<p\s[^>]*begin="([^"]+)"[^>]*end="([^"]+)"[^>]*>([\s\S]*?)</p>""")
    // Match each <span ...>word</span> element
    val spanRegex = Regex("""<span\s[^>]*begin="([^"]+)"[^>]*end="([^"]+)"[^>]*>(.*?)</span>""")

    for (pMatch in pRegex.findAll(data)) {
        val lineBegin = parseTtmlTime(pMatch.groupValues[1])
        val lineEnd = parseTtmlTime(pMatch.groupValues[2])
        val innerContent = pMatch.groupValues[3]

        val spans = spanRegex.findAll(innerContent).toList()

        if (spans.isNotEmpty()) {
            hasWordTiming = true
            // Build word-by-word content with <MM:SS.mm> timing format for rich sync
            val wordParts = StringBuilder()
            for (span in spans) {
                val spanBegin = parseTtmlTime(span.groupValues[1])
                val word = span.groupValues[3].trim()
                if (word.isNotEmpty()) {
                    val beginFormatted = formatMsToLrc(spanBegin)
                    wordParts.append("<$beginFormatted>$word ")
                }
            }
            val words = wordParts.toString().trimEnd()
            if (words.isNotBlank()) {
                linesLyrics.add(
                    Lyrics.LyricsX.Line(
                        startTimeMs = lineBegin.toString(),
                        endTimeMs = lineEnd.toString(),
                        syllables = listOf(),
                        words = words,
                    ),
                )
            }
        } else {
            // No spans — extract plain text (strip any remaining tags)
            val plainText = innerContent.replace(Regex("<[^>]*>"), "").trim()
            if (plainText.isNotBlank()) {
                linesLyrics.add(
                    Lyrics.LyricsX.Line(
                        startTimeMs = lineBegin.toString(),
                        endTimeMs = lineEnd.toString(),
                        syllables = listOf(),
                        words = plainText,
                    ),
                )
            }
        }
    }

    return Lyrics(
        lyrics =
            Lyrics.LyricsX(
                lines = linesLyrics,
                syncType = if (hasWordTiming) "RICH_SYNCED" else "LINE_SYNCED",
            ),
    )
}

/**
 * Parse TTML time format to milliseconds.
 * Supports: "M:SS.mmm", "MM:SS.mmm", "H:MM:SS.mmm", "SS.mmm"
 */
private fun parseTtmlTime(time: String): Long {
    val parts = time.split(":")
    return when (parts.size) {
        3 -> {
            val hours = parts[0].toLongOrNull() ?: 0L
            val minutes = parts[1].toLongOrNull() ?: 0L
            val secParts = parts[2].split(".")
            val seconds = secParts[0].toLongOrNull() ?: 0L
            val millis = parseMillisPart(secParts.getOrNull(1))
            hours * 3_600_000L + minutes * 60_000L + seconds * 1000L + millis
        }
        2 -> {
            val minutes = parts[0].toLongOrNull() ?: 0L
            val secParts = parts[1].split(".")
            val seconds = secParts[0].toLongOrNull() ?: 0L
            val millis = parseMillisPart(secParts.getOrNull(1))
            minutes * 60_000L + seconds * 1000L + millis
        }
        else -> {
            val secParts = time.split(".")
            val seconds = secParts[0].toLongOrNull() ?: 0L
            val millis = parseMillisPart(secParts.getOrNull(1))
            seconds * 1000L + millis
        }
    }
}

private fun parseMillisPart(part: String?): Long {
    if (part.isNullOrEmpty()) return 0L
    val value = part.toLongOrNull() ?: return 0L
    return when (part.length) {
        1 -> value * 100
        2 -> value * 10
        3 -> value
        else -> value
    }
}

private fun formatMsToLrc(ms: Long): String {
    val minutes = ms / 60_000L
    val seconds = (ms % 60_000L) / 1000L
    val centis = (ms % 1000L) / 10L
    val m = if (minutes < 10) "0$minutes" else "$minutes"
    val s = if (seconds < 10) "0$seconds" else "$seconds"
    val c = if (centis < 10) "0$centis" else "$centis"
    return "$m:$s.$c"
}

fun parseUnsyncedLyrics(data: String): Lyrics {
    if (data.isBlank()) {
        return Lyrics(
            lyrics =
                Lyrics.LyricsX(
                    lines = emptyList(),
                    syncType = "UNSYNCED",
                ),
        )
    }
    val metadataTags = listOf("[ti:", "[ar:", "[al:", "[by:", "[offset:", "[re:", "[ve:", "[length:")
    val timestampOnlyRegex = Regex("""^\[\d{1,2}:\d{2}[.:]\d{2,3}\]$""")
    val linesLyrics = data.lines()
        .map { it.trim() }
        .filter { line ->
            line.isNotEmpty() &&
                metadataTags.none { tag -> line.startsWith(tag, ignoreCase = true) } &&
                !timestampOnlyRegex.matches(line)
        }
        .map { line ->
            Lyrics.LyricsX.Line(
                endTimeMs = "0",
                startTimeMs = "0",
                syllables = listOf(),
                words = decodeHtmlEntities(line),
            )
        }
    return Lyrics(
        lyrics =
            Lyrics.LyricsX(
                lines = linesLyrics,
                syncType = "UNSYNCED",
            ),
    )
}