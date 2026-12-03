package com.aistudio.i2universe.ui.screens

import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.ui.components.DecisionsProsConsCard
import com.aistudio.i2universe.ui.components.PillBadge
import com.aistudio.i2universe.ui.components.QrAndExportHelper
import com.aistudio.i2universe.ui.components.RamadanModeCard
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.SubTabStrip
import com.aistudio.i2universe.ui.components.SubscriptionsAndSavingsCard
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate

@Composable
fun PlannerScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel
) {
    var subTab by remember { mutableStateOf("calendar") }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTabStrip(
            tabs = listOf(
                "calendar" to "Calendar",
                "tasks" to "Lists",
                "morocco" to "Map"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        when (subTab) {
            "calendar" -> PlannerCalendarTab(uiState, viewModel)
            "tasks" -> ListsAndNotesTab(uiState, viewModel)
            "morocco" -> MoroccoAndMapTab(uiState, viewModel)
        }
    }
}

@Composable
private fun ListsAndNotesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var listType by remember { mutableStateOf("task") }
    var itemTitle by remember { mutableStateOf("") }
    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val types = listOf("task" to "Tasks", "grocery" to "Groceries", "packing" to "Packing")
    val all = uiState.raw.tasks.filter { it.listType == listType }
    val open = all.filter { !it.completed }
    val done = all.filter { it.completed }

    @Composable
    fun Header(t: String) = Text(t.uppercase(), style = MaterialTheme.typography.labelMedium, color = muted,
        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))

    @Composable
    fun TaskRow(title: String, completed: Boolean, onToggle: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Checkbox, onClick = onToggle).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (completed) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = if (completed) "Done" else "Not done",
                tint = if (completed) accent else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (completed) muted else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (completed) androidx.compose.ui.text.style.TextDecoration.LineThrough else null, modifier = Modifier.weight(1f))
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                types.forEachIndexed { i, (k, lbl) ->
                    SegmentedButton(selected = listType == k, onClick = { listType = k },
                        shape = SegmentedButtonDefaults.itemShape(i, types.size), icon = {}) { Text(lbl) }
                }
            }
        }
        item {
            Header("${types.first { it.first == listType }.second} · ${open.size} to do")
            GroupedCard {
                open.forEachIndexed { i, t ->
                    if (i > 0) RowDivider()
                    TaskRow(t.title, false) { viewModel.repo.toggleTask(t.id) }
                }
                if (open.isNotEmpty()) RowDivider()
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AddCircle, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = itemTitle, onValueChange = { itemTitle = it }, singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                        decorationBox = { inner -> if (itemTitle.isEmpty()) Text("New item", style = MaterialTheme.typography.bodyLarge, color = muted); inner() }
                    )
                    TextButton(onClick = { viewModel.repo.addTask(uiState.viewer, itemTitle.trim(), listType); itemTitle = "" }, enabled = itemTitle.isNotBlank()) { Text("Add") }
                }
            }
        }
        if (done.isNotEmpty()) item {
            Header("Completed · ${done.size}")
            GroupedCard {
                done.forEachIndexed { i, t ->
                    if (i > 0) RowDivider()
                    TaskRow(t.title, true) { viewModel.repo.toggleTask(t.id) }
                }
            }
        }
        item {
            Header("Notes")
            GroupedCard {
                uiState.raw.notes.forEachIndexed { i, n ->
                    if (i > 0) RowDivider()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(n.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        if (n.content.isNotBlank()) Text(n.content, style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 3)
                    }
                }
                if (uiState.raw.notes.isNotEmpty()) RowDivider()
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(noteTitle, { noteTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(noteContent, { noteContent = it }, label = { Text("Note") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    TextButton(
                        onClick = { viewModel.repo.addNote(uiState.viewer, noteTitle, noteContent); noteTitle = ""; noteContent = "" },
                        enabled = noteTitle.isNotBlank(), modifier = Modifier.align(Alignment.End)
                    ) { Text("Add note") }
                }
            }
        }
        item {
            DecisionsProsConsCard(
                viewer = uiState.viewer,
                decisions = uiState.raw.decisions,
                onAddDecision = { t, p, c -> viewModel.repo.addDecision(t, p, c) },
                onVote = { id, vote -> viewModel.repo.voteDecision(id, uiState.viewer, vote) }
            )
        }
    }
}

@Composable
private fun MoroccoAndMapTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val cities = uiState.extras?.moroccoCities.orEmpty()
    val dishes = uiState.extras?.moroccoDishes.orEmpty()
    val visited = uiState.raw.connection.moroccoVisitedCities
    val tried = uiState.raw.connection.moroccoTriedDishes
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var placeTitle by remember { mutableStateOf("") }
    var placeCity by remember { mutableStateOf("") }
    var showTripForm by remember { mutableStateOf(false) }
    var tripDest by remember { mutableStateOf("") }
    var tripStart by remember { mutableStateOf(LocalDate.now().plusDays(14).toString()) }
    var tripEnd by remember { mutableStateOf(LocalDate.now().plusDays(18).toString()) }
    var tripBudget by remember { mutableStateOf("") }
    var tripNotes by remember { mutableStateOf("") }

    @Composable
    fun Header(t: String) = Text(t.uppercase(), style = MaterialTheme.typography.labelMedium, color = muted,
        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))

    @Composable
    fun CheckRow(title: String, detail: String, checked: Boolean, onToggle: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Checkbox, onClick = onToggle).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 2)
            }
            Icon(if (checked) Icons.Filled.CheckCircle else Icons.Outlined.Circle, contentDescription = if (checked) "Done" else "Not yet",
                tint = if (checked) accent else MaterialTheme.colorScheme.outline, modifier = Modifier.size(24.dp))
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        // ---------- Trips ----------
        item {
            Header("Trips")
            GroupedCard {
                uiState.raw.travelPlans.forEachIndexed { i, tp ->
                    if (i > 0) RowDivider()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(tp.destination, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(listOfNotNull("${tp.startDate} to ${tp.endDate}", tp.estimatedBudgetMad.takeIf { it > 0 }?.let { "${it.toInt()} MAD" },
                            tp.notes.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                }
                if (uiState.raw.travelPlans.isNotEmpty()) RowDivider()
                if (!showTripForm) {
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { showTripForm = true }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AddCircle, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Plan a trip", style = MaterialTheme.typography.bodyLarge, color = accent)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tripDest, { tripDest = it }, label = { Text("Destination") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(tripStart, { tripStart = it }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(tripEnd, { tripEnd = it }, label = { Text("To") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(tripBudget, { tripBudget = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Budget (MAD)") }, singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(tripNotes, { tripNotes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.align(Alignment.End)) {
                            TextButton(onClick = { showTripForm = false }) { Text("Cancel") }
                            TextButton(
                                onClick = {
                                    viewModel.repo.addTravelPlan(actor = uiState.viewer, destination = tripDest, startDate = tripStart, endDate = tripEnd,
                                        budgetMad = tripBudget.toDoubleOrNull() ?: 0.0, notes = tripNotes)
                                    tripDest = ""; tripBudget = ""; tripNotes = ""; showTripForm = false
                                    viewModel.showBanner("Trip added.")
                                },
                                enabled = tripDest.isNotBlank(),
                                modifier = Modifier.testTag("add_travel_plan_btn")
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }
        // ---------- Places ----------
        item {
            Header("Our places")
            GroupedCard {
                uiState.raw.loveMapPlaces.forEachIndexed { i, p ->
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Place, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.title, style = MaterialTheme.typography.bodyLarge)
                            Text("${p.city} · ${p.visitedDate}", style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                }
                if (uiState.raw.loveMapPlaces.isNotEmpty()) RowDivider()
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(placeTitle, { placeTitle = it }, label = { Text("Place") }, singleLine = true, modifier = Modifier.weight(1.3f))
                    OutlinedTextField(placeCity, { placeCity = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                TextButton(
                    onClick = { viewModel.repo.addLoveMapPlace(uiState.viewer, placeTitle, placeCity, 33.5731, -7.5898, ""); placeTitle = ""; placeCity = "" },
                    enabled = placeTitle.isNotBlank() && placeCity.isNotBlank(),
                    modifier = Modifier.align(Alignment.End).padding(end = 8.dp, bottom = 4.dp)
                ) { Text("Add place") }
            }
        }
        // ---------- Passport ----------
        item {
            Header("City passport · ${visited.size} of ${cities.size}")
            GroupedCard {
                cities.forEachIndexed { i, c ->
                    if (i > 0) RowDivider()
                    CheckRow("${c.emoji} ${c.name}", "${c.region} · ${c.highlightEn}", c.slug in visited) { viewModel.repo.toggleMoroccoVisited(c.slug) }
                }
            }
        }
        item {
            Header("Food to try · ${tried.size} of ${dishes.size}")
            GroupedCard {
                dishes.forEachIndexed { i, d ->
                    if (i > 0) RowDivider()
                    CheckRow("${d.emoji} ${d.name}", d.regionNote, d.id in tried) { viewModel.repo.toggleMoroccoDish(d.id) }
                }
            }
        }
    }
}
