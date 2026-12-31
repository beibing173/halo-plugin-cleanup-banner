# 发布验收记录（v2.0.0）

依据官方[插件发布验收清单]与[应用市场审核指南]自查，以下仅记录本次实际执行并观察到的结果，未执行的项目明确标注。整改对应关系见 [RESUBMISSION.md](./RESUBMISSION.md)，全量条款自查见 [COMPLIANCE.md](./COMPLIANCE.md)。

```
Repository: https://github.com/beibing173/halo-plugin-cleanup-banner
Plugin version: 2.0.0
Halo versions tested: 2.23.0（声明范围 >=2.23.0 的最低版本；更高版本未测）
Clean install: pass
Upgrade from: 1.x 标注数据兼容（验证卸载后重装，未做覆盖安装实机升级；标注存于文章元数据，无迁移逻辑）
Commands run: cd ui && pnpm install && pnpm build
              ./gradlew clean build -Pversion=2.0.0
              jar tf build/libs/halo-cleanup-banner-2.0.0.jar
              unzip -p build/libs/halo-cleanup-banner-2.0.0.jar plugin.yaml
              unzip -p build/libs/halo-cleanup-banner-2.0.0.jar META-INF/plugin-components.idx
              sha256sum build/libs/halo-cleanup-banner-2.0.0.jar
Roles and dependency states checked: 匿名访客访问文章页与汇总接口；插件启用/停用/卸载/重装/重启；
                                     自定义接口角色模板与最小权限；Console 工作台选项卡
Known limitations: 自评框随 post.content 渲染，位于 article#content 内、正文之前；
                   少数不按标准方式渲染正文的主题需自行适配；
                   auto 配色依赖浏览器对 CSS light-dark() 的支持
Artifact path and SHA-256: build/libs/halo-cleanup-banner-2.0.0.jar
                           247de9e2ef1817c3b1060b040a562e89efa75105dffdea07060364034f7af9a8
```

## 构建与制品

- 前端 `pnpm build` 输出 `ui/build/dist/main.js` 与 `style.css`；`./gradlew clean build -Pversion=2.0.0` 通过，`copyUiBundle` 将其复制到 `build/resources/main/console` 并随 JAR 打包。
- 产物文件名、Gradle 项目版本、JAR 内 `spec.version` 三处均为 `2.0.0`。
- JAR 根目录含 `plugin.yaml`、`logo.svg`、`extensions/annotation-setting.yaml`、`extensions/settings.yaml`、`extensions/role-template.yaml`、`console/main.js`、`console/style.css`、`META-INF/plugin-components.idx` 与编译后的 class。
- 前端构建使用官方 `@halo-dev/ui-plugin-bundler-kit@2.28.0` 的 `viteConfig`，显式 `format: "iife"`；因目标 `>=2.23.0` 低于 ESM 门槛，输出旧版兼容格式，Halo 2.23.0 实机确认 `status.entry` 与 `status.stylesheet` 分别指向 `console/main.js` 与 `console/style.css`。
- `META-INF/plugin-components.idx` 内容为 `xyz.zzrbk.halo.cleanupbanner.CleanupBannerEndpoint` 与 `xyz.zzrbk.halo.cleanupbanner.CleanupBannerPostContentHandler`；JAR 内无 `run.halo.*` 自有类（审核意见 1）。
- JAR 内 `plugin.yaml` 由构建注入 `version: "2.0.0"`，含 `settingName`、`configMapName`、`repo` 与更新后的 `description`，`requires: ">=2.23.0"` 无首尾空白。
- MANIFEST 含 `Plugin-Main-Class: run.halo.app.plugin.BasePlugin`、`Implementation-Version: 2.0.0`、`Build-Jdk-Spec: 21`（前者为平台入口类，非插件自有基类）。
- JAR 约 29 KB，无凭据、私钥、`.env`、测试数据、node_modules 或本地工作目录。

## 安装与生命周期

本地干净 Halo 2.23.0 实例（JDK 21，H2，默认主题 theme-earth 1.13.1），最终制品为 `247de9e2…`：

| 步骤 | 结果 |
| --- | --- |
| 上传 JAR 安装 | 200，插件列表出现 `cleanup-banner`，`version=2.0.0`，`displayName=作者自评`，`description` 为新版描述 |
| 启用 | phase `STARTED`，`enabled=true`；`status.entry`/`status.stylesheet` 指向 UI bundle |
| 停用 | phase `DISABLED`，前台自评框消失、汇总接口下线；Console 插件详情页「待完善文章」选项卡消失 |
| 重新启用 | phase `STARTED`，前台自评框、汇总接口与 UI 资源恢复 |
| 卸载（`DELETE /apis/plugin.halo.run/v1alpha1/plugins/cleanup-banner`） | 插件从列表移除，前台自评框消失、汇总接口 404；文章 `cleanup.*` 标注仍保留 |
| 重新安装同一 JAR 并启用 | phase `STARTED`，自评框恢复，设置回到表单默认值，汇总数据仍为 1 篇 |
| 重启 Halo | 插件保持 `enabled=true`、phase `STARTED`；配置、标注数据、前台效果、汇总接口与 UI 资源均保留 |

