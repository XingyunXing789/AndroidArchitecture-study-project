package com.xingyun.studytracker.feature.topicdetail

import com.xingyun.studytracker.core.designsystem.text.UiText
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.Topic

/**
 * Single snapshot rendered by the topic detail screen.
 *
 * Invariants:
 * - [topic] == null with [isLoading] == false means "topic does not exist".
 * - [noteDraft] is the in-progress note text; it lives in the ViewModel so it
 *   survives configuration changes (rotation) like the rest of the screen state.
 * - [errorMessage] is one-shot; cleared via onErrorShown().
 * - [isDeleted] flips to true after a successful delete; the route observes it
 *   and navigates back. It is state, not a callback, so navigation stays a
 *   pure reaction to the snapshot (UDF) and the ViewModel never knows about
 *   NavController.
 */
data class TopicDetailUiState(
    val isLoading: Boolean = true,
    val topic: Topic? = null,
    val notes: List<Note> = emptyList(),
    val noteDraft: String = "",
    val errorMessage: UiText? = null,
    val isDeleted: Boolean = false,
)
