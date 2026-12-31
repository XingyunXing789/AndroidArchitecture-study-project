package com.xingyun.studytracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room row for a study topic.
 *
 * This is a storage shape, NOT a domain model: it lives only inside
 * :core:database and :core:data and never reaches the UI layer.
 *
 * - [id] = 0 means "not assigned yet"; Room auto-generates the real id.
 * - [status] is stored as the enum name (String) so the schema stays readable
 *   and survives enum reordering.
 */
@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String,
    val status: String,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long,
)
