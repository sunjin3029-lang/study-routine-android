package com.studyroutine.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: StudyViewModel,
    contentPadding: PaddingValues,
    onOpenVoca: () -> Unit = {}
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
    val dayPatterns = remember(selectedDate) { SchedulePresets.patternsFor(selectedDate) }

    val totalStudySec = viewModel.totalStudySeconds(selectedDate, nowEpochMs)
    val targetStudySec = pattern.studyTargetMin * 60L
    val studyProgress = if (targetStudySec > 0L) (totalStudySec.toFloat() / targetStudySec.toFloat()).coerceIn(0f, 1f) else 0f

    val nowMin = nowTime.hour * 60 + nowTime.minute
    val currentBlock = if (isToday) blocks.firstOrNull { nowMin in it.startMinOfDay until it.endMinOfDay } else null
    val studyBlocks = remember(blocks) { blocks.filter { it.kind == BlockKind.STUDY } }

    // Exactly ONE primary CTA block: running timer > active study block > nearest upcoming study block > first incomplete
    val runningBlockId = state.activeTimer?.takeIf { it.dateIso == selectedDate.toString() }?.blockId
    val primaryCtaBlockId = remember(runningBlockId, currentBlock, studyBlocks, nowMin, record.blockProgress, isToday) {
        when {
            runningBlockId != null -> runningBlockId
            isToday && currentBlock?.kind == BlockKind.STUDY -> currentBlock.id
            isToday -> studyBlocks.firstOrNull { it.startMinOfDay > nowMin }?.id
                ?: studyBlocks.firstOrNull { !(record.blockProgress[it.id]?.completed ?: false) }?.id
            else -> studyBlocks.firstOrNull { !(record.blockProgress[it.id]?.completed ?: false) }?.id
        }
    }

    val pendingHoles = state.blankHoles.filter { it.recheckedDateIso == null }
    val recentNotePhotos = remember(state.blankNotePhotos, selectedDate) {
        viewModel.recentBlankNotePhotos(selectedDate, limit = 6)
    }
    var showPatternSheet by remember { mutableStateOf(false) }
    var showAddHoleDialog by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<ScheduleBlock?>(null) }
    var viewingPhoto by remember { mutableStateOf<com.studyroutine.app.data.BlankNotePhoto?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Slim Header & Date Navigator
        item {
            CompactDateHeader(
                selectedDate = selectedDate,
                isToday = isToday,
                onPrev = { viewModel.moveDateBy(-1) },
                onNext = { viewModel.moveDateBy(1) },
                onToday = { viewModel.selectDate(LocalDate.now()) }
            )
        }

        // Compact Summary Card + 1-Line Pattern Summary Chip
        item {
            CompactHeroCard(
                today = today,
                pattern = pattern,
                totalStudySec = totalStudySec,
                progress = studyProgress,
                streakDays = viewModel.streakDays(today),
                onOpenPatternSheet = { showPatternSheet = true }
            )
        }

        // 1-Line Compact 3-Min Check Card (auto-collapses when checked or 0 pending holes)
        item {
            CompactThreeMinCheckCard(
                checked = record.morning3MinChecked,
                pendingHoles = pendingHoles,
                recentPhotos = recentNotePhotos,
                onOpenPhoto = { viewingPhoto = it },
                onToggleChecked = { viewModel.toggleMorning3MinCheck(selectedDate) },
                onRecheckHole = { viewModel.toggleHoleRechecked(it) },
                onDeleteHole = { viewModel.deleteBlankHole(it) },
                onAddHoleClick = { showAddHoleDialog = true }
            )
        }

        // Timeline Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "통합 근무·공부 타임라인",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "상번 ${SchedulePresets.formatDurationKorean(pattern.shiftTotalMin)}",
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
            val isPrimaryCta = block.id == primaryCtaBlockId
            TimelineBlockCard(
                block = block,
                progress = blockProg,
                runningElapsedSec = runningSec,
                isActiveNow = isActiveNow,
                isPrimaryCta = isPrimaryCta,
                onToggleComplete = { viewModel.toggleBlockCompleted(selectedDate, block) },
                onToggleTimer = { viewModel.startOrStopBlockTimer(selectedDate, block.id) },
                onQuickAdd10Min = { viewModel.adjustBlockMinutes(selectedDate, block.id, 10) },
                onEditClick = { editingBlock = block },
                onOpenVoca = if (block.subject == com.studyroutine.app.data.SubjectTag.ENGLISH || block.subject == com.studyroutine.app.data.SubjectTag.MIXED_KOR_ENG) onOpenVoca else null
            )
        }
    }

    if (showPatternSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dayTypeLabel = when (selectedDate.dayOfWeek) {
            DayOfWeek.SATURDAY -> "토요일 패턴"
            DayOfWeek.SUNDAY -> "일요일 패턴"
            else -> "평일 패턴"
        }
        ModalBottomSheet(
            onDismissRequest = { showPatternSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$dayTypeLabel 선택",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "선택한 날짜의 요일에 맞는 상번 패턴만 표시됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                dayPatterns.forEach { option ->
                    val isSelected = option == pattern
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.selectPattern(selectedDate, option)
                                showPatternSheet = false
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) StudyPalette.MathBlueBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) StudyPalette.MathBlue else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) StudyPalette.MathBlue else MaterialTheme.colorScheme.onSurface
                                )
                                PillBadge(
                                    text = if (isSelected) "선택됨" else option.tag,
                                    backgroundColor = if (isSelected) StudyPalette.MathBlue else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "기상 ${option.wakeTime} · 취침 ${option.sleepTime} (${option.sleepDuration}) · 상번 ${SchedulePresets.formatDurationKorean(option.shiftTotalMin)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = option.corePoint,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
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

    viewingPhoto?.let { photo ->
        FullscreenBlankNoteViewerDialog(
            photo = photo,
            onDismiss = { viewingPhoto = null }
        )
    }
}

