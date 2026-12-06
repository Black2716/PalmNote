package com.palmnote.domain.util

import com.palmnote.domain.repository.StatsRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * 统计区间边界的测试。
 *
 * 边界算错**不会报错**，只会让数字悄悄偏一天：
 * 周区间少算一个周日、月区间漏掉月末那天，用户看到的总分钟永远差一截。
 * 而这类错误在界面上看不出来 —— 只有对着日历核对才会发现。
 *
 * 这里复刻 FitnessRepositoryImpl.boundsOf 的规则（同一套 java.time 调用）。
 */
class FitnessStatsRangeTest {

    private fun bounds(range: StatsRange, anchor: LocalDate): Pair<LocalDate, LocalDate> =
        when (range) {
            StatsRange.WEEK -> {
                val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                monday to monday.plusDays(6)
            }
            StatsRange.MONTH -> {
                anchor.withDayOfMonth(1) to anchor.with(TemporalAdjusters.lastDayOfMonth())
            }
            StatsRange.YEAR -> {
                anchor.withDayOfYear(1) to anchor.with(TemporalAdjusters.lastDayOfYear())
            }
        }

    @Test
    fun weekStartsOnMonday() {
        // 2026-12-03 是周四，所在周应从 11-30（周一）开始
        val (from, to) = bounds(StatsRange.WEEK, LocalDate.of(2026, 12, 3))
        assertEquals(DayOfWeek.MONDAY, from.dayOfWeek)
        assertEquals(LocalDate.of(2026, 11, 30), from)
        assertEquals(LocalDate.of(2026, 12, 6), to)
    }

    @Test
    fun weekContainsExactlySevenDays() {
        for (offset in 0..6) {
            val anchor = LocalDate.of(2026, 12, 1).plusDays(offset.toLong())
            val (from, to) = bounds(StatsRange.WEEK, anchor)
            assertEquals("周区间应恒为 7 天", 7L, to.toEpochDay() - from.toEpochDay() + 1)
            assertTrue("锚点必须落在区间内", !anchor.isBefore(from) && !anchor.isAfter(to))
        }
    }

    @Test
    fun monthHandlesLeapFebruary() {
        // 2028 是闰年
        val (from, to) = bounds(StatsRange.MONTH, LocalDate.of(2028, 2, 15))
        assertEquals(LocalDate.of(2028, 2, 1), from)
        assertEquals("闰年 2 月应有 29 天", LocalDate.of(2028, 2, 29), to)
    }

    @Test
    fun monthHandlesNonLeapFebruary() {
        val (_, to) = bounds(StatsRange.MONTH, LocalDate.of(2026, 2, 10))
        assertEquals(LocalDate.of(2026, 2, 28), to)
    }

    @Test
    fun monthHandlesThirtyOneDayMonths() {
        val (_, to) = bounds(StatsRange.MONTH, LocalDate.of(2026, 12, 5))
        assertEquals(LocalDate.of(2026, 12, 31), to)
    }

    @Test
    fun yearCoversWholeYear() {
        val (from, to) = bounds(StatsRange.YEAR, LocalDate.of(2026, 7, 4))
        assertEquals(LocalDate.of(2026, 1, 1), from)
        assertEquals(LocalDate.of(2026, 12, 31), to)
    }

    @Test
    fun anchorOnBoundaryStaysInItsOwnRange() {
        // 月末当天翻页时，锚点必须仍落在本月而不是跳到下月
        val dec31 = LocalDate.of(2026, 12, 31)
        val (from, to) = bounds(StatsRange.MONTH, dec31)
        assertTrue(dec31.toEpochDay() in from.toEpochDay()..to.toEpochDay())
    }

    @Test
    fun weekBoundaryAtSundayStillBelongsToSameWeek() {
        // 周日是这一周的最后一天，不能算进下一周（ISO 周一起始的经典坑）
        val sunday = LocalDate.of(2026, 12, 6)
        assertEquals(DayOfWeek.SUNDAY, sunday.dayOfWeek)
        val (from, to) = bounds(StatsRange.WEEK, sunday)
        assertEquals(LocalDate.of(2026, 11, 30), from)
        assertEquals(sunday, to)
    }
}
