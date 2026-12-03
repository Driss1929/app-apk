package com.aistudio.i2universe.data

import com.aistudio.i2universe.domain.FeedComment
import com.aistudio.i2universe.domain.FeedEngine
import com.aistudio.i2universe.domain.FeedPollOption
import com.aistudio.i2universe.domain.FeedPost
import com.aistudio.i2universe.domain.MemoryItem
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.Story
import com.aistudio.i2universe.domain.StoryHighlight
import java.time.Instant
import java.time.LocalDate

/**
 * Feed and story mutations. Ownership is checked inside each transform, so only the
 * author can edit, archive or delete their own posts and stories.
 */

private fun UniverseRepository.mapPost(id: Long, change: (FeedPost) -> FeedPost) =
    launchUpdate { s -> s.copy(feedPosts = s.feedPosts.map { if (it.id == id) change(it) else it }) }

private fun UniverseRepository.mapStory(id: Long, change: (Story) -> Story) =
    launchUpdate { s -> s.copy(stories = s.stories.map { if (it.id == id) change(it) else it }) }

fun UniverseRepository.addFeedPost(
    actor: PartnerUsername,
    kind: String,
    text: String,
    mediaUris: List<String>,
    pollOptions: List<String>,
    isDraft: Boolean,
    publishAt: Instant? = null
) {
    val body = text.trim()
    val options = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
    if (body.isEmpty() && mediaUris.isEmpty()) return
    if (kind == "poll" && options.size < 2) return
    launchUpdate { s ->
        val id = s.nextId
        val post = FeedPost(
            id = id,
            author = actor,
            kind = kind,
            text = body,
            mediaUris = mediaUris.take(10),
            hashtags = FeedEngine.extractHashtags(body),
            mentions = FeedEngine.extractMentions(body),
            pollOptions = if (kind == "poll") options.map { FeedPollOption(it) } else emptyList(),
            isDraft = isDraft,
            publishAt = publishAt?.toString(),
            createdAt = Instant.now().toString()
        )
        s.copy(feedPosts = listOf(post) + s.feedPosts, nextId = id + 1)
    }
}

fun UniverseRepository.editFeedPost(id: Long, actor: PartnerUsername, newText: String) {
    val body = newText.trim()
    mapPost(id) { p ->
        if (!FeedEngine.canEdit(p, actor) || (body.isEmpty() && p.mediaUris.isEmpty())) p
        else p.copy(
            text = body,
            hashtags = FeedEngine.extractHashtags(body),
            mentions = FeedEngine.extractMentions(body),
            editedAt = Instant.now().toString()
        )
    }
}

fun UniverseRepository.publishDraft(id: Long, actor: PartnerUsername) =
    mapPost(id) { p -> if (p.author == actor && p.isDraft) p.copy(isDraft = false, createdAt = Instant.now().toString()) else p }

fun UniverseRepository.deleteFeedPost(id: Long, actor: PartnerUsername) =
    launchUpdate { s -> s.copy(feedPosts = s.feedPosts.filterNot { it.id == id && it.author == actor }) }

fun UniverseRepository.setFeedPostArchived(id: Long, actor: PartnerUsername, archived: Boolean) =
    mapPost(id) { p -> if (p.author == actor) p.copy(archived = archived) else p }

/** Either partner may pin, since the feed is shared. */
fun UniverseRepository.toggleFeedPin(id: Long) = mapPost(id) { it.copy(pinned = !it.pinned) }

fun UniverseRepository.toggleFeedSaved(id: Long, viewer: PartnerUsername) =
    mapPost(id) { p -> p.copy(savedBy = if (viewer in p.savedBy) p.savedBy - viewer else p.savedBy + viewer) }

fun UniverseRepository.reactToFeedPost(id: Long, viewer: PartnerUsername, emoji: String) =
    mapPost(id) { p -> p.copy(reactions = FeedEngine.toggleReaction(p.reactions, viewer, emoji)) }

fun UniverseRepository.voteFeedPoll(id: Long, viewer: PartnerUsername, optionIndex: Int) =
    mapPost(id) { p -> FeedEngine.toggleVote(p, viewer, optionIndex) }

fun UniverseRepository.addFeedComment(postId: Long, actor: PartnerUsername, text: String, parentId: Long?) {
    val body = text.trim()
    if (body.isEmpty()) return
    launchUpdate { s ->
        val id = s.nextId
        val c = FeedComment(id, actor, body, parentId, Instant.now().toString())
        s.copy(
            feedPosts = s.feedPosts.map { if (it.id == postId) it.copy(comments = it.comments + c) else it },
            nextId = id + 1
        )
    }
}

