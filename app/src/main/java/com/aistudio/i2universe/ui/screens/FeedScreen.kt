package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.aistudio.i2universe.ui.components.SyncedImage
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

private val storyColors = listOf(0xFF7A1F3D, 0xFF2E3A59, 0xFF1F6F5C, 0xFFB5562B, 0xFF5B3A8C, 0xFF111111)

internal fun relativeTime(iso: String, now: Instant = Instant.now()): String {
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
    var composerOpen by remember { mutableStateOf(false) }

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
                // Drafts keep their photos on this phone until published.
                if (!asDraft) viewModel.sharePhotos(context, media)
                viewModel.showBanner(
                    when {
                        asDraft -> "Draft saved. Only you can see it."
                        publishAt != null -> "Scheduled. ${viewer.partner().displayName} will see it in $scheduleHours h."
                        else -> "Posted to your private feed."
                    }
                )
                resetComposer()
                composerOpen = false
            }
        }
    }

    // Bluesky-style: flat white list, tabbed filters, hairline dividers, floating compose button.
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            // ---------- Stories row ----------
            item {
                val grouped = FeedEngine.activeStoriesByAuthor(raw.stories, viewer, now)
                val myHighlights = raw.storyHighlights.sortedBy { it.createdAt }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    item {
                        StoryBubble(
                            label = "Add story",
                            ring = MaterialTheme.colorScheme.outlineVariant,
                            onClick = { showStoryComposer = true }
                        ) { Icon(Icons.Filled.Add, contentDescription = "Add a story", tint = MaterialTheme.colorScheme.primary) }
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
                                SyncedImage(first.mediaUri, null, Modifier.fillMaxSize(), ContentScale.Crop) { viewModel.ensurePhoto(context, it) }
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
                                SyncedImage(first.mediaUri, null, Modifier.fillMaxSize(), ContentScale.Crop) { viewModel.ensurePhoto(context, it) }
                            } else {
                                Box(Modifier.fillMaxSize().background(Color(first?.backgroundArgb ?: 0xFF444444)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // ---------- Feed tabs (like Bluesky's Following / Discover) ----------
            item {
                com.aistudio.i2universe.ui.components.SubTabStrip(
                    tabs = FeedFilter.entries.map { f ->
                        f.name to (if (f == FeedFilter.ALL && unread > 0) "${f.label} · $unread" else f.label)
                    },
                    selectedKey = filter.name,
                    onSelect = { key -> filter = FeedFilter.valueOf(key) }
                )
            }

            val posts = FeedEngine.visibleFeed(raw.feedPosts, viewer, filter, now)
            if (posts.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            when (filter) {
                                FeedFilter.ALL -> "Your feed is empty"
                                FeedFilter.DRAFTS -> "No drafts"
                                else -> "Nothing in ${filter.label}"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when (filter) {
                                FeedFilter.ALL -> "Write the first post, just for the two of you."
                                FeedFilter.DRAFTS -> "Drafts are only visible to you."
                                else -> "Posts you ${if (filter == FeedFilter.SAVED) "save" else "mark"} will show up here."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (filter == FeedFilter.ALL) {
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { composerOpen = true }) { Text("Write a post") }
                        }
                    }
                }
            }
            items(posts, key = { it.id }) { post ->
                FeedPostRow(post, viewer, viewModel)
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // ---------- Floating compose button ----------
        FloatingActionButton(
            onClick = { composerOpen = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("feed_composer_open")
        ) {
            Icon(Icons.Filled.Edit, contentDescription = "New post")
        }
    }

    // ---------- Full-screen composer (Bluesky) ----------
    if (composerOpen) {
        val limit = 1000
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { composerOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxSize().imePadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { resetComposer(); composerOpen = false }) { Text("Cancel") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { submit(asDraft = true) }, enabled = text.isNotBlank() || media.isNotEmpty()) { Text("Save draft") }
                        Button(
                            onClick = { submit(asDraft = false) },
                            enabled = (text.isNotBlank() || media.isNotEmpty()) && text.length <= limit && !importing,
                            modifier = Modifier.testTag("feed_publish_btn")
                        ) { Text(if (scheduleHours > 0) "Schedule" else "Post", fontWeight = FontWeight.SemiBold) }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            com.aistudio.i2universe.ui.components.PartnerAvatar(user = viewer, size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            TextField(
                                value = text,
                                onValueChange = { text = it },
                                placeholder = {
                                    Text(
                                        when (kind) {
                                            "poll" -> "Ask a question…"
                                            "question" -> "Ask ${viewer.partner().displayName} anything…"
                                            "quote" -> "A quote that made you think of us…"
                                            "life_update" -> "What's new in your life?"
                                            else -> "What's up?"
                                        },
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyLarge,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 140.dp).testTag("feed_composer_text")
                            )
                        }
                        if (kind == "poll") {
                            pollOptions.forEachIndexed { i, opt ->
                                OutlinedTextField(
                                    value = opt,
                                    onValueChange = { v -> pollOptions = pollOptions.toMutableList().also { it[i] = v } },
                                    placeholder = { Text("Choice ${i + 1}") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(start = 56.dp, top = 8.dp)
                                )
                            }
                            if (pollOptions.size < 4) {
                                TextButton(onClick = { pollOptions = pollOptions + "" }, modifier = Modifier.padding(start = 48.dp)) { Text("Add choice") }
                            }
                        }
                        if (media.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(start = 56.dp, top = 8.dp)) {
                                items(media) { uri ->
                                    Box {
                                        if (VideoEditEngine.isVideoUri(uri)) {
                                            Box(Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Movie, contentDescription = "Video", modifier = Modifier.size(32.dp))
                                            }
                                        } else {
                                            AsyncImage(uri, null, contentScale = ContentScale.Crop, modifier = Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)))
                                        }
                                        Box(
                                            Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp).clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.6f)).clickable(role = Role.Button) { media = media - uri },
                                            contentAlignment = Alignment.Center
                                        ) { Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp)) }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom toolbar: post type, schedule, media, character count
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        items(listOf("text" to "Post", "poll" to "Poll", "question" to "Question", "life_update" to "Life update", "quote" to "Quote")) { (k, label) ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(label) })
                        }
                        items(listOf(0L to "Now", 1L to "In 1 h", 24L to "In 24 h")) { (h, l) ->
                            FilterChip(selected = scheduleHours == h, onClick = { scheduleHours = h }, label = { Text(l) })
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = !importing && kind != "poll" && media.size < 10
                        ) { Icon(Icons.Filled.Image, contentDescription = "Add photos", tint = MaterialTheme.colorScheme.primary) }
                        IconButton(
                            onClick = { showVideoEditor = true },
                            enabled = !importing && kind != "poll" && media.size < 10
                        ) { Icon(Icons.Filled.Movie, contentDescription = "Make a reel", tint = MaterialTheme.colorScheme.primary) }
                        if (importing) Text("Adding…", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${limit - text.length}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (text.length > limit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                }
            }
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp).clickable(role = Role.Button, onClick = onClick)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).border(2.5.dp, ring, CircleShape).padding(4.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) { content() }
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    storyColors.forEach { c ->
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                            .border(if (c == color) 3.dp else 0.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable(role = Role.Button) { color = c })
                    }
                }
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !importing) {
                    Text(if (importing) "Adding…" else if (photo == null) "Add photo" else "Change photo")
                }
                Text("Disappears after", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedEngine.storyDurations.forEach { (h, l) -> FilterChip(selected = hours == h, onClick = { hours = h }, label = { Text(l) }) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    viewModel.repo.addStory(viewer, text, photo, color, hours)
                    viewModel.sharePhotos(context, listOfNotNull(photo))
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
            if (story.mediaUri != null) {
                val ctx = LocalContext.current
                SyncedImage(story.mediaUri, "Story photo", Modifier.fillMaxSize(), ContentScale.Fit) { viewModel.ensurePhoto(ctx, it) }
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
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close story", tint = Color.White) }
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
                                .clickable(role = Role.Button) { repo.reactToStory(story.id, viewer, e) }.padding(4.dp))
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
