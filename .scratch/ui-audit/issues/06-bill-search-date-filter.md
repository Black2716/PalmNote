# 搜索账单仍受当前选中日的隐式过滤

**Priority:** P2   · **Status:** needs-triage
Area: 账单 → 搜索

## 触发

账单页当前选中日期为某日，打开搜索并搜索另一日期的商户或备注。

## 预期与实际

- 预期：搜索展示当前账本范围内所有匹配项；日期条件应由用户明确选择。
- 实际：搜索数据源为不限日期的 DAO 查询，但列表继续按保留的 `selectedDay` 过滤；搜索界面隐藏日历，用户看不到仍生效的日期条件。过滤比较日号可能使跨月同日数据混入，同时隐藏其他日号的匹配结果。

## 影响

用户可能漏掉真实存在的搜索结果，误认为记录不存在。

## 证据

- [BillScreen 搜索与列表过滤](../../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L97-L113)
- [列表选日过滤](../../../app/src/main/java/com/palmnote/ui/bills/BillScreen.kt#L398-L402)
- [BillViewModel 搜索查询](../../../app/src/main/java/com/palmnote/ui/bills/BillViewModel.kt#L297-L315)
- [DAO 搜索](../../../core/src/main/java/com/palmnote/data/db/dao/BillDao.kt#L330-L331)

验证方式：源码静态核对；尚未在当前 APK 造跨日期记录并复现。