/** Removes a comment written by [actor], along with any replies to it. */
fun UniverseRepository.deleteFeedComment(postId: Long, commentId: Long, actor: PartnerUsername) =
    mapPost(postId) { p ->
        val target = p.comments.firstOrNull { it.id == commentId }
        if (target == null || target.author != actor) p
        else p.copy(comments = p.comments.filterNot { it.id == commentId || it.parentId == commentId })
    }

fun UniverseRepository.markFeedSeen(viewer: PartnerUsername) =
    launchUpdate { s -> s.copy(feedLastSeen = s.feedLastSeen + (viewer to Instant.now().toString())) }

/** Copies a post into the permanent Memories wall. */
fun UniverseRepository.saveFeedPostAsMemory(post: FeedPost, actor: PartnerUsername) =
    launchUpdate { s ->
        val id = s.nextId
        val title = post.text.lineSequence().firstOrNull()?.take(60)?.ifBlank { null } ?: "From our feed"
        val m = MemoryItem(
            id = id,
            authorUsername = actor,
            title = title,
            caption = post.text,
            dateKey = runCatching { Instant.parse(post.createdAt).toString().take(10) }.getOrDefault(LocalDate.now().toString()),
            imageUri = post.mediaUris.firstOrNull(),
            createdAt = Instant.now().toString()
        )
        s.copy(memories = listOf(m) + s.memories, nextId = id + 1)
    }

// ---------- Stories ----------

fun UniverseRepository.addStory(
    actor: PartnerUsername,
    text: String,
    mediaUri: String?,
    backgroundArgb: Long,
    durationHours: Long
) {
    val body = text.trim()
    if (body.isEmpty() && mediaUri == null) return
    launchUpdate { s ->
        val id = s.nextId
        val now = Instant.now()
        val story = Story(
            id = id,
            author = actor,
            kind = if (mediaUri != null) "photo" else "text",
            text = body,
            mediaUri = mediaUri,
            backgroundArgb = backgroundArgb,
            createdAt = now.toString(),
            expiresAt = FeedEngine.expiryFrom(now, durationHours).toString()
        )
        s.copy(stories = s.stories + story, nextId = id + 1)
    }
}

fun UniverseRepository.markStorySeen(id: Long, viewer: PartnerUsername) =
    mapStory(id) { st -> if (st.author != viewer && viewer !in st.seenBy) st.copy(seenBy = st.seenBy + viewer) else st }

fun UniverseRepository.reactToStory(id: Long, viewer: PartnerUsername, emoji: String) =
    mapStory(id) { st -> if (st.author == viewer) st else st.copy(reactions = FeedEngine.toggleReaction(st.reactions, viewer, emoji)) }

fun UniverseRepository.replyToStory(id: Long, viewer: PartnerUsername, text: String) {
    val body = text.trim()
    if (body.isEmpty()) return
    launchUpdate { s ->
        val cid = s.nextId
        val reply = FeedComment(cid, viewer, body, null, Instant.now().toString())
        s.copy(
            stories = s.stories.map { if (it.id == id && it.author != viewer) it.copy(replies = it.replies + reply) else it },
            nextId = cid + 1
        )
    }
}

fun UniverseRepository.deleteStory(id: Long, actor: PartnerUsername) =
    launchUpdate { s -> s.copy(stories = s.stories.filterNot { it.id == id && it.author == actor }) }

/** Adds a copy of [story] to the owner's highlight called [title], creating it if needed. */
fun UniverseRepository.addStoryToHighlight(story: Story, actor: PartnerUsername, title: String) {
    val name = title.trim().ifEmpty { "Highlights" }.take(40)
    if (story.author != actor) return
    launchUpdate { s ->
        val existing = s.storyHighlights.firstOrNull { it.owner == actor && it.title.equals(name, ignoreCase = true) }
        if (existing != null) {
            if (existing.stories.any { it.id == story.id }) s
            else s.copy(storyHighlights = s.storyHighlights.map {
                if (it.id == existing.id) it.copy(stories = it.stories + story) else it
            })
        } else {
            val id = s.nextId
            val h = StoryHighlight(id, actor, name, listOf(story), Instant.now().toString())
            s.copy(storyHighlights = s.storyHighlights + h, nextId = id + 1)
        }
    }
}

fun UniverseRepository.deleteHighlight(id: Long, actor: PartnerUsername) =
    launchUpdate { s -> s.copy(storyHighlights = s.storyHighlights.filterNot { it.id == id && it.owner == actor }) }
