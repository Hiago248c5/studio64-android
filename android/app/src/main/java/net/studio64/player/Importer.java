package net.studio64.player;

import android.net.Uri;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Imports what the library accepts (runs on a background thread):
 *  - a playable game (Studio 64: Share → Playable game): a whole static web build. Its runtime
 *    (the player, the engine, the game data) also becomes the app's engine, files/engine/;
 *  - a hack file (.s64hack, how hacks are shared: no Nintendo content). It is played with the
 *    engine: only its data/hack.json and assets live in files/hacks/<id>/, the rest is served
 *    from files/engine/;
 *  - the pack the cloud build makes: a playable game with more hacks in s64hacks/*.s64hack.
 * Errors are reported as codes; the page translates them.
 */
final class Importer {
    private final MainActivity a;
    private int imported = 0;
    private String lastName = "";
    private boolean engineSet = false;
    private boolean bundled = false;

    Importer(MainActivity a) { this.a = a; }

    // what the player does not need from a project (server/hackfile.js: NOT_PLAYED)
    private static final String[] NOT_PLAYED = {"chat", "changes", "redo", "sessionId", "model", "assetTrash"};

    /** a file the user picked */
    void run(Uri uri) {
        InputStream in = null;
        try { in = a.getContentResolver().openInputStream(uri); } catch (Exception ignored) { }
        run(in, false);
    }

    static volatile boolean busy = false;

    /** a stream: the picked file, or the pack built into a personal APK (assets/bundled/pack.zip) */
    void run(InputStream src, boolean bundled) {
        busy = true;
        this.bundled = bundled;
        if (bundled) progress(2, "first", "");
        File tmp = new File(a.getCacheDir(), "import.bin");
        JSONObject res = new JSONObject();
        try {
            if (src == null) throw new IOException("code:read");
            try (InputStream in = src; OutputStream os = new FileOutputStream(tmp)) {
                MainActivity.copy(in, os);
            } catch (SecurityException se) {
                throw new IOException("code:read");
            }
            ZipFile zip;
            try { zip = new ZipFile(tmp); }
            catch (ZipException notZip) { throw new IOException(isRom(tmp) ? "code:rom" : "code:not_zip"); }
            try {
                String prefix = playablePrefix(zip);
                if (prefix != null) importPlayable(zip, prefix);
                else if (isHackFile(zip)) importHack(zip, null);
                else throw new IOException("code:" + classify(zip));
            } finally {
                zip.close();
            }
            res.put("ok", true);
            res.put("name", lastName);
            res.put("count", imported);
            res.put("engine", engineSet);
            res.put("bundled", bundled);
            if (bundled) a.markBundled();
        } catch (Exception ex) {
            String m = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            try {
                res.put("ok", false);
                if (m.startsWith("code:")) res.put("code", m.substring(5));
                else { res.put("code", "other"); res.put("detail", m); }
            } catch (Exception ignored) { }
        } finally {
            tmp.delete();
            busy = false;
        }
        a.js("window.s64onImport && s64onImport(" + res + ")");
    }

    private void progress(int pct, String code, String arg) {
        a.js("window.s64onProgress && s64onProgress(" + Math.max(0, Math.min(100, pct)) + "," + JSONObject.quote(code) + "," + JSONObject.quote(arg == null ? "" : arg) + ")");
    }

    // ---- a playable game ----------------------------------------------------------------------

