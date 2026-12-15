package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import com.palmnote.ui.components.ModuleEmptyState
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import com.palmnote.app.R
import com.palmnote.domain.repository.StatsRange
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.components.PillToggle
import androidx.compose.foundation.shape.RoundedCornerShape
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.theme.LocalIsDarkTheme
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale
import com.palmnote.ui.theme.fitnessTint
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** 图例色块边长。比热力格小，因为它只表示"深浅"不承载日期。 */
private val LEGEND_SWATCH = 10.dp

/**
 * 月视图格子高度。原版 `pages/summary/index.wxss` `.mheat-cell { height: 64rpx;
 * border-radius: var(--r-sm); ... }` —— 64rpx = 32dp，圆角 `--r-sm` 20rpx = 10dp
 * （与 [FitnessSize.heatCellRadius] 同值）。
 */
private val MHEAT_CELL_HEIGHT = 32.dp

/** 月视图日期格的实际触摸/语义目标；色块仍保持原版 32dp。 */
private val MONTH_CELL_TOUCH_SIZE = 48.dp

/** 月视图格间距。原版 `.mheat-grid { display: grid; ... gap: 10rpx; }` = 5dp。 */
private val MHEAT_GAP = 5.dp
private val MONTH_GRID_WIDTH = MONTH_CELL_TOUCH_SIZE * 7 + MHEAT_GAP * 6

/** 月视图表头与网格的间距。原版 `.mheat-head { ... margin-bottom: 12rpx; }` = 6dp。 */
private val MHEAT_HEAD_GAP = 6.dp

/**
 * 月视图表头。原版 `index.wxml`：
 * `<text wx:for="{{['一', '二', '三', '四', '五', '六', '日']}}" wx:key="*this">{{item}}</text>`。
 */
/**
 * 年视图左侧的行标签。原版 `index.wxml` `.heat-dow` 里只有四个 `<text>`：
 * `<text>一</text><text>三</text><text>五</text><text>日</text>`，
 * 靠 `.heat-dow { height: 204rpx; justify-content: space-between; }` 均匀铺在 7 行上。
 * 这里用「占满 7 个槽、只给偶数槽写字」还原同样的位置。
 */
/**
 * 年视图自动定位的最长等待。
 *
 * 原版 `scroll-into-view` 由框架在渲染完成后处理，没有超时概念；Compose 里要先等到
 * `ScrollState.maxValue` 非 0 才能算出目标偏移，内容若不溢出就永远等不到，故设上限。
 * 1000ms 是经验值，**原版无对应数值** —— 只影响「多久后放弃」，不影响落点。
 */
private const val AUTO_SCROLL_WAIT_MS = 1000L

/**
 * 年视图列头（月份标记）占位高度。
 *
 * 原版 `index.wxss`：`.heat-m { height: 36rpx; font-size: 24rpx; line-height: 1; }`
 * —— 36rpx = 18dp。右侧每列顶部有这一行，左侧星期标签要跳过它才能与格行对齐。
 */
private val YEAR_MONTH_MARK_HEIGHT = 18.dp

/**
 * 年视图格间距（列间、列内都同一个值）。
 *
 * 原版 `index.wxss`：`.heat-cols { display: inline-flex; gap: 6rpx; }` 与
 * `.heat-col { display: flex; flex-direction: column; gap: 6rpx; }` —— 6rpx = 3dp。
 * 交叉验证：`.heat-dow { height: 204rpx }` = 102dp = 7×12dp + 6×3dp，正好对上。
 */
private val YEAR_CELL_GAP = 3.dp

/** 年视图每个 12dp 色块承载的最小触摸/语义目标。 */
private val YEAR_CELL_TOUCH_SIZE = 48.dp

/**
 * 训练统计页 —— 与原版 pages/summary 同职责。
 *
 * 与 SessionReportScreen 的分工：
 * - 这里看**长期**（这周/这月/今年练了多少）；
 * - 那边看**单次**（刚刚这次比上次怎么样）。
 *
 * 热力图的形态随粒度变（对齐原版 pages/summary/index.wxml）：
 * - 周 / 月：7 列网格，这样"这周练了几天"一眼可见；
 * - 年：一周一列横向滚动，与 GitHub 贡献图同一套读法。
 */
