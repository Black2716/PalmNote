package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.ModuleEmptyState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.FitnessCenter
import com.palmnote.ui.components.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.data.db.entity.FitnessSet
import com.palmnote.domain.model.FitnessPart
import com.palmnote.domain.util.FitnessRest
import com.palmnote.ui.components.ProgressBar
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.fitnessTint

/** Follow-active requests must not briefly reuse a state produced for a previous explicit ID. */
internal fun sessionStateMatchesRequest(
    requestSessionId: Long,
    stateRequestSessionId: Long?,
    loadedSessionId: Long?
): Boolean = if (requestSessionId > 0L) {
    loadedSessionId == requestSessionId
} else {
    stateRequestSessionId == requestSessionId
}
/** Loading 阶段不能展示「暂无动作」空态。 */
internal fun shouldShowSessionEmptyState(ready: Boolean, hasBlocks: Boolean): Boolean =
    ready && !hasBlocks

internal fun sessionDialogBelongsToRequest(
    dialogSessionId: Long?,
    requestSessionId: Long,
    loadedSessionId: Long?
): Boolean = dialogSessionId != null && dialogSessionId > 0L && dialogSessionId == loadedSessionId &&
    (requestSessionId <= 0L || dialogSessionId == requestSessionId)

/**
 * 单次训练页（训练中与历史记录共用）。
 *
 * 交互上刻意不走 OpenFitLog 的「内置数字键盘 + padFor」：那套是为小程序里
 * 全屏自绘键盘设计的；在 Compose 里换成系统的 AppDialog + 数字输入，
 * 少一套自绘键盘的维护量，输入法/无障碍也天然可用。
 *
 * 组记录的布局改为**本 App 的表格行语言**：左边组序号、中间两个可点数值、
 * 右边一个圆形完成按钮。已完成的行整行降饱和（不用删除线——中文数字带删除线很难读）。
 *
 * 本文件只留**页面外壳**（顶栏 / 列表骨架 / 三个弹层 / 进度卡）。两条重复单元
 * 各在自己的文件里：动作卡见 [com.palmnote.ui.fitness.ExerciseBlockCard] 所在的
 * FitnessExerciseCard.kt，组行见 [com.palmnote.ui.fitness.SetRow] 所在的
 * FitnessSetList.kt。拆开的理由：外壳只出现一次而卡片/组行在一屏里重复，
 * 两者改动频率不同，混在一起改一处要在三类代码间来回跳。
 */
@Composable
fun FitnessSessionScreen(
    sessionId: Long,
    onBack: () -> Unit,
    onOpenMediaDetail: (String) -> Unit = {},
    /** 结束训练后跳到总结页；由外层路由决定去哪。 */
    onFinished: (Long) -> Unit = { onBack() },
    viewModel: FitnessSessionViewModel = hiltViewModel()
) {
    val screenState = rememberFitnessSessionScreenState(sessionId, viewModel)
    val visibleUi = screenState.visibleUi
    var editing by screenState.editing
    var showPicker by screenState.showPicker
    var confirmFinishSessionId by screenState.confirmFinishSessionId

    SessionScaffold(
        ui = visibleUi,
        dependencies = SessionScaffoldDependencies(
            snackbarHostState = screenState.snackbarHostState,
            posterUrl = screenState.posterUrl,
            imageLoader = screenState.imageLoader,
            viewModel = viewModel
        ),
        actions = SessionScaffoldActions(
            onBack = onBack,
            onRetry = viewModel::retryLoad,
            onFinish = { confirmFinishSessionId = visibleUi.session?.id },
            onAddExercise = { showPicker = true },
            onEdit = { set, field ->
                visibleUi.session?.id?.let { editing = SetEditTarget(it, set, field) }
            },
            onOpenDetail = onOpenMediaDetail
        )
    )

    SessionDialogs(
        editing = screenState.visibleEditing,
        confirmFinish = screenState.confirmFinish,
        isFinishing = screenState.isFinishing,
        picker = PickerCallbacks(
            visible = showPicker,
            favorites = screenState.favorites,
            onDismiss = { showPicker = false },
            onPick = { id -> viewModel.addExerciseById(id); showPicker = false },
            onToggleFavorite = viewModel::toggleFavorite
        ),
        onDismissEdit = { editing = null },
        onConfirmEdit = { t, w, r, s ->
            viewModel.updateSetValues(t.set, w, r, s, t.sessionId)
            editing = null
        },

        onDismissFinish = { if (!screenState.isFinishing) confirmFinishSessionId = null },
        onConfirmFinish = {
            confirmFinishSessionId?.takeIf { finishedId ->
                sessionDialogBelongsToRequest(finishedId, sessionId, visibleUi.session?.id)
            }?.let { finishedId ->
                viewModel.finish(finishedId) { onFinished(finishedId) }
            }
        }
    )
}



