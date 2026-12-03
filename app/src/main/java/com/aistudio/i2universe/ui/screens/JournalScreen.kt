package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.i2universe.domain.JournalEntry
import com.aistudio.i2universe.domain.JournalTimeline
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val longDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

private fun visibilityIcon(v: String): Pair<ImageVector, String> = when (v) {
    "shared_now" -> Icons.Filled.People to "Shared"
    "scheduled" -> Icons.Filled.Schedule to "Opens later"
    else -> Icons.Filled.Lock to "Private"
}

/** Day One-style journal: monthly timeline, reader, full-screen editor, letters below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    var query by remember { mutableStateOf("") }
    var reading by remember { mutableStateOf<JournalEntry?>(null) }
    var writing by remember { mutableStateOf(false) }
    var letterSheet by remember { mutableStateOf(false) }
    val groups = remember(uiState.visibleJournals, query) { JournalTimeline.group(uiState.visibleJournals, query) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search your journal") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (groups.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (query.isBlank()) "Start your journal" else "No entries found", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (query.isBlank()) "Private entries are only ever yours. Share the ones you want." else "Try another word.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (query.isBlank()) {
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { writing = true }) { Text("Write an entry") }
                        }
                    }
                }
            }
            groups.forEach { (month, entries) ->
                item(key = "m$month") {
                    Text(
                        "${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}".uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                    )
                }
                item(key = "g$month") {
                    GroupedCard {
                        entries.forEachIndexed { i, e ->
                            if (i > 0) RowDivider()
                            EntryRow(e, mine = e.authorUsername == viewer, partnerName = e.authorUsername.displayName) { reading = e }
                        }
                    }
                }
            }

            // ---------- Letters ----------
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Text("Letters", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 4.dp))
                    TextButton(onClick = { letterSheet = true }) { Text("Write a letter") }
                }
                if (uiState.raw.letters.isEmpty()) {
                    Text("Letters you send each other appear here.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                } else {
                    GroupedCard {
                        uiState.raw.letters.forEachIndexed { i, l ->
                            if (i > 0) RowDivider()
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(l.title, style = MaterialTheme.typography.titleSmall)
                                Text(l.body, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (l.senderUsername == viewer) "From you" else "From ${l.senderUsername.displayName}",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // ---------- Recently deleted ----------
            if (uiState.trashedJournals.isNotEmpty()) {
                item {
                    Text("Recently deleted", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp))
                    GroupedCard {
                        uiState.trashedJournals.forEachIndexed { i, tj ->
                            if (i > 0) RowDivider()
                            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tj.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.repo.softDeleteJournal(tj.id, false) }) { Text("Restore") }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { writing = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("journal_new_btn")
        ) { Icon(Icons.Filled.Edit, contentDescription = "New entry") }
    }

    reading?.let { e ->
        JournalReader(e, mine = e.authorUsername == viewer, onClose = { reading = null }, onDelete = {
            viewModel.repo.softDeleteJournal(e.id, true)
            viewModel.showBanner("Moved to Recently deleted.")
            reading = null
        })
    }
    if (writing) {
        JournalEditor(onCancel = { writing = false }) { title, body, visibility, unlock, mood ->
            viewModel.repo.addJournal(viewer, title, body, visibility, unlock, mood)
            viewModel.showBanner(
                when (visibility) {
                    "shared_now" -> "Saved and shared with ${uiState.partner.displayName}."
                    "scheduled" -> "Saved. ${uiState.partner.displayName} can read it from $unlock."
                    else -> "Saved privately."
                }
            )
            writing = false
        }
    }
    if (letterSheet) {
        ModalBottomSheet(onDismissRequest = { letterSheet = false }) {
            var t by remember { mutableStateOf("") }
            var b by remember { mutableStateOf("") }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Letter to ${uiState.partner.displayName}", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(t, { t = it }, placeholder = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(b, { b = it }, placeholder = { Text("Write from the heart…") }, minLines = 5, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        viewModel.repo.addSecretLetter(viewer, t, b, null)
                        viewModel.showBanner("Letter sent to ${uiState.partner.displayName}.")
                        letterSheet = false
                    },
                    enabled = t.isNotBlank() && b.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Send letter") }
            }
        }
    }
}

@Composable
private fun EntryRow(e: JournalEntry, mine: Boolean, partnerName: String, onClick: () -> Unit) {
    val date = JournalTimeline.dateOf(e)
    val (icon, visLabel) = visibilityIcon(e.visibility)
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(16.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date?.dayOfMonth?.toString() ?: "–", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(date?.dayOfWeek?.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)?.uppercase() ?: "", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(e.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(JournalTimeline.moodEmoji(e.moodTag), fontSize = 13.sp)
                Spacer(Modifier.width(8.dp))
                Icon(icon, contentDescription = visLabel, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    listOfNotNull(if (mine) "You" else partnerName, visLabel, e.unlockDate?.takeIf { e.visibility == "scheduled" }?.let { "from $it" })
                        .joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Full-screen editorial reader. */
