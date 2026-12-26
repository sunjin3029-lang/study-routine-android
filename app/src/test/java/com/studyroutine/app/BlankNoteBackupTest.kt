package com.studyroutine.app

import com.studyroutine.app.data.AppState
import com.studyroutine.app.data.BlankNotePhoto
import com.studyroutine.app.data.StudyRepository
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BlankNoteBackupTest {

    @Test
    fun legacyJsonWithoutBlankNotePhotosDefaultsToEmptyList() {
        val legacyJson = """
            {
              "dailyRecords": {},
              "blankHoles": [],
              "starredItems": [],
              "progressLogs": []
            }
        """.trimIndent()
        val restored = StudyRepository.importJson(legacyJson).getOrThrow()
        assertTrue(restored.blankNotePhotos.isEmpty())
    }

    @Test
    fun zipExportImportRoundTripPreservesMetadataAndImageBytes() {
        val srcDir = Files.createTempDirectory("notes_src").toFile()
        val dstDir = Files.createTempDirectory("notes_dst").toFile()
        try {
            val sampleBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4, 5)
            File(srcDir, "note_abc123.jpg").writeBytes(sampleBytes)

            val original = AppState(
                lastBackupAtIso = "2026-12-26 14:55",
                blankNotePhotos = listOf(
                    BlankNotePhoto(
                        id = "p-1",
                        courseId = "course_algebra",
                        courseTitle = "시발점 대수",
                        lectureNumber = 7,
                        stageTag = "② 구멍 체크",
                        fileName = "note_abc123.jpg",
                        memo = "로그 밑 조건 누락",
                        createdDateIso = "2026-12-26",
                        createdAtLabel = "2026.12.26 14:55"
                    )
                )
            )

            val zipBytes = ByteArrayOutputStream().use { bos ->
                val count = StudyRepository.exportZipToStream(original, srcDir, bos)
                assertEquals(1, count)
                bos.toByteArray()
            }

            val (restored, restoredPhotoCount) = StudyRepository.importZipFromStream(
                ByteArrayInputStream(zipBytes),
                dstDir
            ).getOrThrow()

            assertEquals(1, restoredPhotoCount)
            assertEquals(original, restored)
            assertArrayEquals(sampleBytes, File(dstDir, "note_abc123.jpg").readBytes())
        } finally {
            srcDir.deleteRecursively()
            dstDir.deleteRecursively()
        }
    }

    @Test
    fun zipImportStripsPathTraversalAndIgnoresUnsupportedFiles() {
        val dstDir = Files.createTempDirectory("notes_slip").toFile()
        try {
            val state = AppState()
            val zipBytes = ByteArrayOutputStream().use { bos ->
                ZipOutputStream(bos).use { zos ->
                    zos.putNextEntry(ZipEntry("study_routine_state.json"))
                    zos.write(StudyRepository.exportJson(state).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry("blank_notes/../../evil.jpg"))
                    zos.write(byteArrayOf(10, 20, 30))
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry("blank_notes/script.sh"))
                    zos.write("echo bad".toByteArray())
                    zos.closeEntry()
                }
                bos.toByteArray()
            }

            val (_, count) = StudyRepository.importZipFromStream(
                ByteArrayInputStream(zipBytes),
                dstDir
            ).getOrThrow()

            assertEquals(1, count)
            assertTrue(File(dstDir, "evil.jpg").exists())
            assertTrue(!File(dstDir, "script.sh").exists())
            assertTrue(!File(dstDir.parentFile, "evil.jpg").exists())
        } finally {
            dstDir.deleteRecursively()
        }
    }
}
