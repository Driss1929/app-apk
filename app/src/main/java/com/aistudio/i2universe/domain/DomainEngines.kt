package com.aistudio.i2universe.domain

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.*

// ==================== JOURNEY & PROGRESSIVE UNLOCKING ====================

object JourneyLogic {
    const val TOTAL_CHAPTERS = 50

    fun evaluateChapterTransition(
        chapterNumber: Int,
        totalRequiredCount: Int,
        idrissAnsweredCount: Int,
        imaneAnsweredCount: Int,
        previous: ChapterProgress
    ): Pair<ChapterProgress, Boolean> {
        val idrissDone = previous.idrissCompleted || (totalRequiredCount > 0 && idrissAnsweredCount >= totalRequiredCount)
        val imaneDone = previous.imaneCompleted || (totalRequiredCount > 0 && imaneAnsweredCount >= totalRequiredCount)
        val bothDone = idrissDone && imaneDone
        val becameBothDone = bothDone && !previous.resultsUnlocked

        val next = previous.copy(
            idrissCompleted = idrissDone,
            imaneCompleted = imaneDone,
            resultsUnlocked = previous.resultsUnlocked || bothDone
        )
        val unlockNext = becameBothDone && chapterNumber < TOTAL_CHAPTERS
        return next to unlockNext
    }
}

// ==================== DETERMINISTIC SCORING ENGINE ====================

data class QuestionComparisonItem(
    val question: QuestionSeed,
    val idrissAnswer: AnswerPayload?,
    val imaneAnswer: AnswerPayload?,
    val idrissSkipped: Boolean,
    val imaneSkipped: Boolean,
    val idrissPrediction: AnswerPayload?,
    val imanePrediction: AnswerPayload?,
    val idrissPredictionCorrect: Boolean?,
    val imanePredictionCorrect: Boolean?,
    val similarityScore: Int?,
    val isGradable: Boolean
)

data class ChapterReport(
    val chapterNumber: Int,
    val similarityPercentage: Int,
    val gradableCount: Int,
    val matchingCount: Int,
    val differentCount: Int,
    val openEndedCount: Int,
    val skippedCount: Int,
    val idrissPredictionAccuracy: Int?,
    val imanePredictionAccuracy: Int?,
    val overallPredictionAccuracy: Int?,
    val allItems: List<QuestionComparisonItem>,
    val complementaryTraits: List<String>,
    val suggestedTopics: List<String>
)

data class DimensionScore(
    val dimension: String,
    val label: String,
    val score: Int,
    val answeredCount: Int
)

data class FinalRelationshipReport(
    val overallSimilarityScore: Int,
    val dimensions: List<DimensionScore>,
    val howWellIdrissKnowsImane: Int,
    val howWellImaneKnowsIdriss: Int,
    val topCommonalities: List<QuestionComparisonItem>,
    val topDifferences: List<QuestionComparisonItem>,
    val disclaimer: String
)

object ScoringEngine {
    private val gradableFormats = setOf(
        "whos_more_likely", "predict_partner", "this_or_that", "multiple_choice",
        "true_false", "multi_select", "ranking", "rating_scale", "scenario", "emoji_reaction"
    )

    private val dimensionLabels = mapOf(
        "personality" to "Personality",
        "communication" to "Communication",
        "emotional" to "Emotional Bond",
        "lifestyle" to "Lifestyle",
        "financial" to "Financial Habits",
        "future" to "Future Vision",
        "values" to "Shared Values",
        "humor" to "Shared Humor"
    )

    private fun norm(s: String?): String = s?.trim()?.lowercase() ?: ""

    fun scoreQuestionSimilarity(format: String, a: AnswerPayload?, b: AnswerPayload?): Int? {
        if (format !in gradableFormats || a == null || b == null) return null

        if (format == "rating_scale") {
            val nA = a.numberValue ?: a.singleValue?.toIntOrNull() ?: return null
            val nB = b.numberValue ?: b.singleValue?.toIntOrNull() ?: return null
            val diff = abs(nA - nB).toDouble()
            return (max(0.0, 1.0 - diff / 9.0) * 100.0).roundToInt()
        }

        if (format == "multi_select") {
            val setA = a.listValue.orEmpty().map { norm(it) }.filter { it.isNotEmpty() }.toSet()
            val setB = b.listValue.orEmpty().map { norm(it) }.filter { it.isNotEmpty() }.toSet()
            if (setA.isEmpty() || setB.isEmpty()) return null
            val inter = setA.intersect(setB).size
            val union = setA.union(setB).size
            return if (union == 0) 0 else ((inter.toDouble() / union) * 100.0).roundToInt()
        }

        if (format == "ranking") {
            val arrA = a.listValue.orEmpty().map { norm(it) }
            val arrB = b.listValue.orEmpty().map { norm(it) }
            val len = min(arrA.size, arrB.size)
            if (len == 0) return null
            var exact = 0.0
            var close = 0.0
            for (i in 0 until len) {
                if (arrA[i] == arrB[i]) {
                    exact += 1.0
                } else {
                    val idxB = arrB.indexOf(arrA[i])
                    if (idxB != -1 && abs(idxB - i) == 1) close += 1.0
                }
            }
            return (((exact + close * 0.5) / len) * 100.0).roundToInt()
        }

        val vA = norm(a.singleValue ?: a.textValue)
        val vB = norm(b.singleValue ?: b.textValue)
        if (vA.isEmpty() || vB.isEmpty()) return null
        return if (vA == vB) 100 else 0
    }

