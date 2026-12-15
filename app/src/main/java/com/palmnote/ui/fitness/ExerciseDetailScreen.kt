package com.palmnote.ui.fitness

import com.palmnote.ui.components.ModuleCard
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.palmnote.app.R
import com.palmnote.domain.model.FitnessExercise
import com.palmnote.domain.repository.FitnessExerciseHistory
import com.palmnote.domain.util.FitnessExercises
import com.palmnote.ui.components.StatusChip
import com.palmnote.ui.theme.FitnessRadius
import com.palmnote.ui.theme.FitnessSize
import com.palmnote.ui.components.SecondaryTopAppBar
import com.palmnote.ui.theme.ModuleFitness
import com.palmnote.ui.theme.Spacing
import com.palmnote.ui.theme.TypeScale
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * 动作详情页 —— 与原版 `pages/exercise-detail` 同一职责。
 *
 * 这是整个媒体链路里**唯一播放视频的地方**。原版在训练列表里只放封面图，
 * 点进这里才播（`autoplay loop muted controls=false show-loading=false`），
 * 所以列表不会因为同时跑多个解码器而卡，也不会出现"所有动作显示同一个视频"。
 *
 * 视频加载不出来时的降级顺序（与原版一致）：
 * 视频 → 封面图 → 什么都不画。不留黑框，因为黑框会被误读成"App 坏了"。
 */
@Composable
fun ExerciseDetailScreen(
    exerciseId: String,
    onBack: () -> Unit,
    /**
     * 开一场只含这个动作的快速训练（START 态按钮）。
     *
     * 不给默认值：默认 {} 会让「按钮在但点了没反应」这种缺陷编译期无声通过，
     * 真机上才发现（「我的计划」就是这样漏掉的）。
     */
    onStartQuick: (Long) -> Unit,
    /** 回到当前进行中的训练（RESUME 态按钮）。同样不给默认值。 */
    onOpenSession: () -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel()
) {
    ExerciseDetailContent(
        exerciseId = exerciseId,
        onBack = onBack,
        onStartQuick = onStartQuick,
        onOpenSession = onOpenSession,
        viewModel = viewModel
    )
}

