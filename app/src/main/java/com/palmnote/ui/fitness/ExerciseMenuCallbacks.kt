package com.palmnote.ui.fitness

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/**
 * 动作卡上的菜单回调集合。
 *
 * 与 SetCallbacks 分开而不是合并：两者的作用对象不同 ——
 * SetCallbacks 操作**某一组**，这一组操作**整个动作**（换顺序、改休息、移除）。
 * 合并会让「加一组」和「移除动作」混在同一个包里，读调用点时看不出作用域。
 *
 * [canMoveUp] / [canMoveDown] 由调用方按 block 在列表里的位置算出 ——
 * 原版这两个值来自 `if (i > 0)` / `if (i < count - 1)`（pages/session/index.js:432-433），
 * 即「首项无上移、末项无下移」。
 */
internal data class ExerciseMenuCallbacks(
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    /** 上移 / 下移；true = 上移。 */
    val onMove: (ExerciseBlock, Boolean) -> Unit,
    val onRemove: (ExerciseBlock) -> Unit,
    /** 改组间休息；第二个参数是秒数。 */
    val onRest: (ExerciseBlock, Int) -> Unit
)

/**
 * 三点菜单的一项动作 + 是否可用。
 *
 * 原版 `pages/session/index.js:428-439` openExMenu 的可用性规则：
 * 首项没有「上移」、末项没有「下移」，其余两项恒在；
 * 原版靠 showActionSheet 的 itemList 动态长度实现，这里用布尔开关表达同一件事。
 */
internal data class ExerciseMenuActions(
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val onRest: () -> Unit,
    val onMoveUp: () -> Unit,
    val onMoveDown: () -> Unit,
    val onRemove: () -> Unit
)

/**
 * 三点菜单本体。
 *
 * 原版用 `wx.showActionSheet`（底部弹出的单项列表）。Compose 无等价控件，
 * 用 AlertDialog 承载同一语义：每个按钮就是列表里的一项，取消 = 点空白关掉菜单。
 * 顺序严格照原版：休息时长 → 上移 → 下移 → 移除动作。
 */
@Composable
internal fun ExerciseMenuDialog(
    exerciseName: String,
    actions: ExerciseMenuActions,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exerciseName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                MenuRow(stringResource(R.string.fitness_ex_menu_rest)) {
                    onDismiss()
                    actions.onRest()
                }
                if (actions.canMoveUp) {
                    MenuRow(stringResource(R.string.fitness_ex_menu_move_up)) {
                        onDismiss()
                        actions.onMoveUp()
                    }
                }
                if (actions.canMoveDown) {
                    MenuRow(stringResource(R.string.fitness_ex_menu_move_down)) {
                        onDismiss()
                        actions.onMoveDown()
                    }
                }
                MenuRow(stringResource(R.string.fitness_ex_menu_remove), danger = true) {
                    onDismiss()
                    actions.onRemove()
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    )
}

/** 菜单里的一行。原版 showActionSheet 的每项就是这种「整行可点」的列表项。 */
@Composable
private fun MenuRow(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.bodyLarge,
        color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            // 48dp 是 Material 的最小可点高度；原版 ActionSheet 每项也是这个量级。
            .heightIn(min = menuRowMinHeight)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.sm)
    )
}

/** 菜单行最小高度。48dp = Material 最小可点区，与原版 ActionSheet 的单项高度同量级。 */
private val menuRowMinHeight = 48.dp

/**
 * 休息时长面板（原版 `pages/session/index.wxml:163-191` 的 `.sheet` 弹层）。
 *
 * 两组九宫格，取值逐字取自原版：
 *   `pages/session/index.js:15` `const SMALL_REST_OPTS = [30, 45, 60, 75, 90, 120];`
 *   `pages/session/index.js:16` `const BIG_REST_OPTS = [60, 90, 120, 150, 180, 210];`
 * 原版 wxml:171/181 用 `.opts-3`（`app.wxss:318-320` `grid-template-columns: repeat(3, 1fr)`），
 * 即**三列**网格。
 *
 * **本项只做「组间休息」，不做「换动作休息」** —— 这不是漏做，是刻意不做：
 * 换动作大休在本模块**没有落库字段**（FitnessRest 用 `transitionRestSec(base) = base + 30` 现算）。
 * 要做它只有两条路，成本都不小：
 *   ① 给 FitnessSet 加 transRestSec 字段 → Room migration + 全部构造点 + 测试；
 *   ② 改成按动作类型查表 → 推翻 FitnessRest.kt 里「不做目标相关分叉」的既有声明。
 * 放一个「能选但选了没用」的假控件比少一个功能更糟，所以整块没放。
 * 待办与取舍记录见 docs/fitness-restsec-vs-original.md。
 */
@Composable
internal fun RestSheetDialog(
    exerciseName: String,
    currentSmallSec: Int,
    onPickSmall: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exerciseName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                if (currentSmallSec <= 0) {
                    // 还没设过：提示当前用的是按动作属性算出来的默认值。
                    Text(
                        stringResource(R.string.fitness_rest_sheet_default, defaultRestText(currentSmallSec)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Spacing.xs))
                }
                Text(
                    stringResource(R.string.fitness_rest_sheet_small),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Spacing.xs))
                // 原版 .opts-3 是三列；这里用 LazyColumn 分块而不是 Grid，
                // 因为只有 6 项，分块后每行 3 个即可，不需要可变列数。
                SMALL_REST_OPTS.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        row.forEach { sec ->
                            Box(Modifier.weight(1f)) {
                                RestOption(
                                    sec = sec,
                                    selected = sec == currentSmallSec,
                                    onClick = { onPickSmall(sec) }
                                )
                            }
                        }
                        // 补空位，保证最后一行仍是三列对齐
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(Spacing.xs))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.fitness_rest_sheet_done), color = ModuleFitness)
            }
        },
    )
}

/*** 一个休息选项格子。原版 `.opt`（`app.wxss:290-299`）：高 88rpx = 44dp，圆角 --r-ctl。 */
@Composable
private fun RestOption(sec: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(FitnessSize.restOption)
            .clip(RoundedCornerShape(FitnessRadius.control))
            .background(
                if (selected) ModuleFitness else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(R.string.fitness_rest_seconds, sec),
            fontSize = TypeScale.chip,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 移除动作的确认框。
 *
 * 原版 `pages/session/index.js:450-454`：
 * ```js
 * const ok = await confirm({
 *   title: '移除动作？',
 *   content: this.data.exercises[i].name,
 *   confirmText: '移除',
 * });
 * if (!ok) return;
 * ```
 * 即：标题 + 动作名 + 「移除」按钮，取消则什么都不做。
 */
@Composable
internal fun RemoveExerciseDialog(
    exerciseName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_ex_remove_title)) },
        text = { Text(exerciseName, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.fitness_ex_remove_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    )
}

/** 当前未设休息时，用这个文案说明「按动作类型自动定的」。 */
private fun defaultRestText(sec: Int): String = if (sec > 0) sec.toString() else "—"

/**
 * 组间休息可选值。**逐字取自原版** `pages/session/index.js:15`：
 * `const SMALL_REST_OPTS = [30, 45, 60, 75, 90, 120];`
 */
private val SMALL_REST_OPTS = listOf(30, 45, 60, 75, 90, 120)
