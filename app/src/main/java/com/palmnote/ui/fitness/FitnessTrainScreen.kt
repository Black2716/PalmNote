package com.palmnote.ui.fitness

import com.palmnote.ui.components.CompactTopAppBar
import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.ModuleEmptyState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.fitnessTint

/** 健身首页：先看选中日与当前训练，再浏览日历和记录。 */
@Composable
fun FitnessTrainScreen(
    onOpenLibrary: () -> Unit,
    onOpenMine: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenPlans: () -> Unit,
    viewModel: FitnessViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TrainTopBar(
                onOpenLibrary = onOpenLibrary,
                onOpenMine = onOpenMine
            )
        },
        bottomBar = {
            TrainDock(
                ui = ui,
                viewModel = viewModel,
                onOpenSession = onOpenSession,
                sheetOpen = sheetOpen,
                onSheetOpenChange = { sheetOpen = it }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (!ui.ready) {
            Box(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.md)) {
                TrainLoadingSkeleton()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                // 日历不放进可变内容列表：训练日、休息日切换只更新下方详情，日历坐标保持不变。
                TrainCalendar(ui = ui, viewModel = viewModel)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(
                        start = Spacing.md,
                        end = Spacing.md,
                        bottom = Spacing.lg
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    trainItems(
                        ui = ui,
                        viewModel = viewModel,
                        onOpenSession = onOpenSession,
                        onOpenPlans = onOpenPlans,
                        onOpenChoices = { sheetOpen = true }
                    )
                }
            }
        }
    }
}

/**
 * 顶栏：标题在左，动作库与我的在右。
 *
 * 原版 train 页没有这两个入口（它在 tabBar 里另有 exercises / mine 两个 tab）；
 * 我们合成一页，所以把二级入口收到顶栏 —— 与全 App 二级页的顶栏语言一致。
 */
