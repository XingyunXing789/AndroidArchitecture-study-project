package com.xingyun.studytracker.app

import android.app.Application
import com.xingyun.studytracker.app.di.AppContainer

/**
 * Application entry point. Creates the dependency container once per process.
 */
class StudyTrackerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
