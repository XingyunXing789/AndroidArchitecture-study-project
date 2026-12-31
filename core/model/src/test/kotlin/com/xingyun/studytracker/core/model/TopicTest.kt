package com.xingyun.studytracker.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TopicTest {

    @Test
    fun `creating a topic keeps its fields`() {
        val topic = Topic(
            id = 1L,
            title = "Clean Architecture",
            description = "Layers and dependency rule",
            status = StudyStatus.NOT_STARTED,
            updatedAtMillis = 1_700_000_000_000L,
        )

        assertEquals("Clean Architecture", topic.title)
        assertEquals(StudyStatus.NOT_STARTED, topic.status)
    }

    @Test
    fun `copy produces a new instance with changed status`() {
        val original = Topic(1L, "Kotlin", "", StudyStatus.NOT_STARTED, 0L)
        val updated = original.copy(status = StudyStatus.DONE)

        assertEquals(StudyStatus.NOT_STARTED, original.status)
        assertEquals(StudyStatus.DONE, updated.status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `blank title is rejected`() {
        Topic(1L, "  ", "", StudyStatus.NOT_STARTED, 0L)
    }
}
