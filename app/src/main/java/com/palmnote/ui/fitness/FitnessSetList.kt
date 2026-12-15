package com.palmnote.ui.fitness

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import com.palmnote.ui.components.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.fitnessTint
import com.palmnote.ui.theme.TypeScale

/**
 * 组记录的渲染链：表头 → 每组一行 → 行内的可点数值 → 完成按钮。
 *
 * 从 FitnessSessionScreen 里整体拆出来，理由只有一个：这条链自成一套
 * 「表格行语言」——列宽、行高、完成圈三件事必须**一起**改才成立，
 * 分散在页面外壳里会被顶栏/弹层/浮动按钮隔开，改一处看不到另外两处。
 *
 * 阅读顺序就是从表头到组行：先看列怎么分（[SetHeadRow]），
 * 再看一行的三个格子（[WeightCell]/[RepsCell]/[ValueCell]）怎么摆，
 * 最后是右侧的 [DoneToggle]。
 */

/**
 * 组记录的表头：`组 | kg | 次 | ✓`（计时动作是 `组 | 时长 | ✓`）。
 *
 * 原版 `.set-head` 的必要性：没有表头时，用户看到两个并排的数字框
 * 只能靠猜哪个是重量、哪个是次数。表头与数据行的列宽必须严格一致，
 * 所以两边都用同一套 weight 分配。
 *
 * 右侧那个小按钮是「展开发力要点」——放在表头末尾而不是卡片标题旁，
 * 是因为它属于「怎么看这一组」的控制，不属于「这是哪个动作」。
 */
@Composable
internal fun SetHeadRow(
    timed: Boolean,
    cueExpanded: Boolean = false,
    onToggleCue: () -> Unit
) {
    val cueLabel = stringResource(R.string.fitness_cue_accessibility_label)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(headRowHeight)
    ) {
        HeadCell(
            text = stringResource(R.string.fitness_set_column),
            modifier = Modifier.width(indexColWidth)
        )
        if (timed) {
            HeadCell(
                text = stringResource(R.string.fitness_duration_column),
                modifier = Modifier.weight(1f)
            )
        } else {
            HeadCell(
                text = stringResource(R.string.fitness_weight_column),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(Spacing.xs))
            HeadCell(
                text = stringResource(R.string.fitness_reps_column),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.width(Spacing.xs))
        Box(
            modifier = Modifier
                .size(FitnessSize.doneTouch)
                .toggleable(
                    value = cueExpanded,
                    enabled = true,
                    role = Role.Switch,
                    onValueChange = { onToggleCue() }
                )
                .semantics { contentDescription = cueLabel },
            contentAlignment = Alignment.Center
        ) {
            Text(
                stringResource(R.string.fitness_cue_toggle),
                style = MaterialTheme.typography.labelSmall,
                color = fitnessTint()
            )
        }
    }
}

@Composable
private fun HeadCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

/**
 * 表头行高。
 *
 * 原版 `.set-head` 64rpx = **32dp**（2026-12-06 复核 session/index.wxss 原文）。
 * 此前写 20dp 是凭「比数据行矮」的直觉估的，原版并没有这个设定。
 *
 * 注意：拆分 FitnessSetList.kt 时这条曾被带回旧值 20dp，
 * 因为迁移只搬代码没搬已验证的数值结论 —— 改这类常量前请回查 wxss。
 */
private val headRowHeight = 32.dp

/**
 * 序号触摸列宽。
 * 原版视觉列宽 28dp；这里扩到与完成按钮相同的 44dp 触摸宽度，组号仍居中显示。
 * 表头「组」和数据行共用本常量，保证两侧列对齐。
 */
private val indexColWidth = FitnessSize.doneTouch

/**
 * 组行上的五个动作，打包成一个参数。
 *
 * 合并的原因与 FitnessSessionScreen 的 PickerCallbacks 相同：逐个传会让
 * ExerciseBlockCard 的参数个数顶到 detekt 的 LongParameterList 阈值（10），
 * 而这几个回调只在「操作某一组」时一起出现，合成一组语义更清楚。
 */
