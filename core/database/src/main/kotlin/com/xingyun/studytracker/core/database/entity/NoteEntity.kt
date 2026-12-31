package com.xingyun.studytracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room row for a note attached to a topic.
 *
 * - Foreign key with CASCADE: deleting a topic deletes its notes at the
 *   database level, so no orphan rows can exist.
 * - Index on topic_id: needed for fast "notes of one topic" queries and
 *   required by Room for foreign key columns.
 */
@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topic_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("topic_id")],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "topic_id")
    val topicId: Long,
    val content: String,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long,
)
