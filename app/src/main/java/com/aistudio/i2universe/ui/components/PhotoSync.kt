package com.aistudio.i2universe.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.aistudio.i2universe.firebase.CoupleWorkspaceDoc
import com.aistudio.i2universe.firebase.FirestoreCoupleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Shares private photo copies between the two phones without paid storage: each JPEG is
 * kept under 950 KB and stored as one Firestore document in the couple workspace.
 * A photo is identified by its file name, so both phones keep it at the same local path.
 */
object PhotoSync {
    private val idPattern = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

    /** The media id for a private photo copy (its file name without .jpg), else null. */
    fun mediaIdOf(uri: String): String? {
        if (!uri.startsWith("file://")) return null
        val name = Uri.parse(uri).lastPathSegment ?: return null
        if (!name.endsWith(".jpg", ignoreCase = true)) return null
        return name.dropLast(4).takeIf { idPattern.matches(it) }
    }

    fun localFile(context: Context, mediaId: String) = File(File(context.filesDir, "media"), "$mediaId.jpg")

    /** Uploads one photo; videos and non-private URIs are skipped. True on success. */
    suspend fun upload(context: Context, repo: FirestoreCoupleRepository, workspace: CoupleWorkspaceDoc, uri: String): Boolean {
        val id = mediaIdOf(uri) ?: return false
        if (workspace.id.isBlank() || workspace.memberUids.isEmpty()) return false
        val bytes = withContext(Dispatchers.IO) {
            val file = localFile(context, id)
            if (!file.exists()) return@withContext null
            val raw = file.readBytes()
            if (raw.size < FirestoreCoupleRepository.MAX_MEDIA_BYTES) raw else shrink(raw)
        } ?: return false
        return repo.uploadMedia(workspace.id, workspace.memberUids, id, bytes).isSuccess
    }

    /** Makes sure the photo exists on this phone, downloading it if needed. */
    suspend fun ensureLocal(context: Context, repo: FirestoreCoupleRepository, workspaceId: String?, uri: String): Boolean {
        val id = mediaIdOf(uri) ?: return MediaImport.isAvailableHere(uri)
        val file = localFile(context, id)
        if (file.exists()) return true
        if (workspaceId.isNullOrBlank()) return false
        val bytes = repo.fetchMedia(workspaceId, id) ?: return false
        return withContext(Dispatchers.IO) {
            runCatching {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "$id.part")
                tmp.writeBytes(bytes)
                tmp.renameTo(file)
            }.getOrDefault(false)
        }
    }

    /** Re-encodes smaller until the photo fits in one Firestore document. */
    private fun shrink(raw: ByteArray): ByteArray? {
        val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return null
        var edge = 1280
        var quality = 75
        while (true) {
            val scale = minOf(1f, edge.toFloat() / maxOf(bmp.width, bmp.height))
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (scaled !== bmp) scaled.recycle()
            val bytes = out.toByteArray()
            if (bytes.size < FirestoreCoupleRepository.MAX_MEDIA_BYTES || edge <= 640) {
                bmp.recycle()
                return bytes.takeIf { it.size < FirestoreCoupleRepository.MAX_MEDIA_BYTES }
            }
            edge -= 320
            quality -= 5
        }
    }
}

/**
 * Shows a shared photo, fetching it from the partner's upload when it isn't on this phone yet.
 * Old picker links that expired show a clear message instead of an empty box.
 */
@Composable
fun SyncedImage(
    uri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fetch: suspend (String) -> Boolean
) {
    val context = LocalContext.current
    val id = remember(uri) { PhotoSync.mediaIdOf(uri) }
    var ready by remember(uri) { mutableStateOf(id == null || PhotoSync.localFile(context, id).exists()) }
    var failed by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        if (!ready) {
            ready = fetch(uri)
            if (!ready) failed = true
        }
    }
    when {
        failed -> Placeholder(modifier, "Photo not available yet")
        !ready -> Placeholder(modifier, "Loading photo…")
        else -> AsyncImage(
            model = if (id != null) PhotoSync.localFile(context, id) else uri,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
            onError = { failed = true }
        )
    }
}

@Composable
private fun Placeholder(modifier: Modifier, text: String) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
