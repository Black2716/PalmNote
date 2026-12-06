package com.palmnote.ui.fitness

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.domain.repository.FitnessExerciseHistory
import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.theme.ErrorLight
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.fitness.components.FitnessSparkline
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.StatusHeld
import com.palmnote.ui.theme.TypeScale
import java.time.LocalDate

/**
 * 动作历史曲线：每次训练一个点，纵轴是该次的最重一组。
 *
 * 三条设计决定：
 *
 * 1. **纵轴不从 0 起算**，而是按数据自身 min/max 留 12% 余量。
 *    卧推一个月可能只从 35kg 到 37.5kg，从 0 起算会把整条线压成一条平缝 ——
 *    那正是"看不出有没有进步"的经典做法。
 *
 * 2. **点少时不画折线**：只有 1 次记录时画一个孤点，比强画一条水平线诚实。
 *
 * 3. **计时动作不画重量曲线**（它们的 weight 恒为 0），改画组数或直接给空态 ——
 *    画一条 0 的水平线会被误读成"停滞"。
 */
@Composable
fun ExerciseHistoryCard(history: FitnessExerciseHistory?) {
    val points = history?.points.orEmpty()
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.fitness_history_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(Spacing.xs))
            if (points.isNotEmpty()) {
                Text(
                    stringResource(R.string.fitness_history_count, points.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        HistoryBody(history)
    }
}

/** 曲线 + 三个指标 + 日期区间。拆出来以守住函数长度阈值。 */
@Composable
private fun HistoryBody(history: FitnessExerciseHistory?) {
    val points = history?.points.orEmpty()
    if (points.isEmpty()) {
        Text(
            stringResource(R.string.fitness_history_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    // 计时动作（weight 全 0）没有重量曲线可画：
    // 画一条 0 的水平线会被读成"完全没进步"。
    val weights = points.map { it.bestWeightKg }
    if (weights.all { it <= 0f }) {
        Text(
            stringResource(R.string.fitness_history_timed_only),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    // 统一折线：与体重页同一实现
    FitnessSparkline(
        values = weights,
        modifier = Modifier.fillMaxWidth().height(FitnessSize.sparklineHistory),
        color = ModuleFitness
    )
    Spacer(Modifier.height(Spacing.xxs))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Metric(
            label = stringResource(R.string.fitness_history_best),
            value = formatWeight(history?.bestWeightKg ?: 0f),
            color = ModuleFitness
        )
        Metric(
            label = stringResource(R.string.fitness_history_latest),
            value = formatWeight(history?.latestWeightKg ?: 0f),
            color = MaterialTheme.colorScheme.onSurface
        )
        history?.weightGainKg?.let { gain ->
            val up = gain >= 0f
            Metric(
                label = stringResource(R.string.fitness_history_gain),
                value = (if (up) "+" else "") + formatWeight(gain) + " kg",
                color = if (up) StatusHeld else ErrorLight
            )
        }
    }
    Spacer(Modifier.height(Spacing.xxs))
    Text(
        dateRangeText(points.first().epochDay, points.last().epochDay),
        fontSize = TypeScale.footer,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Metric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}


private fun dateRangeText(fromEpochDay: Long, toEpochDay: Long): String {
    val from = LocalDate.ofEpochDay(fromEpochDay).toString()
    val to = LocalDate.ofEpochDay(toEpochDay).toString()
    return if (from == to) from else from + " → " + to
}