@Composable
fun FitnessStatsScreen(
    onBack: () -> Unit,
    viewModel: FitnessStatsViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = stringResource(R.string.fitness_stats_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        // 点热力格弹一句提示（原版 onTapHeatDay）。热力格里不写日期数字（原版也不写），
        // 日期信息全靠这一步提供。
        val context = LocalContext.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.md, end = Spacing.md,
                top = Spacing.xs, bottom = Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)
        ) {
            item { RangeTabs(current = ui.range, onPick = viewModel::setRange) }
            item {
                PeriodHeader(
                    label = ui.periodLabel,
                    onPrev = { viewModel.shift(-1) },
                    onNext = { viewModel.shift(1) },
                    onToday = viewModel::backToToday
                )
            }
            item { StatsTotals(ui) }
            item { StatsHeatmap(ui, onTapDay = { cell -> showDayToast(context, cell) }) }
            // 柱状图 / 各部位组数 / 末卡两行：实现放在 FitnessStatsSections.kt，
            // 本文件只登记条目，避免与同文件的其它改动互相覆盖。
            statsSections(ui)
        }
    }
}

/** 周/月/年切换。 */
@Composable
private fun RangeTabs(current: StatsRange, onPick: (StatsRange) -> Unit) {
    val ranges = StatsRange.entries
    PillToggle(
        options = ranges.map { rangeLabel(it) },
        selectedIndex = ranges.indexOf(current).coerceAtLeast(0),
        onSelect = { index -> ranges.getOrNull(index)?.let(onPick) },
        contentDescriptions = ranges.map { rangeLabel(it) },
        selectedColor = fitnessTint()
    )
}

@Composable
private fun rangeLabel(r: StatsRange): String = when (r) {
    StatsRange.WEEK -> stringResource(R.string.fitness_stats_week)
    StatsRange.MONTH -> stringResource(R.string.fitness_stats_month)
    StatsRange.YEAR -> stringResource(R.string.fitness_stats_year)
}

/** 区间标题 + 前后翻页。 */
@Composable
private fun PeriodHeader(
    label: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(Icons.Filled.ChevronLeft, stringResource(R.string.fitness_prev_week))
        }
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Filled.ChevronRight, stringResource(R.string.fitness_next_week))
        }
        TextButton(onClick = onToday) {
            Text(stringResource(R.string.fitness_stats_today), color = fitnessTint())
        }
    }
}

/**
 * 三个总计：训练次数 / 时长（分钟）/ 容量（kg）。
 *
 * 三格与文案逐字对齐原版 pages/summary/index.wxml 的 kpis 卡：
 *   <text class="kpi-num num">{{stats.sessionCount}}</text><text class="meta">训练次数</text>
 *   <text class="kpi-num num">{{stats.minutesText}}</text><text class="meta">时长（分钟）</text>
 *   <text class="kpi-num num">{{stats.volumeText}}</text><text class="meta">容量（kg）</text>
 * 此前第二格是「天数」（trainedDays），原版 KPI 里没有这一格 —— trainedDays 另有去处（热力图）。
 */
