package com.aistudio.i2universe.domain

import com.aistudio.i2universe.domain.FeedEngine.FeedFilter
import com.aistudio.i2universe.domain.PartnerUsername.IDRISS
import com.aistudio.i2universe.domain.PartnerUsername.IMANE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Synthetic content only. */
class FeedEngineTest {

    private val now = Instant.parse("2026-12-03T12:00:00Z")

    private fun post(
        id: Long,
        author: PartnerUsername,
        minutesAgo: Long = 10,
        isDraft: Boolean = false,
        publishAt: Instant? = null,
        archived: Boolean = false,
        pinned: Boolean = false,
        media: List<String> = emptyList()
    ) = FeedPost(
        id = id, author = author, text = "post $id", mediaUris = media,
        isDraft = isDraft, publishAt = publishAt?.toString(), archived = archived, pinned = pinned,
        createdAt = now.minusSeconds(minutesAgo * 60).toString()
    )

    @Test
    fun hashtagsAndMentions_areParsed() {
        assertEquals(listOf("sunset", "rabat"), FeedEngine.extractHashtags("Lovely #Sunset in #rabat #sunset"))
        assertEquals(listOf(IMANE), FeedEngine.extractMentions("Thinking of @Imane and @nobody"))
    }

    @Test
    fun partnerNeverSeesDrafts() {
        val posts = listOf(post(1, IDRISS, isDraft = true), post(2, IDRISS))
        assertEquals(listOf(2L), FeedEngine.visibleFeed(posts, IMANE, FeedFilter.ALL, now).map { it.id })
        assertTrue(FeedEngine.visibleFeed(posts, IMANE, FeedFilter.DRAFTS, now).isEmpty())
        assertEquals(listOf(1L), FeedEngine.visibleFeed(posts, IDRISS, FeedFilter.DRAFTS, now).map { it.id })
    }

    @Test
    fun scheduledPosts_hiddenFromPartnerUntilPublishTime() {
        val scheduled = post(1, IDRISS, publishAt = now.plusSeconds(3600))
        assertFalse(FeedEngine.canSee(scheduled, IMANE, now))
        assertTrue(FeedEngine.canSee(scheduled, IDRISS, now))
        assertTrue(FeedEngine.canSee(scheduled, IMANE, now.plusSeconds(3601)))
    }

    @Test
    fun filters_andPinnedFirst() {
        val posts = listOf(
            post(1, IDRISS, minutesAgo = 5),
            post(2, IMANE, minutesAgo = 50, pinned = true),
            post(3, IMANE, minutesAgo = 1, archived = true),
            post(4, IDRISS, minutesAgo = 2, media = listOf("file:///x.jpg"))
        )
        assertEquals(listOf(2L, 4L, 1L), FeedEngine.visibleFeed(posts, IDRISS, FeedFilter.ALL, now).map { it.id })
        assertEquals(listOf(4L), FeedEngine.visibleFeed(posts, IDRISS, FeedFilter.PHOTOS, now).map { it.id })
        assertEquals(listOf(3L), FeedEngine.visibleFeed(posts, IDRISS, FeedFilter.ARCHIVED, now).map { it.id })
    }

    @Test
    fun unreadCount_countsOnlyNewPartnerPosts() {
        val posts = listOf(
            post(1, IMANE, minutesAgo = 30),
            post(2, IMANE, minutesAgo = 5),
            post(3, IDRISS, minutesAgo = 1),
            post(4, IMANE, minutesAgo = 1, isDraft = true)
        )
        val lastSeen = now.minusSeconds(10 * 60).toString()
        assertEquals(1, FeedEngine.unreadCount(posts, IDRISS, lastSeen, now))
        assertEquals(2, FeedEngine.unreadCount(posts, IDRISS, null, now))
    }

    @Test
    fun poll_singleChoiceAndWithdraw() {
        var p = post(1, IDRISS).copy(kind = "poll", pollOptions = listOf(FeedPollOption("Tea"), FeedPollOption("Coffee")))
        p = FeedEngine.toggleVote(p, IMANE, 0)
        p = FeedEngine.toggleVote(p, IDRISS, 1)
        assertEquals(listOf(50, 50), FeedEngine.pollPercentages(p))
        p = FeedEngine.toggleVote(p, IMANE, 1) // switch vote
        assertEquals(listOf(0, 100), FeedEngine.pollPercentages(p))
        p = FeedEngine.toggleVote(p, IMANE, 1) // withdraw
        assertEquals(listOf(IDRISS), p.pollOptions[1].voters)
    }

    @Test
    fun reactions_onePerPerson() {
        var r = FeedEngine.toggleReaction(emptyList(), IMANE, "❤️")
        r = FeedEngine.toggleReaction(r, IMANE, "😂")
        assertEquals(listOf(MessageReaction(IMANE, "😂")), r)
        r = FeedEngine.toggleReaction(r, IMANE, "😂")
        assertTrue(r.isEmpty())
    }

    @Test
    fun comments_threadRepliesUnderParent() {
        val c = listOf(
            FeedComment(1, IDRISS, "a", null, "2026-12-03T10:00:00Z"),
            FeedComment(2, IMANE, "b", null, "2026-12-03T10:05:00Z"),
            FeedComment(3, IMANE, "reply to a", 1, "2026-12-03T10:10:00Z")
        )
        assertEquals(listOf(1L to 0, 3L to 1, 2L to 0), FeedEngine.threadedComments(c).map { it.first.id to it.second })
    }

    @Test
    fun stories_expireAndGroupWithViewerFirst() {
        fun story(id: Long, a: PartnerUsername, expiresIn: Long) = Story(
            id = id, author = a, text = "s$id",
            createdAt = now.minusSeconds(60L * id).toString(),
            expiresAt = now.plusSeconds(expiresIn).toString()
        )
        val stories = listOf(story(1, IMANE, 3600), story(2, IDRISS, 3600), story(3, IMANE, -10))
        val grouped = FeedEngine.activeStoriesByAuthor(stories, IDRISS, now)
        assertEquals(listOf(IDRISS, IMANE), grouped.map { it.first })
        assertEquals(listOf(1L), grouped[1].second.map { it.id })
        assertTrue(FeedEngine.hasUnseen(grouped[1].second, IDRISS))
        assertEquals(listOf(3L), FeedEngine.archivedStories(stories, IMANE, now).map { it.id })
    }

    @Test
    fun storyExpiry_isClamped() {
        assertEquals(now.plusSeconds(24 * 3600), FeedEngine.expiryFrom(now, 24))
        assertEquals(now.plusSeconds(168 * 3600), FeedEngine.expiryFrom(now, 1000))
    }
}
