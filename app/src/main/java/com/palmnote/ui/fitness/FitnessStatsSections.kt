package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import com.palmnote.app.R
import com.palmnote.domain.repository.StatsBucket
import com.palmnote.domain.repository.StatsPartSlice
import com.palmnote.domain.repository.StatsRange
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale
import com.palmnote.ui.theme.fitnessTint
import kotlin.math.ceil

/**
 * 统计页的三块内容：柱状图 / 各部位组数 / 两行汇总。
 *
 * 单独成文件而不是追加到 FitnessStatsScreen：
 * 该文件的热力图区（StatsHeatmap / HeatCell）另有改动在进行，拆开后互不覆盖；
 * 也让 Screen 主体的 LazyColumn 列表保持短小（detekt LongMethod 阈值 60 行）。
 *
 * 尺寸折算沿用本模块约定 1rpx = 0.5dp（750rpx 设计稿 ↔ 375dp 屏宽）。
 */

/** 柱状图高度：原版 pages/summary/index.wxss 的 .chart 为 height: 340rpx，340rpx = 170dp。 */
private val CHART_HEIGHT = 170.dp

/** 部位行高：原版 .part-row 为 height: 64rpx，= 32dp。 */
private val PART_ROW_HEIGHT = 32.dp

/** 部位名宽度：原版 .part-name 为 width: 80rpx，= 40dp。 */
private val PART_NAME_WIDTH = 40.dp

/** 组数宽度：原版 .part-sets 为 width: 72rpx，= 36dp。 */
private val PART_SETS_WIDTH = 36.dp

/** 轨道高与圆角：原版 .part-track 为 height: 12rpx / border-radius: 6rpx，= 6dp / 3dp。 */
private val PART_TRACK_HEIGHT = 6.dp
private val PART_TRACK_RADIUS = 3.dp

/** 汇总行高：原版 .row 为 min-height: 96rpx，= 48dp。 */
private val SUMMARY_ROW_HEIGHT = 48.dp

/** 百分比满格。原版 summary/index.js: (p.sets / maxSets) * 100。 */
private const val PERCENT_FULL = 100

/** 最细的一根条也要看得见：原版 summary/index.js:66 的 Math.max(2, ...)。 */
private const val PERCENT_MIN = 2

/**
 * 一次性挂上三块内容。
 *
 * LazyListScope 扩展不加 @Composable：item 的 lambda 自带组合上下文，
 * 扩展函数本身只是往列表里登记条目。
 */
internal fun LazyListScope.statsSections(ui: StatsUiState) {
    val stats = ui.stats ?: return
    // 原版 summary/index.wxml：
    //   <view class="label">{{mode === 'year' ? '每月时长（分钟）' : '每天时长（分钟）'}}</view>
    //   <view class="card chart-card"><canvas type="2d" id="chart" class="chart"></canvas></view>
    if (stats.buckets.any { it.minutes > 0 }) {
        item { StatsChartCard(range = ui.range, buckets = stats.buckets) }
    }

    // 原版 summary/index.wxml：<block wx:if="{{stats.parts.length > 0}}"> 各部位组数 </block>
    // —— 空列表整块不渲染。
    if (stats.parts.isNotEmpty()) {
        item { StatsPartsCard(parts = stats.parts) }
    }

    // 原版 summary/index.wxml 末尾两张 row：练过的动作 N 个 / 完成组数 N 组。
    item {
        StatsSummaryCard(
            exerciseCount = stats.exerciseCount,
            totalSets = stats.totalSets
        )
    }
}

