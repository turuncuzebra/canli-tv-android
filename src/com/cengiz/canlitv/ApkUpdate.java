package com.cengiz.canlitv;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;

/**
 * v10.77: APK indirip kurma akışı (yalnız GitHub/public APK derlemesi).
 *
 * <p>Play AAB derlemesinde {@code BuildConfig.PLAY_ONLY = true} olduğu için bu
 * sınıfa çağrı Play derlemesine hiç girmez; R8 sınıfı tümüyle çıkarır. Böylece
 * Play paketinde APK indirme ve {@code package-archive} kurulum kodu bulunmaz.
 */
final class ApkUpdate {

    private static final String FILE_NAME = "umay-multi-tv-update.apk";

    private ApkUpdate() { }

    /**
     * Yeni APK'yı indirir; indirme bitince sistem kurulum ekranını açar.
     * Bilinmeyen kaynak izni yoksa önce izin ekranına gönderir.
     */
    // Android 33+ dalında RECEIVER_EXPORTED veriliyor; eski sürümlerde bayrak yok.
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    static void downloadAndInstall(final Activity a, final JSONObject info) {
        String url = info == null ? "" : info.optString("url", "").trim();
        if (url.length() == 0) {
            Toast.makeText(a, "Güncelleme adresi tanımlı değil", Toast.LENGTH_LONG).show();
            return;
        }
        // REQUEST_INSTALL_PACKAGES izni yoksa (Play paketi) mağaza sayfası açılır.
        if (!installDeclared(a)) {
            Toast.makeText(a, "Yeni sürüm Play'de · mağaza sayfası açılıyor", Toast.LENGTH_LONG).show();
            Update.openPlay(a);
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
                } catch (Exception ignored) { CrashLog.swallowed("ApkUpdate", ignored); }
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
                    try { c.unregisterReceiver(this); } catch (Exception ignored) { CrashLog.swallowed("ApkUpdate", ignored); }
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

    /** Bu paket kendi APK'sını kurma iznini taşıyor mu? (Play paketinde yok.) */
    private static boolean installDeclared(Context c) {
        try {
            String[] req = c.getPackageManager()
                    .getPackageInfo(c.getPackageName(), android.content.pm.PackageManager.GET_PERMISSIONS)
                    .requestedPermissions;
            if (req != null) {
                for (String p : req) {
                    if (android.Manifest.permission.REQUEST_INSTALL_PACKAGES.equals(p)) return true;
                }
            }
        } catch (Exception ignored) { CrashLog.swallowed("ApkUpdate", ignored); }
        return false;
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
