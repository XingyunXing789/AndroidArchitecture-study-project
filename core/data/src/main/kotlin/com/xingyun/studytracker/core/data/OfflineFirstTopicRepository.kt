package com.xingyun.studytracker.core.data

import com.xingyun.studytracker.core.common.AppDispatchers
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.common.TimeProvider
import com.xingyun.studytracker.core.database.dao.NoteDao
import com.xingyun.studytracker.core.database.dao.TopicDao
import com.xingyun.studytracker.core.database.entity.NoteEntity
import com.xingyun.studytracker.core.database.entity.TopicEntity
import com.xingyun.studytracker.core.database.mapper.toDomain
import com.xingyun.studytracker.core.database.mapper.toEntity
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Room-backed implementation of the domain [TopicRepository] port.
 *
 * Rules this class obeys:
 * - Reads are cold Flows mapped from Room: the database stays the single
 *   source of truth and every write is pushed to observers automatically.
 * - Writes run on [AppDispatchers.io] (Room forbids main-thread writes) and
 *   return [Result] instead of throwing, except for [CancellationException]
 *   which is always rethrown so coroutine cancellation keeps working.
 * - Entities never leave this module: mapping to domain models happens here.
 */
class OfflineFirstTopicRepository(
    private val topicDao: TopicDao,
    private val noteDao: NoteDao,
    private val timeProvider: TimeProvider,
    private val dispatchers: AppDispatchers,
) : TopicRepository {

    override fun observeTopics(): Flow<List<Topic>> =
        topicDao.observeAll().map { entities -> entities.map(TopicEntity::toDomain) }

    override fun searchTopics(query: String): Flow<List<Topic>> =
        topicDao.search(query).map { entities -> entities.map(TopicEntity::toDomain) }

    override fun observeTopic(topicId: Long): Flow<Topic?> =
        topicDao.observeById(topicId).map { entity -> entity?.toDomain() }

    override fun observeNotes(topicId: Long): Flow<List<Note>> =
        noteDao.observeByTopic(topicId).map { entities -> entities.map(NoteEntity::toDomain) }

    override suspend fun addTopic(title: String, description: String): Result<Long> =
        ioResult {
            val topic = Topic(
                id = UNASSIGNED_ID,
                title = title.trim(),
                description = description.trim(),
                status = StudyStatus.NOT_STARTED,
                updatedAtMillis = timeProvider.nowMillis(),
            )
            topicDao.insert(topic.toEntity())
        }

    override suspend fun updateStatus(topicId: Long, status: StudyStatus): Result<Unit> =
        ioResult {
            val updatedRows = topicDao.updateStatus(topicId, status.name, timeProvider.nowMillis())
            if (updatedRows == 0) error("Topic $topicId does not exist")
        }

    override suspend fun addNote(topicId: Long, content: String): Result<Long> =
        ioResult {
            val note = Note(
                id = UNASSIGNED_ID,
                topicId = topicId,
                content = content.trim(),
                createdAtMillis = timeProvider.nowMillis(),
            )
            noteDao.insert(note.toEntity())
        }

    private suspend fun <T> ioResult(block: suspend () -> T): Result<T> =
        withContext(dispatchers.io) {
            try {
                Result.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.Error(e)
            }
        }

    private companion object {
        /** 0 tells Room to auto-generate the primary key. */
        const val UNASSIGNED_ID = 0L
    }
}
