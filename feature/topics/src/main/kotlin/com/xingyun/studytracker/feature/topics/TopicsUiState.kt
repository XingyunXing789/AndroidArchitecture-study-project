package com.xingyun.studytracker.feature.topics

import com.xingyun.studytracker.core.model.Topic

/**
 * The one and only state the topics screen renders.
 *
 * Invariants:
 * - Immutable snapshot. The UI never mutates it; it only reads fields.
 * - [isLoading] is true only until the first database emission arrives.
 * - [topics] already reflects [searchQuery]: filtering happens upstream in the
 *   ViewModel, the screen never filters a list itself.
 * - [errorMessage] is a one-shot message: once shown, the UI calls
 *   onErrorShown() and the ViewModel clears it.
 */
data class TopicsUiState(
    val isLoading: Boolean = true,
    val topics: List<Topic> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: String? = null,
)
