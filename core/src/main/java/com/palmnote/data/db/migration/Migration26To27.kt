package com.palmnote.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v26 → v27：训练组新增「组间休息」列。
 *
 * 纯新增列，默认值 0 = "没指定"。0 在运行时会被解释为"按动作属性现算"
 * （见 FitnessRest.defaultRestSec），所以老数据升级后行为与之前完全一致 ——
 * 不会因为多了一列就把历史训练的休息时长换成别的值。
 *
 * 为什么要存这一列：休息时长取决于**用户选的训练目标**
 * （力量要长休息、减脂要短休息），而目标只在生成计划那一刻存在。
 * 训练时手里只有动作元数据，那时再算就丢了目标信息。
 */
val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `fitness_sets` ADD COLUMN `restSec` INTEGER NOT NULL DEFAULT 0"
        )
    }
}
