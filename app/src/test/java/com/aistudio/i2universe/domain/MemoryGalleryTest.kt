package com.aistudio.i2universe.domain

import com.aistudio.i2universe.domain.PartnerUsername.IDRISS
import com.aistudio.i2universe.domain.PartnerUsername.IMANE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MemoryGalleryTest {
    private fun m(id: Long, date: String) = MemoryItem(id, IDRISS, "m$id", "", date, createdAt = "2026-01-01T00:00:00Z")

    @Test
    fun groupsByMonthNewestFirst() {
        val g = MemoryGallery.byMonth(listOf(m(1, "2026-11-20"), m(2, "2026-12-01"), m(3, "2026-12-03")))
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), g.map { it.first })
        assertEquals(listOf(3L, 2L), g.first().second.map { it.id })
    }

    @Test
    fun onThisDayOnlyMatchesEarlierYears() {
        val today = LocalDate.of(2026, 12, 3)
        val found = MemoryGallery.onThisDay(listOf(m(1, "2025-12-03"), m(2, "2026-12-03"), m(3, "2024-12-03"), m(4, "2025-12-04")), today)
        assertEquals(listOf(1L, 3L), found.map { it.id })
    }

    @Test
    fun partnerRitualHiddenUntilYouPost() {
        val sub = PhotoRitualSubmission("file:///x.jpg", "", "2026-12-03T10:00:00Z")
        val onlyPartner = PhotoRitualItem(1, "2026-12-03", "p", mapOf(IMANE to sub))
        assertFalse(MemoryGallery.canSeePartnerRitual(onlyPartner, IDRISS))
        assertTrue(MemoryGallery.canSeePartnerRitual(onlyPartner.copy(submissions = onlyPartner.submissions + (IDRISS to sub)), IDRISS))
        assertFalse(MemoryGallery.canSeePartnerRitual(null, IDRISS))
    }
}
