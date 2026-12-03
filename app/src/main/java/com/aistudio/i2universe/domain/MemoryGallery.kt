package com.aistudio.i2universe.domain

import java.time.LocalDate
import java.time.YearMonth

/** Google Photos-style grouping for the memory wall. */
object MemoryGallery {

    private fun dateOf(m: MemoryItem): LocalDate? = runCatching { LocalDate.parse(m.dateKey) }.getOrNull()

    /** Newest month first; within a month, newest memory first. */
    fun byMonth(memories: List<MemoryItem>): List<Pair<YearMonth, List<MemoryItem>>> =
        memories.groupBy { m -> dateOf(m)?.let { YearMonth.from(it) } ?: YearMonth.of(1970, 1) }
            .toList()
            .sortedByDescending { it.first }
            .map { (ym, list) -> ym to list.sortedByDescending { it.dateKey } }

    /** Memories from this calendar day in earlier years. */
    fun onThisDay(memories: List<MemoryItem>, today: LocalDate): List<MemoryItem> =
        memories.filter { m ->
            val d = dateOf(m) ?: return@filter false
            d.year < today.year && d.monthValue == today.monthValue && d.dayOfMonth == today.dayOfMonth
        }.sortedByDescending { it.dateKey }

    /** Your partner's ritual photo stays hidden until you've posted your own. */
    fun canSeePartnerRitual(ritual: PhotoRitualItem?, viewer: PartnerUsername): Boolean =
        ritual?.submissions?.containsKey(viewer) == true
}
