package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.AppError

/**
 * Rewrites a topic's title and description.
 *
 * Conventions this class follows (identical to [AddTopicUseCase]):
 * - Whitespace is trimmed here, once, so neither the UI nor the storage
 *   layer has to guess.
 * - The blank-title check happens here as an early, friendly failure that
 *   never touches storage; the repository port enforces the same rule again
 *   as defense in depth, so no adapter can forget it.
 */
class UpdateTopicDetailsUseCase(private val repository: TopicRepository) {
    suspend operator fun invoke(topicId: Long, title: String, description: String): Result<Unit> {
        if (title.isBlank()) {
            return Result.Error(AppError.Validation.TitleBlank)
        }
        return repository.updateTopicDetails(topicId, title.trim(), description.trim())
    }
}
