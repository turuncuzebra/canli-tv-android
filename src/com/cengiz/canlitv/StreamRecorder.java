package com.cengiz.canlitv;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Radyo (MP3 / AAC / ICY) ve HLS olmayan TV akışları için kayıt: yayını olduğu gibi
 * indirip tek dosyaya yazar. HLS (.m3u8) için {@link HlsRecorder} kullanılır.
 *
 * <ul>
 *   <li>Ses kaydı → Music/UMay-Radyo (galeride ses dosyası)</li>
 *   <li>TV kaydı  → Movies/TV-Kayitlari (.ts, ses dahil)</li>
 * </ul>
 */
public class StreamRecorder {

    public interface Listener {
        void onInfo(String msg);
        void onError(String msg);
        void onStopped(String path, long bytes);
    }

    private volatile boolean running = false;
    private volatile Thread worker;
    private volatile OutputStream out;
    private volatile HttpURLConnection conn;
    private volatile Listener listener;
    private volatile String savedPath = "";

    public boolean isRunning() {
        Thread w = worker;
        return running || (w != null && w.isAlive());
    }

    public String savedPath() {
        return savedPath;
    }

    public void start(final Context ctx, final String streamUrl, final String baseName,
                      final boolean audioOnly, Listener l) {
        if (isRunning()) {
            if (l != null) l.onError(I18n.t(ctx, "Önceki kayıt kapanıyor, bir saniye sonra tekrar dene"));
            return;
        }
        listener = l;
        running = true;
        worker = new Thread(new Runnable() {
            @Override public void run() {
                Uri pendingUri = null;
                long total = 0;
                long recStart = System.currentTimeMillis();
                String fname = "";
                ContentResolver cr = ctx.getContentResolver();
                try {
                    String safe = baseName.replaceAll("[^A-Za-z0-9]+", "_");
                    fname = safe + "_" + System.currentTimeMillis();

                    HttpURLConnection c = (HttpURLConnection) new URL(streamUrl).openConnection();
                    conn = c;
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    c.setRequestProperty("User-Agent", Net.PLAYER_UA);
                    c.setRequestProperty("Icy-MetaData", "0");
                    try {
                        java.util.Map<String, String> h = Net.playerHeaders();
                        if (h != null) {
                            for (java.util.Map.Entry<String, String> e : h.entrySet()) {
                                if (e.getKey() != null && e.getValue() != null
                                        && !"User-Agent".equalsIgnoreCase(e.getKey())) {
                                    c.setRequestProperty(e.getKey(), e.getValue());
                                }
                            }
                        }
                    } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
                    c.connect();
                    int code = c.getResponseCode();
                    if (code < 200 || code >= 300) {
                        fail(I18n.t(ctx, "Yayın adresi açılmadı") + " (HTTP " + code + ")");
                        return;
                    }
                    String type = c.getContentType() == null ? ""
                            : c.getContentType().toLowerCase(java.util.Locale.ROOT);
                    boolean aac = type.contains("aac") || type.contains("mp4a");
                    String ext = audioOnly ? (aac ? ".aac" : ".mp3") : ".ts";
                    String mime = audioOnly ? (aac ? "audio/aac" : "audio/mpeg") : "video/mp2t";
                    fname = fname + ext;

                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fname);
                        cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                        cv.put(MediaStore.MediaColumns.RELATIVE_PATH,
                                audioOnly ? "Music/UMay-Radyo" : "Movies/TV-Kayitlari");
                        Uri table = audioOnly
                                ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                                : MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
                        cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                        pendingUri = cr.insert(table, cv);
                        if (pendingUri == null) { fail(I18n.t(ctx, "Kayıt dosyası oluşturulamadı")); return; }
                        out = cr.openOutputStream(pendingUri);
                        savedPath = (audioOnly ? "Music/UMay-Radyo/" : "Movies/TV-Kayitlari/") + fname;
                    } else {
                        File dir = new File(Environment.getExternalStoragePublicDirectory(
                                audioOnly ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_MOVIES),
                                audioOnly ? "UMay-Radyo" : "TV-Kayitlari");
                        if (!dir.exists()) dir.mkdirs();
                        File f = new File(dir, fname);
                        out = new FileOutputStream(f);
                        savedPath = f.getAbsolutePath();
                    }

                    if (listener != null) listener.onInfo(I18n.t(ctx, "Kayıt başladı"));
                    InputStream in = c.getInputStream();
                    byte[] buf = new byte[16384];
                    int n;
                    while (running && (n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        total += n;
                    }
                    try { in.close(); } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
                    closeOut();
                    publish(ctx, pendingUri);
                    running = false;
                    try {
                        Prefs.saveRecordingSeconds(ctx, fname,
                                (System.currentTimeMillis() - recStart) / 1000L);
                    } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
                    if (listener != null) listener.onStopped(savedPath, total);
                } catch (Throwable e) {
                    closeOut();
                    if (running) {
                        running = false;
                        try {
                            if (pendingUri != null) cr.delete(pendingUri, null, null);
                        } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
                        if (listener != null) {
                            listener.onError(I18n.t(ctx, "Kayıt kesildi: ")
                                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
                        }
                    } else {
                        publish(ctx, pendingUri);
                        if (listener != null) listener.onStopped(savedPath, total);
                    }
                }
            }

            private void fail(String m) {
                running = false;
                if (listener != null) listener.onError(m);
            }

            private void publish(Context ctx, Uri pendingUri) {
                if (pendingUri == null || Build.VERSION.SDK_INT < 29) return;
                try {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    ctx.getContentResolver().update(pendingUri, cv, null, null);
                } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
            }
        }, "stream-recorder");
        worker.start();
    }

    private void closeOut() {
        OutputStream o = out;
        out = null;
        try { if (o != null) o.close(); } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
    }

    public void stop() {
        running = false;
        try { if (conn != null) conn.disconnect(); } catch (Throwable ignored) { CrashLog.swallowed("StreamRecorder", ignored); }
    }
}
