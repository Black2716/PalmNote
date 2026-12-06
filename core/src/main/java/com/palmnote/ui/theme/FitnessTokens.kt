package com.palmnote.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 健身模块的视觉 token。
 *
 * 为什么单独一份而不是直接用 `MaterialTheme.shapes`：
 * M3 的 shapes 只有 extraSmall/small/medium/large/extraLarge 五档，
 * 且语义是"组件尺寸"而不是"卡片/控件/小件"这三种**用途**。
 * 健身模块有大量自定义绘制（日历格、热力格、组行、折线），
 * 需要按用途取值，否则会出现"日历格和输入框圆角一样"这种糊在一起的情况。
 *
 * 取值对齐 OpenFitLog 的 app.wxss（rpx ÷ 2 = dp）：
 *   卡片 32rpx = 16dp / 控件 24rpx = 12dp / 小件 20rpx = 10dp / 其余圆形
 */
object FitnessRadius {
    /** 卡片。与 [com.palmnote.ui.components.ModuleCard] 的 large 一致。 */
    val card = 16.dp

    /** 控件：chip、输入框、按钮、RPE 标签。 */
    val control = 12.dp

    /** 小件：缩略图、日历格、热力图格子。 */
    val small = 10.dp
}

/**
 * 图标尺寸。
 *
 * 收敛到三档的理由：同一个屏幕里出现 18dp 与 22dp 时，
 * 两者的视觉重量差得不多却又不相等，看起来就是"没对齐"。
 * 三档足以覆盖所有场景，且彼此差距足够大、能被眼睛分辨。
 */
object FitnessIcon {
    /** 行内图标：按钮内嵌、文字旁。 */
    val inline = 16.dp

    /** 动作图标：顶栏动作、列表行尾。 */
    val action = 20.dp

    /** 强调图标：空态、引导区。 */
    val hero = 24.dp
}

/**
 * 等宽数字。
 *
 * 所有会**动态变化**的数值都要用它：容量、重量、组数、倒计时。
 * 不加的话，数字从 9 跳到 10 时整体宽度会变，右侧内容跟着抖 ——
 * 这种抖动单次看不出来，连续训练时非常明显。
 */
object FitnessNumerals {
    /** `tnum` = tabular numbers。 */
    const val FEATURE = "tnum"

    /** 给任意 [TextStyle] 加上等宽数字。 */
    fun of(style: TextStyle): TextStyle = style.copy(
        fontFeatureSettings = FEATURE,
        fontWeight = style.fontWeight ?: FontWeight.Normal
    )

    /** 常用的一组等宽数值样式（与 TypeScale.metricValue 同尺寸）。 */
    val metric = TextStyle(
        fontSize = TypeScale.metricValue,
        fontFeatureSettings = FEATURE
    )

    /** 大号数值（容量、总分钟数）。 */
    val display = TextStyle(
        fontSize = TypeScale.displayM,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = FEATURE
    )

    /**
     * 倒计时数字尺寸。
     *
     * 原版 `.rest-time` = 64rpx = 32sp，是整个训练页最大的字。
     * 之前用 20sp 是凭印象定的，倒计时在训练中扫一眼能读到的字号下限远高于此。
     */
    val CLOCK_SIZE = 32.sp

    /** 倒计时样式：32sp + 等宽数字。 */
    val clock = TextStyle(
        fontSize = CLOCK_SIZE,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = FEATURE
    )
}

/**
 * 健身模块的固定尺寸。
 *
 * 这些值在原版里是硬编码的（如组行 88rpx），集中到这里是为了
 * 让"为什么是 44dp"这类问题有地方可查，而不是散在 8 个文件里。
 */
object FitnessSize {
    /** 组行固定高度（原版 88rpx）。固定高度让多组之间严格等距。 */
    val setRow = 44.dp

    /** 完成按钮的触摸区。用整行高度，保证手指点得中（原版 .c-chk 96x88rpx）。 */
    val doneTouch = 44.dp

    /**
     * 完成按钮的视觉直径。
     *
     * 原版 `.set-check` = 60rpx **= 30dp**（2026-12-06 复核 wxss 原文更正；
     * 此前注释误写为 44rpx=22dp，导致我们做到一半大小）。
     */
    val doneVisual = 30.dp

    /** 日历格（原版 `.cal-day` 68rpx = 34dp，圆形）。 */
    val dayCell = 34.dp

    /**
     * 热力图格子。
     *
     * 原版 `.heat-cell` = 24rpx **= 12dp**，圆角 4rpx = 2dp。
     * 之前写 26dp / 10dp 是凭印象估的，格子会变成"汤圆"而不是方格。
     */
    val heatCell = 12.dp

    /** 热力格圆角（原版 4rpx = 2dp）。 */
    val heatCellRadius = 2.dp

    /** 进度条高度。原版 .track 为 4rpx=2dp，但 2dp 在深色底几乎不可见，取 4dp（有意偏离）。 */
    val progress = 4.dp

    /** 动作缩略图。原版 `.ex-thumb` 96rpx **= 48dp**（2026-12-06 复核 wxss 原文）。 */
    val thumb = 48.dp

    /**
     * 动作库左侧部位栏宽。原版 `.side` 152rpx **= 76dp**（2026-12-06 复核 wxss 原文）。
     *
     * 此前取 64dp，实测可用宽度只剩 51dp（扣掉左内边距后），
     * 「Shoulders」「Forearms」都被截成「Shoul…」「Forea…」。
     */
    val railWidth = 76.dp

    /** 体重折线图的高度。原版 `.chart` 360rpx **= 180dp**（2026-12-06 复核 wxss 原文）。 */
    val sparklineChart = 180.dp

    /** 动作历史卡里的迷你折线高度。比体重页矮：它是卡片里的一个佐证，不是主角。 */
    val sparklineHistory = 88.dp

    /** 主操作按钮高度。48dp = Material 的最小可点高度，也是本模块所有主按钮的统一值。 */
    val primaryButton = 48.dp

    /** 休息时长选项格高。原版 `.opt`（app.wxss:291 `height: 88rpx`）= 44dp。 */
    val restOption = 44.dp

    /**
     * 列表底部为悬浮按钮留出的空白。
     *
     * 点算：FAB 本身 56dp + 距底边距 16dp + 手势条约 48dp + 一点余量 = 160dp。
     * 此前用 96dp，最后一张卡的可点输入框正好被 FAB 压住半边。
     */
    val fabClearance = 160.dp
}
