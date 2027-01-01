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

class UpdateTopicDetailsUseCaseTest {

    private val repository = FakeTopicRepository(
        listOf(Topic(1L, "Kotlin", "Basics", StudyStatus.NOT_STARTED, 1_000L)),
    )
    private val useCase = UpdateTopicDetailsUseCase(repository)

    @Test
    fun `invokes the port with trimmed values`() = runTest {
        val result = useCase(1L, "  Compose  ", "  UI toolkit ")

        assertTrue(result is Result.Success)
        assertEquals(1, repository.updateDetailsCalls)
        val stored = repository.observeTopic(1L).first()
        assertEquals("Compose", stored?.title)
        assertEquals("UI toolkit", stored?.description)
    }

    @Test
    fun `blank title is rejected and never reaches the repository`() = runTest {
        val result = useCase(1L, "   ", "")

        assertEquals(Result.Error(AppError.Validation.TitleBlank), result)
        assertEquals(0, repository.updateDetailsCalls)
    }

    @Test
    fun `missing topic surfaces TopicNotFound`() = runTest {
        val result = useCase(99L, "New title", "")

        assertEquals(Result.Error(AppError.TopicNotFound(99L)), result)
    }
}
