package com.xingyun.studytracker.core.database

import android.content.Context
import androidx.room.Room

/** Builds the production [StudyDatabase] instance. Called once from :app. */
fun createStudyDatabase(context: Context): StudyDatabase =
    Room.databaseBuilder(
        context.applicationContext,
        StudyDatabase::class.java,
        "study-tracker.db",
    ).build()
