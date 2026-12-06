package com.palmnote.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v25 → v26：新增体重记录表。
 *
 * 与 24→25 同样属于**纯新增**：不碰任何既有表，老用户数据不经过这里。
 *
 * `epochDay` 上的唯一索引是这个迁移的核心约束（一天一条）：
 * 列定义、索引名、唯一性三者都必须与实体 [com.palmnote.data.db.entity.FitnessWeight]
 * 完全一致，否则 `runMigrationsAndValidate` 会当场失败。
 */
val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fitness_weights` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`epochDay` INTEGER NOT NULL, " +
                "`weightKg` REAL NOT NULL, " +
                "`note` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `idx_fitness_weight_day` " +
                "ON `fitness_weights` (`epochDay`)"
        )
    }
}
