package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.ModuleEmptyState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import com.palmnote.ui.components.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.model.FitnessPlanItem
import com.palmnote.domain.util.FitnessExercises
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.ListCardShape
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/**
 * 计划编辑页（新建 / 编辑同一页）。
 *
 * 与原版 OpenFitLog 的分叉点在这：它是「回答四个问题 → 自动生成一周计划」，
 * 生成完再让用户微调；这里改成**直接编辑动作清单** —— 用户对自己的训练内容
 * 本来就有明确想法，先问卷再生成反而是多一道手续。
 *
 * 每个动作行只暴露三件事：组数、次数（或秒数）、移除。起始重量不在这里设：
 * 它是"第一次练时给个建议"，进训练页按实际能力改更快。
 */
@Composable
fun FitnessPlanEditScreen(
    templateId: Long,
    onBack: () -> Unit,
    viewModel: FitnessPlanEditViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val operationFailed by viewModel.hasOperationFailed.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(templateId) { viewModel.bind(templateId) }

    Scaffold(
        topBar = {
            PlanEditTopBar(
                isNew = ui.isNew,
                canSave = ui.canSave,
                isSaving = isSaving,
                onBack = onBack,
                onSave = {
                    if (ui.canSave) viewModel.save(onBack)
                },
                onDelete = { confirmDelete = true }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            androidx.compose.material3.ExtendedFloatingActionButton(
                onClick = { showPicker = true },
                containerColor = ModuleFitness,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(stringResource(R.string.fitness_plan_add_item)) }
            )
        }
    ) { padding ->
        PlanEditContent(
            ui = ui,
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize().padding(padding)
        )
    }

    PlanEditDialogs(
        showPicker = showPicker,
        confirmDelete = confirmDelete,
        onDismissPicker = { showPicker = false },
        onPick = { id -> if (viewModel.addExercise(id)) showPicker = false },
        onDismissDelete = { confirmDelete = false },
        onConfirmDelete = { confirmDelete = false; viewModel.delete(onBack) },
    )
    PlanEditFailureDialog(operationFailed, viewModel::consumeOperationFailure)

}


@Composable
private fun PlanEditFailureDialog(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_plan_edit_title)) },
        text = { Text(stringResource(R.string.fitness_plan_operation_failed)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.fitness_ok), color = ModuleFitness)
            }
        }
    )
}
/** 编辑页的两个弹层。抽出以守住外壳的函数长度阈值。 */
@Composable
private fun PlanEditDialogs(
    showPicker: Boolean,
    confirmDelete: Boolean,
    onDismissPicker: () -> Unit,
    onPick: (String) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    if (showPicker) {
        ExercisePickerSheet(onDismiss = onDismissPicker, onPick = onPick)
    }
    if (confirmDelete) {
        AppDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.fitness_plan_delete)) },
            text = { Text(stringResource(R.string.fitness_plan_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(stringResource(R.string.fitness_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text(stringResource(R.string.fitness_cancel))
                }
            }
        )
    }
}

/**
 * 编辑页的滚动内容。
 *
 * 从 [FitnessPlanEditScreen] 拆出来：外壳只留 Scaffold + 弹层，
 * 内容单独成函数以守住本仓库 detekt 的函数长度阈值（60）。
 */
@Composable
private fun PlanEditContent(
    ui: PlanEditUiState,
    viewModel: FitnessPlanEditViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Spacing.md, end = Spacing.md,
            // 底部留出 FAB 的净空：本页也有 ExtendedFAB，同样的遮挡问题。
            top = Spacing.xs, bottom = FitnessSize.fabClearance
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        item {
            PlanMetaFields(
                name = ui.name,
                subtitle = ui.subtitle,
                onNameChange = viewModel::updateName,
                showNameError = ui.name.isBlank(),
                onSubtitleChange = viewModel::updateSubtitle
            )
        }
        item {
            Text(
                stringResource(R.string.fitness_plan_items),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xxs)
            )
        }
        if (ui.items.isEmpty()) {
            item {
                ModuleCard(modifier = Modifier.fillMaxWidth()) {
                    ModuleEmptyState(
                        icon = Icons.Filled.Add,
                        title = stringResource(R.string.fitness_plan_item_empty),
                        modifier = Modifier.fillMaxWidth(),
                        accent = ModuleFitness
                    )
                }
            }
        }
        itemsIndexed(ui.items, key = { index, item -> "item_${index}_${item.exerciseId}" }) { index, item ->
            PlanItemRow(
                item = item,
                onSets = { viewModel.updateSets(index, it) },
                onReps = { viewModel.updateReps(index, it) },
                onSeconds = { viewModel.updateSeconds(index, it) },
                onRemove = { viewModel.removeItem(index) }
            )
        }
    }
}

