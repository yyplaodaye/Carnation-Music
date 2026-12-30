# 构建与签名指南

Carnation 是一个标准的 Android Gradle 多模块工程（模块 `:app`、`:hidden-api`、`:miuix-nav`），源码仓库中**不包含任何签名私钥或本地绝对路径配置**。按本文步骤即可在 Windows / macOS / Linux 上构建出可安装包。

---

## 1. 环境要求

| 依赖 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | **JDK 21**（推荐 Eclipse Temurin / Microsoft OpenJDK 21） | `sourceCompatibility` 与 `jvmTarget` 均为 21 |
| Android Studio | 最新稳定版 / 预览版（支持 AGP 9.5.3） | 也可以只用命令行构建，不装 Android Studio |
| Android SDK | `compileSdk = 37`，`compileSdkMinor = 37.2` | 通过 Android SDK Manager 安装对应平台与最新 Build-Tools |
| Gradle | 仓库内 `gradlew` / `gradlew.bat`（Wrapper） | 无需本机预装 Gradle |
| 设备架构 | `arm64-v8a` | 产物只打包 64 位 ARM 原生库，x86 模拟器无法安装运行 |

核心版本（定义于 `gradle/libs.versions.toml`）：

- AGP `9.5.3`
- Kotlin `2.5.0`（Compose Compiler 插件）
- Jetpack Compose BOM `2026.11.01`（`foundation` / `ui` 等部分 `1.13.0`）
- Miuix `0.9.5-rc06`（`miuix-ui`、`miuix-material`、`miuix-blur`、`miuix-glass`、`miuix-preference` 等，另含本地 `:miuix-nav` 模块）
- Media3 `1.11.0`
- OkHttp `3.14.9`
- Shizuku API `13.1.5`（可选增强功能使用）

依赖仓库使用 `google()`、`mavenCentral()` 与 `gradlePluginPortal()`（配置于 `settings.gradle.kts`），并配置了 Foojay toolchain 自动解析插件。

---

## 2. 准备 local.properties

在项目根目录新建 `local.properties`（已被 `.gitignore` 忽略，**切勿提交到 Git**）：

```properties
# Windows 路径中的反斜杠需转义，或直接使用正斜杠
sdk.dir=D:/Android/Sdk
```

macOS / Linux 示例：

```properties
sdk.dir=/Users/yourname/Library/Android/sdk
```

---

## 3. Debug 构建（最快出包）

Debug 构建也会开启 **R8 压缩与资源裁剪**，并使用本机默认的 Android Debug 签名密钥（`~/.android/debug.keystore`）签名，适合直接安装测试：

```bash
# macOS / Linux
./gradlew :app:assembleDebug

# Windows PowerShell
.\gradlew.bat :app:assembleDebug
```

产物位置：

```
app/build/outputs/apk/debug/app-debug.apk
```

> 如果只想快速验证编译、暂时跳过 Lint：`.\gradlew.bat :app:assembleDebug -x lint`。

---

## 4. Release 构建（正式签名与发布）

### 4.1 生成你自己的 Keystore

如果你有现成 `.jks` 可直接复用；没有的话用 JDK 自带的 `keytool` 生成一个：

```bash
keytool -genkeypair -v \
  -keystore carnation-release.jks \
  -alias carnation \
  -keyalg RSA -keysize 4096 -validity 10950 \
  -storetype PKCS12 \
  -dname "CN=Carnation, OU=OpenSource, O=Carnation, L=City, ST=State, C=CN"
```

> **务必将 `carnation-release.jks` 和密码妥善备份！** 一旦丢失，之后发布的版本将无法覆盖安装到已安装用户设备上（Android 强制校验同签名）。

### 4.2 配置签名参数（二选一）

`app/build.gradle.kts` 中的 `release` 签名配置支持从环境变量读取，也支持从 `signing/release.properties` 读取（`/signing`、`*.jks`、`*.keystore` 均已在 `.gitignore` 中忽略，不会进入仓库）。

#### 方式 A：`signing/release.properties`（推荐，长期本地使用）

在项目根目录创建 `signing/release.properties`：

```properties
# storeFile 相对于项目根目录解析，也可写绝对路径
storeFile=signing/carnation-release.jks
storePassword=你的keystore密码
keyAlias=carnation
# 若不填 keyPassword，会默认使用 storePassword
keyPassword=你的key密码
```

