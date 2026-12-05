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

/** What the pages may call. The library calls only work from the app's own pages. */
final class JsBridge {
    private final MainActivity a;
    JsBridge(MainActivity a) { this.a = a; }

    private boolean own() { return a.currentUrl.startsWith(MainActivity.ORIGIN + "/"); }

    @JavascriptInterface public String listHacks() {
        JSONArray arr = new JSONArray();
        if (!own()) return arr.toString();
        File[] dirs = a.hacksDir().listFiles();
        if (dirs == null) return arr.toString();
        java.util.Arrays.sort(dirs, new Call(a, Call.SORT, null));
        for (File d : dirs) {
            if (!d.isDirectory() || d.getName().endsWith(".part")) continue;
            try {
                File mf = new File(d, ".s64meta.json");
                JSONObject m = mf.isFile() ? new JSONObject(new String(MainActivity.readAll(new FileInputStream(mf)), StandardCharsets.UTF_8)) : new JSONObject();
                m.put("id", d.getName());
                if (!m.has("name")) m.put("name", d.getName());
                arr.put(m);
            } catch (Exception ignored) { }
        }
        return arr.toString();
    }

    @JavascriptInterface public void importHack() {
        if (!own()) return;
        a.ui.post(new Call(a, Call.PICK, null));
    }

    @JavascriptInterface public void deleteHack(String id) {
        if (!own() || id == null || !id.matches("[a-z0-9]+")) return;
        MainActivity.deleteTree(new File(a.hacksDir(), id));
    }

    @JavascriptInterface public void exitGame() { a.ui.post(new Call(a, Call.HOME, null)); }

    @JavascriptInterface public void vibrate(int ms) {
        Vibrator v = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
        if (v == null || !v.hasVibrator()) return;
        int d = Math.max(1, Math.min(ms, 60));
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(d, VibrationEffect.DEFAULT_AMPLITUDE));
        else v.vibrate(d);
    }

    @JavascriptInterface public String version() { return "1.1"; }

    /** an import is running (e.g. the game built into a personal APK, on the first start) */
    @JavascriptInterface public boolean busy() { return Importer.busy; }

    /** is there an engine (needed by .s64hack games)? */
    @JavascriptInterface public boolean hasEngine() { return new File(a.engineDir(), "index.html").isFile(); }

    /** the language the pages show (the library's setting, or the system's) */
    @JavascriptInterface public void setLang(String code) { if (code != null && code.matches("[a-zA-Z-]{2,10}")) a.lang = code; }

    /** the system's languages, best first */
    @JavascriptInterface public String systemLangs() {
        StringBuilder sb = new StringBuilder();
        android.os.LocaleList l = android.content.res.Resources.getSystem().getConfiguration().getLocales();
        for (int i = 0; i < l.size(); i++) { if (i > 0) sb.append(','); sb.append(l.get(i).toLanguageTag()); }
        return sb.toString();
    }
}
