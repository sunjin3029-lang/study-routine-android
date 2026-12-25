package com.studyroutine.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studyroutine.app.notification.StudyAlarmReceiver
import com.studyroutine.app.ui.components.ActiveTimerMiniBar
import com.studyroutine.app.ui.screens.MathRoutineScreen
import com.studyroutine.app.ui.screens.ProgressScreen
import com.studyroutine.app.ui.screens.SettingsScreen
import com.studyroutine.app.ui.screens.TodayScreen
import com.studyroutine.app.ui.theme.StudyPalette
import kotlinx.coroutines.launch

private enum class StudyTab(
    val label: String,
    val icon: ImageVector
) {
    TODAY("오늘", Icons.Rounded.Today),
    ROUTINE("학습 루틴", Icons.Rounded.Checklist),
    PROGRESS("진도 기록", Icons.AutoMirrored.Rounded.TrendingUp),
    SETTINGS("알람·설정", Icons.Rounded.NotificationsActive)
}

@Composable
fun StudyApp(
    viewModel: StudyViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val nowEpochMs by viewModel.nowEpochMs.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf(StudyTab.TODAY) }
    var routineSubTab by rememberSaveable { mutableStateOf(0) }
    var askedPermissionOnce by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val initialPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.rescheduleTodayAlarms()
        }
    }

    LaunchedEffect(Unit) {
        if (!askedPermissionOnce &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StudyAlarmReceiver.hasNotificationPermission(context)
        ) {
            askedPermissionOnce = true
            initialPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val activeTimer = state.activeTimer
    val activeElapsedSec = activeTimer?.let { timer ->
        timer.accumulatedBeforeStartSec + ((nowEpochMs - timer.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                if (activeTimer != null && activeElapsedSec != null) {
                    ActiveTimerMiniBar(
                        blockTitle = viewModel.activeBlockTitle(),
                        elapsedSeconds = activeElapsedSec,
                        onStop = { viewModel.stopActiveTimer() }
                    )
                }
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    StudyTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = StudyPalette.MathBlue,
                                selectedTextColor = StudyPalette.MathBlue,
                                indicatorColor = StudyPalette.MathBlueBg
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            StudyTab.TODAY -> TodayScreen(
                viewModel = viewModel,
                contentPadding = innerPadding,
                onOpenVoca = {
                    routineSubTab = 1
                    currentTab = StudyTab.ROUTINE
                }
            )
            StudyTab.ROUTINE -> MathRoutineScreen(
                viewModel = viewModel,
                contentPadding = innerPadding,
                selectedSubTab = routineSubTab,
                onSelectSubTab = { routineSubTab = it },
                onShowMessage = { msg ->
                    scope.launch {
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            )
            StudyTab.PROGRESS -> ProgressScreen(
                viewModel = viewModel,
                contentPadding = innerPadding
            )
            StudyTab.SETTINGS -> SettingsScreen(
                viewModel = viewModel,
                contentPadding = innerPadding,
                onShowMessage = { msg ->
                    scope.launch {
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            )
        }
    }
}
