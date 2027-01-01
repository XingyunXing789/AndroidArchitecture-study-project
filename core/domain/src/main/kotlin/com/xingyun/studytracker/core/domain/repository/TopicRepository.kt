package com.xingyun.studytracker.core.domain.repository

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface owned by the domain) describing what the app needs from storage.
 *
 * Why it lives in :core:domain and not in :core:data:
 * - The domain must not depend on an implementation detail (Room).
 * - :core:data implements this interface, so the dependency arrow points inward
 *   (dependency inversion). Swapping Room for another store touches only :core:data.
 *
 * Contract:
 * - Reads return [Flow] so observers see every later change (single source of truth).
 * - Writes return [Result] instead of throwing; failures are part of the API
 *   and are expressed as [com.xingyun.studytracker.core.model.AppError] values.
 * - Only domain models cross this boundary, never database entities.
 */
interface TopicRepository {
    fun observeTopics(): Flow<List<Topic>>

    /** Case-insensitive substring search over title and description. */
    fun searchTopics(query: String): Flow<List<Topic>>

    fun observeTopic(topicId: Long): Flow<Topic?>

    fun observeNotes(topicId: Long): Flow<List<Note>>

    suspend fun addTopic(title: String, description: String): Result<Long>

    suspend fun updateStatus(topicId: Long, status: StudyStatus): Result<Unit>

    /**
     * Rewrites a topic's title and description. Validation matches addTopic:
     * a blank title fails with
     * [com.xingyun.studytracker.core.model.AppError.Validation.TitleBlank],
     * a missing id fails with
     * [com.xingyun.studytracker.core.model.AppError.TopicNotFound]. A
     * successful edit refreshes the topic's timestamp, keeping "most
     * recently touched first" truthful for every write path.
     */
    suspend fun updateTopicDetails(topicId: Long, title: String, description: String): Result<Unit>

    suspend fun addNote(topicId: Long, content: String): Result<Long>

    /**
     * Deletes a topic together with its notes (atomic, cascading).
     * Fails with [com.xingyun.studytracker.core.model.AppError.TopicNotFound]
     * when the id does not exist.
     */
    suspend fun deleteTopic(topicId: Long): Result<Unit>
}
