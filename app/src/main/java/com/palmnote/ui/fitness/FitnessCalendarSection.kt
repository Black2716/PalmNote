package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.CalendarDayGrid
import com.palmnote.ui.components.CalendarGridStyle
import com.palmnote.ui.components.CalendarDayVisual
import com.palmnote.ui.components.CalendarWeekdayHeader
import com.palmnote.ui.components.PillToggle
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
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
import com.palmnote.ui.theme.TypeScale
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
@Suppress("LongMethod")
@Composable
internal fun WeekStrip(
    days: List<FitnessDayCell>,
    monthLabel: String,
    isTodaySelected: Boolean,
    calMode: CalMode,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleMode: () -> Unit,
    onSelect: (java.time.LocalDate) -> Unit,
    onBackToToday: () -> Unit
) {
    val weekLabel = stringResource(R.string.fitness_cal_week)
    val monthLabelText = stringResource(R.string.fitness_cal_month)
    val backToTodayLabel = stringResource(R.string.fitness_cal_back_to_today)
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 56.dp.toPx() }
    var dragDistance = 0f

    Column(
        modifier = Modifier.pointerInput(calMode, swipeThreshold) {
            detectHorizontalDragGestures(
                onHorizontalDrag = { _, delta -> dragDistance += delta },
                onDragEnd = {
                    when {
                        dragDistance <= -swipeThreshold -> onNextPeriod()
                        dragDistance >= swipeThreshold -> onPrevPeriod()
                    }
                    dragDistance = 0f
                },
                onDragCancel = { dragDistance = 0f }
            )
        },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        // Match the shared Life calendar hierarchy: title, period, then the same shared mode toggle.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.fitness_cal_title),
                fontSize = TypeScale.titleM,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !isTodaySelected, onClick = onBackToToday)
                    .semantics {
                        contentDescription = backToTodayLabel
                    },
                maxLines = 1
            )
            Text(
                monthLabel,
                fontSize = TypeScale.metricValue,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 10.dp),
                maxLines = 1
            )
            PillToggle(
                options = listOf(weekLabel, monthLabelText),
                selectedIndex = if (calMode == CalMode.WEEK) 0 else 1,
                onSelect = { selected ->
                    if (selected != if (calMode == CalMode.WEEK) 0 else 1) onToggleMode()
                },
                contentDescriptions = listOf(weekLabel, monthLabelText),
                selectedColor = fitnessTint()
            )
        }
        CalendarWeekdayHeader(
            labels = days.take(7).map { fitnessWeekdayLabel(it.date.dayOfWeek.value) },
            horizontalGap = Spacing.xxs
        )
        CalendarDayGrid(
            days = days.map { day ->
                CalendarDayVisual(
                    date = day.date,
                    isSelected = day.isSelected,
                    isToday = day.isToday,
                    isInDisplayedPeriod = day.isInDisplayedPeriod,
                    markers = if (day.isInDisplayedPeriod && day.trained) listOf(ModuleFitness) else emptyList()
                )
            },
            style = CalendarGridStyle(
                horizontalGap = Spacing.xxs,
                verticalGap = Spacing.xxs,
                selectionColor = fitnessTint(),
                dayTextStyle = FitnessNumerals.metric,
                cornerRadius = FitnessRadius.control,
                markerSize = Spacing.xxs,
                markerGap = 0.dp,
                markerBottomPadding = Spacing.xxs
            ),
            onSelectDate = onSelect
        )
    }
}

@Composable
private fun fitnessWeekdayLabel(isoWeekday: Int): String = when (isoWeekday) {
    1 -> stringResource(R.string.fitness_weekday_mon)
    2 -> stringResource(R.string.fitness_weekday_tue)
    3 -> stringResource(R.string.fitness_weekday_wed)
    4 -> stringResource(R.string.fitness_weekday_thu)
    5 -> stringResource(R.string.fitness_weekday_fri)
    6 -> stringResource(R.string.fitness_weekday_sat)
    else -> stringResource(R.string.fitness_weekday_sun)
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
