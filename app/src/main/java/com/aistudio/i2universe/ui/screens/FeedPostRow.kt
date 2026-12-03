package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.i2universe.data.*
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.ui.components.MediaImport
import com.aistudio.i2universe.ui.components.PartnerAvatar
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.Instant

/**
 * A feed post laid out like Bluesky: avatar column on the left; name, handle and time on
 * one line; text and media; then a quiet grey action bar. Sits on a flat grouped card.
 */
@Composable
fun FeedPostRow(post: FeedPost, viewer: PartnerUsername, viewModel: UniverseViewModel) {
    val repo = viewModel.repo
    val mine = post.author == viewer
    var menuOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showEmoji by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<FeedComment?>(null) }
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            PartnerAvatar(user = post.author, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // Header: Name  @handle · 2h  [pinned]  …
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(post.author.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    val meta = buildList {
                        add("@${post.author.id}")
                        add(relativeTime(FeedEngine.effectiveTime(post).toString()))
                        if (post.editedAt != null) add("edited")
                    }.joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = secondary, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.MoreHoriz, contentDescription = "Post options", tint = secondary)
                        }
                        PostMenu(post, viewer, mine, menuOpen, onDismiss = { menuOpen = false },
                            onEdit = { editing = true }, onDelete = { confirmDelete = true }, viewModel = viewModel)
                    }
                }
                val badges = buildList {
                    if (post.pinned) add("Pinned")
                    if (post.isDraft) add("Draft · only you can see this")
                    if (!post.isDraft && FeedEngine.effectiveTime(post).isAfter(Instant.now())) add("Scheduled")
                    if (post.archived) add("Archived")
                    when (post.kind) {
                        "question" -> add("Question")
                        "life_update" -> add("Life update")
                        "quote" -> add("Quote")
                        "poll" -> add("Poll")
                    }
                }
                if (badges.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (post.pinned) Icon(Icons.Filled.PushPin, null, tint = secondary, modifier = Modifier.size(12.dp).padding(end = 2.dp))
                        Text(badges.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = secondary)
                    }
                }

                if (post.text.isNotBlank()) {
                    Text(
                        if (post.kind == "quote") "“${post.text}”" else post.text,
                        style = if (post.kind == "quote") MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 2.dp, end = 8.dp)
                    )
                }
                if (post.hashtags.isNotEmpty()) {
                    Text(post.hashtags.joinToString("  ") { "#$it" }, color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
                }

                val ctx = androidx.compose.ui.platform.LocalContext.current
                PostMedia(post) { viewModel.ensurePhoto(ctx, it) }
                if (post.kind == "poll" && post.pollOptions.isNotEmpty()) PostPoll(post, viewer, viewModel)

                // Reaction summary, like Bluesky's counts but with emoji.
                if (post.reactions.isNotEmpty()) {
                    val grouped = post.reactions.groupBy { it.emoji }
                    Text(
                        grouped.entries.joinToString("  ") { (e, l) -> if (l.size > 1) "$e ${l.size}" else e },
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (!post.isDraft) {
                    val liked = post.reactions.any { it.username == viewer && it.emoji == "❤️" }
                    val saved = viewer in post.savedBy
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        ActionButton(Icons.Outlined.ChatBubbleOutline, "Comment", post.comments.size.takeIf { it > 0 }?.toString(), secondary) {
                            showComments = !showComments
                        }
                        ActionButton(
                            if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            if (liked) "Unlike" else "Like",
                            null,
                            if (liked) Color(0xFFEC4899) else secondary
                        ) { repo.reactToFeedPost(post.id, viewer, "❤️") }
                        ActionButton(Icons.Outlined.EmojiEmotions, "React", null, secondary) { showEmoji = !showEmoji }
                        Spacer(Modifier.weight(1f))
                        ActionButton(
                            if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            if (saved) "Remove from saved" else "Save",
                            null,
                            if (saved) MaterialTheme.colorScheme.primary else secondary
                        ) { repo.toggleFeedSaved(post.id, viewer) }
                    }
                    if (showEmoji) {
                        Row(Modifier.padding(bottom = 4.dp)) {
                            FeedEngine.quickReactions.forEach { e ->
                                val chosen = post.reactions.any { it.username == viewer && it.emoji == e }
                                Text(e, fontSize = 22.sp, modifier = Modifier.clip(CircleShape)
                                    .background(if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable(role = Role.Button) { repo.reactToFeedPost(post.id, viewer, e); showEmoji = false }
                                    .padding(8.dp))
                            }
                        }
                    }

                    // Comments
                    val threaded = FeedEngine.threadedComments(post.comments)
                    if (showComments) {
                        threaded.forEach { (c, depth) ->
                            Row(Modifier.padding(start = (depth * 22).dp, top = 6.dp), verticalAlignment = Alignment.Top) {
                                PartnerAvatar(user = c.author, size = 24.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(c.author.displayName, style = MaterialTheme.typography.labelLarge)
                                        Text("  ${relativeTime(c.createdAt)}", style = MaterialTheme.typography.labelSmall, color = secondary)
                                    }
                                    Text(c.text, style = MaterialTheme.typography.bodyMedium)
                                    Row {
                                        if (depth == 0) Text("Reply", style = MaterialTheme.typography.labelMedium, color = secondary,
                                            modifier = Modifier.clickable(role = Role.Button) { replyTo = c }.padding(end = 16.dp, top = 2.dp))
                                        if (c.author == viewer) Text("Delete", style = MaterialTheme.typography.labelMedium, color = secondary,
                                            modifier = Modifier.clickable(role = Role.Button) { repo.deleteFeedComment(post.id, c.id, viewer) }.padding(top = 2.dp))
                                    }
                                }
                            }
                        }
                        replyTo?.let { r ->
                            Text("Replying to ${r.author.displayName} · Cancel", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(role = Role.Button) { replyTo = null }.padding(top = 8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp, end = 8.dp)) {
                            TextField(
                                value = comment,
                                onValueChange = { comment = it },
                                placeholder = { Text(if (replyTo != null) "Write your reply" else "Add a comment") },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            )
                            TextButton(
                                onClick = {
                                    repo.addFeedComment(post.id, viewer, comment, replyTo?.id)
                                    comment = ""; replyTo = null
                                },
                                enabled = comment.isNotBlank()
                            ) { Text("Post", fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
                if (post.isDraft && mine) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    TextButton(onClick = {
                        repo.publishDraft(post.id, viewer)
                        viewModel.sharePhotos(ctx, post.mediaUris)
                    }) { Text("Publish now", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }

    if (editing) {
        var draft by remember { mutableStateOf(post.text) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Edit Post") },
            text = { OutlinedTextField(draft, { draft = it }, minLines = 3, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { repo.editFeedPost(post.id, viewer, draft); editing = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Post?") },
            text = { Text("It will be removed for both of you, along with its comments. This can't be undone. You can archive it instead.") },
            confirmButton = {
                TextButton(onClick = { repo.deleteFeedPost(post.id, viewer); confirmDelete = false }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ActionButton(icon: ImageVector, description: String, count: String?, tint: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(19.dp))
        if (count != null) {
            Spacer(Modifier.width(4.dp))
            Text(count, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
}

@Composable
private fun PostMenu(
    post: FeedPost,
    viewer: PartnerUsername,
    mine: Boolean,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    viewModel: UniverseViewModel
) {
    val repo = viewModel.repo
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (!post.isDraft) {
            DropdownMenuItem(text = { Text(if (post.pinned) "Unpin" else "Pin to top") }, onClick = { repo.toggleFeedPin(post.id); onDismiss() })
            DropdownMenuItem(text = { Text("Keep as a memory") }, onClick = {
                repo.saveFeedPostAsMemory(post, viewer); onDismiss()
                viewModel.showBanner("Added to your Memory Wall.")
            })
        }
        if (mine) {
            DropdownMenuItem(text = { Text("Edit") }, onClick = { onEdit(); onDismiss() })
            if (!post.isDraft) DropdownMenuItem(
                text = { Text(if (post.archived) "Restore to feed" else "Archive") },
                onClick = { repo.setFeedPostArchived(post.id, viewer, !post.archived); onDismiss() }
            )
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { onDelete(); onDismiss() })
        }
    }
}

/** Photos in a Bluesky-like grid (1 large, 2 side-by-side, 3–4 as a 2×2), then any videos. */
@Composable
private fun PostMedia(post: FeedPost, fetch: suspend (String) -> Boolean) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val videosHere = post.mediaUris.filter { VideoEditEngine.isVideoUri(it) && MediaImport.isAvailableHere(it) }
    val missingVideos = post.mediaUris.count { VideoEditEngine.isVideoUri(it) } - videosHere.size
    // Photos sync between phones; SyncedImage downloads any that aren't here yet.
    val photosHere = post.mediaUris.filterNot { VideoEditEngine.isVideoUri(it) }
    val missingPhotos = 0
    @Composable
    fun AsyncImage(model: String, contentDescription: String?, contentScale: ContentScale, modifier: Modifier) =
        com.aistudio.i2universe.ui.components.SyncedImage(model, contentDescription, modifier, contentScale, fetch)
    val shape = RoundedCornerShape(12.dp)
    val gap = 3.dp

    Column(Modifier.padding(top = 8.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (photosHere.size) {
            0 -> Unit
            1 -> AsyncImage(photosHere[0], "Photo by ${post.author.displayName}", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).clip(shape))
            2 -> Row(Modifier.fillMaxWidth().height(200.dp).clip(shape), horizontalArrangement = Arrangement.spacedBy(gap)) {
                photosHere.take(2).forEach { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight()) }
            }
            3, 4 -> Column(Modifier.fillMaxWidth().height(260.dp).clip(shape), verticalArrangement = Arrangement.spacedBy(gap)) {
                photosHere.take(4).chunked(2).forEach { rowItems ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        rowItems.forEach { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
            }
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(photosHere) { uri ->
                    AsyncImage(uri, null, contentScale = ContentScale.Crop, modifier = Modifier.size(width = 220.dp, height = 280.dp).clip(shape))
                }
            }
        }
        videosHere.forEach { v -> VideoPlayer(v, Modifier.fillMaxWidth().height(320.dp)) }
        if (missingPhotos > 0 || missingVideos > 0) {
            val parts = listOfNotNull(
                missingPhotos.takeIf { it > 0 }?.let { "$it photo${if (it > 1) "s" else ""}" },
                missingVideos.takeIf { it > 0 }?.let { "$it video${if (it > 1) "s" else ""}" }
            )
            Box(
                Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp)
            ) {
                Text("${parts.joinToString(" and ")} saved on ${post.author.displayName}'s phone", style = MaterialTheme.typography.bodySmall, color = secondary)
            }
        }
    }
}

@Composable
private fun PostPoll(post: FeedPost, viewer: PartnerUsername, viewModel: UniverseViewModel) {
    val pct = FeedEngine.pollPercentages(post)
    val voted = post.pollOptions.any { viewer in it.voters }
    Column(Modifier.padding(top = 8.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        post.pollOptions.forEachIndexed { i, opt ->
            val chosen = viewer in opt.voters
            val fill = if (voted) pct[i] / 100f else 0f
            Box(
                Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(role = Role.Button, enabled = !post.isDraft) { viewModel.repo.voteFeedPoll(post.id, viewer, i) }
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(
                    if (chosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ))
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(opt.text, style = MaterialTheme.typography.bodyMedium, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f))
                    if (voted) Text("${pct[i]}%", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Text(
            if (voted) "${post.pollOptions.sumOf { it.voters.size }} vote(s) · tap your choice again to undo" else "Tap to vote. Results appear after you vote.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
