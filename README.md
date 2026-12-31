# 作者自评

一个 Halo 2.x 插件，用于管理「哪些文章还需要完善」。作者在编辑文章时打上**结构化状态标注**，后台插件详情页出现「待完善文章」工作台（清单、筛选、计数统计、跳转编辑），前台在标题下方、正文上方按站点级配置统一渲染自评框。

核心是跨文章的聚合：标注值保存在文章的 `metadata.annotations` 中，是可查询、可统计、可跨文章聚合的数据。在正文开头手写一段说明无法产生全站待完善清单、按状态筛选和统计，也无法让外观由插件设置统一控制。

## 功能

**逐篇结构化标注**（文章编辑页「设置」抽屉底部「元数据」区）

- 五种布尔自评项：内容过于杂乱、需要润色、缺少来源、内容过时、尚未写完。
- 完善程度：`draft`（草稿）、`wip`（待整理）、`reviewed`（基本完成），在自评框上以徽标显示。
- 作者说明：最多 500 字的自由文本，作为独立段落显示。
- 每篇文章独立保存，未标注时不渲染任何内容。

**站点级配置**（插件详情页「设置」，无需改代码或主题）

- 全站显示开关、自评框标题、引导语、浅色/深色/跟随系统配色、默认折叠、标记项数量、最后修改时间、结构化数据开关。
- 五个自评项的名称、说明、顺序与启用状态可在设置中编辑；文案会同步用于前台渲染和汇总接口的标签。
- 配置通过 `ReactiveSettingFetcher` 读取，带缓存且随配置变更自动刷新。

**后台工作台**

- 通过官方 `plugin:self:tabs:create` 扩展点，在插件详情页注册「待完善文章」选项卡。
- 顶部为计数统计（匹配文章数、各完善程度、各标注项），下方为标注项与完善程度筛选，列表显示标题、状态徽标、标注标签、作者说明摘要、修改时间，并可跳转文章编辑页与前台文章页。
- 含加载中、空状态、错误提示、刷新按钮；只读，不修改文章内容。

**渲染与结构化输出**

- 按配置把自评框前置到 `post.content`，位置即标题之后、正文之前；不修改主题模板。
- 在 `.cleanup-self-note` 上输出 `data-cleanup-flags`、`data-cleanup-level`、`data-cleanup-count`、`data-cleanup-note` 等属性，供主题读取。
- 主题无关：使用原生 `<details>` 折叠与内联 CSS 变量，跟随系统配色使用 `light-dark()`；不向正文注入 `<script>` 或 `<style>` 标签，不加载外部脚本、字体或 CDN。

**跨文章汇总查询**

- `GET /apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews`：聚合所有已发布且带标注的文章，返回标题、slug、permalink、标注项、标签、完善程度、作者说明、最后修改时间，以及各项计数统计与中文标签映射。
- 支持 `flag`、`level`、`size` 查询参数；只读、有扫描上限（1000 篇）与 10 秒超时，异常时记录日志并降级为空结果，不参与前台文章渲染。
- 接口位于 `console.api.*` 组，默认仅超级管理员可访问；附最小权限角色模板 `cleanup-banner-role-view-reviews`（仅 `reviews` 的 `list`），可按需分配给其他角色。

**边界**

- 不修改文章内容，不写入数据库，不申请多余角色权限，不采集访客数据，不连接外部服务，不注册定时任务。

## 环境要求

- Halo `>=2.23.0`（`array` 表单组件需 2.22.0+，`ReactiveSettingFetcher` 相关接口需 2.23.0+）
- JDK 21（仅构建时需要）
- 主题需按标准方式以 `th:utext` 渲染 `post.content`

## 安装

1. 构建前端：`cd ui && pnpm install && pnpm build`，产物在 `ui/build/dist`（`main.js` 与 `style.css`）。
2. 构建插件：回到项目根目录执行 `./gradlew clean build -Pversion=2.0.0`，Gradle 会把前端产物复制到 `build/resources/main/console` 并打进 JAR；产物在 `build/libs`。
3. 在 Halo 管理后台「插件」中上传并启用 JAR，确认版本 `2.0.0`、状态「已启用」。
3. 在插件详情页「设置」中按需调整展示与自评项，保存后立即生效。

**安装启用后前台不会自动出现任何东西。** 本插件是逐篇手动标注的设计，必须在文章里标注后才会显示。标注项在文章设置抽屉底部的「元数据」区，不在编辑器工具栏上。

## 使用