@Composable
private fun PlanEditTopBar(
    isNew: Boolean,
    canSave: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    SecondaryTopAppBar(
        title = stringResource(if (isNew) R.string.fitness_plan_new else R.string.fitness_plan_edit_title),
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
            }
        },
        actions = {
            // 删除只对**已存在**的计划出现：新建页没有可删的东西，
            // 露一个灰按钮只会让人疑惑。
            if (!isNew) {
                IconButton(onClick = onDelete, enabled = !isSaving) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.fitness_plan_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(FitnessIcon.action)
                    )
                }
            }
            TextButton(onClick = onSave, enabled = canSave && !isSaving) {
                Text(
                    stringResource(R.string.fitness_save),
                    color = if (canSave) ModuleFitness else MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

/**
 * 名称与说明两个输入框。
 *
 * 字段名用**上方独立 Text** 而不是 OutlinedTextField 的 label：
 * 后者在"有内容但未聚焦"时浮起的那行会和输入文字落在同一竖直位置，
 * 中文行高下直接糊成一层（实测「推 · 胸肩三头」与「Plan name」重叠）。
 * 独立标签在任何状态下都不会和内容打架，左对齐也更整齐。
 */
@Composable
internal fun PlanMetaFields(
    name: String,
    subtitle: String,
    onNameChange: (String) -> Unit,
    showNameError: Boolean,
    onSubtitleChange: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        FieldLabel(stringResource(R.string.fitness_plan_name))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = showNameError,
            supportingText = if (showNameError) {
                { Text(stringResource(R.string.fitness_plan_name_required)) }
            } else {
                null
            },
            placeholder = { Text(stringResource(R.string.fitness_plan_name_hint)) },
            shape = ListCardShape
        )
        Spacer(Modifier.height(Spacing.sm))
        FieldLabel(stringResource(R.string.fitness_plan_subtitle))
        OutlinedTextField(
            value = subtitle,
            onValueChange = onSubtitleChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.fitness_plan_subtitle_hint)) },
            shape = ListCardShape
        )
    }
}

/** 输入框上方的字段名。 */
@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = Spacing.xxs)
    )
}

/** 一个动作行：名称 + 部位，下面一行是组数与次数（或秒数）的加减器。 */
@Composable
private fun PlanItemRow(
    item: FitnessPlanItem,
    onSets: (Int) -> Unit,
    onReps: (Int) -> Unit,
    onSeconds: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val timed = item.durationSec > 0
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    FitnessExercises.find(item.exerciseId)?.equipment.orEmpty(),
                    fontSize = TypeScale.chip,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Close,
                    stringResource(R.string.fitness_plan_delete_item),
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
        }
        Spacer(Modifier.height(Spacing.xxs))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Stepper(
                label = stringResource(R.string.fitness_plan_sets),
                value = item.sets,
                onChange = onSets,
                modifier = Modifier.weight(1f)
            )
            if (timed) {
                Stepper(
                    label = stringResource(R.string.fitness_plan_seconds),
                    value = item.durationSec,
                    step = 5,
                    onChange = onSeconds,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Stepper(
                    label = stringResource(R.string.fitness_plan_reps),
                    value = item.reps,
                    onChange = onReps,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 加减器（− 值 ＋）。
 *
 * 用它而不是输入框：这些值都是小整数、且改动频繁，
 * 一个数字键盘弹起来要收回去才能看下一项，反而更慢。
 */
@Composable
internal fun Stepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1
) {
    val decreaseDescription = stringResource(
        R.string.fitness_plan_stepper_decrease, label, step, value
    )
    val increaseDescription = stringResource(
        R.string.fitness_plan_stepper_increase, label, step, value
    )
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(Spacing.xxs))
        IconButton(
            onClick = { onChange(value - step) },
            enabled = value - step >= 0,
            modifier = Modifier.semantics { contentDescription = decreaseDescription }
        ) {
            Text("−", fontSize = TypeScale.metricValue, color = ModuleFitness)
        }
        Text(
            value.toString(),
            fontSize = TypeScale.metricValue,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
            onClick = { onChange(value + step) },
            modifier = Modifier.semantics { contentDescription = increaseDescription }
        ) {
            Text("+", fontSize = TypeScale.metricValue, color = ModuleFitness)
        }
    }
}

/** 部位标签在计划行里用不到 but 保留给未来的分组视图，避免重复定义。 */
@Suppress("unused")
private fun partKeyOf(item: FitnessPlanItem): FitnessPart = FitnessPart.fromKey(item.partKey)
