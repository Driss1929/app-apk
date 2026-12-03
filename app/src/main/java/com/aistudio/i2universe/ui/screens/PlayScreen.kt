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
    var subTab by remember { mutableStateOf("journey") }
    val allTabs = buildList {
        add("journey" to "50 Chapters")
        add("daily" to "Daily & Challenges")
        if (uiState.experienceMode != ExperienceMode.SIMPLE) {
            add("games" to "Games")
            add("court" to "Love Court")
            add("pet" to "Pet & Home")
            add("36q" to "36Q & Swipes")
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
            "journey" -> JourneyTab(uiState, onOpenChapter, onOpenFinalReport)
            "daily" -> DailyAndChallengesTab(uiState, viewModel)
            "games" -> GamesTab(uiState, viewModel)
            "court" -> LoveCourtTab(uiState, viewModel)
            "pet" -> PetAndHomeTab(uiState, viewModel)
            "36q" -> Questions36AndSwipeTab(uiState, viewModel)
        }
    }
}

@Composable
private fun JourneyTab(
    uiState: UniverseUiState,
    onOpenChapter: (Int) -> Unit,
    onOpenFinalReport: () -> Unit
) {
    val completed = uiState.raw.chapterProgress.values.count { it.resultsUnlocked }
    val copy = uiState.lang

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WarmElevatedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("50-Chapter Adventure", style = MaterialTheme.typography.headlineSmall)
                        Text("$completed / 50 Chapters Completed • 1,540 total prompts", style = MaterialTheme.typography.bodySmall)
                    }
                    FilledTonalButton(onClick = onOpenFinalReport, modifier = Modifier.testTag("open_final_report_btn")) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Final Report")
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (completed / 50f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(uiState.chapters, key = { it.chapterNumber }) { ch ->
            val prog = uiState.raw.chapterProgress[ch.chapterNumber] ?: ChapterProgress(
                chapterNumber = ch.chapterNumber,
                isUnlocked = ch.chapterNumber == 1
            )
            val title = pickText(copy, ch.titleEn, ch.titleFr, ch.titleDarija)
            val sub = pickText(copy, ch.subtitleEn, ch.subtitleFr, ch.subtitleDarija)
            val myDone = if (uiState.viewer == PartnerUsername.IDRISS) prog.idrissCompleted else prog.imaneCompleted
            val badge = when {
                prog.resultsUnlocked -> "✅ Comparison Ready"
                myDone -> "⏳ Waiting for ${uiState.partner.displayName}"
                prog.isUnlocked -> "✨ Unlocked"
                else -> "🔒 Locked"
            }

            WarmElevatedCard(
                onClick = if (prog.isUnlocked) ({ onOpenChapter(ch.chapterNumber) }) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chapter ${ch.chapterNumber} • $title", style = MaterialTheme.typography.titleMedium)
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (prog.isUnlocked) {
                        FilledTonalButton(
                            onClick = { onOpenChapter(ch.chapterNumber) },
                            modifier = Modifier.testTag("open_chapter_${ch.chapterNumber}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (prog.resultsUnlocked) "Report" else if (myDone) "Status" else "Start")
                        }
                    } else {
                        Icon(Icons.Filled.Lock, contentDescription = "Locked chapter", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(6.dp))
                PillBadge(text = badge)
            }
        }
    }
}

@Composable
private fun DailyAndChallengesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val todayKey = LocalDate.now().toString()
    val dailyQ = uiState.currentDailyQuestion
    val dailyMap = uiState.raw.dailyAnswers[todayKey].orEmpty()
    val myDaily = dailyMap[uiState.viewer]
    val partnerDaily = dailyMap[uiState.partner]
    var answerInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WarmElevatedCard {
                SectionHeader("Daily Couple Question", "Pool of 370 prompts • Revealed once both answer")
                Spacer(Modifier.height(8.dp))
                if (dailyQ != null) {
                    Text(
                        pickText(uiState.lang, dailyQ.promptEn, dailyQ.promptFr, dailyQ.promptDarija),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (myDaily.isNullOrBlank()) {
                    OutlinedTextField(answerInput, { answerInput = it }, label = { Text("Your reflection") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.repo.submitDailyAnswer(uiState.viewer, todayKey, answerInput); answerInput = "" },
                        enabled = answerInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Seal My Daily Answer") }
                } else {
                    Text("Your answer: $myDaily", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    if (!partnerDaily.isNullOrBlank()) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                            Text("${uiState.partner.displayName}: $partnerDaily", modifier = Modifier.padding(12.dp))
                        }
                    } else {
                        Text("🔒 ${uiState.partner.displayName}'s answer unlocks when both submit today.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            val chall = uiState.currentChallenge
            val doneList = chall?.let { uiState.raw.completedChallenges[it.challengeKey].orEmpty() }.orEmpty()
            WarmElevatedCard {
                SectionHeader("Today's Surprise Challenge", "370 gentle relationship dares")
                Spacer(Modifier.height(8.dp))
                if (chall != null) {
                    Text(pickText(uiState.lang, chall.titleEn, chall.titleFr, chall.titleDarija), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(pickText(uiState.lang, chall.promptEn, chall.promptFr, chall.promptDarija), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    val mineDone = uiState.viewer in doneList
                    Button(
                        onClick = { viewModel.repo.toggleChallengeCompletion(uiState.viewer, chall.challengeKey) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (mineDone) "✅ Completed by ${uiState.viewer.displayName}" else "Mark Done (+12 XP)")
                    }
                }
            }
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
            SectionHeader("Multiplayer Games", "Turn-validated with secret partner redaction")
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
                SectionHeader("Playful Love Court", "Lighthearted debates solved with mint tea & fairness")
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
                SectionHeader("Virtual Riad & Olive Garden", "8 rooms • Mood: ${home.lightingMood}")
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
                SectionHeader("Blind Dream Home Builder", "Submit independent blueprints & compare")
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
            SectionHeader("Swipe-to-Match Decks", "Discover mutual picks cleanly")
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