说明：停用后 `/plugins/cleanup-banner/assets/console/main.js` 静态资源仍返回 200，这是 Halo 对插件 JAR 内资源的路由行为；`status.entry` 未被 Console 加载，浏览器实测选项卡消失，不存在继续运行的后台处理。

## 功能验证

通过 Console/扩展 API 在默认文章 `hello-halo` 写入 `metadata.annotations`，用匿名请求访问 `/archives/hello-halo` 检查渲染，用管理员会话检查汇总接口、配置与后台页面。

| 场景 | 结果 |
| --- | --- |
| 未标注 | 无 `cleanup-self-note`，无「关于这篇文章」 |
| 勾选 `cleanup.messy`、`cleanup.draft`，设 `cleanup.level=wip`，填 `cleanup.note` | 自评框出现，含两项文案、待整理徽标、作者说明与引导语；未勾选项不渲染 |
| 位置 | `<h1>Hello Halo</h1>` 之后、正文 `<h2>` 之前 |
| 结构化属性 | `data-cleanup-flags="messy,draft"`、`data-cleanup-level="wip"`、`data-cleanup-count="2"`，默认展开 `<details open>` |
| 不再注入脚本/样式 | 前台无 `cleanup:AuthorReview`、无自造命名空间、无 `<style class="cleanup-self-note-style">` |
| XSS 转义 | note 中 `<script>alert(1)</script>` 渲染为 `&lt;script&gt;…`，无原始脚本注入 |
| 设置表单默认值 | `/plugins/cleanup-banner/setting` 与 `/json-config` 返回 general（8 项）与 items（5 项定义）完整默认值 |
| 标注表单 | `/apis/uc.api.halo.run/v1alpha1/annotationsettings?targetRef=content.halo.run/Post` 返回 5 个 checkbox + radio + textarea |
| 配置驱动 | 改标题、`auto` 主题、默认折叠、关闭计数与结构化属性、停用某项、开启修改时间后，前台逐项按预期变化；`auto` 使用 `light-dark()` 而非注入样式标签；`showStructuredData=false` 时无 `data-cleanup-*` 属性；汇总接口标签同步变化；`reset-config` 恢复默认 |
| 汇总接口 | `total=1`，items 含 flags/labels/level/note/permalink，`summary.flagCounts.messy=1`、`levelCounts.wip=1`、`flagLabels.messy=内容过于杂乱` |
| 接口筛选 | `?flag=messy` → 1；`?flag=polish` → 0；`?level=wip` → 1 |
| 匿名访问汇总接口 | 302 重定向到 `/login?authentication_required`，不返回 JSON 数据 |

后台界面（Chromium 实机，最终制品）：

| 页面 | 结果 |
| --- | --- |
| 插件详情页 | 出现「待完善文章」选项卡、「展示设置」「自评项」两个设置分组与「权限模板：查看自评汇总」，无 JS 异常 |
| 待完善文章工作台 | 计数统计（匹配文章、各完善程度、各标注项）、标注项与完善程度筛选、文章清单（标题、状态徽标、标注标签、说明摘要、修改时间）、跳转编辑与前台链接均正常渲染，无 JS 异常 |
| 筛选交互 | 选「缺少来源」→ 空状态提示且列表清空；选「内容过于杂乱」→ 恢复 1 篇；返回全部正常 |
| 编辑文章链接 | `/console/posts/editor?name=…` 打开真实文章编辑页，标题为「文章编辑」，含目标文章 |
| 展示设置 / 自评项表单 | 8 个字段与 `array` 组件渲染 5 项及对应 key，无 JS 异常 |

真实界面截图：`docs/where-to-check.png`（后台标注路径）、`docs/review-list.png`（工作台）、`docs/settings-general.png`、`docs/settings-items.png`。本版通过接口写入标注，未重复浏览器抽屉保存操作。

## 安全与权限

- 自定义接口位于 `console.api.cleanup.zzrbk.xyz` 组，默认仅超级管理员可访问；角色模板 `cleanup-banner-role-view-reviews` 只授予 `reviews` 的 `list`，符合最小必要原则。
- 接口只读，单次最多扫描 1000 篇文章、返回 100 条、10 秒超时，异常记录 `doOnError` 日志并降级为空结果；不参与前台文章渲染。
- 前端 `fetch` 仅访问本站同源自建接口；无定时任务、无事件订阅、无外部网络请求、无遥测与数据采集、无配置文件读写；所有资源随 JAR 本地提供。
- 作者输入与设置文案写入 HTML 前经 `escapeHtml` 转义；不向正文注入脚本或样式标签。
- 停用/卸载后无残留任务或代理。

## 未覆盖项

- 声明范围内更高 Halo 版本（如 2.28.x）的兼容性，未实机测试。
- 1.x → 2.0.0 的覆盖安装升级路径未做实机验证（仅验证卸载后重装）。
- 设置表单与文章元数据抽屉的浏览器点击保存操作沿用 1.x 阶段的实机结果，本版通过接口验证配置与标注读写。
- 应用市场审核结论由 Halo 运营方决定，本地自查不保证通过。
