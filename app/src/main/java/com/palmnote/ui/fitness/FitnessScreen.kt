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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.fitnessTint
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 计划管理只负责新建、定制与编辑；日历、历史和开练留在 [FitnessTrainScreen]。 */
@Composable
fun FitnessPlansScreen(
    onBack: () -> Unit,
    onEditPlan: (Long) -> Unit,
    onNewPlan: () -> Unit,
    onOpenWizard: () -> Unit,
    viewModel: FitnessViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { FitnessPlansTopBar(onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (ui.ready) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = Spacing.md, end = Spacing.md,
                    top = Spacing.xs, bottom = FitnessSize.fabClearance
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                planItems(ui.templates, onNewPlan, onOpenWizard, onEditPlan)
            }
        } else {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = fitnessTint())
            }
        }
    }
}

@Composable
private fun FitnessPlansTopBar(onBack: () -> Unit) {
    SecondaryTopAppBar(
        title = stringResource(R.string.fitness_plans_title),
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
            }
        }
    )
}

private fun LazyListScope.planItems(
    templates: List<FitnessTemplateView>,
    onNewPlan: () -> Unit,
    onOpenWizard: () -> Unit,
    onEditPlan: (Long) -> Unit
) {
    item {
        PlansHeader(templates.count { it.template.generated }, onNewPlan, onOpenWizard)
    }
    if (templates.isEmpty()) item { PlansEmptyState() }
    items(templates, key = { it.template.id }) { template ->
        PlanRow(template, onEdit = { onEditPlan(template.template.id) })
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
            .padding(top = Spacing.xs, bottom = 0.dp)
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
 * 「定制计划」整行卡 + 「新建计划」主按钮。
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

/** 进行中的训练摘要卡；唯一继续训练主操作集中在底部 dock。 */
@Composable
/** internal：训练页共用。 */
internal fun ActiveSessionCard(
    session: FitnessSessionSummary,
    selectedDay: LocalDate,
    onDelete: () -> Unit
) {
    val sessionDay = LocalDate.ofEpochDay(session.dateEpochDay)
    val label = stringResource(R.string.fitness_active_title)
    val date = stringResource(R.string.fitness_day_title, sessionDay.monthValue, sessionDay.dayOfMonth)
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Text(
            if (sessionDay == selectedDay) label else "$label · $date",
            style = MaterialTheme.typography.labelLarge,
            color = fitnessTint()
        )
        Spacer(Modifier.height(Spacing.xxs))
        TrainCardTitle(session.title.ifBlank { stringResource(R.string.fitness_title) })
        if (session.totalSets > 0) {
            Spacer(Modifier.height(Spacing.xs))
            LinearProgressIndicator(
                progress = { (session.doneSets.toFloat() / session.totalSets).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = fitnessTint(),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.fitness_active_sets, session.doneSets, session.totalSets),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            DeleteSessionButton(onDelete)
        }
    }
}

/** 选中日期的计划摘要；开练操作统一放在底部。 */
@Composable
internal fun PlannedDayCard(preview: FitnessTemplateView, onSwitch: () -> Unit) {
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.fitness_plans_title),
                style = MaterialTheme.typography.labelLarge,
                color = fitnessTint(),
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSwitch, contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = 0.dp)) {
                Text(stringResource(R.string.fitness_dock_switch), color = fitnessTint())
            }
        }
        TrainCardTitle(preview.template.name)
        Text(
            stringResource(R.string.fitness_plans_meta, preview.itemCount, preview.estMinutes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TrainCardTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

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
        SessionCardFooter(session, onDelete)
    }
}

@Composable
private fun SessionCardFooter(session: FitnessSessionSummary, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildSummaryText(session),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        DeleteSessionButton(onDelete)
    }
}

@Composable
private fun DeleteSessionButton(onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    TextButton(onClick = { confirmDelete = true }, contentPadding = PaddingValues(0.dp)) {
        Text(
            stringResource(R.string.fitness_delete),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
    }
    if (confirmDelete) {
        DeleteSessionDialog(
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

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
    onEdit: () -> Unit
) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlanRowText(template, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.xs))
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Outlined.Edit,
                    stringResource(R.string.fitness_plan_edit),
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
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
