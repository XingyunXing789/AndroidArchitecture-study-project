package com.xingyun.studytracker.feature.topicdetail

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xingyun.studytracker.core.designsystem.text.asString
import com.xingyun.studytracker.core.designsystem.theme.statusColor
import com.xingyun.studytracker.core.designsystem.theme.statusLabel
import com.xingyun.studytracker.core.model.Note
import com.xingyun.studytracker.core.model.StudyStatus
import com.xingyun.studytracker.core.model.Topic

/** Stateful route for the detail screen. */
@Composable
fun TopicDetailRoute(
    viewModel: TopicDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Navigation is a pure reaction to state: once the topic is deleted the
    // route simply leaves the screen. The ViewModel does not know about
    // NavController, and the screen does not decide when to go back.
    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onBack()
    }

    TopicDetailScreen(
        state = state,
        onBack = onBack,
        onStatusChange = viewModel::onStatusChange,
        onEditTopic = viewModel::onEditTopic,
        onNoteDraftChange = viewModel::onNoteDraftChange,
        onAddNote = viewModel::onAddNote,
        onDelete = viewModel::onDelete,
        onErrorDismiss = viewModel::onErrorShown,
        modifier = modifier,
    )
}

/** Stateless detail screen: renders [state], reports events upward. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailScreen(
    state: TopicDetailUiState,
    onBack: () -> Unit,
    onStatusChange: (StudyStatus) -> Unit,
    onEditTopic: (String, String) -> Unit,
    onNoteDraftChange: (String) -> Unit,
    onAddNote: () -> Unit,
    onDelete: () -> Unit,
    onErrorDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorText = state.errorMessage?.asString()

    LaunchedEffect(errorText) {
        val message = errorText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onErrorDismiss()
    }

    // Confirmation dialog visibility is pure UI state: it never outlives the
    // screen and nothing outside this composable needs to know about it.
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.detail_back)) }
                },
                actions = {
                    if (state.topic != null && !state.isDeleted) {
                        TextButton(onClick = { showEditDialog = true }) {
                            Text(stringResource(R.string.detail_edit))
                        }
                        TextButton(onClick = { showDeleteDialog = true }) {
                            Text(stringResource(R.string.detail_delete))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            state.topic == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.detail_missing),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            else -> TopicDetailContent(
                topic = state.topic,
                notes = state.notes,
                noteDraft = state.noteDraft,
                onStatusChange = onStatusChange,
                onNoteDraftChange = onNoteDraftChange,
                onAddNote = onAddNote,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }

    if (showEditDialog) {
        // Draft fields live inside the dialog: they reset every time it
        // opens (keys derived from the current topic), and the ViewModel
        // only ever sees the confirmed values.
        var editTitle by remember(showEditDialog) { mutableStateOf(state.topic?.title.orEmpty()) }
        var editDescription by remember(showEditDialog) { mutableStateOf(state.topic?.description.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(stringResource(R.string.detail_edit_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text(stringResource(R.string.detail_edit_title_label)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text(stringResource(R.string.detail_edit_description_label)) },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEditDialog = false
                        onEditTopic(editTitle, editDescription)
                    },
                ) { Text(stringResource(R.string.detail_edit_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(stringResource(R.string.detail_edit_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.detail_delete_dialog_title)) },
            text = { Text(stringResource(R.string.detail_delete_dialog_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) { Text(stringResource(R.string.detail_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.detail_delete_cancel))
                }
            },
        )
    }
}

@Composable
private fun TopicDetailContent(
    topic: Topic,
    notes: List<Note>,
    noteDraft: String,
    onStatusChange: (StudyStatus) -> Unit,
    onNoteDraftChange: (String) -> Unit,
    onAddNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = topic.title, style = MaterialTheme.typography.headlineMedium)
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
                            onClick = { onStatusChange(status) },
                            label = { Text(statusLabel(status.name)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = statusColor(status.name).copy(alpha = 0.25f),
                            ),
                        )
                    }
                }
            }
        }

        item(key = "note-input") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = onNoteDraftChange,
                    label = { Text(stringResource(R.string.detail_note_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = onAddNote,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.detail_note_save))
                }
            }
        }

        item(key = "notes-title") {
            Text(
                text = stringResource(R.string.detail_notes_title, notes.size),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (notes.isEmpty()) {
            item(key = "notes-empty") {
                Text(
                    text = stringResource(R.string.detail_notes_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(items = notes, key = { note -> note.id }) { note ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
