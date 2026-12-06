package com.palmnote.ui.fitness

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.palmnote.ui.theme.FitnessNumerals
import com.palmnote.ui.theme.fitnessTint
import com.palmnote.app.R
import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.ModuleFitness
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
    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.fitness_mine_title),
                        fontWeight = FontWeight.Bold,
                        color = ModuleFitness
                    )
                },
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
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        // 在 LazyColumn **外面**先算好分组：LazyListScope 的 lambda 不是 Composable 上下文，
        // 在里面调 @Composable 的 mineGroups 会编译失败（踩过一次）。
        val stats by viewModel.stats.collectAsStateWithLifecycle()
        val values by viewModel.rowValues.collectAsStateWithLifecycle()
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val sessions by viewModel.allSessions.collectAsStateWithLifecycle()
        val doExport = rememberExportAction(ctx, sessions)
        val groups = mineGroups(
            values = values,
            onOpenWeight = onOpenWeight,
            onOpenStats = onOpenStats,
            onOpenLibrary = onOpenLibrary,
            onOpenPlans = onOpenPlans,
            onOpenProfile = onOpenProfile,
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
            // 训练天数看板（原版 pages/mine 的第一张卡）。整卡可点进统计页。
            item { StatsBoard(stats = stats, onClick = onOpenStats) }
            items(groups) { group ->
                MineCard(entries = group)
            }
        }
    }
}

/**
 * 入口分组：数据类 / 内容类 / 设置类。
 *
 * 分片而不是一片长列表 —— 三者语义不同，用户扫视时按「我想干什么」定位，
 * 不用从头读到底。抽成函数是为了守住 detekt 的 LongMethod 阈值。
 */
@Composable
@Suppress("LongParameterList")
private fun mineGroups(
    values: MineRowValues,
    onOpenWeight: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onExport: () -> Unit
): List<List<MineEntry>> = listOf(
    // 数据类：三项都带当前值（原版 .row-val），不用点进去就知道现状。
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
            onOpenProfile,
            value = values.profileText.ifBlank { stringResource(R.string.fitness_mine_not_set) }
        )
    ),
    // 内容类
    listOf(
        MineEntry(Icons.Outlined.Insights, stringResource(R.string.fitness_stats_title), onOpenStats),
        MineEntry(Icons.Outlined.ViewList, stringResource(R.string.fitness_library_title), onOpenLibrary)
    ),
    // 设置类
    listOf(
        MineEntry(Icons.Outlined.Tune, stringResource(R.string.fitness_settings_title), onOpenProfile),
        MineEntry(Icons.Outlined.IosShare, stringResource(R.string.fitness_mine_export), onExport),
        MineEntry(Icons.Outlined.PrivacyTip, stringResource(R.string.fitness_mine_privacy), onOpenPrivacy)
    )
)



/**
 * 把「导出」做成一个可复用的 lambda。
 *
 * 抽成独立函数是为了守住 [FitnessMineScreen] 的 LongMethod 阈值；
 * 有记录才导出，没有就 toast 一句 —— 弹一个空的系统分享面板比不响应更糟。
 */
@Composable
private fun rememberExportAction(
    context: android.content.Context,
    sessions: List<com.palmnote.domain.model.FitnessSessionSummary>
): () -> Unit = remember(context, sessions) {
    {
        if (!exportTrainingCsv(context, sessions)) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.fitness_mine_export_empty),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }
}

/**
 * 导出训练记录为 CSV。
 *
 * 原版 `exportData`（pages/mine/index.js）把 storage 里的 set 记录拼成 CSV 再交给
 * `wx.shareFileMessage`。Android 上没有等价 API，用 `ACTION_SEND` + FileProvider
 * 把文件交给系统分享面板 —— 用户选微信/邮件/网盘都行，App 不需要任何网络权限
 * （PalmNote 的清单里删了 INTERNET，这条约束必须守住）。
 *
 * 文件写在 `cacheDir/exports/`：缓存目录不需要额外权限，系统也会在空间紧张时自行清理。
 */
private fun exportTrainingCsv(context: android.content.Context, sessions: List<com.palmnote.domain.model.FitnessSessionSummary>): Boolean {
    if (sessions.isEmpty()) return false
    val header = "日期,时长（秒）,组数,容量（kg）"
    val rows = sessions.map { s ->
        listOf(
            java.time.LocalDate.ofEpochDay(s.dateEpochDay).toString(),
            s.durationSec.toString(),
            s.doneSets.toString(),
            s.volumeKg.toString()
        ).joinToString(",")
    }
    val csv = (listOf(header) + rows).joinToString("\n")
    return runCatching {
        val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
        val file = java.io.File(dir, "fitness-" + System.currentTimeMillis() + ".csv")
        file.writeText(csv)
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            file
        )
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // 只加 FLAG 不够：系统分享面板（ChooserActivity）是另一个进程，
            // 它拿不到 grant 除非 URI 同时出现在 ClipData 里。
            // 真机 logcat 实测："Permission Denial: opening provider FileProvider
            // from com.android.intentresolver ... that is not exported"。
            // setClipData 会把这个 grant 一起带过去。
            clipData = android.content.ClipData.newRawUri("fitness-csv", uri)
        }
        context.startActivity(
            android.content.Intent.createChooser(intent, context.getString(R.string.fitness_mine_export))
        )
        true
    }.getOrDefault(false)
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        tint = ModuleFitness.copy(alpha = 0.06f)
    ) {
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
                    // 原版 .card .row { min-height: 104rpx } = 52dp。
                    // 我们靠 12dp 上下 padding 撑出来约 44dp，低于 48dp 无障碍下限。
                    .heightIn(min = 52.dp)
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm)
            ) {
                Icon(
                    entry.icon,
                    contentDescription = null,
                    tint = ModuleFitness,
                    modifier = Modifier.size(FitnessIcon.action)
                )
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // 原版 .row-val { color: var(--ink-3) }：值比标题弱一档，
                // 但比箭头强 —— 用户扫视时先看标题、再看值、最后才是箭头。
                entry.value?.let { v ->
                    Text(
                        v,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(Spacing.xxs))
                }
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(FitnessIcon.action)
                )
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

/** 组内分割线高度。1dp 是"看得见但不抢眼"的下限。 */
private val dividerHeight = 1.dp
