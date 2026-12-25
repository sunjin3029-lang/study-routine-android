package com.studyroutine.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

object SchedulePresets {

    fun blocksFor(pattern: DayPattern): List<ScheduleBlock> = when (pattern) {
        DayPattern.WEEKDAY_1 -> listOf(
            ScheduleBlock(
                id = "w1_shift_morning",
                startMinOfDay = 5 * 60 + 50,
                endMinOfDay = 8 * 60 + 20,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_MORNING,
                badge = "아침",
                title = "아침 상번 근무",
                subtitle = "평일 패턴 i · 오전 근무"
            ),
            ScheduleBlock(
                id = "w1_study_1_eng",
                startMinOfDay = 9 * 60,
                endMinOfDay = 10 * 60 + 20,
                kind = BlockKind.STUDY,
                subject = SubjectTag.ENGLISH,
                badge = "공부 ① · 영어",
                title = "영단어 암기 · 구문 해석",
                subtitle = "아침 근무 직후 가볍게 워밍업"
            ),
            ScheduleBlock(
                id = "w1_shift_lunch",
                startMinOfDay = 10 * 60 + 30,
                endMinOfDay = 12 * 60 + 35,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_LUNCH,
                badge = "점심",
                title = "점심 상번 근무",
                subtitle = "평일 패턴 i · 점심 근무"
            ),
            ScheduleBlock(
                id = "w1_study_2_math_core",
                startMinOfDay = 13 * 60 + 30,
                endMinOfDay = 16 * 60 + 30,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "공부 ② · 핵심",
                title = "시발점 인강 2~3강 집중 수강",
                subtitle = "개념 + [예] / [예제] 위주로 진도 확보",
                isCore = true
            ),
            ScheduleBlock(
                id = "w1_study_3_math_review",
                startMinOfDay = 17 * 60,
                endMinOfDay = 19 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "공부 ③ · 복습",
                title = "당일 배운 내용 복습 · 예제 재풀이",
                subtitle = "막히는 STEP UP은 별표 후 주말로 보류",
                isMathReview = true
            ),
            ScheduleBlock(
                id = "w1_study_4_kor_eng",
                startMinOfDay = 20 * 60,
                endMinOfDay = 21 * 60 + 40,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MIXED_KOR_ENG,
                badge = "공부 ④ · 국·영",
                title = "국어 기출 1시간 + 영어·하루 복습 40분",
                subtitle = "체력 여유 시 22:10까지 30분 연장 (취침 23:00)"
            )
        )

        DayPattern.WEEKDAY_2 -> listOf(
            ScheduleBlock(
                id = "w2_study_1_math_core",
                startMinOfDay = 7 * 60 + 30,
                endMinOfDay = 10 * 60 + 15,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "공부 ① · 핵심",
                title = "시발점 인강 2~3강 집중 수강",
                subtitle = "저녁 근무 전 맑은 머리로 진도 선점",
                isCore = true
            ),
            ScheduleBlock(
                id = "w2_shift_lunch",
                startMinOfDay = 10 * 60 + 30,
                endMinOfDay = 12 * 60 + 35,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_LUNCH,
                badge = "점심",
                title = "점심 상번 근무",
                subtitle = "평일 패턴 ii · 점심 근무"
            ),
            ScheduleBlock(
                id = "w2_study_2_kor",
                startMinOfDay = 13 * 60 + 30,
                endMinOfDay = 15 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.KOREAN,
                badge = "공부 ② · 국어",
                title = "국어 기출 지문 분석 (독서·문학 감 유지)",
                subtitle = "점심~저녁 근무 사이 자투리 집중 블록"
            ),
            ScheduleBlock(
                id = "w2_shift_dinner",
                startMinOfDay = 15 * 60 + 10,
                endMinOfDay = 18 * 60,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_DINNER,
                badge = "저녁",
                title = "저녁 상번 근무",
                subtitle = "평일 패턴 ii · 저녁 근무"
            ),
            ScheduleBlock(
                id = "w2_study_3_math_review",
                startMinOfDay = 19 * 60,
                endMinOfDay = 21 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "공부 ③ · 복습",
                title = "오전 시발점 복습 · 예제 풀이",
                subtitle = "저녁 식사·샤워 후 당일 수학 마무리",
                isMathReview = true
            ),
            ScheduleBlock(
                id = "w2_study_4_eng",
                startMinOfDay = 21 * 60 + 15,
                endMinOfDay = 23 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.ENGLISH,
                badge = "공부 ④ · 영어",
                title = "영단어 · 구문 독해 · 하루 오답 정리",
                subtitle = "취침 전 암기·해석 위주로 마무리"
            )
        )

        DayPattern.SAT_BRUNCH -> listOf(
            ScheduleBlock(
                id = "satb_shift_brunch",
                startMinOfDay = 9 * 60,
                endMinOfDay = 11 * 60 + 15,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_BRUNCH,
                badge = "브런치",
                title = "브런치 상번 근무",
                subtitle = "토요일 택1 · 오전 근무"
            ),
            ScheduleBlock(
                id = "satb_study_1_starred",
                startMinOfDay = 12 * 60,
                endMinOfDay = 15 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "토요 ① · 핵심",
                title = "★ 별표 문제 누적 복습",
                subtitle = "평일 막힌 개념·예제·STEP UP 모아서 자력 재풀이",
                isCore = true,
                isMathReview = true
            ),
            ScheduleBlock(
                id = "satb_study_2_ebsi",
                startMinOfDay = 15 * 60 + 30,
                endMinOfDay = 18 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "토요 ② · 기출",
                title = "워크북 대체 EBSi 무료 기출",
                subtitle = "단원 종료 시 3점~쉬운 4점 기출 10~15문제로 적용 감각 채우기"
            ),
            ScheduleBlock(
                id = "satb_study_3_weekly",
                startMinOfDay = 19 * 60,
                endMinOfDay = 21 * 60 + 30,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MIXED_KOR_ENG,
                badge = "토요 ③ · 주간",
                title = "국어 기출 · 영단어 주간 누적 복습",
                subtitle = "순공 8시간+ 마무리 및 주간 오답 정리"
            )
        )

        DayPattern.SAT_DINNER -> listOf(
            ScheduleBlock(
                id = "satd_study_1_starred",
                startMinOfDay = 9 * 60,
                endMinOfDay = 12 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "토요 ① · 핵심",
                title = "★ 별표 문제 누적 복습",
                subtitle = "평일 막힌 개념·예제·STEP UP 모아서 자력 재풀이",
                isCore = true,
                isMathReview = true
            ),
            ScheduleBlock(
                id = "satd_study_2_ebsi",
                startMinOfDay = 12 * 60 + 30,
                endMinOfDay = 14 * 60 + 50,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "토요 ② · 기출",
                title = "워크북 대체 EBSi 무료 기출",
                subtitle = "단원 종료 시 3점~쉬운 4점 기출 10~15문제 풀기"
            ),
            ScheduleBlock(
                id = "satd_shift_dinner",
                startMinOfDay = 15 * 60 + 10,
                endMinOfDay = 18 * 60,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_DINNER,
                badge = "저녁",
                title = "저녁 상번 근무",
                subtitle = "토요일 택1 · 저녁 근무"
            ),
            ScheduleBlock(
                id = "satd_study_3_weekly",
                startMinOfDay = 19 * 60,
                endMinOfDay = 21 * 60 + 40,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MIXED_KOR_ENG,
                badge = "토요 ③ · 주간",
                title = "국어 기출 · 영단어 주간 누적 복습",
                subtitle = "순공 8시간+ 마무리 및 주간 오답 정리"
            )
        )

        DayPattern.SUN_MORNING -> listOf(
            ScheduleBlock(
                id = "sunm_shift_morning",
                startMinOfDay = 5 * 60 + 50,
                endMinOfDay = 8 * 60 + 20,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_MORNING,
                badge = "아침",
                title = "아침 상번 근무",
                subtitle = "일요일 택1 · 오전 근무"
            ),
            ScheduleBlock(
                id = "sunm_study_1_math",
                startMinOfDay = 9 * 60,
                endMinOfDay = 12 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "일요 ① · 보충",
                title = "주간 수학 보충 · ★ 미해결 정리",
                subtitle = "밀린 인강·백지 구멍 보완",
                isMathReview = true
            ),
            ScheduleBlock(
                id = "sunm_study_2_weekly",
                startMinOfDay = 13 * 60,
                endMinOfDay = 15 * 60 + 30,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MIXED_KOR_ENG,
                badge = "일요 ② · 정리",
                title = "국어·영어 주간 정리 & 다음 주 체크",
                subtitle = "순공 5~6시간 달성 마무리"
            ),
            ScheduleBlock(
                id = "sunm_rest",
                startMinOfDay = 15 * 60 + 30,
                endMinOfDay = 21 * 60,
                kind = BlockKind.REST,
                subject = SubjectTag.REST,
                badge = "휴식",
                title = "반나절 완전 휴식",
                subtitle = "5~6시간 보충 후 책 덮고 푹 쉬어야 11개월 완주 가능"
            )
        )

        DayPattern.SUN_LUNCH -> listOf(
            ScheduleBlock(
                id = "sunl_study_1_math",
                startMinOfDay = 7 * 60 + 30,
                endMinOfDay = 10 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "일요 ① · 보충",
                title = "주간 수학 보충 · ★ 미해결 정리",
                subtitle = "밀린 인강·백지 구멍 보완",
                isMathReview = true
            ),
            ScheduleBlock(
                id = "sunl_shift_lunch",
                startMinOfDay = 10 * 60 + 30,
                endMinOfDay = 12 * 60 + 35,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_LUNCH,
                badge = "점심",
                title = "점심 상번 근무",
                subtitle = "일요일 택1 · 점심 근무"
            ),
            ScheduleBlock(
                id = "sunl_study_2_weekly",
                startMinOfDay = 13 * 60 + 30,
                endMinOfDay = 16 * 60 + 30,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MIXED_KOR_ENG,
                badge = "일요 ② · 정리",
                title = "국어·영어 주간 정리 & EBSi 기출",
                subtitle = "순공 5~6시간 달성 마무리"
            ),
            ScheduleBlock(
                id = "sunl_rest",
                startMinOfDay = 16 * 60 + 30,
                endMinOfDay = 21 * 60 + 30,
                kind = BlockKind.REST,
                subject = SubjectTag.REST,
                badge = "휴식",
                title = "반나절 완전 휴식",
                subtitle = "5~6시간 보충 후 책 덮고 푹 쉬어야 11개월 완주 가능"
            )
        )

        DayPattern.SUN_DINNER -> listOf(
            ScheduleBlock(
                id = "sund_study_1_math",
                startMinOfDay = 9 * 60,
                endMinOfDay = 12 * 60,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MATH,
                badge = "일요 ① · 보충",
                title = "주간 수학 보충 · ★ 미해결 정리",
                subtitle = "밀린 인강·백지 구멍 보완",
                isMathReview = true
            ),
            ScheduleBlock(
                id = "sund_study_2_weekly",
                startMinOfDay = 12 * 60 + 30,
                endMinOfDay = 14 * 60 + 50,
                kind = BlockKind.STUDY,
                subject = SubjectTag.MIXED_KOR_ENG,
                badge = "일요 ② · 정리",
                title = "국어·영어 주간 정리",
                subtitle = "순공 5~6시간 달성 마무리"
            ),
            ScheduleBlock(
                id = "sund_shift_dinner",
                startMinOfDay = 15 * 60 + 10,
                endMinOfDay = 18 * 60,
                kind = BlockKind.SHIFT,
                subject = SubjectTag.SHIFT_DINNER,
                badge = "저녁",
                title = "저녁 상번 근무",
                subtitle = "일요일 택1 · 저녁 근무"
            ),
            ScheduleBlock(
                id = "sund_rest",
                startMinOfDay = 18 * 60 + 30,
                endMinOfDay = 22 * 60 + 30,
                kind = BlockKind.REST,
                subject = SubjectTag.REST,
                badge = "휴식",
                title = "저녁 완전 휴식",
                subtitle = "근무 후 책 덮고 푹 쉬며 다음 주 체력 충전"
            )
        )
    }

