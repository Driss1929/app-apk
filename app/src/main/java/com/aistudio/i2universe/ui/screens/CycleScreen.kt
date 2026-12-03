package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.i2universe.domain.CycleEngine
import com.aistudio.i2universe.domain.CycleInsights
import com.aistudio.i2universe.domain.CyclePeriodLog
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Calm health palette, separate from the app accent (Flo / Apple Health inspired). */
private object HealthColors {
    val period = Color(0xFFD63A5A)
    val periodSoft = Color(0xFFFDE4E9)
    val periodInk = Color(0xFFB4233F)
    val fertile = Color(0xFF3FB4AC)
    val ovulation = Color(0xFF1F8A84)
}

private val shortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

private fun pretty(iso: String?): String = iso?.let { runCatching { LocalDate.parse(it).format(shortDate) }.getOrNull() } ?: "—"

/** Care → Cycle. Imane gets the full tracker; Idriss sees only what she shares. */
@Composable
fun CycleTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    if (uiState.viewer == PartnerUsername.IMANE) ImaneCycle(uiState, viewModel) else PartnerCycleView(uiState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImaneCycle(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val ins = uiState.imaneCycleInsights
    val periods = uiState.raw.cyclePeriods
    val wellness = uiState.raw.cycleWellness
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var periodSheet by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CyclePeriodLog?>(null) }
    var comfortSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CyclePeriodLog?>(null) }

    val blush = if (MaterialTheme.colorScheme.background.luminance() > 0.5f)
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, Color(0xFFFFF0F2))) else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    LazyColumn(Modifier.fillMaxSize().background(blush), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // ---------- Calendar (Flowly) ----------
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedIconButton(onClick = { month = month.minusMonths(1) }, shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Icon(Icons.Filled.ChevronLeft, "Previous month") }
                        Text("${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        OutlinedIconButton(onClick = { month = month.plusMonths(1) }, shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Icon(Icons.Filled.ChevronRight, "Next month") }
                    }
                    Spacer(Modifier.height(12.dp))
                    HealthCalendar(month, CycleEngine.computeMonthlyCalendar(month, periods, wellness, ins), today)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Legend(filled = HealthColors.periodSoft, label = "Period")
                        Legend(dashed = HealthColors.period, label = "Predicted")
                        Legend(filled = HealthColors.fertile.copy(alpha = 0.22f), label = "Fertile")
                    }
                }
            }
        }
        // ---------- Today card (Flowly) ----------
        item {
            val lastStart = periods.mapNotNull { runCatching { LocalDate.parse(it.startDate) }.getOrNull() }.filter { !it.isAfter(today) }.maxOrNull()
            val cycleDay = lastStart?.let { java.time.temporal.ChronoUnit.DAYS.between(it, today).toInt() + 1 }
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(today.format(java.time.format.DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(cycleDay?.let { "Cycle day $it" } ?: "Log a period to start", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledIconButton(onClick = { editing = null; periodSheet = true }, modifier = Modifier.size(48.dp).testTag("cycle_log_period_btn"),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = HealthColors.period, contentColor = Color.White)) {
                            Icon(Icons.Filled.WaterDrop, contentDescription = "Log period")
                        }
                        Text("Log period", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledTonalIconButton(onClick = { comfortSheet = true }, modifier = Modifier.size(48.dp).testTag("cycle_log_feel_btn")) {
                            Icon(Icons.Filled.Mood, contentDescription = "How I feel today")
                        }
                        Text("How I feel", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (ins.hasEnoughData) {
                val fs = ins.fertileWindowStart?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val fe = ins.fertileWindowEnd?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val chance = when {
                    fs == null || fe == null -> null
                    !today.isBefore(fs) && !today.isAfter(fe) -> "Higher"
                    !today.isBefore(fs.minusDays(2)) && !today.isAfter(fe.plusDays(2)) -> "Medium"
                    else -> "Low"
                }
                if (chance != null) Row(Modifier.padding(start = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Chance of conception (est.)", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 12.dp))
                    Surface(shape = CircleShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface), color = Color.Transparent) {
                        Text(chance, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                }
            }
        }
        // ---------- Ring ----------
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CycleRing(ins, today, Modifier.size(216.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Estimates only, based on the dates you log. Not medical advice and not contraception.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // ---------- Key numbers ----------
        if (ins.hasEnoughData) {
            item {
                GroupedCard {
                    InfoRow("Next period", "${pretty(ins.estimatedNextPeriodStart)}  ±${ins.uncertaintyDays} d", HealthColors.period)
                    RowDivider()
                    InfoRow("Fertile window (est.)", "${pretty(ins.fertileWindowStart)} – ${pretty(ins.fertileWindowEnd)}", HealthColors.fertile)
                    RowDivider()
                    InfoRow("Typical cycle", "${ins.averageCycleLength} days")
                    RowDivider()
                    InfoRow("Typical period", "${ins.averagePeriodLength} days")
                    if (ins.upcomingPeriodStarts.size > 1) {
                        RowDivider()
                        InfoRow("Later estimates", ins.upcomingPeriodStarts.drop(1).joinToString(", ") { pretty(it) })
                    }
                }
                if (ins.isIrregular) {
                    Text(
                        "Your recent cycles vary by more than a week, so estimates have a wider window.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                    )
                }
            }
        }

        // ---------- History chart ----------
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(16.dp)) {
                    Text("Cycle history", style = MaterialTheme.typography.titleMedium)
                    val lengths = CycleEngine.recentCycleLengths(periods)
                    if (lengths.size < 2) {
                        Text(
                            "Log a few more periods to see how your cycles change.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else {
                        Text("Average ${lengths.average().roundToInt()} days · last ${lengths.size} cycles",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        CycleHistoryChart(lengths, Modifier.fillMaxWidth().height(140.dp))
                    }
                }
            }
        }

        // ---------- Period history ----------
        if (periods.isNotEmpty()) {
            item {
                Text("Periods", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GroupedCard {
                    periods.sortedByDescending { it.startDate }.forEachIndexed { i, p ->
                        if (i > 0) RowDivider()
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(HealthColors.period))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${pretty(p.startDate)} – ${p.endDate?.let { pretty(it) } ?: "ongoing"}", style = MaterialTheme.typography.bodyLarge)
                                val extra = listOf(p.flow.replaceFirstChar { it.uppercase() }, p.notes).filter { it.isNotBlank() }.joinToString(" · ")
                                if (extra.isNotBlank()) Text(extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { editing = p; periodSheet = true }) { Icon(Icons.Filled.Edit, "Edit period from ${p.startDate}") }
                            IconButton(onClick = { pendingDelete = p }) { Icon(Icons.Filled.Delete, "Delete period from ${p.startDate}") }
                        }
                    }
                }
            }
        }

        // ---------- Summary ----------
        if (periods.isNotEmpty() || wellness.isNotEmpty()) {
            item {
                val s = CycleEngine.computeYearSummary(periods, wellness)
                Text("Summary", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GroupedCard {
                    InfoRow("Periods logged", "${s.totalPeriods}")
                    if (s.shortestCycleDays != null && s.longestCycleDays != null) {
                        RowDivider(); InfoRow("Cycle range", "${s.shortestCycleDays}–${s.longestCycleDays} days")
                    }
                    s.averageDiscomfort?.let { RowDivider(); InfoRow("Average discomfort", "%.1f / 5".format(it)) }
                    s.averageEnergy?.let { RowDivider(); InfoRow("Average energy", "%.1f / 5".format(it)) }
                    if (s.topSymptoms.isNotEmpty()) {
                        RowDivider(); InfoRow("Most logged", s.topSymptoms.take(3).joinToString(", ") { CycleEngine.symptomLabel(it.first) })
                    }
                }
            }
        }
    }

    if (periodSheet) {
        ModalBottomSheet(onDismissRequest = { periodSheet = false }) {
            PeriodForm(
                existing = editing,
                onSave = { start, end, flow, notes ->
                    val e = editing
                    if (e == null) {
                        viewModel.repo.logCyclePeriod(start, end, flow, notes)
                        viewModel.showBanner("Period saved privately.")
                    } else {
                        viewModel.repo.updateCyclePeriod(e.id, start, end, flow, notes)
                        viewModel.showBanner("Period updated.")
                    }
                    periodSheet = false
                },
                onError = { viewModel.showBanner(it) }
            )
        }
    }
    if (comfortSheet) {
        ModalBottomSheet(onDismissRequest = { comfortSheet = false }) {
            FeelForm(onSave = { pain, energy, sleep, water, symptoms, support, note ->
                viewModel.repo.logCycleWellness(pain, energy, sleep, water, symptoms, support, note)
                viewModel.showBanner("Saved privately.")
                comfortSheet = false
            })
        }
    }
    pendingDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this period?") },
            text = { Text("The period starting ${pretty(p.startDate)} will be removed and estimates recalculated. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.repo.deleteCyclePeriod(p.id); pendingDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

/** Ring of the average cycle: period, fertile window and estimated ovulation, with today's marker. */
@Composable
private fun CycleRing(ins: CycleInsights, today: LocalDate, modifier: Modifier) {
    val layout = remember(ins) { CycleEngine.phaseLayout(ins) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val markerRing = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface
    val day = ins.cycleDay
    val daysToNext = ins.estimatedNextPeriodStart?.let { runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(it)) }.getOrNull() }

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 22.dp.toPx()
            val inset = stroke / 2 + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val step = 360f / layout.cycleLength
            fun arc(range: IntRange, color: Color) {
                drawArc(color, -90f + (range.first - 1) * step, (range.last - range.first + 1) * step - 1.5f, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Butt))
            }
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (ins.hasEnoughData) {
                arc(layout.period, HealthColors.period)
                arc(layout.fertile, HealthColors.fertile.copy(alpha = 0.55f))
                arc(layout.ovulationDay..layout.ovulationDay, HealthColors.ovulation)
                if (day != null) {
                    val pos = day.coerceAtMost(layout.cycleLength)
                    val angle = Math.toRadians((-90f + (pos - 0.5f) * step).toDouble())
                    val r = arcSize.width / 2
                    val c = Offset(size.width / 2 + (r * cos(angle)).toFloat(), size.height / 2 + (r * sin(angle)).toFloat())
                    drawCircle(surface, radius = stroke * 0.62f, center = c)
                    drawCircle(markerRing, radius = stroke * 0.62f, center = c, style = Stroke(3.dp.toPx()))
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                !ins.hasEnoughData -> {
                    Text("Start tracking", style = MaterialTheme.typography.titleLarge)
                    Text("Log your last period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ins.daysLate > 0 -> {
                    Text("Day ${day ?: "—"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${ins.daysLate} day${if (ins.daysLate == 1) "" else "s"} late", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = HealthColors.period)
                    Text("Cycles vary. Log it when it starts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ins.estimatedPhase == "menstrual" -> {
                    Text("Period", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Day ${day ?: "—"}", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = HealthColors.period)
                }
                else -> {
                    Text("Day ${day ?: "—"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        when (daysToNext) {
                            null -> "—"
                            0L -> "Period expected today"
                            1L -> "Period tomorrow"
                            else -> "Period in $daysToNext days"
                        },
                        fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                    if (day != null && day in layout.fertile) {
                        Text("Fertile window (estimate)", style = MaterialTheme.typography.bodySmall, color = HealthColors.ovulation)
                    }
                }
            }
        }
    }
}

/** Month grid: logged days solid, predicted days dashed, fertile window tinted. */
@Composable
private fun HealthCalendar(month: YearMonth, markers: List<CycleEngine.CycleDayMarker>, today: LocalDate) {
    val blanks = month.atDay(1).dayOfWeek.value - 1
    val cells: List<CycleEngine.CycleDayMarker?> = List(blanks) { null } + markers
    Row(Modifier.fillMaxWidth()) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(4.dp))
    cells.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth()) {
            week.forEach { m ->
                if (m == null) Spacer(Modifier.weight(1f).aspectRatio(1f)) else {
                    val isToday = m.date == today
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).padding(4.dp).clip(CircleShape)
                            .background(
                                when {
                                    isToday -> HealthColors.period
                                    m.isPeriod -> HealthColors.periodSoft
                                    m.isFertileWindow && !m.isPredictedPeriod -> HealthColors.fertile.copy(alpha = 0.22f)
                                    else -> Color.Transparent
                                }
                            )
                            .then(
                                if (m.isPredictedPeriod) Modifier.drawBehind {
                                    drawCircle(
                                        HealthColors.period,
                                        radius = size.minDimension / 2 - 1.dp.toPx(),
                                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
                                    )
                                } else Modifier
                            )
                            .then(if (m.isOvulation) Modifier.border(1.5.dp, HealthColors.ovulation, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${m.date.dayOfMonth}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isToday -> Color.White
                                    m.isPeriod -> HealthColors.periodInk
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (m.hasWellness || isToday) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isToday) Color.White else MaterialTheme.colorScheme.onSurfaceVariant))
                        }
                    }
                }
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun CycleHistoryChart(lengths: List<Int>, modifier: Modifier) {
    val avg = lengths.average().toFloat()
    val track = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = MaterialTheme.typography.labelSmall
    Column(modifier) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val maxV = (lengths.max().coerceAtLeast(35)).toFloat()
            val minV = (lengths.min().coerceAtMost(21) - 3).toFloat()
            fun y(v: Float) = size.height * (1f - (v - minV) / (maxV - minV))
            val slot = size.width / lengths.size
            val barW = slot * 0.5f
            lengths.forEachIndexed { i, len ->
                val x = slot * i + (slot - barW) / 2
                drawRoundRect(
                    HealthColors.period.copy(alpha = if (i == lengths.lastIndex) 1f else 0.55f),
                    topLeft = Offset(x, y(len.toFloat())),
                    size = Size(barW, size.height - y(len.toFloat())),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                )
            }
            drawLine(track, Offset(0f, y(avg)), Offset(size.width, y(avg)), strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            lengths.forEach { Text("$it", style = labelStyle, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PeriodForm(
    existing: CyclePeriodLog?,
    onSave: (String, String?, String, String) -> Unit,
    onError: (String) -> Unit
) {
    var start by remember { mutableStateOf(existing?.startDate ?: LocalDate.now().toString()) }
    var end by remember { mutableStateOf(existing?.endDate ?: "") }
    var flow by remember { mutableStateOf(existing?.flow ?: "medium") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (existing == null) "Log period" else "Edit period", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(start, { start = it }, label = { Text("Start date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(end, { end = it }, label = { Text("End date (leave empty if ongoing)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Flow", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("spotting", "light", "medium", "heavy").forEach { f ->
                FilterChip(selected = flow == f, onClick = { flow = f }, label = { Text(f.replaceFirstChar { it.uppercase() }) })
            }
        }
        OutlinedTextField(notes, { notes = it }, label = { Text("Private note (optional)") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                val s = runCatching { LocalDate.parse(start.trim()) }.getOrNull()
                val e = end.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                when {
                    s == null -> onError("Use the date format YYYY-MM-DD, e.g. ${LocalDate.now()}.")
                    s.isAfter(LocalDate.now()) -> onError("The start date can't be in the future.")
                    end.isNotBlank() && e == null -> onError("Use the date format YYYY-MM-DD for the end date.")
                    e != null && e.isBefore(s) -> onError("The end date must be on or after the start date.")
                    else -> onSave(s.toString(), e?.toString(), flow, notes)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = HealthColors.period, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cycle_save_period_btn")
        ) { Text("Save") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeelForm(onSave: (Int, Int, Double, Int, List<String>, String, String) -> Unit) {
    var pain by remember { mutableFloatStateOf(2f) }
    var energy by remember { mutableFloatStateOf(3f) }
    var sleep by remember { mutableFloatStateOf(7.5f) }
    var water by remember { mutableFloatStateOf(6f) }
    var symptoms by remember { mutableStateOf(setOf<String>()) }
    var custom by remember { mutableStateOf("") }
    var support by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("How do you feel today?", style = MaterialTheme.typography.titleLarge)
        SliderRow("Discomfort", "${pain.toInt()} / 5", pain, 1f..5f, 3) { pain = it }
        SliderRow("Energy", "${energy.toInt()} / 5", energy, 1f..5f, 3) { energy = it }
        SliderRow("Sleep", "%.1f h".format(sleep), sleep, 0f..12f, 23) { sleep = it }
        SliderRow("Water", "${water.toInt()} glasses", water, 0f..12f, 11) { water = it }
        Text("Symptoms", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CycleEngine.allSymptomOptions.forEach { (key, label) ->
                FilterChip(
                    selected = key in symptoms,
                    onClick = { symptoms = if (key in symptoms) symptoms - key else symptoms + key },
                    label = { Text(label, modifier = Modifier.padding(vertical = 8.dp)) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HealthColors.period, selectedLabelColor = Color.White),
                    border = null
                )
            }
        }
        OutlinedTextField(custom, { custom = it }, label = { Text("Something else?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(support, { support = it }, label = { Text("What would help? (Idriss sees this only if you share it)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it }, label = { Text("Private note") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                val all = symptoms.toList() + listOfNotNull(custom.trim().takeIf { it.isNotEmpty() }?.let { CycleEngine.CUSTOM_SYMPTOM_PREFIX + it })
                onSave(pain.toInt(), energy.toInt(), (sleep * 2).roundToInt() / 2.0, water.toInt(), all, support, note)
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cycle_save_comfort_btn")
        ) { Text("Save") }
    }
}

@Composable
private fun SliderRow(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    Column {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(v, onChange, valueRange = range, steps = steps)
    }
}

/** Idriss's view: only the categories Imane chose to share, plus kind suggestions. */
@Composable
private fun PartnerCycleView(uiState: UniverseUiState) {
    val view = uiState.idrissCycleView
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            if (!view.sharedAny) {
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Imane keeps her cycle private", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text("Ask her how her day is going instead.", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            } else {
                Text("Shared by Imane", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GroupedCard {
                    var first = true
                    fun sep() { first = false }
                    view.estimatedPhase?.let {
                        InfoRow("Phase", it.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }); sep()
                    }
                    view.estimatedNextPeriodStart?.let {
                        if (!first) RowDivider()
                        InfoRow("Next period (est.)", "${pretty(it)}  ±${view.uncertaintyDays ?: 3} d", HealthColors.period); sep()
                    }
                    view.sharedSymptoms?.takeIf { it.isNotEmpty() }?.let { s ->
                        if (!first) RowDivider()
                        InfoRow("Today", s.joinToString(", ") { CycleEngine.symptomLabel(it) }); sep()
                    }
                    view.supportRequest?.let {
                        if (!first) RowDivider()
                        InfoRow("She'd like", it)
                    }
                }
            }
        }
        if (view.sharedAny && view.supportiveTips.isNotEmpty()) {
            item {
                Text("Ways to support her", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GroupedCard {
                    view.supportiveTips.forEachIndexed { i, tip ->
                        if (i > 0) RowDivider()
                        Text(tip, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(16.dp))
                    }
                }
            }
        }
        item {
            Text(view.disclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

// ---------- iOS grouped list building blocks ----------

@Composable
fun GroupedCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@Composable
fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else valueColor,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun Legend(filled: Color? = null, dashed: Color? = null, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(12.dp).clip(CircleShape).background(filled ?: Color.Transparent)
                .then(if (dashed != null) Modifier.drawBehind {
                    drawCircle(dashed, radius = size.minDimension / 2 - 1f, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f))))
                } else Modifier)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
