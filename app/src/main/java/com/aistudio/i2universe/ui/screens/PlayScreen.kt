package com.aistudio.i2universe.ui.screens

import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.ui.components.*
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate

@Composable
fun PlayScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    onOpenChapter: (Int) -> Unit,
    onOpenFinalReport: () -> Unit
) {
    var subTab by remember { mutableStateOf("today") }
    val allTabs = buildList {
        add("today" to "Today")
        add("journey" to "Journey")
        if (uiState.experienceMode != ExperienceMode.SIMPLE) {
            add("36q" to "36 Questions")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTabStrip(
            tabs = allTabs,
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        when (subTab) {
            "today" -> PlayTodayTab(uiState, viewModel, onOpenChapter)
            "journey" -> JourneyPathTab(uiState, onOpenChapter, onOpenFinalReport)
            "36q" -> Questions36AndSwipeTab(uiState, viewModel)
        }
    }
}

@Composable
private fun Questions36AndSwipeTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val extras = uiState.extras ?: return
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedDeck by remember { mutableStateOf(extras.swipeDecks.keys.firstOrNull() ?: "movies") }
    val deckCards = extras.swipeDecks[selectedDeck].orEmpty()
    val myVotes = uiState.raw.swipeVotes[selectedDeck]?.get(uiState.viewer).orEmpty()
    val partnerVotes = uiState.raw.swipeVotes[selectedDeck]?.get(uiState.partner).orEmpty()
    val matches = deckCards.filter { myVotes[it.id] == "yes" && partnerVotes[it.id] == "yes" }
    val questions = extras.the36Questions
    var qIndex by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val q = questions.getOrNull(qIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0)))

    @Composable
    fun Header(t: String) = Text(t.uppercase(), style = MaterialTheme.typography.labelMedium, color = muted,
        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        // ---------- 36 Questions: one at a time ----------
        if (q != null) item {
            Header("36 questions · set ${q.set} of 3")
            GroupedCard {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Question ${q.number}", style = MaterialTheme.typography.labelLarge, color = accent)
                    Spacer(Modifier.height(12.dp))
                    Text(pickText(uiState.lang, q.en, q.fr, q.darija), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(20.dp))
                    LinearProgressIndicator(progress = { (qIndex + 1f) / questions.size }, modifier = Modifier.fillMaxWidth(), drawStopIndicator = {})
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { qIndex-- }, enabled = qIndex > 0) { Text("Previous") }
                        Text("${qIndex + 1} of ${questions.size}", style = MaterialTheme.typography.bodySmall, color = muted,
                            modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Button(onClick = { qIndex++ }, enabled = qIndex < questions.lastIndex) { Text("Next") }
                    }
                }
            }
            Text("Take turns answering out loud. Sets get deeper as you go.", style = MaterialTheme.typography.bodySmall, color = muted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
        }
        item {
            Header("Jump to a set")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                (1..3).forEach { set ->
                    val first = questions.indexOfFirst { it.set == set }
                    SegmentedButton(selected = q?.set == set, onClick = { if (first >= 0) qIndex = first },
                        shape = SegmentedButtonDefaults.itemShape(set - 1, 3), icon = {}) { Text("Set $set") }
                }
            }
        }

        // ---------- Swipe to match ----------
        item {
            Header("Pick together")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(extras.swipeDecks.keys.toList()) { key ->
                    FilterChip(selected = selectedDeck == key, onClick = { selectedDeck = key },
                        label = { Text(key.replace('_', ' ').replaceFirstChar { it.uppercase() }) })
                }
            }
        }
        val nextCard = deckCards.firstOrNull { it.id !in myVotes }
        item {
            GroupedCard {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (nextCard != null) {
                        Text(nextCard.emoji, style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(nextCard.title, style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Text(nextCard.subtitle, style = MaterialTheme.typography.bodyMedium, color = muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            FilledTonalIconButton(onClick = { viewModel.repo.swipeVote(uiState.viewer, selectedDeck, nextCard.id, "no") }, modifier = Modifier.size(64.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Pass", modifier = Modifier.size(28.dp))
                            }
                            FilledIconButton(onClick = { viewModel.repo.swipeVote(uiState.viewer, selectedDeck, nextCard.id, "yes") }, modifier = Modifier.size(64.dp)) {
                                Icon(Icons.Filled.Favorite, contentDescription = "Yes", modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("${myVotes.size} of ${deckCards.size} picked", style = MaterialTheme.typography.bodySmall, color = muted)
                    } else {
                        Text("You've been through every card in this deck.", style = MaterialTheme.typography.bodyLarge, color = muted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
        if (matches.isNotEmpty()) item {
            Header("You both said yes · ${matches.size}")
            GroupedCard {
                matches.forEachIndexed { i, m ->
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(m.emoji, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(12.dp))
                        Text(m.title, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
