package com.palmnote.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.palmnote.data.db.converter.Converters
import com.palmnote.data.db.dao.*
import com.palmnote.data.db.entity.*

@Database(
    entities = [        Bill::class, Anniversary::class,
        Moment::class, Budget::class,
        RecurringTemplate::class, CategoryConfig::class, CustomTag::class, Wallet::class,
        AccountBook::class, PlanList::class, PlanListItem::class, Plan::class,
        LifeTemplate::class, LifeItem::class, CrossLink::class, Achievement::class,
        LifeReport::class, TodoItem::class, LifeMoment::class, MoodDiary::class, FocusRecord::class,
        BillRecycleBin::class, FieldValue::class, LifeRecycleBin::class,
        FitnessSession::class, FitnessSet::class, FitnessTemplate::class,
        FitnessWeight::class
    ],
    version = 29,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {    abstract fun billDao(): BillDao
    abstract fun anniversaryDao(): AnniversaryDao
    abstract fun momentDao(): MomentDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringTemplateDao(): RecurringTemplateDao
    abstract fun categoryConfigDao(): CategoryConfigDao
    abstract fun customTagDao(): CustomTagDao
    abstract fun walletDao(): WalletDao
    abstract fun accountBookDao(): AccountBookDao
    abstract fun planListDao(): PlanListDao
    abstract fun planListItemDao(): PlanListItemDao
    abstract fun planDao(): PlanDao
    abstract fun lifeTemplateDao(): LifeTemplateDao
    abstract fun lifeItemDao(): LifeItemDao
    abstract fun crossLinkDao(): CrossLinkDao
    abstract fun achievementDao(): AchievementDao
    abstract fun lifeReportDao(): LifeReportDao
    abstract fun legacyDao(): LegacyDao
    abstract fun focusRecordDao(): FocusRecordDao
    abstract fun todoItemDao(): TodoItemDao
    abstract fun moodDiaryDao(): MoodDiaryDao
    abstract fun lifeMomentDao(): LifeMomentDao
    abstract fun fieldValueDao(): FieldValueDao

    abstract fun billRecycleBinDao(): BillRecycleBinDao    abstract fun lifeRecycleBinDao(): LifeRecycleBinDao

    abstract fun fitnessSessionDao(): FitnessSessionDao

    abstract fun fitnessTemplateDao(): FitnessTemplateDao

    abstract fun fitnessWeightDao(): FitnessWeightDao

    companion object {
        const val DATABASE_NAME = "palmnote_db"
    }
}
