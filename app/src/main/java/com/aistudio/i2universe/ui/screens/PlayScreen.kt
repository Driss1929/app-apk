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
            add("games" to "Games")
            add("court" to "Love Court")
            add("pet" to "Pet & Home")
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
            "games" -> GamesTab(uiState, viewModel)
            "court" -> LoveCourtTab(uiState, viewModel)
            "pet" -> PetAndHomeTab(uiState, viewModel)
            "36q" -> Questions36AndSwipeTab(uiState, viewModel)
        }
    }
}

@Composable
private fun GamesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Games", "Turn-validated with secret partner redaction")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameEngine.supportedGames) { gm ->
                    FilledTonalButton(
                        onClick = { viewModel.repo.startNewGame(uiState.viewer, gm.type) },
                        modifier = Modifier.testTag("start_game_${gm.type}")
                    ) {
                        Text("${gm.emoji} ${gm.title}")
                    }
                }
            }
        }

        if (uiState.visibleGames.isEmpty()) {
            item {
                WarmElevatedCard { Text("Pick any game above to start playing together!") }
            }
        }

        items(uiState.visibleGames, key = { it.id }) { session ->
            GameBoardCard(
                session = session,
                viewer = uiState.viewer,
                onMove = { payload -> viewModel.repo.makeGameMove(uiState.viewer, session.id, payload) }
            )
        }
    }
}

@Composable
private fun LoveCourtTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var title by remember { mutableStateOf("") }
    var charge by remember { mutableStateOf("") }
    var defenseInputs by remember { mutableStateOf(mapOf<Long, String>()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WarmElevatedCard {
                SectionHeader("Love Court", "Lighthearted debates solved with mint tea & fairness")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(title, { title = it }, label = { Text("Case Title (e.g. Blanket Monopoly)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(charge, { charge = it }, label = { Text("Playful Charge") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.fileCourtCase(uiState.viewer, title, charge); title = ""; charge = "" },
                    enabled = title.isNotBlank() && charge.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("File Case") }
            }
        }
        items(uiState.raw.courtCases, key = { it.id }) { c ->
            WarmElevatedCard {
                Text("⚖️ ${c.title}", style = MaterialTheme.typography.titleMedium)
                Text("Filed by ${c.filedBy.displayName}: ${c.charge}", style = MaterialTheme.typography.bodyMedium)
                if (c.evidenceIdriss.isNotBlank()) Text("Idriss says: ${c.evidenceIdriss}", style = MaterialTheme.typography.bodySmall)
                if (c.evidenceImane.isNotBlank()) Text("Imane says: ${c.evidenceImane}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                if (c.verdict != null) {
                    PillBadge(text = "Verdict: ${c.verdict.replace('_', ' ')}")
                } else {
                    val txt = defenseInputs[c.id].orEmpty()
                    OutlinedTextField(
                        value = txt,
                        onValueChange = { defenseInputs = defenseInputs + (c.id to it) },
                        label = { Text("Add your statement") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("guilty_of_cuteness" to "Guilty of Cuteness", "tea_truce" to "Mint Tea Truce").forEach { (vKey, vLbl) ->
                            FilledTonalButton(
                                onClick = {
                                    viewModel.repo.respondCourtCase(uiState.viewer, c.id, txt, vKey)
                                    defenseInputs = defenseInputs - c.id
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(vLbl, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PetAndHomeTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val pet = uiState.raw.pet
    val home = uiState.raw.virtualHome
    var petName by remember { mutableStateOf("Mochi") }
    var dreamLoc by remember { mutableStateOf("") }
    var dreamStyle by remember { mutableStateOf("") }
    var dreamMust by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WarmElevatedCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Pets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Co-Pet Sanctuary (Gentle >= 35% floor)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                if (!pet.adopted) {
                    OutlinedTextField(petName, { petName = it }, label = { Text("Pet Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.repo.interactPet(uiState.viewer, "adopt", petName, "fennec") }, modifier = Modifier.fillMaxWidth()) {
                        Text("🦊 Adopt Sahara Fennec Together")
                    }
                } else {
                    Text("${pet.name} (${pet.species}) • Level ${pet.level} • XP ${pet.xp}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("😊 Happiness ${pet.happiness}% • ⚡ Energy ${pet.energy}% • 🥣 Fullness ${pet.fullness}%", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { viewModel.repo.interactPet(uiState.viewer, "feed") }, modifier = Modifier.weight(1f)) { Text("🍓 Feed") }
                        Button(onClick = { viewModel.repo.interactPet(uiState.viewer, "play") }, modifier = Modifier.weight(1f)) { Text("🧶 Play") }
                        Button(onClick = { viewModel.repo.interactPet(uiState.viewer, "rest") }, modifier = Modifier.weight(1f)) { Text("🌙 Rest") }
                    }
                }
            }
        }

        item {
            WarmElevatedCard {
                SectionHeader("Our Home & Garden", "8 rooms • Mood: ${home.lightingMood}")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("living_room", "kitchen", "tea_terrace", "courtyard", "library", "stargazing_roof", "memory_gallery", "bedroom")) { room ->
                        FilterChip(
                            selected = home.activeRoom == room,
                            onClick = { viewModel.repo.updateVirtualHome(uiState.viewer, room = room) },
                            label = { Text(room.replace('_', ' ')) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("🏮 Brass Lantern" to "🏮", "🫖 Tea Tray" to "🫖", "🪴 Olive Pot" to "🪴", "🛋️ Cozy Pouf" to "🛋️")) { (lbl, em) ->
                        AssistChip(
                            onClick = {
                                viewModel.repo.updateVirtualHome(
                                    uiState.viewer,
                                    addItem = PlacedHomeItem("${System.currentTimeMillis()}", home.activeRoom, lbl, em)
                                )
                            },
                            label = { Text("+ $lbl") }
                        )
                    }
                }
                val itemsInRoom = home.placedItems.filter { it.room == home.activeRoom }
                if (itemsInRoom.isNotEmpty()) {
                    Text("Placed here: ${itemsInRoom.joinToString("  ") { it.item }}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(10.dp))
                home.gardenPlants.forEach { plant ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("🌿 ${plant.name}: ${plant.growthPct}%", style = MaterialTheme.typography.bodyMedium)
                        FilledTonalButton(onClick = { viewModel.repo.updateVirtualHome(uiState.viewer, waterPlantId = plant.id) }) {
                            Text("💧 Water")
                        }
                    }
                }
            }
        }

        item {
            WarmElevatedCard {
                SectionHeader("Dream Home", "Submit independent blueprints & compare")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(dreamLoc, { dreamLoc = it }, label = { Text("Dream Neighborhood / City") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(dreamStyle, { dreamStyle = it }, label = { Text("Architectural Style") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(dreamMust, { dreamMust = it }, label = { Text("Non-Negotiable Feature") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.repo.updateVirtualHome(uiState.viewer, dreamProposal = DreamHomeProposal(dreamLoc, dreamStyle, dreamMust))
                        dreamLoc = ""; dreamStyle = ""; dreamMust = ""
                    },
                    enabled = dreamLoc.isNotBlank() && dreamStyle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Seal Blueprint") }
                if (home.dreamHomeProposals.size == 2) {
                    Spacer(Modifier.height(8.dp))
                    home.dreamHomeProposals.forEach { (who, prop) ->
                        Text("${who.displayName}: ${prop.location} • ${prop.style} • ${prop.mustHave}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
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
