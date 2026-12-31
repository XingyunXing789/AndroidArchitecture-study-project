package com.xingyun.studytracker.core.database.query

/**
 * Escapes a user-typed search query so SQLite's LIKE treats every character
 * literally.
 *
 * Why this exists: in SQL, LIKE treats `%` (any run of characters) and `_`
 * (any single character) as wildcards, and `\` starts an escape sequence once
 * the pattern declares `ESCAPE '\'`. A user searching "100%" means the
 * literal text "100%", but passed unescaped it would match every topic in
 * the table - the search box would silently lie.
 *
 * This lives in :core:database because wildcard semantics are SQLite dialect
 * knowledge, not business rules and not repository plumbing. The contract
 * with [com.xingyun.studytracker.core.database.dao.TopicDao.search] is:
 * callers escape first with [escape], and the SQL pattern declares
 * `ESCAPE '\'`. Both halves are required - one without the other changes
 * what the user's characters mean.
 */
object LikeEscape {

    private val ESCAPABLE = charArrayOf('\\', '%', '_')

    /**
     * Returns a copy of [query] where every character that is special inside
     * a LIKE pattern is prefixed with a backslash. Ordinary characters pass
     * through untouched, so the returned string only ever grows when the
     * input actually contains wildcards.
     */
    fun escape(query: String): String = buildString(query.length) {
        for (character in query) {
            if (character in ESCAPABLE) {
                append('\\')
            }
            append(character)
        }
    }
}
