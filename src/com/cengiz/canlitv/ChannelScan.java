package com.cengiz.canlitv;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * v10.39 — tüm kanalları kendiliğinden test eden arka plan taraması.
 *
 * Neden: "Tüm kanalları test et" düğmesi yalnız kullanıcı basınca çalışıyordu; ölü
 * kanallar haftalarca listede kalıyordu. Artık uygulama açılışta (6 saatte en fazla
 * bir kez, yalnız Wi-Fi'de) listeyi kendisi tarar:
 *  - açılan kanalın hata sayacı sıfırlanır (yanlış "ölü" işareti kalkar),
 *  - açılmayan kanala bir hata yazılır; ikinci taramada da açılmazsa kanal gizlenir
 *    (tek seferlik ağ kesintisi kanalı listeden silmesin diye tek hata yetmez).
 *
 * v10.40: tarama artık TV kanallarıyla birlikte RADYO istasyonlarını da dener.
 * Radyo hataları ayrı sayaçta tutulur (Prefs.radioFails) ve radyo listesinde
 * 2 hatadan sonra istasyon gizlenir. Elle test 3 hata yazar.
 *
 * Pil/veri dostu: paralel 5 deneme, tarama başına en fazla ~1-2 MB, mobil veride kapalı.
 * Kullanıcıya mesaj gösterilmez; sonuç hata günlüğüne yazılır.
 */
public final class ChannelScan {

    /** Tarama sonucu (Ayarlar ekranı ilerleme penceresini kapatmak için). */
    public interface Done {
        void done(int ok, int dead, int radioOk, int radioDead);
    }

    private static volatile boolean running = false;

    /** İki otomatik tarama arası en az süre. */
    private static final long AUTO_GAP_MS = 6L * 60L * 60L * 1000L;
    /** Aynı anda kaç yayın denenir. */
    private static final int PARALLEL = 5;
    /** Tek yayın için üst sınır (takılan yayın taramayı kilitlemesin). */
    private static final long PER_URL_MS = 25000L;

    private ChannelScan() { }

    public static boolean isRunning() { return running; }

    /**
     * Uygulama açılışında çağrılır. 6 saatte birden sık çalışmaz; mobil veride
     * çalışmaz (kota yakmasın), yalnız Wi-Fi / Ethernet varken tarar.
     */
    public static void maybeAuto(final Context ctx) {
        try {
            if (ctx == null || running) return;
            if (!Net.online(ctx) || Net.mobile(ctx)) return;
            long now = System.currentTimeMillis();
            if (now - Prefs.scanAt(ctx) < AUTO_GAP_MS) return;
            Prefs.setScanAt(ctx, now);
            run(ctx, 1, new Done() {
                @Override public void done(int ok, int dead, int rOk, int rDead) {
                    CrashLog.event(ctx, "scan",
                            "arka plan taraması: TV " + ok + " çalışıyor, " + dead + " açılmadı"
                                    + " · radyo " + rOk + " çalışıyor, " + rDead + " açılmadı");
                }
            });
        } catch (Throwable ignored) { }
    }

    /**
     * Tüm TV kanallarını ve radyo istasyonlarını test eder.
     *
     * @param strikes açılmayan yayına yazılacak hata sayısı. Elle testte 3
     *                (yayın hemen gizlenir), arka planda 1 (ikinci taramada gizlenir).
     */
    public static void run(final Context ctx, final int strikes, final Done cb) {
        if (running) {
            if (cb != null) cb.done(0, 0, 0, 0);
            return;
        }
        running = true;
        new Thread(new Runnable() {
            @Override public void run() {
                int ok = 0, dead = 0, radioOk = 0, radioDead = 0;
                ExecutorService pool = null;
                try {
                    pool = Executors.newFixedThreadPool(PARALLEL);

                    // ---------- TV kanalları ----------
                    // M-33: canlı liste yerine kopya (ülke değişimi yarışı).
                    List<Channel> all = ChannelRepo.snapshot(ctx);
                    android.util.Log.i("UmayScan", "tarama başladı: " + all.size() + " kanal");
                    List<String> urls = new ArrayList<String>();
                    List<Future<Boolean>> fs = new ArrayList<Future<Boolean>>();
                    for (final Channel c : all) {
                        if (c == null || c.url == null || urls.contains(c.url)) continue;
                        urls.add(c.url);
                        fs.add(pool.submit(new java.util.concurrent.Callable<Boolean>() {
                            @Override public Boolean call() { return aliveWithFallback(c.url); }
                        }));
                    }
                    List<String> deadUrls = new ArrayList<String>();
                    for (int i = 0; i < urls.size(); i++) {
                        boolean alive = false;
                        try {
                            alive = fs.get(i).get(PER_URL_MS, TimeUnit.MILLISECONDS);
                        } catch (Throwable ignored) { }
                        if (alive) {
                            Prefs.clearFails(ctx, urls.get(i));
                            ok++;
                        } else {
                            deadUrls.add(urls.get(i));
                            dead++;
                        }
                    }
                    for (String u : deadUrls) {
                        for (int s = 0; s < Math.max(1, strikes); s++) Prefs.addFail(ctx, u);
                    }

                    // ---------- Radyo istasyonları ----------
                    // v10.40: kullanıcı "tüm kanalları test et" derken radyoyu da kastediyor.
                    try { RadioRepo.ensure(ctx); } catch (Throwable ignored) { }
                    final List<String> radios = new ArrayList<String>(RadioRepo.URLS);
                    List<Future<Boolean>> rfs = new ArrayList<Future<Boolean>>();
                    for (final String u : radios) {
                        rfs.add(pool.submit(new java.util.concurrent.Callable<Boolean>() {
                            @Override public Boolean call() { return radioAliveWithFallback(ctx, u); }
                        }));
                    }
                    List<String> deadRadio = new ArrayList<String>();
                    for (int i = 0; i < radios.size(); i++) {
                        boolean alive = false;
                        try {
                            alive = rfs.get(i).get(PER_URL_MS, TimeUnit.MILLISECONDS);
                        } catch (Throwable ignored) { }
                        if (alive) {
                            Prefs.clearRadioFails(ctx, radios.get(i));
                            radioOk++;
                        } else {
                            deadRadio.add(radios.get(i));
                            radioDead++;
                        }
                    }
                    for (String u : deadRadio) {
                        for (int s = 0; s < Math.max(1, strikes); s++) Prefs.addRadioFail(ctx, u);
                    }

                    android.util.Log.i("UmayScan", "tarama bitti: TV " + urls.size()
                            + " adres " + ok + "/" + dead + " · radyo " + radios.size()
                            + " adres " + radioOk + "/" + radioDead);
                } catch (Throwable ignored) {
                } finally {
                    if (pool != null) try { pool.shutdownNow(); } catch (Throwable ignored) { }
                    running = false;
                }
                if (cb != null) cb.done(ok, dead, radioOk, radioDead);
            }
        }, "channel-scan").start();
    }

    /**
     * Ana adres açılmazsa yedek adresleri de dener. Oyuncu bir yedeğe düşerek
     * yayını gösterebildiği için, yedeği çalışan kanal "ölü" sayılmamalı.
     */
    private static boolean aliveWithFallback(String url) {
        if (Repair.alive(url)) return true;
        String[] alts = ChannelRepo.fallbacks(url);
        if (alts == null) return false;
        for (String alt : alts) {
            if (alt != null && alt.trim().length() > 0 && !alt.equals(url) && Repair.alive(alt)) {
                return true;
            }
        }
        return false;
    }

    /** Radyo için: ana adres ya da yedek adres gerçekten ses veriyor mu? */
    private static boolean radioAliveWithFallback(Context ctx, String url) {
        if (RadioRepo.alive(url)) return true;
        String[] alts = RadioRepo.fallbacks(ctx, url);
        if (alts == null) return false;
        for (String alt : alts) {
            if (alt != null && alt.trim().length() > 0 && !alt.equals(url) && RadioRepo.alive(alt)) {
                return true;
            }
        }
        return false;
    }
}