@Composable
private fun rememberFitnessSessionScreenState(
    sessionId: Long,
    viewModel: FitnessSessionViewModel
): FitnessSessionScreenState {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    // A shared ViewModel may still hold the previous session during the ID switch.
    val sessionMatchesRequest = sessionStateMatchesRequest(
        requestSessionId = sessionId,
        stateRequestSessionId = ui.requestedSessionId,
        loadedSessionId = ui.session?.id
    )
    val requestMatches = ui.requestedSessionId == sessionId
    val visibleUi = if (sessionMatchesRequest || requestMatches) ui
        else SessionUiState(requestedSessionId = sessionId)
    val isFinishing by viewModel.isFinishing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val favorites by viewModel.favoriteExerciseIds.collectAsStateWithLifecycle()
    val editing = remember { mutableStateOf<SetEditTarget?>(null) }
    val showPicker = remember { mutableStateOf(false) }
    val confirmFinishSessionId = remember { mutableStateOf<Long?>(null) }
    val visibleEditing = editing.value?.takeIf {
        sessionDialogBelongsToRequest(it.sessionId, sessionId, visibleUi.session?.id)
    }
    val confirmFinish = sessionDialogBelongsToRequest(
        confirmFinishSessionId.value, sessionId, visibleUi.session?.id
    )
    LaunchedEffect(sessionId) {
        editing.value = null
        confirmFinishSessionId.value = null
        showPicker.value = false
    }
    SessionLoadEffect(sessionId, viewModel)
    FinishFailureEffect(viewModel, snackbarHostState)
    return FitnessSessionScreenState(
        visibleUi = visibleUi,
        isFinishing = isFinishing,
        snackbarHostState = snackbarHostState,
        imageLoader = FitnessImageLoaderHolder.loaderOrNull,
        posterUrl = viewModel::posterUrl,
        favorites = favorites,
        editing = editing,
        showPicker = showPicker,
        confirmFinishSessionId = confirmFinishSessionId,
        visibleEditing = visibleEditing,
        confirmFinish = confirmFinish
    )
}

private data class FitnessSessionScreenState(
    val visibleUi: SessionUiState,
    val isFinishing: Boolean,
    val snackbarHostState: SnackbarHostState,
    val imageLoader: coil3.ImageLoader?,
    val posterUrl: (String) -> String?,
    val favorites: Set<String>,
    val editing: androidx.compose.runtime.MutableState<SetEditTarget?>,
    val showPicker: androidx.compose.runtime.MutableState<Boolean>,
    val confirmFinishSessionId: androidx.compose.runtime.MutableState<Long?>,
    val visibleEditing: SetEditTarget?,
    val confirmFinish: Boolean
)

private data class SessionScaffoldDependencies(
    val snackbarHostState: SnackbarHostState,
    val posterUrl: (String) -> String?,
    val imageLoader: coil3.ImageLoader?,
    val viewModel: FitnessSessionViewModel
)

private data class SessionScaffoldActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onFinish: () -> Unit,
    val onAddExercise: () -> Unit,
    val onEdit: (FitnessSet, SetField) -> Unit,
    val onOpenDetail: (String) -> Unit
)