    fun defaultPatternFor(date: LocalDate): DayPattern = when (date.dayOfWeek) {
        DayOfWeek.SATURDAY -> DayPattern.SAT_BRUNCH
        DayOfWeek.SUNDAY -> DayPattern.SUN_MORNING
        else -> DayPattern.WEEKDAY_1
    }

    fun patternsFor(date: LocalDate): List<DayPattern> = when (date.dayOfWeek) {
        DayOfWeek.SATURDAY -> listOf(DayPattern.SAT_BRUNCH, DayPattern.SAT_DINNER)
        DayOfWeek.SUNDAY -> listOf(DayPattern.SUN_MORNING, DayPattern.SUN_LUNCH, DayPattern.SUN_DINNER)
        else -> listOf(DayPattern.WEEKDAY_1, DayPattern.WEEKDAY_2)
    }

    fun defaultCourses(): List<CourseProgress> = listOf(
        CourseProgress(
            id = "course_algebra",
            title = "시발점 대수",
            subject = SubjectTag.MATH,
            unitLabel = "강",
            completedUnits = 0,
            totalUnits = 30,
            targetDateIso = "2027-01-15",
            note = "12월~1월 15일 대수 완강 목표 · 70% 이해 완주"
        ),
        CourseProgress(
            id = "course_calc1",
            title = "시발점 미적분Ⅰ",
            subject = SubjectTag.MATH,
            unitLabel = "강",
            completedUnits = 0,
            totalUnits = 30,
            targetDateIso = "2027-02-10",
            note = "시발점 3과목 완강 2번째 과목"
        ),
        CourseProgress(
            id = "course_elective",
            title = "시발점 선택과목",
            subject = SubjectTag.MATH,
            unitLabel = "강",
            completedUnits = 0,
            totalUnits = 30,
            targetDateIso = "2027-02-28",
            note = "2월 28일 시발점 3과목 최종 완강"
        ),
        CourseProgress(
            id = "course_korean",
            title = "국어 기출 지문 분석",
            subject = SubjectTag.KOREAN,
            unitLabel = "지문",
            completedUnits = 0,
            totalUnits = 60,
            targetDateIso = "2027-02-28",
            note = "매일 1~1.5h 독서·문학 감 유지"
        ),
        CourseProgress(
            id = "course_english",
            title = "영어 영단어 · 구문 독해",
            subject = SubjectTag.ENGLISH,
            unitLabel = "Day",
            completedUnits = 6,
            totalUnits = 30,
            targetDateIso = "2027-02-28",
            note = "워드마스터 고등 Basic 30 DAY · 1,200단어 (매일 1.5~2h)"
        )
    )

