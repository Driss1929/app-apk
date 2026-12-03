package com.aistudio.i2universe.domain

import java.time.LocalDate

/** What one partner may see of the shared calendar, and how to group it into an agenda. */
object CalendarAgenda {

    /** An event as the viewer is allowed to see it. */
    data class Visible(val event: CalendarEventItem, val title: String, val masked: Boolean, val date: LocalDate?)

    val categories = listOf(
        "date" to "Date night",
        "anniversary" to "Anniversary",
        "trip" to "Trip",
        "work" to "Work",
        "study" to "Study",
        "other" to "Other"
    )

    fun categoryLabel(key: String): String = categories.firstOrNull { it.first == key }?.second ?: "Other"

    /**
     * Your own events are always shown in full. Your partner's private events are hidden,
     * and their "busy only" events show as "Busy" with no details.
     */
    fun visibleTo(events: List<CalendarEventItem>, viewer: PartnerUsername): List<Visible> =
        events.mapNotNull { e ->
            val mine = e.ownerUsername == viewer
            when {
                !mine && e.privacy == "private" -> null
                !mine && e.privacy == "busy_only" -> Visible(e, "Busy", true, parse(e.dateKey))
                else -> Visible(e, e.title, false, parse(e.dateKey))
            }
        }.sortedWith(compareBy({ it.date ?: LocalDate.MAX }, { it.event.timeStr }))

    fun on(visible: List<Visible>, day: LocalDate): List<Visible> = visible.filter { it.date == day }

    /** Events after [from] within [days], grouped by date in order. */
    fun upcoming(visible: List<Visible>, from: LocalDate, days: Long = 14): List<Pair<LocalDate, List<Visible>>> =
        visible.filter { v -> v.date != null && v.date.isAfter(from) && !v.date.isAfter(from.plusDays(days)) }
            .groupBy { it.date!! }
            .toSortedMap()
            .map { it.key to it.value }

    private fun parse(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()
}
