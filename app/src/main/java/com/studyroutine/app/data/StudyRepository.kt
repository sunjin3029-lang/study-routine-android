package com.studyroutine.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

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
    }
}
