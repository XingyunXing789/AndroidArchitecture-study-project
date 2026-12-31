package com.xingyun.studytracker.feature.topics

import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.model.AppError

/**
 * Feature-local translation from domain failures to displayable text.
 *
 * Why here and not in the domain or design system:
 * - The domain only names *what* failed ([AppError]); wording belongs to the UI.
 * - Each feature owns its own resources, so copy can differ per screen and be
 *   translated without touching shared modules.
 * - `when` must stay exhaustive: a new [AppError] case breaks this file at
 *   compile time instead of silently falling into a generic "unknown" branch.
 */
internal fun AppError.toUiText(): UiText = when (this) {
    AppError.Validation.TitleBlank -> UiText.Resource(R.string.error_title_blank)
    AppError.Validation.NoteBlank -> UiText.Resource(R.string.error_note_blank)
    is AppError.TopicNotFound -> UiText.Resource(R.string.error_topic_not_found)
    AppError.Storage -> UiText.Resource(R.string.error_storage)
}