    fun isPredictionAccurate(predicted: AnswerPayload?, actual: AnswerPayload?): Boolean? {
        if (predicted == null || actual == null) return null
        val p = norm(predicted.singleValue ?: predicted.textValue)
        val a = norm(actual.singleValue ?: actual.textValue)
        if (p.isEmpty() || a.isEmpty()) return null
        return p == a
    }

    fun computeChapterReport(
        chapterNumber: Int,
        questions: List<QuestionSeed>,
        answers: List<StoredAnswer>,
        predictions: List<StoredPrediction>
    ): ChapterReport {
        val ansMap = answers.associateBy { "${it.questionId}:${it.username.id}" }
        val predMap = predictions.associateBy { "${it.questionId}:${it.predictorUsername.id}" }

        var simSum = 0
        var gradableCount = 0
        var matchingCount = 0
        var differentCount = 0
        var openCount = 0
        var skippedCount = 0
        var idrissPredRight = 0
        var idrissPredTotal = 0
        var imanePredRight = 0
        var imanePredTotal = 0

        val items = questions.sortedBy { it.orderIndex }.map { q ->
            val iAns = ansMap["${q.stableId}:idriss"]
            val mAns = ansMap["${q.stableId}:imane"]
            val iSkip = iAns?.isSkipped == true
            val mSkip = mAns?.isSkipped == true
            if (iSkip || mSkip) skippedCount++

            val iPred = predMap["${q.stableId}:idriss"]?.predicted
            val mPred = predMap["${q.stableId}:imane"]?.predicted

            val iPredOk = if (!mSkip) isPredictionAccurate(iPred, mAns?.answer) else null
            val mPredOk = if (!iSkip) isPredictionAccurate(mPred, iAns?.answer) else null

            if (iPredOk != null) {
                idrissPredTotal++
                if (iPredOk) idrissPredRight++
            }
            if (mPredOk != null) {
                imanePredTotal++
                if (mPredOk) imanePredRight++
            }

            val isGradable = q.format in gradableFormats && !iSkip && !mSkip
            val score = if (isGradable) scoreQuestionSimilarity(q.format, iAns?.answer, mAns?.answer) else null

            if (q.format !in gradableFormats && !iSkip && !mSkip) openCount++
            if (score != null) {
                gradableCount++
                simSum += score
                if (score >= 65) matchingCount++ else differentCount++
            }

            QuestionComparisonItem(
                question = q,
                idrissAnswer = if (iSkip) null else iAns?.answer,
                imaneAnswer = if (mSkip) null else mAns?.answer,
                idrissSkipped = iSkip,
                imaneSkipped = mSkip,
                idrissPrediction = iPred,
                imanePrediction = mPred,
                idrissPredictionCorrect = iPredOk,
                imanePredictionCorrect = mPredOk,
                similarityScore = score,
                isGradable = isGradable
            )
        }

        val simPct = if (gradableCount > 0) (simSum.toDouble() / gradableCount).roundToInt() else 100
        val iAcc = if (idrissPredTotal > 0) ((idrissPredRight.toDouble() / idrissPredTotal) * 100).roundToInt() else null
        val mAcc = if (imanePredTotal > 0) ((imanePredRight.toDouble() / imanePredTotal) * 100).roundToInt() else null
        val totalPred = idrissPredTotal + imanePredTotal
        val overallAcc = if (totalPred > 0) (((idrissPredRight + imanePredRight).toDouble() / totalPred) * 100).roundToInt() else null

        val traits = buildList {
            if (differentCount > 0) add("You brought $differentCount contrasting angles that balance each other.")
            if (matchingCount > 0) add("You aligned naturally on $matchingCount core answers.")
            if (overallAcc != null) add("Prediction intuition: $overallAcc% accurate across guesses.")
        }
        val topics = items.filter { it.similarityScore != null && it.similarityScore < 65 }.take(3).map { it.question.promptEn }

        return ChapterReport(
            chapterNumber = chapterNumber,
            similarityPercentage = simPct,
            gradableCount = gradableCount,
            matchingCount = matchingCount,
            differentCount = differentCount,
            openEndedCount = openCount,
            skippedCount = skippedCount,
            idrissPredictionAccuracy = iAcc,
            imanePredictionAccuracy = mAcc,
            overallPredictionAccuracy = overallAcc,
            allItems = items,
            complementaryTraits = traits,
            suggestedTopics = topics
        )
    }

