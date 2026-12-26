# 发布验收记录

依据官方[插件发布验收清单]与[应用市场审核指南]自查，以下仅记录本次实际执行并观察到的结果，未执行的项目明确标注。

```
Commit and tag: 本地工程（未初始化 git 仓库，无 tag）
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

通过 Console/扩展 API 在默认文章 `hello-halo` 上写入 `metadata.annotations`，再用匿名请求访问 `/archives/hello-halo` 检查渲染结果：

| 场景 | 结果 |
| --- | --- |
| 未勾选 | 无 `cleanup-self-note`，无「关于这篇文章」 |
| 勾选 `cleanup.messy`、`cleanup.polish` | 自评框出现，含「内容过于杂乱」「需要润色」；未勾选项（如「尚未写完」）不渲染 |
| 取消勾选 | 自评框消失 |
| 位置 | `<h1>Hello Halo</h1>` 之后，`<article id="content">` 内第一个元素，正文 `<h2>` 之前 |

## 安全与权限

插件无自定义 Endpoint、无角色模板、无配置文件读写、无定时任务、无外部网络请求，所有资源随 JAR 本地提供；停用/卸载后无残留任务或代理。

## 未覆盖项

- 声明范围内更高 Halo 版本（如 2.28.x）与最低版本之外的兼容性，未实机测试。
- GitHub Release / CI/CD 工作流、应用市场截图与上架字段填写，未执行。
- 应用市场审核结论由 Halo 运营方决定，本地自查不保证通过。
