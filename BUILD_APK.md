# Android 构建 — 环境与步骤

本文说明如何在 Windows 上构建本工程的两种产物:
- **debug APK**(`assembleDebug`):EPUB 数据直接打进 assets,约 0.9GB,可直接 sideload;
- **release AAB**(`bundleRelease`):EPUB 数据经 Play Asset Delivery 的 install-time
  资产包(`:epubdata` 模块)分发,仅适用于 Google Play 上架。

工具链:**AGP 9.3.1 + Gradle 9.5.0 + JDK 17+(本机用 Android Studio JBR,当前为 JDK 25)**。
勿降级 AGP/Gradle(webkit 依赖 1.11.0;asset-pack DSL 见 `epubdata/build.gradle`)。

## 数据前提

- `app/src/main/assets/app/`:Web 阅读器,同步自上游
  [dazhangjinglocalweb](https://github.com/cdengine/dazhangjinglocalweb1)(见 AGENTS.md)。
- `epubdata/src/main/assets/cbeta_epub_<release>/`:EPUB 数据(当前 2026r3,4919 部,
  不入库),从 CBETA 官网下载或向维护者获取。缺失时 debug APK 不含数据。

## 方案 A:Android Studio(最简单)

1. 安装 Android Studio(自带 JDK 与 SDK 管理)。
2. File → Open 选本目录,首次自动下载 Gradle 与缺的 SDK 组件。
3. 构建:Build → Build Bundle(s)/APK(s),或终端 `.\gradlew.bat assembleDebug`。

## 方案 B:命令行(本仓库实际用法)

本机无全局 java,需先指到 Android Studio 的 JBR:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug     # debug APK
.\gradlew.bat bundleRelease     # release AAB
```

产物:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/bundle/release/app-release.aab`

**勿前台死等构建**:CLI 中 gradlew 可能因守护进程迟迟不返回(见 AGENTS.md),
建议 `Start-Process` 后台启动重定向日志,定时查 `BUILD SUCCESSFUL/FAILED`。

新机器环境搭建(无 Android Studio 时):

```powershell
winget install EclipseAdoptium.Temurin.21.JDK      # JDK 17+ 均可
# Android SDK commandlinetools: https://developer.android.com/studio#command-line-tools-only
# 解压后安装组件:
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
```

`local.properties` 写 SDK 路径(格式:`sdk.dir=C\:\\Users\\<用户>\\AppData\\Local\\Android\\Sdk`)。
Gradle wrapper 已随仓库携带(`gradle/wrapper/`),无需 `gradle wrapper`。

## release 签名(自行生成密钥)

仓库不含密钥。`keystore/keystore.properties` 缺失时构建静默回退 debug keystore(仅兜底)。
正式签名需自行生成:

```powershell
keytool -genkeypair -v `
  -keystore keystore\cbeta-release.jks -keyalg RSA -keysize 4096 -validity 36500 `
  -alias cbeta-release -dname "CN=Cbeta Reader, O=Cbeta, C=US"
```

再新建 `keystore/keystore.properties`(勿提交到公开仓库):

```
storeFile=../keystore/cbeta-release.jks
storePassword=<你的口令>
keyAlias=cbeta-release
keyPassword=<你的口令>
```

此后 release 构建即使用该密钥。**离线备份 jks 与口令:密钥丢失则无法升级已装应用。**

## 测试 release AAB(不经 Play)

AAB 不能直接安装,用 bundletool 转 `.apks`(`--local-testing` 使资产包本地可用):

```powershell
java -jar bundletool-all-1.18.3.jar build-apks `
  --bundle=app\build\outputs\bundle\release\app-release.aab `
  --output=cbeta-release.apks --local-testing `
  --ks keystore\cbeta-release.jks --ks-pass pass:<口令> `
  --ks-key-alias cbeta-release --key-pass pass:<口令>

adb install-apks --apks=cbeta-release.apks
```

资产包安装后位于 `files/assetPackInstallTime/<id>/assets/`,
MainActivity 的 AssetsHandler 在 assets 未命中时自动到该目录回退读取。

## 安装到手机(debug APK)

- **旁加载**:拷贝 `app-debug.apk` 到手机安装(允许"未知来源")。
- **adb**:
  ```powershell
  adb install -r app\build\outputs\apk\debug\app-debug.apk
  ```
  大 APK 安装慢属正常;失败可 `adb install --streaming` 或换 USB 口重试。

## 常见问题

| 现象 | 处理 |
|---|---|
| `java` 找不到 | 设置 `JAVA_HOME`(AS JBR 或独立 JDK) |
| `sdk.dir` 未指定 | 补 `local.properties` |
| 缺 platform/build-tools | `sdkmanager "platforms;android-34" "build-tools;34.0.0"` |
| OOM | `gradle.properties` 的 `-Xmx4096m` 可调大 |
| debug APK 里没有书 | `epubdata/src/main/assets/` 缺数据;拷入 EPUB 后重新构建 |
| AAB 里没有资产包 | 确认 `app/build.gradle` 有 `assetPacks = [':epubdata']` 且 `:epubdata` 已 include |
| release APK 打开无数据 | 属预期:release 数据走资产包,只进 AAB;本地测试请用 bundletool 流程或 debug APK |
| mergeAssets "Duplicate resources" | `assets/app/data/` 下有与 `.json` 同名的 `.json.gz`,删掉 `.gz` |

## 构建后自检(真机)

1. 首页显示"2026r3 · 4919 部",列表可滚动
2. 打开经书 → 正文渲染、卷切换(从卷首开始)、目录抽屉正常
3. 设置:繁简、注音、主题、字体(含内置霞鶩文楷/思源)
4. 选中文字 → 高亮/词典;书签添加;返回键先回列表再退出
5. 重启 App → 进度/收藏/书签仍在
