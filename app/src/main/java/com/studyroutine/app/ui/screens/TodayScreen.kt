package com.studyroutine.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.studyroutine.app.data.BlockKind
import com.studyroutine.app.data.BlockProgress
import com.studyroutine.app.data.DayPattern
import com.studyroutine.app.data.ScheduleBlock
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette
import com.studyroutine.app.ui.theme.subjectColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    viewModel: StudyViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.state.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val nowTime by viewModel.nowTime.collectAsState()
    val nowEpochMs by viewModel.nowEpochMs.collectAsState()

    val today = remember { LocalDate.now() }
    val isToday = selectedDate == today
    val record = viewModel.recordFor(selectedDate, state)
    val pattern = record.pattern
    val blocks = remember(pattern) { SchedulePresets.blocksFor(pattern) }

    val totalStudySec = viewModel.totalStudySeconds(selectedDate, nowEpochMs)
    val targetStudySec = pattern.studyTargetMin * 60L
    val studyProgress = if (targetStudySec > 0L) (totalStudySec.toFloat() / targetStudySec.toFloat()).coerceIn(0f, 1f) else 0f

    val nowMin = nowTime.hour * 60 + nowTime.minute
    val currentBlock = if (isToday) blocks.firstOrNull { nowMin in it.startMinOfDay until it.endMinOfDay } else null
    val nextStudyBlock = if (isToday) {
        blocks.firstOrNull { it.kind == BlockKind.STUDY && it.startMinOfDay > nowMin }
    } else null

    val pendingHoles = state.blankHoles.filter { it.recheckedDateIso == null }
    var showAddHoleDialog by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<ScheduleBlock?>(null) }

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
        // Date Header
        item {
            DateNavigatorBar(
                selectedDate = selectedDate,
                isToday = isToday,
                onPrev = { viewModel.moveDateBy(-1) },
                onNext = { viewModel.moveDateBy(1) },
                onToday = { viewModel.selectDate(LocalDate.now()) }
            )
        }

        // Navy Hero Summary Card
        item {
            HeroSummaryCard(
                today = today,
                totalStudySec = totalStudySec,
                targetMin = pattern.studyTargetMin,
                shiftTotalMin = pattern.shiftTotalMin,
                progress = studyProgress,
                currentBlock = currentBlock,
                nextStudyBlock = nextStudyBlock,
                nowMin = nowMin,
                isToday = isToday,
                streakDays = viewModel.streakDays(today)
            )
        }

        // Pattern Selector + Core Point
        item {
            PatternSelectorCard(
                selectedPattern = pattern,
                onSelect = { viewModel.selectPattern(selectedDate, it) }
            )
        }

        // Pre-study 3-Minute Check Card
        item {
            ThreeMinCheckCard(
                checked = record.morning3MinChecked,
                pendingHoles = pendingHoles,
                onToggleChecked = { viewModel.toggleMorning3MinCheck(selectedDate) },
                onRecheckHole = { viewModel.toggleHoleRechecked(it) },
                onDeleteHole = { viewModel.deleteBlankHole(it) },
                onAddHoleClick = { showAddHoleDialog = true }
            )
        }

        // Timeline Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "통합 근무·공부 타임라인",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "상번 ${SchedulePresets.formatDurationKorean(pattern.shiftTotalMin)} · 목표 ${SchedulePresets.formatDurationKorean(pattern.studyTargetMin)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Timeline Blocks
        items(blocks, key = { "${pattern.name}_${it.id}" }) { block ->
            val blockProg = record.blockProgress[block.id] ?: BlockProgress()
            val runningSec = viewModel.currentElapsedSecondsFor(selectedDate.toString(), block.id, nowEpochMs)
            val isActiveNow = isToday && currentBlock?.id == block.id
            TimelineBlockCard(
                block = block,
                progress = blockProg,
                runningElapsedSec = runningSec,
                isActiveNow = isActiveNow,
                onToggleComplete = { viewModel.toggleBlockCompleted(selectedDate, block) },
                onToggleTimer = { viewModel.startOrStopBlockTimer(selectedDate, block.id) },
                onQuickAdd10Min = { viewModel.adjustBlockMinutes(selectedDate, block.id, 10) },
                onEditClick = { editingBlock = block }
            )
        }
    }

    if (showAddHoleDialog) {
        AddBlankHoleDialog(
            onDismiss = { showAddHoleDialog = false },
            onSave = { topic, detail ->
                viewModel.addBlankHole(topic, detail)
                showAddHoleDialog = false
            }
        )
    }

    editingBlock?.let { block ->
        val prog = record.blockProgress[block.id] ?: BlockProgress()
        EditBlockDialog(
            block = block,
            progress = prog,
            onDismiss = { editingBlock = null },
            onSave = { minutes, memo, completed ->
                viewModel.updateBlockDetail(selectedDate, block.id, minutes, memo, completed)
                editingBlock = null
            }
        )
    }
}

