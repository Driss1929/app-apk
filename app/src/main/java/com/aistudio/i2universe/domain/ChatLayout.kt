package com.aistudio.i2universe.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Turns the message list into chat rows the way iMessage and Telegram show them:
 * a date header when the day changes, and messages grouped while the same person
 * keeps writing within a few minutes (only the last bubble of a group gets a tail).
 */
object ChatLayout {
    private val GROUP_WINDOW: Duration = Duration.ofMinutes(3)

    sealed class Row {
        abstract val key: String

        data class DateHeader(val label: String, override val key: String) : Row()

        data class Message(val msg: ChatMessage, val first: Boolean, val last: Boolean) : Row() {
            override val key: String get() = "m${msg.id}"
        }
    }

    private fun instantOf(msg: ChatMessage): Instant? = runCatching { Instant.parse(msg.createdAt) }.getOrNull()

    fun rows(
        messages: List<ChatMessage>,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone),
        locale: Locale = Locale.getDefault()
    ): List<Row> {
        val out = mutableListOf<Row>()
        var lastDay: LocalDate? = null
        messages.forEachIndexed { i, msg ->
            val t = instantOf(msg)
            val day = t?.atZone(zone)?.toLocalDate()
            if (day != null && day != lastDay) {
                out += Row.DateHeader(dayLabel(day, today, locale), "d$day")
                lastDay = day
            }
            val prev = messages.getOrNull(i - 1)
            val next = messages.getOrNull(i + 1)
            out += Row.Message(
                msg = msg,
                first = prev == null || !sameGroup(prev, msg, zone),
                last = next == null || !sameGroup(msg, next, zone)
            )
        }
        return out
    }

    /** Same sender, same day, and written within a few minutes of each other. */
    fun sameGroup(a: ChatMessage, b: ChatMessage, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (a.senderUsername != b.senderUsername) return false
        val ta = instantOf(a) ?: return false
        val tb = instantOf(b) ?: return false
        if (ta.atZone(zone).toLocalDate() != tb.atZone(zone).toLocalDate()) return false
        return Duration.between(ta, tb).abs() <= GROUP_WINDOW
    }

    fun dayLabel(day: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when {
        day == today -> "Today"
        day == today.minusDays(1) -> "Yesterday"
        !day.isBefore(today.minusDays(6)) && !day.isAfter(today) -> day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        day.year == today.year -> day.format(DateTimeFormatter.ofPattern("d MMMM", locale))
        else -> day.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
    }

    fun timeLabel(msg: ChatMessage, zone: ZoneId = ZoneId.systemDefault()): String =
        instantOf(msg)?.atZone(zone)?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: ""

    /** One-line summary used for reply previews. */
    fun preview(msg: ChatMessage): String = when {
        msg.deletedForEveryone -> "Message unsent"
        msg.kind == "image" -> "📷 Photo"
        msg.kind == "video" -> "🎬 Video"
        msg.kind == "voice" -> "🎤 Voice message"
        msg.poll != null -> "📊 ${msg.poll.question}"
        else -> msg.body.replace('\n', ' ').take(80)
    }

    fun formatDuration(seconds: Int?): String {
        val s = (seconds ?: 0).coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }
}
