package com.aistudio.i2universe.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aistudio.i2universe.data.*
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.domain.FeedEngine.FeedFilter
import com.aistudio.i2universe.ui.components.MediaImport
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

private val storyColors = listOf(0xFF7A1F3D, 0xFF2E3A59, 0xFF1F6F5C, 0xFFB5562B, 0xFF5B3A8C, 0xFF111111)

private fun relativeTime(iso: String, now: Instant = Instant.now()): String {
    val t = runCatching { Instant.parse(iso) }.getOrNull() ?: return ""
    val mins = Duration.between(t, now).toMinutes()
    return when {
        mins < 1 -> "just now"
        mins < 60 -> "${mins}m"
        mins < 60 * 24 -> "${mins / 60}h"
        else -> "${mins / (60 * 24)}d"
    }
}

/** The private couple feed with a stories row on top. Only Idriss and Imane ever see it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedAndStoriesTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val repo = viewModel.repo
    val raw = uiState.raw
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = Instant.now()

    var filter by remember { mutableStateOf(FeedFilter.ALL) }
    var kind by remember { mutableStateOf("text") }
    var text by remember { mutableStateOf("") }
    var media by remember { mutableStateOf(listOf<String>()) }
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    var scheduleHours by remember { mutableStateOf(0L) }
    var importing by remember { mutableStateOf(false) }
    var openStories by remember { mutableStateOf<List<Story>?>(null) }
    var showStoryComposer by remember { mutableStateOf(false) }
    var showVideoEditor by remember { mutableStateOf(false) }

    // Count unread before marking the feed seen.
    val unread = remember(raw.feedPosts.size) {
        FeedEngine.unreadCount(raw.feedPosts, viewer, raw.feedLastSeen[viewer], now)
    }
    LaunchedEffect(raw.feedPosts.size) { repo.markFeedSeen(viewer) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            importing = true
            val copied = uris.mapNotNull { MediaImport.importImage(context, it) }
            media = (media + copied).take(10)
            importing = false
            if (copied.size < uris.size) viewModel.showBanner("Some photos couldn't be added.")
        }
    }

    fun resetComposer() {
        text = ""; media = emptyList(); pollOptions = listOf("", ""); kind = "text"; scheduleHours = 0L
    }

    fun submit(asDraft: Boolean) {
        val opts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }
        when {
            kind == "poll" && opts.size < 2 -> viewModel.showBanner("A poll needs at least 2 options.")
            text.isBlank() && media.isEmpty() -> viewModel.showBanner("Write something or add a photo.")
            else -> {
                val effectiveKind = when {
                    kind == "text" && media.any { VideoEditEngine.isVideoUri(it) } -> "video"
                    kind == "text" && media.isNotEmpty() -> "photo"
                    else -> kind
                }
                val publishAt = if (scheduleHours > 0 && !asDraft) Instant.now().plusSeconds(scheduleHours * 3600) else null
                repo.addFeedPost(viewer, effectiveKind, text, media, opts, asDraft, publishAt)
                viewModel.showBanner(
                    when {
                        asDraft -> "Draft saved. Only you can see it."
                        publishAt != null -> "Scheduled. ${viewer.partner().displayName} will see it in $scheduleHours h."
                        else -> "Posted to your private feed."
                    }
                )
                resetComposer()
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ---------- Stories row ----------
        item {
            val grouped = FeedEngine.activeStoriesByAuthor(raw.stories, viewer, now)
            val myHighlights = raw.storyHighlights.sortedBy { it.createdAt }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    StoryBubble(
                        label = "Add story",
                        ring = MaterialTheme.colorScheme.outline,
                        onClick = { showStoryComposer = true }
                    ) { Icon(Icons.Filled.Add, contentDescription = "Add a story") }
                }
                items(grouped, key = { it.first.id }) { (author, list) ->
                    val unseen = FeedEngine.hasUnseen(list, viewer)
                    StoryBubble(
                        label = if (author == viewer) "Your story" else author.displayName,
                        ring = if (unseen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        onClick = { openStories = list }
                    ) {
                        val first = list.first()
                        if (first.mediaUri != null) {
                            AsyncImage(first.mediaUri, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Box(Modifier.fillMaxSize().background(Color(first.backgroundArgb)), contentAlignment = Alignment.Center) {
                                Text(author.displayName.take(1), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                items(myHighlights, key = { "h${it.id}" }) { h ->
                    StoryBubble(
                        label = h.title,
                        ring = MaterialTheme.colorScheme.tertiary,
                        onClick = { if (h.stories.isNotEmpty()) openStories = h.stories }
                    ) {
                        val first = h.stories.firstOrNull()
                        if (first?.mediaUri != null) {
                            AsyncImage(first.mediaUri, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Box(Modifier.fillMaxSize().background(Color(first?.backgroundArgb ?: 0xFF444444)), contentAlignment = Alignment.Center) {
                                Text("★", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // ---------- Composer ----------
        item {
            WarmElevatedCard {
                SectionHeader("Share with ${viewer.partner().displayName}", "Private feed. No one else can see it.")
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("text" to "Post", "poll" to "Poll", "question" to "Question", "life_update" to "Life update", "quote" to "Quote")
                        .forEach { (k, label) -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(label) }) }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = {
                        Text(
                            when (kind) {
                                "poll" -> "Ask a question"
                                "question" -> "Ask ${viewer.partner().displayName} anything"
                                "quote" -> "A quote that made you think of us"
                                "life_update" -> "What's new?"
                                else -> "What's on your mind? Use #tags and @${viewer.partner().id}"
                            }
                        )
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("feed_composer_text")
                )
                if (kind == "poll") {
                    pollOptions.forEachIndexed { i, opt ->
                        OutlinedTextField(
                            value = opt,
                            onValueChange = { v -> pollOptions = pollOptions.toMutableList().also { it[i] = v } },
                            label = { Text("Option ${i + 1}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (pollOptions.size < 4) TextButton(onClick = { pollOptions = pollOptions + "" }) { Text("+ Add option") }
                }
                if (media.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        items(media) { uri ->
                            Box {
                                if (VideoEditEngine.isVideoUri(uri)) {
                                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                                        Text("🎬", fontSize = 26.sp)
                                    }
                                } else {
                                    AsyncImage(uri, null, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)))
                                }
                                Text(
                                    "✕",
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                        .clickable { media = media - uri }.padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !importing && kind != "poll"
                    ) { Text(if (importing) "Adding…" else "Photos (${media.size}/10)") }
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = { showVideoEditor = true },
                        enabled = !importing && kind != "poll" && media.size < 10
                    ) { Text("Reel") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Publish:", style = MaterialTheme.typography.labelMedium)
                    listOf(0L to "now", 1L to "1h", 24L to "24h").forEach { (h, l) ->
                        FilterChip(
                            selected = scheduleHours == h,
                            onClick = { scheduleHours = h },
                            label = { Text(l) },
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { submit(asDraft = true) }, modifier = Modifier.weight(1f)) { Text("Save draft") }
                    Button(onClick = { submit(asDraft = false) }, modifier = Modifier.weight(1f).testTag("feed_publish_btn")) {
                        Text(if (scheduleHours > 0) "Schedule" else "Post")
                    }
                }
                if (media.isNotEmpty()) {
                    Text(
                        "Photos are stored on this phone for now and appear on ${viewer.partner().displayName}'s phone once media sync is set up. Location data is removed.",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // ---------- Filters ----------
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FeedFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(if (f == FeedFilter.ALL && unread > 0) "${f.label} · $unread new" else f.label) }
                    )
                }
            }
        }

        val posts = FeedEngine.visibleFeed(raw.feedPosts, viewer, filter, now)
        if (posts.isEmpty()) {
            item {
                Text(
                    when (filter) {
                        FeedFilter.ALL -> "Nothing here yet. Write the first post, just for the two of you."
                        FeedFilter.DRAFTS -> "No drafts. Drafts are only visible to you."
                        else -> "No posts in ${filter.label}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
        items(posts, key = { it.id }) { post ->
            FeedPostCard(post, viewer, viewModel)
        }
    }

    if (showStoryComposer) {
        StoryComposerDialog(viewer, viewModel, onDismiss = { showStoryComposer = false })
    }
    if (showVideoEditor) {
        VideoEditorDialog(
            onDismiss = { showVideoEditor = false },
            onExported = { uri ->
                media = (media + uri).take(10)
                showVideoEditor = false
                viewModel.showBanner("Reel added to your post.")
            }
        )
    }
    openStories?.let { list ->
        StoryViewer(list, viewer, viewModel, onClose = { openStories = null })
    }
}

@Composable
private fun StoryBubble(label: String, ring: Color, onClick: () -> Unit, content: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp).clickable(onClick = onClick)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).border(2.5.dp, ring, CircleShape).padding(4.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) { content() }
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedPostCard(post: FeedPost, viewer: PartnerUsername, viewModel: UniverseViewModel) {
    val repo = viewModel.repo
    var menuOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<FeedComment?>(null) }
    var showComments by remember { mutableStateOf(post.comments.size <= 2) }
    val mine = post.author == viewer

    WarmElevatedCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(post.author.displayName, fontWeight = FontWeight.Bold)
                val labels = buildList {
                    add(relativeTime(FeedEngine.effectiveTime(post).toString()))
                    if (post.kind != "text" && post.kind != "photo") add(post.kind.replace('_', ' '))
                    if (post.pinned) add("📌 pinned")
                    if (post.isDraft) add("draft")
                    if (!post.isDraft && FeedEngine.effectiveTime(post).isAfter(Instant.now())) add("scheduled")
                    if (post.editedAt != null) add("edited")
                }
                Text(labels.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Post options") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (!post.isDraft) {
                        DropdownMenuItem(text = { Text(if (post.pinned) "Unpin" else "Pin") }, onClick = { repo.toggleFeedPin(post.id); menuOpen = false })
                        DropdownMenuItem(text = { Text(if (viewer in post.savedBy) "Remove from saved" else "Save") }, onClick = { repo.toggleFeedSaved(post.id, viewer); menuOpen = false })
                        DropdownMenuItem(text = { Text("Keep as a memory") }, onClick = {
                            repo.saveFeedPostAsMemory(post, viewer); menuOpen = false
                            viewModel.showBanner("Added to your Memory Wall.")
                        })
                    }
                    if (mine) {
                        if (post.isDraft) DropdownMenuItem(text = { Text("Publish now") }, onClick = { repo.publishDraft(post.id, viewer); menuOpen = false })
                        DropdownMenuItem(text = { Text("Edit") }, onClick = { editing = true; menuOpen = false })
                        if (!post.isDraft) DropdownMenuItem(
                            text = { Text(if (post.archived) "Restore to feed" else "Archive") },
                            onClick = { repo.setFeedPostArchived(post.id, viewer, !post.archived); menuOpen = false }
                        )
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { confirmDelete = true; menuOpen = false })
                    }
                }
            }
        }
        if (post.text.isNotBlank()) {
            Text(
                if (post.kind == "quote") "“${post.text}”" else post.text,
                style = if (post.kind == "quote") MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        val videosHere = post.mediaUris.filter { VideoEditEngine.isVideoUri(it) && MediaImport.isAvailableHere(it) }
        videosHere.forEach { v ->
            VideoPlayer(v, Modifier.fillMaxWidth().height(320.dp).padding(vertical = 4.dp))
        }
        val photoUris = post.mediaUris.filterNot { VideoEditEngine.isVideoUri(it) }
        val missingVideos = post.mediaUris.count { VideoEditEngine.isVideoUri(it) } - videosHere.size
        if (missingVideos > 0) {
            Text("🎬 $missingVideos video(s) on ${post.author.displayName}'s phone", style = MaterialTheme.typography.labelMedium)
        }
        if (photoUris.isNotEmpty()) {
            val here = photoUris.filter { MediaImport.isAvailableHere(it) }
            if (here.isEmpty()) {
                Text("📷 ${post.mediaUris.size} photo(s) on ${post.author.displayName}'s phone", style = MaterialTheme.typography.labelMedium)
            } else if (here.size == 1) {
                AsyncImage(here.first(), "Photo by ${post.author.displayName}", contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).clip(RoundedCornerShape(14.dp)))
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(here) { uri ->
                        AsyncImage(uri, null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(width = 240.dp, height = 300.dp).clip(RoundedCornerShape(14.dp)))
                    }
                }
                Text("${here.size} photos · swipe", style = MaterialTheme.typography.labelSmall)
            }
        }
        if (post.kind == "poll" && post.pollOptions.isNotEmpty()) {
            val pct = FeedEngine.pollPercentages(post)
            post.pollOptions.forEachIndexed { i, opt ->
                val chosen = viewer in opt.voters
                OutlinedCard(
                    onClick = { if (!post.isDraft) repo.voteFeedPoll(post.id, viewer, i) },
                    border = androidx.compose.foundation.BorderStroke(
                        if (chosen) 2.dp else 1.dp,
                        if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Row {
                            Text(opt.text, modifier = Modifier.weight(1f), fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
                            Text("${pct[i]}%")
                        }
                        LinearProgressIndicator(progress = { pct[i] / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                }
            }
            Text("Tap again to withdraw your vote.", style = MaterialTheme.typography.labelSmall)
        }
        if (post.hashtags.isNotEmpty()) {
            Text(post.hashtags.joinToString(" ") { "#$it" }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }

        if (!post.isDraft) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                FeedEngine.quickReactions.forEach { e ->
                    val count = post.reactions.count { it.emoji == e }
                    val mineR = post.reactions.any { it.emoji == e && it.username == viewer }
                    Text(
                        if (count > 0) "$e$count" else e,
                        fontSize = 18.sp,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (mineR) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { repo.reactToFeedPost(post.id, viewer, e) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            val threaded = FeedEngine.threadedComments(post.comments)
            if (threaded.isNotEmpty()) {
                TextButton(onClick = { showComments = !showComments }) {
                    Text(if (showComments) "Hide comments" else "View ${threaded.size} comment${if (threaded.size == 1) "" else "s"}")
                }
            }
            if (showComments) {
                threaded.forEach { (c, depth) ->
                    Row(Modifier.padding(start = (depth * 20).dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            buildString { append(c.author.displayName); append(": "); append(c.text) },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (depth == 0) TextButton(onClick = { replyTo = c }) { Text("Reply", style = MaterialTheme.typography.labelSmall) }
                        if (c.author == viewer) TextButton(onClick = { repo.deleteFeedComment(post.id, c.id, viewer) }) {
                            Text("Delete", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            replyTo?.let { r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Replying to ${r.author.displayName}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { replyTo = null }) { Text("Cancel", style = MaterialTheme.typography.labelSmall) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    placeholder = { Text(if (replyTo != null) "Write a reply" else "Add a comment") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        repo.addFeedComment(post.id, viewer, comment, replyTo?.id)
                        comment = ""; replyTo = null; showComments = true
                    },
                    enabled = comment.isNotBlank()
                ) { Text("Send") }
            }
        }
    }

    if (editing) {
        var draft by remember { mutableStateOf(post.text) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Edit post") },
            text = { OutlinedTextField(draft, { draft = it }, minLines = 3, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { repo.editFeedPost(post.id, viewer, draft); editing = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this post?") },
            text = { Text("It will be removed for both of you, with its comments. This can't be undone. Archive it instead to hide it from the feed.") },
            confirmButton = { TextButton(onClick = { repo.deleteFeedPost(post.id, viewer); confirmDelete = false }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StoryComposerDialog(viewer: PartnerUsername, viewModel: UniverseViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<String?>(null) }
    var color by remember { mutableStateOf(storyColors.first()) }
    var hours by remember { mutableStateOf(24L) }
    var importing by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            photo = MediaImport.importImage(context, uri)
            importing = false
            if (photo == null) viewModel.showBanner("That photo couldn't be added.")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New story") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)).background(Color(color))
                ) {
                    if (photo != null) AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (text.isNotBlank()) Text(text, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.background(Color.Black.copy(alpha = if (photo != null) 0.35f else 0f)).padding(8.dp))
                }
                OutlinedTextField(text, { text = it }, label = { Text("Text (optional with a photo)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    storyColors.forEach { c ->
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                            .border(if (c == color) 3.dp else 0.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable { color = c })
                    }
                }
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !importing) {
                    Text(if (importing) "Adding…" else if (photo == null) "Add photo" else "Change photo")
                }
                Text("Disappears after", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeedEngine.storyDurations.forEach { (h, l) -> FilterChip(selected = hours == h, onClick = { hours = h }, label = { Text(l) }) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    viewModel.repo.addStory(viewer, text, photo, color, hours)
                    viewModel.showBanner("Story shared for $hours h.")
                    onDismiss()
                },
                enabled = text.isNotBlank() || photo != null
            ) { Text("Share") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Full-screen story player: tap right/left to move, hold to pause, auto-advances every 5 s. */
