package com.studyroutine.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Serializable
data class VocaWord(
    val id: String,
    val day: Int,
    val en: String,
    val ko: String,
    val isCustom: Boolean = false
)

@Serializable
data class VocaWrongEntry(
    val id: String,
    val day: Int,
    val en: String,
    val ko: String,
    val isCustom: Boolean = false
)

@Serializable
data class VocaExamRecord(
    val id: String,
    val date: String,
    val dateKey: String,
    val title: String,
    val type: String,
    val score: Int,
    val correct: Int,
    val total: Int,
    val duration: String,
    val durationSec: Long = 0L,
    val days: List<Int> = emptyList(),
    val isRetry: Boolean = false,
    val wrongs: List<VocaWrongEntry> = emptyList()
)

@Serializable
data class VocaState(
    val starredWordIds: Set<String> = emptySet(),
    val customWords: List<VocaWord> = emptyList(),
    val examHistory: List<VocaExamRecord> = defaultSeededHistory(),
    val syncedPassedDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6),
    val lastStudyAwardDateIso: String? = null
) {
    companion object {
        /**
         * Pre-seeded from the user's actual 보카마스터 screenshots (newest first).
         */
        fun defaultSeededHistory(): List<VocaExamRecord> = listOf(
            VocaExamRecord(
                id = "h_seed_7",
                date = "2026.12.23 17:00",
                dateKey = "2026-12-23",
                title = "DAY 6",
                type = "객관식",
                score = 100,
                correct = 40,
                total = 40,
                duration = "02:57",
                durationSec = 177L,
                days = listOf(6),
                isRetry = false
            ),
            VocaExamRecord(
                id = "h_seed_6",
                date = "2026.12.21 15:21",
                dateKey = "2026-12-21",
                title = "오답 재시험",
                type = "객관식",
                score = 100,
                correct = 1,
                total = 1,
                duration = "00:02",
                durationSec = 2L,
                days = emptyList(),
                isRetry = true
            ),
            VocaExamRecord(
                id = "h_seed_5",
                date = "2026.12.21 15:21",
                dateKey = "2026-12-21",
                title = "DAY 6",
                type = "객관식",
                score = 98,
                correct = 39,
                total = 40,
                duration = "02:59",
                durationSec = 179L,
                days = listOf(6),
                isRetry = false
            ),
            VocaExamRecord(
                id = "h_seed_4",
                date = "2026.12.21 15:03",
                dateKey = "2026-12-21",
                title = "DAY 1~5",
                type = "객관식",
                score = 100,
                correct = 200,
                total = 200,
                duration = "18:04",
                durationSec = 1084L,
                days = listOf(1, 2, 3, 4, 5),
                isRetry = false
            ),
            VocaExamRecord(
                id = "h_seed_3",
                date = "2026.12.20 18:21",
                dateKey = "2026-12-20",
                title = "오답 재시험",
                type = "객관식",
                score = 100,
                correct = 1,
                total = 1,
                duration = "00:03",
                durationSec = 3L,
                days = emptyList(),
                isRetry = true
            ),
            VocaExamRecord(
                id = "h_seed_2",
                date = "2026.12.20 18:20",
                dateKey = "2026-12-20",
                title = "DAY 1~5",
                type = "객관식",
                score = 100,
                correct = 199,
                total = 200,
                duration = "13:12",
                durationSec = 792L,
                days = listOf(1, 2, 3, 4, 5),
                isRetry = false
            ),
            VocaExamRecord(
                id = "h_seed_1",
                date = "2026.12.19 15:42",
                dateKey = "2026-12-19",
                title = "120단어 시험",
                type = "종합",
                score = 100,
                correct = 120,
                total = 120,
                duration = "08:39",
                durationSec = 519L,
                days = emptyList(),
                isRetry = false
            )
        )
    }
}

data class VocaDayReviewStatus(
    val day: Int,
    val stage: Int,
    val intervalDays: Int,
    val lastDateIso: String,
    val lastPassDateIso: String?,
    val nextDateIso: String,
    val lastScore: Int,
    val passed: Boolean,
    val overdueDays: Int
)

object VocaReviewEngine {
    val REVIEW_INTERVALS = listOf(1, 3, 7, 14, 30)
    const val PASS_SCORE = 85