    fun computeFinalReport(
        questions: List<QuestionSeed>,
        answers: List<StoredAnswer>,
        predictions: List<StoredPrediction>
    ): FinalRelationshipReport {
        val ansMap = answers.associateBy { "${it.questionId}:${it.username.id}" }
        val predMap = predictions.associateBy { "${it.questionId}:${it.predictorUsername.id}" }
        val sums = mutableMapOf<String, Int>()
        val counts = mutableMapOf<String, Int>()
        val common = mutableListOf<QuestionComparisonItem>()
        val diff = mutableListOf<QuestionComparisonItem>()

        var iRight = 0
        var iTotal = 0
        var mRight = 0
        var mTotal = 0

        for (q in questions) {
            val iAns = ansMap["${q.stableId}:idriss"]
            val mAns = ansMap["${q.stableId}:imane"]
            if (iAns == null || mAns == null || iAns.isSkipped || mAns.isSkipped) continue
            val score = scoreQuestionSimilarity(q.format, iAns.answer, mAns.answer)
            if (score != null) {
                sums[q.dimension] = (sums[q.dimension] ?: 0) + score
                counts[q.dimension] = (counts[q.dimension] ?: 0) + 1
                val item = QuestionComparisonItem(q, iAns.answer, mAns.answer, false, false, null, null, null, null, score, true)
                if (score >= 80 && common.size < 12) common.add(item)
                else if (score <= 25 && diff.size < 12) diff.add(item)
            }
            val iPredOk = isPredictionAccurate(predMap["${q.stableId}:idriss"]?.predicted, mAns.answer)
            if (iPredOk != null) {
                iTotal++
                if (iPredOk) iRight++
            }
            val mPredOk = isPredictionAccurate(predMap["${q.stableId}:imane"]?.predicted, iAns.answer)
            if (mPredOk != null) {
                mTotal++
                if (mPredOk) mRight++
            }
        }

        val dims = dimensionLabels.map { (k, label) ->
            val cnt = counts[k] ?: 0
            val avg = if (cnt > 0) ((sums[k] ?: 0).toDouble() / cnt).roundToInt() else 0
            DimensionScore(k, label, avg, cnt)
        }
        val activeDims = dims.filter { it.answeredCount > 0 }
        val overall = if (activeDims.isNotEmpty()) activeDims.map { it.score }.average().roundToInt() else 0

        return FinalRelationshipReport(
            overallSimilarityScore = overall,
            dimensions = dims,
            howWellIdrissKnowsImane = if (iTotal > 0) ((iRight.toDouble() / iTotal) * 100).roundToInt() else 0,
            howWellImaneKnowsIdriss = if (mTotal > 0) ((mRight.toDouble() / mTotal) * 100).roundToInt() else 0,
            topCommonalities = common,
            topDifferences = diff,
            disclaimer = "Compatibility percentages reflect how your quiz responses compare—never a scientific measure of love or success."
        )
    }
}

// ==================== HAVERSINE GEO & PRIVACY ====================

data class AuthorizedDistanceResult(
    val available: Boolean,
    val formatted: String,
    val reason: String? = null,
    val meters: Int? = null
)

object GeoEngine {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun calculateHaversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (EARTH_RADIUS_METERS * c).roundToInt()
    }

    fun formatDistance(meters: Int): String = when {
        meters < 1000 -> "$meters m"
        meters < 10_000 -> String.format("%.2f km", meters / 1000.0)
        else -> "${(meters / 1000.0).roundToInt()} km"
    }

    fun snapApproximateCoords(lat: Double, lng: Double): Pair<Double, Double> {
        val step = 0.014
        val sLat = (lat / step).roundToInt() * step
        val sLng = (lng / step).roundToInt() * step
        return sLat to sLng
    }

    fun computeAuthorizedDistance(
        viewer: PartnerUsername,
        locations: Map<PartnerUsername, StoredLocationRecord?>,
        consents: Map<PartnerUsername, ConsentSettings>
    ): AuthorizedDistanceResult {
        val partner = viewer.partner()
        val myConsent = consents[viewer] ?: ConsentSettings()
        val partnerConsent = consents[partner] ?: ConsentSettings()

        if (!partnerConsent.gpsDistance && !partnerConsent.gpsMap) {
            return AuthorizedDistanceResult(false, "Sharing paused by ${partner.displayName}", "partner_paused")
        }
        if (!myConsent.gpsDistance && !myConsent.gpsMap) {
            return AuthorizedDistanceResult(false, "Enable your location share to measure", "viewer_paused")
        }
        val myLoc = locations[viewer]
        val partnerLoc = locations[partner]
        if (myLoc == null || partnerLoc == null) {
            return AuthorizedDistanceResult(false, "Waiting for GPS update", "missing_fix")
        }
        val (pLat, pLng) = if (partnerConsent.gpsPrecision == "approximate") {
            snapApproximateCoords(partnerLoc.lat, partnerLoc.lng)
        } else {
            partnerLoc.lat to partnerLoc.lng
        }
        val meters = calculateHaversineMeters(myLoc.lat, myLoc.lng, pLat, pLng)
        return AuthorizedDistanceResult(true, formatDistance(meters), meters = meters)
    }

    fun calculateBearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lng2 - lng1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    fun computeMidpoint(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Pair<Double, Double> {
        return ((lat1 + lat2) / 2.0) to ((lng1 + lng2) / 2.0)
    }

    fun estimateTravelSummary(meters: Int): String {
        val km = meters / 1000.0
        return when {
            km < 2.0 -> "~${max(1, (meters / 75.0).roundToInt())} min walk"
            km < 60.0 -> "~${max(5, ((km * 1.2) / 50.0 * 60.0).roundToInt())} min drive (~60 km/h road est.)"
            km < 800.0 -> {
                val hrs = (km * 1.18) / 85.0
                "~${"%.1f".format(hrs)} h drive (~85 km/h highway est.)"
            }
            else -> {
                val hrs = km / 820.0
                "~${"%.1f".format(hrs)} h flight (${km.roundToInt()} km)"
            }
        }
    }
}

