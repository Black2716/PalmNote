# 导入批次撤销可中途取消，可能留下无续做入口的部分结果

**Priority:** P2   · **Status:** needs-triage
Area: 导入结果 → 撤销本次导入

## 触发

导入多条账单后启动“撤销本次导入”，在处理中取消。

## 预期与实际

- 预期：撤销作为原子批次完成，或明确展示部分撤销结果并提供继续/重试入口。
- 实际：撤销逐条调用各自删除事务；取消处理会把状态重置为 `IDLE`，结果页随即消失。处理中还复用了“正在导入”文案。

## 影响

已处理项目进入回收站、未处理项目仍留在账本；用户可能无法判断批次部分完成状态，且没有直接续做入口。

## 证据

- [撤销 UI 状态和进度](../../../app/src/main/java/com/palmnote/ui/bills/BillImportScreen.kt#L320-L332)
- [取消状态处理](../../../app/src/main/java/com/palmnote/ui/bills/BillImportViewModel.kt#L114-L122)
- [撤销逐条循环](../../../app/src/main/java/com/palmnote/ui/bills/BillImportViewModel.kt#L574-L595)
- [逐条删除事务](../../../app/src/main/java/com/palmnote/data/repository/BillRepositoryImpl.kt#L187-L193)

验证方式：源码静态检查；未在当前 APK 导入多条数据并取消撤销。
