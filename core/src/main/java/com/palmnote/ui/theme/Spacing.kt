package com.palmnote.ui.theme

import androidx.compose.ui.unit.dp

object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp

    // ----- 语义分层（解决"处处等距=没有重点"）-----
    //
    // 原来 8dp 同时表示"卡片之间"和"卡片内行距"，两者相等就没有疏密对比，
    // 整页平均用力 —— 这是"看起来简陋"最直接的技术原因。
    // 下面四个值把层级拉开，新代码应优先用它们而不是 xs/sm。

    /** 卡片内相邻行（如记录卡的动作行）。比 [xs] 更紧，让同一张卡内成组。 */
    val rowGap = 4.dp

    /** 卡片之间。比 [xs] 略松，让每张卡独立成形。 */
    val cardGap = 12.dp

    /** 区块之间（如"今日记录"与"我的计划"）。显著大于卡片间距，形成段落感。 */
    val sectionGap = 24.dp
    val xxl = 48.dp
}
