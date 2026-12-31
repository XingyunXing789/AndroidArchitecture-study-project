package com.xingyun.studytracker.core.model

/**
 * A free-form note attached to a single [Topic].
 *
 * Invariants:
 * - Immutable.
 * - [topicId] refers to an existing topic (owned by the caller / database).
 * - [content] is never blank.
 */
data class Note(
    val id: Long,
    val topicId: Long,
    val content: String,
    val createdAtMillis: Long,
) {
    init {
        require(content.isNotBlank()) { "Note content must not be blank" }
    }
}
