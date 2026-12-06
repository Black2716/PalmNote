package com.palmnote.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v24 → v25：新增健身训练模块的三张表。
 *
 * 纯新增、不动既有表，是本仓库里风险最低的一类迁移：老用户的账单 / 生活 / 密码本数据
 * 一行都不经过这里。三张表的列定义必须与 [com.palmnote.data.db.entity.FitnessSession] 等
 * 实体**逐列一致**（含默认值），否则 `runMigrationsAndValidate` 会当场失败 ——
 * 这也是这条迁移唯一需要守住的契约。
 *
 * 索引与实体上的 `indices` 一一对应：Room 会在校验阶段核对索引名与列，
 * 名字对不上同样报错（不是"能用就行"）。
 */
val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fitness_sessions` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`dateEpochDay` INTEGER NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`startedAt` INTEGER NOT NULL, " +
                "`finishedAt` INTEGER, " +
                "`durationSec` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, " +
                "`planTemplateId` INTEGER, " +
                "`templateNameSnapshot` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_fitness_session_day` ON `fitness_sessions` (`dateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_fitness_session_start` ON `fitness_sessions` (`startedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fitness_sets` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`sessionId` INTEGER NOT NULL, " +
                "`exerciseId` TEXT NOT NULL, " +
                "`exerciseName` TEXT NOT NULL, " +
                "`part` TEXT NOT NULL, " +
                "`orderIndex` INTEGER NOT NULL, " +
                "`setIndex` INTEGER NOT NULL, " +
                "`weightKg` REAL NOT NULL, " +
                "`reps` INTEGER NOT NULL, " +
                "`durationSec` INTEGER NOT NULL, " +
                "`done` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_fitness_set_session` ON `fitness_sets` (`sessionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_fitness_set_exercise` ON `fitness_sets` (`exerciseId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fitness_templates` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`subtitle` TEXT NOT NULL, " +
                "`weekday` INTEGER NOT NULL, " +
                "`itemsJson` TEXT NOT NULL, " +
                "`builtIn` INTEGER NOT NULL, " +
                "`sortOrder` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_fitness_template_weekday` ON `fitness_templates` (`weekday`)")
    }
}
