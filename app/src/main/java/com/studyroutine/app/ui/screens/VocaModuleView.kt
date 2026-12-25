package com.studyroutine.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.studyroutine.app.data.VocaDayReviewStatus
import com.studyroutine.app.data.VocaExamRecord
import com.studyroutine.app.data.VocaReviewEngine
import com.studyroutine.app.data.VocaWord
import com.studyroutine.app.data.VocaWrongEntry
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette
import kotlinx.coroutines.delay
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocaModuleContent(
    viewModel: StudyViewModel,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val voca = state.vocaState
    val allWords = remember(viewModel.baseVocaWords, voca.customWords) { viewModel.allVocaWords(state) }
    val today = remember { LocalDate.now() }
    val reviewList = remember(voca.examHistory, today) { VocaReviewEngine.computeReviewList(voca.examHistory, today) }
    val dueList = remember(reviewList) { reviewList.filter { it.overdueDays >= 0 } }

    // 0 = 단어장, 1 = 빠른 회독, 2 = 시험·기록
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedDays by remember { mutableStateOf(setOf(1)) }
    var includeCustom by remember { mutableStateOf(false) }
    var showDaySheet by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    // Shared exam state for jump-from-banner
    var examDays by remember { mutableStateOf(setOf(1)) }
    var examIncludeCustom by remember { mutableStateOf(false) }
    var examSubMode by rememberSaveable { mutableIntStateOf(0) } // 0=setup, 1=history, 2=running, 3=result
    var examStarOnly by remember { mutableStateOf(false) }
    var examType by remember { mutableStateOf("mcq") } // mcq | ko | spell
    var examCount by remember { mutableIntStateOf(40) }

    val filteredRangeWords = remember(allWords, selectedDays, includeCustom) {
        allWords.filter { (it.isCustom && includeCustom) || (!it.isCustom && it.day in selectedDays) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Forgetting-curve due banner
        if (dueList.isNotEmpty() && examSubMode != 2) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StudyPalette.KoreanAmberBg,
                border = BorderStroke(1.dp, StudyPalette.KoreanAmber.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "오늘 망각곡선 복습 (${dueList.size}개 DAY)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = StudyPalette.Navy
                        )
                        Text(
                            text = dueList.joinToString(", ") { "D${it.day}${if (it.overdueDays > 0) "(+${it.overdueDays}일)" else "(오늘)"}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudyPalette.KoreanAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            examDays = dueList.map { it.day }.toSet()
                            examIncludeCustom = false
                            examStarOnly = false
                            subTab = 2
                            examSubMode = 0
                            onShowMessage("오늘 복습할 ${dueList.size}개 DAY를 시험 범위에 담았습니다.")
                        },
                        modifier = Modifier.heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudyPalette.KoreanAmber),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("복습 시험", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Top DAY selector + + 단어 button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    val cur = selectedDays.minOrNull() ?: 1
                    selectedDays = setOf(if (cur > 1) cur - 1 else 30)
                },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "이전 DAY")
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showDaySheet = true },
                shape = RoundedCornerShape(10.dp),
                color = StudyPalette.MathBlueBg,
                border = BorderStroke(1.dp, StudyPalette.MathBlue.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${VocaReviewEngine.formatDaySetLabel(selectedDays, includeCustom)} (${filteredRangeWords.size})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = StudyPalette.MathBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = StudyPalette.MathBlue, modifier = Modifier.size(18.dp))
                }
            }

            IconButton(
                onClick = {
                    val cur = selectedDays.maxOrNull() ?: 1
                    selectedDays = setOf(if (cur < 30) cur + 1 else 1)
                },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "다음 DAY")
            }

            OutlinedButton(
                onClick = { showAddCustomDialog = true },
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("단어", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            }
        }

        // Sub-tab segmented switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("단어장", "빠른 회독", "시험·기록").forEachIndexed { idx, label ->
                FilterChip(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    label = { Text(label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                )
            }
        }

        when (subTab) {
            0 -> VocaWordListSection(
                words = filteredRangeWords,
                starredIds = voca.starredWordIds,
                onToggleStar = { viewModel.toggleVocaStar(it) }
            )
            1 -> VocaFlashcardSection(
                words = filteredRangeWords,
                starredIds = voca.starredWordIds,
                onToggleStar = { viewModel.toggleVocaStar(it) },
                onCompleteSession = { total, known, elapsedSec ->
                    val msg = viewModel.completeVocaFlashcardSession(
                        days = selectedDays,
                        includeCustom = includeCustom,
                        totalCount = total,
                        knownCount = known,
                        elapsedSec = elapsedSec
                    )
                    onShowMessage(msg)
                    msg
                }
            )
            2 -> VocaExamAndHistorySection(
                allWords = allWords,
                starredIds = voca.starredWordIds,
                examHistory = voca.examHistory,
                reviewList = reviewList,
                selectedDaysTop = selectedDays,
                includeCustomTop = includeCustom,
                examDays = examDays,
                onChangeExamDays = { examDays = it },
                examIncludeCustom = examIncludeCustom,
                onChangeExamIncludeCustom = { examIncludeCustom = it },
                examSubMode = examSubMode,
                onChangeExamSubMode = { examSubMode = it },
                examStarOnly = examStarOnly,
                onChangeExamStarOnly = { examStarOnly = it },
                examType = examType,
                onChangeExamType = { examType = it },
                examCount = examCount,
                onChangeExamCount = { examCount = it },
                onAddStars = { ids ->
                    viewModel.addVocaStars(ids)
                    onShowMessage("오답 ${ids.size}개를 별표에 추가했습니다.")
                },
                onFinishExam = { title, type, days, isRetry, correct, total, elapsedSec, wrongs ->
                    val pair = viewModel.completeVocaExam(title, type, days, isRetry, correct, total, elapsedSec, wrongs)
                    onShowMessage(pair.second)
                    pair
                }
            )
        }
    }

    if (showDaySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDaySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DayRangeSelectorSheetContent(
                selectedDays = selectedDays,
                includeCustom = includeCustom,
                onUpdate = { days, custom ->
                    selectedDays = days
                    includeCustom = custom
                },
                onDone = { showDaySheet = false }
            )
        }
    }

    if (showAddCustomDialog) {
        var bulk by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCustomDialog = false },
            title = { Text("내 단어장에 단어 추가") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "한 줄에 하나씩 `영어 / 뜻` 형식으로 입력하세요.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = bulk,
                        onValueChange = { bulk = it },
                        placeholder = { Text("apple / 사과\nabandon / 버리다") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = viewModel.addCustomVocaWords(bulk)
                        if (added > 0) {
                            includeCustom = true
                            onShowMessage("내 단어장에 ${added}개 단어를 추가했습니다.")
                            showAddCustomDialog = false
                        } else {
                            onShowMessage("형식을 확인해주세요 (예: apple / 사과)")
                        }
                    },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("추가") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomDialog = false }, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") }
            }
        )
    }
}

