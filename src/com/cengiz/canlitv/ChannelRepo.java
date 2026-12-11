package com.cengiz.canlitv;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aktif ulkenin kanal listesi. Ulke degisince liste bastan yuklenir.
 * Liste kaynagi: tr icin gomulu assets/channels.m3u, digerleri icin CountryRepo (indirilip saklanir).
 */
public class ChannelRepo {

    /**
     * #42: yedek kaynak (mirror). Bir kanalın asıl adresi açılmazsa sırayla buradakiler denenir.
     * Anahtar: kanalın asıl URL'si. Değer: sırayla denenecek yedek URL'ler.
     */
    private static final Map<String, String[]> FALLBACK = new HashMap<String, String[]>();
    static {
        // ATV: cihazda açıldığı doğrulanan 720p adres birincil; master ve 480p yedek.
        // (Master varyant listesi bazı cihazlarda hazırlanmıyor — bu yüzden ana adres 720p.)
        String atv720 = "https://rnttwmjcin.turknet.ercdn.net/lcpmvefbyo/atv/atv_720p.m3u8";
        String atvMain = "https://rnttwmjcin.turknet.ercdn.net/lcpmvefbyo/atv/atv.m3u8";
        String atv480 = "https://rnttwmjcin.turknet.ercdn.net/lcpmvefbyo/atv/atv_480p.m3u8";
        FALLBACK.put(atv720, new String[]{atv480, atvMain});
        FALLBACK.put(atv480, new String[]{atv720, atvMain});
        FALLBACK.put(atvMain, new String[]{atv720, atv480});

        // 10.32: TV8'nin TürkNet/ERC yansısı (ercdn) aralıklı olarak 15 sn+ cevapsız kalıyor;
        // oynatıcı "yedek kaynağa geçiliyor" döngüsüne giriyordu (kullanıcı: yayın sürekli
        // kesiliyor). Yayıncının kendi daioncdn master'ı üç denemede de sağlam cevap verdi ve
        // segment indirmesi doğrulandı; bu yüzden birincil adres o, yedekler eski yansılar.
        String tv8Ok = "https://tv8.daioncdn.net/tv8/tv8.m3u8?app=7ddc255a-ef47-4e81-ab14-c0e5f2949788&ce=3";
        String tv8Erc720 = "https://rkhubpaomb.turknet.ercdn.net/fwjkgpasof/tv8/tv8_720p.m3u8";
        String tv8Erc480 = "https://rkhubpaomb.turknet.ercdn.net/fwjkgpasof/tv8/tv8_480p.m3u8";
        FALLBACK.put(tv8Ok, new String[]{tv8Erc720, tv8Erc480});
        FALLBACK.put(tv8Erc720, new String[]{tv8Ok, tv8Erc480});
        FALLBACK.put(tv8Erc480, new String[]{tv8Ok, tv8Erc720});
        // 9.88 (K-04): Show TV artık yayıncının `app=` kimliğini taşımayan TürkNet/ERC
        // yansısından açılıyor. 720p varyantı bazen boş döndüğü için yedek 1080p varyant.
        String showMain = "https://rmtftbjlne.turknet.ercdn.net/bpeytmnqyp/showtv/showtv.m3u8";
        String show1080 = "https://rmtftbjlne.turknet.ercdn.net/bpeytmnqyp/showtv/showtv_1080p.m3u8";
        mirror(showMain, show1080);

        // Büyük ulusal kanallar için TürkNet/ERC yansıları (#103).
        mirror("https://ackaxsqacw.turknet.ercdn.net/ozfkfbbjba/kanald/kanald.m3u8",
                "https://ackaxsqacw.turknet.ercdn.net/ozfkfbbjba/kanald/kanald_720p.m3u8");
        mirror("https://uycyyuuzyh.turknet.ercdn.net/nphindgytw/nowtv/nowtv.m3u8",
                "https://uycyyuuzyh.turknet.ercdn.net/nphindgytw/nowtv/nowtv_720p.m3u8");

        // v10.31: Star TV, Teve2, DMAX, TLC yeniden listede (kullanıcı isteği).
        // Star/DMAX/TLC yayıncının kendi daioncdn (reklamlı) adresini kullanıyor;
        // yedek olarak aynı kanalın diğer varyantı denenir.
        mirror("https://dogus.daioncdn.net/startv/startv_720p.m3u8?ce=3&app=a20ac41e-bdc3-4aa1-934d-26b484480ac9",
                "https://dogus.daioncdn.net/startv/startv.m3u8?ce=3&app=a20ac41e-bdc3-4aa1-934d-26b484480ac9");
        mirror("https://dygvideo.dygdigital.com/live/hls/dmaxdai?m3u8",
                "https://dogus.daioncdn.net/dmax/dmax.m3u8?ce=3&app=5a02c599-d17e-4982-9b04-090934d51af7");
        mirror("https://dygvideo.dygdigital.com/live/hls/tlctvdai?m3u8",
                "https://dogus.daioncdn.net/tlc/tlc.m3u8?ce=3&app=1aca0aa1-06e3-41ff-a8e5-38d7df475469");
    }

