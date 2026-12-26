package com.studyroutine.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class StudyRepository(private val context: Context) {

    private val file: File
        get() = File(context.filesDir, FILE_NAME)

    fun load(): AppState {
        return try {
            if (!file.exists()) {
                AppState()
            } else {
                val raw = file.readText(Charsets.UTF_8)
                if (raw.isBlank()) AppState() else json.decodeFromString<AppState>(raw)
            }
        } catch (_: Exception) {
            AppState()
        }
    }

    fun save(state: AppState) {
        try {
            val dir = context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val tempFile = File(dir, "$FILE_NAME.tmp")
            tempFile.writeText(json.encodeToString(state), Charsets.UTF_8)
            if (file.exists()) {
                file.delete()
            }
            if (!tempFile.renameTo(file)) {
                file.writeText(tempFile.readText(Charsets.UTF_8), Charsets.UTF_8)
                tempFile.delete()
            }
        } catch (_: Exception) {
            // Keep running cleanly without crashing if storage is momentarily full
        }
    }

    companion object {
        private const val FILE_NAME = "study_routine_state.json"

        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

        fun exportJson(state: AppState): String = json.encodeToString(state)

        fun importJson(raw: String): Result<AppState> = runCatching {
            val trimmed = raw.trim()
            require(trimmed.startsWith("{")) { "올바른 JSON 백업 파일이 아닙니다." }
            json.decodeFromString<AppState>(trimmed)
        }

        /**
         * Exports AppState JSON and all existing blank-note JPEG/PNG images into a single ZIP stream.
         * Returns the number of photo files written.
         */
        fun exportZipToStream(
            state: AppState,
            notesDir: File,
            outputStream: OutputStream
        ): Int {
            var photoCount = 0
            ZipOutputStream(outputStream.buffered()).use { zos ->
                // 1. State JSON entry
                zos.putNextEntry(ZipEntry(FILE_NAME))
                zos.write(exportJson(state).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                // 2. Unique blank note image entries
                val seen = mutableSetOf<String>()
                for (photo in state.blankNotePhotos) {
                    val safeName = File(photo.fileName).name
                    if (!seen.add(safeName)) continue
                    val imgFile = File(notesDir, safeName)
                    if (imgFile.exists() && imgFile.isFile) {
                        zos.putNextEntry(ZipEntry("${BlankNoteImageStore.NOTES_DIR_NAME}/$safeName"))
                        FileInputStream(imgFile).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                        photoCount++
                    }
                }
            }
            return photoCount
        }

        /**
         * Restores AppState JSON and blank-note images from a unified ZIP stream.
         * Uses basename stripping to guard against zip-slip path traversal.
         */
        fun importZipFromStream(
            inputStream: InputStream,
            notesDir: File
        ): Result<Pair<AppState, Int>> = runCatching {
            if (!notesDir.exists()) notesDir.mkdirs()
            var jsonRaw: String? = null
            var restoredPhotos = 0
            val allowedExt = setOf("jpg", "jpeg", "png")

            ZipInputStream(inputStream.buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val normalizedName = entry.name.replace('\\', '/')
                    if (!entry.isDirectory) {
                        when {
                            normalizedName == FILE_NAME || normalizedName.endsWith("/$FILE_NAME") -> {
                                val buf = ByteArrayOutputStream()
                                zis.copyTo(buf)
                                jsonRaw = buf.toString(Charsets.UTF_8.name())
                            }
                            normalizedName.startsWith("${BlankNoteImageStore.NOTES_DIR_NAME}/") -> {
                                val safeName = File(normalizedName).name
                                val ext = safeName.substringAfterLast('.', "").lowercase()
                                if (safeName.isNotBlank() && ext in allowedExt) {
                                    val target = File(notesDir, safeName)
                                    FileOutputStream(target).use { fos -> zis.copyTo(fos) }
                                    restoredPhotos++
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val raw = jsonRaw ?: error("ZIP 안에 study_routine_state.json 파일이 없습니다.")
            val state = importJson(raw).getOrThrow()
            state to restoredPhotos
        }
    }
}
