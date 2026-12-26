package com.studyroutine.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object BlankNoteImageStore {
    const val NOTES_DIR_NAME = "blank_notes"
    private const val CAMERA_CACHE_DIR = "camera"
    private const val MAX_LONG_EDGE = 1600
    private const val JPEG_QUALITY = 80

    fun notesDir(context: Context): File {
        return File(context.filesDir, NOTES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun imageFile(context: Context, fileName: String): File {
        val safeName = File(fileName).name
        return File(notesDir(context), safeName)
    }

    fun createCameraCaptureUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }
        val tempFile = File(cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return uri to tempFile
    }

    /**
     * Reads an image from a content/file Uri, fixes EXIF orientation,
     * downscales longest edge to 1600px, and saves as JPEG quality 80 (~200-400KB).
     */
    fun importAndCompress(context: Context, uri: Uri): Result<String> = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: error("이미지를 열 수 없습니다.")

        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        require(srcW > 0 && srcH > 0) { "유효한 이미지 파일이 아닙니다." }

        var sampleSize = 1
        while (max(srcW / sampleSize, srcH / sampleSize) > MAX_LONG_EDGE * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("이미지 디코딩에 실패했습니다.")

        val rotationDegrees = readExifRotation(context, uri)
        val oriented = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val longEdge = max(oriented.width, oriented.height)
        val finalBitmap = if (longEdge > MAX_LONG_EDGE) {
            val scale = MAX_LONG_EDGE.toFloat() / longEdge.toFloat()
            val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }

        val fileName = "note_${UUID.randomUUID().toString().replace("-", "").take(12)}.jpg"
        val outFile = imageFile(context, fileName)
        FileOutputStream(outFile).use { fos ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
        }
        finalBitmap.recycle()
        fileName
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    fun decodeScaledBitmap(context: Context, fileName: String, maxDim: Int): Bitmap? {
        val file = imageFile(context, fileName)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcMax = max(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (srcMax / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun deleteImage(context: Context, fileName: String) {
        runCatching {
            val f = imageFile(context, fileName)
            if (f.exists()) f.delete()
        }
    }

    fun totalStorageBytes(context: Context): Long {
        val dir = notesDir(context)
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun formatStorageSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            "%.0f KB".format(kb)
        } else {
            "%.1f MB".format(kb / 1024.0)
        }
    }
}
