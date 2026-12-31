# 重新提交审核说明（v2.0.0）

本文件说明本次重新提交的完整整改。除逐条回应审核意见外，另按 [应用市场审核指南](https://docs.halo.run/developer-guide/app-store/app-review-guidelines)（`review-guidelines-v2026.09.07`）**全部条款**重新自查，逐条结果见 [COMPLIANCE.md](./COMPLIANCE.md)，实机证据见 [ACCEPTANCE.md](./ACCEPTANCE.md)。

## 一、对应审核意见的整改

| 审核意见 | 条款 | 整改结果 |
| --- | --- | --- |
| 自有 Java 代码使用 Halo 保留的 `run.halo` 命名空间 | 审核意见 1 | 基包与 Gradle `group` 为 `xyz.zzrbk.halo.cleanupbanner`；源码目录、`META-INF/plugin-components.idx` 同步；自定义 API group 为 `console.api.cleanup.zzrbk.xyz`。JAR 内无任何 `run.halo.*` 自有类。 |
| 仅拼接固定自评文案，功能过于简单 | 4.2 最小功能 | 从「前台显示一段文案」重做为**跨文章状态管理工作台**，形成标注 → 后台清单/统计 → 前台展示闭环，详见下节。 |
| README「新增一种自评项」重复 | 改进建议 1 | 删除重复段落，改为「自定义与扩展」说明三层自定义方式。 |
| README「验证」一节 AI 辅助提醒 | 改进建议 2 | 改为面向用户的「功能与兼容性验证」，说明已验证功能、版本范围与主题兼容要求。 |

## 二、4.2 的实质整改：用户可操作的主场景

上一版虽有汇总接口，但后台没有页面，用户需手动拼 URL 才能看到 JSON，容易被判定为「堆接口而非形成独立使用场景」。2.0.0 把聚合能力做成真正可点开就用的功能：

1. **后台「待完善文章」工作台**：官方 `plugin:self:tabs:create` 扩展点，位于插件详情页；顶部计数统计（匹配文章数、各完善程度、各标注项），中部按标注项与完善程度筛选，列表含标题、状态徽标、标注标签、作者说明摘要、修改时间，以及跳转文章编辑页与前台文章页的链接；含加载中、空状态、错误提示与刷新。
2. **完整闭环**：文章编辑页「设置 → 元数据」逐篇标注 → 工作台集中查看/筛选/统计 → 前台标题下正文上按站点配置展示自评框 → 从工作台直接回编辑页修改。
3. **不可替代性**：在正文开头手写一段说明无法产生全站待完善清单、按状态筛选、跨文章计数统计，也无法让外观由插件设置统一控制。

前端按官方脚手架 `@halo-dev/ui-plugin-bundler-kit` 的 `viteConfig` 构建；因 `requires: ">=2.23.0"` 低于 ESM 门槛，显式使用 `format: "iife"`，产物 `console/main.js` 与 `console/style.css` 由 Gradle 复制进 JAR。Halo 2.23.0 实机确认 `status.entry` 与 `status.stylesheet` 指向这两个资源，Chromium 验证选项卡渲染、筛选交互与编辑跳转均正常，无 JS 异常。

## 三、按全量条款主动清理的风险

审核意见只会摘出部分问题，因此另按指南 1.x–5.x 全部条款自查，清理了以下可能被判定为不符合的实现：

| 条款 | 原风险 | 2.0.0 处理 |
| --- | --- | --- |
| 4.6 / 1.5 / 4.1 | 通过内容处理器向 `post.content` 注入 `<script type="application/ld+json">`，且默认开启 | 移除 JSON-LD 与自造命名空间 `https://cleanup.zzrbk.xyz/ns#`；只保留标签上的 `data-*` 属性 |
| 4.6 / 1.5 | `auto` 配色注入 `<style>` 标签 | 改用内联 CSS `light-dark()` 与 `color-scheme`，不注入样式标签 |
| 4.6 | 异常被吞成空结果且无日志；JSON-LD 相关冗余代码 | 增加 `doOnError` 日志，删除死代码与重复实现 |
| 4.1 | `showStructuredData` 开关未实际控制属性输出 | 开关现在控制 `data-cleanup-*` 四个属性是否输出 |
| 4.5 | 新增后台页面需与 Console 风格一致 | 使用 Halo 共享运行时与中性卡片/表格样式，无陌生控件；浏览器实机验证 |
| 4.2.1 | 通用自定义应优先向上游贡献 | README「自定义与扩展」明确欢迎 PR，并给出贡献规范 |

自查结论：权限（4.3.1）、数据边界（4.3.2）、外部请求（4.3.3）、生命周期（4.3.4）、制品（4.3.5）、性能（2.4）、隐私（5.1）、许可证（5.2）等条款均有实机或文件证据，详见 COMPLIANCE.md。

## 四、修改与新增的文件

| 文件 | 变化 |
| --- | --- |
| `ui/` | 新增前端工程：`src/index.ts` 注册选项卡、`src/views/ReviewList.vue` 工作台、`vite.config.ts`、`package.json` |
| `build.gradle` | 默认版本 2.0.0；新增 `copyUiBundle` 把 IIFE 产物复制进 `build/resources/main/console` |
| `src/main/java/.../CleanupBannerEndpoint.java` | 汇总 `summary` 新增 `flagLabels`；异常降级增加日志 |
| `src/main/java/.../CleanupBannerPostContentHandler.java` | 删除 JSON-LD 与 `<style>` 注入；`auto` 改用 `light-dark()`；结构化属性由开关控制 |
| `src/main/resources/plugin.yaml` | `description` 改为实际功能描述 |
| `src/main/resources/extensions/settings.yaml` | `showStructuredData` 标签与说明更新 |
| `README.md` | 重写主场景、安装（含前端构建）、工作台使用、结构化数据、已知限制与截图 |
| `COMPLIANCE.md` | 新增：全量条款逐条自查表 |
| `docs/review-list.png` | 新增：工作台真实界面截图 |
| `CHANGELOG.md`、`ACCEPTANCE.md` | 更新版本记录与实机验收结果 |

## 五、复现与验证步骤

1. 构建前端：`cd ui && pnpm install && pnpm build`；构建插件：`./gradlew clean build -Pversion=2.0.0`，产物 `build/libs/halo-cleanup-banner-2.0.0.jar`。
2. 在 Halo 2.23.0 后台上传启用，确认版本 2.0.0、状态「已启用」；插件 `status.entry` 指向 `/plugins/cleanup-banner/assets/console/main.js`。
3. 打开插件详情页，可见「待完善文章」选项卡与「展示设置」「自评项」两个设置分组；表单带完整默认值。
4. 打开文章 → 右上角「设置」 → 抽屉底部「元数据」，勾选自评项、选完善程度、填作者说明，点抽屉内「保存」再发布；前台标题下、正文上出现自评框，含徽标、计数与 `data-cleanup-*` 属性，无脚本/样式标签注入。
5. 回到「待完善文章」选项卡：可见统计、筛选、文章清单与跳转链接；切换标注项筛选可观察到列表与空状态变化。
6. 带管理员会话访问 `/apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews?flag=messy&level=wip`，返回文章列表与 `flagCounts`/`levelCounts`/`flagLabels`；匿名访问重定向到登录页，不返回数据。
7. 停用、启用、卸载、重装、重启：前台输出、汇总接口与后台选项卡随插件状态上线/下线，标注值与配置默认值保持一致。

实机验证结果见 `ACCEPTANCE.md`：本地干净 Halo 2.23.0（JDK 21、H2、theme-earth 1.13.1）逐项通过，含 XSS 转义、配置变更、工作台交互、接口筛选统计与生命周期。兼容范围声明为 `>=2.23.0`，更高版本未逐一实机测试。

## 六、审核快照一致性

本次重新提交的应用、版本说明、README 与制品均以 v2.0.0 为准，源码与制品一致；制品 SHA-256 记录在 `ACCEPTANCE.md`。提交后请勿修改应用、版本说明、README 或制品，避免触发 2.1 快照不一致。