/** 统计分区标题：复用 App 常见的淡色圆形图标徽标，并保留健身绿作为模块强调色。 */
@Composable
internal fun StatsSectionHeading(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(fitnessTint().copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fitnessTint(),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 柱状图卡片。标题文案随粒度切换（周/月 = 每天，年 = 每月）。 */
@Composable
private fun StatsChartCard(range: StatsRange, buckets: List<StatsBucket>) {
    val title = if (range == StatsRange.YEAR) {
        R.string.fitness_stats_chart_monthly
    } else {
        R.string.fitness_stats_chart_daily
    }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        StatsSectionHeading(
            title = stringResource(title),
            icon = Icons.Outlined.BarChart
        )
        Spacer(Modifier.height(Spacing.xs))
        val weekdayLabels = listOf(
            stringResource(R.string.fitness_weekday_mon),
            stringResource(R.string.fitness_weekday_tue),
            stringResource(R.string.fitness_weekday_wed),
            stringResource(R.string.fitness_weekday_thu),
            stringResource(R.string.fitness_weekday_fri),
            stringResource(R.string.fitness_weekday_sat),
            stringResource(R.string.fitness_weekday_sun)
        )
        BucketChart(
            buckets = if (range == StatsRange.WEEK) {
                buckets.map { bucket ->
                    bucket.copy(label = weekdayLabels.getOrNull(bucket.label.toIntOrNull()?.minus(1) ?: -1).orEmpty())
                }
            } else {
                buckets
            }
        )
    }
}

/**
 * 柱状图本体。逐项对齐原版 pages/summary/index.js 的 drawChart()：
 *
 * - buckets.length === 0 就 return（index.js:141）—— 没有桶什么都不画；
 * - const step = maxRaw <= 60 ? 20 : Math.ceil(maxRaw / 3 / 30) * 30;（index.js:148）
 * - const yMax = step * 3;（index.js:149）
 * - const padL = 30; const padT = 8; const padB = 24;（index.js:151-153）
 * - 4 条横线 + 左侧刻度 step * (3 - i)（index.js:158-168）
 * - const slot = plotW / buckets.length;
 *   const barW = Math.max(3, Math.min(22, slot * 0.58));（index.js:170-171）
 * - 柱高 Math.max(3, (b.minutes / yMax) * plotH)，圆角 Math.min(2, barW / 2, h / 2)（index.js:176-179）
 * - 桶标签画在柱下方 8px 处、水平居中（index.js:196-199）
 */
@Composable
private fun BucketChart(buckets: List<StatsBucket>) {
    // 原版 index.js:141：if (buckets.length === 0) return;
    if (buckets.isEmpty()) return

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val barColor = ModuleFitness

    Canvas(modifier = Modifier.fillMaxWidth().height(CHART_HEIGHT)) {
        // 原版 index.js:146-149
        val maxRaw = buckets.maxOf { it.minutes }
        val step = if (maxRaw <= 60) 20 else ceil(maxRaw / 3.0 / 30.0).toInt() * 30
        val yMax = step * 3

        val padL = 30.dp.toPx()
        val padT = 8.dp.toPx()
        val padB = 24.dp.toPx()
        val plotW = size.width - padL
        val plotH = size.height - padT - padB

        drawAxis(step = step, padL = padL, padT = padT, plotH = plotH, gridColor = gridColor, textColor = textColor)
        drawBars(
            buckets = buckets,
            yMax = yMax,
            padL = padL,
            padT = padT,
            plotW = plotW,
            plotH = plotH,
            barColor = barColor,
            textColor = textColor
        )
    }
}

/**
 * 网格与左侧刻度：原版 index.js:158-168。
 *
 * i = 0..3 画 4 条横线，纵轴刻度自上而下为 step*3、step*2、step*1、0，
 * 文字左对齐贴在 x = 0 处、纵向与横线居中对齐（原版 textBaseline = 'middle'）。
 */
private fun DrawScope.drawAxis(
    step: Int,
    padL: Float,
    padT: Float,
    plotH: Float,
    gridColor: Color,
    textColor: Color
) {
    val tickPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = TypeScale.note.toPx()
        color = textColor.toArgb()
        textAlign = android.graphics.Paint.Align.LEFT
    }
    val fm = tickPaint.fontMetrics
    for (i in 0..3) {
        val y = padT + plotH * i / 3f
        drawLine(
            color = gridColor,
            start = Offset(padL, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        val baseline = y - (fm.ascent + fm.descent) / 2f
        drawContext.canvas.nativeCanvas.drawText((step * (3 - i)).toString(), 0f, baseline, tickPaint)
    }
}

/**
 * 柱子与标签：原版 index.js:170-199。
 *
 * slot / barW 的算式、柱高下限 3、圆角上限 2、标签纵向偏移 8 全部照抄原版常量。
 */
private fun DrawScope.drawBars(
    buckets: List<StatsBucket>,
    yMax: Int,
    padL: Float,
    padT: Float,
    plotW: Float,
    plotH: Float,
    barColor: Color,
    textColor: Color
) {
    val labelPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = TypeScale.note.toPx()
        color = textColor.toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
    }
    val ascent = labelPaint.fontMetrics.ascent
    val slot = plotW / buckets.size
    val barW = (slot * 0.58f).coerceIn(3.dp.toPx(), 22.dp.toPx())
    buckets.forEachIndexed { idx, bucket ->
        val cx = padL + slot * (idx + 0.5f)
        // 原版 index.js:176：只有 minutes > 0 才画柱子，0 留白
        if (bucket.minutes > 0) {
            val h = maxOf(3.dp.toPx(), bucket.minutes.toFloat() / yMax * plotH)
            val x = cx - barW / 2f
            val top = padT + plotH - h
            val r = minOf(2.dp.toPx(), barW / 2f, h / 2f)
            drawPath(path = topRoundedBar(x = x, top = top, w = barW, h = h, r = r), color = barColor)
        }
        // 原版 index.js:196-199：label 为空串时不画（月视图只在 1 号与 5 的倍数处标数字）
        if (bucket.label.isNotEmpty()) {
            drawContext.canvas.nativeCanvas.drawText(
                bucket.label,
                cx,
                padT + plotH + 8.dp.toPx() - ascent,
                labelPaint
            )
        }
    }
}

/** 只有上沿圆角的柱子，对应原版 index.js:181-191 的 moveTo / quadraticCurveTo 路径。 */
private fun topRoundedBar(x: Float, top: Float, w: Float, h: Float, r: Float): Path =
    Path().apply {
        moveTo(x, top + h)
        lineTo(x, top + r)
        quadraticTo(x, top, x + r, top)
        lineTo(x + w - r, top)
        quadraticTo(x + w, top, x + w, top + r)
        lineTo(x + w, top + h)
        close()
    }

/** 各部位组数：名称 + 横条 + 组数。 */
@Composable
private fun StatsPartsCard(parts: List<StatsPartSlice>) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        StatsSectionHeading(
            title = stringResource(R.string.fitness_stats_parts),
            icon = Icons.Outlined.FitnessCenter
        )
        Spacer(Modifier.height(Spacing.xs))
        // 满格基准取第一项：原版 summary/index.js:65
        //   const maxSets = stats.parts.length > 0 ? stats.parts[0].sets : 1;
        // parts 已在仓储侧按组数降序，first() 即最大项。
        val maxSets = parts.first().sets.coerceAtLeast(1)
        parts.forEach { slice -> PartRow(slice = slice, maxSets = maxSets) }
    }
}

