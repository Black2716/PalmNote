package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.hilt.navigation.compose.hiltViewModel
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.fitnessTint
import com.palmnote.app.R
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.Spacing

/**
 * 健身「我的」。
 *
 * 为什么要有这一页：首页顶栏原本并排放着统计 / 设置 / 体重三个图标，
 * 加上「开始空训练」的文字按钮，标题被挤成一行、视觉重心散在四个角。
 * 原版把这些都收进独立的「我的」入口，首页顶栏只留日历操作。
 *
 * 收进来的原则：**低频但有价值的入口放这里，高频操作留在首页**。
 * 体重、统计、设置、动作库都是"想起来才去一次"的，适合这一页。
 */
@Composable
fun FitnessMineScreen(
    onBack: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPrivacy: () -> Unit,
    // 不给默认值：这是必填的导航目标。
    // 设成 = {} 时编译照过，点进去却毫无反应 —— 真机上就是这样发现的。
    onOpenPlans: () -> Unit,
    viewModel: FitnessMineViewModel = hiltViewModel()
) {
    val exportSnackbarHostState = remember { SnackbarHostState() }
    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = stringResource(R.string.fitness_mine_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            stringResource(R.string.fitness_back)
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(exportSnackbarHostState) }
    ) { padding ->
        // 在 LazyColumn **外面**先算好分组：LazyListScope 的 lambda 不是 Composable 上下文，
        // 在里面调 @Composable 的 mineGroups 会编译失败（踩过一次）。
        val stats by viewModel.stats.collectAsStateWithLifecycle()
        val values by viewModel.rowValues.collectAsStateWithLifecycle()
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val sessions by viewModel.allSessions.collectAsStateWithLifecycle()
        val doExport = rememberExportAction(ctx, sessions, exportSnackbarHostState)
        val groups = mineGroups(
            values = values,
            onOpenWeight = onOpenWeight,
            onOpenProfile = onOpenProfile,
            onOpenLibrary = onOpenLibrary,
            onOpenPlans = onOpenPlans,
            onOpenPrivacy = onOpenPrivacy,
            onExport = doExport
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.md, end = Spacing.md,
                top = Spacing.xs, bottom = Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            // 训练天数看板是统计页唯一入口，避免下面再放一个重复的统计菜单项。
            item { StatsBoard(stats = stats, onClick = onOpenStats) }
            items(groups) { group ->
                MineCard(entries = group)
            }
        }
    }
}

/**
 * 入口分组：训练数据 / 内容 / 设置。保留身体资料的直接入口，避免用户只能从计划向导中找到它。
 *
 * 分片而不是一片长列表 —— 三者语义不同，用户扫视时按「我想干什么」定位，
 * 不用从头读到底。抽成函数是为了守住 detekt 的 LongMethod 阈值。
 */
@Composable
@Suppress("LongParameterList")
private fun mineGroups(
    values: MineRowValues,
    onOpenWeight: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onExport: () -> Unit
): List<List<MineEntry>> = listOf(
    // 数据类：带上最近体重和计划数量，不用点进去就知道现状。
    listOf(
        MineEntry(
            Icons.Outlined.MonitorWeight,
            stringResource(R.string.fitness_weight_title),
            onOpenWeight,
            value = values.latestWeightKg?.let { formatWeight(it) + " kg" }
                ?: stringResource(R.string.fitness_mine_no_record)
        ),
        MineEntry(
            Icons.Outlined.EventNote,
            stringResource(R.string.fitness_mine_plans),
            onOpenPlans,
            value = stringResource(R.string.fitness_mine_plan_count, values.templateCount)
        ),
        MineEntry(
            Icons.Outlined.Person,
            stringResource(R.string.fitness_mine_profile),
            onOpenProfile
        )
    ),
    // 内容类
    listOf(
        MineEntry(Icons.Outlined.ViewList, stringResource(R.string.fitness_library_title), onOpenLibrary)
    ),
    // 设置类
    listOf(
        MineEntry(Icons.Outlined.IosShare, stringResource(R.string.fitness_mine_export), onExport),
        MineEntry(Icons.Outlined.PrivacyTip, stringResource(R.string.fitness_mine_privacy), onOpenPrivacy)
    )
)



