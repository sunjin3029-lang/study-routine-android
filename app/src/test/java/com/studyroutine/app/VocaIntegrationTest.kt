package com.studyroutine.app

import com.studyroutine.app.data.AppState
import com.studyroutine.app.data.StudyRepository
import com.studyroutine.app.data.VocaExamRecord
import com.studyroutine.app.data.VocaReviewEngine
import com.studyroutine.app.data.VocaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class VocaIntegrationTest {

    @Test
    fun vocabAssetContains1200WordsAcross30Days() {
        val file = File("src/main/assets/vocab_data.txt")
        assertTrue("vocab_data.txt should exist at ${file.absolutePath}", file.exists())
        val words = VocaReviewEngine.parseVocabText(file.readText(Charsets.UTF_8))
        assertEquals(1200, words.size)
        val days = words.map { it.day }.toSet()
        assertEquals((1..30).toSet(), days)
    }

    @Test
    fun seededHistoryMatchesScreenshotsForgettingCurveState() {
        val history = VocaState.defaultSeededHistory()
        assertEquals(7, history.size)
        // Screenshot date: 2026-12-26 -> DAY 1..5 are D+2 overdue (interval 3), DAY 6 is today (overdue=0, interval 3)
        val reviews = VocaReviewEngine.computeReviewList(history, LocalDate.of(2026, 12, 26))
        assertEquals(6, reviews.size)
        val byDay = reviews.associateBy { it.day }
        for (d in 1..5) {
            val st = byDay[d]!!
            assertEquals("DAY $d interval", 3, st.intervalDays)
            assertEquals("DAY $d overdue", 2, st.overdueDays)
            assertEquals("DAY $d lastScore", 100, st.lastScore)
        }
        val d6 = byDay[6]!!
        assertEquals(3, d6.intervalDays)
        assertEquals(0, d6.overdueDays)
        assertEquals(100, d6.lastScore)
    }

    @Test
    fun failingExamResetsForgettingCurveToOneDay() {
        val history = listOf(
            VocaExamRecord(
                id = "fail_1",
                date = "2026.12.25 10:00",
                dateKey = "2026-12-25",
                title = "DAY 1",
                type = "객관식",
                score = 70,
                correct = 28,
                total = 40,
                duration = "02:00",
                days = listOf(1),
                isRetry = false
            ),
            VocaExamRecord(
                id = "pass_2",
                date = "2026.12.22 10:00",
                dateKey = "2026-12-22",
                title = "DAY 1",
                type = "객관식",
                score = 100,
                correct = 40,
                total = 40,
                duration = "02:00",
                days = listOf(1),
                isRetry = false
            )
        )
        val reviews = VocaReviewEngine.computeReviewList(history, LocalDate.of(2026, 12, 26))
        val d1 = reviews.first()
        assertEquals(1, d1.intervalDays)
        assertEquals(false, d1.passed)
        assertEquals(0, d1.overdueDays)
    }

    @Test
    fun legacyV1BackupJsonImportsSafely() {
        val legacyJson = """
            {
              "dailyRecords": {},
              "blankHoles": [],
              "starredItems": [],
              "progressLogs": [],
              "alarmSettings": {
                "enabled": true,
                "leadMinutes": 10,
                "notifyExactStart": true,
                "notify3MinCheck": true,
                "notifyReviewDefense": true,
                "notifyBedtime": true
              }
            }
        """.trimIndent()
        val restored = StudyRepository.importJson(legacyJson).getOrThrow()
        assertEquals(7, restored.vocaState.examHistory.size)
        assertEquals(null, restored.lastBackupAtIso)
        assertTrue(restored.alarmSettings.notifyVocaForgettingCurve)
    }

    @Test
    fun unifiedV2BackupRoundTripPreservesVocaState() {
        val state = AppState(
            lastBackupAtIso = "2026-12-25 16:40",
            vocaState = VocaState(
                starredWordIds = setOf("d1_1", "d6_5")
            )
        )
        val json = StudyRepository.exportJson(state)
        val restored = StudyRepository.importJson(json).getOrThrow()
        assertEquals(state, restored)
    }
}