/** 一行部位分布。 */
@Composable
private fun PartRow(slice: StatsPartSlice, maxSets: Int) {
    // 原版 summary/index.js:66：p.pct = Math.max(2, Math.round((p.sets / maxSets) * 100));
    val pct = maxOf(
        PERCENT_MIN,
        Math.round(slice.sets.toFloat() * PERCENT_FULL / maxSets).toInt()
    )
    Row(
        modifier = Modifier.fillMaxWidth().height(PART_ROW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            partLabel(slice.part),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(PART_NAME_WIDTH)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(PART_TRACK_HEIGHT)
                .clip(RoundedCornerShape(PART_TRACK_RADIUS))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct.toFloat() / PERCENT_FULL)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(PART_TRACK_RADIUS))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
        Text(
            slice.sets.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(PART_SETS_WIDTH)
        )
    }
}

/** 末卡两行：练过的动作 / 完成组数。 */
@Composable
private fun StatsSummaryCard(exerciseCount: Int, totalSets: Int) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        StatsSummaryRow(
            label = stringResource(R.string.fitness_stats_exercises_done),
            value = stringResource(R.string.fitness_stats_value_count, exerciseCount)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        StatsSummaryRow(
            label = stringResource(R.string.fitness_stats_sets_done),
            value = stringResource(R.string.fitness_stats_value_sets, totalSets)
        )
    }
}

/** 单行「左标题 + 右数值」，对应原版 .row { min-height: 96rpx; } + .row-val。 */
@Composable
internal fun StatsSummaryRow(label: String, value: String) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().heightIn(min = SUMMARY_ROW_HEIGHT)
            .padding(horizontal = Spacing.xxs)
    ) {
        // Preserve the compact one-line design at normal sizes, but don't let the unweighted
        // trailing value consume the row width when text scaling or a narrow window is used.
        val useStackedLayout = maxWidth < 240.dp || LocalDensity.current.fontScale >= 1.5f
        if (useStackedLayout) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xxs),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = true
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    softWrap = true
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    softWrap = true
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = true
                )
            }
        }
    }
}
