package com.palmnote.data.db.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 体重记录。一条记录 = 某天的一次称重。
 *
 * 设计取舍：
 * - **[epochDay] 唯一**。一天只留一条：体重在一天内的波动主要是水分，多记反而让曲线抖动；
 *   同一天再称会覆盖（Repository 用 REPLACE 语义），这与原版 `fitlog_v1_weights`
 *   允许重复的宽松做法不同 —— 那边是照片式记录，这里是趋势数据，趋势要的是干净。
 * - **不存 BMI / 体脂率等派生值**。BMI 由体重 + 身高算出，身高放在偏好里；
 *   体脂率没有采集入口就先不编字段，免得库里躺一堆永远是 null 的列。
 * - **[note] 可空串**：允许"晨起空腹""练后"这类简单标注，但不强制。
 */
@Entity(
    tableName = "fitness_weights",
    indices = [Index(value = ["epochDay"], unique = true, name = "idx_fitness_weight_day")]
)
@Immutable
data class FitnessWeight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 称重日期（LocalDate.toEpochDay()）。 */
    val epochDay: Long,
    val weightKg: Float,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
