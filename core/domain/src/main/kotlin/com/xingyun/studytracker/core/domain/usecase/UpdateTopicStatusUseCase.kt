package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.StudyStatus

/** Changes the lifecycle state of a topic. */
class UpdateTopicStatusUseCase(private val repository: TopicRepository) {
    suspend operator fun invoke(topicId: Long, status: StudyStatus): Result<Unit> =
        repository.updateStatus(topicId, status)
}
