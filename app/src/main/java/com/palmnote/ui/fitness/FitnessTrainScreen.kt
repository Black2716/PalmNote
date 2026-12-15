package com.palmnote.ui.fitness

import com.palmnote.ui.components.CompactTopAppBar
import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.ModuleEmptyState
import com.palmnote.ui.components.SectionHeader
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import java.time.LocalDate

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
        // 主操作与生活 / 记账首页一致：悬浮 FAB，而不是占满宽度的底部 dock。
        floatingActionButton = {
            TrainFab(
                ui = ui,
                viewModel = viewModel,
                onOpenSession = onOpenSession,
                sheetOpen = sheetOpen,
                onSheetOpenChange = { sheetOpen = it }
            )
        },
        // 与账单 / 生活首页一致：排除系统导航栏 inset，
        // 否则 FloatingActionButton 会被再顶高一截，和另外两个首页的 FAB 位置对不齐。
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (!ui.ready) {
            Box(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.md)) {
                TrainLoadingSkeleton()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)
            ) {
                // 日历不放进可变内容列表：训练日、休息日切换只更新下方详情，日历坐标保持不变。
                TrainCalendar(ui = ui, viewModel = viewModel)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    // 给悬浮 FAB 留出空间，最后一张卡不会被按钮挡住。
                    contentPadding = PaddingValues(bottom = FitnessSize.fabClearance),
                    verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)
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
            // 标题用模块主色，和生活首页（ModuleLife）、记账首页（ModuleBill）同一条规则：
            // colorScheme.primary 是用户选的主题色，不是模块色，用它会和另外两个首页对不上。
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
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.md)
    ) {
        WeekStrip(
            days = ui.weekDays,
            monthLabel = stringResource(
                R.string.fitness_cal_month_header,
                ui.calendarYear,
                ui.calendarMonth
            ),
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
    if (ui.plannedPreview?.takeIf { ui.daySessions.isEmpty() && ui.activeSession == null } != null) {
        item(key = "today_section") {
            SectionHeader(title = stringResource(R.string.fitness_plans_title), icon = Icons.Outlined.FitnessCenter, color = fitnessTint())
        }
    }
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
    val history = ui.daySessions.filterNot { it.isActive }
    if (history.isNotEmpty()) {
        item(key = "history_section") {
            SectionHeader(
                title = stringResource(R.string.fitness_history_title),
                icon = Icons.Outlined.FitnessCenter,
                color = fitnessTint()
            )
        }
    }
    items(history, key = { it.id }) { session ->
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
private fun trainFabLabel(action: TrainHomeAction): String = when (action) {
    TrainHomeAction.RESUME -> stringResource(R.string.fitness_dock_resume)
    TrainHomeAction.PLAN -> stringResource(R.string.fitness_start_from_plan)
    TrainHomeAction.EXTRA -> stringResource(R.string.fitness_dock_again)
    TrainHomeAction.CHOOSE -> stringResource(R.string.fitness_dock_start)
    TrainHomeAction.EMPTY -> stringResource(R.string.fitness_start_empty)
    TrainHomeAction.LOADING -> ""
}

internal fun requiresFutureSessionStartConfirmation(selectedDay: LocalDate, today: LocalDate): Boolean =
    selectedDay.isAfter(today)

private fun handleTrainFabClick(
    action: TrainHomeAction,
    ui: FitnessUiState,
    onOpenSession: (Long) -> Unit,
    onOpenChoices: () -> Unit,
    onStartTemplate: (FitnessTemplateView) -> Unit,
    onStartEmpty: () -> Unit
) {
    when (action) {
        TrainHomeAction.RESUME -> ui.activeSession?.let { onOpenSession(it.id) }
        TrainHomeAction.PLAN -> ui.plannedPreview?.let(onStartTemplate)
        TrainHomeAction.EXTRA, TrainHomeAction.CHOOSE -> onOpenChoices()
        TrainHomeAction.EMPTY -> onStartEmpty()
        TrainHomeAction.LOADING -> Unit
    }
}

@Composable
private fun TrainFab(
    ui: FitnessUiState,
    viewModel: FitnessViewModel,
    onOpenSession: (Long) -> Unit,
    sheetOpen: Boolean,
    onSheetOpenChange: (Boolean) -> Unit
) {
    val action = trainHomeAction(ui)
    if (action == TrainHomeAction.LOADING) return
    val openChoices = { onSheetOpenChange(true) }
    var pendingStartTemplate by remember { mutableStateOf<FitnessTemplateView?>(null) }
    var pendingEmptyStart by remember { mutableStateOf(false) }
    val requestStart: (FitnessTemplateView?) -> Unit = { template ->
        if (requiresFutureSessionStartConfirmation(ui.selectedDay, LocalDate.now())) {
            pendingStartTemplate = template
            pendingEmptyStart = template == null
        } else if (template != null) {
            viewModel.startFromTemplate(template, onOpenSession)
        } else {
            viewModel.startEmpty(onOpenSession)
        }
    }
    val startTemplate: (FitnessTemplateView) -> Unit = { requestStart(it) }
    val startEmpty = { requestStart(null) }

    val label = trainFabLabel(action)
    ExtendedFloatingActionButton(
        onClick = { handleTrainFabClick(action, ui, onOpenSession, openChoices, startTemplate, startEmpty) },
        containerColor = ModuleFitness,
        contentColor = Color.White,
        shape = RoundedCornerShape(FitnessRadius.card),
        icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
        // 文字排版与记账首页的扩展 FAB 一致（Medium 字重，不额外指定字号）。
        text = { Text(label, fontWeight = FontWeight.Medium) }
    )

    if (sheetOpen && action != TrainHomeAction.RESUME) {
        StartSheet(
            templates = ui.templates.filter { it.items.isNotEmpty() },
            onPickTemplate = { tpl ->
                onSheetOpenChange(false)
                startTemplate(tpl)
            },
            onPickEmpty = {
                onSheetOpenChange(false)
                startEmpty()
            },
            onDismiss = { onSheetOpenChange(false) }
        )
    }

    if (pendingStartTemplate != null || pendingEmptyStart) {
        FutureSessionDateConfirmationDialog(
            onConfirm = {
                val template = pendingStartTemplate
                pendingStartTemplate = null
                pendingEmptyStart = false
                if (template != null) viewModel.startFromTemplate(template, onOpenSession)
                else viewModel.startEmpty(onOpenSession)
            },
            onDismiss = {
                pendingStartTemplate = null
                pendingEmptyStart = false
            }
        )
    }
}

@Composable
internal fun FutureSessionDateConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_future_start_title)) },
        text = { Text(stringResource(R.string.fitness_future_start_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.fitness_future_start_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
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
