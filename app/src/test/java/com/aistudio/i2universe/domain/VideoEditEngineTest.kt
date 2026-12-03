package com.aistudio.i2universe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoEditEngineTest {

    @Test
    fun clamp_keepsWindowInsideClipAndAboveMinimum() {
        val c = VideoEditEngine.clampClip(ClipEdit("a", 10_000, startMs = 9_900, endMs = 20_000))
        assertEquals(9_500L, c.startMs)
        assertEquals(10_000L, c.endMs)
        val neg = VideoEditEngine.clampClip(ClipEdit("b", 10_000, startMs = -50, endMs = 100))
        assertEquals(0L, neg.startMs)
        assertEquals(500L, neg.endMs)
    }

    @Test
    fun outputDuration_appliesTrimAndSpeed() {
        val plan = VideoEditPlan(
            clips = listOf(ClipEdit("a", 10_000, 1_000, 5_000), ClipEdit("b", 8_000)),
            speed = 2f
        )
        assertEquals(6_000L, VideoEditEngine.outputDurationMs(plan))
        assertEquals(24_000L, VideoEditEngine.outputDurationMs(plan.copy(speed = 0.5f)))
    }

    @Test
    fun validate_flagsEmptyTooManyTooShortAndTooLong() {
        assertFalse(VideoEditEngine.validate(VideoEditPlan()).isEmpty())
        val six = VideoEditPlan(clips = List(6) { ClipEdit("c$it", 2_000) })
        assertTrue(VideoEditEngine.validate(six).any { "at most" in it })
        val short = VideoEditPlan(clips = listOf(ClipEdit("s", 2_000, 0, 200)))
        assertTrue(VideoEditEngine.validate(short).any { "half a second" in it })
        val long = VideoEditPlan(clips = listOf(ClipEdit("l", 200_000)))
        assertTrue(VideoEditEngine.validate(long).any { "trim it" in it })
        assertTrue(VideoEditEngine.validate(long.copy(speed = 2f)).isEmpty())
    }

    @Test
    fun validate_rejectsUnsupportedSpeed() {
        val plan = VideoEditPlan(clips = listOf(ClipEdit("a", 5_000)), speed = 3f)
        assertTrue(VideoEditEngine.validate(plan).any { "speed" in it })
    }

    @Test
    fun moveClip_reorders() {
        val plan = VideoEditPlan(clips = listOf(ClipEdit("a", 1_000), ClipEdit("b", 1_000), ClipEdit("c", 1_000)))
        assertEquals(listOf("c", "a", "b"), VideoEditEngine.moveClip(plan, 2, 0).clips.map { it.uri })
        assertEquals(plan, VideoEditEngine.moveClip(plan, 0, 9))
    }

    @Test
    fun formatAndVideoDetection() {
        assertEquals("1:05", VideoEditEngine.formatMs(65_400))
        assertTrue(VideoEditEngine.isVideoUri("file:///data/media/x.MP4"))
        assertFalse(VideoEditEngine.isVideoUri("file:///data/media/x.jpg"))
    }
}
