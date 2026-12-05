package net.studio64.player;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Locale;

final class PageClient extends WebViewClient {
    private final MainActivity a;
    PageClient(MainActivity a) { this.a = a; }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
        Uri u = req.getUrl();
        if (!MainActivity.HOST.equals(u.getHost())) return null;
        String path = u.getPath() == null ? "/" : u.getPath();
        try {
            if (path.startsWith("/launcher/") || path.startsWith("/touch/")) {
                String rel = path.substring(1);
                if (!MainActivity.safe(rel)) return MainActivity.notFound();
                return MainActivity.ok(MainActivity.mime(rel), a.getAssets().open(rel));
            }
            if (path.startsWith("/hacks/")) {
                String rel = path.substring("/hacks/".length());
                if (rel.endsWith("/")) rel += "index.html";
                if (!MainActivity.safe(rel)) return MainActivity.notFound();
                File f = new File(a.hacksDir(), rel);
                if (!f.isFile()) {
                    // a .s64hack game: the player, the engine and the game data come from the engine
                    int slash = rel.indexOf('/');
                    if (slash > 0) f = new File(a.engineDir(), rel.substring(slash + 1));
                    if (!f.isFile()) return MainActivity.notFound();
                }
                if (f.getName().equals("index.html") && rel.indexOf('/') == rel.lastIndexOf('/')) {
                    // the player page: the touch controls load before anything else, so the
                    // virtual gamepad is in place when the engine starts
                    String html = new String(MainActivity.readAll(new FileInputStream(f)), StandardCharsets.UTF_8);
                    String tag = "<script src=\"/touch/touch.js\"></script>";
                    int i = html.toLowerCase(Locale.ROOT).indexOf("<head>");
                    html = i >= 0 ? html.substring(0, i + 6) + tag + html.substring(i + 6) : tag + html;
                    return MainActivity.ok("text/html", new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)));
                }
                return MainActivity.ok(MainActivity.mime(f.getName()), new FileInputStream(f));
            }
            if (path.equals("/") || path.isEmpty()) return MainActivity.ok("text/html", a.getAssets().open("launcher/index.html"));
        } catch (IOException e) {
            return MainActivity.notFound();
        }
        return MainActivity.notFound();
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
        String scheme = req.getUrl().getScheme();
        return !("http".equals(scheme) || "https".equals(scheme)); // stay in the app
    }

    @Override
    public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
        a.currentUrl = url == null ? MainActivity.HOME : url;
        boolean game = a.inGame();
        a.setRequestedOrientation(game ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        // a game from the PC over Wi-Fi: add the touch controls after the page loaded
        if (url != null && !url.startsWith(MainActivity.ORIGIN) && !a.touchJs.isEmpty()) view.evaluateJavascript(a.touchJs, null);
    }

    @Override
    public void onReceivedError(WebView view, WebResourceRequest req, android.webkit.WebResourceError err) {
        if (req.isForMainFrame() && !req.getUrl().toString().startsWith(MainActivity.ORIGIN)) {
            String msg = Strings.get(a.lang, Strings.REMOTE_FAIL).replace("%1", String.valueOf(req.getUrl())).replace("%2", String.valueOf(err.getDescription()));
            android.widget.Toast.makeText(a, msg, android.widget.Toast.LENGTH_LONG).show();
            a.goHome();
        }
    }
}
