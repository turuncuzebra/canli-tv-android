package com.cengiz.canlitv;

import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.util.Rational;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;


import java.util.List;

// v10.75: Media3 kararsız API uyarıları dosya düzeyinde kapatıldı (lint hatası 5 → 0).
@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public class PlayerActivity extends android.app.Activity {

    private static final int ACCENT = Color.parseColor("#FF7A18");
    private static final int TEXT = Color.parseColor("#FFFFFF");
    private static final int MUTED = Color.parseColor("#B9C0CE");

    private List<Channel> list;
    /** Ust uste kac olu kanal otomatik atlandi (sonsuz dongu olmasin). */
    private int autoSkips = 0;
    /** #42: ayni kanal icin denenen yedek kaynak sayisi. */
    private int fbTried = 0;
    private int index;
    /** TextureView (PiP uyumlu) — PlayerView'ın kumandası zaten kapalıydı. */
    private VideoSurfaceView video;
    private androidx.media3.exoplayer.ExoPlayer player;
    /** Ekonomi modunda ekran kapanınca görüntüyü bırakıp sadece sese geçmek için. */
    private android.content.BroadcastReceiver screenOff;
    /** İlk READY bir kez işlensin (yeniden bağlanmada tekrar tetiklenir). */
    private boolean ready = false;
    private ProgressBar progress;
    private TextView nameView, errorView, favButton, playButton, counter, recButton, clockBar;
    private LinearLayout top, bottom;
    private HlsRecorder recorder = new HlsRecorder();
    /** HLS olmayan (MP3/AAC/TS) akışlar için kaydedici — radyo tarafıyla aynı sınıf. */
    private final StreamRecorder streamRec = new StreamRecorder();
    /** Çoklu ekrana geçerken arka plan sesini başlatma (çift ses olmasın). */
    private static boolean suppressBgAudio = false;
    /** MP-15: bu kanalda tercih edilen çözünürlük yok uyarısı bir kez gösterilsin. */
    private int warnedNoVariant = -1;
    private final Handler ui = new Handler();
    private boolean barsVisible = true;
    private long sleepUntil = 0;
    private AudioManager audio;
    private boolean tracking = false;
    /** Bu oturumda oynatıcının ağdan okuduğu bayt (gerçek ölçüm). */
    private final java.util.concurrent.atomic.AtomicLong sessionBytes =
            new java.util.concurrent.atomic.AtomicLong();
    /** Sayaçların yazılacağı kanal adresi. */
    private String usageUrl = null;
    /** M-22: her kanal isteğinde artar; eski isteğin geç gelen cevabı yok sayılır. */
    private volatile int playRequest = 0;
    private long openedAt = 0;
    private boolean limitWarned = false;
    private boolean locked = false;
    private boolean screenOffAudio = false;
    private boolean muted = false;
    /** Donma denetimi: son bilinen konum ve son yeniden başlatma zamanı. */
    private int lastPos = -1;
    private long lastPosAt = 0;
    private long lastRestart = 0;

    private TextView lockHint;
    private TextView muteBtn;
    private TextView qualityBtn;
    /** Üst bar gizlense de ekranda kalan kapatma düğmesi (v10.11). */
    private TextView closeFloat;
    /** Yayın duraklama / reklam kuşağı bilgi şeridi. */
    private TextView noticeView;
    /** v10.30: alt reklam bandı — PiP'te gizlenir (yüzen pencerede yalnız video kalsın). */
    private android.view.View adBarView;
    /** Video + reklam bandını taşıyan dikey kap (PiP'te inset boşlukları sıfırlanır). */
    private LinearLayout outer;
    /** Yüzen pencere (PiP) açık mı — sistem çubuğu boşlukları uygulanmasın. */
    private boolean pipMode = false;
    private int stallCount = 0;

    // ---------- v10.09: teşhis · "çalışmıyor" bildirimi · ilk kare ölçümü ----------
    /** "📣 Bu kanal çalışmıyor" düğmesi (yalnız gerektiğinde görünür). */
    private TextView reportBtn;
    /** Bu kanal bu oturumda bildirildi mi (aynı kanal için düğme bir kez iş yapar). */
    private boolean reported = false;
    /** Son hatanın sınıflandırılmış hali (StreamDiag). */
    private int diagKind = StreamDiag.UNKNOWN;
    /** Hatanın ham adı/mesajı — sınıflandırma ve sunucu kaydı için. */
    private String lastErrName = "", lastErrMsg = "";
    /** Gelen görüntünün yüksekliği (0 = video izi hiç gelmedi). */
    private int videoH = 0;
    /** v10.30: gelen görüntünün genişliği (PiP pencere oranı için). */
    private int videoW = 0;
    /** v10.60: widget'tan "PiP'te aç" istendi mi. */
    private boolean pipOnStart = false;
    /** v10.80: bu oturumda yüzen pencereye (PiP) girildi mi — kapatma algisi için. */
    private boolean wasInPip = false;
    /** v10.80: ekran önde mi (PiP kapatma algisinda kullanilir). */
    private boolean resumed = false;
    /** v10.60: PiP düğmeleri (önceki/sonraki/kapat) için açık oynatıcı. */
    // onDestroy içinde null yapılıyor (sızıntı yok). Lint statik alanı görüp uyarıyor;
    // bu yüzden uyarı bilerek kapatıldı.
    @android.annotation.SuppressLint("StaticFieldLeak")
    static PlayerActivity CURRENT;
    /** v10.57: yüzen pencerede turuncu düğme şeridi. */
    private android.widget.LinearLayout pipBar;
    /** v10.58: gizli düğmeleri geri getiren görünmez şerit. */
    private View pipHot;
    /** v10.58: düğme şeridi 4 saniye sonra kendiliğinden gizlenir (videoyu kapatmasın). */
    private final Runnable hidePipBar = new Runnable() {
        @Override public void run() {
            if (pipBar != null) pipBar.setVisibility(View.GONE);
        }
    };

    /** PiP düğmelerinden kanal değiştirme. */
    void pipStep(int d) { try { step(d); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); } }
    /** İlk karenin doğrulandığı an ve kontrolün kapandığı an. */
    private long frameFirstAt = 0, frameStartAt = 0;
    private boolean framesOk = false, framesChecked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_USER);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        CURRENT = this;   // v10.60: PiP düğmeleri bu oynatıcıyı bulsun

        // HATA (tur 4): ChannelRepo.all() statik listeyi döndürüyor; kullanıcı başka ülkeye
        // geçince liste boşalıyor ve arkadaki oynatıcı list.get(index) ile çöküyordu.
        list = new java.util.ArrayList<Channel>(ChannelRepo.all(this));
        index = getIntent().getIntExtra("index", Prefs.lastIndex(this));
        // v10.60: widget'tan gelen TV kanalı yüzen pencerede (PiP) açılır.
        pipOnStart = getIntent().getBooleanExtra("pip", false);
        if (index < 0 || index >= list.size()) index = 0;
        // HATA (tur 1): liste boşsa list.get(index) çöküyordu (ülke listesi inmediyse).
        if (list.isEmpty()) {
            Toast.makeText(this, I18n.t(this, "Kanal listesi boş. Ayarlar → Ülke bölümünden liste indir."),
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        sleepUntil = Prefs.sleepUntil(this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // #107: MediaPlayer yerine ExoPlayer (media3) — HLS, 302 ve hata toparlama daha güvenli.
        // 9.97: zayıf Wi-Fi — 25 sn okuma beklemesi, 6 sessiz tekrar, büyük tampon (Tune).
        androidx.media3.datasource.DefaultHttpDataSource.Factory httpFactory = Tune.http();
        // #155: tüketim artık TrafficStats yerine oynatıcının okuduğu baytlardan sayılıyor.
        CountingDataSource.Sink sink = new CountingDataSource.Sink() {
            @Override public void add(long n) { sessionBytes.addAndGet(n); }
        };
        // v10.05: cihazın donanım çözücüsü bir kanalda çökerse Media3 yazılım çözücüye
        // düşsün. Eskiden tek çözücü denendiği için tablette kanal açılırken uygulama
        // kapanabiliyordu (yerel codec hatası süreci öldürüyor).
        androidx.media3.exoplayer.DefaultRenderersFactory rf =
                new androidx.media3.exoplayer.DefaultRenderersFactory(this)
                        .setEnableDecoderFallback(true);
        player = new androidx.media3.exoplayer.ExoPlayer.Builder(this, rf)
                .setMediaSourceFactory(Tune.source(new CountingDataSource.Factory(httpFactory, sink)))
                .setLoadControl(Tune.liveVideo())
                .build();
        player.setAudioAttributes(new androidx.media3.common.AudioAttributes.Builder()
                .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC).build(), true);

        // v10.29: PlayerView (SurfaceView) PiP'te siyah kalıyordu → TextureView.
        video = new VideoSurfaceView(this);
        player.setVideoTextureView(video);
        FrameLayout.LayoutParams vlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        vlp.gravity = Gravity.CENTER;
        video.setLayoutParams(vlp);
        root.addView(video);

        progress = new ProgressBar(this);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(52), dp(52));
        plp.gravity = Gravity.CENTER;
        progress.setLayoutParams(plp);
        root.addView(progress);

        // saydam saat (barlar gizlense de kalir)
        clockBar = new TextView(this);
        clockBar.setTextColor(Color.parseColor("#CCFFFFFF"));
        clockBar.setTextSize(13);
        clockBar.setPadding(dp(8), dp(4), dp(8), dp(4));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.BOTTOM | Gravity.START;
        clp.setMargins(dp(10), 0, 0, dp(78));
        root.addView(clockBar, clp);

        // yari saydam ses dugmesi: barlar gizlense de ekranda kalir
        muteBtn = new TextView(this);
        muteBtn.setText(UmayIcons.only(this, R.drawable.ic_volume, 20, Color.WHITE));
        muteBtn.setGravity(Gravity.CENTER);
        GradientDrawable mbg = new GradientDrawable();
        mbg.setColor(Color.parseColor("#66000000"));
        mbg.setCornerRadius(dp(24));
        muteBtn.setBackground(mbg);
        FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(dp(46), dp(46));
        mlp.gravity = Gravity.BOTTOM | Gravity.END;
        mlp.setMargins(0, 0, dp(14), dp(74));
        muteBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleMute(); }
        });
        root.addView(muteBtn, mlp);

        // --- yayın durunca gösterilen bilgi şeridi (reklam kuşağı / yeniden bağlanma) ---
        noticeView = new TextView(this);
        noticeView.setTextColor(Color.WHITE);
        noticeView.setTextSize(13);
        noticeView.setGravity(Gravity.CENTER);
        noticeView.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable nbg = new GradientDrawable();
        nbg.setColor(Color.parseColor("#D9000000"));
        nbg.setCornerRadius(dp(18));
        noticeView.setBackground(nbg);
        noticeView.setVisibility(View.GONE);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        // 9.76: düğmeler büyüdü; bilgi şeridi üst barın altında kalsın (üstüne binmesin).
        nlp.setMargins(dp(12), dp(132), dp(12), 0);
        root.addView(noticeView, nlp);

        // --- ust bar: buyuk, yazili dugmeler ---
        top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(8), dp(6), dp(8), dp(4));
        top.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#E6000000"), Color.parseColor("#00000000")}));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        nameView = new TextView(this);
        nameView.setTextColor(TEXT);
        nameView.setTextSize(15);
        nameView.setTypeface(nameView.getTypeface(), android.graphics.Typeface.BOLD);
        nameView.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleRow.addView(nameView);

        TextView close = barButton("✕", "Kapat");
        close.setContentDescription(I18n.t(this, "Kapat"));
        close.setOnClickListener(new View.OnClickListener() {
            // v10.11: kapat = ana sayfaya dön. Önceden yalnız finish() vardı;
            // arka plan sesi açıksa liste ekranında ses çalmaya devam ediyordu.
            @Override public void onClick(View v) { goHome(); }
        });
        titleRow.addView(close);
        top.addView(titleRow);

        HorizontalScrollView barScroll = new HorizontalScrollView(this);
        barScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout barRow = new LinearLayout(this);
        barRow.setOrientation(LinearLayout.HORIZONTAL);
        barRow.setPadding(0, dp(4), 0, dp(2));
        barScroll.addView(barRow);
        top.addView(barScroll);

        TextView homeBtn = barButton("🏠", "Ana sayfa");
        hint(homeBtn, "Ana sayfa: kanal listesine dön");
        homeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { goHome(); }
        });
        barRow.addView(homeBtn);

        favButton = barButton("★", "Favori");
        hint(favButton, "Favorilere ekle / çıkar");
        favButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleFav(); }
        });
        barRow.addView(favButton);

        // Çoklu ekran — v10.54: eski "▦" ızgara simgesi yerine ana ekrandaki
        // telefon + 3 pencere ikonu (MultiPaneIcon) çizilip düğmeye konur.
        // v10.72: ozel cizim ikon (MultiPaneIcon) digerlerinden YUKARIDA duruyordu.
        // Artik ayni yazili dugme: ikon boyu ve hizasi tum dugmelerle ayni.
        TextView multiBtn = barButton("▦", "Çoklu");
        hint(multiBtn, "Çoklu ekran: 2-4 kanalı aynı anda izle");
        multiBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // P-01: çoklu ekran kendi sesini çalar; oynatıcı arka plan sesi açmasın.
                suppressBgAudio = true;
                Intent i = new Intent(PlayerActivity.this, MultiActivity.class);
                i.putExtra("start", index);
                startActivity(i);
            }
        });
        barRow.addView(multiBtn);

        // v10.55: 🎚 bu cihazda boş çiziliyordu; her cihazda görünen dişli ikonu.
        qualityBtn = barButton("⚙", QualityDialog.label(this));
        hint(qualityBtn, "Yayın kalitesi: 360p / 480p / 720p · veri tasarrufu");
        qualityBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { chooseQuality(); }
        });
        barRow.addView(qualityBtn);

        recButton = barButton("⏺", "Kayıt");   // alt barda kısa etiket (Rec/Aufn./Enr.…)
        hint(recButton, "Yayını telefona kaydet (Movies/TV-Kayitlari)");
        recButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleRecording(); }
        });
        barRow.addView(recButton);

        TextView audioBtn = barButton("🎧", "Sadece ses");
        hint(audioBtn, "Arka planda ses: ekran kapalıyken dinle");
        audioBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listenInBackground(); }
        });
        barRow.addView(audioBtn);

        TextView pipBtn = barButton("⧉", "PiP");
        hint(pipBtn, "Küçük pencere: başka uygulamanın üstünde izle");
        pipBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!enterPip()) Toast.makeText(PlayerActivity.this,
                        "Küçük pencere için önce kanal açılmalı", Toast.LENGTH_SHORT).show();
            }
        });
        barRow.addView(pipBtn);

        TextView lockBtn = barButton("🔒", "Kilit");
        hint(lockBtn, "Dokunma kilidi: yanlış dokunuşları engeller");
        lockBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setLocked(!locked); }
        });
        barRow.addView(lockBtn);

        FrameLayout.LayoutParams toplp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        toplp.gravity = Gravity.TOP;
        root.addView(top, toplp);

        // --- alt bar ---
        bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(dp(8), dp(6), dp(8), dp(10));
        bottom.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{Color.parseColor("#CC000000"), Color.parseColor("#00000000")}));

        TextView prev = smallButton("⏮");
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { step(-1); }
        });
        bottom.addView(prev);

        playButton = smallButton("⏸");
        playButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (player.isPlaying()) { player.pause(); playButton.setText(UmayIcons.only(PlayerActivity.this, R.drawable.ic_play, 20, Color.WHITE)); }
                else { player.play(); playButton.setText(UmayIcons.only(PlayerActivity.this, R.drawable.ic_pause, 20, Color.WHITE)); }
            }
        });
        bottom.addView(playButton);

        TextView next = smallButton("⏭");
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { step(1); }
        });
        bottom.addView(next);

        SeekBar vol = new SeekBar(this);
        vol.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        vol.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser) audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        LinearLayout.LayoutParams volp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        volp.setMargins(dp(6), 0, dp(6), 0);
        bottom.addView(vol, volp);

        TextView timerBtn = smallButton("⏰");
        timerBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sleepDialog(); }
        });
        bottom.addView(timerBtn);

        counter = new TextView(this);
        counter.setTextColor(MUTED);
        counter.setTextSize(11);
        counter.setPadding(dp(6), 0, 0, 0);
        bottom.addView(counter);

        FrameLayout.LayoutParams bolp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bolp.gravity = Gravity.BOTTOM;
        root.addView(bottom, bolp);

        errorView = new TextView(this);
        errorView.setTextColor(TEXT);
        errorView.setTextSize(14);
        errorView.setGravity(Gravity.CENTER);
        errorView.setPadding(dp(24), dp(24), dp(24), dp(24));
        errorView.setVisibility(View.GONE);
        errorView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { play(); }
        });
        root.addView(errorView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // v10.09: hata ekranının ÜSTÜNDE duran bildirim düğmesi. Yalnız kanal kaynaklı
        // hatalarda görünür (internet/DNS kanalın suçu değil) ve aynı kanal için bir kez iş yapar.
        reportBtn = new TextView(this);
        reportBtn.setText(I18n.t(this, "Bu kanal çalışmıyor · bildir"));
        reportBtn.setTextColor(Color.parseColor("#111111"));
        reportBtn.setTextSize(13);
        reportBtn.setGravity(Gravity.CENTER);
        reportBtn.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable rbg = new GradientDrawable();
        rbg.setColor(ACCENT);
        rbg.setCornerRadius(dp(22));
        reportBtn.setBackground(rbg);
        reportBtn.setVisibility(View.GONE);
        reportBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { reportNow(); }
        });
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        rlp.setMargins(dp(16), 0, dp(16), dp(120));
        root.addView(reportBtn, rlp);

        // v10.11: ✕ yalnız üst barda duruyordu. Yatayda 4 sn sonra (veya ekrana
        // dokununca) üst bar gizlenince kapatma düğmesi de kayboluyor, kullanıcı
        // önce ekrana dokunmak zorunda kalıyordu. Artık sağ üstte ayrı, hep görünen
        // küçük bir ✕ var; üst bar açıkken bu düğme gizlenir (çift ✕ olmasın).
        closeFloat = new TextView(this);
        closeFloat.setText(UmayIcons.only(this, R.drawable.ic_close, 18, TEXT));
        closeFloat.setTextColor(TEXT);
        closeFloat.setGravity(Gravity.CENTER);
        closeFloat.setContentDescription(I18n.t(this, "Kapat"));
        GradientDrawable cbg = new GradientDrawable();
        cbg.setColor(Color.parseColor("#99000000"));
        cbg.setCornerRadius(dp(22));
        closeFloat.setBackground(cbg);
        closeFloat.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { goHome(); }
        });
        closeFloat.setVisibility(View.GONE);
        FrameLayout.LayoutParams cfp = new FrameLayout.LayoutParams(dp(44), dp(44));
        cfp.gravity = Gravity.TOP | Gravity.END;
        cfp.setMargins(0, dp(8), dp(10), 0);
        root.addView(closeFloat, cfp);

        video.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (locked) {
                    Toast.makeText(PlayerActivity.this,
                            "Dokunma kilidi açık · açmak için ekrana uzun bas", Toast.LENGTH_SHORT).show();
                    return;
                }
                toggleBars();
            }
        });
        video.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (locked) setLocked(false);
                return true;
            }
        });

        lockHint = new TextView(this);
        lockHint.setText(I18n.t(this, "🔒 dokunma kilidi · açmak için uzun bas"));
        lockHint.setTextColor(Color.parseColor("#CCFFFFFF"));
        lockHint.setTextSize(11);
        lockHint.setPadding(dp(10), dp(4), dp(10), dp(4));
        FrameLayout.LayoutParams lhlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lhlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lhlp.setMargins(0, 0, 0, dp(16));
        lockHint.setVisibility(View.GONE);
        root.addView(lockHint, lhlp);

        // --- alt bar: once reklamsiz serit, sonra banner ---
        // ONEMLI: bunlar video katmaninin (FrameLayout root) ICINE eklenmez; ayri bir
        // dikey kapta videonun ALTINDA durur ve sistem gezinme cubugunun ustunde kalir.
        outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(Color.BLACK);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(root);
        // Reklam kuralı (v9.25): kanal başına "20 dk reklamsız" şeridi kaldırıldı.
        // Gerçek davranış (v10.73): geçiş reklamı yalnızca her 3. kanal değişiminde
        // (AdManager.ZAPS_BEFORE_INTERSTITIAL); zamanlayıcı reklam yok. Banner 5 dk
        // görünür, 5 dk gizli (startPlayerAdCycle / PLAYER_AD_ON_MS, OFF_MS).
        // v10.00: turuncu "reklamsız" şeridi banner'ın ÜSTÜNDE ayrı durur; böylece şerit
        // reklam yerine geçmez ve izlerken alttaki banner hep görünür kalır.
        android.view.View adBar = AdManager.bannerWithStrip(this);
        if (adBar != null) {
            adBarView = adBar;
            outer.addView(adBar);
            startPlayerAdCycle(adBar);   // v10.16: 5 dk gorunur / 5 dk gizli
        }
        // v10.11: hata ekranı (errorView) tam ekranı kapladığı için üst/alt barın
        // üzerinde kalıyor ve ✕ / 🏠 düğmelerinin dokunuşunu yutuyordu (düğmeler
        // görünüyor ama basınca kanal yeniden deneniyordu). Barları öne al.
        top.bringToFront();
        bottom.bringToFront();
        muteBtn.bringToFront();
        closeFloat.bringToFront();
        outer.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(View v,
                                                                              android.view.WindowInsets insets) {
                // P0-6: üst (çentik/status bar) + alt (gezinme çubuğu) inset
                // v10.30: PiP penceresinde bu boşluklar (ör. 152+153 px) küçük pencereyi
                // yiyip videoyu ince bir şeride sıkıştırıyordu → PiP'te sıfırlanır.
                if (pipMode) {
                    v.setPadding(0, 0, 0, 0);
                    return insets;
                }
                int t = insets.getSystemWindowInsetTop();
                int b = insets.getSystemWindowInsetBottom();
                if (t > 0 || b > 0) v.setPadding(0, t, 0, b);
                return insets;
            }
        });
        setContentView(outer);
        buildPipBar();   // v10.57: turuncu PiP düğmeleri (hep gizli, yalnız PiP'te görünür)
        registerBackHandler();
        watchNetwork();

        // Ekonomi modu: ekran kapanınca video indirmeyi durdur, sadece sesi sürdür.
        screenOff = new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, android.content.Intent i) {
                try {
                    if (!Prefs.economy(PlayerActivity.this)) return;
                    if (!player.isPlaying()) return;
                    if (index < 0 || index >= list.size()) return;
                    Channel ch = list.get(index);
                    String q = Prefs.quality(PlayerActivity.this, ch.url);
                    AudioService.start(PlayerActivity.this, q != null ? q : ch.url, ch.name);
                    screenOffAudio = true;
                    player.pause();
                } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            }
        };
        try {
            registerReceiver(screenOff,
                    new android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF));
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }

        player.addListener(new androidx.media3.common.Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == androidx.media3.common.Player.STATE_READY) onReady();
            }

            @Override public void onPlayerError(androidx.media3.common.PlaybackException e) {
                // Hata günlüğü: teknik kod, kullanıcının gördüğü mesajdan bağımsız.
                lastErrName = e == null ? "" : safe(e.getErrorCodeName());
                lastErrMsg = e == null ? "" : safe(e.getMessage());
                lastError = e == null ? "?" : (lastErrName + " · " + lastErrMsg);
                CrashLog.event(PlayerActivity.this, "tv", "oynatıcı hatası: " + lastError);
                // K-07: hatayı sınıflandır — canlı kenar, geçici ağ hatası ve kalıcı hata
                // aynı muameleyi görmemeli (eskiden hepsi kanalı ölü sayabiliyordu).
                int code = e == null ? 0 : e.errorCode;
                if (code == androidx.media3.common.PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    resyncLive();
                } else if (isNetworkError(code)) {
                    retryNetwork();
                } else {
                    onPError();
                }
            }

            @Override public void onVideoSizeChanged(androidx.media3.common.VideoSize size) {
                // Etiket yalnız tercihi gösteriyordu ("360p"); tek varyantlı kanalda yayın
                // 1080p geliyor ve etiket yalan söylüyordu. Gerçek çözünürlüğü yaz.
                if (size != null && size.height > 0) {
                    videoH = size.height;          // v10.09: kare ölçümü için gerçek video izi
                    videoW = size.width;           // v10.30: PiP pencere oranı
                    // v10.29: TextureView'ı gerçek orana göre ölçekle (PiP düzeltmesi).
                    try { video.setVideoSize(size.width, size.height); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
                    showRealQuality(size.height);
                    noteVariantGap(size.height);
                }
            }
        });

        show();

        ui.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            maybeEnterPipFromWidget();
            checkPipClosed();
            String saat = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                    .format(new java.util.Date());
            String s = saat;
            if (sleepUntil > 0) {
                long kalan = sleepUntil - System.currentTimeMillis();
                if (kalan <= 0) {
                    sleepUntil = 0;
                    Prefs.setSleepUntil(PlayerActivity.this, 0);
                    Toast.makeText(PlayerActivity.this, I18n.t(PlayerActivity.this, "Uyku zamanlayıcısı: kapatılıyor"), Toast.LENGTH_SHORT).show();
                    AudioService.stop(PlayerActivity.this);
                    finish();
                    return;
                }
                long s2 = kalan / 1000;
                s = saat + "   ⏰ " + String.format(java.util.Locale.getDefault(), "%d:%02d", s2 / 60, s2 % 60);
            }
            // v10.52: oynatıcıda da TV + radyo ayrımı ve kota yüzdesi.
            long usedNow = Prefs.todayBytes(PlayerActivity.this) + sessionBytes.get();
            int limNow = Prefs.limitMb(PlayerActivity.this);
            String dataLine = "\nTV " + Net.mb(Prefs.todayTvBytes(PlayerActivity.this) + sessionBytes.get())
                    .replace(" MB", "")
                    + "   Radyo " + Net.mb(Prefs.todayRadioBytes(PlayerActivity.this)).replace(" MB", "")
                    + " = " + Net.mb(usedNow).replace(" MB", "");
            if (limNow > 0) {
                int pctNow = (int) Math.min(999, Math.round(usedNow * 100.0 / (limNow * 1048576L)));
                dataLine += "/" + limNow + " MB · %" + pctNow + " ";
                // v10.71: renkli blok grafigi (yesil → sari → turuncu → kirmizi).
                // Duz blok karakterleri bu cihazda tek cizgi gibi cikiyordu.
                int filledNow = Math.max(usedNow > 0 ? 1 : 0,
                        Math.min(4, Math.round(pctNow / 100f * 4)));
                String dolu = pctNow < 60 ? "\uD83D\uDFE9"
                        : pctNow < 85 ? "\uD83D\uDFE8"
                        : pctNow < 100 ? "\uD83D\uDFE7"
                        : "\uD83D\uDFE5";
                // v10.71b: 4 blok — 5 blok sagdaki hoparlor simgesine değiyordu.
                for (int i = 0; i < 4; i++) dataLine += (i < filledNow ? dolu : "\u2B1C");
            }
            clockBar.setText(s + dataLine);
            if (sessionBytes.get() > 2097152L) flushUsage();
            checkLimit();
            if (AdManager.isShowingFullScreen()) {
                if (!adPaused) {
                    adPaused = true;
                    adPausedAt = System.currentTimeMillis();
                    try { player.pause(); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
                    ui.removeCallbacks(watchdog);
                } else if (System.currentTimeMillis() - adPausedAt > 180000L) {
                    // v10.11: reklam bayrağı takılı kaldıysa (reklam kapandı ama durum
                    // sıfırlanmadıysa) oynatıcı sonsuza kadar duraklatılmış kalıyordu.
                    adPaused = false;
                    CrashLog.event(PlayerActivity.this, "tv", "reklam durumu 180 sn takılı kaldı · devam");
                    play();
                }
            } else if (adPaused) {
                // Reklam kapandı: kaldığı yerden devam etmek yerine canlıya yeniden bağlan.
                adPaused = false;
                sameRetries = 0;
                stallCount = 0;
                showNotice(Lang.t(PlayerActivity.this, "tv_ad_done"));
                ui.postDelayed(new Runnable() {
                    @Override public void run() { hideNotice(); }
                }, 3000);
                play();
            }
            checkStall();
            checkFirstFrameDeadline();
            checkFrames();
            // K-02: izlerken zamanlanmış tam ekran reklam kaldırıldı.
            // Reklam yalnız kanal değişiminde (3. zap / 180 sn) çıkar.
            ui.postDelayed(this, 1000);
        }
    };

    /**
     * Donan yayını kurtar: konum 15 saniye ilerlemezse oynatıcıyı taze playlist ile
     * yeniden başlatır (canlı kenara döner). TV8'in uzun reklam kuşağında da kendini toparlar.
     */
    /** ExoPlayer hazır: kullanıcıya göster, sayaçları sıfırla. */
    private void onReady() {
        if (ready) return;
        ready = true;
        everPlayed = true;   // M-99: ilk kare geldi, bu kanal ölü sayılmayacak
        netTries = 0;
        ui.removeCallbacks(slowHint);
        // K-09: açılış süresi ölçülür — hangi kanal yavaş, veriyle görünsün.
        long openMs = tryStartedAt > 0 ? System.currentTimeMillis() - tryStartedAt : 0;
        CrashLog.event(this, "tv", "hazır (" + openMs + " ms): " + list.get(index).name);
        progress.setVisibility(View.GONE);
        hideError();
        player.setVolume(muted ? 0f : 1f);
        player.play();
        playButton.setText(UmayIcons.only(this, R.drawable.ic_pause, 20, Color.WHITE));
        Prefs.clearFails(this, list.get(index).url);
        autoSkips = 0;
        fbTried = 0;
        if (sameRetries > 0) showNotice("Bağlantı iyi · yayın açıldı");
        sameRetries = 0;
        netReconnects = 0;
        stallCount = 0;
        ui.postDelayed(new Runnable() {
            @Override public void run() { hideNotice(); }
        }, 4000);
        if (!tracking) { tracking = true; openedAt = System.currentTimeMillis(); }
        ui.removeCallbacks(watchdog);
    }

    /** Son oynatıcı hatası (hata günlüğüne yazılır). */
    private String lastError = "";

    /** Hata adres çözümleme (DNS) kaynaklı mı? O zaman kanal değil bağlantı sorunludur. */
    private boolean isDnsError() {
        String e = lastError == null ? "" : lastError.toLowerCase(java.util.Locale.ROOT);
        return e.contains("unable to resolve host") || e.contains("unknownhost")
                || e.contains("no address associated") || e.contains("nodename nor servname")
                || e.contains("name or service not known");
    }

    /** Aynı yayına kaç kez yeniden bağlanıldı (zayıf internet). */
    private int sameRetries = 0;
    /** K-07: geçici ağ hatasında kaç kez yeniden denendi (2-4-8 sn, en çok 3). */
    private int netTries = 0;
    /** Ağ olayı yüzünden kaç kez yeniden bağlanıldı (oynak bağlantı koruması). */
    private int netReconnects = 0;
    /** Yayın hiç hazır oldu mu (ölü kanal zaman aşımı). */
    private boolean everPlayed = false;
    /** Bu kanal için ilk oynatma denemesinin başladığı an. */
    private long tryStartedAt = 0;
    private android.net.ConnectivityManager.NetworkCallback netCb;

    /** M-80: internet geri geldiğinde yayını kendiliğinden yeniden başlat. */
    private void watchNetwork() {
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            netCb = new android.net.ConnectivityManager.NetworkCallback() {
                @Override public void onLost(android.net.Network n) {
                    CrashLog.event(PlayerActivity.this, "net", "bağlantı koptu");
                }
                @Override public void onAvailable(android.net.Network n) {
                    CrashLog.event(PlayerActivity.this, "net", "bağlantı geri geldi");
                    ui.post(new Runnable() {
                        @Override public void run() {
                            try {
                                if (player == null || adPaused) return;
                                boolean ok = player.getPlaybackState()
                                        == androidx.media3.common.Player.STATE_READY
                                        && player.isPlaying();
                                if (ok) return;
                                // M-99: ağ her duyurulduğunda retry sayacı sıfırlanıyordu;
                                // oynak bağlantıda "yeniden bağlanıyorum" sonsuza dönüyordu.
                                if (++netReconnects > 3) {
                                    // Ağ yokken "ölü" demek yanlış: internet gelince
                                    // kanal yine açılabilir (markDead zaten offline'da
                                    // ölü işaretlemiyor).
                                    if (Net.online(PlayerActivity.this)) {
                                        markDead("Bağlantı kurulamadı");
                                    } else {
                                        showError(StreamDiag.OFFLINE, "offline",
                                                I18n.t(PlayerActivity.this,
                                                        "İnternet bağlantısı kurulamadı."));
                                    }
                                    return;
                                }
                                errorView.setVisibility(View.GONE);
                                progress.setVisibility(View.VISIBLE);
                                showNotice("İnternet geri geldi · yeniden bağlanıyorum");
                                final String cur = list.get(index).url;
                                ready = false;   // onReady() tekrar çalışsın (spinner/uyarı temizlenir)
                                player.stop();
                                player.clearMediaItems();
                                player.setMediaItem(androidx.media3.common.MediaItem.fromUri(cur));
                                player.prepare();
                                player.play();
                                ui.postDelayed(watchdog, 15000);
                            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
                        }
                    });
                }
            };
            cm.registerDefaultNetworkCallback(netCb);
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }
    // Reklam açıkken yayın duraklatılır; kapanınca canlı kenara yeniden bağlanılır.
    private boolean adPaused = false;

    /** Ağ kaynaklı geçici hata mı? (K-07) */
    private boolean isNetworkError(int code) {
        return code == androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                || code == androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                || code == androidx.media3.common.PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                || code == androidx.media3.common.PlaybackException.ERROR_CODE_TIMEOUT;
    }

    /** Canlı pencerenin gerisinde kaldık: kanalı öldürmeden canlı kenara atla. */
    private void resyncLive() {
        try {
            showNotice(Lang.t(this, "tv_live_resync"));
            CrashLog.event(this, "tv", "canlı pencere gerisinde · yeniden hizalanıyor");
            ready = false;
            player.seekToDefaultPosition();
            player.prepare();
            player.play();
        } catch (Throwable t) {
            onPError();
        }
    }

    /** Geçici ağ hatası: 2-4-8 sn bekleyip aynı adresi yeniden dene (en çok 3). */
    private void retryNetwork() {
        if (netTries >= 3) { onPError(); return; }
        netTries++;
        final long delay = 2000L << (netTries - 1);   // 2, 4, 8 sn
        final String cur = list.get(index).url;
        showNotice(String.format(java.util.Locale.getDefault(),
                Lang.t(this, "tv_net_retry"), delay / 1000, netTries));
        progress.setVisibility(View.VISIBLE);
        ready = false;
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    if (isFinishing()) return;
                    player.stop();
                    player.clearMediaItems();
                    player.setMediaItem(androidx.media3.common.MediaItem.fromUri(cur));
                    player.prepare();
                    player.play();
                    ui.postDelayed(watchdog, 15000);
                } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            }
        }, delay);
    }

    /** Yedek kaynak varsa ona geç (K-09: 20 sn'de bir deneme). */
    private boolean tryNextFallback() {
        try {
            String cur = list.get(index).url;
            String[] alts = ChannelRepo.fallbacks(cur);
            if (alts == null || fbTried >= alts.length) return false;
            String alt = alts[fbTried++];
            CrashLog.event(this, "tv", "yavaş açılış · yedek kaynağa geçiliyor: " + alt);
            showNotice(Lang.t(this, "tv_backup"));
            ready = false;
            player.stop();
            player.clearMediaItems();
            player.setMediaItem(androidx.media3.common.MediaItem.fromUri(alt));
            player.prepare();
            player.play();
            ui.postDelayed(watchdog, 15000);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** K-09: 8 sn'de "yavaş açılıyor" ipucu, 20 sn'de yedek kaynak. */
    private long slowHintAt = 0;
    private final Runnable slowHint = new Runnable() {
        @Override public void run() {
            if (ready || isFinishing() || !Net.online(PlayerActivity.this)) return;
            long waited = System.currentTimeMillis() - slowHintAt;
            if (waited < 12000) {
                showNotice(Lang.t(PlayerActivity.this, "tv_slow"));
                ui.postDelayed(this, 4000);
                return;
            }
            if (!tryNextFallback()) {
                showNotice(Lang.t(PlayerActivity.this, "tv_slow"));
            }
        }
    };

    /** ExoPlayer kalıcı hatası: yedek kaynak → sonraki kanal. */
    private void onPError() {
        progress.setVisibility(View.GONE);
        final String cur = list.get(index).url;
        String[] alts = ChannelRepo.fallbacks(cur);
        if (alts != null && fbTried < alts.length) {
            String alt = alts[fbTried++];
            Toast.makeText(this, I18n.t(this, "Yedek kaynak deneniyor…"), Toast.LENGTH_SHORT).show();
            errorView.setVisibility(View.GONE);
            try {
                player.stop();
                player.clearMediaItems();
                player.setMediaItem(androidx.media3.common.MediaItem.fromUri(alt));
                player.prepare();
                player.play();
                return;
            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        }
        // İnternet/DNS sorunu kanalın suçu değil: ölü işaretleme, kullanıcıya doğru mesajı ver.
        if (!Net.online(this) || isDnsError()) {
            showError(isDnsError() ? StreamDiag.DNS : StreamDiag.OFFLINE,
                    isDnsError() ? "dns" : "offline", Lang.t(this, "tv_net_fail"));
            return;
        }
        Prefs.addFail(this, cur);
        showError(diag(), lastError, errorText(Lang.t(this, "tv_channel_fail")));
        autoNext();
    }

    /**
     * M-99: kanalı ölü say — hata işaretle, hata ekranını göster, gerekiyorsa sonrakine geç.
     * Tek yerden yapılıyor ki dört ayrı "yeniden bağlanıyorum" yolu farklı davranmasın.
     */
    private void markDead(String neden) {
        String nm = "?", u = "";
        try { nm = list.get(index).name; u = list.get(index).url; } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        // Hata günlüğü: kanal neden ve ne kadar sürede ölü sayıldı.
        CrashLog.event(this, "tv", "ölü: " + nm + " · " + neden
                + (lastError.length() > 0 ? " · son hata=" + lastError : "")
                + " · " + u);
        // Bağlantı yokken "kanal ölü" demek yanlış: kullanıcı internetini düzeltince kanal açılır.
        if (!Net.online(this) || isDnsError()) {
            try {
                progress.setVisibility(View.GONE);
                showError(isDnsError() ? StreamDiag.DNS : StreamDiag.OFFLINE,
                        isDnsError() ? "dns" : "offline",
                        I18n.t(this, "İnternet bağlantısı kurulamadı.") + "\n\n" + neden
                                + I18n.t(this, " · Wi-Fi / mobil veriyi kontrol edip dokun → tekrar dene"));
            } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            return;
        }
        try { Prefs.addFail(this, list.get(index).url); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        try {
            progress.setVisibility(View.GONE);
            showError(diag(), neden + (lastError.length() > 0 ? " · " + lastError : ""),
                    errorText(I18n.t(this, "Bu kanal şu an açılamadı.") + "\n\n" + neden
                            + I18n.t(this, " · Dokun → tekrar dene\nveya ⏭ ile sonraki kanal")));
        } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        autoNext();
    }

    /**
     * M-99: 45 sn içinde hiç hazır olmadıysa kanalı ölü say. Sunucusu tamamen erişilemez
     * kanallar onPlayerError üretmediği için eskiden sonsuz "yeniden bağlanıyorum"
     * çemberinde kalıyor, hiç başarısız işaretlenmiyor ve "ölü kanalları onar" hiç
     * devreye giremiyordu.
     */
    private boolean giveUpIfDead() {
        if (everPlayed || tryStartedAt <= 0) return false;
        if (System.currentTimeMillis() - tryStartedAt < 45000) return false;
        markDead("Zaman aşımı");
        return true;
    }

    /**
     * v10.11: SON TARİHLİ İLK KARE — kanal 60 sn içinde hiç hazır olmadıysa siyah ekranda
     * "açılıyor…" yazısıyla sonsuza kadar beklemek yerine hata ekranı + bildirim düğmesi
     * gösterilir. (Emülatörde 4 dakika boyunca siyah ekran + "Stream is opening slowly"
     * kaldığı, hata ekranının hiç gelmediği görüldü.)
     * giveUpIfDead'ten bağımsız: o yalnız watchdog/checkStall yolundan çağrılıyor.
     */
    private boolean deadTimerFired = false;
    /** Reklam nedeniyle duraklatmanın başladığı an (takılı bayrak koruması). */
    private long adPausedAt = 0;

    private void checkFirstFrameDeadline() {
        try {
            if (deadTimerFired || ready || tryStartedAt <= 0 || isFinishing()) return;
            // Gerçekten tam ekran reklam varsa bekle; ama bayrak takılı kaldıysa bekleme.
            if (AdManager.isShowingFullScreen()
                    && System.currentTimeMillis() - adPausedAt < 180000L) return;
            if (System.currentTimeMillis() - tryStartedAt < 60000) return;
            deadTimerFired = true;
            CrashLog.event(this, "tv", "60 sn içinde ilk kare gelmedi · "
                    + list.get(index).name);
            markDead("İlk kare 60 sn içinde gelmedi");
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private void checkStall() {
        try {
            // Erken dönüşlerden (oynatıcı IDLE/BUFFERING) önce bakılmalı.
            if (giveUpIfDead()) return;
            // Reklam açıkken yayın duraklatıldığı için donma saymayalım.
            if (AdManager.isShowingFullScreen() || adPaused) return;
            // M-23: eskiden "isPlaying() false" ise hiç bakmıyordu; tamponlama sırasında
            // tam da donma anını kaçırıyordu. Artık BUFFERING de izleniyor.
            int state = player.getPlaybackState();
            boolean buffering = state == androidx.media3.common.Player.STATE_BUFFERING;
            if (!player.isPlaying() && !buffering) return;
            long now = System.currentTimeMillis();
            int pos = (int) player.getCurrentPosition();
            if (pos != lastPos) {
                lastPos = pos;
                lastPosAt = now;
                if (stallCount > 0) { stallCount = 0; hideNotice(); }
                return;
            }
            if (now - lastPosAt < 12000 || now - lastRestart < 9000) return;
            lastRestart = now;
            lastPosAt = now;
            stallCount++;
            if (stallCount <= 2) {
                showNotice(String.format(java.util.Locale.getDefault(),
                        Lang.t(this, "tv_stall"), stallCount));
            } else {
                // Star TV / TV8 gibi kanallarda "dijital reklam kuşağı" karesi yayıncıdan gelir;
                // uygulama atlayamaz, ama boş siyah ekran yerine durumu söyleyip bekler.
                showNotice(Lang.t(this, "tv_ad_break"));
            }
            play();
        } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private void showNotice(String text) {
        try {
            noticeView.setText(text);
            noticeView.setVisibility(View.VISIBLE);
        } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private void hideNotice() {
        try { noticeView.setVisibility(View.GONE); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /** Limit dolduysa sorar: devam edilsin mi? */
    private void checkLimit() {
        final int lim = Prefs.limitMb(this);
        if (lim <= 0 || limitWarned) return;
        long used = Prefs.todayBytes(this) + sessionBytes.get();
        if (used < lim * 1048576L) return;
        limitWarned = true;
        new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Günlük veri limiti doldu"))
                .setMessage(I18n.t(this, "Limit: ") + lim + " MB\n"
                        + I18n.t(this, "Kullanılan: ") + Net.mb(used)
                        + "\n\n" + I18n.t(this, "Devam edilsin mi?"))
                .setCancelable(false)
                .setPositiveButton(I18n.t(this, "Devam et"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { }
                })
                .setNegativeButton(I18n.t(this, "Durdur"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Toast.makeText(PlayerActivity.this, I18n.t(PlayerActivity.this, "Limit doldu, yayın durduruldu"),
                                Toast.LENGTH_LONG).show();
                        finishUsage();
                        finish();
                    }
                })
                .show();
    }

    // ---------- uyku zamanlayicisi ----------
    private void sleepDialog() {
        final String[] items = {I18n.t(this, "15 dakika"), I18n.t(this, "30 dakika"),
                I18n.t(this, "45 dakika"), I18n.t(this, "60 dakika"), I18n.t(this, "90 dakika"),
                I18n.t(this, "120 dakika"), I18n.t(this, "Saat gir (örn 23:30)"),
                I18n.t(this, "Zamanlayıcıyı iptal et")};
        new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Ne zaman kapansın?"))
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == items.length - 1) {
                            sleepUntil = 0;
                            Prefs.setSleepUntil(PlayerActivity.this, 0);
                            Toast.makeText(PlayerActivity.this, I18n.t(PlayerActivity.this, "Zamanlayıcı iptal edildi"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (which == 6) { askClockTime(); return; }
                        int[] mins = {15, 30, 45, 60, 90, 120};
                        sleepUntil = System.currentTimeMillis() + mins[which] * 60000L;
                        Prefs.setSleepUntil(PlayerActivity.this, sleepUntil);
                        Toast.makeText(PlayerActivity.this, mins[which]
                                        + I18n.t(PlayerActivity.this, " dakika sonra kapanacak"),
                                Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void askClockTime() {
        final EditText et = new EditText(this);
        et.setHint("23:30");
        et.setInputType(InputType.TYPE_CLASS_DATETIME);
        new AlertDialog.Builder(this).setTitle(I18n.t(this, "Kapanış saati")).setView(et)
                .setPositiveButton("Tamam", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        try {
                            String[] p = et.getText().toString().trim().split(":");
                            int h = Integer.parseInt(p[0].trim());
                            int mi = Integer.parseInt(p[1].trim());
                            java.util.Calendar c = java.util.Calendar.getInstance();
                            c.set(java.util.Calendar.HOUR_OF_DAY, h);
                            c.set(java.util.Calendar.MINUTE, mi);
                            c.set(java.util.Calendar.SECOND, 0);
                            if (c.getTimeInMillis() <= System.currentTimeMillis())
                                c.add(java.util.Calendar.DAY_OF_MONTH, 1);
                            sleepUntil = c.getTimeInMillis();
                            Prefs.setSleepUntil(PlayerActivity.this, sleepUntil);
                            Toast.makeText(PlayerActivity.this, String.format(java.util.Locale.ROOT,
                                    I18n.t(PlayerActivity.this, "Saat %s'de kapanacak"),
                                    String.format(java.util.Locale.ROOT, "%02d:%02d", h, mi)), Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            Toast.makeText(PlayerActivity.this, I18n.t(PlayerActivity.this, "Saat formatı: 23:30"), Toast.LENGTH_SHORT).show();
                        }
                    }
                }).setNegativeButton(I18n.t(this, "Vazgeç"), null).show();
    }

    // ---------- kalite ----------
    /** Kalite düğmesinde yayının gerçek yüksekliğini göster (tercih değil). */
    private void showRealQuality(int height) {
        if (qualityBtn == null || height <= 0) return;
        qualityBtn.setText(UmayIcons.stacked(this, R.drawable.ic_quality, height + "p", TEXT, 22));
    }

    /**
     * MP-15: kullanıcı 360p seçti ama kanalda 360p varyantı yoksa oynatıcı hiç görüntü
     * seçemiyor / "yayın bulunamadı" görünüyordu. Gerçek yükseklik tercihin üstündeyse
     * kalite kısıtını kaldır, tek satır açıkla ve bir daha tekrarlama.
     */
    private void noteVariantGap(int h) {
        int pref = Prefs.maxHeight(this);
        if (pref <= 0 || h <= pref || index == warnedNoVariant || isFinishing()) return;
        warnedNoVariant = index;
        try {
            androidx.media3.common.TrackSelectionParameters.Builder b =
                    player.getTrackSelectionParameters().buildUpon();
            b.clearOverridesOfType(androidx.media3.common.C.TRACK_TYPE_VIDEO);
            player.setTrackSelectionParameters(b.build());
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        Toast.makeText(this, String.format(java.util.Locale.ROOT,
                I18n.t(this, "Bu kanalda %dp yok · en düşük %dp oynatılıyor (veri artabilir)"),
                pref, h), Toast.LENGTH_LONG).show();
        CrashLog.event(this, "tv", "varyant yok: tercih " + pref + "p, gelen " + h + "p");
    }

    private void chooseQuality() {
        QualityDialog.show(this, new Runnable() {
            @Override public void run() {
                updateQualityLabel();
                play();
            }
        });
    }

    // ---------- kayit ----------
    /**
     * v10.72: Kaydı DURDURMAK ana iş parçacığını kilitliyordu (ekran donuyordu).
     * Dosya kapatma + muxer işi ayrı iş parçacığına taşındı; ekran donmuyor.
     */
    private void stopRecordingAsync() {
        recButton.setTextColor(TEXT);
        Toast.makeText(this, I18n.t(this, "Kayıt durduruluyor..."), Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override public void run() {
                try { if (streamRec.isRunning()) streamRec.stop(); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
                try { if (recorder.isRunning()) recorder.stop(); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            }
        }, "kayit-durdur").start();
    }

    private void toggleRecording() {
        if (streamRec.isRunning() || recorder.isRunning()) {
            stopRecordingAsync();
            return;
        }
        Channel c = list.get(index);
        // Kullanıcı isteği: her kanal kaydedilebilsin (kayıt sesiyle birlikte).
        // .m3u8 → segment segment HlsRecorder; düz akış (MP3/AAC/TS) → StreamRecorder.
        if (c.url != null && !c.url.contains(".m3u8")) {
            streamRec.start(this, c.url, c.name, false, new StreamRecorder.Listener() {
                @Override public void onInfo(String msg) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() { recButton.setTextColor(Color.parseColor("#FF5252")); }
                    });
                }
                @Override public void onError(final String msg) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            recButton.setTextColor(TEXT);
                            Toast.makeText(PlayerActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    });
                }
                @Override public void onStopped(final String path, final long bytes) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            recButton.setTextColor(TEXT);
                            Toast.makeText(PlayerActivity.this, String.format(java.util.Locale.ROOT,
                                    I18n.t(PlayerActivity.this, "Kayıt bitti: %d MB\nGaleri → Movies/TV-Kayitlari"),
                                    bytes / 1048576), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
            Toast.makeText(this, I18n.t(this, "Kayıt başladı → Movies/TV-Kayitlari"), Toast.LENGTH_SHORT).show();
            return;
        }
        recorder.start(this, c.url, c.name, new HlsRecorder.Listener() {
            @Override public void onInfo(final String msg) {
                runOnUiThread(new Runnable() {
                    @Override public void run() { recButton.setTextColor(Color.parseColor("#FF5252")); }
                });
            }
            @Override public void onError(final String msg) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        recButton.setTextColor(TEXT);
                        Toast.makeText(PlayerActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
            @Override public void onStopped(final String path, final long bytes, final boolean sesli) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        recButton.setTextColor(TEXT);
                        Toast.makeText(PlayerActivity.this, String.format(java.util.Locale.ROOT,
                                I18n.t(PlayerActivity.this, "Kayıt bitti: %d MB%s\nGaleri → Movies/TV-Kayitlari"),
                                bytes / 1048576,
                                sesli ? I18n.t(PlayerActivity.this, " (ses dahil)") : ""), Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
        // Renk yalnız gerçekten başladığında (onInfo) kırmızıya döner; eskiden istek
        // yutulsa bile düğme kırmızı kalıyordu.
        Toast.makeText(this, I18n.t(this, "Kayıt başladı → Movies/TV-Kayitlari"), Toast.LENGTH_SHORT).show();
    }

    // ---------- arka plan ses ----------
    private void listenInBackground() {
        Channel c = list.get(index);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 11);
        }
        AudioService.start(this, c.url, c.name);
        // ayni anda iki ses olmasin: TV goruntusunu sessize al
        try { player.setVolume(0f); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        muted = true;
        muteBtn.setText(UmayIcons.only(this, R.drawable.ic_volume_off, 20, Color.WHITE));
        Toast.makeText(this, String.format(java.util.Locale.ROOT,
                I18n.t(this, "%s arka planda çalıyor. Ekranı kapatabilirsin."), c.name), Toast.LENGTH_LONG).show();
    }

    private void show() {
        Channel c = list.get(index);
        nameView.setText("№" + c.no + "  " + c.name);
        counter.setText((index + 1) + "/" + list.size());
        favButton.setTextColor(Prefs.favs(this).contains(c.url) ? Color.parseColor("#FFC107") : MUTED);
        updateQualityLabel();
        if (recorder.isRunning()) stopRecordingAsync();
        Prefs.addRecent(this, c.url);
        Prefs.setLastIndex(this, index);
        play();
        scheduleHide();
    }

    private void play() {
        final Channel c = list.get(index);
        if (!Net.online(this)) {
            showError(StreamDiag.OFFLINE, "internet yok", Lang.t(this, "tv_no_net"));
            progress.setVisibility(View.GONE);
            return;
        }
        if (Net.mobile(this) && !Prefs.mobileOk(this)) { askMobile(c); return; }
        if (Net.mobile(this) && Prefs.audioOnlyMobile(this)) { startAudioOnly(c); return; }
        playNow(c);
    }

    /** Wi-Fi yok: mobil veri onayi + limit kontrolu. */
    private void askMobile(final Channel c) {
        int lim = Prefs.limitMb(this);
        long used = Prefs.todayBytes(this);
        StringBuilder msg = new StringBuilder();
        msg.append("Wi-Fi yok, mobil veridesin.\nYayın internet harcar.\n\n");
        msg.append("Bugün: ").append(Net.mb(used));
        if (lim > 0) {
            msg.append(" / ").append(lim).append(" MB");
            if (used > lim * 1048576L) msg.append("\n⚠ Günlük limitin doldu!");
            else msg.append("\nKalan: ").append(Net.mb(lim * 1048576L - used));
        }
        msg.append("\n\nSadece ses → görüntü inmez, çok daha az veri harcar.");
        new AlertDialog.Builder(this)
                .setTitle(I18n.t(this, "Mobil veri uyarısı"))
                .setMessage(msg.toString())
                .setPositiveButton(I18n.t(this, "Aç (mobil veri)"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Prefs.setMobileOk(PlayerActivity.this, true);
                        playNow(c);
                    }
                })
                .setNeutralButton(I18n.t(this, "Sadece ses 🎧"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { startAudioOnly(c); }
                })
                .setNegativeButton(I18n.t(this, "Vazgeç"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { finish(); }
                })
                .show();
    }

    private void startAudioOnly(final Channel c) {
        Toast.makeText(this, c.name + I18n.t(this, ": ses olarak başlatılıyor…"), Toast.LENGTH_SHORT).show();
        Quality.resolveLowest(this, c.url, new Quality.UrlCallback() {
            @Override public void onUrl(final String url) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        AudioService.start(PlayerActivity.this, url, c.name);
                        Toast.makeText(PlayerActivity.this, c.name
                                + I18n.t(PlayerActivity.this,
                                        ": ses olarak çalıyor (en düşük kalite, en az veri).\n"
                                        + "Ekranı kapatabilirsin."), Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
            }
        });
    }

    private void playNow(final Channel c) {
        // M-22: hızlı zap'ta eski isteğin geç gelen cevabı yeni kanalı ezmesin.
        final int req = ++playRequest;
        // önceki kanalın baytlarını eski adrese yaz, sayacı sıfırla
        finishUsage();
        usageUrl = c.url;
        sessionBytes.set(0);
        sameRetries = 0;
        // M-99: sayaçlar her denemede sıfırlandığı için "kaç kez denendi" mantığı sonsuz
        // döngüye açıktı; ölü kanal kararı artık zamana bağlı.
        tryStartedAt = System.currentTimeMillis();
        everPlayed = false;
        deadTimerFired = false;
        adPausedAt = 0;
        netTries = 0;
        fbTried = 0;
        tracking = true;
        openedAt = System.currentTimeMillis();
        // K-09: 8 sn'de ipucu, 20 sn'de yedek kaynak denemesi.
        slowHintAt = System.currentTimeMillis();
        ui.removeCallbacks(slowHint);
        ui.postDelayed(slowHint, 8000);
        // TV acilinca arkadaki radyo sussun (tek ses kaynagi kalsin)
        AudioService.stop(this);
        screenOffAudio = false;
        progress.setVisibility(View.VISIBLE);
        errorView.setVisibility(View.GONE);
        // Önce 302 zincirini çöz (Kral Pop gibi jetonlu CDN'ler), SONRA kalite seç:
        // varyant adresleri son adrese göre çözülmeli, yoksa 404 oluyor.
        new Thread(new Runnable() {
            @Override public void run() {
                final String direct = Net.follow(c.url);
                Quality.resolve(PlayerActivity.this, direct, new Quality.UrlCallback() {
                    @Override public void onUrl(final String url) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (req != playRequest) return;   // kullanıcı başka kanala geçti
                                startVideo(url);
                            }
                        });
                    }
                });
            }
        }, "follow").start();
    }

    private void startVideo(String url) {
        progress.setVisibility(View.VISIBLE);
        hideError();
        ready = false;
        // v10.09: her yeni denemede teşhis ve kare ölçümü sıfırdan başlar.
        reported = false;
        videoH = 0;
        framesOk = false;
        framesChecked = false;
        frameFirstAt = 0;
        frameStartAt = 0;
        diagKind = StreamDiag.UNKNOWN;
        try { player.stop(); player.clearMediaItems(); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        // Tarayıcı UA'sı: TV8 gibi CDN'ler aksi hâlde reklam kuşağı klibi döndürüyor.
        try {
            // A/V senkron: master playlist + track sınırı (varyant URL'i değil).
            Quality.applyPref(this, player);
            player.setMediaItem(androidx.media3.common.MediaItem.fromUri(url));
            player.prepare();
            player.play();
        } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        video.requestFocus();
        lastPos = -1;
        lastPosAt = System.currentTimeMillis();
        ui.removeCallbacks(watchdog);
        ui.postDelayed(watchdog, 15000);
    }

    // ---------- v10.09: hata ekranı · bildirim · kare ölçümü ----------

    /** Son hatanın sınıfı (internet durumu da hesaba katılır). */
    private int diag() {
        return StreamDiag.classify(lastErrName, lastErrMsg, Net.online(this));
    }

    /** Hata ekranı: temel metin + sebep + öneri. */
    private String errorText(String base) {
        StringBuilder sb = new StringBuilder(base == null ? "" : base);
        String t = I18n.t(this, StreamDiag.title(diagKind));
        String a = I18n.t(this, StreamDiag.advice(diagKind));
        if (t != null && t.length() > 0) sb.append("\n\n").append(t);
        if (a != null && a.length() > 0) sb.append("\n").append(a);
        return sb.toString();
    }

    /**
     * Hata ekranını göster. Bildirim düğmesi yalnızca kanal kaynaklı sebeplerde çıkar:
     * internet yokken ya da DNS çözümlenemezken "kanal çalışmıyor" demek yanlış olur.
     */
    private void showError(int kind, String detail, String text) {
        diagKind = kind;
        try {
            errorView.setText(text == null ? "" : text);
            errorView.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        try {
            boolean gorunur = StreamDiag.reportable(kind) && !reported;
            reportBtn.setVisibility(gorunur ? View.VISIBLE : View.GONE);
            reportBtn.setText(I18n.t(this, "Bu kanal çalışmıyor · bildir"));
            reportBtn.bringToFront();
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        CrashLog.eventThrottled(this, "diag", StreamDiag.code(kind) + "#" + index,
                "teşhis: " + StreamDiag.code(kind) + " · " + detail, 60000);
    }

    private void hideError() {
        try { errorView.setVisibility(View.GONE); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        try { reportBtn.setVisibility(View.GONE); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /** "Bu kanal çalışmıyor" — kullanıcı düğmeye bastığında. */
    private void reportNow() {
        try {
            if (index < 0 || index >= list.size()) return;
            final Channel c = list.get(index);
            if (reported) {
                Toast.makeText(this, I18n.t(this, "Bu kanalı az önce bildirdin"),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (ChannelReport.tooSoon(this, c.url)) {
                Toast.makeText(this, I18n.t(this, "Bu kanalı az önce bildirdin"),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            reported = true;
            reportBtn.setVisibility(View.GONE);
            final String detail = StreamDiag.code(diagKind)
                    + (lastError.length() > 0 ? " · " + lastError : "");
            ChannelReport.send(this, c.name, c.url, diagKind, detail, new ChannelReport.Done() {
                @Override public void onResult(final boolean ok, final boolean queued) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            String msg = ok ? I18n.t(PlayerActivity.this, "Bildirimin alındı, teşekkürler")
                                    : I18n.t(PlayerActivity.this,
                                            "Bildirim kaydedildi · internet gelince gönderilecek");
                            Toast.makeText(PlayerActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /**
     * v10.09: "hazır" demek "kare geldi" demek değil. İlk kare ancak READY + video izi
     * (gerçek yükseklik) + 10 saniye kesintisiz oynatma birlikte görülürse doğrulanır.
     * Doğrulanamazsa günlüğe düşer ve kullanıcıya bildirim düğmesi açılır; kanal
     * sessizce ölü kalmaz. Hiçbir durumda kanalı "ölü" işaretlemez (yanlış eleme olmasın).
     */
    private void checkFrames() {
        try {
            if (framesChecked || !ready || isFinishing()) return;
            long now = System.currentTimeMillis();
            if (frameStartAt <= 0) frameStartAt = now;
            boolean playing = player.isPlaying()
                    && player.getPlaybackState() == androidx.media3.common.Player.STATE_READY;
            if (videoH > 0 && playing) {
                if (frameFirstAt <= 0) {
                    frameFirstAt = now;
                } else if (now - frameFirstAt >= 10000) {
                    framesOk = true;
                    framesChecked = true;
                    CrashLog.event(this, "tv", "ilk kare doğrulandı: "
                            + ((now - frameStartAt) / 1000) + " sn · " + videoH + "p · "
                            + list.get(index).name);
                    reportBtn.setVisibility(View.GONE);
                }
                return;
            }
            if (now - frameStartAt < 15000) return;
            framesChecked = true;
            // Sesli yayın olabilir: konum ilerliyorsa "görüntü yok" demek yerine not düşeriz.
            boolean ilerliyor = player.getCurrentPosition() != lastPos;
            CrashLog.event(this, "tv", (videoH > 0 ? "kare gelmedi (dondu)" : "video izi yok")
                    + " · 15 sn · konum " + (ilerliyor ? "ilerliyor" : "durdu")
                    + (lastError.length() > 0 ? " · son hata=" + lastError : "")
                    + " · " + list.get(index).name);
            if (StreamDiag.reportable(diagKind) && !reported) {
                if (diagKind == StreamDiag.UNKNOWN) diagKind = StreamDiag.BAD_MEDIA;
                reportBtn.setVisibility(View.VISIBLE);
                reportBtn.bringToFront();
            }
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private void toggleMute() {
        muted = !muted;
        try { player.setVolume(muted ? 0f : 1f); }
        catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        muteBtn.setText(UmayIcons.only(this, muted ? R.drawable.ic_volume_off : R.drawable.ic_volume, 20, Color.WHITE));
        Toast.makeText(this, muted ? I18n.t(this, "TV sesi kapalı (radyo/müzik dinleyebilirsin)")
                : I18n.t(this, "TV sesi açık"), Toast.LENGTH_SHORT).show();
    }

    /** 13 sn icinde goruntu gelmezse siyah ekran yerine aciklama goster. */
    private final Runnable watchdog = new Runnable() {
        @Override public void run() {
            try {
                if (!player.isPlaying()) {
                    if (giveUpIfDead()) return;
                    // 9.97: tampon doluyorsa bu bir HATA değil, yavaş ağdır. Eskiden BUFFERING
                    // durumunda da stop+prepare yapılıyor, tampon her 15 sn'de sıfırlanıyordu
                    // (takılmanın en büyük programsal sebebi). Artık yüklemeyi bekliyoruz.
                    boolean loading = player.getPlaybackState()
                            == androidx.media3.common.Player.STATE_BUFFERING || player.isLoading();
                    if (loading) {
                        ui.removeCallbacks(this);
                        ui.postDelayed(this, 15000);
                        return;
                    }
                    // Zayıf internet: kanalı "ölü" saymadan önce aynı yayına 2 kez daha bağlan.
                    if (sameRetries < 2) {
                        sameRetries++;
                        final String cur = list.get(index).url;
                        showNotice("Bağlantı sorunu · ağ " + Tune.mbps(PlayerActivity.this)
                                + " · yeniden bağlanıyorum (" + sameRetries + "/3)");
                        CrashLog.event(PlayerActivity.this, "tv",
                                "15 sn ses yok, ağ " + Tune.mbps(PlayerActivity.this)
                                        + ", tekrar " + sameRetries + "/3: " + cur);
                        ready = false;   // tekrar açılışta onReady() çalışsın
                        try {
                            player.stop();
                            player.clearMediaItems();
                            player.setMediaItem(androidx.media3.common.MediaItem.fromUri(cur));
                            player.prepare();
                            player.play();
                        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
                        ui.removeCallbacks(this);
                        ui.postDelayed(this, 15000);
                        return;
                    }
                    progress.setVisibility(View.GONE);
                    // M-99: buradan vazgeçen kanal hiç "başarısız" işaretlenmiyordu.
                    markDead("Bağlantı kurulamadı");
                    return;
                }
            } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        }
    };

    /** Biriken baytları hemen kaydet (kanal değişimi, duraklatma, 2 MB eşiği). */
    private void flushUsage() {
        long bytes = sessionBytes.getAndSet(0);
        if (bytes > 0 && usageUrl != null) Prefs.addUsage(this, usageUrl, bytes, 0);
    }

    private void finishUsage() {
        if (!tracking) { flushUsage(); return; }
        tracking = false;
        flushUsage();
        int sec = (int) ((System.currentTimeMillis() - openedAt) / 1000);
        if (usageUrl != null && sec > 2) Prefs.addUsage(this, usageUrl, 0, sec);
    }

    /** v10.60: widget'tan "PiP'te aç" isteği geldiyse yayın başlayınca küçük pencereye geç. */
    private void maybeEnterPipFromWidget() {
        if (!pipOnStart) return;
        if (Build.VERSION.SDK_INT < 26) { pipOnStart = false; return; }
        if (isInPictureInPictureMode()) { pipOnStart = false; return; }
        try {
            if (player != null && player.isPlaying() && enterPip()) pipOnStart = false;
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /**
     * v10.57: yüzen pencerede turuncu düğme şeridi.
     *
     * <p>Sistemin PiP düğmelerini kendi rengine boyaması engellenemiyor;
     * bu yüzden önceki / sonraki / kapat düğmeleri uygulamanın kendi
     * katmanında turuncu olarak çizilir.
     */
    private void buildPipBar() {
        try {
            if (pipBar != null) return;
            pipBar = new android.widget.LinearLayout(this);
            pipBar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            pipBar.setGravity(android.view.Gravity.CENTER);
            pipBar.setVisibility(View.GONE);
            int pad = dp(4);
            pipBar.setPadding(pad, pad, pad, pad);
            pipBar.addView(pipBtn("⏮", -1));
            pipBar.addView(pipBtn("⏭", 1));
            pipBar.addView(pipBtn("✕", 0));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            addContentView(pipBar, lp);

            // v10.58: düğmeler gizlendikten sonra aynı yere dokununca geri gelir.
            // Görünmez şerit yalnız pencerenin alt kısmını kaplar; videoyu kapatmaz.
            pipHot = new View(this);
            pipHot.setBackgroundColor(0x00000000);
            pipHot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showPipBar(); }
            });
            FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, dp(48),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            addContentView(pipHot, hp);
            pipBar.bringToFront();
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /** Düğme şeridini gösterir, 4 saniyelik gizlenme sayacını baştan başlatır. */
    private void showPipBar() {
        if (pipBar == null) return;
        pipBar.setVisibility(View.VISIBLE);
        pipBar.bringToFront();
        ui.removeCallbacks(hidePipBar);
        ui.postDelayed(hidePipBar, 4000);
    }

    private android.widget.TextView pipBtn(String text, final int step) {
        android.widget.TextView b = new android.widget.TextView(this);
        b.setText(UmayIcons.only(this, UmayIcons.forEmoji(text), 17, 0xFF111111));
        b.setGravity(Gravity.CENTER);
        b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        int w = dp(34), h = dp(30);
        android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams(w, h);
        lp.setMargins(dp(3), 0, dp(3), 0);
        b.setLayoutParams(lp);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFFFF8A00);
        g.setCornerRadius(dp(8));
        b.setBackground(g);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    showPipBar();
                    if (step == 0) {
                        // v10.80: yüzen penceredeki X = sesi de tamamen durdur (hayalet ses kalmasin)
                        AudioService.stop(PlayerActivity.this);
                        finish();
                    } else pipStep(step);
                } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            }
        });
        return b;
    }

    private android.app.RemoteAction pipAction(int icon, String title, String action, int code) {
        Intent i = new Intent(this, PipReceiver.class);
        i.setAction(action);
        android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(this, code, i,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT
                        | android.app.PendingIntent.FLAG_IMMUTABLE);
        return new android.app.RemoteAction(
                android.graphics.drawable.Icon.createWithResource(this, icon), title, title, pi);
    }

    private boolean enterPip() {
        if (Build.VERSION.SDK_INT < 26) return false;
        try {
            if (!player.isPlaying()) return false;
            // v10.30: pencere oranı gerçek yayın oranından alınır (16:9 zorlanınca
            // 4:3 / dikey yayınlar yüzen pencerede ince bir şeride sıkışıyordu).
            Rational ar = new Rational(16, 9);
            if (videoW > 0 && videoH > 0) {
                int w = videoW, h = videoH;
                // Makul sınır: 1:2.39 … 2.39:1
                while (w > 239 && h > 100 && (double) w / h > 2.39) { w /= 2; h /= 2; }
                while (h > 239 && w > 100 && (double) h / w > 2.39) { w /= 2; h /= 2; }
                ar = new Rational(Math.max(1, w), Math.max(1, h));
            }
            PictureInPictureParams.Builder b = new PictureInPictureParams.Builder()
                    .setAspectRatio(ar);
            // v10.60: yüzen pencerede kanal gezinme ve kapatma düğmeleri.
            try {
                b.setActions(java.util.Arrays.asList(
                        pipAction(R.drawable.ic_pip_prev, "Önceki", PipReceiver.A_PREV, 11),
                        pipAction(R.drawable.ic_pip_next, "Sonraki", PipReceiver.A_NEXT, 12),
                        pipAction(R.drawable.ic_pip_close, "Kapat", PipReceiver.A_CLOSE, 13)));
            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            if (Build.VERSION.SDK_INT >= 31) {
                // Otomatik giriş KAPALI: MIUI'de elle enterPictureInPictureMode() ile
                // otomatik giriş birlikte çalışınca yüzen pencerede görüntü siyah
                // kalıyordu (ses/görüntü akışı devam ettiği halde).
                // v10.30: sourceRectHint kaldırıldı — MIUI bu dikdörtgeni pencere
                // içerik alanı sanıp görüntüyü ince bir şeride sıkıştırıyordu.
                b.setAutoEnterEnabled(false);
            }
            enterPictureInPictureMode(b.build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Aynı kanal 2 kez üst üste açılmadıysa kullanıcıyı bekletmeden sonraki kanala geçer.
     * En fazla 3 kez üst üste atlar (tüm liste ölüyse döngüye girmez).
     */
    private void autoNext() {
        try {
            if (list.size() < 2 || autoSkips >= 3) return;
            if (Prefs.fails(this, list.get(index).url) < 2) return;
            autoSkips++;
            ui.postDelayed(new Runnable() {
                @Override public void run() {
                    if (isFinishing()) return;
                    Toast.makeText(PlayerActivity.this,
                            I18n.t(PlayerActivity.this, "Kanal açılmadı, sonraki kanala geçiliyor"),
                            Toast.LENGTH_SHORT).show();
                    step(1);
                }
            }, 2200);
        } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private void step(int d) {
        if (list.isEmpty()) return;
        finishUsage();
        ui.removeCallbacks(watchdog);
        index = (index + d + list.size()) % list.size();
        warnedNoVariant = -1;
        // v9.25: her kanal değişiminde geçiş reklamı (varsa) gösterilir.
        final Channel next = list.get(index);
        // v10.02: kanal degisiminde banner yuvasi yeniden denenir (bos kalmasin).
        AdManager.refreshBanners(this);
        AdManager.maybeInterstitial(this, next.url, new Runnable() {
            @Override public void run() {
                if (!isFinishing()) show();
            }
        });
    }

    private void toggleFav() {
        Channel c = list.get(index);
        Prefs.toggleFav(this, c.url);
        favButton.setTextColor(Prefs.favs(this).contains(c.url) ? Color.parseColor("#FFC107") : MUTED);
    }

    // ---------- yatay / dikey ----------
    @Override
    public void onConfigurationChanged(Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (cfg.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            goImmersive(true);
            scheduleHide();
        } else {
            goImmersive(false);
            showBars();
        }
    }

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

    private void toggleBars() {
        if (barsVisible) hideBars(); else { showBars(); scheduleHide(); }
    }

    private void showBars() {
        barsVisible = true;
        top.setVisibility(View.VISIBLE);
        bottom.setVisibility(View.VISIBLE);
        if (closeFloat != null) closeFloat.setVisibility(View.GONE);
    }

    private void hideBars() {
        barsVisible = false;
        top.setVisibility(View.INVISIBLE);
        bottom.setVisibility(View.INVISIBLE);
        // Kapatma düğmesi bar gizlenince kaybolmasın; kilitliyken ve PiP'de gizli.
        if (closeFloat != null) {
            boolean pip = Build.VERSION.SDK_INT >= 24 && isInPictureInPictureMode();
            closeFloat.setVisibility(!locked && !pip ? View.VISIBLE : View.GONE);
            if (!locked && !pip) closeFloat.bringToFront();
        }
    }

    private void scheduleHide() {
        ui.removeCallbacks(hideRunnable);
        if (getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE) return;
        ui.postDelayed(hideRunnable, 4000);
    }

    private final Runnable hideRunnable = new Runnable() {
        @Override public void run() { hideBars(); }
    };

    // ---------- PiP ----------
    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        enterPip();
    }

    @Override
    public void onPictureInPictureModeChanged(boolean inPip, Configuration cfg) {
        super.onPictureInPictureModeChanged(inPip, cfg);
        pipMode = inPip;
        if (inPip) wasInPip = true;
        // v10.57: turuncu düğme şeridi yalnız yüzen pencerede görünür.
        // v10.58: 4 saniye sonra gizlenir; videoya dokununca geri gelir.
        try {
            if (inPip) showPipBar();
            else {
                ui.removeCallbacks(hidePipBar);
                if (pipBar != null) pipBar.setVisibility(View.GONE);
            }
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        // v10.30: pencere boyutu değişti — inset boşlukları yeniden hesaplanır.
        if (outer != null) {
            outer.requestApplyInsets();
            outer.post(new Runnable() {
                @Override public void run() { if (outer != null) outer.requestApplyInsets(); }
            });
        }
        if (inPip) {
            // Kullanıcı isteği: yüzen pencerede SADECE yayının tam görüntüsü olsun.
            // v10.30: reklam bandı/şerit PiP'te gizlenir; yoksa pencereye video değil
            // yalnız reklam bandı sığıyor ve görüntü siyah kalıyordu.
            try {
                if (adBarView != null) adBarView.setVisibility(View.GONE);
            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            // Kullanıcı isteği: yüzen pencere küçülürken video da ikinci kez
            // küçülüp kenarda boşluk bırakmasın; pencereyi tam doldursun.
            try {
                if (video != null) {
                    video.setResizeMode(VideoSurfaceView.MODE_FILL);
                }
            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            top.setVisibility(View.GONE);
            bottom.setVisibility(View.GONE);
            errorView.setVisibility(View.GONE);
            progress.setVisibility(View.GONE);
            clockBar.setVisibility(View.GONE);
            muteBtn.setVisibility(View.GONE);
            lockHint.setVisibility(View.GONE);
            if (closeFloat != null) closeFloat.setVisibility(View.GONE);
            // v10.30: MIUI yüzen pencereye geçerken çözücü çıktısını koparıyor;
            // pencere hazır olunca video yüzeyi yeniden bağlanır (siyah kalmasın).
            if (video != null) {
                video.post(new Runnable() {
                    @Override public void run() { rebindVideo(); }
                });
                video.postDelayed(new Runnable() {
                    @Override public void run() { rebindVideo(); }
                }, 700);
            }
        } else {
            try {
                if (adBarView != null) adBarView.setVisibility(View.VISIBLE);
            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            try {
                if (video != null) {
                    video.setResizeMode(VideoSurfaceView.MODE_FIT);
                }
            } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            showBars();
            clockBar.setVisibility(View.VISIBLE);
            muteBtn.setVisibility(View.VISIBLE);
            rebindVideo();
        }
    }

    private int rootWidth() {
        View d = getWindow() == null ? null : getWindow().getDecorView();
        return d == null ? 0 : d.getWidth();
    }

    private int rootHeight() {
        View d = getWindow() == null ? null : getWindow().getDecorView();
        return d == null ? 0 : d.getHeight();
    }

    /** v10.30: video yüzeyini oynatıcıya yeniden bağla (PiP'te siyah kare sorunu). */
    private void rebindVideo() {
        try {
            if (player == null || video == null) return;
            player.setVideoTextureView(null);
            player.setVideoTextureView(video);
            video.invalidate();
            CrashLog.event(this, "tv", "PiP yüzey " + video.getWidth() + "x" + video.getHeight()
                    + " · video " + videoW + "x" + videoH
                    + " · pencere " + rootWidth() + "x" + rootHeight());
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    // ---------- ana sayfa / buyuk dugmeler ----------
    /**
     * v10.11: geri tuşu da ana sayfa düğmesi gibi davranır. Varsayılan finish()
     * arka plandaki ses servisini durdurmuyordu; ayrıca oynatıcı PiP/başka bir
     * ekrandan açıldıysa geri tuşu listeye değil, rastgele bir ekrana dönüyordu.
     */
    // Geri tuşu Android 16'da OnBackInvokedCallback ile geliyor (aşağıda kayıtlı).
    // Bu metot eski Android sürümleri için duruyor.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() { goHome(); }

    /**
     * v10.57: Android 16 (targetSdk 36) geri tuşu.
     *
     * <p>Android 16'da geri tuşu {@link #onBackPressed()} metodunu çağırmıyor;
     * bu yüzden oynatıcıda geri tuşu ana sayfaya dönmüyordu. Geri çağrısı
     * ayrıca kayıt edilir; eski sürümlerde bu adım sessizce atlanır.
     */
    private void registerBackHandler() {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override public void onBackInvoked() { goHome(); }
                    });
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private void goHome() {
        AudioService.stop(this);
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    /** v10.05: uzun basma ipucu — metin 8 dilde tablodan gelir. */
    private void hint(View v, final String text) {
        v.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View x) {
                Toast.makeText(PlayerActivity.this, I18n.t(PlayerActivity.this, text),
                        Toast.LENGTH_SHORT).show();
                return true;
            }
        });
    }

    private void updateQualityLabel() {
        if (qualityBtn != null) setBarText(qualityBtn, "🎚", QualityDialog.label(this));
    }

    private void setBarText(TextView t, String icon, String label) {
        // v10.79: emoji yerine Material Symbols vektor ikon (ustte ikon, altta yazi).
        t.setText(UmayIcons.stacked(this, UmayIcons.forEmoji(icon), label, TEXT, 22));
    }

    /** Ust bardaki buyuk dugme: ikon ustte, ad altta. */
    private TextView barButton(String icon, String label) {
        TextView t = new TextView(this);
        t.setTextColor(TEXT);
        // v10.11: 56dp'lik kutuya etiket tek satırda sığsın ("Sadece ses"/"Audio only").
        t.setTextSize(9.5f);
        t.setGravity(Gravity.CENTER);
        setBarText(t, icon, I18n.t(this, label));   // v10.05: alt bar etiketi 8 dilde
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor("#66000000"));
        d.setCornerRadius(dp(14));
        t.setBackground(d);
        t.setPadding(dp(2), dp(6), dp(2), dp(4));
        // v10.11: 68dp × 9 düğme 411dp'lik telefonda sığmıyordu (PiP/Kilit/Ses ekran
        // dışında kalıyor, kimse kaydırmayı fark etmiyordu). 56dp ile 7 düğme görünüyor.
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(58), dp(66));
        lp.setMargins(dp(2), 0, dp(2), 0);
        t.setLayoutParams(lp);
        return t;
    }

    private TextView iconButton(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(TEXT);
        t.setTextSize(15);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(4), dp(8), dp(4));
        return t;
    }

    private TextView smallButton(String s) {
        TextView t = new TextView(this);
        t.setText(UmayIcons.only(this, UmayIcons.forEmoji(s), 20, Color.WHITE));
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{ MainUi.ACCENT, MainUi.ACCENT_END });
        d.setCornerRadius(dp(22));
        t.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(46), dp(38));
        lp.setMargins(dp(4), 0, dp(4), 0);
        t.setLayoutParams(lp);
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        flushUsage();
        if (isFinishing()) return;   // ✕ Kapat / geri: arkada ses devam etmesin
        if (suppressBgAudio) {
            suppressBgAudio = false;
            try { player.pause(); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode()) return;
        // ekran kapaninca / uygulamadan cikinca ses devam etsin (kilit ekrani dinleme)
        try {
            // v10.11: tam ekran reklam da onPause üretiyor. Eskiden reklam açılırken
            // eski kanalın sesi arka planda başlıyor, reklamın altından duyuluyordu.
            if (!AdManager.isShowingFullScreen()
                    && player.isPlaying() && index >= 0 && index < list.size()) {
                // v10.80: TV sesi arka planda "TV" olarak isaretlenir; ana ekrana
                // donunce oynatici ayni kanalla kendiliginden geri acilir.
                startTvBackground();
            }
        } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        try { player.pause(); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /**
     * v10.80: Yüzen pencere (PiP) kapatildiysa (sistem X / kapatma) burada yakalanir.
     * Bazi cihazlarda onPause/onStop PiP modu hala acik gorunur; bu yüzden 1 sn'lik
     * sayac PiP'nin bittigini ve ekranin öne gelmedigini görünce sesi arka plana alir.
     * Uygulamaya donunce oynatici ayni kanalla geri acilir (hayalet ses kalmasin).
     */
    private void checkPipClosed() {
        if (!wasInPip) return;
        try {
            if (Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode()) return;
            if (resumed) { wasInPip = false; return; }   // tam ekrana geri dönüldü
            if (isFinishing() || player == null) return;
            if (player.isPlaying()) {
                startTvBackground();
                player.pause();
            }
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    /** v10.80: TV sesini arka planda baslat; donunce ayni kanal geri acilir. */
    private void startTvBackground() {
        try {
            if (player == null || !player.isPlaying() || index < 0 || index >= list.size()) return;
            if (AudioService.isTvBackground()) return;   // zaten arka planda
            Channel c = list.get(index);
            String q = Prefs.quality(this, c.url);
            AudioService.startTvBackground(this, q != null ? q : c.url, c.name, index);
            screenOffAudio = true;
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // v10.80: yüzen pencere (PiP) kapatildiysa TV sesi arka planda sürsün;
        // uygulamaya donunce oynatici ayni kanalla geri acilir (hayalet ses kalmasin).
        try {
            if (Build.VERSION.SDK_INT >= 26 && wasInPip
                    && !isInPictureInPictureMode() && !isFinishing()
                    && player != null && player.isPlaying()) {
                startTvBackground();
                try { player.pause(); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
            }
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (wasInPip && !isInPictureInPictureMode()) wasInPip = false;
        if (screenOffAudio) {
            screenOffAudio = false;
            AudioService.stop(this);
            try { player.play(); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        }
        // v10.29: ağ kesintisinden sonra uygulamaya dönüldüğünde hata ekranında
        // kalmasın; internet varsa kanal kendiliğinden yeniden açılır.
        try {
            if (!ready && player != null && Net.online(this)
                    && errorView != null && errorView.getVisibility() == View.VISIBLE
                    && !AdManager.isShowingFullScreen()) {
                netReconnects = 0;
                CrashLog.event(this, "tv", "uygulamaya dönüldü · kanal yeniden açılıyor");
                show();
            }
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
    }

    private void setLocked(boolean v) {
        locked = v;
        lockHint.setVisibility(v ? View.VISIBLE : View.GONE);
        if (v) {
            hideBars();
        } else {
            showBars();
            scheduleHide();
        }
        Toast.makeText(this, v ? I18n.t(this, "Ekran kilitli: yanlışlıkla dokunmak bir şey bozmaz")
                : I18n.t(this, "Kilit açıldı"), Toast.LENGTH_SHORT).show();
    }

    // --- v10.16: oynatici banner dongusu (5 dk gorunur / 5 dk gizli) ------------
    private final android.os.Handler adCycle =
            new android.os.Handler(android.os.Looper.getMainLooper());

    /**
     * Izlerken ekranin altinda surekli reklam durmasin: 5 dakika gorunur, 5 dakika gizli.
     * Gizli dilimde AdManager'a bayrak gonderilir ve YENI banner istegi gitmez; boylece
     * gosterilmeyecek reklam icin istek atilmaz (politika/veri acisindan temiz).
     * Serit ("Reklam izle / Reklamsiz N dk") her zaman yerinde kalir.
     */
    private void startPlayerAdCycle(final android.view.View bar) {
        final android.view.View adBox = bar.findViewWithTag("adbanner");
        if (adBox == null) return;
        adCycle.postDelayed(new Runnable() {
            boolean visible = true;
            @Override public void run() {
                visible = !visible;
                adBox.setVisibility(visible ? android.view.View.VISIBLE : android.view.View.GONE);
                AdManager.setPlayerBannerHidden(!visible);
                adCycle.postDelayed(this,
                        visible ? AdManager.PLAYER_AD_ON_MS : AdManager.PLAYER_AD_OFF_MS);
            }
        }, AdManager.PLAYER_AD_ON_MS);
    }

    @Override
    protected void onDestroy() {
        if (CURRENT == this) CURRENT = null;   // v10.60
        try {
            adCycle.removeCallbacksAndMessages(null);
            AdManager.setPlayerBannerHidden(false);
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        finishUsage();
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            if (netCb != null) cm.unregisterNetworkCallback(netCb);
        } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        ui.removeCallbacksAndMessages(null);
        if (recorder.isRunning()) recorder.stop();
        if (streamRec.isRunning()) streamRec.stop();
        try { if (screenOff != null) unregisterReceiver(screenOff); } catch (Throwable ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        try { player.release(); } catch (Exception ignored) { CrashLog.swallowed("PlayerActivity", ignored); }
        super.onDestroy();
    }
}
