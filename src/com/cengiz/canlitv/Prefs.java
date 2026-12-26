package com.cengiz.canlitv;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Tum kucuk tercihleri tek yerde toplar: favoriler, son izlenenler, olu kanal sayaci, setler. */
public class Prefs {

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("canlitv", Context.MODE_PRIVATE);
    }

    // --- favoriler ---
    public static Set<String> favs(Context c) {
        return new HashSet<String>(sp(c).getStringSet("favs", new HashSet<String>()));
    }

    public static void toggleFav(Context c, String url) {
        Set<String> f = favs(c);
        if (f.contains(url)) f.remove(url); else f.add(url);
        sp(c).edit().putStringSet("favs", f).apply();
    }

    // --- son izlenenler ---
    public static List<String> recent(Context c) {
        String s = sp(c).getString("recent", "");
        List<String> out = new ArrayList<String>();
        for (String u : s.split("\n")) if (u.trim().length() > 0) out.add(u.trim());
        return out;
    }

    public static void addRecent(Context c, String url) {
        List<String> r = recent(c);
        r.remove(url);
        r.add(0, url);
        while (r.size() > 20) r.remove(r.size() - 1);
        StringBuilder b = new StringBuilder();
        for (String u : r) b.append(u).append("\n");
        sp(c).edit().putString("recent", b.toString()).apply();
    }

    // --- adres anahtari (v10.41) ---
    /**
     * Tercih anahtari: eskiden `url.hashCode()` kullaniliyordu. Java hashCode benzersiz
     * degil; iki farkli adres ayni degere dusunce kanallarin sayaç/kalite kaydi karisiyordu.
     * Artik adresin SHA-256 ozeti kullanilir. Eski kayitlar ilk okumada yeni anahtara tasinir.
     */
    public static String key(String url) {
        if (url == null) return "null";
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(url.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : d) sb.append(String.format(java.util.Locale.US, "%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return String.valueOf(url.hashCode());
        }
    }

    // --- olu kanal sayaci ---
    /** Ölü sayacı bu süreden sonra geçersiz sayılır (9.88 / K-07: 24 saat). */
    private static final long FAIL_TTL_MS = 24L * 60 * 60 * 1000;

    /**
     * 9.76: sayaç hiç sıfırlanmadığı için aylar içinde iki kez tökezleyen kanal
     * kalıcı olarak gizleniyordu (cihazda liste 128'den 32'ye düşmüştü).
     * Artık yalnız son 24 saat içindeki hatalar sayılır; eski kayıtlar yok sayılır.
     */
    public static int fails(Context c, String url) {
        SharedPreferences p = sp(c);
        String k = key(url);
        long at = p.getLong("failAt:" + k, 0L);
        if (at <= 0) {
            // v10.41 gocu: eski hashCode anahtarindaki kayit yeni anahtara tasinir.
            String old = String.valueOf(url.hashCode());
            long oat = p.getLong("failAt:" + old, 0L);
            int oc = p.getInt("fail:" + old, 0);
            if (oat > 0 && oc > 0) {
                p.edit().putInt("fail:" + k, oc).putLong("failAt:" + k, oat)
                        .remove("fail:" + old).remove("failAt:" + old).apply();
                at = oat;
            }
        }
        if (at <= 0 || System.currentTimeMillis() - at > FAIL_TTL_MS) return 0;
        return p.getInt("fail:" + k, 0);
    }

    public static void addFail(Context c, String url) {
        SharedPreferences.Editor e = sp(c).edit();
        String k = key(url);
        e.putInt("fail:" + k, fails(c, url) + 1);
        e.putLong("failAt:" + k, System.currentTimeMillis());
        e.apply();
    }

    public static void clearFails(Context c, String url) {
        String k = key(url);
        sp(c).edit().remove("fail:" + k).remove("failAt:" + k).apply();
    }

    /**
     * 9.76: "ölü kanal" sayaçları hiç sıfırlanmıyordu; aylar içinde iki kez
     * tökezleyen kanal kalıcı olarak gizleniyor ve liste 128'den 32'ye düşüyordu.
     * Doğrulanmış liste her tazelendiğinde (günlük) sayaçlar sıfırlanır.
     */
    public static void clearAllFails(Context c) {
        SharedPreferences p = sp(c);
        SharedPreferences.Editor e = p.edit();
        boolean any = false;
        for (String k : p.getAll().keySet()) {
            if (k.startsWith("fail:") || k.startsWith("failAt:")) { e.remove(k); any = true; }
        }
        if (any) e.apply();
    }

    // --- radyo istasyonu hata sayacı (v10.40) ---
    /** TV ile aynı 24 saat kuralı: eski hata kayıtları yok sayılır. */
    public static int radioFails(Context c, String url) {
        if (url == null) return 0;
        SharedPreferences p = sp(c);
        String k = key(url);
        long at = p.getLong("rfailAt:" + k, 0L);
        if (at <= 0) {
            String old = String.valueOf(url.hashCode());
            long oat = p.getLong("rfailAt:" + old, 0L);
            int oc = p.getInt("rfail:" + old, 0);
            if (oat > 0 && oc > 0) {
                p.edit().putInt("rfail:" + k, oc).putLong("rfailAt:" + k, oat)
                        .remove("rfail:" + old).remove("rfailAt:" + old).apply();
                at = oat;
            }
        }
        if (at <= 0 || System.currentTimeMillis() - at > FAIL_TTL_MS) return 0;
        return p.getInt("rfail:" + k, 0);
    }

    public static void addRadioFail(Context c, String url) {
        if (url == null) return;
        SharedPreferences.Editor e = sp(c).edit();
        String k = key(url);
        e.putInt("rfail:" + k, radioFails(c, url) + 1);
        e.putLong("rfailAt:" + k, System.currentTimeMillis());
        e.apply();
    }

    public static void clearRadioFails(Context c, String url) {
        if (url == null) return;
        String k = key(url);
        sp(c).edit().remove("rfail:" + k).remove("rfailAt:" + k).apply();
    }

    // --- radyo ipucu: ilk açılışta bir kez gösterilir (v10.43) ---
    public static boolean radioTipSeen(Context c) {
        return sp(c).getBoolean("radioTip", false);
    }

    public static void setRadioTipSeen(Context c) {
        sp(c).edit().putBoolean("radioTip", true).apply();
    }

    // --- AdMob test cihazı (kendi telefonunda test reklamı görmek için) ---
    public static boolean adTestMode(Context c) {
        return sp(c).getBoolean("adTestMode", false);
    }

    public static void setAdTestMode(Context c, boolean v) {
        sp(c).edit().putBoolean("adTestMode", v).apply();
    }

    public static String adTestHashed(Context c) {
        return sp(c).getString("adTestHashed", null);
    }

    public static void setAdTestHashed(Context c, String v) {
        sp(c).edit().putString("adTestHashed", v).apply();
    }

    // --- geliştirici (sahip) modu: yayınlanan APK'da kullanıcıya görünmez ---
    /** Gizli sahip modu (Ayarlar → Sürüm satırına 7 kez dokun). */
    /**
     * v10.50: geliştirici (sahip) modu YALNIZ sahibin telefonunda açılır.
     * Cihaz modeli tutmuyorsa bayrak açık olsa bile kapalı sayılır; böylece
     * "Ayarlar başlığına 5 dokunuş" yöntemini bilen başka kullanıcı
     * reklam kapatma / test modu satırlarını göremez.
     */
    public static boolean ownerMode(Context c) {
        // v10.80: Play (AAB) paketinde sahip/gelistirici ayarlari HIC yoktur.
        if (BuildConfig.PLAY_ONLY) return false;
        String model = android.os.Build.MODEL == null ? "" : android.os.Build.MODEL.trim();
        if (!"2506BPN68G".equalsIgnoreCase(model)) return false;
        return sp(c).getBoolean("ownerMode", false);
    }

    public static void setOwnerMode(Context c, boolean v) {
        sp(c).edit().putBoolean("ownerMode", v).apply();
    }

    /** Sahip modunda "reklamları kapat": bu telefonda hiç reklam gösterilmez. */
    public static boolean adsOff(Context c) {
        // v10.80: Play (AAB) paketinde "reklamlari kapat" ayari yok sayilir; reklamlar hep acik.
        if (BuildConfig.PLAY_ONLY) return false;
        return sp(c).getBoolean("adsOff", false);
    }

    public static void setAdsOff(Context c, boolean v) {
        sp(c).edit().putBoolean("adsOff", v).apply();
    }

    // --- reklamsız abonelik (Google Play aboneliği) ---
    /** Bu cihazda reklamsız abonelik etkin mi? */
    public static boolean subActive(Context c) {
        return sp(c).getBoolean("subActive", false);
    }

    public static void setSubActive(Context c, boolean v) {
        sp(c).edit().putBoolean("subActive", v).apply();
    }

    /** Abonelik durumu en son ne zaman Play'den okundu. */
    public static long subChecked(Context c) {
        return sp(c).getLong("subChecked", 0L);
    }

    public static void setSubChecked(Context c, long v) {
        sp(c).edit().putLong("subChecked", v).apply();
    }

    /**
     * Hata günlüğünü günde bir kez sunucuya gönder.
     * v10.35: varsayılan AÇIK — sahibin isteği: kullanıcı bir şey yapmasa da hata
     * verisi gelsin. Gönderilen veri: sürüm, cihaz modeli, Android sürümü, olay
     * satırları ve çökme metni. Kişisel içerik (izleme listesi, hesap) yok.
     * Kullanıcı Ayarlar → Hata günlüğü'nden kapatabilir.
     */
    public static boolean autoLogSend(Context c) {
        // v10.48: varsayılan KAPALI. Kullanıcı Ayarlar'dan açmadıkça hiçbir kayıt gönderilmez.
        return sp(c).getBoolean("autoLogSend", false);
    }

    /** v10.39: arka plan kanal taraması en son ne zaman çalıştı? */
    public static long scanAt(Context c) {
        return sp(c).getLong("scanAt", 0L);
    }

    public static void setScanAt(Context c, long v) {
        sp(c).edit().putLong("scanAt", v).apply();
    }

    /** Arka plan ölü kanal onarımı en son ne zaman çalıştı? */
    public static long repairAt(Context c) {
        return sp(c).getLong("repairAt", 0L);
    }

    public static void setRepairAt(Context c, long v) {
        sp(c).edit().putLong("repairAt", v).apply();
    }

    public static void setAutoLogSend(Context c, boolean v) {
        sp(c).edit().putBoolean("autoLogSend", v).apply();
    }

    public static long lastLogUpload(Context c) {
        return sp(c).getLong("lastLogUpload", 0L);
    }

    public static void setLastLogUpload(Context c, long v) {
        sp(c).edit().putLong("lastLogUpload", v).apply();
    }

    public static boolean hideDead(Context c) {
        return sp(c).getBoolean("hideDead", true);
    }

    public static void setHideDead(Context c, boolean v) {
        sp(c).edit().putBoolean("hideDead", v).apply();
    }

    // --- kalite secimi (kanal url -> variant url) ---
    public static String quality(Context c, String url) {
        String k = key(url);
        String v = sp(c).getString("q:" + k, null);
        if (v != null) return v;
        // v10.41 gocu: eski hashCode anahtarindaki secim korunur.
        String old = sp(c).getString("q:" + url.hashCode(), null);
        if (old != null) sp(c).edit().putString("q:" + k, old)
                .remove("q:" + url.hashCode()).apply();
        return old;
    }

    public static void setQuality(Context c, String url, String variant) {
        String k = key(url);
        if (variant == null) sp(c).edit().remove("q:" + k).remove("q:" + url.hashCode()).apply();
        else sp(c).edit().putString("q:" + k, variant).remove("q:" + url.hashCode()).apply();
    }

    // --- coklu ekran ---
    public static String multiLast(Context c) {
        return sp(c).getString("multiLast", "");
    }

    public static void setMultiLast(Context c, String v) {
        sp(c).edit().putString("multiLast", v).apply();
    }

    public static Set<String> multiSets(Context c) {
        return new LinkedHashSet<String>(sp(c).getStringSet("multiSets", new HashSet<String>()));
    }

    public static void saveMultiSet(Context c, String encoded) {
        Set<String> s = multiSets(c);
        s.add(encoded);
        sp(c).edit().putStringSet("multiSets", s).apply();
    }

    public static void removeMultiSet(Context c, String encoded) {
        Set<String> s = multiSets(c);
        s.remove(encoded);
        sp(c).edit().putStringSet("multiSets", s).apply();
    }

    public static void setLastIndex(Context c, int i) {
        sp(c).edit().putInt("lastIndex", i).apply();
    }

    public static int lastIndex(Context c) {
        return sp(c).getInt("lastIndex", 0);
    }

    // --- listeden gizlenen kanallar / radyolar ---
    public static Set<String> hiddenChannels(Context c) {
        return new HashSet<String>(sp(c).getStringSet("hiddenCh", new HashSet<String>()));
    }

    public static void hideChannel(Context c, String url) {
        Set<String> s = hiddenChannels(c);
        s.add(url);
        sp(c).edit().putStringSet("hiddenCh", s).apply();
    }

    public static void unhideChannel(Context c, String url) {
        Set<String> s = hiddenChannels(c);
        s.remove(url);
        sp(c).edit().putStringSet("hiddenCh", s).apply();
    }

    public static Set<String> hiddenRadios(Context c) {
        return new HashSet<String>(sp(c).getStringSet("hiddenRd", new HashSet<String>()));
    }

    public static void hideRadio(Context c, String url) {
        Set<String> s = hiddenRadios(c);
        s.add(url);
        sp(c).edit().putStringSet("hiddenRd", s).apply();
    }

    public static void unhideRadio(Context c, String url) {
        Set<String> s = hiddenRadios(c);
        s.remove(url);
        sp(c).edit().putStringSet("hiddenRd", s).apply();
    }

    // --- kullanicinin internetten arayip ekledigi radyolar ("ad" + \u0001 + "url") ---
    public static List<String[]> customRadios(Context c) {
        List<String[]> out = new ArrayList<String[]>();
        String all = sp(c).getString("customRd", "");
        if (all.length() == 0) return out;
        for (String row : all.split("\n")) {
            int i = row.indexOf('\u0001');
            if (i <= 0 || i + 1 >= row.length()) continue;
            out.add(new String[]{row.substring(0, i), row.substring(i + 1)});
        }
        return out;
    }

    public static boolean hasCustomRadio(Context c, String url) {
        for (String[] r : customRadios(c)) if (r[1].equals(url)) return true;
        return false;
    }

    public static void addCustomRadio(Context c, String name, String url) {
        if (url == null || url.length() == 0 || name == null) return;
        if (hasCustomRadio(c, url)) return;
        String all = sp(c).getString("customRd", "");
        String row = name.replace("\n", " ").replace("\u0001", " ").trim() + "\u0001" + url.trim();
        sp(c).edit().putString("customRd", all.length() == 0 ? row : row + "\n" + all).apply();
    }

    public static void removeCustomRadio(Context c, String url) {
        List<String[]> cur = customRadios(c);
        StringBuilder sb = new StringBuilder();
        for (String[] r : cur) {
            if (r[1].equals(url)) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(r[0]).append('\u0001').append(r[1]);
        }
        sp(c).edit().putString("customRd", sb.toString()).apply();
    }

    // --- internet kullanimi ---
    private static String today() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(new java.util.Date());
    }

    /**
     * Kanal basina toplam kullanim (bayt).
     * M-65: anahtar artik tam adres. Eskiden `url.hashCode()` kullaniliyordu; iki farkli
     * adres ayni hash'e dusunce kanallarin verisi birbirine karisiyordu. Eski kayit ilk
     * okumada yeni anahtara tasinir (kullanici verisi kaybolmaz).
     */
    public static long usage(Context c, String url) {
        if (url == null) return 0;
        long v = sp(c).getLong("use:" + url, -1L);
        if (v >= 0) return v;
        long old = sp(c).getLong("use:" + url.hashCode(), -1L);
        if (old > 0) sp(c).edit().putLong("use:" + url, old).apply();
        return Math.max(0, old);
    }

    public static int secs(Context c, String url) {
        if (url == null) return 0;
        int v = sp(c).getInt("useS:" + url, -1);
        if (v >= 0) return v;
        int old = sp(c).getInt("useS:" + url.hashCode(), -1);
        if (old > 0) sp(c).edit().putInt("useS:" + url, old).apply();
        return Math.max(0, old);
    }

    /**
     * v10.72 — KULLANICI KURALI: sayaç kümülatiftir.
     *
     * <p>Eskiden gün değişince (gece 00:00) bu değerler 0 dönüyordu. Kullanıcı
     * "gün geçse de TV/radyo toplamı kaybolmasın" dedi; ayrıca göstergeyi kapatıp
     * açınca sayaç sıfırdan başlıyor gibi görünüyordu. Artık değerler yalnız
     * kullanıcı sıfırlayınca (Ayarlar → verileri sıfırla) temizlenir.
     */
    public static long todayBytes(Context c) {
        return sp(c).getLong("dayBytes", 0);
    }

    /** TV yayınlarının harcadığı veri (bayt) — kümülatif. */
    public static long todayTvBytes(Context c) {
        return sp(c).getLong("dayTv", 0);
    }

    /** Radyonun harcadığı veri (bayt) — kümülatif. */
    public static long todayRadioBytes(Context c) {
        return sp(c).getLong("dayRadio", 0);
    }

    public static void addUsage(Context c, String url, long bytes, int seconds) {
        addUsage(c, url, bytes, seconds, false);
    }

    /**
     * v10.45: günlük toplamın yanında TV ve radyo payı ayrı tutulur.
     * Ana ekrandaki veri şeridi "TV + radyo = toplam" yazar.
     */
    /** v10.73: ayni anda iki iş parçacığı çağırınca güncelleme kaybolmasın (oku-yaz yarışı). */
    public static synchronized void addUsage(Context c, String url, long bytes, int seconds, boolean radio) {
        SharedPreferences.Editor e = sp(c).edit();
        e.putLong("use:" + url, usage(c, url) + bytes);
        e.putInt("useS:" + url, secs(c, url) + seconds);
        // v10.72: KUMULATIF — gün değişse de toplam sıfırlanmaz.
        long t = sp(c).getLong("dayBytes", 0);
        long tv = sp(c).getLong("dayTv", 0);
        long rd = sp(c).getLong("dayRadio", 0);
        e.putString("day", today());
        e.putLong("dayBytes", t + bytes);
        if (radio) e.putLong("dayRadio", rd + bytes);
        else e.putLong("dayTv", tv + bytes);
        e.apply();
    }

    /** Bu ülke için sunucuda liste yok (404) — tekrar tekrar denemeyelim. */
    public static void markCountryMiss(Context c, String code) {
        java.util.Set<String> s = new java.util.HashSet<String>(missSet(c));
        s.add(code);
        sp(c).edit().putStringSet("countryMiss", s).apply();
    }

    public static boolean isCountryMiss(Context c, String code) {
        return missSet(c).contains(code);
    }

    /** M-85: liste sunucuya eklendiğinde eski "yakında" işareti kalksın. */
    public static void clearCountryMiss(Context c, String code) {
        java.util.Set<String> s = new java.util.HashSet<String>(missSet(c));
        if (s.remove(code)) sp(c).edit().putStringSet("countryMiss", s).apply();
    }

    private static java.util.Set<String> missSet(Context c) {
        try {
            java.util.Set<String> s = sp(c).getStringSet("countryMiss", null);
            return s == null ? new java.util.HashSet<String>() : s;
        } catch (Throwable t) {
            return new java.util.HashSet<String>();
        }
    }

    public static int limitMb(Context c) {
        return sp(c).getInt("limitMb", 0);
    }

    /** Kaç kez kanal açıldı (ilk açılışta reklam göstermemek için). */
    public static int channelOpens(Context c) {
        return sp(c).getInt("chanOpens", 0);
    }

    public static void setChannelOpens(Context c, int n) {
        sp(c).edit().putInt("chanOpens", n).apply();
    }

    public static void setLimitMb(Context c, int mb) {
        sp(c).edit().putInt("limitMb", mb).apply();
    }

    public static void resetToday(Context c) {
        sp(c).edit().putString("day", today())
                .putLong("dayBytes", 0).putLong("dayTv", 0).putLong("dayRadio", 0).apply();
    }

    public static void resetAllUsage(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        for (String k : sp(c).getAll().keySet()) {
            if (k.startsWith("use:") || k.startsWith("useS:")) e.remove(k);
        }
        e.putString("day", today())
                .putLong("dayBytes", 0).putLong("dayTv", 0).putLong("dayRadio", 0).apply();
    }

    /** Mobil veride onay: son onay zamani (1 saat gecerli). */
    public static boolean mobileOk(Context c) {
        return System.currentTimeMillis() - sp(c).getLong("mobileOk", 0) < 3600000L;
    }

    public static void setMobileOk(Context c, boolean v) {
        sp(c).edit().putLong("mobileOk", v ? System.currentTimeMillis() : 0).apply();
    }

    // --- kalite tercihi ---
    // 0 = otomatik (kanalin en iyi kalitesi), -1 = en dusuk, 360/480/720/1080 = hedef yukseklik
    /** Varsayılan: 360p (en düşük makul kalite = en az veri). Kullanıcı yükseltirse saklanır. */
    public static int maxHeight(Context c) {
        return sp(c).getInt("maxHeight", 360);
    }

    public static void setMaxHeight(Context c, int h) {
        sp(c).edit().putInt("maxHeight", h).apply();
    }

    /** Veri tasarrufu: yayinlarin en dusuk cozunurlugunu kullan. */
    /** Ekonomi modu: her zaman en düşük kalite + kapakta sadece ses (veri tasarrufu). */
    public static boolean economy(Context c) {
        return sp(c).getBoolean("economy", false);
    }

    public static void setEconomy(Context c, boolean v) {
        sp(c).edit().putBoolean("economy", v).apply();
    }

    public static boolean dataSaver(Context c) {
        return maxHeight(c) < 0;
    }

    public static void setDataSaver(Context c, boolean v) {
        // MP-14: kapatınca "otomatik" (kanalın en iyisi) seçilip veri harcaması
        // artıyordu; 360p'ye dön ki tasarruf düğmesi ile kalite aynı şeyi söylesin.
        setMaxHeight(c, v ? -1 : 360);
    }

    // --- liste sirasi (ULKE + sekme basina: "Tümü", "★ Favoriler", grup adi...) ---
    /**
     * v10.11: sıra kaydı artık ülke başına tutulur ("ord:de:Tümü").
     * Önceden yalnız sekme adına bağlıydı; bir ülkede yapılan sıralama bütün ülkelerin
     * listesini eziyordu — Almanya listesinin başında TRT World/DW gibi ortak kanallar
     * çıkıyor, "her ülkede aynı kanallar var" görünüyordu.
     */
    private static String orderKey(Context c, String tab) {
        return "ord:" + country(c) + ":" + tab;
    }

    public static List<String> order(Context c, String tab) {
        String s = sp(c).getString(orderKey(c, tab), "");
        List<String> out = new ArrayList<String>();
        for (String u : s.split("\n")) if (u.trim().length() > 0) out.add(u.trim());
        return out;
    }

    public static void setOrder(Context c, String tab, List<String> urls) {
        StringBuilder b = new StringBuilder();
        for (String u : urls) b.append(u).append('\n');
        sp(c).edit().putString(orderKey(c, tab), b.toString()).apply();
    }

    /**
     * v10.11: eski sürümlerde ülke ayrımı olmadan kaydedilmiş "ord:<sekme>" kayıtları silinir;
     * yoksa o eski sıra bir ülkenin listesini yine bozardı. Yeni biçim "ord:xx:<sekme>".
     */
    public static void migrateOrderPerCountry(Context c) {
        SharedPreferences p = sp(c);
        if (p.getInt("ordCountryRev", 0) >= 1) return;
        SharedPreferences.Editor e = p.edit();
        for (String k : new ArrayList<String>(p.getAll().keySet())) {
            if (k.startsWith("ord:") && !k.matches("ord:[a-z]{2}:.*")) e.remove(k);
        }
        e.putInt("ordCountryRev", 1).apply();
    }

    // --- kumanda numarasi degistirme ---
    /**
     * 9.75: eski sürümlerde kaydedilmiş numara/el sırası kayıtları ("no:" / "ord:")
     * kanal listesi yenilenince çakışıyordu (iki kanal №1, boş №1). Bir kerelik temizlenir;
     * numaralar yeniden 1'den başlar, sabit kanallar ilk beşte durur.
     */
    public static void migrateNumbers(Context c) {
        SharedPreferences p = sp(c);
        if (p.getInt("numbersRev", 0) >= 3) return;
        SharedPreferences.Editor e = p.edit();
        for (String k : p.getAll().keySet()) {
            if (k.startsWith("no:") || k.startsWith("ord:")
                    || k.startsWith("fail:") || k.startsWith("failAt:")) e.remove(k);
        }
        // 9.76: eski sürümlerden kalan toplu "listeden sil" kaydı (cihazda 115 kanal)
        // listeyi 128'den 32'ye düşürüyordu. Elle silinen birkaç kanal korunur;
        // 20'den fazlası kaza/toplu kayıt sayılır ve temizlenir.
        java.util.Set<String> hid = p.getStringSet("hiddenCh", null);
        if (hid != null && hid.size() > 20) e.remove("hiddenCh");
        e.putInt("numbersRev", 3).apply();
    }

    public static int noOverride(Context c, String url) {
        String k = key(url);
        int v = sp(c).getInt("no:" + k, 0);
        if (v > 0) return v;
        int old = sp(c).getInt("no:" + url.hashCode(), 0);
        if (old > 0) sp(c).edit().putInt("no:" + k, old)
                .remove("no:" + url.hashCode()).apply();
        return old;
    }

    public static void setNoOverride(Context c, String url, int no) {
        String k = key(url);
        if (no <= 0) sp(c).edit().remove("no:" + k).remove("no:" + url.hashCode()).apply();
        else sp(c).edit().putInt("no:" + k, no).remove("no:" + url.hashCode()).apply();
    }

    public static void clearNumbers(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        for (String k : sp(c).getAll().keySet()) if (k.startsWith("no:")) e.remove(k);
        e.apply();
    }

    // --- ulke ve arayuz dili ---
    /** Aktif ulkenin kanal listesi gosterilir (varsayilan tr). */
    public static String country(Context c) {
        String v = sp(c).getString("country", "tr");
        // v10.21: ülke listesinde İsrail kaldırıldı; orada kalan kullanıcı Filistin'e geçer.
        if ("il".equals(v)) {
            v = "ps";
            sp(c).edit().putString("country", v).apply();
        }
        return v;
    }

    /** Liste otomatik yenileme damgası (ülke başına, ms). 0 = hiç yenilenmedi. */
    public static long listRefreshAt(Context c, String cc) {
        return sp(c).getLong("listRefreshAt:" + cc, 0L);
    }

    public static void setListRefreshAt(Context c, String cc, long ms) {
        sp(c).edit().putLong("listRefreshAt:" + cc, ms).apply();
    }

    public static void setCountry(Context c, String code) {
        sp(c).edit().putString("country", code == null || code.length() != 2 ? "tr" : code).apply();
    }

    /** Arayuz dili: tr / en / ru / ar. */
    public static String uiLang(Context c) {
        return sp(c).getString("uiLang", "tr");
    }

    public static void setUiLang(Context c, String code) {
        sp(c).edit().putString("uiLang", code).apply();
    }

    /** Veri tasarrufu: mobil veride sadece ses cal. */
    public static boolean audioOnlyMobile(Context c) {
        return sp(c).getBoolean("audioOnlyMobile", false);
    }

    public static void setAudioOnlyMobile(Context c, boolean v) {
        sp(c).edit().putBoolean("audioOnlyMobile", v).apply();
    }

    // --- reklamsiz sure (odullu reklam ile kazanilir) ---
    /** Reklamsiz surenin bitis zamani (ms). Gecmisse reklam gosterilir. */
    public static long adFreeUntil(Context c) {
        return sp(c).getLong("adFreeUntil", 0L);
    }

    public static void setAdFreeUntil(Context c, long millis) {
        sp(c).edit().putLong("adFreeUntil", millis).apply();
    }

    /** Reklamsız sürenin geçerli olduğu kanal/istasyon (URL). Boşsa tüm uygulama. */
    public static String adFreeKey(Context c) {
        return sp(c).getString("adFreeKey", "");
    }

    /**
     * 20 dakikalık reklamsız süre **tek kanal için** geçerlidir: kanal/istasyon değişince
     * yeniden ödüllü video gerekir.
     */
    public static void setAdFreeUntil(Context c, long millis, String key) {
        sp(c).edit().putLong("adFreeUntil", millis)
                .putString("adFreeKey", key == null ? "" : key).apply();
    }

    /** Son gösterilen geçiş reklamı (15 dakikalık sayaç için). */
    public static long lastAdAt(Context c) {
        return sp(c).getLong("lastAdAt", 0L);
    }

    public static void setLastAdAt(Context c, long millis) {
        sp(c).edit().putLong("lastAdAt", millis).apply();
    }

    /** "Bilinen iyi kanallar" listesinin son tazelenme günü (ülke başına). */
    public static String goodDay(Context c, String cc) {
        return sp(c).getString("goodDay_" + cc, "");
    }

    public static void setGoodDay(Context c, String cc, String day) {
        sp(c).edit().putString("goodDay_" + cc, day).apply();
    }

    /** Uyku zamanlayıcısı (epoch ms; 0 = kapalı). Ekran yeniden kurulsa da kaybolmaz. */
    public static long sleepUntil(Context c) {
        return sp(c).getLong("sleepUntil", 0L);
    }

    public static void setSleepUntil(Context c, long ms) {
        sp(c).edit().putLong("sleepUntil", ms).apply();
    }

    /** Kullanıcının kendi eklediği TV kanalları: "ad\u0001url" satırları. */
    public static List<String[]> customTv(Context c) {
        List<String[]> out = new ArrayList<String[]>();
        String all = sp(c).getString("customTv", "");
        if (all.length() == 0) return out;
        for (String row : all.split("\n")) {
            int i = row.indexOf('\u0001');
            if (i <= 0 || i + 1 >= row.length()) continue;
            out.add(new String[]{row.substring(0, i), row.substring(i + 1)});
        }
        return out;
    }

    public static void addCustomTv(Context c, String name, String url) {
        if (url == null || url.length() < 6 || name == null) return;
        String clean = name.replace("\n", " ").replace("\u0001", " ").trim();
        if (clean.length() == 0) clean = "Kendi kanalım";
        String all = sp(c).getString("customTv", "");
        for (String[] r : customTv(c)) if (r[1].equals(url.trim())) return;
        String row = clean + "\u0001" + url.trim();
        sp(c).edit().putString("customTv", all.length() == 0 ? row : row + "\n" + all).apply();
    }

    public static void removeCustomTv(Context c, String url) {
        StringBuilder sb = new StringBuilder();
        for (String[] r : customTv(c)) {
            if (r[1].equals(url)) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(r[0]).append('\u0001').append(r[1]);
        }
        sp(c).edit().putString("customTv", sb.toString()).apply();
    }

    /** IP'den ulke onerisi bir kez soruldu mu? */
    /**
     * v10.04: ilk açılış kurulumu (cihaz dili + cihaz ülkesi) bir kez yapıldı mı?
     * Kullanıcı sonradan dili/ülkeyi değiştirirse bu bayrak kurulumu tekrar tetiklemez.
     */
    public static boolean firstRunDone(Context c) {
        return sp(c).getBoolean("firstRunDone", false);
    }

    public static void setFirstRunDone(Context c, boolean v) {
        sp(c).edit().putBoolean("firstRunDone", v).apply();
    }

    public static boolean countryAsked(Context c) {
        return sp(c).getBoolean("countryAsked", false);
    }

    public static void setCountryAsked(Context c, boolean v) {
        sp(c).edit().putBoolean("countryAsked", v).apply();
    }

    /** Her ekrandaki veri gostergesi acik mi? (Ayarlardan kapatilabilir) */
    public static boolean showUsage(Context c) {
        return sp(c).getBoolean("showUsage", true);
    }

    public static void setShowUsage(Context c, boolean v) {
        sp(c).edit().putBoolean("showUsage", v).apply();
    }

    // --- toplam izleme süresi (saniye) ---
    public static long watchSeconds(Context c) {
        return sp(c).getLong("watchSec", 0L);
    }

    public static void addWatchSeconds(Context c, long sec) {
        if (sec <= 0) return;
        sp(c).edit().putLong("watchSec", watchSeconds(c) + sec).apply();
    }

    // --- kayıt süresi (dosya adı → saniye) ---
    // MediaStore .ts/.mp4 için DURATION döndürmüyor ("6 dk" hatası); süreyi
    // kayıt sırasında biz ölçüp saklıyoruz.
    public static void saveRecordingSeconds(Context c, String name, long sec) {
        if (name == null || sec <= 0) return;
        String all = sp(c).getString("recSecs", "");
        StringBuilder b = new StringBuilder();
        for (String part : all.split("\n")) {
            if (part.length() == 0) continue;
            if (part.startsWith(name + "=")) continue;
            b.append(part).append('\n');
        }
        b.append(name).append('=').append(sec).append('\n');
        sp(c).edit().putString("recSecs", b.toString()).apply();
    }

    public static long recordingSeconds(Context c, String name) {
        if (name == null) return 0;
        String all = sp(c).getString("recSecs", "");
        for (String part : all.split("\n")) {
            int eq = part.lastIndexOf('=');
            if (eq <= 0) continue;
            if (!part.substring(0, eq).equals(name)) continue;
            try { return Long.parseLong(part.substring(eq + 1)); } catch (Exception ignored) { }
        }
        return 0;
    }
}
