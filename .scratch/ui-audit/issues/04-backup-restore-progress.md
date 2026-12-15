# 整库恢复进行中缺少可见进度和返回阻断

**Priority:** P2   · **Status:** needs-triage
Area: 设置 → 数据与备份 → 恢复

## 触发

选择备份并确认恢复后，在整库替换仍进行时观察页面及顶栏返回按钮。

## 预期与实际

- 预期：整库替换期间显示明确的阻塞进度，降低“卡死”误判，并防止意外离开关键操作。
- 实际：恢复状态开启后确认框关闭；进度 UI 只在 `!isRestoring` 时渲染，恢复状态下不显示；返回按钮未随恢复状态禁用。ViewModel 注释描述了需要全屏阻断 UI，但页面没有使用已导入的 `BlockingProgressDialog`。

## 影响

用户可能误以为操作无响应或离开页面。离开后恢复是否中断、是否影响数据完整性仍需运行时测试，本问题不预断具体后果。

## 证据

- [BackupScreen.kt](../../../app/src/main/java/com/palmnote/ui/backup/BackupScreen.kt#L201-L237)
- [恢复进度渲染条件](../../../app/src/main/java/com/palmnote/ui/backup/BackupScreen.kt#L293-L298)
- [恢复 ViewModel](../../../app/src/main/java/com/palmnote/ui/backup/BackupViewModel.kt#L299-L307)

验证方式：当前源码静态检查；本轮未运行 SAF 备份恢复流程。