@Composable
internal fun TrainTopBar(onOpenLibrary: () -> Unit, onOpenMine: () -> Unit) {
    CompactTopAppBar(
        title = {
            Text(
                stringResource(R.string.fitness_title),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = fitnessTint()
            )
        },
        actions = {
            IconButton(onClick = onOpenLibrary) {
                Icon(
                    Icons.AutoMirrored.Outlined.ViewList,
                    contentDescription = stringResource(R.string.fitness_library_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
            IconButton(onClick = onOpenMine) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = stringResource(R.string.fitness_mine_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
        }
    )
}
@Composable
private fun TrainCalendar(ui: FitnessUiState, viewModel: FitnessViewModel) {
    ModuleCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
        contentPadding = PaddingValues(Spacing.sm)
    ) {
        WeekStrip(
            days = ui.weekDays,
            monthLabel = ui.monthLabel,
            isTodaySelected = ui.isToday,
            calMode = ui.calMode,
            onPrevPeriod = { viewModel.moveCalendarPeriod(-1) },
            onNextPeriod = { viewModel.moveCalendarPeriod(1) },
            onToggleMode = viewModel::toggleCalMode,
            onSelect = viewModel::selectDay,
            onBackToToday = viewModel::backToToday
        )
    }
}

/**
 * 页面主体。抽成 LazyListScope 扩展是为了守住 LongMethod ——
 * **不要给它加 @Composable**，item/items 的 lambda 自带 Composable 上下文。
 */
private fun LazyListScope.trainItems(
    ui: FitnessUiState,
    viewModel: FitnessViewModel,
    onOpenSession: (Long) -> Unit,
    onOpenPlans: () -> Unit,
    onOpenChoices: () -> Unit
) {
    item(key = "selected_day") {
        DayHeader(day = ui.selectedDay, isToday = ui.isToday, weekProgress = ui.weekProgressText)
    }

    ui.activeSession?.let { active ->
        item(key = "active_${active.id}") {
            ActiveSessionCard(
                session = active,
                selectedDay = ui.selectedDay,
                onDelete = { viewModel.deleteSession(active.id) }
            )
        }
    }

    // 选中日计划与状态放在固定日历之后。
    ui.plannedPreview?.takeIf { ui.daySessions.isEmpty() && ui.activeSession == null }?.let { preview ->
        item(key = "planned_${preview.template.id}") {
            PlannedDayCard(preview = preview, onSwitch = onOpenChoices)
        }
    }

    ui.emptyKind?.takeIf {
        ui.daySessions.isEmpty() && ui.plannedPreview == null && ui.activeSession == null
    }?.let { kind ->
        item(key = "empty_${kind.name}") {
            TrainEmptyState(
                kind = kind,
                nextPlanText = ui.nextPlanText,
                onOpenPlan = onOpenPlans.takeIf { ui.activeSession == null }
            )
        }
    }

    // 历史训练是次级信息，留在日期选择与选中日状态之后。
    items(ui.daySessions.filterNot { it.isActive }, key = { it.id }) { session ->
        SessionCard(
            session = session,
            lines = ui.sessionLines[session.id].orEmpty(),
            onClick = { onOpenSession(session.id) },
            onDelete = { viewModel.deleteSession(session.id) }
        )
    }
}


/**
 * 首帧骨架。
 *
 * 只放日历卡与两张占位卡 —— 不做逐元素的微光动画：
 * 数据库查询通常在 1 秒内返回，动画还没走完就消失了，反而制造闪烁。
 */
@Composable
private fun TrainLoadingSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (it == 0) 168.dp else 96.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(FitnessRadius.card))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
private fun TrainEmptyState(kind: EmptyDayKind, nextPlanText: String, onOpenPlan: (() -> Unit)?) {
    val (title, hint) = when (kind) {
        EmptyDayKind.NO_RECORD -> R.string.fitness_day_no_record to R.string.fitness_day_no_record_hint
        EmptyDayKind.REST_DAY -> R.string.fitness_day_rest to R.string.fitness_day_rest_hint
        EmptyDayKind.NO_PLAN -> R.string.fitness_day_no_plan to R.string.fitness_day_no_plan_hint
    }
    ModuleEmptyState(
        icon = Icons.Outlined.FitnessCenter,
        title = stringResource(title),
        hint = nextPlanText.ifBlank { stringResource(hint) },
        modifier = Modifier.fillMaxWidth(),
        accent = ModuleFitness,
        action = if (kind == EmptyDayKind.NO_PLAN && onOpenPlan != null) {
            {
                TextButton(onClick = onOpenPlan) {
                    Text(stringResource(R.string.fitness_go_customize), color = fitnessTint())
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun TrainDock(
    ui: FitnessUiState,
    viewModel: FitnessViewModel,
    onOpenSession: (Long) -> Unit,
    sheetOpen: Boolean,
    onSheetOpenChange: (Boolean) -> Unit
) {
    val action = trainHomeAction(ui)
    if (action == TrainHomeAction.LOADING) return
    val openChoices = { onSheetOpenChange(true) }
    val startEmpty = { viewModel.startEmpty(onOpenSession) }

    Box(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        when (action) {
            TrainHomeAction.LOADING -> Unit
            TrainHomeAction.RESUME -> DockButton(stringResource(R.string.fitness_dock_resume), primary = true) {
                ui.activeSession?.let { onOpenSession(it.id) }
            }
            TrainHomeAction.PLAN -> DockButton(stringResource(R.string.fitness_start_from_plan), primary = true) {
                ui.plannedPreview?.let { viewModel.startFromTemplate(it, onOpenSession) }
            }
            TrainHomeAction.EXTRA -> DockButton(stringResource(R.string.fitness_dock_again), primary = true,
                onClick = openChoices)
            TrainHomeAction.CHOOSE -> DockButton(stringResource(R.string.fitness_dock_start), primary = true,
                onClick = openChoices)
            TrainHomeAction.EMPTY -> DockButton(stringResource(R.string.fitness_start_empty), primary = true,
                onClick = startEmpty)
        }
    }
    if (sheetOpen && action != TrainHomeAction.RESUME) {
        StartSheet(
            templates = ui.templates.filter { it.items.isNotEmpty() },
            onPickTemplate = { tpl ->
                onSheetOpenChange(false)
                viewModel.startFromTemplate(tpl, onOpenSession)
            },
            onPickEmpty = {
                onSheetOpenChange(false)
                startEmpty()
            },
            onDismiss = { onSheetOpenChange(false) }
        )
    }
}

@Composable
private fun DockButton(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    if (primary) {
        Button(
            onClick = onClick,
            modifier = modifier.defaultMinSize(minHeight = FitnessSize.primaryButton),
            shape = MaterialTheme.shapes.large,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = ModuleFitness)
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.defaultMinSize(minHeight = FitnessSize.primaryButton),
            shape = MaterialTheme.shapes.large
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = fitnessTint())
        }
    }
}

/**
 * 开始训练的选择弹层。
 *
 * 原版 `openStartSheet`（pages/train/index.js）列三组：今天的计划 / 全部计划 / 空训练。
 * 这里合并成「计划列表 + 空训练」—— 今天的计划已经在主界面的计划预览卡上，
 * 再列一次只是重复。
 */
@Composable
private fun StartSheet(
    templates: List<FitnessTemplateView>,
    onPickTemplate: (FitnessTemplateView) -> Unit,
    onPickEmpty: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            item {
                Text(
                    stringResource(R.string.fitness_start_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(templates, key = { it.template.id }) { tpl ->
                ModuleCard(
                    modifier = Modifier.fillMaxWidth().clickable { onPickTemplate(tpl) }
                ) {
                    Text(
                        tpl.template.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        stringResource(R.string.fitness_start_sheet_meta, tpl.itemCount, tpl.estMinutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                ModuleCard(Modifier.fillMaxWidth().clickable(onClick = onPickEmpty)) {
                    Text(
                        stringResource(R.string.fitness_start_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = fitnessTint()
                    )
                }
            }
        }
    }
}
