package com.xingyun.studytracker.core.model

/**
 * Every failure the app is allowed to talk about, expressed as a value.
 *
 * Why a sealed hierarchy instead of raw exceptions:
 * - Exceptions are for bugs and I/O surprises; these values are part of the
 *   domain contract and are returned inside [com.xingyun.studytracker.core.common.Result.Error].
 * - Each case has a stable identity, so tests assert the exact reason instead
 *   of matching on message text.
 * - The UI layer maps each case to its own localized message; the domain never
 *   decides how an error reads to the user.
 *
 * Adding a case is a deliberate act: the compiler then forces every `when`
 * over [AppError] (today: the feature error mappers) to handle it.
 */
sealed interface AppError {

    /** Input was rejected by a business rule before it reached storage. */
    sealed interface Validation : AppError {
        /** A topic needs a non-blank title. */
        data object TitleBlank : Validation

        /** A note needs non-blank content. */
        data object NoteBlank : Validation
    }

    /** A write targeted a topic that no longer exists. */
    data class TopicNotFound(val topicId: Long) : AppError

    /**
     * Storage failed for a reason the domain does not need to name
     * (disk full, SQLite constraint, corrupted file, ...).
     */
    data object Storage : AppError
}
