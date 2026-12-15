package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import com.palmnote.ui.components.AppDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.palmnote.app.R
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.ErrorLight
import com.palmnote.ui.fitness.components.FitnessSparkline
import androidx.compose.material.icons.outlined.Delete
import com.palmnote.ui.components.CapsuleSwitch
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.StatusHeld
import com.palmnote.ui.theme.TypeScale
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.util.Locale

/**
 * 体重 / 身体数据页。
 *
 * 三块内容，顺序按"看→记→理解"排：
 * 1. 趋势卡：当前体重 + 累计变化 + 一条折线（**自绘**，不引图表库 ——
 *    为一条 20 个点的折线引一个 200KB 的依赖不划算，而 Canvas 画折线只要二十行）；
 * 2. 逐条记录：日期 + 体重 + 相对上一条的变化；
 * 3. 起始重量依据：说明当前用的体重基准与经验档位，并允许切换经验。
 *
 * 第 3 块是这次做体重功能的目的所在 —— 让人看见"记录会影响建议"，
 * 否则体重数据就只是一条躺着的记录。
 */
@Composable
fun FitnessWeightScreen(
    onBack: () -> Unit,
    viewModel: FitnessWeightViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val deleteFailedMessage = stringResource(R.string.fitness_weight_delete_failed)
    val deleteRetryLabel = stringResource(R.string.fitness_weight_delete_retry)

    LaunchedEffect(ui.deleteFailedId) {
        val failedId = ui.deleteFailedId ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = deleteFailedMessage,
            actionLabel = deleteRetryLabel,
            withDismissAction = true
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.delete(failedId)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SecondaryTopAppBar(
                title = stringResource(R.string.fitness_weight_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
                    }
                },
                actions = {
                    TextButton(onClick = { adding = true }) {
                        Text(stringResource(R.string.fitness_weight_add), color = ModuleFitness)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        WeightContent(
            ui = ui,
            modifier = Modifier.fillMaxSize().padding(padding),
            onAdd = { adding = true },
            onDelete = viewModel::delete,
            onExperiencedChange = viewModel::setExperienced,
            onTargetChange = viewModel::setTargetWeight
        )
    }

    if (adding) {
        WeightDialog(
            // 预填当前体重：原版 pages/weight/index.js:105
            // `form: { date: today, weightKg: this.data.overview.current || '' }`
            // —— 没记录时是空串，有记录时预填最新值。
            initialKg = ui.trend.latestKg,
            saving = ui.saving,
            saveFailed = ui.saveFailed,
            onDismiss = { adding = false },
            onConfirm = { kg, note, date ->
                // 用既有的 recordAt(date, ...) —— 它的签名正好匹配，
                // 不需要另写一个；此前它全仓 0 处调用，是死接口。
                viewModel.recordAt(date, kg, note) { adding = false }
            }
        )
    }
}

@Composable
private fun WeightContent(
    ui: WeightUiState,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
    onDelete: (Long) -> Unit,
    onExperiencedChange: (Boolean) -> Unit,
    onTargetChange: (Float?, () -> Unit) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Spacing.md, end = Spacing.md,
            top = Spacing.xs, bottom = Spacing.xl
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item { TrendCard(ui, onAdd = onAdd) }
        item { TargetCard(ui, onTargetChange = onTargetChange) }
        item { ProfileBasisCard(ui, onExperiencedChange = onExperiencedChange) }

        if (ui.hasData) {
            item {
                Text(
                    stringResource(R.string.fitness_weight_count) + " · " + ui.trend.count,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs)
                )
            }
            items(ui.rows, key = { "w_${it.record.id}" }) { row ->
                WeightRowCard(row = row, onDelete = { onDelete(row.record.id) })
            }
        }
    }
}

