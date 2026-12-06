package com.palmnote.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.palmnote.data.db.entity.FitnessTemplate
import kotlinx.coroutines.flow.Flow

/** 训练计划模板。 */
@Dao
interface FitnessTemplateDao {

    /**
     * 全部计划模板，按原版列表顺序返回。
     *
     * 排序口径照抄 `pages/templates/index.js`：
     * `.sort((a, b) => (a.weekday || 99) - (b.weekday || 99))`，
     * 即「排了训练日的在前（周一到周日），没排的在后」。
     * SQL 里的 `CASE WHEN ... ELSE 99 END` 就是 JS 的 `(a.weekday || 99)`：
     * weekday = 0（未排期）等价于 99，自然落到周一至周日之后。
     * 同 weekday 内仍按 sortOrder 原序，保证 [FitnessViewModel] 的稳定排序有确定输入。
     *
     * **这个 99 与 `FitnessViewModel.UNASSIGNED_WEEKDAY` 必须同值。**
     * 两处是同一个魔法数的独立定义（SQL 里没法引用 Kotlin 常量），
     * 只改一边会让「DAO 已按 99 排好」与「ViewModel 又按另一个值重排」互相拆台，
     * 且不会报错——表现只是列表顺序莫名错位。改一边时请同步改另一边。
     */
    @Query(
        """
        SELECT * FROM fitness_templates
        ORDER BY CASE WHEN weekday BETWEEN 1 AND 7 THEN weekday ELSE 99 END ASC,
                 sortOrder ASC, id ASC
        """
    )
    fun observeAll(): Flow<List<FitnessTemplate>>

    @Query("SELECT * FROM fitness_templates WHERE id = :id")
    fun observeById(id: Long): Flow<FitnessTemplate?>

    @Query("SELECT * FROM fitness_templates WHERE id = :id")
    suspend fun getById(id: Long): FitnessTemplate?

    @Query("SELECT COUNT(*) FROM fitness_templates")
    suspend fun count(): Int

    @Query("SELECT MAX(sortOrder) FROM fitness_templates")
    suspend fun maxSortOrder(): Int?

    @Query("SELECT COUNT(*) FROM fitness_templates")
    fun observeCount(): Flow<Int>

    @Insert
    suspend fun insert(template: FitnessTemplate): Long

    @Insert
    suspend fun insertAll(templates: List<FitnessTemplate>): List<Long>

    @Update
    suspend fun update(template: FitnessTemplate)

    /**
     * 删掉上一批「由向导生成」的模板，保留手建与预置的。
     *
     * 原版 storage.js applyGeneratedPlan() 用 recordDeleted 墓碑实现同一语义：
     *   existing.forEach(t => { if (t.generated) recordDeleted('templates', t.id); else manual.push(t); });
     * 我们直接物理删除即可 —— 本模块没有多端同步，不需要墓碑。
     */
    @Query("DELETE FROM fitness_templates WHERE generated = 1")
    suspend fun deleteGenerated(): Int

    @Query("DELETE FROM fitness_templates WHERE id = :id")
    suspend fun delete(id: Long)
}
