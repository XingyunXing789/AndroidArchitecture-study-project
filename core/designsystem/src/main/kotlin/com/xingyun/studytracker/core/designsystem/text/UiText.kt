package com.xingyun.studytracker.core.designsystem.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * A piece of text that may only become a String once it is rendered.
 *
 * Why: ViewModels must not read Android resources (they are plain state
 * holders and must stay unit-testable on the JVM), but they still need to
 * report *which* message to show. A [UiText] is that deferred decision:
 * - [Resource] points at a string resource (localizable, testable by id),
 * - [Plain] carries already-final text (e.g. a value that is not copy).
 *
 * The UI calls [asString] as the last step, inside a composable.
 */
sealed interface UiText {

    data class Resource(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    data class Plain(val value: String) : UiText
}

/** Resolves this [UiText] to a String at composition time. */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource ->
        if (args.isEmpty()) stringResource(id) else stringResource(id, *args.toTypedArray())

    is UiText.Plain -> value
}
