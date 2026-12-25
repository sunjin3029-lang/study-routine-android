package com.studyroutine.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.data.StarredItem
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette
import kotlinx.coroutines.delay

@Composable
fun MathRoutineScreen(
    viewModel: StudyViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.state.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val record = viewModel.recordFor(selectedDate, state)
    val routine = record.mathRoutine

    // Local countdown timers for STEP 1 (5m) and STEP 3 (20m)
    var step1Remaining by remember { mutableIntStateOf(5 * 60) }
    var step1Running by remember { mutableStateOf(false) }
    var step3Remaining by remember { mutableIntStateOf(20 * 60) }
    var step3Running by remember { mutableStateOf(false) }

    LaunchedEffect(step1Running) {
        while (step1Running && step1Remaining > 0) {
            delay(1000L)
            step1Remaining -= 1
            if (step1Remaining == 0) step1Running = false
        }
    }

    LaunchedEffect(step3Running) {
        while (step3Running && step3Remaining > 0) {
            delay(1000L)
            step3Remaining -= 1
            if (step3Remaining == 0) step3Running = false
        }
    }

    var showHoleDialog by remember { mutableStateOf(false) }
    var showStarredDialog by remember { mutableStateOf(false) }
    var showMasteredOnly by remember { mutableStateOf(false) }

    val filteredStarred = state.starredItems.filter { it.mastered == showMasteredOnly }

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
            Column {
                Text(
                    text = "수학 기초 완성기 실행 가이드",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StudyPalette.MathBlue
                )
                Text(
                    text = "시발점 수학 5시간 루틴",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Top Reminder Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = StudyPalette.Navy
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillBadge("인강 3h (2~3강)", Color(0xFF1E3A8A), Color(0xFFDBEAFE))
                        PillBadge("복습 2h (백지·재풀이)", Color(0xFF4C1D95), Color(0xFFEDE9FE))
                        PillBadge("70% 이해·완주", Color(0xFF14532D), Color(0xFFBBF7D0))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "인강(3시간)은 재료 넣기, 백지·재풀이(2시간)가 실력 만들기 — 복습 블록을 절대 빼먹지 말 것",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "오늘 완료 단계: ${routine.completedStepsCount()} / 4단계 · 금지 원칙 준수: ${routine.rulesCheckedCount()} / 3개",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        }

        // STEP 1 Card
        item {
            SectionCard(borderColor = StudyPalette.RestSlate.copy(alpha = 0.35f)) {
                StepHeaderRow(
                    stepBadge = "STEP 1 · 5분",
                    badgeColor = StudyPalette.RestSlate,
                    title = "목차 · [예] / [예제] 5분 스캔",
                    remainingSec = step1Remaining,
                    isRunning = step1Running,
                    onToggleTimer = {
                        if (step1Remaining == 0) step1Remaining = 5 * 60
                        step1Running = !step1Running
                    },
                    onResetTimer = {
                        step1Running = false
                        step1Remaining = 5 * 60
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                RoutineCheckItem(
                    checked = routine.step1Scan,
                    text = "오늘 들을 Theme 제목과 예제를 훑어 \"뭘 배우는지\" 지도 그리기",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step1Scan = !it.step1Scan) } }
                )
                RoutineCheckItem(
                    checked = routine.step1KnownFirst,
                    text = "이미 아는 파트(기본 지수 연산 등)는 문제 먼저 풀고 막히는 것만 수강",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step1KnownFirst = !it.step1KnownFirst) } }
                )
            }
        }

        // STEP 2 Card
        item {
            SectionCard(borderColor = StudyPalette.MathBlue.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillBadge("STEP 2 · 3시간", StudyPalette.MathBlue, Color.White)
                    Text("개념 + 행동 강령 위주로 인강 수강", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                RoutineCheckItem(
                    checked = routine.step2Lecture,
                    text = "판서 전부 베끼기 금지 → \"이 조건을 보고 왜 이 식/그래프를 썼는지\" 메모",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step2Lecture = !it.step2Lecture) } }
                )
                RoutineCheckItem(
                    checked = routine.step2MaxTwoReplays,
                    text = "이해 안 되는 구간은 최대 2번만 돌려보고, 그래도 막히면 ★ 표시 후 통과",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step2MaxTwoReplays = !it.step2MaxTwoReplays) } }
                )
            }
        }

        // STEP 3 Card
        item {
            SectionCard(borderColor = StudyPalette.MixedViolet.copy(alpha = 0.4f)) {
                StepHeaderRow(
                    stepBadge = "STEP 3 · 20분",
                    badgeColor = StudyPalette.MixedViolet,
                    title = "책 덮고 백지 복습 4단 루프",
                    remainingSec = step3Remaining,
                    isRunning = step3Running,
                    onToggleTimer = {
                        if (step3Remaining == 0) step3Remaining = 20 * 60
                        step3Running = !step3Running
                    },
                    onResetTimer = {
                        step3Running = false
                        step3Remaining = 20 * 60
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "공식·정의·그래프 성질과 조건/이유(예: 밑 조건, 치환 범위)까지 백지에 쓰기",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoopToggleChip(
                        label = "① 백지쓰기",
                        checked = routine.step3Loop1Write,
                        onClick = { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop1Write = !it.step3Loop1Write) } },
                        modifier = Modifier.weight(1f)
                    )
                    LoopToggleChip(
                        label = "② 막힘확인",
                        checked = routine.step3Loop2Check,
                        onClick = { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop2Check = !it.step3Loop2Check) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoopToggleChip(
                        label = "③ 재작성",
                        checked = routine.step3Loop3Rewrite,
                        onClick = { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop3Rewrite = !it.step3Loop3Rewrite) } },
                        modifier = Modifier.weight(1f)
                    )
                    LoopToggleChip(
                        label = "④ 내일체크",
                        checked = routine.step3Loop4MarkForTomorrow,
                        onClick = { viewModel.updateMathRoutine(selectedDate) { it.copy(step3Loop4MarkForTomorrow = !it.step3Loop4MarkForTomorrow) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showHoleDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("백지 구멍 기록하기 (내일 3분 체크로 자동 연결)")
                }
            }
        }

        // STEP 4 Card
        item {
            SectionCard(borderColor = StudyPalette.EnglishTeal.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillBadge("STEP 4 · 1시간 40분", StudyPalette.EnglishTeal, Color.White)
                    Text("[예] · [예제] 해설 가리고 자력 재풀이", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                RoutineCheckItem(
                    checked = routine.step4SolveAlone,
                    text = "인강에서 들은 문제를 처음부터 끝까지 내 손으로 다시 풀어 답 내기",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step4SolveAlone = !it.step4SolveAlone) } }
                )
                RoutineCheckItem(
                    checked = routine.step4HintLimit,
                    text = "5~10분 고민 후 안 풀리면 첫 줄 힌트만 확인 / STEP UP 막히면 ★ 주말 보류",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(step4HintLimit = !it.step4HintLimit) } }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { showStarredDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StudyPalette.EnglishTeal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("★ 막힌 문제 · STEP UP 별표 큐에 추가")
                }
            }
        }

        // 3 Forbidden Rules Card
        item {
            SectionCard(
                containerColor = StudyPalette.DangerRedBg,
                borderColor = StudyPalette.DangerRed.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Block,
                            contentDescription = null,
                            tint = StudyPalette.DangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "절대 금지 3원칙 (오늘 지켰나요?)",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudyPalette.DangerRed
                        )
                    }
                    PillBadge("함정 차단", StudyPalette.DangerRed, Color.White)
                }
                Spacer(modifier = Modifier.height(8.dp))
                RuleCheckRow(
                    checked = routine.rule1NoEyeOnly,
                    title = "1. 눈으로만 복습 금지",
                    desc = "해설 보고 \"아, 맞네\" 하면 다음 날 100% 못 풉니다. 손으로 식을 써서 답이 나와야 끝입니다.",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(rule1NoEyeOnly = !it.rule1NoEyeOnly) } }
                )
                RuleCheckRow(
                    checked = routine.rule2No30MinStuck,
                    title = "2. 한 문제 30분 끌기 금지",
                    desc = "지금은 도구 입기가 우선. 5~10분 막히면 해설에서 놓친 조건만 보고 빠르게 넘어가세요.",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(rule2No30MinStuck = !it.rule2No30MinStuck) } }
                )
                RuleCheckRow(
                    checked = routine.rule3NoPerfectionism,
                    title = "3. 100% 완벽주의 금지",
                    desc = "앞단원만 반복하다 지치지 말고 70% 이해도로 2월 말까지 끝까지 완주하는 게 승리입니다.",
                    onToggle = { viewModel.updateMathRoutine(selectedDate) { it.copy(rule3NoPerfectionism = !it.rule3NoPerfectionism) } }
                )
            }
        }

        // Starred Queue Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "★ 별표 문제 · 토요일 누적 복습 큐",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "평일에 막힌 개념·예제·STEP UP만 모아 토요일에 자력 재풀이",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showStarredDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "별표 추가", tint = StudyPalette.MathBlue)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showMasteredOnly,
                    onClick = { showMasteredOnly = false },
                    label = { Text("미해결 (${state.starredItems.count { !it.mastered }})") }
                )
                FilterChip(
                    selected = showMasteredOnly,
                    onClick = { showMasteredOnly = true },
                    label = { Text("완료 (${state.starredItems.count { it.mastered }})") }
                )
            }
        }

        if (filteredStarred.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        text = if (showMasteredOnly) "아직 마스터 완료한 별표 문제가 없습니다." else "미해결 별표 문제가 없습니다. STEP UP 등에서 막히면 바로 담아두세요!",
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

    if (showHoleDialog) {
        var topic by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHoleDialog = false },
            title = { Text("백지 복습 구멍 기록") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("구멍 난 개념/성질") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = detail,
                        onValueChange = { detail = it },
                        label = { Text("조건/이유 메모") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addBlankHole(topic, detail)
                        showHoleDialog = false
                    },
                    enabled = topic.isNotBlank()
                ) { Text("저장") }
            },
            dismissButton = { TextButton(onClick = { showHoleDialog = false }) { Text("취소") } }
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
private fun StepHeaderRow(
    stepBadge: String,
    badgeColor: Color,
    title: String,
    remainingSec: Int,
    isRunning: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            PillBadge(stepBadge, badgeColor, Color.White)
            Spacer(modifier = Modifier.height(5.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isRunning) badgeColor else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleTimer() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isRunning) Color.White else badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "%02d:%02d".format(remainingSec / 60, remainingSec % 60),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isRunning) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(onClick = onResetTimer, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Replay, contentDescription = "초기화", modifier = Modifier.size(16.dp))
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
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() }
            .padding(vertical = 2.dp),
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
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (checked) StudyPalette.MixedViolet else StudyPalette.MixedVioletBg,
        border = BorderStroke(1.dp, StudyPalette.MixedViolet.copy(alpha = 0.45f))
    ) {
        Text(
            text = if (checked) "$label ✓" else label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (checked) Color.White else StudyPalette.MixedViolet,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        )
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
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = StudyPalette.SuccessGreen)
        )
        Column(modifier = Modifier.padding(top = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (checked) StudyPalette.SuccessGreen else StudyPalette.DangerRed
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = StudyPalette.Navy.copy(alpha = 0.85f)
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
    SectionCard(
        borderColor = if (item.mastered) StudyPalette.SuccessGreen.copy(alpha = 0.4f) else StudyPalette.KoreanAmber.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PillBadge(item.category, StudyPalette.KoreanAmberBg, StudyPalette.KoreanAmber)
                Text(item.courseName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "재풀이 ${item.reviewCount}회",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StudyPalette.MathBlue
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.reference,
            style = MaterialTheme.typography.titleMedium.copy(
                textDecoration = if (item.mastered) TextDecoration.LineThrough else TextDecoration.None
            )
        )
        if (item.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onIncrementReview,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("재풀이 +1회", style = MaterialTheme.typography.labelMedium)
            }
            Button(
                onClick = onToggleMastered,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (item.mastered) StudyPalette.RestSlate else StudyPalette.SuccessGreen
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (item.mastered) "복귀" else "마스터 완료", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "삭제",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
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
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = courseName,
                    onValueChange = { courseName = it },
                    label = { Text("과목/교재") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("위치/문항 (예: Theme 03 STEP UP 4번)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("막힌 지점 / 힌트 메모") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(courseName, category, reference, note) },
                enabled = reference.isNotBlank()
            ) { Text("담기") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}
