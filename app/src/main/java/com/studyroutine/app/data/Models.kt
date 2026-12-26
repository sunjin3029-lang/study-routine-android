package com.studyroutine.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class DayPattern(
    val displayName: String,
    val shortLabel: String,
    val tag: String,
    val shiftTotalMin: Int,
    val studyTargetMin: Int,
    val wakeTime: String,
    val sleepTime: String,
    val sleepMinOfDay: Int,
    val sleepDuration: String,
    val corePoint: String,
    val isWeekend: Boolean = false,
    val isSunday: Boolean = false
) {
    WEEKDAY_1(
        displayName = "평일 패턴 i",
        shortLabel = "패턴 i",
        tag = "MAIN · 빈도 높음",
        shiftTotalMin = 275,
        studyTargetMin = 480,
        wakeTime = "05:50",
        sleepTime = "22:30",
        sleepMinOfDay = 22 * 60 + 30,
        sleepDuration = "수면 7h 20m",
        corePoint = "오후가 통으로 비는 날이므로 13:30~19:00 수학 5시간 절대 사수"
    ),
    WEEKDAY_2(
        displayName = "평일 패턴 ii",
        shortLabel = "패턴 ii",
        tag = "SUB",
        shiftTotalMin = 295,
        studyTargetMin = 480,
        wakeTime = "06:40",
        sleepTime = "23:30",
        sleepMinOfDay = 23 * 60 + 30,
        sleepDuration = "수면 7h 10m",
        corePoint = "저녁 근무 후 피곤하므로 오전(07:30~10:15)에 수학 인강 먼저 끝내기"
    ),
    SAT_BRUNCH(
        displayName = "토요일 · 브런치",
        shortLabel = "토 브런치",
        tag = "주말 택1",
        shiftTotalMin = 135,
        studyTargetMin = 480,
        wakeTime = "07:30",
        sleepTime = "23:00",
        sleepMinOfDay = 23 * 60,
        sleepDuration = "주말 운영",
        corePoint = "토 순공 8h+ (STEP UP · ★ 별표 문제 누적 복습 · EBSi 기출)",
        isWeekend = true
    ),
    SAT_DINNER(
        displayName = "토요일 · 저녁",
        shortLabel = "토 저녁",
        tag = "주말 택1",
        shiftTotalMin = 170,
        studyTargetMin = 480,
        wakeTime = "08:00",
        sleepTime = "23:00",
        sleepMinOfDay = 23 * 60,
        sleepDuration = "주말 운영",
        corePoint = "토 순공 8h+ (오전~오후에 ★ 별표 문제와 EBSi 기출 집중 해결)",
        isWeekend = true
    ),
    SUN_MORNING(
        displayName = "일요일 · 아침",
        shortLabel = "일 아침",
        tag = "주말 택1",
        shiftTotalMin = 150,
        studyTargetMin = 330,
        wakeTime = "05:50",
        sleepTime = "22:30",
        sleepMinOfDay = 22 * 60 + 30,
        sleepDuration = "반나절 휴식",
        corePoint = "일 순공 5~6h 보충 후 책 덮고 푹 쉬어야 11개월 완주 가능",
        isWeekend = true,
        isSunday = true
    ),
    SUN_LUNCH(
        displayName = "일요일 · 점심",
        shortLabel = "일 점심",
        tag = "주말 택1",
        shiftTotalMin = 125,
        studyTargetMin = 330,
        wakeTime = "07:00",
        sleepTime = "22:30",
        sleepMinOfDay = 22 * 60 + 30,
        sleepDuration = "반나절 휴식",
        corePoint = "일 순공 5~6h 보충 후 저녁엔 책 덮고 반나절 완전 휴식",
        isWeekend = true,
        isSunday = true
    ),
    SUN_DINNER(
        displayName = "일요일 · 저녁",
        shortLabel = "일 저녁",
        tag = "주말 택1",
        shiftTotalMin = 170,
        studyTargetMin = 320,
        wakeTime = "08:00",
        sleepTime = "23:00",
        sleepMinOfDay = 23 * 60,
        sleepDuration = "반나절 휴식",
        corePoint = "오전~점심 5~6h 집중 보충 후 저녁 근무 마치면 완전 휴식",
        isWeekend = true,
        isSunday = true
    )
}

@Serializable
enum class BlockKind {
    SHIFT, STUDY, REST
}

@Serializable
enum class SubjectTag(val label: String) {
    MATH("수학"),
    ENGLISH("영어"),
    KOREAN("국어"),
    MIXED_KOR_ENG("국어·영어"),
    SHIFT_MORNING("아침"),
    SHIFT_BRUNCH("브런치"),
    SHIFT_LUNCH("점심"),
    SHIFT_DINNER("저녁"),
    REST("휴식")
}

