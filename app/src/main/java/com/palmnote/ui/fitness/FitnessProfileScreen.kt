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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import com.palmnote.ui.components.AppDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.domain.util.FitnessPlans
import com.palmnote.ui.components.SectionHeader
import com.palmnote.ui.components.SecondaryTopAppBar
import androidx.compose.foundation.shape.RoundedCornerShape
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.fitnessTint
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale

/**
 * 健身画像设置 —— 与原版 `pages/profile` 同职责。
 *
 * 这一页存在的理由：性别、年龄、俯卧撑水平都是**变化很慢**的信息，
 * 但它们显著影响起始重量估算（女性 ×0.54、50 岁 ×0.85）。
 * 塞进向导是错的：向导每次建计划都会走一遍，而这些东西半年才变一次。
 *
 * 页面底部实时显示「按当前设置，卧推起步约 X kg」——
 * 让抽象的乘子变成看得见的结果，用户才知道该不该改。
 */
@Composable
fun FitnessProfileScreen(
    onBack: () -> Unit,
    viewModel: FitnessProfileViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = stringResource(R.string.fitness_mine_profile),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.md, end = Spacing.md,
                top = Spacing.xs, bottom = Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            item { ProfileEstimateCard(ui) }
            profileSections(ui, viewModel)
        }
    }
}

/**
 * 三组单选区 + 体重口径。
 *
 * 抽成 LazyListScope 扩展是为了守住 detekt 的函数长度阈值（60）：
 * 每块都要包 item{} + ModuleCard + 循环，堆在外壳里必然超。
 */
private fun androidx.compose.foundation.lazy.LazyListScope.profileSections(
    ui: FitnessProfileUiState,
    viewModel: FitnessProfileViewModel
) {
    item { SectionLabel(stringResource(R.string.fitness_profile_basics), Icons.Outlined.Person) }
    item {
        ModuleCard(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                for (g in FitnessPlans.Gender.entries) {
                    Box(Modifier.weight(1f)) {
                        OptionRow(
                            title = stringResource(
                                if (g == FitnessPlans.Gender.MALE) R.string.fitness_wizard_male
                                else R.string.fitness_wizard_female
                            ),
                            selected = ui.gender == g
                        ) { viewModel.setGender(g) }
                    }
                }
            }
        }
    }
    item { SectionLabel(stringResource(R.string.fitness_profile_pushup), Icons.Outlined.FitnessCenter) }
    item {
        ModuleCard(modifier = Modifier.fillMaxWidth()) {
            for (lv in FitnessPlans.PushUpLevel.entries) {
                ProfileOption(
                    title = pushUpTitle(lv),
                    subtitle = stringResource(pushUpSub(lv)),
                    selected = ui.pushUpLevel == lv
                ) { viewModel.setPushUpLevel(lv) }
            }
        }
    }
    item { SectionLabel(stringResource(R.string.fitness_profile_experience), Icons.Outlined.Bolt) }
    item {
        ModuleCard(modifier = Modifier.fillMaxWidth()) {
            for (e in FitnessPlans.Experience.entries) {
                ProfileOption(
                    title = expTitle(e),
                    subtitle = stringResource(expSub(e)),
                    selected = ui.experience == e
                ) { viewModel.setExperience(e) }
            }
        }
    }
    // 区块标题不能也叫「年龄」—— 下方行标签已经是「年龄 + 值」，
    // 两个同名标签连着出现会让人以为渲染重复了（真机 QA 报告 M-5）。
    // 原版 pages/profile 把年龄归在这个组里，组名是「基础」。
    item { SectionLabel(stringResource(R.string.fitness_profile_body_stats), Icons.Outlined.Person) }
    item { AgeRow(age = ui.age, onChange = viewModel::setAge) }
    item { SectionLabel(stringResource(R.string.fitness_profile_weight), Icons.Outlined.Scale) }
    item { WeightSummary(ui) }
}

/**
 * 年龄行。
 *
 * 原版 pages/profile 的四个可编辑行之一是年龄（data-k="age" bindtap="openEdit"），
 * 显示「N 岁」或「未填」；范围 min:10 / max:95（EDIT_FIELDS.age）。
 *
 * 我们此前完全没有这一行，setAge 全仓 0 调用 —— 而年龄会让起始重量估算差 15%
 * （ageFactor：<40 走 1.0，>=40 走 0.93，>=50 走 0.85），用户却没法设置它。
 */
@Composable
private fun AgeRow(age: Int, onChange: (Int) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { editing = true }
                // 与 SettingRow 同口径：最小 56dp，水平 16dp。
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                stringResource(R.string.fitness_profile_age),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                age.toString() + " " + stringResource(R.string.fitness_profile_age_unit),
                style = MaterialTheme.typography.bodyMedium,
                // 原版 index.wxss 用两级墨色区分填写状态：
                //   .row-val     { color: var(--ink-3) }  ← 未填：视觉后退
                //   .row-val.set { color: var(--ink)   }  ← 已填：与标题同级
                // 映射：未填 onSurfaceVariant / 已填 onSurface。
                color = if (age > 0) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
            // 原版每行末尾都有 <view class="chev i i-chevron-right" />，
            // app.wxss .chev{width:28rpx;height:28rpx} = 14dp。
            // 缺了它，用户不知道这一行能点。
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(CHEVRON_SIZE)
            )
        }
    }
    if (editing) {
        AgeDialog(
            current = age,
            onDismiss = { editing = false },
            onConfirm = { theme -> onChange(theme); editing = false }
        )
    }
}

