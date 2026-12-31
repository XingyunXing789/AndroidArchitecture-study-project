package com.xingyun.studytracker.feature.topics

import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.domain.usecase.AddTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.GetTopicsUseCase
import com.xingyun.studytracker.core.domain.usecase.SearchTopicsUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicStatusUseCase
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import com.xingyun.studytracker.core.testing.FakeTopicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TopicsViewModelTest {
    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModelFor(repository: FakeTopicRepository): TopicsViewModel =
        TopicsViewModel(
            searchTopics = SearchTopicsUseCase(GetTopicsUseCase(repository), repository),
            addTopic = AddTopicUseCase(repository),
            updateTopicStatus = UpdateTopicStatusUseCase(repository),
        )

    @Test
    fun `uiState exposes repository topics and stops loading`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Kotlin Flow")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Kotlin Flow"), state.topics.map { it.title })
        assertNull(state.errorMessage)
        collector.cancel()
    }

    @Test
    fun `onAddTopic saves a valid topic`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository()
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onAddTopic("Room", "Learn the database layer")
        advanceUntilIdle()

        assertEquals(1, repository.addTopicCalls)
        assertEquals(listOf("Room"), viewModel.uiState.value.topics.map { it.title })
        collector.cancel()
    }

    @Test
    fun `blank title surfaces an error and never reaches the repository`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository()
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onAddTopic("   ", "no title")
        advanceUntilIdle()

        assertEquals(0, repository.addTopicCalls)
        assertEquals(UiText.Resource(R.string.error_title_blank), viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.topics.isEmpty())

        viewModel.onErrorShown()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
        collector.cancel()
    }

    @Test
    fun `onStatusChange updates the topic status through the use case`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Compose")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onStatusChange(1L, StudyStatus.DONE)
        advanceUntilIdle()

        assertEquals(StudyStatus.DONE, viewModel.uiState.value.topics.single().status)
        collector.cancel()
    }

    @Test
    fun `onSearchQueryChange filters topics and a blank query restores the full list`() =
        runTest(mainDispatcher) {
            val repository = FakeTopicRepository(
                listOf(
                    topic(1L, "Kotlin Flow"),
                    topic(2L, "Room database"),
                ),
            )
            val viewModel = viewModelFor(repository)

            val collector = backgroundScope.launch { viewModel.uiState.collect { } }
            advanceUntilIdle()

            viewModel.onSearchQueryChange("room")
            advanceUntilIdle()

            assertEquals("room", viewModel.uiState.value.searchQuery)
            assertEquals(listOf("Room database"), viewModel.uiState.value.topics.map { it.title })

            viewModel.onSearchQueryChange("")
            advanceUntilIdle()

            assertEquals("", viewModel.uiState.value.searchQuery)
            assertEquals(2, viewModel.uiState.value.topics.size)
            collector.cancel()
        }

    @Test
    fun `status change on a missing topic surfaces the localized not-found message`() =
        runTest(mainDispatcher) {
            val repository = FakeTopicRepository()
            val viewModel = viewModelFor(repository)

            val collector = backgroundScope.launch { viewModel.uiState.collect { } }
            advanceUntilIdle()

            viewModel.onStatusChange(99L, StudyStatus.DONE)
            advanceUntilIdle()

            assertEquals(
                UiText.Resource(R.string.error_topic_not_found),
                viewModel.uiState.value.errorMessage,
            )
            collector.cancel()
        }

    private fun topic(id: Long, title: String) = Topic(
        id = id,
        title = title,
        description = "",
        status = StudyStatus.NOT_STARTED,
        updatedAtMillis = 1_000L + id,
    )
}
