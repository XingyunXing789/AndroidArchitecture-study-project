package com.xingyun.studytracker.feature.topics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xingyun.studytracker.core.designsystem.text.asString
import com.xingyun.studytracker.core.designsystem.theme.statusColor
import com.xingyun.studytracker.core.designsystem.theme.statusLabel
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic

/**
 * Stateful route: the only place that knows a [TopicsViewModel] exists.
 * It observes the ViewModel and forwards user events back to it.
 */
@Composable
fun TopicsRoute(
    viewModel: TopicsViewModel,
    onTopicClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TopicsScreen(
        state = state,
        onAddTopic = viewModel::onAddTopic,
        onStatusChange = viewModel::onStatusChange,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onErrorDismiss = viewModel::onErrorShown,
        onTopicClick = onTopicClick,
        modifier = modifier,
    )
}

/**
 * Stateless screen: renders [state] and reports events upward.
 * No repository, no ViewModel, no database types are visible here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicsScreen(
    state: TopicsUiState,
    onAddTopic: (String, String) -> Unit,
    onStatusChange: (Long, StudyStatus) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onErrorDismiss: () -> Unit,
    onTopicClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    // Resource lookup happens here, in composition; the effect only receives
    // the already-resolved String.
    val errorText = state.errorMessage?.asString()

    LaunchedEffect(errorText) {
        val message = errorText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onErrorDismiss()
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.topics_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            AddTopicForm(onAddTopic = onAddTopic)
            Spacer(modifier = Modifier.height(8.dp))

            // Search box is stateless: its text is owned by the ViewModel
            // (state.searchQuery), so it survives rotation and stays in sync
            // with the filtered list.
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text(stringResource(R.string.topics_search_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                state.topics.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (state.searchQuery.isBlank()) {
                            stringResource(R.string.topics_empty)
                        } else {
                            stringResource(R.string.topics_search_empty)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(items = state.topics, key = { topic -> topic.id }) { topic ->
                        TopicCard(
                            topic = topic,
                            onTopicClick = onTopicClick,
                            onStatusChange = onStatusChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddTopicForm(
    onAddTopic: (String, String) -> Unit,
) {
    // Draft text is ephemeral UI state: it belongs to the text fields, not to the
    // domain. Everything that matters (saved topics) lives in the database.
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.add_topic_title_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(R.string.add_topic_description_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onAddTopic(title, description)
                if (title.isNotBlank()) {
                    title = ""
                    description = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.add_topic_button))
        }
    }
}

@Composable
private fun TopicCard(
    topic: Topic,
    onTopicClick: (Long) -> Unit,
    onStatusChange: (Long, StudyStatus) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTopicClick(topic.id) },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = topic.title,
                style = MaterialTheme.typography.titleMedium,
            )
            if (topic.description.isNotBlank()) {
                Text(
                    text = topic.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudyStatus.entries.forEach { status ->
                    FilterChip(
                        selected = topic.status == status,
                        onClick = { onStatusChange(topic.id, status) },
                        label = { Text(statusLabel(status.name)) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            selectedContainerColor = statusColor(status.name).copy(alpha = 0.25f),
                        ),
                    )
                }
            }
        }
    }
}
