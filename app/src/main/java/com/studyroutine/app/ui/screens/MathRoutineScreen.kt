package com.studyroutine.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.studyroutine.app.data.StarredItem
import com.studyroutine.app.data.TimerSource
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette

@Composable
fun MathRoutineScreen(
    viewModel: StudyViewModel,
    contentPadding: PaddingValues,
    selectedSubTab: Int = 0,
    onSelectSubTab: (Int) -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val nowEpochMs by viewModel.nowEpochMs.collectAsState()
    val record = viewModel.recordFor(selectedDate, state)
    val routine = record.mathRoutine

    // Unified timers backed by ViewModel.activeTimer (synced with Today tab!)
    val step1Running = viewModel.isTimerRunningForSource(TimerSource.MATH_STEP1_SCAN)
    val step1Remaining = viewModel.remainingCountdownSecondsFor(TimerSource.MATH_STEP1_SCAN, 5 * 60L, nowEpochMs)
    val step3Running = viewModel.isTimerRunningForSource(TimerSource.MATH_STEP3_BLANK)
    val step3Remaining = viewModel.remainingCountdownSecondsFor(TimerSource.MATH_STEP3_BLANK, 20 * 60L, nowEpochMs)

    var showHoleDialog by remember { mutableStateOf(false) }
    var showStarredDialog by remember { mutableStateOf(false) }
    var showMasteredOnly by remember { mutableStateOf(false) }

    var step1Expanded by remember { mutableStateOf(false) }
    var step2Expanded by remember { mutableStateOf(false) }
    var step3Expanded by remember { mutableStateOf(false) }
    var step4Expanded by remember { mutableStateOf(false) }
    var rulesExpanded by remember { mutableStateOf(false) }
    var mathSubTab by rememberSaveable { mutableStateOf(0) } // 0 = 루틴 체크, 1 = 백지 노트

    val filteredStarred = state.starredItems.filter { it.mastered == showMasteredOnly }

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
        item {
            Text(
                text = "학습 루틴",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            // [수학 | 영어] Segmented Control
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("수학 (시발점)", "영어 (보카마스터)").forEachIndexed { idx, label ->
                        val active = selectedSubTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onSelectSubTab(idx) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (active) 1.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) StudyPalette.MathBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedSubTab == 1) {
            item {
                VocaModuleContent(
                    viewModel = viewModel,
                    onShowMessage = onShowMessage
                )
            }
        } else {
            // Math Sub-Toggle: [루틴 체크 | 백지 노트]
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mathSubTab == 0,
                        onClick = { mathSubTab = 0 },
                        label = { Text("루틴 체크") },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                    FilterChip(
                        selected = mathSubTab == 1,
                        onClick = { mathSubTab = 1 },
                        label = { Text("백지 노트 (${state.blankNotePhotos.size})") },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }

            if (mathSubTab == 1) {
                item {
                    BlankNotesSection(
                        viewModel = viewModel,
                        onShowMessage = onShowMessage
                    )
                }
            } else {
            // Compact Summary Strip
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = StudyPalette.Navy
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "오늘 수학 루틴 ${routine.completedStepsCount()}/4 완료",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "인강 3h(재료) + 복습 2h(실력) · 금지 원칙 ${routine.rulesCheckedCount()}/3",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        PillBadge("오늘 연동됨", Color(0xFF1E3A8A), Color(0xFFDBEAFE))
                    }
                }
            }

            // STEP 1 (Collapsible, unified 5m countdown)
            item {
                CompactStepCard(
                    stepBadge = "STEP 1 · 5분",
                    title = "목차 · [예]/[예제] 스캔",
                    checked = routine.step1Scan,
                    onToggleMain = { viewModel.updateMathRoutine(selectedDate) { it.copy(step1Scan = !it.step1Scan) } },
                    expanded = step1Expanded,
                    onToggleExpand = { step1Expanded = !step1Expanded },
                    timerLabel = "%02d:%02d".format(step1Remaining / 60, step1Remaining % 60),
                    timerRunning = step1Running,
                    onToggleTimer = { viewModel.startOrStopMathStepTimer(selectedDate, TimerSource.MATH_STEP1_SCAN, 5 * 60L) }
                ) {
                    RoutineCheckItem(
                        checked = routine.step1KnownFirst,
                        text = "이미 아는 파트는 문제 먼저 풀고 막히는 것만 수강",
                        onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step1KnownFirst = !it.step1KnownFirst) } }
                    )
                    Text(
                        text = "오늘 들을 Theme 제목과 예제를 훑어 '뭘 배우는지' 지도 그리기 (타이머 실행 시 오늘 탭 수학 인강 시간에 자동 합산)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // STEP 2 (Collapsible)
            item {
                CompactStepCard(
                    stepBadge = "STEP 2 · 3시간",
                    title = "개념 + 행동 강령 위주 인강",
                    checked = routine.step2Lecture,
                    onToggleMain = { viewModel.updateMathRoutine(selectedDate) { it.copy(step2Lecture = !it.step2Lecture) } },
                    expanded = step2Expanded,
                    onToggleExpand = { step2Expanded = !step2Expanded }
                ) {
                    RoutineCheckItem(
                        checked = routine.step2MaxTwoReplays,
                        text = "이해 안 되는 구간은 최대 2번만 돌려보고 ★ 표시 후 통과",
                        onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step2MaxTwoReplays = !it.step2MaxTwoReplays) } }
                    )
                    Text(
                        text = "판서 전부 베끼기 금지 → '이 조건을 보고 왜 이 식/그래프를 썼는지' 메모",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // STEP 3 (Collapsible, unified 20m countdown)
            item {
                val step3Done = routine.step3Loop1Write && routine.step3Loop2Check && routine.step3Loop3Rewrite && routine.step3Loop4MarkForTomorrow
                CompactStepCard(
                    stepBadge = "STEP 3 · 20분",
                    title = "책 덮고 백지 복습 4단 루프",
                    checked = step3Done,
                    onToggleMain = {
                        val target = !step3Done
                        viewModel.updateMathRoutine(selectedDate) {
                            it.copy(
                                step3Loop1Write = target,
                                step3Loop2Check = target,
                                step3Loop3Rewrite = target,
                                step3Loop4MarkForTomorrow = target
                            )
                        }
                    },
                    expanded = step3Expanded,
                    onToggleExpand = { step3Expanded = !step3Expanded },
                    timerLabel = "%02d:%02d".format(step3Remaining / 60, step3Remaining % 60),
                    timerRunning = step3Running,
                    onToggleTimer = { viewModel.startOrStopMathStepTimer(selectedDate, TimerSource.MATH_STEP3_BLANK, 20 * 60L) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LoopToggleChip("① 백지쓰기", routine.step3Loop1Write, { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop1Write = !it.step3Loop1Write) } }, Modifier.weight(1f))
                        LoopToggleChip("② 막힘확인", routine.step3Loop2Check, { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop2Check = !it.step3Loop2Check) } }, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LoopToggleChip("③ 재작성", routine.step3Loop3Rewrite, { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop3Rewrite = !it.step3Loop3Rewrite) } }, Modifier.weight(1f))
                        LoopToggleChip("④ 내일체크", routine.step3Loop4MarkForTomorrow, { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop4MarkForTomorrow = !it.step3Loop4MarkForTomorrow) } }, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showHoleDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("구멍 기록", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        Button(
                            onClick = { mathSubTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("백지 노트 사진", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }

            // STEP 4 (Collapsible)
            item {
                CompactStepCard(
                    stepBadge = "STEP 4 · 1시간 40분",
                    title = "해설 가리고 자력 재풀이",
                    checked = routine.step4SolveAlone,
                    onToggleMain = { viewModel.updateMathRoutine(selectedDate) { it.copy(step4SolveAlone = !it.step4SolveAlone) } },
                    expanded = step4Expanded,
                    onToggleExpand = { step4Expanded = !step4Expanded }
                ) {
                    RoutineCheckItem(
                        checked = routine.step4HintLimit,
                        text = "5~10분 고민 후 안 풀리면 첫 줄 힌트만 확인 / STEP UP은 ★ 주말 보류",
                        onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step4HintLimit = !it.step4HintLimit) } }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { showStarredDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudyPalette.MathBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("★ 별표 문제 큐에 추가", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }

            // Forbidden 3 Rules Accordion (Collapsed by default)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { rulesExpanded = !rulesExpanded }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Block, contentDescription = null, tint = StudyPalette.DangerRed, modifier = Modifier.size(18.dp))
                                Text("절대 금지 3원칙", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("${routine.rulesCheckedCount()}/3", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                imageVector = if (rulesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (rulesExpanded) "접기" else "펼치기",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = rulesExpanded) {
                            Column(
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RuleCheckRow(routine.rule1NoEyeOnly, "1. 눈으로만 복습 금지", "손으로 식을 써서 답이 나와야 끝입니다.") {
                                    viewModel.updateMathRoutine(selectedDate) { it.copy(rule1NoEyeOnly = !it.rule1NoEyeOnly) }
                                }
                                RuleCheckRow(routine.rule2No30MinStuck, "2. 한 문제 30분 끌기 금지", "5~10분 막히면 놓친 조건만 보고 통과하세요.") {
                                    viewModel.updateMathRoutine(selectedDate) { it.copy(rule2No30MinStuck = !it.rule2No30MinStuck) }
                                }
                                RuleCheckRow(routine.rule3NoPerfectionism, "3. 100% 완벽주의 금지", "70% 이해도로 2월 말까지 끝까지 완주하세요.") {
                                    viewModel.updateMathRoutine(selectedDate) { it.copy(rule3NoPerfectionism = !it.rule3NoPerfectionism) }
                                }
                            }
                        }
                    }
                }
            }

            // Starred Queue Section
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("★ 별표 문제 큐", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { showStarredDialog = true }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = "별표 추가", tint = StudyPalette.MathBlue)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showMasteredOnly,
                        onClick = { showMasteredOnly = false },
                        label = { Text("미해결 (${state.starredItems.count { !it.mastered }})") },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                    FilterChip(
                        selected = showMasteredOnly,
                        onClick = { showMasteredOnly = true },
                        label = { Text("완료 (${state.starredItems.count { it.mastered }})") },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }

            if (filteredStarred.isEmpty()) {
                item {
                    SectionCard {
                        Text(
                            text = if (showMasteredOnly) "마스터 완료한 별표 문제가 없습니다." else "미해결 별표 문제가 없습니다. 막힌 문제는 바로 담아두세요.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredStarred, key = { it.id }) { item ->
                    StarredItemCard(
                        item = item,
                        onIncrementReview = { viewModel.incrementStarredReview(item.id) },
                        onToggleMastered = { viewModel.toggleStarredMastered(item.id) },
                        onDelete = { viewModel.deleteStarredItem(item.id) }
                    )
                }
            }
            }
        }
    }

    if (showHoleDialog) {
        var topic by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHoleDialog = false },
            title = { Text("백지 복습 구멍 기록") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("구멍 난 개념/성질") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("조건/이유 메모") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.addBlankHole(topic, detail); showHoleDialog = false }, enabled = topic.isNotBlank(), modifier = Modifier.heightIn(min = 44.dp)) { Text("저장") }
            },
            dismissButton = { TextButton(onClick = { showHoleDialog = false }, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") } }
        )
    }

    if (showStarredDialog) {
        AddStarredItemDialog(
            onDismiss = { showStarredDialog = false },
            onSave = { course, category, ref, note ->
                viewModel.addStarredItem(course, category, ref, note)
                showStarredDialog = false
            }
        )
    }
}