internal data class SetCallbacks(
    val onToggle: (FitnessSet) -> Unit,
    val onEdit: (FitnessSet, SetField) -> Unit,
    val onRpe: (FitnessSet, String) -> Unit,
    /** 给这个动作加一组（原版 pages/session/index.js:392 addSet）。 */
    val onAddSet: (ExerciseBlock) -> Unit,
    /** 请求删除某一组（原版 pages/session/index.js:410 openSetMenu）。 */
    val onDeleteSet: (FitnessSet) -> Unit
)

/**
 * 「+ 加一组」行（原版 `pages/session/index.wxml:92` 的 `.add-set`）。
 *
 * 原版尺寸：`pages/session/index.wxss:274-279`
 *   `.add-set { height: 80rpx; display: flex; align-items: center; color: var(--ink-2); }`
 * 80rpx = 40dp。整行可点而不是只有文字可点 —— 原版是 `bindtap` 挂在容器上。
 */
@Composable
internal fun AddSetRow(editable: Boolean, onAdd: () -> Unit) {
    if (!editable) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(addSetRowHeight)
            .clickable(onClick = onAdd),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            stringResource(R.string.fitness_add_set),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 「+ 加一组」行高。原版 `.add-set { height: 80rpx }` = 40dp（wxss:275）。
 */
private val addSetRowHeight = 44.dp

/**
 * 删除某一组的确认框。
 *
 * 原版用 `wx.showActionSheet({ itemList: [\`删除第 ${j + 1} 组\`] })`
 * （`pages/session/index.js:414-415`）：一个只有单项的底部菜单，点该项即删。
 * Compose 没有等价的原生控件，用 AppDialog 承载同一语义 ——
 * 确认按钮就是那个唯一的菜单项，取消按钮对应「点空白关掉菜单」。
 */
@Composable
private fun DeleteSetDialog(setIndex: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_delete_set, setIndex)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.fitness_delete), color = fitnessTint())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    )
}

/**
 * 一组。整行可长按删除，组号本身也可点删除 ——
 * 与原版 `pages/session/index.wxml:61-72` 一致：
 *   `<view class="set-row ..." bindlongpress="openSetMenu">`
 *   `<text class="c-idx num" ... bindtap="openSetMenu">{{j + 1}}</text>`
 * 两者都通向同一个 openSetMenu，二选一是为了让手指停在哪都能删。
 */
@OptIn(ExperimentalFoundationApi::class)

/**
 * 组号单元格。
 *
 * 原版 wxml:72 给组号单独挂了 bindtap="openSetMenu"，与整行长按同一条路径 ——
 * 长按不好发现，点组号更直观。抽成独立 Composable 是为守住 SetRow 的 LongMethod 阈值。
 */

/**
 * 计时组的时长单元格。
 *
 * 抽出来是为了守住 SetRow 的 LongMethod 阈值；顺带把「按部位选单位」的判断关在这里，
 * 别让 SetRow 关心 cardio 该按分钟还是按秒显示。
 */
