package com.xingyun.studytracker.feature.topicdetail

import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.domain.usecase.AddNoteUseCase
import com.xingyun.studytracker.core.domain.usecase.DeleteTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicDetailsUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveNotesUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveTopicUseCase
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
class TopicDetailViewModelTest {
    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModelFor(repository: FakeTopicRepository, topicId: Long = 1L): TopicDetailViewModel =
        TopicDetailViewModel(
            topicId = topicId,
            observeTopic = ObserveTopicUseCase(repository),
            observeNotes = ObserveNotesUseCase(repository),
            updateTopicStatus = UpdateTopicStatusUseCase(repository),
            updateTopicDetails = UpdateTopicDetailsUseCase(repository),
            addNote = AddNoteUseCase(repository),
            deleteTopic = DeleteTopicUseCase(repository),
        )

    @Test
    fun `uiState exposes the topic and its notes`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Kotlin")))
        repository.addNote(1L, "First note")
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Kotlin", state.topic?.title)
        assertEquals(listOf("First note"), state.notes.map { it.content })
        assertNull(state.errorMessage)
        collector.cancel()
    }

    @Test
    fun `missing topic resolves to null after loading`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(emptyList())
        val viewModel = viewModelFor(repository, topicId = 99L)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.topic)
        collector.cancel()
    }

    @Test
    fun `onAddNote saves the draft and clears it`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Kotlin")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onNoteDraftChange("Remember Flow is cold")
        advanceUntilIdle()
        assertEquals("Remember Flow is cold", viewModel.uiState.value.noteDraft)

        viewModel.onAddNote()
        advanceUntilIdle()

        assertEquals(1, repository.addNoteCalls)
        assertEquals("", viewModel.uiState.value.noteDraft)
        assertEquals(listOf("Remember Flow is cold"), viewModel.uiState.value.notes.map { it.content })
        collector.cancel()
    }

    @Test
    fun `blank note surfaces an error, keeps the draft and is not saved`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Kotlin")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onNoteDraftChange("   ")
        viewModel.onAddNote()
        advanceUntilIdle()

        assertEquals(0, repository.addNoteCalls)
        assertEquals(UiText.Resource(R.string.error_note_blank), viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.notes.isEmpty())
        assertEquals("   ", viewModel.uiState.value.noteDraft)

        viewModel.onErrorShown()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
        collector.cancel()
    }

    @Test
    fun `onStatusChange updates the topic`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Kotlin")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onStatusChange(StudyStatus.IN_PROGRESS)
        advanceUntilIdle()

        assertEquals(StudyStatus.IN_PROGRESS, viewModel.uiState.value.topic?.status)
        collector.cancel()
    }

    @Test
    fun `onDelete removes the topic and flips isDeleted so the route can leave`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Kotlin")))
        repository.addNote(1L, "A note that must go with the topic")
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onDelete()
        advanceUntilIdle()

        assertEquals(1, repository.deleteCalls)
        assertTrue(viewModel.uiState.value.isDeleted)
        assertNull(viewModel.uiState.value.topic)
        assertTrue(viewModel.uiState.value.notes.isEmpty())
        collector.cancel()
    }

    @Test
    fun `onDelete on a missing topic keeps isDeleted false and reports not-found`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(emptyList())
        val viewModel = viewModelFor(repository, topicId = 99L)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onDelete()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDeleted)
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

    @Test
    fun `onEditTopic persists the new details and the state re-emits them`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Old title")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEditTopic("New title", "New description")
        advanceUntilIdle()

        assertEquals(1, repository.updateDetailsCalls)
        assertEquals("New title", viewModel.uiState.value.topic?.title)
        assertEquals("New description", viewModel.uiState.value.topic?.description)
        assertNull(viewModel.uiState.value.errorMessage)
        collector.cancel()
    }

    @Test
    fun `onEditTopic with blank title reports TitleBlank and keeps old values`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(listOf(topic(1L, "Old title")))
        val viewModel = viewModelFor(repository)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEditTopic("   ", "")
        advanceUntilIdle()

        assertEquals(0, repository.updateDetailsCalls)
        assertEquals(UiText.Resource(R.string.error_title_blank), viewModel.uiState.value.errorMessage)
        assertEquals("Old title", viewModel.uiState.value.topic?.title)
        collector.cancel()
    }

    @Test
    fun `onEditTopic on a missing topic reports not-found`() = runTest(mainDispatcher) {
        val repository = FakeTopicRepository(emptyList())
        val viewModel = viewModelFor(repository, topicId = 99L)

        val collector = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEditTopic("New title", "")
        advanceUntilIdle()

        assertEquals(UiText.Resource(R.string.error_topic_not_found), viewModel.uiState.value.errorMessage)
        collector.cancel()
    }
}
