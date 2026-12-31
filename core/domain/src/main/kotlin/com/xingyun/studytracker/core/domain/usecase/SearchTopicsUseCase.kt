package com.xingyun.studytracker.core.domain.usecase

import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.model.Topic
import kotlinx.coroutines.flow.Flow

/**
 * Observes topics filtered by a free-text query.
 *
 * Rules:
 * - The query is trimmed once, here, so whitespace never reaches SQL.
 * - A blank query means "no filter" and returns every topic through
 *   [GetTopicsUseCase], so the UI needs no special case for an empty box.
 * - Delegation goes through the [TopicRepository] port; the SQL that actually
 *   runs lives behind it and can change without touching this class.
 */
class SearchTopicsUseCase(
    private val getTopics: GetTopicsUseCase,
    private val repository: TopicRepository,
) {
    operator fun invoke(query: String): Flow<List<Topic>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) getTopics() else repository.searchTopics(trimmed)
    }
}