@Composable
internal fun ExerciseDetailTopBarTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.semantics { contentDescription = title },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun ExerciseDetailContent(
    exerciseId: String,
    onBack: () -> Unit,
    onStartQuick: (Long) -> Unit,
    onOpenSession: () -> Unit,
    viewModel: ExerciseDetailViewModel
) {
    val exercise = remember(exerciseId) { viewModel.exercise(exerciseId) }
    LaunchedEffect(exerciseId) { viewModel.bind(exerciseId) }
    val history by viewModel.history.collectAsStateWithLifecycle()
    val poster = remember(exerciseId) { viewModel.posterUrl(exerciseId) }
    val video = remember(exerciseId) { viewModel.videoUrl(exerciseId) }
    val actionMode by viewModel.actionMode.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val activeSessionId = activeSession?.id ?: 0L
    val isProcessingAction by viewModel.isProcessingAction.collectAsStateWithLifecycle()
    val actionFailed by viewModel.actionFailed.collectAsStateWithLifecycle()
    LaunchedEffect(actionMode) {
        viewModel.onActionModeUpdated(actionMode)
    }
    Scaffold(
        topBar = {
            SecondaryTopAppBar(
                title = {
                    ExerciseDetailTopBarTitle(
                        exercise?.name ?: stringResource(R.string.fitness_title)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.fitness_back))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // 底部主操作（原版 .dock 三态按钮）。没这一条，用户进详情页只能看不能练。
            ExerciseDock(
                mode = actionMode,
                // START：交给 ViewModel 建一场只含该动作的训练，成功后跳转。
                onStart = { viewModel.startQuick(exerciseId, onStartQuick) },
                onAppend = { viewModel.addToActive(activeSessionId, exerciseId) },
                onResume = onOpenSession,
                isProcessing = isProcessingAction,
                actionFailed = actionFailed
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.md, end = Spacing.md,
                top = Spacing.xs, bottom = Spacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            detailItems(exercise, history, video, poster)
        }
    }
}

/**
 * 详情页的滚动内容：视频 → 元数据 → 历史 → 要点 → 注意事项。
 *
 * 抽成 LazyListScope 扩展是为守住 detekt 的 LongMethod 阈值（60 行）。
 * **注意：不要给它加 @Composable** —— LazyListScope 的 item/items lambda 自带
 * Composable 上下文，外层再加会编译失败（已经踩过两次）。
 */
private fun LazyListScope.detailItems(
    exercise: FitnessExercise?,
    history: FitnessExerciseHistory?,
    video: String?,
    poster: String?
) {
    item {
        StageVideo(
            videoUrl = video,
            posterUrl = poster,
            fallbackLabel = exercise?.let { partLabel(it.part) },
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        )
    }
    if (exercise != null) {
        item { ExerciseMetaCard(exercise) }
        item { ExerciseHistoryCard(history) }
        if (exercise.cues.isNotEmpty()) {
            item { TextBlock(stringResource(R.string.fitness_detail_cues), exercise.cues) }
        }
        if (exercise.notes.isNotEmpty()) {
            item { TextBlock(stringResource(R.string.fitness_detail_notes), exercise.notes) }
        }
    }
}
/**
 * 舞台视频：自动播放、循环、静音、无控制条 —— 逐项对齐原版 `<video>` 的属性。
 *
 * 封面图作为 `PlayerView` 的 `defaultArtwork` 等价物画在底层：
 * 视频没就绪时看到的是封面而不是黑块；封面也没有就保持背景色。
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun StageVideo(
    videoUrl: String?,
    posterUrl: String?,
    fallbackLabel: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            // 视频区用「控件」圆角（12dp）而不是卡片圆角（16dp）：
            // 与卡片同圆角时，视频看起来像一张大卡片，与下方信息块分不开。
            .clip(RoundedCornerShape(FitnessRadius.control))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        // 第一层：封面。**永远先铺上**，视频就绪后再盖上去。
        // 这是"点缩略图先黑屏"的根治手段 —— 之前只有 videoUrl 为空才画封面，
        // 有 URL 时下层什么都没有，PlayerView 的黑底就直接露出来了。
        PosterOnly(posterUrl, fallbackLabel)

        if (videoUrl.isNullOrBlank()) return@Box

        val context = LocalContext.current
        // 首帧是否已渲染：没有它就无法知道"现在该不该把视频层显出来"。
        var firstFrameRendered by remember(videoUrl) { mutableStateOf(false) }

        val player = remember(videoUrl) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(videoUrl))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                playWhenReady = true
                prepare()
            }
        }
        DisposableEffect(player) {
            val listener = object : Player.Listener {
                override fun onRenderedFirstFrame() {
                    firstFrameRendered = true
                }

                override fun onPlayerError(error: PlaybackException) {
                    // 隐藏已损坏/停帧的视频层，重新露出底层封面（若有）。
                    firstFrameRendered = false
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                player.release()
            }
        }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    // 关键：shutter 默认是**黑色不透明**，会一直盖住底下的封面，
                    // 直到首帧解码完成 —— 那一段就是用户看到的"黑屏"。
                    // 设为透明后，视频没就绪时看到的是封面而不是黑块。
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    setKeepContentOnPlayerReset(true)
                }
            },
            // 首帧之前整层不参与绘制（alpha=0），让下层封面完全接管。
            // 用 alpha 而不是"加/删视图"：后者会让 PlayerView 反复重建、重新缓冲。
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (firstFrameRendered) 1f else 0f)
        )
    }
}

@Composable
private fun PosterOnly(posterUrl: String?, fallbackLabel: String?) {
    var posterFailed by remember(posterUrl) { mutableStateOf(false) }
    if (posterUrl.isNullOrBlank() || posterFailed) {
        if (!fallbackLabel.isNullOrBlank()) {
            Text(
                text = fallbackLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        AsyncImage(
            model = posterUrl,
            contentDescription = null,
            imageLoader = FitnessImageLoaderHolder.loaderOrNull
                ?: coil3.SingletonImageLoader.get(LocalContext.current),
            modifier = Modifier.fillMaxSize(),
            onError = { posterFailed = true }
        )
    }
}

@Composable
private fun ExerciseMetaCard(exercise: FitnessExercise) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PartBadge(exercise)
            Spacer(Modifier.width(Spacing.xs))
            Text(
                exercise.equipment + " · " + exercise.target,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (exercise.nameEn.isNotBlank()) {
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                exercise.nameEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

/** 部位徽标。用统一的 StatusChip，与训练页/计划页同一形态。 */
@Composable
private fun PartBadge(exercise: FitnessExercise) {
    StatusChip(text = partLabel(exercise.part), color = ModuleFitness)
}

@Composable
private fun TextBlock(title: String, lines: List<String>) {
    ModuleCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(Spacing.xxs))
        lines.forEach { line ->
            Text(
                "· " + line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Spacing.xxs)
            )
        }
    }
}

/**
 * 底部主操作按钮。三态对应原版 exercise-detail 的 .dock：
 *   start  -> 「开始训练」       startQuick
 *   append -> 「加入当前训练」   addToActive
 *   resume -> 「回到当前训练」   goActiveSession
 *   none   -> 不显示（已在当前训练且从训练页进来）
 *
 * 原版是 app.wxss 的 .dock 固定底栏 + 48dp 主按钮；我们用 Scaffold 的 bottomBar，
 * 语义相同但不需要手算底部留白。
 */
@Composable
internal fun ExerciseDock(
    mode: ActionMode,
    onStart: () -> Unit,
    onAppend: () -> Unit,
    onResume: () -> Unit,
    isProcessing: Boolean = false,
    actionFailed: Boolean = false
) {
    if (mode == ActionMode.NONE) return
    val (label, action) = when (mode) {
        ActionMode.START -> stringResource(R.string.fitness_dock_start) to onStart
        ActionMode.APPEND -> stringResource(R.string.fitness_dock_append) to onAppend
        ActionMode.RESUME -> stringResource(R.string.fitness_dock_resume) to onResume
        ActionMode.NONE -> return
    }
    val failureMessage = when (mode) {
        ActionMode.START -> R.string.fitness_exercise_detail_start_failed
        ActionMode.APPEND -> R.string.fitness_exercise_detail_append_failed
        ActionMode.RESUME -> R.string.fitness_exercise_detail_resume_failed
        ActionMode.NONE -> null
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.navigationBarsPadding()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (actionFailed && failureMessage != null) {
                Text(
                    text = stringResource(failureMessage),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = action,
                enabled = !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm)
                    .height(FitnessSize.primaryButton),
                shape = RoundedCornerShape(FitnessRadius.control),
                colors = ButtonDefaults.buttonColors(containerColor = ModuleFitness)
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
