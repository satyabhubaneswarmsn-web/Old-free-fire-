package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class EncodedVideoMeta(
    val thumbnailDataUri: String,
    val durationSec: Long,
    val localUri: String
)

object MediaUtils {

    private const val MAX_IMAGE_DIM = 640
    private const val MAX_AVATAR_DIM = 256
    private const val MAX_BASE64_LEN = 220_000

    suspend fun encodeImageUriToDataUri(
        context: Context,
        uri: Uri,
        isAvatar: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: error("Unable to open selected image.")

            val maxDim = if (isAvatar) MAX_AVATAR_DIM else MAX_IMAGE_DIM
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: error("Failed to decode selected image.")

            val scaled = scaleDownBitmap(raw, maxDim)
            if (scaled != raw) raw.recycle()

            val dataUri = compressBitmapToDataUri(scaled, initialQuality = if (isAvatar) 72 else 68)
            scaled.recycle()
            dataUri
        }
    }

    suspend fun extractVideoMeta(
        context: Context,
        uri: Uri
    ): Result<EncodedVideoMeta> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            val thumbData = if (frame != null) {
                val scaled = scaleDownBitmap(frame, MAX_IMAGE_DIM)
                if (scaled != frame) frame.recycle()
                val encoded = compressBitmapToDataUri(scaled, initialQuality = 62)
                scaled.recycle()
                encoded
            } else {
                ""
            }
            Result.success(
                EncodedVideoMeta(
                    thumbnailDataUri = thumbData,
                    durationSec = (durationMs / 1000L).coerceIn(0L, 3600L),
                    localUri = uri.toString()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun decodeDataUriToBitmap(dataUri: String): Bitmap? {
        if (dataUri.isBlank() || !dataUri.startsWith("data:image")) return null
        return runCatching {
            val base64Part = dataUri.substringAfter("base64,", "")
            if (base64Part.isBlank()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        if (largest > maxDim) {
            while ((largest / sample) > maxDim * 2) {
                sample *= 2
            }
        }
        return sample
    }

    private fun scaleDownBitmap(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        val largest = max(w, h)
        if (largest <= maxDim || largest <= 0) return source
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun compressBitmapToDataUri(bitmap: Bitmap, initialQuality: Int): String {
        var quality = initialQuality
        var encoded = ""
        while (quality >= 25) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded = "data:image/jpeg;base64,$base64"
            if (encoded.length <= MAX_BASE64_LEN) {
                return encoded
            }
            quality -= 12
        }
        return if (encoded.length <= 275_000) encoded else ""
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "CLIP"
        val m = seconds / 60L
        val s = seconds % 60L
        return "%d:%02d".format(m, s)
    }
}
