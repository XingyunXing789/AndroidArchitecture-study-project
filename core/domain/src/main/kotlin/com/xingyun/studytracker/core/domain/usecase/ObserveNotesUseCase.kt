package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Note
import kotlinx.coroutines.flow.Flow

/** Observes the notes attached to one topic. */
class ObserveNotesUseCase(private val repository: TopicRepository) {
    operator fun invoke(topicId: Long): Flow<List<Note>> = repository.observeNotes(topicId)
}
