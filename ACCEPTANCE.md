# 发布验收记录

依据官方[插件发布验收清单]与[应用市场审核指南]自查，以下仅记录本次实际执行并观察到的结果，未执行的项目明确标注。

```
Repository: https://github.com/beibing173/halo-plugin-cleanup-banner
Commit and tag: main, v1.0.0（推送至上述公开仓库）
Plugin version: 1.0.0
Halo versions tested: 2.23.0（声明范围 >=2.23.0 的最低版本；更高版本未测）
Clean install: pass
Upgrade from: 未测试（首发版本，无上一正式版）
Commands run: ./gradlew clean build -Pversion=1.0.0
              jar tf build/libs/halo-cleanup-banner-1.0.0.jar
              unzip -p build/libs/halo-cleanup-banner-1.0.0.jar plugin.yaml
              unzip -p build/libs/halo-cleanup-banner-1.0.0.jar META-INF/MANIFEST.MF
              sha256sum build/libs/halo-cleanup-banner-1.0.0.jar
Roles and dependency states checked: 匿名访客访问文章页；插件启用/停用/卸载/重装/重启；无额外角色或权限申请
Known limitations: 自评框随 post.content 渲染，位于 article#content 内、正文之前；少数不按标准方式渲染正文的主题需自行适配
Artifact path and SHA-256: build/libs/halo-cleanup-banner-1.0.0.jar
                           b256d56d5cea090a0ed84bed75654015cabb7be1f8537381eb4828f023f58629
```

## 构建与制品

- `./gradlew clean build -Pversion=1.0.0` 通过，产物文件名、Gradle 版本、JAR 内 `spec.version` 三处均为 `1.0.0`。
- JAR 根目录含 `plugin.yaml`、`logo.svg`、`extensions/annotation-setting.yaml`、`META-INF/plugin-components.idx`（内容 `run.halo.cleanup.CleanupBannerPostContentHandler`）与编译后的 class。
- MANIFEST 含 `Plugin-Main-Class: run.halo.app.plugin.BasePlugin`、`Implementation-Version: 1.0.0`、`Build-Jdk-Spec: 21`。
- JAR 内 `plugin.yaml` 已由构建注入 `version: "1.0.0"`，`requires`、`author`、`logo`、`homepage`、`issues`、`license` 与源文件一致。
- JAR 中无凭据、私钥、`.env`、测试数据或本地工作目录。

## 安装与生命周期

本地干净 Halo 2.23.0 实例（JDK 21，H2，默认主题 theme-earth 1.13.1）：

| 步骤 | 结果 |
| --- | --- |
| 上传 JAR 安装 | 200，插件列表出现 `cleanup-banner`，`displayName=作者自评`，`version=1.0.0`，初始 `PENDING` |
| 启用 | phase `STARTED`，`enabled=true` |
| 停用 | phase `DISABLED`，前台自评框消失 |
| 重新启用 | phase `STARTED`，前台自评框恢复 |
| 卸载 | 插件资源移除，前台自评框消失；文章 `cleanup.*` 标注仍保留，未删除文章内容 |
| 重新安装同一 JAR 并启用 | phase `STARTED`，前台自评框恢复 |
| 重启 Halo | 插件保持 `enabled=true`、phase `STARTED`，标注数据与前台效果保留 |

## 功能验证

第一轮通过 Console/扩展 API 在默认文章 `hello-halo` 上写入 `metadata.annotations`，再用匿名请求访问 `/archives/hello-halo` 检查渲染结果：

| 场景 | 结果 |
| --- | --- |
| 未勾选 | 无 `cleanup-self-note`，无「关于这篇文章」 |
| 勾选 `cleanup.messy`、`cleanup.polish` | 自评框出现，含「内容过于杂乱」「需要润色」；未勾选项（如「尚未写完」）不渲染 |
| 取消勾选 | 自评框消失 |
| 位置 | `<h1>Hello Halo</h1>` 之后，`<article id="content">` 内第一个元素，正文 `<h2>` 之前 |

第一轮是**直接写标注值**，绕过了后台表单，因此没覆盖"站长能否找到并操作勾选项"这一环。补做的一轮用真实浏览器（Chromium）走完整后台 UI 流程：

| 步骤 | 结果 |
| --- | --- |
| 全新 Halo 2.23.0 实例，安装并启用 JAR | phase `STARTED`；`/apis/uc.api.halo.run/v1alpha1/annotationsettings?targetRef=content.halo.run/Post` 返回插件的 5 个 checkbox，标签 `plugin.halo.run/plugin-name=cleanup-banner` |
| 打开文章编辑页 | 页面默认看不到任何勾选项；勾选项不在编辑器工具栏 |
| 点右上角「设置」→「文章设置」抽屉 → 拉到底部「元数据」 | 出现 5 个复选框及「查看更多」 |
| 勾选「内容过于杂乱」→ 点抽屉内「保存」 | `cleanup.messy` 写入 `metadata.annotations` |
| 匿名访问 `/archives/hello-halo` | 出现 `cleanup-self-note` 自评框，含「内容过于杂乱」 |

**结论**：安装启用后前台没有任何变化是预期行为，必须逐篇在设置抽屉底部的元数据区勾选。误点编辑器顶部「保存」而不先点抽屉内「保存」，勾选不会写入。README 已补上精确路径。

## 安全与权限

插件无自定义 Endpoint、无角色模板、无配置文件读写、无定时任务、无外部网络请求，所有资源随 JAR 本地提供；停用/卸载后无残留任务或代理。

## 未覆盖项

- 声明范围内更高 Halo 版本（如 2.28.x）与最低版本之外的兼容性，未实机测试。
- GitHub Release / CI/CD 工作流、应用市场截图与上架字段填写，未执行。
- 应用市场审核结论由 Halo 运营方决定，本地自查不保证通过。
