package com.palmnote.ui.fitness

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.data.db.dao.FitnessSessionExerciseLine
import com.palmnote.domain.model.FitnessSessionSummary
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.ui.components.MiniStat
import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.fitnessTint
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale
import java.time.Instant
import java.time.ZoneId

/**
 * 健身首页。
 *
 * 视觉沿用全 App 二级页的统一语言（见 LifeStatsScreen）：背景色顶栏 + 模块色标题、
 * 扁平卡片（1dp 细描边、零投影、12dp 内边距），不用 M3 的 tonal elevation。
 *
 * 与 OpenFitLog 的首页刻意不同：它把「周历 + 计划预览 + 底部 dock」压在同一个滚动区里，
 * 并在首次进入时弹计划生成向导。这里改成**三段式固定顺序** ——
 * 进行中 → 本周日历与当日记录 → 计划列表，没有一次性弹窗，
 * 用户想开练就点计划行，不想排计划也能点「开始空训练」。
 */
@Composable
fun FitnessScreen(
    onBack: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onEditPlan: (Long) -> Unit = {},
    onNewPlan: () -> Unit = {},
    onOpenMine: () -> Unit = {},
    onOpenWizard: () -> Unit = {},
    viewModel: FitnessViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<FitnessSessionSummary?>(null) }

    Scaffold(
        topBar = {
            FitnessTopBar(
                onBack = onBack,
                onStartEmpty = { viewModel.startEmpty(onOpenSession) },
                onOpenMine = onOpenMine
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        FitnessContent(
            ui = ui,
            actions = FitnessActions(
                prevWeek = { viewModel.moveWeek(-1) },
                nextWeek = { viewModel.moveWeek(1) },
                selectDay = viewModel::selectDay,
                backToToday = viewModel::backToToday,
                startEmpty = { viewModel.startEmpty(onOpenSession) },
                startTemplate = { viewModel.startFromTemplate(it, onOpenSession) },
                openSession = onOpenSession,
                deleteSession = { pendingDelete = it },
                editPlan = onEditPlan,
                newPlan = onNewPlan,
                openWizard = onOpenWizard,
                toggleCalMode = viewModel::toggleCalMode
            ),
            modifier = Modifier.fillMaxSize().padding(padding)
        )
    }

    pendingDelete?.let { target ->
        DeleteSessionDialog(
            onDismiss = { pendingDelete = null },
            onConfirm = {
                viewModel.deleteSession(target.id)
                pendingDelete = null
            }
        )
    }
}

/** 删除训练记录的二次确认。整次训练的组记录会一并删除，所以必须明确讲清后果。 */
@Composable
private fun DeleteSessionDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_delete_session)) },
        text = { Text(stringResource(R.string.fitness_delete_confirm)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.fitness_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    )
}


