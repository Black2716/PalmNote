package com.palmnote.ui.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.palmnote.app.R
import com.palmnote.domain.model.BudgetPeriod
import com.palmnote.domain.model.BudgetProgress
import com.palmnote.domain.model.toMoney
import com.palmnote.domain.util.CurrencyUtils
import com.palmnote.domain.util.DateUtils
import com.palmnote.ui.components.*
import com.palmnote.ui.theme.*
import com.palmnote.ui.widget.WidgetData
import com.palmnote.ui.bills.budgetLabel

// 10 种卡片的统一分发入口：参数为纯数据 + 导航回调，按卡片类型各自取用，
// 收敛成状态对象只会把参数换个地方堆——Compose 惯例下保持显式签名并抑制告警
@Suppress("LongParameterList")
@Composable
internal fun DashboardCardContent(
    type: CardType,
    state: DashboardState,
    onNavigateToBill: () -> Unit,
    onNavigateToLife: () -> Unit,
    onNavigateToFitness: () -> Unit = {},
    onNavigateToVault: () -> Unit = {},
    onNavigateToAddBill: () -> Unit = {},
    /** 预算预警卡的去向：带上是哪一期被预警。 */
    onNavigateToBudget: (BudgetPeriod) -> Unit = {},
    onHabitCheckIn: (Long) -> Unit = {},
    presetCategoryOverrides: Map<String, String>,
    categoryConfigs: List<com.palmnote.data.db.entity.CategoryConfig>,
    cardConfigs: List<DashboardCardConfig> = emptyList(),
    /** 演示模式开启中：净资产等含示例的数字需要标注（「含示例数据」）。 */
    demoModeOn: Boolean = false,
    /** 金额隐私：净资产卡遮住四组金额与涨跌方向。 */
    amountsHidden: Boolean = false,
    onToggleAmounts: () -> Unit = {}
) {
    val netWorthColor = cardConfigs.find { it.type == CardType.NET_WORTH }?.customColor?.toComposeColor() ?: ModuleHome
    when (type) {
        CardType.NET_WORTH -> NetWorthCard(
            state = state,
            cardColor = netWorthColor,
            onNavigateToBill = onNavigateToBill,
            demoModeOn = demoModeOn,
            amountsHidden = amountsHidden,
            onToggleAmounts = onToggleAmounts
        )
        CardType.QUICK_ACTIONS -> QuickActionsCard(onNavigateToAddBill, onNavigateToLife, onNavigateToFitness)
        CardType.BUDGET_ALERT -> BudgetAlertCard(state, onNavigateToBudget, amountsHidden)
        CardType.ANNIVERSARIES -> AnniversariesCard(state, onNavigateToLife)
        CardType.TODAY -> TodayCard(state, onNavigateToLife)
        CardType.VAULT -> VaultCard(state, onNavigateToVault)
        CardType.HABIT_TODAY -> HabitTodayCard(state, onNavigateToLife, onHabitCheckIn)
        CardType.SUBSCRIPTION -> SubscriptionCard(state, onNavigateToLife)
    }
}

