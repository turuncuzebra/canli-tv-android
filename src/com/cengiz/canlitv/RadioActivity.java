package com.cengiz.canlitv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * İnternet radyosu: kilit ekranında da çalar, istenmeyen istasyonlar gizlenip geri eklenebilir.
 *
 * v10.43 — üst çubuk ana ekranla aynı ölçülere getirildi:
 *  - 56dp marka kartı (logo 38dp, başlık 18sp, tek satır alt başlık)
 *  - "‹ Geri" (radyo çalmaya devam eder) + "⏹ Durdur" (yalnız çalarken görünür)
 *  - uygulamayı kapatan ⏻ düğmesi kaldırıldı; alttaki 2 satırlık ipucu yerine
 *    ilk açılışta bir kez bilgi penceresi gösterilir.
 */
public class RadioActivity extends Activity {

    private static final int BG = MainUi.BG;
    private static final int CARD = MainUi.CARD;
    private static final int ACCENT = MainUi.ACCENT;
    private static final int TEXT = MainUi.TEXT;
    private static final int MUTED = MainUi.MUTED;
    private static final int SOFT = MainUi.SOFT;

    private String onlineQuery = "";
    private boolean onlineBusy = false;
    private final java.util.Set<String> onlineUrls = new java.util.HashSet<String>();

    private static final List<String> NAMES = new ArrayList<String>();
    private static final List<String> META = new ArrayList<String>();
    private static final List<String> URLS = new ArrayList<String>();
    private TextView subView;

    private final List<Integer> shown = new ArrayList<Integer>();
    private String query = "";
    private boolean showHidden = false;
    private String cat = "Tümü";
    private LinearLayout chipsRow;
    private RadioAdapter adapter;
    private TextView stopBtn;
    private TextView emptyRadio;

    /** Radyo turu: isimden cikarilir (haber / spor / dini / muzik). */
    static String category(String name) {
        String n = name.toLowerCase(java.util.Locale.US);
        if (n.contains("haber") || n.contains("news") || n.contains("cnn")) return "📰 Haber";
        if (n.contains("spor") || n.contains("sport") || n.contains("goal")) return "⚽ Spor";
        if (n.contains("kuran") || n.contains("mekke") || n.contains("diyanet")
                || n.contains("islam") || n.contains("moral") || n.contains("risale")
                || n.contains("ilahi")) return "🕌 Dini";
        return "🎵 Müzik";
    }