`storeFile` 相对于项目根目录解析；也可以写绝对路径。

#### 方式 B：环境变量

- `MELODY_KEYSTORE_PASSWORD`：keystore 密码（对应 `storePassword`）
- `MELODY_KEY_ALIAS`：别名（默认回退 `melody`）
- `MELODY_KEY_PASSWORD`：key 密码（默认等于 storePassword）

如果密码通过环境变量提供，`signing/release.properties` 可以只写：

```properties
storeFile=/path/to/carnation-release.jks
```

### 4.3 执行 Release 构建

```bash
./gradlew :app:assembleRelease
```

产物位置：

```
app/build/outputs/apk/release/app-release.apk
```

Release 构建特性：

- 使用 `signingConfigs.release` 正式签名（V2 签名开启，V1/V3/V4 关闭——适配 minSdk 33 设备）；
- 开启 R8 代码混淆压缩与资源裁剪；
- 强制关闭调试标记（`isDebuggable = false`）；
- 强制关闭开发测试假数据（`UPDATE_FLOW_TEST`、`ARTWORK_CONTRAST_TEST_ALBUM`、`LISTENING_DEMO_DATA` 均为 `false`）。

---

## 5. 运行单元测试

仓库在 `app/src/test/` 下包含约 20 余个 JVM 单元测试类（协程互斥锁 `KeyedMutex`、听歌统计 `ListeningTracker`、歌词居中/弹簧运动计算、标签解析 `LocalTagReader`、缓存淘汰 `LruCacheMap` 等）：

```bash
./gradlew :app:testDebugUnitTest
```

测试报告输出在 `app/build/reports/tests/testDebugUnitTest/index.html`。

---

## 6. 发布 GitHub Release（供应用内自动更新识别）

Carnation 的应用内更新由 `UpdateChecker.kt` 实现，逻辑如下：

1. 请求 `https://api.github.com/repos/<owner>/<repo>/releases?per_page=10`；
2. 跳过 `draft` 草稿 Release，并在未开启「包含预发布版」时跳过 `prerelease`；
3. 从每个 Release 的附件列表中取**第一个扩展名为 `.apk` 的文件**作为下载目标；
4. 从 `tag_name` 解析版本号（例如 `v3.2.0` 解析为 `3.2.0`），与应用当前 `versionName` 比较大小。

发布步骤建议：

1. 修改 `gradle.properties` 中的 `appVersionCode`（递增整数）和 `appVersionName`（如 `3.2.1`）。
2. 构建 `assembleRelease`，把 `app-release.apk` 重命名为 **`Carnation.apk`**。
3. 在 GitHub 创建新 Release：
   - Tag 填 `v3.2.1`（与 `appVersionName` 对应，推荐使用纯数字三段版本号如 `v3.2.1`）；
   - 上传唯一 APK 附件 `Carnation.apk`；
   - Release 描述填写更新说明。
4. 发布后软件内「检查更新」即可自动识别新版本并下载 `Carnation.apk`。

> 注意：同签名才能直接覆盖升级。若 CI 或不同电脑用不同 keystore 打包，用户更新时需要先卸载旧版。

---

## 7. 常见构建问题排查

1. **找不到 SDK 或 compileSdk 37.2 报错**
   - 确认 `local.properties` 中 `sdk.dir` 正确；
   - 打开 Android Studio 的 SDK Manager 勾选 Android API 37.2（Extensions 2 / minor 版本）平台包；项目已配置 `android.suppressUnsupportedCompileSdk=37.2` 兼容 AGP 提示。
2. **Gradle 下载依赖慢或超时**
   - 确认网络可访问 `dl.google.com` 与 `repo.maven.apache.org`；在 Gradle 或代理软件中配置 `HTTPS_PROXY` / `HTTP_PROXY`。
3. **构建时出现 `D:\...` 或用户目录写死的 `tmpdir` 报错**
   - 请检查本机 `gradle.properties`（项目级或用户级 `~/.gradle/gradle.properties`）不要写死 `java.io.tmpdir` 路径；仓库中的 `gradle.properties` 已保持平台无关。
4. **离线环境重复构建**
   - 第一次完整联网构建成功后，可运行 `.\gradlew.bat :app:assembleDebug --offline` 加速并避免元数据刷新。
5. **Windows 中文编码**
   - 仓库源码与资源文件统一 UTF-8，`gradle.properties` 中已配置 `-Dfile.encoding=UTF-8`。
