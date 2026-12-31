package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow

/** Observes every topic, newest update first. */
class GetTopicsUseCase(private val repository: TopicRepository) {
    operator fun invoke(): Flow<List<Topic>> = repository.observeTopics()
}
