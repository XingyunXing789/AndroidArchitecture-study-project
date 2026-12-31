package com.xingyun.studytracker.core.common

/**
 * Supplies the current wall-clock time in epoch milliseconds.
 *
 * Why an interface: timestamps make the data layer nondeterministic in tests.
 * Injecting a fixed [TimeProvider] lets tests assert exact values.
 */
fun interface TimeProvider {
    fun nowMillis(): Long
}

/** Production implementation backed by the system clock. */
class SystemTimeProvider : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
