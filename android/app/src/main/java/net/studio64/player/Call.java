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

/**
 * Small callbacks as one top-level class. Written without anonymous classes and without generic
 * interfaces on purpose: no synthetic members (inner-class fields, bridge methods), which the
 * standalone d8 of build-tools 34 fails on when run on JDK 21 (see README).
 */
@SuppressWarnings("rawtypes")
final class Call implements Runnable, ValueCallback, Comparator {
    static final int JS = 1, BACK = 2, IMPORT = 3, PICK = 4, HOME = 5, SORT = 6, BUNDLED = 7;
    private final MainActivity a;
    private final int kind;
    private final Object arg;

    Call(MainActivity a, int kind, Object arg) { this.a = a; this.kind = kind; this.arg = arg; }

    @Override public void run() {
        switch (kind) {
            case JS: a.web.evaluateJavascript((String) arg, null); break;
            case IMPORT: new Importer(a).run((Uri) arg); break;
            case BUNDLED: new Importer(a).run((java.io.InputStream) arg, true); break;
            case PICK: a.pickZip(); break;
            case HOME: a.goHome(); break;
            default: break;
        }
    }

    /** the answer of window.__s64back(): 'handled', or leave the game */
    @Override public void onReceiveValue(Object value) {
        if (value == null || !String.valueOf(value).contains("handled")) a.goHome();
    }

    /** newest game first */
    @Override public int compare(Object x, Object y) { return ((File) y).getName().compareTo(((File) x).getName()); }
}

final class ConsoleClient extends WebChromeClient {
    @Override public boolean onConsoleMessage(ConsoleMessage m) {
        android.util.Log.d("S64", m.message() + " (" + m.sourceId() + ":" + m.lineNumber() + ")");
        return true;
    }
}