@Serializable
data class ScheduleBlock(
    val id: String,
    val startMinOfDay: Int,
    val endMinOfDay: Int,
    val kind: BlockKind,
    val subject: SubjectTag,
    val badge: String,
    val title: String,
    val subtitle: String,
    val isCore: Boolean = false,
    val isMathReview: Boolean = false
) {
    val durationMinutes: Int get() = endMinOfDay - startMinOfDay
}

@Serializable
data class BlockProgress(
    val completed: Boolean = false,
    val actualSeconds: Long = 0L,
    val memo: String = ""
)

@Serializable
data class MathRoutineState(
    val step1Scan: Boolean = false,
    val step1KnownFirst: Boolean = false,
    val step2Lecture: Boolean = false,
    val step2MaxTwoReplays: Boolean = false,
    val step3Loop1Write: Boolean = false,
    val step3Loop2Check: Boolean = false,
    val step3Loop3Rewrite: Boolean = false,
    val step3Loop4MarkForTomorrow: Boolean = false,
    val step4SolveAlone: Boolean = false,
    val step4HintLimit: Boolean = false,
    val rule1NoEyeOnly: Boolean = false,
    val rule2No30MinStuck: Boolean = false,
    val rule3NoPerfectionism: Boolean = false
) {
    fun completedStepsCount(): Int {
        var count = 0
        if (step1Scan) count++
        if (step2Lecture) count++
        if (step3Loop1Write && step3Loop2Check && step3Loop3Rewrite && step3Loop4MarkForTomorrow) count++
        if (step4SolveAlone) count++
        return count
    }

    fun rulesCheckedCount(): Int {
        var count = 0
        if (rule1NoEyeOnly) count++
        if (rule2No30MinStuck) count++
        if (rule3NoPerfectionism) count++
        return count
    }
}

@Serializable
data class DailyRecord(
    val dateIso: String,
    val pattern: DayPattern,
    val blockProgress: Map<String, BlockProgress> = emptyMap(),
    val extraStudySeconds: Map<String, Long> = emptyMap(),
    val mathRoutine: MathRoutineState = MathRoutineState(),
    val morning3MinChecked: Boolean = false,
    val dailyMemo: String = ""
)

@Serializable
data class BlankReviewHole(
    val id: String = UUID.randomUUID().toString(),
    val createdDateIso: String,
    val topic: String,
    val detail: String,
    val recheckedDateIso: String? = null
)

@Serializable
data class StarredItem(
    val id: String = UUID.randomUUID().toString(),
    val createdDateIso: String,
    val courseName: String,
    val category: String,
    val reference: String,
    val note: String,
    val reviewCount: Int = 0,
    val mastered: Boolean = false
)

@Serializable
data class CourseProgress(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: SubjectTag,
    val unitLabel: String,
    val completedUnits: Int,
    val totalUnits: Int,
    val targetDateIso: String,
    val note: String = ""
) {
    val fraction: Float
        get() = if (totalUnits <= 0) 0f else (completedUnits.toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f)
}

@Serializable
data class ProgressLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val courseId: String,
    val courseTitle: String,
    val deltaUnits: Int,
    val rangeText: String,
    val understandingPct: Int,
    val memo: String
)

@Serializable
data class AlarmSettings(
    val enabled: Boolean = true,
    val leadMinutes: Int = 10,
    val notifyExactStart: Boolean = true,
    val notify3MinCheck: Boolean = true,
    val notifyReviewDefense: Boolean = true,
    val notifyBedtime: Boolean = true,
    val notifyVocaForgettingCurve: Boolean = true
)

@Serializable
enum class TimerSource {
    TIMELINE,
    MATH_STEP1_SCAN,
    MATH_STEP3_BLANK,
    VOCA_STUDY,
    VOCA_EXAM
}

@Serializable
data class ActiveTimerState(
    val dateIso: String,
    val blockId: String,
    val startedAtEpochMs: Long,
    val accumulatedBeforeStartSec: Long,
    val source: TimerSource = TimerSource.TIMELINE,
    val countdownTargetSec: Long? = null,
    val sessionBaseSec: Long = 0L
)

@Serializable
data class BlankNotePhoto(
    val id: String = UUID.randomUUID().toString(),
    val courseId: String,
    val courseTitle: String,
    val lectureNumber: Int,
    val stageTag: String = "① 1차 백지",
    val fileName: String,
    val memo: String = "",
    val createdDateIso: String,
    val createdAtLabel: String
)

@Serializable
data class AppState(
    val dailyRecords: Map<String, DailyRecord> = emptyMap(),
    val blankHoles: List<BlankReviewHole> = emptyList(),
    val starredItems: List<StarredItem> = emptyList(),
    val courses: List<CourseProgress> = SchedulePresets.defaultCourses(),
    val progressLogs: List<ProgressLogEntry> = emptyList(),
    val alarmSettings: AlarmSettings = AlarmSettings(),
    val activeTimer: ActiveTimerState? = null,
    val lastBackupAtIso: String? = null,
    val vocaState: VocaState = VocaState(),
    val blankNotePhotos: List<BlankNotePhoto> = emptyList()
)
