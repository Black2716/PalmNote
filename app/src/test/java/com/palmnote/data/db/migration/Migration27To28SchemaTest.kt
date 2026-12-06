package com.palmnote.data.db.migration

import com.palmnote.data.db.entity.FitnessSet
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v27 → v28 迁移的结构契约测试。
 *
 * 本次加的是 fitness_sets.rpe（主观强度）。默认值必须是空串：
 * 空串在运行时表示"没有反馈"，起始重量算法与升级前完全一致。
 * 若默认值写成 easy 或 hard，老用户的历史组会凭空多出一条反馈
 * 并影响下一次开练的起始重量。
 */
class Migration27To28SchemaTest {

    private fun schemaDir(): File {
        val c = listOf(
            File("../core/schemas/com.palmnote.data.db.AppDatabase"),
            File("core/schemas/com.palmnote.data.db.AppDatabase"),
            File("schemas/com.palmnote.data.db.AppDatabase")
        )
        return c.firstOrNull { it.exists() } ?: error("找不到 schemas 目录")
    }

    private fun migrationSource(): File {
        val c = listOf(
            File("../core/src/main/java/com/palmnote/data/db/migration/Migration27To28.kt"),
            File("core/src/main/java/com/palmnote/data/db/migration/Migration27To28.kt"),
            File("src/main/java/com/palmnote/data/db/migration/Migration27To28.kt")
        )
        return c.firstOrNull { it.exists() } ?: error("找不到 Migration27To28.kt")
    }

    private fun schema28(): String = File(schemaDir(), "28.json").readText()

    @Test
    fun schemaVersionIsTwentyEight() {
        val j = schema28()
        assertTrue("导出 schema 版本必须是 28",
            j.contains("\"version\": 28") || j.contains("\"version\":28"))
    }

    @Test
    fun rpeColumnIsDeclaredInSchema() {
        assertTrue("schema 28 缺少 rpe 列", schema28().contains("\"columnName\": \"rpe\""))
    }

    @Test
    fun rpeDefaultsToEmptyString() {
        // 空串 = 未评价。默认值若不是空串，老数据会凭空多出反馈
        val sql = migrationSource().readText()
        assertTrue("迁移必须给 rpe 默认值空串", sql.contains("DEFAULT ''"))
    }

    @Test
    fun migrationTargetsFitnessSets() {
        val sql = migrationSource().readText()
        assertTrue("应操作 fitness_sets", sql.contains("fitness_sets"))
        assertTrue("应使用 ADD COLUMN", sql.contains("ADD COLUMN"))
    }

    @Test
    fun entityDeclaresRpe() {
        val fields = FitnessSet::class.java.declaredFields.map { it.name }
        assertTrue("实体缺少 rpe 字段", fields.contains("rpe"))
    }
}
