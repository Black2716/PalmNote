# 引导错误声称备份密码是强制设置

**Priority:** P1   · **Status:** needs-triage
Area: 首次启动 / 备份与恢复 / 安全说明

## 位置与触发

首次启动 → 安全须知 → 备份设置 → 创建备份。用户看到“导出备份会强制设置至少 6 位密码”后，未设置密码直接创建备份。

## 预期与实际

- 预期：说明备份密码是可选项，并明确不设密码会生成未加密/明文备份及其风险。
- 实际：引导说密码“强制”设置；备份页面和创建路径允许密码为空，并提示未设置时备份不加密。

## 影响

用户可能以为备份必然加密，因而把敏感数据以未加密文件保存或分享。

## 证据

- 当前 APK 安全须知实测截图：onboarding-zh-05.png（本机审计证据，未提交）
- [中文引导资源](../../../app/src/main/res/values-zh/strings.xml#L873-L874)
- [备份 UI 密码处理](../../../app/src/main/java/com/palmnote/ui/backup/BackupScreen.kt#L395-L405)
- [备份创建处理](../../../app/src/main/java/com/palmnote/ui/backup/BackupViewModel.kt#L133-L139)
- [设计规范](../../../docs/design-spec.md#L1385-L1389)

验证方式：当前 APK 引导实测 + 当前备份 UI/创建逻辑静态核对；本轮未生成备份文件。

## 分类

安全说明与实现不一致；具有独立数据暴露风险。
