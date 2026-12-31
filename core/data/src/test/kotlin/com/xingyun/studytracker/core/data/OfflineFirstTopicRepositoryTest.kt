package com.xingyun.studytracker.core.data

import com.xingyun.studytracker.core.common.AppDispatchers
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.common.TimeProvider
import com.xingyun.studytracker.core.database.entity.TopicEntity
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstTopicRepositoryTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : AppDispatchers {
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
        override val main: CoroutineDispatcher = testDispatcher
    }
    private val topicDao = FakeTopicDao()
    private val noteDao = FakeNoteDao()
    private val timeProvider = TimeProvider { FIXED_TIME }
    private val repository = OfflineFirstTopicRepository(
        topicDao = topicDao,
        noteDao = noteDao,
        timeProvider = timeProvider,
        dispatchers = dispatchers,
    )

    @Test
    fun `addTopic starts NOT_STARTED and stamps injected time`() = runTest(testDispatcher) {
        val result = repository.addTopic(title = "  Room  ", description = "  offline first ")

        assertTrue(result is Result.Success)
        val stored = topicDao.topics.value.single()
        assertEquals("Room", stored.title)
        assertEquals("offline first", stored.description)
        assertEquals(StudyStatus.NOT_STARTED.name, stored.status)
        assertEquals(FIXED_TIME, stored.updatedAtMillis)
    }

    @Test
    fun `addTopic with blank title fails with Error and writes nothing`() = runTest(testDispatcher) {
        val result = repository.addTopic(title = "  ", description = "")

        assertTrue(result is Result.Error)
        assertTrue(topicDao.topics.value.isEmpty())
    }

    @Test
    fun `observeTopics maps entities to domain models`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(
            TopicEntity(
                id = 7L,
                title = "Compose",
                description = "UDF",
                status = StudyStatus.IN_PROGRESS.name,
                updatedAtMillis = FIXED_TIME,
            ),
        )

        val topics: List<Topic> = repository.observeTopics().first()

        assertEquals(1, topics.size)
        assertEquals(StudyStatus.IN_PROGRESS, topics.single().status)
        assertEquals("Compose", topics.single().title)
    }

    @Test
    fun `updateStatus on a missing topic returns Error`() = runTest(testDispatcher) {
        val result = repository.updateStatus(topicId = 99L, status = StudyStatus.DONE)

        assertTrue(result is Result.Error)
        assertEquals(1, topicDao.updateStatusCalls)
    }

    @Test
    fun `addNote with blank content is rejected by the model invariant`() = runTest(testDispatcher) {
        val result = repository.addNote(topicId = 1L, content = "   ")

        assertTrue(result is Result.Error)
        assertEquals(0, noteDao.insertCalls)
    }

    private companion object {
        const val FIXED_TIME = 1_700_000_000_000L
    }
}