1. 进入「文章」，打开要标注的文章（或新建一篇）。
2. 点编辑器右上角「**设置**」按钮，打开「文章设置」抽屉。
3. 把抽屉内容**拉到最底部**的「**元数据**」区，会看到五个复选框、完善程度和作者说明。
4. 勾上需要的项、选择完善程度、填写说明，点抽屉里的「**保存**」（不是编辑器顶部的保存）。
5. 再点编辑器顶部「保存」或「发布」，访问前台文章页，标题下方、正文上方就会出现自评框。

取消标注、按同样顺序保存后，展示框随即消失。每篇文章都要单独操作一次。

![后台标注位置（① 设置 → ② 元数据 → ③ 抽屉保存）](./docs/where-to-check.png)

## 查看待完善文章

进入「插件」→ 点击「作者自评」→「待完善文章」选项卡。页面顶部是计数统计，中间可按标注项和完善程度筛选，列表中的「编辑文章」可跳转该文章的编辑页，标题可跳转前台文章页。没有标注文章时显示空状态提示。

![后台待完善文章工作台](./docs/review-list.png)

## 插件设置

设置位于插件详情页，分两组：

| 分组 | 字段 | 默认值 | 说明 |
| --- | --- | --- | --- |
| general | `enabled` | true | 全站显示自评框 |
| general | `title` | 关于这篇文章 | 自评框标题 |
| general | `intro` | 作者标记了以下内容状态，供阅读时参考。 | 引导语，留空则不显示 |
| general | `theme` | light | light / dark / auto（跟随系统） |
| general | `collapsible` | false | 默认折叠 |
| general | `showCount` | true | 显示标记项数量 |
| general | `showModifiedTime` | false | 显示文章最后修改日期 |
| general | `showStructuredData` | true | 输出 data-* 结构化属性（供主题读取） |
| items | `definitions` | 5 个内置项 | 每项含 `key`、`label`、`description`、`enabled` |

## 自定义与扩展

按改动幅度分三层，前两层不需要写 Java 代码。

**第一层：后台设置页（无需改代码、无需重启）**

`definitions` 的 `key` 与 `extensions/annotation-setting.yaml` 里的复选框一一对应。在插件详情页「设置」中可改每个自评项的名称、说明、顺序与启用状态，也可调整标题、引导语、配色（浅色 / 深色 / 跟随系统）、默认折叠、项数量、最后修改时间、结构化数据开关。保存后立即生效，改过的文案会同时用于前台渲染和汇总接口的 `labels` 字段。

**第二层：改资源文件并重新构建**

设置中可以编辑但不能增删自评项。确实需要增加新标注项时：

1. 在 `extensions/annotation-setting.yaml` 中复制一段 checkbox，修改 `name`（例如 `cleanup.example`）与 `label`；
2. 在 `extensions/settings.yaml` 的 `definitions` 默认值中加一条同 `key` 的记录，并把 `min` / `max` 从 5 调整为新的项数；
3. 执行 `./gradlew clean build -Pversion=<版本号>` 重新构建，覆盖安装并重启 Halo。

`definitions` 的 `key` 必须与复选框 `name` 一致，否则该项不会被渲染，也不会进入汇总接口的统计。已有文章的标注值不受升级影响。

**第三层：主题侧消费结构化数据**

主题可以用 `data-cleanup-*` 属性或汇总接口返回的数据自行设计样式、做筛选页或统计展示，无需改动插件代码；详见「结构化数据」与「汇总接口」两节。

**欢迎提交 PR**

如果你做了通用性较强、其他人也可能用得上的自定义（更多标注项、新的配色主题、汇总接口的筛选维度、主题侧消费示例等），欢迎向本仓库提交 Pull Request，而不是只留在自己的 fork 里。提交时请说明使用场景与兼容的 Halo 版本，并同步更新 README 与 `ACCEPTANCE.md`；涉及新增标注键的，请同时修改 `annotation-setting.yaml` 与 `settings.yaml` 的默认值。

## 结构化数据

自评框根节点带 `class="cleanup-self-note"` 与以下属性，主题可直接用 CSS 或 JS 读取：

```html
data-cb-theme="light" data-cleanup-flags="messy,draft"
data-cleanup-level="wip" data-cleanup-count="2" data-cleanup-note="……"
```

这些属性由 `showStructuredData` 控制开关。所有作者输入与设置文案在写入 HTML 前都会经 `escapeHtml` 转义；插件不向正文注入任何脚本或样式标签。

## 汇总接口

需要查看「站点里哪些文章待完善」或做统计时使用：

```text
GET /apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews
GET /apis/console.api.cleanup.zzrbk.xyz/v1alpha1/reviews?flag=messy&level=wip&size=20
```

| 参数 | 说明 |
| --- | --- |
| `flag` | 按标注项筛选，可传 `messy` 或 `cleanup.messy` |
| `level` | 按完善程度筛选：`draft` / `wip` / `reviewed` |
| `size` | 返回条数，1–100，默认 20 |

