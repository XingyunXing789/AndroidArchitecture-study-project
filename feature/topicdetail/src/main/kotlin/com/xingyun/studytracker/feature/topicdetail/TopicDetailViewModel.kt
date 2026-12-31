package com.xingyun.studytracker.feature.topicdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.usecase.AddNoteUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveNotesUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveTopicUseCase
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
 * Three sources are merged into one immutable state:
 * 1. [ObserveTopicUseCase]  - the topic row (Flow)
 * 2. [ObserveNotesUseCase]  - the note list (Flow)
 * 3. local [noteDraft] / [errorMessage] - transient input and error channel
 */
class TopicDetailViewModel(
    private val topicId: Long,
    private val observeTopic: ObserveTopicUseCase,
    private val observeNotes: ObserveNotesUseCase,
    private val updateTopicStatus: UpdateTopicStatusUseCase,
    private val addNote: AddNoteUseCase,
) : ViewModel() {

    private val noteDraft = MutableStateFlow("")
    private val errorMessage = MutableStateFlow<String?>(null)

    private val content: Flow<Pair<Topic?, List<Note>>> =
        combine(
            observeTopic(topicId),
            observeNotes(topicId),
        ) { topic, notes -> topic to notes }

    val uiState: StateFlow<TopicDetailUiState> =
        combine(content, noteDraft, errorMessage) { (topic, notes), draft, error ->
            TopicDetailUiState(
                isLoading = false,
                topic = topic,
                notes = notes,
                noteDraft = draft,
                errorMessage = error,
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
                is Result.Error -> {
                    errorMessage.value = result.throwable.message ?: "Something went wrong"
                }
            }
        }
    }

    fun onStatusChange(status: StudyStatus) {
        viewModelScope.launch {
            when (val result = updateTopicStatus(topicId, status)) {
                is Result.Success -> Unit
                is Result.Error -> {
                    errorMessage.value = result.throwable.message ?: "Something went wrong"
                }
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