    fun formatMinutesOfDay(minOfDay: Int): String {
        val clamped = minOfDay.coerceIn(0, 24 * 60)
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun formatDurationKorean(minutes: Int): String {
        if (minutes <= 0) return "0분"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}시간 ${m}분"
            h > 0 -> "${h}시간"
            else -> "${m}분"
        }
    }

    fun formatSecondsKorean(seconds: Long): String {
        val totalMin = (seconds / 60L).toInt()
        return formatDurationKorean(totalMin)
    }

    fun formatStopwatch(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return "%02d:%02d:%02d".format(h, m, s)
    }

    fun dDayText(today: LocalDate, targetDateIso: String): String {
        return try {
            val target = LocalDate.parse(targetDateIso)
            val diff = ChronoUnit.DAYS.between(today, target)
            when {
                diff > 0 -> "D-$diff"
                diff == 0L -> "D-DAY"
                else -> "D+${-diff}"
            }
        } catch (_: Exception) {
            "-"
        }
    }

    fun recommendedDailyPace(today: LocalDate, course: CourseProgress): String {
        val remaining = (course.totalUnits - course.completedUnits).coerceAtLeast(0)
        if (remaining == 0) return "완강 완료!"
        return try {
            val target = LocalDate.parse(course.targetDateIso)
            val daysLeft = ChronoUnit.DAYS.between(today, target).coerceAtLeast(1)
            val pace = remaining.toDouble() / daysLeft.toDouble()
            val rounded = ceil(pace * 10.0) / 10.0
            if (rounded == rounded.toLong().toDouble()) {
                "하루 ${rounded.toLong()}${course.unitLabel}"
            } else {
                "하루 %.1f%s".format(rounded, course.unitLabel)
            }
        } catch (_: Exception) {
            "목표일 설정 필요"
        }
    }
}
