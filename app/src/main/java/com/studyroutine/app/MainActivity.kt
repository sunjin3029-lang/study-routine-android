package com.studyroutine.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import com.studyroutine.app.notification.StudyAlarmReceiver
import com.studyroutine.app.ui.StudyApp
import com.studyroutine.app.ui.theme.StudyRoutineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StudyAlarmReceiver.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            StudyRoutineTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    StudyApp()
                }
            }
        }
    }
}
