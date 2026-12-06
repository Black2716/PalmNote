package com.palmnote.data.db.migration

import com.palmnote.data.db.entity.FitnessWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v25 → v26 迁移的结构契约测试（不依赖 SQLite native 库）。
 *
 * 与 24→25 的同名测试同一思路：用 Room 编译期导出的 `schemas/26.json` 反查手写迁移，
 * 守住「迁移漏列 / 列名拼错 / 实体加列而迁移忘同步」这三类只在真实升级时才炸的错误。
 *
 * 体重表额外多一条契约：`epochDay` 上的**唯一索引必须存在**。
 * 漏了它，同一天称两次会在库里堆两条记录，折线在同一天出现两个点 ——
 * 这种错误不会报错，只会让曲线悄悄失真。
 */
class Migration25To26SchemaTest {

    private val schemaFile: File by lazy {
        listOf(
            File("../core/schemas/com.palmnote.data.db.AppDatabase/26.json"),
            File("core/schemas/com.palmnote.data.db.AppDatabase/26.json")
        ).firstOrNull { it.exists() } ?: error("找不到 schemas/26.json")
    }

    private val migrationSource: File by lazy {
        listOf(
            File("../core/src/main/java/com/palmnote/data/db/migration/Migration25To26.kt"),
            File("src/main/java/com/palmnote/data/db/migration/Migration25To26.kt")
        ).firstOrNull { it.exists() } ?: error("找不到 Migration25To26.kt")
    }

    @Test
    fun schemaVersionIsTwentySix() {
        val json = schemaFile.readText()
        assertTrue(
            "导出 schema 的版本必须是 26",
            json.contains("\"version\": 26") || json.contains("\"version\":26")
        )
    }

    @Test
    fun weightTableIsDeclaredInSchema() {
        assertTrue(
            "schema 缺少 fitness_weights 表",
            schemaFile.readText().contains("\"tableName\": \"fitness_weights\"")
        )
    }

    @Test
    fun migrationSqlCoversEveryEntityColumn() {
        val sql = migrationSource.readText()
        FitnessWeight::class.java.declaredFields
            .map { it.name }
            .filterNot { it.contains("\$") }
            .forEach { column ->
                assertTrue(
                    "迁移 SQL 缺少实体字段 $column（升级后会 no such column）",
                    sql.contains("\u0060$column\u0060")
                )
            }
    }

    @Test
    fun migrationDeclaresUniqueIndexOnEpochDay() {
        val sql = migrationSource.readText()
        assertTrue("迁移缺少 idx_fitness_weight_day 索引", sql.contains("idx_fitness_weight_day"))
        assertTrue(
            "epochDay 的索引必须是 UNIQUE，否则同一天会堆多条记录",
            sql.contains("UNIQUE INDEX")
        )
    }
}
