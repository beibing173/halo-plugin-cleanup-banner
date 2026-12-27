# 重新提交审核说明（v1.1.0）

本文件对应应用市场审核意见逐条说明整改内容，可随重新提交一并附上。

## 一、对应审核意见的整改

| 审核意见 | 条款 | 整改结果 |
| --- | --- | --- |
| 自有 Java 代码使用 Halo 保留的 `run.halo` 命名空间 | 审核意见 1 | 基包与 Gradle `group` 改为 `xyz.zzrbk.halo.cleanupbanner`；源码目录与构建生成的 `META-INF/plugin-components.idx` 同步更新；自定义 API group 为 `console.api.cleanup.zzrbk.xyz`。JAR 内已无任何 `run.halo.*` 自有类。 |
| 仅拼接固定自评文案，功能过于简单 | 4.2 最小功能 | 升级为结构化内容状态管理：可配置的自评项与展示、结构化标注字段、主题可消费的结构化数据、跨文章汇总查询接口，详见下节。 |
| README「新增一种自评项」重复 | 改进建议 1 | 删除重复段落，改为「插件设置」一节说明通过配置页编辑文案与启用状态。 |
| README「验证」一节 AI 辅助提醒 | 改进建议 2 | 改为面向用户的「功能与兼容性验证」，说明已验证功能、Halo 版本范围与主题兼容要求。 |

## 二、新增的实质功能（对应 4.2 / 4.1）

这些能力无法靠「在正文开头手写相同内容」实现，也是本次整改的重点：

1. **结构化标注**：五个布尔自评项之外新增 `cleanup.level`（完善程度）与 `cleanup.note`（作者说明），值写入 `post.metadata.annotations`，可查询、可统计、可跨文章聚合。
2. **站点级配置**：通过官方 `Setting` / `ConfigMap` / `ReactiveSettingFetcher` 提供 8 项展示配置与 5 项自评项定义（名称、说明、顺序、启用状态），带完整默认值与缓存；无需改代码或主题。
3. **配置驱动渲染**：浅色/深色/跟随系统配色、原生折叠、徽标、项数量、最后修改时间、结构化数据开关，全站统一外观，与主题模板无关。
4. **结构化数据输出**：`data-cleanup-*` 属性与插件自有命名空间的 JSON-LD（`cleanup:AuthorReview`），供主题或第三方按数据方式消费。
5. **跨文章汇总接口**：`GET /apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews`，按 `flag`/`level`/`size` 筛选并返回各项计数统计；只读、仅超管默认可访问，附最小权限角色模板（仅 `reviews` 的 `list`）。

安全与稳定性：作者输入与设置文案全部做 HTML/JSON 转义；接口有 1000 篇扫描上限、10 秒超时与空结果降级，不参与前台文章渲染；无外部请求、无定时任务、无数据采集；停用/卸载后接口与渲染立即下线。

## 三、修改与新增的文件

| 文件 | 变化 |
| --- | --- |
| `build.gradle` | `group` 改为自有命名空间，默认版本 1.1.0 |
| `src/main/java/xyz/zzrbk/halo/cleanupbanner/*` | 迁移并重写：内容处理器（配置驱动）、设置值对象、汇总接口 |
| `src/main/resources/plugin.yaml` | 新增 `settingName`、`configMapName`、`repo`，更新 description |
| `src/main/resources/extensions/settings.yaml` | 新增：general / items 两组设置表单 |
| `src/main/resources/extensions/annotation-setting.yaml` | 新增完善程度与作者说明字段 |
| `src/main/resources/extensions/role-template.yaml` | 新增：汇总接口最小权限角色模板 |
| `README.md` | 重写功能、设置、结构化数据、汇总接口、兼容性说明；修复重复段落与 AI 提醒 |
| `CHANGELOG.md`、`ACCEPTANCE.md` | 更新版本记录与实机验收结果 |
| `docs/settings-general.png`、`docs/settings-items.png` | 新增：插件设置页真实界面截图 |
| `theme-snippet.html` | 删除（外观改由设置控制） |

## 四、复现与验证步骤

1. 构建：`./gradlew clean build -Pversion=1.1.0`，产物 `build/libs/halo-cleanup-banner-1.1.0.jar`。
2. 在 Halo 2.23.0 后台「插件」上传并启用，确认版本 1.1.0、状态「已启用」。
3. 打开插件详情页，可见「展示设置」「自评项」两个分组与「权限模板：查看自评汇总」；表单带完整默认值，修改标题、配色、启用状态后保存，前台立即生效（截图见 `docs/`）。
4. 打开文章 → 右上角「设置」 → 抽屉底部「元数据」，勾选自评项、选完善程度、填作者说明，点抽屉内「保存」再发布；前台标题下、正文上出现自评框，含徽标、计数、`data-cleanup-*` 与 JSON-LD。
5. 带管理员会话访问 `/apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews?flag=messy&level=wip`，可得到文章列表与 `flagCounts`/`levelCounts`；匿名访问被重定向到登录页，不返回数据。
6. 停用、启用、卸载、重装：前台输出与汇总接口随插件状态上线/下线，文章标注值与配置默认值在重装后保持一致。

实机验证结果见 `ACCEPTANCE.md`：本地干净 Halo 2.23.0（JDK 21、H2、theme-earth 1.13.1）逐项通过，含 XSS 转义、配置变更、接口筛选统计与生命周期。兼容范围声明为 `>=2.23.0`，更高版本未逐一实机测试。

## 五、审核快照一致性

本次重新提交的应用、版本说明、README 与制品均以 v1.1.0 为准，源码与制品一致；制品 SHA-256 记录在 `ACCEPTANCE.md`。
