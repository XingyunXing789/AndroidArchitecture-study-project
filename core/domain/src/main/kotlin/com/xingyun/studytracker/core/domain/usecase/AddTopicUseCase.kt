package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.AppError

/**
 * Adds a new topic.
 *
 * Invariant: a topic always starts with a non-blank title and in NOT_STARTED
 * (the initial status is set by the repository, never by the caller).
 *
 * The blank-title check happens here as an early, friendly failure that never
 * touches storage; the model constructor enforces the same rule again as a
 * hard invariant (defense in depth).
 */
class AddTopicUseCase(private val repository: TopicRepository) {
    suspend operator fun invoke(title: String, description: String): Result<Long> {
        if (title.isBlank()) {
            return Result.Error(AppError.Validation.TitleBlank)
        }
        return repository.addTopic(title.trim(), description.trim())
    }
}
