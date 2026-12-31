package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.model.AppError
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import com.xingyun.studytracker.core.testing.FakeTopicRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteTopicUseCaseTest {

    @Test
    fun `deleting an existing topic delegates once and removes it from the source of truth`() = runTest {
        val repository = FakeTopicRepository(
            listOf(Topic(1L, "Kotlin", "", StudyStatus.NOT_STARTED, 1_000L)),
        )
        val useCase = DeleteTopicUseCase(repository)

        val result = useCase(1L)

        assertTrue(result is Result.Success)
        assertEquals(1, repository.deleteCalls)
        assertEquals(emptyList<Topic>(), repository.observeTopics().first())
    }

    @Test
    fun `deleting a missing topic reports TopicNotFound`() = runTest {
        val repository = FakeTopicRepository()
        val useCase = DeleteTopicUseCase(repository)

        val result = useCase(99L)

        assertEquals(Result.Error(AppError.TopicNotFound(99L)), result)
    }
}
