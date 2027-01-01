package com.xingyun.studytracker.core.data

import com.xingyun.studytracker.core.common.AppDispatchers
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.common.TimeProvider
import com.xingyun.studytracker.core.common.TransactionRunner
import com.xingyun.studytracker.core.database.entity.TopicEntity
import com.xingyun.studytracker.core.model.AppError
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

    /**
     * JVM stand-in for Room's withTransaction: the fake DAOs have no real
     * transaction manager, so the block simply runs. The production
     * implementation (RoomTransactionRunner) is what provides atomicity.
     */
    private val transactionRunner = object : TransactionRunner {
        override suspend fun <T> run(block: suspend () -> T): T = block()
    }
    private val repository = OfflineFirstTopicRepository(
        topicDao = topicDao,
        noteDao = noteDao,
        timeProvider = timeProvider,
        dispatchers = dispatchers,
        transactionRunner = transactionRunner,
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
    fun `addTopic with blank title returns TitleBlank and writes nothing`() = runTest(testDispatcher) {
        val result = repository.addTopic(title = "  ", description = "")

        assertEquals(Result.Error(AppError.Validation.TitleBlank), result)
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
    fun `searchTopics returns only matching entities mapped to domain models`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(
            TopicEntity(
                id = 1L,
                title = "Kotlin Flow",
                description = "cold streams",
                status = StudyStatus.NOT_STARTED.name,
                updatedAtMillis = FIXED_TIME,
            ),
            TopicEntity(
                id = 2L,
                title = "Room database",
                description = "offline storage",
                status = StudyStatus.DONE.name,
                updatedAtMillis = FIXED_TIME + 1,
            ),
        )

        val topics: List<Topic> = repository.searchTopics("room").first()

        assertEquals(listOf("Room database"), topics.map { it.title })
        assertEquals(StudyStatus.DONE, topics.single().status)
    }

    @Test
    fun `searchTopics escapes LIKE wildcards before the query reaches the DAO`() = runTest(testDispatcher) {
        repository.searchTopics("100%").first()

        assertEquals("100\\%", topicDao.lastSearchQuery)
    }

    @Test
    fun `searching a percent sign matches the literal text only`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(
            TopicEntity(
                id = 1L,
                title = "100% off sale",
                description = "",
                status = StudyStatus.NOT_STARTED.name,
                updatedAtMillis = FIXED_TIME,
            ),
            TopicEntity(
                id = 2L,
                title = "100 days of code",
                description = "",
                status = StudyStatus.NOT_STARTED.name,
                updatedAtMillis = FIXED_TIME + 1,
            ),
        )

        val topics: List<Topic> = repository.searchTopics("100%").first()

        // The fake DAO mimics ESCAPE '\' semantics: without escaping, LIKE
        // would treat "100%" as a prefix match and return both topics.
        assertEquals(listOf("100% off sale"), topics.map { it.title })
    }

    @Test
    fun `updateStatus on a missing topic returns TopicNotFound`() = runTest(testDispatcher) {
        val result = repository.updateStatus(topicId = 99L, status = StudyStatus.DONE)

        assertEquals(Result.Error(AppError.TopicNotFound(99L)), result)
        assertEquals(1, topicDao.updateStatusCalls)
    }

    @Test
    fun `updateTopicDetails rewrites fields and stamps injected time`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(
            TopicEntity(
                id = 3L,
                title = "Old title",
                description = "Old description",
                status = StudyStatus.IN_PROGRESS.name,
                updatedAtMillis = FIXED_TIME - 100,
            ),
        )

        val result = repository.updateTopicDetails(3L, "  New title  ", "  New description ")

        assertTrue(result is Result.Success)
        val stored = topicDao.topics.value.single()
        assertEquals("New title", stored.title)
        assertEquals("New description", stored.description)
        assertEquals(FIXED_TIME, stored.updatedAtMillis)
        assertEquals(StudyStatus.IN_PROGRESS.name, stored.status)
    }

    @Test
    fun `updateTopicDetails with blank title returns TitleBlank without writing`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(
            TopicEntity(
                id = 3L,
                title = "Old title",
                description = "",
                status = StudyStatus.NOT_STARTED.name,
                updatedAtMillis = FIXED_TIME,
            ),
        )

        val result = repository.updateTopicDetails(3L, "   ", "")

        assertEquals(Result.Error(AppError.Validation.TitleBlank), result)
        assertEquals(0, topicDao.updateDetailsCalls)
        assertEquals("Old title", topicDao.topics.value.single().title)
    }

    @Test
    fun `updateTopicDetails on a missing topic returns TopicNotFound`() = runTest(testDispatcher) {
        val result = repository.updateTopicDetails(99L, "New title", "")

        assertEquals(Result.Error(AppError.TopicNotFound(99L)), result)
        assertEquals(1, topicDao.updateDetailsCalls)
    }

    @Test
    fun `addNote with blank content returns NoteBlank without touching storage`() = runTest(testDispatcher) {
        val result = repository.addNote(topicId = 1L, content = "   ")

        assertEquals(Result.Error(AppError.Validation.NoteBlank), result)
        assertEquals(0, noteDao.insertCalls)
        assertEquals(0, topicDao.touchCalls)
    }

    @Test
    fun `addNote bumps the parent topic timestamp and inserts the trimmed note`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(topicEntity(id = 1L, updatedAtMillis = FIXED_TIME - 500))

        val result = repository.addNote(topicId = 1L, content = "  remember this  ")

        assertTrue(result is Result.Success)
        assertEquals(FIXED_TIME, topicDao.topics.value.single().updatedAtMillis)
        assertEquals(1, noteDao.insertCalls)
        assertEquals("remember this", noteDao.notes.value.single().content)
    }

    @Test
    fun `addNote on a missing topic returns TopicNotFound and inserts no orphan note`() =
        runTest(testDispatcher) {
            val result = repository.addNote(topicId = 42L, content = "orphan")

            assertEquals(Result.Error(AppError.TopicNotFound(42L)), result)
            assertEquals(1, topicDao.touchCalls)
            assertEquals(0, noteDao.insertCalls)
        }

    @Test
    fun `deleteTopic removes an existing topic`() = runTest(testDispatcher) {
        topicDao.topics.value = listOf(topicEntity(id = 1L), topicEntity(id = 2L))

        val result = repository.deleteTopic(topicId = 1L)

        assertEquals(Result.Success(Unit), result)
        assertEquals(listOf(2L), topicDao.topics.value.map { it.id })
        assertEquals(1, topicDao.deleteCalls)
    }

    @Test
    fun `deleteTopic on a missing topic returns TopicNotFound`() = runTest(testDispatcher) {
        val result = repository.deleteTopic(topicId = 77L)

        assertEquals(Result.Error(AppError.TopicNotFound(77L)), result)
    }

    private fun topicEntity(id: Long, updatedAtMillis: Long = FIXED_TIME) = TopicEntity(
        id = id,
        title = "Topic $id",
        description = "",
        status = StudyStatus.NOT_STARTED.name,
        updatedAtMillis = updatedAtMillis,
    )

    private companion object {
        const val FIXED_TIME = 1_700_000_000_000L
    }
}
