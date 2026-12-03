package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.i2universe.domain.ChatLayout
import com.aistudio.i2universe.domain.ChatMessage
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.ui.components.MediaImport
import com.aistudio.i2universe.ui.components.SyncedImage
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import kotlin.math.roundToInt

private val chatReactions = listOf("❤️", "😂", "🫖", "😮", "😢", "👍")

/**
 * One chat bubble: yours on the right in the accent colour, theirs on the left in white.
 * Grouped bubbles share tighter corners; only the last one in a group gets a tail.
 * Swipe right to reply, press and hold for reactions and actions.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatBubble(
    msg: ChatMessage,
    isMine: Boolean,
    firstInGroup: Boolean,
    lastInGroup: Boolean,
    viewer: PartnerUsername,
    parent: ChatMessage?,
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    onReply: (ChatMessage) -> Unit,
    onOpenActions: (ChatMessage) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val repo = viewModel.repo
    var dragX by remember(msg.id) { mutableFloatStateOf(0f) }
    val shownX by animateFloatAsState(dragX, label = "swipe")
    val replyThreshold = 140f

    val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val metaColor = textColor.copy(alpha = 0.68f)
    val big = 20.dp
    val small = 6.dp
    val shape = if (isMine) {
        RoundedCornerShape(topStart = big, bottomStart = big, topEnd = if (firstInGroup) big else small, bottomEnd = if (lastInGroup) 4.dp else small)
    } else {
        RoundedCornerShape(topEnd = big, bottomEnd = big, topStart = if (firstInGroup) big else small, bottomStart = if (lastInGroup) 4.dp else small)
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = if (firstInGroup) 8.dp else 2.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Box(contentAlignment = Alignment.CenterStart) {
            // Reply hint revealed by the swipe
            Icon(
                Icons.AutoMirrored.Filled.Reply,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp).alpha((shownX / replyThreshold).coerceIn(0f, 1f))
            )
            Surface(
                color = bubbleColor,
                shape = shape,
                modifier = Modifier
                    .offset { IntOffset(shownX.roundToInt(), 0) }
                    .widthIn(max = 300.dp)
                    .pointerInput(msg.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragX > replyThreshold) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onReply(msg)
                                }
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f }
                        ) { change, amount ->
                            change.consume()
                            dragX = (dragX + amount).coerceIn(0f, 220f)
                        }
                    }
                    .clip(shape)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenActions(msg)
                        },
                        onLongClickLabel = "Message actions"
                    )
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (parent != null) {
                        Row(
                            Modifier.clip(RoundedCornerShape(8.dp)).background(textColor.copy(alpha = 0.10f))
                                .height(IntrinsicSize.Min).padding(end = 8.dp)
                        ) {
                            Box(Modifier.width(3.dp).fillMaxHeight().background(if (isMine) textColor else MaterialTheme.colorScheme.primary))
                            Column(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                                Text(parent.senderUsername.displayName, style = MaterialTheme.typography.labelMedium,
                                    color = if (isMine) textColor else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Text(ChatLayout.preview(parent), style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.8f), maxLines = 1)
                            }
                        }
                    }

                    if (msg.deletedForEveryone) {
                        Text("Message unsent", color = metaColor, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        when {
                            msg.kind == "image" && !msg.mediaUri.isNullOrBlank() -> SyncedImage(
                                uri = msg.mediaUri,
                                contentDescription = "Photo from ${msg.senderUsername.displayName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.width(240.dp).heightIn(min = 120.dp, max = 300.dp).clip(RoundedCornerShape(14.dp)),
                                fetch = { viewModel.ensurePhoto(context, it) }
                            )
                            msg.kind == "video" && !msg.mediaUri.isNullOrBlank() ->
                                if (MediaImport.isAvailableHere(msg.mediaUri)) VideoPlayer(msg.mediaUri, Modifier.width(240.dp).height(300.dp))
                                else Text("Video on ${msg.senderUsername.displayName}'s phone", color = metaColor, style = MaterialTheme.typography.bodyMedium)
                            msg.kind == "voice" && !msg.mediaUri.isNullOrBlank() -> VoiceRow(msg, textColor, uiState, viewModel)
                        }

                        if (msg.poll != null) {
                            Text(msg.poll.question, color = textColor, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                            val total = msg.poll.options.sumOf { it.votes.size }.coerceAtLeast(1)
                            msg.poll.options.forEach { opt ->
                                val voted = viewer in opt.votes
                                Box(
                                    Modifier.widthIn(min = 220.dp).height(36.dp).clip(RoundedCornerShape(10.dp))
                                        .background(textColor.copy(alpha = 0.10f))
                                        .clickable(role = Role.Button) { repo.votePoll(viewer, msg.id, opt.id) }
                                ) {
                                    Box(Modifier.fillMaxHeight().fillMaxWidth(opt.votes.size / total.toFloat())
                                        .background(textColor.copy(alpha = if (voted) 0.28f else 0.14f)))
                                    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(opt.label, color = textColor, style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (voted) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                                        Text("${opt.votes.size}", color = textColor, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        } else if (msg.kind != "voice" && msg.kind != "image" && msg.kind != "video") {
                            if (msg.viewOnce && !isMine && !msg.viewedByRecipient) {
                                Row(
                                    Modifier.clip(RoundedCornerShape(10.dp)).background(textColor.copy(alpha = 0.10f))
                                        .clickable(role = Role.Button) { repo.markViewOnceViewed(msg.id) }.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Visibility, null, tint = textColor, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Tap to view once", color = textColor, style = MaterialTheme.typography.bodyMedium)
                                }
                            } else {
                                Text(
                                    msg.body,
                                    color = textColor,
                                    style = if (msg.kind == "sticker") MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge
                                )
                            }
                            if (!msg.translatedText.isNullOrBlank()) {
                                HorizontalDivider(color = textColor.copy(alpha = 0.18f))
                                Text(msg.translatedText, color = textColor.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    // Meta: flags, time and receipts, bottom-right like iMessage/Telegram
                    Row(
                        Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (msg.pinned) Icon(Icons.Filled.PushPin, "Pinned", tint = metaColor, modifier = Modifier.size(12.dp))
                        if (viewer in msg.bookmarkedBy) Icon(Icons.Filled.Bookmark, "Saved", tint = metaColor, modifier = Modifier.size(12.dp))
                        if (msg.viewOnce) Icon(Icons.Filled.VisibilityOff, "View once", tint = metaColor, modifier = Modifier.size(12.dp))
                        if (msg.expiresAtEpochMs != null) Icon(Icons.Filled.Timer, "Disappearing", tint = metaColor, modifier = Modifier.size(12.dp))
                        if (msg.editedAt != null) Text("edited", style = MaterialTheme.typography.labelSmall, color = metaColor)
                        Text(ChatLayout.timeLabel(msg), style = MaterialTheme.typography.labelSmall, color = metaColor)
                        if (isMine) {
                            Text(if (msg.readByRecipientAt != null) "✓✓" else "✓", style = MaterialTheme.typography.labelSmall,
                                color = metaColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Reaction pill hanging off the bubble
        if (msg.reactions.isNotEmpty()) {
            val grouped = msg.reactions.groupBy { it.emoji }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.offset(y = (-6).dp).padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(50)).clickable(role = Role.Button) { onOpenActions(msg) }
            ) {
                Text(
                    grouped.entries.joinToString(" ") { (e, l) -> if (l.size > 1) "$e${l.size}" else e },
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceRow(msg: ChatMessage, textColor: Color, uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val playing = uiState.playingAudioUri == msg.mediaUri
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(textColor.copy(alpha = 0.15f))
                .clickable(role = Role.Button) { msg.mediaUri?.let { viewModel.toggleAudioPlayback(it) } },
            contentAlignment = Alignment.Center
        ) {
            Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                contentDescription = if (playing) "Stop voice message" else "Play voice message", tint = textColor)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Voice message", color = textColor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(ChatLayout.formatDuration(msg.durationSec), color = textColor.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "${uiState.playbackSpeed}×",
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(textColor.copy(alpha = 0.12f))
                .clickable(role = Role.Button) { viewModel.cyclePlaybackSpeed() }.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Press-and-hold sheet: a reaction row on top, then message actions (iMessage / Telegram). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionSheet(
    msg: ChatMessage,
    isMine: Boolean,
    viewer: PartnerUsername,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onPin: () -> Unit,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onHide: () -> Unit,
    onUnsend: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var confirmUnsend by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            if (!msg.deletedForEveryone) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    chatReactions.forEach { e ->
                        val mine = msg.reactions.any { it.username == viewer && it.emoji == e }
                        Text(
                            e, fontSize = 28.sp,
                            modifier = Modifier.clip(CircleShape)
                                .background(if (mine) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable(role = Role.Button) { onReact(e); onDismiss() }.padding(8.dp)
                        )
                    }
                }
            }
            Text(
                ChatLayout.preview(msg),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            HorizontalDivider()
            fun go(action: () -> Unit) { action(); onDismiss() }
            if (!msg.deletedForEveryone) {
                SheetAction(Icons.AutoMirrored.Filled.Reply, "Reply") { go(onReply) }
                if (msg.kind == "text" || msg.kind == "sticker") {
                    SheetAction(Icons.Filled.ContentCopy, "Copy") { go { clipboard.setText(AnnotatedString(msg.body)) } }
                }
                SheetAction(Icons.Filled.PushPin, if (msg.pinned) "Unpin" else "Pin") { go(onPin) }
                SheetAction(Icons.Filled.Bookmark, if (viewer in msg.bookmarkedBy) "Remove from saved" else "Save") { go(onSave) }
                if (isMine && msg.kind == "text") SheetAction(Icons.Filled.Edit, "Edit") { go(onEdit) }
                if (msg.editHistory.isNotEmpty()) SheetAction(Icons.Filled.History, "Edit history") { go(onHistory) }
            }
            SheetAction(Icons.Filled.VisibilityOff, "Hide for me") { go(onHide) }
            if (isMine && !msg.deletedForEveryone) {
                SheetAction(Icons.Filled.Delete, "Unsend for both", destructive = true) { confirmUnsend = true }
            }
        }
    }
    if (confirmUnsend) {
        AlertDialog(
            onDismissRequest = { confirmUnsend = false },
            title = { Text("Unsend message?") },
            text = { Text("It will be removed for both of you.") },
            confirmButton = { TextButton(onClick = { confirmUnsend = false; onUnsend(); onDismiss() }) { Text("Unsend", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmUnsend = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, destructive: Boolean = false, onClick: () -> Unit) {
    val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}