@Composable
private fun DateNavigatorBar(
    selectedDate: LocalDate,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    val dowLabel = when (selectedDate.dayOfWeek) {
        DayOfWeek.MONDAY -> "월"
        DayOfWeek.TUESDAY -> "화"
        DayOfWeek.WEDNESDAY -> "수"
        DayOfWeek.THURSDAY -> "목"
        DayOfWeek.FRIDAY -> "금"
        DayOfWeek.SATURDAY -> "토"
        DayOfWeek.SUNDAY -> "일"
    }
    val formatted = "${selectedDate.format(DateTimeFormatter.ofPattern("M월 d일"))} ($dowLabel)"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "2028 수능 의대 목표 · 기초 완성기",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StudyPalette.MathBlue
            )
            Text(
                text = "순공8 플래너",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isToday) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StudyPalette.MathBlueBg,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToday() }
                ) {
                    Text(
                        text = "오늘",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudyPalette.MathBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "이전 날")
            }
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "다음 날")
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    today: LocalDate,
    totalStudySec: Long,
    targetMin: Int,
    shiftTotalMin: Int,
    progress: Float,
    currentBlock: ScheduleBlock?,
    nextStudyBlock: ScheduleBlock?,
    nowMin: Int,
    isToday: Boolean,
    streakDays: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = StudyPalette.Navy
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillBadge(
                    text = "대수 ~1/15 (${SchedulePresets.dDayText(today, "2027-01-15")})",
                    backgroundColor = Color(0xFF1E3A8A),
                    contentColor = Color(0xFFDBEAFE)
                )
                PillBadge(
                    text = "3과목 ~2/28 (${SchedulePresets.dDayText(today, "2027-02-28")})",
                    backgroundColor = Color(0xFF334155),
                    contentColor = Color(0xFFE2E8F0)
                )
                if (streakDays > 0) {
                    PillBadge(
                        text = "${streakDays}일 연속 달성",
                        backgroundColor = Color(0xFF14532D),
                        contentColor = Color(0xFFBBF7D0)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "오늘 누적 순공 시간",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = SchedulePresets.formatSecondsKorean(totalStudySec),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "목표 ${SchedulePresets.formatDurationKorean(targetMin)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF93C5FD)
                    )
                    Text(
                        text = "${(progress * 100).toInt()}% 달성 · 상번 ${SchedulePresets.formatDurationKorean(shiftTotalMin)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF3B82F6),
                trackColor = Color(0xFF1E293B)
            )

            if (isToday) {
                Spacer(modifier = Modifier.height(12.dp))
                val statusText = when {
                    currentBlock != null && currentBlock.kind == BlockKind.STUDY -> {
                        val remain = currentBlock.endMinOfDay - nowMin
                        "진행 중 · ${currentBlock.title} (남은 시간 ${SchedulePresets.formatDurationKorean(remain)})"
                    }
                    currentBlock != null && currentBlock.kind == BlockKind.SHIFT -> {
                        val remain = currentBlock.endMinOfDay - nowMin
                        "근무 중 · ${currentBlock.title} (종료까지 ${SchedulePresets.formatDurationKorean(remain)})"
                    }
                    nextStudyBlock != null -> {
                        val wait = nextStudyBlock.startMinOfDay - nowMin
                        "다음 공부 · ${SchedulePresets.formatMinutesOfDay(nextStudyBlock.startMinOfDay)} ${nextStudyBlock.title} (${SchedulePresets.formatDurationKorean(wait)} 후)"
                    }
                    else -> "오늘 예정된 공부 블록이 모두 지났습니다. 수고하셨어요!"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternSelectorCard(
    selectedPattern: DayPattern,
    onSelect: (DayPattern) -> Unit
) {
    val weekdays = listOf(DayPattern.WEEKDAY_1, DayPattern.WEEKDAY_2)
    val saturdays = listOf(DayPattern.SAT_BRUNCH, DayPattern.SAT_DINNER)
    val sundays = listOf(DayPattern.SUN_MORNING, DayPattern.SUN_LUNCH, DayPattern.SUN_DINNER)

    SectionCard {
        Text(
            text = "오늘 상번 패턴 선택",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (weekdays + saturdays + sundays).forEach { pattern ->
                val selected = pattern == selectedPattern
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(pattern) },
                    label = {
                        Text(
                            text = pattern.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudyPalette.Navy,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = StudyPalette.KoreanAmber,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "기상 ${selectedPattern.wakeTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = StudyPalette.MixedViolet,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "취침 ${selectedPattern.sleepTime} (${selectedPattern.sleepDuration})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = StudyPalette.MathBlueBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = StudyPalette.MathBlue,
                    modifier = Modifier.size(16.dp).padding(top = 1.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "핵심 포인트: ${selectedPattern.corePoint}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = StudyPalette.Navy
                )
            }
        }
    }
}

@Composable
private fun ThreeMinCheckCard(
    checked: Boolean,
    pendingHoles: List<com.studyroutine.app.data.BlankReviewHole>,
    onToggleChecked: () -> Unit,
    onRecheckHole: (String) -> Unit,
    onDeleteHole: (String) -> Unit,
    onAddHoleClick: () -> Unit
) {
    SectionCard(
        containerColor = if (checked) StudyPalette.SuccessGreenBg else MaterialTheme.colorScheme.surface,
        borderColor = if (checked) StudyPalette.SuccessGreen.copy(alpha = 0.45f) else StudyPalette.MathBlue.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillBadge(
                    text = "시작 전 3분 체크",
                    backgroundColor = if (checked) StudyPalette.SuccessGreen else StudyPalette.Navy,
                    contentColor = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pendingHoles.isEmpty()) "미확인 구멍 0개" else "미확인 구멍 ${pendingHoles.size}개",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (checked) StudyPalette.SuccessGreen else StudyPalette.MathBlue
                )
            }
            TextButton(
                onClick = onAddHoleClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("구멍 추가", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onToggleChecked() }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggleChecked() },
                colors = CheckboxDefaults.colors(checkedColor = StudyPalette.SuccessGreen)
            )
            Text(
                text = "어제 백지 복습에서 체크해 둔 구멍, 오늘 인강 듣기 전에 빈 종이에 다시 써봤나요?",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (checked) StudyPalette.SuccessGreen else MaterialTheme.colorScheme.onSurface
            )
        }
        if (pendingHoles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(6.dp))
            pendingHoles.take(4).forEach { hole ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onRecheckHole(hole.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "재확인 완료",
                            tint = StudyPalette.MathBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hole.topic,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hole.detail.isNotBlank()) {
                            Text(
                                text = hole.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteHole(hole.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "삭제",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineBlockCard(
    block: ScheduleBlock,
    progress: BlockProgress,
    runningElapsedSec: Long?,
    isActiveNow: Boolean,
    onToggleComplete: () -> Unit,
    onToggleTimer: () -> Unit,
    onQuickAdd10Min: () -> Unit,
    onEditClick: () -> Unit
) {
    val colors = subjectColors(block.subject)
    val isRunning = runningElapsedSec != null
    val displayedSec = runningElapsedSec ?: progress.actualSeconds
    val isStudy = block.kind == BlockKind.STUDY
    val cardBorder = when {
        isRunning -> StudyPalette.MathBlue
        isActiveNow -> colors.accent
        progress.completed -> StudyPalette.SuccessGreen.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outline
    }

    CardSurface(
        borderColor = cardBorder,
        borderWidth = if (isRunning || isActiveNow) 1.8.dp else 1.dp,
        backgroundColor = if (block.kind == BlockKind.SHIFT) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left color accent bar matching reference cards
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(colors.accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 13.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillBadge(
                            text = block.badge,
                            backgroundColor = colors.accent.copy(alpha = 0.14f),
                            contentColor = colors.accent
                        )
                        if (isActiveNow) {
                            PillBadge(
                                text = "지금 시간",
                                backgroundColor = StudyPalette.Navy,
                                contentColor = Color.White
                            )
                        }
                    }
                    Text(
                        text = "${SchedulePresets.formatMinutesOfDay(block.startMinOfDay)} ~ ${SchedulePresets.formatMinutesOfDay(block.endMinOfDay)} (${SchedulePresets.formatDurationKorean(block.durationMinutes)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDecoration = if (progress.completed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (progress.completed) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = block.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isStudy) {
                        IconButton(onClick = onToggleComplete) {
                            Icon(
                                imageVector = if (progress.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "완료 체크",
                                tint = if (progress.completed) StudyPalette.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                if (progress.memo.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "메모: ${progress.memo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudyPalette.MathBlue
                    )
                }

                if (isStudy) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onToggleTimer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) StudyPalette.DangerRed else colors.accent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isRunning) SchedulePresets.formatStopwatch(displayedSec) else "타이머",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        OutlinedButton(
                            onClick = onQuickAdd10Min,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+10분", style = MaterialTheme.typography.labelMedium)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEditClick() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (displayedSec > 0L) SchedulePresets.formatSecondsKorean(displayedSec) else "0분",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (displayedSec > 0L) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "기록 편집",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardSurface(
    borderColor: Color,
    borderWidth: androidx.compose.ui.unit.Dp,
    backgroundColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(borderWidth, borderColor),
        content = content
    )
}

@Composable
private fun AddBlankHoleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("백지 복습 구멍 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "책 덮고 백지에 못 쓴 공식·조건·이유를 적어두면 내일 '시작 전 3분 체크'에 자동으로 뜹니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("개념/공식 제목 (예: 로그 밑 조건)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text("막힌 이유 / 치환 범위 등") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(topic, detail) }, enabled = topic.isNotBlank()) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun EditBlockDialog(
    block: ScheduleBlock,
    progress: BlockProgress,
    onDismiss: () -> Unit,
    onSave: (Int, String, Boolean) -> Unit
) {
    var minutesText by remember { mutableStateOf(((progress.actualSeconds / 60L)).toString()) }
    var memo by remember { mutableStateOf(progress.memo) }
    var completed by remember { mutableStateOf(progress.completed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(block.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { value -> minutesText = value.filter { it.isDigit() } },
                    label = { Text("실제 순공 시간 (분) · 계획 ${block.durationMinutes}분") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("메모 (예: 시발점 대수 3~5강, ★ 2개)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { completed = !completed }
                ) {
                    Checkbox(checked = completed, onCheckedChange = { completed = it })
                    Text("이 공부 블록 완료 처리", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(minutesText.toIntOrNull() ?: 0, memo, completed) }) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
