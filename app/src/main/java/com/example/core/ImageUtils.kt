package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageUtils {
    private const val MAX_DIMENSION = 1024
    private const val JPEG_QUALITY = 86
    private const val CAPTURES_DIR = "captures"
    private const val SAVED_SCANS_DIR = "leaf_scans"

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, CAPTURES_DIR).apply { mkdirs() }
        val file = File(dir, "leaf_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    if (width > MAX_DIMENSION || height > MAX_DIMENSION) {
                        val ratio = minOf(
                            MAX_DIMENSION.toFloat() / width,
                            MAX_DIMENSION.toFloat() / height
                        )
                        decoder.setTargetSize(
                            (width * ratio).toInt().coerceAtLeast(1),
                            (height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                decodeLegacyBitmap(context, uri)
            }
        }

    private fun decodeLegacyBitmap(context: Context, uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }

        var sampleSize = 1
        while (
            bounds.outWidth / sampleSize > MAX_DIMENSION * 2 ||
            bounds.outHeight / sampleSize > MAX_DIMENSION * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalArgumentException("Gagal membaca gambar daun yang dipilih.")

        val orientation = resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotated = applyExifRotation(raw, orientation)
        if (rotated !== raw) raw.recycle()

        val maxSide = maxOf(rotated.width, rotated.height)
        return if (maxSide > MAX_DIMENSION) {
            val scale = MAX_DIMENSION.toFloat() / maxSide
            val scaled = Bitmap.createScaledBitmap(
                rotated,
                (rotated.width * scale).toInt().coerceAtLeast(1),
                (rotated.height * scale).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== rotated) rotated.recycle()
            scaled
        } else {
            rotated
        }
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    suspend fun saveLeafPhotoLocally(filesDir: File, bitmap: Bitmap): String =
        withContext(Dispatchers.IO) {
            val dir = File(filesDir, SAVED_SCANS_DIR).apply { mkdirs() }
            val fileName = "leaf_${UUID.randomUUID()}.jpg"
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            fileName
        }

    fun resolveLocalPhotoFile(filesDir: File, localPhotoName: String?): File? {
        if (localPhotoName.isNullOrBlank()) return null
        val file = File(File(filesDir, SAVED_SCANS_DIR), localPhotoName)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun deleteLocalPhoto(filesDir: File, localPhotoName: String?) {
        resolveLocalPhotoFile(filesDir, localPhotoName)?.delete()
    }
}
