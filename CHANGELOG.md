# 更新日志

## 1.1.0

按应用市场审核意见整改，并把插件从「拼接固定文案」升级为「结构化内容状态管理」。

**审核意见 1：命名空间**

- Java 基包与 Gradle `group` 从 `run.halo.cleanup` 改为 `xyz.zzrbk.halo.cleanupbanner`（开发者自有域名反向命名），源码目录、`META-INF/plugin-components.idx` 与自定义 API group 同步调整。
- 自定义 API 使用 `console.api.cleanup.zzrbk.xyz`，不使用 Halo 官方命名空间。

**审核意见 2：最小功能（4.2）与配置项（4.1）**

- 新增插件设置（`Setting` / `ConfigMap` / `ReactiveSettingFetcher`）：全站开关、标题、引导语、配色、默认折叠、项数量、最后修改时间、结构化数据开关，以及五个自评项的名称/说明/顺序/启用状态。
- 新增结构化标注字段：`cleanup.level`（完善程度）与 `cleanup.note`（作者说明）。
- 渲染改为配置驱动，支持浅色/深色/跟随系统配色、原生 `<details>` 折叠、徽标与计数。
- 输出 `data-cleanup-*` 属性与插件自有命名空间的 JSON-LD（`cleanup:AuthorReview`），供主题与第三方消费。
- 新增跨文章汇总接口 `GET /apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews`，支持 `flag`/`level`/`size` 筛选与计数统计；配最小权限角色模板 `cleanup-banner-role-view-reviews`。
- 安全与稳定性：所有作者输入与设置文案做 HTML/JSON 转义，自定义接口默认仅超管可访问，扫描上限 1000 篇、10 秒超时与空结果降级。

**改进建议**

- 删除 README 中重复出现的「新增一种自评项」段落，改为配置说明。
- README「验证」一节改为面向用户的功能与兼容性说明，移除面向开发过程的 AI 辅助提醒。
- 移除 `theme-snippet.html`：外观改由插件设置控制，不再需要主题片段。

## 1.0.0

首个版本。

- 在文章编辑页「元数据」区提供五种作者自评勾选项，按文章独立保存。
- 通过主题端文章内容处理扩展点把自评框前置到正文之前，安装启用即生效，无需修改主题。
- 内置原创 SVG Logo、README、验收记录与 MIT 许可证。
- 不收集数据、不申请额外权限、不连接外部服务。