@Composable
private fun TimedValueCell(
    set: FitnessSet,
    editable: Boolean,
    onEdit: (SetField) -> Unit,
    modifier: Modifier = Modifier
) {
    ValueCell(
        text = if (set.durationSec > 0) {
            setupSecondsText(set.durationSec, com.palmnote.domain.model.FitnessPart.fromKey(set.part))
        } else {
            DASH
        },
        enabled = editable,
        onClick = { onEdit(SetField.DURATION) },
        // weight 是 RowScope 的扩展，只能由调用方（处在 Row 里）给，
        // 不能在这个函数内部直接写 —— 它不在 RowScope 上。
        modifier = modifier
    )
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SetIndexCell(index: Int, dim: Float, editable: Boolean, canDelete: Boolean, onRequestDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.fitness_set_delete_accessibility, index)
    Box(
        modifier = Modifier
            .width(indexColWidth)
            .height(FitnessSize.setRow)
            .combinedClickable(
                enabled = editable && canDelete,
                onClickLabel = deleteLabel,
                onLongClickLabel = deleteLabel,
                role = Role.Button,
                onClick = onRequestDelete,
                onLongClick = onRequestDelete
            )
            .semantics { contentDescription = deleteLabel },
        contentAlignment = Alignment.Center
    ) {
        Text(
            index.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = dim)
        )
    }
}
@Composable
internal fun SetRow(
    set: FitnessSet,
    timed: Boolean,
    editable: Boolean,
    canDelete: Boolean = true,
    onToggle: () -> Unit,
    onEdit: (SetField) -> Unit,
    onRpe: (String) -> Unit,
    onRequestDelete: () -> Unit
) {
    val dim = if (set.done) 0.55f else 1f
    // 删除确认挂在行这一层：原版 openSetMenu 是先弹 ActionSheet 再删，
    // 不是直接删。这里用同一个布尔承载。
    var confirming by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            // 固定行高：多组之间严格等距，组内数值跳动也不会让行变高变矮。
            // 之前靠内容撑开，打出 4 位数字时整行会比 3 位时高一点点。
            modifier = Modifier
                .fillMaxWidth()
                .height(FitnessSize.setRow)
                // 原版 bindlongpress 挂在整行；这里同位置，且只在可编辑时生效
                // （已结束的训练是历史快照，不允许增减组）。
                .combinedClickable(
                    enabled = editable && canDelete,
                    onLongClickLabel = stringResource(R.string.fitness_set_delete_accessibility, set.setIndex),
                    onLongClick = { confirming = true },
                    onClick = {}
                )
        ) {
            SetIndexCell(
                index = set.setIndex,
                dim = dim,
                editable = editable,
                canDelete = canDelete,
                onRequestDelete = { confirming = true }
            )
            if (timed) {
                TimedValueCell(set = set, editable = editable, onEdit = onEdit, modifier = Modifier.weight(1f))
            } else {
                WeightCell(
                    set = set,
                    editable = editable,
                    onClick = { onEdit(SetField.WEIGHT) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(Spacing.xs))
                RepsCell(
                    set = set,
                    editable = editable,
                    onClick = { onEdit(SetField.REPS) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            DoneToggle(done = set.done, editable = editable, onToggle = onToggle)
        }
        // 主观强度只在**已完成**的组上出现：没做完的组谈"吃力/轻松"没有意义，
        // 而且它会挤占正在输入时的注意力。
        if (set.done && !timed) {
            RpeChips(current = set.rpe, editable = editable, onPick = onRpe)
        }
    }
    if (confirming) {
        DeleteSetDialog(
            setIndex = set.setIndex,
            onDismiss = { confirming = false },
            onConfirm = {
                confirming = false
                onRequestDelete()
            }
        )
    }
}

/**
 * 两档主观强度。再点一次同一档 = 取消（与原版 onPickRpe 的同一语义）。
 *
 * 只有两档是刻意的：RPE 1–10 在训练中没人能稳定给出，
 * 而"还能再来几个 / 到极限了"是身体能直接感知的判断。
 */
@Composable
private fun RpeChips(current: String, editable: Boolean, onPick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .selectableGroup()
            .padding(
                start = indexColWidth, top = Spacing.rowGap, bottom = Spacing.rowGap
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
    ) {
        RpeChip(
            label = stringResource(R.string.fitness_rpe_easy),
            selected = current == "easy",
            editable = editable
        ) { onPick(if (current == "easy") "" else "easy") }
        RpeChip(
            label = stringResource(R.string.fitness_rpe_hard),
            selected = current == "hard",
            editable = editable
        ) { onPick(if (current == "hard") "" else "hard") }
    }
}

@Composable
private fun RpeChip(label: String, selected: Boolean, editable: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(FitnessRadius.small))
            .background(
                if (selected) ModuleFitness.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .toggleable(
                value = selected,
                enabled = editable,
                role = Role.RadioButton,
                onValueChange = { onClick() }
            )
            .semantics { contentDescription = label }
            .padding(horizontal = Spacing.xs, vertical = Spacing.rowGap)
    ) {
        Text(
            label,
            fontSize = TypeScale.chip,
            color = if (selected) fitnessTint() else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 「上次 30 kg × 8」/「上次 45 秒」。计时动作与重量动作两种口径分开。 */
@Composable
internal fun lastPerformanceText(block: ExerciseBlock): String {
    val last = block.last ?: return ""
    return if (block.timed) {
        stringResource(R.string.fitness_last_performance_timed, last.durationSec)
    } else {
        stringResource(
            R.string.fitness_last_performance,
            formatWeight(last.weightKg),
            last.reps
        )
    }
}

/** 空值占位：用长横线而不是 0，避免把"没填"读成"做了 0 次"。 */
private const val DASH = "—"

@Composable
private fun WeightCell(
    set: FitnessSet,
    editable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = stringResource(R.string.fitness_weight_unit)
    ValueCell(
        text = if (set.weightKg > 0f) formatWeight(set.weightKg) + " " + unit else DASH,
        enabled = editable,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun RepsCell(
    set: FitnessSet,
    editable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = stringResource(R.string.fitness_reps_unit)
    ValueCell(
        text = if (set.reps > 0) set.reps.toString() + " " + unit else DASH,
        enabled = editable,
        onClick = onClick,
        modifier = modifier
    )
}

/**
 * 完成按钮。
 *
 * 视觉直径 22dp（原版 44rpx），但**触摸区仍是 44dp** ——
 * 训练中手指在动，22dp 的可点区域太小、经常点不中。
 * 做法是外层 44dp 透明热区 + 内层 22dp 圆盘，
 * 这样看起来克制、点起来不费劲。
 */
@Composable
private fun DoneToggle(done: Boolean, editable: Boolean, onToggle: () -> Unit) {
    val actionLabel = stringResource(
        if (done) R.string.fitness_set_mark_incomplete else R.string.fitness_set_mark_complete
    )
    Box(
        modifier = Modifier
            .size(FitnessSize.doneTouch)
            .clip(CircleShape)
            .toggleable(
                value = done,
                enabled = editable,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            )
            .semantics { contentDescription = actionLabel },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(FitnessSize.doneVisual)
                .clip(CircleShape)
                .background(if (done) ModuleFitness else Color.Transparent)
                // 1.5dp 是圆形描边的既定粗细（同各处 1dp 直边描边的圆角版本）：
                // 直边用 1dp 因为像素网格能对齐，圆弧上 1dp 会显细，故加半像素补偿。
                .border(
                    width = if (done) 0.dp else 1.5.dp,
                    color = if (done) ModuleFitness else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(FitnessIcon.inline)
                )
            }
        }
    }
}

@Composable
private fun ValueCell(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            // 小件圆角（10dp），与日历格/缩略图同一档；用 token 而不是 shapes.small
            .clip(RoundedCornerShape(FitnessRadius.small))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Spacing.xs, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            // 等宽数字：重量从 9 跳到 10 时格子宽度不变，右侧完成按钮不会横移
            style = FitnessNumerals.metric,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 计时动作的时长显示。
 *
 * 等价于原版 utils/config.js 的 timedUnit + storage.formatSet：
 *   cardio  -> { label: 分钟, factor: 60 }   显示 Math.round(sec/60*10)/10
 *   stretch -> { label: 秒,   factor: 1  }   显示原值
 *
 * 之前统一显示「N 秒」：一条 20 分钟的有氧会写成「1200 秒」，用户读不出这是 20 分钟。
 * 只有 cardio 需要折算，拉伸本来就是按秒练的。
 */
@Composable
private fun setupSecondsText(sec: Int, part: com.palmnote.domain.model.FitnessPart): String {
    if (part == com.palmnote.domain.model.FitnessPart.CARDIO) {
        // Math.round(x * 10) / 10 等价于保留 1 位小数
        val minutes = kotlin.math.round(sec / 60f * 10f) / 10f
        val text = if (minutes % 1f == 0f) minutes.toInt().toString() else minutes.toString()
        return text + " " + stringResource(R.string.fitness_minutes_unit)
    }
    return sec.toString() + " " + stringResource(R.string.fitness_seconds_unit)
}
