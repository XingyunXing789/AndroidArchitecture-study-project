package com.xingyun.studytracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.xingyun.studytracker.core.database.dao.NoteDao
import com.xingyun.studytracker.core.database.dao.TopicDao
import com.xingyun.studytracker.core.database.entity.NoteEntity
import com.xingyun.studytracker.core.database.entity.TopicEntity

/**
 * The single Room database of the app.
 *
 * Schema rule: every schema change bumps [version] and adds a migration.
 * Destructive fallback is deliberately NOT enabled, so a forgotten migration
 * fails loudly instead of silently wiping user data.
 */
@Database(
    entities = [TopicEntity::class, NoteEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun topicDao(): TopicDao

    abstract fun noteDao(): NoteDao
}
