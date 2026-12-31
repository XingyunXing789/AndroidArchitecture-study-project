package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository

/**
 * Deletes a topic and, through the storage cascade, every note attached to it.
 *
 * No extra rule is layered on top: "does the topic exist" is answered by the
 * repository, which reports [com.xingyun.studytracker.core.model.AppError.TopicNotFound]
 * when nothing was deleted.
 */
class DeleteTopicUseCase(private val repository: TopicRepository) {
    suspend operator fun invoke(topicId: Long): Result<Unit> = repository.deleteTopic(topicId)
}
