package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessPart
import com.palmnote.ui.components.StatusChip
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/**
 * 一个动作在训练页里的整张卡：封面 → 标题行 → 上次成绩 → 组记录表。
 *
 * 从 FitnessSessionScreen 拆出来的理由：卡片是**一屏里重复出现的单元**，
 * 而页面外壳只出现一次。两者改动频率不同，放一起时读卡片的实现
 * 要在顶栏、弹层、浮动按钮之间来回跳。
 *
 * 组行本身不在这里（见 FitnessSetList.kt），这里只负责「怎么把一个动作
 * 和它那一组组号摆在一张卡里」。
 */

/**
 * 动作封面缩略图 —— **与原版训练页同一形态**。
 *
 * 原版 `pages/session/index.wxml` 里，列表中的每个动作左侧就是一张封面图
 * （`<image mode="aspectFill" lazy-load>`），点它才进 `pages/exercise-detail` 播视频。
 * 列表里从头到尾**不放播放器** —— 这正是之前三个问题的根源：
 * 我在列表里内嵌了 6 个 ExoPlayer，于是黑屏、卡顿、共用状态导致串台。
 *
 * 现在的分工：
 * - 封面：Coil 按 URL 直取并自缓存（几百 KB 的 JPG，失败就整块不渲染）；
 * - 视频：只在详情页里播，一次只有一个播放器实例。
 */
@Composable
private fun ExerciseThumb(
    posterUrl: String?,
    imageLoader: coil3.ImageLoader,
    onClick: () -> Unit
) {
    // 与 colocate 解耦：加载失败就什么都不画，留出空的占位宽度即可（原版同款降级）
    if (posterUrl.isNullOrBlank()) return
    AsyncImage(
        model = posterUrl,
        contentDescription = stringResource(R.string.fitness_media_play),
        // 带 Referer 的 loader（进程级单例）；未就绪时回落到 Coil 默认单例
        imageLoader = imageLoader ?: coil3.SingletonImageLoader.get(LocalContext.current),
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(FitnessSize.thumb)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
    )
}

/**
 * 动作卡头部：标题独占一行，部位、完成度和菜单位于下方信息行。
 *
 * 三点菜单的位置照原版 `pages/session/index.wxml:42-44`：
 *   `<view class="ex-more tap-fx" bindtap="openExMenu"><view class="ic i i-more" /></view>`
 * 它挂在动作头部的信息行尾部（ex-head 内），不是卡片外侧。
 * 原版视觉图标容器为 36dp；这里把透明触摸区扩到 48dp，保留图标视觉尺寸，
 * 让训练时的菜单更容易点中。按钮仍靠右对齐。
 */
