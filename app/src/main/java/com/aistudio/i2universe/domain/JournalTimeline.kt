package com.aistudio.i2universe.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Day One-style journal timeline: newest first, grouped by month, with simple search. */
object JournalTimeline {

    val moods = listOf(
        "warm" to "🥰",
        "happy" to "😊",
        "grateful" to "🙏",
        "calm" to "🌿",
        "excited" to "✨",
        "tired" to "😴",
        "sad" to "😢"
    )

    fun moodEmoji(tag: String): String = moods.firstOrNull { it.first == tag }?.second ?: "📝"

    fun dateOf(entry: JournalEntry, zone: ZoneId = ZoneId.systemDefault()): LocalDate? =
        runCatching { Instant.parse(entry.createdAt).atZone(zone).toLocalDate() }.getOrNull()

    fun matches(entry: JournalEntry, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return entry.title.contains(q, ignoreCase = true) || entry.body.contains(q, ignoreCase = true) ||
            entry.tags.any { it.contains(q, ignoreCase = true) }
    }

    /** Entries newest first, grouped by month (newest month first). */
    fun group(entries: List<JournalEntry>, query: String = "", zone: ZoneId = ZoneId.systemDefault()): List<Pair<YearMonth, List<JournalEntry>>> =
        entries.filter { !it.deleted && matches(it, query) }
            .sortedByDescending { it.createdAt }
            .groupBy { e -> dateOf(e, zone)?.let { YearMonth.from(it) } ?: YearMonth.of(1970, 1) }
            .toList()
            .sortedByDescending { it.first }
}