@Composable
private fun SessionScaffold(
    ui: SessionUiState,
    dependencies: SessionScaffoldDependencies,
    actions: SessionScaffoldActions
) {
    Scaffold(
        snackbarHost = { SnackbarHost(dependencies.snackbarHostState) },
        topBar = {
            SessionTopBar(
                title = ui.session?.title.orEmpty(),
                elapsedText = ui.elapsedText,
                isActive = ui.isActive,
                ready = ui.ready,
                onBack = actions.onBack,
                onFinish = actions.onFinish,
                onAddExercise = actions.onAddExercise
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        SessionBody(
            ui = ui,
            padding = padding,
            posterUrl = dependencies.posterUrl,
            imageLoader = dependencies.imageLoader,
            viewModel = dependencies.viewModel,
            onRetry = actions.onRetry,
            onEdit = actions.onEdit,
            onOpenDetail = actions.onOpenDetail
        )
    }
}

@Composable
private fun SessionLoadEffect(sessionId: Long, viewModel: FitnessSessionViewModel) {
    LaunchedEffect(sessionId) { viewModel.setSession(sessionId) }
}

@Composable
private fun FinishFailureEffect(
    viewModel: FitnessSessionViewModel,
    snackbarHostState: SnackbarHostState
) {
    val failed by viewModel.finishError.collectAsStateWithLifecycle()
    val message = stringResource(R.string.fitness_finish_failed)
    LaunchedEffect(failed) {
        if (failed) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeFinishError()
        }
    }
}

/**
 * 训练页顶栏：标题（空标题回落到「健身」）+ 计时/时长副标题 + 右侧结束按钮。
 * 已结束的训练不再给结束入口，改为只读的「已结束」标记。
 */
@Composable
private fun SessionTopBar(
    title: String,
    elapsedText: String,
    isActive: Boolean,
    ready: Boolean,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onAddExercise: () -> Unit
) {
    SecondaryTopAppBar(
        title = {
            Column {
                Text(
                    title.ifBlank { stringResource(R.string.fitness_title) },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    elapsedText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
            }
        },
        actions = {
            if (ready && isActive) {
                IconButton(onClick = onAddExercise) {
                    Icon(Icons.Filled.Add, stringResource(R.string.fitness_add_exercise))
                }
                TextButton(onClick = onFinish) {
                    Text(stringResource(R.string.fitness_finish), color = fitnessTint())
                }
            } else if (ready) {
                Text(
                    stringResource(R.string.fitness_session_finished),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = Spacing.md)
                )
            }
        }
    )
}

/** 训练页主体：休息条 + 动作列表。抽出来是为了守住 detekt 的函数长度阈值。 */
@Composable
private fun SessionBody(
    ui: SessionUiState,
    padding: PaddingValues,
    posterUrl: (String) -> String?,
    imageLoader: coil3.ImageLoader?,
    viewModel: FitnessSessionViewModel,
    onRetry: () -> Unit,
    onEdit: (FitnessSet, SetField) -> Unit,
    onOpenDetail: (String) -> Unit
) {
    // 组行的回调集中在这里：它们都直接打 ViewModel，
    // 没有必要让外壳再拆成五个参数层层传下去。
    val setCallbacks = SetCallbacks(
        onToggle = { viewModel.toggleSet(it, ui.session?.id ?: -1L) },
        onEdit = onEdit,
        onRpe = { set, rpe -> viewModel.setRpe(set, rpe, ui.session?.id ?: -1L) },
        onAddSet = { viewModel.addSet(it, ui.session?.id ?: -1L) },
        onDeleteSet = { viewModel.deleteSet(it, ui.session?.id ?: -1L) }
    )
    // 菜单的可用性依赖 block 在列表中的位置，所以按 block 惰性构造：
    // 原版 `if (i > 0)` / `if (i < count - 1)`（pages/session/index.js:432-433）。
    val menuOf: (ExerciseBlock) -> ExerciseMenuCallbacks = { block ->
        val index = ui.blocks.indexOfFirst { it.orderIndex == block.orderIndex }
        ExerciseMenuCallbacks(
            canMoveUp = index > 0,
            canMoveDown = index >= 0 && index < ui.blocks.lastIndex,
            onMove = viewModel::moveExercise,
            onRemove = viewModel::removeExercise,
            onRest = viewModel::setExerciseRest
        )
    }
    Column(Modifier.fillMaxSize().padding(padding)) {
        RestBar(
            rest = ui.rest,
            onSub = { viewModel.adjustRest(-FitnessRest.ADJUST_STEP_SEC) },
            onAdd = { viewModel.adjustRest(FitnessRest.ADJUST_STEP_SEC) },
            onSkip = viewModel::skipRest,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xxs)
        )
        SessionContent(
            ui = ui,
            modifier = Modifier.fillMaxSize(),
            sets = setCallbacks,
            menuOf = menuOf,
            posterUrl = posterUrl,
            imageLoader = imageLoader,
            onOpenDetail = onOpenDetail,
            onRetry = onRetry
        )
    }
}

