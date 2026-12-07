package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.domain.util.FitnessWizard
import com.palmnote.ui.components.SecondaryTopAppBar
import androidx.compose.foundation.layout.widthIn
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/** 数字 chip 的最小宽度，保证窄屏上仍有点击面积。 */
private val CHIP_MIN_WIDTH = 36.dp

/**
 * 计划向导：3 个问题 + 预览。
 *
 * 与 OpenFitLog 的 `plan-wizard` 同职责，但**只问 3 项**（天数/目标/经验）。
 * 原版问 8 项是因为它要据此估算重量、区分场地动作池；
 * 本模块的体重已由「体重」页提供，动作库也不分场地，再问就是让用户白点。
 *
 * 关键：**预览不等于落库**。答完题先给一张"你的下周计划"，
 * 确认后才真的写入 4 份模板 —— 生成是不可撤销的副作用，不该在答题途中发生。
 */
@Composable
fun FitnessWizardScreen(
    onCancel: () -> Unit,
    onGenerated: () -> Unit,
    viewModel: FitnessWizardViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.fitness_wizard_title),
                        fontWeight = FontWeight.Bold,
                        color = ModuleFitness
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (!viewModel.back()) onCancel() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            WizardBottomBar(
                ui = ui,
                onNext = viewModel::next,
                onGenerate = { viewModel.generate(onGenerated) }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            WizardProgressHeader(ui = ui, onSkip = viewModel::next)
            LazyColumn(
                contentPadding = PaddingValues(
                    start = Spacing.md, end = Spacing.md,
                    top = Spacing.md, bottom = Spacing.xl
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                when (ui.step) {
                    0 -> item { QuestionBlock(stringResource(R.string.fitness_wizard_q_days)) { DaysOptions(ui, viewModel) } }
                    1 -> item { QuestionBlock(stringResource(R.string.fitness_wizard_q_goal)) { GoalOptions(ui, viewModel) } }
                    2 -> item { QuestionBlock(stringResource(R.string.fitness_wizard_q_exp)) { ExpOptions(ui, viewModel) } }
                    3 -> item { QuestionBlock(stringResource(R.string.fitness_wizard_q_place)) { PlaceOptions(ui, viewModel) } }
                    4 -> item { QuestionBlock(stringResource(R.string.fitness_wizard_q_stats)) { StatsOptions(ui, viewModel) } }
                    else -> {
                        item { PreviewHeader(ui) }
                        items(ui.preview, key = { it.weekday.toString() + it.name }) { day ->
                            PreviewDayCard(day)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionBlock(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(Spacing.sm))
        content()
    }
}

/** 单选行：天数是连续整数，做成一行可点的数字。 */
@Composable
private fun DaysOptions(ui: WizardUiState, viewModel: FitnessWizardViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // 用 for 而不是 forEach：Compose 里 range.forEach 会为每个元素生成 lambda
        // 并阻止某些内联优化，detekt 也会拦（ForEachOnRange）。
        for (n in 1..7) {
            ChoiceChip(
                text = n.toString(),
                selected = ui.answers.daysPerWeek == n,
                onClick = { viewModel.setDays(n) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GoalOptions(ui: WizardUiState, viewModel: FitnessWizardViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        GoalRow(stringResource(R.string.fitness_wizard_goal_hyp), R.string.fitness_wizard_goal_hyp_desc,
            ui.answers.goal == FitnessWizard.Goal.HYPERTROPHY) { viewModel.setGoal(FitnessWizard.Goal.HYPERTROPHY) }
        GoalRow(stringResource(R.string.fitness_wizard_goal_str), R.string.fitness_wizard_goal_str_desc,
            ui.answers.goal == FitnessWizard.Goal.STRENGTH) { viewModel.setGoal(FitnessWizard.Goal.STRENGTH) }
        GoalRow(stringResource(R.string.fitness_wizard_goal_fat), R.string.fitness_wizard_goal_fat_desc,
            ui.answers.goal == FitnessWizard.Goal.FAT_LOSS) { viewModel.setGoal(FitnessWizard.Goal.FAT_LOSS) }
    }
}

@Composable
private fun GoalRow(
    title: String,
    descRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    ModuleCard(
        modifier = modifier.clickable(onClick = onClick),
        tint = if (selected) ModuleFitness.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(descRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SelectionDot(selected)
        }
    }
}

@Composable
private fun ExpOptions(ui: WizardUiState, viewModel: FitnessWizardViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ExpRow(stringResource(R.string.fitness_wizard_exp_beginner), R.string.fitness_wizard_exp_beginner_desc,
            ui.answers.experience == FitnessWizard.Experience.BEGINNER) {
            viewModel.setExperience(FitnessWizard.Experience.BEGINNER)
        }
        ExpRow(stringResource(R.string.fitness_wizard_exp_inter), R.string.fitness_wizard_exp_inter_desc,
            ui.answers.experience == FitnessWizard.Experience.INTERMEDIATE) {
            viewModel.setExperience(FitnessWizard.Experience.INTERMEDIATE)
        }
        ExpRow(stringResource(R.string.fitness_wizard_exp_adv), R.string.fitness_wizard_exp_adv_desc,
            ui.answers.experience == FitnessWizard.Experience.ADVANCED) {
            viewModel.setExperience(FitnessWizard.Experience.ADVANCED)
        }
    }
}

@Composable
private fun ExpRow(
    title: String,
    descRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    GoalRow(
        title = title,
        descRes = descRes,
        selected = selected,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (selected) ModuleFitness else MaterialTheme.colorScheme.surface
            )
            // 1dp 描边是全模块既定的分隔语言（同 FitnessScreen 的训练卡、
            // FitnessRestBar 的休息条、组行的完成圈），不是随手取的近似值。
            .border(
                1.dp,
                if (selected) ModuleFitness else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.medium
            )
            .clickable(onClick = onClick)
            // 最小宽度：1–7 七个 chip 平分一行时，窄屏会把单个数字挤成细条，
            // 点起来容易点错。给一个下限，宁可略宽也不要细到不好点。
            .widthIn(min = CHIP_MIN_WIDTH)
            .padding(vertical = Spacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SelectionDot(selected: Boolean) {
    Box(
        Modifier
            .size(FitnessIcon.action)
            .clip(CircleShape)
            .background(if (selected) ModuleFitness else MaterialTheme.colorScheme.surfaceVariant)
    )
}

/**
 * 场地与器材。
 *
 * 这是让向导"真的不一样"的一步 —— 直接决定生成哪些动作：
 * 自重场景不会给你杠铃卧推，居家只勾弹力带也不会。
 */
@Composable
private fun PlaceOptions(ui: WizardUiState, viewModel: FitnessWizardViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ExpRow(stringResource(R.string.fitness_wizard_place_gym), R.string.fitness_wizard_place_gym_desc,
            ui.answers.place == FitnessWizard.Place.GYM) {
            viewModel.setPlace(FitnessWizard.Place.GYM)
        }
        ExpRow(stringResource(R.string.fitness_wizard_place_home), R.string.fitness_wizard_place_home_desc,
            ui.answers.place == FitnessWizard.Place.HOME) {
            viewModel.setPlace(FitnessWizard.Place.HOME)
        }
        ExpRow(stringResource(R.string.fitness_wizard_place_bw), R.string.fitness_wizard_place_bw_desc,
            ui.answers.place == FitnessWizard.Place.BODYWEIGHT) {
            viewModel.setPlace(FitnessWizard.Place.BODYWEIGHT)
        }

        if (ui.answers.place == FitnessWizard.Place.HOME) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.fitness_wizard_equipment),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(Spacing.xxs))
            FitnessWizard.HomeEquipment.entries.forEach { eq ->
                val checked = ui.answers.homeEquipment.contains(eq)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleEquipment(eq) }
                        .padding(vertical = Spacing.xxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionDot(checked)
                    Spacer(Modifier.width(Spacing.xs))
                    Text(equipmentLabel(eq), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/**
 * 身体数据与单次时长。
 *
 * 这一步决定**起始重量**：性别、年龄、俯卧撑水平各有一个乘子（见
 * [FitnessPlans.estimateWeight]）。不填也能用默认值，但填了估算会明显更准 ——
 * 女性 ×0.54 与男性差一倍，这不是小修正。
 */
@Composable
private fun StatsOptions(ui: WizardUiState, viewModel: FitnessWizardViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(R.string.fitness_wizard_gender), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            // 并排两列：必须给 weight(1f)，不能沿用默认的 fillMaxWidth ——
            // 否则第一个会占满整行，把 Female 和下面两块（俯卧撑/时长）挤出屏幕。
            ExpRow(
                stringResource(R.string.fitness_wizard_male),
                R.string.fitness_wizard_male_desc,
                ui.answers.gender == FitnessPlans.Gender.MALE,
                Modifier.weight(1f)
            ) { viewModel.setGender(FitnessPlans.Gender.MALE) }
            ExpRow(
                stringResource(R.string.fitness_wizard_female),
                R.string.fitness_wizard_female_desc,
                ui.answers.gender == FitnessPlans.Gender.FEMALE,
                Modifier.weight(1f)
            ) { viewModel.setGender(FitnessPlans.Gender.FEMALE) }
        }

        Spacer(Modifier.height(Spacing.xs))
        Text(stringResource(R.string.fitness_wizard_q_pushup), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        // 用 for 而不是 forEach：内部要调 @Composable（pushUpLabel），
        // 而 forEach 的 lambda 不是 @Composable 上下文。
        for (lv in FitnessPlans.PushUpLevel.entries) {
            ExpRow(pushUpLabel(lv), pushUpDesc(lv),
                ui.answers.pushUpLevel == lv) { viewModel.setPushUpLevel(lv) }
        }

        Spacer(Modifier.height(Spacing.xs))
        Text(stringResource(R.string.fitness_wizard_duration), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            // 同上：并排三列，weight 直接给卡片，不再套一层 Box。
            for (d in FitnessWizard.Duration.entries) {
                ExpRow(
                    durationLabel(d),
                    durationDesc(d),
                    ui.answers.duration == d,
                    Modifier.weight(1f)
                ) { viewModel.setDuration(d) }
            }
        }
    }
}

@Composable
private fun pushUpLabel(lv: FitnessPlans.PushUpLevel): String = when (lv) {
    FitnessPlans.PushUpLevel.L0_5 -> stringResource(R.string.fitness_wizard_pushup_0_5)
    FitnessPlans.PushUpLevel.L6_15 -> stringResource(R.string.fitness_wizard_pushup_6_15)
    FitnessPlans.PushUpLevel.L16_30 -> stringResource(R.string.fitness_wizard_pushup_16_30)
    FitnessPlans.PushUpLevel.L30_PLUS -> stringResource(R.string.fitness_wizard_pushup_30p)
}

private fun pushUpDesc(lv: FitnessPlans.PushUpLevel): Int = when (lv) {
    FitnessPlans.PushUpLevel.L0_5 -> R.string.fitness_wizard_pushup_0_5_desc
    FitnessPlans.PushUpLevel.L6_15 -> R.string.fitness_wizard_pushup_6_15_desc
    FitnessPlans.PushUpLevel.L16_30 -> R.string.fitness_wizard_pushup_16_30_desc
    FitnessPlans.PushUpLevel.L30_PLUS -> R.string.fitness_wizard_pushup_30p_desc
}

@Composable
private fun durationLabel(d: FitnessWizard.Duration): String = when (d) {
    FitnessWizard.Duration.SHORT -> stringResource(R.string.fitness_wizard_dur_short)
    FitnessWizard.Duration.STANDARD -> stringResource(R.string.fitness_wizard_dur_std)
    FitnessWizard.Duration.LONG -> stringResource(R.string.fitness_wizard_dur_long)
}

private fun durationDesc(d: FitnessWizard.Duration): Int = when (d) {
    FitnessWizard.Duration.SHORT -> R.string.fitness_wizard_dur_short_desc
    FitnessWizard.Duration.STANDARD -> R.string.fitness_wizard_dur_std_desc
    FitnessWizard.Duration.LONG -> R.string.fitness_wizard_dur_long_desc
}

@Composable
private fun equipmentLabel(eq: FitnessWizard.HomeEquipment): String = when (eq) {
    FitnessWizard.HomeEquipment.DUMBBELL -> stringResource(R.string.fitness_wizard_eq_dumbbell)
    FitnessWizard.HomeEquipment.BARBELL -> stringResource(R.string.fitness_wizard_eq_barbell)
    FitnessWizard.HomeEquipment.BENCH -> stringResource(R.string.fitness_wizard_eq_bench)
    FitnessWizard.HomeEquipment.PULLUP_BAR -> stringResource(R.string.fitness_wizard_eq_pullup)
    FitnessWizard.HomeEquipment.BAND -> stringResource(R.string.fitness_wizard_eq_band)
}

@Composable
private fun PreviewHeader(ui: WizardUiState) {
    Column {
        Text(
            stringResource(R.string.fitness_wizard_preview_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            stringResource(R.string.fitness_wizard_preview_hint, ui.preview.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PreviewDayCard(day: FitnessWizard.PlannedDay) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(FitnessSize.dayCell)
                    .clip(CircleShape)
                    .background(ModuleFitness.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(weekdayLabel(day.weekday), fontSize = TypeScale.chip, color = ModuleFitness)
            }
            Spacer(Modifier.width(Spacing.xs))
            Column(Modifier.weight(1f)) {
                Text(
                    day.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    day.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun weekdayLabel(isoWeekday: Int): String =
    listOf("一", "二", "三", "四", "五", "六", "日").getOrElse(isoWeekday - 1) { "?" }

/**
 * 进度条 + 步数 + 跳过（原版 top-meta 的三件套）。
 *
 * 「跳过」只对**非必答**的步骤出现：必答项跳过会让算法缺少输入，
 * 生成的计划是错的 —— 那种"跳过"比不让跳更糟（见 WizardUiState.canSkip）。
 */
@Composable
private fun WizardProgressHeader(ui: WizardUiState, onSkip: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xxs)
    ) {
        LinearProgressIndicator(
            progress = { (ui.step + 1) / STEP_COUNT },
            modifier = Modifier.weight(1f).height(FitnessSize.progress),
            color = ModuleFitness,
            trackColor = ModuleFitness.copy(alpha = 0.15f)
        )
        // 间距收到 8dp：12dp 时右端圆点与 "1 / 6" 之间空了一大块，
        // 看上去进度条和计数是两件不相干的东西。
        Spacer(Modifier.width(Spacing.xs))
        Text(
            (ui.step + 1).toString() + " / " + STEP_COUNT.toInt(),
            style = FitnessNumerals.metric,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (ui.canSkip) {
            Spacer(Modifier.width(Spacing.xs))
            Text(
                stringResource(R.string.fitness_wizard_skip),
                style = MaterialTheme.typography.labelMedium,
                color = ModuleFitness,
                modifier = Modifier.clickable(onClick = onSkip)
            )
        }
    }
}

/** 向导总步数。改步骤时只改这里。 */
private const val STEP_COUNT = 6f
@Composable
private fun WizardBottomBar(
    ui: WizardUiState,
    onNext: () -> Unit,
    onGenerate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        if (!ui.isPreview) {
            Button(
                onClick = onNext,
                modifier = Modifier.weight(1f).height(FitnessSize.primaryButton),
                colors = ButtonDefaults.buttonColors(containerColor = ModuleFitness)
            ) {
                Text(stringResource(R.string.fitness_wizard_next))
            }
        } else {
            Button(
                onClick = onGenerate,
                enabled = !ui.saving,
                modifier = Modifier.weight(1f).height(FitnessSize.primaryButton),
                colors = ButtonDefaults.buttonColors(containerColor = ModuleFitness)
            ) {
                Text(
                    stringResource(
                        if (ui.saving) R.string.fitness_wizard_saving else R.string.fitness_wizard_generate
                    )
                )
            }
        }
    }
}
