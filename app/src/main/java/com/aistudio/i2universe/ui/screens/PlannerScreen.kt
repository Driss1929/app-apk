package com.aistudio.i2universe.ui.screens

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
import com.aistudio.i2universe.ui.components.DarijaPhrasebookCard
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
                "tasks" to "Lists & Notes",
                "finances" to "Finances & Gifts",
                "dates" to "Dates & Bucket",
                "media" to "Media & Recipes",
                "morocco" to "Morocco & Map"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        when (subTab) {
            "calendar" -> CalendarTab(uiState, viewModel)
            "tasks" -> ListsAndNotesTab(uiState, viewModel)
            "finances" -> FinancesAndGiftsTab(uiState, viewModel)
            "dates" -> DatesAndBucketTab(uiState, viewModel)
            "media" -> MediaAndRecipesTab(uiState, viewModel)
            "morocco" -> MoroccoAndMapTab(uiState, viewModel)
        }
    }
}

@Composable
private fun CalendarTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val context = LocalContext.current
    val dual = remember(uiState.lang) { formatDualCalendarDate(lang = uiState.lang) }
    var title by remember { mutableStateOf("") }
    var dateKey by remember { mutableStateOf(LocalDate.now().toString()) }
    var timeStr by remember { mutableStateOf("19:30") }
    var privacy by remember { mutableStateOf("shared") }

    val visibleEvents = uiState.raw.calendar.filter {
        it.ownerUsername == uiState.viewer || it.privacy != "private"
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dual.gregorian, style = MaterialTheme.typography.titleMedium)
                        Text("Hijri: ${dual.hijri}", style = MaterialTheme.typography.bodySmall)
                    }
                    FilledTonalButton(
                        onClick = {
                            val ok = QrAndExportHelper.exportCalendarIcs(context, uiState.raw.calendar, uiState.viewer)
                            viewModel.showBanner(if (ok) "Shared calendar (.ics) export opened." else "Could not export .ics file.")
                        },
                        modifier = Modifier.testTag("export_calendar_ics_btn")
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export .ics")
                    }
                }
            }
        }
        item {
            RamadanModeCard(
                viewer = uiState.viewer,
                ramadanEnabled = uiState.raw.workspace.ramadanMode[uiState.viewer] == true,
                goals = uiState.raw.ramadanGoals,
                onToggleRamadanMode = { enabled ->
                    viewModel.repo.setRamadanMode(uiState.viewer, enabled)
                },
                onAddGoal = { titleText ->
                    viewModel.repo.addRamadanGoal(uiState.viewer, titleText)
                },
                onToggleGoal = { id ->
                    viewModel.repo.toggleRamadanGoal(id)
                }
            )
        }
        item {
            WarmElevatedCard {
                SectionHeader("Add Event")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("shared" to "Shared", "busy_only" to "Busy Only", "private" to "Private").forEach { (k, l) ->
                        FilterChip(selected = privacy == k, onClick = { privacy = k }, label = { Text(l) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dateKey, { dateKey = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(timeStr, { timeStr = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.addCalendarEvent(uiState.viewer, title, dateKey, timeStr, "date", privacy); title = "" },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Event") }
            }
        }
        items(visibleEvents, key = { it.id }) { ev ->
            val masked = ev.ownerUsername != uiState.viewer && ev.privacy == "busy_only"
            val displayTitle = if (masked) "Busy (${ev.ownerUsername.displayName})" else ev.title
            WarmElevatedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayTitle, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        PillBadge(text = "${ev.dateKey} ${ev.timeStr}")
                    }
                    IconButton(
                        onClick = {
                            QrAndExportHelper.launchSystemCalendarInsert(
                                context,
                                ev.copy(title = displayTitle)
                            )
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Filled.EventAvailable,
                            contentDescription = "Add to Google Calendar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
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
                SectionHeader("Shared Tasks, Grocery & Packing")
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
                SectionHeader("Shared Sticky Notes")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(noteTitle, { noteTitle = it }, label = { Text("Note Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(noteContent, { noteContent = it }, label = { Text("Content") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.addNote(uiState.viewer, noteTitle, noteContent); noteTitle = ""; noteContent = "" },
                    enabled = noteTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pin Note") }
            }
        }
        items(uiState.raw.notes, key = { it.id }) { n ->
            WarmElevatedCard {
                Text("📝 ${n.title}", style = MaterialTheme.typography.titleSmall)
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
private fun FinancesAndGiftsTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var expTitle by remember { mutableStateOf("") }
    var expAmt by remember { mutableStateOf("") }
    var expCurr by remember { mutableStateOf("MAD") }
    var giftTitle by remember { mutableStateOf("") }
    var isSecret by remember { mutableStateOf(false) }

    val totalMad = uiState.raw.expenses.filter { it.currency == "MAD" }.sumOf { it.amount }
    val idrissMad = uiState.raw.expenses.filter { it.currency == "MAD" && it.paidBy == PartnerUsername.IDRISS }.sumOf { it.amount }
    val imaneMad = uiState.raw.expenses.filter { it.currency == "MAD" && it.paidBy == PartnerUsername.IMANE }.sumOf { it.amount }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Shared Expenses (MAD / EUR / USD)")
                Text("MAD Total: ${totalMad.toInt()} MAD (Idriss ${idrissMad.toInt()} • Imane ${imaneMad.toInt()})", style = MaterialTheme.typography.bodySmall)
                if (totalMad > 0.0) {
                    val idrissRatio = (idrissMad / totalMad).toFloat().coerceIn(0f, 1f)
                    val imaneRatio = (imaneMad / totalMad).toFloat().coerceIn(0f, 1f)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (idrissRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(idrissRatio)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        if (imaneRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(imaneRatio)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Idriss ${(idrissRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Imane ${(imaneRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MAD", "EUR", "USD").forEach { c ->
                        FilterChip(selected = expCurr == c, onClick = { expCurr = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(expTitle, { expTitle = it }, label = { Text("Expense Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(expAmt, { expAmt = it }, label = { Text("Amount") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val d = expAmt.toDoubleOrNull() ?: 0.0
                            if (d > 0) { viewModel.repo.addExpense(uiState.viewer, expTitle, d, expCurr, "shared"); expTitle = ""; expAmt = "" }
                        },
                        enabled = expTitle.isNotBlank() && (expAmt.toDoubleOrNull() ?: 0.0) > 0
                    ) { Text("Log") }
                }
            }
        }
        items(uiState.raw.expenses, key = { it.id }) { ex ->
            WarmElevatedCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${ex.title} (${ex.paidBy.displayName})", style = MaterialTheme.typography.bodyMedium)
                    Text(formatCurrencyAmount(ex.amount, ex.currency), fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Wishlist & Secret Gift Surprises", "Secret surprises are hidden from your partner automatically")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(giftTitle, { giftTitle = it }, label = { Text("Gift idea") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isSecret, onCheckedChange = { isSecret = it })
                    Text("Secret surprise for ${uiState.partner.displayName} (hidden from them)")
                }
                Button(
                    onClick = {
                        val target = if (isSecret) uiState.partner else uiState.viewer
                        viewModel.repo.addWishlistItem(uiState.viewer, target, isSecret, giftTitle, "", "")
                        giftTitle = ""
                    },
                    enabled = giftTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Gift Idea") }
            }
        }
        items(uiState.visibleWishlist, key = { it.id }) { g ->
            WarmElevatedCard(onClick = { viewModel.repo.toggleWishlistPurchased(g.id) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (g.isSecretSurprise) "🎁 [Secret] ${g.title}" else "🎀 ${g.title}")
                    Text(if (g.purchased) "✅ Bought" else "Wishlist")
                }
            }
        }
        item {
            SubscriptionsAndSavingsCard(
                viewer = uiState.viewer,
                subscriptions = uiState.raw.subscriptions,
                savingsGoals = uiState.raw.savingsGoals,
                onAddSubscription = { name, amt, renewal -> viewModel.repo.addSubscription(uiState.viewer, name, amt, "Monthly", renewal) },
                onAddSavingsGoal = { t, target -> viewModel.repo.addSavingsGoal(t, target, "🏦") },
                onContributeGoal = { id, amt -> viewModel.repo.contributeSavingsGoal(id, amt) }
            )
        }
    }
}

@Composable
private fun DatesAndBucketTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val ideas = uiState.extras?.dateIdeas.orEmpty()
    var vibeFilter by remember { mutableStateOf("all") }
    var bucketTitle by remember { mutableStateOf("") }
    var randomPick by remember { mutableStateOf<DateIdea?>(null) }

    val filteredIdeas = remember(ideas, vibeFilter) {
        if (vibeFilter == "all") ideas else ideas.filter { it.vibe == vibeFilter }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("508 Date Ideas Generator", "Filter by mood or spin a surprise date")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("all", "romantic", "cozy", "adventure", "cultural", "foodie", "budget", "home")) { v ->
                        FilterChip(selected = vibeFilter == v, onClick = { vibeFilter = v }, label = { Text(v.replaceFirstChar { it.uppercase() }) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { if (filteredIdeas.isNotEmpty()) randomPick = filteredIdeas.random() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🎲 Spin Date Idea (${filteredIdeas.size} matching)") }
                randomPick?.let { idea ->
                    Spacer(Modifier.height(10.dp))
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val title = idea.title[uiState.lang.code] ?: idea.title["en"].orEmpty()
                            val desc = idea.description[uiState.lang.code] ?: idea.description["en"].orEmpty()
                            val cost = idea.estimatedCost[uiState.lang.code] ?: idea.estimatedCost["en"].orEmpty()
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(desc, style = MaterialTheme.typography.bodySmall)
                            Text("${idea.duration} • $cost", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Couple Bucket List")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(bucketTitle, { bucketTitle = it }, label = { Text("Dream goal") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.repo.addBucketItem(uiState.viewer, bucketTitle, "dream"); bucketTitle = "" }, enabled = bucketTitle.isNotBlank()) { Text("Add") }
                }
            }
        }
        items(uiState.raw.bucketList, key = { it.id }) { b ->
            WarmElevatedCard(onClick = { viewModel.repo.toggleBucketItem(b.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = b.completed, onCheckedChange = { viewModel.repo.toggleBucketItem(b.id) })
                    Text(b.title, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun MediaAndRecipesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var mediaTitle by remember { mutableStateOf("") }
    var songTitle by remember { mutableStateOf("") }
    var songArtist by remember { mutableStateOf("") }
    var recipeTitle by remember { mutableStateOf("") }
    var recipeIngredients by remember { mutableStateOf("") }

    val weekDays = remember { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") }
    var selectedDay by remember { mutableStateOf("Mon") }
    var mealName by remember { mutableStateOf("") }
    var mealNote by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Weekly Meal Planner", "Plan cozy dinners & Moroccan meals together")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(weekDays) { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = {
                                selectedDay = day
                                uiState.raw.mealPlans[day]?.let { existing ->
                                    mealName = existing.mealName
                                    mealNote = existing.note
                                }
                            },
                            label = { Text(day) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(mealName, { mealName = it }, label = { Text("Meal for $selectedDay") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(mealNote, { mealNote = it }, label = { Text("Note / who cooks") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            viewModel.repo.saveMealPlan(selectedDay, mealName, mealNote, uiState.viewer)
                            viewModel.showBanner("Saved $selectedDay meal plan.")
                            mealName = ""
                            mealNote = ""
                        },
                        enabled = mealName.isNotBlank(),
                        modifier = Modifier.testTag("save_meal_plan_btn")
                    ) { Text("Save") }
                }
                if (uiState.raw.mealPlans.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    weekDays.forEach { d ->
                        val entry = uiState.raw.mealPlans[d]
                        if (entry != null) {
                            Text(
                                "🍽️ $d: ${entry.mealName}${if (entry.note.isNotBlank()) " (${entry.note})" else ""} — ${entry.updatedBy.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Watchlist & Couple Radio")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(mediaTitle, { mediaTitle = it }, label = { Text("Movie / Series") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.repo.addWatchMedia(uiState.viewer, mediaTitle, "movie", ""); mediaTitle = "" }, enabled = mediaTitle.isNotBlank()) { Text("Add") }
                }
                uiState.raw.watchMedia.forEach { w -> Text("🎬 ${w.title} (${w.kind})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                OutlinedTextField(songTitle, { songTitle = it }, label = { Text("Dedicated Song Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(songArtist, { songArtist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.repo.addRadioTrack(uiState.viewer, songTitle, songArtist, ""); songTitle = ""; songArtist = "" }, enabled = songTitle.isNotBlank()) { Text("Dedicate") }
                }
                uiState.raw.radioTracks.forEach { r -> Text("🎵 ${r.title} — ${r.artist}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Shared Recipe Book", "Tap to push ingredients directly to Grocery List")
                OutlinedTextField(recipeTitle, { recipeTitle = it }, label = { Text("Dish Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(recipeIngredients, { recipeIngredients = it }, label = { Text("Ingredients (comma separated)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.addRecipe(uiState.viewer, recipeTitle, recipeIngredients, ""); recipeTitle = ""; recipeIngredients = "" },
                    enabled = recipeTitle.isNotBlank() && recipeIngredients.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Recipe") }
            }
        }
        items(uiState.raw.recipes, key = { it.id }) { rec ->
            WarmElevatedCard {
                Text("🍲 ${rec.title}", style = MaterialTheme.typography.titleSmall)
                Text(rec.ingredients.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(onClick = {
                    viewModel.repo.pushRecipeIngredientsToGrocery(uiState.viewer, rec)
                    viewModel.showBanner("Added ingredients to Grocery list!")
                }) { Text("+ Send Ingredients to Grocery") }
            }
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
                SectionHeader("Morocco 12-City Passport", "${visited.size} / ${cities.size} cities stamped")
                Spacer(Modifier.height(8.dp))
                cities.forEach { c ->
                    val checked = c.slug in visited
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.repo.toggleMoroccoVisited(c.slug) }.padding(vertical = 4.dp),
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
                SectionHeader("Moroccan Culinary Checklist", "${tried.size} / ${dishes.size} dishes tasted")
                dishes.forEach { d ->
                    val checked = d.id in tried
                    Row(modifier = Modifier.fillMaxWidth().clickable { viewModel.repo.toggleMoroccoDish(d.id) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checked, onCheckedChange = { viewModel.repo.toggleMoroccoDish(d.id) })
                        Text("${d.emoji} ${d.name} — ${d.regionNote}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Travel Itineraries & Trips", "Plan future getaways, dates & MAD budget")
                Spacer(Modifier.height(6.dp))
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
                SectionHeader("Love Map Pins")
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
                    Text("📍 ${p.title} (${p.city}) — ${p.visitedDate}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item {
            DarijaPhrasebookCard()
        }
    }
}