/**
 * 动作选择器相关的状态与回调，打包成一个参数。
 *
 * 单独成类是为了守住 detekt 的 LongParameterList 阈值（10）：
 * 这些值只在「打开选择器」时一起出现，合并后语义反而更清楚。
 */
private data class PickerCallbacks(
    val visible: Boolean,
    val favorites: Set<String>,
    val onDismiss: () -> Unit,
    val onPick: (String) -> Unit,
    val onToggleFavorite: (String) -> Unit
)

/** 训练页的三个弹层（改数值 / 选动作 / 确认结束）。 */
@Composable
private fun SessionDialogs(
    editing: SetEditTarget?,
    confirmFinish: Boolean,
    isFinishing: Boolean,
    picker: PickerCallbacks,
    onDismissEdit: () -> Unit,
    onConfirmEdit: (SetEditTarget, Float, Int, Int) -> Unit,
    onDismissFinish: () -> Unit,
    onConfirmFinish: () -> Unit
) {
    editing?.let { target ->
        SetValueDialog(
            target = target,
            onDismiss = onDismissEdit,
            onConfirm = { weight, reps, seconds -> onConfirmEdit(target, weight, reps, seconds) }
        )
    }
    if (picker.visible) {
        ExercisePickerSheet(
            onDismiss = picker.onDismiss,
            favorites = picker.favorites,
            onToggleFavorite = picker.onToggleFavorite,
            onPick = picker.onPick
        )
    }
    if (confirmFinish) {
        AppDialog(
            onDismissRequest = { if (!isFinishing) onDismissFinish() },
            title = { Text(stringResource(R.string.fitness_finish)) },
            text = { Text(stringResource(R.string.fitness_finish_confirm)) },
            confirmButton = {
                TextButton(onClick = onConfirmFinish, enabled = !isFinishing) {
                    Text(stringResource(R.string.fitness_finish), color = fitnessTint())
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissFinish, enabled = !isFinishing) {
                    Text(stringResource(R.string.fitness_cancel))
                }
            }
        )
    }
}

/** 训练页的滚动内容：进度卡 + 动作卡列表（或空态）。从外壳里拆出以守住函数长度阈值。 */
@Composable
private fun SessionContent(
    ui: SessionUiState,
    modifier: Modifier = Modifier,
    sets: SetCallbacks,
    menuOf: (ExerciseBlock) -> ExerciseMenuCallbacks,
    posterUrl: (String) -> String?,
    imageLoader: coil3.ImageLoader?,
    onOpenDetail: (String) -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Spacing.md, end = Spacing.md,
            top = Spacing.xs, bottom = Spacing.lg
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        if (ui.ready) {
            item {
                SessionProgressCard(
                    doneSets = ui.doneSets,
                    totalSets = ui.totalSets,
                    volumeKg = ui.volumeKg
                )
            }
        }
        if (ui.loadError) {
            item { SessionLoadErrorCard(onRetry = onRetry) }
        } else if (!ui.ready) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = fitnessTint())
                }
            }
        } else if (shouldShowSessionEmptyState(ready = ui.ready, hasBlocks = ui.blocks.isNotEmpty())) {
            item { SessionEmptyCard() }
        }
        items(ui.blocks, key = { it.orderIndex }) { block ->
            ExerciseBlockCard(
                block = block,
                editable = ui.isActive,
                sets = sets,
                menu = menuOf(block),
                posterUrl = posterUrl,
                imageLoader = imageLoader,
                onOpenDetail = onOpenDetail
            )
        }
    }
}

