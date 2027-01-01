package com.xingyun.studytracker.core.data

import com.xingyun.studytracker.core.common.AppDispatchers
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.common.TimeProvider
import com.xingyun.studytracker.core.common.TransactionRunner
import com.xingyun.studytracker.core.database.dao.NoteDao
import com.xingyun.studytracker.core.database.dao.TopicDao
import com.xingyun.studytracker.core.database.entity.NoteEntity
import com.xingyun.studytracker.core.database.entity.TopicEntity
import com.xingyun.studytracker.core.database.mapper.toDomain
import com.xingyun.studytracker.core.database.mapper.toEntity
import com.xingyun.studytracker.core.database.query.LikeEscape
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.AppError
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
 * - Failures become [AppError] values at this boundary: the domain never sees
 *   SQLite exceptions, and the UI never sees exception messages.
 * - Entities never leave this module: mapping to domain models happens here.
 */
class OfflineFirstTopicRepository(
    private val topicDao: TopicDao,
    private val noteDao: NoteDao,
    private val timeProvider: TimeProvider,
    private val dispatchers: AppDispatchers,
    private val transactionRunner: TransactionRunner,
) : TopicRepository {

    override fun observeTopics(): Flow<List<Topic>> =
        topicDao.observeAll().map { entities -> entities.map(TopicEntity::toDomain) }

    override fun searchTopics(query: String): Flow<List<Topic>> =
        // LIKE wildcard semantics are SQLite dialect knowledge, so escaping
        // happens through :core:database, not here. The DAO's SQL declares
        // ESCAPE '\' and expects an already-escaped pattern body.
        topicDao.search(LikeEscape.escape(query)).map { entities -> entities.map(TopicEntity::toDomain) }

    override fun observeTopic(topicId: Long): Flow<Topic?> =
        topicDao.observeById(topicId).map { entity -> entity?.toDomain() }

    override fun observeNotes(topicId: Long): Flow<List<Note>> =
        noteDao.observeByTopic(topicId).map { entities -> entities.map(NoteEntity::toDomain) }

    override suspend fun addTopic(title: String, description: String): Result<Long> {
        if (title.isBlank()) return Result.Error(AppError.Validation.TitleBlank)
        return ioResult {
            val topic = Topic(
                id = UNASSIGNED_ID,
                title = title.trim(),
                description = description.trim(),
                status = StudyStatus.NOT_STARTED,
                updatedAtMillis = timeProvider.nowMillis(),
            )
            topicDao.insert(topic.toEntity())
        }
    }

    override suspend fun updateStatus(topicId: Long, status: StudyStatus): Result<Unit> =
        ioResult {
            val updatedRows = topicDao.updateStatus(topicId, status.name, timeProvider.nowMillis())
            if (updatedRows == 0) throw TopicNotFoundException(topicId)
        }

    /**
     * Inserts a note AND bumps the parent topic's `updated_at_millis` inside
     * one transaction, so the topic list ("most recently touched first") never
     * lags behind its notes and a missing parent leaves no orphan note.
     *
     * The touch runs before the insert on purpose: its row count doubles as
     * the "does this topic exist?" check without a separate SELECT.
     */
    override suspend fun addNote(topicId: Long, content: String): Result<Long> {
        if (content.isBlank()) return Result.Error(AppError.Validation.NoteBlank)
        return ioResult {
            val note = Note(
                id = UNASSIGNED_ID,
                topicId = topicId,
                content = content.trim(),
                createdAtMillis = timeProvider.nowMillis(),
            )
            transactionRunner.run {
                val touchedRows = topicDao.touch(topicId, note.createdAtMillis)
                if (touchedRows == 0) throw TopicNotFoundException(topicId)
                noteDao.insert(note.toEntity())
            }
        }
    }

    override suspend fun deleteTopic(topicId: Long): Result<Unit> =
        ioResult {
            val deletedRows = topicDao.deleteById(topicId)
            if (deletedRows == 0) throw TopicNotFoundException(topicId)
        }

    /**
     * Same validation contract as addTopic, plus the same "0 rows means the
     * topic is gone" check as updateStatus. The DAO stamps the new timestamp
     * in the same UPDATE, so no extra write is needed.
     */
    override suspend fun updateTopicDetails(topicId: Long, title: String, description: String): Result<Unit> {
        if (title.isBlank()) return Result.Error(AppError.Validation.TitleBlank)
        return ioResult {
            val updatedRows = topicDao.updateDetails(
                id = topicId,
                title = title.trim(),
                description = description.trim(),
                updatedAtMillis = timeProvider.nowMillis(),
            )
            if (updatedRows == 0) throw TopicNotFoundException(topicId)
        }
    }

    /**
     * Single place where exceptions become [Result]:
     * - [CancellationException] is rethrown (structured concurrency).
     * - [TopicNotFoundException] becomes [AppError.TopicNotFound].
     * - everything else (SQLite, disk, constraint) becomes [AppError.Storage].
     */
    private suspend fun <T> ioResult(block: suspend () -> T): Result<T> =
        withContext(dispatchers.io) {
            try {
                Result.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: TopicNotFoundException) {
                Result.Error(AppError.TopicNotFound(e.topicId))
            } catch (e: Exception) {
                Result.Error(AppError.Storage)
            }
        }

    /** Internal control-flow signal; never escapes this class. */
    private class TopicNotFoundException(val topicId: Long) : Exception()

    private companion object {
        /** 0 tells Room to auto-generate the primary key. */
        const val UNASSIGNED_ID = 0L
    }
}
