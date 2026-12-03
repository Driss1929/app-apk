package com.aistudio.i2universe.ui.screens

import kotlinx.coroutines.launch
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.PartnerAvatar
import androidx.compose.foundation.lazy.rememberLazyListState
import com.aistudio.i2universe.ui.components.SubTabStrip
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel

@Composable
fun ChatScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel
) {
    val context = LocalContext.current
    val repo = viewModel.repo
    val viewer = uiState.viewer
    val raw = uiState.raw

    var subTab by remember { mutableStateOf("messages") }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") } // all | pinned | bookmarked
    var messageInput by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var historyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var viewOnceMode by remember { mutableStateOf(false) }
    var disappearingMinutes by remember { mutableStateOf<Int?>(null) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showDialDialog by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var attachOpen by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<ChatMessage?>(null) }

    LaunchedEffect(viewer, raw.messages.size) {
        repo.markPartnerMessagesRead(viewer)
        repo.purgeExpiredMessages()
    }

    val mediaScope = androidx.compose.runtime.rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) mediaScope.launch {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isVideo = mime.startsWith("video/")
            // Keep a private copy: picker links expire after a restart.
            val copy = if (isVideo) com.aistudio.i2universe.ui.components.MediaImport.importVideo(context, uri)
                else com.aistudio.i2universe.ui.components.MediaImport.importImage(context, uri)
            if (copy == null) {
                viewModel.showBanner("That file couldn't be added.")
                return@launch
            }
            repo.sendMessage(
                viewer,
                if (isVideo) "video" else "image",
                if (isVideo) "🎬 Shared video clip" else "Shared photo",
                mediaUri = copy,
                replyToId = replyTarget?.id
            )
            if (!isVideo) viewModel.sharePhotos(context, listOf(copy))
            replyTarget = null
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            viewModel.startVoiceRecording(context)
        } else {
            viewModel.showBanner("Microphone permission required to record voice notes.")
        }
    }

    val visibleMessages = remember(raw.messages, viewer, searchQuery, filterMode) {
        raw.messages.filter { m ->
            if (viewer in m.deletedForUsers) return@filter false
            if (filterMode == "pinned" && !m.pinned) return@filter false
            if (filterMode == "bookmarked" && viewer !in m.bookmarkedBy) return@filter false
            if (searchQuery.isNotBlank() && !DarijaSearch.matches(m.body, searchQuery)) return@filter false
            true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTabStrip(
            tabs = listOf("messages" to "Private Chat", "links" to "Shared Links", "stickers" to "Darija Stickers"),
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        if (subTab == "links") {
            SharedLinksTab(uiState = uiState, repo = repo)
            return
        }

        if (subTab == "stickers") {
            DarijaStickersTab(
                onSendSticker = { txt ->
                    repo.sendMessage(viewer, "sticker", txt)
                    subTab = "messages"
                }
            )
            return
        }

        // ---------- Header (Telegram / iMessage) ----------
        val partner = uiState.partner
        val accent = MaterialTheme.colorScheme.primary
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PartnerAvatar(user = partner, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(partner.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                filterMode == "pinned" -> "Showing pinned messages"
                                filterMode == "bookmarked" -> "Showing saved messages"
                                disappearingMinutes != null -> "Disappearing: ${disappearingMinutes} min"
                                else -> "Private · just you two"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) searchQuery = "" }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search messages", tint = accent)
                    }
                    IconButton(onClick = { showDialDialog = true }) {
                        Icon(Icons.Filled.Call, contentDescription = "Call ${partner.displayName}", tint = accent)
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Chat options", tint = accent)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (filterMode == "pinned") "Show all messages" else "Pinned messages") },
                                leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                                onClick = { filterMode = if (filterMode == "pinned") "all" else "pinned"; menuOpen = false }
                            )
                            DropdownMenuItem(
                                text = { Text(if (filterMode == "bookmarked") "Show all messages" else "Saved messages") },
                                leadingIcon = { Icon(Icons.Filled.Bookmark, null) },
                                onClick = { filterMode = if (filterMode == "bookmarked") "all" else "bookmarked"; menuOpen = false }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Disappearing: " + when (disappearingMinutes) {
                                            null -> "Off"
                                            5 -> "5 min"
                                            else -> "1 hour"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.Timer, null) },
                                onClick = {
                                    disappearingMinutes = when (disappearingMinutes) {
                                        null -> 5
                                        5 -> 60
                                        else -> null
                                    }
                                }
                            )
                            HorizontalDivider()
                            listOf("cream" to "Default", "rose" to "Rose", "midnight" to "Night", "desert" to "Sand").forEach { (id, lbl) ->
                                DropdownMenuItem(
                                    text = { Text("Wallpaper: $lbl") },
                                    trailingIcon = { if (raw.workspace.chatWallpaperId == id) Icon(Icons.Filled.Check, null) },
                                    onClick = { repo.setChatWallpaper(id); menuOpen = false }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Export chat") },
                                leadingIcon = { Icon(Icons.Filled.IosShare, null) },
                                onClick = {
                                    menuOpen = false
                                    val transcript = visibleMessages.joinToString("\n") { m ->
                                        "[${m.createdAt.take(16)}] ${m.senderUsername.displayName}: ${m.body}"
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "I² Universe chat export")
                                        putExtra(Intent.EXTRA_TEXT, transcript.ifBlank { "No messages yet." })
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export chat"))
                                }
                            )
                        }
                    }
                }
                if (searchOpen) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search (EN, FR, Darija: 3afak, atay…)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).testTag("chat_search_input")
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        val wallpaperColor = when (raw.workspace.chatWallpaperId) {
            "rose" -> MaterialTheme.colorScheme.primaryContainer
            "midnight" -> MaterialTheme.colorScheme.surfaceVariant
            "desert" -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.background
        }

        // ---------- Messages: grouped bubbles with date headers ----------
        val rows = remember(visibleMessages) { ChatLayout.rows(visibleMessages) }
        val listState = rememberLazyListState()
        // Land on the bottom of the newest message, not its top edge.
        LaunchedEffect(rows.size) { if (rows.isNotEmpty()) listState.scrollToItem(rows.lastIndex, Int.MAX_VALUE / 2) }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().background(wallpaperColor),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (rows.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PartnerAvatar(user = partner, size = 72.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (searchQuery.isNotBlank() || filterMode != "all") "No matching messages" else "Say hi to ${partner.displayName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Messages, photos, voice notes and polls stay between the two of you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            items(rows, key = { it.key }) { row ->
                when (row) {
                    is ChatLayout.Row.DateHeader -> Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            row.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    is ChatLayout.Row.Message -> ChatBubble(
                        msg = row.msg,
                        isMine = row.msg.senderUsername == viewer,
                        firstInGroup = row.first,
                        lastInGroup = row.last,
                        viewer = viewer,
                        parent = row.msg.replyToId?.let { id -> raw.messages.firstOrNull { it.id == id } },
                        uiState = uiState,
                        viewModel = viewModel,
                        onReply = { replyTarget = it },
                        onOpenActions = { actionTarget = it }
                    )
                }
            }
        }

        // ---------- Composer (iMessage style) ----------
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                replyTarget?.let { target ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 6.dp).height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(accent))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Reply to ${target.senderUsername.displayName}", style = MaterialTheme.typography.labelLarge, color = accent)
                            Text(ChatLayout.preview(target), style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { replyTarget = null }) { Icon(Icons.Filled.Close, contentDescription = "Cancel reply") }
                    }
                }
                if (viewOnceMode) {
                    Text("View once is on: your next message can be opened one time.",
                        style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Box {
                        IconButton(onClick = { attachOpen = true }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.AddCircle, contentDescription = "Attach", tint = accent, modifier = Modifier.size(28.dp))
                        }
                        DropdownMenu(expanded = attachOpen, onDismissRequest = { attachOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Photo or video") },
                                leadingIcon = { Icon(Icons.Filled.Photo, null) },
                                onClick = {
                                    attachOpen = false
                                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Poll") },
                                leadingIcon = { Icon(Icons.Filled.Poll, null) },
                                onClick = { attachOpen = false; showPollDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Stickers") },
                                leadingIcon = { Icon(Icons.Filled.EmojiEmotions, null) },
                                onClick = { attachOpen = false; subTab = "stickers" }
                            )
                            DropdownMenuItem(
                                text = { Text(if (viewOnceMode) "View once: on" else "View once") },
                                leadingIcon = { Icon(Icons.Filled.VisibilityOff, null) },
                                trailingIcon = { if (viewOnceMode) Icon(Icons.Filled.Check, null) },
                                onClick = { viewOnceMode = !viewOnceMode; attachOpen = false }
                            )
                        }
                    }
                    TextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = {
                            Text(
                                when {
                                    uiState.isRecordingVoice -> "Recording… tap stop to send"
                                    viewOnceMode -> "View-once message"
                                    else -> "Message"
                                }
                            )
                        },
                        maxLines = 5,
                        shape = RoundedCornerShape(22.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("chat_message_input")
                    )
                    Spacer(Modifier.width(6.dp))
                    if (messageInput.isNotBlank()) {
                        FilledIconButton(
                            onClick = {
                                val ttl = disappearingMinutes
                                if (viewOnceMode) {
                                    repo.sendExtendedMessage(viewer, "text", messageInput.trim(), viewOnce = true)
                                    viewOnceMode = false
                                } else if (ttl != null) {
                                    repo.sendDisappearingMessage(viewer, messageInput.trim(), ttl)
                                } else {
                                    repo.sendMessage(viewer, "text", messageInput.trim(), replyToId = replyTarget?.id)
                                    replyTarget = null
                                }
                                messageInput = ""
                            },
                            modifier = Modifier.size(44.dp).testTag("chat_send_btn")
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Send message")
                        }
                    } else {
                        val recording = uiState.isRecordingVoice
                        FilledIconButton(
                            onClick = {
                                if (recording) {
                                    viewModel.stopAndSendVoiceRecording(viewer)
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) viewModel.startVoiceRecording(context)
                                    else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (recording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (recording) MaterialTheme.colorScheme.onError else accent
                            ),
                            modifier = Modifier.size(44.dp).testTag("voice_record_btn")
                        ) {
                            Icon(
                                if (recording) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (recording) "Stop and send voice message" else "Record a voice message"
                            )
                        }
                    }
                }
            }
        }
    }

    actionTarget?.let { target ->
        MessageActionSheet(
            msg = target,
            isMine = target.senderUsername == viewer,
            viewer = viewer,
            onDismiss = { actionTarget = null },
            onReact = { emoji -> repo.reactToMessage(viewer, target.id, emoji) },
            onReply = { replyTarget = target },
            onPin = { repo.toggleMessageFlag(viewer, target.id, "pin") },
            onSave = { repo.toggleMessageFlag(viewer, target.id, "bookmark") },
            onEdit = { editTarget = target },
            onHistory = { historyTarget = target },
            onTranslate = {
                val targetLang = if (uiState.lang == LanguageCode.FR) "French" else "English"
                viewModel.translateChatMessageWithAi(target, targetLang)
            },
            onHide = { repo.toggleMessageFlag(viewer, target.id, "delete_for_me") },
            onUnsend = { repo.toggleMessageFlag(viewer, target.id, "delete_everyone") }
        )
    }

    if (showDialDialog) {
        val partner = uiState.partner
        var phone by remember(partner) { mutableStateOf(raw.workspace.partnerPhoneNumbers[partner].orEmpty()) }
        AlertDialog(
            onDismissRequest = { showDialDialog = false },
            title = { Text("Call ${partner.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save ${partner.displayName}'s number to launch Android Phone dialer & log your call.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        repo.setPartnerPhone(partner, phone)
                        repo.logCallSession(viewer, "audio", 0, "dialed")
                        showDialDialog = false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")))
                        }
                    },
                    enabled = phone.isNotBlank()
                ) { Text("Dial Now") }
            },
            dismissButton = { TextButton(onClick = { showDialDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onCreate = { q, opt1, opt2, opt3 ->
                val opts = listOf(opt1, opt2, opt3).filter { it.isNotBlank() }
                    .mapIndexed { idx, label -> ChatPollOption("o$idx", label) }
                repo.sendMessage(viewer, "poll", q, poll = ChatPoll(q, opts))
                showPollDialog = false
            }
        )
    }

    editTarget?.let { target ->
        var editedText by remember(target.id) { mutableStateOf(target.body) }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Edit Message") },
            text = {
                OutlinedTextField(editedText, { editedText = it }, label = { Text("Updated message") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        repo.editMessage(target.id, editedText)
                        editTarget = null
                    },
                    enabled = editedText.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("Cancel") } }
        )
    }

    historyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { historyTarget = null },
            title = { Text("Message Edit History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    target.editHistory.forEachIndexed { idx, prev ->
                        Text("${idx + 1}. $prev", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Current: ${target.body}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { TextButton(onClick = { historyTarget = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun SharedLinksTab(uiState: UniverseUiState, repo: com.aistudio.i2universe.data.UniverseRepository) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("reel") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WarmElevatedCard {
                SectionHeader("Shared Links Inbox", "Save reels, spots, songs, or date inspiration")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(url, { url = it }, label = { Text("URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("reel", "spot", "recipe", "song", "travel")) { c ->
                        FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        repo.addSharedLink(uiState.viewer, title, url, cat)
                        title = ""; url = ""
                    },
                    enabled = title.isNotBlank() && url.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save to Inbox") }
            }
        }
        items(uiState.raw.connection.sharedLinks, key = { it.id }) { item ->
            WarmElevatedCard {
                Text("${item.title} (${item.category})", style = MaterialTheme.typography.titleSmall)
                Text(item.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text("Saved by ${item.addedBy.displayName}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DarijaStickersTab(onSendSticker: (String) -> Unit) {
    val packs = listOf(
        "❤️ Kanbghik bzaf!",
        "🫂 Twahechtek bzaf!",
        "🫖 Atay time m3ak?",
        "☀️ Sbah l-khir hbibi",
        "🌙 Tsbah 3la khir & sweet dreams",
        "🥹 3afak don't stay mad",
        "😂 Mati9ch f hadchi hhh",
        "🧿 Allah yhfdek liya",
        "🫶 Dimam3ak f kolchi"
    )
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader("Moroccan & Darija Sticker Pack", "Tap any card to drop straight into chat")
        }
        items(packs) { st ->
            WarmElevatedCard(onClick = { onSendSticker(st) }) {
                Text(st, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CreatePollDialog(onDismiss: () -> Unit, onCreate: (String, String, String, String) -> Unit) {
    var q by remember { mutableStateOf("") }
    var o1 by remember { mutableStateOf("") }
    var o2 by remember { mutableStateOf("") }
    var o3 by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Couple Poll") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(q, { q = it }, label = { Text("Question") })
                OutlinedTextField(o1, { o1 = it }, label = { Text("Option 1") })
                OutlinedTextField(o2, { o2 = it }, label = { Text("Option 2") })
                OutlinedTextField(o3, { o3 = it }, label = { Text("Option 3 (optional)") })
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(q, o1, o2, o3) }, enabled = q.isNotBlank() && o1.isNotBlank() && o2.isNotBlank()) {
                Text("Post Poll")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