@Composable
private fun VocaWordListSection(
    words: List<VocaWord>,
    starredIds: Set<String>,
    onToggleStar: (String) -> Unit
) {
    var starOnly by remember { mutableStateOf(false) }
    var hideKo by remember { mutableStateOf(false) }
    var hideEn by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var shuffledIds by remember { mutableStateOf<List<String>?>(null) }
    var peekedIds by remember { mutableStateOf(emptySet<String>()) }

    val displayed = remember(words, starredIds, starOnly, search, shuffledIds) {
        var list = if (starOnly) words.filter { it.id in starredIds } else words
        if (shuffledIds != null) {
            val map = list.associateBy { it.id }
            list = shuffledIds!!.mapNotNull { map[it] }
        }
        val q = search.trim().lowercase()
        if (q.isNotEmpty()) {
            list = list.filter { it.en.lowercase().contains(q) || it.ko.lowercase().contains(q) }
        }
        list
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = !starOnly, onClick = { starOnly = false }, label = { Text("전체 (${words.size})") }, modifier = Modifier.heightIn(min = 44.dp))
            FilterChip(selected = starOnly, onClick = { starOnly = true }, label = { Text("★ (${words.count { it.id in starredIds }})") }, modifier = Modifier.heightIn(min = 44.dp))
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = { shuffledIds = words.shuffled().map { it.id } },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "섞기")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = hideKo, onClick = { hideKo = !hideKo; peekedIds = emptySet() }, label = { Text("뜻 가리기") }, modifier = Modifier.weight(1f).heightIn(min = 44.dp))
            FilterChip(selected = hideEn, onClick = { hideEn = !hideEn; peekedIds = emptySet() }, label = { Text("영어 가리기") }, modifier = Modifier.weight(1f).heightIn(min = 44.dp))
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("단어 또는 뜻 검색") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (displayed.isEmpty()) {
            SectionCard {
                Text("표시할 단어가 없습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            displayed.forEach { word ->
                val isStar = word.id in starredIds
                val isPeeked = word.id in peekedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (hideKo || hideEn) {
                                peekedIds = if (isPeeked) peekedIds - word.id else peekedIds + word.id
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleStar(word.id) }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = if (isStar) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "별표",
                                tint = if (isStar) StudyPalette.KoreanAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                PillBadge(
                                    text = if (word.isCustom) "내 단어" else "D${word.day}",
                                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (hideEn && !isPeeked) "••••••" else word.en,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (hideEn && !isPeeked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hideKo && !isPeeked) "탭해서 뜻 확인" else word.ko,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VocaFlashcardSection(
    words: List<VocaWord>,
    starredIds: Set<String>,
    onToggleStar: (String) -> Unit,
    onCompleteSession: (total: Int, known: Int, elapsedSec: Long) -> String
) {
    var starOnly by remember { mutableStateOf(false) }
    val sourceDeck = remember(words, starredIds, starOnly) {
        if (starOnly) words.filter { it.id in starredIds } else words
    }
    var deck by remember(sourceDeck) { mutableStateOf(sourceDeck) }
    var idx by remember(deck) { mutableIntStateOf(0) }
    var revealed by remember(deck, idx) { mutableStateOf(false) }
    var wrongList by remember(deck) { mutableStateOf(emptyList<VocaWord>()) }
    var startMs by remember(deck) { mutableLongStateOf(System.currentTimeMillis()) }
    var elapsedSec by remember(deck) { mutableLongStateOf(0L) }
    var syncMsg by remember(deck) { mutableStateOf<String?>(null) }

    LaunchedEffect(deck, idx) {
        while (idx < deck.size) {
            elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    LaunchedEffect(idx, deck.size) {
        if (deck.isNotEmpty() && idx >= deck.size && syncMsg == null) {
            val known = (deck.size - wrongList.size).coerceAtLeast(0)
            syncMsg = onCompleteSession(deck.size, known, elapsedSec)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = !starOnly, onClick = { starOnly = false }, label = { Text("전체 (${words.size})") }, modifier = Modifier.heightIn(min = 44.dp))
            FilterChip(selected = starOnly, onClick = { starOnly = true }, label = { Text("★ 별표") }, modifier = Modifier.heightIn(min = 44.dp))
            Spacer(modifier = Modifier.weight(1f))
            Text(VocaReviewEngine.formatMmSs(elapsedSec), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = StudyPalette.MathBlue)
            IconButton(onClick = { deck = sourceDeck.shuffled() }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "섞기")
            }
        }

        if (deck.isEmpty()) {
            SectionCard {
                Text("선택한 범위에 학습할 단어가 없습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (idx >= deck.size) {
            val known = deck.size - wrongList.size
            SectionCard {
                Text("회독 완료!", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text("총 ${deck.size}단어 중 ${known}개 알아요 / ${wrongList.size}개 몰라요", style = MaterialTheme.typography.bodyMedium)
                syncMsg?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    PillBadge(it, StudyPalette.SuccessGreenBg, StudyPalette.SuccessGreen)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (wrongList.isNotEmpty()) {
                        Button(
                            onClick = { deck = wrongList.shuffled() },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("틀린 단어 다시") }
                    }
                    OutlinedButton(
                        onClick = { deck = sourceDeck },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) { Text("처음부터") }
                }
            }
        } else {
            val w = deck[idx]
            val progress = idx.toFloat() / deck.size.toFloat()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${idx + 1} / ${deck.size}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                Text("모름 ${wrongList.size}", style = MaterialTheme.typography.bodySmall, color = StudyPalette.DangerRed)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = StudyPalette.MathBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { revealed = !revealed },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PillBadge(
                        text = if (w.isCustom) "내 단어장" else "DAY ${w.day}",
                        backgroundColor = StudyPalette.MathBlueBg,
                        contentColor = StudyPalette.MathBlue
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = w.en,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (revealed) w.ko else "탭해서 뜻 보기",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (revealed) StudyPalette.MathBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        wrongList = wrongList + w
                        if (w.id !in starredIds) onToggleStar(w.id)
                        idx++
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("몰라요 (★)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = StudyPalette.DangerRed)
                }
                Button(
                    onClick = { idx++ },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("알아요", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun VocaExamAndHistorySection(
    allWords: List<VocaWord>,
    starredIds: Set<String>,
    examHistory: List<VocaExamRecord>,
    reviewList: List<VocaDayReviewStatus>,
    selectedDaysTop: Set<Int>,
    includeCustomTop: Boolean,
    examDays: Set<Int>,
    onChangeExamDays: (Set<Int>) -> Unit,
    examIncludeCustom: Boolean,
    onChangeExamIncludeCustom: (Boolean) -> Unit,
    examSubMode: Int,
    onChangeExamSubMode: (Int) -> Unit,
    examStarOnly: Boolean,
    onChangeExamStarOnly: (Boolean) -> Unit,
    examType: String,
    onChangeExamType: (String) -> Unit,
    examCount: Int,
    onChangeExamCount: (Int) -> Unit,
    onAddStars: (Collection<String>) -> Unit,
    onFinishExam: (title: String, type: String, days: List<Int>, isRetry: Boolean, correct: Int, total: Int, elapsedSec: Long, wrongs: List<VocaWrongEntry>) -> Pair<VocaExamRecord, String>
) {
    var questions by remember { mutableStateOf<List<VocaWord>>(emptyList()) }
    var examTitle by remember { mutableStateOf("") }
    var examIsRetry by remember { mutableStateOf(false) }
    var examTargetDays by remember { mutableStateOf<List<Int>>(emptyList()) }
    var qIdx by remember { mutableIntStateOf(0) }
    var okCnt by remember { mutableIntStateOf(0) }
    var noCnt by remember { mutableIntStateOf(0) }
    var wrongs by remember { mutableStateOf<List<VocaWrongEntry>>(emptyList()) }
    var examStartMs by remember { mutableLongStateOf(0L) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var lastResult by remember { mutableStateOf<Pair<VocaExamRecord, String>?>(null) }

    fun launchExam(pool: List<VocaWord>, title: String, isRetry: Boolean, targetDays: List<Int>) {
        if (pool.isEmpty()) return
        val shuffled = pool.shuffled().let { if (!isRetry && examCount > 0 && it.size > examCount) it.take(examCount) else it }
        questions = shuffled
        examTitle = title
        examIsRetry = isRetry
        examTargetDays = targetDays
        qIdx = 0
        okCnt = 0
        noCnt = 0
        wrongs = emptyList()
        examStartMs = System.currentTimeMillis()
        elapsedSec = 0L
        onChangeExamSubMode(2)
    }

    LaunchedEffect(examSubMode, qIdx) {
        while (examSubMode == 2 && qIdx < questions.size) {
            elapsedSec = ((System.currentTimeMillis() - examStartMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    fun recordAnswer(correct: Boolean) {
        val w = questions[qIdx]
        if (correct) okCnt++ else {
            noCnt++
            wrongs = wrongs + VocaWrongEntry(id = w.id, day = w.day, en = w.en, ko = w.ko, isCustom = w.isCustom)
        }
        val nextIdx = qIdx + 1
        if (nextIdx >= questions.size) {
            val typeLabel = when (examType) {
                "ko" -> "주관식"
                "spell" -> "스펠링"
                else -> "객관식"
            }
            val finalElapsed = ((System.currentTimeMillis() - examStartMs) / 1000L).coerceAtLeast(1L)
            lastResult = onFinishExam(examTitle, typeLabel, examTargetDays, examIsRetry, okCnt, questions.size, finalElapsed, wrongs)
            onChangeExamSubMode(3)
        } else {
            qIdx = nextIdx
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (examSubMode == 0 || examSubMode == 1) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = examSubMode == 0, onClick = { onChangeExamSubMode(0) }, label = { Text("새 시험 설정") }, modifier = Modifier.weight(1f).heightIn(min = 44.dp))
                FilterChip(selected = examSubMode == 1, onClick = { onChangeExamSubMode(1) }, label = { Text("망각곡선 · 기록 (${examHistory.size})") }, modifier = Modifier.weight(1f).heightIn(min = 44.dp))
            }
        }

        when (examSubMode) {
            0 -> {
                val pool = remember(allWords, examDays, examIncludeCustom, examStarOnly, starredIds) {
                    allWords.filter {
                        val match = (it.isCustom && examIncludeCustom) || (!it.isCustom && it.day in examDays)
                        match && (!examStarOnly || it.id in starredIds)
                    }
                }
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("출제 범위", style = MaterialTheme.typography.titleMedium)
                        PillBadge("${pool.size}단어", StudyPalette.MathBlueBg, StudyPalette.MathBlue)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onChangeExamDays(selectedDaysTop); onChangeExamIncludeCustom(includeCustomTop) }, modifier = Modifier.heightIn(min = 44.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("상단 범위", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { onChangeExamDays((1..30).toSet()) }, modifier = Modifier.heightIn(min = 44.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("전체", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(onClick = { onChangeExamDays(emptySet()); onChangeExamIncludeCustom(false) }, modifier = Modifier.heightIn(min = 44.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("해제", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    CompactDayGrid(
                        selectedDays = examDays,
                        onToggleDay = { d ->
                            onChangeExamDays(if (d in examDays) examDays - d else examDays + d)
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 44.dp).clickable { onChangeExamStarOnly(!examStarOnly) }) {
                        Checkbox(checked = examStarOnly, onCheckedChange = onChangeExamStarOnly)
                        Text("★ 별표 단어만 출제", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Text("유형", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("mcq" to "객관식", "ko" to "주관식", "spell" to "스펠링").forEach { (k, label) ->
                            FilterChip(selected = examType == k, onClick = { onChangeExamType(k) }, label = { Text(label) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("문항 수", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10 to "10", 20 to "20", 40 to "40", 0 to "전체").forEach { (c, label) ->
                            FilterChip(selected = examCount == c, onClick = { onChangeExamCount(c) }, label = { Text(label) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val title = VocaReviewEngine.formatDaySetLabel(examDays, examIncludeCustom) + if (examStarOnly) " (★)" else ""
                            val targetDays = pool.filter { !it.isCustom }.map { it.day }.distinct().sorted()
                            launchExam(pool, title, false, targetDays)
                        },
                        enabled = pool.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("시험 시작", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            1 -> {
                val avg = if (examHistory.isNotEmpty()) (examHistory.sumOf { it.score } / examHistory.size) else 0
                val wordsSum = examHistory.sumOf { it.total }
                val perf = examHistory.count { it.score == 100 }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("총 시험", "${examHistory.size}회", Modifier.weight(1f))
                    StatMiniBox("평균", "${avg}점", Modifier.weight(1f))
                    StatMiniBox("단어", "$wordsSum", Modifier.weight(1f))
                    StatMiniBox("만점", "${perf}회", Modifier.weight(1f))
                }
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("망각곡선 복습 현황", style = MaterialTheme.typography.titleMedium)
                        Text("85%↑ · 1→3→7→14→30일", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (reviewList.isEmpty()) {
                        Text("시험을 치면 자동으로 복습 일정이 계산됩니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        reviewList.forEach { item ->
                            val badgeText = when {
                                item.overdueDays > 0 -> "D+${item.overdueDays} 지남"
                                item.overdueDays == 0 -> "오늘 복습"
                                else -> "D${item.overdueDays}"
                            }
                            val badgeBg = when {
                                item.overdueDays > 0 -> StudyPalette.DangerRedBg
                                item.overdueDays == 0 -> StudyPalette.KoreanAmberBg
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val badgeFg = when {
                                item.overdueDays > 0 -> StudyPalette.DangerRed
                                item.overdueDays == 0 -> StudyPalette.KoreanAmber
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("DAY ${item.day}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("${item.intervalDays}일 주기", style = MaterialTheme.typography.bodySmall, color = StudyPalette.MathBlue)
                                    Text("최근 ${item.lastScore}점", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillBadge(badgeText, badgeBg, badgeFg)
                                    OutlinedButton(
                                        onClick = {
                                            val pool = allWords.filter { !it.isCustom && it.day == item.day }
                                            launchExam(pool, "DAY ${item.day}", false, listOf(item.day))
                                        },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text("시험", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                    }
                                }
                            }
                        }
                    }
                }
                Text("시험 기록", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                examHistory.forEach { rec ->
                    ExamHistoryCard(
                        rec = rec,
                        onStarWrongs = { onAddStars(rec.wrongs.map { it.id }) },
                        onRetryWrongs = {
                            val retryPool = rec.wrongs.map { VocaWord(id = it.id, day = it.day, en = it.en, ko = it.ko, isCustom = it.isCustom) }
                            launchExam(retryPool, "오답 재시험", true, emptyList())
                        }
                    )
                }
            }

            2 -> {
                val w = questions.getOrNull(qIdx)
                if (w != null) {
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${qIdx + 1} / ${questions.size}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = StudyPalette.MathBlue)
                            Text("○ $okCnt  ✕ $noCnt  ${VocaReviewEngine.formatMmSs(elapsedSec)}", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { onChangeExamSubMode(0) }, modifier = Modifier.heightIn(min = 44.dp)) { Text("중단") }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        PillBadge(if (w.isCustom) "내 단어장" else "DAY ${w.day}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (examType == "spell") w.ko else w.en,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        when (examType) {
                            "mcq" -> {
                                val options = remember(w.id, qIdx) {
                                    val distractors = allWords.filter { it.id != w.id }.shuffled().take(3)
                                    (distractors + w).shuffled()
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    options.forEach { opt ->
                                        OutlinedButton(
                                            onClick = { recordAnswer(opt.id == w.id) },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(opt.ko, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Start)
                                        }
                                    }
                                }
                            }
                            "ko" -> {
                                var input by remember(w.id, qIdx) { mutableStateOf("") }
                                var judged by remember(w.id, qIdx) { mutableStateOf(false) }
                                OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("한글 뜻 입력") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(8.dp))
                                if (!judged) {
                                    Button(onClick = { judged = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("정답 확인") }
                                } else {
                                    Text("정답: ${w.ko}", style = MaterialTheme.typography.titleMedium, color = StudyPalette.MathBlue)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { recordAnswer(false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("틀림", color = StudyPalette.DangerRed) }
                                        Button(onClick = { recordAnswer(true) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("맞음") }
                                    }
                                }
                            }
                            else -> {
                                var input by remember(w.id, qIdx) { mutableStateOf("") }
                                var hint by remember(w.id, qIdx) { mutableStateOf("") }
                                OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("영어 스펠링 입력") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                if (hint.isNotEmpty()) Text(hint, style = MaterialTheme.typography.bodySmall, color = StudyPalette.MathBlue)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { hint = "힌트: ${w.en.firstOrNull() ?: ""}___ (${w.en.length}글자)" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("힌트") }
                                    Button(
                                        onClick = {
                                            val clean = w.en.replace(Regex("\\s*\\(\\d+\\)\\s*$"), "").trim().lowercase()
                                            val ok = input.trim().lowercase() == clean || input.trim().lowercase() == w.en.trim().lowercase()
                                            recordAnswer(ok)
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("제출") }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                val pair = lastResult
                if (pair != null) {
                    val (rec, syncMsg) = pair
                    SectionCard {
                        Text("${rec.score}점", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = if (rec.score >= VocaReviewEngine.PASS_SCORE) StudyPalette.MathBlue else StudyPalette.DangerRed)
                        Text("${rec.correct} / ${rec.total} 정답 · 소요 ${rec.duration}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        PillBadge(syncMsg, StudyPalette.SuccessGreenBg, StudyPalette.SuccessGreen)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (rec.wrongs.isNotEmpty()) {
                                OutlinedButton(onClick = { onAddStars(rec.wrongs.map { it.id }) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) { Text("★ 오답 별표") }
                                Button(
                                    onClick = {
                                        val retryPool = rec.wrongs.map { VocaWord(id = it.id, day = it.day, en = it.en, ko = it.ko, isCustom = it.isCustom) }
                                        launchExam(retryPool, "오답 재시험", true, emptyList())
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("오답 재시험") }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = { onChangeExamSubMode(1) }, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                            Text("망각곡선 · 시험 기록 보기")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDayGrid(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..30).chunked(6).forEach { rowDays ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowDays.forEach { d ->
                    val on = d in selectedDays
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleDay(d) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (on) StudyPalette.MathBlue else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text("D$d", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = if (on) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayRangeSelectorSheetContent(
    selectedDays: Set<Int>,
    includeCustom: Boolean,
    onUpdate: (Set<Int>, Boolean) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("학습 DAY 선택", style = MaterialTheme.typography.titleLarge)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onUpdate((1..30).toSet(), includeCustom) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) { Text("전체") }
            OutlinedButton(onClick = { onUpdate(emptySet(), includeCustom) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) { Text("해제") }
            FilterChip(selected = includeCustom, onClick = { onUpdate(selectedDays, !includeCustom) }, label = { Text("내 단어장") }, modifier = Modifier.heightIn(min = 44.dp))
        }
        CompactDayGrid(
            selectedDays = selectedDays,
            onToggleDay = { d -> onUpdate(if (d in selectedDays) selectedDays - d else selectedDays + d, includeCustom) }
        )
        Button(
            onClick = {
                if (selectedDays.isEmpty() && !includeCustom) onUpdate(setOf(1), false)
                onDone()
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("적용") }
    }
}

@Composable
private fun StatMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun ExamHistoryCard(
    rec: VocaExamRecord,
    onStarWrongs: () -> Unit,
    onRetryWrongs: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(rec.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        PillBadge(rec.type, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        if (rec.score == 100) PillBadge("PERFECT", StudyPalette.KoreanAmberBg, StudyPalette.KoreanAmber)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(rec.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    Text("${rec.correct} / ${rec.total} 정답 · ${rec.duration}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "${rec.score}점",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (rec.score == 100) StudyPalette.MathBlue else if (rec.score >= VocaReviewEngine.PASS_SCORE) MaterialTheme.colorScheme.onSurface else StudyPalette.DangerRed
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (rec.wrongs.isEmpty()) {
                        Text("틀린 단어가 없습니다.", style = MaterialTheme.typography.bodySmall, color = StudyPalette.SuccessGreen)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onStarWrongs, modifier = Modifier.heightIn(min = 44.dp)) { Text("★ 오답 별표") }
                            Button(onClick = onRetryWrongs, modifier = Modifier.heightIn(min = 44.dp)) { Text("오답 재시험") }
                        }
                    }
                }
            }
        }
    }
}