    /** Secilen ulkenin radyolarini yukler (TR gomulu, digerleri indirilip onbelleklenir). */
    private static void load(Activity a) {
        RadioRepo.ensure(a);
        NAMES.clear();
        META.clear();
        URLS.clear();
        NAMES.addAll(RadioRepo.NAMES);
        META.addAll(RadioRepo.META);
        URLS.addAll(RadioRepo.URLS);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // Klavye açıkken liste 0 yüksekliğe çöküyordu (arama sonuçları görünmüyordu).
        getWindow().setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        load(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        // 9.78: setFitsSystemWindows(true) bu kökün 12dp sağ/sol iç boşluğunu SIFIRLIYORDU;
        // içerik sola kaymış görünüyordu ("kayma"). Üst/alt inset zaten AdManager.wrap ekliyor.
        root.setPadding(dp(12), dp(8), dp(12), dp(6));

        // --- üst kart: ana ekranın marka kartıyla aynı (56dp, logo 38dp, başlık 18sp) ---
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(8), dp(6), dp(8), dp(6));
        card.setBackground(rounded(CARD, 18));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        FrameLayout logoBox = new FrameLayout(this);
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lbp.setMargins(0, 0, dp(10), 0);
        logoBox.setLayoutParams(lbp);
        ImageView logo = new ImageView(this);
        logo.setLayoutParams(new FrameLayout.LayoutParams(dp(38), dp(38), Gravity.CENTER));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try { logo.setImageDrawable(getPackageManager().getApplicationIcon(getPackageName())); }
        catch (Exception ignored) { }
        logoBox.addView(logo);
        card.addView(logoBox);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(I18n.t(this, "Radyo"));
        t.setTextColor(TEXT);
        t.setTextSize(18);
        t.setSingleLine(true);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        subView = new TextView(this);
        // "kilit ekranında da çalar" yazısı alta taşındı: tek satır kalsın, üst boşluk büyümesin.
        subView.setText(NAMES.size() + I18n.t(this, " istasyon"));
        subView.setTextColor(MUTED);
        subView.setTextSize(11);
        subView.setSingleLine(true);
        subView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titles.addView(t);
        titles.addView(subView);
        card.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Ülke seçimi: ana ekrandaki gibi. Seçilen ülkenin radyo listesi gelir.
        TextView country = pill(UmayIcons.only(this, R.drawable.ic_country, 22, Color.WHITE));
        country.setContentDescription(I18n.t(this, "Ülke seç"));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(dp(6), 0, 0, 0);
        country.setLayoutParams(clp);
        country.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Toast.makeText(RadioActivity.this, I18n.t(RadioActivity.this, "Ülke seç"),
                        Toast.LENGTH_SHORT).show();
                startActivity(new android.content.Intent(RadioActivity.this, CountryActivity.class));
            }
        });
        card.addView(country);

        // Sıra sabit: [Durdur] [‹ Geri]. "Durdur" gizlenince "Geri" yerinden oynamaz
        // (önce Geri eklenirse çalan radyoda Geri sola kayıyordu, yanlış düğmeye basılıyordu).
        stopBtn = pill(UmayIcons.inline(this, R.drawable.ic_stop, I18n.t(this, "Durdur"), Color.WHITE, 16));
        stopBtn.setContentDescription(I18n.t(this, "Radyoyu durdur"));
        LinearLayout.LayoutParams slp0 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp0.setMargins(dp(6), 0, 0, 0);
        stopBtn.setLayoutParams(slp0);
        stopBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AudioService.stop(RadioActivity.this);
                if (stopBtn != null) stopBtn.setVisibility(View.GONE);
                Toast.makeText(RadioActivity.this,
                        I18n.t(RadioActivity.this, "Radyo durduruldu"), Toast.LENGTH_SHORT).show();
            }
        });
        card.addView(stopBtn);

        // Geri: radyo çalmaya devam eder (arka planda). Durdurmak ayrı düğme.
        TextView back = pill(UmayIcons.inline(this, R.drawable.ic_back, I18n.t(this, "Geri"), Color.WHITE, 16));
        back.setContentDescription(I18n.t(this, "Geri · radyo çalmaya devam eder"));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(dp(6), 0, 0, 0);
        back.setLayoutParams(blp);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // v10.64: radyonun arka planda çalmaya devam ettiği yazılır.
                Toast.makeText(RadioActivity.this,
                        I18n.t(RadioActivity.this, "Geri · radyo çalmaya devam eder"),
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        card.addView(back);
        root.addView(card);

        EditText search = new EditText(this);
        search.setHint(I18n.t(this, "Radyo ara..."));
        search.setHintTextColor(MUTED);
        search.setTextColor(TEXT);
        search.setTextSize(14);
        search.setSingleLine(true);
        GradientDrawable sbg = rounded(CARD, 14);
        search.setBackground(sbg);
        search.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, dp(8), 0, dp(6));
        root.addView(search, slp);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = Lang.fold(s.toString().trim());
                refresh();
            }
            public void afterTextChanged(Editable s) { }
        });

        // --- tur siniflari: ana ekrandaki sekmelerle ayni kutu (ikon + kisa yazi, 44dp) ---
        android.widget.HorizontalScrollView chipScroll = new android.widget.HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setGravity(Gravity.CENTER_VERTICAL);
        chipScroll.addView(chipsRow, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        LinearLayout.LayoutParams chipsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        chipsLp.setMargins(0, 0, 0, dp(6));
        root.addView(chipScroll, chipsLp);
        buildChips();

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(6));
        list.setPadding(0, dp(4), 0, dp(4));
        list.setClipToPadding(false);
        adapter = new RadioAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                play(shown.get(pos));
            }
        });
        list.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                menu(shown.get(pos));
                return true;
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // v10.11: radyo listesi boşsa (ör. Türkiye dışı bir ülkede indirme başarısız)
        // ekran tamamen boş kalıyordu. Artık sebep + ne yapılacağı yazıyor.
        // v10.43: mesaj duruma göre değişir (boş kategori için "aramanı temizle" yanlıştı).
        emptyRadio = new TextView(this);
        emptyRadio.setTextColor(MUTED);
        emptyRadio.setTextSize(13);
        emptyRadio.setGravity(android.view.Gravity.CENTER);
        emptyRadio.setPadding(dp(24), dp(24), dp(24), dp(24));
        LinearLayout.LayoutParams erlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(emptyRadio, erlp);
        list.setEmptyView(emptyRadio);

        // reklam: AdManager.wrapRadio ekliyor (burada ikinci kez eklenirse ust uste iki bar olur).
        // v10.18: radyonun KENDI banner birimi (Ads.RADIO_BANNER_UNITS) — ayrı talep havuzu.
        AdManager.wrapRadio(this, root);
        AdManager.init(this);
        refresh();
        freshState();
        tipOnce();

        // secilen ulke icin radyo listesi yoksa indir (radio-browser.info)
        if (RadioRepo.needsDownload(this)) {
            Toast.makeText(this, I18n.t(this, "Bu ülkenin radyoları indiriliyor…"), Toast.LENGTH_SHORT).show();
            RadioRepo.download(this, new Runnable() {
                @Override public void run() {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            load(RadioActivity.this);
                            if (subView != null) {
                                subView.setText(NAMES.size()
                                        + I18n.t(RadioActivity.this, " istasyon"));
                            }
                            if (chipsRow != null) buildChips();
                            refresh();
                            Toast.makeText(RadioActivity.this,
                                    NAMES.size() + I18n.t(RadioActivity.this, " radyo hazır"), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        freshState();
    }

    /** "Durdur" yalnizca radyo calarken gorunur. */
    private void freshState() {
        if (stopBtn == null) return;
        boolean playing = AudioService.isPlayingStatic() || AudioService.nowPlayingName() != null;
        stopBtn.setVisibility(playing ? View.VISIBLE : View.GONE);
    }

    /** İpucu bir kez: alttaki iki satır her açılışta yeri kaplamasın. */
    private void tipOnce() {
        try {
            if (Prefs.radioTipSeen(this)) return;
            Prefs.setRadioTipSeen(this);
            new AlertDialog.Builder(this)
                    .setTitle(I18n.t(this, "Radyo ipuçları"))
                    .setMessage(I18n.t(this, "Bir radyoya uzun bas → listenden gizle, favorilere ekle "
                            + "veya kendi listene ekle.\n\nGizlediklerini \"🗑 Gizlenenler\" sekmesinden "
                            + "geri ekleyebilirsin.\n\nEkran kapalıyken de çalar; durdurmak için "
                            + "üstteki \"⏹ Durdur\"."))
                    .setPositiveButton(I18n.t(this, "Anladım"), null)
                    .show();
        } catch (Throwable ignored) { }
    }

    private void play(final int i) {
        // Radyo secimi reklamsiz acilir: gecis reklami sesi kesiyordu (kullanici sikayeti).
        // Gelir, liste banner'i + izlerken cikan reklamlar + 40 dk sonraki odullu teklifle surer.
        RadioPlayerActivity.open(this, i);
    }

    /** Tur cipleri: ana ekrandaki sekmeler gibi ikon + kisa yazi. */
    private void buildChips() {
        chipsRow.removeAllViews();
        final String[] cats = new String[]{"Tümü", "★ Favoriler", "📰 Haber", "⚽ Spor",
                "🎵 Müzik", "🕌 Dini", "🗑 Gizlenenler"};
        final int[] icons = new int[]{R.drawable.ic_tab_all, R.drawable.ic_fav, R.drawable.ic_list,
                R.drawable.ic_live_tv, R.drawable.ic_music, R.drawable.ic_bookmark,
                R.drawable.ic_tab_hidden};
        final String[] labels = new String[]{I18n.t(this, "Tümü"), I18n.t(this, "Favori"),
                I18n.t(this, "Haber"), I18n.t(this, "Spor"), I18n.t(this, "Müzik"),
                I18n.t(this, "Dini"), I18n.t(this, "Gizli")};
        MainUi ui = new MainUi(this);
        for (int k = 0; k < cats.length; k++) {
            final String c = cats[k];
            final String lbl = labels[k];
            LinearLayout box = ui.iconTab(icons[k], labels[k], null);
            boolean sel = c.equals(cat);
            box.setBackground(sel ? ui.accent(16) : ui.card(CARD, 16));
            for (int j = 0; j < box.getChildCount(); j++) {
                View ch = box.getChildAt(j);
                if (ch instanceof ImageView) {
                    UmayIcons.tint((ImageView) ch, sel ? Color.WHITE : MUTED);
                } else if (ch instanceof TextView) {
                    ((TextView) ch).setTextColor(sel ? Color.WHITE : MUTED);
                }
            }
            // v10.45: bu telefon 394dp geniş (520dpi). 7 çip tek satıra sığsın:
            // 74dp → 48dp, aralık 4dp. Son çip "Gizli" tam görünür, sağda az boşluk kalır.
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(44));
            lp.setMargins(0, 0, dp(4), 0);
            box.setLayoutParams(lp);
            box.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    cat = c;
                    showHidden = "🗑 Gizlenenler".equals(c);
                    buildChips();
                    refresh();
                    // v10.64: seçilen çip adı ekranda yazar.
                    Toast.makeText(RadioActivity.this, lbl, Toast.LENGTH_SHORT).show();
                }
            });
            chipsRow.addView(box);
        }
    }

    private void menu(final int i) {
        // v10.40: tarama "ölü" bulduysa istasyon gizli görünür; menüden geri açılabilir.
        final boolean dead = Prefs.radioFails(this, URLS.get(i)) >= 2;
        final boolean userHidden = Prefs.hiddenRadios(this).contains(URLS.get(i));
        final boolean hidden = dead || userHidden;
        final boolean fav = Prefs.favs(this).contains(URLS.get(i));
        final boolean mine = Prefs.hasCustomRadio(this, URLS.get(i));
        String[] items = new String[]{
                fav ? I18n.t(this, "★ Favorilerden çıkar") : I18n.t(this, "★ Favorilere ekle"),
                hidden ? I18n.t(this, "➕ Listeye geri ekle") : I18n.t(this, "🗑 Listeden gizle"),
                mine ? I18n.t(this, "🗑 Kendi listemden çıkar") : I18n.t(this, "➕ Kendi listeme ekle (kalıcı)"),
                I18n.t(this, "▶ Şimdi çal")
        };
        new AlertDialog.Builder(this).setTitle(NAMES.get(i)).setItems(items,
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == 3) { play(i); return; }
                        if (which == 2) {
                            if (mine) {
                                Prefs.removeCustomRadio(RadioActivity.this, URLS.get(i));
                                Toast.makeText(RadioActivity.this, I18n.t(RadioActivity.this, "Kendi listemden çıkarıldı"),
                                        Toast.LENGTH_SHORT).show();
                            } else {
                                Prefs.addCustomRadio(RadioActivity.this, NAMES.get(i), URLS.get(i));
                                Toast.makeText(RadioActivity.this,
                                        I18n.t(RadioActivity.this, "★ Kendi listeme eklendi — her açılışta en üstte"),
                                        Toast.LENGTH_LONG).show();
                            }
                            refresh();
                            return;
                        }
                        if (which == 0) {
                            Prefs.toggleFav(RadioActivity.this, URLS.get(i));
                            Toast.makeText(RadioActivity.this,
                                    fav ? I18n.t(RadioActivity.this, "Favorilerden çıkarıldı")
                                            : I18n.t(RadioActivity.this, "★ Favorilere eklendi"),
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            if (dead) Prefs.clearRadioFails(RadioActivity.this, URLS.get(i));
                            if (userHidden) Prefs.unhideRadio(RadioActivity.this, URLS.get(i));
                            else if (!dead) Prefs.hideRadio(RadioActivity.this, URLS.get(i));
                        }
                        refresh();
                    }
                }).show();
    }

    private void refresh() {
        shown.clear();
        java.util.Set<String> hid = Prefs.hiddenRadios(this);
        java.util.Set<String> favs = Prefs.favs(this);
        for (int i = 0; i < NAMES.size(); i++) {
            // v10.40: taramada 2 kez açılmayan istasyon da gizli sayılır.
            boolean isHidden = hid.contains(URLS.get(i))
                    || Prefs.radioFails(this, URLS.get(i)) >= 2;
            // Arama yapılırken gizli istasyonlar da sonuçta görünsün (kullanıcı arıyorsa bulmalı).
            if (showHidden != isHidden && query.length() == 0) continue;
            // internetten gelen sonuclar: isim eslesmese de gosterilir
            if (onlineUrls.contains(URLS.get(i))) { shown.add(i); continue; }
            if ("★ Favoriler".equals(cat) && !favs.contains(URLS.get(i))) continue;
            if (!"Tümü".equals(cat) && !"★ Favoriler".equals(cat) && !showHidden
                    && !cat.equals(category(NAMES.get(i)))) continue;
            if (query.length() > 0) {
                String nm = NAMES.get(i).toLowerCase(java.util.Locale.ROOT);
                String mt = META.get(i).toLowerCase(java.util.Locale.ROOT);
                String qs = query.replace(" ", "");
                nm = Lang.fold(nm); mt = Lang.fold(mt);
                boolean hit = nm.contains(query) || mt.contains(query)
                        || nm.replace(" ", "").contains(qs);   // "radyofenomen" = "Radyo Fenomen"
                if (!hit) continue;
            }
            shown.add(i);
        }
        adapter.notifyDataSetChanged();
        updateEmptyText();
        // listede yok: internette ara (en az 3 harf), ayni sorgu icin bir kez
        if (shown.isEmpty() && query.length() >= 3 && !query.equals(onlineQuery) && !onlineBusy) {
            searchOnline(query);
        }
    }

    /** Sorgunun istasyon adında KELİME BAŞINDA geçmesi (Kentville ≠ ntv). */
    private static boolean wordMatch(String name, String query) {
        String n = Lang.fold(name);
        String q = Lang.fold(query).trim();
        if (q.length() == 0) return true;
        for (String tok : q.split("\\s+")) {
            if (tok.length() == 0) continue;
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(^|[^a-z0-9])" + java.util.regex.Pattern.quote(tok))
                    .matcher(n);
            if (!m.find()) return false;
        }
        return true;
    }

    /** Arama cubuguna yazilan istasyon listede yoksa radio-browser'da arar. */
    private void searchOnline(final String q) {
        onlineQuery = q;
        onlineBusy = true;
        Toast.makeText(this, I18n.t(this, "Listede yok — internette aranıyor: ") + q,
                Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override public void run() {
                int found = 0;
                String err = null;
                try {
                    String u = "https://de1.api.radio-browser.info/json/stations/search"
                            + "?hidebroken=true&order=clickcount&reverse=true&limit=15&name="
                            + java.net.URLEncoder.encode(q, "UTF-8");
                    java.net.HttpURLConnection con =
                            (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
                    con.setConnectTimeout(8000);
                    con.setReadTimeout(8000);
                    con.setRequestProperty("User-Agent", "UMAY-MultiTV/9.17");
                    java.io.BufferedReader r = new java.io.BufferedReader(
                            new java.io.InputStreamReader(con.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    con.disconnect();
                    org.json.JSONArray arr = new org.json.JSONArray(sb.toString());
                    for (int k = 0; k < arr.length(); k++) {
                        org.json.JSONObject o = arr.getJSONObject(k);
                        String nm = o.optString("name", "").trim();
                        String su = o.optString("url_resolved", o.optString("url", "")).trim();
                        if (nm.length() == 0 || su.length() < 8) continue;
                        if (!su.startsWith("http")) continue;
                        if (URLS.contains(su)) continue;
                        // M-15: "ntv" araması "Kentville" gibi kelime ortası eşleşmeleri
                        // getiriyordu; yalnızca kelime başında eşleşen sonuçlar alınır.
                        if (!wordMatch(nm, q)) continue;
                        String cc = o.optString("country", "");
                        int br = o.optInt("bitrate", 0);
                        NAMES.add(nm);
                        META.add((cc.length() > 0 ? cc : "internet") + " · "
                                + (br > 0 ? br + " kbps" : "internet"));
                        URLS.add(su);
                        onlineUrls.add(su);
                        found++;
                        if (found >= 15) break;
                    }
                } catch (Throwable e) {
                    err = e.toString();
                }
                final int n = found;
                final String e2 = err;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        onlineBusy = false;
                        refresh();   // internet sonuclari listeye girsin
                        if (n > 0) {
                            // klavyeyi kapat: sonuclar ekranda gorunsun
                            try {
                                android.view.inputmethod.InputMethodManager im =
                                        (android.view.inputmethod.InputMethodManager)
                                                getSystemService(INPUT_METHOD_SERVICE);
                                View f = getCurrentFocus();
                                if (im != null && f != null) im.hideSoftInputFromWindow(f.getWindowToken(), 0);
                            } catch (Throwable ignored) { }
                            Toast.makeText(RadioActivity.this,
                                    I18n.t(RadioActivity.this, "İnternetten ")
                                            + n
                                            + I18n.t(RadioActivity.this, " istasyon bulundu — uzun basıp "
                                                    + "\"kendi listeme ekle\""),
                                    Toast.LENGTH_LONG).show();
                        } else if (e2 == null) {
                            Toast.makeText(RadioActivity.this,
                                    I18n.t(RadioActivity.this, "Bu istasyon zaten listende (ya da internet sonucu yok)"),
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(RadioActivity.this,
                                    I18n.t(RadioActivity.this, "İnternete ulaşılamadı: ") + e2,
                                    Toast.LENGTH_LONG).show();
                            android.util.Log.w("UMAY", "online arama hatasi: " + e2);
                        }
                    }
                });
            }
        }).start();
    }

    /** Boş liste mesajı duruma göre: arama, gizlenenler, favoriler, kategori, ülke. */
    private void updateEmptyText() {
        if (emptyRadio == null) return;
        String msg;
        if (query.length() > 0) {
            msg = I18n.t(this, "Aradığın istasyona uygun sonuç yok.\n\nAramayı kısaltmayı ya da "
                    + "harfleri kontrol etmeyi dene.");
        } else if (showHidden) {
            msg = I18n.t(this, "Gizlenen istasyon yok.\n\nListeden gizlediklerin burada görünür.");
        } else if ("★ Favoriler".equals(cat)) {
            msg = I18n.t(this, "Favori istasyon yok.\n\nBir radyoya uzun bas → ★ Favorilere ekle.");
        } else if (!"Tümü".equals(cat)) {
            msg = I18n.t(this, "Bu kategoride istasyon yok.\n\n\"Tümü\" sekmesini dene ya da "
                    + "arama kutusuna istasyon adını yaz.");
        } else if (NAMES.isEmpty()) {
            msg = I18n.t(this, "Radyo listesi boş.\n\nAyarlar → Ülke bölümünden başka bir ülke "
                    + "seçmeyi dene.");
        } else {
            msg = I18n.t(this, "Radyo bulunamadı.\n\nAramanı temizlemeyi ya da "
                    + "Ayarlar → Ülke bölümünden başka bir ülke seçmeyi deneyebilirsin.");
        }
        emptyRadio.setText(msg);
    }

    private class RadioAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return NAMES.get(shown.get(i)); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int pos, View v, ViewGroup p) {
            int i = shown.get(pos);
            LinearLayout row = new LinearLayout(RadioActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(9), dp(10), dp(9));
            row.setMinimumHeight(dp(62));
            GradientDrawable d = rounded(CARD, 16);
            d.setStroke(Math.max(1, dp(1)), MainUi.BORDER);
            row.setBackground(d);

            // Solda yuvarlak radyo ikonu.
            FrameLayout ico = new FrameLayout(RadioActivity.this);
            ico.setBackground(rounded(SOFT, 12));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(40), dp(40));
            ilp.setMargins(0, 0, dp(10), 0);
            ico.setLayoutParams(ilp);
            ImageView ri = UmayIcons.view(RadioActivity.this, R.drawable.ic_radio, 22, ACCENT);
            ico.addView(ri, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
            row.addView(ico);

            LinearLayout texts = new LinearLayout(RadioActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView n = new TextView(RadioActivity.this);
            n.setText(NAMES.get(i));
            n.setTextColor(TEXT);
            n.setTextSize(15);
            n.setSingleLine(true);
            n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            n.setTypeface(n.getTypeface(), android.graphics.Typeface.BOLD);
            TextView m = new TextView(RadioActivity.this);
            m.setText(META.get(i));
            m.setTextColor(MUTED);
            m.setTextSize(12);
            m.setSingleLine(true);
            m.setEllipsize(android.text.TextUtils.TruncateAt.END);
            texts.addView(n);
            texts.addView(m);
            row.addView(texts);

            if (Prefs.favs(RadioActivity.this).contains(URLS.get(i))) {
                ImageView st = UmayIcons.view(RadioActivity.this, R.drawable.ic_fav, 18,
                        Color.parseColor("#FACC15"));
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(22), dp(22));
                slp.setMargins(0, 0, dp(6), 0);
                row.addView(st, slp);
            }

            FrameLayout play = new FrameLayout(RadioActivity.this);
            MainUi rui = new MainUi(RadioActivity.this);
            play.setBackground(rui.accent(20));
            play.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
            ImageView pi = UmayIcons.view(RadioActivity.this, R.drawable.ic_play, 20, Color.WHITE);
            play.addView(pi, new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
            row.addView(play);
            return row;
        }
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    /** Ana ekranla aynı düğme ölçüsü: 44dp yükseklik, yazı 13sp. */
    private TextView pill(CharSequence s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(13);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setPadding(dp(12), 0, dp(12), 0);
        t.setMinHeight(dp(44));
        t.setBackground(rounded(SOFT, 16));
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
