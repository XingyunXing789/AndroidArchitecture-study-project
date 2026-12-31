package com.xingyun.studytracker.core.model

/**
 * A study topic the user wants to learn.
 *
 * Invariants:
 * - Immutable: every change produces a new instance via [copy].
 * - [id] is a stable identity; the same topic always keeps the same id.
 * - [title] is never blank.
 */
data class Topic(
    val id: Long,
    val title: String,
    val description: String,
    val status: StudyStatus,
    val updatedAtMillis: Long,
) {
    init {
        require(title.isNotBlank()) { "Topic title must not be blank" }
    }
}