@Composable
private fun CompactDateHeader(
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
    val formatted = "${selectedDate.format(DateTimeFormatter.ofPattern("M/d"))}($dowLabel)"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "순공8 플래너",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isToday) {
                TextButton(
                    onClick = onToday,
                    modifier = Modifier.heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text("오늘", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                }
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "이전 날")
            }
            Text(
                text = formatted,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "다음 날")
            }
        }
    }
}

@Composable
private fun CompactHeroCard(
    today: LocalDate,
    pattern: DayPattern,
    totalStudySec: Long,
    progress: Float,
    streakDays: Int,
    onOpenPatternSheet: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudyPalette.Navy
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = SchedulePresets.formatSecondsKorean(totalStudySec),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "목표 ${SchedulePresets.formatDurationKorean(pattern.studyTargetMin)} · ${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PillBadge(
                        text = "대수 ${SchedulePresets.dDayText(today, "2027-01-15")} · 3과목 ${SchedulePresets.dDayText(today, "2027-02-28")}",
                        backgroundColor = Color(0xFF1E293B),
                        contentColor = Color(0xFFCBD5E1)
                    )
                    if (streakDays > 0) {
                        Text(
                            text = "${streakDays}일 연속 달성",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF86EFAC)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = StudyPalette.MathBlue,
                trackColor = Color(0xFF1E293B)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 1-line Pattern Selector Summary Chip -> opens Bottom Sheet
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenPatternSheet() },
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1E293B)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${pattern.displayName} · ${pattern.wakeTime}~${pattern.sleepTime}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "패턴 변경",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactThreeMinCheckCard(
    checked: Boolean,
    pendingHoles: List<com.studyroutine.app.data.BlankReviewHole>,
    recentPhotos: List<com.studyroutine.app.data.BlankNotePhoto>,
    onOpenPhoto: (com.studyroutine.app.data.BlankNotePhoto) -> Unit,
    onToggleChecked: () -> Unit,
    onRecheckHole: (String) -> Unit,
    onDeleteHole: (String) -> Unit,
    onAddHoleClick: () -> Unit
) {
    val shouldStartExpanded = !checked && (pendingHoles.isNotEmpty() || recentPhotos.isNotEmpty())
    var expanded by remember(checked, pendingHoles.size, recentPhotos.size) { mutableStateOf(shouldStartExpanded) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) MaterialTheme.colorScheme.outline else StudyPalette.MathBlue.copy(alpha = 0.25f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "3분 체크 토글",
                        tint = if (checked) StudyPalette.SuccessGreen else StudyPalette.MathBlue,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { onToggleChecked() }
                    )
                    Text(
                        text = if (checked) "3분 체크 완료" else "시작 전 3분 체크",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val summaryLabel = buildString {
                        append(if (pendingHoles.isEmpty()) "구멍 0" else "미확인 ${pendingHoles.size}")
                        if (recentPhotos.isNotEmpty()) append(" · 노트 ${recentPhotos.size}장")
                    }
                    Text(
                        text = summaryLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if ((pendingHoles.isNotEmpty() || recentPhotos.isNotEmpty()) && !checked) StudyPalette.MathBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "어제 백지 복습에서 체크해 둔 구멍, 오늘 인강 듣기 전에 빈 종이에 다시 써봤나요?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recentPhotos.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "최근 백지 노트 (${recentPhotos.size}장) · 탭해서 확대",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = StudyPalette.MathBlue
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                recentPhotos.forEach { photo ->
                                    Column(
                                        modifier = Modifier
                                            .width(78.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenPhoto(photo) }
                                    ) {
                                        BlankNoteThumbnail(
                                            fileName = photo.fileName,
                                            maxDim = 240,
                                            modifier = Modifier
                                                .size(78.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Text(
                                            text = "${photo.lectureNumber}강 · ${photo.courseTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    pendingHoles.take(4).forEach { hole ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onRecheckHole(hole.id) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "재확인 완료",
                                    tint = StudyPalette.MathBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hole.topic,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (hole.detail.isNotBlank()) {
                                    Text(
                                        text = hole.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteHole(hole.id) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "삭제",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onAddHoleClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("백지 구멍 추가", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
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
    isPrimaryCta: Boolean,
    onToggleComplete: () -> Unit,
    onToggleTimer: () -> Unit,
    onQuickAdd10Min: () -> Unit,
    onEditClick: () -> Unit,
    onOpenVoca: (() -> Unit)? = null
) {
    val colors = subjectColors(block.subject)
    val isRunning = runningElapsedSec != null
    val displayedSec = runningElapsedSec ?: progress.actualSeconds
    val isStudy = block.kind == BlockKind.STUDY
    val barColor = if (block.kind == BlockKind.SHIFT) StudyPalette.RestSlate else if (isPrimaryCta || isRunning) StudyPalette.MathBlue else colors.accent

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (block.kind == BlockKind.SHIFT) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isRunning || isActiveNow) 1.5.dp else 1.dp,
            color = when {
                isRunning -> StudyPalette.MathBlue
                isActiveNow -> StudyPalette.MathBlue.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(barColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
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
                        Text(
                            text = block.badge,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isStudy) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isActiveNow) {
                            PillBadge(
                                text = "진행 시간",
                                backgroundColor = StudyPalette.MathBlueBg,
                                contentColor = StudyPalette.MathBlue
                            )
                        }
                    }
                    Text(
                        text = "${SchedulePresets.formatMinutesOfDay(block.startMinOfDay)}~${SchedulePresets.formatMinutesOfDay(block.endMinOfDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (progress.completed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (progress.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = block.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isStudy) {
                        IconButton(onClick = onToggleComplete, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = if (progress.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "완료 체크",
                                tint = if (progress.completed) StudyPalette.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (progress.memo.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = progress.memo,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudyPalette.MathBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isStudy) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isRunning || isPrimaryCta) {
                            Button(
                                onClick = onToggleTimer,
                                modifier = Modifier.heightIn(min = 44.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRunning) StudyPalette.DangerRed else StudyPalette.MathBlue,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isRunning) SchedulePresets.formatStopwatch(displayedSec) else "타이머 시작",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onToggleTimer,
                                modifier = Modifier.heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "타이머",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onQuickAdd10Min,
                            modifier = Modifier.heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("+10분", style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEditClick() }
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (displayedSec > 0L) SchedulePresets.formatSecondsKorean(displayedSec) else "0분",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (displayedSec > 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "기록 편집",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (onOpenVoca != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onOpenVoca,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "단어 암기 시작 (보카마스터)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = StudyPalette.MathBlue
                            )
                        }
                    }
                }
            }
        }
    }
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
            Button(
                onClick = { onSave(topic, detail) },
                enabled = topic.isNotBlank(),
                modifier = Modifier.heightIn(min = 44.dp)
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") }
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
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clickable { completed = !completed }
                ) {
                    Checkbox(checked = completed, onCheckedChange = { completed = it })
                    Text("이 공부 블록 완료 처리", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(minutesText.toIntOrNull() ?: 0, memo, completed) }, modifier = Modifier.heightIn(min = 44.dp)) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") }
        }
    )
}
