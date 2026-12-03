package com.aistudio.i2universe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Synthetic dates only; no real health data. */
class CycleEngineTest {

    private fun periodsFrom(first: LocalDate, gaps: List<Int>, periodDays: Long = 5): List<CyclePeriodLog> {
        var start = first
        val out = mutableListOf(CyclePeriodLog(1, start.toString(), start.plusDays(periodDays - 1).toString()))
        gaps.forEachIndexed { i, g ->
            start = start.plusDays(g.toLong())
            out += CyclePeriodLog(i + 2L, start.toString(), start.plusDays(periodDays - 1).toString())
        }
        return out
    }

    @Test
    fun noPeriods_meansNotEnoughData() {
        val ins = CycleEngine.computeInsights(emptyList(), LocalDate.of(2026, 1, 1))
        assertFalse(ins.hasEnoughData)
        assertNull(ins.estimatedNextPeriodStart)
    }

    @Test
    fun regularCycles_predictNextStartAndForecasts() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28, 28, 28))
        val lastStart = LocalDate.of(2026, 1, 1).plusDays(84)
        val ins = CycleEngine.computeInsights(periods, lastStart.plusDays(3))
        assertEquals(28, ins.averageCycleLength)
        assertEquals(5, ins.averagePeriodLength)
        assertFalse(ins.isIrregular)
        assertEquals(2, ins.uncertaintyDays)
        assertEquals(lastStart.plusDays(28).toString(), ins.estimatedNextPeriodStart)
        assertEquals(
            listOf(lastStart.plusDays(28), lastStart.plusDays(56), lastStart.plusDays(84)).map { it.toString() },
            ins.upcomingPeriodStarts
        )
        assertEquals(0, ins.daysLate)
        assertEquals("menstrual", ins.estimatedPhase)
    }

    @Test
    fun median_resistsOneUnusualCycle() {
        // Mean would be 31; the median stays at the usual 28.
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28, 28, 45, 28, 28))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2026, 6, 1))
        assertEquals(28, ins.averageCycleLength)
    }

    @Test
    fun onlyRecentCyclesCount() {
        // Three old 40-day cycles, then six recent 28-day cycles.
        val periods = periodsFrom(LocalDate.of(2025, 1, 1), listOf(40, 40, 40, 28, 28, 28, 28, 28, 28))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2025, 10, 20))
        assertEquals(28, ins.averageCycleLength)
    }

    @Test
    fun widelyVaryingCycles_areIrregularWithWiderWindow() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(25, 35))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2026, 2, 28))
        assertTrue(ins.isIrregular)
        assertEquals(5, ins.uncertaintyDays)
    }

    @Test
    fun pastEstimatedStart_isReportedAsLate() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28, 28))
        val nextStart = LocalDate.of(2026, 1, 1).plusDays(56 + 28)
        val ins = CycleEngine.computeInsights(periods, nextStart.plusDays(3))
        assertEquals(3, ins.daysLate)
        assertEquals("late", ins.estimatedPhase)
    }

    @Test
    fun fertileWindow_isFiveDaysBeforeToOneDayAfterOvulation() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2026, 2, 2))
        val nextStart = LocalDate.of(2026, 1, 29).plusDays(28)
        val ovulation = nextStart.minusDays(14)
        assertEquals(ovulation.toString(), ins.estimatedOvulationDate)
        assertEquals(ovulation.minusDays(5).toString(), ins.fertileWindowStart)
        assertEquals(ovulation.plusDays(1).toString(), ins.fertileWindowEnd)
    }

    @Test
    fun partnerSeesNothing_withoutConsent() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2026, 2, 2))
        val view = CycleEngine.filterForPartner(ins, emptyList(), ConsentSettings())
        assertFalse(view.sharedAny)
        assertNull(view.estimatedPhase)
        assertNull(view.estimatedNextPeriodStart)
    }

    @Test
    fun partnerSeesConsentedFields_onlyWhenNotLate() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28))
        val consent = ConsentSettings(cyclePhase = true, cycleNextPeriod = true)

        val onTime = CycleEngine.computeInsights(periods, LocalDate.of(2026, 2, 2))
        val shared = CycleEngine.filterForPartner(onTime, emptyList(), consent)
        assertEquals(onTime.estimatedPhase, shared.estimatedPhase)
        assertEquals(onTime.estimatedNextPeriodStart, shared.estimatedNextPeriodStart)

        // Lateness is never shared, even with phase and date consent.
        val late = CycleEngine.computeInsights(periods, LocalDate.of(2026, 3, 5))
        assertTrue(late.daysLate > 0)
        val hidden = CycleEngine.filterForPartner(late, emptyList(), consent)
        assertNull(hidden.estimatedPhase)
        assertNull(hidden.estimatedNextPeriodStart)
    }

    @Test
    fun partnerSymptoms_requireSymptomConsent() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2026, 2, 2))
        val log = CycleWellnessLog(9, "2026-02-02", symptoms = listOf("cramps", "custom:dizzy"))
        val without = CycleEngine.filterForPartner(ins, listOf(log), ConsentSettings(cyclePhase = true))
        assertNull(without.sharedSymptoms)
        val with = CycleEngine.filterForPartner(ins, listOf(log), ConsentSettings(cycleSymptoms = true))
        assertEquals(listOf("cramps", "custom:dizzy"), with.sharedSymptoms)
        assertEquals("dizzy", CycleEngine.symptomLabel("custom:dizzy"))
        assertEquals("Cramps", CycleEngine.symptomLabel("cramps"))
    }

    @Test
    fun calendar_marksLoggedDaysAndKeepsEstimatesSeparate() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28))
        val ins = CycleEngine.computeInsights(periods, LocalDate.of(2026, 2, 2))
        val jan = CycleEngine.computeMonthlyCalendar(YearMonth.of(2026, 1), periods, emptyList(), ins)
        assertTrue((1..5).all { jan[it - 1].isPeriod })
        assertFalse(jan[5].isPeriod)
        assertTrue(jan.none { it.isPeriod && it.isPredictedPeriod })
        val feb = CycleEngine.computeMonthlyCalendar(YearMonth.of(2026, 2), periods, emptyList(), ins)
        assertTrue(feb.any { it.isPredictedPeriod })
    }

    @Test
    fun recentCycleLengths_oldestFirstAndCapped() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(30, 27, 70, 29))
        // 70 is not a plausible cycle (a missed log), so it is left out.
        assertEquals(listOf(30, 27, 29), CycleEngine.recentCycleLengths(periods))
        assertEquals(listOf(29), CycleEngine.recentCycleLengths(periods, max = 1))
    }

    @Test
    fun phaseLayout_placesPeriodFertileWindowAndOvulation() {
        val periods = periodsFrom(LocalDate.of(2026, 1, 1), listOf(28, 28))
        val layout = CycleEngine.phaseLayout(CycleEngine.computeInsights(periods, LocalDate.of(2026, 3, 1)))
        assertEquals(28, layout.cycleLength)
        assertEquals(1..5, layout.period)
        assertEquals(14, layout.ovulationDay)
        assertEquals(9..15, layout.fertile)
    }

    @Test
    fun median_handlesEvenCounts() {
        assertEquals(29, CycleEngine.median(listOf(28, 30)))
        assertEquals(28, CycleEngine.median(listOf(30, 28, 26)))
    }
}
