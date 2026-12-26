package com.studyroutine.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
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

    fun requiredPhotoPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    fun hasPhotoReadPermission(context: Context): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_IMAGES
                ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                    ) == PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_IMAGES
                ) == PackageManager.PERMISSION_GRANTED
            }
            else -> {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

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
     * Copies a content/file Uri ONCE into a local temp file (preventing transient stream failures
     * on Samsung/Pixel/MIUI content providers), then decodes via ImageDecoder (HEIC/EXIF safe)
     * with BitmapFactory fallback, resizes to <= 1600px, and compresses to JPEG 80%.
     */
    fun importAndCompress(context: Context, uri: Uri): Result<String> = runCatching {
        val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }
        val tempFile = File(cacheDir, "import_${UUID.randomUUID().toString().replace("-", "").take(12)}.tmp")
        try {
            val resolver = context.contentResolver
            val copied = runCatching {
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                    true
                } ?: false
            }.getOrDefault(false)

            if (!copied || tempFile.length() == 0L) {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    afd.createInputStream().use { input ->
                        FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                    }
                } ?: error("사진 스트림을 열 수 없습니다. 권한 또는 파일 상태를 확인해주세요.")
            }

            require(tempFile.exists() && tempFile.length() > 0L) { "선택한 사진 데이터가 비어 있습니다." }
            importFromFile(context, tempFile).getOrThrow()
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    /**
     * Decodes a local image file via ImageDecoder (API 28+, HEIC/HEIF/WebP/EXIF auto-rotated)
     * with BitmapFactory fallback, scales longest edge to <= 1600px, and saves JPEG quality 80.
     */
    fun importFromFile(context: Context, sourceFile: File): Result<String> = runCatching {
        require(sourceFile.exists() && sourceFile.length() > 0L) { "사진 파일을 찾을 수 없습니다." }

        val finalBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val source = ImageDecoder.createSource(sourceFile)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val srcW = info.size.width
                    val srcH = info.size.height
                    val longEdge = max(srcW, srcH)
                    if (longEdge > MAX_LONG_EDGE) {
                        val scale = MAX_LONG_EDGE.toFloat() / longEdge.toFloat()
                        val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
                        val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.getOrElse {
                decodeWithBitmapFactory(sourceFile)
            }
        } else {
            decodeWithBitmapFactory(sourceFile)
        }

        val fileName = "note_${UUID.randomUUID().toString().replace("-", "").take(12)}.jpg"
        val outFile = imageFile(context, fileName)
        FileOutputStream(outFile).use { fos ->
            val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            if (!ok) error("JPEG 압축 저장에 실패했습니다.")
        }
        finalBitmap.recycle()
        require(outFile.exists() && outFile.length() > 0L) { "저장된 이미지 파일이 비어 있습니다." }
        fileName
    }

    private fun decodeWithBitmapFactory(sourceFile: File): Bitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOpts)
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        require(srcW > 0 && srcH > 0) { "유효한 이미지 형식이 아닙니다. (HEIC 등 지원되지 않는 파일일 수 있습니다.)" }

        var sampleSize = 1
        while (max(srcW / sampleSize, srcH / sampleSize) > MAX_LONG_EDGE * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts)
            ?: error("이미지 디코딩에 실패했습니다.")

        val rotationDegrees = readExifRotation(sourceFile)
        val oriented = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val longEdge = max(oriented.width, oriented.height)
        return if (longEdge > MAX_LONG_EDGE) {
            val scale = MAX_LONG_EDGE.toFloat() / longEdge.toFloat()
            val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }
    }

    private fun readExifRotation(file: File): Int {
        return runCatching {
            when (ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    fun decodeScaledBitmap(context: Context, fileName: String, maxDim: Int): Bitmap? {
        val file = imageFile(context, fileName)
        if (!file.exists()) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val srcMax = max(info.size.width, info.size.height)
                    if (srcMax > maxDim) {
                        val scale = maxDim.toFloat() / srcMax.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val srcMax = max(bounds.outWidth, bounds.outHeight)
                var sample = 1
                while (srcMax / sample > maxDim * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }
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