@Composable
private fun SessionLoadErrorCard(onRetry: () -> Unit) {
    ModuleCard(modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md)) {
        Text(
            stringResource(R.string.life_data_load_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.life_screen_retry), color = fitnessTint())
        }
    }
}

@Composable
private fun SessionEmptyCard() {
    ModuleEmptyState(
        icon = Icons.Outlined.FitnessCenter,
        title = stringResource(R.string.fitness_session_empty),
        hint = stringResource(R.string.fitness_session_empty_hint),
        modifier = Modifier.fillMaxWidth(),
        accent = ModuleFitness
    )
}

/** 顶部进度：完成组数比例 + 累计容量。进度用一条细横条，不用环形。 */
@Composable
private fun SessionProgressCard(doneSets: Int, totalSets: Int, volumeKg: Float) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.fitness_active_sets, doneSets, totalSets),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (volumeKg > 0f) {
                Text(
                    stringResource(R.string.fitness_session_volume, formatWeight(volumeKg)),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fitnessTint()
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        // 用统一的 ProgressBar：它带 800ms 缓动动画，
        // 打完一组时进度条是"走过去"而不是"跳过去"。
        ProgressBar(
            progress = if (totalSets == 0) 0f else doneSets.toFloat() / totalSets,
            modifier = Modifier.fillMaxWidth(),
            color = ModuleFitness,
            trackColor = ModuleFitness.copy(alpha = 0.16f),
            height = FitnessSize.progress
        )
    }
}

/**
 * 部位名。
 *
 * 留在本文件而不是跟着 [PartChip] 走：它被动作库、动作详情、计划编辑
 * 三处直接调用（都是跨页面的同一套文案），跟着某个**组件**走会让调用方
 * 为了取一个字符串去 import 一个 UI 文件。
 */
@Composable
internal fun partLabel(part: FitnessPart): String = stringResource(
    when (part) {
        FitnessPart.CHEST -> R.string.fitness_part_chest
        FitnessPart.BACK -> R.string.fitness_part_back
        FitnessPart.SHOULDERS -> R.string.fitness_part_shoulders
        FitnessPart.BICEPS -> R.string.fitness_part_biceps
        FitnessPart.TRICEPS -> R.string.fitness_part_triceps
        FitnessPart.GLUTES -> R.string.fitness_part_glutes
        FitnessPart.FOREARMS -> R.string.fitness_part_forearms
        FitnessPart.CORE -> R.string.fitness_part_core
        FitnessPart.CARDIO -> R.string.fitness_part_cardio
        FitnessPart.STRETCH -> R.string.fitness_part_stretch
        FitnessPart.LEGS -> R.string.fitness_part_legs
    }
)

/** 要编辑哪一项。重量与次数分开编辑，与组行上的两个独立格子对应。 */
enum class SetField { WEIGHT, REPS, DURATION }

private data class SetEditTarget(val sessionId: Long, val set: FitnessSet, val field: SetField) {
    /** 弹窗打开时的初始文本；空串表示这一格还没填过。 */
    fun initialText(): String = when (field) {
        SetField.WEIGHT -> if (set.weightKg > 0f) formatWeight(set.weightKg) else ""
        SetField.REPS -> if (set.reps > 0) set.reps.toString() else ""
        SetField.DURATION -> durationInputText(set.part, set.durationSec)
    }

