# 健身统计月视图日期热力格触摸高度为 32dp

**Priority:** P2   · **Status:** needs-triage
Area: 健身 → 统计 → Month

## 触发

统计页切到 Month，点选某一日期格查看当天训练数据。

## 预期与实际

- 预期：日期格有足够容错的触摸区域，密集月份网格不易误触。
- 实际：月视图的可点日期格高度为 32dp，七列排列；健身其他热力格已有至少 48dp 的尺寸和相关测试，但对应测试没有覆盖 `MonthHeatCell`。

## 影响

相邻日期触控区域紧凑，手指较粗或灵活性受限时容易点错日。实际误触率需设备评估。

## 证据

- [月视图格子布局](../../../app/src/main/java/com/palmnote/ui/fitness/FitnessStatsScreen.kt#L79-L87)
- [MonthHeatCell](../../../app/src/main/java/com/palmnote/ui/fitness/FitnessStatsScreen.kt#L604-L620)
- [现有尺寸测试覆盖范围](../../../app/src/test/java/com/palmnote/ui/fitness/FitnessStatsAccessibilityLayoutTest.kt#L37-L80)

验证方式：源码静态尺寸核对 + 测试范围检查；未做手指触控实测。
