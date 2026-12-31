package com.xingyun.studytracker.feature.topicdetail

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory test double of the domain port for the detail ViewModel tests. */
class FakeTopicRepository(initial: List<Topic> = emptyList()) : TopicRepository {
    private val topics = MutableStateFlow(initial)
    private val notes = MutableStateFlow<Map<Long, List<Note>>>(emptyMap())
    private var nextId: Long = (initial.maxOfOrNull { topic -> topic.id } ?: 0L) + 1L

    var addNoteCalls: Int = 0
        private set

    override fun observeTopics(): Flow<List<Topic>> = topics

    override fun observeTopic(topicId: Long): Flow<Topic?> =
        topics.map { list -> list.firstOrNull { topic -> topic.id == topicId } }

    override fun observeNotes(topicId: Long): Flow<List<Note>> =
        notes.map { byTopic -> byTopic[topicId].orEmpty() }

    override suspend fun addTopic(title: String, description: String): Result<Long> =
        Result.Error(UnsupportedOperationException("not used in detail tests"))

    override suspend fun updateStatus(topicId: Long, status: StudyStatus): Result<Unit> {
        val current = topics.value
        if (current.none { topic -> topic.id == topicId }) {
            return Result.Error(IllegalArgumentException("Topic $topicId does not exist"))
        }
        topics.value = current.map { topic ->
            if (topic.id == topicId) {
                topic.copy(status = status, updatedAtMillis = topic.updatedAtMillis + 1)
            } else {
                topic
            }
        }
        return Result.Success(Unit)
    }

    override suspend fun addNote(topicId: Long, content: String): Result<Long> {
        addNoteCalls++
        val id = nextId++
        val note = Note(id = id, topicId = topicId, content = content, createdAtMillis = 2_000L + id)
        notes.value = notes.value + (topicId to (notes.value[topicId].orEmpty() + note))
        return Result.Success(id)
    }
}
