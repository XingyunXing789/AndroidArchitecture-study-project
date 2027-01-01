package com.xingyun.studytracker.feature.topicdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.domain.usecase.AddNoteUseCase
import com.xingyun.studytracker.core.domain.usecase.DeleteTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveNotesUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicDetailsUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicStatusUseCase
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State holder for one topic and its notes.
 *
 * Sources merged into one immutable state:
 * 1. [ObserveTopicUseCase]  - the topic row (Flow)
 * 2. [ObserveNotesUseCase]  - the note list (Flow)
 * 3. local [noteDraft] / [errorMessage] - transient input and error channel
 * 4. local [isDeleted] - one-way flag set after a successful delete; the route
 *    observes it and leaves the screen
 */
class TopicDetailViewModel(
    private val topicId: Long,
    private val observeTopic: ObserveTopicUseCase,
    private val observeNotes: ObserveNotesUseCase,
    private val updateTopicStatus: UpdateTopicStatusUseCase,
    private val updateTopicDetails: UpdateTopicDetailsUseCase,
    private val addNote: AddNoteUseCase,
    private val deleteTopic: DeleteTopicUseCase,
) : ViewModel() {

    private val noteDraft = MutableStateFlow("")
    private val errorMessage = MutableStateFlow<UiText?>(null)
    private val isDeleted = MutableStateFlow(false)

    private val content: Flow<Pair<Topic?, List<Note>>> =
        combine(
            observeTopic(topicId),
            observeNotes(topicId),
        ) { topic, notes -> topic to notes }

    val uiState: StateFlow<TopicDetailUiState> =
        combine(
            content,
            noteDraft,
            errorMessage,
            isDeleted,
        ) { (topic, notes), draft, error, deleted ->
            TopicDetailUiState(
                isLoading = false,
                topic = topic,
                notes = notes,
                noteDraft = draft,
                errorMessage = error,
                isDeleted = deleted,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TopicDetailUiState(),
        )

    fun onNoteDraftChange(value: String) {
        noteDraft.value = value
    }

    fun onAddNote() {
        val content = noteDraft.value
        viewModelScope.launch {
            when (val result = addNote(topicId, content)) {
                is Result.Success -> noteDraft.value = ""
                is Result.Error -> errorMessage.value = result.error.toUiText()
            }
        }
    }

    fun onStatusChange(status: StudyStatus) {
        viewModelScope.launch {
            when (val result = updateTopicStatus(topicId, status)) {
                is Result.Success -> Unit
                is Result.Error -> errorMessage.value = result.error.toUiText()
            }
        }
    }

    /**
     * Applies an edit from the edit dialog. The dialog owns its draft fields
     * as local UI state; only the confirmed values reach the ViewModel. On
     * success there is nothing to store - the database Flow re-emits the
     * updated topic and the screen redraws.
     */
    fun onEditTopic(title: String, description: String) {
        viewModelScope.launch {
            when (val result = updateTopicDetails(topicId, title, description)) {
                is Result.Success -> Unit
                is Result.Error -> errorMessage.value = result.error.toUiText()
            }
        }
    }

    /**
     * Deletes the topic and its notes. On success [TopicDetailUiState.isDeleted]
     * becomes true and the route navigates back; the ViewModel never talks to
     * navigation itself.
     */
    fun onDelete() {
        viewModelScope.launch {
            when (val result = deleteTopic(topicId)) {
                is Result.Success -> isDeleted.value = true
                is Result.Error -> errorMessage.value = result.error.toUiText()
            }
        }
    }

    fun onErrorShown() {
        errorMessage.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
