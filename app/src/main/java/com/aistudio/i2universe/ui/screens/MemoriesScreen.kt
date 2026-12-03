package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aistudio.i2universe.domain.MemoryGallery
import com.aistudio.i2universe.domain.MemoryItem
import com.aistudio.i2universe.ui.components.MediaImport
import com.aistudio.i2universe.ui.components.PartnerAvatar
import com.aistudio.i2universe.ui.components.SyncedImage
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val memoryDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

private fun prettyDate(key: String): String = runCatching { LocalDate.parse(key).format(memoryDate) }.getOrDefault(key)

/** Google Photos-style memories: on this day, photo of the day, month grid, full-screen viewer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoriesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewer = uiState.viewer
    val partner = uiState.partner
    val today = LocalDate.now()
    var viewing by remember { mutableStateOf<MemoryItem?>(null) }
    var newSheet by remember { mutableStateOf(false) }
    var ritualPhoto by remember { mutableStateOf<String?>(null) }
    var ritualBusy by remember { mutableStateOf(false) }
    val fetch: suspend (String) -> Boolean = { viewModel.ensurePhoto(context, it) }

    val ritualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            ritualBusy = true
            ritualPhoto = MediaImport.importImage(context, uri)
            ritualBusy = false
            val p = ritualPhoto
            if (p == null) viewModel.showBanner("That photo couldn't be added.") else {
                viewModel.repo.submitPhotoRitual(viewer, "Capture something that feels peaceful", p, "")
                viewModel.sharePhotos(context, listOf(p))
                viewModel.showBanner("Posted today's photo.")
            }
        }
    }

    val memories = uiState.raw.memories
    val months = remember(memories) { MemoryGallery.byMonth(memories) }
    val throwback = remember(memories) { MemoryGallery.onThisDay(memories, today) }
    val ritual = uiState.raw.photoRituals.firstOrNull { it.dateKey == today.toString() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // ---------- On this day ----------
            if (throwback.isNotEmpty()) {
                item {
                    Text("On this day", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(throwback, key = { it.id }) { m ->
                            Box(Modifier.size(width = 200.dp, height = 240.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { viewing = m }) {
                                MemoryTile(m, fetch, Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                                    val years = today.year - (runCatching { LocalDate.parse(m.dateKey).year }.getOrDefault(today.year))
                                    Text("$years year${if (years == 1) "" else "s"} ago", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text(m.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // ---------- Photo of the day ----------
            item {
                val mine = ritual?.submissions?.get(viewer)
                val theirs = ritual?.submissions?.get(partner)
                val canSee = MemoryGallery.canSeePartnerRitual(ritual, viewer)
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("PHOTO OF THE DAY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Capture something that feels peaceful", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            RitualTile(
                                label = "You",
                                modifier = Modifier.weight(1f),
                                content = {
                                    if (mine != null && mine.imageUri.isNotBlank()) SyncedImage(mine.imageUri, "Your photo", Modifier.fillMaxSize(), ContentScale.Crop, fetch)
                                    else Column(
                                        Modifier.fillMaxSize().clickable(role = Role.Button, enabled = !ritualBusy) {
                                            ritualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Add your photo", tint = MaterialTheme.colorScheme.primary)
                                        Text(if (ritualBusy) "Adding…" else "Add photo", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            )
                            RitualTile(
                                label = partner.displayName,
                                modifier = Modifier.weight(1f),
                                content = {
                                    when {
                                        theirs == null -> CenterText("Not yet")
                                        !canSee -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Post yours to see it", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center)
                                        }
                                        theirs.imageUri.isNotBlank() -> SyncedImage(theirs.imageUri, "${partner.displayName}'s photo", Modifier.fillMaxSize(), ContentScale.Crop, fetch)
                                        else -> CenterText(theirs.caption.ifBlank { "Posted" })
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // ---------- Month grid ----------
            if (months.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No memories yet", style = MaterialTheme.typography.titleMedium)
                        Text("Save the moments you want to keep.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { newSheet = true }) { Text("Add a memory") }
                    }
                }
            }
            months.forEach { (ym, list) ->
                item(key = "mm$ym") {
                    Text("${ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${ym.year}", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        list.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { m ->
                                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button) { viewing = m }) {
                                        MemoryTile(m, fetch, Modifier.fillMaxSize())
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { newSheet = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("memory_new_btn")
        ) { Icon(Icons.Filled.Add, contentDescription = "New memory") }
    }

    viewing?.let { m -> MemoryViewer(m, fetch, onClose = { viewing = null }) }

    if (newSheet) {
        ModalBottomSheet(onDismissRequest = { newSheet = false }) {
            NewMemoryForm(viewModel) { newSheet = false }
        }
    }
}

@Composable
private fun MemoryTile(m: MemoryItem, fetch: suspend (String) -> Boolean, modifier: Modifier) {
    if (!m.imageUri.isNullOrBlank()) {
        SyncedImage(m.imageUri, m.title, modifier, ContentScale.Crop, fetch)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp), contentAlignment = Alignment.BottomStart) {
            Text(m.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RitualTile(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) { content() }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
    }
}

@Composable
private fun CenterText(t: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(t, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MemoryViewer(m: MemoryItem, fetch: suspend (String) -> Boolean, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(8.dp)) {
                    TextButton(onClick = onClose) { Text("Done", color = Color.White) }
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (!m.imageUri.isNullOrBlank()) SyncedImage(m.imageUri, m.title, Modifier.fillMaxSize(), ContentScale.Fit, fetch)
                    else Text(m.title, style = MaterialTheme.typography.displaySmall, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                }
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
                    Text(m.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    if (m.caption.isNotBlank()) Text(m.caption, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PartnerAvatar(user = m.authorUsername, size = 22.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            listOfNotNull(prettyDate(m.dateKey), m.locationLabel.takeIf { it.isNotBlank() }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewMemoryForm(viewModel: UniverseViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var story by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    val dateOk = runCatching { !LocalDate.parse(date.trim()).isAfter(LocalDate.now()) }.getOrDefault(false)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { busy = true; photo = MediaImport.importImage(context, uri); busy = false }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("New memory", style = MaterialTheme.typography.titleLarge)
        Box(
            Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(role = Role.Button, enabled = !busy) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center
        ) {
            val p = photo
            if (p != null) AsyncImage(p, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (busy) "Adding…" else "Add a photo (optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        OutlinedTextField(title, { title = it }, placeholder = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(story, { story = it }, placeholder = { Text("The story") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(place, { place = it }, placeholder = { Text("Place") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(date, { date = it }, label = { Text("Date") }, singleLine = true, isError = !dateOk, modifier = Modifier.weight(1f))
        }
        Button(
            onClick = {
                viewModel.repo.addMemory(viewModel.repo.state.value.activeViewer, title, story, date.trim(), place, photo)
                viewModel.sharePhotos(context, listOfNotNull(photo))
                viewModel.showBanner("Memory saved.")
                onDone()
            },
            enabled = title.isNotBlank() && dateOk && !busy,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Save") }
    }
}
