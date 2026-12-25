package com.studyroutine.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.data.StudyRepository
import java.time.LocalDate

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val repo = StudyRepository(context)
            val state = repo.load()
            val today = LocalDate.now()
            val pattern = state.dailyRecords[today.toString()]?.pattern
                ?: SchedulePresets.defaultPatternFor(today)
            val pendingHoles = state.blankHoles.count { it.recheckedDateIso == null }
            val dueVocaDays = com.studyroutine.app.data.VocaReviewEngine
                .dueDays(state.vocaState.examHistory, today)
                .map { it.day }
            StudyAlarmScheduler.rescheduleForDate(
                context = context,
                date = today,
                pattern = pattern,
                settings = state.alarmSettings,
                pendingHoleCount = pendingHoles,
                dueVocaDays = dueVocaDays
            )
        }
    }
}
