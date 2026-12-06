package com.infinityfe.app.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

class DatabaseSchemaMigrationTest {

    private fun locateSchemaFile(version: Int): File {
        val candidates = listOf(
            File("schemas/com.infinityfe.app.data.db.InfinityDatabase/$version.json"),
            File("app/schemas/com.infinityfe.app.data.db.InfinityDatabase/$version.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: candidates.first()
    }

    @Test
    fun `current schema v4 JSON is exported with fingerprint columns and preserves v3`() {
        val v3File = locateSchemaFile(3)
        assertTrue("Expected preserved Room schema v3 at ${v3File.path}", v3File.exists())

        val schemaFile = locateSchemaFile(InfinityDatabase.CURRENT_SCHEMA_VERSION)
        assertTrue(
            "Expected exported Room schema at ${schemaFile.path}",
            schemaFile.exists()
        )
        val root = Json.parseToJsonElement(schemaFile.readText()).jsonObject
        val db = root["database"]!!.jsonObject
        assertEquals(4, db["version"]!!.jsonPrimitive.int)

        val entities = db["entities"]!!.jsonArray.map { it.jsonObject }
        val tableNames = entities
            .map { it["tableName"]!!.jsonPrimitive.content }
            .toSet()

        assertEquals(
            setOf(
                "platforms",
                "games",
                "collections",
                "game_collection_cross_ref",
                "custom_emulators",
                "app_preferences",
                "app_folders",
                "app_folder_cross_ref",
                "download_items",
                "planned_achievements"
            ),
            tableNames
        )

        val gamesEntity = entities.first { it["tableName"]!!.jsonPrimitive.content == "games" }
        val gameColumns = gamesEntity["fields"]!!.jsonArray
            .map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
            .toSet()
        assertTrue("Expected fileSizeBytes column on games", "fileSizeBytes" in gameColumns)
        assertTrue("Expected fileLastModifiedMs column on games", "fileLastModifiedMs" in gameColumns)
    }

    @Test
    fun `migration registry covers contiguous chain from v1 to current v4`() {
        val migrations = InfinityDatabase.allMigrations().sortedBy { it.startVersion }
        assertEquals(3, migrations.size)
        assertEquals(1, migrations[0].startVersion)
        assertEquals(2, migrations[0].endVersion)
        assertEquals(2, migrations[1].startVersion)
        assertEquals(3, migrations[1].endVersion)
        assertEquals(3, migrations[2].startVersion)
        assertEquals(InfinityDatabase.CURRENT_SCHEMA_VERSION, migrations[2].endVersion)
    }

    @Test
    fun `migration 1 to 2, 2 to 3, and 3 to 4 issue expected DDL without errors`() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    if (args != null && args.isNotEmpty() && args[0] is String) {
                        executedSql += args[0] as String
                    }
                    null
                }
                "isOpen" -> true
                "inTransaction" -> false
                else -> when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        InfinityDatabase.MIGRATION_1_2.migrate(fakeDb)
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `download_items`") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `planned_achievements`") })
        assertTrue(executedSql.any { it.contains("index_download_items_status") })
        assertTrue(executedSql.any { it.contains("index_planned_achievements_gameId") })

        executedSql.clear()
        InfinityDatabase.MIGRATION_2_3.migrate(fakeDb)
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `app_folders`") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS `app_folder_cross_ref`") })
        assertTrue(executedSql.any { it.contains("index_app_folder_cross_ref_packageName") })

        executedSql.clear()
        InfinityDatabase.MIGRATION_3_4.migrate(fakeDb)
        assertTrue(executedSql.any { it.contains("ALTER TABLE `games` ADD COLUMN `fileSizeBytes` INTEGER NOT NULL DEFAULT 0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE `games` ADD COLUMN `fileLastModifiedMs` INTEGER NOT NULL DEFAULT 0") })
    }
}