/** 无记录时的引导。抽出来是为了守住 TrendCard 的函数长度阈值。 */
@Composable
private fun WeightEmptyHint(onAdd: () -> Unit) {
    Text(
        stringResource(R.string.fitness_weight_empty),
        style = MaterialTheme.typography.bodyMedium
    )
    Text(
        stringResource(R.string.fitness_weight_empty_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(Spacing.xs))
    // 0.dp 是有意的：这个 TextButton 只是把文字排进卡片行，不需要 Material 默认的 8dp 内边距。
        TextButton(onClick = onAdd, contentPadding = PaddingValues(0.dp)) {
        Icon(Icons.Filled.Add, null, Modifier.size(FitnessIcon.inline))
        Spacer(Modifier.width(Spacing.xxs))
        Text(
            stringResource(R.string.fitness_weight_add),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/** 趋势卡：当前值 + 累计变化 + 折线。没有数据时是一张可点的空态。 */
@Composable
private fun TrendCard(ui: WeightUiState, onAdd: () -> Unit) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        if (!ui.hasData) {
            WeightEmptyHint(onAdd = onAdd)
            return@ModuleCard
        }

        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.fitness_weight_latest),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        formatWeight(ui.trend.latestKg ?: 0f),
                        fontSize = TypeScale.displayM,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        " kg",
                        fontSize = TypeScale.heroUnit,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ui.trend.totalDeltaKg?.let { delta ->
                DeltaBadge(delta = delta, style = MaterialTheme.typography.labelLarge)
            }
        }

        // 原版 index.wxml:19-20 是 if/else 两分支：
        //   <canvas wx:if="{{overview.points.length >= 2}}" ... />
        //   <view wx:else class="chart-none">记满两次就会显示趋势线</view>
        // 我们只有 if 没有 else，恰好一条记录时卡片下方是纯空白，
        // 用户不知道还差什么 —— 补上 else 分支，文案照原版。
        if (ui.trend.count >= 2) {
            Spacer(Modifier.height(Spacing.sm))
            // 统一折线：与动作历史卡同一实现，纵向余量与末点大小都一致
            FitnessSparkline(
                values = ui.rows.map { it.record.weightKg }.reversed(),
                // 原版 .chart height 360rpx = 180dp。72dp 时一个月体重曲线被压成一段
                // 缓坡，看不出任何形状；原版的纵向空间是刻意给趋势留的。
                modifier = Modifier.fillMaxWidth().height(FitnessSize.sparklineChart),
                color = ModuleFitness
            )
            Text(
                stringResource(R.string.fitness_weight_span, ui.trend.spanDays.toInt()),
                fontSize = TypeScale.footer,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // 原版 `.chart-none { height: 240rpx }`（index.wxss:36-42）= 120dp，
            // 整块居中；我们只给文字，高度让卡片内容决定 ——
            // 这里刻意不照搬 120dp：原版那块高度是为了撑满一行 canvas 的占位，
            // 我们没有 canvas，撑 120dp 会留下一大块空白。
            Text(
                stringResource(R.string.fitness_weight_chart_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 涨跌徽标：涨用浅红（体重上升多数人不想看到），跌用绿。 */
@Composable
private fun DeltaBadge(delta: Float, style: androidx.compose.ui.text.TextStyle) {
    val up = delta > 0f
    val color = if (up) ErrorLight else StatusHeld
    val text = if (up) {
        stringResource(R.string.fitness_weight_delta_up, formatWeight(kotlin.math.abs(delta)))
    } else {
        stringResource(R.string.fitness_weight_delta_down, formatWeight(kotlin.math.abs(delta)))
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(FitnessRadius.small))
            .background(color.copy(alpha = 0.12f))
            // 纵向 3dp 是胶囊的视觉收边（比 Spacing.xxs 的 4dp 紧 1dp，让单行数字居中而不显空）
            .padding(horizontal = Spacing.xs, vertical = 3.dp)
    ) {
        Text(text, style = style, color = color, fontWeight = FontWeight.Bold)
    }
}

/**
 * 目标体重卡。
 *
 * 显示进度而不只是两个数字：单看「目标 65 / 现在 68」要自己减法，
 * 而「还差 3 kg」才是用户真正想知道的那句话。
 */
@Composable
private fun TargetCard(ui: WeightUiState, onTargetChange: (Float?, () -> Unit) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.fitness_weight_target_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    targetHint(ui),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { editing = true }) {
                Text(
                    stringResource(
                        if (ui.targetKg == null) R.string.fitness_weight_target_set
                        else R.string.fitness_weight_target_edit
                    ),
                    color = ModuleFitness
                )
            }
        }
    }
    if (editing) {
        TargetDialog(
            current = ui.targetKg,
            saving = ui.targetSaving,
            saveFailed = ui.targetSaveFailed,
            onDismiss = { editing = false },
            onConfirm = { kg -> onTargetChange(kg) { editing = false } }
        )
    }
}

@Composable
private fun targetHint(ui: WeightUiState): String {
    val target = ui.targetKg ?: return stringResource(R.string.fitness_weight_target_unset)
    val gap = ui.toTargetKg ?: return stringResource(R.string.fitness_weight_target_value, formatWeight(target))
    return if (gap > 0f) {
        stringResource(R.string.fitness_weight_target_to_go, formatWeight(gap))
    } else {
        stringResource(R.string.fitness_weight_target_reached)
    }
}

/** 目标体重输入。清空 = 取消目标。 */
@Composable
private fun TargetDialog(
    current: Float?,
    saving: Boolean,
    saveFailed: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Float?) -> Unit
) {
    var text by remember { mutableStateOf(current?.let { formatWeight(it) } ?: "") }
    val inputLocale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val validInput = isValidTargetWeightInput(text, inputLocale)
    AppDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.fitness_weight_target_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.fitness_weight_target_label)) },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                )
            )
            if (saveFailed) {
                Text(
                    text = stringResource(R.string.fitness_weight_save_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // 只有明确清空才取消目标；格式错误或非正数不能误删已有目标。
                val value = parseWeightInput(text, inputLocale)
                if (!saving && text.isBlank()) onConfirm(null)
                else if (!saving && value != null && value > 0f) onConfirm(value)
            }, enabled = validInput && !saving) {
                Text(
                    stringResource(if (saving) R.string.fitness_weight_saving else R.string.fitness_save),
                    color = ModuleFitness
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.fitness_cancel))
            }
        }
    )
}

