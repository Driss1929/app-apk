package com.aistudio.i2universe.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.aistudio.i2universe.domain.ClipEdit
import com.aistudio.i2universe.domain.VideoEditEngine
import com.aistudio.i2universe.domain.VideoEditPlan
import com.aistudio.i2universe.domain.VideoFilter
import com.aistudio.i2universe.ui.components.VideoExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Inline video player; plays only the [startMs]..[endMs] window when given. */
@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(uri: String, modifier: Modifier = Modifier, startMs: Long? = null, endMs: Long? = null) {
    val context = LocalContext.current
    val player = remember(uri, startMs, endMs) {
        ExoPlayer.Builder(context).build().apply {
            val builder = MediaItem.Builder().setUri(uri)
            if (startMs != null && endMs != null) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs).setEndPositionMs(endMs).build()
                )
            }
            setMediaItem(builder.build())
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    AndroidView(
        factory = { PlayerView(it).apply { useController = true; this.player = player } },
        update = { it.player = player },
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Color.Black)
    )
}

/**
 * Full-screen reel editor: pick clips, trim each, reorder, set speed, filter and sound,
 * then export on the phone. [onExported] receives the private MP4 file.
 */
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoEditorDialog(onDismiss: () -> Unit, onExported: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exporter = remember { VideoExporter(context) }
    var plan by remember { mutableStateOf(VideoEditPlan()) }
    var selected by remember { mutableIntStateOf(0) }
    var progress by remember { mutableStateOf<Int?>(null) }
    var exportedUri by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun discardExport() {
        exportedUri?.let { u -> Uri.parse(u).path?.let { File(it).delete() } }
        exportedUri = null
    }

    DisposableEffect(Unit) { onDispose { exporter.cancel() } }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(VideoEditEngine.MAX_CLIPS)
    ) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            loading = true
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { u -> VideoExporter.durationMs(context, u)?.let { ClipEdit(u.toString(), it) } }
            }
            plan = plan.copy(clips = (plan.clips + added).take(VideoEditEngine.MAX_CLIPS))
            discardExport()
            loading = false
            if (added.size < uris.size) error = "Some videos couldn't be read."
        }
    }

    fun close() {
        exporter.cancel()
        discardExport()
        onDismiss()
    }

    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { close() }) { Text("Cancel") }
                    Text("New Reel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    TextButton(
                        onClick = { exportedUri?.let { onExported(it) } },
                        enabled = exportedUri != null
                    ) { Text("Use", fontWeight = FontWeight.SemiBold) }
                }

                val clip = plan.clips.getOrNull(selected)
                val previewUri = exportedUri
                Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    when {
                        previewUri != null -> VideoPlayer(previewUri, Modifier.fillMaxSize())
                        clip != null -> VideoPlayer(clip.uri, Modifier.fillMaxSize(), clip.startMs, clip.endMs)
                        else -> Column(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Add up to ${VideoEditEngine.MAX_CLIPS} clips to start", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (previewUri != null) {
                    Text("Previewing your exported reel. Change anything to edit again.", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Clips
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plan.clips.forEachIndexed { i, c ->
                        FilterChip(
                            selected = i == selected,
                            onClick = { selected = i },
                            label = { Text("Clip ${i + 1} · ${VideoEditEngine.formatMs(c.keptMs)}") }
                        )
                    }
                    AssistChip(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        enabled = !loading && progress == null && plan.clips.size < VideoEditEngine.MAX_CLIPS,
                        label = { Text(if (loading) "Reading…" else "+ Add clips") }
                    )
                }

                if (clip != null) {
                    Text("Trim clip ${selected + 1}", style = MaterialTheme.typography.labelLarge)
                    RangeSlider(
                        value = clip.startMs.toFloat()..clip.endMs.toFloat(),
                        onValueChange = { r ->
                            val updated = VideoEditEngine.clampClip(clip.copy(startMs = r.start.toLong(), endMs = r.endInclusive.toLong()))
                            plan = plan.copy(clips = plan.clips.toMutableList().also { it[selected] = updated })
                            discardExport()
                        },
                        valueRange = 0f..clip.durationMs.toFloat(),
                        enabled = progress == null
                    )
                    Row {
                        Text("${VideoEditEngine.formatMs(clip.startMs)} – ${VideoEditEngine.formatMs(clip.endMs)} of ${VideoEditEngine.formatMs(clip.durationMs)}",
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { plan = VideoEditEngine.moveClip(plan, selected, selected - 1); selected-- }, enabled = selected > 0 && progress == null) { Text("◀ Move") }
                        TextButton(onClick = { plan = VideoEditEngine.moveClip(plan, selected, selected + 1); selected++ }, enabled = selected < plan.clips.lastIndex && progress == null) { Text("Move ▶") }
                        TextButton(onClick = {
                            plan = plan.copy(clips = plan.clips.filterIndexed { i, _ -> i != selected })
                            selected = (selected - 1).coerceAtLeast(0)
                            discardExport()
                        }, enabled = progress == null) { Text("Remove") }
                    }
                }

                Text("Speed", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoEditEngine.speeds.forEach { s ->
                        FilterChip(selected = plan.speed == s, onClick = { plan = plan.copy(speed = s); discardExport() },
                            label = { Text(if (s % 1f == 0f) "${s.toInt()}×" else "$s×") }, enabled = progress == null)
                    }
                }
                Text("Filter", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoFilter.entries.forEach { f ->
                        FilterChip(selected = plan.filter == f, onClick = { plan = plan.copy(filter = f); discardExport() },
                            label = { Text(f.label) }, enabled = progress == null)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Remove sound", modifier = Modifier.weight(1f))
                    Switch(checked = plan.removeAudio, onCheckedChange = { plan = plan.copy(removeAudio = it); discardExport() }, enabled = progress == null)
                }

                val problems = VideoEditEngine.validate(plan)
                if (plan.clips.isNotEmpty()) {
                    Text("Length: ${VideoEditEngine.formatMs(VideoEditEngine.outputDurationMs(plan))}", style = MaterialTheme.typography.bodyMedium)
                }
                problems.filter { plan.clips.isNotEmpty() }.forEach {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                progress?.let { p ->
                    LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("Exporting on your phone… $p%", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = {
                        error = null
                        discardExport()
                        progress = 0
                        exporter.export(
                            plan,
                            onProgress = { progress = it },
                            onDone = { uri -> progress = null; exportedUri = uri },
                            onError = { msg -> progress = null; error = "Export failed: $msg" }
                        )
                    },
                    enabled = problems.isEmpty() && progress == null,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reel_export_btn")
                ) { Text(if (exportedUri != null) "Export again" else "Export reel") }
                if (progress != null) {
                    TextButton(onClick = { exporter.cancel(); progress = null }, modifier = Modifier.fillMaxWidth()) { Text("Cancel export") }
                }
                Text("Videos are processed on this phone. Nothing is uploaded.", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
