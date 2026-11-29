package com.palmnote.ui.dashboard

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.Json

/** 首页卡片类型。**枚举声明顺序 = 未自定义时的首页卡片排列顺序**（`defaults` 直接按 entries 展开），
 *  调整顺序前先对照卡片管理弹窗的既定排布。
 *  注意：配置按枚举**名字**序列化，改顺序不影响已保存的自定义排列。 */
enum class CardType {
    NET_WORTH,
    QUICK_ACTIONS,
    BUDGET_ALERT,
    ANNIVERSARIES,
    TODAY,
    VAULT,
    HABIT_TODAY,
    SUBSCRIPTION
}

@Stable
@Serializable
data class DashboardCardConfig(
    val type: CardType,
    val visible: Boolean = true,
    val customColor: String? = null,
    /**
     * 预算卡要展示哪条预算（卡片管理里选）。四个字段同进同退：
     * [budgetPeriod] / [budgetScope] 为 null = 自动（最严重 → 使用率最高）；
     * [budgetCategory] 只在 scope = CATEGORY 时有意义，[budgetBookId] 只在 BOOK 时有意义。
     */
    val budgetPeriod: String? = null,
    val budgetScope: String? = null,
    val budgetCategory: String? = null,
    val budgetBookId: Long? = null
) {
    companion object {
        // 默认全部打开：显隐完全由用户在卡片管理里决定，应用不做自作主张的预关
        val defaults: List<DashboardCardConfig> = CardType.entries.map { DashboardCardConfig(it) }

        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }

        fun toJson(configs: List<DashboardCardConfig>): String = json.encodeToString(configs)

        fun fromJson(jsonStr: String): List<DashboardCardConfig> {
            return try {
                // Existing installs may still have the retired item-distribution card in their saved order.
                // Filter it before enum decoding so other card visibility/order preferences survive upgrade.
                val entries = Json.parseToJsonElement(jsonStr) as? JsonArray ?: return defaults
                val currentEntries = JsonArray(entries.filterNot { entry ->
                    (entry as? JsonObject)?.get("type")?.jsonPrimitive?.content == "ASSET_DISTRIBUTION"
                })
                json.decodeFromJsonElement<List<DashboardCardConfig>>(currentEntries)
            } catch (_: Exception) {
                defaults
            }
        }
    }
}