@Composable
private fun StoryViewer(stories: List<Story>, viewer: PartnerUsername, viewModel: UniverseViewModel, onClose: () -> Unit) {
    val repo = viewModel.repo
    var index by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf("") }
    var highlightTitle by remember { mutableStateOf("") }
    var showHighlight by remember { mutableStateOf(false) }
    val story = stories.getOrNull(index) ?: run { onClose(); return }
    val mine = story.author == viewer

    LaunchedEffect(story.id) {
        progress = 0f
        repo.markStorySeen(story.id, viewer)
    }
    LaunchedEffect(story.id, paused, showHighlight) {
        while (!paused && !showHighlight && progress < 1f) {
            delay(50)
            progress += 50f / 5000f
        }
        if (progress >= 1f) {
            if (index < stories.lastIndex) index++ else onClose()
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color(story.backgroundArgb))
                .pointerInput(story.id) {
                    detectTapGestures(
                        onPress = { paused = true; tryAwaitRelease(); paused = false },
                        onTap = { offset ->
                            if (offset.x < size.width / 3f) {
                                if (index > 0) index-- else progress = 0f
                            } else {
                                if (index < stories.lastIndex) index++ else onClose()
                            }
                        }
                    )
                }
        ) {
            if (story.mediaUri != null && MediaImport.isAvailableHere(story.mediaUri)) {
                AsyncImage(story.mediaUri, "Story photo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } else if (story.mediaUri != null) {
                Text("📷 Photo on ${story.author.displayName}'s phone", color = Color.White, modifier = Modifier.align(Alignment.Center))
            }
            if (story.text.isNotBlank()) {
                Text(
                    story.text, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                        .background(Color.Black.copy(alpha = if (story.mediaUri != null) 0.35f else 0f), RoundedCornerShape(12.dp)).padding(12.dp)
                )
            }
            Column(Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    stories.forEachIndexed { i, _ ->
                        LinearProgressIndicator(
                            progress = { if (i < index) 1f else if (i == index) progress else 0f },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.weight(1f).height(3.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("${story.author.displayName} · ${relativeTime(story.createdAt)}", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (paused) Text("Paused", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = onClose) { Text("✕", color = Color.White) }
                }
            }
            Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.35f)).padding(12.dp)) {
                if (mine) {
                    val seen = story.seenBy.isNotEmpty()
                    Text(if (seen) "Seen by ${viewer.partner().displayName}" else "Not seen yet", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    if (story.reactions.isNotEmpty()) Text("Reactions: " + story.reactions.joinToString(" ") { it.emoji }, color = Color.White)
                    story.replies.forEach { r -> Text("${r.author.displayName}: ${r.text}", color = Color.White, style = MaterialTheme.typography.bodySmall) }
                    Row {
                        TextButton(onClick = { showHighlight = true }) { Text("Add to highlight", color = Color.White) }
                        TextButton(onClick = { repo.deleteStory(story.id, viewer); onClose() }) { Text("Delete", color = Color.White) }
                    }
                } else {
                    Row {
                        FeedEngine.quickReactions.forEach { e ->
                            val chosen = story.reactions.any { it.username == viewer && it.emoji == e }
                            Text(e, fontSize = 24.sp, modifier = Modifier.padding(4.dp)
                                .background(if (chosen) Color.White.copy(alpha = 0.3f) else Color.Transparent, CircleShape)
                                .clickable { repo.reactToStory(story.id, viewer, e) }.padding(4.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = reply,
                            onValueChange = { reply = it; paused = it.isNotEmpty() },
                            placeholder = { Text("Reply privately", color = Color.White.copy(alpha = 0.7f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            repo.replyToStory(story.id, viewer, reply); reply = ""; paused = false
                            viewModel.showBanner("Reply sent.")
                        }, enabled = reply.isNotBlank()) { Text("Send", color = Color.White) }
                    }
                }
            }
        }
    }

    if (showHighlight) {
        AlertDialog(
            onDismissRequest = { showHighlight = false },
            title = { Text("Add to highlight") },
            text = { OutlinedTextField(highlightTitle, { highlightTitle = it }, label = { Text("Highlight name, e.g. Trips") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    repo.addStoryToHighlight(story, viewer, highlightTitle)
                    viewModel.showBanner("Saved to highlight. It stays after the story expires.")
                    showHighlight = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHighlight = false }) { Text("Cancel") } }
        )
    }
}
