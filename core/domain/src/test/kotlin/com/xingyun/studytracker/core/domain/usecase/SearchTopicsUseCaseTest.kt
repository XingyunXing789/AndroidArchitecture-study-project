package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import com.xingyun.studytracker.core.testing.FakeTopicRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTopicsUseCaseTest {
    private val repository = FakeTopicRepository(
        listOf(
            topic(1L, "Kotlin Flow", "cold streams"),
            topic(2L, "Room database", "offline storage"),
        ),
    )
    private val useCase = SearchTopicsUseCase(GetTopicsUseCase(repository), repository)

    @Test
    fun `blank query returns every topic without calling search`() = runTest {
        val result = useCase("   ").first()

        assertEquals(2, result.size)
        assertEquals(0, repository.searchCalls)
    }

    @Test
    fun `query is trimmed and delegated to the repository search`() = runTest {
        val result = useCase("  kotlin  ").first()

        assertEquals(listOf("Kotlin Flow"), result.map { it.title })
        assertEquals(1, repository.searchCalls)
    }

    private fun topic(id: Long, title: String, description: String) = Topic(
        id = id,
        title = title,
        description = description,
        status = StudyStatus.NOT_STARTED,
        updatedAtMillis = 1_000L + id,
    )
}
