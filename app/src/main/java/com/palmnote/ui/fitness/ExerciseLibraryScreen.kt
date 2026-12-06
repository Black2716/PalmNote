package com.palmnote.ui.fitness

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.util.FitnessExercises
import com.palmnote.ui.components.ModuleSearchBar
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing

/**
 * 动作库（全屏双栏）。
 *
 * 结构与原版 pages/exercises 对齐（2026-12-06 逐行读完 index.js 与 index.wxml 后重写）：
 *
 *   左侧分类栏            右侧按器材分组的封面网格
 *   - 全部                ── 杠铃 ──────────────
 *   - 收藏                [封面] [封面]      <- 浏览态 2 列
 *   - 自定义              ── 哑铃 ──────────────
 *   - 胸/背/肩...         [封面] [封面]
 *
 * 三个此前遗漏、现已补齐的要点：
 * 1. 列数随搜索态变化：浏览 2 列、搜索 3 列（原版 .grid 与 .grid.wide）。
 *    搜索时左栏收起，腾出的宽度给第三列 —— 两者必须同进同退。
 * 2. 右侧按器材分组并显示组标题（原版 refresh() 的 byEquip 逻辑）。
 *    平铺 314 个动作时用户找不到「有哪些哑铃动作」。
 * 3. 左侧栏是分类而非纯部位：收藏 / 自定义 两个特殊分类在前（原版 cat 的 fav / custom）。
 */
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
    /** 非空表示挑选模式：点格子直接回调而不是进详情。 */
    onPick: ((String) -> Unit)? = null,
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selection by remember { mutableStateOf(RailSelection()) }

    val visible = remember(query, selection, ui.favorites) {
        filterExercises(FitnessExercises.search(query), selection, ui.favorites)
    }
    // 搜索态：左栏收起 + 3 列。两个变化必须同进同退，否则 3 列配左栏会挤成细条。
    val searching = query.isNotBlank()

    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.fitness_library_title),
                        fontWeight = FontWeight.Bold,
                        color = ModuleFitness
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            stringResource(R.string.fitness_back)
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ModuleSearchBar(
                query = query,
                onQueryChange = { query = it },
                onClear = { query = "" },
                placeholder = stringResource(R.string.fitness_search_hint),
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
            )
            Row(Modifier.fillMaxSize()) {
                if (!searching) {
                    CategoryRail(selected = selection, onSelect = { selection = it })
                }
                ExerciseGrid(
                    exercises = visible,
                    columns = if (searching) 3 else 2,
                    groupByEquipment = !searching,
                    favorites = ui.favorites,
                    posterOf = viewModel::posterUrl,
                    onToggleFavorite = viewModel::toggleFavorite,
                    emptyText = selection.emptyText(),
                    onOpen = { id -> if (onPick != null) onPick(id) else onOpenDetail(id) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 分类过滤。抽成独立函数而不是写在 Composable 里：
 * 一是为了让外层函数守住 detekt 的 LongMethod 阈值，
 * 二是这段逻辑与 UI 无关，单独放着更好测。
 */
private fun filterExercises(
    source: List<FitnessExercise>,
    selection: RailSelection,
    favorites: Set<String>
): List<FitnessExercise> = when (selection.kind) {
    LibraryCategory.All -> source
    LibraryCategory.Favorites -> source.filter { it.id in favorites }
    // 自定义动作：本模块不做用户创建（产品决定），此分类给出明确空态而非假装为空
    LibraryCategory.Custom -> emptyList()
    LibraryCategory.Part -> source.filter { it.part == selection.part }
}

/** 左侧分类的种类。前两项是原版的 fav / custom。 */
private enum class LibraryCategory { All, Favorites, Custom, Part }

/** 左侧栏当前选中项：分类 + （Part 时）具体部位。 */
private data class RailSelection(
    val kind: LibraryCategory = LibraryCategory.All,
    val part: FitnessPart? = null
) {
    @Composable
    fun emptyText(): String = when (kind) {
        LibraryCategory.Favorites -> stringResource(R.string.fitness_library_empty_fav)
        LibraryCategory.Custom -> stringResource(R.string.fitness_library_empty_custom)
        else -> stringResource(R.string.fitness_library_empty)
    }
}

/** 左侧分类栏。 */
@Composable
private fun CategoryRail(selected: RailSelection, onSelect: (RailSelection) -> Unit) {
    LazyColumn(
        modifier = Modifier
            .width(railWidth)
            .fillMaxHeight()
            .padding(start = Spacing.xs),
        contentPadding = PaddingValues(vertical = Spacing.xs)
    ) {
        item {
            RailItem(
                label = stringResource(R.string.fitness_library_all),
                active = selected.kind == LibraryCategory.All,
                onClick = { onSelect(RailSelection(LibraryCategory.All)) }
            )
        }
        item {
            RailItem(
                label = stringResource(R.string.fitness_library_fav),
                active = selected.kind == LibraryCategory.Favorites,
                onClick = { onSelect(RailSelection(LibraryCategory.Favorites)) }
            )
        }
        item {
            RailItem(
                label = stringResource(R.string.fitness_library_custom),
                active = selected.kind == LibraryCategory.Custom,
                onClick = { onSelect(RailSelection(LibraryCategory.Custom)) }
            )
        }
        items(PART_ORDER) { part ->
            RailItem(
                label = partLabelOf(part),
                active = selected.part == part,
                onClick = { onSelect(RailSelection(LibraryCategory.Part, part)) }
            )
        }
    }
}

@Composable
private fun RailItem(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FitnessRadius.control))
            .background(
                if (active) ModuleFitness.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.background
            )
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xs, horizontal = Spacing.xxs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active) ModuleFitness else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 封面网格。
 *
 * [groupByEquipment] 为 true 时按器材分组并插入组标题（原版 byEquip 逻辑）；
 * 搜索态不分组 —— 结果已经跨器材，组标题只剩噪音。
 *
 * 列数由调用方给：浏览 2 列、搜索 3 列。
 */
@Composable
private fun ExerciseGrid(
    exercises: List<FitnessExercise>,
    columns: Int,
    groupByEquipment: Boolean,
    favorites: Set<String>,
    posterOf: (String) -> String?,
    onToggleFavorite: (String) -> Unit,
    emptyText: String,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (exercises.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    // groupBy 返回 LinkedHashMap，按首次出现顺序保序，与数据源顺序一致
    val grouped = remember(exercises, groupByEquipment) {
        if (!groupByEquipment) {
            listOf(null to exercises)
        } else {
            exercises.groupBy { it.equipment.ifBlank { EQUIP_OTHER } }.toList()
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        grouped.forEach { pair ->
            val equip = pair.first
            if (equip != null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "h_" + equip) {
                    Text(
                        equip,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxs)
                    )
                }
            }
            items(pair.second, key = { it.id }) { ex ->
                ExerciseTile(
                    exercise = ex,
                    favorite = ex.id in favorites,
                    posterOf = posterOf,
                    onToggleFavorite = { onToggleFavorite(ex.id) },
                    onClick = { onOpen(ex.id) }
                )
            }
        }
    }
}

/**
 * 单个动作格：封面 + 两行图注；收藏标在封面右上角（原版用心形，不是星形）。
 *
 * 图注两行对应原版 -webkit-line-clamp: 2。之前 maxLines=1 导致中文动作名
 * （普遍 6-10 字）大量被截断。
 */
@Composable
private fun ExerciseTile(
    exercise: FitnessExercise,
    favorite: Boolean,
    posterOf: (String) -> String?,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Column(Modifier.clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(FitnessRadius.control))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val poster = posterOf(exercise.id)
            if (poster != null) {
                AsyncImage(
                    model = poster,
                    contentDescription = exercise.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // 原版封面缺失时回落到部位剪影。我们没有剪影素材，用部位名居中代替
                // —— 比一块纯灰更有信息量，且不需要新增资源。
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        partLabelOf(exercise.part),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.fitness_favorite_toggle),
                tint = if (favorite) ModuleFitness else MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.xxs)
                    .size(FitnessIcon.action)
                    // 用 clickable 而不是 IconButton：IconButton 有 48dp 最小触摸区，
                    // 在 90dp 的格子上会把封面右上角整片盖住。
                    .clickable(onClick = onToggleFavorite)
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            exercise.name,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun partLabelOf(part: FitnessPart): String = when (part) {
    FitnessPart.CHEST -> stringResource(R.string.fitness_part_chest)
    FitnessPart.BACK -> stringResource(R.string.fitness_part_back)
    FitnessPart.SHOULDERS -> stringResource(R.string.fitness_part_shoulders)
    FitnessPart.BICEPS -> stringResource(R.string.fitness_part_biceps)
    FitnessPart.TRICEPS -> stringResource(R.string.fitness_part_triceps)
    FitnessPart.FOREARMS -> stringResource(R.string.fitness_part_forearms)
    FitnessPart.LEGS -> stringResource(R.string.fitness_part_legs)
    FitnessPart.GLUTES -> stringResource(R.string.fitness_part_glutes)
    FitnessPart.CORE -> stringResource(R.string.fitness_part_core)
    FitnessPart.CARDIO -> stringResource(R.string.fitness_part_cardio)
    FitnessPart.STRETCH -> stringResource(R.string.fitness_part_stretch)
}

/** 部位栏宽度。token 记原版 76dp 的事实，+8 是英文标签（Shoulders）比中文长的本地适配。 */
private val railWidth = FitnessSize.railWidth + Spacing.xs

/** 器材为空时的兜底分组名，与原版 equip || 其他 一致。 */
private const val EQUIP_OTHER = "其他"

private val PART_ORDER = listOf(
    FitnessPart.CHEST, FitnessPart.BACK, FitnessPart.SHOULDERS,
    FitnessPart.BICEPS, FitnessPart.TRICEPS, FitnessPart.FOREARMS,
    FitnessPart.LEGS, FitnessPart.GLUTES, FitnessPart.CORE,
    FitnessPart.CARDIO, FitnessPart.STRETCH
)
