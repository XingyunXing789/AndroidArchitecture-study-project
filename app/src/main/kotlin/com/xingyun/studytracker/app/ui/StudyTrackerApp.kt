package com.xingyun.studytracker.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.xingyun.studytracker.app.di.AppContainer
import com.xingyun.studytracker.feature.topicdetail.TopicDetailRoute
import com.xingyun.studytracker.feature.topicdetail.TopicDetailViewModel
import com.xingyun.studytracker.feature.topics.TopicsRoute
import com.xingyun.studytracker.feature.topics.TopicsViewModel

/** Route names in one place, so typos become compile-time references. */
object Routes {
    const val TOPICS = "topics"
    const val ARG_TOPIC_ID = "topicId"
    const val TOPIC_DETAIL = "topic/{$ARG_TOPIC_ID}"

    fun topicDetail(topicId: Long): String = "topic/$topicId"
}

/**
 * Navigation host: the only place that connects feature screens to each other.
 * Features never navigate themselves; they expose callbacks (onTopicClick, onBack).
 */
@Composable
fun StudyTrackerApp(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.TOPICS,
        modifier = modifier,
    ) {
        composable(route = Routes.TOPICS) {
            val viewModel: TopicsViewModel = viewModel(
                factory = AppViewModelFactory.topics(container),
            )
            TopicsRoute(
                viewModel = viewModel,
                onTopicClick = { topicId ->
                    navController.navigate(Routes.topicDetail(topicId))
                },
            )
        }

        composable(
            route = Routes.TOPIC_DETAIL,
            arguments = listOf(
                navArgument(Routes.ARG_TOPIC_ID) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val topicId = backStackEntry.arguments?.getLong(Routes.ARG_TOPIC_ID) ?: 0L
            val viewModel: TopicDetailViewModel = viewModel(
                factory = AppViewModelFactory.topicDetail(container, topicId),
            )
            TopicDetailRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
