package com.xingyun.studytracker.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.xingyun.studytracker.app.StudyTrackerApplication
import com.xingyun.studytracker.core.designsystem.theme.StudyTrackerTheme

/**
 * Single-activity app: the Activity only installs the theme and the Compose
 * navigation host; all navigation happens inside Compose.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as StudyTrackerApplication).container
        setContent {
            StudyTrackerTheme {
                StudyTrackerApp(container = container)
            }
        }
    }
}
