# Carnation 详细功能说明

本文档详细介绍 Carnation 的功能逻辑、配置项位置与背后的实现原理，方便普通用户理解和二次开发者维护。

---

## 1. 在线音源系统（LX + MusicFree 双协议）

### 1.1 入口与导入方式

路径：**设置 → 在线音源**。

- 右上角 `+` 菜单包含：
  - **内置音源库**（Carnation 新增入口第一项）；
  - 通过链接添加（支持单脚本 `.js` 或聚合仓库 JSON）；
  - 通过本地文件选择器导入 `.js` 脚本。
- 在线音源页右上角菜单（`⋮` 或对应管理按钮）可打开「测试音源」，选择测试范围（全部 / 当前选中）与测试项。

### 1.2 内置音源库

「内置音源库」弹窗使用原生 Miuix `GlassDialog` + `GlassTabRow` 实现，不改动在线音源列表本身的排布：

| Tab | 来源站点 | 初始条目数 | 刷新与下载策略 |
| --- | --- | --- | --- |
| LX Music | [lxmusic.app/sources](https://lxmusic.app/sources) | 22 项 | 离线打包精选洛雪源列表，开箱即用 |
| MF 插件集 | [hebijunge.github.io/musicfree-plugins](https://github.com/hebijunge/musicfree-plugins) | 59 项 | 打开弹窗时后台请求 `plugins.json` 更新目录，失败则保留内置列表 |
| iMWZH | [imwzh.com/musicfree](https://www.imwzh.com/musicfree/) | 31 项（29 单插件 + 2 聚合 JSON） | 离线精选目录 |

- **跨站多选**：三个 Tab 之间切换不会丢失已勾选项，底部按钮实时显示已选总数，支持「全选本页」与「清空」。
- **GitHub 下载加速**：内置目录中来自 `raw.githubusercontent.com` / `github.com` 的脚本下载地址会优先通过 `https://gh-proxy.org/` 中转下载，失败自动回退原地址直连。
- **目录元数据优先（`installSingleCatalogScript`）**：部分第三方 MF 脚本内部 `meta` 的 `name` 可能是缩写（例如酷我插件脚本内写的是 `pc`，版本写 `0.0.0`），导致导入后列表显示不友好或重复重导时生成新条目。内置库导入单插件时会优先采用目录展示的名称与版本号，并以规范化后的 `srcUrl` 生成稳定 ID——**再次导入同一目录源会原地覆盖更新，不会产生重复条目**。
- **聚合源自动拆解**：导入聚合 JSON（洛雪聚合或 MF 聚合）时，解析器会展开其中的子插件列表逐个导入，并自动识别每个子项是 LX 协议还是 MusicFree 协议。

### 1.3 协议分工与回退机制

Carnation 内部按能力把插件分为两种角色：

- **全功能插件（MusicFree）**：承担搜索（歌曲/歌手/专辑/歌单）、详情加载、取链、歌词、歌单导入等工作。
- **纯取链插件（LX 洛雪源）**：仅桥接 `musicUrl` 取链接口。LX 脚本在 `LxSourceRuntime` 中明确不返回搜索结果（避免误把 LX 当搜索源导致「搜不到歌手/歌曲」），当遇到搜索请求时自动走支持搜索的插件；取链时如果首选源失败，会按「使用优先级」顺序回退到下一个可用源。

测试音源结果中显示的「取链可用（洛雪音源，不支持搜索）」属于**正常的分类标注**，并非故障。

### 1.4 提升起播成功率与速度的建议

1. 至少保留 **2 个搜索可用的 MF 源** + **1～2 个取链稳定的源（LX 或 MF 均可）**。
2. 定期运行「测试音源」，把显示「播放检测超时」或「搜索不可用」的红色异常源停用或移到底部优先级。
3. 音源测速结果受脚本接口与目标平台风控影响较大，属外部网络波动，不属于界面 Bug。

---

## 2. 歌词系统与 Lyrico 歌词插件

### 2.1 为什么需要 Lyrico 插件

部分音源插件返回的歌词存在时间轴偏移、缺少逐字歌词、或翻唱/多版本歌曲匹配串词的问题。Carnation 内置了 **Lyrico 歌词插件运行时**（`LyricoPlugins` + `LyricoRuntime`），接入社区维护的 [Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins)。

### 2.2 安装与使用

- 打开 **设置 → 播放与音频 → 歌词优化 → 获取 Lyrico 插件**。
- 应用会从 `https://api.github.com/repos/Replica0110/Lyrico-Plugins/releases` 拉取最近 Release 中的平台歌词插件包并下载到应用私有目录。
- 安装完成后播放歌曲时，自动歌词流程会调用 Lyrico 插件的 `searchSongs`（按歌曲名/歌手匹配候选）与 `getLyrics`（获取精确歌词与逐字时间戳）。
- 同一首歌在插件协议源歌词不理想时，会自动走 Lyrico 歌词增强；不需要时可在同一分组点「移除歌词插件」。

### 2.3 运行隔离与容错

- Lyrico 脚本与 MusicFree 脚本均运行在独立的隐藏 `WebView` JavaScript 环境中，通过 `@JavascriptInterface` 与 Kotlin 层通信。
- 脚本内的 ES Module（`export` / `import`）作用域已做隔离处理，避免不同插件全局变量污染（对应提交 `735f2a2`）。
- 遇到 WebView 渲染进程崩溃（`RenderProcessGone`）会自动重建 JS 环境；单次歌词请求有超时保护，失败回退基础歌词，不阻塞播放。

### 2.4 歌词模糊与居中参数

- 当前行：不透明度 `1.0`、不施加模糊，按**文字中心**对齐到歌词可视区域的垂直中点（扣除顶部封面/标题区与底部控制区的 inset 后）。
- 相邻非当前行模糊公式：`(distance * 0.8f).coerceAtMost(2.5f).dp`（`LyricRow.kt`），透明度随距离衰减为 `0.58 / 0.44 / 0.30`。
- 模糊仅在「正在播放 + 开启高级材质 + 非用户手动滑动浏览歌词」时启用，手指拖动浏览歌词时自动去模糊方便选句点歌。
- 点按任意非当前歌词行可直接跳转播放该行时间戳（歌词 Seek）。

---

## 3. 下一首限量预加载

### 3.1 解决什么问题

上游 Melody 在歌曲就绪（`Player.STATE_READY`）时会调用 `StreamApi.prefetch` 提前解析下一首真实播放 URL（缓存 20 分钟），但播放器并未建立 CDN 连接，也没有缓冲任何音频字节。真正切歌时仍需现场：建立 HTTP 连接 → 处理 301/302 重定向 → 读取并校验响应头 → 缓冲首段音频；如果 CDN 文件大小与缓存记录不符，还会触发关闭重连和二次取链。

### 3.2 实现原理

- 核心方法：`MediaCache.preloadHead(context, uri, maxBytes)` 与 `PlaybackController.prefetchNext()`。
- **共享缓存键**：预加载与正式播放使用同一个 `streamEndpoint` URI 字符串（`Song.streamUri(br)` 统一生成），因此预读的字节直接落在播放器共用的 Media3 `SimpleCache` 中，切歌无需二次下载。
- **精确字节封顶**：使用 `DataSpec(position = 0, length = C.LENGTH_UNSET)` 从 0 字节开始读，用 64 KB 缓冲区读到目标 `maxBytes` 立即在 `finally` 中 `close()` 连接。保持 `length` 为未设值非常关键——这样 `CacheDataSource` 能记录服务器真实的文件总长度，后续播放到预读末尾时无缝回源读取剩余字节，不会把整首截断或误报长度不符。
- **动态字节预算**：
  - 码率估算：`kbps = if (br >= 999) 1200 else br.coerceIn(96, 512)`；
  - 字节上限：`maxBytes = (kbps * 1000 / 8 * 8).coerceIn(256_000, 1_600_000)`（约 8 秒音频，128K 音质下限 250 KB，320K 约 320 KB，无损约 1.2 MB）。
- **零重复流量**：预读前调用 `cache.getCachedLength(uri, 0L, maxBytes)`，若已缓存长度达到目标的 90% 以上，直接跳过网络请求。
- **时序与取消**：
  - 当前曲 `STATE_READY` → 立即 `StreamApi.prefetch` 预解析 URL → `delay(2500)` 让当前歌优先缓冲 → 检查开关与网络类型 → 执行预读；
  - 每次调度前取消旧的 `nextPreloadJob`，快速连切歌曲不会堆积并发下载；
  - 手动点击队列跳歌（`MEDIA_ITEM_TRANSITION_REASON_SEEK`）也会立即重新触发 `prefetchNext()`；
  - 本地歌曲、云盘直链、电台流和 `isSuspect` 异常源自动跳过。

### 3.3 设置项

在 **设置 → 播放与音频 → 播放行为** 内（紧跟「原生切换机制」）：

- **预加载下一首**：默认开启。对应偏好 `preload_next_enabled`。
- **预加载网络**：默认「Wi-Fi 和移动网络」，可选「仅 Wi-Fi」。对应偏好 `preload_next_wifi_only`，通过 `ConnectivityManager` 判断当前是否 `TRANSPORT_WIFI`。

---

## 4. 品牌、图标与开屏动画

- **图标方案**：单色主题康乃馨花头剪影（深勃艮第浆果花瓣 + 浅玫瑰色内部音乐符号，无花柄），适配 Android 自适应图标（`mipmap-anydpi-v26`）与单色主题图标（`monochrome` 层，桌面主题图标可自动染色）。
- **启动画面**：浅雾粉底色 + 康乃馨剪影淡入定格动画，总时长约 **1.8 秒**，结束平滑过渡到首页。
- **图标统一**：首页左上角品牌小图标、「关于」页 Logo 以及媒体播放通知栏图标全部替换为同款康乃馨剪影，不再残留 Melody 旧音符 Logo。

---

## 5. 性能、体积与高刷优化

- **包体精简**（当前 `Carnation.apk` 约 **8.1 MB**）：
  - 开启 `isMinifyEnabled = true`（R8 代码压缩）与 `isShrinkResources = true`（无用资源裁剪）；
  - `ndk.abiFilters` 仅保留 `arm64-v8a`；
  - `androidResources.localeFilters` 仅保留 `zh-rCN`；
  - `packaging.resources.excludes` 剔除 Kotlin/许可证元数据等冗余文件；
  - R8 规则擦除 `Log.v/d/i/w`，仅保留异常级 `Log.e`。
- **高刷适配（120Hz 跑满）**：
  - `AnimationBooster` 在前台窗口通过 `preferredDisplayModeId` + `preferredRefreshRate` 锁定屏幕支持的最高刷新率档位，避免系统 LTPO 在动画时掉到 60Hz；
  - 动画期间启用短时 ADPF `PerformanceHint` 会话，并在动画结束后**保持窗口高刷档位不回落**（此前回落重设导致 60Hz↔120Hz 反复跳动掉帧）；
  - 修正帧预算报告值，不再向调度器误报超预算工作时长。
- **后台与启动**：
  - 后台刷新「个人/听歌统计」页时不再在页面切回时弹出转圈 `RefreshIndicator`，直接复用已缓存数据静默更新；
  - 安装后可通过 `adb shell cmd package compile -m speed-profile -f com.carnation.music` 触发 baseline profile 编译加速冷启动。

---

## 6. 横屏与平板适配

- **宽屏猜你想听卡片**：当屏幕可用宽度 `>= 600.dp` 时，首页「猜你想听」关闭绕 Y 轴 50° 的 3D 圆柱旋转，改为平面卡片左对齐平铺、间距 `24.dp`，避免宽屏下两侧卡片被透视压缩变形；手机竖屏（<600dp）完整保留上游原版 3D 翻牌效果。
- **横屏全屏播放器**：宽屏横屏下自动采用左侧封面控制区 + 右侧歌词区的分栏布局；歌词居中逻辑按右侧歌词容器自身的 `topInset` / `bottomInset` 计算，因此在竖屏单栏与横屏双栏下都能准确居中。

---

## 7. 上游原有实用功能索引

以下功能完整继承自 Melody 3.2，未做删改：

- **曲库**：本地扫描、WebDAV 曲库、隐藏歌曲/文件夹、封面自定义、歌词本地匹配、标签批量/单首编辑。
- **播放**：均衡器、K 歌模式、高精度 PCM 输出、倍速、淡入淡出、睡眠定时器、耳机拔出暂停、媒体会话控制。
- **下载与缓存**：后台下载服务、进度通知、边听边存缓存（`MediaCache`）清理。
- **统计**：听歌时长/次数记录、日历热力、月报/年报、长图分享。
- **备份**：本地文件备份恢复 + WebDAV 远程备份（更换手机或覆盖签名时可先用它备份歌单与设置）。