    /** Aynı kanalın başka yansısını yedek olarak ekler. */
    private static void mirror(String a, String b) {
        FALLBACK.put(a, new String[]{b});
        FALLBACK.put(b, new String[]{a});
    }

    /**
     * PDF-07: kayıt yalnız kamu yayıncılarında açık. Özel kanalların yayını telifli;
     * kaydedilen .ts dosyası galeriden paylaşılabildiği için yayın öncesi kapatıldı.
     */
    public static boolean canRecord(String name) {
        if (name == null) return false;
        String n = name.toUpperCase(java.util.Locale.ROOT);
        return n.startsWith("TRT") || n.contains("TBMM") || n.contains("DIYANET");
    }

    /** assets/backup_tr.json bir kez okundu mu? */
    private static boolean backupsLoaded = false;

    /**
     * 9.89: doğrulanmış yedek adresler (assets/backup_tr.json).
     * Aynı kanalın diğer varyantları (360p/480p/720p/1080p) burada tutulur;
     * asıl adres açılmazsa sırayla denenir.
     */
    private static void loadBackups(Context c) {
        if (backupsLoaded) return;
        backupsLoaded = true;
        java.io.InputStream in = null;
        try {
            in = c.getAssets().open("backup_tr.json");
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            org.json.JSONObject o = new org.json.JSONObject(bo.toString("UTF-8"));
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String key = it.next();
                org.json.JSONArray arr = o.optJSONArray(key);
                if (arr == null || arr.length() == 0) continue;
                if (FALLBACK.containsKey(key)) continue;   // elle yazılan kurallar önce gelir
                String[] list = new String[arr.length()];
                for (int i = 0; i < arr.length(); i++) list[i] = arr.optString(i, null);
                FALLBACK.put(key, list);
            }
        } catch (Throwable ignored) {
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) { }
        }
    }

    /** Yedek URL listesi (yoksa null). */
    public static String[] fallbacks(String url) {
        return url == null ? null : FALLBACK.get(url);
    }

    private static final List<Channel> CHANNELS = new ArrayList<Channel>();
    private static String loadedCountry = "";

    /**
     * 9.75: Türkiye'de büyük ulusal kanallar her zaman listenin başında durur.
     * Doğrulanmış liste (Good) sırası değişse de bu kanallar 1-4 numaraya alınır;
     * ayrıca "ölü kanal" sayacı bunları gizleyemez (kullanıcı TV8'i listede bulamıyordu).
     * 9.88 (K-04): Star TV o zaman parametresiz kaynak bulunamadığı için çıkarılmıştı.
     * v10.31: kullanıcı isteğiyle Star TV ve Teve2 geri eklendi — sabit listede duruyorlar,
     * böylece doğrulanmış liste taraması onları listenin sonuna düşüremiyor.
     */
    private static final String[] PINNED_TR = {
            "ATV", "TV8", "SHOW TV", "STAR TV", "KANAL D", "TEVE2"
    };

    /** v10.21: Filistin'de en çok aranan yayınlar listenin başında dursun. */
    private static final String[] PINNED_PS = {
            "FİLİSTİN TV", "FILISTIN TV", "FİLİSTİN MUBASHER", "FILISTIN MUBASHER",
            "FİLİSTİN BUGÜN", "FILISTIN BUGUN", "MA'AN", "MAAN"
    };

    static boolean pinned(String name) {
        if (name == null) return false;
        String n = name.trim().toUpperCase(java.util.Locale.ROOT);
        for (String p : PINNED_TR) if (n.startsWith(p)) return true;
        for (String p : PINNED_PS) if (n.startsWith(p)) return true;
        return false;
    }

    /** Sabit kanalları istenen sırayla listenin başına taşır. */
    private static void pinTop(String[] pins) {
        List<Channel> front = new ArrayList<Channel>();
        for (String p : pins) {
            for (Channel c : CHANNELS) {
                if (!front.contains(c) && c.name != null
                        && c.name.trim().toUpperCase(java.util.Locale.ROOT).startsWith(p)) {
                    front.add(c);
                    break;
                }
            }
        }
        if (front.isEmpty()) return;
        CHANNELS.removeAll(front);
        CHANNELS.addAll(0, front);
    }

    public static String loadedCountry() {
        return loadedCountry;
    }

    /**
     * M-33: liste canlı tutuluyor; arka plan işleri (onarım, tarama, radyo servisi)
     * dolaşırken ülke değişirse liste boşalıp yeniden doluyor ve
     * ConcurrentModificationException / yanlış indeks çıkıyordu. Arka plan işleri
     * {@link #snapshot(Context)} ile kopya üzerinde çalışır.
     */
    public static List<Channel> snapshot(Context ctx) {
        return new ArrayList<Channel>(all(ctx));
    }

    public static synchronized List<Channel> all(Context ctx) {
        String cc = Prefs.country(ctx);
        loadBackups(ctx);
        if (!cc.equals(loadedCountry)) {
            CHANNELS.clear();
            CHANNELS.addAll(CountryRepo.load(ctx, cc));
            // once gercekten acilan kanallar (sunucudan gelen dogrulanmis liste), sonra populerlik sirasi
            if (!Good.apply(ctx, cc, CHANNELS)) Popular.arrange(cc, CHANNELS);
            if ("tr".equals(cc)) pinTop(PINNED_TR);
            else if ("ps".equals(cc)) pinTop(PINNED_PS);
            // v10.19: gömülü "uluslararası" 8 kanal artık HİÇBİR ülkenin listesine eklenmez.
            // Sebep: Türk bayrağı seçiliyken France 24 Español / NASA TV / Red Bull TV gibi
            // yabancı kanallar listenin sonunda görünüyordu ("kanallar karışık" şikâyeti).
            // Kural: her ülke listesi yalnız kendi kanallarını gösterir. appendIntl metodu
            // ileride ayrı bir "Uluslararası" sekmesi için duruyor.
            // #102: kullanicinin kendi ekledigi kanallar listenin en basinda durur
            List<Channel> mine = new ArrayList<Channel>();
            for (String[] r : Prefs.customTv(ctx)) {
                Channel c = new Channel(0, r[0], "⭐ Eklediğim yayınlar", cc, "", r[1]);
                if (!hasUrl(CHANNELS, c.url)) mine.add(c);
            }
            if (!mine.isEmpty()) CHANNELS.addAll(0, mine);
            for (int i = 0; i < CHANNELS.size(); i++) CHANNELS.get(i).baseNo = i + 1;
            loadedCountry = cc;
        }
        applyNumbers(ctx);
        return CHANNELS;
    }

    /** Ulke veya dil degisince listeyi sifirdan yukler. */
    public static synchronized void reload(Context ctx) {
        loadedCountry = "";
        all(ctx);
    }

    /** Kullanicinin degistirdigi kumanda numaralarini uygular. */
    public static synchronized void applyNumbers(Context ctx) {
        for (Channel c : CHANNELS) {
            int ov = Prefs.noOverride(ctx, c.url);
            c.no = ov > 0 ? ov : c.baseNo;
        }
    }

    public static Channel byUrl(Context ctx, String url) {
        for (Channel c : all(ctx)) if (c.url.equals(url)) return c;
        return null;
    }

    public static List<String> groups(Context ctx) {
        List<String> out = new ArrayList<String>();
        for (Channel c : all(ctx)) if (!out.contains(c.group)) out.add(c.group);
        java.util.Collections.sort(out);
        return out;
    }

    public static Channel byNumber(Context ctx, int no) {
        for (Channel c : all(ctx)) if (c.no == no) return c;
        return null;
    }

    /**
     * v10.04 (Paket B): assets/intl.m3u içindeki gömülü uluslararası kanalları listeye ekler.
     * Ülke listesinin SONUNA eklenir (kanal numaraları ve kullanıcı sırası bozulmaz),
     * "🌐 Yabancı" sekmesinde ve "Uluslararası" kategorisinde görünür.
     * Yalnız hakları serbest/global yayınlar; lisanslı büyük kanallar bilinçli olarak yok.
     */
    private static void appendIntl(Context ctx, List<Channel> list) {
        java.io.InputStream in = null;
        try {
            in = ctx.getAssets().open("intl.m3u");
            List<Channel> add = CountryRepo.parse(new java.io.BufferedReader(
                    new java.io.InputStreamReader(in, "UTF-8")));
            for (Channel c : add) if (!hasUrl(list, c.url)) list.add(c);
        } catch (Throwable ignored) {
            // dosya yoksa/bozuksa hiçbir şey değişmez (çevrimdışı güvenli)
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) { }
        }
    }

    private static boolean hasUrl(List<Channel> l, String url) {
        for (Channel c : l) if (c.url.equals(url)) return true;
        return false;
    }

    /** Kanal listesinde URL'yi arar. */
    public static synchronized int indexOfUrl(String url) {
        for (int i = 0; i < CHANNELS.size(); i++) if (CHANNELS.get(i).url.equals(url)) return i;
        return -1;   // HATA (tur 1): 0 dönünce bulunamayan kanal 1. kanalı açıyordu
    }
}
