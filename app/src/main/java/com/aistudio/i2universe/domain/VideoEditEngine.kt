package com.aistudio.i2universe.domain

import kotlin.math.roundToLong

/** One source clip and the part of it to keep. */
data class ClipEdit(
    val uri: String,
    val durationMs: Long,
    val startMs: Long = 0L,
    val endMs: Long = durationMs
) {
    val keptMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

enum class VideoFilter(val label: String) {
    NONE("Original"),
    BLACK_WHITE("B&W"),
    SEPIA("Sepia"),
    WARM("Warm"),
    COOL("Cool"),
    VIVID("Vivid"),
    FADED("Faded")
}

data class VideoEditPlan(
    val clips: List<ClipEdit> = emptyList(),
    val speed: Float = 1f,
    val removeAudio: Boolean = false,
    val filter: VideoFilter = VideoFilter.NONE
)

/** Pure rules for the on-phone reel editor. The Media3 export lives in the UI layer. */
object VideoEditEngine {
    const val MAX_CLIPS = 5
    const val MIN_CLIP_MS = 500L
    const val MAX_OUTPUT_MS = 180_000L

    val speeds = listOf(0.5f, 1f, 1.5f, 2f)

    /** Keeps the trim window inside the clip and at least [MIN_CLIP_MS] long. */
    fun clampClip(clip: ClipEdit): ClipEdit {
        val dur = clip.durationMs.coerceAtLeast(0L)
        if (dur <= MIN_CLIP_MS) return clip.copy(startMs = 0L, endMs = dur)
        val start = clip.startMs.coerceIn(0L, dur - MIN_CLIP_MS)
        val end = clip.endMs.coerceIn(start + MIN_CLIP_MS, dur)
        return clip.copy(startMs = start, endMs = end)
    }

    /** Length of the exported video after trimming and speed change. */
    fun outputDurationMs(plan: VideoEditPlan): Long {
        if (plan.speed <= 0f) return 0L
        return (plan.clips.sumOf { it.keptMs } / plan.speed.toDouble()).roundToLong()
    }

    /** Problems that block export; empty when the plan can be exported. */
    fun validate(plan: VideoEditPlan): List<String> = buildList {
        if (plan.clips.isEmpty()) add("Add at least one video clip.")
        if (plan.clips.size > MAX_CLIPS) add("Use at most $MAX_CLIPS clips.")
        if (plan.clips.any { it.keptMs < MIN_CLIP_MS }) add("Each clip must keep at least half a second.")
        if (plan.speed !in speeds) add("Choose a supported speed.")
        if (plan.clips.isNotEmpty() && outputDurationMs(plan) > MAX_OUTPUT_MS) {
            add("The video would be ${formatMs(outputDurationMs(plan))}; trim it to ${formatMs(MAX_OUTPUT_MS)} or less.")
        }
    }

    fun moveClip(plan: VideoEditPlan, from: Int, to: Int): VideoEditPlan {
        if (from !in plan.clips.indices || to !in plan.clips.indices || from == to) return plan
        val list = plan.clips.toMutableList()
        val item = list.removeAt(from)
        list.add(to, item)
        return plan.copy(clips = list)
    }

    fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(totalSec / 60, totalSec % 60)
    }

    fun isVideoUri(uri: String): Boolean = uri.substringBefore('?').lowercase().endsWith(".mp4")
}
