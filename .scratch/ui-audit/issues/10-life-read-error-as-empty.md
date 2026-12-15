# 生活记录读取失败可能被呈现为真实空数据

**Priority:** P2   · **Status:** needs-triage
Area: 生活首页、单日回读、模板管理

## 触发

相关 DAO/数据流首次加载尚未返回或读取异常时。

## 预期与实际

- 预期：区分加载、真实无记录、读取失败，并提供合理恢复/重试方式。
- 实际：若干 ViewModel 把异常回退为空列表；页面随后根据空列表显示空态，无法表达“数据暂时读不到”。模板管理也把错误回退为空分组。

## 影响

已有记录或模板可能看起来像消失；当前页面没有明显错误提示或重试入口。异常是否可由实际存储/迁移场景触发需另行验证。

## 证据

- [首页数据回退](../../../app/src/main/java/com/palmnote/ui/life/LifeCalendarViewModel.kt#L84-L98)
- [首页加载/空状态分支](../../../app/src/main/java/com/palmnote/ui/life/LifeScreen.kt#L347-L354)
- [单日回读初始与错误回退](../../../app/src/main/java/com/palmnote/ui/life/LifeDayReadViewModel.kt#L33-L43)
- [单日空态](../../../app/src/main/java/com/palmnote/ui/life/LifeDayReadScreen.kt#L89-L108)
- [模板管理回退与列表](../../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageViewModel.kt#L65-L83)、[screen](../../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageScreen.kt#L102-L160)

验证方式：源码静态检查；没有异常注入或数据库故障实测。
