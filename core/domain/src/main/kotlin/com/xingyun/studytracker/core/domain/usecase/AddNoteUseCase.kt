package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.AppError

/**
 * Adds a note to a topic.
 *
 * Invariant: notes are never blank. The check happens here as an early,
 * friendly failure; the model constructor enforces the same rule again
 * as a hard invariant (defense in depth).
 */
class AddNoteUseCase(private val repository: TopicRepository) {
    suspend operator fun invoke(topicId: Long, content: String): Result<Long> {
        if (content.isBlank()) {
            return Result.Error(AppError.Validation.NoteBlank)
        }
        return repository.addNote(topicId, content.trim())
    }
}
