package com.palmnote.ui.fitness

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.domain.util.FitnessRest
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing

/**
 * 休息倒计时条。
 *
 * 从 FitnessSessionScreen.kt 拆出：它有自己的完整状态机（倒计时 / 加减 / 跳过），
 * 与「组记录表格」是两件事，放在同一个文件里只会互相淹没。
 */

/**
 * 组间休息条。
 *
 * 放在顶栏下方、内容之上（而不是浮层）：训练中它是一直要看的东西，
 * 浮层会挡住组记录；而它退场后不应有任何残留高度，所以用 AnimatedVisibility
 * 包住整条，而不是留一个空容器。
 *
 * 三个操作对应原版的 subRest / addRest / skipRest。没有做「到点震动」——
 * 那需要 VIBRATE 权限，本模块至今零权限；到点后条消失本身就是提示，
 * 真要强制提醒应当走 PalmNote 已有的通知体系，而不是在这里新开一条权限。
 */
@Composable
internal fun RestBar(
    rest: RestUiState,
    onSub: () -> Unit,
    onAdd: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!rest.active) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ModuleFitness.copy(alpha = 0.10f),
        shape = MaterialTheme.shapes.medium,
        // 1dp 描边是全模块既定的分隔语言，不是随手值：细于 1dp 在深色底上会消失。
        border = androidx.compose.foundation.BorderStroke(
            1.dp, ModuleFitness.copy(alpha = 0.35f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (rest.isTransition) {
                        stringResource(R.string.fitness_rest_transition, formatRestClock(rest.remainingSec))
                    } else {
                        stringResource(R.string.fitness_rest_remaining, formatRestClock(rest.remainingSec))
                    },
                    // 原版 .rest-time 64rpx = 32sp，是全页最大的字 ——
                    // 倒计时是训练中唯一需要"扫一眼就读到"的信息，
                    // 用 14sp 的 titleSmall 完全达不到这个作用。
                    style = FitnessNumerals.clock,
                    fontWeight = FontWeight.Bold,
                    color = ModuleFitness
                )
                if (rest.exerciseName.isNotBlank()) {
                    Text(
                        rest.exerciseName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onSub) {
                Text(stringResource(R.string.fitness_rest_sub), color = ModuleFitness)
            }
            TextButton(onClick = onAdd) {
                Text(stringResource(R.string.fitness_rest_add), color = ModuleFitness)
            }
            TextButton(onClick = onSkip) {
                Text(stringResource(R.string.fitness_rest_skip), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** 剩余秒数 → m:ss。休息不会超过 10 分钟，不需要小时位。 */
internal fun formatRestClock(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}
