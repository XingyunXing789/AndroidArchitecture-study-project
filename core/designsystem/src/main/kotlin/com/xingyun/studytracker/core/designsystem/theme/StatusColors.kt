package com.xingyun.studytracker.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.xingyun.studytracker.core.designsystem.R
import androidx.compose.ui.res.stringResource

/**
 * Maps a study status name to its badge color.
 *
 * Why a String key: :core:designsystem must not depend on :core:model, otherwise
 * the theme would know about business concepts. Callers pass status.name.
 */
@Composable
fun statusColor(statusName: String): Color = when (statusName) {
    "IN_PROGRESS" -> StatusInProgress
    "DONE" -> StatusDone
    else -> StatusNotStarted
}

/** Human readable label for a status name, kept next to its color. */
@Composable
fun statusLabel(statusName: String): String = when (statusName) {
    "IN_PROGRESS" -> stringResource(R.string.status_in_progress)
    "DONE" -> stringResource(R.string.status_done)
    else -> stringResource(R.string.status_not_started)
}