// ==================== CYCLE ENGINE & PRIVACY FILTER ====================

data class CycleInsights(
    val hasEnoughData: Boolean,
    val loggedCyclesCount: Int,
    val averageCycleLength: Int?,
    val averagePeriodLength: Int?,
    val cycleDay: Int?,
    val isIrregular: Boolean,
    val uncertaintyDays: Int,
    val estimatedPhase: String,
    val estimatedNextPeriodStart: String?,
    val estimatedNextPeriodWindowEnd: String?,
    val estimatedOvulationDate: String?,
    val disclaimer: String,
    /** Days past the estimated start with no new period logged; 0 when not late. */
    val daysLate: Int = 0,
    /** Estimated fertile window: 5 days before estimated ovulation through 1 day after. */
    val fertileWindowStart: String? = null,
    val fertileWindowEnd: String? = null,
    /** Estimated start dates for the next few periods, nearest first. */
    val upcomingPeriodStarts: List<String> = emptyList()
)

data class PartnerCycleSummary(
    val sharedAny: Boolean,
    val estimatedPhase: String? = null,
    val estimatedNextPeriodStart: String? = null,
    val uncertaintyDays: Int? = null,
    val latestWellness: CycleWellnessLog? = null,
    val sharedSymptoms: List<String>? = null,
    val supportRequest: String? = null,
    val supportiveTips: List<String> = emptyList(),
    val disclaimer: String
)

object CycleEngine {
    private const val DISCLAIMER =
        "Estimates are based only on logged dates and cycle averages. They are not medical diagnoses and must not be used as contraception."

    fun computeInsights(periods: List<CyclePeriodLog>, today: LocalDate = LocalDate.now()): CycleInsights {
        val sorted = periods.sortedBy { it.startDate }
        if (sorted.isEmpty()) {
            return CycleInsights(
                hasEnoughData = false,
                loggedCyclesCount = 0,
                averageCycleLength = null,
                averagePeriodLength = null,
                cycleDay = null,
                isIrregular = false,
                uncertaintyDays = 4,
                estimatedPhase = "unknown",
                estimatedNextPeriodStart = null,
                estimatedNextPeriodWindowEnd = null,
                estimatedOvulationDate = null,
                disclaimer = DISCLAIMER
            )
        }

        val periodDurations = sorted.mapNotNull { p ->
            val end = p.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
            val start = runCatching { LocalDate.parse(p.startDate) }.getOrNull() ?: return@mapNotNull null
            val len = ChronoUnit.DAYS.between(start, end).toInt() + 1
            if (len in 1..15) len else null
        }
        val avgPeriod = if (periodDurations.isNotEmpty()) periodDurations.average().roundToInt() else 5

        val cycleLengths = mutableListOf<Int>()
        for (i in 1 until sorted.size) {
            val prev = runCatching { LocalDate.parse(sorted[i - 1].startDate) }.getOrNull() ?: continue
            val curr = runCatching { LocalDate.parse(sorted[i].startDate) }.getOrNull() ?: continue
            val gap = ChronoUnit.DAYS.between(prev, curr).toInt()
            if (gap in 15..65) cycleLengths.add(gap)
        }
        // Recent cycles predict best, as in drip and GoFlo; the median resists one unusual cycle.
        val recentCycles = cycleLengths.takeLast(RECENT_CYCLES)
        val avgCycle = if (recentCycles.isNotEmpty()) median(recentCycles) else DEFAULT_CYCLE_DAYS

        var uncertainty = if (recentCycles.isEmpty()) 4 else 2
        var irregular = false
        if (recentCycles.size >= 2) {
            val spread = recentCycles.max() - recentCycles.min()
            if (spread > 7) {
                irregular = true
                uncertainty = min(8, (spread + 1) / 2)
            }
        }

        val latestStart = runCatching { LocalDate.parse(sorted.last().startDate) }.getOrNull() ?: today
        val cycleDay = max(1, ChronoUnit.DAYS.between(latestStart, today).toInt() + 1)

        val nextStart = latestStart.plusDays(avgCycle.toLong())
        val nextEnd = nextStart.plusDays(uncertainty.toLong())
        val ovulation = nextStart.minusDays(LUTEAL_PHASE_DAYS)
        val daysLate = max(0, ChronoUnit.DAYS.between(nextStart, today).toInt())

        val phase = when {
            daysLate > 0 -> "late"
            cycleDay <= avgPeriod -> "menstrual"
            cycleDay < max(avgPeriod + 1, avgCycle - 16) -> "follicular"
            cycleDay <= avgCycle - 11 -> "ovulatory_window"
            else -> "luteal"
        }
        val upcoming = (0 until FORECAST_CYCLES).map { n ->
            nextStart.plusDays(avgCycle.toLong() * n).toString()
        }

        return CycleInsights(
            hasEnoughData = true,
            loggedCyclesCount = sorted.size,
            averageCycleLength = avgCycle,
            averagePeriodLength = avgPeriod,
            cycleDay = cycleDay,
            isIrregular = irregular,
            uncertaintyDays = uncertainty,
            estimatedPhase = phase,
            estimatedNextPeriodStart = nextStart.toString(),
            estimatedNextPeriodWindowEnd = nextEnd.toString(),
            estimatedOvulationDate = ovulation.toString(),
            disclaimer = DISCLAIMER,
            daysLate = daysLate,
            fertileWindowStart = ovulation.minusDays(5).toString(),
            fertileWindowEnd = ovulation.plusDays(1).toString(),
            upcomingPeriodStarts = upcoming
        )
    }

