package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Hand-written test double for [TopicRepository].
 * Records calls so tests can assert that invalid input never reaches the repository.
 */
class FakeTopicRepository : TopicRepository {
    var addTopicCalls = 0
    var addNoteCalls = 0
    var updateStatusCalls = 0
    var nextId = 1L

    override fun observeTopics(): Flow<List<Topic>> = flowOf(emptyList())

    override fun observeTopic(topicId: Long): Flow<Topic?> = flowOf(null)

    override fun observeNotes(topicId: Long): Flow<List<Note>> = flowOf(emptyList())

    override suspend fun addTopic(title: String, description: String): Result<Long> {
        addTopicCalls++
        return Result.Success(nextId++)
    }

    override suspend fun updateStatus(topicId: Long, status: StudyStatus): Result<Unit> {
        updateStatusCalls++
        return Result.Success(Unit)
    }

    override suspend fun addNote(topicId: Long, content: String): Result<Long> {
        addNoteCalls++
        return Result.Success(nextId++)
    }
}
