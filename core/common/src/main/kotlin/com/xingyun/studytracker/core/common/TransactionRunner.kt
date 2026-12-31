package com.xingyun.studytracker.core.common

/**
 * Runs several storage writes as one atomic unit: either all of them commit
 * or none of them do.
 *
 * Why an interface here: the data layer must be able to ask for a transaction
 * without importing Room. The Room-backed implementation lives in
 * :core:database ([RoomTransactionRunner]), and tests pass one that simply
 * executes the block.
 */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}
