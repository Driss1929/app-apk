package com.aistudio.i2universe.ui.screens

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
    var selectedDeck by remember { mutableStateOf("movies") }
    val deckCards = extras.swipeDecks[selectedDeck].orEmpty()
    val myVotes = uiState.raw.swipeVotes[selectedDeck]?.get(uiState.viewer).orEmpty()
    val partnerVotes = uiState.raw.swipeVotes[selectedDeck]?.get(uiState.partner).orEmpty()
    val matches = deckCards.filter { myVotes[it.id] == "yes" && partnerVotes[it.id] == "yes" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Swipe to Match", "Discover mutual picks cleanly")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(extras.swipeDecks.keys.toList()) { key ->
                    FilterChip(selected = selectedDeck == key, onClick = { selectedDeck = key }, label = { Text(key.replace('_', ' ')) })
                }
            }
        }

        if (matches.isNotEmpty()) {
            item {
                WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Text("💞 Mutual Matches in $selectedDeck:", style = MaterialTheme.typography.titleSmall)
                    matches.forEach { m -> Text("${m.emoji} ${m.title}", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        val nextCard = deckCards.firstOrNull { it.id !in myVotes }
        item {
            WarmElevatedCard {
                if (nextCard != null) {
                    Text("${nextCard.emoji} ${nextCard.title}", style = MaterialTheme.typography.headlineSmall)
                    Text(nextCard.subtitle, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.repo.swipeVote(uiState.viewer, selectedDeck, nextCard.id, "no") },
                            modifier = Modifier.weight(1f)
                        ) { Text("Pass") }
                        Button(
                            onClick = { viewModel.repo.swipeVote(uiState.viewer, selectedDeck, nextCard.id, "yes") },
                            modifier = Modifier.weight(1f)
                        ) { Text("❤️ Yes!") }
                    }
                } else {
                    Text("You swiped through all cards in $selectedDeck!", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item { SectionHeader("36 Closeness Questions", "3 progressive sets for deep conversations") }
        items(extras.the36Questions, key = { it.number }) { q ->
            WarmElevatedCard {
                PillBadge(text = "Set ${q.set} • #${q.number}")
                Spacer(Modifier.height(6.dp))
                Text(pickText(uiState.lang, q.en, q.fr, q.darija), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
