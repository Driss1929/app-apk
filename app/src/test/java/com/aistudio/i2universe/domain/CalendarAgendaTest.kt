package com.aistudio.i2universe.domain

import com.aistudio.i2universe.domain.PartnerUsername.IDRISS
import com.aistudio.i2universe.domain.PartnerUsername.IMANE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarAgendaTest {
    private fun ev(id: Long, owner: PartnerUsername, date: String, privacy: String, time: String = "19:00") =
        CalendarEventItem(id, owner, "Event $id", date, time, privacy = privacy, createdAt = "2026-12-01T00:00:00Z")

    @Test
    fun partnersPrivateEventsAreHiddenAndBusyIsMasked() {
        val events = listOf(
            ev(1, IMANE, "2026-12-05", "private"),
            ev(2, IMANE, "2026-12-05", "busy_only"),
            ev(3, IMANE, "2026-12-05", "shared"),
            ev(4, IDRISS, "2026-12-05", "private")
        )
        val seen = CalendarAgenda.visibleTo(events, IDRISS)
        assertEquals(listOf(2L, 3L, 4L), seen.map { it.event.id }.sorted())
        val busy = seen.first { it.event.id == 2L }
        assertTrue(busy.masked)
        assertEquals("Busy", busy.title)
        // Your own private event is shown in full.
        assertEquals("Event 4", seen.first { it.event.id == 4L }.title)
    }

    @Test
    fun sortedByDateThenTime() {
        val events = listOf(
            ev(1, IDRISS, "2026-12-06", "shared", "09:00"),
            ev(2, IDRISS, "2026-12-05", "shared", "20:00"),
            ev(3, IDRISS, "2026-12-05", "shared", "08:00")
        )
        assertEquals(listOf(3L, 2L, 1L), CalendarAgenda.visibleTo(events, IDRISS).map { it.event.id })
    }

    @Test
    fun upcomingGroupsTheNextTwoWeeks() {
        val today = LocalDate.of(2026, 12, 3)
        val events = listOf(
            ev(1, IDRISS, "2026-12-03", "shared"),
            ev(2, IDRISS, "2026-12-04", "shared"),
            ev(3, IMANE, "2026-12-04", "shared"),
            ev(4, IDRISS, "2026-12-30", "shared")
        )
        val groups = CalendarAgenda.upcoming(CalendarAgenda.visibleTo(events, IDRISS), today)
        assertEquals(listOf(LocalDate.of(2026, 12, 4)), groups.map { it.first })
        assertEquals(2, groups.first().second.size)
    }
}
