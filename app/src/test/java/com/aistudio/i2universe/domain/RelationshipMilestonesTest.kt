package com.aistudio.i2universe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RelationshipMilestonesTest {
    private val start = LocalDate.of(2026, 1, 1)

    @Test
    fun countsDaysAndRejectsFutureStart() {
        assertEquals(0L, RelationshipMilestones.daysTogether(start, start))
        assertEquals(336L, RelationshipMilestones.daysTogether(start, LocalDate.of(2026, 12, 3)))
        assertNull(RelationshipMilestones.daysTogether(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 3)))
        assertNull(RelationshipMilestones.daysTogether(null, start))
    }

    @Test
    fun nextMilestoneIsTheNearestDayMarkOrAnniversary() {
        val atDay90 = RelationshipMilestones.nextMilestone(start, start.plusDays(90))!!
        assertEquals("100 days", atDay90.label)
        assertEquals(10L, atDay90.daysUntil)

        // Day 336: the 1st anniversary (day 365) beats 500 days.
        val atDay336 = RelationshipMilestones.nextMilestone(start, LocalDate.of(2026, 12, 3))!!
        assertEquals("1st anniversary", atDay336.label)
        assertEquals(LocalDate.of(2027, 1, 1), atDay336.date)
    }

    @Test
    fun milestoneFallingTodayHasZeroDaysLeft() {
        val today = start.plusDays(200)
        val m = RelationshipMilestones.nextMilestone(start, today)!!
        assertEquals("200 days", m.label)
        assertEquals(0L, m.daysUntil)
    }

    @Test
    fun greetingsAndOrdinals() {
        assertEquals("Good morning", RelationshipMilestones.greeting(8))
        assertEquals("Good evening", RelationshipMilestones.greeting(20))
        assertEquals("Good night", RelationshipMilestones.greeting(2))
        assertEquals("2nd", RelationshipMilestones.ordinal(2))
        assertEquals("11th", RelationshipMilestones.ordinal(11))
        assertEquals("23rd", RelationshipMilestones.ordinal(23))
    }
}
