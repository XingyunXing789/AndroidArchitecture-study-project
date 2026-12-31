package com.xingyun.studytracker.feature.topicdetail

import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.model.AppError

/**
 * Feature-local translation from domain failures to displayable text.
 * Exhaustive by construction: a new [AppError] case breaks this file at
 * compile time instead of silently becoming a generic message.
 */
internal fun AppError.toUiText(): UiText = when (this) {
    AppError.Validation.TitleBlank -> UiText.Resource(R.string.error_title_blank)
    AppError.Validation.NoteBlank -> UiText.Resource(R.string.error_note_blank)
    is AppError.TopicNotFound -> UiText.Resource(R.string.error_topic_not_found)
    AppError.Storage -> UiText.Resource(R.string.error_storage)
}