@Composable
private fun StatsTotals(ui: StatsUiState) {
    val stats = ui.stats ?: return
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            // sessionCount 不走千分位：原版 wxml 里就是裸 {{stats.sessionCount}}。
            Total(
                label = stringResource(R.string.fitness_stats_sessions),
                value = stats.sessionCount.toString(),
                modifier = Modifier.weight(1f)
            )
            // minutesText / volumeText 都经 formatThousands（summary/index.js:64-65）。
            Total(
                label = stringResource(R.string.fitness_stats_minutes_label),
                value = formatThousands(stats.totalMinutes),
                modifier = Modifier.weight(1f)
            )
            Total(
                label = stringResource(R.string.fitness_stats_volume_kg_label),
                value = formatThousands(Math.round(stats.totalVolumeKg)),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Total(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = fitnessTint()
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 热力图。三种粒度的形态按原版 `pages/summary/index.wxml` 分叉：
 *
 * - 周 / 月：7 列网格（原版月视图 `mheat-grid` 每格写日期数字 `{{item.inMonth ? item.dayNum : ''}}`）；
 * - 年：一周一列、横向滚动（原版 `heat-cols` + `scroll-x` + `scroll-into-view="{{focusColId}}"`）。
 *
 * 空数据时刻意**不画灰格**而是给一句话：一整片浅灰会被读成"练了但很轻"，
 * 而事实是"这段时间没练"。
 */
@Composable
private fun StatsHeatmap(ui: StatsUiState, onTapDay: (StatsDayCell) -> Unit) {
    val stats = ui.stats ?: return
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        StatsSectionHeading(
            title = stringResource(R.string.fitness_stats_heatmap),
            icon = Icons.Outlined.CalendarMonth
        )
        Spacer(Modifier.height(Spacing.xs))
        if (stats.sessionCount == 0) {
            ModuleEmptyState(
                icon = Icons.Outlined.FitnessCenter,
                title = stringResource(R.string.fitness_stats_empty),
                modifier = Modifier.fillMaxWidth(),
                accent = fitnessTint()
            )
            return@ModuleCard
        }
        when (ui.range) {
            StatsRange.YEAR -> YearHeatmap(ui, onTapDay)
            StatsRange.MONTH -> MonthHeatmap(ui.monthGrid, onTapDay)
            StatsRange.WEEK -> WeekHeatmap(ui.cells, onTapDay)
        }
        Spacer(Modifier.height(Spacing.xs))
        HeatLegend()
    }
}

/** 周视图：按 7 个一行分组；最后一行不足 7 个也要正常排。 */
@Composable
private fun WeekHeatmap(cells: List<StatsDayCell>, onTapDay: (StatsDayCell) -> Unit) {
    cells.chunked(7).forEach { row ->
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
        ) {
            for (cell in row) {
                // 周视图是本地扩展（原版 summary 的周模式没有热力图），沿用改造前的画法：
                // 补齐出来的行首空格子照样铺 level 0 底色，不按 inRange 判透明；
                // 也不画今天的环 —— 圈只在年视图出现（原版 `.heat-cell.today-ring`）。
                HeatCell(
                    cell, gateOnRange = false, showTodayRing = false,
                    onClick = { onTapDay(cell) }
                )
            }
        }
        Spacer(Modifier.height(Spacing.xxs))
    }
}

/**
 * 月视图：7 列 × 5 或 6 行，**每格写日期数字**。
 *
 * 原版 `.mheat-head` 是周一到周日的表头（`['一', '二', '三', '四', '五', '六', '日']`），
 * `.mheat-grid` 是 7 等分网格，`.mheat-cell` 64rpx = 32dp 高、显示 `dayNum`。
 * 这里用 `Row` 等分而不是 `LazyVerticalGrid`：行数固定 5/6，嵌套滚动没有收益。
 */
@Composable
internal fun MonthHeatmap(cells: List<StatsDayCell>, onTapDay: (StatsDayCell) -> Unit) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
        Column(Modifier.width(MONTH_GRID_WIDTH)) {
            Row(horizontalArrangement = Arrangement.spacedBy(MHEAT_GAP)) {
                for (label in listOf(
                    stringResource(R.string.fitness_weekday_mon),
                    stringResource(R.string.fitness_weekday_tue),
                    stringResource(R.string.fitness_weekday_wed),
                    stringResource(R.string.fitness_weekday_thu),
                    stringResource(R.string.fitness_weekday_fri),
                    stringResource(R.string.fitness_weekday_sat),
                    stringResource(R.string.fitness_weekday_sun)
                )) {
                    Text(
                        label,
                        // 原版 `.mheat-head { font-size: 24rpx }` = 12sp。
                        fontSize = TypeScale.labelM,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(MONTH_CELL_TOUCH_SIZE)
                    )
                }
            }
            Spacer(Modifier.height(MHEAT_HEAD_GAP))
            cells.chunked(7).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(MHEAT_GAP)) {
                    for (i in 0 until 7) {
                        val cell = row.getOrNull(i)
                        if (cell == null) {
                            Spacer(Modifier.size(MONTH_CELL_TOUCH_SIZE))
                        } else {
                            MonthHeatCell(
                                cell = cell,
                                onClick = { if (cell.inRange) onTapDay(cell) },
                                modifier = Modifier
                            )
                        }
                    }
                }
                Spacer(Modifier.height(MHEAT_GAP))
            }
        }
    }
}