/** 统一接受用户 locale 的小数符号及常见的另一种小数符号；不接受分组或混合分隔符。 */
internal fun parseWeightInput(text: String, locale: Locale = Locale.getDefault()): Float? {
    val value = text.trim()
    if (value.isEmpty()) return null
    val normalized = normalizeWeightInput(value, DecimalFormatSymbols.getInstance(locale)) ?: return null
    return normalized.toFloatOrNull()?.takeIf { it.isFinite() }
}

private fun normalizeWeightInput(value: String, symbols: DecimalFormatSymbols): String? {
    val separator = value.firstOrNull { isDecimalSeparator(it, symbols) }
    if (!isValidWeightInput(value, separator, symbols)) return null

    return buildString {
        value.forEach { char ->
            when {
                char == separator -> append('.')
                Character.digit(char, 10) >= 0 -> append(Character.digit(char, 10))
                else -> append(char)
            }
        }
    }
}

private fun isValidWeightInput(
    value: String,
    separator: Char?,
    symbols: DecimalFormatSymbols
): Boolean = !hasMixedDecimalSeparators(value, symbols) &&
    !hasInvalidDecimalSeparator(value, separator) &&
    !hasUnsupportedWeightCharacter(value, symbols) &&
    !isAmbiguousGrouping(value, separator, symbols)

private fun hasMixedDecimalSeparators(value: String, symbols: DecimalFormatSymbols): Boolean =
    value.filter { isDecimalSeparator(it, symbols) }.toSet().size > 1

private fun isDecimalSeparator(char: Char, symbols: DecimalFormatSymbols): Boolean =
    char == '.' || char == ',' || char == symbols.decimalSeparator

private fun hasInvalidDecimalSeparator(value: String, separator: Char?): Boolean =
    separator != null && (value.count { it == separator } != 1 ||
        Character.digit(value.first(), 10) < 0 || Character.digit(value.last(), 10) < 0)

private fun hasUnsupportedWeightCharacter(value: String, symbols: DecimalFormatSymbols): Boolean =
    value.any {
        Character.digit(it, 10) < 0 && !isDecimalSeparator(it, symbols)
    }

private fun isAmbiguousGrouping(
    value: String,
    separator: Char?,
    symbols: DecimalFormatSymbols
): Boolean {
    if (separator == null || separator != symbols.groupingSeparator || separator == symbols.decimalSeparator) {
        return false
    }
    // 形如 1,234 / 1.234 与分组写法相同，无法可靠判断是小数还是千位分组，拒绝而不猜。
    val fractionDigits = value.substringAfter(separator).length
    val integerDigits = value.substringBefore(separator).length
    return fractionDigits == 3 && integerDigits in 1..3
}

