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

        // Search + filter bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search EN/FR/Darija (3afak, atay)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_search_input")
            )
            FilterChip(
                selected = filterMode == "pinned",
                onClick = { filterMode = if (filterMode == "pinned") "all" else "pinned" },
                label = { Text("📌") }
            )
            FilterChip(
                selected = filterMode == "bookmarked",
                onClick = { filterMode = if (filterMode == "bookmarked") "all" else "bookmarked" },
                label = { Text("🔖") }
            )
        }

        // Chat Wallpaper Theme Selector & Export / Dial Strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(listOf("cream" to "🎨 Cream", "rose" to "🌹 Rose", "midnight" to "🌌 Stars", "desert" to "🏜️ Sahara")) { (id, lbl) ->
                FilterChip(
                    selected = raw.workspace.chatWallpaperId == id,
                    onClick = { repo.setChatWallpaper(id) },
                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                )
            }
            item {
                AssistChip(
                    onClick = {
                        val next = when (disappearingMinutes) {
                            null -> 5
                            5 -> 60
                            else -> null
                        }
                        disappearingMinutes = next
                    },
                    label = {
                        Text(
                            if (disappearingMinutes == null) "⏳ Ephemeral: Off" else "⏳ ${disappearingMinutes}m",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
            item {
                AssistChip(
                    onClick = { showDialDialog = true },
                    label = { Text("📞 Call", style = MaterialTheme.typography.labelSmall) }
                )
            }
            item {
                AssistChip(
                    onClick = {
                        val transcript = visibleMessages.joinToString("\n") { m ->
                            "[${m.createdAt.take(16)}] ${m.senderUsername.displayName}: ${m.body}"
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "I² Universe Chat Export")
                            putExtra(Intent.EXTRA_TEXT, transcript.ifBlank { "No messages yet." })
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Chat Transcript"))
                    },
                    label = { Text("📄 Export", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        val wallpaperColor = when (raw.workspace.chatWallpaperId) {
            "rose" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            "midnight" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
            "desert" -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.background
        }

        // Messages list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(wallpaperColor),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleMessages.isEmpty()) {
                item {
                    WarmElevatedCard {
                        Text(
                            text = "Start your private sanctuary chat. Send a message, Darija sticker, photo, poll, or voice note.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(visibleMessages, key = { it.id }) { msg ->
                val isMine = msg.senderUsername == viewer
                val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = bubbleColor,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        ),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (msg.replyToId != null) {
                                val parent = raw.messages.firstOrNull { it.id == msg.replyToId }
                                if (parent != null) {
                                    Surface(
                                        color = textColor.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "↩ ${parent.senderUsername.displayName}: ${parent.body.take(40)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (!msg.mediaUri.isNullOrBlank() && msg.kind == "image") {
                                com.aistudio.i2universe.ui.components.SyncedImage(
                                    uri = msg.mediaUri,
                                    contentDescription = "Shared photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    fetch = { viewModel.ensurePhoto(context, it) }
                                )
                            }

                            if (msg.kind == "voice" && !msg.mediaUri.isNullOrBlank()) {
                                val isPlaying = uiState.playingAudioUri == msg.mediaUri
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.toggleAudioPlayback(msg.mediaUri) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                            contentDescription = "Play voice note",
                                            tint = textColor
                                        )
                                    }
                                    Text("🎤 Voice Note (${msg.durationSec ?: 1}s)", color = textColor, style = MaterialTheme.typography.bodyMedium)
                                    TextButton(onClick = { viewModel.cyclePlaybackSpeed() }) {
                                        Text("${uiState.playbackSpeed}x", color = textColor)
                                    }
                                }
                            }

                            if (msg.poll != null) {
                                Text("📊 ${msg.poll.question}", color = textColor, fontWeight = FontWeight.Bold)
                                msg.poll.options.forEach { opt ->
                                    val voted = viewer in opt.votes
                                    Surface(
                                        color = textColor.copy(alpha = if (voted) 0.25f else 0.12f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { repo.votePoll(viewer, msg.id, opt.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(opt.label, color = textColor, style = MaterialTheme.typography.bodySmall)
                                            Text("${opt.votes.size} vote(s)", color = textColor, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            } else if (msg.kind != "voice") {
                                if (msg.viewOnce && !isMine && !msg.viewedByRecipient) {
                                    FilledTonalButton(onClick = { repo.markViewOnceViewed(msg.id) }) {
                                        Text("👁️ Tap to Reveal View-Once Note")
                                    }
                                } else {
                                    Text(msg.body, color = textColor, style = MaterialTheme.typography.bodyLarge)
                                }
                                if (!msg.translatedText.isNullOrBlank()) {
                                    Text(
                                        text = "✨ ${msg.translatedText}",
                                        color = textColor.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (msg.pinned) Text("📌", style = MaterialTheme.typography.labelSmall)
                                if (viewer in msg.bookmarkedBy) Text("🔖", style = MaterialTheme.typography.labelSmall)
                                if (msg.editedAt != null) Text("(edited)", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.72f))
                                if (msg.viewOnce) Text("👁️ 1×", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.72f))
                                if (msg.expiresAtEpochMs != null) Text("⏳", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.72f))
                                Text(
                                    text = buildString {
                                        append(msg.createdAt.take(16).replace("T", " "))
                                        if (isMine && msg.readByRecipientAt != null) append(" ✓✓")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }

                    // Quick action strip below bubble
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        listOf("❤️", "😂", "🫖").forEach { em ->
                            val count = msg.reactions.count { it.emoji == em }
                            Text(
                                text = if (count > 0) "$em $count" else em,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clickable { repo.reactToMessage(viewer, msg.id, em) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { replyTarget = msg }
                                .padding(horizontal = 4.dp)
                        )
                        Text(
                            text = if (msg.pinned) "Unpin" else "Pin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { repo.toggleMessageFlag(viewer, msg.id, "pin") }
                                .padding(horizontal = 4.dp)
                        )
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { repo.toggleMessageFlag(viewer, msg.id, "bookmark") }
                                .padding(horizontal = 4.dp)
                        )
                        if (isMine && !msg.deletedForEveryone && msg.kind == "text") {
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { editTarget = msg }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                        if (msg.editHistory.isNotEmpty()) {
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { historyTarget = msg }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                        if (msg.kind == "text" && !msg.deletedForEveryone) {
                            Text(
                                text = "✨ Translate",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .clickable {
                                        val targetLang = if (uiState.lang == LanguageCode.FR) "French" else "English"
                                        viewModel.translateChatMessageWithAi(msg, targetLang)
                                    }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                        Text(
                            text = "Hide",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { repo.toggleMessageFlag(viewer, msg.id, "delete_for_me") }
                                .padding(horizontal = 4.dp)
                        )
                        if (isMine && !msg.deletedForEveryone) {
                            Text(
                                text = "Unsend",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clickable { repo.toggleMessageFlag(viewer, msg.id, "delete_everyone") }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Composer bar
        Surface(tonalElevation = 3.dp, shadowElevation = 4.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (replyTarget != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Replying to: ${replyTarget?.body?.take(42)}", style = MaterialTheme.typography.labelSmall)
                        IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Filled.Photo, contentDescription = "Attach photo or video")
                    }
                    IconButton(onClick = { showPollDialog = true }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Filled.Poll, contentDescription = "Create poll")
                    }
                    IconButton(
                        onClick = {
                            if (uiState.isRecordingVoice) {
                                viewModel.stopAndSendVoiceRecording(viewer)
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) viewModel.startVoiceRecording(context)
                                else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.size(44.dp).testTag("voice_record_btn")
                    ) {
                        Icon(
                            imageVector = if (uiState.isRecordingVoice) Icons.Filled.StopCircle else Icons.Filled.Mic,
                            contentDescription = "Record voice note",
                            tint = if (uiState.isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { viewOnceMode = !viewOnceMode },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = "Toggle view-once",
                            tint = if (viewOnceMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = {
                            Text(
                                when {
                                    uiState.isRecordingVoice -> "Recording audio..."
                                    viewOnceMode -> "View-once note..."
                                    else -> "Message ${uiState.partner.displayName}..."
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    FilledIconButton(
                        onClick = {
                            if (messageInput.isNotBlank()) {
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
                            }
                        },
                        enabled = messageInput.isNotBlank(),
                        modifier = Modifier.size(48.dp).testTag("chat_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                    }
                }
            }
        }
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
