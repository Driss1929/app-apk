package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.CalendarAgenda
import com.aistudio.i2universe.ui.components.QrAndExportHelper
import com.aistudio.i2universe.ui.components.RamadanModeCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** iOS system colours per event category. */
private fun categoryColor(key: String): Color = when (key) {
    "date" -> Color(0xFFFF2D55)
    "anniversary" -> Color(0xFFAF52DE)
    "trip" -> Color(0xFF007AFF)
    "work" -> Color(0xFF8E8E93)
    "study" -> Color(0xFF34C759)
    else -> Color(0xFFFF9500)
}

private val dayHeader: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** TimeTree-style shared calendar: month grid with dots, the selected day's agenda, then upcoming. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerCalendarTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val context = LocalContext.current
    val viewer = uiState.viewer
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(today) }
    var showNew by remember { mutableStateOf(false) }
    val visible = remember(uiState.raw.calendar, viewer) { CalendarAgenda.visibleTo(uiState.raw.calendar, viewer) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // ---------- Month ----------
            item {
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f).padding(start = 4.dp)
                            )
                            if (month != YearMonth.now()) {
                                TextButton(onClick = { month = YearMonth.now(); selected = today }) { Text("Today") }
                            }
                            IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Filled.ChevronLeft, "Previous month") }
                            IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Filled.ChevronRight, "Next month") }
                            IconButton(
                                onClick = {
                                    val ok = QrAndExportHelper.exportCalendarIcs(context, uiState.raw.calendar, viewer)
                                    viewModel.showBanner(if (ok) "Calendar exported (.ics)." else "Couldn't export the calendar.")
                                },
                                modifier = Modifier.testTag("export_calendar_ics_btn")
                            ) { Icon(Icons.Filled.IosShare, "Export calendar", tint = MaterialTheme.colorScheme.primary) }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            }
                        }
                        val blanks = month.atDay(1).dayOfWeek.value - 1
                        val days: List<LocalDate?> = List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
                        days.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth()) {
                                week.forEach { d ->
                                    if (d == null) Spacer(Modifier.weight(1f).height(48.dp)) else {
                                        val dayEvents = CalendarAgenda.on(visible, d)
                                        val isSel = d == selected
                                        val isToday = d == today
                                        Column(
                                            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { selected = d },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                Modifier.size(30.dp).clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSel -> MaterialTheme.colorScheme.primary
                                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                                            else -> Color.Transparent
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "${d.dayOfMonth}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isToday || isSel) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = when {
                                                        isSel -> MaterialTheme.colorScheme.onPrimary
                                                        isToday -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp).padding(top = 2.dp)) {
                                                dayEvents.take(3).forEach { v ->
                                                    Box(
                                                        Modifier.size(4.dp).clip(CircleShape)
                                                            .background(if (v.masked) MaterialTheme.colorScheme.outline else categoryColor(v.event.category))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }

            // ---------- Selected day ----------
            item {
                val dayEvents = CalendarAgenda.on(visible, selected)
                Text(
                    if (selected == today) "Today" else selected.format(dayHeader),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                if (dayEvents.isEmpty()) {
                    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Nothing planned", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f))
                            TextButton(onClick = { showNew = true }) { Text("Add event") }
                        }
                    }
                } else {
                    GroupedCard {
                        dayEvents.forEachIndexed { i, v ->
                            if (i > 0) RowDivider()
                            AgendaRow(v, uiState, onAddToPhone = {
                                QrAndExportHelper.launchSystemCalendarInsert(context, v.event.copy(title = v.title))
                            })
                        }
                    }
                }
            }

            // ---------- Coming up ----------
            val groups = CalendarAgenda.upcoming(visible, selected)
            if (groups.isNotEmpty()) {
                item {
                    Text("Coming up", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    GroupedCard {
                        groups.forEachIndexed { gi, (date, list) ->
                            if (gi > 0) RowDivider()
                            Text(
                                date.format(dayHeader).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp)
                            )
                            list.forEach { v ->
                                AgendaRow(v, uiState, onAddToPhone = {
                                    QrAndExportHelper.launchSystemCalendarInsert(context, v.event.copy(title = v.title))
                                })
                            }
                        }
                    }
                }
            }

            // ---------- Ramadan ----------
            item {
                RamadanModeCard(
                    viewer = viewer,
                    ramadanEnabled = uiState.raw.workspace.ramadanMode[viewer] == true,
                    goals = uiState.raw.ramadanGoals,
                    onToggleRamadanMode = { viewModel.repo.setRamadanMode(viewer, it) },
                    onAddGoal = { viewModel.repo.addRamadanGoal(viewer, it) },
                    onToggleGoal = { viewModel.repo.toggleRamadanGoal(it) }
                )
            }
        }

        FloatingActionButton(
            onClick = { showNew = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("calendar_add_event_btn")
        ) { Icon(Icons.Filled.Add, contentDescription = "New event") }
    }

    if (showNew) {
        ModalBottomSheet(onDismissRequest = { showNew = false }) {
            NewEventForm(defaultDate = selected) { title, date, time, category, privacy ->
                viewModel.repo.addCalendarEvent(viewer, title, date, time, category, privacy)
                viewModel.showBanner(
                    when (privacy) {
                        "private" -> "Saved. Only you can see it."
                        "busy_only" -> "Saved. ${uiState.partner.displayName} sees it as Busy."
                        else -> "Added to your shared calendar."
                    }
                )
                showNew = false
            }
        }
    }
}

@Composable
private fun AgendaRow(v: CalendarAgenda.Visible, uiState: UniverseUiState, onAddToPhone: () -> Unit) {
    val color = if (v.masked) MaterialTheme.colorScheme.outline else categoryColor(v.event.category)
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(Modifier.width(12.dp))
        Text(v.event.timeStr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
        Column(Modifier.weight(1f)) {
            Text(v.title, style = MaterialTheme.typography.bodyLarge)
            val who = if (v.event.ownerUsername == uiState.viewer) "You" else v.event.ownerUsername.displayName
            val tags = buildList {
                add(who)
                if (!v.masked) add(CalendarAgenda.categoryLabel(v.event.category))
                if (v.event.ownerUsername == uiState.viewer && v.event.privacy == "private") add("Private")
                if (v.event.ownerUsername == uiState.viewer && v.event.privacy == "busy_only") add("Shown as Busy")
            }
            Text(tags.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!v.masked) {
            IconButton(onClick = onAddToPhone) {
                Icon(Icons.Filled.EventAvailable, contentDescription = "Add to phone calendar", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewEventForm(defaultDate: LocalDate, onSave: (String, String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(defaultDate.toString()) }
    var time by remember { mutableStateOf("19:30") }
    var category by remember { mutableStateOf("date") }
    var privacy by remember { mutableStateOf("shared") }
    val dateOk = runCatching { LocalDate.parse(date.trim()) }.isSuccess
    val timeOk = Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(time.trim())
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("New event", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(title, { title = it }, placeholder = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, isError = !dateOk, modifier = Modifier.weight(1.4f))
            OutlinedTextField(time, { time = it }, label = { Text("Time") }, singleLine = true, isError = !timeOk, modifier = Modifier.weight(1f))
        }
        Text("Category", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CalendarAgenda.categories.forEach { (k, l) ->
                FilterChip(
                    selected = category == k,
                    onClick = { category = k },
                    label = { Text(l) },
                    leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(categoryColor(k))) }
                )
            }
        }
        Text("Who can see it", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val opts = listOf("shared" to "Shared", "busy_only" to "Busy only", "private" to "Only me")
            opts.forEachIndexed { i, (k, l) ->
                SegmentedButton(
                    selected = privacy == k,
                    onClick = { privacy = k },
                    shape = SegmentedButtonDefaults.itemShape(i, opts.size)
                ) { Text(l) }
            }
        }
        Button(
            onClick = { onSave(title.trim(), date.trim(), time.trim(), category, privacy) },
            enabled = title.isNotBlank() && dateOk && timeOk,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Add") }
    }
}
