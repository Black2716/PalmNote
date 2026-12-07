package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.ui.components.MiniStat
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.fitnessTint

/**
 * 首页的日历与统计区块：周/月视图、日历格、三项累计指标。
 *
 * 从 FitnessScreen.kt 拆出：那个文件同时承载顶栏、计划列表、会话卡与日历，
 * 已接近 780 行；日历这一块与其余部分是**独立职责**（只读 ui.calMode 与 ui.weekDays），
 * 拆开后两边都能单独改动而不互相干扰。
 */

/**
 * 一周七天的条带。
 *
 * 「有训练」用模块色实心小圆点而不是整格染色：整格染色会和「今天」「选中」两个
 * 同样靠底色表达的语义打架（护眼/夜间的主题色差异下尤其糊）。
 */
@Composable
internal fun WeekStrip(
    days: List<FitnessDayCell>,
    monthLabel: String,
    isCurrentWeek: Boolean,
    calMode: CalMode,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onToggleMode: () -> Unit,
    onSelect: (java.time.LocalDate) -> Unit,
    onBackToToday: () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevWeek) {
                Icon(Icons.Filled.ChevronLeft, stringResource(R.string.fitness_prev_week))
            }
            Text(
                monthLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = onNextWeek) {
                Icon(Icons.Filled.ChevronRight, stringResource(R.string.fitness_next_week))
            }
            // 周/月切换（原版 toggleCalMode）。用文字按钮而不是图标：
            // 「周」「月」两个字比任何日历图标都省解释。
            TextButton(onClick = onToggleMode) {
                Text(
                    stringResource(
                        if (calMode == CalMode.WEEK) R.string.fitness_cal_month
                        else R.string.fitness_cal_week
                    ),
                    color = fitnessTint(),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        if (!isCurrentWeek) {
            TextButton(
                onClick = onBackToToday,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    stringResource(R.string.fitness_back_to_today),
                    color = fitnessTint(),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        if (calMode == CalMode.WEEK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                days.forEach { cell ->
                    DayColumn(
                        cell = cell,
                        onClick = { onSelect(cell.date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            MonthGrid(days = days, onSelect = onSelect)
        }
    }
}

/**
 * 月视图的 7 列网格。
 *
 * 末行不足 7 个时用 Spacer 补位：不补的话最后一行的格子会被 weight 拉伸，
 * 宽度与上面各行不一致（一行 5 个和一行 7 个看起来像两种组件）。
 */
@Composable
private fun MonthGrid(days: List<FitnessDayCell>, onSelect: (java.time.LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        days.chunked(7).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
            ) {
                row.forEach { cell ->
                    DayColumn(
                        cell = cell,
                        onClick = { onSelect(cell.date) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * 日历的一格。
 *
 * **圆形数字 + 上方星期 + 下方训练点**，与原版 `pages/train` 的 `.cal-day`
 * （68rpx 圆形、border-radius:50%）同一形态。
 *
 * 之前是圆角矩形块，整块像个表格单元格 —— 七列连排时视觉上"很表格"，
 * 这也是日历看起来笨重的主要原因。改成圆形后只有"哪几天练了"被强调，
 * 其余留白，节奏才对。
 *
 * 三态的区分靠**底色**而不是边框：
 * - 选中 = 实心模块色 + 反白数字
 * - 今天 = 模块色 10% 淡底
 * - 其余 = 无底
 * 之前用 1dp 边框圈七列，等于给每一天都描了个框，视觉噪音翻倍。
 */
@Composable
private fun DayColumn(cell: FitnessDayCell, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(FitnessRadius.control.let { androidx.compose.foundation.shape.RoundedCornerShape(it) })
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            cell.weekdayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.xxs))
        // 圆形数字盘
        Box(
            modifier = Modifier
                .size(FitnessSize.dayCell)
                .clip(CircleShape)
                .background(
                    when {
                        cell.isSelected -> ModuleFitness
                        cell.isToday -> ModuleFitness.copy(alpha = 0.10f)
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                cell.dayOfMonth.toString(),
                style = FitnessNumerals.metric,
                fontWeight = if (cell.isToday || cell.isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (cell.isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        // 训练标记点：没练时占位但透明，保证每格高度一致
        Box(
            Modifier
                .size(Spacing.xxs)
                .clip(CircleShape)
                .background(
                    when {
                        // 选中态的圆点**不能**用 onPrimary：深色主题下它是近黑色，
                        // 落在卡片的深灰底上等于隐形（截图上表现为一个看不见的黑点）。
                        // 选中时圆在模块色实心圆**外部**的卡底上，所以恒用模块色。
                        cell.trained -> ModuleFitness
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    }
                )
        )
    }
}

/** 三项累计指标：容量 / 天数 / 次数。与 OpenFitLog 的个人页同口径，但只保留这三个。 */
@Composable
internal fun StatsRow(stats: com.palmnote.domain.repository.FitnessStats) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        StatCell(
            label = stringResource(R.string.fitness_stats_volume),
            value = formatWeight(stats.totalVolumeKg),
            modifier = Modifier.weight(1f)
        )
        StatCell(
            label = stringResource(R.string.fitness_stats_days),
            value = stats.trainedDays.toString(),
            modifier = Modifier.weight(1f)
        )
        StatCell(
            label = stringResource(R.string.fitness_stats_sessions),
            value = stats.sessionCount.toString(),
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 首页的三项统计格。
 *
 * 内层用全 App 统一的 [MiniStat]，外层保留卡片：MiniStat 只负责
 * 「数值 + 标签」的排版，不负责容器；账单/生活模块也是这么用的
 * （卡片 + MiniStat），这里保持一致。
 *
 * 内边距用 ModuleCard 默认的 12dp，不再单独传 10dp ——
 * 那个 10dp 是历史遗留，会让本页卡片与非本页卡片内边距差 2dp。
 */
@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    ModuleCard(modifier = modifier) {
        MiniStat(
            label = label,
            value = value,
            color = fitnessTint(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
