package com.aistudio.i2universe.domain

import com.aistudio.i2universe.domain.PartnerUsername.IMANE
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneOffset

class JournalTimelineTest {
    private fun j(id: Long, at: String, title: String = "t$id", body: String = "b$id", deleted: Boolean = false) =
        JournalEntry(id = id, authorUsername = IMANE, title = title, body = body, deleted = deleted, createdAt = at)

    @Test
    fun groupsByMonthNewestFirstAndSkipsDeleted() {
        val entries = listOf(
            j(1, "2026-11-02T10:00:00Z"),
            j(2, "2026-12-01T10:00:00Z"),
            j(3, "2026-12-03T10:00:00Z"),
            j(4, "2026-12-02T10:00:00Z", deleted = true)
        )
        val g = JournalTimeline.group(entries, zone = ZoneOffset.UTC)
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), g.map { it.first })
        assertEquals(listOf(3L, 2L), g.first().second.map { it.id })
    }

    @Test
    fun searchMatchesTitleAndBodyIgnoringCase() {
        val entries = listOf(j(1, "2026-12-01T10:00:00Z", title = "Beach day"), j(2, "2026-12-02T10:00:00Z", body = "we watched the SUNSET"))
        assertEquals(listOf(1L), JournalTimeline.group(entries, "beach", ZoneOffset.UTC).flatMap { it.second }.map { it.id })
        assertEquals(listOf(2L), JournalTimeline.group(entries, "sunset", ZoneOffset.UTC).flatMap { it.second }.map { it.id })
    }

    @Test
    fun partnerSeesScheduledEntryOnlyFromItsUnlockDate() {
        val e = j(1, "2026-12-01T10:00:00Z").copy(visibility = "scheduled", unlockDate = "2026-12-10")
        val priv = j(2, "2026-12-01T10:00:00Z").copy(visibility = "private")
        val idriss = PartnerUsername.IDRISS
        assertEquals(emptyList<Long>(), PrivacyGuard.filterJournalsForViewer(listOf(e, priv), idriss, "2026-12-09").map { it.id })
        assertEquals(listOf(1L), PrivacyGuard.filterJournalsForViewer(listOf(e, priv), idriss, "2026-12-10").map { it.id })
        // The author always sees both.
        assertEquals(listOf(1L, 2L), PrivacyGuard.filterJournalsForViewer(listOf(e, priv), IMANE, "2026-12-09").map { it.id })
    }

    @Test
    fun moodEmojiFallsBack() {
        assertEquals("🙏", JournalTimeline.moodEmoji("grateful"))
        assertEquals("📝", JournalTimeline.moodEmoji("unknown"))
    }
}
