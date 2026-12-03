package com.aistudio.i2universe.ui.components

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.aistudio.i2universe.domain.VideoEditPlan
import com.aistudio.i2universe.domain.VideoFilter
import java.io.File
import java.util.UUID

/**
 * Exports a [VideoEditPlan] on the phone with Media3 Transformer: trims and merges the
 * clips in order, applies speed and a colour filter, optionally drops audio, and writes
 * an H.264/AAC MP4 into the app's private media folder. Nothing is uploaded.
 */
@OptIn(UnstableApi::class)
class VideoExporter(private val context: Context) {

    private var transformer: Transformer? = null
    private val main = Handler(Looper.getMainLooper())
    private var progressPoll: Runnable? = null

    fun export(
        plan: VideoEditPlan,
        onProgress: (Int) -> Unit,
        onDone: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val dir = File(context.filesDir, "media").apply { mkdirs() }
        val out = File(dir, "${UUID.randomUUID()}.mp4")

        val items = plan.clips.map { clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uri))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.startMs)
                        .setEndPositionMs(clip.endMs)
                        .build()
                )
                .build()
            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(plan.removeAudio)
                .setEffects(effectsFor(plan))
                .build()
        }
        val composition = Composition.Builder(EditedMediaItemSequence(items)).build()

        val t = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopPolling()
                    onProgress(100)
                    onDone(Uri.fromFile(out).toString())
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    stopPolling()
                    out.delete()
                    onError(exportException.errorCodeName.lowercase().replace('_', ' '))
                }
            })
            .build()
        transformer = t
        t.start(composition, out.absolutePath)

        val holder = ProgressHolder()
        val poll = object : Runnable {
            override fun run() {
                val tr = transformer ?: return
                if (tr.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) onProgress(holder.progress)
                main.postDelayed(this, 300)
            }
        }
        progressPoll = poll
        main.post(poll)
    }

    fun cancel() {
        stopPolling()
        transformer?.cancel()
        transformer = null
    }

    private fun stopPolling() {
        progressPoll?.let { main.removeCallbacks(it) }
        progressPoll = null
    }

    private fun effectsFor(plan: VideoEditPlan): Effects {
        val video = mutableListOf<Effect>()
        val audio = mutableListOf<AudioProcessor>()
        if (plan.speed != 1f) {
            video += SpeedChangeEffect(plan.speed)
            if (!plan.removeAudio) audio += SonicAudioProcessor().apply { setSpeed(plan.speed) }
        }
        when (plan.filter) {
            VideoFilter.NONE -> Unit
            VideoFilter.BLACK_WHITE -> video += RgbFilter.createGrayscaleFilter()
            VideoFilter.SEPIA -> video += RgbMatrix { _, _ -> SEPIA }
            VideoFilter.WARM -> video += RgbAdjustment.Builder().setRedScale(1.12f).setGreenScale(1.02f).setBlueScale(0.88f).build()
            VideoFilter.COOL -> video += RgbAdjustment.Builder().setRedScale(0.9f).setGreenScale(1.0f).setBlueScale(1.12f).build()
            VideoFilter.VIVID -> { video += Contrast(0.2f); video += Brightness(0.03f) }
            VideoFilter.FADED -> { video += Contrast(-0.25f); video += Brightness(0.08f) }
        }
        return Effects(audio, video)
    }

    companion object {
        /** Column-major 4x4 sepia matrix. */
        private val SEPIA = floatArrayOf(
            0.393f, 0.349f, 0.272f, 0f,
            0.769f, 0.686f, 0.534f, 0f,
            0.189f, 0.168f, 0.131f, 0f,
            0f, 0f, 0f, 1f
        )

        /** Clip length in ms, or null when the file can't be read. */
        fun durationMs(context: Context, uri: Uri): Long? = try {
            MediaMetadataRetriever().run {
                try {
                    setDataSource(context, uri)
                    extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                } finally {
                    release()
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
