package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.LocalIsDarkTheme
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale
import com.palmnote.ui.theme.fitnessTint
import java.time.LocalDate

/**
 * 底部第 4 个 tab：训练页。
 *
 * 布局对齐原版 `pages/train/index.wxml`：
 *
 * ```
 * 顶栏        标题 + 动作库 / 我的
 * 日历卡      月标题 + 折叠 + 今天 + 左右翻页 + 7 列日期格（选中日实心圆）
 * 日期头      12/6 今天 · 本周 2 / 3 次 · 周六
 * 训练卡      每条当天训练的逐动作摘要
 * 计划预览    当天排了计划但还没练时显示
 * 空态        三种文案（无记录 / 休息日 / 无计划）
 * 底部 dock   继续训练 / 开始训练 / 加练一场
 * ```
 *
 * **与 [FitnessScreen] 并存而非替换**：这一页回答「今天练什么、怎么开练」，
 * [FitnessScreen] 回答「我有哪些计划、怎么改」。两者的共用组件
 * （[SessionCard] / [DayHeader] / [PlannedDayCard]）提到 internal 复用，
 * 避免同一条训练记录在两页里排版不一致。
 */
@Composable
fun FitnessTrainScreen(
    onOpenLibrary: () -> Unit,
    onOpenMine: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenPlanList: () -> Unit,
    viewModel: FitnessViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TrainTopBar(
                onOpenLibrary = onOpenLibrary,
                onOpenMine = onOpenMine
            )
        },
        bottomBar = { TrainDock(ui = ui, viewModel = viewModel, onOpenSession = onOpenSession) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.xs,
                bottom = Spacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            trainItems(
                ui = ui,
                viewModel = viewModel,
                onOpenSession = onOpenSession,
                onOpenPlanList = onOpenPlanList
            )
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
private fun TrainTopBar(onOpenLibrary: () -> Unit, onOpenMine: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.FitnessCenter,
            contentDescription = null,
            tint = fitnessTint(),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            stringResource(R.string.fitness_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = fitnessTint(),
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onOpenLibrary) {
            Icon(
                Icons.Outlined.ViewList,
                contentDescription = stringResource(R.string.fitness_library_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(FitnessIconSize)
            )
        }
        IconButton(onClick = onOpenMine) {
            Icon(
                Icons.Outlined.Person,
                contentDescription = stringResource(R.string.fitness_mine_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(FitnessIconSize)
            )
        }
    }
}

/** 顶栏图标尺寸。与 [com.palmnote.ui.theme.FitnessIcon.action] 同值，单独命名避免读代码时来回跳。 */
private val FitnessIconSize = 20.dp

/**
 * 页面主体。抽成 LazyListScope 扩展是为了守住 LongMethod ——
 * **不要给它加 @Composable**，item/items 的 lambda 自带 Composable 上下文。
 */
private fun LazyListScope.trainItems(
    ui: FitnessUiState,
    viewModel: FitnessViewModel,
    onOpenSession: (Long) -> Unit,
    onOpenPlanList: () -> Unit
) {
    // 直接复用 FitnessScreen 的 WeekStrip：它已经实现了周/月双模式、翻页、
    // 「回到今天」与圆形日格。自写一份只会让两个页面的日历长得不一样。
    // 首帧：stateIn 的初值是空 FitnessUiState()，数据库查询回来前日历是空的。
    // 不加提示的话这 3–6 秒看起来像页面坏了（真机截图 529 实测）。
    if (!ui.ready) {
        item { TrainLoadingSkeleton() }
        return
    }

    item {
        ModuleCard(modifier = Modifier.fillMaxWidth()) {
            WeekStrip(
                days = ui.weekDays,
                monthLabel = ui.monthLabel,
                isCurrentWeek = ui.isCurrentWeek,
                calMode = ui.calMode,
                onPrevWeek = { viewModel.moveWeek(-1) },
                onNextWeek = { viewModel.moveWeek(1) },
                onToggleMode = viewModel::toggleCalMode,
                onSelect = viewModel::selectDay,
                onBackToToday = viewModel::backToToday
            )
        }
    }

    item { DayHeader(day = ui.selectedDay, isToday = ui.isToday, weekProgress = ui.weekProgressText) }

    // 进行中的训练排在最前：它是「现在就要处理」的一件事。
    ui.activeSession?.let { active ->
        item { ActiveSessionCard(session = active, onOpenSession = { onOpenSession(active.id) }) }
    }

    ui.daySessions.forEach { session ->
        item {
            SessionCard(
                session = session,
                lines = ui.sessionLines[session.id].orEmpty(),
                onClick = { onOpenSession(session.id) },
                onDelete = { viewModel.deleteSession(session.id) }
            )
        }
    }

    // 没记录但当天排了计划 → 显示计划预览卡，可直接开练。
    ui.plannedPreview?.let { preview ->
        item { PlannedDayCard(preview = preview, onStart = onOpenPlanList) }
    }

    // 空态：原版三种文案不能混成一个（见 EmptyDayKind）。
    ui.emptyKind?.let { kind ->
        item { TrainEmptyState(kind = kind, nextPlanText = ui.nextPlanText, onOpenPlan = onOpenPlanList) }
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

/**
 * 空态。原版三种文案（`emptyText`）：
 * 无记录 / 休息日 / 无计划，且休息日会带「下次训练：…」。
 */
@Composable
private fun TrainEmptyState(kind: EmptyDayKind, nextPlanText: String, onOpenPlan: () -> Unit) {
    val text = when (kind) {
        EmptyDayKind.NO_RECORD -> stringResource(R.string.fitness_day_no_record)
        EmptyDayKind.REST_DAY -> stringResource(R.string.fitness_day_rest)
        EmptyDayKind.NO_PLAN -> stringResource(R.string.fitness_day_no_plan)
    }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (nextPlanText.isNotBlank()) {
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                nextPlanText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (kind == EmptyDayKind.NO_PLAN) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.fitness_go_customize),
                style = MaterialTheme.typography.labelMedium,
                color = fitnessTint(),
                modifier = Modifier.clickable(onClick = onOpenPlan)
            )
        }
    }
}

/**
 * 底部主操作。
 *
 * 原版 `dockMode` 有 5 态：resume / plan（两个按钮）/ start / again / none。
 * 这里收成 3 态：进行中 → 继续训练；有当天计划 → 开始训练；否则 → 开始空训练。
 */
/**
 * 底部主操作。原版 `dockMode` 五态：
 *
 * | 态 | 条件 | 按钮 |
 * |---|---|---|
 * | resume | 有进行中的训练 | 继续训练 |
 * | plan | 当天排了计划且没练 | 换个训练（次要）+ 开始训练（主要） |
 * | start | 没排计划但有计划库 | 开始训练 → 弹选择 |
 * | again | 当天已练完 | 加练一场 |
 * | none | 什么都没有 | 开始训练（空训练） |
 *
 * 原版 `openStartSheet` 是列出「今天的计划 + 全部计划 + 空训练」让用户选；
 * 这里用同一个 [StartSheet] 承载，避免出现「换个训练」点了没反应。
 */
@Composable
private fun TrainDock(
    ui: FitnessUiState,
    viewModel: FitnessViewModel,
    onOpenSession: (Long) -> Unit
) {
    var sheetOpen by remember { mutableStateOf(false) }
    val active = ui.activeSession
    val doneToday = ui.daySessions.isNotEmpty()
    val hasPlanToday = ui.plannedPreview != null
    val hasPlans = ui.templates.isNotEmpty()

    val startWith: (FitnessTemplateView) -> Unit = { tpl ->
        viewModel.startFromTemplate(tpl) { id -> onOpenSession(id) }
    }
    val startEmpty: () -> Unit = { viewModel.startEmpty { id -> onOpenSession(id) } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        DockContent(
            active = active,
            hasPlanToday = hasPlanToday,
            doneToday = doneToday,
            hasPlans = hasPlans,
            onResume = { onOpenSession(active!!.id) },
            onOpenSheet = { sheetOpen = true },
            onStartPlan = { startWith(ui.plannedPreview!!) },
            onStartEmpty = startEmpty
        )
    }
    if (sheetOpen) {
        StartSheet(
            templates = ui.templates,
            onPickTemplate = { tpl ->
                sheetOpen = false
                startWith(tpl)
            },
            onPickEmpty = {
                sheetOpen = false
                startEmpty()
            },
            onDismiss = { sheetOpen = false }
        )
    }
}


/**
 * dock 的分支渲染。从 [TrainDock] 抽出来守 LongMethod 阈值；
 * 五态的判定依据仍留在调用处（那里能一次看到全部前置条件）。
 */
@Composable
@Suppress("LongParameterList")
private fun DockContent(
    active: FitnessSessionSummary?,
    hasPlanToday: Boolean,
    doneToday: Boolean,
    hasPlans: Boolean,
    onResume: () -> Unit,
    onOpenSheet: () -> Unit,
    onStartPlan: () -> Unit,
    onStartEmpty: () -> Unit
) {
    when {
        // resume：只有这一个动作，没有次要按钮。
        active != null -> DockButton(
            label = stringResource(R.string.fitness_dock_resume),
            primary = true,
            onClick = onResume
        )

        // plan：两个按钮，主次分明（原版 .btn.ghost 在左）。
        hasPlanToday && !doneToday -> Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            DockButton(
                label = stringResource(R.string.fitness_dock_switch),
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenSheet
            )
            DockButton(
                label = stringResource(R.string.fitness_dock_start),
                primary = true,
                modifier = Modifier.weight(1f),
                onClick = onStartPlan
            )
        }

        // again：今天已经练完，给「加练一场」。
        doneToday -> DockButton(
            label = stringResource(R.string.fitness_dock_again),
            primary = false,
            onClick = onOpenSheet
        )

        // start / none：有计划库就弹选择，没有就直接空训练。
        else -> DockButton(
            label = stringResource(
                if (hasPlans) R.string.fitness_dock_start else R.string.fitness_start_empty
            ),
            primary = true,
            onClick = { if (hasPlans) onOpenSheet() else onStartEmpty() }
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
            modifier = modifier.height(FitnessSize.primaryButton),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(FitnessRadius.control),
            colors = ButtonDefaults.buttonColors(containerColor = ModuleFitness)
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(FitnessSize.primaryButton),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(FitnessRadius.control)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                stringResource(R.string.fitness_start_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            templates.forEach { tpl ->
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
            ModuleCard(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onPickEmpty)
            ) {
                Text(
                    stringResource(R.string.fitness_start_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = fitnessTint()
                )
            }
        }
    }
}
