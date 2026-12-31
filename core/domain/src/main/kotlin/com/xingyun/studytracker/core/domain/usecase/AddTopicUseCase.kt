package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository

/**
 * Adds a new topic.
 *
 * Invariant: a topic always starts with a non-blank title and in NOT_STARTED
 * (the initial status is set by the repository, never by the caller).
 */
class AddTopicUseCase(private val repository: TopicRepository) {
    suspend operator fun invoke(title: String, description: String): Result<Long> {
        if (title.isBlank()) {
            return Result.Error(IllegalArgumentException("Topic title must not be blank"))
        }
        return repository.addTopic(title.trim(), description.trim())
    }
}
