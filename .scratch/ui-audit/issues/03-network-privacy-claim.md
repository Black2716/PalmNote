# 隐私说明把“本地优先”说成“无网络权限/全程不联网”

**Priority:** P2   · **Status:** needs-triage
Area: 首次启动 / 隐私说明 / 权限

## 位置与触发

首次启动安全须知、隐私说明页。用户阅读“全程不联网”“应用未声明网络权限”等承诺。

## 预期与实际

- 预期：区分个人记录的本地存储与应用可访问网络的功能，并说明网络资源用途。
- 实际：中英文引导和隐私页仍声称无网络权限/没有联网能力；当前 Manifest 声明 `INTERNET`，用于按需下载动作演示视频。

## 影响

权限与隐私描述不一致，影响用户对隐私承诺的信任。**本问题不声称个人记录会被上传**；本轮未发现上传证据，也未做流量分析。

## 证据

- 当前 APK 安全须知：onboarding-zh-05.png（本机审计证据，未提交）
- [中英文引导资源](../../../app/src/main/res/values-zh/strings.xml#L867-L868)
- [Manifest 权限声明](../../../app/src/main/AndroidManifest.xml#L5-L18)
- [隐私说明 UI](../../../app/src/main/java/com/palmnote/ui/settings/AboutScreen.kt#L396-L400)
- [设计规范对应段落](../../../docs/design-spec.md#L1182-L1186)

验证方式：当前 APK 文案实测 + Manifest/UI 源码静态核对。
