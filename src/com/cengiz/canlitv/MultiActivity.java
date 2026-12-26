package com.cengiz.canlitv;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** 1-3 pencere canli TV. Her pencerenin sesi ayri acilip kapanabilir, istenen pencere kaydedilebilir. */
// v10.75: Media3 kararsız API uyarıları dosya düzeyinde kapatıldı (lint hatası 12 → 0).
@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public class MultiActivity extends android.app.Activity {

    private static final int ACCENT = MainUi.ACCENT;
    private static final int TEXT = MainUi.TEXT;
    private static final int PANEL = Color.parseColor("#CC101319");

    private List<Channel> list;
    private final Slot[] slots = new Slot[4];
    private android.net.ConnectivityManager.NetworkCallback netCb;
    private final boolean[] audible = {true, false, false, false};
    private int paneCount = 3;
    private boolean tablet = false;
    /** Pencere sayısı düğmeleri (1..4) — dikeyde 4 gizlenir. */
    private final TextView[] paneBtns = new TextView[5];
    private boolean tracking = false;
    private long openedAt = 0;
    private LinearLayout panelRef;
    private boolean screenOffAudio = false;
    private boolean controlsVisible = true;
    private TextView dataRef;
    private LinearLayout col;
    private TextView clock;
    private HlsRecorder recorder = new HlsRecorder();
    private int recSlot = 1;
    private boolean foreground = true;
    /** Kayıtlı sette olup güncel listede bulunamayan kanal sayısı (kullanıcıya söylenir). */
    private int missingChannels = 0;
    private final Handler ui = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        registerBackHandler();
        list = new ArrayList<Channel>(ChannelRepo.all(this));   // ülke değişse de bu ekran etkilenmesin
        // HATA (tur 1): boş listede idx % list.size() ArithmeticException veriyordu.
        if (list.isEmpty()) {
            Toast.makeText(this, I18n.t(this, "Kanal listesi boş. Ayarlar → Ülke bölümünden liste indir."),
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        int start = getIntent().getIntExtra("start", -1);
        String saved = getIntent().getStringExtra("set");
        if (saved == null || saved.length() == 0) saved = Prefs.multiLast(this);

        int[] idx = new int[]{start >= 0 ? start : 0, 1, 2, 3};
        boolean[] aud = new boolean[]{true, false, false, false};
        int cnt = 3;
        // HATA: isimli setler ("ad:...") bu kosul yuzunden hic geri yuklenmiyordu.
        if (saved != null && saved.contains("|")) {
            try {
                String[] p = saved.replace("ad:", "").split("\\|");
                String[] parts = p[1].split(",");
                for (int i = 0; i < 4 && i < parts.length; i++) idx[i] = Integer.parseInt(parts[i].trim());
                String mask = p[2];
                for (int i = 0; i < 4 && i < mask.length(); i++) aud[i] = mask.charAt(i) == '1';
                cnt = Integer.parseInt(p[3].trim());
                if (p.length > 4) missingChannels = resolveUrls(p[4], idx);
            } catch (Exception ignored) { }
        }
        for (int i = 0; i < slots.length; i++) audible[i] = aud[i];
        paneCount = Math.max(1, Math.min(4, cnt));
        tablet = getResources().getConfiguration().smallestScreenWidthDp >= 600;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < slots.length; i++) slots[i] = new Slot(i);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Saydam navigasyon/geri tuşu şeridi içeriğin üstüne binmesin:
        // sistem çubuklarının kapladığı kadar iç boşluk bırakılır.
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(View v,
                                                                          android.view.WindowInsets ins) {
                // Yatayda sistem çubuğu gizlendiği için iç boşluk verilmez:
                // dört pencere ekranı kenara kadar kaplar.
                int l = landscape() ? 0 : ins.getSystemWindowInsetLeft();
                int r = landscape() ? 0 : ins.getSystemWindowInsetRight();
                int b = landscape() ? 0 : ins.getSystemWindowInsetBottom();
                if (col.getPaddingLeft() != l || col.getPaddingRight() != r
                        || col.getPaddingBottom() != b) {
                    col.setPadding(l, 0, r, b);
                }
                return ins;
            }
        });

        // --- kontrol paneli ---
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(8), dp(6), dp(8), dp(6));
        GradientDrawable pb = new GradientDrawable();
        pb.setColor(PANEL);
        pb.setCornerRadius(dp(14));
        panel.setBackground(pb);
        panelRef = panel;
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        panelLp.gravity = Gravity.BOTTOM;
        panelLp.setMargins(dp(8), 0, dp(8), dp(10));
        // Dar ekranda panel sığmıyordu: "★ set" düğmesi ekran dışında kalıyordu.
        // Panel yatay kaydırılabilir olsun ki tüm düğmeler erişilebilsin.
        android.widget.HorizontalScrollView panelScroll =
                new android.widget.HorizontalScrollView(this);
        panelScroll.setHorizontalScrollBarEnabled(false);
        panelScroll.setFillViewport(true);
        panelScroll.addView(panel);
        root.addView(panelScroll, panelLp);

        TextView home = chip("🏠");
        home.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { goHome(); }
        });
        home.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                Toast.makeText(MultiActivity.this, I18n.t(MultiActivity.this, "Ana sayfa: kanal listesine dön"),
                        Toast.LENGTH_SHORT).show();
                return true;
            }
        });
        panel.addView(home);

        TextView stopAll = chip("⏹");
        stopAll.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stopAllAndClose(); }
        });
        stopAll.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                Toast.makeText(MultiActivity.this, I18n.t(MultiActivity.this, "TV'yi kapat: yayını durdurup listeye dön"),
                        Toast.LENGTH_SHORT).show();
                return true;
            }
        });
        panel.addView(stopAll);

        for (int i = 1; i <= 4; i++) {
            final int n = i;
            TextView b = chip(i == 4 ? "⊞4" : String.valueOf(i) + "□");
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setPaneCount(n); }
            });
            paneBtns[i] = b;
            panel.addView(b);
        }

        final EditText recNo = new EditText(this);
        recNo.setHint("no");
        recNo.setText(String.valueOf(recSlot));
        recNo.setInputType(InputType.TYPE_CLASS_NUMBER);
        recNo.setTextColor(TEXT);
        recNo.setHintTextColor(Color.parseColor("#8890A0"));
        recNo.setTextSize(12);
        recNo.setWidth(dp(46));
        recNo.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                try { recSlot = Math.max(1, Math.min(4, Integer.parseInt(s.toString().trim()))); }
                catch (Exception ignored) { }
            }
            public void afterTextChanged(Editable s) { }
        });
        panel.addView(recNo);

        final TextView rec = chip("⏺ kayıt");
        rec.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleRecord((TextView) v, recSlot); }
        });
        panel.addView(rec);

        TextView saveSet = chip("★ set");
        saveSet.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveSetDialog(); }
        });
        panel.addView(saveSet);

        dataRef = new TextView(this);
        dataRef.setTextColor(Color.parseColor("#CCFFFFFF"));
        dataRef.setTextSize(10);
        dataRef.setPadding(dp(4), 0, dp(4), 0);
        panel.addView(dataRef);

        clock = new TextView(this);
        clock.setTextColor(Color.parseColor("#CCFFFFFF"));
        clock.setTextSize(12);
        clock.setPadding(dp(6), 0, dp(4), 0);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        panel.addView(clock, clp);

        // v10.00: çoklu ekranda da en altta ince "reklamsız" şeridi + banner.
        AdManager.wrap(this, root, null, Prefs.showUsage(this), true);

        // Yatayda sistem çubuğu gizlenir: saydam geri/menü tuşları ekranı kaplamasın.
        goImmersive(landscape());

        for (int i = 0; i < slots.length; i++) slots[i].setChannel(idx[i] % list.size());
        applyAudio();
        // Yatayda 4 pencere sığar; dikeyde en fazla 3.
        paneCount = Math.max(1, Math.min(maxPanes(), paneCount));
        if (landscape() && paneCount == 3) paneCount = 4;
        setPaneCount(paneCount);
        // P-01: tek kanal oynatıcısından gelindiyse arka planda AudioService
        // başlamış oluyor; çoklu ekranın sesiyle üst üste binmesin.
        AudioService.stop(this);
        screenOffAudio = false;
        watchNetwork();
        ui.postDelayed(watchdog, 6000);
        tracking = true;
        if (missingChannels > 0) {
            final int n = missingChannels;
            ui.postDelayed(new Runnable() {
                @Override public void run() {
                    Toast.makeText(MultiActivity.this, String.format(java.util.Locale.ROOT,
                            I18n.t(MultiActivity.this, "Kayıtlı setteki %d kanal bu listede yok (kaldırılmış olabilir)"), n),
                            Toast.LENGTH_LONG).show();
                }
            }, 1200);
        }
        openedAt = System.currentTimeMillis();
        ui.post(tick);
        hideControlsSoon();
        // P0-5i: ızgaradan arka plan sesine geçerken de bildirim izni istensin.
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 12);
        }
        if (Net.mobile(this) && !Prefs.mobileOk(this)) {
            new AlertDialog.Builder(this).setTitle(I18n.t(this, "Mobil veri uyarısı"))
                    .setMessage(String.format(java.util.Locale.ROOT,
                            I18n.t(this, "Wi-Fi yok. Çoklu ekran mobil veride hızlı tüketir.\n\nBugün: %s\n\nDevam edilsin mi?"),
                            Net.mb(Prefs.todayBytes(this))))
                    .setPositiveButton(I18n.t(this, "Devam"), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            Prefs.setMobileOk(MultiActivity.this, true);
                        }
                    })
                    .setNegativeButton(I18n.t(this, "1. ekran sadece ses"), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            Prefs.setMobileOk(MultiActivity.this, true);
                            for (int i = 0; i < slots.length; i++) audible[i] = (i == 0);
                            applyAudio();
                        }
                    })
                    .show();
        }
    }

    /**
     * Her pencerenin sağlığını 3 saniyede bir denetler.
     * - 15 sn içinde hazırlanamayan yayın → yedek kaynak / taze playlist
     * - hazır ama görüntü gelmeyen (siyah ekran) yayın → yeniden başlat
     * - oynarken konumu 12 sn ilerlemeyen (donan) yayın → yeniden bağlan
     * Böylece ATV gibi boş kalan pencere ve TV8 gibi takılan yayın kendini toparlar.
     */
    // 9.77: çoklu ekranda veri İKİ kez sayılıyordu: hem buradaki TrafficStats
    // farkı hem de onPause'daki Net.begin/end oturumu aynı baytları yazıyordu.
    // Tek kaynak kaldı: Net oturumu (begin/end). Ekrandaki değer
    // todayBytes + Net.sessionSoFar() ile canlı gösteriliyor.

    private final Runnable watchdog = new Runnable() {
        @Override public void run() {
            if (foreground) {
                long now = System.currentTimeMillis();
                for (Slot s : slots) if (s != null) s.check(now);
                flushMulti();
            }
            ui.postDelayed(this, 3000);
        }
    };

    /** Pencerelerin okuduğu baytları günlük sayaca yaz (3 sn'de bir + çıkışta). */
    private void flushMulti() {
        for (Slot s : slots) {
            if (s == null) continue;
            long b = s.bytes.getAndSet(0);
            if (b <= 0) continue;
            int ch = s.chan;
            Prefs.addUsage(this, (ch >= 0 && ch < list.size()) ? list.get(ch).url : "multi", b, 0);
        }
    }

    /** Henüz kayda geçmemiş (yazılmakta olan) baytlar. */
    private long pendingBytes() {
        long t = 0;
        for (Slot s : slots) if (s != null) t += s.bytes.get();
        return t;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            clock.setText(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                    .format(new java.util.Date()));
            if (dataRef != null) dataRef.setText(Net.mb(Prefs.todayBytes(MultiActivity.this)
                    + pendingBytes()));
            ui.postDelayed(this, 1000);
        }
    };

    /** Ekrana dokununca kontrol paneli alttan gelir, 4 sniye sonra kendini gizler. */
    private void toggleControls() {
        controlsVisible = !controlsVisible;
        applyControls();
        if (controlsVisible) hideControlsSoon();
    }

    private void applyControls() {
        if (panelRef != null)
            panelRef.setVisibility(controlsVisible ? View.VISIBLE : View.GONE);
        for (Slot s : slots) if (s != null) {
            s.speaker.setVisibility(controlsVisible ? View.VISIBLE : View.GONE);
            // Kapalı pencerede ✕ gizlenir (yeniden açmak için uzun bas).
            s.close.setVisibility(controlsVisible && !s.off ? View.VISIBLE : View.GONE);
        }
    }

    private final Runnable hideControls = new Runnable() {
        @Override public void run() {
            controlsVisible = false;
            applyControls();
        }
    };

    private void hideControlsSoon() {
        ui.removeCallbacks(hideControls);
        ui.postDelayed(hideControls, 4500);
    }

    /**
     * K-08: cihazın video çözücü sayısı 4'ten azsa 4'lü modda uyar.
     * (Yazılım çözücüler de sayılır; amaç kesin sayı değil, "zorlanabilir" uyarısı.)
     */
    private void warnIfFourPanesUnsafe() {
        try {
            android.media.MediaCodecList list =
                    new android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS);
            int decoders = 0;
            for (android.media.MediaCodecInfo info : list.getCodecInfos()) {
                if (info.isEncoder()) continue;
                try {
                    info.getCapabilitiesForType("video/avc");
                    decoders++;
                } catch (Throwable ignored) { }
            }
            if (decoders > 0 && decoders < 4) {
                Toast.makeText(this, I18n.t(this, "Bu cihazda 4 görüntü aynı anda zorlanabilir; takılırsa 3'e düşür."), Toast.LENGTH_LONG).show();
            }
        } catch (Throwable ignored) { }
    }

    private boolean landscape() {
        return getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
    }

    /** Yatayda 4 pencere sığar (2x2), dikeyde 3 (2x2 + ses paneli). */
    private int maxPanes() {
        return landscape() ? 4 : 3;
    }

    /** Dikeyde 4. düğmeyi gizle, seçili sayıyı işaretle. */
    private void refreshPaneButtons() {
        boolean land = landscape();
        if (paneBtns[4] != null) paneBtns[4].setVisibility(land ? View.VISIBLE : View.GONE);
        for (int i = 1; i <= 4; i++) {
            TextView b = paneBtns[i];
            if (b == null) continue;
            boolean on = (i == paneCount);
            b.setTextColor(on ? Color.parseColor("#180C02") : TEXT);
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? ACCENT : 0x22FFFFFF);
            g.setCornerRadius(dp(10));
            b.setBackground(g);
        }
    }

    /** Yatayda sistem çubuğunu (saydam geri/menü tuşları) tamamen gizler. */
    private void goImmersive(boolean on) {
        View d = getWindow().getDecorView();
        if (on) {
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } else {
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            goImmersive(landscape());
            if (col != null) col.requestApplyInsets();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration cfg) {
        super.onConfigurationChanged(cfg);
        tablet = cfg.smallestScreenWidthDp >= 600;
        goImmersive(cfg.orientation == Configuration.ORIENTATION_LANDSCAPE);
        int want = paneCount;
        if (cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && paneCount == 3) want = 4;
        if (cfg.orientation == Configuration.ORIENTATION_PORTRAIT && paneCount > 3) want = 3;
        setPaneCount(Math.max(1, Math.min(4, want)));
    }

    /** Bir görünümü yeni bir ebeveyne taşır (eski ebeveynden düşürerek). */
    private void attach(ViewGroup p, View child, LinearLayout.LayoutParams lp) {
        ViewGroup old = (ViewGroup) child.getParent();
        if (old != null) old.removeView(child);
        p.addView(child, lp);
    }

    private void setPaneCount(int n) {
        n = Math.max(1, Math.min(maxPanes(), n));
        paneCount = n;
        for (int i = 0; i < slots.length; i++) {
            ViewGroup par = (ViewGroup) slots[i].getParent();
            if (par != null) par.removeView(slots[i]);
            // 4'lü düzenden kalma dar kutu genişliği kalıyordu: tek/iki pencerede
            // görüntü ekranın ortasında küçük kalıyordu. Her düzen değişiminde
            // kutu tam ekrana döner; 4'lü düzen sonra yeniden ölçer.
            slots[i].resetFrame();
        }
        col.removeAllViews();
        if (n == 4) {
            warnIfFourPanesUnsafe();
            // Sol blok (2 video) | ince marka şeridi | sağ blok (2 video).
            // Her hücre MATCH_PARENT: 4 pencere pikseli pikseline eşit, boşluksuz.
            LinearLayout leftCol = new LinearLayout(this);
            leftCol.setOrientation(LinearLayout.VERTICAL);
            attach(leftCol, slots[0], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            attach(leftCol, slots[1], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            LinearLayout rightCol = new LinearLayout(this);
            rightCol.setOrientation(LinearLayout.VERTICAL);
            attach(rightCol, slots[2], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            attach(rightCol, slots[3], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(leftCol, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            row.addView(buildDivider(), new LinearLayout.LayoutParams(dp(36),
                    ViewGroup.LayoutParams.MATCH_PARENT));
            row.addView(rightCol, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            col.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            fitStrip();
        } else if (landscape()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < n; i++) {
                attach(row, slots[i], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            }
            col.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            for (int i = 0; i < n; i++) {
                attach(col, slots[i], new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            }
        }
        refreshPaneButtons();
        saveState();
    }

    // --- 4'lü görünüm: orta şerit (logo, marka, veri, süre, düğmeler) ---
    private LinearLayout stripRef;
    private TextView stripRate, stripTotal, stripTime;
    private final Handler stripUi = new Handler();
    private long watchStart = 0;
    private final long[] rateLast = new long[4];
    private long rateAt = 0;

    private View buildDivider() {
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.VERTICAL);
        strip.setGravity(Gravity.CENTER_HORIZONTAL);
        strip.setBackgroundColor(Color.parseColor("#0E1622"));
        strip.setClipChildren(false);
        strip.setPadding(dp(4), dp(10), dp(4), dp(10));
        stripRef = strip;

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(42), dp(42));
        llp.bottomMargin = dp(10);
        strip.addView(logo, llp);

        brandLine("UMAY", "#FF8A2B", 15f);
        brandLine("MULTI", "#FFFFFF", 15f);
        brandLine("TV", "#FF8A2B", 15f);

        FrameLayout spacer = new FrameLayout(this);
        strip.addView(spacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        stripRate = stripLine("↓ 0 KB/s", Color.parseColor("#FF8A2B"), 13f, true);
        stripTotal = stripLine("toplam 0 MB", Color.parseColor("#9AA4B2"), 10f, false);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.CENTER);
        addBtn(btns, "⌂", "HOME", "#2ED3C6", new View.OnClickListener() {
            @Override public void onClick(View v) { goHome(); }
        });
        addBtn(btns, "✕", "CLOSE", "#FF7B54", new View.OnClickListener() {
            @Override public void onClick(View v) { exitApp(); }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(10);
        strip.addView(btns, blp);

        stripTime = stripLine("00:00 dk", Color.parseColor("#FFFFFF"), 12f, true);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.parseColor("#16202E"));
        pill.setCornerRadius(dp(14));
        pill.setStroke(dp(1), Color.parseColor("#2A3646"));
        stripTime.setBackground(pill);
        stripTime.setPadding(dp(8), dp(5), dp(8), dp(5));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(8);
        tlp.gravity = Gravity.CENTER_HORIZONTAL;
        stripTime.setLayoutParams(tlp);
        return strip;
    }

    private TextView brandLine(String text, String color, float size) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextColor(Color.parseColor(color));
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        v.setLetterSpacing(0.08f);
        v.setSingleLine(true);
        stripRef.addView(v, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return v;
    }

    private void addBtn(LinearLayout parent, String glyph, String label, String color,
                        View.OnClickListener click) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        TextView b = new TextView(this);
        b.setText(glyph);
        b.setTextSize(15f);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(Color.parseColor(color));
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor("#131C28"));
        g.setStroke(dp(2), Color.parseColor(color));
        b.setBackground(g);
        b.setOnClickListener(click);
        col.addView(b, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(7.5f);
        l.setTextColor(Color.parseColor("#9AA4B2"));
        l.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpl.topMargin = dp(3);
        col.addView(l, lpl);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = dp(3);
        clp.rightMargin = dp(3);
        parent.addView(col, clp);
    }

    private TextView stripLine(String text, int color, float size, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        if (bold) v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        v.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        stripRef.addView(v, lp);
        return v;
    }

    /**
     * Pencereler ekranın dış kenarına YASLANMAZ: kavisli köşeler görüntüyü
     * kırpmasın diye ortaya doğru çekilir, artan yer orta şeride gider.
     */
    private void fitStrip() {
        if (stripRef == null) return;
        for (final int delay : new int[]{0, 400, 1200}) {
            stripRef.postDelayed(new Runnable() {
                @Override public void run() {
                    if (stripRef == null || col == null) return;
                    int W = col.getWidth();
                    int H = col.getHeight();
                    if (W <= 0 || H <= 0) return;
                    int videoH = H / 2;
                    int videoW = (int) (videoH * 16f / 9f);
                    int margin = Math.max(dp(10), (int) (W * 0.022f));  // köşe güvenliği
                    int stripW = W - 2 * videoW - 2 * margin;
                    stripW = Math.max(dp(90), Math.min(dp(300), stripW));
                    ViewGroup.LayoutParams lp = stripRef.getLayoutParams();
                    if (lp != null && lp.width != stripW) {
                        lp.width = stripW;
                        stripRef.setLayoutParams(lp);
                    }
                    int boxW = Math.min(videoW, (W - stripW) / 2 - margin);
                    if (boxW < dp(80)) boxW = Math.max(dp(80), videoW - 2 * margin);
                    slots[0].setFrameBox(boxW, Gravity.END);
                    slots[1].setFrameBox(boxW, Gravity.END);
                    slots[2].setFrameBox(boxW, Gravity.START);
                    slots[3].setFrameBox(boxW, Gravity.START);
                }
            }, delay);
        }
    }

    private final Runnable stripTick = new Runnable() {
        @Override public void run() {
            if (stripRef == null) return;
            if (stripRate != null) stripRate.setText(liveRate());
            if (stripTotal != null) {
                stripTotal.setText("toplam " + Net.mb(
                        Prefs.todayBytes(MultiActivity.this) + pendingBytes()));
            }
            if (stripTime != null) {
                long sec = Prefs.watchSeconds(MultiActivity.this);
                if (watchStart > 0) sec += (System.currentTimeMillis() - watchStart) / 1000L;
                stripTime.setText(String.format(java.util.Locale.US, "%02d:%02d dk",
                        sec / 60, sec % 60));
            }
            stripUi.postDelayed(this, 1000);
        }
    };

    private String liveRate() {
        long now = System.currentTimeMillis();
        if (rateAt == 0) {
            rateAt = now;
            for (int i = 0; i < slots.length; i++) rateLast[i] = slots[i].bytes.get();
            return "↓ 0 KB/s";
        }
        long dt = Math.max(1, now - rateAt);
        long d = 0;
        for (int i = 0; i < slots.length; i++) {
            long b = slots[i].bytes.get();
            d += Math.max(0, b - rateLast[i]);
            rateLast[i] = b;
        }
        rateAt = now;
        float kbps = (d * 1000f / dt) / 1024f;
        java.util.Locale tr = new java.util.Locale("tr", "TR");
        if (kbps >= 1024f) return String.format(tr, "↓ %.1f MB/s", kbps / 1024f);
        return String.format(tr, "↓ %d KB/s", Math.round(kbps));
    }

    private void saveState() {
        StringBuilder b = new StringBuilder("__last__|");
        for (int i = 0; i < slots.length; i++) b.append(slots[i].chan).append(i < 3 ? "," : "");
        b.append("|");
        for (int i = 0; i < slots.length; i++) b.append(audible[i] ? "1" : "0");
        b.append("|").append(paneCount).append("|").append(encodeUrls());
        Prefs.setMultiLast(this, b.toString());
    }

    private void applyAudio() {
        for (int i = 0; i < slots.length; i++) slots[i].setAudible(audible[i]);
    }

    private void toggleRecord(final TextView btn, int slotNo) {
        if (recorder.isRunning()) {
            recorder.stop();
            btn.setText(UmayIcons.autoInline(this, I18n.t(this, "⏺ kayıt"), TEXT, 15));
            return;
        }
        int s = Math.max(0, Math.min(3, slotNo - 1));
        if (slots[s].chan < 0 || slots[s].chan >= list.size()) {
            Toast.makeText(this, I18n.t(this, "Bu ekranda kanal yok"), Toast.LENGTH_SHORT).show();
            return;
        }
        Channel c = list.get(slots[s].chan);
        if (!ChannelRepo.canRecord(c.name)) {
            Toast.makeText(this, I18n.t(this, "Kayıt yalnız kamu kanallarında açık (TRT, TBMM, Diyanet)"),
                    Toast.LENGTH_LONG).show();
            return;
        }
        btn.setText(UmayIcons.autoInline(this, I18n.t(this, "⏹ durdur"), TEXT, 15));
        recorder.start(this, c.url, "ekran" + (s + 1) + "_" + c.name, new HlsRecorder.Listener() {
            @Override public void onInfo(String msg) { }
            @Override public void onError(final String msg) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        btn.setText(UmayIcons.autoInline(MultiActivity.this, I18n.t(MultiActivity.this, "⏺ kayıt"), TEXT, 15));
                        Toast.makeText(MultiActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
            @Override public void onStopped(final String path, final long bytes, final boolean sesli) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        btn.setText(UmayIcons.autoInline(MultiActivity.this, I18n.t(MultiActivity.this, "⏺ kayıt"), TEXT, 15));
                        Toast.makeText(MultiActivity.this, String.format(java.util.Locale.ROOT,
                                I18n.t(MultiActivity.this, "Kayıt bitti: %d MB%s\nGaleri → Movies/TV-Kayitlari"),
                                bytes / 1048576, I18n.t(MultiActivity.this, " (ses dahil)")), Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
        Toast.makeText(this, (s + 1) + I18n.t(this, ". ekran kaydediliyor (ses dahil)"),
                Toast.LENGTH_SHORT).show();
    }

    private void saveSetDialog() {
        final EditText et = new EditText(this);
        et.setHint(I18n.t(this, "Set adı (örn: Spor + Haber)"));
        new AlertDialog.Builder(this).setTitle(I18n.t(this, "Bu seti favori yap")).setView(et)
                .setPositiveButton(I18n.t(this, "Kaydet"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String name = et.getText().toString().trim();
                        if (name.length() == 0) name = "Set";
                        StringBuilder b = new StringBuilder("ad:" + name + "|");
                        for (int i = 0; i < slots.length; i++) b.append(slots[i].chan).append(i < 3 ? "," : "");
                        b.append("|");
                        for (int i = 0; i < slots.length; i++) b.append(audible[i] ? "1" : "0");
                        b.append("|").append(paneCount).append("|").append(encodeUrls());
                        Prefs.saveMultiSet(MultiActivity.this, b.toString());
                        Toast.makeText(MultiActivity.this, I18n.t(MultiActivity.this, "Kaydedildi: ") + name,
                                Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton(I18n.t(this, "Vazgeç"), null).show();
    }

    /**
     * Kaydedilmiş set: kanal adreslerini indekse çevirir.
     * Adres alanı yoksa (eski kayıtlar) indeks kullanılır.
     */
    private int resolveUrls(String field, int[] idx) {
        if (field == null || !field.startsWith("u:")) return 0;
        String[] parts = field.substring(2).split(",");
        int missing = 0;
        for (int i = 0; i < 4 && i < parts.length; i++) {
            String url;
            try { url = java.net.URLDecoder.decode(parts[i], "UTF-8"); }
            catch (Exception e) { continue; }
            if (url.length() == 0) continue;
            boolean found = false;
            for (int k = 0; k < list.size(); k++) {
                if (list.get(k).url.equals(url)) { idx[i] = k; found = true; break; }
            }
            if (!found) missing++;   // setteki kanal listeden kalkmis
        }
        return missing;
    }

    /**
     * Set metninin son alanı: dört pencerenin kanal adresi.
     * Ülke/liste değişince indeks başka kanalı gösteriyordu; adres sabit kalır.
     */
    private String encodeUrls() {
        StringBuilder b = new StringBuilder("u:");
        for (int i = 0; i < slots.length; i++) {
            if (i > 0) b.append(',');
            try {
                b.append(java.net.URLEncoder.encode(list.get(slots[i].chan).url, "UTF-8"));
            } catch (Exception ignored) { }
        }
        return b.toString();
    }

    private class Slot extends FrameLayout implements SurfaceHolder.Callback {

        final SurfaceView surface;
        /**
         * v10.21: Çoklu ekranda görüntü SurfaceView'a gerdirilerek çiziliyordu;
         * 1 pencereye düşünce ATV gibi 16:9 yayınlar tüm ekranı kaplayıp
         * ölçeği bozuluyordu. Görüntü artık 16:9 çerçeve içinde ortalanır
         * (PlayerActivity'deki PlayerView ile aynı davranış).
         */
        final androidx.media3.ui.AspectRatioFrameLayout frame;
        final TextView label, speaker, close;
        /** Kullanıcı bu pencereyi ✕ ile kapattı mı? */
        boolean off = false;
        // 9.77: MediaPlayer yerine ExoPlayer — pencere başına bayt sayacı
        // (CountingDataSource) böylece çalışıyor. Eski UID/TrafficStats sayacı
        // bu cihazda 0 dönüyordu ve çoklu ekranda veri HİÇ artmıyordu.
        androidx.media3.exoplayer.ExoPlayer ex;
        final java.util.concurrent.atomic.AtomicLong bytes =
                new java.util.concurrent.atomic.AtomicLong();
        int chan = 0;
        boolean surfaceReady = false, on = false;
        final int slotIndex;

        // Her pencere kendi nesil/deneme sayacını tutar. Önceden tek sayaç paylaşılıyordu:
        // bir pencere hazırlanınca diğerlerinin callback'i "eski" sayılıp iptal ediliyor,
        // o pencere sonsuza kadar boş kalıyordu (ATV'nin ortada boş kalması).
        int gen = 0;
        int attempt = 0;
        long startedAt = 0;
        boolean prepared = false, rendered = false, failed = false;
        long lastPos = -1, lastPosAt = 0;

        Slot(int slotIndex) {
            super(MultiActivity.this);
            this.slotIndex = slotIndex;

            frame = new androidx.media3.ui.AspectRatioFrameLayout(MultiActivity.this);
            // Kırpma yok: yayın kendi en-boy oranıyla, pencere içinde ORTALANIR
            // (portre 3'lü görünüm aynı kalır; yatayda kutu genişliği 16:9'a oturtulur).
            frame.setResizeMode(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
            frame.setAspectRatio(16f / 9f);   // ilk kare gelene kadar varsayılan
            FrameLayout.LayoutParams frameLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            frameLp.gravity = Gravity.CENTER;
            addView(frame, frameLp);

            surface = new SurfaceView(MultiActivity.this);
            frame.addView(surface, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            surface.getHolder().addCallback(this);

            label = new TextView(MultiActivity.this);
            label.setTextColor(TEXT);
            label.setTextSize(12);
            label.setPadding(dp(42), dp(5), dp(8), dp(5));
            label.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Color.parseColor("#AA000000"), Color.parseColor("#00000000")}));
            label.setVisibility(View.GONE);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.TOP;
            addView(label, lp);

            speaker = new TextView(MultiActivity.this);
            speaker.setText(UmayIcons.only(MultiActivity.this, R.drawable.ic_volume, 16, TEXT));
            speaker.setGravity(Gravity.CENTER);
            GradientDrawable sb = new GradientDrawable();
            sb.setColor(Color.parseColor("#99000000"));
            sb.setCornerRadius(dp(16));
            speaker.setBackground(sb);
            FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(dp(34), dp(34));
            slp.gravity = Gravity.TOP | Gravity.START;
            slp.setMargins(dp(4), dp(4), 0, 0);
            addView(speaker, slp);
            speaker.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    audible[slotIndex] = !audible[slotIndex];
                    applyAudio();
                    saveState();
                }
            });

            speaker.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    for (int i = 0; i < slots.length; i++) audible[i] = (i == slotIndex);
                    applyAudio();
                    saveState();
                    Toast.makeText(MultiActivity.this,
                            (slotIndex + 1) + ". ekranın sesi öne alındı", Toast.LENGTH_SHORT).show();
                    return true;
                }
            });
            // Her pencerede, ses düğmesinin simetriğinde kapatma düğmesi.
            // Ses düğmesi sol üstte; ✕ sağ üstte (tüm pencere sayılarında görünür).
            close = new TextView(MultiActivity.this);
            close.setText("\u2715");
            close.setTextSize(14);
            close.setTextColor(Color.parseColor("#FFD9CC"));
            close.setGravity(Gravity.CENTER);
            GradientDrawable xb = new GradientDrawable();
            xb.setColor(Color.parseColor("#99000000"));
            xb.setCornerRadius(dp(16));
            close.setBackground(xb);
            close.setContentDescription(I18n.t(MultiActivity.this, "Pencereyi kapat"));
            FrameLayout.LayoutParams xlp = new FrameLayout.LayoutParams(dp(34), dp(34));
            xlp.gravity = Gravity.TOP | Gravity.END;
            xlp.setMargins(0, dp(4), dp(4), 0);
            addView(close, xlp);
            close.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { stopPane(); }
            });

            setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { toggleControls(); }
            });
            setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    pickChannel(Slot.this);
                    return true;
                }
            });
        }

        /** Görüntü kutusunu (SurfaceView alanı) tam video oranında ayarlar. */
        void setFrameBox(int width, int gravity) {
            try {
                FrameLayout.LayoutParams lp =
                        (FrameLayout.LayoutParams) frame.getLayoutParams();
                if (lp == null) return;
                lp.width = width;
                lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                lp.gravity = gravity;
                frame.setLayoutParams(lp);
            } catch (Exception ignored) { }
        }

        /** Pencere kutusunu yeniden tam ekran ölçüsüne alır. */
        void resetFrame() {
            try {
                FrameLayout.LayoutParams lp =
                        (FrameLayout.LayoutParams) frame.getLayoutParams();
                if (lp == null) return;
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                lp.gravity = Gravity.CENTER;
                frame.setLayoutParams(lp);
            } catch (Exception ignored) { }
        }

        /** ✕: bu pencerenin yayınını durdurur, kutu boş kalır. Uzun bas → yeni kanal. */
        void stopPane() {
            off = true;
            gen++;
            releasePlayer();
            prepared = false;
            rendered = false;
            failed = false;
            try { frame.setVisibility(View.INVISIBLE); } catch (Throwable ignored) { }
            label.setText(I18n.t(MultiActivity.this,
                    "pencere kapalı · değiştirmek için uzun bas"));
            label.setClickable(false);
            label.setOnClickListener(null);
            label.setVisibility(View.VISIBLE);
        }

        /** Görüntüyü pencere içinde sola/sağa yaslar. */
        void align(int gravity) {
            try {
                FrameLayout.LayoutParams lp =
                        (FrameLayout.LayoutParams) frame.getLayoutParams();
                if (lp != null) {
                    lp.gravity = gravity;
                    frame.setLayoutParams(lp);
                }
            } catch (Exception ignored) { }
        }

        void setChannel(int i) {
            chan = Math.max(0, Math.min(list.size() - 1, i));
            off = false;
            try { frame.setVisibility(View.VISIBLE); } catch (Throwable ignored) { }
            label.setClickable(false);
            label.setOnClickListener(null);
            reload();
        }

        void setAudible(boolean b) {
            on = b;
            try { if (ex != null) ex.setVolume(b ? 1f : 0f); } catch (Throwable ignored) { }
            // K-08: ses geri açılınca kalite tavanı kalkar.
            applyQualityCap(ex);
            speaker.setText(UmayIcons.only(MultiActivity.this,
                    b ? R.drawable.ic_volume : R.drawable.ic_volume_off, 16, TEXT));
        }

        /**
         * K-08: sesi kapalı pencere tam kalitede indirmesin. Dört pencere aynı anda
         * 1080p çekince hem veri hem çözücü yetmiyordu; sessiz pencere 640×360 tavanlı.
         */
        void applyQualityCap(androidx.media3.exoplayer.ExoPlayer p) {
            if (p == null) return;
            try {
                androidx.media3.common.TrackSelectionParameters.Builder b =
                        p.getTrackSelectionParameters().buildUpon();
                b.clearOverridesOfType(androidx.media3.common.C.TRACK_TYPE_VIDEO);
                // 9.97: sesli pencerede de tavan var. Dört pencere aynı anda 1080p çekince
                // zayıf Wi-Fi'de hiçbiri beslenemiyordu; 720p tavanı takılmayı belirgin azaltır.
                // Sesli pencere artık master playlist ile açılıyor → ABR tavana kadar kendi düşürür.
                if (on) {
                    // 3+ pencere: sesli pencere 480p tavanlı. Üç akış aynı anda 720p
                    // isteyince tablet gibi cihazlarda çözücü/ağ yetmiyordu.
                    if (paneCount >= 3) {
                        b.setMaxVideoSize(854, 480);
                        b.setMaxVideoBitrate(1200000);
                    } else {
                        b.setMaxVideoSize(1280, 720);
                        b.setMaxVideoBitrate(2500000);
                    }
                } else {
                    b.setMaxVideoSize(640, 360);
                    b.setMaxVideoBitrate(700000);
                }
                p.setTrackSelectionParameters(b.build());
            } catch (Throwable ignored) { }
        }

        void reload() {
            gen++;
            attempt = 0;
            startAttempt();
        }

        /** Sıradaki kaynağı dener: asıl yayın → yedek kaynaklar → taze playlist. */
        private void startAttempt() {
            if (off) return;
            final int my = gen;
            final Channel c = list.get(chan);
            failed = false;
            prepared = false;
            rendered = false;
            startedAt = System.currentTimeMillis();
            lastPos = -1;
            lastPosAt = startedAt;
            releasePlayer();
            label.setVisibility(View.GONE);
            if (!surfaceReady) return;

            if (attempt == 0) {
                Quality.resolveAdaptive(MultiActivity.this, c.url, new Quality.UrlCallback() {
                    @Override public void onUrl(final String url) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() { open(url, my); }
                        });
                    }
                });
                return;
            }
            String[] fb = ChannelRepo.fallbacks(c.url);
            int fi = attempt - 1;
            if (fb != null && fi < fb.length) {
                open(fb[fi], my);
                return;
            }
            if (attempt <= 4) {
                // Aynı kaynağı taze playlist ile dene (CDN oturumu/token yenilenir).
                label.setText(Lang.t(MultiActivity.this, "multi_reconnect"));
                label.setVisibility(View.VISIBLE);
                Quality.resolveAdaptive(MultiActivity.this, c.url, new Quality.UrlCallback() {
                    @Override public void onUrl(final String url) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() { open(url, my); }
                        });
                    }
                });
                return;
            }
            showFail();
        }

        private void open(String url, int my) {
            if (my != gen || !surfaceReady) return;
            releasePlayer();
            try {
                // Tarayıcı UA'sı: TV8 gibi CDN'ler aksi hâlde reklam kuşağı klibi döndürüyor.
                // 9.97: sabırlı soket (25 sn) + 6 sessiz tekrar + büyük tampon (Tune).
                androidx.media3.datasource.DefaultHttpDataSource.Factory http = Tune.http();
                CountingDataSource.Sink sink = new CountingDataSource.Sink() {
                    @Override public void add(long n) { bytes.addAndGet(n); }
                };
                // v10.05: donanım çözücü çökerse yazılım çözücüye düş (üç pencere aynı anda açarken).
                androidx.media3.exoplayer.DefaultRenderersFactory rfx =
                        new androidx.media3.exoplayer.DefaultRenderersFactory(MultiActivity.this)
                                .setEnableDecoderFallback(true);
                final androidx.media3.exoplayer.ExoPlayer player =
                        new androidx.media3.exoplayer.ExoPlayer.Builder(MultiActivity.this, rfx)
                                .setMediaSourceFactory(Tune.source(new CountingDataSource.Factory(http, sink)))
                                .setLoadControl(Tune.liveVideo())
                                .build();
                ex = player;
                player.setVideoSurfaceView(surface);
                player.setVolume(on ? 1f : 0f);
                applyQualityCap(player);
                player.addListener(new androidx.media3.common.Player.Listener() {
                    @Override public void onPlaybackStateChanged(int state) {
                        if (player != ex) return;
                        if (state == androidx.media3.common.Player.STATE_READY) {
                            prepared = true;
                            startedAt = System.currentTimeMillis();
                            stalls = 0;
                            label.setVisibility(View.GONE);
                            AudioService.stop(MultiActivity.this);
                            screenOffAudio = false;
                        }
                    }
                    // v10.21: pencere boyutu ne olursa olsun yayının kendi en-boy oranı.
                    @Override public void onVideoSizeChanged(androidx.media3.common.VideoSize size) {
                        if (player != ex || size.height <= 0) return;
                        frame.setAspectRatio((float) size.width * size.pixelWidthHeightRatio / size.height);
                    }
                    // "Hazır" görünüp görüntü vermeyen yayınları yakalamak için ilk kare bilgisi.
                    @Override public void onRenderedFirstFrame() {
                        if (player == ex) rendered = true;
                    }
                    @Override public void onPlayerError(androidx.media3.common.PlaybackException e) {
                        if (player == ex) retry();
                    }
                });
                player.setMediaItem(androidx.media3.common.MediaItem.fromUri(url));
                player.prepare();
                player.play();
            } catch (Throwable e) {
                retry();
            }
        }

        /** Bir sonraki kaynağa geç. */
        /** İnternet geri geldi: boş/hatalı pencereyi kendiliğinden yeniden bağla. */
        void networkBack() {
            if (off) return;
            try {
                if (ex != null && prepared && !failed) {
                    try { if (ex.isPlaying()) return; } catch (Throwable ignored) { }
                }
                gen++;
                attempt = 0;
                label.setText(I18n.t(MultiActivity.this, "internet geri geldi · bağlanıyor…"));
                label.setVisibility(View.VISIBLE);
                startAttempt();
            } catch (Throwable ignored) { }
        }

        void retry() {
            if (!surfaceReady || failed) return;
            attempt++;
            if (attempt > 8) { showFail(); return; }
            if (attempt > 1) {
                label.setText(Lang.t(MultiActivity.this, "multi_reconnect"));
                label.setVisibility(View.VISIBLE);
            }
            startAttempt();
        }

        void showFail() {
            failed = true;
            releasePlayer();
            Channel c = list.get(chan);
            // K-08: pencere başına durum katmanı — dokununca aynı kanal yeniden denenir.
            label.setText("№" + c.no + " " + c.name + "\n"
                    + Lang.t(MultiActivity.this, "multi_fail"));
            label.setVisibility(View.VISIBLE);
            label.setClickable(true);
            label.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    failed = false;
                    gen++;
                    attempt = 0;
                    label.setText(Lang.t(MultiActivity.this, "multi_reconnect"));
                    startAttempt();
                }
            });
        }

        /** 3 saniyede bir çağrılır: hazırlanmayan, görüntü vermeyen veya donan yayını kurtarır. */
        int stalls = 0;
        long lastBuffered = -1;

        void check(long now) {
            if (!surfaceReady || failed || off) return;
            if (ex == null) {
                if (startedAt > 0 && now - startedAt > 20000) retry();
                return;
            }
            if (!prepared) {
                if (now - startedAt > 15000) retry();
                return;
            }
            if (!rendered) {
                if (now - startedAt > 10000) retry();
                return;
            }
            long pos;
            try { pos = ex.getCurrentPosition(); } catch (Exception e) { return; }
            if (pos != lastPos) {
                lastPos = pos;
                lastPosAt = now;
                if (stalls > 0) { stalls = 0; label.setVisibility(View.GONE); }
                return;
            }
            if (now - lastPosAt > 22000) {
                // 9.97: 12 sn çok erken bir eşikti; zayıf ağda her kısa boşlukta oynatıcı
                // sıfırdan kuruluyor (yeniden bağlanma) ve takılma uzuyordu. Artık 22 sn
                // bekleniyor ve tampon ilerliyorsa (hâlâ indiriyor) müdahale edilmiyor.
                long buffered = 0;
                try { buffered = ex.getBufferedPosition(); } catch (Throwable ignored) { }
                if (buffered != lastBuffered) {
                    lastBuffered = buffered;
                    lastPosAt = now;
                    return;
                }
                stalls++;
                label.setText((stalls >= 2
                        ? Lang.t(MultiActivity.this, "multi_ad")
                        : Lang.t(MultiActivity.this, "multi_stall"))
                        + "\n\uD83D\uDCF6 ağ " + Tune.mbps(MultiActivity.this));
                label.setVisibility(View.VISIBLE);
                CrashLog.event(MultiActivity.this, "multi",
                        "pencere " + (slotIndex + 1) + " 22 sn dondu, ağ "
                                + Tune.mbps(MultiActivity.this) + ": " + list.get(chan).url);
                retry();
            }
        }

        private void releasePlayer() {
            final androidx.media3.exoplayer.ExoPlayer p = ex;
            ex = null;
            try { if (p != null) p.release(); } catch (Throwable ignored) { }
        }

        void release() {
            gen++;
            releasePlayer();
            prepared = false;
            rendered = false;
            failed = false;
        }

        @Override public void surfaceCreated(SurfaceHolder h) { surfaceReady = true; reload(); }
        @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { }
        @Override public void surfaceDestroyed(SurfaceHolder h) { surfaceReady = false; release(); }
    }

    /** Aranabilir kanal secimi: numara yaz veya isim yaz. */
    private void pickChannel(final Slot slot) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(8), dp(12), 0);

        final EditText filter = new EditText(this);
        filter.setHint(I18n.t(this, "Kanal no veya ad yaz..."));
        filter.setSingleLine(true);
        box.addView(filter);

        final List<String> rows = new ArrayList<String>();
        final List<Integer> idxx = new ArrayList<Integer>();
        final ArrayAdapter<String> ad = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, rows);
        final ListView lv = new ListView(this);
        lv.setAdapter(ad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(380));
        box.addView(lv, lp);

        final Runnable fill = new Runnable() {
            @Override public void run() {
                String q = Lang.fold(filter.getText().toString().trim());
                rows.clear(); idxx.clear();
                for (int i = 0; i < list.size(); i++) {
                    Channel c = list.get(i);
                    if (q.length() > 0
                            && !Lang.fold(c.name).contains(q)
                            && !Lang.fold(c.group).contains(q)
                            && !String.valueOf(c.no).equals(q)) continue;
                    rows.add("№" + c.no + "  " + c.name + "   ·  " + Lang.group(MultiActivity.this, c.group));
                    idxx.add(i);
                }
                ad.notifyDataSetChanged();
            }
        };
        filter.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { fill.run(); }
            public void afterTextChanged(Editable s) { }
        });
        fill.run();

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Kanal seç"))
                .setView(box)
                .setNegativeButton(I18n.t(this, "Kapat"), null)
                .create();

        lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                final int picked = idxx.get(pos);
                dlg.dismiss();
                // v9.25: kanal değişiminde geçiş reklamı (varsa)
                AdManager.maybeInterstitial(MultiActivity.this, list.get(picked).url,
                        new Runnable() {
                            @Override public void run() {
                                if (isFinishing()) return;
                                slot.setChannel(picked);
                                saveState();
                            }
                        });
            }
        });

        dlg.show();
    }

    /**
     * MP-13: geri tuşu rastgele bir ekrana değil, her zaman ana kanal listesine dönsün.
     * (Önceden varsayılan davranış uygulamadan çıkabiliyordu.)
     */
    // Geri tuşu Android 16'da onBackPressed yerine OnBackInvokedCallback ile geliyor
    // (aşağıda kayıtlı). Bu metot eski Android sürümleri için duruyor.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() {
        goHome();
    }

    /**
     * v10.57: Android 16 (targetSdk 36) geri tuşu.
     *
     * <p>Android 16'da geri tuşu {@link #onBackPressed()} metodunu çağırmıyor.
     * Çoklu ekran bu yüzden geri tuşunda kapanıp ses çalmaya devam ediyordu.
     */
    private void registerBackHandler() {
        if (android.os.Build.VERSION.SDK_INT < 33) return;
        try {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override public void onBackInvoked() { goHome(); }
                    });
        } catch (Throwable ignored) { }
    }

    private void goHome() {
        stopAllAndClose();
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
    }

    /** Tek ✕: tüm pencereler + ses kapanır, uygulama tamamen kapanır. */
    private void exitApp() {
        for (Slot s : slots) if (s != null) s.release();
        if (recorder.isRunning()) recorder.stop();
        AudioService.stop(this);
        finishAffinity();
    }

    /** Butun pencereleri ve arkadaki sesi kapatir, kanal listesine doner. */
    private void stopAllAndClose() {
        for (Slot s : slots) if (s != null) s.release();
        // MP-12: çoklu ekran kapanınca açık kayıt oturumu arka planda dosya yazmaya
        // devam ediyordu; buradan da kapat.
        if (recorder.isRunning()) recorder.stop();
        AudioService.stop(this);
        finish();
    }

    private TextView chip(String s) {
        TextView t = new TextView(this);
        // v10.05: çoklu ekran düğme etiketleri 8 dilde; v10.79: vektör ikon.
        t.setText(UmayIcons.autoInline(this, I18n.t(this, s), TEXT, 15));
        t.setTextColor(TEXT);
        t.setTextSize(12);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor("#33FFFFFF"));
        d.setCornerRadius(dp(14));
        t.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(3), 0, dp(3), 0);
        t.setLayoutParams(lp);
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onPause() {
        super.onPause();
        foreground = false;
        stripUi.removeCallbacks(stripTick);
        if (watchStart > 0) {
            Prefs.addWatchSeconds(this, (System.currentTimeMillis() - watchStart) / 1000L);
            watchStart = 0;
        }
        // P0-5c: kapatınca/geri basınca arkada ses devam etmesin.
        if (isFinishing()) return;
        if (tracking) {
            tracking = false;
            flushMulti();
            int sec = (int) ((System.currentTimeMillis() - openedAt) / 1000);
            if (sec > 2) {
                for (int i = 0; i < paneCount && i < slots.length; i++) {
                    if (slots[i] == null) continue;
                    int ch = slots[i].chan;
                    if (ch >= 0 && ch < list.size())
                        Prefs.addUsage(this, list.get(ch).url, 0, sec);
                }
            }
        }
        // ekran kapaninca / uygulamadan cikinca sesli devam: sesi acik pencerenin akisi servise devredilir
        boolean wasPlaying = false;
        for (Slot s : slots) {
            try { if (s.ex != null && s.ex.isPlaying()) wasPlaying = true; } catch (Throwable ignored) { }
        }
        if (wasPlaying) {
            int pick = 0;
            for (int i = 0; i < slots.length; i++) if (audible[i]) { pick = i; break; }
            Channel c = list.get(slots[pick].chan);
            String q = Prefs.quality(this, c.url);
            AudioService.start(this, q != null ? q : c.url, c.name);
            screenOffAudio = true;
        }
        for (Slot s : slots) {
            try { if (s.ex != null && s.ex.isPlaying()) s.ex.pause(); } catch (Throwable ignored) { }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        for (Slot s : slots) {
            try { if (s.ex != null && !s.ex.isPlaying()) s.ex.play(); } catch (Throwable ignored) { }
        }
        if (screenOffAudio) {
            screenOffAudio = false;
            AudioService.stop(this);
        }
        if (!tracking) { tracking = true; openedAt = System.currentTimeMillis(); }
        if (watchStart == 0) watchStart = System.currentTimeMillis();
        stripUi.removeCallbacks(stripTick);
        stripUi.post(stripTick);
    }

    /** M-80: ağ geri gelince pencereleri kendiliğinden toparla. */
    private void watchNetwork() {
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            netCb = new android.net.ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(android.net.Network n) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            for (Slot s : slots) if (s != null) s.networkBack();
                        }
                    });
                }
            };
            cm.registerDefaultNetworkCallback(netCb);
        } catch (Throwable ignored) { }
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (recorder.isRunning()) recorder.stop();
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            if (netCb != null) cm.unregisterNetworkCallback(netCb);
        } catch (Throwable ignored) { }
        for (Slot s : slots) if (s != null) s.release();
        super.onDestroy();
    }
}
