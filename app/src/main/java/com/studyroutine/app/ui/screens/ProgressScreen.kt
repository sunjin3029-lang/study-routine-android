package com.studyroutine.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studyroutine.app.data.CourseProgress
import com.studyroutine.app.data.ProgressLogEntry
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.data.SubjectTag
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette
import com.studyroutine.app.ui.theme.subjectColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProgressScreen(
    viewModel: StudyViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.state.collectAsState()
    val nowEpochMs by viewModel.nowEpochMs.collectAsState()
    val today = remember { LocalDate.now() }

    val last7Days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val dayMinutes = last7Days.map { date ->
        (viewModel.totalStudySeconds(date, nowEpochMs) / 60L).toInt()
    }
    val todaySubjects = viewModel.studySecondsBySubject(today, nowEpochMs)

    var logTargetCourse by remember { mutableStateOf<CourseProgress?>(null) }
    var editTargetCourse by remember { mutableStateOf<CourseProgress?>(null) }
    var showNewCourseDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "시발점 ~1/15 대수 · ~2/28 3과목 완강",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudyPalette.MathBlue
                    )
                    Text(
                        text = "진도 기록 & 통계",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                OutlinedButton(
                    onClick = { showNewCourseDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("과목 추가", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Course Cards
        items(state.courses, key = { it.id }) { course ->
            CourseProgressCard(
                today = today,
                course = course,
                onQuickPlusOne = { viewModel.quickIncrementCourse(course.id, 1) },
                onDetailLog = { logTargetCourse = course },
                onEdit = { editTargetCourse = course }
            )
        }

        // 7-Day Net Study Bar Chart
        item {
            WeeklyStudyChartCard(
                dates = last7Days,
                minutesList = dayMinutes,
                streakDays = viewModel.streakDays(today)
            )
        }

        // Daily Subject Balance Card
        item {
            SubjectBalanceCard(
                mathSec = todaySubjects[SubjectTag.MATH] ?: 0L,
                engSec = todaySubjects[SubjectTag.ENGLISH] ?: 0L,
                korSec = todaySubjects[SubjectTag.KOREAN] ?: 0L
            )
        }

        // Progress Log History
        item {
            Text(
                text = "최근 진도 기록",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (state.progressLogs.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        text = "아직 기록된 진도가 없습니다. 위 과목 카드에서 '+1' 또는 '상세 기록'을 눌러 시작해보세요.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.progressLogs.take(20), key = { it.id }) { entry ->
                ProgressLogRow(entry)
            }
        }
    }

    logTargetCourse?.let { course ->
        LogProgressDialog(
            course = course,
            onDismiss = { logTargetCourse = null },
            onSave = { delta, range, understanding, memo ->
                viewModel.logCourseProgress(course.id, delta, range, understanding, memo)
                logTargetCourse = null
            }
        )
    }

    if (showNewCourseDialog) {
        EditCourseDialog(
            existing = null,
            onDismiss = { showNewCourseDialog = false },
            onSave = { title, subject, unit, completed, total, target, note ->
                viewModel.saveCourse(null, title, subject, unit, completed, total, target, note)
                showNewCourseDialog = false
            },
            onDelete = null
        )
    }

    editTargetCourse?.let { existing ->
        EditCourseDialog(
            existing = existing,
            onDismiss = { editTargetCourse = null },
            onSave = { title, subject, unit, completed, total, target, note ->
                viewModel.saveCourse(existing.id, title, subject, unit, completed, total, target, note)
                editTargetCourse = null
            },
            onDelete = {
                viewModel.deleteCourse(existing.id)
                editTargetCourse = null
            }
        )
    }
}

@Composable
private fun CourseProgressCard(
    today: LocalDate,
    course: CourseProgress,
    onQuickPlusOne: () -> Unit,
    onDetailLog: () -> Unit,
    onEdit: () -> Unit
) {
    val colors = subjectColors(course.subject)
    val dDay = SchedulePresets.dDayText(today, course.targetDateIso)
    val pace = SchedulePresets.recommendedDailyPace(today, course)

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBadge(course.subject.label, colors.softBg, colors.accent)
                Text(course.title, style = MaterialTheme.typography.titleMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PillBadge(dDay, StudyPalette.Navy, Color.White)
                IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "수정",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "${course.completedUnits} / ${course.totalUnits} ${course.unitLabel} (${(course.fraction * 100).toInt()}%)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.accent
            )
            Text(
                text = "권장 $pace · 목표 ${course.targetDateIso}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { course.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = colors.accent,
            trackColor = colors.accent.copy(alpha = 0.14f)
        )
        if (course.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = course.note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onQuickPlusOne,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("+1 ${course.unitLabel}", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onDetailLog,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("상세 기록 (이해도)", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun WeeklyStudyChartCard(
    dates: List<LocalDate>,
    minutesList: List<Int>,
    streakDays: Int
) {
    val maxScale = maxOf(540, (minutesList.maxOrNull() ?: 0) + 60)
    val barColor = StudyPalette.MathBlue
    val goalColor = StudyPalette.SuccessGreen
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val formatter = remember { DateTimeFormatter.ofPattern("M/d") }

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("최근 7일 순공 시간", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "기준선 8시간 · 연속 ${streakDays}일",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StudyPalette.SuccessGreen
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = minutesList.size
            val slotW = size.width / count
            val barW = slotW * 0.54f
            val chartH = size.height

            // 8h dashed goal line
            val goalY = chartH * (1f - (480f / maxScale.toFloat()))
            drawLine(
                color = goalColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            minutesList.forEachIndexed { idx, min ->
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, chartH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val barH = (chartH * (min.toFloat() / maxScale.toFloat())).coerceIn(0f, chartH)
                if (barH > 0f) {
                    drawRoundRect(
                        color = if (min >= 480) goalColor else barColor,
                        topLeft = Offset(x, chartH - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            dates.forEachIndexed { idx, d ->
                val hrs = minutesList[idx] / 60f
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (minutesList[idx] == 0) "-" else "%.1fh".format(hrs),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (minutesList[idx] >= 480) StudyPalette.SuccessGreen else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = d.format(formatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectBalanceCard(
    mathSec: Long,
    engSec: Long,
    korSec: Long
) {
    SectionCard {
        Text("오늘 과목별 일일 비중", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(10.dp))
        SubjectBalanceRow("수학", mathSec, 300, "목표 4.5~5h", StudyPalette.MathBlue)
        Spacer(modifier = Modifier.height(8.dp))
        SubjectBalanceRow("영어", engSec, 120, "목표 1.5~2h", StudyPalette.EnglishTeal)
        Spacer(modifier = Modifier.height(8.dp))
        SubjectBalanceRow("국어", korSec, 90, "목표 1~1.5h", StudyPalette.KoreanAmber)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("탐구 영역", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("3월 시작 예정", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StudyPalette.RestSlate)
        }
    }
}

@Composable
private fun SubjectBalanceRow(
    label: String,
    actualSec: Long,
    targetMin: Int,
    targetLabel: String,
    color: Color
) {
    val progress = (actualSec.toFloat() / (targetMin * 60f)).coerceIn(0f, 1f)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$label · ${SchedulePresets.formatSecondsKorean(actualSec)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            Text(targetLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.14f)
        )
    }
}

@Composable
private fun ProgressLogRow(entry: ProgressLogEntry) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(entry.courseTitle, style = MaterialTheme.typography.titleMedium)
                PillBadge(
                    text = if (entry.deltaUnits >= 0) "+${entry.deltaUnits}" else "${entry.deltaUnits}",
                    backgroundColor = StudyPalette.MathBlueBg,
                    contentColor = StudyPalette.MathBlue
                )
            }
            Text(
                text = entry.dateIso,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("범위: ${entry.rangeText}", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "이해도 ${entry.understandingPct}%",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (entry.understandingPct >= 70) StudyPalette.SuccessGreen else StudyPalette.KoreanAmber
            )
        }
        if (entry.memo.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(entry.memo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LogProgressDialog(
    course: CourseProgress,
    onDismiss: () -> Unit,
    onSave: (Int, String, Int, String) -> Unit
) {
    var deltaText by remember { mutableStateOf("2") }
    var rangeText by remember { mutableStateOf("") }
    var understanding by remember { mutableFloatStateOf(70f) }
    var memo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${course.title} 진도 기록") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { value -> deltaText = value.filter { it.isDigit() } },
                    label = { Text("완료한 수량 (${course.unitLabel})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rangeText,
                    onValueChange = { rangeText = it },
                    label = { Text("범위 (예: 10~12강, 지수함수)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("체감 이해도", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${understanding.toInt()}% (목표 70% 완주!)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (understanding >= 70f) StudyPalette.SuccessGreen else StudyPalette.KoreanAmber
                        )
                    }
                    Slider(
                        value = understanding,
                        onValueChange = { understanding = it },
                        valueRange = 0f..100f,
                        steps = 19
                    )
                }
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("메모 (★ 별표, 복습 필요 포인트 등)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(deltaText.toIntOrNull() ?: 1, rangeText, understanding.toInt(), memo)
            }) { Text("기록 저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
private fun EditCourseDialog(
    existing: CourseProgress?,
    onDismiss: () -> Unit,
    onSave: (String, SubjectTag, String, Int, Int, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    val subjectOptions = listOf(SubjectTag.MATH, SubjectTag.KOREAN, SubjectTag.ENGLISH)
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var subject by remember { mutableStateOf(existing?.subject ?: SubjectTag.MATH) }
    var unit by remember { mutableStateOf(existing?.unitLabel ?: "강") }
    var completed by remember { mutableStateOf((existing?.completedUnits ?: 0).toString()) }
    var total by remember { mutableStateOf((existing?.totalUnits ?: 30).toString()) }
    var target by remember { mutableStateOf(existing?.targetDateIso ?: "2027-02-28") }
    var note by remember { mutableStateOf(existing?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "새 과목/교재 추가" else "과목 정보 수정") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectOptions.forEach { tag ->
                        FilterChip(
                            selected = subject == tag,
                            onClick = { subject = tag },
                            label = { Text(tag.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("과목/교재명") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = completed,
                        onValueChange = { v -> completed = v.filter { it.isDigit() } },
                        label = { Text("현재 완료") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = total,
                        onValueChange = { v -> total = v.filter { it.isDigit() } },
                        label = { Text("총량") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("단위") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("목표일 (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("목표 메모") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = StudyPalette.DangerRed)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("이 과목 삭제")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        subject,
                        unit,
                        completed.toIntOrNull() ?: 0,
                        total.toIntOrNull() ?: 30,
                        target,
                        note
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}
