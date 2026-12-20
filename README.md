# Android 离线大藏经阅读器 — 壳工程

Android **Hybrid WebView 壳**,离线加载 Web 阅读器与 **CBETA 2026r3** EPUB 数据
(4919 部,约 0.85GB)。Web 阅读器真相源:
[dazhangjinglocalweb](https://github.com/cdengine/dazhangjinglocalweb1)
(本仓库 `app/src/main/assets/app/` 与其同步)。

数据分发:release 走 **Play Asset Delivery**(install-time 资产包,模块 `:epubdata`);
debug APK 直接把 EPUB 打进 assets(便于 sideload)。

## 目录结构

```
android/
├── gradlew.bat / build.gradle / settings.gradle / gradle.properties
├── tools/verify_sync.cjs           同步校验(JS 引用元素 ID / android_patch 冒烟)
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/org/cbeta/reader/MainActivity.java   WebViewAssetLoader + 资产包回退读取
│   └── assets/app/                 ← Web 阅读器(同步自上游仓库 app/)
└── epubdata/                       Play Asset Delivery 资产包模块
    ├── build.gradle                com.android.asset-pack,install-time
    └── src/main/assets/
        └── cbeta_epub_2026r3/      ← EPUB 数据(不入版本库,需自行放置,见下)
```

> **EPUB 数据不随仓库分发**:从 [CBETA 官网](https://cbetaonline.dila.edu.tw/) 下载
> EPUB 版(或联系维护者),放入 `epubdata/src/main/assets/cbeta_epub_<release>/`,
> 并同步上游的 `js/release.js` 与 `data/index_<release>.json`。

## 编译

环境:JDK 17+(如 Android Studio JBR)+ Android SDK(platform 34)。详见 `BUILD_APK.md`。

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug      # debug APK(含全部数据,约 0.9GB,直接安装)
.\gradlew.bat bundleRelease      # release AAB(基础模块 + epubdata 资产包)
```

- 产物:`app/build/outputs/apk/debug/app-debug.apk`、
  `app/build/outputs/bundle/release/app-release.aab`

## 生成你自己的 release 签名

仓库**不含任何密钥**。`keystore/keystore.properties` 不存在时,构建自动回退
debug keystore(仅兜底,产物不可用于正式发布)。正式签名请自行生成:

```powershell
# 1. 生成密钥库(RSA 4096,别名可自定,口令自行设定并妥善保管)
keytool -genkeypair -v `
  -keystore keystore\cbeta-release.jks -keyalg RSA -keysize 4096 -validity 36500 `
  -alias cbeta-release -dname "CN=Cbeta Reader, O=Cbeta, C=US"
# 执行时会提示输入并确认 keystore/key 口令

# 2. 新建 keystore.properties(勿提交到公开仓库,建议加入 .gitignore)
#    storeFile=../keystore/cbeta-release.jks
#    storePassword=<你的口令>
#    keyAlias=cbeta-release
#    keyPassword=<你的口令>
```

之后 `bundleRelease` / `assembleRelease` 即使用该密钥。
**请离线备份 jks 与口令:同一发布密钥丢失后,已安装用户无法再升级。**

## 在手机上测试 AAB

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

debug APK 则直接 `adb install -r app\build\outputs\apk\debug\app-debug.apk` 或拷到手机安装。

## 用 GitHub Releases 分发编译产物

GitHub Releases **支持上传编译好的 APK/AAB**:单个 asset 上限 **2 GiB**,
release 总大小与下载流量不限——本项目的 debug APK(约 0.9GB)与 EPUB 数据包
(约 0.85GB 压缩包)都在限制内,可直接挂到 Release(注意:普通仓库文件
git push 单文件上限 100MB,所以产物必须走 Releases 附件而不是提交进仓库)。

## 说明

- **完全离线**:WebViewAssetLoader 把 assets/资产包映射为本地
  `https://appassets.androidplatform.net/`,不联网即可读全部经典。
- **跨设备同步**:Android 默认关闭(纯本地)。如需与 Web 版 `serve.py /api/sync` 同步,
  在设置面板开启同步,并在 `android_patch.js` 约定的 localStorage
  `cbeta.syncUrl` 填入服务器地址。
- **返回键**:系统返回键先走页面内 hash 导航,已是首页则退出。
- **字体**:内置霞鶩文楷/思源宋體/思源黑體(assets/app/fonts/,SIL OFL);
  另支持导入本机字体文件。
- **同步 Web 版更新**:从上游仓库 `app/` 目录比对拷贝(跳过 `data/*.json.gz`),
  `index.html` 保留 `<script src="js/android_patch.js"></script>`(在 main.js 之后),
  再 `node tools\verify_sync.cjs` 校验后构建。

## 当前功能(与 web 版同步)

- 经书列表(全部/收藏/最近/书签)、繁简搜索(经名/作者/章节名)、快速滚动条
- 佛學大辭典(丁福保):查词、查词历史、面板拖动、正文注音
- 阅读器:卷切换(从卷首开始)、章节目录抽屉、进度记忆、正文图片
- 设置:繁简、主题 + 自定义颜色、偈颂着色、正文字体/拼音字体、注音三档、字号行距
- 书签(去重/排序)/收藏/高亮/查词历史(localStorage + 可选 LWW 同步)
