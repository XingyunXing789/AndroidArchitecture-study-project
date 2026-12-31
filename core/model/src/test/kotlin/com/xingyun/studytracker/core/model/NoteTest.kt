package com.xingyun.studytracker.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTest {

    @Test
    fun `note keeps its fields`() {
        val note = Note(id = 10L, topicId = 1L, content = "Remember the dependency rule", createdAtMillis = 0L)

        assertEquals(1L, note.topicId)
        assertEquals("Remember the dependency rule", note.content)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `blank content is rejected`() {
        Note(id = 10L, topicId = 1L, content = "", createdAtMillis = 0L)
    }
}
