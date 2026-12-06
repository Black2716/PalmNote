package com.palmnote.ui.fitness

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.util.FitnessExercises
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/**
 * 动作选择器。
 *
 * 与 OpenFitLog 的同名组件同职责，但布局按 PalmNote 的表格语言重排：
 * 顶部一个搜索框，下面按部位分组的扁平行（名称 + 器械 + 目标肌群）。
 *
 * 搜索走 [FitnessExercises.search] 的包含匹配 —— 中文动作名里关键词常在中段
 * （「杠铃平板卧推」里的"卧推"），前缀匹配会让最该出现的结果一个都搜不到。
 * 有关键词时**不分组**：分组标题在搜索结果里只剩噪音。
 */
/**
 * 选择器里的一组：label 为 null 表示不显示分组标题（搜索态）。
 *
 * 用「标签字符串」而不是 FitnessPart 做 key，是因为「收藏」不是一个部位，
 * 硬塞进 FitnessPart 需要额外造一个假枚举值。
 */
private data class PickerGroup(
    val label: String?,
    val exercises: List<FitnessExercise>
)

/** 收藏分组的标题。用常量而不是 stringResource：它在 remember 的 key 里参与计算，不是可组合上下文。 */
private const val FAVORITE_LABEL = "收藏"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    favorites: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val results = remember(query) { FitnessExercises.search(query) }
    val grouped = remember(results, query, favorites) {
        if (query.isNotBlank()) {
            // 有关键词时不分组：分组标题在搜索结果里只剩噪音
            listOf(PickerGroup(null, results))
        } else {
            // 「收藏」置顶：高频动作不该每次都要重新搜一遍。
            // 收藏为空时整组不渲染（见 PickerList 的过滤），不会留一个空标题。
            val favGroup = results.filter { it.id in favorites }
            val order = listOf(
                FitnessPart.CHEST, FitnessPart.BACK, FitnessPart.SHOULDERS,
                FitnessPart.BICEPS, FitnessPart.TRICEPS, FitnessPart.FOREARMS,
                FitnessPart.LEGS, FitnessPart.GLUTES, FitnessPart.CORE,
                FitnessPart.CARDIO, FitnessPart.STRETCH
            )
            buildList {
                if (favGroup.isNotEmpty()) {
                    add(PickerGroup(FAVORITE_LABEL, favGroup))
                }
                order.forEach { part ->
                    val items = results.filter { ex -> ex.part == part && ex.id !in favorites }
                    if (items.isNotEmpty()) add(PickerGroup(partLabelStatic(part), items))
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        PickerHeader(query = query, onQueryChange = { query = it })
        PickerList(
            grouped = grouped,
            isEmpty = results.isEmpty(),
            favorites = favorites,
            onPick = onPick,
            onToggleFavorite = onToggleFavorite
        )
    }
}

/** 分组结果列表；有关键词时 grouped 只有一组且 label 为 null（不显示分组标题）。 */
@Composable
private fun PickerList(
    grouped: List<PickerGroup>,
    isEmpty: Boolean,
    favorites: Set<String>,
    onPick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        grouped.forEach { group ->
            val label = group.label
            if (label != null) {
                item(key = "header_" + label) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = ModuleFitness,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(
                            start = Spacing.md, end = Spacing.md,
                            top = Spacing.sm, bottom = Spacing.xxs
                        )
                    )
                }
            }
            items(group.exercises, key = { "ex_" + it.id }) { exercise ->
                ExerciseRow(
                    exercise = exercise,
                    favorite = exercise.id in favorites,
                    onClick = { onPick(exercise.id) },
                    onToggleFavorite = { onToggleFavorite(exercise.id) }
                )
            }
        }
        if (isEmpty) {
            item {
                Text(
                    stringResource(R.string.fitness_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Spacing.md)
                )
            }
        }
    }
}

/** 标题 + 搜索框。搜索框是唯一的主动控件，清空按钮只在有输入时出现。 */
@Composable
private fun PickerHeader(query: String, onQueryChange: (String) -> Unit) {
    Column(Modifier.padding(horizontal = Spacing.md)) {
        Text(
            stringResource(R.string.fitness_add_exercise_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(Spacing.xs))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    stringResource(R.string.fitness_search_hint),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.fitness_search_clear)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = MaterialTheme.shapes.large
        )
        Spacer(Modifier.height(Spacing.xs))
    }
}

@Composable
private fun ExerciseRow(
    exercise: FitnessExercise,
    favorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 星标单独响应点击：点它只切收藏，不会顺带把动作加进训练
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(R.string.fitness_favorite_toggle),
                    tint = if (favorite) ModuleFitness else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
            Text(
                exercise.equipment,
                fontSize = TypeScale.chip,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            exercise.target,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = Spacing.md),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

/**
 * 部位标签（非 Composable 版本）。
 *
 * 选择器在 LazyColumn 的 item 里构建分组标题，直接给中文常量，
 * 与 UI 上的部位 chip 保持同一套用词。英文包场景下这部分仍显示中文 ——
 * 内置动作库本身是中文的，只翻译标题而不翻译动作名反而更割裂。
 */
private fun partLabelStatic(part: FitnessPart): String = when (part) {
    FitnessPart.CHEST -> "胸"
    FitnessPart.BACK -> "背"
    FitnessPart.SHOULDERS -> "肩"
    FitnessPart.BICEPS -> "二头"
    FitnessPart.TRICEPS -> "三头"
    FitnessPart.LEGS -> "腿"
    FitnessPart.GLUTES -> "臀"
    FitnessPart.FOREARMS -> "前臂"
    FitnessPart.CORE -> "核心"
    FitnessPart.CARDIO -> "心肺"
    FitnessPart.STRETCH -> "拉伸"
}