    fun parseVocabText(raw: String): List<VocaWord> {
        val result = mutableListOf<VocaWord>()
        var curDay = 1
        var idxInDay = 0
        raw.lineSequence().forEach { line ->
            val t = line.trim()
            if (t.isEmpty()) return@forEach
            if (t.startsWith("#")) {
                curDay = t.removePrefix("#").trim().toIntOrNull() ?: 1
                idxInDay = 0
            } else {
                val bar = t.indexOf('|')
                if (bar > 0) {
                    idxInDay++
                    val en = t.substring(0, bar).trim()
                    val ko = t.substring(bar + 1).trim()
                    result.add(VocaWord(id = "d${curDay}_$idxInDay", day = curDay, en = en, ko = ko))
                }
            }
        }
        return result
    }

    fun loadBaseWords(context: Context): List<VocaWord> {
        return runCatching {
            val raw = context.assets.open("vocab_data.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseVocabText(raw)
        }.getOrDefault(emptyList())
    }

    private fun extractDateKey(rec: VocaExamRecord): String {
        if (rec.dateKey.length == 10 && rec.dateKey[4] == '-' && rec.dateKey[7] == '-') {
            return rec.dateKey
        }
        if (rec.date.length >= 10) {
            val candidate = rec.date.substring(0, 10).replace('.', '-')
            if (candidate[4] == '-' && candidate[7] == '-') return candidate
        }
        return LocalDate.now().toString()
    }

    /**
     * Exact Kotlin port of 보카마스터's computeReviewMap() forgetting-curve algorithm.
     * Passing score >= 85% advances intervals: 1 -> 3 -> 7 -> 14 -> 30 days.
     * Failing score < 85% resets interval to 1 day.
     */
    fun computeReviewList(
        history: List<VocaExamRecord>,
        today: LocalDate = LocalDate.now()
    ): List<VocaDayReviewStatus> {
        val map = mutableMapOf<Int, VocaDayReviewStatus>()
        val chronological = history.reversed()

        for (rec in chronological) {
            if (rec.isRetry) continue
            val days = rec.days.filter { it in 1..30 }
            if (days.isEmpty()) continue

            val dKey = extractDateKey(rec)
            val recDate = runCatching { LocalDate.parse(dKey) }.getOrDefault(today)
            val passed = rec.score >= PASS_SCORE

            for (day in days) {
                val prev = map[day]
                val stage: Int
                var lastPassDateIso = prev?.lastPassDateIso

                if (passed) {
                    stage = when {
                        prev == null || !prev.passed -> 0
                        dKey > (prev.lastPassDateIso ?: "") -> (prev.stage + 1).coerceAtMost(REVIEW_INTERVALS.lastIndex)
                        else -> prev.stage
                    }
                    lastPassDateIso = dKey
                } else {
                    stage = 0
                }

                val interval = REVIEW_INTERVALS[stage]
                val nextDate = recDate.plusDays(interval.toLong())
                val overdueDays = ChronoUnit.DAYS.between(nextDate, today).toInt()

                map[day] = VocaDayReviewStatus(
                    day = day,
                    stage = stage,
                    intervalDays = interval,
                    lastDateIso = dKey,
                    lastPassDateIso = lastPassDateIso,
                    nextDateIso = nextDate.toString(),
                    lastScore = rec.score,
                    passed = passed,
                    overdueDays = overdueDays
                )
            }
        }

        return map.values.sortedWith(
            compareByDescending<VocaDayReviewStatus> { it.overdueDays }.thenBy { it.day }
        )
    }

    fun dueDays(
        history: List<VocaExamRecord>,
        today: LocalDate = LocalDate.now()
    ): List<VocaDayReviewStatus> = computeReviewList(history, today).filter { it.overdueDays >= 0 }

    fun formatDaySetLabel(days: Set<Int>, includeCustom: Boolean): String {
        if (days.isEmpty() && !includeCustom) return "선택 없음"
        val nums = days.sorted()
        if (nums.size == 30 && !includeCustom) return "전체 (DAY 1~30)"
        if (nums.size == 1 && !includeCustom) return "DAY ${nums[0]}"
        if (nums.isEmpty() && includeCustom) return "내 단어장"
        val parts = mutableListOf<String>()
        if (nums.isNotEmpty()) {
            val isContiguous = nums.last() - nums.first() + 1 == nums.size
            parts.add(
                if (isContiguous && nums.size > 1) {
                    "DAY ${nums.first()}~${nums.last()}"
                } else {
                    "DAY ${nums.take(3).joinToString(",")}${if (nums.size > 3) " 외 ${nums.size - 3}" else ""}"
                }
            )
        }
        if (includeCustom) parts.add("내 단어장")
        return parts.joinToString(" + ")
    }

    fun formatMmSs(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        return "%02d:%02d".format(safe / 60L, safe % 60L)
    }
}