/**
 * 导出空数据用轻提示；异常提供可重试 Snackbar。重试不会修改或清理训练记录。
 */
@Composable
private fun rememberExportAction(
    context: android.content.Context,
    sessions: List<com.palmnote.domain.model.FitnessSessionSummary>,
    snackbarHostState: SnackbarHostState
): () -> Unit {
    val scope = rememberCoroutineScope()
    val emptyMessage = stringResource(R.string.fitness_mine_export_empty)
    val failureMessage = stringResource(R.string.fitness_mine_export_failed)
    val retryLabel = stringResource(R.string.fitness_mine_export_retry)
    var isExporting by remember { mutableStateOf(false) }

    return remember(context, sessions, snackbarHostState, scope, emptyMessage, failureMessage, retryLabel) {
        {
            if (!isExporting) {
                isExporting = true
                when (exportTrainingCsv(context, sessions)) {
                    FitnessCsvExportResult.EMPTY -> {
                        android.widget.Toast.makeText(
                            context,
                            emptyMessage,
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        isExporting = false
                    }
                    FitnessCsvExportResult.SUCCESS -> isExporting = false
                    FitnessCsvExportResult.FAILURE -> scope.launch {
                        try {
                            retryCsvExportAfterFailure(
                                context = context,
                                sessions = sessions,
                                snackbarHostState = snackbarHostState,
                                failureMessage = failureMessage,
                                retryLabel = retryLabel
                            )
                        } finally {
                            isExporting = false
                        }
                    }
                }
            }
        }
    }
}

private suspend fun retryCsvExportAfterFailure(
    context: android.content.Context,
    sessions: List<com.palmnote.domain.model.FitnessSessionSummary>,
    snackbarHostState: SnackbarHostState,
    failureMessage: String,
    retryLabel: String
) {
    var result = snackbarHostState.showSnackbar(
        message = failureMessage,
        actionLabel = retryLabel,
        withDismissAction = true
    )
    while (result == SnackbarResult.ActionPerformed) {
        when (exportTrainingCsv(context, sessions)) {
            FitnessCsvExportResult.EMPTY,
            FitnessCsvExportResult.SUCCESS -> return
            FitnessCsvExportResult.FAILURE -> {
                result = snackbarHostState.showSnackbar(
                    message = failureMessage,
                    actionLabel = retryLabel,
                    withDismissAction = true
                )
            }
        }
    }
}

internal enum class FitnessCsvExportResult { EMPTY, SUCCESS, FAILURE }

internal fun exportTrainingCsv(
    context: android.content.Context,
    sessions: List<com.palmnote.domain.model.FitnessSessionSummary>
): FitnessCsvExportResult = runFitnessCsvExport(sessions) {
    val header = context.getString(R.string.fitness_mine_export_csv_header)
    val rows = sessions.map { s ->
        listOf(
            java.time.LocalDate.ofEpochDay(s.dateEpochDay).toString(),
            s.durationSec.toString(),
            s.doneSets.toString(),
            s.volumeKg.toString()
        ).joinToString(",")
    }
    val csv = (listOf(header) + rows).joinToString("\n")
    val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
    val file = java.io.File(dir, "fitness-" + System.currentTimeMillis() + ".csv")
    file.writeBytes(encodeFitnessCsv(csv))
    val uri = androidx.core.content.FileProvider.getUriForFile(
        context,
        context.packageName + ".fileprovider",
        file
    )
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // Share targets receive the read grant through ClipData as well as the intent flag.
        clipData = android.content.ClipData.newRawUri("fitness-csv", uri)
    }
    context.startActivity(
        android.content.Intent.createChooser(intent, context.getString(R.string.fitness_mine_export))
    )
}

