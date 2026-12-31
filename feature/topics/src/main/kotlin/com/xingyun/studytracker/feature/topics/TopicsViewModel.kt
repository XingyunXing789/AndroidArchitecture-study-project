package com.xingyun.studytracker.feature.topics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingyun.studytracker.core.common.Result
import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.domain.usecase.AddTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.SearchTopicsUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicStatusUseCase
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds the state of the topics screen and is the only place that calls use cases.
 *
 * UDF contract:
 * - UI -> ViewModel: events are plain function calls (onAddTopic, onStatusChange,
 *   onSearchQueryChange).
 * - ViewModel -> UI: a single immutable [StateFlow] of [TopicsUiState].
 *
 * Why the screen never calls a repository directly: the ViewModel is the seam
 * where loading flow state and one-shot error messages are combined into one
 * snapshot that Compose can render deterministically.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TopicsViewModel(
    private val searchTopics: SearchTopicsUseCase,
    private val addTopic: AddTopicUseCase,
    private val updateTopicStatus: UpdateTopicStatusUseCase,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val errorMessage = MutableStateFlow<UiText?>(null)

    /**
     * Active topic list: a blank query follows all topics, any other query
     * follows the search result.
     *
     * flatMapLatest is the important part: when a new keystroke arrives, the
     * previous query's upstream flow is cancelled, so an older, slower query
     * can never overwrite a newer result. The screen only ever reads the
     * resulting list; it does not filter anything itself.
     */
    private val topics: Flow<List<Topic>> =
        searchQuery.flatMapLatest { query -> searchTopics(query) }

    /**
     * Active query + matching topics + transient error channel -> one hot UI state.
     *
     * - combine: folds the three sources into a single snapshot.
     * - stateIn: keeps one shared StateFlow alive while the UI is subscribed,
     *   and stops upstream collection 5s after the screen goes to background.
     */
    val uiState: StateFlow<TopicsUiState> =
        combine(
            topics,
            searchQuery,
            errorMessage,
        ) { list, query, error ->
            TopicsUiState(
                isLoading = false,
                topics = list,
                searchQuery = query,
                errorMessage = error,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TopicsUiState(),
        )

    fun onSearchQueryChange(value: String) {
        searchQuery.value = value
    }

    fun onAddTopic(title: String, description: String) {
        launchWrite { addTopic(title, description) }
    }

    fun onStatusChange(topicId: Long, status: StudyStatus) {
        launchWrite { updateTopicStatus(topicId, status) }
    }

    fun onErrorShown() {
        errorMessage.value = null
    }

    /**
     * Every write goes through here. A failure carries a typed [AppError];
     * it is translated to a [UiText] right at this boundary, so the UI state
     * only ever holds messages the screen can resolve to localized text.
     */
    private fun launchWrite(write: suspend () -> Result<*>) {
        viewModelScope.launch {
            when (val result = write()) {
                is Result.Success -> Unit
                is Result.Error -> errorMessage.value = result.error.toUiText()
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
