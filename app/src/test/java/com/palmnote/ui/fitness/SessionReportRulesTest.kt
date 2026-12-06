package com.palmnote.ui.fitness

import com.palmnote.domain.repository.FitnessExerciseDelta
import com.palmnote.domain.repository.FitnessSessionReport
import com.palmnote.domain.model.FitnessSessionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 训练总结页的分类规则测试。
 *
 * 这些规则错了**不会崩**，只会把退步显示成进步 —— 那种错误只有认真核对数据才会发现，
 * 所以必须由测试守住。重点覆盖三处最容易写反的地方：
 * 1. 首次练（无上次数据）必须是 FIRST_TIME 而不是 RECORD；
 * 2. 0.5kg 容差内必须判持平，否则每行都是箭头等于没有信息；
 * 3. 展示顺序固定（破纪录在前，退步在后）。
 */
class SessionReportRulesTest {

    private fun delta(
        name: String = "卧推",
        volume: Float = 1000f,
        prevVolume: Float? = null,
        deltaKg: Float? = null
    ) = FitnessExerciseDelta(
        exerciseId = "e1",
        name = name,
        partKey = "chest",
        doneSets = 4,
        totalReps = 32,
        volumeKg = volume,
        bestWeightKg = 50f,
        previousVolumeKg = prevVolume,
        volumeDeltaKg = deltaKg
    )

    private fun report(rows: List<FitnessExerciseDelta>, records: List<String> = emptyList()) =
        FitnessSessionReport(
            summary = FitnessSessionSummary(
                id = 1,
                dateEpochDay = 0,
                title = "推",
                startedAt = 0,
                finishedAt = 1,
                durationSec = 600,
                doneSets = 4,
                totalSets = 4,
                volumeKg = 1000f,
                exerciseCount = rows.size
            ),
            exercises = rows,
            previousSessionId = 1,
            totalVolumeKg = 1000f,
            previousTotalVolumeKg = 800f,
            personalRecords = records
        )

    @Test
    fun firstTimeBeatsRecord() {
        // 首次练：没有上次数据，同时它也会"超过历史最重"（历史为 0）。
        // 必须显示"首次"而不是"破纪录" —— 后者会误导用户以为突破了什么。
        val d = delta(name = "新动作", prevVolume = null)
        assertEquals(DeltaKind.FIRST_TIME, SessionReportRules.classify(d, listOf("新动作")))
    }

    @Test
    fun recordWhenBeatingHistory() {
        val d = delta(name = "卧推", prevVolume = 900f, deltaKg = 100f)
        assertEquals(DeltaKind.RECORD, SessionReportRules.classify(d, listOf("卧推")))
    }

    @Test
    fun improvedBeyondTolerance() {
        val d = delta(prevVolume = 900f, deltaKg = SessionReportRules.TOLERANCE + 0.1f)
        assertEquals(DeltaKind.IMPROVED, SessionReportRules.classify(d, emptyList()))
    }

    @Test
    fun declinedBeyondTolerance() {
        val d = delta(prevVolume = 900f, deltaKg = -SessionReportRules.TOLERANCE - 0.1f)
        assertEquals(DeltaKind.DECLINED, SessionReportRules.classify(d, emptyList()))
    }

    @Test
    fun withinToleranceIsSame() {
        // 容差边界内一律持平：99.8kg 与 100kg 的容量差看不出趋势，
        // 显示箭头只会制造噪音。
        val d = delta(prevVolume = 1000f, deltaKg = 0.3f)
        assertEquals(DeltaKind.SAME, SessionReportRules.classify(d, emptyList()))
    }

    @Test
    fun toleranceBoundaryIsExact() {
        val atEdge = delta(prevVolume = 1000f, deltaKg = SessionReportRules.TOLERANCE)
        assertEquals("恰好等于容差应判持平（用 > 而非 >=）", DeltaKind.SAME,
            SessionReportRules.classify(atEdge, emptyList()))
    }

    @Test
    fun percentTextNeedsPrevious() {
        assertNull(SessionReportRules.percentText(delta(prevVolume = null)))
        assertNull("上次为 0 时无法算百分比", SessionReportRules.percentText(delta(prevVolume = 0f)))
    }

    @Test
    fun percentTextSignsAndRounding() {
        assertEquals("+25%", SessionReportRules.percentText(delta(volume = 1000f, prevVolume = 800f)))
        assertEquals("-20%", SessionReportRules.percentText(delta(volume = 800f, prevVolume = 1000f)))
    }

    @Test
    fun totalPercentUsesOneDecimal() {
        assertEquals("+25.0%", SessionReportRules.totalPercentText(1000f, 800f))
        assertNull(SessionReportRules.totalPercentText(1000f, null))
        assertNull(SessionReportRules.totalPercentText(1000f, 0f))
    }

    @Test
    fun rowsAreSortedRecordImprovedFirstTimeSameDeclined() {
        val rows = report(
            rows = listOf(
                delta(name = "退步项", prevVolume = 1000f, deltaKg = -100f),
                delta(name = "持平项", prevVolume = 1000f, deltaKg = 0f),
                delta(name = "首次项", prevVolume = null),
                delta(name = "进步项", prevVolume = 1000f, deltaKg = 200f),
                delta(name = "纪录项", prevVolume = 1000f, deltaKg = 300f)
            ),
            records = listOf("纪录项")
        )
        val kinds = SessionReportRules.buildRows(rows).map { it.kind }
        assertEquals(
            listOf(
                DeltaKind.RECORD, DeltaKind.IMPROVED, DeltaKind.FIRST_TIME,
                DeltaKind.SAME, DeltaKind.DECLINED
            ),
            kinds
        )
    }
}
