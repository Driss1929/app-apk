package com.aistudio.i2universe.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies a picked photo into the app's private storage.
 *
 * Picker links (content://) stop working after a restart; a private copy does not.
 * The image is decoded and re-encoded, which also drops all EXIF metadata such as GPS
 * coordinates, as the privacy spec requires. Orientation is applied to the pixels first.
 */
object MediaImport {
    private const val MAX_EDGE = 1600
    private const val JPEG_QUALITY = 82

    suspend fun importImage(context: Context, source: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
            val decoded = context.contentResolver.openInputStream(source)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@withContext null

            val rotation = context.contentResolver.openInputStream(source)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val scale = minOf(1f, MAX_EDGE.toFloat() / maxOf(decoded.width, decoded.height))
            val matrix = Matrix().apply {
                if (rotation != 0f) postRotate(rotation)
                if (scale < 1f) postScale(scale, scale)
            }
            val output = if (rotation != 0f || scale < 1f) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } else decoded

            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            file.outputStream().use { output.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            if (output !== decoded) output.recycle()
            decoded.recycle()
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            null
        }
    }

    /** Copies a picked video byte-for-byte into private storage (videos stay on this phone). */
    suspend fun importVideo(context: Context, source: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.mp4")
            context.contentResolver.openInputStream(source)?.use { input ->
                file.outputStream().use { input.copyTo(it) }
            } ?: return@withContext null
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            null
        }
    }

    /** True when [uri] points at a private copy that exists on this phone. */
    fun isAvailableHere(uri: String): Boolean =
        !uri.startsWith("file://") || File(Uri.parse(uri).path ?: "").exists()
}
