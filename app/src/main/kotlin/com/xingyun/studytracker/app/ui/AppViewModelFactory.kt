package com.xingyun.studytracker.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.xingyun.studytracker.app.di.AppContainer
import com.xingyun.studytracker.feature.topicdetail.TopicDetailViewModel
import com.xingyun.studytracker.feature.topics.TopicsViewModel

/**
 * ViewModel factories live in :app because features must not know the DI
 * container. Each factory maps constructor parameters to container entries;
 * the feature modules only declare what they need.
 *
 * Note: a ViewModel is always created through a factory, never with `new` from
 * a composable, so the ViewModelStore (and configuration-change survival) works.
 */
object AppViewModelFactory {

    fun topics(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TopicsViewModel(
                searchTopics = container.searchTopicsUseCase,
                addTopic = container.addTopicUseCase,
                updateTopicStatus = container.updateTopicStatusUseCase,
            )
        }
    }

    fun topicDetail(
        container: AppContainer,
        topicId: Long,
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TopicDetailViewModel(
                topicId = topicId,
                observeTopic = container.observeTopicUseCase,
                observeNotes = container.observeNotesUseCase,
                updateTopicStatus = container.updateTopicStatusUseCase,
                updateTopicDetails = container.updateTopicDetailsUseCase,
                addNote = container.addNoteUseCase,
                deleteTopic = container.deleteTopicUseCase,
            )
        }
    }
}
