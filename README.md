# Android 离线大藏经阅读器 — 壳工程

本目录是 Android 的 **Hybrid WebView 壳**,离线加载 Web 阅读器
(`app/src/main/assets/app/`,当前与 Web 源 `D:\Code\Books\orignal\app\` 同步)
与 **CBETA 2026r3** EPUB 数据(4919 部,约 0.85GB)。

数据分发方式:release 走 **Play Asset Delivery**(install-time 资产包,模块 `:epubdata`);
debug APK 直接把 EPUB 打进 assets(便于 sideload)。

## 目录结构

```
android/
├── gradlew.bat / build.gradle / settings.gradle
├── keystore/                       cbeta-release.jks + keystore.properties(务必离线备份)
├── tools/verify_sync.cjs           同步校验(JS 引用的元素 ID / android_patch 冒烟)
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/org/cbeta/reader/MainActivity.java   WebViewAssetLoader + 资产包回退读取
│   └── assets/
│       └── app/                  ← Web 阅读器(index.html/js/css/data/fonts/tests)
└── epubdata/                       Play Asset Delivery 资产包模块
    ├── build.gradle                com.android.asset-pack,install-time
    └── src/main/assets/
        └── cbeta_epub_2026r3/      ← EPUB 数据(真相源在 orignal 仓库,拷贝至此)
```

## 构建(需 JAVA_HOME = Android Studio JBR,本机无全局 java)

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug      # 调试 APK(含全部数据,约 0.9GB,可直接安装)
.\gradlew.bat bundleRelease      # release AAB(基础模块 + epubdata 资产包)
```

- 产物:`app/build/outputs/apk/debug/app-debug.apk`、
  `app/build/outputs/bundle/release/app-release.aab`
- release 用 `keystore/cbeta-release.jks` 签名(RSA 4096,有效期 100 年,
  别名 `cbeta-release`,口令在 `keystore/keystore.properties`)。
  **keystore 与口令文件必须离线备份,丢失将无法升级已安装的 APK。**

### 在手机上测试 AAB

AAB 不能直接安装,用 bundletool 转成 `.apks`(`--local-testing` 让资产包本地展开):

```powershell
java -jar bundletool-all-1.18.3.jar build-apks `
  --bundle=app\build\outputs\bundle\release\app-release.aab `
  --output=cbeta-release.apks --local-testing `
  --ks keystore\cbeta-release.jks --ks-pass pass:<口令> `
  --ks-key-alias cbeta-release --key-pass pass:<口令>

adb install-apks --apks=cbeta-release.apks
```

资产包被安装到 `files/assetPackInstallTime/`,MainActivity 在 assets 未命中时自动到该目录回退读取。

## 说明

- **完全离线**:WebViewAssetLoader 把 assets/资产包映射为本地
  `https://appassets.androidplatform.net/`,不联网即可读全部经典。
- **跨设备同步**:Android 默认关闭(纯本地)。如需与 Web 版 `serve.py /api/sync` 同步,
  在设置面板开启同步,并在 `android_patch.js` 约定的 localStorage
  `cbeta.syncUrl` 填入服务器地址。
- **返回键**:系统返回键先走页面内 hash 导航,已是首页则退出。
- **字体**:内置霞鶩文楷/思源宋體/思源黑體(assets/app/fonts/,SIL OFL);
  另支持导入本机字体文件。
- **同步 Web 版更新**:按 AGENTS.md「Web 版同步」一节操作
  (MD5 比对 → 拷贝 → index.html 补 `android_patch.js` → `node tools\verify_sync.cjs` → 构建)。
- **数据版本更新**:新 release 目录(如 `cbeta_epub_2026r3`)拷入
  `epubdata/src/main/assets/` 并删除旧版,同步 Web 源的 `js/release.js`
  与 `data/index_<release>.json`(跳过 `.gz`)。

## 当前功能(与 web 版同步)

- 经书列表(全部/收藏/最近/书签)、繁简搜索(经名/作者/章节名)、快速滚动条
- 佛學大辭典(丁福保):查词、查词历史、面板拖动、正文注音
- 阅读器:卷切换(从卷首开始)、章节目录抽屉、进度记忆、正文图片
- 设置:繁简、主题 + 自定义颜色、偈颂着色、正文字体/拼音字体、注音三档、字号行距
- 书签(去重/排序)/收藏/高亮/查词历史(localStorage + 可选 LWW 同步)