@Composable
private fun AgeDialog(current: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by remember { mutableStateOf(current.toString()) }
    val age = text.toIntOrNull()
    val isValidAge = age != null && age in AGE_MIN..AGE_MAX
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_profile_age)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { t -> text = t.filter { it.isDigit() }.take(3) },
                singleLine = true,
                supportingText = {
                    Text(stringResource(R.string.fitness_profile_age_range_hint))
                },
                isError = !isValidAge,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                )
            )
        },
        confirmButton = {
            TextButton(
                enabled = isValidAge,
                onClick = { age?.let(onConfirm) }
            ) {
                Text(stringResource(R.string.fitness_save), color = ModuleFitness)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    )
}

/** 原版 EDIT_FIELDS.age = { min: 10, max: 95 }。 */
private const val AGE_MIN = 10
private const val AGE_MAX = 95

/** 行尾 chevron 尺寸。原版 app.wxss `.chev{width:28rpx;height:28rpx}` = 14dp。 */
private val CHEVRON_SIZE = 14.dp

/** 顶部反馈：当前设置算出来的卧推起始重量。 */
@Composable
private fun ProfileEstimateCard(ui: FitnessProfileUiState) {
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        tint = ModuleFitness.copy(alpha = 0.10f),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Text(
            stringResource(R.string.fitness_profile_estimate_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                formatWeight(ui.sampleBenchKg),
                fontSize = TypeScale.displayM,
                fontWeight = FontWeight.Bold,
                color = ModuleFitness
            )
            Text(
                " kg",
                fontSize = TypeScale.heroUnit,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            stringResource(R.string.fitness_profile_estimate_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 区块标题。用全 App 统一的 [SectionHeader]，
 * 与设置页/生活模块的区块标题同一形态（图标 + 标题 + 间距）。
 */
@Composable
private fun SectionLabel(text: String, icon: ImageVector) {
    SectionHeader(title = text, icon = icon)
}

/** 单选行：左侧标题 + 右侧圆形选中标记。 */
@Composable
private fun ProfileOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            // 读屏：原版 index.wxml 全文无 aria-/role（grep 0 命中）。
            // 这里补 Role.RadioButton + selected，让 TalkBack 播报「已选中」。
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            // 与 SettingRow 同口径：最小 56dp，水平 16dp，保持设置页的行读感。
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            Modifier
                // 选中标记统一为 action 尺寸（20dp），与顶栏图标同一档
                .size(FitnessIcon.action)
                .clip(CircleShape)
                .background(if (selected) ModuleFitness else MaterialTheme.colorScheme.surfaceVariant)
        )
    }
}

@Composable
private fun OptionRow(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FitnessRadius.control))
            // 原版 .opt.on { background: var(--primary); color: var(--on-primary); font-weight: 600 }
            // 实心主色 + 反白。之前用 12% 淡底 + 彩色文字，二选一辨识度不足。
            .background(if (selected) fitnessTint() else MaterialTheme.colorScheme.surface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.xs),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            // 反白：填充是 fitnessTint()，文字必须取 onPrimary 才能形成对比。
            // 改前写的是 ModuleFitness —— 与填充同色系，浅色主题下几乎读不出字。
            color = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 体重口径说明：记录值优先，可手动覆盖。 */
@Composable
private fun WeightSummary(ui: FitnessProfileUiState) {
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = Spacing.sm)
    ) {
        Text(
            stringResource(R.string.fitness_profile_effective_weight, formatWeight(ui.effectiveWeightKg)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            if (ui.latestWeightKg != null) {
                stringResource(R.string.fitness_profile_weight_from_record, formatWeight(ui.latestWeightKg))
            } else {
                stringResource(R.string.fitness_profile_weight_no_record)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun pushUpTitle(lv: FitnessPlans.PushUpLevel): String = when (lv) {
    FitnessPlans.PushUpLevel.L0_5 -> stringResource(R.string.fitness_wizard_pushup_0_5)
    FitnessPlans.PushUpLevel.L6_15 -> stringResource(R.string.fitness_wizard_pushup_6_15)
    FitnessPlans.PushUpLevel.L16_30 -> stringResource(R.string.fitness_wizard_pushup_16_30)
    FitnessPlans.PushUpLevel.L30_PLUS -> stringResource(R.string.fitness_wizard_pushup_30p)
}

private fun pushUpSub(lv: FitnessPlans.PushUpLevel): Int = when (lv) {
    FitnessPlans.PushUpLevel.L0_5 -> R.string.fitness_wizard_pushup_0_5_desc
    FitnessPlans.PushUpLevel.L6_15 -> R.string.fitness_wizard_pushup_6_15_desc
    FitnessPlans.PushUpLevel.L16_30 -> R.string.fitness_wizard_pushup_16_30_desc
    FitnessPlans.PushUpLevel.L30_PLUS -> R.string.fitness_wizard_pushup_30p_desc
}

@Composable
private fun expTitle(e: FitnessPlans.Experience): String = when (e) {
    FitnessPlans.Experience.BEGINNER -> stringResource(R.string.fitness_wizard_exp_beginner)
    FitnessPlans.Experience.INTERMEDIATE -> stringResource(R.string.fitness_wizard_exp_inter)
    FitnessPlans.Experience.ADVANCED -> stringResource(R.string.fitness_wizard_exp_adv)
}

private fun expSub(e: FitnessPlans.Experience): Int = when (e) {
    FitnessPlans.Experience.BEGINNER -> R.string.fitness_wizard_exp_beginner_desc
    FitnessPlans.Experience.INTERMEDIATE -> R.string.fitness_wizard_exp_inter_desc
    FitnessPlans.Experience.ADVANCED -> R.string.fitness_wizard_exp_adv_desc
}
