package com.cengiz.canlitv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * v10.31: uygulama içi güncelleme denetimi.
 *
 * <p>Sürüm bilgisi GitHub'daki {@code update.json} dosyasında durur:
 * <pre>{"versionCode":140,"versionName":"10.31","url":"...apk","notes":"..."}</pre>
 *
 * <p>v10.77: Play AAB derlemesinde ({@code BuildConfig.PLAY_ONLY = true}) bu sınıf
 * yalnızca mağaza sayfasını açar. APK indirme/kurulum akışı {@link ApkUpdate}
 * sınıfındadır ve Play derlemesine derlenmez.
 */
public final class Update {

    /** Sürüm bildirimi (depo herkese açık, kimlik doğrulama gerekmez). */
    static final String MANIFEST_URL =
            "https://raw.githubusercontent.com/gecekargosu/canli-tv-android/main/update.json";

    private Update() { }

    /** Sonuç: info null ise hata metni dolu olur. Ana iş parçacığında çağrılır. */
    public interface Cb {
        void onResult(JSONObject info, String error);
    }

    public static int installedCode(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return (int) p.getLongVersionCode();
            return p.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public static String installedName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    /** Sürüm dosyasını indirir (ağ işi arka planda). */
    public static void check(final Activity a, final Cb cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                JSONObject info = null;
                String err = null;
                HttpURLConnection con = null;
                try {
                    con = (HttpURLConnection) new URL(
                            MANIFEST_URL + "?t=" + System.currentTimeMillis()).openConnection();
                    con.setConnectTimeout(8000);
                    con.setReadTimeout(10000);
                    con.setRequestProperty("User-Agent", "Mozilla/5.0 UMAYMultiTV");
                    con.setRequestProperty("Cache-Control", "no-cache");
                    int st = con.getResponseCode();
                    if (st != 200) {
                        err = "HTTP " + st;
                    } else {
                        InputStream in = con.getInputStream();
                        ByteArrayOutputStream bo = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                        in.close();
                        info = new JSONObject(bo.toString("UTF-8"));
                        if (info.optInt("versionCode", 0) <= 0) {
                            info = null;
                            err = "Sürüm bilgisi okunamadı";
                        }
                    }
                } catch (Exception e) {
                    err = e.getClass().getSimpleName();
                } finally {
                    if (con != null) try { con.disconnect(); } catch (Exception ignored) { }
                }
                final JSONObject fInfo = info;
                final String fErr = err;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (a.isFinishing()) return;
                        cb.onResult(fInfo, fErr);
                    }
                });
            }
        }, "update-check").start();
    }

    /** Sunucudaki sürüm kuruludan yeni mi? */
    public static boolean newer(Context c, JSONObject info) {
        return info != null && info.optInt("versionCode", 0) > installedCode(c);
    }

    /**
     * Güncelleme isteği.
     *
     * <p>Play AAB derlemesinde ({@code PLAY_ONLY}) yalnızca Google Play mağaza
     * sayfası açılır; APK indirilmez ve kurulmaz. GitHub/public APK derlemesinde
     * eski indirme + kurulum akışı ({@link ApkUpdate}) çalışır.
     */
    public static void downloadAndInstall(final Activity a, final JSONObject info) {
        if (BuildConfig.PLAY_ONLY) {
            Toast.makeText(a, "Yeni sürüm Play'de · mağaza sayfası açılıyor", Toast.LENGTH_LONG).show();
            openPlay(a);
            return;
        }
        ApkUpdate.downloadAndInstall(a, info);
    }

    /** Play mağaza sayfasını açar (market:// yoksa web). */
    static void openPlay(Context c) {
        String pkg = c.getPackageName();
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + pkg));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
            } catch (Exception ignored) { CrashLog.swallowed("Update", ignored); }
        }
    }
}
