package com.aistudio.i2universe.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Days-together counting and the next celebration (day marks and yearly anniversaries). */
object RelationshipMilestones {

    data class Milestone(val label: String, val emoji: String, val date: LocalDate, val daysUntil: Long)

    private val dayMarks = listOf(100L, 200L, 300L, 500L, 1000L, 1500L, 2000L, 2500L, 3000L, 4000L, 5000L)

    /** Days since the relationship started (0 on the first day). Null for a future or missing start. */
    fun daysTogether(start: LocalDate?, today: LocalDate): Long? {
        if (start == null || start.isAfter(today)) return null
        return ChronoUnit.DAYS.between(start, today)
    }

    /** The nearest upcoming celebration, including one that falls today. */
    fun nextMilestone(start: LocalDate?, today: LocalDate): Milestone? {
        if (start == null || start.isAfter(today)) return null
        val candidates = mutableListOf<Milestone>()
        dayMarks.forEach { mark ->
            val date = start.plusDays(mark)
            if (!date.isBefore(today)) candidates += Milestone("$mark days", "🎉", date, ChronoUnit.DAYS.between(today, date))
        }
        var years = 1L
        while (true) {
            val date = start.plusYears(years)
            if (!date.isBefore(today)) {
                val label = if (years == 1L) "1st anniversary" else "${ordinal(years)} anniversary"
                candidates += Milestone(label, "💍", date, ChronoUnit.DAYS.between(today, date))
                break
            }
            years++
        }
        return candidates.minByOrNull { it.daysUntil }
    }

    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..22 -> "Good evening"
        else -> "Good night"
    }

    fun ordinal(n: Long): String {
        val suffix = if (n % 100 in 11..13) "th" else when (n % 10) {
            1L -> "st"
            2L -> "nd"
            3L -> "rd"
            else -> "th"
        }
        return "$n$suffix"
    }

    /** Emoji and label for the mood keys used by the presence picker. */
    val moodDisplay = mapOf(
        "happy" to ("😊" to "Happy"),
        "calm" to ("🌿" to "Calm"),
        "tired" to ("😴" to "Tired"),
        "missed" to ("🥺" to "Missing you"),
        "focused" to ("💻" to "Focused"),
        "grateful" to ("🤲" to "Grateful")
    )
}
