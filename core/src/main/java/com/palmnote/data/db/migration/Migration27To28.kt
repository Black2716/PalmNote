package com.palmnote.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v27 → v28：训练组新增「主观强度」列。
 *
 * 纯新增列，默认值 '' = 未评分。空串在运行时等价于"没有反馈"，
 * 不会改变任何既有行为 —— 老数据升级后起始重量算法与之前完全一致。
 *
 * 取值只有三种："" / "easy" / "hard"。不设 CHECK 约束是因为
 * 这条约束一旦写死，将来加档位就要再迁移一次；
 * 而非法值在读取端被 when 归到 else 分支（当作未评），不会出问题。
 */
val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `fitness_sets` ADD COLUMN `rpe` TEXT NOT NULL DEFAULT ''"
        )
    }
}
