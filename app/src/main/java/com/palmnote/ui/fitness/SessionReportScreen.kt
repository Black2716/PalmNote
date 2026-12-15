package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.palmnote.domain.model.FitnessPart
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.ErrorLight
import com.palmnote.ui.components.StatusChip
import com.palmnote.ui.theme.FitnessIcon
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.StatusHeld
import com.palmnote.ui.theme.TypeScale

/**
 * 训练总结页。
 *
 * 与原版 `pages/summary` 同一职责：练完立刻看到"这次练成什么样"。
 *
 * 但**内容组织不同**：原版以整体统计为主（总容量、总组数、时长曲线），
 * 这里把**逐动作与上次的对比**放在最前面 —— 复盘时真正想知道的是
 * "卧推比上次多推了多少"，而不是一个总数。
 *
 * 三块顺序：整体 → 破纪录 → 逐动作。退步的动作放最后（不是藏起来，
 * 而是"先说好消息"更符合复盘心态）。
 */
@Composable
fun SessionReportScreen(
    sessionId: Long,
    onBack: () -> Unit,
    viewModel: SessionReportViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(sessionId) { viewModel.bind(sessionId) }

    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = stringResource(R.string.fitness_report_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            ui.isLoading -> ReportLoadingState(Modifier.fillMaxSize().padding(padding))
            ui.hasError -> ReportErrorState(
                modifier = Modifier.fillMaxSize().padding(padding),
                onRetry = viewModel::retry
            )
            ui.hasNoReportData -> ReportUnavailableState(Modifier.fillMaxSize().padding(padding))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = Spacing.md, end = Spacing.md,
                    top = Spacing.xs, bottom = Spacing.xl
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                item { ReportHeadline(ui) }
                if (ui.report?.personalRecords?.isNotEmpty() == true) {
                    item { PersonalRecordCard(ui) }
                }
                if (ui.report?.summary?.doneSets == 0 && ui.rows.isEmpty()) {
                    item { NoCompletedSetsCard() }
                }
                items(ui.rows, key = { "d_" + it.delta.exerciseId }) { row ->
                    DeltaRowCard(row)
                }
            }
        }
    }
}

@Composable
private fun ReportLoadingState(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = ModuleFitness)
            Spacer(Modifier.height(Spacing.sm))
            Text(stringResource(R.string.fitness_report_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReportErrorState(modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Box(modifier.padding(Spacing.md), contentAlignment = Alignment.Center) {
        ModuleCard(modifier = Modifier.fillMaxWidth(), tint = ModuleFitness.copy(alpha = 0.08f)) {
            Text(
                stringResource(R.string.fitness_report_error_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ModuleFitness
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                stringResource(R.string.fitness_report_error_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.sm))
            Button(onClick = onRetry) {
                Text(stringResource(R.string.fitness_report_retry))
            }
        }
    }
}

@Composable
private fun ReportUnavailableState(modifier: Modifier = Modifier) {
    Box(modifier.padding(Spacing.md), contentAlignment = Alignment.Center) {
        ModuleCard(modifier = Modifier.fillMaxWidth(), tint = ModuleFitness.copy(alpha = 0.08f)) {
            Text(
                stringResource(R.string.fitness_report_unavailable_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ModuleFitness
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                stringResource(R.string.fitness_report_unavailable_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
/** Empty report state: explain why comparison rows are absent and how to get them next time. */
@Composable
private fun NoCompletedSetsCard() {
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        tint = ModuleFitness.copy(alpha = 0.08f)
    ) {
        Text(
            stringResource(R.string.fitness_report_no_sets_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = ModuleFitness
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            stringResource(R.string.fitness_report_no_sets_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 整体：总容量 + 与上次的变化 + 三个基础指标。 */
@Composable
private fun ReportHeadline(ui: SessionReportUiState) {
    val report = ui.report ?: return
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            report.summary.title.ifBlank { stringResource(R.string.fitness_title) },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(Spacing.xxs))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                formatWeight(report.totalVolumeKg),
                fontSize = TypeScale.displayM,
                fontWeight = FontWeight.Bold,
                color = ModuleFitness
            )
            Text(
                " kg",
                fontSize = TypeScale.heroUnit,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(Spacing.xs))
            ui.totalPercentText?.let { pct ->
                val up = !pct.startsWith("-")
                Text(
                    pct,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (up) StatusHeld else ErrorLight
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatText(stringResource(R.string.fitness_report_sets), report.summary.doneSets.toString())
            StatText(stringResource(R.string.fitness_report_exercises), report.summary.exerciseCount.toString())
            StatText(stringResource(R.string.fitness_report_minutes), (report.summary.durationSec / 60).toString())
        }
        if (!ui.hasPrevious) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.fitness_report_no_previous),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatText(label: String, value: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(Spacing.xxs))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 破纪录卡：只在本次确实有动作超过历史最重时出现。 */
@Composable
private fun PersonalRecordCard(ui: SessionReportUiState) {
    val records = ui.report?.personalRecords.orEmpty()
    if (records.isEmpty()) return
    ModuleCard(
        modifier = Modifier.fillMaxWidth(),
        tint = ModuleFitness.copy(alpha = 0.10f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = ModuleFitness,
                modifier = Modifier.size(FitnessIcon.action)
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                stringResource(R.string.fitness_report_pr),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ModuleFitness
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            records.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 逐动作一行：名称 + 本次容量 + 与上次的变化。 */
@Composable
private fun DeltaRowCard(row: ExerciseDeltaRow) {
    val d = row.delta
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    d.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    val setDetail = when {
                        row.totalDurationSec > 0 -> stringResource(
                            R.string.fitness_report_timed_detail,
                            d.doneSets,
                            row.totalDurationSec
                        )
                        d.totalReps > 0 -> stringResource(R.string.fitness_report_sets_detail, d.doneSets, d.totalReps)
                        else -> stringResource(R.string.fitness_report_duration_unavailable, d.doneSets)
                    }
                    Text(
                        setDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (d.bestWeightKg > 0f) {
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            stringResource(R.string.fitness_report_best, formatWeight(d.bestWeightKg)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            DeltaBadgeView(row)
        }
    }
}

@Composable
private fun DeltaBadgeView(row: ExerciseDeltaRow) {
    val (text, color) = when (row.kind) {
        DeltaKind.RECORD -> stringResource(R.string.fitness_report_record) to ModuleFitness
        DeltaKind.IMPROVED -> (row.percentText ?: "") to StatusHeld
        DeltaKind.DECLINED -> (row.percentText ?: "") to ErrorLight
        DeltaKind.SAME -> stringResource(R.string.fitness_report_same) to MaterialTheme.colorScheme.onSurfaceVariant
        DeltaKind.FIRST_TIME -> stringResource(R.string.fitness_report_first) to MaterialTheme.colorScheme.onSurfaceVariant
    }
    // 用统一的 StatusChip：之前这里是全圆角的胶囊，
    // 而训练页/详情页的部位徽标是圆角矩形，同一模块里出现两种标签形状。
    StatusChip(text = text, color = color)
}