/** 空值用于明确清除目标；非空输入必须是有限正数，避免格式错误被解释成清除。 */
internal fun isValidPositiveWeightInput(text: String, locale: Locale = Locale.getDefault()): Boolean =
    parseWeightInput(text, locale)?.let { it > 0f } == true

internal fun isValidRecordedWeightInput(text: String, locale: Locale = Locale.getDefault()): Boolean =
    parseWeightInput(text, locale)?.let(::isValidRecordedWeightKg) == true

internal fun isValidTargetWeightInput(text: String, locale: Locale = Locale.getDefault()): Boolean =
    text.isBlank() || isValidPositiveWeightInput(text, locale)

/** 起始重量依据：当前画像如何影响估算 + 经验开关。 */
@Composable
private fun ProfileBasisCard(ui: WeightUiState, onExperiencedChange: (Boolean) -> Unit) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.fitness_profile_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            stringResource(
                R.string.fitness_weight_basis,
                formatWeight(ui.profile.bodyWeightKg)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.fitness_weight_experienced),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            CapsuleSwitch(
                checked = ui.experienced,
                onCheckedChange = onExperiencedChange,
                checkedTrackColor = ModuleFitness
            )
        }
    }
}

/**
 * 一条体重记录：日期 + 数值 + 相对上一条的变化 + 删除。
 *
 * 删除走二次确认：原版 `pages/weight/index.js:134-143`
 * ```js
 * wx.showActionSheet({
 *   itemList: ['删除记录'],
 *   success: () => { storage.deleteWeightLog(id); this.refresh(); },
 * });
 * ```
 * 先弹一个只有「删除记录」一项的菜单，点它才真删。
 * 之前的实现是行尾一个 IconButton 一点就删 —— 那是**唯一会丢数据的路径**，
 * 误触即不可撤销（体重记录没有回收站）。
 *
 * **原文案说明**：原版只有一项标题文字，没有副说明；
 * 这里多了一句「%1$s · %2$s kg 将被删除，无法恢复」是本模块增补的 ——
 * 理由是删除不可撤销，用户需要看清删的是哪一天、哪个数值。
 */
@Composable
private fun WeightRowCard(row: WeightRow, onDelete: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    row.date.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        formatWeight(row.record.weightKg),
                        style = FitnessNumerals.display,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        " kg",
                        fontSize = TypeScale.heroUnit,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (row.record.note.isNotBlank()) {
                    Text(
                        row.record.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            row.deltaKg?.let { delta ->
                DeltaBadge(delta = delta, style = MaterialTheme.typography.labelMedium)
            }
            // 点图标只开确认框，不直接删。
            IconButton(onClick = { confirming = true }) {
                Icon(
                    Icons.Outlined.Delete,
                    stringResource(R.string.fitness_weight_delete),
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(FitnessIcon.action)
                )
            }
        }
    }
    if (confirming) {
        DeleteWeightDialog(
            row = row,
            onDismiss = { confirming = false },
            onConfirm = {
                confirming = false
                onDelete()
            }
        )
    }
}

/**
 * 删除体重的二次确认。
 *
 * 原版 `pages/weight/index.js:134-143` 用 `wx.showActionSheet({ itemList: ['删除记录'] })`：
 * 底部单项菜单，点那一项即删、点空白取消。Compose 无等价原生控件，
 * 用 AppDialog 承载同一语义：确认 = 那个唯一菜单项，取消 = 点空白。
 *
 * **标题下的说明句是本模块增补的**（原版没有）：体重记录没有回收站，
 * 删了不可恢复，用户需要看清自己在删哪一天、哪个数值。
 */
@Composable
private fun DeleteWeightDialog(row: WeightRow, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fitness_weight_delete_confirm_title)) },
        text = {
            Text(
                stringResource(
                    R.string.fitness_weight_delete_confirm_body,
                    row.date.toString(),
                    formatWeight(row.record.weightKg)
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.fitness_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.fitness_cancel))
            }
        }
    )
}

