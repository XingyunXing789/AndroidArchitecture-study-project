package com.xingyun.studytracker.core.common

import com.xingyun.studytracker.core.model.AppError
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
        val error = AppError.Storage
        val result: Result<Int> = Result.Error(error)

        assertEquals(Result.Error(error), result.map { it * 10 })
    }

    @Test
    fun `getOrNull returns null for error`() {
        assertNull(Result.Error(AppError.TopicNotFound(1L)).getOrNull())
    }

    @Test
    fun `onSuccess runs only for success`() {
        var seen = 0

        Result.Success(1).onSuccess { seen += it }
        Result.Error(AppError.Storage).onSuccess { seen += 100 }

        assertEquals(1, seen)
    }

    @Test
    fun `error carries a typed reason instead of exception text`() {
        val result: Result<Unit> = Result.Error(AppError.Validation.TitleBlank)

        val error = (result as Result.Error).error
        assertEquals(AppError.Validation.TitleBlank, error)
    }
}
