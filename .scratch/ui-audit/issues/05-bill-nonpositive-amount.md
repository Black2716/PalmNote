# 账单保存路径缺少金额必须大于零的校验

**Priority:** P1   · **Status:** needs-triage
Area: 账单 → 记一笔 / 编辑账单

## 触发

新增或编辑账单时输入 `0` 或负金额并保存。

## 预期与实际

- 预期：拒绝非正金额，并在金额字段提示纠正。
- 实际：保存前只拒绝空值或解析失败；`Money.parse` 可以解析零与负数，解析值未经正数校验即进入账单实体和钱包余额调整。

## 影响

负支出会反向增加钱包余额，并扭曲支出统计；零金额记录也可能污染账单列表及统计口径。

## 证据

- [金额字段](../../../app/src/main/java/com/palmnote/ui/bills/AddBillScreen.kt#L212-L223)
- [saveBill 校验与金额构造](../../../app/src/main/java/com/palmnote/ui/bills/BillViewModel.kt#L577-L631)
- [Money.parse 接受 BigDecimal 数值](../../../core/src/main/java/com/palmnote/domain/model/Money.kt#L39-L50)
- [钱包余额调整](../../../app/src/main/java/com/palmnote/data/repository/BillRepositoryImpl.kt#L176-L184)

验证方式：源码路径静态确认；当前 APK 已走通正数保存，但 adb 数字键盘负数输入不可靠，**未声称已在设备端成功保存负数**。建议补一条隔离包运行验证。
