package com.xingyun.studytracker.core.database.mapper

import com.xingyun.studytracker.core.database.entity.NoteEntity
import com.xingyun.studytracker.core.database.entity.TopicEntity
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic

/**
 * Boundary where storage rows become domain models and back.
 *
 * Keeping mappers here (not in :core:data) means entities are converted
 * before they cross the module border, so no entity type is ever exposed
 * outside :core:database.
 */
fun TopicEntity.toDomain(): Topic = Topic(
    id = id,
    title = title,
    description = description,
    status = parseStatus(status),
    updatedAtMillis = updatedAtMillis,
)

fun Topic.toEntity(): TopicEntity = TopicEntity(
    id = id,
    title = title,
    description = description,
    status = status.name,
    updatedAtMillis = updatedAtMillis,
)

fun NoteEntity.toDomain(): Note = Note(
    id = id,
    topicId = topicId,
    content = content,
    createdAtMillis = createdAtMillis,
)

fun Note.toEntity(): NoteEntity = NoteEntity(
    id = id,
    topicId = topicId,
    content = content,
    createdAtMillis = createdAtMillis,
)

/**
 * Unknown stored values fall back to [StudyStatus.NOT_STARTED] instead of
 * crashing: an old or corrupted row must not take the whole list down.
 */
internal fun parseStatus(raw: String): StudyStatus =
    StudyStatus.entries.firstOrNull { it.name == raw } ?: StudyStatus.NOT_STARTED