/**
 * 年视图：一周一列、横向滚动，打开时自动滚到当前月（原版 `focusColId`）。
 *
 * 列头 `monthMark` 只在某月 1 号所在的列出现（原版 `heat-m`），
 * 左侧固定「一 / 三 / 五 / 日」四行标签（原版 `heat-dow`，高度 204rpx = 102dp，
 * 与 7 个 48dp 触摸行 + 6 个 3dp 间距对齐；12dp 色块居中绘制。
 */
@Composable
private fun YearHeatmap(ui: StatsUiState, onTapDay: (StatsDayCell) -> Unit) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    // 原版 `scroll-into-view="{{focusColId}}"`：只在年视图这一屏、且列数够多时定位一次。
    LaunchedEffect(ui.focusColumn, ui.yearColumns.size) {
        val target = ui.focusColumn ?: return@LaunchedEffect
        // 等首帧布局完成：ScrollState 在未测量前 `maxValue` 是 0，直接滚会被夹回 0。
        // 内容不宽（maxValue 恒 0）时不能无限等，1 秒后放弃定位。
        withTimeoutOrNull(AUTO_SCROLL_WAIT_MS) { snapshotFlow { scroll.maxValue }.first { it > 0 } }
        // 列宽 = 48dp 触摸目标 + 列间距；12dp 色块在目标中心绘制。
        // Dp 只能「Dp * Float」，不能「Int * Dp」—— 先转 Float 再乘。
        val px = with(density) { ((YEAR_CELL_TOUCH_SIZE + YEAR_CELL_GAP) * target.toFloat()).roundToPx() }
        scroll.animateScrollTo(px.coerceAtMost(scroll.maxValue))
    }
    Row(Modifier.fillMaxWidth()) {
        YearDowRail()
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scroll)
                .padding(end = Spacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(YEAR_CELL_GAP)
        ) {
            for (column in ui.yearColumns) {
                Column {
                    Text(
                        column.monthMark,
                        // 原版 `.heat-m { font-size: 24rpx }` = 12sp。
                        fontSize = TypeScale.labelM,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        // 固定高度：左侧星期标签靠它对齐（原版 `.heat-m { height: 36rpx }`）。
                        modifier = Modifier.height(YEAR_MONTH_MARK_HEIGHT)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(YEAR_CELL_GAP)) {
                        for (cell in column.days) {
                            HeatCell(cell, gateOnRange = true, showTodayRing = true,
                                onClick = { if (cell.inRange) onTapDay(cell) })
                        }
                    }
                }
            }
        }
    }
}

/**
 * 年视图左侧的星期标签（原版 `heat-dow`）。
 *
 * 原版只有一个 `.heat-dow` 容器，里面四个 `<text>一 三 五 日</text>`，靠
 * `justify-content: space-between` 铺在 7 行上；这里用「占 7 个槽、只在偶数槽写字」还原。
 * 行高与行距必须与右侧格子完全一致（12dp 格 + 3dp 间距），否则标签会和格行错位。
 * 间距取自原版 `.heat-col { gap: 6rpx }` = 3dp；交叉验证 `.heat-dow { height: 204rpx }`
 * = 102dp = 7×12dp + 6×3dp。
 */