@Composable
private fun CompactStepCard(
    stepBadge: String,
    title: String,
    checked: Boolean,
    onToggleMain: () -> Unit,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    timerLabel: String? = null,
    timerRunning: Boolean = false,
    onToggleTimer: (() -> Unit)? = null,
    detailContent: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (timerRunning) 1.5.dp else 1.dp,
            color = if (timerRunning) StudyPalette.MathBlue else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleMain() },
                    colors = CheckboxDefaults.colors(checkedColor = StudyPalette.MathBlue)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stepBadge,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StudyPalette.MathBlue
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (timerLabel != null && onToggleTimer != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (timerRunning) StudyPalette.DangerRed else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleTimer() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (timerRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (timerRunning) Color.White else StudyPalette.MathBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = timerLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = if (timerRunning) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detailContent()
                }
            }
        }
    }
}

@Composable
private fun RoutineCheckItem(
    checked: Boolean,
    text: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = StudyPalette.MathBlue)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LoopToggleChip(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (checked) StudyPalette.MathBlue else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (checked) StudyPalette.MathBlue else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (checked) "$label ✓" else label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (checked) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RuleCheckRow(
    checked: Boolean,
    title: String,
    desc: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = StudyPalette.SuccessGreen)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (checked) StudyPalette.SuccessGreen else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StarredItemCard(
    item: StarredItem,
    onIncrementReview: () -> Unit,
    onToggleMastered: () -> Unit,
    onDelete: () -> Unit
) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PillBadge(item.category, StudyPalette.MathBlueBg, StudyPalette.MathBlue)
                Text(item.courseName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "재풀이 ${item.reviewCount}회",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.reference,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (item.mastered) TextDecoration.LineThrough else TextDecoration.None
            )
        )
        if (item.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onIncrementReview,
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("재풀이 +1회", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(
                onClick = onToggleMastered,
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (item.mastered) "복귀" else "완료", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "삭제", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AddStarredItemDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val categories = listOf("STEP UP", "예제", "개념", "EBSi 기출")
    var courseName by remember { mutableStateOf("시발점 대수") }
    var category by remember { mutableStateOf("STEP UP") }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("★ 별표 문제 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = courseName, onValueChange = { courseName = it }, label = { Text("과목/교재") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("위치/문항 (예: Theme 03 STEP UP 4번)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("막힌 지점 / 힌트 메모") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(courseName, category, reference, note) }, enabled = reference.isNotBlank(), modifier = Modifier.heightIn(min = 44.dp)) { Text("담기") }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") } }
    )
}
