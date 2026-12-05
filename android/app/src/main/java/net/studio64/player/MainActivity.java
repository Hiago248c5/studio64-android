package net.studio64.player;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Studio 64 Player: plays Studio 64 "playable game" exports (a static web build of the SM64 engine
 * as WebAssembly) in a WebView, with touch controls.
 *
 * Everything is served from https://appassets.androidplatform.net/ by shouldInterceptRequest:
 *   /launcher/...      the library screen (assets/launcher)
 *   /touch/...         the touch controls (assets/touch)
 *   /hacks/<id>/...    an imported game (files/hacks/<id>)
 * A real https origin gives the page what file:// would not: ES modules, fetch(), WebAssembly,
 * localStorage and IndexedDB (the game's save).
 */
public class MainActivity extends Activity {
    static final String HOST = "appassets.androidplatform.net";
    static final String ORIGIN = "https://" + HOST;
    static final String HOME = ORIGIN + "/launcher/index.html";
    static final int PICK_ZIP = 64;

    WebView web;
    final Handler ui = new Handler(Looper.getMainLooper());
    volatile String currentUrl = HOME;
    long lastBack = 0;
    volatile String lang = java.util.Locale.getDefault().getLanguage();
    String touchJs = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(lp);
        }
        try { touchJs = new String(readAll(getAssets().open("touch/touch.js")), StandardCharsets.UTF_8); } catch (IOException e) { touchJs = ""; }

        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0B10);
        setContentView(web);
        hideBars();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        WebView.setWebContentsDebuggingEnabled(true);

        web.addJavascriptInterface(new JsBridge(this), "S64Android");
        web.setWebChromeClient(new ConsoleClient());
        web.setWebViewClient(new PageClient(this));

        if (!handleIntent(getIntent())) web.loadUrl(HOME);
        importBundled();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    /** "Open with Studio 64 Player" / "Share" on a .zip. */
    boolean handleIntent(Intent intent) {
        if (intent == null) return false;
        Uri uri = null;
        if (Intent.ACTION_VIEW.equals(intent.getAction())) uri = intent.getData();
        else if (Intent.ACTION_SEND.equals(intent.getAction())) uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (uri == null) return false;
        web.loadUrl(HOME);
        importZip(uri);
        return true;
    }

    void hideBars() {
        View d = getWindow().getDecorView();
        d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); hideBars(); }

    boolean inGame() { return !currentUrl.startsWith(ORIGIN + "/launcher/"); }

    @Override
    public void onBackPressed() {
        if (!inGame()) {
            long now = System.currentTimeMillis();
            if (now - lastBack < 2000) { finish(); return; }
            lastBack = now;
            android.widget.Toast.makeText(this, Strings.get(lang, Strings.BACK_EXIT), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        web.evaluateJavascript("(window.__s64back && window.__s64back()) || ''", new Call(this, Call.BACK, null));
    }

    void goHome() {
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        web.loadUrl(HOME);
    }

    // ---- serving the pages -------------------------------------------------------------------

    static boolean safe(String rel) {
        return !rel.isEmpty() && !rel.contains("..") && !rel.contains("\\") && !rel.startsWith("/");
    }

    static final Map<String, String> MIME = new HashMap<>();
    static {
        String[][] m = {
            {"html", "text/html"}, {"htm", "text/html"}, {"js", "text/javascript"}, {"mjs", "text/javascript"},
            {"css", "text/css"}, {"json", "application/json"}, {"wasm", "application/wasm"},
            {"svg", "image/svg+xml"}, {"png", "image/png"}, {"jpg", "image/jpeg"}, {"jpeg", "image/jpeg"},
            {"webp", "image/webp"}, {"gif", "image/gif"}, {"ico", "image/x-icon"},
            {"mp3", "audio/mpeg"}, {"ogg", "audio/ogg"}, {"opus", "audio/ogg"}, {"wav", "audio/wav"}, {"m4a", "audio/mp4"},
            {"mid", "audio/midi"}, {"midi", "audio/midi"}, {"txt", "text/plain"}, {"bin", "application/octet-stream"},
            {"woff", "font/woff"}, {"woff2", "font/woff2"}, {"ttf", "font/ttf"}, {"data", "application/octet-stream"},
        };
        for (String[] e : m) MIME.put(e[0], e[1]);
    }

    static String mime(String name) {
        int dot = name.lastIndexOf('.');
        String t = dot < 0 ? null : MIME.get(name.substring(dot + 1).toLowerCase(Locale.ROOT));
        return t == null ? "application/octet-stream" : t;
    }

    static WebResourceResponse ok(String mime, InputStream in) {
        boolean text = mime.startsWith("text/") || mime.endsWith("json") || mime.endsWith("javascript") || mime.endsWith("+xml");
        WebResourceResponse r = new WebResourceResponse(mime, text ? "utf-8" : null, in);
        Map<String, String> h = new HashMap<>();
        h.put("Cache-Control", "no-cache");
        h.put("Access-Control-Allow-Origin", "*");
        r.setResponseHeaders(h);
        return r;
    }

    static WebResourceResponse notFound() {
        WebResourceResponse r = new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream("not found".getBytes(StandardCharsets.UTF_8)));
        r.setStatusCodeAndReasonPhrase(404, "Not Found");
        return r;
    }

    // ---- the library: importing a playable game ---------------------------------------------

    File hacksDir() {
        File d = new File(getFilesDir(), "hacks");
        if (!d.isDirectory()) d.mkdirs();
        return d;
    }

    void js(final String code) { ui.post(new Call(this, Call.JS, code)); }

    File engineDir() { return new File(getFilesDir(), "engine"); }

    /**
     * A personal APK (built in the cloud from the owner's ROM) carries the game in
     * assets/bundled/pack.zip: imported on the first start, and again after an update.
     */
    void importBundled() {
        long stamp;
        try { stamp = getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime; } catch (Exception e) { return; }
        android.content.SharedPreferences p = getSharedPreferences("s64", MODE_PRIVATE);
        if (p.getLong("bundled", 0) == stamp) return;
        InputStream in;
        try { in = getAssets().open("bundled/pack.zip"); } catch (IOException none) { return; } // the public APK: no game inside
        new Thread(new Call(this, Call.BUNDLED, in), "bundled").start();
    }

    void markBundled() {
        try {
            long stamp = getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime;
            getSharedPreferences("s64", MODE_PRIVATE).edit().putLong("bundled", stamp).apply();
        } catch (Exception ignored) { }
    }

    void importZip(final Uri uri) {
        js("window.s64onProgress && s64onProgress(0,'copy','')");
        new Thread(new Call(this, Call.IMPORT, uri), "import").start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_ZIP && resultCode == RESULT_OK && data != null && data.getData() != null) importZip(data.getData());
    }

    void pickZip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
        try { startActivityForResult(i, PICK_ZIP); }
        catch (Exception e) {
            Intent g = new Intent(Intent.ACTION_GET_CONTENT);
            g.addCategory(Intent.CATEGORY_OPENABLE);
            g.setType("*/*");
            startActivityForResult(g, PICK_ZIP);
        }
    }

    // ---- small helpers -----------------------------------------------------------------------

    static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[1 << 16];
        long n = 0;
        for (int r; (r = in.read(buf)) > 0; ) { out.write(buf, 0, r); n += r; }
        return n;
    }

    static byte[] readAll(InputStream in) throws IOException {
        try (InputStream i = in) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            copy(i, b);
            return b.toByteArray();
        }
    }

    static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        f.delete();
    }
}
