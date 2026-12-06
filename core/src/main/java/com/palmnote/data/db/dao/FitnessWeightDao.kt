package com.palmnote.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.palmnote.data.db.entity.FitnessWeight
import kotlinx.coroutines.flow.Flow

/** 体重记录。 */
@Dao
interface FitnessWeightDao {

    @Query("SELECT * FROM fitness_weights ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<FitnessWeight>>

    @Query("SELECT * FROM fitness_weights WHERE epochDay BETWEEN :fromDay AND :toDay ORDER BY epochDay ASC")
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<FitnessWeight>>

    /** 最新一条（起始重量估算与首页显示用）。 */
    @Query("SELECT * FROM fitness_weights ORDER BY epochDay DESC LIMIT 1")
    fun observeLatest(): Flow<FitnessWeight?>

    @Query("SELECT * FROM fitness_weights ORDER BY epochDay DESC LIMIT 1")
    suspend fun latest(): FitnessWeight?

    @Query("SELECT * FROM fitness_weights WHERE epochDay = :epochDay LIMIT 1")
    suspend fun byDay(epochDay: Long): FitnessWeight?

    /**
     * 同一天再称会**覆盖**而不是追加：epochDay 上有唯一索引，
     * REPLACE 让「今天改了体重」是一次更新，曲线不会在同一天堆两个点。
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: FitnessWeight): Long

    @Query("DELETE FROM fitness_weights WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM fitness_weights")
    fun observeCount(): Flow<Int>
}