/** 首页顶栏：模块色标题 + 返回 + 「开始空训练」（不排计划也能直接开练）。 */
@Composable
private fun FitnessTopBar(
    onBack: () -> Unit,
    onStartEmpty: () -> Unit,
    onOpenMine: () -> Unit
) {
    SecondaryTopAppBar(
        title = {
            Text(
                stringResource(R.string.fitness_title),
                fontWeight = FontWeight.Bold,
                // 深色底上的文字统一走 fitnessTint()。只改 Wizard/New plan 时，
                // 顶栏这两处反而显得更暗（3.89:1 vs 6.63:1），并排看很刺眼。
                color = fitnessTint()
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
            }
        },
        actions = {
            // 体重 / 统计 / 设置收进「我的」：三者并排在顶栏时，
            // 加上「开始空训练」的文字按钮，标题被挤成一行、重心散在四个角。
            // 首页顶栏只留高频操作（开始训练）与唯一的一个入口。
            // IconButton 自带 48dp 最小触摸区（Material3 默认），这里不要再套 size 覆盖；
            // 图标视觉 20dp 通过 Icon 的 modifier 控制，点击区由 IconButton 保证。
            IconButton(onClick = onOpenMine) {
                Icon(
                    Icons.Outlined.Person,
                    // 读屏用户靠这一条定位「我的」入口：顶上只有一个图标，没有可见文字。
                    contentDescription = stringResource(R.string.fitness_mine_title),
                    // 图标同样压在深色底上，随文字一起提亮，否则图标比旁边的字更暗。
                    tint = fitnessTint(),
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
            TextButton(onClick = onStartEmpty) {
                Text(
                    stringResource(R.string.fitness_start_empty),
                    color = fitnessTint(),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

/**
 * 首页的交互回调集合。
 *
 * 打成一组的原因很实际：逐个作为参数传给 [FitnessContent] 会到 10 个以上，
 * 直接触发本仓库 detekt 的 LongParameterList 阈值。
 */
private data class FitnessActions(
    val prevWeek: () -> Unit,
    val nextWeek: () -> Unit,
    val selectDay: (java.time.LocalDate) -> Unit,
    val backToToday: () -> Unit,
    val startEmpty: () -> Unit,
    val startTemplate: (FitnessTemplateView) -> Unit,
    val openSession: (Long) -> Unit,
    val deleteSession: (FitnessSessionSummary) -> Unit,
    val editPlan: (Long) -> Unit,
    val newPlan: () -> Unit,
    val openWizard: () -> Unit,
    val toggleCalMode: () -> Unit
)

/**
 * 首页的滚动内容。
 *
 * 从 [FitnessScreen] 里拆出来：外壳只负责 Scaffold 与弹窗这类一次性装配，
 * 而本仓库的 detekt 对单函数长度卡在 60（Compose 函数天然容易超）。
 */
/**
 * 当日内容区：日期标题 + （计划预览 / 三态空态 / 训练记录）。
 *
 * 从 [FitnessContent] 抽成 LazyListScope 扩展，是为了守住 detekt 的 LongMethod 阈值（60 行）。
 * Compose 外壳天然容易超长；抽成 LazyListScope 扩展比拆成子 Composable 更合适 ——
 * 它仍参与同一个 LazyColumn 的 item 计算，不会多一层布局。
 */
private fun LazyListScope.dayItems(ui: FitnessUiState, actions: FitnessActions) {
    // 日期标题层：原版 .day-title 的职责 —— 把「日历」和「当日内容」在视觉上分开。
    // 没有它，日历和会话卡贴在一起，用户不清楚下面这些卡属于哪一天。
    item { DayHeader(day = ui.selectedDay, isToday = ui.isToday, weekProgress = ui.weekProgressText) }

    val preview = ui.plannedPreview
    when {
        // 原版：没有记录时**先看当天排没排计划**，排了就显示计划预览（可直接开练），
        // 而不是一律给空态 —— 否则用户明明有今天的计划，看到的却是「今天还没练」。
        ui.daySessions.isEmpty() && preview != null -> item {
            PlannedDayCard(preview = preview, onStart = { actions.startTemplate(preview) })
        }

        ui.daySessions.isEmpty() -> item {
            EmptyDayCard(
                kind = ui.emptyKind ?: EmptyDayKind.NO_PLAN,
                nextPlanText = ui.nextPlanText,
                onStartEmpty = actions.startEmpty
            )
        }

        else ->
            // key 在全列表内必须唯一：会话与模板各自从 1 开始自增，不加前缀会撞
            // （崩溃现场：Key "1" was already used）。这两处前缀是崩溃后的定稿写法。
            items(ui.daySessions, key = { "session_${it.id}" }) { session ->
                SessionCard(
                    session = session,
                    lines = ui.sessionLines[session.id].orEmpty(),
                    onClick = { actions.openSession(session.id) },
                    onDelete = { actions.deleteSession(session) }
                )
            }
    }
}

@Composable
private fun FitnessContent(
    ui: FitnessUiState,
    actions: FitnessActions,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Spacing.md, end = Spacing.md,
            // 底部留出手势条净空：32dp 不够，最后一张计划卡会被系统手势区裁掉
            // （2026-12-06 深色真机截图 270.png 实测）。
            top = Spacing.xs, bottom = FitnessSize.fabClearance
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        ui.activeSession?.let { active ->
            item { ActiveSessionCard(active, onOpenSession = { actions.openSession(active.id) }) }
        }

        item {
            WeekStrip(
                days = ui.weekDays,
                monthLabel = ui.monthLabel,
                isCurrentWeek = ui.isCurrentWeek,
                onPrevWeek = actions.prevWeek,
                onNextWeek = actions.nextWeek,
                calMode = ui.calMode,
                onToggleMode = actions.toggleCalMode,
                onSelect = actions.selectDay,
                onBackToToday = actions.backToToday
            )
        }

        dayItems(ui, actions)

        planItems(ui, actions)
    }
}

/**
 * 计划区：标题与主按钮 + 列表（或空态）。
 *
 * 抽成 LazyListScope 扩展而不是普通 Composable：它要和 [dayItems] 共处同一个 LazyColumn，
 * 多包一层 Composable 会引入一个额外的条目与自己的布局边界。
 * 注意**不要**加 @Composable —— LazyListScope 的 item/items lambda 自带组合上下文，
 * 加了会在编译期报 "Composable invocations can only happen from @Composable context"。
 *
 * 空态依据原版 `pages/templates/index.wxml`：
 * `<view wx:if="{{list.length === 0}}" class="empty">还没有计划</view>`。
 * 原版这里是**唯一**一处计划空态（三条「没有计划 / 今天休息 / 这天没有记录」属于
 * `pages/train`，由 [EmptyDayCard] 负责，不能与这里混用）。
 */
private fun LazyListScope.planItems(ui: FitnessUiState, actions: FitnessActions) {
    item {
        Spacer(Modifier.height(Spacing.sectionGap))
        PlansHeader(
            generatedPlanCount = ui.templates.count { it.template.generated },
            onNewPlan = actions.newPlan,
            onOpenWizard = actions.openWizard
        )
    }
    if (ui.templates.isEmpty()) {
        item { PlansEmptyState() }
        return
    }
    items(ui.templates, key = { "template_${it.template.id}" }) { template ->
        PlanRow(
            template = template,
            onStart = { actions.startTemplate(template) },
            onEdit = { actions.editPlan(template.template.id) }
        )
    }
}

/**
 * 计划列表空态。
 *
 * 原版 `.empty`（app.wxss）：`padding: 120rpx 0; text-align: center; color: var(--ink-3);`
 * —— 上下各 60dp 留白、居中、三级墨色。120rpx 折算 60dp；字号原版继承 `page` 的
 * 基准（28rpx = 14sp），这里取 bodyMedium（14sp）与之对齐。
 */
@Composable
private fun PlansEmptyState() {
    Text(
        stringResource(R.string.fitness_plans_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.outline,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp)
    )
}

/**
 * 日期标题层。
 *
 * 原版 `.day-title` 的职责：把「日历」与「当日内容」在视觉上分开。
 * 之前日历下面直接接会话卡，用户看不出这些卡属于哪一天。
 *
 * 三个元素：日期（大）+「今天」（仅当天）+ 星期（右对齐）。
 */
@Composable
/** internal：训练页共用，日期头两页必须一致。 */
internal fun DayHeader(day: java.time.LocalDate, isToday: Boolean, weekProgress: String) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.md, bottom = Spacing.xs)
    ) {
        Text(
            stringResource(R.string.fitness_day_title, day.monthValue, day.dayOfMonth),
            // 原版 .day-title font-size 40rpx = 20sp；titleMedium 只有 16sp，标题比日期格还轻。
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (isToday) {
            Spacer(Modifier.width(Spacing.xs))
            Text(
                stringResource(R.string.fitness_day_today),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.rowGap)
            )
        }
        Spacer(Modifier.weight(1f))
        // 本周进度（原版 weekText）。仅在本周内由 ViewModel 给出非空值。
        if (weekProgress.isNotBlank()) {
            Text(
                weekProgress,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(
            weekdayName(day.dayOfWeek.value),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 周几。用 stringResource 而不是硬编码中文，与其余文案同一来源。 */
@Composable
private fun weekdayName(dow: Int): String = when (dow) {
    1 -> stringResource(R.string.fitness_weekday_mon)
    2 -> stringResource(R.string.fitness_weekday_tue)
    3 -> stringResource(R.string.fitness_weekday_wed)
    4 -> stringResource(R.string.fitness_weekday_thu)
    5 -> stringResource(R.string.fitness_weekday_fri)
    6 -> stringResource(R.string.fitness_weekday_sat)
    else -> stringResource(R.string.fitness_weekday_sun)
}

/**
 * 计划区标题 + 「定制计划」整行卡 + 「新建计划」主按钮。
 *
 * **定制计划卡**逐条还原原版 `pages/templates/index.wxml` 的第一张卡（列表上方的一整行入口）：
 * ```html
 * <view class="card"><view class="row tap" bindtap="openWizard" hover-class="pressed"
 *   hover-stay-time="80"><view class="row-main">
 *   <text class="row-title">{{planSummary ? '重新定制计划' : '定制训练计划'}}</text>
 *   <text class="meta">{{planSummary || '按场地、器材和每周时间排课'}}</text>
 * </view><view class="chev i i-chevron-right" /></view></view>
 * ```
 * 主标题随「是否已经定制过」切换；**判定改用「已存在向导生成的模板」** ——
 * 原版是 `storage.isAssessed()`（`return !!getProfile().planPrefs;`），本模块没有采集
 * planPrefs，能观测到的等价信号只有 [com.palmnote.data.db.entity.FitnessTemplate.generated]。
 *
 * **新建计划**保持整宽主按钮：原版把它放在屏幕底部 dock
 * （`<view class="dock"><view class="btn" bindtap="create">新建计划</view></view>`），
 * `app.wxss .btn { flex: 1; height: 96rpx; ...; background: var(--primary); }`
 * —— 整宽、48dp 高、主色填充。我们这边计划区是首页的一段（没有 dock 可用），
 * 落成同权重的整宽按钮，尺寸取 [FitnessSize.primaryButton]（48dp，与 `.btn` 同值）。
 */
@Composable
private fun PlansHeader(
    generatedPlanCount: Int,
    onNewPlan: () -> Unit,
    onOpenWizard: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.xs)) {
        Text(
            stringResource(R.string.fitness_plans_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(Spacing.xs))
        CustomPlanCard(generatedPlanCount = generatedPlanCount, onClick = onOpenWizard)
        Spacer(Modifier.height(Spacing.xs))
        Button(
            onClick = onNewPlan,
            modifier = Modifier
                .fillMaxWidth()
                .height(FitnessSize.primaryButton),
            colors = ButtonDefaults.buttonColors(containerColor = ModuleFitness)
        ) {
            Text(
                stringResource(R.string.fitness_plan_new),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/**
 * 「定制 / 重新定制训练计划」整行卡。
 *
 * 尺寸对照原版 `app.wxss`（750rpx ↔ 375dp ⇒ 1rpx = 0.5dp）：
 * - `.row-title { font-size: 32rpx }` = 16sp → `TypeScale.titleM`；
 * - `.meta { font-size: 24rpx; color: var(--ink-2) }` = 12sp → `bodySmall` + `onSurfaceVariant`；
 * - `.chev { width: 28rpx; height: 28rpx; margin-left: 8rpx; }` = 14dp → [FITNESS_CHEVRON_SIZE]。
 *
 * **高度有意不等同 `.row`**：原版 `.row { min-height: 108rpx }` = 54dp，靠 `.card { padding: 0 32rpx }`
 * （无纵向内边距）+ `.row { padding: 20rpx 0 }` 撑出。这里沿用 [ModuleCard] 默认的 12dp 内边距
 * （与同列表的 PlanRow 一致），实际卡高约 12 + 两行文字 + 12 ≈ 63dp；整卡可点，触摸目标 > 48dp。
 * 不为了对齐 54dp 单独改内边距 —— 那会让这张卡和下面的计划卡高度语言不一致。
 *
 * 副标题在「已定制过」时取 [FitnessPlans.splitSpecSummary]：原版是
 * `getSplitSpec(storage.getPlanPrefs().weekdays.length).summary`（如「每周 3 练 · 拉 / 推 / 腿」），
 * 那张 7 分支表已逐条移植到 [FitnessPlans]（见其 KDoc 引的 `getSplitSpec` 原文）。
 * 差异：原版按**问卷里选的训练日数**，本模块没有 planPrefs，用**已生成的计划数**代替 ——
 * 两者在「向导按 N 天生成」时相等；若用户事后手动增删计划，数字会偏。这一点**未能完全对齐**。
 */
@Composable
private fun CustomPlanCard(generatedPlanCount: Int, onClick: () -> Unit) {
    val customised = generatedPlanCount > 0
    ModuleCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(
                        if (customised) R.string.fitness_plan_custom_redo
                        else R.string.fitness_plan_custom_title
                    ),
                    // 原版 `.row-title { font-size: 32rpx }` = 16sp，比同卡副标题大一档。
                    fontSize = TypeScale.titleM,
                    fontWeight = FontWeight.Bold,
                    // 原版 `.row-title` 无 ellipsis 类，但 `.row-main { min-width: 0 }` +
                    // 单行布局下长标题会顶开 chevron；这里补单行省略防止挤掉右侧箭头。
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (customised) {
                        // 原版 `pages/templates/index.js`：`planSummary: storage.isAssessed()
                        //   ? getSplitSpec(storage.getPlanPrefs().weekdays.length).summary : ''`
                        // —— 已定制时副标题就是分化说明（如「每周 3 练 · 拉 / 推 / 腿」）。
                        // 本模块以「已生成的计划数」充当那个 dayCount。
                        FitnessPlans.splitSpecSummary(generatedPlanCount)
                    } else {
                        stringResource(R.string.fitness_plan_custom_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            Icon(
                Icons.Filled.ChevronRight,
                // 纯装饰：整行卡已可点，箭头不承载独立语义（原版 `.chev` 也没有 aria）。
                contentDescription = null,
                // 原版 `.i-chevron-right { background-color: var(--ink-4) }` —— 四档灰最浅一档。
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(FITNESS_CHEVRON_SIZE)
            )
        }
    }
}

/** 进行中的训练卡：模块色描边 + 单主按钮，整卡可点。 */
@Composable
/** internal：训练页共用。 */
internal fun ActiveSessionCard(session: FitnessSessionSummary, onOpenSession: () -> Unit) {
    ModuleCard(
        modifier = Modifier
            .fillMaxWidth()
            // 1dp 描边是全模块既定的分隔语言（同组行完成圈、休息条、向导 chip），
            // 不是随手取的近似值：细于 1dp 在深色底上会消失。
            .border(1.dp, ModuleFitness.copy(alpha = 0.45f), MaterialTheme.shapes.large)
            .clickable(onClick = onOpenSession),
        tint = ModuleFitness.copy(alpha = 0.08f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.fitness_active_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = fitnessTint()
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    session.title.ifBlank { stringResource(R.string.fitness_title) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    stringResource(
                        R.string.fitness_active_sets,
                        session.doneSets,
                        session.totalSets
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(onClick = onOpenSession) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(FitnessIcon.inline))
                Spacer(Modifier.width(Spacing.xxs))
                Text(stringResource(R.string.fitness_active_continue))
            }
        }
    }
}


/**
 * 空态卡。**三种文案**对应原版三种情况（见 [EmptyDayKind] 的 KDoc）：
 * 没有计划 / 今天休息 / 这天没有记录。
 *
 * 只有「没有计划」时给「开始空训练」按钮 —— 休息日和过去的日子，
 * 用户本来就不打算练，给按钮反而干扰。
 */
@Composable
private fun EmptyDayCard(kind: EmptyDayKind, nextPlanText: String, onStartEmpty: () -> Unit) {
    val (title, hint) = when (kind) {
        EmptyDayKind.NO_PLAN ->
            stringResource(R.string.fitness_day_no_plan) to
                stringResource(R.string.fitness_day_no_plan_hint)
        EmptyDayKind.REST_DAY ->
            stringResource(R.string.fitness_day_rest) to
                stringResource(R.string.fitness_day_rest_hint)
        EmptyDayKind.NO_RECORD ->
            stringResource(R.string.fitness_day_no_record) to
                stringResource(R.string.fitness_day_no_record_hint)
    }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // 休息日额外提示下次训练（原版 nextText）。这是「今天不用练，但下次什么时候」
        // 的完整答案；没有它，休息日只剩一句「今天休息」，用户还得自己翻计划。
        if (kind == EmptyDayKind.REST_DAY && nextPlanText.isNotBlank()) {
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                nextPlanText,
                style = MaterialTheme.typography.labelMedium,
                color = fitnessTint()
            )
        }
        if (kind == EmptyDayKind.NO_PLAN || kind == EmptyDayKind.REST_DAY) {
            Spacer(Modifier.height(Spacing.xs))
            TextButton(onClick = onStartEmpty, contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.Filled.Add, null, Modifier.size(FitnessIcon.inline))
                Spacer(Modifier.width(Spacing.xxs))
                Text(
                    stringResource(R.string.fitness_start_empty),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * 无记录但当天排了计划时的预览卡（原版 train 页的 planPreview）。
 *
 * 原版文案：`${totalSets} 组 · 约 ${estimateTemplateMinutes} 分钟`。
 * 本卡片的元信息行仍只放「N 个动作」：它统计的是**组数**口径的预览，
 * 而列表行（[PlanRow]）已经按原版 `pages/templates/index.js` 补上了「约 M 分钟」；
 * 两处口径不同是刻意的 —— 预览卡要短，列表行要信息全。
 * 分钟数本身已可用（见 [com.palmnote.domain.util.FitnessPlans.estimateMinutes] 与
 * [FitnessTemplateView.estMinutes]），后续要对齐只需换成 `fitness_plans_meta` 系字符串。
 */
@Composable
/** internal：训练页共用。 */
internal fun PlannedDayCard(preview: FitnessTemplateView, onStart: () -> Unit) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            preview.template.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            stringResource(R.string.fitness_day_plan_meta, preview.itemCount),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.xs))
        preview.items.take(MAX_PREVIEW_ITEMS).forEach { item ->
            Text(
                "· " + item.exerciseName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        TextButton(onClick = onStart, contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.Filled.PlayArrow, null, Modifier.size(FitnessIcon.inline))
            Spacer(Modifier.width(Spacing.xxs))
            Text(
                stringResource(R.string.fitness_start_from_plan),
                style = MaterialTheme.typography.labelLarge,
                color = fitnessTint()
            )
        }
    }
}

/** 预览卡里最多列几个动作。原版也给的是摘要，不是完整清单。 */
private const val MAX_PREVIEW_ITEMS = 4

/**
 * 行尾 chevron 尺寸。原版 `app.wxss`：`.chev { width: 28rpx; height: 28rpx; ... }`
 * —— 28rpx = 14dp。与 [FitnessIcon.inline]（16dp）不是同一档，故单列一个常量。
 */
private val FITNESS_CHEVRON_SIZE = 14.dp

/**
 * 一条训练记录 —— **只读摘要**，不是可编辑表单。
 *
 * 与原版 `pages/train` 的 `.ses` 同结构：标题 + 分隔 + 一行一个动作 + 合计。
 *
 * 为什么必须是只读：之前这里直接复用了训练页的可编辑表格，
 * 于是「看历史记录」会看到四行带输入框的表单 —— 用户不是来改历史数据的，
 * 那些输入框既占地方又要挡住真正的信息（做了什么、多重、几组）。
 *
 * 未做成的动作（0 组）用三级墨色 + 破折号，让「计划里有什么 vs 实际做了什么」一眼可分。
 */
@Composable
// internal 而非 private：训练页（FitnessTrainScreen）要复用同一张卡，
// 两页显示同一条训练记录时不该出现两种排版。
internal fun SessionCard(
    session: FitnessSessionSummary,
    lines: List<FitnessSessionExerciseLine>,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    session.title.ifBlank { stringResource(R.string.fitness_title) },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    sessionTime(session.startedAt) +
                        if (session.isActive) " · " + stringResource(R.string.fitness_active_title) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(FitnessIcon.inline)
            )
        }

        if (lines.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.xs))
            lines.forEach { line ->
                ExerciseLine(line)
            }
        }

        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildSummaryText(session),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDelete, contentPadding = PaddingValues(0.dp)) {
                Text(
                    stringResource(R.string.fitness_delete),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

/**
 * 记录卡里的一个动作行：名称（左，可省略）+ 数值（右，等宽）。
 *
 * 未做的动作用 `onSurfaceVariant` 并显示破折号 ——
 * 这是原版 `.ex-line.todo` 的口径，让「计划里有但没练」与「练了」区分开。
 */
@Composable
private fun ExerciseLine(line: FitnessSessionExerciseLine) {
    val done = line.doneSets > 0
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.rowGap)
    ) {
        Text(
            line.exerciseName,
            style = MaterialTheme.typography.bodySmall,
            color = if (done) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            if (done) formatWeight(line.bestWeightKg) + " kg × " + line.totalReps else DASH_MARK,
            style = FitnessNumerals.metric,
            color = if (done) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    }
}

/** 未做动作的占位符。用长破折号而不是空白，让右列仍然对齐。 */
private const val DASH_MARK = "—"

/**
 * 计划行。
 *
 * 副标题口径按原版 `pages/templates/index.js` 原样复刻：
 * ```js
 * const parts = [];
 * if (tpl.weekday) parts.push(DOW_LABELS[tpl.weekday]);
 * parts.push(`${validCount} 个动作`, `约 ${storage.estimateTemplateMinutes(tpl, exMap)} 分钟`);
 * ```
 * 即「周X · N 个动作 · 约 M 分钟」，周几缺省（weekday = 0）时整段省略、不留空占位。
 * 分钟数由 [FitnessPlans.estimateMinutes] 算出（与 `estimateTemplateMinutes` 同公式），
 * 因此这里显示的是**算出来的值**，不是估猜的常量。
 *
 * 标题按原版 `.row-title ellipsis`（`white-space: nowrap`）走单行省略；
 * 副标题按 `.meta ellipsis num` 走单行省略 + 等宽数字（`font-variant-numeric: tabular-nums`），
 * 数字从 9 跳到 10 时不会让整行抖动。
 */
@Composable
private fun PlanRow(
    template: FitnessTemplateView,
    onStart: () -> Unit,
    onEdit: () -> Unit
) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlanRowText(template, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.xs))
            PlanRowActions(onStart = onStart, onEdit = onEdit)
        }
    }
}

/** 计划行左列：名称 / 一句话说明 / 「周X · N 个动作 · 约 M 分钟」。 */
@Composable
private fun PlanRowText(template: FitnessTemplateView, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            template.template.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            // 原版 `.row-title ellipsis`：单行 + 省略号，长名字不折行。
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (template.template.subtitle.isNotBlank()) {
            Text(
                template.template.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            planMetaText(template),
            style = FitnessNumerals.of(MaterialTheme.typography.labelSmall),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // 原版 `.meta ellipsis`：单行省略，不折行。
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 计划行右列：编辑计划结构、按计划开练。 */
@Composable
private fun PlanRowActions(onStart: () -> Unit, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // 两个动作分开而不是整卡可点：整卡点击既想"看详情"又想"开练"，容易误触进训练。
        IconButton(onClick = onEdit) {
            Icon(
                Icons.Outlined.Edit,
                stringResource(R.string.fitness_plan_edit),
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(FitnessIcon.action)
            )
        }
        Box(
            Modifier
                .size(FitnessSize.doneVisual)
                .clip(CircleShape)
                .background(ModuleFitness.copy(alpha = 0.12f))
                .clickable(onClick = onStart),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                stringResource(R.string.fitness_start_from_plan),
                tint = fitnessTint(),
                modifier = Modifier.size(FitnessIcon.action)
            )
        }
    }
}

/** 12:30 这类短时间，用系统时区。 */
private fun sessionTime(timestamp: Long): String {
    val time = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
    return "%02d:%02d".format(time.hour, time.minute)
}

@Composable
private fun buildSummaryText(session: FitnessSessionSummary): String {
    val minutes = if (session.durationSec >= 60) {
        stringResource(R.string.fitness_session_minutes, session.durationSec / 60) + " · "
    } else {
        ""
    }
    val sets = stringResource(
        R.string.fitness_session_summary,
        session.doneSets,
        session.exerciseCount
    )
    val volume = if (session.volumeKg > 0f) {
        " · " + stringResource(R.string.fitness_session_volume, formatWeight(session.volumeKg))
    } else {
        ""
    }
    return minutes + sets + volume
}

/** 容量取整到 1 位小数，整数值不显示小数点（1250 而不是 1250.0）。 */
internal fun formatWeight(value: Float): String {
    if (value <= 0f) return "0"
    val rounded = Math.round(value).toFloat()
    return if (kotlin.math.abs(value - rounded) < 0.05f) {
        rounded.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", value)
    }
}

/**
 * 千分位整数。逐字对应原版 `utils/date.js` 的 `formatThousands`：
 *
 * ```js
 * function formatThousands(n) {
 *   const v = Math.round(Number(n) || 0);
 *   return String(v).replace(/\\B(?=(\\d{3})+(?!\\d))/g, ',');
 * }
 * ```
 *
 * 只用于统计页的两个 KPI（原版 `pages/summary/index.js:64-65` 对 minutesText 与
 * volumeText 调用它；sessionCount 在 wxml 里是裸值，不分组）。
 * 先 `Math.round` 再取整（原版只保留 0 位小数），所以这里直接 `roundToInt`。
 */
internal fun formatThousands(value: Int): String {
    return java.text.DecimalFormat("#,##0", java.text.DecimalFormatSymbols(java.util.Locale.US))
        .format(value.toLong())
}

/** 浮点版本：先四舍五入到整数，与 JS 的 `Math.round(Number(n) || 0)` 同口径。 */
internal fun formatThousands(value: Float): String = formatThousands(Math.round(value))

/**
 * 计划行的副标题文案，口径照原版 `pages/templates/index.js`：
 * ```js
 * const parts = [];
 * if (tpl.weekday) parts.push(DOW_LABELS[tpl.weekday]);
 * parts.push(`${validCount} 个动作`, `约 ${storage.estimateTemplateMinutes(tpl, exMap)} 分钟`);
 * return { id: tpl.id, name: tpl.name, sub: parts.join(' · ') };
 * ```
 * `weekday = 0`（未排期）时原版那一段根本不会 push，所以这里走无周几的短格式，
 * 而不是留一个空的「 · 」。周几文案复用 [weekdayName]，与日历同一来源。
 */
@Composable
private fun planMetaText(template: FitnessTemplateView): String {
    val weekday = template.template.weekday
    return if (weekday in 1..7) {
        stringResource(
            R.string.fitness_plans_meta_weekday,
            weekdayName(weekday),
            template.itemCount,
            template.estMinutes
        )
    } else {
        stringResource(R.string.fitness_plans_meta, template.itemCount, template.estMinutes)
    }
}
