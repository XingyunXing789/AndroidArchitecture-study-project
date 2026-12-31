package com.xingyun.studytracker.feature.topics

import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.model.Topic

/**
 * The one and only state the topics screen renders.
 *
 * Invariants:
 * - Immutable snapshot. The UI never mutates it; it only reads fields.
 * - [isLoading] is true only until the first database emission arrives.
 * - [topics] already reflects [searchQuery]: filtering happens upstream in the
 *   ViewModel, the screen never filters a list itself.
 * - [errorMessage] is a one-shot, not-yet-resolved message: once shown, the UI
 *   calls onErrorShown() and the ViewModel clears it. It is a [UiText] so the
 *   ViewModel never touches Android resources.
 */
data class TopicsUiState(
    val isLoading: Boolean = true,
    val topics: List<Topic> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: UiText? = null,
)
