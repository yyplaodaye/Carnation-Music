# 音源与歌词插件协议说明（开发者指南）

Carnation 同时支持 **MusicFree 插件协议**、**洛雪（LX）脚本协议** 和 **Lyrico 歌词插件协议**。三者都运行在应用内置的隐藏 Android `WebView` JavaScript 引擎中，通过 `addJavascriptInterface` 桥接回 Kotlin 侧的 OkHttp 网络栈。

理解三者的能力边界，能避免「为什么导入洛雪源后搜不到歌」这类误解：**洛雪音源脚本本身只定义取链接口，不定义搜索接口**，因此在 Carnation 里洛雪源负责「下载/取播放链接」，MusicFree 源负责「搜索/歌单/专辑」，二者配合工作。

---

## 1. 运行时架构概览

```
用户操作（搜索 / 点歌 / 歌词）
        │
        ▼
StreamApi / SourceApi / MetadataSolver / Lyrics
        │
        ├───────────────► LxSourceRuntime（仅 musicUrl 桥接）──┐
        │                                                     │ MusicFreeRuntime.evalShared(script)
        ├───────────────► MusicFreeRuntime（完整插件调用） ─────┤
        │                                                     ▼
        │                                      共享隔离 WebView（JS 引擎）
        │                                      + @JavascriptInterface 网络桥接
        │                                      + Kotlin / OkHttp 请求执行与超时控制
        ▼
LyricoPlugins ──► LyricoRuntime（独立 WebView 歌词脚本沙盒）
```

关键源码文件：

| 文件 | 职责 |
| --- | --- |
| `music/MusicFreeRuntime.kt` | 共享 WebView 池、插件注入、JS 方法异步调用（单次默认超时 25s）、`evalShared` 共享执行、网络桥接 |
| `music/MusicFreePlugin.kt` | MusicFree 插件 `meta` 元数据解析、持久化与 `srcUrl` 指纹 |
| `music/LxSourceRuntime.kt` | LX 脚本特征识别、`lx.on('musicUrl')` 事件注册与调用桥接、平台码映射与缓存 |
| `music/StreamApi.kt` | 搜索、取链、歌词、推荐歌单、排行榜的统一入口、源优先级排序与失败回退 |
| `music/MusicFreeSourceTester.kt` | 音源批量健康检查（搜索 / 播放地址 / 歌词维度） |
| `music/LyricoPlugins.kt` | Lyrico 插件在线清单拉取、下载安装、卸载与状态流 |
| `music/LyricoRuntime.kt` | Lyrico ES 模块沙盒隔离、`searchSongs` / `getLyrics` 调用与解密工具桥接 |
| `ui/screens/SourceSettingsScreen.kt` | 在线音源列表、`+` 菜单与「内置音源库」入口 |
| `ui/screens/BuiltInSourceCatalogData.kt` / `BuiltInSourceCatalogDialog.kt` | 内置三站源目录数据、MF 在线目录刷新、三站多选弹窗与导入逻辑 |

---

## 2. MusicFree 协议

### 2.1 协议识别

非 LX 特征的标准 MusicFree 脚本包含 `require` / `define` 模块或暴露 `export default` / 插件元信息对象（包含 `name`、`version`、`platform` 等 `meta` 字段）。Carnation 解析 `meta` 生成插件 ID、显示名、版本与支持的 `searchTypes`。

### 2.2 支持的回调方法

Carnation 在运行时会按以下接口调用 MusicFree 插件：

| 方法签名 | 用途 | 备注 |
| --- | --- | --- |
| `search(keyword, page, type)` | 搜索 | `type` 支持 `"music"`, `"album"`, `"artist"`, `"playlist"`, `"lyric"`（按插件声明的 `searchTypes` 能力调用） |
| `getMediaSource(item, quality)` | 获取播放地址 | 返回 `{ url, headers?, userAgent?, quality? }` 等结构；`quality` 如标准/高品/无损 |
| `getLyric(item)` | 获取歌词 | 返回歌词字符串或 `{ lyric, rawLrc, translation }` 结构 |
| `importMusicSheet(input)` | 导入外部歌单 | 传入歌单链接或 ID，返回歌曲列表结构 |
| `getMusicSheetInfo(payload, page)` | 歌单详情分页加载 | 用于歌单详情曲目展示 |
| `getTopListDetail(payload, page)` | 排行榜详情 | 首页排行榜与榜单更多页 |
| `getRecommendSheetsByTag(tag, page)` / `getRecommendSheetTags()` | 推荐歌单分类与列表 | 首页「推荐歌单」模块 |
| `getAlbumInfo(payload, page)` / `getArtistWorks(payload, page, type)` | 专辑详情 / 歌手作品 | 歌手详情页与元数据补全 |
| `getMusicComments(item, page)` | 歌曲评论 | 评论浮层 |