    private const val RECENT_CYCLES = 6
    private const val DEFAULT_CYCLE_DAYS = 28
    private const val LUTEAL_PHASE_DAYS = 14L
    private const val FORECAST_CYCLES = 3

    /** Lengths of the most recent complete cycles (oldest first), for the history chart. */
    fun recentCycleLengths(periods: List<CyclePeriodLog>, max: Int = 8): List<Int> {
        val starts = periods.mapNotNull { runCatching { LocalDate.parse(it.startDate) }.getOrNull() }.sorted()
        return starts.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
            .filter { it in 15..65 }
            .takeLast(max)
    }

    /** Where each phase falls in an average cycle, as 1-based day ranges, for the cycle ring. */
    data class PhaseLayout(val cycleLength: Int, val period: IntRange, val fertile: IntRange, val ovulationDay: Int)

    fun phaseLayout(insights: CycleInsights): PhaseLayout {
        val len = (insights.averageCycleLength ?: DEFAULT_CYCLE_DAYS).coerceIn(15, 65)
        val periodLen = (insights.averagePeriodLength ?: 5).coerceIn(1, len)
        val ovulation = (len - LUTEAL_PHASE_DAYS.toInt()).coerceIn(periodLen + 1, len)
        val fertile = (ovulation - 5).coerceAtLeast(periodLen + 1)..(ovulation + 1).coerceAtMost(len)
        return PhaseLayout(len, 1..periodLen, fertile, ovulation)
    }

    internal fun median(values: List<Int>): Int {
        val s = values.sorted()
        val mid = s.size / 2
        return if (s.size % 2 == 1) s[mid] else ((s[mid - 1] + s[mid]) / 2.0).roundToInt()
    }

    fun filterForPartner(
        insights: CycleInsights,
        wellness: List<CycleWellnessLog>,
        imaneConsent: ConsentSettings
    ): PartnerCycleSummary {
        val anyAllowed = imaneConsent.cyclePhase ||
            imaneConsent.cycleNextPeriod ||
            imaneConsent.cycleWellness ||
            imaneConsent.cycleSymptoms ||
            imaneConsent.cycleSupport

        if (!anyAllowed) {
            return PartnerCycleSummary(sharedAny = false, disclaimer = DISCLAIMER)
        }

        val latest = wellness.maxByOrNull { it.dateKey }
        val supportReq = if (imaneConsent.cycleSupport) latest?.supportRequest?.takeIf { it.isNotBlank() } else null
        // A late period is more sensitive than a general phase: never shared, even implicitly.
        val isLate = insights.daysLate > 0
        val phase = if (imaneConsent.cyclePhase && !isLate) insights.estimatedPhase else null

        val tips = buildList {
            if (!supportReq.isNullOrBlank()) add("Requested support: \"$supportReq\"")
            add("Ask gently how she is feeling today without assuming.")
            add("Offer practical help with errands, mint tea, or cozy comfort if she wants.")
            if (phase == "menstrual") add("Warm drinks, rest time, and extra patience are always thoughtful.")
        }

        return PartnerCycleSummary(
            sharedAny = true,
            estimatedPhase = phase,
            estimatedNextPeriodStart = if (imaneConsent.cycleNextPeriod && !isLate) insights.estimatedNextPeriodStart else null,
            uncertaintyDays = if (imaneConsent.cycleNextPeriod && !isLate) insights.uncertaintyDays else null,
            latestWellness = if (imaneConsent.cycleWellness) latest else null,
            sharedSymptoms = if (imaneConsent.cycleSymptoms && latest != null) latest.symptoms else null,
            supportRequest = supportReq,
            supportiveTips = tips,
            disclaimer = DISCLAIMER
        )
    }

