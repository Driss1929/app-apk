package com.aistudio.i2universe.domain

import java.time.Instant

/**
 * Pure rules for the private couple feed and stories. There is no public audience:
 * the only readers are the two partners, and drafts or scheduled posts are hidden
 * from the partner until they are published.
 */
object FeedEngine {

    enum class FeedFilter(val label: String) {
        ALL("All"),
        PHOTOS("Photos"),
        PINNED("Pinned"),
        SAVED("Saved"),
        DRAFTS("My drafts"),
        ARCHIVED("Archived")
    }

    val quickReactions = listOf("❤️", "😂", "😮", "😢", "🔥", "👏")

    val storyDurations = listOf(1L to "1 h", 6L to "6 h", 24L to "24 h", 48L to "48 h")

    private val hashtagRegex = Regex("#([\\p{L}\\p{N}_]+)")
    private val mentionRegex = Regex("@([\\p{L}]+)")

    fun extractHashtags(text: String): List<String> =
        hashtagRegex.findAll(text).map { it.groupValues[1].lowercase() }.distinct().toList()

    fun extractMentions(text: String): List<PartnerUsername> =
        mentionRegex.findAll(text)
            .mapNotNull { m -> PartnerUsername.entries.firstOrNull { it.id == m.groupValues[1].lowercase() } }
            .distinct()
            .toList()

    private fun parseInstant(s: String?): Instant? = s?.let { runCatching { Instant.parse(it) }.getOrNull() }

    /** When the post appears in the feed: its scheduled time, or when it was created. */
    fun effectiveTime(post: FeedPost): Instant =
        parseInstant(post.publishAt) ?: parseInstant(post.createdAt) ?: Instant.EPOCH

    /** True once a post is visible to the partner: not a draft, and its scheduled time has passed. */
    fun isPublished(post: FeedPost, now: Instant): Boolean =
        !post.isDraft && !effectiveTime(post).isAfter(now)

    /** Whether [viewer] may see [post] at all. Partners never see drafts or not-yet-scheduled posts. */
    fun canSee(post: FeedPost, viewer: PartnerUsername, now: Instant): Boolean =
        post.author == viewer || isPublished(post, now)

    fun visibleFeed(
        posts: List<FeedPost>,
        viewer: PartnerUsername,
        filter: FeedFilter,
        now: Instant = Instant.now()
    ): List<FeedPost> {
        val seeable = posts.filter { canSee(it, viewer, now) }
        val filtered = when (filter) {
            FeedFilter.ALL -> seeable.filter { !it.archived && !it.isDraft }
            FeedFilter.PHOTOS -> seeable.filter { !it.archived && !it.isDraft && it.mediaUris.isNotEmpty() }
            FeedFilter.PINNED -> seeable.filter { !it.archived && !it.isDraft && it.pinned }
            FeedFilter.SAVED -> seeable.filter { !it.isDraft && viewer in it.savedBy }
            FeedFilter.DRAFTS -> seeable.filter { it.isDraft && it.author == viewer }
            FeedFilter.ARCHIVED -> seeable.filter { it.archived && !it.isDraft }
        }
        val byTime = filtered.sortedByDescending { effectiveTime(it) }
        return if (filter == FeedFilter.ALL) byTime.sortedByDescending { it.pinned } else byTime
    }

    /** Partner posts published after the viewer last opened the feed. */
    fun unreadCount(
        posts: List<FeedPost>,
        viewer: PartnerUsername,
        lastSeen: String?,
        now: Instant = Instant.now()
    ): Int {
        val seen = parseInstant(lastSeen) ?: Instant.EPOCH
        return posts.count { p ->
            p.author != viewer && !p.archived && isPublished(p, now) && effectiveTime(p).isAfter(seen)
        }
    }

    fun canEdit(post: FeedPost, viewer: PartnerUsername): Boolean = post.author == viewer

    /** Single-choice poll: voting again for the same option withdraws the vote. */
    fun toggleVote(post: FeedPost, voter: PartnerUsername, optionIndex: Int): FeedPost {
        if (optionIndex !in post.pollOptions.indices) return post
        val alreadyChosen = voter in post.pollOptions[optionIndex].voters
        return post.copy(pollOptions = post.pollOptions.mapIndexed { i, opt ->
            val without = opt.voters - voter
            opt.copy(voters = if (i == optionIndex && !alreadyChosen) without + voter else without)
        })
    }

    /** Percentage per option, rounded; all zeros when nobody has voted. */
    fun pollPercentages(post: FeedPost): List<Int> {
        val total = post.pollOptions.sumOf { it.voters.size }
        return post.pollOptions.map { if (total == 0) 0 else Math.round(it.voters.size * 100f / total) }
    }

    /** One reaction per person: the same emoji removes it, a different one replaces it. */
    fun toggleReaction(reactions: List<MessageReaction>, user: PartnerUsername, emoji: String): List<MessageReaction> {
        val mine = reactions.firstOrNull { it.username == user }
        val others = reactions.filterNot { it.username == user }
        return if (mine?.emoji == emoji) others else others + MessageReaction(user, emoji)
    }

    /** Top-level comments in order, each followed by its replies. Returns (comment, depth). */
    fun threadedComments(comments: List<FeedComment>): List<Pair<FeedComment, Int>> {
        val ids = comments.map { it.id }.toSet()
        val roots = comments.filter { it.parentId == null || it.parentId !in ids }.sortedBy { it.createdAt }
        return roots.flatMap { root ->
            listOf(root to 0) + comments.filter { it.parentId == root.id }.sortedBy { it.createdAt }.map { it to 1 }
        }
    }

    // ---------- Stories ----------

    fun isActive(story: Story, now: Instant = Instant.now()): Boolean =
        parseInstant(story.expiresAt)?.isAfter(now) == true

    /** Active stories grouped by author, viewer first, each author's stories oldest first. */
    fun activeStoriesByAuthor(
        stories: List<Story>,
        viewer: PartnerUsername,
        now: Instant = Instant.now()
    ): List<Pair<PartnerUsername, List<Story>>> =
        stories.filter { isActive(it, now) }
            .groupBy { it.author }
            .map { (author, list) -> author to list.sortedBy { it.createdAt } }
            .sortedBy { if (it.first == viewer) 0 else 1 }

    fun hasUnseen(stories: List<Story>, viewer: PartnerUsername): Boolean =
        stories.any { it.author != viewer && viewer !in it.seenBy }

    /** The viewer's own expired stories, newest first: the private story archive. */
    fun archivedStories(stories: List<Story>, viewer: PartnerUsername, now: Instant = Instant.now()): List<Story> =
        stories.filter { it.author == viewer && !isActive(it, now) }.sortedByDescending { it.createdAt }

    fun expiryFrom(created: Instant, hours: Long): Instant = created.plusSeconds(hours.coerceIn(1, 168) * 3600)
}
