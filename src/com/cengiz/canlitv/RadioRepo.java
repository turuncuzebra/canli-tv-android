package com.cengiz.canlitv;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * Radyo listesi: secilen ulkeye gore.
 *
 * - "tr"  -> uygulamanin icindeki radios.m3u (internet gerekmez)
 * - diger -> radio-browser.info acik API'sinden o ulkenin en cok dinlenen istasyonlari
 *            indirilir, files/radio_<cc>.m3u olarak onbelleklenir (bir kez indirilir).
 *
 * Sunucu kapali/ag yoksa: onbellek varsa o, yoksa bos liste (uygulama cokmez).
 */
public final class RadioRepo {

    private static final String TAG = "UmayRadio";
    private static final String API = "https://de1.api.radio-browser.info/json/stations/search";

    public static final List<String> NAMES = new ArrayList<String>();
    public static final List<String> META = new ArrayList<String>();
    public static final List<String> URLS = new ArrayList<String>();

    private static String loadedCountry = null;
    public static boolean downloading = false;

    /** 9.89: istasyon başına yedek adresler (assets/backup_radio.json). */
    private static final java.util.Map<String, String[]> FALLBACK =
            new java.util.HashMap<String, String[]>();
    private static boolean backupsLoaded = false;

    private static void loadBackups(Context c) {
        if (backupsLoaded) return;
        backupsLoaded = true;
        java.io.InputStream in = null;
        try {
            in = c.getAssets().open("backup_radio.json");
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            JSONObject o = new JSONObject(bo.toString("UTF-8"));
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String key = it.next();
                JSONArray arr = o.optJSONArray(key);
                if (arr == null || arr.length() == 0) continue;
                String[] list = new String[arr.length()];
                for (int i = 0; i < arr.length(); i++) list[i] = arr.optString(i, null);
                FALLBACK.put(key, list);
            }
        } catch (Throwable ignored) {
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) { }
        }
    }

    /** İstasyonun yedek adresleri (yoksa null). */
    public static String[] fallbacks(Context c, String url) {
        if (url == null) return null;
        loadBackups(c);
        return FALLBACK.get(url);
    }

    private RadioRepo() { }

    public static String country(Context c) {
        return Prefs.country(c);
    }

    private static File cacheFile(Context c, String cc) {
        return new File(c.getFilesDir(), "radio_" + cc + ".m3u");
    }

    /** Listeyi (onbellek veya gomulu) yukler. */
    public static synchronized void ensure(Context c) {
        String cc = country(c);
        if (cc.equals(loadedCountry) && !NAMES.isEmpty()) return;
        loadedCountry = cc;
        NAMES.clear();
        META.clear();
        URLS.clear();

        if ("tr".equals(cc)) {
            readStream(c, openAsset(c));
            sortPopular(cc);
            addCustoms(c);
            return;
        }
        File f = cacheFile(c, cc);
        if (f.exists()) {
            try {
                readStream(c, new java.io.FileInputStream(f));
                sortPopular(cc);
                addCustoms(c);
                return;
            } catch (Exception e) {
                Log.w(TAG, "onbellek okunamadi: " + e);
            }
        }
        // onbellek yok: gomulu TR listesini gecici goster, indirme baslatilabilir
    }

    /** Kullanicinin internetten arayip ekledigi istasyonlar en başa. */
    private static void addCustoms(Context c) {
        java.util.List<String[]> mine = Prefs.customRadios(c);
        if (mine.isEmpty()) return;
        int at = 0;
        for (String[] r : mine) {
            if (URLS.contains(r[1])) continue;
            NAMES.add(at, r[0]);
            META.add(at, "kendi listem · internet");
            URLS.add(at, r[1]);
            at++;
        }
    }

    /** Bilinen/en çok dinlenen istasyonlar başa (ülke listesi varsa). */
    private static void sortPopular(String cc) {
        int n = NAMES.size();
        if (n < 2) return;
        final String country = cc;
        java.util.List<Integer> idx = new java.util.ArrayList<Integer>();
        for (int i = 0; i < n; i++) idx.add(i);
        java.util.Collections.sort(idx, new java.util.Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                int ra = Popular.radioRank(country, NAMES.get(a));
                int rb = Popular.radioRank(country, NAMES.get(b));
                if (ra != rb) return ra < rb ? -1 : 1;
                return a < b ? -1 : (a.equals(b) ? 0 : 1);   // esitse eski sira korunur
            }
        });
        java.util.List<String> names = new java.util.ArrayList<String>(NAMES);
        java.util.List<String> metas = new java.util.ArrayList<String>(META);
        java.util.List<String> urls = new java.util.ArrayList<String>(URLS);
        NAMES.clear(); META.clear(); URLS.clear();
        // v10.37 DUZELTME: eskiden "ayni marka" kurali vardi ve marka adi ICEREN her
        // istasyonu eliyordu. Sonuc: 31 istasyonluk listede "Süper FM 99.9",
        // "SUPER FM 2", "Metro fm turkey", "Joy FM Istanbul" gibi GERCEK istasyonlar
        // sessizce kayboluyordu (liste 24'e dusuyordu). Artik yalnizca
        // (a) ayni normalize ada veya (b) ayni yayin adresine sahip kayitlar tekrarlanir.
        java.util.HashSet<String> seenName = new java.util.HashSet<String>();
        java.util.HashSet<String> seenUrl = new java.util.HashSet<String>();
        for (int i : idx) {
            String nameKey = ascii(names.get(i)).toLowerCase(java.util.Locale.ROOT)
                    .replaceAll("[^a-z0-9]", "");
            String urlKey = streamKey(urls.get(i));
            if (nameKey.length() > 0 && !seenName.add(nameKey)) continue;
            if (urlKey.length() > 0 && !seenUrl.add(urlKey)) continue;
            NAMES.add(names.get(i));
            META.add(metas.get(i));
            URLS.add(urls.get(i));
        }
    }

    /**
     * Yayin adresi kimligi: ayni sunucu + ayni yol ise ayni yayindir.
     * "...:10997/;" ile "...:10997/stream?type=http" ayni kaynaga cikar.
     */
    private static String streamKey(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            String host = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.ROOT);
            int port = u.getPort() > 0 ? u.getPort() : ("https".equals(u.getProtocol()) ? 443 : 80);
            String path = u.getPath() == null ? "" : u.getPath().toLowerCase(java.util.Locale.ROOT)
                    .replaceAll("/+$", "").replace("/;", "");
            return host + ":" + port + path;
        } catch (Throwable t) {
            return "";
        }
    }

    /** Türkçe harfleri sadeleştirir (marka karşılaştırması için). */
    private static String ascii(String s) {
        return s.replace('ü', 'u').replace('Ü', 'U').replace('ş', 's').replace('Ş', 'S')
                .replace('ç', 'c').replace('Ç', 'C').replace('ğ', 'g').replace('Ğ', 'G')
                .replace('ı', 'i').replace('İ', 'I').replace('ö', 'o').replace('Ö', 'O')
                .replace(" ", "").replace("-", "");
    }

    /** O ulke icin indirme gerekiyor mu? */
    public static boolean needsDownload(Context c) {
        String cc = country(c);
        return !"tr".equals(cc) && !cacheFile(c, cc).exists();
    }

    /** Ayni ulke icin tekrar yukle (indirme sonrasi). */
    public static synchronized void reload(Context c) {
        loadedCountry = null;
        ensure(c);
    }

    private static java.io.InputStream openAsset(Context c) {
        try {
            return c.getAssets().open("radios.m3u");
        } catch (Exception e) {
            return null;
        }
    }

    private static void readStream(Context c, java.io.InputStream in) {
        if (in == null) return;
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line, info = null;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0) continue;
                if (line.startsWith("#EXTINF")) {
                    info = line.substring(line.indexOf(',') + 1).trim();
                } else if (!line.startsWith("#") && info != null) {
                    // 9.89: 2 kez açılmayan istasyon listeden tamamen kalkıyordu; TRT Radyo 1
                    // gibi istasyonlar bir süre sonra hiç görünmüyordu (31 → 24).
                    // Artık yalnız kullanıcı "listeden gizle" derse kalkar; kalanlar ⚠ ile durur.
                    String[] p = info.split("\\|");
                    NAMES.add(p.length > 0 ? p[0].trim() : "Radyo");
                    META.add(p.length > 1 ? (p[1].trim() + (p.length > 2 ? " · " + p[2].trim() : ""))
                            : "internet");
                    URLS.add(line);
                    info = null;
                }
            }
            r.close();
        } catch (Exception e) {
            Log.w(TAG, "liste okunamadi: " + e);
        }
    }

    /**
     * Ulkenin radyolarini indirir (arka planda cagrilmali).
     * radio-browser.info: ucretsiz, API anahtari gerektirmez.
     */
    public static void download(final Context c, final Runnable onDone) {
        if (downloading) return;
        downloading = true;
        final String cc = country(c);
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok = false;
                try {
                    String q = API + "?countrycode=" + URLEncoder.encode(cc.toUpperCase(java.util.Locale.ROOT), "UTF-8")
                            + "&hidebroken=true&order=clickcount&reverse=true&limit=80";
                    HttpURLConnection con = (HttpURLConnection) new URL(q).openConnection();
                    con.setConnectTimeout(15000);
                    con.setReadTimeout(20000);
                    con.setRequestProperty("User-Agent", "UMAY-Multi-TV/1.0");
                    con.setRequestProperty("Accept", "application/json");
                    if (con.getResponseCode() == 200) {
                        BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String l;
                        while ((l = r.readLine()) != null) sb.append(l);
                        r.close();
                        ok = save(cc, new JSONArray(sb.toString()), c);
                    }
                    con.disconnect();
                } catch (Throwable t) {
                    Log.w(TAG, "radyo indirme hatasi: " + t);
                }
                downloading = false;
                if (ok) reload(c);
                if (onDone != null) onDone.run();
            }
        }, "radio-dl").start();
    }

    /**
     * Yayını hızlıca yoklar: ilk baytı okuyabiliyorsak çalıyor sayılır.
     * radio-browser "hidebroken" işaretine rağmen ölü adres döndürebiliyor.
     */
    public static boolean alive(String url) {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(4000);
            con.setReadTimeout(5000);
            con.setInstanceFollowRedirects(true);
            con.setRequestProperty("User-Agent", "UMAY-Multi-TV/1.0");
            con.setRequestProperty("Icy-MetaData", "0");
            if (con.getResponseCode() / 100 != 2) return false;
            java.io.InputStream in = con.getInputStream();
            int b = in.read();
            in.close();
            return b >= 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (con != null) try { con.disconnect(); } catch (Exception ignored) { }
        }
    }

    /** Adresleri paralel yoklar; ölüleri atar. */
    private static List<String[]> filterAlive(List<String[]> all) {
        List<String[]> keep = new java.util.ArrayList<String[]>();
        try {
            java.util.concurrent.ExecutorService pool =
                    java.util.concurrent.Executors.newFixedThreadPool(8);
            List<java.util.concurrent.Future<Boolean>> fs =
                    new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
            for (final String[] e : all) {
                fs.add(pool.submit(new java.util.concurrent.Callable<Boolean>() {
                    @Override public Boolean call() { return alive(e[2]); }
                }));
            }
            for (int i = 0; i < all.size(); i++) {
                try {
                    if (fs.get(i).get(8, java.util.concurrent.TimeUnit.SECONDS)) keep.add(all.get(i));
                } catch (Throwable ignored) { }
            }
            pool.shutdownNow();
        } catch (Throwable t) {
            return all;
        }
        // Aşırı eleme olursa (ağ kısıtlı) listeyi boş bırakma
        return keep.size() >= 20 ? keep : all;
    }

    private static boolean save(String cc, JSONArray arr, Context c) throws Exception {
        List<String[]> all = new java.util.ArrayList<String[]>();
        for (int i = 0; i < arr.length() && all.size() < 80; i++) {
            JSONObject o = arr.getJSONObject(i);
            String url = o.optString("url_resolved", "");
            if (url.length() == 0) url = o.optString("url", "");
            String name = o.optString("name", "").trim();
            if (url.length() == 0 || name.length() == 0) continue;
            if (name.contains("|")) name = name.replace('|', ' ');
            String codec = o.optString("codec", "MP3");
            String bitrate = o.optString("bitrate", "");
            String city = o.optString("state", "");
            if (city.length() == 0) city = o.optString("country", cc.toUpperCase(java.util.Locale.ROOT));
            String meta = codec.toUpperCase(java.util.Locale.ROOT) + (bitrate.length() > 0 ? " · " + bitrate + " kbps" : "")
                    + " | " + city;
            all.add(new String[]{name, meta, url});
        }
        if (all.isEmpty()) return false;

        List<String[]> good = filterAlive(all);
        StringBuilder out = new StringBuilder("#EXTM3U\n");
        for (String[] e : good) {
            out.append("#EXTINF:-1,").append(e[0]).append(" | ").append(e[1]).append('\n')
               .append(e[2]).append('\n');
        }
        int added = good.size();
        if (added == 0) return false;
        File f = cacheFile(c, cc);
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(out.toString().getBytes("UTF-8"));
        fos.close();
        Log.i(TAG, cc + " icin " + added + " radyo kaydedildi");
        return true;
    }
}
