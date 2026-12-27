package com.cengiz.canlitv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Radyo calmа ekrani: analog radyo goruntusu, istasyon adi, animasyonlu ekolayzir ve bant ayarlari. */
public class RadioPlayerActivity extends Activity {

    private static final int BG = MainUi.BG;
    private static final int CARD = MainUi.CARD;
    private static final int ORANGE = MainUi.ACCENT;
    private static final int NAVY = Color.parseColor("#1F3A93");
    private static final int TEXT = MainUi.TEXT;
    private static final int MUTED = MainUi.MUTED;

    private static List<String> names, metas, urls;
    private static boolean loaded = false;

    private int index = 0;
    private TextView nameView, metaView, statusView, sleepLabel, numView, favBtn;

    /** v10.57: favori düğmesi, o an çalan istasyona göre turuncu ya da soluk görünür. */
    private void paintFav() {
        if (favBtn == null) return;
        try {
            boolean on = Prefs.favs(this).contains(urls.get(index));
            favBtn.setText(I18n.t(this, on ? "★ Favori" : "⭐ Favori"));
            favBtn.setTextColor(on ? 0xFFFF8A00 : TEXT);
        } catch (Exception ignored) { }
    }
    /** Üst şeritteki düğmeler eşit genişlikte: hepsi ekrana sığar (v10.59). */
    private void fit(TextView v) {
        try {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), dp(2));
            v.setLayoutParams(lp);
            v.setGravity(Gravity.CENTER);
            v.setSingleLine(true);
            v.setTextSize(11);
        } catch (Throwable ignored) { }
    }

    private TextView dataView;   // v10.53: TV + radyo verisi ve kota yüzdesi
    private int tickCount = 0;
    private RingGauge ringGauge;
    private SpectrumView eqView;
    private EqFader[] faders = new EqFader[5];
    private final Handler ui = new Handler();
    private boolean playing = true;
    /** Radyo kaydı (MP3 / AAC akışını olduğu gibi yazar). */
    private final StreamRecorder rec = new StreamRecorder();

    public static void open(Context ctx, int i) {
        android.content.Intent it = new android.content.Intent(ctx, RadioPlayerActivity.class);
        it.putExtra("index", i);
        ctx.startActivity(it);
    }

    private void load() {
        // secilen ulkenin radyolari (TR gomulu, digerleri onbellekten)
        RadioRepo.ensure(this);
        // kopya: ülke değişince RadioRepo listeleri boşalır (çökme koruması)
        names = new java.util.ArrayList<String>(RadioRepo.NAMES);
        metas = new java.util.ArrayList<String>(RadioRepo.META);
        urls = new java.util.ArrayList<String>(RadioRepo.URLS);
    }

    @Override
    protected void onCreate(Bundle b) {
        // P0-5i: radyodan arka plan çalmaya geçerken de bildirim izni istensin.
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 13);
        }
        super.onCreate(b);
        load();
        // HATA (tur 1): ülkenin radyo listesi henüz inmemişse names.get(0) çöküyordu.
        if (names.isEmpty()) {
            Toast.makeText(this, I18n.t(this, "Radyo listesi hazır değil. Radyo ekranından yeniden dene."),
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        index = Math.max(0, Math.min(names.size() - 1, getIntent().getIntExtra("index", 0)));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        // durum cubugunun altindan basla (edge-to-edge bosluk duzeltmesi)
        scroll.setFitsSystemWindows(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        // v10.60: alt şerit (veri + reklam) sabit durduğu için son satır
        // düğmeleri onun altında kalıyordu. Altta boşluk bırakılır.
        root.setPadding(dp(16), dp(6), dp(16), dp(100));

        // v10.59: düğmeler iki satıra bölündü. Önceki tek satırda 7 düğme ekrana
        // sığmıyordu; geri/kapat ve kayıt düğmeleri görünmez oluyordu.
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout head2 = new LinearLayout(this);
        head2.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = chip(I18n.t(this, "◀ Geri"));
        close.setTextSize(12);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        fit(close);
        head.addView(close);
        // Ana sayfa: radyo calmaya devam eder (arka plan), liste ekrani kapanir
        TextView home = chip(I18n.t(this, "🏠 Ana"));
        home.setTextSize(12);
        home.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                android.content.Intent m = new android.content.Intent(
                        RadioPlayerActivity.this, MainActivity.class);
                m.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(m);
            }
        });
        fit(home);
        head2.addView(home);

        // uyku zamanlayici: gece dinlerken belirli sure sonra durdur
        final TextView sleepBtn = chip(I18n.t(this, "⏰ Uyku"));
        sleepLabel = sleepBtn;
        sleepBtn.setTextSize(12);
        sleepBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sleepDialog(); }
        });
        fit(sleepBtn);
        head2.addView(sleepBtn);

        // v10.57: favori + paylaş (kullanıcı isteği).
        favBtn = chip(I18n.t(this, "⭐ Favori"));
        favBtn.setTextSize(12);
        favBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    String u = urls.get(index);
                    Prefs.toggleFav(RadioPlayerActivity.this, u);
                    boolean on = Prefs.favs(RadioPlayerActivity.this).contains(u);
                    paintFav();
                    Toast.makeText(RadioPlayerActivity.this,
                            I18n.t(RadioPlayerActivity.this,
                                    on ? "Favorilere eklendi" : "Favorilerden çıkarıldı"),
                            Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(RadioPlayerActivity.this, "Favori kaydedilemedi",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        fit(favBtn);
        head2.addView(favBtn);

        TextView shareBtn = chip(I18n.t(this, "🔗 Paylaş"));
        shareBtn.setTextSize(12);
        shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    String nm = names.get(index);
                    String u = urls.get(index);
                    android.content.Intent s = new android.content.Intent(
                            android.content.Intent.ACTION_SEND);
                    s.setType("text/plain");
                    s.putExtra(android.content.Intent.EXTRA_SUBJECT, nm);
                    s.putExtra(android.content.Intent.EXTRA_TEXT, nm + "\n" + u
                            + "\n\nUMAY Multi TV · https://play.google.com/store/apps/details?id=com.cengiz.canlitv");
                    startActivity(android.content.Intent.createChooser(s,
                            I18n.t(RadioPlayerActivity.this, "Paylaş")));
                } catch (Exception e) {
                    Toast.makeText(RadioPlayerActivity.this, "Paylaşım açılamadı",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        fit(shareBtn);
        head2.addView(shareBtn);
        TextView stopBtn = chip(I18n.t(this, "⏹ Durdur"));
        stopBtn.setTextSize(12);
        stopBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AudioService.stop(RadioPlayerActivity.this);
                statusView.setText(I18n.t(RadioPlayerActivity.this, "durduruldu"));
                playing = false;
                Toast.makeText(RadioPlayerActivity.this,
                        I18n.t(RadioPlayerActivity.this, "Radyo durduruldu"),
                        Toast.LENGTH_SHORT).show();
            }
        });
        fit(stopBtn);
        head.addView(stopBtn);

        // Radyo kaydı: her ülkede, her istasyonda. Dosya Music/UMay-Radyo'ya gider.
        final String recLabel = I18n.t(this, "⏺ Kayıt");
        final TextView recBtn = chip(recLabel);
        recBtn.setTextSize(12);
        recBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (rec.isRunning()) {
                    rec.stop();
                    recBtn.setText(recLabel);
                    recBtn.setTextColor(TEXT);
                    return;
                }
                final String nm = names.get(index);
                final String u = urls.get(index);
                recBtn.setTextColor(Color.parseColor("#FF5252"));
                rec.start(RadioPlayerActivity.this, u, "radyo_" + nm, true,
                        new StreamRecorder.Listener() {
                            @Override public void onInfo(String msg) {
                                runOnUiThread(new Runnable() {
                                    @Override public void run() {
                                        statusView.setText(I18n.t(RadioPlayerActivity.this,
                                                "kayıt başladı · Music/UMay-Radyo"));
                                    }
                                });
                            }
                            @Override public void onError(final String msg) {
                                runOnUiThread(new Runnable() {
                                    @Override public void run() {
                                        recBtn.setText(recLabel);
                                        recBtn.setTextColor(TEXT);
                                        Toast.makeText(RadioPlayerActivity.this, msg,
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                            }
                            @Override public void onStopped(final String path, final long bytes) {
                                runOnUiThread(new Runnable() {
                                    @Override public void run() {
                                        recBtn.setText(recLabel);
                                        recBtn.setTextColor(TEXT);
                                        Toast.makeText(RadioPlayerActivity.this,
                                                String.format(java.util.Locale.ROOT,
                                                        I18n.t(RadioPlayerActivity.this,
                                                                "Kayıt bitti: %d MB · Music/UMay-Radyo"),
                                                        bytes / 1048576),
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                            }
                        });
                Toast.makeText(RadioPlayerActivity.this,
                        I18n.t(RadioPlayerActivity.this, "Kayıt başladı → Music/UMay-Radyo"),
                        Toast.LENGTH_SHORT).show();
            }
        });
        fit(recBtn);
        head.addView(recBtn);

        // v10.59: tek dokunuşla kapat — sesi durdurur ve bu ekranı kapatır.
        TextView quitBtn = chip(I18n.t(this, "✕ Kapat"));
        quitBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    if (rec.isRunning()) rec.stop();
                    AudioService.stop(RadioPlayerActivity.this);
                    Toast.makeText(RadioPlayerActivity.this,
                            I18n.t(RadioPlayerActivity.this, "Radyo kapatıldı"),
                            Toast.LENGTH_SHORT).show();
                    finish();
                } catch (Throwable ignored) { }
            }
        });
        fit(quitBtn);
        head.addView(quitBtn);
        root.addView(head);
        root.addView(head2);

        // ---------- v10.02: radyo paneli (tasarım 2 — cam + neon halka) ----------
        LinearLayout glass = new LinearLayout(this);
        glass.setOrientation(LinearLayout.VERTICAL);
        glass.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable glassBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#16243A"), Color.parseColor("#0B1422")});
        glassBg.setCornerRadius(dp(22));
        glassBg.setStroke(dp(1), Color.parseColor("#22314A"));
        glass.setBackground(glassBg);
        glass.setPadding(dp(10), dp(10), dp(10), dp(8));

        TextView live = new TextView(this);
        live.setText(I18n.t(this, "● CANLI YAYIN"));
        live.setTextColor(ORANGE);
        live.setTextSize(9);
        live.setLetterSpacing(0.18f);
        live.setTypeface(live.getTypeface(), android.graphics.Typeface.BOLD);
        live.setGravity(Gravity.CENTER);
        glass.addView(live);

        android.widget.FrameLayout ringBox = new android.widget.FrameLayout(this);
        ringGauge = new RingGauge(this);
        ringBox.addView(ringGauge, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout ringTexts = new LinearLayout(this);
        ringTexts.setOrientation(LinearLayout.VERTICAL);
        ringTexts.setGravity(Gravity.CENTER);
        ringTexts.setPadding(dp(34), 0, dp(34), 0);

        numView = new TextView(this);
        numView.setTextColor(TEXT);
        numView.setTextSize(36);
        numView.setGravity(Gravity.CENTER);
        numView.setTypeface(numView.getTypeface(), android.graphics.Typeface.BOLD);
        numView.setShadowLayer(10f, 0f, 2f, Color.parseColor("#000000"));
        ringTexts.addView(numView);

        TextView numCap = new TextView(this);
        numCap.setText(I18n.t(this, "KANAL"));
        numCap.setTextColor(MUTED);
        numCap.setTextSize(8);
        numCap.setLetterSpacing(0.3f);
        numCap.setGravity(Gravity.CENTER);
        ringTexts.addView(numCap);

        nameView = new TextView(this);
        nameView.setTextColor(TEXT);
        nameView.setTextSize(17);
        nameView.setGravity(Gravity.CENTER);
        nameView.setTypeface(nameView.getTypeface(), android.graphics.Typeface.BOLD);
        nameView.setPadding(0, dp(6), 0, 0);
        nameView.setSingleLine(true);
        nameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ringTexts.addView(nameView);

        metaView = new TextView(this);
        metaView.setTextColor(Color.parseColor("#8FA0B5"));
        metaView.setTextSize(10);
        metaView.setGravity(Gravity.CENTER);
        metaView.setSingleLine(true);
        metaView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ringTexts.addView(metaView);

        ringBox.addView(ringTexts, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // v10.44: halka kutusu 214dp → 150dp; ekran tek sayfaya sığsın.
        glass.addView(ringBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(112)));

        // v10.46: halkanın altındaki küçük ekolayzır kaldırıldı.
        // Ekranda iki ekolayzır vardı; asıl (ayarlanabilir) olan alttaki kart.

        statusView = new TextView(this);
        statusView.setTextColor(Color.parseColor("#4ADE80"));
        statusView.setTextSize(10.5f);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, dp(8), 0, dp(2));
        glass.addView(statusView);

        // v10.53: veri göstergesi radyo oynatıcıda da görünür.
        // v10.70: kartin icindeki veri satiri KALDIRILDI. Ayni bilgi ekranin altindaki
        // tek veri gostergesinde (UsageBar) grafikli olarak duruyor; iki yerde yazmak
        // kalabalik yapiyordu ve kartin icinde yazilar sikisiyordu.
        dataView = null;
        updateDataLine();

        // v10.62: önceki / oynat / sonraki düğmeleri büyük kartın İÇİNE alındı.
        // Sayfanın en altında yarım kalıyorlardı; artık kartın parçası.
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, dp(6), 0, 0);
        TextView prev = bigButton("⏮");
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changeStation(-1); }
        });
        TextView play = bigButton("⏸");
        play.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AudioService.toggleStatic();
                playing = !playing;
                ((TextView) v).setText(UmayIcons.only(RadioPlayerActivity.this,
                        playing ? R.drawable.ic_pause : R.drawable.ic_play, 22, Color.WHITE));
                Toast.makeText(RadioPlayerActivity.this,
                        I18n.t(RadioPlayerActivity.this, playing ? "Devam ediyor" : "Duraklatıldı"),
                        Toast.LENGTH_SHORT).show();
            }
        });
        TextView next = bigButton("⏭");
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changeStation(1); }
        });
        nav.addView(prev); nav.addView(play); nav.addView(next);
        glass.addView(nav);
        root.addView(glass);

        // v10.44: "Tekrar dene / Sonraki kanal" satırı kaldırıldı (ekran tek sayfaya sığsın).
        // Tekrar dene: durum yazısına dokun. Sonraki kanal: alttaki ⏭ düğmesi.
        statusView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AudioService.start(RadioPlayerActivity.this, urls.get(index), names.get(index));
                ui.removeCallbacks(radioWatchdog);
                ui.postDelayed(radioWatchdog, 15000);
                Toast.makeText(RadioPlayerActivity.this,
                        I18n.t(RadioPlayerActivity.this, "Yeniden bağlanılıyor…"),
                        Toast.LENGTH_SHORT).show();
            }
        });
        statusView.setContentDescription(I18n.t(this, "Tekrar dene"));

        // ---------- genişletilmiş ekolayzır ----------
        LinearLayout eqHead = new LinearLayout(this);
        eqHead.setGravity(Gravity.CENTER_VERTICAL);
        eqHead.setPadding(0, dp(14), 0, dp(6));
        TextView eqTitle = new TextView(this);
        eqTitle.setText(I18n.t(this, "SES DENGESİ"));
        eqTitle.setTextColor(TEXT);
        eqTitle.setTextSize(11);
        eqTitle.setLetterSpacing(0.16f);
        eqTitle.setTypeface(eqTitle.getTypeface(), android.graphics.Typeface.BOLD);
        eqTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        eqHead.addView(eqTitle);
        TextView eqLive = new TextView(this);
        eqLive.setText(I18n.t(this, "● canlı ölçüm"));
        eqLive.setTextColor(Color.parseColor("#4ADE80"));
        eqLive.setTextSize(9);
        eqHead.addView(eqLive);
        root.addView(eqHead);

        LinearLayout eqCard = new LinearLayout(this);
        eqCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable eqBg = new GradientDrawable();
        eqBg.setColor(CARD);
        eqBg.setCornerRadius(dp(18));
        eqBg.setStroke(dp(1), Color.parseColor("#1B2942"));
        eqCard.setBackground(eqBg);
        eqCard.setPadding(dp(12), dp(12), dp(12), dp(10));

        eqView = new SpectrumView(this);
        eqCard.addView(eqView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        LinearLayout bands = new LinearLayout(this);
        bands.setOrientation(LinearLayout.HORIZONTAL);
        bands.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(80));
        blp.topMargin = dp(4);
        eqCard.addView(bands, blp);

        int[] range = AudioService.eqRange();
        short[] freqs = AudioService.eqFreqs();
        short[] cur = AudioService.eqLevels();
        String[] hzNames = {"60 Hz", "230 Hz", "910 Hz", "3 kHz", "14 kHz"};
        for (int i = 0; i < 5; i++) {
            int hz = (freqs != null && i < freqs.length) ? freqs[i] : (60 + i * 500);
            String label = i < hzNames.length ? hzNames[i]
                    : (hz >= 1000 ? (hz / 1000) + " kHz" : hz + " Hz");
            short lv = (cur != null && i < cur.length) ? cur[i] : 0;
            EqFader f = new EqFader(this, i, range[0], range[1], lv, label);
            f.setOnChange(new EqFader.OnChange() {
                @Override public void onChanged(int band, short level) {
                    AudioService.eqSet(band, level);
                }
            });
            faders[i] = f;
            bands.addView(f, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }

        TextView eqNote = new TextView(this);
        eqNote.setText(I18n.t(this, "Tut ve sürükle · kalın ses ← → ince ses · ölçüm yayının kendi sesinden"));
        eqNote.setTextColor(Color.parseColor("#5A6B80"));
        eqNote.setTextSize(8.5f);
        eqNote.setGravity(Gravity.CENTER);
        eqNote.setPadding(0, dp(6), 0, 0);
        eqCard.addView(eqNote);
        // v10.62: hazır ayarlar (Konuşma/Müzik/Bas/Düz) kartın İÇİNE alındı.
        // Sayfanın altına taşıp kesiliyorlardı.
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(6), 0, 0);
        TextView speech = chip(I18n.t(this, "🎙 Konuşma"));
        speech.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyPreset(faders, "speech"); }
        });
        TextView music = chip(I18n.t(this, "🎵 Müzik"));
        music.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyPreset(faders, "music"); }
        });
        TextView bass = chip(I18n.t(this, "🔊 Bas"));
        bass.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyPreset(faders, "bass"); }
        });
        TextView flat = chip(I18n.t(this, "➖ Düz"));
        flat.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyPreset(faders, "flat"); }
        });
        row.addView(speech); row.addView(music); row.addView(bass); row.addView(flat);
        eqCard.addView(row);
        root.addView(eqCard);

        scroll.addView(root);
        AdManager.wrap(this, scroll, urls.get(index));

        // ONEMLI: istasyonu hemen baslat (AudioService) + ekolayzir animasyonunu calistir
        show();
        ui.post(anim);

        // 40 dakika sonra nazik teklif: "reklamsiz devam etmek ister misin?" (zorlamasiz)
        ui.postDelayed(new Runnable() {
            @Override public void run() { offerAdFree(); }
        }, Ads.ADFREE_OFFER_MINUTES * 60000L);
    }

    /** Uyku zamanlayici: 15/30/60/90 dakika sonra radyoyu durdurur (servis tarafında). */
    private void sleepDialog() {
        final String[] opts = {I18n.t(this, "15 dakika"), I18n.t(this, "30 dakika"),
                I18n.t(this, "60 dakika"), I18n.t(this, "90 dakika"), I18n.t(this, "Kapat")};
        new android.app.AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Uyku zamanlayıcı"))
                .setItems(opts, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        if (w == 4) {
                            AudioService.sleepIn(RadioPlayerActivity.this, 0);
                            Toast.makeText(RadioPlayerActivity.this, I18n.t(RadioPlayerActivity.this, "Zamanlayıcı kapalı"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        int min = new int[]{15, 30, 60, 90}[w];
                        AudioService.sleepIn(RadioPlayerActivity.this, min * 60000L);
                        Toast.makeText(RadioPlayerActivity.this, String.format(java.util.Locale.ROOT,
                                I18n.t(RadioPlayerActivity.this, "%d dakika sonra radyo duracak"), min), Toast.LENGTH_LONG).show();
                    }
                }).show();
    }

    /** Uzun dinlemeden sonra zorlamayan odullu reklam teklifi. */
    private void offerAdFree() {
        if (isFinishing() || AdManager.isAdFreeFor(this, urls.get(index))) return;
        new android.app.AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Reklamsız devam?"))
                .setMessage(String.format(java.util.Locale.ROOT,
                        I18n.t(this, "Uzun süredir dinliyorsun. İstersen kısa bir video izle, %d dakika boyunca hiç reklam görme. İstemezsen dokunma, dinlemeye aynen devam eder."),
                        Ads.REWARD_MINUTES))
                .setPositiveButton(I18n.t(this, "🎬 Video izle"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        AdManager.showRewarded(RadioPlayerActivity.this, urls.get(index), new Runnable() {
                            @Override public void run() {
                                Toast.makeText(RadioPlayerActivity.this, String.format(java.util.Locale.ROOT,
                                        I18n.t(RadioPlayerActivity.this, "Teşekkürler! %d dakika reklamsız."),
                                        Ads.REWARD_MINUTES), Toast.LENGTH_LONG).show();
                            }
                        }, new Runnable() {
                            @Override public void run() {
                                Toast.makeText(RadioPlayerActivity.this,
                                        I18n.t(RadioPlayerActivity.this, "Reklam henüz hazır değil, biraz sonra tekrar dene."),
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .setNegativeButton(I18n.t(this, "Şimdi değil"), null)
                .show();
    }

    /** v10.53: 📺 TV + 📻 Radyo = toplam · kota yüzdesi. */
    private void updateDataLine() {
        try {
            if (dataView == null) return;
            long tv = Prefs.todayTvBytes(this), rd = Prefs.todayRadioBytes(this);
            long used = Prefs.todayBytes(this);
            int lim = Prefs.limitMb(this);
            String s = "TV " + Net.mb(tv).replace(" MB", "")
                    + "   Radyo " + Net.mb(rd).replace(" MB", "")
                    + "   = " + Net.mb(used).replace(" MB", "");
            if (lim <= 0) {
                dataView.setTextColor(Color.parseColor("#8FA0B5"));
                dataView.setText(s + " MB");
                return;
            }
            int pct = (int) Math.min(999, Math.round(used * 100.0 / (lim * 1048576L)));
            int col = pct < 60 ? Color.parseColor("#4ADE80")
                    : pct < 85 ? Color.parseColor("#FACC15")
                    : pct < 100 ? Color.parseColor("#FB923C")
                    : Color.parseColor("#FF5252");
            // v10.54: renkli çubuk + yüzde (ana ekrandaki gibi)
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(s + "/" + lim + " MB  ");
            int start = sb.length();
            int filled = Math.max(0, Math.min(6, Math.round(pct / 100f * 6)));
            for (int i = 0; i < 6; i++) sb.append("▰");
            int end = sb.length();
            sb.setSpan(new android.text.style.ForegroundColorSpan(col), start, start + filled,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new android.text.style.ForegroundColorSpan(Color.parseColor("#2A3A52")),
                    start + filled, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append(" %" + pct);
            sb.setSpan(new android.text.style.ForegroundColorSpan(col), end, sb.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            dataView.setTextColor(Color.parseColor("#E6EDF7"));
            dataView.setText(sb);
        } catch (Throwable ignored) { }
    }

    private void applyPreset(EqFader[] bars, String kind) {
        int[] range = AudioService.eqRange();
        short[] target;
        if ("speech".equals(kind)) target = new short[]{-300, 300, 500, 300, -200};
        else if ("music".equals(kind)) target = new short[]{200, 100, 0, 150, 250};
        else if ("bass".equals(kind)) target = new short[]{600, 400, 100, 0, -100};
        else target = new short[]{0, 0, 0, 0, 0};
        for (int i = 0; i < bars.length && i < target.length; i++) {
            short lv = target[i];
            if (lv < range[0]) lv = (short) range[0];
            if (lv > range[1]) lv = (short) range[1];
            if (bars[i] != null) bars[i].setLevel(lv);
            AudioService.eqSet(i, lv);
        }
        Toast.makeText(this, I18n.t(this, "Ekolayzır ayarı uygulandı"), Toast.LENGTH_SHORT).show();
    }

    private void changeStation(int d) {
        if (names.isEmpty()) return;
        index = (index + d + names.size()) % names.size();
        show();
    }

    /** Üst üste kaç istasyon açılmadı (sonsuz döngü olmasın). */
    private int radioSkips = 0;

    /** Aynı istasyona kaç kez yeniden bağlanıldı (zayıf internet). */
    private int stationRetries = 0;

    private void show() {
        if (numView != null) numView.setText(String.valueOf(index + 1));
        if (ringGauge != null) {
            ringGauge.setProgress(names.isEmpty() ? 0f : (index + 1f) / names.size());
        }
        nameView.setText(names.get(index));
        metaView.setText(metas.get(index));
        statusView.setText(I18n.t(this, "bağlanıyor…"));
        if (sleepLabel != null)
            sleepLabel.setText(UmayIcons.autoInline(this,
                    AudioService.sleepLeft() > 0 ? I18n.t(this, "⏰ Uyku ✓") : I18n.t(this, "⏰ Uyku"), TEXT, 14));
        paintFav();
        // v10.82 DUZELTME: gunluk veri limiti dolunca AudioService radyoyu sessizce
        // durduruyordu; ekran "Yayın bekleniyor" yazip 30 sn'de bir yeniden deniyordu.
        // Artik TV gibi kullaniciya sorar; "Devam et" derse bu oturumda calar.
        if (AudioService.limitExceeded(this) && !AudioService.overLimitAllowed()) {
            askLimit();
            return;
        }
        startStation();
    }

    /** Gunluk veri limiti doldu: TV'deki gibi sor. */
    private void askLimit() {
        playing = false;
        final int lim = Prefs.limitMb(this);
        long used = Prefs.todayBytes(this);
        new android.app.AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Günlük veri limiti doldu"))
                .setMessage(I18n.t(this, "Limit: ") + lim + " MB\n"
                        + I18n.t(this, "Kullanılan: ") + Net.mb(used)
                        + "\n\n" + I18n.t(this, "Devam edilsin mi?"))
                .setCancelable(false)
                .setPositiveButton(I18n.t(this, "Devam et"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        AudioService.allowOverLimit();
                        startStation();
                    }
                })
                .setNegativeButton(I18n.t(this, "Durdur"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        AudioService.stop(RadioPlayerActivity.this);
                        finish();
                    }
                })
                .show();
    }

    /** İstasyonu başlat: servis + ekran sayaçları. */
    private void startStation() {
        playing = true;
        stationRetries = 0;
        customStatus = false;
        AudioService.start(this, urls.get(index), names.get(index));
        // ilk denemede ses gelince durum yazisi "bağlanıyor…" da kalıyordu (9.83)
        ui.removeCallbacks(statusSync);
        ui.post(statusSync);
        ui.removeCallbacks(radioWatchdog);
        ui.postDelayed(radioWatchdog, 15000);
    }

    /**
     * Ses gelmezse istasyonu hemen bırakmıyoruz: zayıf internetde ilk bağlanma 20 sn'yi
     * bulabiliyor. Aynı yayına 2 kez daha bağlanılır, ancak ondan sonra sıradakine geçilir.
     * "Ölü istasyon" işaretlemesi bu yüzden kaldırıldı (yavaş ağ istasyonu öldürmesin).
     */
    private boolean customStatus = false;

    /** Yayin gercekten calmaya baslayinca durum yazisini gunceller. */
    private final Runnable statusSync = new Runnable() {
        @Override public void run() {
            if (!playing) return;
            if (!customStatus && AudioService.isAudibleStatic()) {
                statusView.setText(I18n.t(RadioPlayerActivity.this, "● Canlı yayın"));
                return; // caliyor: izlemeyi birak
            }
            if (!customStatus && stationRetries == 0)
                ui.postDelayed(this, 1000);
        }
    };

    private final Runnable radioWatchdog = new Runnable() {
        @Override public void run() {
            if (names.isEmpty() || index < 0 || index >= urls.size()) return;
            if (AudioService.isAudibleStatic()) {
                radioSkips = 0;
                if (stationRetries > 0) {
                    customStatus = true;
                    statusView.setText(I18n.t(RadioPlayerActivity.this, "Bağlantı iyi · çalıyor"));
                    ui.postDelayed(new Runnable() {
                        @Override public void run() { customStatus = false; stationRetries = 0; }
                    }, 4000);
                }
                return;
            }
            // 9.90: istasyonu kullanıcı istemeden DEĞİŞTİRME.
            // v10.82: gunluk veri limiti dolduysa "bekleniyor" deme; nedenini yaz.
            if (AudioService.limitExceeded(RadioPlayerActivity.this) && !AudioService.overLimitAllowed()) {
                customStatus = true;
                statusView.setText(I18n.t(RadioPlayerActivity.this, "Günlük veri limiti doldu · radyo durduruldu"));
                return;
            }
            // TRT gibi Icecast/AdBreak yayınları reklam kuşağında akışı kesiyor;
            // eski kod 3 denemeden sonra otomatik sıradaki istasyona geçiyordu
            // ("kendiliğinden değişti" şikayeti). Artık AudioService sessizce
            // yeniden bağlanır, ekran yalnız durumu yazar.
            stationRetries++;
            customStatus = true;
            statusView.setText(I18n.t(RadioPlayerActivity.this, "Yayın bekleniyor · otomatik yeniden bağlanıyor"));
            if (stationRetries == 1 || stationRetries % 10 == 0) {
                CrashLog.event(RadioPlayerActivity.this, "radio",
                        "bekleme " + stationRetries + ": " + urls.get(index));
            }
            ui.postDelayed(this, 4000);
        }
    };

    private final Runnable anim = new Runnable() {
        @Override public void run() {
            boolean playing = AudioService.isPlayingStatic();
            if (ringGauge != null) ringGauge.setLive(playing);
            if (statusView != null && !customStatus) {
                if (AudioService.stateStatic() == AudioService.S_PAUSED) {
                    statusView.setText(I18n.t(RadioPlayerActivity.this, "Başka uygulama ses çalıyor · kapanınca devam eder"));
                } else if (playing && AudioService.isPlayingStatic()) {
                    statusView.setText(I18n.t(RadioPlayerActivity.this, "Bağlantı iyi · çalıyor"));
                } else if (playing) {
                    statusView.setText(I18n.t(RadioPlayerActivity.this, "Bağlanıyor…"));
                }
            }
            if (++tickCount % 20 == 0) updateDataLine();   // ~3 sn'de bir
            ui.postDelayed(this, 150);
        }
    };

    private TextView chip(String s) {
        TextView t = new TextView(this);
        t.setText(UmayIcons.autoInline(this, s, TEXT, 14));
        t.setTextColor(TEXT);
        t.setTextSize(12);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor("#2A3444"));
        d.setCornerRadius(dp(16));
        t.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(3), 0, dp(3), 0);
        t.setLayoutParams(lp);
        return t;
    }

    private TextView bigButton(String s) {
        TextView t = new TextView(this);
        t.setText(UmayIcons.autoInline(this, s, Color.WHITE, 24));
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{ MainUi.ACCENT, MainUi.ACCENT_END });
        d.setCornerRadius(dp(26));
        t.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(70), dp(52));
        lp.setMargins(dp(6), 0, dp(6), 0);
        t.setLayoutParams(lp);
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onDestroy() {
        if (rec.isRunning()) rec.stop();
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
