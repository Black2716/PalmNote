package com.palmnote.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v28 -> v29：计划模板新增「是否由向导生成」标记。
 *
 * 纯新增列，默认 0 = 手建/预置。老数据升级后行为与之前完全一致，
 * 只是「重新生成计划」时不会误删用户手建的模板。
 */
val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `fitness_templates` ADD COLUMN `generated` INTEGER NOT NULL DEFAULT 0"
        )
    }
}
