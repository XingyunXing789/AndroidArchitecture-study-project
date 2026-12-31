package com.xingyun.studytracker.core.database

import androidx.room.withTransaction
import com.xingyun.studytracker.core.common.TransactionRunner

/**
 * Room-backed [TransactionRunner]: delegates to Room's `withTransaction`, so
 * the whole block runs on one connection and rolls back together on failure.
 */
class RoomTransactionRunner(
    private val database: StudyDatabase,
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction(block)
}
