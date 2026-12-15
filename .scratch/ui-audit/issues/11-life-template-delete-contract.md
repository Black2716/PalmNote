# 自定义模板硬删除行为与设计规范的回收承诺冲突

**Priority:** P2   · **Status:** needs-info
Area: 生活模板管理 / 数据恢复策略

## 触发

模板管理中删除一个已有记录的自定义模板并确认。

## 预期与实际

- 设计规范写明生活记录删除后进入回收站、可以恢复。
- 当前删除确认明确告知模板及其记录会一并删除且不可恢复；仓库实现事务中硬删相关记录和模板。

## 影响与决策需求

这是不可逆的数据策略差异，但界面已作出不可恢复告知。仅凭现有材料无法判断规范过期，还是现行行为偏离产品承诺。因此先作为**产品/规范待确认项**，不直接判为已确认 bug，也不建议未经确认就改变删除行为。

## 证据

- [规范约定](../../../docs/design-spec.md#L1246)
- [删除确认 UI](../../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageScreen.kt#L297-L312)
- [删除动作](../../../app/src/main/java/com/palmnote/ui/life/LifeTemplateManageViewModel.kt#L100-L103)
- [事务硬删除](../../../app/src/main/java/com/palmnote/data/repository/LifeTemplateRepositoryImpl.kt#L31-L43)

验证方式：当前源码与规范静态对照；未执行删除流程。状态等待维护者确认规范是否有效。
