package com.xingyun.studytracker.core.testing

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.AppError
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * The single in-memory test double of the [TopicRepository] port.
 *
 * Why one shared fake in :core:testing instead of a copy per test folder:
 * - Every module test (domain, data, feature) needs the same behaviour.
 * - Ports are expected to grow (search, delete, ...). With copies, each port
 *   change would force N edits and the copies silently drift apart.
 *
 * What it deliberately mimics from the real repository:
 * - Observers are backed by [MutableStateFlow], so writes re-emit to readers.
 * - Topics come back ordered by `updatedAtMillis` descending, newest first.
 * - Blank input is rejected with the same [AppError.Validation] values.
 * - A missing topic id yields [AppError.TopicNotFound]; adding a note bumps
 *   the parent topic's timestamp; deleting a topic removes its notes.
 * - Add/update/delete calls are counted so use case tests can prove invalid
 *   input never reaches the repository.
 */
class FakeTopicRepository(initial: List<Topic> = emptyList()) : TopicRepository {

    private val topics = MutableStateFlow(initial)
    private val notes = MutableStateFlow<Map<Long, List<Note>>>(emptyMap())
    private var nextId: Long = (initial.maxOfOrNull { topic -> topic.id } ?: 0L) + 1L

    var addTopicCalls: Int = 0
        private set
    var addNoteCalls: Int = 0
        private set
    var updateStatusCalls: Int = 0
        private set
    var updateDetailsCalls: Int = 0
        private set
    var searchCalls: Int = 0
        private set
    var deleteCalls: Int = 0
        private set

    /** Timestamp handed out to edit/note writes; tests can move it forward. */
    var nowMillis: Long = 2_000L

    override fun observeTopics(): Flow<List<Topic>> =
        topics.map { list -> list.sortedByDescending { topic -> topic.updatedAtMillis } }

    override fun observeTopic(topicId: Long): Flow<Topic?> =
        topics.map { list -> list.firstOrNull { topic -> topic.id == topicId } }

    override fun observeNotes(topicId: Long): Flow<List<Note>> =
        notes.map { byTopic -> byTopic[topicId].orEmpty() }

    override fun searchTopics(query: String): Flow<List<Topic>> {
        searchCalls++
        val needle = query.lowercase()
        return topics.map { list ->
            list.filter { topic ->
                topic.title.lowercase().contains(needle) ||
                    topic.description.lowercase().contains(needle)
            }.sortedByDescending { topic -> topic.updatedAtMillis }
        }
    }

    override suspend fun addTopic(title: String, description: String): Result<Long> {
        addTopicCalls++
        if (title.isBlank()) return Result.Error(AppError.Validation.TitleBlank)
        val id = nextId++
        topics.value = topics.value + Topic(
            id = id,
            title = title.trim(),
            description = description.trim(),
            status = StudyStatus.NOT_STARTED,
            updatedAtMillis = 1_000L + id,
        )
        return Result.Success(id)
    }

    override suspend fun updateStatus(topicId: Long, status: StudyStatus): Result<Unit> {
        updateStatusCalls++
        val current = topics.value
        if (current.none { topic -> topic.id == topicId }) {
            return Result.Error(AppError.TopicNotFound(topicId))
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
        if (content.isBlank()) return Result.Error(AppError.Validation.NoteBlank)
        val current = topics.value
        if (current.none { topic -> topic.id == topicId }) {
            return Result.Error(AppError.TopicNotFound(topicId))
        }
        val id = nextId++
        val timestamp = 2_000L + id
        val note = Note(id = id, topicId = topicId, content = content.trim(), createdAtMillis = timestamp)
        notes.value = notes.value + (topicId to (notes.value[topicId].orEmpty() + note))
        // Mirrors the production transaction: a new note makes its topic the
        // most recently updated one.
        topics.value = current.map { topic ->
            if (topic.id == topicId) topic.copy(updatedAtMillis = timestamp) else topic
        }
        return Result.Success(id)
    }

    override suspend fun deleteTopic(topicId: Long): Result<Unit> {
        deleteCalls++
        val current = topics.value
        if (current.none { topic -> topic.id == topicId }) {
            return Result.Error(AppError.TopicNotFound(topicId))
        }
        topics.value = current.filterNot { topic -> topic.id == topicId }
        notes.value = notes.value - topicId
        return Result.Success(Unit)
    }

    override suspend fun updateTopicDetails(topicId: Long, title: String, description: String): Result<Unit> {
        updateDetailsCalls++
        if (title.isBlank()) return Result.Error(AppError.Validation.TitleBlank)
        val current = topics.value
        if (current.none { topic -> topic.id == topicId }) {
            return Result.Error(AppError.TopicNotFound(topicId))
        }
        topics.value = current.map { topic ->
            if (topic.id == topicId) {
                topic.copy(
                    title = title.trim(),
                    description = description.trim(),
                    updatedAtMillis = nowMillis,
                )
            } else {
                topic
            }
        }
        return Result.Success(Unit)
    }
}
