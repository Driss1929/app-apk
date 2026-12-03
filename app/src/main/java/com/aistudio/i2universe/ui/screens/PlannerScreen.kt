package com.aistudio.i2universe.ui.screens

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

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Shared Lists")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("task" to "Tasks", "grocery" to "Grocery", "packing" to "Packing").forEach { (k, lbl) ->
                        FilterChip(selected = listType == k, onClick = { listType = k }, label = { Text(lbl) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(itemTitle, { itemTitle = it }, label = { Text("New item") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.repo.addTask(uiState.viewer, itemTitle, listType); itemTitle = "" }, enabled = itemTitle.isNotBlank()) { Text("Add") }
                }
            }
        }
        items(uiState.raw.tasks.filter { it.listType == listType }, key = { it.id }) { t ->
            WarmElevatedCard(onClick = { viewModel.repo.toggleTask(t.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = t.completed, onCheckedChange = { viewModel.repo.toggleTask(t.id) })
                    Text(t.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Sticky Notes")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(noteTitle, { noteTitle = it }, label = { Text("Note Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(noteContent, { noteContent = it }, label = { Text("Content") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.addNote(uiState.viewer, noteTitle, noteContent); noteTitle = ""; noteContent = "" },
                    enabled = noteTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pin Note") }
            }
        }
        items(uiState.raw.notes, key = { it.id }) { n ->
            WarmElevatedCard {
                Text(n.title, style = MaterialTheme.typography.titleSmall)
                if (n.content.isNotBlank()) Text(n.content, style = MaterialTheme.typography.bodyMedium)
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
    var placeTitle by remember { mutableStateOf("") }
    var placeCity by remember { mutableStateOf("") }

    var tripDest by remember { mutableStateOf("") }
    var tripStart by remember { mutableStateOf(LocalDate.now().plusDays(14).toString()) }
    var tripEnd by remember { mutableStateOf(LocalDate.now().plusDays(18).toString()) }
    var tripBudget by remember { mutableStateOf("") }
    var tripNotes by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("City Passport", "${visited.size} / ${cities.size} cities stamped")
                Spacer(Modifier.height(8.dp))
                cities.forEach { c ->
                    val checked = c.slug in visited
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { viewModel.repo.toggleMoroccoVisited(c.slug) }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { viewModel.repo.toggleMoroccoVisited(c.slug) })
                        Column {
                            Text("${c.emoji} ${c.name} (${c.region})", fontWeight = FontWeight.Medium)
                            Text(if (uiState.lang == LanguageCode.DARIJA) c.highlightDarija else c.highlightEn, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Food Checklist", "${tried.size} / ${dishes.size} dishes tasted")
                dishes.forEach { d ->
                    val checked = d.id in tried
                    Row(modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { viewModel.repo.toggleMoroccoDish(d.id) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checked, onCheckedChange = { viewModel.repo.toggleMoroccoDish(d.id) })
                        Text("${d.emoji} ${d.name} · ${d.regionNote}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Trips", "Plan future getaways, dates & MAD budget")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(tripDest, { tripDest = it }, label = { Text("Destination (e.g., Chefchaouen)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(tripStart, { tripStart = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(tripEnd, { tripEnd = it }, label = { Text("End Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(tripBudget, { tripBudget = it }, label = { Text("Budget (MAD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(tripNotes, { tripNotes = it }, label = { Text("Itinerary notes") }, singleLine = true, modifier = Modifier.weight(1.4f))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.repo.addTravelPlan(
                            actor = uiState.viewer,
                            destination = tripDest,
                            startDate = tripStart,
                            endDate = tripEnd,
                            budgetMad = tripBudget.toDoubleOrNull() ?: 0.0,
                            notes = tripNotes
                        )
                        tripDest = ""
                        tripBudget = ""
                        tripNotes = ""
                        viewModel.showBanner("Trip itinerary added.")
                    },
                    enabled = tripDest.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("add_travel_plan_btn")
                ) { Text("Save Trip Itinerary") }
                if (uiState.raw.travelPlans.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    uiState.raw.travelPlans.forEach { tp ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                "🧳 ${tp.destination} (${tp.startDate} → ${tp.endDate})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Budget: ${tp.estimatedBudgetMad.toInt()} MAD • ${tp.notes.ifBlank { "No notes" }} • by ${tp.createdBy.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Places")
                OutlinedTextField(placeTitle, { placeTitle = it }, label = { Text("Meaningful Spot") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(placeCity, { placeCity = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = { viewModel.repo.addLoveMapPlace(uiState.viewer, placeTitle, placeCity, 33.5731, -7.5898, ""); placeTitle = ""; placeCity = "" },
                        enabled = placeTitle.isNotBlank() && placeCity.isNotBlank()
                    ) { Text("Pin") }
                }
                uiState.raw.loveMapPlaces.forEach { p ->
                    Text("${p.title}, ${p.city} · ${p.visitedDate}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item {
        }
    }
}