/**
 * 新增一条体重记录。
 *
 * 日期可改：原版 `pages/weight/index.wxml:64-72`
 * ```html
 * <picker slot="top" wx:if="{{sheet === 'log'}}" mode="date" value="{{form.date}}"
 *         end="{{todayStr}}" bindchange="onDate">
 * ```
 * `end="{{todayStr}}"` 是**上限**——只能补记过去，不能选未来（未来的体重没有意义）。
 * Compose 的 DatePicker 没有 end 参数，用 `selectableDates` 表达同一约束。
 *
 * 默认值：原版 `pages/weight/index.js:105`
 * `form: { date: today, weightKg: this.data.overview.current || '' }`
 * —— 日期默认今天，体重预填当前值（无记录时为空）。
 * 预填的意图是省一次输入：日常记体重多是「和上次差不多」。
 */
@Composable
private fun WeightDialog(
    /** 当前最新体重；null = 还没记过，输入框保持空。 */
    initialKg: Float?,
    saving: Boolean,
    saveFailed: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Float, String, LocalDate) -> Unit
) {
    var kg by remember { mutableStateOf(initialKg?.let { formatWeight(it) } ?: "") }
    val inputLocale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var pickDate by remember { mutableStateOf(false) }
    val validWeight = isValidRecordedWeightInput(kg, inputLocale)
    AppDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.fitness_weight_add)) },
        text = {
            WeightDialogFields(
                date = date,
                onPickDate = { pickDate = true },
                kg = kg,
                onKgChange = { kg = it },
                note = note,
                onNoteChange = { note = it }
            )
            if (saveFailed) {
                Text(
                    text = stringResource(R.string.fitness_weight_save_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    parseWeightInput(kg, inputLocale)?.let { value -> onConfirm(value, note, date) }
                },
                enabled = validWeight && !saving
            ) {
                Text(
                    stringResource(if (saving) R.string.fitness_weight_saving else R.string.fitness_save),
                    color = ModuleFitness
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.fitness_cancel))
            }
        }
    )
    if (pickDate) {
        WeightDatePicker(
            current = date,
            onPick = { picked -> date = picked; pickDate = false },
            onDismiss = { pickDate = false }
        )
    }
}


/**
 * 新增体重弹层里的三个输入项：日期行 / 体重 / 备注。
 *
 * 日期行照原版「标签 + 值 + 箭头」形态（`pages/weight/index.wxml:66-70`）。
 * 抽成独立函数是为守住 WeightDialog 的 LongMethod 阈值（60 行）。
 */
@Composable
@Suppress("LongParameterList")
private fun WeightDialogFields(
    date: LocalDate,
    onPickDate: () -> Unit,
    kg: String,
    onKgChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPickDate)
                .padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.fitness_weight_date),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                date.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        OutlinedTextField(
            value = kg,
            onValueChange = onKgChange,
            singleLine = true,
            label = { Text(stringResource(R.string.fitness_weight_value)) },
            supportingText = { Text(stringResource(R.string.fitness_weight_supported_range)) },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
            )
        )
        Spacer(Modifier.height(Spacing.xs))
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            singleLine = true,
            label = { Text(stringResource(R.string.fitness_weight_note_hint)) }
        )
    }
}
/**
 * 日期选择弹层。
 *
 * 原版 `pages/weight/index.wxml:64` `<picker mode="date" ... end="{{todayStr}}">`：
 * `end` 是**上限**，只能补记今天及以前。Compose 的 DatePicker 没有 end 参数，
 * 用 `SelectableDates` 表达同一约束（未来日期不可选）。
 *
 * 提取成独立函数是为守住 WeightDialog 的 LongMethod 阈值（60）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightDatePicker(
    current: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    // DatePicker 用的是 UTC 零点毫秒。用 epochDay 换算，避开本地时区偏移造成的差一天。
    val todayUtc = remember { LocalDate.now().toEpochDay() * MILLIS_PER_DAY }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current.toEpochDay() * MILLIS_PER_DAY,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtc
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    onPick(LocalDate.ofEpochDay(millis / MILLIS_PER_DAY))
                } ?: onDismiss()
            }) {
                Text(stringResource(R.string.fitness_ok), color = ModuleFitness)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fitness_cancel)) }
        }
    ) {
        // selectableDates 是状态参数（rememberDatePickerState），不是 DatePicker 的参数。
        // 上限今天、下限不限 —— 原版 picker 只给了 end，没有 start。
        DatePicker(state = state)
    }
}

/** 一天的毫秒数。DatePicker 的毫秒以 UTC 零点为基准，故用 epochDay × 此值换算。 */
private const val MILLIS_PER_DAY = 86_400_000L
