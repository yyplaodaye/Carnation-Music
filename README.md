# Carnation

Carnation 是一款开源 Android 音乐播放器，基于 [Melody](https://github.com/Haif-07/Melody) 二次开发（Melody 上游亦源自 [Megurine](https://github.com/misaka10902/Megurine)）。应用完整保留上游 **Miuix 原版界面风格与组件排布**，在此基础上加入 **洛雪（LX）+ MusicFree 双协议音源**、**内置三站音源库**、**Lyrico 歌词插件增强**、**下一首限量预加载** 以及平板横屏与性能优化。

- 应用名称：**Carnation**
- 包名：`com.carnation.music`
- 当前版本：`3.2`（versionCode 88）
- 开源协议：**AGPL-3.0**（派生自 AGPL-3.0 项目，源码与分发包均遵循相同协议开放）

![Android](https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android) ![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-purple?logo=kotlin) ![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.11.01-4285F4?logo=android) ![Miuix](https://img.shields.io/badge/Miuix-0.9.5--rc06-orange) ![License](https://img.shields.io/badge/License-AGPL--3.0-blue)

[下载最新 APK](https://github.com/yyplaodaye/Carnation-Music/releases/latest) · [问题反馈](https://github.com/yyplaodaye/Carnation-Music/issues) · [功能详解](docs/FEATURES.md) · [构建指南](docs/BUILDING.md)

## 界面预览

以下为 Carnation 真机实测截图：

| 首页 · 宽屏猜你想听平面卡片 | 歌词页 · 当前句居中与轻度模糊 |
| --- | --- |
| <img src="docs/images/home-wide.jpg" width="520" alt="Carnation 宽屏首页与猜你想听平面卡片"> | <img src="docs/images/lyric-center.jpg" width="520" alt="Carnation 歌词页当前句居中与轻度模糊"> |

| 播放与音频 · 预加载设置 | 在线音源列表（洛雪与 MusicFree 并存） |
| --- | --- |
| <img src="docs/images/preload-settings.jpg" width="520" alt="Carnation 下一首预加载开关与网络选项"> | <img src="docs/images/sources.jpg" width="520" alt="Carnation 在线音源列表"> |

## 与原版 Melody 的主要区别

> 改动原则：**只改功能、协议与品牌，不随意改动上游页面组件排布。** 内页保持 Melody 官方 Miuix 原版风格。

| 模块 | 原版 Melody 3.2 | Carnation |
| --- | --- | --- |
| 应用品牌 | Melody 名称 / 音符图标 / 默认开屏 | Carnation 名称、方案 C 康乃馨单色剪影图标与 1.8 秒开屏动画；首页 Tab、关于页与通知栏图标统一换为康乃馨剪影 |
| 包名 | `moe.melody.music` 体系 | `com.carnation.music`（与原 Melody 可共存，数据独立） |
| 音源协议 | MusicFree 插件协议 | 同时支持 MusicFree 与洛雪（LX）脚本协议，统一导入、优先级与回退 |
| 音源发现 | 手动填写链接或本地选 JS 文件 | 新增「内置音源库」，聚合三站精选源，弹窗内跨站多选一键导入 |
| 歌词来源 | 插件 `getLyric` 等基础来源 | 接入 Lyrico 歌词插件（`searchSongs` / `getLyrics`），支持 ES 模块脚本隔离运行，歌词匹配更准确 |
| 歌词视觉 | 非当前行模糊较重、当前行偏顶部 | 非当前行模糊减半；当前句按文字中心对齐到歌词可视区正中 |
| 切歌等待 | 仅预解析下一首 URL，不预缓冲字节 | 新增「下一首限量预加载」：提前缓存下一首前几秒音频到播放器共享缓存，精确封顶不整首下载 |
| 首页/曲库搜索 | 部分场景歌手、专辑、歌单依赖插件能力 | 补全歌手、专辑、歌单搜索与详情加载的后端兜底，修复首页推荐歌单/排行榜空数据 |
| 平板与宽屏 | 横屏 3D 翻牌在宽屏边缘变形 | ≥600dp 宽屏自动切换平面卡片平铺，手机竖屏保持原 3D 效果 |
| 流畅度与体积 | 动画期间 LTPO 刷新率来回跳动，包体偏大 | 锁定窗口高刷新率模式 + 动画帧预算修正；R8 + 资源裁剪，APK 约 8.1 MB |

## 核心功能

### 双协议音源与内置音源库

- **MusicFree 协议**：支持搜索（歌曲 / 专辑 / 歌手 / 歌单）、取链（`getMediaSource`）、歌词（`getLyric`）、歌单导入（`importMusicSheet`）、排行榜、推荐歌单与评论等扩展方法。
- **洛雪 LX 协议**：自动识别 LX 脚本特征（`lx.EVENT_NAMES` / `globalThis.lx` / `lx.on(...)`），桥接 `musicUrl` 取链能力；LX 源不承担的搜索任务会自动交给支持搜索的插件，二者互补。
- **三种导入方式**：
  1. **内置音源库**：在「设置 → 在线音源 → 右上角 `+` → 内置音源库」中打开，含三个站点分类 Tab，支持跨站多选和「全选本页」一键导入：
     - **LX Music**：整合自 [lxmusic.app/sources](https://lxmusic.app/sources)，内置 22 个洛雪源条目；GitHub Raw 链接优先走 `gh-proxy.org` 加速、失败回退直连。
     - **MF 插件集**：收录自 [hebijunge/musicfree-plugins](https://github.com/hebijunge/musicfree-plugins)，初始内置 59 个插件，打开弹窗时后台自动从 `https://hebijunge.github.io/musicfree-plugins/plugins.json` 刷新目录。
     - **iMWZH**：收录自 [imwzh.com/musicfree](https://www.imwzh.com/musicfree/)，内置 31 个条目（29 个单插件 + 2 个聚合 JSON）。
  2. **链接导入**：直接粘贴单个 JS 脚本 URL 或聚合音源 JSON URL，自动识别 LX / MusicFree 协议。
  3. **本地文件导入**：从系统文件选择器选择 `.js` 脚本导入。
- **音源管理与测速**：支持拖动调整优先级、启用/停用、单个或批量测试（搜索、播放地址、歌词等维度自动分类标注，例如洛雪源标注「洛雪音源，不支持搜索」）。内置源重导同名目录条目时会在原 ID 上覆盖升级，不会重复堆叠。

### 歌词体验

- **Lyrico 歌词插件**：在「设置 → 播放与音频 → 歌词优化」中点击「获取 Lyrico 插件」，一键从 [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins) Releases 下载配套平台歌词脚本；播放时自动走 `LyricoPlugins` → `LyricoRuntime`（`searchSongs` + `getLyrics`）匹配更精确的逐字/逐行歌词。支持一键移除。
- **逐字歌词与排版**：支持逐字高亮（`WordRevealCanvas`）、纯文本歌词高亮估算、罗马音（上方罗马音或平行模式）、翻译显示、字号字重与对齐方式调整。
- **居中聚焦与轻模糊**：当前句清晰高亮并锁定在歌词可视区正中（`topInset + 0.5 * visibleHeight`）；非当前行模糊半径按行距 `0.8dp` 递增、上限 `2.5dp`，相邻歌词清晰可读。

### 下一首限量预加载

- 播放当前歌曲 `STATE_READY` 时，先预取下一首真实 URL 写入 20 分钟有效的链接缓存，延迟 2.5 秒让当前歌缓冲稳定后，再预读下一首**开头前几秒音频**。
- 预读量按当前音质码率折算约 8 秒音频（限制在 **256 KB ~ 1.6 MB** 区间，普通音质通常约 0.25~0.32 MB，无损约 1.2 MB），下载够立即断开。
- 字节直接写入与正播放共用的 `SimpleCache`，切歌时播放器直接从本地缓存起播并无缝回源续传剩余部分；已缓存的部分自动跳过（零重复流量）。
- 设置位置：「设置 → 播放与音频 → 播放行为」：
  - 「预加载下一首」开关（默认开启）；
  - 「预加载网络」可选「Wi-Fi 和移动网络」（默认）或「仅 Wi-Fi」。
- 手动切队列跳歌时也会立即为新的下一首重新调度预读；本地文件、电台与异常缓存源不触发预读。

### 上游保留的完整音乐能力

- **本地与 WebDAV 曲库**：本地音乐扫描与标签读取、WebDAV 曲库播放与离线缓存、本地歌词（`.lrc`）与封面覆盖、隐藏曲库、标签元数据修正与写入。
- **立体专辑架**：3D 封面与倒影、横屏浏览、专辑展开与直接播放。
- **沉浸播放**：动态流体取色背景、封面色彩对比度保护、歌词与封面联动、超级岛/灵动岛歌词（HyperOS / Xiaomi 等系统适配，含 Shizuku 可选增强）。
- **音效与音质**：均衡器、K 歌模式（人声处理）、高精度输出、播放倍速、淡入淡出、允许与其他应用混播、音量独立调节。
- **听歌记录与报告**：日历足迹、听歌时段分布、日/周/月/年统计、常听艺人与专辑墙、月报/年报长图分享。
- **电台与下载**：LISTEN.moe 在线电台、后台下载队列与通知、断点续传与失败重试。
- **播放队列与外部控制**：Media3 媒体会话、锁屏与系统控制中心控制、睡眠定时器、耳机/蓝牙拔出暂停。
- **主题与自定义**：深浅色主题、动态取色、壁纸更换与模糊调节、首页模块排序与隐藏。
- **数据管理**：本地备份与恢复、WebDAV 云端备份、缓存清理与占用查看。
- **应用内更新**：启动检查更新与后台下载安装包（检查本仓库 GitHub Releases）。

## 快速开始

1. 在 [Releases](https://github.com/yyplaodaye/Carnation-Music/releases/latest) 下载 `Carnation.apk` 并安装（仅支持 `arm64-v8a`、Android 13 及以上）。
   - 若设备上曾安装过调试签名版本，首次切换到 Release 正式签名包可能需要先卸载旧包（会清空本地数据，请先在「设置 → 数据管理」备份歌单）。
2. 打开「设置 → 在线音源 → 右上角 `+` → 内置音源库」，勾选需要的洛雪源或 MusicFree 源一键导入（建议导入 2～3 个不同类型的源互为备用）。
3. 返回在线音源列表，点右上角菜单运行「测试音源」，确认「播放地址可用」的源排在前面。
4. 如需更好的逐字歌词，进入「设置 → 播放与音频 → 歌词优化」，点击「获取 Lyrico 插件」等待下载完成即可。
5. 预加载功能默认开启；使用移动流量听歌且在意流量消耗时，可在「播放与音频 → 播放行为 → 预加载网络」改为「仅 Wi-Fi」。

## 运行要求

- Android 13（API 33）及以上。
- `arm64-v8a` 64 位 ARM 架构。
- 扫描本地曲库需要「音乐和音频」权限；后台播放与下载进度提醒需要通知权限。
- 部分增强功能（如状态栏/超级岛歌词在部分机型上的深度集成）可按需授予 Shizuku 权限，不授权也不影响基础播放。

## 开发与构建

环境要求：JDK 21、Android SDK 37（compileSdkMinor 37.2）、Gradle Wrapper（AGP 9.5.3、Kotlin 2.5.0）。

```bash
# Debug 构建（内置调试签名，R8 + 资源压缩开启）
./gradlew :app:assembleDebug

# 运行单元测试
./gradlew :app:testDebugUnitTest

# Release 构建（需在本地 signing/release.properties 配置签名，详见 docs/BUILDING.md）
./gradlew :app:assembleRelease
```

完整签名配置、环境变量说明和常见构建排错请阅读 [docs/BUILDING.md](docs/BUILDING.md)。

## 文档导航

- [docs/FEATURES.md](docs/FEATURES.md)：详细功能说明与使用指南
- [docs/SOURCE_PROTOCOLS.md](docs/SOURCE_PROTOCOLS.md)：洛雪与 MusicFree 插件协议对照、运行原理与开发指南
- [docs/BUILDING.md](docs/BUILDING.md)：构建、签名、单元测试与常见问题排查
- [CHANGELOG.md](CHANGELOG.md)：版本更新记录与相对上游 Melody 的变更清单
- [CONTRIBUTING.md](CONTRIBUTING.md)：参与贡献、Issue 反馈与 UI 改动边界规范

## 开源协议与致谢

本项目是 **AGPL-3.0** 的派生作品，整体以 **GNU Affero General Public License v3.0** 发布（见根目录 [LICENSE](LICENSE)）。第三方代码与组件遵循其各自协议：

- **Melody**（`Haif-07`）与上游 **Megurine**（`misaka10902`）：本项目的直接基础与灵感来源，AGPL-3.0。
- **Miuix / Compose Miuix**（`yukonga`）：界面基础框架（`0.9.5-rc06`）。其中 `third_party/miuix-nav` 为随源码分发的 Android 导航适配模块，Apache-2.0 许可证与修改说明保留在该目录。
- **AndroidX Media3**：音频播放与缓存框架。
- **OkHttp3**：网络请求栈。
- **MusicFree**（`maotoumao`）：插件协议生态与脚本接口设计参考。
- **Melox**（`Inefy-03`）、**Halcyon**（`Kifranei`）：部分交互与视觉方案参考。
- **Lyrico-Plugins**（`Replica0110`）：歌词插件服务支持。
- **Sonance**（`gxslcl`）：高级音效算法支持。
- **LISTEN.moe**：在线电台服务提供。

感谢以上所有开源作者与社区维护者。音源脚本由第三方作者提供并托管，请遵守相应平台条款合理使用。
