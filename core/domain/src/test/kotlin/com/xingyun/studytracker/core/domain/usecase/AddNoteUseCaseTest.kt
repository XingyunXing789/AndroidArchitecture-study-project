package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.model.AppError
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import com.xingyun.studytracker.core.testing.FakeTopicRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddNoteUseCaseTest {
    private val repository = FakeTopicRepository(
        listOf(Topic(1L, "Kotlin", "", StudyStatus.NOT_STARTED, 1_000L)),
    )
    private val useCase = AddNoteUseCase(repository)

    @Test
    fun `blank note is rejected before touching the repository`() = runTest {
        val result = useCase(topicId = 1L, content = "   ")

        assertEquals(Result.Error(AppError.Validation.NoteBlank), result)
        assertEquals(0, repository.addNoteCalls)
    }

    @Test
    fun `valid note is trimmed and delegated`() = runTest {
        val result = useCase(topicId = 1L, content = "  remember this  ")

        assertTrue(result is Result.Success)
        assertEquals(1, repository.addNoteCalls)
    }
}
