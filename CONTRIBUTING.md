# 参与贡献 Carnation

感谢你愿意为 Carnation 贡献代码、音源目录或文档！

## 反馈问题（Issue）

提交 Bug 时建议按仓库 Issue 模板填写以下信息，可以大幅加快定位：

1. **设备与系统**：手机/平板型号、Android / HyperOS / ColorOS 版本、屏幕分辨率与横竖屏状态。
2. **应用版本**：Carnation 版本号（如 3.2 / versionCode 88）以及安装来源。
3. **音源环境**：当前启用的音源名称与协议（MusicFree 还是 LX 洛雪）、首选源顺序、「测试音源」结果截图。
4. **复现步骤**：从哪个页面点击了什么、期望结果与实际结果。
5. **歌词问题附带信息**：歌曲名、歌手、所用音源，以及是否安装了 Lyrico 歌词插件。

> 注意：音源脚本来自第三方社区，会因平台接口调整临时失效。如果遇到「所有歌都搜不到/播不了」，请先跑一遍「在线音源 → 测试音源」确认是不是当前源失效，再决定是否提交 Issue。

## 开发流程

1. Fork 本仓库，基于 `master` 分支拉取新分支（如 `feat/xxx` 或 `fix/xxx`）。
2. 使用 JDK 21 与 Android SDK 37.2 配置好本地环境（见 [docs/BUILDING.md](docs/BUILDING.md)）。
3. 编码完成后至少运行：
   ```bash
   ./gradlew :app:assembleDebug :app:testDebugUnitTest
   ```
4. 真机验证你改动的页面在 **手机竖屏** 与 **平板横屏（宽 ≥600dp）** 下都正常。
5. 提交 Pull Request，并在描述中说明改动动机、实现方式和自测结果。

## 项目约定与 UI 红线

- **原版排布保护**：内页 UI 以 Melody 官方 **Miuix 0.9.5** 原版组件风格与排布为准。除非有明确需求讨论，请不要擅自把内页改成其他 UI 框架、重排卡片层级或强行塞入自定义悬浮控件。新功能入口优先复用原生 `SwitchPreference`、`ArrowPreference`、`OverlayDropdownMenu`、`GlassDialog` 等组件。
- **UI 与逻辑解耦**：搜索、取链、歌词回退等逻辑放在 `music/` 包（`StreamApi`、`MusicLibrary` 等）处理，尽量不在 Composable 层写重型网络逻辑。
- **Kotlin 代码风格**：遵循 `kotlin.code.style=official`；新协程任务注意生命周期取消与超时（`withTimeoutOrNull`）。
- **禁止提交敏感信息**：任何 `*.jks`、`*.keystore`、`signing/release.properties`、个人路径（`local.properties`、写死的 `C:\Users\...`）和 API Token 都不得提交。仓库已配置 `.gitignore` 拦截常见密钥文件，提交前也请自行 `git status` / `git diff` 检查。
- **插件脚本版权**：第三方音源脚本版权归原作者所有；内置音源库只收录公开可访问的目录元信息与下载地址，不将他人脚本打包进 APK 二进制本体。

## 开源协议

向本仓库贡献代码即表示你同意你的贡献以 **AGPL-3.0** 协议开源，与上游 [Melody](https://github.com/Haif-07/Melody) 及本项目许可证保持一致。