@Composable
private fun JournalReader(e: JournalEntry, mine: Boolean, onClose: () -> Unit, onDelete: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text("Done") }
                    Spacer(Modifier.weight(1f))
                    if (mine) TextButton(onClick = { confirm = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Text(
                        (JournalTimeline.dateOf(e)?.format(longDate) ?: "").uppercase(),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(e.title, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("${JournalTimeline.moodEmoji(e.moodTag)}  ${visibilityIcon(e.visibility).second}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))
                    Text(e.body, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete entry?") },
            text = { Text("It moves to Recently deleted, where you can restore it.") },
            confirmButton = { TextButton(onClick = { confirm = false; onDelete() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

/** Full-screen editor: title, body, mood and who can read it. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun JournalEditor(onCancel: () -> Unit, onSave: (String, String, String, String?, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("warm") }
    var visibility by remember { mutableStateOf("private") }
    var unlock by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    val unlockOk = visibility != "scheduled" || runCatching { LocalDate.parse(unlock.trim()).isAfter(LocalDate.now()) }.getOrDefault(false)
    val transparent = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
    )
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCancel) { Text("Cancel") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { onSave(title.trim(), body.trim(), visibility, if (visibility == "scheduled") unlock.trim() else null, mood) },
                        enabled = title.isNotBlank() && body.isNotBlank() && unlockOk
                    ) { Text("Save") }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                    Text(LocalDate.now().format(longDate).uppercase(), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
                    TextField(title, { title = it }, placeholder = { Text("Title", style = MaterialTheme.typography.displaySmall) },
                        textStyle = MaterialTheme.typography.displaySmall, colors = transparent, modifier = Modifier.fillMaxWidth())
                    TextField(body, { body = it }, placeholder = { Text("What's on your mind?") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp), colors = transparent,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp).testTag("journal_body"))
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        JournalTimeline.moods.forEach { (k, em) ->
                            Box(
                                Modifier.size(40.dp).clip(CircleShape)
                                    .background(if (mood == k) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable(role = Role.Button) { mood = k },
                                contentAlignment = Alignment.Center
                            ) { Text(em, fontSize = 20.sp) }
                        }
                    }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        val opts = listOf("private" to "Private", "shared_now" to "Shared", "scheduled" to "Later")
                        opts.forEachIndexed { i, (k, l) ->
                            SegmentedButton(selected = visibility == k, onClick = { visibility = k },
                                shape = SegmentedButtonDefaults.itemShape(i, opts.size)) { Text(l) }
                        }
                    }
                    if (visibility == "scheduled") {
                        OutlinedTextField(unlock, { unlock = it }, label = { Text("Your partner can read it from (YYYY-MM-DD)") },
                            singleLine = true, isError = !unlockOk, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