    data class CycleDayMarker(
        val date: LocalDate,
        val isPeriod: Boolean,
        val isPredictedPeriod: Boolean,
        val isOvulation: Boolean,
        val isFertileWindow: Boolean,
        val hasWellness: Boolean
    )

    data class CycleYearSummary(
        val totalPeriods: Int,
        val shortestCycleDays: Int?,
        val longestCycleDays: Int?,
        val averagePeriodDays: Int?,
        val topSymptoms: List<Pair<String, Int>>,
        val averageDiscomfort: Double?,
        val averageEnergy: Double?
    )

    val allSymptomOptions = listOf(
        "cramps" to "Cramps",
        "headache" to "Headache",
        "fatigue" to "Fatigue",
        "bloating" to "Bloating",
        "back_pain" to "Back Pain",
        "acne" to "Skin / Acne",
        "cravings" to "Cravings",
        "mood_swings" to "Mood Swings",
        "nausea" to "Nausea",
        "sleep_trouble" to "Restless Sleep",
        "breast_tenderness" to "Breast Tenderness",
        "appetite_change" to "Appetite Change",
        "stress" to "Stress"
    )

    /** Custom symptoms are stored with this prefix so they stay distinct from the built-in keys. */
    const val CUSTOM_SYMPTOM_PREFIX = "custom:"

    fun symptomLabel(key: String): String =
        allSymptomOptions.firstOrNull { it.first == key }?.second
            ?: key.removePrefix(CUSTOM_SYMPTOM_PREFIX)

    fun computeMonthlyCalendar(
        month: java.time.YearMonth,
        periods: List<CyclePeriodLog>,
        wellness: List<CycleWellnessLog>,
        insights: CycleInsights
    ): List<CycleDayMarker> {
        val periodRanges = periods.mapNotNull { p ->
            val s = runCatching { LocalDate.parse(p.startDate) }.getOrNull() ?: return@mapNotNull null
            val e = p.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: s.plusDays(((insights.averagePeriodLength ?: 5) - 1).toLong())
            s to e
        }
        val periodDays = ((insights.averagePeriodLength ?: 5) - 1).toLong()
        val forecastStarts = insights.upcomingPeriodStarts
            .ifEmpty { listOfNotNull(insights.estimatedNextPeriodStart) }
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        val predictedRanges = forecastStarts.map { it to it.plusDays(periodDays) }
        val ovulationDates = forecastStarts.map { it.minusDays(LUTEAL_PHASE_DAYS) }
        val wellnessDates = wellness.map { it.dateKey }.toSet()

        return (1..month.lengthOfMonth()).map { day ->
            val d = month.atDay(day)
            val isLogged = periodRanges.any { (s, e) -> !d.isBefore(s) && !d.isAfter(e) }
            val isPred = !isLogged && predictedRanges.any { (s, e) -> !d.isBefore(s) && !d.isAfter(e) }
            val isOv = d in ovulationDates
            val isFertile = ovulationDates.any { ov -> !d.isBefore(ov.minusDays(5)) && !d.isAfter(ov.plusDays(1)) }
            CycleDayMarker(
                date = d,
                isPeriod = isLogged,
                isPredictedPeriod = isPred,
                isOvulation = isOv,
                isFertileWindow = isFertile,
                hasWellness = d.toString() in wellnessDates
            )
        }
    }

    fun computeYearSummary(
        periods: List<CyclePeriodLog>,
        wellness: List<CycleWellnessLog>
    ): CycleYearSummary {
        val sorted = periods.sortedBy { it.startDate }
        val gaps = mutableListOf<Int>()
        for (i in 1 until sorted.size) {
            val prev = runCatching { LocalDate.parse(sorted[i - 1].startDate) }.getOrNull() ?: continue
            val curr = runCatching { LocalDate.parse(sorted[i].startDate) }.getOrNull() ?: continue
            val d = ChronoUnit.DAYS.between(prev, curr).toInt()
            if (d in 15..65) gaps.add(d)
        }
        val durations = sorted.mapNotNull { p ->
            val s = runCatching { LocalDate.parse(p.startDate) }.getOrNull() ?: return@mapNotNull null
            val e = p.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
            ChronoUnit.DAYS.between(s, e).toInt() + 1
        }.filter { it in 1..15 }

        val symptomCounts = wellness.flatMap { it.symptoms }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        return CycleYearSummary(
            totalPeriods = sorted.size,
            shortestCycleDays = gaps.minOrNull(),
            longestCycleDays = gaps.maxOrNull(),
            averagePeriodDays = if (durations.isNotEmpty()) durations.average().roundToInt() else null,
            topSymptoms = symptomCounts.take(5),
            averageDiscomfort = if (wellness.isNotEmpty()) wellness.map { it.painLevel }.average() else null,
            averageEnergy = if (wellness.isNotEmpty()) wellness.map { it.energyLevel }.average() else null
        )
    }