    /** 弹窗标题与输入框标签共用的字段名。 */
    @Composable
    fun fieldLabel(): String = if (
        field == SetField.DURATION && FitnessPart.fromKey(set.part) == FitnessPart.CARDIO
    ) {
        "${stringResource(R.string.fitness_duration_column)} (${stringResource(R.string.fitness_minutes_unit)})"
    } else {
        stringResource(
            when (field) {
                SetField.WEIGHT -> R.string.fitness_weight
                SetField.REPS -> R.string.fitness_reps
                SetField.DURATION -> R.string.fitness_duration
            }
        )
    }
}


/** 只允许重量包含一个小数点；次数与时长必须是整数。 */
internal fun sanitizeSetEditText(
    field: SetField,
    input: String,
    part: FitnessPart? = null
): String {
    val allowsDecimal = field == SetField.WEIGHT ||
        (field == SetField.DURATION && part == FitnessPart.CARDIO)
    if (!allowsDecimal) return input.filter(Char::isDigit)
    var decimalSeen = false
    return buildString {
        input.forEach { character ->
            when {
                character.isDigit() -> append(character)
                character == '.' && !decimalSeen -> {
                    append(character)
                    decimalSeen = true
                }
            }
        }
    }
}

/** 空值表示清空当前组；非法格式或超出数值范围时返回 null，阻止误存为 0。 */
internal fun parseSetEditValue(
    field: SetField,
    text: String,
    part: FitnessPart? = null
): Float? {
    if (text.isBlank()) return 0f
    return when {
        field == SetField.WEIGHT -> text.toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f }
        field == SetField.DURATION && part == FitnessPart.CARDIO ->
            text.toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f && it <= Int.MAX_VALUE / 60f }
                ?.let { (it * 60f).roundToInt().toFloat() }
        field == SetField.REPS || field == SetField.DURATION -> text.toIntOrNull()
            ?.takeIf { it >= 0 }
            ?.toFloat()
        else -> null
    }
}

/** 有氧按分钟编辑并与列表展示单位一致；其他计时动作仍按秒编辑。 */
internal fun durationInputText(partKey: String, durationSec: Int): String {
    if (durationSec <= 0) return ""
    if (FitnessPart.fromKey(partKey) != FitnessPart.CARDIO) return durationSec.toString()
    val minutes = kotlin.math.round(durationSec / 60f * 10f) / 10f
    return if (minutes % 1f == 0f) minutes.toInt().toString() else minutes.toString()
}

/** 单个数值的编辑弹窗：一次只改一格，与组行点哪改哪一致。 */
@Composable
private fun SetValueDialog(
    target: SetEditTarget,
    onDismiss: () -> Unit,
    onConfirm: (weightKg: Float, reps: Int, durationSec: Int) -> Unit
) {
    var text by remember(target.set.id, target.field) { mutableStateOf(target.initialText()) }
    val label = target.fieldLabel()
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_edit_value, label)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    input -> text = sanitizeSetEditText(target.field, input, target.set.part.let(FitnessPart::fromKey))
                },
                singleLine = true,
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (
                        target.field == SetField.WEIGHT ||
                        (target.field == SetField.DURATION && target.set.part.let(FitnessPart::fromKey) == FitnessPart.CARDIO)
                    ) {
                        KeyboardType.Decimal
                    } else {
                        KeyboardType.Number
                    }
                )
            )
        },
        confirmButton = {
            val part = FitnessPart.fromKey(target.set.part)
            val value = parseSetEditValue(target.field, text, part)
            TextButton(
                enabled = value != null,
                onClick = {
                    val parsed = value ?: return@TextButton
                    onConfirm(
                        if (target.field == SetField.WEIGHT) parsed else target.set.weightKg,
                        if (target.field == SetField.REPS) parsed.toInt() else target.set.reps,
                        if (target.field == SetField.DURATION) parsed.roundToInt() else target.set.durationSec
                    )
                }
            ) { Text(stringResource(R.string.fitness_save), color = fitnessTint()) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    )
}
