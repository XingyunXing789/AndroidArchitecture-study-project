package com.xingyun.studytracker.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.xingyun.studytracker.core.database.entity.TopicEntity
import kotlinx.coroutines.flow.Flow

/**
 * Read operations return [Flow]: Room re-emits a new list whenever the
 * underlying table changes. That is what makes the database the single
 * source of truth - nobody has to "refresh" the UI manually.
 */
@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY updated_at_millis DESC")
    fun observeAll(): Flow<List<TopicEntity>>

    /**
     * Case-insensitive substring search over title and description.
     *
     * SQLite LIKE is case-insensitive for ASCII letters, and because the
     * result is a Flow, the list re-emits whenever the table changes while a
     * query is active. Characters % and _ typed by the user act as LIKE
     * wildcards; that is acceptable for a local single-user search and is
     * stated here instead of being hidden.
     */
    @Query(
        """
        SELECT * FROM topics
        WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'
        ORDER BY updated_at_millis DESC
        """,
    )
    fun search(query: String): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE id = :id")
    fun observeById(id: Long): Flow<TopicEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(topic: TopicEntity): Long

    /**
     * Returns the number of updated rows (0 when [id] does not exist),
     * so callers can detect a missing topic without a separate SELECT.
     */
    @Query("UPDATE topics SET status = :status, updated_at_millis = :updatedAtMillis WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAtMillis: Long): Int

    /**
     * Bumps updated_at_millis without changing anything else. Used when a
     * child row (a note) changes, so "recently touched topics first" stays
     * truthful. Returns the number of updated rows (0 = topic does not exist).
     */
    @Query("UPDATE topics SET updated_at_millis = :updatedAtMillis WHERE id = :id")
    suspend fun touch(id: Long, updatedAtMillis: Long): Int

    /**
     * Deletes a topic. Notes are removed by the ON DELETE CASCADE foreign key
     * declared on NoteEntity, so no orphan rows can survive. Returns the
     * number of deleted rows (0 = topic does not exist).
     */
    @Query("DELETE FROM topics WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