    fun formatPrivateExportReport(
        periods: List<CyclePeriodLog>,
        wellness: List<CycleWellnessLog>,
        insights: CycleInsights
    ): String = buildString {
        appendLine("Imane — Private Cycle & Wellness Log Export")
        appendLine("Note: ${insights.disclaimer}")
        appendLine("Logged Cycles: ${insights.loggedCyclesCount} | Avg Cycle: ${insights.averageCycleLength ?: "-"}d | Avg Flow: ${insights.averagePeriodLength ?: "-"}d")
        appendLine()
        appendLine("Periods:")
        periods.sortedByDescending { it.startDate }.forEach { p ->
            appendLine("- ${p.startDate} to ${p.endDate ?: "ongoing"} (${p.flow}) ${p.notes}")
        }
        appendLine()
        appendLine("Recent Comfort Logs:")
        wellness.sortedByDescending { it.dateKey }.take(20).forEach { w ->
            appendLine("- ${w.dateKey}: pain ${w.painLevel}/5, energy ${w.energyLevel}/5, sleep ${w.sleepHours}h, water ${w.waterGlasses} | symptoms: ${w.symptoms.joinToString()}")
        }
    }
}

// ==================== DARIJA / ARABIZI MULTILINGUAL SEARCH ====================

object DarijaSearch {
    private val synonyms = listOf(
        "3afak" to "afak", "عافاك" to "afak",
        "bzzaf" to "bzaf", "bezaf" to "bzaf", "بزاف" to "bzaf",
        "la bas" to "labas", "لاباس" to "labas",
        "knbghik" to "kanbghik", "كنبغيك" to "kanbghik",
        "twahechtek" to "twahachtek", "توحشتك" to "twahachtek",
        "shokran" to "chokran", "شكرا" to "chokran",
        "sabah" to "sbah", "صباح" to "sbah",
        "أتاي" to "atay", "اتاي" to "atay"
    )

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        var s = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFKD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
            .replace(Regex("[أإآ]"), "ا")
            .replace('ى', 'ي')
            .replace('ة', 'ه')

        for ((variant, canonical) in synonyms) {
            if (s.contains(variant)) s = s.replace(variant, " $canonical ")
        }
        s = s.replace('3', 'a')
            .replace('7', 'h')
            .replace("5", "kh")
            .replace('9', 'q')
            .replace('2', 'a')
            .replace("8", "gh")
            .replace("sh", "ch")
            .replace("ou", "u")
            .replace("oo", "u")
            .replace(Regex("(.)\\1+"), "$1")
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return s
    }

    fun matches(haystack: String, query: String): Boolean {
        val clean = query.trim()
        if (clean.isEmpty()) return true
        if (haystack.contains(clean, ignoreCase = true)) return true
        val normH = normalize(haystack)
        val tokens = normalize(clean).split(" ").filter { it.isNotEmpty() }
        return tokens.isEmpty() || tokens.all { normH.contains(it) }
    }
}

// ==================== SUN & MOON ASTRONOMICAL SKY HELPER ====================

data class SkyTelemetry(
    val sunriseLabel: String,
    val sunsetLabel: String,
    val moonPhaseName: String,
    val moonEmoji: String,
    val moonIlluminationPct: Int
)

