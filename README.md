# Android 离线大藏经阅读器 — 壳工程

Android **Hybrid WebView 壳**,离线加载 Web 阅读器与 **CBETA 2026r3** EPUB 数据
(4919 部,约 0.85GB)。Web 阅读器:
[dazhangjinglocalweb](https://github.com/cdengine/dazhangjinglocalweb1)
(本仓库 `app/src/main/assets/app/` 与其同步)。

数据分发:**EPUB 数据已随仓库分发**(`epubdata/src/main/assets/cbeta_epub_2026r3/`,
4919 个 epub 文件,约 0.85GB,`git clone` 即得);构建时 debug 与 release APK 都把
EPUB 直接打进 assets,sideload 即装即用;上架 Google Play 的 release AAB 则走
**Play Asset Delivery**(install-time 资产包,模块 `:epubdata`)。

## 直接下载安装(免编译)

已编译好的 APK 挂在 GitHub Releases,下载即装(数据已在包内,无需另外下载经书):

| 版本 | 下载 | 说明 |
| --- | --- | --- |
| Release(推荐) | [app-release.apk](https://github.com/cdengine/dazhangjingandroid1/releases/download/v1.2/app-release.apk) | 正式签名,约 862MB |
| Debug | [app-debug.apk](https://github.com/cdengine/dazhangjingandroid1/releases/download/v1.2/app-debug.apk) | 调试签名,约 863MB |

- 两个版本签名不同,**不能互相覆盖升级**,先卸载再装另一个。
- 需要 minSdk 24(Android 7.0+)。
- 全部 Release 见 [Releases 页面](https://github.com/cdengine/dazhangjingandroid1/releases)。

## 界面截图

> 拍摄设备:vivo(Android),数据版本 CBETA 2026r3。原图存于 `docs/images/`,点击缩略图可看全图。

<table>
  <tr>
    <td width="33%"><a href="docs/images/Screenshot_20261220_104717.jpg"><img src="docs/images/Screenshot_20261220_104717.jpg" width="240" alt="首页经书列表"></a><br>普通屏首页</td>
    <td width="33%"><a href="docs/images/Screenshot_20261220_104630.jpg"><img src="docs/images/Screenshot_20261220_104630.jpg" width="240" alt="目录·书签·高亮抽屉"></a><br>宽屏显示，侧边抽屉，黑体，繁体，无拼音显示</td>
    <td width="33%"><a href="docs/images/Screenshot_20261220_104617.jpg"><img src="docs/images/Screenshot_20261220_104617.jpg" width="240" alt="宽屏显示"></a><br>宽屏显示</td>
  </tr>
  <tr>
    <td><a href="docs/images/Screenshot_20261220_103257.jpg"><img src="docs/images/Screenshot_20261220_103257.jpg" width="240" alt="目录抽屉与正文"></a><br>宽屏显示，抽屉展开</td>
    <td><a href="docs/images/Screenshot_20261220_103419.jpg"><img src="docs/images/Screenshot_20261220_103419.jpg" width="240" alt="阅读页注音"></a><br>宽屏显示，阅读页，简体，拼音</td>
    <td><a href="docs/images/Screenshot_20261220_104501.jpg"><img src="docs/images/Screenshot_20261220_104501.jpg" width="240" alt="阅读页卷选择"></a><br>宽屏显示，阅读页，简体，拼音</td>
  </tr>
  <tr>
    <td><a href="docs/images/Screenshot_20261220_104543.jpg"><img src="docs/images/Screenshot_20261220_104543.jpg" width="240" alt="设置"></a><br>宽屏显示，设置</td>
    <td><a href="docs/images/Screenshot_20261220_104746.jpg"><img src="docs/images/Screenshot_20261220_104746.jpg" width="240" alt="设置面板"></a><br>普通屏显示</td>
    <td><a href="docs/images/Screenshot_20261220_104815.jpg"><img src="docs/images/Screenshot_20261220_104815.jpg" width="240" alt="辞典查词"></a><br>普通屏显示，佛學大辭典</td>
  </tr>
  <tr>
    <td><a href="docs/images/Screenshot_20261220_104650.jpg"><img src="docs/images/Screenshot_20261220_104650.jpg" width="240" alt="搜索结果"></a><br>搜索:繁简混检,「妙」命中多部</td>
    <td><a href="docs/images/Screenshot_20261220_105126.jpg"><img src="docs/images/Screenshot_20261220_105126.jpg" width="240" alt="缩略图"></a><br>缩略图</td>
    <td><a href="docs/images/Screenshot_20261220_105036.jpg"><img src="docs/images/Screenshot_20261220_105036.jpg" width="240" alt="桌面图标"></a><br>安装后的桌面图标「大藏经阅读器」</td>
  </tr>
</table>

## 目录结构

```
android/
├── gradlew.bat / build.gradle / settings.gradle / gradle.properties
├── docs/images/                    界面截图(vivo 实拍,12 张 jpg,约 13MB)
├── tools/verify_sync.cjs           同步校验(JS 引用元素 ID / android_patch 冒烟)
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/org/cbeta/reader/MainActivity.java   WebViewAssetLoader + 资产包回退读取
│   └── assets/app/                 ← Web 阅读器(同步自上游仓库 app/)
└── epubdata/                       Play Asset Delivery 资产包模块
    ├── build.gradle                com.android.asset-pack,install-time
    └── src/main/assets/
        └── cbeta_epub_2026r3/      ← EPUB 数据(已入版本库,随 clone 一起下载)
```

> **EPUB 数据已入库**:仓库体积因此约 0.85GB,`git clone` 会一并拉下
> `epubdata/src/main/assets/cbeta_epub_2026r3/`(单文件均小于 GitHub 100MB 限制,
> 可普通 push,无需 LFS)。若只需要阅读器代码,可用
> `git clone --filter=blob:none --sparse` 再 `git sparse-checkout set app tools` 跳过数据。
> 数据版本升级时从 [CBETA 官网](https://cbetaonline.dila.edu.tw/) 取新 EPUB,
> 并同步上游的 `js/release.js` 与 `data/index_<release>.json`。

## 编译

环境:JDK 17+(如 Android Studio JBR)+ Android SDK(platform 34)。详见 `BUILD_APK.md`。

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug      # debug APK(含全部数据,约 0.9GB,直接安装)
.\gradlew.bat assembleRelease    # release APK(正式签名 + 含全部数据,可直接安装)
.\gradlew.bat bundleRelease      # release AAB(基础模块 + epubdata 资产包,上架用)
```

- 产物:`app/build/outputs/apk/debug/app-debug.apk`、
  `app/build/outputs/apk/release/app-release.apk`、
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

debug / release APK 都不依赖资产包(EPUB 已在 assets 内),直接
`adb install -r app\build\outputs\apk\debug\app-debug.apk`(或 release 路径)或拷到手机安装。

## 发布到 GitHub Releases(维护者)

GitHub Releases **支持上传编译好的 APK/AAB**:单个 asset 上限 **2 GiB**,
release 总大小与下载流量不限——本项目的 APK(约 0.9GB)在限制内
(注意:普通仓库文件 git push 单文件上限 100MB,APK 必须走 Releases 附件;
EPUB 数据因为是 4919 个小文件,已直接提交进仓库,不需要额外挂 Release)。

已发布 **v1.2**(拼音搜索 + 搜索/列表体验优化,见[当前功能](#当前功能与-web-版同步2026-12-28)):
`app-debug.apk`(904,780,807 B)、`app-release.apk`(903,510,071 B),
下载地址见文首[直接下载安装](#直接下载安装免编译)。新版发布流程:

```powershell
# 1) 建 Release(已存在则跳过)
curl.exe -X POST -H "Authorization: Bearer <TOKEN>" `
  -H "Content-Type: application/json" `
  --data '{\"tag_name\":\"v1.1\",\"name\":\"大藏经阅读 v1.1\",\"target_commitish\":\"master\"}' `
  https://api.github.com/repos/cdengine/dazhangjingandroid1/releases

# 2) 传附件(release_id 用上一步返回的 id)
curl.exe -X POST -H "Authorization: Bearer <TOKEN>" `
  -H "Content-Type: application/vnd.android.package-archive" `
  --data-binary "@app\build\outputs\apk\release\app-release.apk" `
  "https://uploads.github.com/repos/cdengine/dazhangjingandroid1/releases/<ID>/assets?name=app-release.apk"
```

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

## 当前功能(与 web 版同步,2026-12-28)

- 经书列表(全部/收藏/最近/书签)、繁简搜索(经名/作者/章节名)、快速滚动条;
  从阅读页返回列表自动恢复滚动/分页位置
- **拼音搜索**:搜索框直接输拼音(`yujia` → 瑜伽),按无调多音匹配经名/作者;
  支持模糊拼音(zh/z、sh/s、n/ng 不分,si↔shi)与未输完匹配(`yuj`/`yuji` → 瑜伽),
  精确命中排最前;搜索范围跟随当前藏别;设置面板可分别关闭拼音/模糊搜索
- 搜索记录:搜到结果才记录、增量输入自动合并为最终词、面板顶部「清空全部」
- 佛學大辭典(丁福保):查词、查词历史、面板拖动、正文注音
- 阅读器:卷切换(从卷首开始)、章节目录抽屉、进度记忆、正文图片
- 设置:繁简、主题 + 自定义颜色、偈颂着色、正文字体/拼音字体、注音三档、
  拼音搜索/模糊拼音开关、字号行距
- 书签(去重/排序)/收藏/高亮/查词历史(localStorage + 可选 LWW 同步)