@Composable
private fun YearDowRail() {
    Column(
        modifier = Modifier.padding(end = Spacing.xxs),
        verticalArrangement = Arrangement.spacedBy(YEAR_CELL_GAP)
    ) {
        // 跳过右侧的月份标记行，否则第一个「一」会比第一行格子高一格。
        Spacer(Modifier.height(YEAR_MONTH_MARK_HEIGHT))
        for (row in 0..6) {
            Box(
                modifier = Modifier.height(YEAR_CELL_TOUCH_SIZE),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    listOf(
                        stringResource(R.string.fitness_weekday_mon),
                        stringResource(R.string.fitness_weekday_wed),
                        stringResource(R.string.fitness_weekday_fri),
                        stringResource(R.string.fitness_weekday_sun)
                    ).getOrNull(row / 2)?.takeIf { row % 2 == 0 }.orEmpty(),
                    // 原版 `.heat-dow { font-size: 24rpx; line-height: 1; }` = 12sp。
                    fontSize = TypeScale.labelM,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** 一眼分档的图例：少 → 5 档色 → 多。 */
@Composable
private fun HeatLegend() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.fitness_stats_less),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(Spacing.xxs))
        val darkLegend = LocalIsDarkTheme.current
        for (lv in 0..3) {
            Box(
                Modifier
                    .size(LEGEND_SWATCH)
                    .clip(RoundedCornerShape(FitnessSize.heatCellRadius))
                    .background(heatLevelColor(lv, darkLegend))
            )
            Spacer(Modifier.width(Spacing.xxs))
        }
        Spacer(Modifier.width(Spacing.xxs))
        Text(
            stringResource(R.string.fitness_stats_more),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 热力图的格子（12dp 空方块，**不写日期数字**）。
 *
 * 原版 `index.wxml` 年视图：`<view class="heat-cell {{d.inYear ? '' : 'out'}}
 * {{d.isToday ? 'today-ring' : ''}}" style="{{d.inYear ? 'background:' +
 * heatColors[d.level] : ''}}"></view>` —— 内部确实没有文本。
 * `.heat-cell.out { background: transparent }`、`.heat-cell.today-ring {
 * box-shadow: 0 0 0 2rpx var(--ink); }`。
 *
 * 两个开关让三种粒度各取所需：周视图整片铺色（本地扩展，见 [WeekHeatmap]），
 * 月/年视图按 `inRange` 判透明，只有年视图画「今天」的环。
 */
@Composable
internal fun HeatCell(
    cell: StatsDayCell,
    gateOnRange: Boolean,
    showTodayRing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cellDescription = heatCellDescription(context, cell)
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            // Keep the description, role, and click action on one merged accessibility node.
            // A distinct semantics node after clickable can be hidden behind its semantics boundary.
            .semantics(mergeDescendants = true) {
                contentDescription = cellDescription
                role = Role.Button
            }
            .clickable(enabled = !gateOnRange || cell.inRange, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(FitnessSize.heatCell)
                // 原版 .heat-cell border-radius 4rpx = 2dp
                .clip(RoundedCornerShape(FitnessSize.heatCellRadius))
                .then(
                    if (!gateOnRange || cell.inRange) {
                        Modifier.background(heatLevelColor(cell.level, LocalIsDarkTheme.current))
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (showTodayRing && cell.isToday) {
                        // 原版 box-shadow 2rpx = 1dp 外描边；Compose 的 border 画在内侧，视觉近似。
                        Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.onSurface,
                            RoundedCornerShape(FitnessSize.heatCellRadius)
                        )
                    } else {
                        Modifier
                    }
                )
        )
    }
}

private fun heatCellDescription(context: android.content.Context, cell: StatsDayCell): String {
    val locale = if (android.os.Build.VERSION.SDK_INT >= 24) {
        context.resources.configuration.locales[0] ?: Locale.getDefault()
    } else {
        @Suppress("DEPRECATION")
        context.resources.configuration.locale ?: Locale.getDefault()
    }
    val date = LocalDate.ofEpochDay(cell.epochDay)
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    val minutes = context.getString(R.string.fitness_stats_minutes)
    return "$date, ${cell.minutes} $minutes"
}

/**
 * 月视图的格子：**写日期数字**。
 *
 * 原作三件事逐条对齐：
 * 1. `.mheat-cell { height: 64rpx; border-radius: var(--r-sm); background: var(--fill); color: var(--ink-2); }`
 *    —— 64rpx = 32dp、20rpx = 10dp；底色 `--fill`（#f5f5f5），**不是**色阶最浅档；
 * 2. 内联 `style="{{item.inMonth && item.level > 0 ? 'background:' + heatColors[item.level] : ''}}"`
 *    —— 只有 level > 0 才铺色阶，level 0 保持 `--fill`；
 * 3. `.mheat-cell.deep { color: var(--on-heat); font-weight: 600; }`，`.deep` 由
 *    `class="... {{item.level >= 3 ? 'deep' : ''}}"` 决定。
 *
 * `--on-heat` 在本 App 没有对应 token，用 `onPrimary` 近似 —— **未能确认一一对应**。
 */
@Composable
private fun MonthHeatCell(cell: StatsDayCell, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val cellDescription = heatCellDescription(context, cell)
    Box(
        modifier = modifier
            .size(MONTH_CELL_TOUCH_SIZE)
            .semantics(mergeDescendants = true) {
                contentDescription = cellDescription
                role = Role.Button
            }
            .clickable(enabled = cell.inRange, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(MHEAT_CELL_HEIGHT)
                // 原版 `.mheat-cell` 视觉尺寸保持 32dp；外层只负责触摸和语义边界。
                .clip(RoundedCornerShape(FitnessRadius.small))
                .then(
                    when {
                        !cell.inRange -> Modifier
                        cell.level > 0 ->
                            Modifier.background(heatLevelColor(cell.level, LocalIsDarkTheme.current))
                        // level 0 走 CSS 的 `--fill`，不是色阶第 0 档。
                        else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (cell.inRange) {
                Text(
                    cell.dayOfMonth.toString(),
                    // 原版 `.mheat-cell { font-size: 24rpx }` = 12sp。
                    fontSize = TypeScale.labelM,
                    fontWeight = if (cell.level >= 3) FontWeight.Bold else FontWeight.Normal,
                    // level 0 不铺色阶（走 surfaceVariant），用常规墨色；
                    // level 1..4 铺了实色，必须用按底色算出来的对比色，否则读不出来（B-3）。
                    color = if (cell.level > 0) {
                        onHeatColor(cell.level, LocalIsDarkTheme.current)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

/**
 * 热力色阶。**5 档实色**，取自原版 config.js 的 emerald 主题：
 *   heat: ['#ededf0', '#b7ebd2', '#64d19f', '#1fb574', '#0f7f4f']
 *
 * 之前用 ModuleFitness 的 3 档透明度：一是只有 4 档（原版 5 档），
 * 二是最浅那档在浅色底上几乎看不见 —— 原版用实色而不是 alpha，正是为了避免这个问题。
 * 深色模式目前仍用同一组（原版有独立的 dark 色板，本轮未接主题切换，见文档待办）。
 */
/**
 * 浅色热力色板：0 次 → 4 次以上，由浅到深。
 *
 * 取值来自原版 `utils/config.js` THEMES.emerald.heat。
 */
private val HEAT_COLORS_LIGHT = listOf(
    androidx.compose.ui.graphics.Color(0xFFEDEDF0),
    androidx.compose.ui.graphics.Color(0xFFB7EBD2),
    androidx.compose.ui.graphics.Color(0xFF64D19F),
    androidx.compose.ui.graphics.Color(0xFF1FB574),
    androidx.compose.ui.graphics.Color(0xFF0F7F4F)
)

/**
 * 深色热力色板。
 *
 * 原版 `utils/config.js` THEMES.emerald.dark.heat：
 * `['#2a2a2a', '#064e3b', '#047857', '#22b573', '#6ee7b7']`
 *
 * **必须与浅色分开**：深色底上如果沿用浅色板，level 0（#EDEDF0，最亮）
 * 代表「0 次训练」反而最显眼，level 4（#0F7F4F，最暗）几乎融进背景 ——
 * 语义完全反转，用户会把没练的日子看成练得最多。
 * 深色板的方向是「越练越亮」：level 0 贴近背景 #2A2A2A，level 4 是最亮的 #6EE7B7。
 */
private val HEAT_COLORS_DARK = listOf(
    androidx.compose.ui.graphics.Color(0xFF2A2A2A),
    androidx.compose.ui.graphics.Color(0xFF064E3B),
    androidx.compose.ui.graphics.Color(0xFF047857),
    androidx.compose.ui.graphics.Color(0xFF22B573),
    androidx.compose.ui.graphics.Color(0xFF6EE7B7)
)

/** 0..4 -> 色阶。越界回落到最深一档，不崩溃。 */
/**
 * 取某个热力等级的底色。
 *
 * 不能标 @Composable：调用点在 `.background(...)` 的 Modifier 链里，
 * 那里不是 Composable 上下文。深色判断由调用方先用 LocalIsDarkTheme 取好再传进来。
 */
private fun heatLevelColor(level: Int, isDark: Boolean): androidx.compose.ui.graphics.Color {
    val palette = if (isDark) HEAT_COLORS_DARK else HEAT_COLORS_LIGHT
    return palette[level.coerceIn(0, palette.lastIndex)]
}

/**
 * 热力格上文字的颜色。
 *
 * **必须跟着底色走**，不能用固定的 `onSurfaceVariant`：真机 QA 报告 B-3 实测
 * `#ABABAB on #64D19F` 只有 **1.22:1**、`on #B7EBD2` 只有 **1.73:1**，
 * 而 WCAG 正文阈值是 4.5:1 —— 那些日期数字在实机上基本读不出来。
 *
 * 判定方式：按底色的相对亮度选黑或白，而不是按 level 拍档。
 * 原来只在 `level >= 3` 时才反白，但 level 1/2 的中浅绿同样需要反白
 * （浅色板 level 2 = #64D19F 配白字是 2.65:1，配黑字是 11.16:1 —— 该用黑字）。
 *
 * 所以这里算一下：底色亮 → 黑字，底色暗 → 白字。
 */
private fun onHeatColor(level: Int, isDark: Boolean): androidx.compose.ui.graphics.Color {
    val palette = if (isDark) HEAT_COLORS_DARK else HEAT_COLORS_LIGHT
    val bg = palette[level.coerceIn(0, palette.lastIndex)]
    // WCAG 2.1 相对亮度
    fun channel(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    val luminance = 0.2126 * channel(bg.red) + 0.7152 * channel(bg.green) + 0.0722 * channel(bg.blue)
    // 与黑（L=0）和白（L=1）比，取对比度高的那个
    val contrastWithBlack = (luminance + 0.05) / 0.05
    val contrastWithWhite = 1.05 / (luminance + 0.05)
    return if (contrastWithBlack >= contrastWithWhite) {
        androidx.compose.ui.graphics.Color.Black
    } else {
        androidx.compose.ui.graphics.Color.White
    }
}


/**
 * 点热力格时的轻提示。等价于原版 summary/index.js 的 onTapHeatDay：
 *   min > 0 ? 月日 + " · " + min + " 分钟" : 月日 + " · 休息"
 * 用 Toast 而不是 Snackbar：与其余模块的轻提示一致，不占布局。
 */
private fun showDayToast(context: android.content.Context, cell: StatsDayCell) {
    val date = java.time.LocalDate.ofEpochDay(cell.epochDay)
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val dateLabel = date.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", locale))
    val text = if (cell.minutes > 0) {
        context.getString(R.string.fitness_stats_heatmap_minutes_toast, dateLabel, cell.minutes)
    } else {
        context.getString(R.string.fitness_stats_heatmap_rest_toast, dateLabel)
    }
    android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
}

internal fun formatStatsPeriodLabel(
    range: StatsRange,
    from: LocalDate,
    to: LocalDate,
    locale: Locale
): String = when (range) {
    StatsRange.WEEK -> {
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        "${from.format(formatter)} – ${to.format(formatter)}"
    }
    StatsRange.MONTH -> from.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
    StatsRange.YEAR -> from.format(DateTimeFormatter.ofPattern("yyyy", locale))
}
