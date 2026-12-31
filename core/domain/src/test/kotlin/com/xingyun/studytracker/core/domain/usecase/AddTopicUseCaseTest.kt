package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.model.AppError
import com.xingyun.studytracker.core.testing.FakeTopicRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddTopicUseCaseTest {
    private val repository = FakeTopicRepository()
    private val useCase = AddTopicUseCase(repository)

    @Test
    fun `blank title is rejected before touching the repository`() = runTest {
        val result = useCase(title = "", description = "anything")

        assertEquals(Result.Error(AppError.Validation.TitleBlank), result)
        assertEquals(0, repository.addTopicCalls)
    }

    @Test
    fun `valid topic is delegated exactly once`() = runTest {
        val result = useCase(title = "Clean Architecture", description = "layers")

        assertTrue(result is Result.Success)
        assertEquals(1, repository.addTopicCalls)
    }
}
