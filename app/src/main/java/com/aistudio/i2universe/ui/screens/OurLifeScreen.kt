package com.aistudio.i2universe.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.ui.components.PillBadge
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.SubTabStrip
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate

@Composable
fun OurLifeScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel
) {
    var subTab by remember { mutableStateOf("feed") }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTabStrip(
            tabs = listOf(
                "feed" to "Feed & Stories",
                "memories" to "Memories & Ritual",
                "journals" to "Journals & Letters",
                "capsules" to "Time Capsules",
                "encyclopedia" to "Encyclopedia",
                "vault" to "Private Vault",
                "extras" to "Jar & Wrapped"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        when (subTab) {
            "feed" -> FeedAndStoriesTab(uiState, viewModel)
            "memories" -> MemoriesAndRitualTab(uiState, viewModel)
            "journals" -> JournalsAndLettersTab(uiState, viewModel)
            "capsules" -> TimeCapsulesTab(uiState, viewModel)
            "encyclopedia" -> EncyclopediaTab(uiState, viewModel)
            "vault" -> VaultTab(uiState, viewModel)
            "extras" -> JarCouponsWrappedTab(uiState, viewModel)
        }
    }
}

@Composable
private fun MemoriesAndRitualTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var pickedPhoto by remember { mutableStateOf<String?>(null) }
    var ritualCaption by remember { mutableStateOf("") }
    var ritualPhoto by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val photoScope = rememberCoroutineScope()
    // Keep private copies: picker links expire after a restart.
    val memPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoScope.launch {
            pickedPhoto = com.aistudio.i2universe.ui.components.MediaImport.importImage(context, uri)
                ?: run { viewModel.showBanner("That photo couldn't be added."); null }
        }
    }
    val ritualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoScope.launch {
            ritualPhoto = com.aistudio.i2universe.ui.components.MediaImport.importImage(context, uri)
                ?: run { viewModel.showBanner("That photo couldn't be added."); null }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            val today = LocalDate.now().toString()
            val todayRitual = uiState.raw.photoRituals.firstOrNull { it.dateKey == today }
            WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                SectionHeader("Daily 1-Photo Ritual", "Today's prompt: Capture something that feels peaceful")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { ritualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (ritualPhoto == null) "Pick Photo" else "Photo Ready")
                    }
                    OutlinedTextField(ritualCaption, { ritualCaption = it }, label = { Text("Caption") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        viewModel.repo.submitPhotoRitual(uiState.viewer, "Capture something peaceful", ritualPhoto.orEmpty(), ritualCaption)
                        viewModel.sharePhotos(context, listOfNotNull(ritualPhoto))
                        ritualCaption = ""; ritualPhoto = null
                    },
                    enabled = ritualPhoto != null || ritualCaption.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Post Today's Ritual") }
                todayRitual?.submissions?.forEach { (who, sub) ->
                    Spacer(Modifier.height(6.dp))
                    Text("${who.displayName}: ${sub.caption}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            WarmElevatedCard {
                SectionHeader("Add to Memory Wall")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(title, { title = it }, label = { Text("Memory Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(caption, { caption = it }, label = { Text("Story / Caption") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(location, { location = it }, label = { Text("City / Spot") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { memPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (pickedPhoto == null) "Attach Photo" else "Photo Selected")
                    }
                    Button(
                        onClick = {
                            viewModel.repo.addMemory(uiState.viewer, title, caption, LocalDate.now().toString(), location, pickedPhoto)
                            viewModel.sharePhotos(context, listOfNotNull(pickedPhoto))
                            title = ""; caption = ""; location = ""; pickedPhoto = null
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Memory") }
                }
            }
        }

        items(uiState.raw.memories, key = { it.id }) { m ->
            WarmElevatedCard {
                if (!m.imageUri.isNullOrBlank()) {
                    com.aistudio.i2universe.ui.components.SyncedImage(
                        uri = m.imageUri,
                        contentDescription = m.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)),
                        fetch = { viewModel.ensurePhoto(context, it) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(m.title, style = MaterialTheme.typography.titleMedium)
                if (m.caption.isNotBlank()) Text(m.caption, style = MaterialTheme.typography.bodyMedium)
                Text("${m.dateKey} • ${m.locationLabel.ifBlank { "Together" }} • By ${m.authorUsername.displayName}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun JournalsAndLettersTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var jTitle by remember { mutableStateOf("") }
    var jBody by remember { mutableStateOf("") }
    var jVis by remember { mutableStateOf("private") }
    var lTitle by remember { mutableStateOf("") }
    var lBody by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Write Journal Entry", "Private entries never leak to your partner")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("private" to "🔒 Private", "shared_now" to "💞 Share Now", "scheduled" to "📅 Scheduled").forEach { (k, lbl) ->
                        FilterChip(selected = jVis == k, onClick = { jVis = k }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(jTitle, { jTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(jBody, { jBody = it }, label = { Text("Thoughts") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.addJournal(uiState.viewer, jTitle, jBody, jVis, null, "warm"); jTitle = ""; jBody = "" },
                    enabled = jTitle.isNotBlank() && jBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Journal") }
            }
        }
        items(uiState.visibleJournals, key = { it.id }) { j ->
            WarmElevatedCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(j.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    PillBadge(text = j.visibility)
                }
                Text(j.body, style = MaterialTheme.typography.bodyMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("By ${j.authorUsername.displayName}", style = MaterialTheme.typography.labelSmall)
                    if (j.authorUsername == uiState.viewer) {
                        TextButton(onClick = { viewModel.repo.softDeleteJournal(j.id, true) }) {
                            Text("Move to Trash", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        if (uiState.trashedJournals.isNotEmpty()) {
            item {
                WarmElevatedCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                    SectionHeader("Deleted Journals Trash (${uiState.trashedJournals.size})", "Tap Restore to bring any private entry back")
                    Spacer(Modifier.height(6.dp))
                    uiState.trashedJournals.forEach { tj ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tj.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            FilledTonalButton(onClick = { viewModel.repo.softDeleteJournal(tj.id, false) }) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        }

        item {
            WarmElevatedCard {
                SectionHeader("Send Secret Letter")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(lTitle, { lTitle = it }, label = { Text("Letter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(lBody, { lBody = it }, label = { Text("Write from the heart") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.addSecretLetter(uiState.viewer, lTitle, lBody, null); lTitle = ""; lBody = "" },
                    enabled = lTitle.isNotBlank() && lBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Seal & Send Letter") }
            }
        }
        items(uiState.raw.letters, key = { it.id }) { l ->
            WarmElevatedCard {
                Text("💌 ${l.title}", style = MaterialTheme.typography.titleSmall)
                Text(l.body, style = MaterialTheme.typography.bodyMedium)
                Text("From ${l.senderUsername.displayName}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TimeCapsulesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("When you miss me") }
    var unlockDate by remember { mutableStateOf(LocalDate.now().plusMonths(3).toString()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Time Capsules & Open-When Letters")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(tag, { tag = it }, label = { Text("Open When Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(unlockDate, { unlockDate = it }, label = { Text("Unlock Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(body, { body = it }, label = { Text("Message inside capsule") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.repo.addTimeCapsule(uiState.viewer, title, body, unlockDate, "open_when", tag)
                        title = ""; body = ""
                    },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Bury Time Capsule") }
            }
        }
        items(uiState.raw.capsules, key = { it.id }) { c ->
            val unlocked = c.unlockDate <= LocalDate.now().toString() || c.authorUsername == uiState.viewer
            WarmElevatedCard {
                Text("⏳ ${c.title} • ${c.openWhenTag}", style = MaterialTheme.typography.titleSmall)
                Text(if (unlocked) c.body else "🔒 Sealed until ${c.unlockDate}", style = MaterialTheme.typography.bodyMedium)
                Text("By ${c.authorUsername.displayName}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun EncyclopediaTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var section by remember { mutableStateOf("Coffee & Tea Order") }
    var key by remember { mutableStateOf("") }
    var valText by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Partner Encyclopedia", "Living cheat-sheet of your partner's favorites & comfort rituals")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(section, { section = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(key, { key = it }, label = { Text("Item (e.g. Favorite Mint Tea)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(valText, { valText = it }, label = { Text("Detail (e.g. Light sugar, extra fresh na3na3)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.upsertEncyclopedia(uiState.viewer, section, key, valText); key = ""; valText = "" },
                    enabled = key.isNotBlank() && valText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save to Encyclopedia") }
            }
        }
        items(uiState.raw.encyclopedia, key = { it.id }) { e ->
            WarmElevatedCard {
                PillBadge(text = "${e.ownerUsername.displayName} • ${e.section}")
                Spacer(Modifier.height(4.dp))
                Text("${e.key}: ${e.value}", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun VaultTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val savedPin = uiState.raw.workspace.perUserVaultPin[viewer]
    var pinInput by remember { mutableStateOf("") }
    var unlocked by remember(viewer) { mutableStateOf(savedPin.isNullOrBlank()) }
    var docTitle by remember { mutableStateOf("") }
    var docRef by remember { mutableStateOf("") }
    var docExpiry by remember { mutableStateOf("") }
    var docNotes by remember { mutableStateOf("") }
    var docVis by remember { mutableStateOf("private") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!unlocked && !savedPin.isNullOrBlank()) {
            item {
                WarmElevatedCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Text("${viewer.displayName}'s PIN-Protected Vault", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(pinInput, { pinInput = it }, label = { Text("Enter 4-8 digit PIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (pinInput == savedPin) {
                                unlocked = true
                                pinInput = ""
                            } else viewModel.showBanner("Incorrect Vault PIN.")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("unlock_vault_btn")
                    ) { Text("Unlock Vault") }
                }
            }
        } else {
            item {
                WarmElevatedCard {
                    SectionHeader("Private Couple Vault", "Keep travel IDs, important notes & PIN protection")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(pinInput, { pinInput = it }, label = { Text(if (savedPin == null) "Set 4-8 digit PIN" else "Update PIN") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(
                            onClick = { viewModel.repo.setVaultPin(viewer, pinInput); pinInput = ""; viewModel.showBanner("Vault PIN updated.") },
                            enabled = pinInput.length in 4..8 && pinInput.all { it.isDigit() }
                        ) { Text("Save PIN") }
                    }
                }
            }
            item {
                WarmElevatedCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = docVis == "private", onClick = { docVis = "private" }, label = { Text("Private") })
                        FilterChip(selected = docVis == "shared", onClick = { docVis = "shared" }, label = { Text("Shared") })
                    }
                    OutlinedTextField(docTitle, { docTitle = it }, label = { Text("Document Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(docRef, { docRef = it }, label = { Text("Reference / Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(docExpiry, { docExpiry = it }, label = { Text("Expiry Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(docNotes, { docNotes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.repo.addVaultDoc(viewer, docVis, "document", docTitle, docRef, docExpiry, docNotes)
                            docTitle = ""; docRef = ""; docExpiry = ""; docNotes = ""
                        },
                        enabled = docTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Store in Vault") }
                }
            }
            items(uiState.visibleVaultDocs, key = { it.id }) { doc ->
                WarmElevatedCard {
                    Text("${doc.title} (${doc.visibility})", style = MaterialTheme.typography.titleSmall)
                    if (doc.referenceNumber.isNotBlank()) Text("Ref: ${doc.referenceNumber}", style = MaterialTheme.typography.bodySmall)
                    if (doc.expiryDate.isNotBlank()) Text("Expires: ${doc.expiryDate}", style = MaterialTheme.typography.bodySmall)
                    if (doc.notes.isNotBlank()) Text(doc.notes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun JarCouponsWrappedTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    var jarText by remember { mutableStateOf("") }
    var couponTitle by remember { mutableStateOf("") }
    var jokeTerm by remember { mutableStateOf("") }
    var jokeMeaning by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                SectionHeader("Privacy-Safe Couple Wrapped", "Only counts shared activity — never leaks private journals or cycle notes")
                Spacer(Modifier.height(6.dp))
                val completedCh = uiState.raw.chapterProgress.values.count { it.resultsUnlocked }
                Text("Messages sent: ${uiState.raw.messages.size} • Chapters unlocked: $completedCh / 50")
                Text("Memories saved: ${uiState.raw.memories.size} • Affection pings: ${uiState.raw.affectionEvents.size}")
                Text("Mutual Wake Streak: ${uiState.raw.wakeStreaks.mutualStreak}d (Best ${uiState.raw.wakeStreaks.mutualBest}d)")
                Text("Coins: ${uiState.raw.workspace.coins} • XP: ${uiState.raw.workspace.xp}")
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Call Log & Check-In History", "Track voice & video moments together")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { viewModel.repo.logCallSession(uiState.viewer, "audio", 420, "completed") },
                        modifier = Modifier.weight(1f)
                    ) { Text("📞 Log Audio Call") }
                    OutlinedButton(
                        onClick = { viewModel.repo.logCallSession(uiState.viewer, "video", 900, "completed") },
                        modifier = Modifier.weight(1f)
                    ) { Text("📹 Log Video Call") }
                }
                uiState.raw.callHistory.take(5).forEach { call ->
                    Text(
                        "${if (call.kind == "video") "📹" else "📞"} ${call.caller.displayName} → ${call.callee.displayName} (${call.durationSec / 60}m · ${call.status})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Appreciation Jar")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(jarText, { jarText = it }, label = { Text("Add a gratitude note") }, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.repo.addAppreciation(uiState.viewer, jarText); jarText = "" }, enabled = jarText.isNotBlank()) { Text("Drop") }
                }
                uiState.raw.appreciationJar.take(6).forEach { a ->
                    Text("🫙 ${a.authorUsername.displayName}: ${a.text}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Love Coupons")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(couponTitle, { couponTitle = it }, label = { Text("Coupon (e.g. Back Massage)") }, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.repo.addLoveCoupon(uiState.viewer, couponTitle, "Redeem anytime", "🎟️"); couponTitle = "" }, enabled = couponTitle.isNotBlank()) { Text("Create") }
                }
                uiState.raw.loveCoupons.forEach { c ->
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${c.emoji} ${c.title} (by ${c.creatorUsername.displayName})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (c.redeemedBy == null && c.creatorUsername != uiState.viewer) {
                            FilledTonalButton(onClick = { viewModel.repo.redeemLoveCoupon(uiState.viewer, c.id) }) { Text("Redeem") }
                        } else if (c.redeemedBy != null) {
                            PillBadge(text = "Redeemed")
                        }
                    }
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Inside-Joke Dictionary")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(jokeTerm, { jokeTerm = it }, label = { Text("Phrase / Word") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(jokeMeaning, { jokeMeaning = it }, label = { Text("Meaning / Origin") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.addInsideJoke(uiState.viewer, jokeTerm, jokeMeaning, ""); jokeTerm = ""; jokeMeaning = "" },
                    enabled = jokeTerm.isNotBlank() && jokeMeaning.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Entry") }
                uiState.raw.insideJokes.forEach { j ->
                    Text("💬 ${j.term} — ${j.meaning}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
