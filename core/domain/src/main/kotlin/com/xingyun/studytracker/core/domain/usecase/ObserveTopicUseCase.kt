package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow

/** Observes one topic; emits null while the topic does not exist. */
class ObserveTopicUseCase(private val repository: TopicRepository) {
    operator fun invoke(topicId: Long): Flow<Topic?> = repository.observeTopic(topicId)
}
