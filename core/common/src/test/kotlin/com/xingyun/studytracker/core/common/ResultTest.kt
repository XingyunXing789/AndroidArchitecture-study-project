package com.xingyun.studytracker.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResultTest {

    @Test
    fun `map transforms success data`() {
        val result: Result<Int> = Result.Success(2)

        assertEquals(Result.Success(20), result.map { it * 10 })
    }

    @Test
    fun `map keeps error unchanged`() {
        val error = IllegalStateException("boom")
        val result: Result<Int> = Result.Error(error)

        assertEquals(Result.Error(error), result.map { it * 10 })
    }

    @Test
    fun `getOrNull returns null for error`() {
        assertNull(Result.Error(RuntimeException("x")).getOrNull())
    }

    @Test
    fun `onSuccess runs only for success`() {
        var seen = 0

        Result.Success(1).onSuccess { seen += it }
        Result.Error(RuntimeException()).onSuccess { seen += 100 }

        assertEquals(1, seen)
    }
}
