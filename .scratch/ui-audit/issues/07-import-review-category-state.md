# 导入复核更改分类后，分类未识别状态可能残留且筛选视图不一致

**Priority:** P2   · **Status:** needs-triage
Area: 账单导入 → 待复核

## 触发

对 `categoryResolved = false` 的导入账单选择一个具体分类，再切换“待复核”和“全部”。

## 预期与实际

- 预期：已选择分类后清除对应复核原因；所有列表筛选应显示一致状态。
- 实际：分类选择回调更新 `category`，未更新 `categoryResolved`；待复核逻辑仍可能认为分类未识别。另一方面，“全部”视图计算原因时不传 `categoryResolved`，会使用默认值，可能不显示相同警示。

## 影响

同一导入行在不同筛选视图呈现不一致；用户完成修正后仍可能被拦在复核状态，或错过待处理提示。

## 证据

- [分类选择回调](../../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L1417-L1422)
- [待复核行计算](../../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L1823-L1830)
- [全部列表复核原因](../../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L2411-L2417)
- [ImportReviewFlags](../../../app/src/main/java/com/palmnote/ui/bills/ImportReviewFlags.kt#L26-L37)

验证方式：源码静态检查；尚未导入真实样例文件运行复现。
