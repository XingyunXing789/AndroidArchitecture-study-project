package com.xingyun.studytracker.core.database

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A contract test over the Room schema snapshot exported to
 * `core/database/schemas/.../1.json`.
 *
 * Why it exists: the exported JSON is the only machine-readable description
 * of what version 1 looks like, and every future migration (v1 -> v2, ...)
 * starts from it. If a schema change lands by accident - a dropped column, a
 * foreign key without CASCADE, a lost index - the migration written against
 * the real v1 would be wrong before it is ever tested. This test pins the
 * invariants we depend on, so an accidental change fails here, loudly, in a
 * plain JVM test instead of on a user's device.
 *
 * If you change the schema ON PURPOSE: bump the Room version, commit the new
 * snapshot, then move the matching assertions here into a pinned contract
 * for the OLD version and write the new one.
 */
class SchemaContractTest {

    private data class SchemaField(
        val fieldPath: String,
        val columnName: String,
    )

    private data class SchemaIndex(
        val name: String,
        val unique: Boolean,
        val columnNames: List<String>,
    )

    private data class SchemaForeignKey(
        val table: String,
        val onDelete: String,
        val onUpdate: String,
        val columns: List<String>,
        val referencedColumns: List<String>,
    )

    private data class SchemaEntity(
        val tableName: String,
        val createSql: String,
        val fields: List<SchemaField>,
        val primaryKey: PrimaryKey,
        val indices: List<SchemaIndex>,
        val foreignKeys: List<SchemaForeignKey>,
    ) {
        data class PrimaryKey(
            val autoGenerate: Boolean,
            val columnNames: List<String>,
        )
    }

    private data class SchemaDatabase(
        val version: Long,
        val entities: List<SchemaEntity>,
    )

    private data class SchemaRoot(
        val database: SchemaDatabase,
    )

    /** AGP runs unit tests with the module dir as the working directory;
     *  walking upward keeps this test green no matter which task invokes it. */
    private fun schemaFile(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            val candidate = File(dir, "core/database/schemas")
            if (candidate.isDirectory) {
                val file = File(candidate, "com.xingyun.studytracker.core.database.StudyDatabase/1.json")
                if (file.isFile) return file
            }
            dir = dir.parentFile
        }
        error("schemas/.../1.json not found above ${System.getProperty("user.dir")}")
    }

    private val schema: SchemaDatabase by lazy {
        Gson().fromJson(schemaFile().readText(), SchemaRoot::class.java).database
    }

    private fun entity(name: String): SchemaEntity =
        schema.entities.first { it.tableName == name }

    @Test
    fun `snapshot is version 1 with exactly the two declared tables`() {
        assertEquals(1L, schema.version)
        assertEquals(listOf("topics", "notes"), schema.entities.map { it.tableName })
    }

    @Test
    fun `topics table keeps its columns and auto-generated id`() {
        val topics = entity("topics")
        assertEquals(
            listOf("id", "title", "description", "status", "updated_at_millis"),
            topics.fields.map { it.columnName },
        )
        assertTrue(topics.primaryKey.autoGenerate)
        assertEquals(listOf("id"), topics.primaryKey.columnNames)
    }

    @Test
    fun `notes table cascades deletes to topics and is indexed on topic_id`() {
        val notes = entity("notes")
        assertEquals(
            listOf("id", "topic_id", "content", "created_at_millis"),
            notes.fields.map { it.columnName },
        )
        val foreignKey = notes.foreignKeys.single()
        assertEquals("topics", foreignKey.table)
        assertEquals("CASCADE", foreignKey.onDelete)
        assertEquals(listOf("topic_id"), foreignKey.columns)
        assertEquals(listOf("id"), foreignKey.referencedColumns)
        val index = notes.indices.single()
        assertEquals("index_notes_topic_id", index.name)
        assertEquals(listOf("topic_id"), index.columnNames)
        assertTrue(!index.unique)
    }

    @Test
    fun `status column exists and is stored as non-null TEXT`() {
        // Mappers read/write status by its String name; if the storage type
        // ever changes, DatabaseMappers must change with it.
        val topics = entity("topics")
        val columns = topics.fields.map { it.columnName }
        assertTrue(columns.containsAll(listOf("status", "updated_at_millis")))
        // The CREATE statement carries the declared affinity, so this is the
        // real storage contract, not just a column-name check.
        assertTrue(
            "createSql should declare status as TEXT NOT NULL, was: ${topics.createSql}",
            topics.createSql.contains("`status` TEXT NOT NULL"),
        )
    }
}
