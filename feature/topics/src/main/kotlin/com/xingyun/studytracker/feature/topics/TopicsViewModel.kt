package com.xingyun.studytracker.feature.topics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.domain.usecase.AddTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.GetTopicsUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicStatusUseCase
import com.xingyun.studytracker.core.model.StudyStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds the state of the topics screen and is the only place that calls use cases.
 *
 * UDF contract:
 * - UI -> ViewModel: events are plain function calls (onAddTopic, onStatusChange).
 * - ViewModel -> UI: a single immutable [StateFlow] of [TopicsUiState].
 *
 * Why the screen never calls a repository directly: the ViewModel is the seam
 * where loading flow state and one-shot error messages are combined into one
 * snapshot that Compose can render deterministically.
 */
class TopicsViewModel(
    private val getTopics: GetTopicsUseCase,
    private val addTopic: AddTopicUseCase,
    private val updateTopicStatus: UpdateTopicStatusUseCase,
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)

    /**
     * Cold database flow + transient error channel -> one hot UI state.
     *
     * - map: first emission flips isLoading to false.
     * - combine: folds the error channel into the snapshot.
     * - stateIn: keeps one shared StateFlow alive while the UI is subscribed,
     *   and stops upstream collection 5s after the screen goes to background.
     */
    val uiState: StateFlow<TopicsUiState> =
        combine(
            getTopics().map { topics -> TopicsUiState(isLoading = false, topics = topics) },
            errorMessage,
        ) { loaded, error ->
            loaded.copy(errorMessage = error)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TopicsUiState(),
        )

    fun onAddTopic(title: String, description: String) {
        launchWrite { addTopic(title, description) }
    }

    fun onStatusChange(topicId: Long, status: StudyStatus) {
        launchWrite { updateTopicStatus(topicId, status) }
    }

    fun onErrorShown() {
        errorMessage.value = null
    }

    private fun launchWrite(write: suspend () -> Result<*>) {
        viewModelScope.launch {
            when (val result = write()) {
                is Result.Success -> Unit
                is Result.Error -> {
                    errorMessage.value = result.throwable.message ?: "Something went wrong"
                }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