    /** index.html next to engine/*.wasm, maybe inside a folder; null when this is not one. */
    static String playablePrefix(ZipFile zip) {
        String prefix = null;
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            String n = e.nextElement().getName().replace('\\', '/');
            int k = n.lastIndexOf("engine/");
            if (k >= 0 && n.endsWith(".wasm")) {
                String p = n.substring(0, k);
                if (zip.getEntry(p + "index.html") != null && (prefix == null || p.length() < prefix.length())) prefix = p;
            }
        }
        return prefix;
    }

    /** Files of a playable game that belong to its hack, not to the runtime. */
    private static boolean hackOwned(String rel) {
        return rel.equals("data/hack.json") || rel.startsWith("assets/") || rel.startsWith("cover.")
            || rel.startsWith("s64hacks/") || rel.equals("README.txt") || rel.equals(".s64meta.json");
    }

    private void importPlayable(ZipFile zip, String prefix) throws Exception {
        String id = newId();
        File part = new File(a.hacksDir(), id + ".part");
        File eng = new File(a.getFilesDir(), "engine.part");
        MainActivity.deleteTree(part);
        MainActivity.deleteTree(eng);
        part.mkdirs();
        eng.mkdirs();
        String rootH = part.getCanonicalPath() + File.separator, rootE = eng.getCanonicalPath() + File.separator;
        int total = Math.max(1, zip.size()), i = 0;
        long bytes = 0;
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            ZipEntry z = e.nextElement();
            i++;
            String n = z.getName().replace('\\', '/');
            if (!n.startsWith(prefix) || z.isDirectory()) continue;
            String rel = n.substring(prefix.length());
            if (rel.isEmpty() || rel.startsWith("s64hacks/")) continue;
            // the hack's own files go to the game; the runtime to the engine (shared by .s64hack games)
            File f = hackOwned(rel) ? new File(part, rel) : new File(eng, rel);
            String root = hackOwned(rel) ? rootH : rootE;
            if (!f.getCanonicalPath().startsWith(root)) continue; // no "../" escapes
            f.getParentFile().mkdirs();
            try (InputStream in = zip.getInputStream(z); OutputStream os = new FileOutputStream(f)) { bytes += MainActivity.copy(in, os); }
            if (i % 8 == 0) progress(5 + 70 * i / total, bundled ? "first" : "extract", String.valueOf(bytes >> 20));
        }
        // the engine: replaced by the newest one
        File engine = a.engineDir();
        File old = new File(a.getFilesDir(), "engine.old");
        MainActivity.deleteTree(old);
        if (engine.exists() && !engine.renameTo(old)) throw new IOException("code:save");
        if (!eng.renameTo(engine)) throw new IOException("code:save");
        MainActivity.deleteTree(old);
        engineSet = true;

        File hj = new File(part, "data/hack.json");
        String name = "", author = "";
        if (hj.isFile()) {
            try {
                JSONObject h = new JSONObject(readText(new FileInputStream(hj)));
                name = h.optString("name", "");
                JSONObject m = h.optJSONObject("meta");
                if (m != null) author = m.optString("author", "");
            } catch (Exception ignored) { /* keep the defaults */ }
            finish(part, id, name, author, "playable");
        } else {
            MainActivity.deleteTree(part); // only a runtime
        }

        // the cloud build's pack: more hacks inside
        int k = 0;
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            ZipEntry z = e.nextElement();
            String n = z.getName().replace('\\', '/');
            if (z.isDirectory() || !n.startsWith(prefix + "s64hacks/") || !n.toLowerCase(Locale.ROOT).endsWith(".s64hack")) continue;
            k++;
            progress(80 + Math.min(19, k * 3), bundled ? "first" : "hack", n.substring(n.lastIndexOf('/') + 1));
            File inner = new File(a.getCacheDir(), "inner.s64hack");
            try (InputStream in = zip.getInputStream(z); OutputStream os = new FileOutputStream(inner)) { MainActivity.copy(in, os); }
            try (ZipFile hz = new ZipFile(inner)) {
                if (isHackFile(hz)) importHack(hz, null);
            } catch (Exception ignored) { /* skip a broken one */ }
            inner.delete();
        }
    }

    // ---- a hack file (.s64hack) ---------------------------------------------------------------

    static boolean isHackFile(ZipFile zip) {
        if (zip.getEntry("project.json") == null) return false;
        ZipEntry m = zip.getEntry("manifest.json");
        if (m == null) return true;
        try {
            JSONObject man = new JSONObject(readText(zip.getInputStream(m)));
            return man.optString("format", "studio64-hack").startsWith("studio64");
        } catch (Exception e) { return true; }
    }

    private void importHack(ZipFile zip, String forcedName) throws Exception {
        if (!a.engineDir().isDirectory() || !new File(a.engineDir(), "index.html").isFile()) throw new IOException("code:need_engine");
        JSONObject man = new JSONObject();
        ZipEntry me = zip.getEntry("manifest.json");
        if (me != null) { try { man = new JSONObject(readText(zip.getInputStream(me))); } catch (Exception ignored) { } }
        progress(30, "convert", "");
        JSONObject doc;
        try { doc = new JSONObject(readText(zip.getInputStream(zip.getEntry("project.json")))); }
        catch (Exception bad) { throw new IOException("code:bad_hack"); }
        String pid = man.optString("id", doc.optString("id", ""));

        // what the player reads (server/hackfile.js: playData)
        for (String k : NOT_PLAYED) doc.remove(k);
        doc.put("format", "studio64-play");
        JSONObject patch = new JSONObject();
        JSONObject areas = doc.optJSONObject("areas");
        JSONObject world = doc.optJSONObject("world");
        patch.put("areas", areas == null ? new JSONObject() : areas);
        patch.put("world", world == null ? new JSONObject() : world);
        doc.put("patch", patch);

        String id = newId();
        File part = new File(a.hacksDir(), id + ".part");
        MainActivity.deleteTree(part);
        new File(part, "data").mkdirs();
        try (OutputStream os = new FileOutputStream(new File(part, "data/hack.json"))) { os.write(doc.toString().getBytes(StandardCharsets.UTF_8)); }

        // its files: files/assets/{id}/x.png -> assets/project/x.png (window.studioAssetBase)
        String root = part.getCanonicalPath() + File.separator;
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            ZipEntry z = e.nextElement();
            String n = z.getName().replace('\\', '/');
            if (z.isDirectory()) continue;
            String rel = null;
            if (n.startsWith("files/")) {
                String[] segs = n.substring(6).split("/");
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < segs.length; j++) {
                    String s = segs[j];
                    if (s.equals("{id}") || (!pid.isEmpty() && s.equals(pid))) s = "project";
                    else if (s.startsWith("{id}.")) s = pid + s.substring(4);
                    if (j > 0) sb.append('/');
                    sb.append(s);
                }
                rel = sb.toString();
                if (!rel.startsWith("assets/")) rel = "assets/" + rel;
            } else if (n.startsWith("cover.")) rel = n;
            if (rel == null) continue;
            File f = new File(part, rel);
            if (!f.getCanonicalPath().startsWith(root)) continue;
            f.getParentFile().mkdirs();
            try (InputStream in = zip.getInputStream(z); OutputStream os = new FileOutputStream(f)) { MainActivity.copy(in, os); }
        }
        String name = forcedName != null ? forcedName : doc.optString("name", man.optString("name", ""));
        JSONObject meta = doc.optJSONObject("meta");
        String author = meta != null ? meta.optString("author", man.optString("author", "")) : man.optString("author", "");
        finish(part, id, name, author, "s64hack");
    }

    // ---- shared ---------------------------------------------------------------------------------

    private void finish(File part, String id, String name, String author, String kind) throws Exception {
        JSONObject meta = new JSONObject();
        meta.put("name", name);
        meta.put("author", author);
        meta.put("kind", kind);
        meta.put("size", treeSize(part));
        meta.put("imported", System.currentTimeMillis());
        try (OutputStream os = new FileOutputStream(new File(part, ".s64meta.json"))) { os.write(meta.toString().getBytes(StandardCharsets.UTF_8)); }
        if (!part.renameTo(new File(a.hacksDir(), id))) throw new IOException("code:save");
        imported++;
        lastName = name;
    }

    private static int seq = 0;

    private static synchronized String newId() {
        seq = (seq + 1) % 1296;
        String s = Integer.toString(seq, 36);
        return "h" + Long.toString(System.currentTimeMillis(), 36) + (s.length() < 2 ? "0" + s : s);
    }

    static long treeSize(File f) {
        if (f.isFile()) return f.length();
        long n = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) n += treeSize(k);
        return n;
    }

    static String readText(InputStream in) throws IOException {
        return new String(MainActivity.readAll(in), StandardCharsets.UTF_8);
    }

    /** What a .zip that is not something to import is, so the message can say what to do instead. */
    static String classify(ZipFile zip) {
        boolean manifest = false, gradle = false, studio = false, rom = false, playHtml = false;
        for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            String n = e.nextElement().getName().replace('\\', '/').toLowerCase(Locale.ROOT);
            String base = n.substring(n.lastIndexOf('/') + 1);
            if (base.equals("androidmanifest.xml")) manifest = true;
            if (base.equals("settings.gradle") || base.equals("build_apk.sh") || base.equals("build-apk.yml")) gradle = true;
            if (base.equals("start-studio64.sh") || base.equals("start studio 64.bat") || n.contains("engine-upstream/")) studio = true;
            if (base.endsWith(".z64") || base.endsWith(".n64") || base.endsWith(".v64")) rom = true;
            if (base.equals("play.html")) playHtml = true;
        }
        if (manifest && gradle) return "app_source";
        if (studio || playHtml) return "studio_itself";
        if (rom) return "rom";
        return "not_game";
    }

    /** an N64 ROM in any byte order (.z64, .v64, .n64) */
    static boolean isRom(File f) {
        try (InputStream in = new FileInputStream(f)) {
            byte[] b = new byte[4];
            if (in.read(b) != 4) return false;
            int m = ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255);
            return m == 0x80371240 || m == 0x37804012 || m == 0x40123780;
        } catch (IOException e) { return false; }
    }

}
