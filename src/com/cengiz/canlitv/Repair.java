package com.cengiz.canlitv;

import android.content.Context;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/**
 * "Ölü kanalları onar": daha önce açılmayıp gizlenmiş kanalları yeniden dener,
 * yayın geri gelmişse işareti temizleyip listeye geri koyar.
 *
 * Not: Kaynağı tamamen kapanmış kanalı sihirle canlandıramaz; ama yayıncı
 * yayını geri açtığında (veya CDN düzeldiğinde) kanal kendiliğinden döner.
 * Uygulama açılışta bunu arka planda kendisi de yapar.
 */
public class Repair {

    public interface Callback {
        void done(int tested, int revived);
    }

    private static volatile boolean running = false;

    public static boolean isRunning() { return running; }

    /** v10.35: arka plan onarımı arası en az süre (pil/veri dostu). */
    private static final long AUTO_GAP_MS = 6L * 60L * 60L * 1000L;

    /**
     * v10.35: kullanıcı hiçbir şey yapmasa da ölü kanalları kendiliğinden onarır.
     * Açılışta çağrılır; 6 saatte birden sık çalışmaz, internet yoksa hiç çalışmaz.
     * Yanlış işaretlenmiş ("ölü" sayılmış) ama aslında açılan kanallar listeye döner.
     * Kullanıcıya mesaj gösterilmez; iş sessizce arka planda biter.
     */
    public static void maybeAuto(final Context ctx) {
        try {
            if (ctx == null || running) return;
            if (!Net.online(ctx)) return;
            long now = System.currentTimeMillis();
            if (now - Prefs.repairAt(ctx) < AUTO_GAP_MS) return;
            Prefs.setRepairAt(ctx, now);
            run(ctx, new Callback() {
                @Override public void done(int tested, int revived) {
                    if (tested == 0) return;
                    CrashLog.event(ctx, "repair",
                            "arka plan onarımı: " + tested + " denendi, " + revived + " geri geldi");
                }
            });
        } catch (Throwable ignored) { }
    }

    public static void run(final Context ctx, final Callback cb) {
        if (running) return;
        running = true;
        new Thread(new Runnable() {
            @Override public void run() {
                int tested = 0, revived = 0;
                try {
                    // M-33: arka plan işi canlı listeyi dolaşmasın (ülke değişimi yarışı).
                    List<Channel> all = ChannelRepo.snapshot(ctx);
                    for (Channel c : all) {
                        if (c == null || c.url == null) continue;
                        if (Prefs.fails(ctx, c.url) < 2) continue;   // sağlam kanalları yorma
                        tested++;
                        if (alive(c.url)) {
                            Prefs.clearFails(ctx, c.url);
                            revived++;
                        }
                    }
                    // v10.40: onarım radyoyu da kapsar. Ölü işaretli istasyonlar
                    // yeniden denenir, yayını dönen listede geri görünür.
                    try {
                        RadioRepo.ensure(ctx);
                        for (String u : new java.util.ArrayList<String>(RadioRepo.URLS)) {
                            if (Prefs.radioFails(ctx, u) < 2) continue;
                            tested++;
                            if (RadioRepo.alive(u)) {
                                Prefs.clearRadioFails(ctx, u);
                                revived++;
                            }
                        }
                    } catch (Throwable ignored) { }
                } catch (Throwable ignored) { }
                running = false;
                if (cb != null) cb.done(tested, revived);
            }
        }, "repair").start();
    }

    /** Master playlist gerçekten oynatılabilir mi (varyantı da dene). */
    public static boolean alive(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(7000);
            c.setReadTimeout(7000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", Net.PLAYER_UA);
            c.setRequestProperty("Accept", "*/*");
            int code = c.getResponseCode();
            if (code != 200) { c.disconnect(); return false; }
            String body = Net.readText(c, 60000);
            c.disconnect();
            if (body == null) return false;
            if (body.contains("#EXT-X-STREAM-INF")) {
                // varyantlardan en az biri açılmalı
                String[] lines = body.split("\n");
                String base = url.substring(0, url.lastIndexOf('/') + 1);
                int denenen = 0;
                for (int i = 0; i < lines.length && denenen < 4; i++) {
                    String s = lines[i].trim();
                    if (s.length() == 0 || s.startsWith("#")) continue;
                    String v = s.startsWith("http") ? s : base + s;
                    if (!s.contains("?") && url.contains("?"))
                        v += "?" + url.substring(url.indexOf('?') + 1);
                    denenen++;
                    if (alive(v)) return true;
                }
                return false;
            }
            return body.contains("#EXTINF") && segmentOk(body, url);
        } catch (Throwable e) {
            return false;
        }
    }

    /**
     * M-29 (3. seviye): playlist "200" dönse bile segment sunucuda olmayabilir.
     * Son segmentin ilk baytlarını isteyip gerçekten veri geldiğini doğrular.
     */
    private static boolean segmentOk(String body, String playlistUrl) {
        HttpURLConnection c = null;
        try {
            String seg = null;
            String[] lines = body.split("\n");
            for (int i = lines.length - 1; i >= 0; i--) {
                String line = lines[i].trim();
                if (line.length() > 0 && !line.startsWith("#")) { seg = line; break; }
            }
            if (seg == null) return false;
            String base = playlistUrl.substring(0, playlistUrl.lastIndexOf('/') + 1);
            String segUrl = seg.startsWith("http") ? seg : base + seg;
            if (!seg.contains("?") && playlistUrl.contains("?"))
                segUrl += "?" + playlistUrl.substring(playlistUrl.indexOf('?') + 1);
            c = (HttpURLConnection) new URL(segUrl).openConnection();
            c.setConnectTimeout(7000);
            c.setReadTimeout(7000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", Net.PLAYER_UA);
            c.setRequestProperty("Range", "bytes=0-2047");
            int code = c.getResponseCode();
            if (code != 200 && code != 206) return false;
            java.io.InputStream in = c.getInputStream();
            byte[] buf = new byte[512];
            int n = in.read(buf);
            in.close();
            return n > 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Exception ignored) { }
        }
    }
}
