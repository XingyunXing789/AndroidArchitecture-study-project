package com.xingyun.studytracker.feature.topicdetail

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
 */
data class TopicDetailUiState(
    val isLoading: Boolean = true,
    val topic: Topic? = null,
    val notes: List<Note> = emptyList(),
    val noteDraft: String = "",
    val errorMessage: String? = null,
)