object SunCalc {
    fun computeCitySky(lat: Double, lng: Double, tzOffsetHours: Int = 1): SkyTelemetry {
        val now = Instant.now().atZone(ZoneOffset.UTC)
        val n = now.dayOfYear
        val decl = 23.44 * sin(Math.toRadians((360.0 / 365.0) * (n - 81)))
        val latRad = Math.toRadians(lat)
        val declRad = Math.toRadians(decl)
        val cosH = ((cos(Math.toRadians(90.833)) - sin(latRad) * sin(declRad)) /
            (cos(latRad) * cos(declRad))).coerceIn(-0.99, 0.99)
        val hourAngle = Math.toDegrees(acos(cosH))
        val solarNoon = 12.0 - lng / 15.0
        val sr = solarNoon - hourAngle / 15.0
        val ss = solarNoon + hourAngle / 15.0

        fun fmt(utcHour: Double): String {
            val local = ((utcHour + tzOffsetHours) % 24 + 24) % 24
            val h = floor(local).toInt()
            val m = ((local - h) * 60).roundToInt() % 60
            return "%02d:%02d".format(h, m)
        }

        val synodic = 29.53058867
        val epochMs = Instant.parse("2000-01-06T18:14:00Z").toEpochMilli()
        val daysSince = (System.currentTimeMillis() - epochMs) / 86_400_000.0
        val phase = (((daysSince % synodic) + synodic) % synodic) / synodic
        val illum = ((1.0 - cos(phase * 2.0 * Math.PI)) * 50.0).roundToInt()
        val (mName, mEmoji) = when {
            phase < 0.0625 || phase >= 0.9375 -> "New Moon" to "🌑"
            phase < 0.1875 -> "Waxing Crescent" to "🌒"
            phase < 0.3125 -> "First Quarter" to "🌓"
            phase < 0.4375 -> "Waxing Gibbous" to "🌔"
            phase < 0.5625 -> "Full Moon" to "🌕"
            phase < 0.6875 -> "Waning Gibbous" to "🌖"
            phase < 0.8125 -> "Last Quarter" to "🌗"
            else -> "Waning Crescent" to "🌘"
        }
        return SkyTelemetry(fmt(sr), fmt(ss), mName, mEmoji, illum)
    }
    fun calculateBearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lng2 - lng1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    fun computeFastingCountdown(lat: Double, lng: Double, tzOffsetHours: Int = 1): Pair<String, String> {
        val sky = computeCitySky(lat, lng, tzOffsetHours)
        val nowLocal = java.time.ZonedDateTime.now(ZoneOffset.ofHours(tzOffsetHours)).toLocalTime()
        val srParts = sky.sunriseLabel.split(":")
        val ssParts = sky.sunsetLabel.split(":")
        val dawnApprox = java.time.LocalTime.of(
            srParts.getOrNull(0)?.toIntOrNull() ?: 6,
            srParts.getOrNull(1)?.toIntOrNull() ?: 0
        ).minusMinutes(75)
        val sunset = java.time.LocalTime.of(
            ssParts.getOrNull(0)?.toIntOrNull() ?: 18,
            ssParts.getOrNull(1)?.toIntOrNull() ?: 30
        )
        return if (nowLocal.isBefore(dawnApprox)) {
            val mins = ChronoUnit.MINUTES.between(nowLocal, dawnApprox)
            "Suhoor / Fajr in ${mins / 60}h ${mins % 60}m" to "Dawn ~${dawnApprox.toString().take(5)}"
        } else if (nowLocal.isBefore(sunset)) {
            val mins = ChronoUnit.MINUTES.between(nowLocal, sunset)
            "Iftar / Maghrib in ${mins / 60}h ${mins % 60}m" to "Sunset ~${sky.sunsetLabel}"
        } else {
            val nextMins = ChronoUnit.MINUTES.between(nowLocal, java.time.LocalTime.MAX) + 1 + dawnApprox.toSecondOfDay() / 60
            "Next Suhoor in ${nextMins / 60}h ${nextMins % 60}m" to "Sunset passed (${sky.sunsetLabel})"
        }
    }
}

object MoroccanHolidays {
    fun upcomingAndSeasonal(): List<Pair<String, String>> = listOf(
        "Jan 1" to "New Year's Day",
        "Jan 11" to "Independence Manifesto Day",
        "Jan 14" to "Yennayer (Amazigh New Year ⵣ)",
        "May 1" to "Labour Day",
        "Jul 30" to "Throne Day (Fête du Trône 🇲🇦)",
        "Aug 14" to "Oued Ed-Dahab Day",
        "Aug 20" to "Revolution of the King and People",
        "Aug 21" to "Youth Day",
        "Nov 6" to "Green March Anniversary",
        "Nov 18" to "Independence Day (Eid Al Istiqlal)"
    )
}

// ==================== PRIVACY GUARD ====================

object PrivacyGuard {
    fun filterJournalsForViewer(
        journals: List<JournalEntry>,
        viewer: PartnerUsername,
        todayKey: String = LocalDate.now().toString()
    ): List<JournalEntry> = journals.filter { j ->
        !j.deleted && (
            j.authorUsername == viewer ||
                j.visibility == "shared_now" ||
                (j.visibility == "scheduled" && !j.unlockDate.isNullOrBlank() && j.unlockDate <= todayKey)
            )
    }

    fun filterWishlistForViewer(items: List<WishlistGiftItem>, viewer: PartnerUsername): List<WishlistGiftItem> =
        items.filterNot { it.isSecretSurprise && it.ownerUsername != viewer && it.targetFor == viewer }

    fun filterVaultForViewer(docs: List<VaultDocument>, viewer: PartnerUsername): List<VaultDocument> =
        docs.filter { it.ownerUsername == viewer || it.visibility == "shared" }
}
