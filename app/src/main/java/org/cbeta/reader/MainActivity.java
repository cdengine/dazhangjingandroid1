package org.cbeta.reader;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * 离线大藏经阅读器 —— Hybrid WebView 壳。
 *
 * 用 WebViewAssetLoader 把 assets/ 映射到 https://appassets.androidplatform.net/,
 * 提供标准 HTTP 语义(fetch 大文件 / CORS / 自定义 MIME),离线加载现有 Web 阅读器。
 * 页面路径:assets/app/index.html → https://appassets.androidplatform.net/app/index.html
 * EPUB 数据:assets/cbeta_epub_<release>/... 与 app/ 平级,与 Web 版相对路径完全一致,
 * 因此 release.js / reader.js 无需改动。
 */
public class MainActivity extends Activity {

    private WebView webView;

    private static final int REQ_FILE_CHOOSER = 1001;
    private ValueCallback<Uri[]> fileChooserCallback;

    /** 自定义 PathHandler:从 assets 读取文件,并按扩展名给正确 MIME(含 .epub/.json)。 */
    private static final class AssetsHandler implements WebViewAssetLoader.PathHandler {
        private final Context context;
        private static final Map<String, String> MIME = new HashMap<String, String>() {{
            put("html",  "text/html");
            put("htm",   "text/html");
            put("js",    "text/javascript");
            put("css",   "text/css");
            put("json",  "application/json");
            put("xhtml", "application/xhtml+xml");
            put("xml",   "application/xml");
            put("ncx",   "application/x-dtbncx+xml");
            put("epub",  "application/epub+zip");
            put("png",   "image/png");
            put("jpg",   "image/jpeg");
            put("jpeg",  "image/jpeg");
            put("gif",   "image/gif");
            put("svg",   "image/svg+xml");
            put("woff2", "font/woff2");
            put("txt",   "text/plain");
        }};

        AssetsHandler(Context ctx) { this.context = ctx.getApplicationContext(); }

        @Override
        public WebResourceResponse handle(String path) {
            String assetPath = path.startsWith("/") ? path.substring(1) : path;
            if (assetPath.contains("..")) return null;   // 防目录穿越
            InputStream in = openAsset(assetPath);
            if (in == null) in = openInstallTimePack(assetPath);
            if (in == null) return null;
            String ext = assetPath.contains(".")
                    ? assetPath.substring(assetPath.lastIndexOf('.') + 1).toLowerCase()
                    : "";
            String mime = MIME.getOrDefault(ext, "application/octet-stream");
            return new WebResourceResponse(mime, "utf-8", in);
        }

        /** debug APK:EPUB 随 assets 打包,直接读 assets。 */
        private InputStream openAsset(String assetPath) {
            try {
                return context.getAssets().open(assetPath);
            } catch (IOException e) {
                return null;
            }
        }

        /** release AAB:EPUB 随 Play Asset Delivery 安装到
         *  files/assetPackInstallTime/<packId>/assets/,按路径在其中查找。 */
        private InputStream openInstallTimePack(String assetPath) {
            File root = new File(context.getFilesDir(), "assetPackInstallTime");
            File[] ids = root.listFiles();
            if (ids == null) return null;
            for (File id : ids) {
                File f = new File(new File(id, "assets"), assetPath);
                String canonical, base;
                try {
                    canonical = f.getCanonicalPath();
                    base = id.getCanonicalPath() + File.separator;
                    if (!canonical.startsWith(base)) continue;
                } catch (IOException e) {
                    continue;
                }
                if (f.isFile()) {
                    try {
                        return new FileInputStream(f);
                    } catch (IOException e) {
                        return null;
                    }
                }
            }
            return null;
        }
    }

    /** JS bridge:Android 版补丁调用 window.AndroidBridge.exit() 退出(已是首页时)。 */
    private static final class AndroidBridge {
        private final MainActivity host;
        AndroidBridge(MainActivity h) { host = h; }

        @JavascriptInterface
        public void exit() {
            host.runOnUiThread(host::finish);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/", new AssetsHandler(this))
                .build();

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);        // localStorage 持久化
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);
        // webkit 1.10+ 移除了 WebViewClientCompat(loader) 构造器,改为手动转发
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                WebResourceResponse response = loader.shouldInterceptRequest(request.getUrl());
                if (response != null) {
                    return response;
                }
                return super.shouldInterceptRequest(view, request);
            }
        });
        // 文件选择器:设置页「＋自定义」字体导入的 <input type=file> 需要原生配合
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
                fileChooserCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(intent, "选择字体文件"), REQ_FILE_CHOOSER);
                    return true;
                } catch (Exception e) {
                    fileChooserCallback = null;
                    return false;
                }
            }
        });
        webView.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
        setContentView(webView);

        // 加载离线首页(WebViewAssetLoader 拦截,不联网)
        webView.loadUrl("https://appassets.androidplatform.net/app/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_FILE_CHOOSER || fileChooserCallback == null) return;
        Uri[] result = null;
        if (resultCode == RESULT_OK && data != null) {
            if (data.getData() != null) {
                result = new Uri[]{ data.getData() };
            } else if (data.getClipData() != null && data.getClipData().getItemCount() > 0) {
                result = new Uri[]{ data.getClipData().getItemAt(0).getUri() };
            }
        }
        fileChooserCallback.onReceiveValue(result);
        fileChooserCallback = null;
    }

    @Override
    public void onBackPressed() {
        // 交给页面内导航(appBack);已是首页时经 window.AndroidBridge.exit() 退出
        if (webView != null) {
            webView.evaluateJavascript("window.appBack()", null);
        } else {
            super.onBackPressed();
        }
    }
}
