package com.studyroutine.app

import com.studyroutine.app.data.AlarmSettings
import com.studyroutine.app.data.AppState
import com.studyroutine.app.data.BlankReviewHole
import com.studyroutine.app.data.BlockKind
import com.studyroutine.app.data.BlockProgress
import com.studyroutine.app.data.DailyRecord
import com.studyroutine.app.data.DayPattern
import com.studyroutine.app.data.MathRoutineState
import com.studyroutine.app.data.ProgressLogEntry
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.data.StarredItem
import com.studyroutine.app.data.StudyRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleAndRepositoryTest {

    private fun shiftMinutes(pattern: DayPattern): Int =
        SchedulePresets.blocksFor(pattern).filter { it.kind == BlockKind.SHIFT }.sumOf { it.durationMinutes }

    private fun studyMinutes(pattern: DayPattern): Int =
        SchedulePresets.blocksFor(pattern).filter { it.kind == BlockKind.STUDY }.sumOf { it.durationMinutes }

    @Test
    fun weekday1MatchesShiftAndStudyTargets() {
        assertEquals(275, shiftMinutes(DayPattern.WEEKDAY_1))
        assertEquals(480, studyMinutes(DayPattern.WEEKDAY_1))
    }

    @Test
    fun weekday2MatchesShiftAndStudyTargets() {
        assertEquals(295, shiftMinutes(DayPattern.WEEKDAY_2))
        assertEquals(480, studyMinutes(DayPattern.WEEKDAY_2))
    }

    @Test
    fun saturdayPatternsMatchTargets() {
        assertEquals(135, shiftMinutes(DayPattern.SAT_BRUNCH))
        assertTrue(studyMinutes(DayPattern.SAT_BRUNCH) >= 480)
        assertEquals(170, shiftMinutes(DayPattern.SAT_DINNER))
        assertTrue(studyMinutes(DayPattern.SAT_DINNER) >= 480)
    }

    @Test
    fun sundayPatternsMatchTargets() {
        assertEquals(150, shiftMinutes(DayPattern.SUN_MORNING))
        assertEquals(125, shiftMinutes(DayPattern.SUN_LUNCH))
        assertEquals(170, shiftMinutes(DayPattern.SUN_DINNER))
        assertTrue(studyMinutes(DayPattern.SUN_MORNING) in 300..360)
        assertTrue(studyMinutes(DayPattern.SUN_LUNCH) in 300..360)
        assertTrue(studyMinutes(DayPattern.SUN_DINNER) in 300..360)
    }

    @Test
    fun jsonExportImportRoundTripPreservesState() {
        val original = AppState(
            dailyRecords = mapOf(
                "2026-12-25" to DailyRecord(
                    dateIso = "2026-12-25",
                    pattern = DayPattern.WEEKDAY_2,
                    blockProgress = mapOf(
                        "w2_study_1_math_core" to BlockProgress(
                            completed = true,
                            actualSeconds = 9900L,
                            memo = "시발점 대수 1~3강"
                        )
                    ),
                    mathRoutine = MathRoutineState(
                        step1Scan = true,
                        step2Lecture = true,
                        step3Loop1Write = true,
                        step3Loop2Check = true,
                        step3Loop3Rewrite = true,
                        step3Loop4MarkForTomorrow = true,
                        step4SolveAlone = true,
                        rule1NoEyeOnly = true
                    ),
                    morning3MinChecked = true
                )
            ),
            blankHoles = listOf(
                BlankReviewHole(
                    id = "hole-1",
                    createdDateIso = "2026-12-25",
                    topic = "로그 밑 조건",
                    detail = "밑 > 0, 밑 != 1, 진수 > 0"
                )
            ),
            starredItems = listOf(
                StarredItem(
                    id = "star-1",
                    createdDateIso = "2026-12-25",
                    courseName = "시발점 대수",
                    category = "STEP UP",
                    reference = "Theme 02 3번",
                    note = "치환 범위 누락",
                    reviewCount = 2,
                    mastered = false
                )
            ),
            courses = SchedulePresets.defaultCourses().map {
                if (it.id == "course_algebra") it.copy(completedUnits = 9) else it
            },
            progressLogs = listOf(
                ProgressLogEntry(
                    id = "log-1",
                    dateIso = "2026-12-25",
                    courseId = "course_algebra",
                    courseTitle = "시발점 대수",
                    deltaUnits = 3,
                    rangeText = "7~9강",
                    understandingPct = 75,
                    memo = "70% 이해 통과"
                )
            ),
            alarmSettings = AlarmSettings(
                enabled = true,
                leadMinutes = 15,
                notifyExactStart = false,
                notify3MinCheck = true,
                notifyReviewDefense = true,
                notifyBedtime = true
            )
        )

        val raw = StudyRepository.exportJson(original)
        val restored = StudyRepository.importJson(raw).getOrThrow()

        assertEquals(original, restored)
    }

    @Test
    fun dDayAndDailyPaceHelpersWorkAccurately() {
        val today = LocalDate.of(2026, 12, 25)
        assertEquals("D-21", SchedulePresets.dDayText(today, "2027-01-15"))
        assertEquals("D-DAY", SchedulePresets.dDayText(today, "2026-12-25"))
        assertEquals("D+2", SchedulePresets.dDayText(today, "2026-12-23"))

        val algebra = SchedulePresets.defaultCourses().first { it.id == "course_algebra" }.copy(completedUnits = 9)
        // 21 remaining / 21 days = 1.0 강/day
        assertEquals("하루 1강", SchedulePresets.recommendedDailyPace(today, algebra))
        val done = algebra.copy(completedUnits = algebra.totalUnits)
        assertEquals("완강 완료!", SchedulePresets.recommendedDailyPace(today, done))
    }
}