@Composable
internal fun VaultCard(state: DashboardState, onNavigateToVault: () -> Unit) {
    // 与 Goals/Anniversaries 卡片保持同一视觉与交互规范：
    // surface 底 + outlineVariant 边框 + 圆形图标 + 右侧箭头导航（而非整卡 clickable，
    // 避免与 Dashboard 的长按拖拽换位手势冲突）
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(vaultTint().copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Lock, null, tint = vaultTint(), modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(stringResource(R.string.dashboard_card_vault), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (state.vaultCount > 0) pluralStringResource(
                                R.plurals.vault_card_count, state.vaultCount, state.vaultCount
                            ) else stringResource(R.string.vault_card_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                JumpCapsule(
                    label = stringResource(R.string.dashboard_card_vault),
                    color = com.palmnote.ui.theme.vaultTint(),
                    onClick = onNavigateToVault
                )
            }
            // 隐私保护：不展示条目标题（明文敏感），仅用计数 + 引导
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (state.vaultCount > 0) stringResource(R.string.vault_card_privacy_hint) else stringResource(R.string.vault_card_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
@Composable
@Suppress("LongMethod")
internal fun NetWorthCard(
    state: DashboardState,
    cardColor: Color = ModuleHome,
    onNavigateToBill: () -> Unit,
    demoModeOn: Boolean = false,
    amountsHidden: Boolean = false,
    onToggleAmounts: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val darkTheme = LocalIsDarkTheme.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, cardColor.copy(alpha = 0.3f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(cardColor, cardColor.copy(alpha = 0.85f))
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                // 标题行：左「净资产」，右「账单 ›」＋ 眼睛。
                // 眼睛放这一行几乎不花高度——标题行 20dp 只是被 24dp 的按钮顶到 24dp；
                // 之前放在结余行（那行本来只有 16dp）会把整张卡撑高 16dp。
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_net_worth),
                        style = MaterialTheme.typography.bodyMedium,
                        // 比 bodyMedium 的 400 重一档：0.8 透明度的小字在青底上偏飘，
                        // 上 Medium 就够，别上 Bold（会抢金额的视觉重心）
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f)
                    )
                    BillEntryLink(onClick = onNavigateToBill)
                    Spacer(modifier = Modifier.width(6.dp))
                    AmountPrivacyToggle(hidden = amountsHidden, onToggle = onToggleAmounts)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (amountsHidden) {
                        // 币种符号留着：藏的是数，不是「这是钱」
                        Text(
                            text = stringResource(R.string.money_symbol),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AmountMaskBlock(width = 136.dp, height = 28.dp, corner = 8.dp)
                    } else {
                        Text(
                            // 主数字 = 资产 − 信用卡欠款（issue #51）：名字叫净资产，
                            // 就要真的减掉欠款；分项见下方构成行
                            text = CurrencyUtils.formatCompact(
                                context,
                                (state.totalAssetValue - state.totalLiability).toMoney()
                            ),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    // 演示模式下资产/钱包含示例：必须标注，否则用户会把示例余额当成自己的
                    if (demoModeOn) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dashboard_demo_included),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                    androidx.compose.foundation.shape.RoundedCornerShape(50)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                // 构成行：主数字是「资产 − 欠款」的差值，这里交代两个分项从哪来；
                // 没有信用卡钱包时整行不渲染，老用户卡面与旧版一致
                if (state.hasCreditCardWallet) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.dashboard_asset_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        MoneyValue(
                            text = CurrencyUtils.formatCurrency(context, state.totalAssetValue.toMoney()),
                            hidden = amountsHidden,
                            maskWidth = 56.dp,
                            valueColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.dashboard_liability_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        MoneyValue(
                            text = CurrencyUtils.formatCurrency(context, state.totalLiability.toMoney()),
                            hidden = amountsHidden,
                            maskWidth = 44.dp,
                            valueColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
                // 总资产与「本月收支」的分组间距：16dp，仍比下方结余那段的 12dp 大，
                // 但不会在 178dp 的卡中间空出一整块（原 24dp 占卡高 13%，看着像漏了内容）
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            stringResource(R.string.dashboard_monthly_expense),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        )
                        MoneyValue(
                            text = CurrencyUtils.formatCurrency(context, state.monthlyExpense.toMoney()),
                            hidden = amountsHidden,
                            maskWidth = 60.dp,
                            valueColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            stringResource(R.string.dashboard_monthly_income),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        )
                        MoneyValue(
                            text = CurrencyUtils.formatCurrency(context, state.monthlyIncome.toMoney()),
                            hidden = amountsHidden,
                            maskWidth = 54.dp,
                            valueColor = netWorthIncomeColor(cardColor, darkTheme)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                val netIncome = state.monthlyIncome - state.monthlyExpense
                val balanceText = if (netIncome >= 0) {
                    stringResource(
                        R.string.dashboard_monthly_balance,
                        CurrencyUtils.formatCurrency(context, netIncome.toMoney())
                    )
                } else {
                    stringResource(
                        R.string.dashboard_monthly_over_budget,
                        CurrencyUtils.formatCurrency(context, (-netIncome).toMoney())
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (amountsHidden) {
                        // 涨跌方向本身也是财务信息：不给箭头，用中性块占住原位（与小组件同口径）
                        AmountMaskBlock(width = 14.dp, height = 14.dp, corner = 4.dp)
                    } else {
                        Icon(
                            if (netIncome >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            // 涨用浅薄荷绿；跌保留原深红，用户明确不要那版浅粉
                            tint = if (netIncome >= 0) netWorthIncomeColor(cardColor, darkTheme) else StatusLost,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    if (amountsHidden) {
                        Text(
                            text = stringResource(R.string.dashboard_monthly_balance_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AmountMaskBlock(width = 72.dp, height = 12.dp, corner = 4.dp)
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        Text(
                            text = balanceText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        }
    }
}

/**
 * 遮罩块：隐藏金额时的占位灰块（2026-11-02 稿）。
 *
 * 宽度写死、不跟真实数字走——按真实位数画块等于把「这个月花了十万还是几百」也一起泄露了。
 */
@Composable
private fun AmountMaskBlock(width: Dp, height: Dp, corner: Dp) {
    Box(
        modifier = Modifier
            .size(width, height)
            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f), RoundedCornerShape(corner))
    )
}

/** 支出/收入数值：显示态走文本，隐藏态留币种符号 + 灰块（与主金额同一套遮法）。 */
@Composable
private fun MoneyValue(
    text: String,
    hidden: Boolean,
    maskWidth: Dp,
    valueColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    if (hidden) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.money_symbol),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            AmountMaskBlock(width = maskWidth, height = 14.dp, corner = 4.dp)
        }
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

/**
 * 标题行右侧的「账单 ›」chip。
 *
 * 不复用 [JumpCapsule]：那个的竖向 padding 是 8dp，落到标题行会把整行从 24dp 顶到 30dp。
 * 这里用 4dp，chip 高 22dp，与「N 件」徽标同一套（同 rounding / 同内边距 / 同透明度）。
 */
@Composable
private fun BillEntryLink(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.nav_bill),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * 金额隐私小眼睛：点一下遮住净资产卡上的四组数字。
 *
 * 24dp 触控：它跟「账单 ›」并排待在标题行，撑到 48dp 会把标题行顶高；24dp 让这一行只长 4dp。
 */
@Composable
private fun AmountPrivacyToggle(hidden: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            contentDescription = stringResource(
                if (hidden) R.string.dashboard_amount_show else R.string.dashboard_amount_hide
            ),
            // 不压 alpha：卡右端（渐变变浅处）85% 白只有 2.57:1，纯白才到 2.99:1，
            // 这是个可点控件，不能再往下让
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun QuickActionsCard(
    onNavigateToAddBill: () -> Unit,
    onNavigateToLife: () -> Unit,
    onNavigateToFitness: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // 快捷卡直达创建动作：记账、目标与纪念日。
            QuickActionButton(Icons.Outlined.AddCircle, stringResource(R.string.dashboard_quick_bill), AccentOrange, onNavigateToAddBill)
            QuickActionButton(Icons.Outlined.Flag, stringResource(R.string.dashboard_quick_goal), StatusHeld, onNavigateToLife)
            QuickActionButton(Icons.Outlined.Celebration, stringResource(R.string.dashboard_quick_anniversary), ModuleLife, onNavigateToLife)
            // 健身与「记账 / 目标 / 纪念日」并列为第四个快捷动作：它是本次新增的唯一
            // 有独立二级页的模块，放在这里比藏进设置页更容易被发现。
            QuickActionButton(Icons.Outlined.FitnessCenter, stringResource(R.string.fitness_entry), ModuleFitness, onNavigateToFitness)
        }
    }
}

@Composable
private fun QuickActionButton(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(MaterialTheme.shapes.large)
                .background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun BudgetAlertCard(
    state: DashboardState,
    /**
     * 点卡片的去向：进预算页，并带上这条预警自己的周期。
     *
     * 早前这里接的是「去账单页」，既不显示预算规则、也看不到阈值与剩余；
     * 周/年预算的预警点进去还会落在月页签上，等于找不到那条预警。
     */
    onNavigateToBudget: (BudgetPeriod) -> Unit = {},
    amountsHidden: Boolean = false
) {
    val status = state.budgetStatus
    if (!state.budgetReminderEnabled || status == null) return

    val context = androidx.compose.ui.platform.LocalContext.current
    val label = budgetLabel(context, status, state.bookNames)
    // 三态：充足绿 / 达阈值橙 / 超支红。
    // 隐私态用固定的信息蓝：不跟主题色走（换主题可能变橙撞预警），也不用灰（首页一堆白卡里显脏）
    val accent = when {
        amountsHidden -> InfoBlue
        status.isOver -> ErrorLight
        status.reachedThreshold -> AccentOrange
        else -> StatusActive
    }
    AlertCard(
        // 充足态配警示三角会自相矛盾：正常与隐私态用小猪（存钱罐），达阈值/超支才用警示
        icon = if (!amountsHidden && (status.isOver || status.reachedThreshold)) {
            Icons.Outlined.Warning
        } else {
            Icons.Outlined.Savings
        },
        accent = accent,
        onClick = { onNavigateToBudget(status.budget.periodEnum) }
    ) {
        BudgetAlertBody(status, label, accent, amountsHidden)
    }
}

@Composable
private fun BudgetAlertBody(
    status: BudgetProgress,
    label: String,
    accent: Color,
    amountsHidden: Boolean
) {
    // 方案 B（2026-11-05 定案）+ 定高打磨（2026-11-06）：整卡恒两行——
    // 「预算名 · 状态 + 缩写数字」/「金额进度胶囊」，四态（超支 / 达阈值 /
    // 隐私超支 / 隐私充足）行数与行框完全一致，卡高不随状态跳变。定高支点：
    // 行一行框钉 20sp + dp 下限；进度胶囊隐私态只画轨道不画填充（填充比例
    // 本身也是信息，遮罩下不能漏），min 高度两态一致。
    //
    // 行一是**单段文字**（标签 + 数字同串、基线天然对齐）并开 TextAutoSize：
    // 英文长标签（"This Month Total · over by"）加数字一行放不下时整行自动缩
    // 字号（12sp → 最低 9sp），标签永远完整不截断（2026-11-06 真机反馈）；
    // 行框钉 20sp，缩字号不改变卡高。数字 span 用 em 定字号（≈14sp），随整行
    // 等比缩放；隐私态没有数字，只有标签一个 span。
    val context = androidx.compose.ui.platform.LocalContext.current
    val labelText = when {
        // 隐私态超支仍要提示「已超支」，但用不带 by 的定性措辞（下一行没有金额）
        status.isOver && amountsHidden ->
            stringResource(R.string.budget_alert_label_over_masked, label)
        status.isOver -> stringResource(R.string.budget_alert_label_over, label)
        amountsHidden -> label
        else -> stringResource(R.string.budget_alert_label_used, label)
    }
    BasicText(
        text = buildAnnotatedString {
            // 隐私态标签用更实的字色（详见下方 when 分支的历史注释）
            val labelColor = if (amountsHidden) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            withStyle(SpanStyle(color = labelColor)) {
                append(labelText)
            }
            if (!amountsHidden) {
                withStyle(
                    SpanStyle(
                        color = accent,
                        fontSize = (TypeScale.titleS.value / 12f).em
                    )
                ) {
                    append("  ")
                    append(
                        if (status.isOver) {
                            WidgetData.formatMoneyCompact(context, status.spent - status.limit)
                        } else {
                            "${status.usedPercent}%"
                        }
                    )
                }
            }
        },
        style = MaterialTheme.typography.bodySmall.copy(
            lineHeight = 20.sp,
            lineHeightStyle = BudgetCardLineHeightStyle,
            fontFeatureSettings = "tnum"
        ),
        // 自适应下限 9sp：再小的场景（超长账本名 + 长金额）由省略号诚实兜底
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.heightIn(min = 20.dp)
    )
    BudgetProgressChip(status, accent, amountsHidden)
}

@Composable
@Suppress("LongMethod")
internal fun AnniversariesCard(state: DashboardState, onNavigateToLife: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    if (state.anniversaryCount <= 0) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 不画卡片自己的标题行（图标 + 标题 + 条数 + 「生活 >」）：
            // 卡里显示的本来就是纪念日本身，再套一层同名标题是重复信息。
            val first = state.upcomingAnniversaries.firstOrNull()
            if (first != null) {
                val daysUntil = first.daysUntil
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(first.typeIcon.tint.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = first.typeIcon.imageVector,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = first.typeIcon.tint
                            )
                        }
                        Column {
                            Text(
                                first.displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                DateUtils.formatDisplayDate(context, first.solarDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusChip(
                        text = when (first.displayMode) {
                            "COUNT_DOWN" -> if (daysUntil == 0) {
                                stringResource(R.string.dashboard_today)
                            } else if (daysUntil > 0) {
                                pluralStringResource(R.plurals.dashboard_days_until, daysUntil, daysUntil)
                            } else {
                                pluralStringResource(R.plurals.dashboard_days_passed, -daysUntil, -daysUntil)
                            }
                            else -> if (first.daysSince == 0) {
                                stringResource(R.string.dashboard_today)
                            } else {
                                pluralStringResource(R.plurals.dashboard_days_passed, first.daysSince, first.daysSince)
                            }
                        },
                        color = when {
                            daysUntil == 0 -> AccentOrange; daysUntil in 1..7 -> ModuleLife; daysUntil in 8..30 -> Amber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (state.anniversaryCount > 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.dashboard_anniversaries_more, state.anniversaryCount - 1),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onNavigateToLife)
                    )
                }
            } else {
                Text(stringResource(R.string.dashboard_no_anniversaries), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onNavigateToLife))
            }
        }
    }
}

@Composable
internal fun HabitTodayCard(
    state: DashboardState,
    onNavigateToLife: () -> Unit,
    onHabitCheckIn: (Long) -> Unit
) {
    if (state.habitTotal == 0) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(com.palmnote.ui.theme.ModuleLife.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = com.palmnote.ui.theme.ModuleLife, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            stringResource(R.string.dashboard_habit_today_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(R.string.dashboard_habit_today_progress, state.habitChecked, state.habitTotal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                JumpCapsule(
                    label = stringResource(R.string.dashboard_habit_go_all),
                    color = com.palmnote.ui.theme.ModuleLife,
                    onClick = onNavigateToLife
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            state.habitRows.take(4).forEach { row ->
                HabitCheckRow(row = row, onCheckIn = onHabitCheckIn)
            }
        }
    }
}

@Composable
private fun HabitCheckRow(row: HabitTodayRow, onCheckIn: (Long) -> Unit) {
    // 打卡模板天生是「每天」一次，原来的周/月频率标签在生活模板上没有对应字段，
    // 统一显示「每天」——保留这一行也让行高与原来一致
    val periodLabel = stringResource(R.string.dashboard_habit_period_daily)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(row.tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(com.palmnote.ui.life.iconFor(row.iconKey), null, tint = row.tint, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.widthIn(max = 180.dp)) {
                Text(row.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(periodLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (row.isCheckedToday) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(R.string.dashboard_habit_checked),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(com.palmnote.ui.theme.ModuleLife)
                    .clickable { onCheckIn(row.templateId) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    stringResource(R.string.dashboard_habit_check),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
internal fun SubscriptionCard(state: DashboardState, onNavigateToLife: () -> Unit) {
    val subs = state.upcomingSubscriptions
    if (subs.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        stringResource(R.string.dashboard_card_subscription),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.dashboard_subscription_due_count, subs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            subs.forEach { sub ->
                SubscriptionRow(sub = sub, onNavigateToLife = onNavigateToLife)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dashboard_subscription_hint, subs.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubscriptionRow(sub: com.palmnote.domain.model.SubscriptionDueItem, onNavigateToLife: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(com.palmnote.ui.theme.ModuleLife.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Refresh, null, tint = com.palmnote.ui.theme.ModuleLife, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.widthIn(max = 160.dp)) {
                Text(sub.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.dashboard_subscription_price, sub.priceText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (sub.daysLeft <= 0) stringResource(R.string.dashboard_today)
                       else pluralStringResource(R.plurals.dashboard_days_until, sub.daysLeft, sub.daysLeft),
                style = MaterialTheme.typography.labelSmall,
                color = if (sub.daysLeft <= 0) com.palmnote.ui.theme.AccentOrange else com.palmnote.ui.theme.ModuleLife
            )
            JumpCapsule(
                label = stringResource(R.string.dashboard_card_subscription),
                color = com.palmnote.ui.theme.ModuleLife,
                onClick = onNavigateToLife
            )
        }
    }
}

@Composable
internal fun TodayCard(state: DashboardState, onNavigateToLife: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // 不包 remember：跨午夜后靠数据变化触发的重组重算星期，跟 VM 的 dayTick 对齐
    val weekDay = getWeekDay(context)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    DateUtils.formatDisplayFullDate(context, System.currentTimeMillis()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(weekDay, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.dashboard_recorded), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val recorded = state.anniversaryCount
                Text(
                    pluralStringResource(R.plurals.dashboard_items_recorded, recorded, recorded),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusHeld
                )
                Spacer(modifier = Modifier.height(4.dp))
                JumpCapsule(
                    label = stringResource(R.string.nav_life),
                    color = ModuleLife,
                    onClick = onNavigateToLife
                )
            }
        }
    }
}

@Composable
internal fun AlertCard(
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    // 卡面统一纯白实底：首页所有卡同一套白面，告警色只放在图标、数字、进度条与胶囊上。
    // 必须是**不透明实底**——首页背景带纹理，surface 上叠 alpha 会得到一块「看不出是卡」的
    // 淡色区域，内容像浮在页面上；描边与首页其他卡一致用 outlineVariant，1dp 只负责收边。
    val container = MaterialTheme.colorScheme.surface
    // 卡面本身不可点（与首页其它卡一致：没有点击波纹，入口在右侧胶囊）：
    // 此前做成整卡可点会带 press 波纹，和别的卡不是一套手感
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            // 分隔线跟图标同高：卡高由内容决定，不写死整卡高度
            Box(Modifier.width(1.dp).height(40.dp).background(accent.copy(alpha = 0.22f)))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content
            )
            JumpCapsule(
                // 卡片上的入口用短文案：英文页标题是「Budget Management」，
                // 放在胶囊里会挤掉正文宽度（文本区从 172dp 掉到 121dp）
                label = stringResource(R.string.budget_card_action),
                color = accent,
                onClick = onClick
            )
        }
    }
}

@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod", "LongParameterList")
internal fun CardManagementDialog(
    allConfigs: List<DashboardCardConfig>,
    budgetChoices: List<BudgetProgress>,
    bookNames: Map<Long, String>,
    currentBudget: BudgetProgress?,
    onToggle: (CardType) -> Unit,
    onColorChange: (CardType, String?) -> Unit,
    onBudgetTargetChange: (String?, String?, String?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var showColorPicker by remember { mutableStateOf(false) }
    var showBudgetPicker by remember { mutableStateOf(false) }
    val presetColors = listOf(
        "#0891B2" to ModuleHome,
        "#2A6BAB" to ModuleItem,
        "#34A853" to StatusHeld,
        "#FF8C42" to AccentOrange,
        "#C2185B" to ModuleLife,
        "#FFCA28" to Color(0xFFFFCA28),
        "#EF5350" to Color(0xFFEF5350),
        "#29B6F6" to Color(0xFF29B6F6)
    )

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dashboard_card_manage), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 520.dp)
            ) {
                allConfigs.forEach { config ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(config.type) }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (config.type) {
                                CardType.NET_WORTH -> stringResource(R.string.dashboard_card_net_worth)
                                CardType.QUICK_ACTIONS -> stringResource(R.string.dashboard_card_quick_actions)
                                CardType.BUDGET_ALERT -> stringResource(R.string.dashboard_card_budget_alert)
                                CardType.ANNIVERSARIES -> stringResource(R.string.dashboard_card_anniversaries)
                                CardType.TODAY -> stringResource(R.string.dashboard_card_today)
                                CardType.VAULT -> stringResource(R.string.dashboard_card_vault)
                                CardType.HABIT_TODAY -> stringResource(R.string.dashboard_card_habit_today)
                                CardType.SUBSCRIPTION -> stringResource(R.string.dashboard_card_subscription)
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (config.type == CardType.NET_WORTH) {
                                val cardColor = config.customColor?.toComposeColor() ?: ModuleHome
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(cardColor)
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape)
                                        .clickable { showColorPicker = !showColorPicker }
                                )
                            }
                            // 预算卡的「选题材」入口：设置图标（不是色块圆——那是配色样本的形态），
                            // 点开在下一行展开选择面板
                            if (config.type == CardType.BUDGET_ALERT && config.visible) {
                                // 用裸图标而不是 IconButton：M3 IconButton 会强制 48dp 最小触达，
                                // 把这一行撑得比其它行高；32dp 与右侧胶囊入口同口径
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { showBudgetPicker = !showBudgetPicker },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.dashboard_budget_pick),
                                        tint = if (showBudgetPicker) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            CapsuleSwitch(
                                checked = config.visible,
                                onCheckedChange = { onToggle(config.type) },
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (showBudgetPicker && config.type == CardType.BUDGET_ALERT && config.visible) {
                        BudgetTargetPicker(
                            config = config,
                            choices = budgetChoices,
                            bookNames = bookNames,
                            currentBudget = currentBudget,
                            onSelect = onBudgetTargetChange
                        )
                    }

                    if (showColorPicker && config.type == CardType.NET_WORTH) {
                        InlineColorPicker(
                            presetColors = presetColors,
                            selectedColor = config.customColor,
                            onColorSelected = { color ->
                                onColorChange(CardType.NET_WORTH, color)
                            },
                            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )
}


@Composable
private fun JumpCapsule(label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(color.copy(alpha = 0.08f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            // 纵向触达从约 22dp 提到 32dp：6 处卡片的主导航入口，误触重灾区；
            // 不上 48dp 是为了不让卡片头部被撑高
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = color, modifier = Modifier.size(14.dp))
    }
}
