package com.palmnote.data.db.migration

import android.app.Application
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.palmnote.data.db.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v24 → v25 迁移测试：新增健身模块的三张表。
 *
 * 验收口径（三条正是这个迁移存在的理由）：
 * - 三张表在迁移后存在，且列与实体逐列一致（`runMigrationsAndValidate` 的第三参 true
 *   会拿 schemas/25.json 核对，列名/默认值/索引名任一不符即失败）；
 * - 迁移**不改动**既有数据：插入一条账单再迁移，账单仍在（这是「最小侵入」的硬指标）；
 * - 新表初始为空 —— 内置计划模板由 Repository.ensureBuiltInTemplates 在首次进入时播种，
 *   不在迁移里塞数据（迁移里写业务种子会让「用户删光计划后仍被复活」）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class Migration24To25Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private companion object {
        const val DB = "migration-24-to-25"
    }

    @Test
    fun migratesTo25AndKeepsExistingBills() {
        helper.createDatabase(DB, 24).use { db ->
            // 既有表的一行：迁移后必须原样还在。
            db.execSQL(
                "INSERT INTO bills (amount, type, categoryId, date, note, accountBookId, walletId, " +
                    "isReimbursable, reimbursementStatus, createdAt, updatedAt) " +
                    "VALUES (1288, 'EXPENSE', 1, 1735689600000, '迁移前的一条账单', 1, 1, 0, 'NONE', 0, 0)"
            )
        }

        helper.runMigrationsAndValidate(DB, 25, true, MIGRATION_24_25).use { db ->
            val billCount = db.query("SELECT COUNT(*) FROM bills").use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
            assertEquals("迁移不得动既有账单数据", 1, billCount)

            listOf("fitness_sessions", "fitness_sets", "fitness_templates").forEach { table ->
                val exists = db.query(
                    "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
                    arrayOf(table)
                ).use { it.moveToFirst() }
                assertTrue("迁移后应存在表 $table", exists)
            }

            val sessionCount = db.query("SELECT COUNT(*) FROM fitness_sessions").use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
            assertEquals("新表初始必须为空，种子播种留给 Repository", 0, sessionCount)
        }
    }
}
