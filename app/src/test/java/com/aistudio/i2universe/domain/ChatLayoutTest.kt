package com.aistudio.i2universe.domain

import com.aistudio.i2universe.domain.PartnerUsername.IDRISS
import com.aistudio.i2universe.domain.PartnerUsername.IMANE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

class ChatLayoutTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 3)

    private fun msg(id: Long, who: PartnerUsername, at: String, kind: String = "text", body: String = "m$id") =
        ChatMessage(id = id, senderUsername = who, kind = kind, body = body, createdAt = at)

    @Test
    fun groupsConsecutiveMessagesWithinThreeMinutes() {
        val m = listOf(
            msg(1, IDRISS, "2026-12-03T10:00:00Z"),
            msg(2, IDRISS, "2026-12-03T10:02:00Z"),
            msg(3, IDRISS, "2026-12-03T10:10:00Z"),
            msg(4, IMANE, "2026-12-03T10:10:30Z")
        )
        val rows = ChatLayout.rows(m, zone, today, Locale.ENGLISH).filterIsInstance<ChatLayout.Row.Message>()
        assertEquals(listOf(true, false, true, true), rows.map { it.first })
        assertEquals(listOf(false, true, true, true), rows.map { it.last })
    }

    @Test
    fun insertsDateHeadersWhenTheDayChanges() {
        val m = listOf(
            msg(1, IDRISS, "2026-12-01T09:00:00Z"),
            msg(2, IMANE, "2026-12-02T09:00:00Z"),
            msg(3, IMANE, "2026-12-03T09:00:00Z")
        )
        val headers = ChatLayout.rows(m, zone, today, Locale.ENGLISH).filterIsInstance<ChatLayout.Row.DateHeader>().map { it.label }
        assertEquals(listOf("Tuesday", "Yesterday", "Today"), headers)
    }

    @Test
    fun olderDatesShowDayAndMonth() {
        assertEquals("14 February", ChatLayout.dayLabel(LocalDate.of(2026, 2, 14), today, Locale.ENGLISH))
        assertEquals("31 December 2025", ChatLayout.dayLabel(LocalDate.of(2025, 12, 31), today, Locale.ENGLISH))
    }

    @Test
    fun differentDaysNeverGroup() {
        val a = msg(1, IDRISS, "2026-12-02T23:59:00Z")
        val b = msg(2, IDRISS, "2026-12-03T00:00:30Z")
        assertFalse(ChatLayout.sameGroup(a, b, zone))
        assertTrue(ChatLayout.sameGroup(a, a.copy(id = 3, createdAt = "2026-12-02T23:59:40Z"), zone))
    }

    @Test
    fun previewsDescribeMediaAndUnsentMessages() {
        assertEquals("📷 Photo", ChatLayout.preview(msg(1, IDRISS, "2026-12-03T10:00:00Z", kind = "image")))
        assertEquals("Message unsent", ChatLayout.preview(msg(2, IDRISS, "2026-12-03T10:00:00Z").copy(deletedForEveryone = true)))
        assertEquals("1:05", ChatLayout.formatDuration(65))
    }
}
