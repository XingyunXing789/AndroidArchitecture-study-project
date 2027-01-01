package com.xingyun.studytracker.core.data

import com.xingyun.studytracker.core.database.dao.NoteDao
import com.xingyun.studytracker.core.database.dao.TopicDao
import com.xingyun.studytracker.core.database.entity.NoteEntity
import com.xingyun.studytracker.core.database.entity.TopicEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory fake DAOs for JVM unit tests. They mimic the only Room behaviour
 * the repository depends on: Flow re-emits after writes, and ids are assigned
 * when 0 is passed in.
 */
class FakeTopicDao : TopicDao {
    val topics = MutableStateFlow<List<TopicEntity>>(emptyList())
    var nextId = 1L
    var updateStatusCalls: Int = 0
    var updateDetailsCalls: Int = 0
    var touchCalls: Int = 0
    var deleteCalls: Int = 0

    /** Last string handed to [search]; lets tests assert escaping happened. */
    var lastSearchQuery: String? = null

    override fun observeAll(): Flow<List<TopicEntity>> = topics

    override fun search(query: String): Flow<List<TopicEntity>> {
        lastSearchQuery = query
        // Mimic the real SQL: LIKE with ESCAPE '\' turns "100\%" into the
        // literal text "100%", so strip the escapes before a plain substring
        // match. This keeps the fake honest about what Room would return.
        val needle = query.replace("\\", "").lowercase()
        return topics.map { list ->
            list.filter { entity ->
                entity.title.lowercase().contains(needle) ||
                    entity.description.lowercase().contains(needle)
            }.sortedByDescending { entity -> entity.updatedAtMillis }
        }
    }

    override fun observeById(id: Long): Flow<TopicEntity?> =
        topics.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun insert(topic: TopicEntity): Long {
        val id = if (topic.id == 0L) nextId++ else topic.id
        topics.value = topics.value + topic.copy(id = id)
        return id
    }

    override suspend fun updateStatus(id: Long, status: String, updatedAtMillis: Long): Int {
        updateStatusCalls++
        val current = topics.value
        val index = current.indexOfFirst { it.id == id }
        if (index == -1) return 0
        topics.value = current.toMutableList().also {
            it[index] = it[index].copy(status = status, updatedAtMillis = updatedAtMillis)
        }
        return 1
    }

    override suspend fun touch(id: Long, updatedAtMillis: Long): Int {
        touchCalls++
        val current = topics.value
        val index = current.indexOfFirst { it.id == id }
        if (index == -1) return 0
        topics.value = current.toMutableList().also {
            it[index] = it[index].copy(updatedAtMillis = updatedAtMillis)
        }
        return 1
    }

    override suspend fun updateDetails(
        id: Long,
        title: String,
        description: String,
        updatedAtMillis: Long,
    ): Int {
        updateDetailsCalls++
        val current = topics.value
        val index = current.indexOfFirst { it.id == id }
        if (index == -1) return 0
        topics.value = current.toMutableList().also {
            it[index] = it[index].copy(
                title = title,
                description = description,
                updatedAtMillis = updatedAtMillis,
            )
        }
        return 1
    }

    override suspend fun deleteById(id: Long): Int {
        deleteCalls++
        val current = topics.value
        val remaining = current.filterNot { it.id == id }
        topics.value = remaining
        return current.size - remaining.size
    }
}

class FakeNoteDao : NoteDao {
    val notes = MutableStateFlow<List<NoteEntity>>(emptyList())
    var nextId = 1L
    var insertCalls: Int = 0

    override fun observeByTopic(topicId: Long): Flow<List<NoteEntity>> =
        notes.map { list -> list.filter { it.topicId == topicId } }

    override suspend fun insert(note: NoteEntity): Long {
        insertCalls++
        val id = if (note.id == 0L) nextId++ else note.id
        notes.value = notes.value + note.copy(id = id)
        return id
    }
}
