package com.xingyun.studytracker.core.database.query

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LikeEscapeTest {

    @Test
    fun `ordinary text passes through unchanged`() {
        assertEquals("kotlin coroutines", LikeEscape.escape("kotlin coroutines"))
        assertEquals("", LikeEscape.escape(""))
    }

    @Test
    fun `percent and underscore are escaped`() {
        assertEquals("100\\%", LikeEscape.escape("100%"))
        assertEquals("a\\_b", LikeEscape.escape("a_b"))
    }

    @Test
    fun `backslash is escaped first so the sequence stays unambiguous`() {
        // "a\b" becomes "a\\b": the literal backslash doubles.
        assertEquals("a" + "\\\\" + "b", LikeEscape.escape("a\\b"))
        // "a\%b" becomes "a\\\%b": the backslash doubles, then % is escaped too.
        assertEquals("a" + "\\\\" + "\\%" + "b", LikeEscape.escape("a\\%b"))
    }

    @Test
    fun `every wildcard in the output is preceded by a backslash`() {
        val samples = listOf("%", "_", "\\", "100%", "a_b", "%%__\\\\", "mix%ed_\\input")
        for (sample in samples) {
            val escaped = LikeEscape.escape(sample)
            var i = 0
            while (i < escaped.length) {
                if (escaped[i] == '%') {
                    assertTrue("unescaped % in $escaped", i > 0 && escaped[i - 1] == '\\')
                }
                if (escaped[i] == '_') {
                    assertTrue("unescaped _ in $escaped", i > 0 && escaped[i - 1] == '\\')
                }
                i++
            }
        }
    }
}