@Composable
internal fun ExerciseBlockHeader(
    block: ExerciseBlock,
    expanded: Boolean,
    onOpenMenu: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        // 标题独占一行；长动作名省略而不是与部位、完成度和菜单争抢宽度。
        Text(
            text = block.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            PartChip(block.part)
            Spacer(Modifier.width(Spacing.xs))
            Text(
                block.doneCount.toString() + "/" + block.sets.size,
                style = MaterialTheme.typography.labelMedium,
                color = if (block.isComplete) ModuleFitness
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onOpenMenu != null) {
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(exerciseMenuTouch)
                        .clickable(onClick = onOpenMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        stringResource(R.string.fitness_ex_menu_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(FitnessIcon.action)
                    )
                }
            }
        }
        // 发力要点默认折叠，展开后放在固定信息行下方，不改变标题与操作控件的布局。
        if (expanded && block.cue.isNotBlank()) {
            Text(
                block.cue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
/**
 * 三点按钮的触摸区。原版 `.ex-more` 是 72rpx = **36dp**（pages/session/index.wxss:66-67）。
 *
 * 视觉图标维持原版尺寸，触摸范围扩到 48dp；信息行独占标题下方，不会挤压动作名称。
 */
private val exerciseMenuTouch = 48.dp

/** 一个动作的卡：动作头部（标题 + 部位 + 完成度）+ 每一组。 */
@Composable
internal fun ExerciseBlockCard(
    block: ExerciseBlock,
    editable: Boolean,
    sets: SetCallbacks,
    menu: ExerciseMenuCallbacks,
    posterUrl: (String) -> String?,
    imageLoader: coil3.ImageLoader?,
    onOpenDetail: (String) -> Unit
) {
    // 描述展开状态。默认收起：一屏能多显示一整个动作的组记录。
    var expanded by remember { mutableStateOf(false) }
    // 三个弹层互斥，用一个状态而不是三个布尔：从菜单点「休息时长」要先关菜单再开面板，
    // 三个独立布尔容易出现两个同时为 true 的非法中间态。
    var dialog by remember { mutableStateOf(BlockDialog.NONE) }
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        tint = if (block.isComplete) ModuleFitness.copy(alpha = 0.05f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExerciseThumb(
                posterUrl = posterUrl(block.exerciseId),
                imageLoader = imageLoader
                    ?: coil3.SingletonImageLoader.get(LocalContext.current),
                onClick = { onOpenDetail(block.exerciseId) }
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                ExerciseBlockHeader(
                    block = block,
                    expanded = expanded,
                    onOpenMenu = if (editable) ({ dialog = BlockDialog.MENU }) else null
                )
            }
        }
        // 上一次练到的数值：只在有历史且训练进行中时显示。
        // 已结束的训练里再显示"上次"没有意义 —— 那次练完了，参考对象应当是它自己之前的记录。
        if (editable && block.last != null) {
            Text(
                lastPerformanceText(block),
                fontSize = TypeScale.note,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.xxs))
        }
        SetHeadRow(timed = block.timed, cueExpanded = expanded, onToggleCue = { expanded = !expanded })
        block.sets.forEach { set ->
            SetRow(
                set = set,
                timed = block.timed,
                editable = editable,
                canDelete = block.sets.size > 1,
                onToggle = { sets.onToggle(set) },
                onRpe = { rpe -> sets.onRpe(set, rpe) },
                onEdit = { field -> sets.onEdit(set, field) },
                onRequestDelete = { sets.onDeleteSet(set) }
            )
        }
        // 「+ 加一组」在组行之后、RPE 之前 —— 与原版 wxml:92 的位置一致
        // （原版 .add-set 紧跟在 set-row 循环之后，rpe 块在它下面）。
        AddSetRow(editable = editable, onAdd = { sets.onAddSet(block) })
    }
    // 三个弹层挂在卡片外层：它们是这一张卡的菜单，不属于卡内某一行。
    // 抽成独立函数只为守住 detekt 的 LongMethod 阈值（60 行）。
    BlockDialogs(
        block = block,
        menu = menu,
        dialog = dialog,
        onDialogChange = { dialog = it }
    )
}

/** 动作卡上可打开的弹层。三者互斥。 */
private enum class BlockDialog { NONE, MENU, REST, REMOVE }

/**
 * 动作卡的三个弹层：三点菜单 / 组间休息 / 移除确认。
 *
 * 三者的开关状态都由 [ExerciseBlockCard] 持有（互相有依赖：从菜单点「休息时长」
 * 要先关菜单再开面板），这里只负责按状态渲染。
 */
@Composable
private fun BlockDialogs(
    block: ExerciseBlock,
    menu: ExerciseMenuCallbacks,
    dialog: BlockDialog,
    onDialogChange: (BlockDialog) -> Unit
) {
    val dismiss = { onDialogChange(BlockDialog.NONE) }
    if (dialog == BlockDialog.MENU) {
        ExerciseMenuDialog(
            exerciseName = block.name,
            actions = ExerciseMenuActions(
                canMoveUp = menu.canMoveUp,
                canMoveDown = menu.canMoveDown,
                onRest = { onDialogChange(BlockDialog.REST) },
                onMoveUp = { menu.onMove(block, true) },
                onMoveDown = { menu.onMove(block, false) },
                // 原版 removeExercise 先 confirm 再删（pages/session/index.js:449-455），
                // 这里同样不直接删，先开确认框；确认后由外层回调走 Repository。
                onRemove = { onDialogChange(BlockDialog.REMOVE) }
            ),
            onDismiss = dismiss
        )
    }
    if (dialog == BlockDialog.REST) {
        RestSheetDialog(
            exerciseName = block.name,
            currentSmallSec = block.sets.firstOrNull()?.restSec ?: 0,
            onPickSmall = { sec ->
                dismiss()
                menu.onRest(block, sec)
            },
            onDismiss = dismiss
        )
    }
    if (dialog == BlockDialog.REMOVE) {
        RemoveExerciseDialog(
            exerciseName = block.name,
            onDismiss = dismiss,
            onConfirm = {
                dismiss()
                menu.onRemove(block)
            }
        )
    }
}

/**
 * 部位徽标。
 *
 * 用全 App 统一的 [StatusChip] 而不是自绘圆角块：
 * 徽标在账单/生活模块里也是同一个组件，用户跨模块看到的是同一种「标签」形态。
 */
@Composable
private fun PartChip(part: FitnessPart) {
    StatusChip(text = partLabel(part), color = ModuleFitness)
}
