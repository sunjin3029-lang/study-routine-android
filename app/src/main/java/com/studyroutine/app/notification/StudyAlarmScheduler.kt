package com.studyroutine.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.studyroutine.app.data.AlarmSettings
import com.studyroutine.app.data.BlockKind
import com.studyroutine.app.data.DayPattern
import com.studyroutine.app.data.SchedulePresets
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class ScheduledAlarmPreview(
    val minOfDay: Int,
    val timeLabel: String,
    val title: String,
    val body: String
)

object StudyAlarmScheduler {
    private const val BASE_REQUEST_CODE = 1000
    private const val MAX_REQUEST_CODES = 100

    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    fun getScheduledPreview(
        pattern: DayPattern,
        settings: AlarmSettings,
        pendingHoleCount: Int = 0,
        dueVocaDays: List<Int> = emptyList()
    ): List<ScheduledAlarmPreview> {
        if (!settings.enabled) return emptyList()
        val list = mutableListOf<ScheduledAlarmPreview>()
        val blocks = SchedulePresets.blocksFor(pattern)
        val vocaDueSuffix = if (settings.notifyVocaForgettingCurve && dueVocaDays.isNotEmpty()) {
            " · 망각곡선 복습: ${com.studyroutine.app.data.VocaReviewEngine.formatDaySetLabel(dueVocaDays.toSet(), false)}"
        } else ""
        var enrichedVocaOnce = false

        blocks.filter { it.kind == BlockKind.STUDY }.forEach { block ->
            val isEngBlock = block.subject == com.studyroutine.app.data.SubjectTag.ENGLISH ||
                block.subject == com.studyroutine.app.data.SubjectTag.MIXED_KOR_ENG
            val suffix = if (isEngBlock && !enrichedVocaOnce && vocaDueSuffix.isNotEmpty()) {
                enrichedVocaOnce = true
                vocaDueSuffix
            } else ""
            if (settings.leadMinutes > 0) {
                val triggerMin = (block.startMinOfDay - settings.leadMinutes).coerceAtLeast(0)
                list.add(
                    ScheduledAlarmPreview(
                        minOfDay = triggerMin,
                        timeLabel = SchedulePresets.formatMinutesOfDay(triggerMin),
                        title = "[${settings.leadMinutes}분 전] 곧 공부 시작 · ${block.subject.label}",
                        body = "${block.title} (${SchedulePresets.formatMinutesOfDay(block.startMinOfDay)} 시작)$suffix"
                    )
                )
            }
            if (settings.notifyExactStart) {
                list.add(
                    ScheduledAlarmPreview(
                        minOfDay = block.startMinOfDay,
                        timeLabel = SchedulePresets.formatMinutesOfDay(block.startMinOfDay),
                        title = "[지금 시작] ${block.title}",
                        body = "${block.subtitle}$suffix"
                    )
                )
            }
        }

        if (settings.notify3MinCheck) {
            val coreMathBlock = blocks.firstOrNull { it.isCore }
            if (coreMathBlock != null) {
                val triggerMin = (coreMathBlock.startMinOfDay - 3).coerceAtLeast(0)
                val holeText = if (pendingHoleCount > 0) {
                    "미확인 백지 구멍 ${pendingHoleCount}개를 빈 종이에 다시 써봤나요?"
                } else {
                    "어제 백지 복습에서 체크해 둔 구멍, 빈 종이에 다시 써봤나요?"
                }
                list.add(
                    ScheduledAlarmPreview(
                        minOfDay = triggerMin,
                        timeLabel = SchedulePresets.formatMinutesOfDay(triggerMin),
                        title = "시작 전 3분 체크",
                        body = holeText
                    )
                )
            }
        }

        if (settings.notifyReviewDefense) {
            val reviewBlock = blocks.firstOrNull { it.isMathReview }
            if (reviewBlock != null) {
                list.add(
                    ScheduledAlarmPreview(
                        minOfDay = reviewBlock.startMinOfDay,
                        timeLabel = SchedulePresets.formatMinutesOfDay(reviewBlock.startMinOfDay),
                        title = "복습 블록 절대 사수!",
                        body = "인강은 재료 넣기, 백지·재풀이가 실력 만들기. 눈으로만 복습하지 말고 손으로 풀어보세요."
                    )
                )
            }
        }

        if (settings.notifyBedtime) {
            val bedMin = (pattern.sleepMinOfDay - 10).coerceAtLeast(0)
            list.add(
                ScheduledAlarmPreview(
                    minOfDay = bedMin,
                    timeLabel = SchedulePresets.formatMinutesOfDay(bedMin),
                    title = "취침 준비 (${pattern.sleepTime} 취침)",
                    body = "${pattern.sleepDuration} 확보를 위해 오늘 공부를 마무리하고 내일 3분 체크할 구멍만 남겨두세요."
                )
            )
        }

        return list.sortedBy { it.minOfDay }
    }

    fun rescheduleForDate(
        context: Context,
        date: LocalDate,
        pattern: DayPattern,
        settings: AlarmSettings,
        pendingHoleCount: Int,
        dueVocaDays: List<Int> = emptyList()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAll(context, alarmManager)

        if (!settings.enabled) return

        val now = LocalDateTime.now()
        val zone = ZoneId.systemDefault()
        val previews = getScheduledPreview(pattern, settings, pendingHoleCount, dueVocaDays)

        previews.take(MAX_REQUEST_CODES).forEachIndexed { index, preview ->
            val requestCode = BASE_REQUEST_CODE + index
            val time = LocalTime.of((preview.minOfDay / 60).coerceIn(0, 23), preview.minOfDay % 60)
            val triggerDateTime = LocalDateTime.of(date, time)
            if (triggerDateTime.isAfter(now.plusSeconds(5))) {
                val triggerAtMillis = triggerDateTime.atZone(zone).toInstant().toEpochMilli()
                val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
                    putExtra(StudyAlarmReceiver.EXTRA_TITLE, preview.title)
                    putExtra(StudyAlarmReceiver.EXTRA_BODY, preview.body)
                    putExtra(StudyAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    if (canScheduleExact(context)) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                        )
                    }
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            }
        }
    }

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        for (i in 0 until MAX_REQUEST_CODES) {
            val requestCode = BASE_REQUEST_CODE + i
            val intent = Intent(context, StudyAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}
