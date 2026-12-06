package com.palmnote.data.db.migration

import com.palmnote.data.db.entity.FitnessSet
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v26 → v27 迁移的结构契约测试（不依赖 SQLite native 库）。
 *
 * 与 24→25 / 25→26 同思路：用 Room 编译期导出的 schemas/27.json 反查手写迁移，
 * 守住「实体加列而迁移忘同步」这类**只在真实升级时才炸**的错误。
 *
 * 本次新增 fitness_sets.restSec（组间休息）。它比普通列更容易出错的地方是默认值：
 * 0 在运行时表示「按动作属性现算」。若默认值写成别的值，
 * 老用户升级后所有历史训练的休息时长都会被换成一个固定的错值。
 */
class Migration26To27SchemaTest {

    private fun schemaDir(): File {
        val candidates = listOf(
            File("../core/schemas/com.palmnote.data.db.AppDatabase"),
            File("core/schemas/com.palmnote.data.db.AppDatabase"),
            File("schemas/com.palmnote.data.db.AppDatabase")
        )
        return candidates.firstOrNull { it.exists() } ?: error("找不到 schemas 目录")
    }

    private fun migrationSource(): File {
        val candidates = listOf(
            File("../core/src/main/java/com/palmnote/data/db/migration/Migration26To27.kt"),
            File("core/src/main/java/com/palmnote/data/db/migration/Migration26To27.kt"),
            File("src/main/java/com/palmnote/data/db/migration/Migration26To27.kt")
        )
        return candidates.firstOrNull { it.exists() } ?: error("找不到 Migration26To27.kt")
    }

    private fun schema27(): String = File(schemaDir(), "27.json").readText()

    @Test
    fun schemaVersionIsTwentySeven() {
        val json = schema27()
        assertTrue(
            "导出 schema 的版本必须是 27",
            json.contains("\"version\": 27") || json.contains("\"version\":27")
        )
    }

    @Test
    fun restSecColumnIsDeclaredInSchema() {
        val json = schema27()
        assertTrue("schema 27 缺少 fitness_sets.restSec", json.contains("restSec"))
        // 显式声明 columnName 才说明它是真正的实体列（不是 SQL 片段里的字符串）
        assertTrue(
            "restSec 必须作为实体列声明",
            json.contains("\"columnName\": \"restSec\"")
        )
        assertTrue(
            "restSec 必须是 NOT NULL（实体里是非空 Int）",
            json.contains("`restSec` INTEGER NOT NULL")
        )
    }

    @Test
    fun restSecDefaultIsZero() {
        val sql = migrationSource().readText()
        assertTrue(
            "迁移必须给 restSec 默认值 0，否则升级后历史休息时长会被改成错值",
            sql.contains("DEFAULT 0")
        )
    }

    @Test
    fun migrationAddsColumnToCorrectTable() {
        val sql = migrationSource().readText()
        assertTrue("迁移应操作 fitness_sets 表", sql.contains("fitness_sets"))
        assertTrue("应使用 ALTER TABLE ADD COLUMN", sql.contains("ADD COLUMN"))
    }

    @Test
    fun migrationMentionsRestSec() {
        assertTrue(
            "迁移 SQL 缺少 restSec（升级后会 no such column）",
            migrationSource().readText().contains("restSec")
        )
    }

    @Test
    fun entityDeclaresRestSec() {
        val fields = FitnessSet::class.java.declaredFields.map { it.name }
        assertTrue("实体 FitnessSet 缺少 restSec 字段", fields.contains("restSec"))
    }
}
