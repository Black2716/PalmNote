package com.palmnote.ui.fitness.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 折线图 —— 健身模块内**唯一**的 Sparkline 实现。
 *
 * 此前有两份几乎相同的实现（动作历史卡 / 体重页），差异只在
 * 「纵向余量 12% vs 10%」「点半径 4.5 vs 4」「点数阈值 24 vs 20」这些魔法数字上。
 * 合并的意义不是省代码，而是让两处的观感真正一致 ——
 * 用户在同一模块的两页看到两种"不太一样"的折线，就是粗糙感的来源之一。
 *
 * 三条设计决定（沿用原实现的结论，集中写在这里）：
 *
 * 1. **纵向不按 0 起算**，按数据自身 min/max 留 12% 余量。
 *    体重一个月只动 1–2kg，从 0 起算会把整条线压成平缝，什么都看不出来。
 *
 * 2. **单点不画线**：只有一次记录时给一个居中的点，
 *    而不是画一条贯穿全宽的水平线（那是假数据）。
 *
 * 3. **点数多时省掉中间的点**，只留末点加重（表示"现在"）。
 *    30 个点全画小圆会糊成一片，反而看不出趋势。
 */
@Composable
fun FitnessSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    /** 点的标记阈值：超过这个数量就不再画中间点，避免糊成一片。 */
    dotThreshold: Int = 24,
    /** 纵向余量比例。0.12 = 上下各留 6% 空白。 */
    verticalPaddingRatio: Float = 0.12f
) {
    val lineColor = if (color == Color.Unspecified) {
        androidx.compose.material3.MaterialTheme.colorScheme.primary
    } else {
        color
    }

    if (values.isEmpty()) return

    if (values.size == 1) {
        // 只有一个点：居中画一个小圆，而不是一条贯穿全宽的线
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(SINGLE_DOT)
                    .clip(CircleShape)
                    .background(lineColor)
            )
        }
        return
    }

    val min = values.min()
    val max = values.max()
    // 全平时给一个假跨度，避免除零后整条线贴在底边
    val span = (max - min).takeIf { it > 0.01f } ?: 1f

    Canvas(modifier = modifier) {
        val stepX = size.width / (values.size - 1).toFloat()
        val padY = size.height * verticalPaddingRatio
        val usable = size.height - padY * 2

        val points = values.mapIndexed { index, value ->
            val ratio = (value - min) / span
            Offset(
                x = index * stepX,
                // 值越大越靠上
                y = padY + (1f - ratio) * usable
            )
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, color = lineColor, style = Stroke(width = LINE_WIDTH.toPx()))

        if (values.size <= dotThreshold) {
            points.forEach { dot ->
                drawCircle(color = lineColor, radius = DOT_RADIUS.toPx(), center = dot)
            }
        }
        // 最后一个点加重：那是"现在"
        drawCircle(color = lineColor, radius = LAST_DOT_RADIUS.toPx(), center = points.last())
    }
}

/** 折线宽度。两处原本都是 2.5dp，保持。 */
private val LINE_WIDTH: Dp = 2.5.dp

/** 中间点半径。 */
private val DOT_RADIUS: Dp = 2.5.dp

/** 末点半径：比中间点大一圈，表示"现在"。 */
private val LAST_DOT_RADIUS: Dp = 4.dp

/** 单点模式的小圆直径。 */
private val SINGLE_DOT: Dp = 6.dp