/** UTF-8 BOM keeps localized CSV headers readable in spreadsheet apps that guess legacy encodings. */
internal fun encodeFitnessCsv(csv: String): ByteArray =
    ("\uFEFF" + csv).toByteArray(Charsets.UTF_8)

internal inline fun runFitnessCsvExport(
    sessions: List<com.palmnote.domain.model.FitnessSessionSummary>,
    export: () -> Unit
): FitnessCsvExportResult {
    if (sessions.isEmpty()) return FitnessCsvExportResult.EMPTY
    return try {
        export()
        FitnessCsvExportResult.SUCCESS
    } catch (_: Exception) {
        FitnessCsvExportResult.FAILURE
    }
}
/**
 * 训练天数看板：本周 / 本月 / 累计。整卡可点进统计页。
 *
 * 原版 pages/mine 的第一张卡（index.wxml 开头就是它）：
 *   <view class="card stats tap-fx" bindtap="goSummary">
 *     <text class="stat-num">{{counts.weekDays}}</text><text class="stat-unit">天</text>
 *   ... 三列：本周训练 / 本月训练 / 累计训练
 *
 * 用户进「我的」第一眼就该看到「我练了多少」；没有这一层，页面只剩一排链接。
 */
@Composable
private fun StatsBoard(stats: MineStatsUiState, onClick: () -> Unit) {
    ModuleCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Text(
            stringResource(R.string.fitness_stats_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
            BoardItem(value = stats.weekDays, label = stringResource(R.string.fitness_mine_week_days))
            BoardItem(value = stats.monthDays, label = stringResource(R.string.fitness_mine_month_days))
            BoardItem(value = stats.totalDays, label = stringResource(R.string.fitness_mine_total_days))
            }
            // 原版这张卡是 .tap-fx + .chev：整卡可点进统计页，右侧有箭头示意。
            // 只有数字没有箭头时，用户不知道这里能点。
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(FitnessIcon.action)
            )
        }
    }
}

@Composable
private fun BoardItem(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value.toString(),
                style = FitnessNumerals.display,
                color = fitnessTint()
            )
            Spacer(Modifier.width(Spacing.xxs))
            Text(
                stringResource(R.string.fitness_mine_day_unit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 一行入口的数据。 */
private data class MineEntry(
    val icon: ImageVector,
    val title: String,
    val onClick: () -> Unit,
    /**
     * 右侧当前值（原版 `.row-val`）。
     *
     * 原版「我的」每行都带一个值：体重 68.5 kg / 我的计划 3 个 / 身体资料 男 · 28 岁。
     * 只有标题没有值，用户得点进去才知道现状 —— 一个入口的价值一半在「不用点就能看到」。
     */
    val value: String? = null
)

/**
 * 一组入口。
 *
 * 组内每行之间有 1dp 分割、组间靠卡片间距分开 ——
 * 这是全 App 设置页的既有语言（见 SettingsCard），这里沿用而不是另造一套。
 */
@Composable
private fun MineCard(entries: List<MineEntry>) {
    ModuleCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        entries.forEachIndexed { index, entry ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = entry.onClick)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = Spacing.md, vertical = 12.dp)
            ) {
                FitnessMineIconBadge(entry.icon)
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // 与 SettingRowContent 同口径：值与箭头同处一个 Row、间隔 8dp，
                // 值限宽后长文本省略，不会把右箭头挤出屏幕。
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entry.value?.let { v ->
                        Text(
                            v,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp)
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(FitnessIcon.action)
                    )
                }
            }
            if (index != entries.lastIndex) {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.md)
                        .height(dividerHeight)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

/** 健身「我的」列表沿用 App 的淡色圆形图标徽标，并适配深色主题。 */
@Composable
private fun FitnessMineIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(fitnessTint().copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = fitnessTint(),
            modifier = Modifier.size(FitnessIcon.action)
        )
    }
}

/** 组内分割线高度。1dp 是"看得见但不抢眼"的下限。 */
private val dividerHeight = 1.dp
