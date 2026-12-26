package com.lyricstage.tv.service

import com.lyricstage.tv.model.LyricLine
import com.lyricstage.tv.model.LyricWord
import com.lyricstage.tv.model.RawLyricsResponse
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object LyricParser {
    private val yrcLineRegex = Regex("^\\[(\\d+),(\\d+)](.*)$")
    private val yrcWordRegex = Regex("\\((\\d+),(\\d+),\\d+\\)([^(]*)")
    private val lrcTimeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val creditRegex = Regex(
        "^(作词|作曲|编曲|制作人|混音|母带|录音|吉他|贝斯|鼓|和声|词|曲|Produced by|Written by|Lyrics by)\\s*[:：]",
        RegexOption.IGNORE_CASE
    )

    fun parse(raw: RawLyricsResponse): List<LyricLine> {
        val transMap = parseLrcMap(raw.ytlrc.ifBlank { raw.tlyric })

        if (raw.yrc.isNotBlank()) {
            val yrcLines = parseYrc(raw.yrc)
            if (yrcLines.isNotEmpty()) {
                return attachTranslations(yrcLines, transMap)
            }
        }

        val lrcLines = parseLrc(raw.lrc)
        return attachTranslations(lrcLines, transMap)
    }

    private fun parseYrc(yrc: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        for (rawLine in yrc.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("{")) continue

            val match = yrcLineRegex.matchEntire(trimmed) ?: continue
            val startMs = match.groupValues[1].toLongOrNull() ?: continue
            val durationMs = match.groupValues[2].toLongOrNull() ?: 400L
            val body = match.groupValues[3]

            val words = mutableListOf<LyricWord>()
            for (wm in yrcWordRegex.findAll(body)) {
                val wStart = wm.groupValues[1].toLongOrNull() ?: continue
                val wDur = wm.groupValues[2].toLongOrNull() ?: 0L
                val wText = wm.groupValues[3]
                if (wText.isNotEmpty()) {
                    words.add(LyricWord(wStart, wDur, wText))
                }
            }

            val fullText = words.joinToString("") { it.text }.trim()
            if (fullText.isEmpty() || creditRegex.containsMatchIn(fullText)) continue

            lines.add(
                LyricLine(
                    id = "yrc-$startMs-${lines.size}",
                    startMs = startMs,
                    endMs = startMs + max(durationMs, 400L),
                    text = fullText,
                    words = words
                )
            )
        }
        return lines.sortedBy { it.startMs }
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val entries = mutableListOf<Pair<Long, String>>()
        for (rawLine in lrc.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("{")) continue

            val timestamps = mutableListOf<Long>()
            for (m in lrcTimeRegex.findAll(trimmed)) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val msStr = m.groupValues[3].ifEmpty { "0" }.padEnd(3, '0').take(3)
                val ms = msStr.toLongOrNull() ?: 0L
                timestamps.add(min * 60_000L + sec * 1_000L + ms)
            }

            val text = trimmed.replace(lrcTimeRegex, "").trim()
            if (text.isEmpty() || creditRegex.containsMatchIn(text)) continue

            for (startMs in timestamps) {
                entries.add(startMs to text)
            }
        }

        entries.sortBy { it.first }
        return entries.mapIndexed { idx, (startMs, text) ->
            val nextStart = entries.getOrNull(idx + 1)?.first
            val endMs = if (nextStart != null) min(nextStart, startMs + 8_000L) else startMs + 5_000L
            LyricLine(
                id = "lrc-$startMs-$idx",
                startMs = startMs,
                endMs = endMs,
                text = text
            )
        }
    }

    private fun parseLrcMap(lrc: String): List<Pair<Long, String>> {
        if (lrc.isBlank()) return emptyList()
        return parseLrc(lrc).map { it.startMs to it.text }
    }

    private fun attachTranslations(
        lines: List<LyricLine>,
        transList: List<Pair<Long, String>>
    ): List<LyricLine> {
        if (transList.isEmpty()) return lines
        return lines.map { line ->
            var bestText: String? = null
            var bestDiff = 650L
            for ((tStart, tText) in transList) {
                val diff = abs(tStart - line.startMs)
                if (diff < bestDiff) {
                    bestDiff = diff
                    bestText = tText
                }
            }
            if (bestText != null) line.copy(translation = bestText) else line
        }
    }

    fun formatTime(ms: Long): String {
        val totalSec = max(0L, ms / 1000L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        return "$m:${s.toString().padStart(2, '0')}"
    }
}
