package com.studyroutine.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studyroutine.app.data.ActiveTimerState
import com.studyroutine.app.data.AlarmSettings
import com.studyroutine.app.data.AppState
import com.studyroutine.app.data.BlankNoteImageStore
import com.studyroutine.app.data.BlankNotePhoto
import com.studyroutine.app.data.BlankReviewHole
import com.studyroutine.app.data.BlockKind
import com.studyroutine.app.data.BlockProgress
import com.studyroutine.app.data.CourseProgress
import com.studyroutine.app.data.DailyRecord
import com.studyroutine.app.data.DayPattern
import com.studyroutine.app.data.MathRoutineState
import com.studyroutine.app.data.ProgressLogEntry
import com.studyroutine.app.data.ScheduleBlock
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.data.StarredItem
import com.studyroutine.app.data.StudyRepository
import com.studyroutine.app.data.SubjectTag
import com.studyroutine.app.data.TimerSource
import com.studyroutine.app.data.VocaExamRecord
import com.studyroutine.app.data.VocaReviewEngine
import com.studyroutine.app.data.VocaState
import com.studyroutine.app.data.VocaWord
import com.studyroutine.app.data.VocaWrongEntry
import com.studyroutine.app.notification.StudyAlarmScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class StudyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudyRepository(application)

    val baseVocaWords: List<VocaWord> = VocaReviewEngine.loadBaseWords(application)

    private val _state = MutableStateFlow(repository.load())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _nowTime = MutableStateFlow(LocalTime.now())
    val nowTime: StateFlow<LocalTime> = _nowTime.asStateFlow()

    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                _nowTime.value = LocalTime.now()
                _nowEpochMs.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
        // Safe migration: ensure course_english reflects at least the synced passed DAYs (e.g. DAY 1~6)
        val syncedCount = _state.value.vocaState.syncedPassedDays.size
        if (syncedCount > 0) {
            val eng = _state.value.courses.firstOrNull { it.id == "course_english" }
            if (eng != null && eng.completedUnits < syncedCount) {
                updateState { current ->
                    current.copy(
                        courses = current.courses.map { c ->
                            if (c.id == "course_english") {
                                c.copy(completedUnits = syncedCount.coerceAtMost(c.totalUnits))
                            } else c
                        }
                    )
                }
            }
        }
        rescheduleTodayAlarms(_state.value)
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun moveDateBy(days: Long) {
        _selectedDate.value = _selectedDate.value.plusDays(days)
    }

    fun recordFor(date: LocalDate, current: AppState = _state.value): DailyRecord {
        val key = date.toString()
        return current.dailyRecords[key] ?: DailyRecord(
            dateIso = key,
            pattern = SchedulePresets.defaultPatternFor(date)
        )
    }

    private fun updateState(transform: (AppState) -> AppState) {
        val next = transform(_state.value)
        _state.value = next
        repository.save(next)
    }

    private fun updateDailyRecord(date: LocalDate, transform: (DailyRecord) -> DailyRecord) {
        val key = date.toString()
        updateState { current ->
            val existing = recordFor(date, current)
            val updated = transform(existing)
            current.copy(dailyRecords = current.dailyRecords + (key to updated))
        }
    }

    fun selectPattern(date: LocalDate, pattern: DayPattern) {
        updateDailyRecord(date) { it.copy(pattern = pattern) }
        if (date == LocalDate.now()) {
            rescheduleTodayAlarms(_state.value)
        }
    }

    fun toggleBlockCompleted(date: LocalDate, block: ScheduleBlock) {
        // Stop timer first if this block is currently running
        val active = _state.value.activeTimer
        if (active != null && active.dateIso == date.toString() && active.blockId == block.id) {
            stopActiveTimer()
        }
        updateDailyRecord(date) { record ->
            val existing = record.blockProgress[block.id] ?: BlockProgress()
            val willComplete = !existing.completed
            val plannedSec = block.durationMinutes * 60L
            val nextSec = when {
                willComplete && existing.actualSeconds == 0L -> plannedSec
                !willComplete && existing.actualSeconds == plannedSec -> 0L
                else -> existing.actualSeconds
            }
            val updated = existing.copy(completed = willComplete, actualSeconds = nextSec)
            record.copy(blockProgress = record.blockProgress + (block.id to updated))
        }
    }

    fun startOrStopBlockTimer(
        date: LocalDate,
        blockId: String,
        source: TimerSource = TimerSource.TIMELINE,
        countdownTargetSec: Long? = null
    ) {
        val dateIso = date.toString()
        val currentActive = _state.value.activeTimer
        if (currentActive != null &&
            currentActive.dateIso == dateIso &&
            currentActive.blockId == blockId &&
            currentActive.source == source
        ) {
            stopActiveTimer()
            return
        }
        // Flush previous timer if running so zero seconds are lost or double-counted
        if (currentActive != null) {
            stopActiveTimer()
        }
        val existingSec = recordFor(date).blockProgress[blockId]?.actualSeconds ?: 0L
        val now = System.currentTimeMillis()
        _nowEpochMs.value = now
        updateState {
            it.copy(
                activeTimer = ActiveTimerState(
                    dateIso = dateIso,
                    blockId = blockId,
                    startedAtEpochMs = now,
                    accumulatedBeforeStartSec = existingSec,
                    source = source,
                    countdownTargetSec = countdownTargetSec,
                    sessionBaseSec = 0L
                )
            )
        }
    }

    fun startOrStopMathStepTimer(date: LocalDate, source: TimerSource, targetSec: Long) {
        val pattern = recordFor(date).pattern
        val blocks = SchedulePresets.blocksFor(pattern).filter { it.kind == BlockKind.STUDY }
        val targetBlock = when (source) {
            TimerSource.MATH_STEP1_SCAN -> blocks.firstOrNull { it.isCore } ?: blocks.firstOrNull { it.subject == SubjectTag.MATH }
            TimerSource.MATH_STEP3_BLANK -> blocks.firstOrNull { it.isMathReview } ?: blocks.firstOrNull { it.subject == SubjectTag.MATH }
            else -> blocks.firstOrNull { it.subject == SubjectTag.MATH }
        } ?: blocks.firstOrNull() ?: return

        startOrStopBlockTimer(
            date = date,
            blockId = targetBlock.id,
            source = source,
            countdownTargetSec = targetSec
        )
    }

    fun remainingCountdownSecondsFor(source: TimerSource, defaultSec: Long, nowMs: Long): Long {
        val active = _state.value.activeTimer ?: return defaultSec
        if (active.source != source) return defaultSec
        val target = active.countdownTargetSec ?: defaultSec
        val sessionElapsed = active.sessionBaseSec + ((nowMs - active.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
        return (target - sessionElapsed).coerceAtLeast(0L)
    }

    fun isTimerRunningForSource(source: TimerSource): Boolean {
        return _state.value.activeTimer?.source == source
    }

    fun stopActiveTimer() {
        val active = _state.value.activeTimer ?: return
        val elapsedSec = ((System.currentTimeMillis() - active.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
        val totalSec = active.accumulatedBeforeStartSec + elapsedSec
        updateState { current ->
            val record = current.dailyRecords[active.dateIso] ?: DailyRecord(
                dateIso = active.dateIso,
                pattern = SchedulePresets.defaultPatternFor(LocalDate.parse(active.dateIso))
            )
            val prev = record.blockProgress[active.blockId] ?: BlockProgress()
            val updatedProgress = prev.copy(actualSeconds = totalSec)
            val updatedRecord = record.copy(blockProgress = record.blockProgress + (active.blockId to updatedProgress))
            current.copy(
                dailyRecords = current.dailyRecords + (active.dateIso to updatedRecord),
                activeTimer = null
            )
        }
    }

    fun currentElapsedSecondsFor(dateIso: String, blockId: String, nowMs: Long): Long? {
        val active = _state.value.activeTimer ?: return null
        if (active.dateIso != dateIso || active.blockId != blockId) return null
        return active.accumulatedBeforeStartSec + ((nowMs - active.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
    }

    fun activeBlockTitle(): String {
        val active = _state.value.activeTimer ?: return ""
        val record = _state.value.dailyRecords[active.dateIso]
        val pattern = record?.pattern ?: runCatching {
            SchedulePresets.defaultPatternFor(LocalDate.parse(active.dateIso))
        }.getOrDefault(DayPattern.WEEKDAY_1)
        val block = SchedulePresets.blocksFor(pattern).firstOrNull { it.id == active.blockId }
        return block?.title ?: "공부 타이머 진행 중"
    }

    fun adjustBlockMinutes(date: LocalDate, blockId: String, deltaMinutes: Int) {
        updateDailyRecord(date) { record ->
            val prev = record.blockProgress[blockId] ?: BlockProgress()
            val nextSec = (prev.actualSeconds + deltaMinutes * 60L).coerceAtLeast(0L)
            record.copy(blockProgress = record.blockProgress + (blockId to prev.copy(actualSeconds = nextSec)))
        }
    }

    fun updateBlockDetail(date: LocalDate, blockId: String, minutes: Int, memo: String, completed: Boolean) {
        updateDailyRecord(date) { record ->
            val nextSec = (minutes.coerceAtLeast(0) * 60L)
            val updated = BlockProgress(completed = completed, actualSeconds = nextSec, memo = memo.trim())
            record.copy(blockProgress = record.blockProgress + (blockId to updated))
        }
    }

    fun totalStudySeconds(date: LocalDate, nowMs: Long = _nowEpochMs.value): Long {
        val current = _state.value
        val record = recordFor(date, current)
        val dateIso = date.toString()
        val blocks = SchedulePresets.blocksFor(record.pattern).filter { it.kind == BlockKind.STUDY }
        var total = 0L
        for (block in blocks) {
            val running = current.activeTimer?.takeIf { it.dateIso == dateIso && it.blockId == block.id }
            total += if (running != null) {
                running.accumulatedBeforeStartSec + ((nowMs - running.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
            } else {
                record.blockProgress[block.id]?.actualSeconds ?: 0L
            }
        }
        return total
    }

    fun studySecondsBySubject(date: LocalDate, nowMs: Long = _nowEpochMs.value): Map<SubjectTag, Long> {
        val current = _state.value
        val record = recordFor(date, current)
        val dateIso = date.toString()
        val blocks = SchedulePresets.blocksFor(record.pattern).filter { it.kind == BlockKind.STUDY }
        val result = mutableMapOf<SubjectTag, Long>()
        for (block in blocks) {
            val running = current.activeTimer?.takeIf { it.dateIso == dateIso && it.blockId == block.id }
            val sec = if (running != null) {
                running.accumulatedBeforeStartSec + ((nowMs - running.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
            } else {
                record.blockProgress[block.id]?.actualSeconds ?: 0L
            }
            if (block.subject == SubjectTag.MIXED_KOR_ENG) {
                val korSec = (sec * 0.6).toLong()
                val engSec = sec - korSec
                result[SubjectTag.KOREAN] = (result[SubjectTag.KOREAN] ?: 0L) + korSec
                result[SubjectTag.ENGLISH] = (result[SubjectTag.ENGLISH] ?: 0L) + engSec
            } else {
                result[block.subject] = (result[block.subject] ?: 0L) + sec
            }
        }
        return result
    }

    fun toggleMorning3MinCheck(date: LocalDate) {
        updateDailyRecord(date) { it.copy(morning3MinChecked = !it.morning3MinChecked) }
    }

    fun addBlankHole(topic: String, detail: String) {
        if (topic.isBlank()) return
        val newHole = BlankReviewHole(
            createdDateIso = _selectedDate.value.toString(),
            topic = topic.trim(),
            detail = detail.trim()
        )
        updateState { it.copy(blankHoles = listOf(newHole) + it.blankHoles) }
        rescheduleTodayAlarms(_state.value)
    }

    fun toggleHoleRechecked(holeId: String) {
        val todayIso = LocalDate.now().toString()
        updateState { current ->
            val updated = current.blankHoles.map { hole ->
                if (hole.id == holeId) {
                    hole.copy(recheckedDateIso = if (hole.recheckedDateIso == null) todayIso else null)
                } else hole
            }
            current.copy(blankHoles = updated)
        }
        rescheduleTodayAlarms(_state.value)
    }

    fun deleteBlankHole(holeId: String) {
        updateState { it.copy(blankHoles = it.blankHoles.filterNot { h -> h.id == holeId }) }
        rescheduleTodayAlarms(_state.value)
    }

    fun updateMathRoutine(date: LocalDate, transform: (MathRoutineState) -> MathRoutineState) {
        updateDailyRecord(date) { it.copy(mathRoutine = transform(it.mathRoutine)) }
    }

    fun addStarredItem(courseName: String, category: String, reference: String, note: String) {
        if (reference.isBlank()) return
        val item = StarredItem(
            createdDateIso = _selectedDate.value.toString(),
            courseName = courseName.trim().ifEmpty { "시발점" },
            category = category.trim().ifEmpty { "STEP UP" },
            reference = reference.trim(),
            note = note.trim()
        )
        updateState { it.copy(starredItems = listOf(item) + it.starredItems) }
    }

    fun incrementStarredReview(id: String) {
        updateState { current ->
            current.copy(
                starredItems = current.starredItems.map { item ->
                    if (item.id == id) item.copy(reviewCount = item.reviewCount + 1) else item
                }
            )
        }
    }

    fun toggleStarredMastered(id: String) {
        updateState { current ->
            current.copy(
                starredItems = current.starredItems.map { item ->
                    if (item.id == id) item.copy(mastered = !item.mastered) else item
                }
            )
        }
    }

    fun deleteStarredItem(id: String) {
        updateState { it.copy(starredItems = it.starredItems.filterNot { s -> s.id == id }) }
    }

    fun quickIncrementCourse(courseId: String, delta: Int = 1) {
        val target = _state.value.courses.firstOrNull { it.id == courseId } ?: return
        val nextCompleted = (target.completedUnits + delta).coerceIn(0, target.totalUnits)
        val actualDelta = nextCompleted - target.completedUnits
        if (actualDelta == 0) return
        logCourseProgress(
            courseId = courseId,
            deltaUnits = actualDelta,
            rangeText = "${nextCompleted}${target.unitLabel} 완료",
            understandingPct = 70,
            memo = "빠른 체크"
        )
    }

    fun logCourseProgress(
        courseId: String,
        deltaUnits: Int,
        rangeText: String,
        understandingPct: Int,
        memo: String
    ) {
        updateState { current ->
            val target = current.courses.firstOrNull { it.id == courseId } ?: return@updateState current
            val nextCompleted = (target.completedUnits + deltaUnits).coerceIn(0, target.totalUnits)
            val updatedCourses = current.courses.map {
                if (it.id == courseId) it.copy(completedUnits = nextCompleted) else it
            }
            val entry = ProgressLogEntry(
                dateIso = _selectedDate.value.toString(),
                courseId = courseId,
                courseTitle = target.title,
                deltaUnits = deltaUnits,
                rangeText = rangeText.trim().ifEmpty { "${nextCompleted}${target.unitLabel}" },
                understandingPct = understandingPct.coerceIn(0, 100),
                memo = memo.trim()
            )
            current.copy(
                courses = updatedCourses,
                progressLogs = listOf(entry) + current.progressLogs
            )
        }
    }

    fun saveCourse(
        existingId: String?,
        title: String,
        subject: SubjectTag,
        unitLabel: String,
        completedUnits: Int,
        totalUnits: Int,
        targetDateIso: String,
        note: String
    ) {
        if (title.isBlank()) return
        val safeTotal = totalUnits.coerceAtLeast(1)
        val safeCompleted = completedUnits.coerceIn(0, safeTotal)
        updateState { current ->
            if (existingId == null) {
                val newCourse = CourseProgress(
                    id = UUID.randomUUID().toString(),
                    title = title.trim(),
                    subject = subject,
                    unitLabel = unitLabel.trim().ifEmpty { "강" },
                    completedUnits = safeCompleted,
                    totalUnits = safeTotal,
                    targetDateIso = targetDateIso.trim().ifEmpty { "2027-02-28" },
                    note = note.trim()
                )
                current.copy(courses = current.courses + newCourse)
            } else {
                current.copy(
                    courses = current.courses.map { c ->
                        if (c.id == existingId) c.copy(
                            title = title.trim(),
                            subject = subject,
                            unitLabel = unitLabel.trim().ifEmpty { "강" },
                            completedUnits = safeCompleted,
                            totalUnits = safeTotal,
                            targetDateIso = targetDateIso.trim().ifEmpty { "2027-02-28" },
                            note = note.trim()
                        ) else c
                    }
                )
            }
        }
    }

    fun deleteCourse(id: String) {
        updateState { current ->
            current.copy(courses = current.courses.filterNot { it.id == id })
        }
    }

    fun updateAlarmSettings(transform: (AlarmSettings) -> AlarmSettings) {
        updateState { it.copy(alarmSettings = transform(it.alarmSettings)) }
        rescheduleTodayAlarms(_state.value)
    }

    fun rescheduleTodayAlarms(currentState: AppState = _state.value) {
        val today = LocalDate.now()
        val pattern = currentState.dailyRecords[today.toString()]?.pattern
            ?: SchedulePresets.defaultPatternFor(today)
        val pendingHoles = currentState.blankHoles.count { it.recheckedDateIso == null }
        val dueVocaDays = VocaReviewEngine.dueDays(currentState.vocaState.examHistory, today).map { it.day }
        StudyAlarmScheduler.rescheduleForDate(
            context = getApplication(),
            date = today,
            pattern = pattern,
            settings = currentState.alarmSettings,
            pendingHoleCount = pendingHoles,
            dueVocaDays = dueVocaDays
        )
    }

    // ---- Native 보카마스터 Module Actions ----

    fun allVocaWords(current: AppState = _state.value): List<VocaWord> =
        baseVocaWords + current.vocaState.customWords

    fun toggleVocaStar(wordId: String) {
        updateState { current ->
            val nextStars = if (wordId in current.vocaState.starredWordIds) {
                current.vocaState.starredWordIds - wordId
            } else {
                current.vocaState.starredWordIds + wordId
            }
            current.copy(vocaState = current.vocaState.copy(starredWordIds = nextStars))
        }
    }

    fun addVocaStars(wordIds: Collection<String>) {
        if (wordIds.isEmpty()) return
        updateState { current ->
            current.copy(
                vocaState = current.vocaState.copy(
                    starredWordIds = current.vocaState.starredWordIds + wordIds
                )
            )
        }
    }

    fun addCustomVocaWords(bulkText: String): Int {
        val added = mutableListOf<VocaWord>()
        val now = System.currentTimeMillis()
        bulkText.lineSequence().forEachIndexed { idx, line ->
            val t = line.trim()
            if (t.isEmpty()) return@forEachIndexed
            val parts = if (t.contains("/")) t.split("/") else t.split("\t")
            if (parts.size >= 2) {
                val en = parts[0].trim()
                val ko = parts.drop(1).joinToString("/").trim()
                if (en.isNotEmpty() && ko.isNotEmpty()) {
                    added.add(
                        VocaWord(
                            id = "c_${now}_$idx",
                            day = 0,
                            en = en,
                            ko = ko,
                            isCustom = true
                        )
                    )
                }
            }
        }
        if (added.isNotEmpty()) {
            updateState { current ->
                current.copy(
                    vocaState = current.vocaState.copy(
                        customWords = current.vocaState.customWords + added
                    )
                )
            }
        }
        return added.size
    }

    private fun addEnglishStudySecondsIfTimerIdle(date: LocalDate, elapsedSec: Long): Long {
        if (elapsedSec <= 0L) return 0L
        val dateIso = date.toString()
        val pattern = recordFor(date).pattern
        val studyBlocks = SchedulePresets.blocksFor(pattern).filter { it.kind == BlockKind.STUDY }
        val engBlock = studyBlocks.firstOrNull { it.subject == SubjectTag.ENGLISH }
            ?: studyBlocks.firstOrNull { it.subject == SubjectTag.MIXED_KOR_ENG }
            ?: studyBlocks.firstOrNull()
            ?: return 0L

        // Prevent double counting if the user is already running a timer on the English block
        val active = _state.value.activeTimer
        if (active != null && active.dateIso == dateIso && active.blockId == engBlock.id) {
            return 0L
        }

        updateDailyRecord(date) { record ->
            val prev = record.blockProgress[engBlock.id] ?: BlockProgress()
            val updated = prev.copy(actualSeconds = prev.actualSeconds + elapsedSec)
            record.copy(blockProgress = record.blockProgress + (engBlock.id to updated))
        }
        return elapsedSec
    }

    fun completeVocaFlashcardSession(
        days: Set<Int>,
        includeCustom: Boolean,
        totalCount: Int,
        knownCount: Int,
        elapsedSec: Long
    ): String {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val addedSec = addEnglishStudySecondsIfTimerIdle(today, elapsedSec)
        val label = VocaReviewEngine.formatDaySetLabel(days, includeCustom)
        var awardedDay = false

        updateState { current ->
            val shouldAward = current.vocaState.lastStudyAwardDateIso != todayIso
            val nextVoca = if (shouldAward) {
                current.vocaState.copy(lastStudyAwardDateIso = todayIso)
            } else {
                current.vocaState
            }
            val nextCourses = if (shouldAward) {
                awardedDay = true
                current.courses.map { c ->
                    if (c.id == "course_english") {
                        c.copy(completedUnits = (c.completedUnits + 1).coerceAtMost(c.totalUnits))
                    } else c
                }
            } else current.courses

            val nextLogs = if (shouldAward) {
                val entry = ProgressLogEntry(
                    dateIso = todayIso,
                    courseId = "course_english",
                    courseTitle = "영어 영단어 · 구문 독해",
                    deltaUnits = 1,
                    rangeText = "보카마스터 회독 ($label)",
                    understandingPct = if (totalCount > 0) ((knownCount * 100) / totalCount) else 70,
                    memo = "$totalCount 단어 중 $knownCount 개 암기 완료"
                )
                listOf(entry) + current.progressLogs
            } else current.progressLogs

            current.copy(vocaState = nextVoca, courses = nextCourses, progressLogs = nextLogs)
        }

        val timePart = if (addedSec > 0L) "순공 +${SchedulePresets.formatSecondsKorean(addedSec)}" else "진행 중 타이머에 포함"
        val dayPart = if (awardedDay) " · 영어 진도 +1 Day" else ""
        return "$timePart$dayPart 반영됨"
    }

    fun completeVocaExam(
        title: String,
        type: String,
        days: List<Int>,
        isRetry: Boolean,
        correct: Int,
        total: Int,
        elapsedSec: Long,
        wrongs: List<VocaWrongEntry>
    ): Pair<VocaExamRecord, String> {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val todayIso = today.toString()
        val score = if (total > 0) kotlin.math.round((correct.toDouble() / total.toDouble()) * 100.0).toInt() else 0
        val record = VocaExamRecord(
            id = "h_${System.currentTimeMillis()}",
            date = now.format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")),
            dateKey = todayIso,
            title = title,
            type = type,
            score = score,
            correct = correct,
            total = total,
            duration = VocaReviewEngine.formatMmSs(elapsedSec),
            durationSec = elapsedSec,
            days = days.distinct().sorted(),
            isRetry = isRetry,
            wrongs = wrongs
        )

        val addedSec = addEnglishStudySecondsIfTimerIdle(today, elapsedSec)
        var addedUnits = 0

        updateState { current ->
            val passed = !isRetry && score >= VocaReviewEngine.PASS_SCORE
            val newPassedDays = if (passed) {
                record.days.filter { it !in current.vocaState.syncedPassedDays }
            } else emptyList()

            val nextSynced = current.vocaState.syncedPassedDays + newPassedDays
            val awardReviewDay = passed && newPassedDays.isEmpty() && current.vocaState.lastStudyAwardDateIso != todayIso
            val nextAwardDate = if (awardReviewDay) todayIso else current.vocaState.lastStudyAwardDateIso
            addedUnits = if (newPassedDays.isNotEmpty()) newPassedDays.size else if (awardReviewDay) 1 else 0

            val nextCourses = if (addedUnits > 0) {
                current.courses.map { c ->
                    if (c.id == "course_english") {
                        c.copy(completedUnits = (c.completedUnits + addedUnits).coerceAtMost(c.totalUnits))
                    } else c
                }
            } else current.courses

            val nextLogs = if (addedUnits > 0) {
                val entry = ProgressLogEntry(
                    dateIso = todayIso,
                    courseId = "course_english",
                    courseTitle = "영어 영단어 · 구문 독해",
                    deltaUnits = addedUnits,
                    rangeText = "보카마스터 시험 ($title)",
                    understandingPct = score,
                    memo = "$correct/$total 정답 · ${record.duration}"
                )
                listOf(entry) + current.progressLogs
            } else current.progressLogs

            current.copy(
                vocaState = current.vocaState.copy(
                    examHistory = listOf(record) + current.vocaState.examHistory,
                    syncedPassedDays = nextSynced,
                    lastStudyAwardDateIso = nextAwardDate
                ),
                courses = nextCourses,
                progressLogs = nextLogs
            )
        }

        rescheduleTodayAlarms(_state.value)

        val timePart = if (addedSec > 0L) "순공 +${SchedulePresets.formatSecondsKorean(addedSec)}" else "진행 중 타이머에 포함"
        val dayPart = if (addedUnits > 0) " · 영어 진도 +$addedUnits Day" else ""
        return record to "$timePart$dayPart 반영됨"
    }

    fun exportBackupJson(): String {
        val nowLabel = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        updateState { it.copy(lastBackupAtIso = nowLabel) }
        return StudyRepository.exportJson(_state.value)
    }

    fun importBackupJson(raw: String): Result<Unit> {
        return StudyRepository.importJson(raw).map { imported ->
            _state.value = imported
            repository.save(imported)
            rescheduleTodayAlarms(imported)
        }
    }

    // ---- Math Blank-Paper Review Note Photos & ZIP Unified Backup ----

    fun addBlankNotePhotosFromUris(
        courseId: String,
        courseTitle: String,
        lectureNumber: Int,
        stageTag: String,
        memo: String,
        uris: List<Uri>,
        resolverContext: Context = getApplication()
    ): Result<Int> = runCatching {
        require(uris.isNotEmpty()) { "선택된 사진이 없습니다." }
        val now = LocalDateTime.now()
        val dateIso = now.toLocalDate().toString()
        val atLabel = now.format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm"))
        val safeLecture = lectureNumber.coerceAtLeast(1)
        val created = mutableListOf<BlankNotePhoto>()

        for (uri in uris) {
            val fileName = BlankNoteImageStore.importAndCompress(resolverContext, uri).getOrThrow()
            created.add(
                BlankNotePhoto(
                    courseId = courseId,
                    courseTitle = courseTitle,
                    lectureNumber = safeLecture,
                    stageTag = stageTag,
                    fileName = fileName,
                    memo = memo.trim(),
                    createdDateIso = dateIso,
                    createdAtLabel = atLabel
                )
            )
        }

        if (created.isNotEmpty()) {
            updateState { current ->
                current.copy(blankNotePhotos = created + current.blankNotePhotos)
            }
        }
        created.size
    }

    fun addBlankNotePhotoFromFile(
        courseId: String,
        courseTitle: String,
        lectureNumber: Int,
        stageTag: String,
        memo: String,
        sourceFile: File
    ): Result<Int> = runCatching {
        val fileName = BlankNoteImageStore.importFromFile(getApplication(), sourceFile).getOrThrow()
        val now = LocalDateTime.now()
        val entry = BlankNotePhoto(
            courseId = courseId,
            courseTitle = courseTitle,
            lectureNumber = lectureNumber.coerceAtLeast(1),
            stageTag = stageTag,
            fileName = fileName,
            memo = memo.trim(),
            createdDateIso = now.toLocalDate().toString(),
            createdAtLabel = now.format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm"))
        )
        updateState { current ->
            current.copy(blankNotePhotos = listOf(entry) + current.blankNotePhotos)
        }
        1
    }

    fun deleteBlankNotePhoto(photoId: String) {
        val target = _state.value.blankNotePhotos.firstOrNull { it.id == photoId } ?: return
        BlankNoteImageStore.deleteImage(getApplication(), target.fileName)
        updateState { current ->
            current.copy(blankNotePhotos = current.blankNotePhotos.filterNot { it.id == photoId })
        }
    }

    fun updateBlankNotePhotoMeta(photoId: String, lectureNumber: Int, stageTag: String, memo: String) {
        val safeLecture = lectureNumber.coerceAtLeast(1)
        updateState { current ->
            current.copy(
                blankNotePhotos = current.blankNotePhotos.map { p ->
                    if (p.id == photoId) p.copy(
                        lectureNumber = safeLecture,
                        stageTag = stageTag,
                        memo = memo.trim()
                    ) else p
                }
            )
        }
    }

    fun recentBlankNotePhotos(beforeOrOnDate: LocalDate, limit: Int = 6): List<BlankNotePhoto> {
        val cutoff = beforeOrOnDate.toString()
        val all = _state.value.blankNotePhotos
        val prior = all.filter { it.createdDateIso <= cutoff }
        return (if (prior.isNotEmpty()) prior else all).take(limit)
    }

    fun blankNoteStorageSummary(): Pair<Int, String> {
        val count = _state.value.blankNotePhotos.size
        val bytes = BlankNoteImageStore.totalStorageBytes(getApplication())
        return count to BlankNoteImageStore.formatStorageSize(bytes)
    }

    fun exportZipBackup(outputStream: OutputStream): Result<Int> = runCatching {
        val nowLabel = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        updateState { it.copy(lastBackupAtIso = nowLabel) }
        val notesDir = BlankNoteImageStore.notesDir(getApplication())
        StudyRepository.exportZipToStream(_state.value, notesDir, outputStream)
    }

    fun importZipBackup(inputStream: InputStream): Result<Int> {
        val notesDir = BlankNoteImageStore.notesDir(getApplication())
        return StudyRepository.importZipFromStream(inputStream, notesDir).map { (imported, photoCount) ->
            _state.value = imported
            repository.save(imported)
            rescheduleTodayAlarms(imported)
            photoCount
        }
    }

    fun streakDays(endingAt: LocalDate = LocalDate.now()): Int {
        var count = 0
        var cursor = endingAt
        while (count < 365) {
            val rec = recordFor(cursor)
            val studySec = totalStudySeconds(cursor)
            val targetSec = rec.pattern.studyTargetMin * 60L
            if (studySec >= targetSec && targetSec > 0L) {
                count++
                cursor = cursor.minusDays(1)
            } else if (cursor == endingAt) {
                // Today might still be in progress; check yesterday
                cursor = cursor.minusDays(1)
                val yRec = recordFor(cursor)
                val ySec = totalStudySeconds(cursor)
                if (ySec >= yRec.pattern.studyTargetMin * 60L) {
                    continue
                } else {
                    break
                }
            } else {
                break
            }
        }
        return count
    }
}
