package com.xingyun.studytracker.app.di

import android.content.Context
import com.xingyun.studytracker.core.common.AppDispatchers
import com.xingyun.studytracker.core.common.DefaultAppDispatchers
import com.xingyun.studytracker.core.common.SystemTimeProvider
import com.xingyun.studytracker.core.common.TimeProvider
import com.xingyun.studytracker.core.data.OfflineFirstTopicRepository
import com.xingyun.studytracker.core.database.RoomTransactionRunner
import com.xingyun.studytracker.core.database.StudyDatabase
import com.xingyun.studytracker.core.database.createStudyDatabase
import com.xingyun.studytracker.core.domain.repository.TopicRepository
import com.xingyun.studytracker.core.domain.usecase.AddNoteUseCase
import com.xingyun.studytracker.core.domain.usecase.AddTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.DeleteTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicDetailsUseCase
import com.xingyun.studytracker.core.domain.usecase.GetTopicsUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveNotesUseCase
import com.xingyun.studytracker.core.domain.usecase.ObserveTopicUseCase
import com.xingyun.studytracker.core.domain.usecase.SearchTopicsUseCase
import com.xingyun.studytracker.core.domain.usecase.UpdateTopicStatusUseCase

/**
 * Manual dependency injection container: the ONLY place that knows how the
 * object graph is assembled.
 *
 * Why manual DI instead of Hilt in this phase:
 * - Every dependency is visible in one small file; you can trace the whole app.
 * - ViewModels depend on use case classes, use cases depend on the
 *   [TopicRepository] port, and only this container decides that the
 *   implementation is [OfflineFirstTopicRepository] backed by Room.
 *
 * Everything is lazy: nothing is created until first use.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: StudyDatabase by lazy { createStudyDatabase(appContext) }
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
    private val timeProvider: TimeProvider = SystemTimeProvider()

    private val topicRepository: TopicRepository by lazy {
        OfflineFirstTopicRepository(
            topicDao = database.topicDao(),
            noteDao = database.noteDao(),
            timeProvider = timeProvider,
            dispatchers = dispatchers,
            // Room's withTransaction, hidden behind the TransactionRunner
            // interface so :core:data never imports Room.
            transactionRunner = RoomTransactionRunner(database),
        )
    }

    val getTopicsUseCase: GetTopicsUseCase by lazy { GetTopicsUseCase(topicRepository) }
    val searchTopicsUseCase: SearchTopicsUseCase by lazy {
        SearchTopicsUseCase(getTopicsUseCase, topicRepository)
    }
    val observeTopicUseCase: ObserveTopicUseCase by lazy { ObserveTopicUseCase(topicRepository) }
    val observeNotesUseCase: ObserveNotesUseCase by lazy { ObserveNotesUseCase(topicRepository) }
    val addTopicUseCase: AddTopicUseCase by lazy { AddTopicUseCase(topicRepository) }
    val updateTopicStatusUseCase: UpdateTopicStatusUseCase by lazy { UpdateTopicStatusUseCase(topicRepository) }
    val addNoteUseCase: AddNoteUseCase by lazy { AddNoteUseCase(topicRepository) }
    val deleteTopicUseCase: DeleteTopicUseCase by lazy { DeleteTopicUseCase(topicRepository) }
    val updateTopicDetailsUseCase: UpdateTopicDetailsUseCase by lazy { UpdateTopicDetailsUseCase(topicRepository) }
}
