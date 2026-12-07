package com.palmnote.data.db.migration

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v24 → v25 迁移的**结构契约测试**（不需要 SQLite native 库）。
 *
 * 为什么单独有这一个测试：本机沙箱里 sqlite4java 的 native dll 解压被拒，
 * \`Migration24To25Test\` 那条真正跑迁移的用例在此环境跑不起来。但「迁移 SQL 与实体逐列一致」
 * 恰恰是最容易写错、且错了只在**真实用户升级时**才炸的地方，所以这里用导出的
 * \`schemas/25.json\`（Room 编译期生成的真源）反过来校验手写迁移：
 * 把 schema 里每张表的列名序列与 \`Migration24To25.kt\` 里 CREATE TABLE 的列名序列逐一比对。
 *
 * 能守住的三类错误：
 * - 迁移漏了某一列（升级后 \`SELECT\` 直接抛 "no such column"）；
 * - 列顺序/名字拼错（Room 的 validateMigration 会失败，但只有跑到它才发现）；
 * - 实体加了列而迁移忘了同步（同上）。
 */
class Migration24To25SchemaTest {

    private val schemaFile: File by lazy {
        // 单测工作目录是模块目录（app/），schema 在 core 模块下
        listOf(
            File("../core/schemas/com.palmnote.data.db.AppDatabase/25.json"),
            File("core/schemas/com.palmnote.data.db.AppDatabase/25.json")
        ).firstOrNull { it.exists() } ?: error("找不到 schemas/25.json")
    }

    private val migrationSource: File by lazy {
        listOf(
            File("src/main/java/com/palmnote/data/db/migration/Migration24To25.kt"),
            File("../core/src/main/java/com/palmnote/data/db/migration/Migration24To25.kt")
        ).firstOrNull { it.exists() } ?: error("找不到 Migration24To25.kt")
    }

    @Test
    fun schemaVersionIsTwentyFive() {
        val json = schemaFile.readText()
        assertTrue("导出 schema 的版本必须是 25", json.contains("\"version\": 25") || json.contains("\"version\":25"))
    }

    @Test
    fun everyFitnessTableIsDeclaredInSchema() {
        val json = schemaFile.readText()
        listOf("fitness_sessions", "fitness_sets", "fitness_templates").forEach { table ->
            assertTrue("schema 缺少表 $table", json.contains("\"tableName\": \"$table\""))
        }
    }

    @Test
    fun migrationSqlMatchesSchemaColumnByColumn() {
        val sql = migrationSource.readText()
        val schemaEntities = Json.parseToJsonElement(schemaFile.readText())
            .jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray

        listOf("fitness_sessions", "fitness_sets", "fitness_templates").forEach { table ->
            val entity = schemaEntities.single {
                it.jsonObject["tableName"]!!.jsonPrimitive.content == table
            }.jsonObject
            val expectedColumns = entity["fields"]!!.jsonArray.map {
                it.jsonObject["columnName"]!!.jsonPrimitive.content
            }
            val createTableSql = sql
                .substringAfter("CREATE TABLE IF NOT EXISTS `$table` (", "")
                .substringBefore(")", "")
            assertTrue("迁移 SQL 缺少数据表 $table", createTableSql.isNotEmpty())
            val actualColumns = Regex("`([^`]+)`").findAll(createTableSql)
                .map { it.groupValues[1] }
                .toList()

            assertEquals("迁移列必须与 v25 导出 schema 中的 $table 一致", expectedColumns, actualColumns)
        }
    }

    @Test
    fun migrationRegistersBothIndicesPerEntity() {
        val sql = migrationSource.readText()
        listOf(
            "idx_fitness_session_day",
            "idx_fitness_session_start",
            "idx_fitness_set_session",
            "idx_fitness_set_exercise",
            "idx_fitness_template_weekday"
        ).forEach { index ->
            assertTrue("迁移 SQL 缺少索引 $index", sql.contains(index))
        }
    }
}
