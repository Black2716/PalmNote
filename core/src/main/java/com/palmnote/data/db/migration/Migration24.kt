package com.palmnote.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Remove obsolete item category metadata and cross-links during item-module retirement. */
val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `category_mappings`")
        db.execSQL("DELETE FROM `category_configs` WHERE `type` = 'ASSET'")
        db.execSQL("DELETE FROM `cross_links` WHERE `sourceType` = 'ASSET' OR `targetType` = 'ASSET' OR `linkType` = 'LINKED_ASSET'")
    }
}
