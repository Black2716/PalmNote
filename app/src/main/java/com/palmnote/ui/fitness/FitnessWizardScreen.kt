package com.palmnote.ui.fitness

import com.palmnote.ui.components.AppDialog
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.DisposableEffect
import com.palmnote.app.R
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.domain.util.FitnessWizard
import com.palmnote.ui.components.SecondaryTopAppBar
import androidx.compose.foundation.layout.widthIn
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/** 数字 chip 的最小宽度，保证窄屏上仍有点击面积。 */
private val CHIP_MIN_WIDTH = 36.dp

/**
 * 计划向导只收集计划偏好：天数、目标、场地/器材和单次时长，然后展示预览。
 * 性别、训练经验、俯卧撑水平等个人档案信息由「身体资料」统一维护，不在这里重复询问。
 *
 * 关键：**预览不等于落库**。答完题先给一张"你的下周计划"，
 * 确认后才真的写入 4 份模板 —— 生成是不可撤销的副作用，不该在答题途中发生。
 */
@Composable
fun FitnessWizardScreen(
    onCancel: () -> Unit,
    onGenerated: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: FitnessWizardViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshProfile()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = stringResource(R.string.fitness_wizard_title),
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
            WizardProgressHeader(ui = ui)
            LazyColumn(
                contentPadding = PaddingValues(
                    start = Spacing.md, end = Spacing.md,
                    top = Spacing.md, bottom = Spacing.xl
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                item {
                    WizardStepContent(
                        step = ui.step,
                        ui = ui,
                        viewModel = viewModel,
                        onOpenProfile = onOpenProfile
                    )
                }
            }
        }
    }
    WizardGenerationFailureDialog(ui.generationFailed, viewModel::consumeGenerationFailure)

}


@Composable
internal fun WizardStepContent(
    step: Int,
    ui: WizardUiState,
    viewModel: FitnessWizardViewModel,
    onOpenProfile: () -> Unit = {}
) {
    when (step) {
        0 -> QuestionBlock(stringResource(R.string.fitness_wizard_q_days)) { DaysOptions(ui, viewModel) }
        1 -> QuestionBlock(stringResource(R.string.fitness_wizard_q_goal)) { GoalOptions(ui, viewModel) }
        2 -> QuestionBlock(stringResource(R.string.fitness_wizard_q_place)) { PlaceOptions(ui, viewModel) }
        3 -> QuestionBlock(stringResource(R.string.fitness_wizard_duration)) { DurationOptions(ui, viewModel) }
        else -> {
            PreviewHeader(ui)
            ProfileSummaryCard(ui.profile, onOpenProfile)
            ui.preview.forEach { day -> PreviewDayCard(day) }
        }
    }
}

@Composable
private fun WizardGenerationFailureDialog(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_wizard_title)) },
        text = { Text(stringResource(R.string.fitness_wizard_generation_failed)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.fitness_ok), color = ModuleFitness)
            }
        }
    )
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
            .clip(RoundedCornerShape(FitnessRadius.control))
            .background(
                if (selected) ModuleFitness else MaterialTheme.colorScheme.surface
            )
            // 1dp 描边是全模块既定的分隔语言（同 FitnessScreen 的训练卡、
            // FitnessRestBar 的休息条、组行的完成圈），不是随手取的近似值。
            .border(
                1.dp,
                if (selected) ModuleFitness else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(FitnessRadius.control)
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

/** 单次时长是计划偏好，不再与个人档案字段混排。 */
@Composable
private fun DurationOptions(ui: WizardUiState, viewModel: FitnessWizardViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // 以最高卡片的内容高度作为整行高度，所有选项填满同一高度；
        // 文案换行或本地化变长时仍会整体增高，不会互相错落或裁切。
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            for (duration in FitnessWizard.Duration.entries) {
                FitnessWizardDurationCard(
                    title = durationLabel(duration),
                    description = stringResource(durationDesc(duration)),
                    selected = ui.answers.duration == duration,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) { viewModel.setDuration(duration) }
            }
        }
    }
}

@Composable
internal fun FitnessWizardDurationCard(
    title: String,
    description: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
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
                    description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SelectionDot(selected)
        }
    }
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
private fun ProfileSummaryCard(profile: FitnessPlans.Profile, onEdit: () -> Unit) {
    val gender = when (profile.gender) {
        FitnessPlans.Gender.MALE -> stringResource(R.string.fitness_wizard_male)
        FitnessPlans.Gender.FEMALE -> stringResource(R.string.fitness_wizard_female)
    }
    val experience = when (profile.experience) {
        FitnessPlans.Experience.BEGINNER -> stringResource(R.string.fitness_wizard_exp_beginner)
        FitnessPlans.Experience.INTERMEDIATE -> stringResource(R.string.fitness_wizard_exp_inter)
        FitnessPlans.Experience.ADVANCED -> stringResource(R.string.fitness_wizard_exp_adv)
    }
    val pushUps = when (profile.pushUpLevel) {
        FitnessPlans.PushUpLevel.L0_5 -> stringResource(R.string.fitness_wizard_pushup_0_5)
        FitnessPlans.PushUpLevel.L6_15 -> stringResource(R.string.fitness_wizard_pushup_6_15)
        FitnessPlans.PushUpLevel.L16_30 -> stringResource(R.string.fitness_wizard_pushup_16_30)
        FitnessPlans.PushUpLevel.L30_PLUS -> stringResource(R.string.fitness_wizard_pushup_30p)
    }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.fitness_mine_profile),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.fitness_wizard_edit_profile))
                }
            }
            Text(
                stringResource(
                    R.string.fitness_wizard_profile_summary,
                    gender,
                    profile.age,
                    experience,
                    pushUps,
                    profile.bodyWeightKg.toString().trimEnd('0').trimEnd('.')
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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

@Composable
private fun weekdayLabel(isoWeekday: Int): String = when (isoWeekday) {
    1 -> stringResource(R.string.fitness_weekday_mon)
    2 -> stringResource(R.string.fitness_weekday_tue)
    3 -> stringResource(R.string.fitness_weekday_wed)
    4 -> stringResource(R.string.fitness_weekday_thu)
    5 -> stringResource(R.string.fitness_weekday_fri)
    6 -> stringResource(R.string.fitness_weekday_sat)
    7 -> stringResource(R.string.fitness_weekday_sun)
    else -> "?"
}

/**
 * 进度条与步数。身体资料由健身画像统一维护，向导只保存计划偏好。
 */
@Composable
internal fun WizardProgressHeader(ui: WizardUiState) {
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
        Spacer(Modifier.width(Spacing.xs))
        Text(
            (ui.step + 1).toString() + " / " + STEP_COUNT.toInt(),
            style = FitnessNumerals.metric,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 向导总步数。改步骤时只改这里。 */
private const val STEP_COUNT = (WizardUiState.LAST_STEP + 1).toFloat()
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
                enabled = ui.canNext,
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
