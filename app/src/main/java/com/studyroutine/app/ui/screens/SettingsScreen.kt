package com.studyroutine.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studyroutine.app.data.SchedulePresets
import com.studyroutine.app.notification.StudyAlarmReceiver
import com.studyroutine.app.notification.StudyAlarmScheduler
import com.studyroutine.app.ui.StudyViewModel
import com.studyroutine.app.ui.components.PillBadge
import com.studyroutine.app.ui.components.SectionCard
import com.studyroutine.app.ui.theme.StudyPalette
import java.time.LocalDate

@Composable
fun SettingsScreen(
    viewModel: StudyViewModel,
    contentPadding: PaddingValues,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val state by viewModel.state.collectAsState()
    val settings = state.alarmSettings

    val today = remember { LocalDate.now() }
    val todayPattern = state.dailyRecords[today.toString()]?.pattern ?: SchedulePresets.defaultPatternFor(today)
    val pendingHoles = state.blankHoles.count { it.recheckedDateIso == null }
    val alarmPreviews = remember(todayPattern, settings, pendingHoles) {
        StudyAlarmScheduler.getScheduledPreview(todayPattern, settings, pendingHoles)
    }

    var hasNotifPerm by remember { mutableStateOf(StudyAlarmReceiver.hasNotificationPermission(context)) }
    var alarmsExpanded by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            viewModel.rescheduleTodayAlarms()
            onShowMessage("알림 권한이 허용되었습니다. 오늘 알림이 예약되었습니다.")
        } else {
            onShowMessage("알림 권한이 거부되어 푸시 알림을 받을 수 없습니다.")
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage("백업 JSON 파일을 저장했습니다.")
            }.onFailure {
                onShowMessage("파일 저장 실패: ${it.message}")
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("파일을 읽을 수 없습니다.")
                viewModel.importBackupJson(raw).getOrThrow()
            }
            if (res.isSuccess) {
                onShowMessage("백업 데이터를 성공적으로 복원했습니다.")
            } else {
                onShowMessage("복원 실패: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val res = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    viewModel.exportZipBackup(out).getOrThrow()
                } ?: error("파일을 쓸 수 없습니다.")
            }
            res.onSuccess { photoCount ->
                onShowMessage("통합 ZIP 백업 완료 (백지 노트 사진 ${photoCount}장 포함)")
            }.onFailure {
                onShowMessage("ZIP 백업 실패: ${it.message}")
            }
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    viewModel.importZipBackup(input).getOrThrow()
                } ?: error("ZIP 파일을 읽을 수 없습니다.")
            }
            res.onSuccess { photoCount ->
                onShowMessage("통합 ZIP 복원 완료 (백지 노트 사진 ${photoCount}장 복원)")
            }.onFailure {
                onShowMessage("ZIP 복원 실패: ${it.message}")
            }
        }
    }

    var showPasteDialog by remember { mutableStateOf(false) }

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
                text = "알람·설정",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Permission Card: 1-line compact when granted, prominent warning only when denied
        item {
            val exactOk = StudyAlarmScheduler.canScheduleExact(context)
            if (hasNotifPerm) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = StudyPalette.SuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (exactOk) "알림 권한 허용됨" else "알림 허용됨 (기본 정확도)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                StudyAlarmReceiver.sendTestNotification(context)
                                onShowMessage("테스트 알림을 보냈습니다.")
                            },
                            modifier = Modifier.heightIn(min = 44.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("테스트", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            } else {
                SectionCard(
                    containerColor = StudyPalette.KoreanAmberBg,
                    borderColor = StudyPalette.KoreanAmber.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = StudyPalette.KoreanAmber
                        )
                        Text(
                            text = "공부 알림 권한이 필요합니다",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudyPalette.Navy
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "정확한 시간에 공부 시작·3분 체크·복습 사수 알림을 받으려면 권한을 허용해주세요.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudyPalette.Navy.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text("알림 허용")
                            }
                        }
                        if (!exactOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("정확한 알람")
                            }
                        }
                    }
                }
            }
        }

        // Scheduled Preview Accordion (Collapsed by default so Duty Table & Backup are immediately reachable)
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
                            .heightIn(min = 50.dp)
                            .clickable { alarmsExpanded = !alarmsExpanded }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "오늘 예약된 알림 목록 (${alarmPreviews.size}개)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Icon(
                            imageVector = if (alarmsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (alarmsExpanded) "접기" else "펼치기",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = alarmsExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (alarmPreviews.isEmpty()) {
                                Text("예약된 알림이 없습니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                alarmPreviews.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PillBadge(item.timeLabel, StudyPalette.MathBlueBg, StudyPalette.MathBlue)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                            Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Alarm Toggles Card
        item {
            SectionCard {
                Text("알림 세부 설정", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow(
                    title = "전체 알림 켜기",
                    subtitle = "${todayPattern.displayName} 기준 자동 예약",
                    checked = settings.enabled,
                    onCheckedChange = { enabled -> viewModel.updateAlarmSettings { it.copy(enabled = enabled) } }
                )
                if (settings.enabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("공부 시작 전 미리 알림", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 5, 10, 15).forEach { lead ->
                            FilterChip(
                                selected = settings.leadMinutes == lead,
                                onClick = { viewModel.updateAlarmSettings { it.copy(leadMinutes = lead) } },
                                label = { Text(if (lead == 0) "끔" else "${lead}분 전") },
                                modifier = Modifier.heightIn(min = 44.dp)
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    SettingToggleRow("정각 시작 알림", "각 공부 블록 시작 시간에 알림", settings.notifyExactStart) { v ->
                        viewModel.updateAlarmSettings { it.copy(notifyExactStart = v) }
                    }
                    SettingToggleRow("시작 전 3분 체크 알림", "수학 핵심 인강 3분 전 백지 구멍 리마인드", settings.notify3MinCheck) { v ->
                        viewModel.updateAlarmSettings { it.copy(notify3MinCheck = v) }
                    }
                    SettingToggleRow("복습 블록 사수 알림", "수학 복습 시작 시 절대 건너뛰지 않도록 알림", settings.notifyReviewDefense) { v ->
                        viewModel.updateAlarmSettings { it.copy(notifyReviewDefense = v) }
                    }
                    SettingToggleRow("취침 준비 알림", "수면 7시간+ 확보를 위해 취침 10분 전 알림", settings.notifyBedtime) { v ->
                        viewModel.updateAlarmSettings { it.copy(notifyBedtime = v) }
                    }
                    SettingToggleRow("망각곡선 영단어 복습 알림", "오늘 복습할 DAY가 있으면 영어 공부 알림에 함께 표시", settings.notifyVocaForgettingCurve) { v ->
                        viewModel.updateAlarmSettings { it.copy(notifyVocaForgettingCurve = v) }
                    }
                }
            }
        }

        // Duty Shift Reference Card
        item {
            SectionCard {
                Text("상번 시간 기준표", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                ShiftRefRow("아침", "05:50 ~ 08:20", "2시간 30분", StudyPalette.MathBlue)
                ShiftRefRow("브런치", "09:00 ~ 11:15", "2시간 15분", StudyPalette.BrunchSky)
                ShiftRefRow("점심", "10:30 ~ 12:35", "2시간 5분", StudyPalette.EnglishTeal)
                ShiftRefRow("저녁", "15:10 ~ 18:00", "2시간 50분", StudyPalette.KoreanAmber)
            }
        }

        // Backup & Restore Card with Last Backup Timestamp & Photo ZIP Backup
        item {
            val (photoCount, storageSize) = remember(state.blankNotePhotos.size) {
                viewModel.blankNoteStorageSummary()
            }
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("데이터 백업 / 복원", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = state.lastBackupAtIso?.let { "최근: $it" } ?: "백업 기록 없음",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.lastBackupAtIso != null) StudyPalette.MathBlue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "플래너 + 보카마스터 기록을 백업합니다. 백지 노트 사진(${photoCount}장 · $storageSize)까지 함께 옮기려면 통합 ZIP 백업을 사용하세요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportZipLauncher.launch("study_routine_full_backup_${today}.zip") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ZIP 통합 백업", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    OutlinedButton(
                        onClick = { importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ZIP 복원", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { exportFileLauncher.launch("study_routine_backup_${today}.json") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("JSON 백업", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = { importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("JSON 복원", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(viewModel.exportBackupJson()))
                            onShowMessage("백업 JSON을 클립보드에 복사했습니다.")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("클립보드 복사", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = { showPasteDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("붙여넣기 복원", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        var raw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("JSON 백업 복원") },
            text = {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    label = { Text("복사해 둔 JSON 붙여넣기") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val res = viewModel.importBackupJson(raw)
                        if (res.isSuccess) {
                            onShowMessage("복원되었습니다.")
                            showPasteDialog = false
                        } else {
                            onShowMessage("복원 실패: ${res.exceptionOrNull()?.message}")
                        }
                    },
                    enabled = raw.isNotBlank(),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("복원") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }, modifier = Modifier.heightIn(min = 44.dp)) { Text("취소") } }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ShiftRefRow(
    label: String,
    time: String,
    duration: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillBadge(label, color.copy(alpha = 0.14f), color)
            Text(time, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
        }
        Text(duration, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
