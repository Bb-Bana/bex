package com.example.media

import com.example.data.model.SubtitleCue

object SubtitleParser {
    private val timeRegex = Regex("""(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{3})""")

    fun parse(content: String): List<SubtitleCue> {
        val cleaned = content
            .replace("\\uFEFF", "")
            .replace("\\r\\n", "\\n")
            .replace("\\r", "\\n")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val blocks = cleaned.split(Regex("\\n{2,}"))
        val cues = mutableListOf<SubtitleCue>()
        var idx = 1

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty() || lines.first().startsWith("WEBVTT", ignoreCase = true) ||
                lines.first().startsWith("NOTE", ignoreCase = true)
            ) {
                continue
            }

            val timeLineIndex = lines.indexOfFirst { it.contains("-->") }
            if (timeLineIndex == -1) continue

            val timeLine = lines[timeLineIndex]
            val matches = timeRegex.findAll(timeLine).toList()
            if (matches.size < 2) continue

            val startMs = matchToMs(matches[0])
            val endMs = matchToMs(matches[1])
            val textLines = lines.drop(timeLineIndex + 1)
                .joinToString("\\n")
                .replace(Regex("<[^>]*>"), "") // strip basic HTML formatting tags
                .trim()

            if (textLines.isNotEmpty() && endMs > startMs) {
                cues.add(SubtitleCue(index = idx++, startMs = startMs, endMs = endMs, text = textLines))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun findActiveCue(cues: List<SubtitleCue>, positionMs: Long): String? {
        if (cues.isEmpty()) return null
        return cues.firstOrNull { positionMs in it.startMs..it.endMs }?.text
    }

    private fun matchToMs(match: MatchResult): Long {
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val mins = match.groupValues[2].toLongOrNull() ?: 0L
        val secs = match.groupValues[3].toLongOrNull() ?: 0L
        val ms = match.groupValues[4].toLongOrNull() ?: 0L
        return hours * 3_600_000L + mins * 60_000L + secs * 1_000L + ms
    }
}
