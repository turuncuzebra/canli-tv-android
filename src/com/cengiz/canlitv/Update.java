package com.cengiz.canlitv;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * v10.31: uygulama içi güncelleme.
 *
 * <p>Sürüm bilgisi GitHub'daki {@code update.json} dosyasında durur:
 * <pre>{"versionCode":140,"versionName":"10.31","url":"...apk","notes":"..."}</pre>
 * Kullanıcı Ayarlar → "Güncelleme denetle" satırına basınca:
 * <ol>
 *   <li>sürüm dosyası indirilir (8 sn zaman aşımı, hata sessizce bildirilir),</li>
 *   <li>kurulu sürümden yeniyse APK DownloadManager ile indirilir,</li>
 *   <li>indirme bitince sistem kurulum ekranı açılır (FileProvider + ACTION_VIEW).</li>
 * </ol>
 * Play'den gelen sürümlerde de çalışır: kurulum izni (bilinmeyen kaynak) yoksa
 * kullanıcı doğrudan ilgili ayar ekranına gönderilir.
 */
public final class Update {

    /** Sürüm bildirimi (depo herkese açık, kimlik doğrulama gerekmez). */
    static final String MANIFEST_URL =
            "https://raw.githubusercontent.com/gecekargosu/canli-tv-android/main/update.json";

    private static final String FILE_NAME = "umay-multi-tv-update.apk";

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
     * Yeni APK'yı indirir; indirme bitince sistem kurulum ekranını açar.
     * Bilinmeyen kaynak izni yoksa önce izin ekranına gönderir.
     */
    // Android 33+ dalında RECEIVER_EXPORTED veriliyor; eski sürümlerde bayrak yok.
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    public static void downloadAndInstall(final Activity a, final JSONObject info) {
        String url = info == null ? "" : info.optString("url", "").trim();
        if (url.length() == 0) {
            Toast.makeText(a, "Güncelleme adresi tanımlı değil", Toast.LENGTH_LONG).show();
            return;
        }
        // v10.74: Play'den kurulan sürümde indirme akışına HİÇ girilmez; yalnız
        // mağaza sayfası açılır (Play politikası: uygulama kendi APK'sını indirip kuramaz).
        if (fromPlay(a)) {
            Toast.makeText(a, "Yeni sürüm Play'de · mağaza sayfası açılıyor", Toast.LENGTH_LONG).show();
            openPlay(a);
            return;
        }
        // Play paketinde REQUEST_INSTALL_PACKAGES izni bilinçli olarak YOK
        // (Play politikası: Play'den dagitilan uygulama kendi APK'sını kuramaz).
        // O sürümde tek dokunuşla Play sayfası açılır.
        if (!installDeclared(a)) {
            Toast.makeText(a, "Yeni sürüm Play'de · mağaza sayfası açılıyor", Toast.LENGTH_LONG).show();
            openPlay(a);
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            boolean ok;
            try {
                ok = a.getPackageManager().canRequestPackageInstalls();
            } catch (Exception e) {
                ok = true;
            }
            if (!ok) {
                Toast.makeText(a, "Kurulum için bu uygulamaya \"bilinmeyen uygulama kurma\" izni ver, sonra tekrar dene",
                        Toast.LENGTH_LONG).show();
                try {
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + a.getPackageName())));
                } catch (Exception ignored) { }
                return;
            }
        }
        try {
            File dir = a.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir != null && !dir.exists()) dir.mkdirs();
            File old = new File(dir, FILE_NAME);
            if (old.exists()) old.delete();

            DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                Toast.makeText(a, "İndirme servisi yok", Toast.LENGTH_LONG).show();
                return;
            }
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle("UMAY Multi TV " + info.optString("versionName", ""));
            r.setDescription("Yeni sürüm indiriliyor…");
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalFilesDir(a, Environment.DIRECTORY_DOWNLOADS, FILE_NAME);
            final long id = dm.enqueue(r);

            final Activity act = a;
            BroadcastReceiver br = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    if (i == null) return;
                    if (id != i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)) return;
                    try { c.unregisterReceiver(this); } catch (Exception ignored) { }
                    File f = new File(c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), FILE_NAME);
                    if (f.exists() && f.length() > 1024 * 1024) {
                        install(c, f);
                    } else {
                        Toast.makeText(c, "İndirilen dosya eksik · tekrar dene", Toast.LENGTH_LONG).show();
                    }
                }
            };
            IntentFilter f = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) act.registerReceiver(br, f, Context.RECEIVER_EXPORTED);
            else act.registerReceiver(br, f);

            Toast.makeText(a, "İndirme başladı · bitince kurulum ekranı açılacak", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(a, "İndirilemedi: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
        }
    }

    /** Uygulama Play'den mi kuruldu? Kurulum kaynağı com.android.vending ise evet. */
    static boolean fromPlay(Context c) {
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            String installer = null;
            if (Build.VERSION.SDK_INT >= 30) {
                android.content.pm.InstallSourceInfo info =
                        pm.getInstallSourceInfo(c.getPackageName());
                installer = info == null ? null : info.getInstallingPackageName();
            } else {
                installer = pm.getInstallerPackageName(c.getPackageName());
            }
            return installer != null && installer.startsWith("com.android.vending");
        } catch (Exception e) {
            return false;
        }
    }

    /** Bu paket kendi APK'sını kurma iznini taşıyor mu? (Play paketinde yok.) */
    static boolean installDeclared(Context c) {
        try {
            String[] req = c.getPackageManager()
                    .getPackageInfo(c.getPackageName(), android.content.pm.PackageManager.GET_PERMISSIONS)
                    .requestedPermissions;
            if (req != null) {
                for (String p : req) {
                    if (android.Manifest.permission.REQUEST_INSTALL_PACKAGES.equals(p)) return true;
                }
            }
        } catch (Exception ignored) { }
        return false;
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
            } catch (Exception ignored) { }
        }
    }

    /** APK'yı sistem kurulum ekranında açar. */
    private static void install(Context c, File apk) {
        try {
            Uri u = androidx.core.content.FileProvider.getUriForFile(c,
                    c.getPackageName() + ".files", apk);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(c, "Kurulum açılamadı: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
        }
    }
}