响应包含 `total`（匹配总数）、`returned`、`items` 和 `summary`（`flagCounts`、`levelCounts`、`flagLabels`）。`flagLabels` 提供标注键到中文名称的映射，供前台下拉框直接使用；改过设置里的自评项名称后，这里与前台标签同步变化。

接口只读，需要登录且具备相应权限；超级管理员默认可用，其他角色在「用户与角色」中分配「查看自评汇总」角色模板。后台「待完善文章」工作台即通过该接口取数。

## 升级

覆盖安装新版 JAR 后重启 Halo。已有标注数据保存在文章元数据中，不需要迁移；新增设置分组会自动使用表单默认值初始化。从 1.x 升级时，`cleanup.level` 与 `cleanup.note` 为空不影响原有渲染；2.0.0 移除了 JSON-LD 输出与自造命名空间，只保留 `data-*` 属性，改动见 [CHANGELOG.md](./CHANGELOG.md)。

## 卸载

在后台停用并卸载插件即可。插件只在渲染时加工内容，设置保存在插件自身的 ConfigMap 中，不写用户内容、不注册定时任务、不加载远程资源。文章标注值仍保留在 `metadata.annotations` 中，不会删除文章内容；如需清理可手动移除对应键值。

## 故障排查

| 现象 | 检查点 |
| --- | --- |
| 装完前台什么都没出现 | 正常现象，必须按上面「使用」逐篇标注；没标注就没有任何输出 |
| 编辑页没有标注项 | 是否点了编辑器右上角「设置」并拉到抽屉底部「元数据」；插件是否已启用；Halo 版本是否满足 `>=2.23.0` |
| 标注保存后仍无变化 | 是否先点了抽屉里的「保存」再点顶部「保存/发布」；文章是否已发布 |
| 自评框不显示 | 设置里 `enabled` 是否开启；对应自评项在 `definitions` 中是否被停用 |
| 汇总接口 403 | 当前用户是否为超级管理员，或已分配「查看自评汇总」角色模板 |
| 样式异常 | 主题全局样式是否覆盖 `.cleanup-self-note`；可在设置中切换配色 |

## 数据与隐私

插件不收集、存储、传输或共享任何访客数据、访问日志或设备信息；无遥测、统计、崩溃上报、第三方服务或远程加载。作者说明与设置文案仅保存在本站文章元数据与插件 ConfigMap 中，所有资源随 JAR 本地提供。

## 已知限制

- 自评框随 `post.content` 一起渲染，因此位于正文容器内部、正文内容之前。极少数使用 `th:text` 或自行拆分正文的主题需要按标准方式渲染 `post.content`。
- `definitions` 固定五项，新增标注键需改资源文件并重新构建。
- 汇总接口为按需查询，单次最多扫描 1000 篇文章、返回 100 条，超出部分不计入显示；工作台为只读视图，修改标注需到文章编辑页操作。
- `auto` 配色依赖浏览器对 CSS `light-dark()` 的支持；不支持时回退为浅色。

## 界面截图

- [后台标注位置](./docs/where-to-check.png)：① 设置 → ② 元数据 → ③ 抽屉保存
- [待完善文章工作台](./docs/review-list.png)：清单、筛选与统计
- [展示设置](./docs/settings-general.png)：插件详情页「展示设置」表单
- [自评项](./docs/settings-items.png)：插件详情页「自评项」表单

## 功能与兼容性验证

已在本地干净 Halo 2.23.0 实例（JDK 21、H2、theme-earth 1.13.1）完成安装、启用、设置保存、逐篇标注与渲染、后台工作台、汇总接口筛选与统计、停用、启用、卸载、重装、重启验证；Chromium 实机验证工作台无 JS 异常。记录见 [ACCEPTANCE.md](./ACCEPTANCE.md)，全量条款自查见 [COMPLIANCE.md](./COMPLIANCE.md)。

声明兼容范围为 `>=2.23.0`；更高版本未逐一实机测试。插件不依赖主题模板，仅要求主题按标准方式渲染 `post.content`，因此不修改主题文件即可使用。

## 许可证

MIT，见 [LICENSE](./LICENSE)。Logo 为原创 SVG，无第三方图片、字体、图标或模板素材。

## 反馈

作者：[@beibing173](https://github.com/beibing173) · <https://blog.zzrbk.xyz>

问题反馈与建议请提交到 <https://github.com/beibing173/halo-plugin-cleanup-banner/issues>；通用性较强的自定义与功能增强欢迎提交 Pull Request，说明见「自定义与扩展」。