### 2.3 插件 meta 字段

典型 MusicFree `meta`：

```json
{
  "id": "custom-plugin-id",
  "name": "酷我音乐",
  "version": "1.9.53",
  "author": "author",
  "platform": "kw",
  "srcUrl": "https://example.com/plugin.js",
  "searchTypes": ["music", "album", "artist", "playlist"]
}
```

> 提示：如果第三方插件 `meta.name` 写得很短或缩写（比如 `pc`），直接通过「内置音源库」导入可保留目录中的友好名称与版本号，避免显示成莫名其妙的代号。

---

## 3. 洛雪（LX）协议

### 3.1 识别规则

`LxSourceRuntime.isLxScript(code)` 命中以下任一特征即按 LX 脚本处理：

- 包含 `lx.EVENT_NAMES`
- 包含 `globalThis.lx`
- 正则匹配 `lx.on(`（允许 `lx` 前后有非标识符字符与点号空白）

### 3.2 桥接原理

1. Carnation 通过 `MusicFreeRuntime.evalShared` 在共享 JS 环境中执行 LX 脚本（LX 脚本依赖的 `lx` 全局对象由运行时注入兼容垫片）。
2. LX 脚本在初始化时调用 `lx.on(lx.EVENT_NAMES.request, handler)` 注册取链回调。
3. 播放歌曲时，`LxSourceRuntime` 按 LX 的 `musicUrl` 请求格式构造参数（源平台码如 `kw` / `mg` / `wy` / `kg` / `tx`、歌曲 ID、音质档位），通过 JS 触发 `request` 事件并等待回调返回 URL。
4. 结果 URL 会写入 `StreamApi` 的 URL 缓存（默认有效期 20 分钟），并支持音频请求所需的自定义 `User-Agent` / `Referer` 请求头透传。

### 3.3 为什么不支持用 LX 源搜索

洛雪官方及社区大多数 `.js` 音源脚本只实现 `musicUrl`（部分实现 `lyric`），**没有标准的 `search` 接口**。强行对 LX 脚本调 `search` 只会返回空或抛错。因此 `LxSourceRuntime` 的注释与代码明确规定：

- `musicUrl`：走 LX 桥接；
- `search` / 其他非取链方法：返回空，由 `StreamApi` 回退到 MusicFree 源或内置元数据接口。

所以在「测试音源」里看到「取链可用（洛雪音源，不支持搜索）」是设计如此，搜索歌曲时请确保同时启用了至少一个 MusicFree 源。

---

## 4. Lyrico 歌词插件协议

Lyrico 插件来自 [Replica0110/Lyrico-Plugins](https://github.com/Replica0110/Lyrico-Plugins)，按音乐平台拆分（酷我、酷狗、网易云、QQ 音乐等平台脚本各自独立）。

- **下载方式**：应用内调用 GitHub Releases API 获取最近 5 个 Release，按平台匹配资源包下载解压到私有目录。
- **调用方法**（`LyricoRuntime.call`）：
  - `searchSongs(request)`：根据歌名、歌手、专辑等搜索候选歌词曲目；
  - `getLyrics(request)`：获取选中候选的 LRC / 逐字歌词（部分平台返回加密或压缩 payload，运行时在 Kotlin 侧通过 AES/Inflater 辅助解码）。

---

## 5. 内置目录维护指南

如果后续要增删「内置音源库」的预置源：

1. 编辑 `BuiltInSourceCatalogData.kt` 中对应的站点静态列表（包含显示名、版本、脚本 URL 或聚合 JSON URL、协议类型 `LX` / `MF`）。
2. 注意 URL 编码与聚合项标记（iMWZH 中 2 个聚合 JSON 会走聚合导入分支，而不是单插件分支）。
3. 修改后构建并在平板横屏（2560×1600，约 1138dp 宽）下检查弹窗高度——列表高度限制在 `screenHeightDp * 0.25`（110～250.dp 区间），避免按钮被 `GlassDialog` 裁切。
