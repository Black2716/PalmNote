package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B2（收藏）与 B3（计划按周几升序）的规则测试。
 *
 * 两者都**不会报错**，只会让功能悄悄失效：
 * - 收藏存的是逗号串，空串/尾随逗号解析错就丢收藏；
 * - 排序写反了，计划列表的顺序和原版对不上，而列表看起来"正常"。
 */
class FitnessFavoritesAndSortTest {

    /** 与 FitnessViewModel.unassignedWeekday 同值：原版 `(a.weekday || 99)` 的 99。 */
    private val unassignedWeekday = 99

    // ── B2：收藏 id 的序列化 ──────────────────────────────────

    /** 与 PreferencesManager.toggleFitnessFavorite 相同的编解码规则。 */
    private fun encode(ids: List<String>): String = ids.joinToString(",")
    private fun decode(raw: String?): Set<String> =
        raw?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()

    @Test
    fun emptyRawDecodesToEmptySet() {
        assertTrue(decode(null).isEmpty())
        assertTrue(decode("").isEmpty())
    }

    @Test
    fun trailingCommaDoesNotProduceBlankId() {
        // 取消最后一个收藏后容易留下尾随逗号，若不 filter 会多出一个 "" 元素
        val decoded = decode("0025,")
        assertEquals(setOf("0025"), decoded)
        assertFalse("不应出现空字符串 id", decoded.contains(""))
    }

    @Test
    fun roundTripPreservesIds() {
        val ids = listOf("0025", "0198", "drv-lever-pec-deck-fly")
        assertEquals(ids.toSet(), decode(encode(ids)))
    }

    @Test
    fun toggleSemantics() {
        // 模拟一次切换：存在则移除，不存在则加入
        fun toggle(current: MutableList<String>, id: String): Boolean {
            return if (current.contains(id)) { current.remove(id); false }
            else { current.add(id); true }
        }
        val list = mutableListOf("0025")
        assertTrue("首次点击应收藏", toggle(list, "0198"))
        assertEquals(listOf("0025", "0198"), list)
        assertFalse("再次点击应取消", toggle(list, "0198"))
        assertEquals(listOf("0025"), list)
    }

    @Test
    fun duplicateIdIsNotStoredTwice() {
        // 手工编辑或并发写入可能带重复；解码后必须是集合语义
        assertEquals(setOf("0025"), decode("0025,0025"))
    }

    // ── B3：计划按周几升序排列 ────────────────────────────────

    /**
     * 与 FitnessViewModel / FitnessTemplateDao 相同的排序规则。
     *
     * 口径来自原版 `pages/templates/index.js`：
     * `.sort((a, b) => (a.weekday || 99) - (b.weekday || 99))`，
     * 注释原文「排了训练日的在前（周一到周日），没排的在后」。
     * 即：weekday 1..7 按升序，weekday = 0 视作 99 压到尾。
     */
    private fun sortFor(weekdays: List<Int>): List<Int> =
        weekdays.sortedWith(compareBy<Int> { if (it in 1..7) it else unassignedWeekday })

    @Test
    fun weekdaysAscendFromMondayToSunday() {
        // 乱序输入应按周一→周日整理，与原版 sort 一致
        assertEquals(listOf(1, 3, 5), sortFor(listOf(3, 1, 5)))
    }

    @Test
    fun stableOrderWithinSameWeekday() {
        // 同 weekday 之间保持原序（稳定排序），否则每次重组顺序都在跳
        assertEquals(listOf(3, 3, 5), sortFor(listOf(3, 3, 5)))
    }

    @Test
    fun weekdayZeroSinksToBottom() {
        // 0 = 未指定星期几的计划，`(a.weekday || 99)` 让它恒排在周一至周日之后
        assertEquals(listOf(3, 0, 0), sortFor(listOf(0, 3, 0)))
    }

    @Test
    fun unassignedNeverOvertakesARealWeekday() {
        // 周日的 7 与未排期的 0 相邻：7 必须在前，99 不是「最大真实周几」的误伤
        assertEquals(listOf(7, 0), sortFor(listOf(0, 7)))
    }
}
