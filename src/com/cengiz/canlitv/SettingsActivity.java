package com.cengiz.canlitv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Ayarlar: acilir pencere yerine tam sayfa. Her satirda ikon, baslik, kisa aciklama
 * ve sagda o anki deger var; satira dokununca ilgili ayar acilir.
 */
public class SettingsActivity extends Activity {

    /** Ülke satırının değeri: CountryActivity'den dönünce tazelenir. */
    private TextView countryValue;
    /** Ekranda gösterilen abonelik durumu (Play'den okununca değişirse yeniden çizilir). */
    private boolean subUiActive;

    private static final int BG = Color.parseColor("#11151C");
    private static final int CARD = Color.parseColor("#1B2230");
    private static final int ACCENT = Color.parseColor("#FF7A18");
    private static final int TEXT = Color.parseColor("#F5F7FA");
    private static final int MUTED = Color.parseColor("#9AA4B2");
    private static final int ICONBG = Color.parseColor("#2A3444");

    /**
     * v10.04 (Paket C-2): Ayarlar ekranındaki Türkçe metinlerin Almanca karşılığı.
     * Tek noktadan uygulanır (section/row), böylece 30+ çağrı tek tek değiştirilmez.
     */
    private static final java.util.Map<String, String> DE =
            new java.util.HashMap<String, String>();
    static {
        DE.put("Ayarlar", "Einstellungen");
        DE.put("‹ Geri", "‹ Zurück");
        // bölüm başlıkları
        DE.put("Reklamsız izleme", "Werbefreies Ansehen");
        DE.put("Yayın ve internet", "Streaming und Internet");
        DE.put("Kanal listesi", "Senderliste");
        DE.put("Geliştirici", "Entwickler");
        DE.put("Kayıt", "Aufn.");
        DE.put("Kayıt ve Yayın", "Aufnahme & Sendung");
        DE.put("Radyo", "Radio");
        DE.put("Hakkında", "Über die App");
        // satır başlıkları
        DE.put("Reklamsız abonelik", "Werbefreies Abo");
        DE.put("Veri göstergesi", "Datenanzeige");
        DE.put("Yayın kalitesi", "Stream-Qualität");
        DE.put("Ekonomi modu", "Sparmodus");
        DE.put("Mobil veride sadece ses", "Nur Ton im Mobilnetz");
        DE.put("Günlük veri limiti", "Tägliches Datenlimit");
        DE.put("Bugünkü kullanım", "Heutiger Verbrauch");
        DE.put("Bugünü sıfırla", "Heute zurücksetzen");
        DE.put("Listeyi düzenle", "Liste bearbeiten");
        DE.put("Bu sekmeyi sırala", "Diesen Tab sortieren");
        DE.put("Silinen / gizlenen kanallar", "Gelöschte / ausgeblendete Sender");
        DE.put("Ölü kanalları gizle", "Defekte Sender ausblenden");
        DE.put("Ölü kanalları onar", "Defekte Sender reparieren");
        DE.put("Tüm kanalları test et", "Alle Sender testen");
        DE.put("Reklam sayacım", "Mein Werbezähler");
        DE.put("Reklamları kapat", "Werbung deaktivieren");
        DE.put("Reklam teşhisi", "Werbe-Diagnose");
        DE.put("Geliştirici modu", "Entwicklermodus");
        DE.put("Reklam test modu", "Werbe-Testmodus");
        DE.put("Kendi yayın adresimi ekle", "Eigene Stream-Adresse");
        DE.put("M3U dosyasından ekle", "Aus M3U-Datei");
        DE.put("Eklediğim yayınlar", "Meine Streams");
        DE.put("Kayıtlarım", "Meine Aufnahmen");
        DE.put("Kayıt yeri", "Speicherort");
        DE.put("Program tanıtımı ve özellikleri", "App-Info und Funktionen");
        DE.put("Ne var, ne yok?", "Was gibt es?");
        DE.put("Telif / içerik bildir", "Urheberrecht / Inhalt melden");
        DE.put("Hata günlüğü", "Fehlerprotokoll");
        DE.put("Bizi değerlendir", "Bewerte uns");
        DE.put("Bize yaz · istek & öneri", "Schreib uns · Wunsch & Idee");
        DE.put("Bize yaz", "Schreib uns");
        DE.put("Gönder", "Senden");
        DE.put("Vazgeç", "Abbrechen");
        DE.put("Uygulamayı paylaş", "App teilen");
        // satır açıklamaları
        DE.put("Aylık 20 ₺ · reklam videosu ve banner gösterilmez", "20 ₺/Monat · keine Werbevideos und Banner");
        DE.put("Her ekranın altında bugün harcanan interneti gösterir", "Zeigt unten auf jedem Bildschirm den heutigen Verbrauch");
        DE.put("Kanalın çözünürlüğü · veri tüketimini belirler", "Auflösung des Senders · bestimmt den Datenverbrauch");
        DE.put("Her zaman en düşük kalite + kapakta sadece ses · en az veri", "Immer niedrigste Qualität + nur Ton im Hintergrund · minimaler Verbrauch");
        DE.put("Wi-Fi yokken görüntü inmez, sadece ses çalar (en az veri)", "Ohne WLAN kein Video, nur Ton (minimaler Verbrauch)");
        DE.put("Limit dolunca yayın açmadan önce uyarır", "Warnt vor dem Öffnen, wenn das Limit erreicht ist");
        DE.put("Sayaç her gün otomatik sıfırlanır", "Der Zähler wird täglich automatisch zurückgesetzt");
        DE.put("Çoklu seç, yukarı/aşağı taşı, numarayı değiştir, sil", "Mehrfachauswahl, verschieben, Nummer ändern, löschen");
        DE.put("Çok izlediklerini üste al · ada veya numaraya göre diz", "Meistgesehene nach oben · nach Name oder Nummer");
        DE.put("Sildiklerini buradan listeye geri ekleyebilirsin", "Gelöschte Sender hier zurück in die Liste holen");
        DE.put("3 kez açılmayan kanallar listede görünmez", "Sender, die 3-mal nicht öffnen, werden ausgeblendet");
        DE.put("Açılmayanları yeniden dener, yayını döneni listeye geri ekler", "Prüft nicht öffnende Sender erneut und holt zurückkehrende zurück");
        DE.put("Her yayını dener, açılmayanları işaretler (yavaş sürer)", "Testet jeden Stream und markiert Fehler (dauert lange)");
        DE.put("Kaç reklam gördün · tahmini kazanç (bu cihaz)", "Gesehene Werbung · geschätzter Umsatz (dieses Gerät)");
        DE.put("Bu telefonda hiç reklam gösterilmez (yalnız geliştirici cihazı)", "Keine Werbung auf diesem Gerät (nur Entwicklergerät)");
        DE.put("SDK, rıza, birim kimlikleri, son hata · para yazıyor mu?", "SDK, Einwilligung, Unit-IDs, letzter Fehler · verdient es Geld?");
        DE.put("Kapatınca bu satırlar gizlenir (reklamlar açılır)", "Beim Ausschalten werden diese Zeilen ausgeblendet (Werbung an)");
        DE.put("Kendi cihazında test reklamı · para yazmaz, hesap riski olmaz", "Testwerbung auf deinem Gerät · kein Umsatz, kein Kontorisiko");
        DE.put("M3U adresi veya kanal linki · listenin en başına gelir", "M3U- oder Kanal-Link · erscheint oben in der Liste");
        DE.put("Telefondaki .m3u listesini içe aktar", ".m3u-Liste vom Gerät importieren");
        DE.put("Eklediğin kanalları gör, listeden kaldır", "Eigene Sender ansehen und entfernen");
        DE.put("Telefona kaydettiğin yayınlar", "Auf dem Gerät gespeicherte Aufnahmen");
        DE.put("Kayıtlar nereye gidiyor?", "Wohin werden Aufnahmen gespeichert?");
        DE.put("Seçili ülkenin radyoları · ekran kapalıyken de çalar", "Radios des gewählten Landes · spielt auch bei gesperrtem Bildschirm");
        DE.put("A'dan Z'ye ne yapar, sorun olursa ne yapmalı, iletişim", "Was die App kann, Hilfe bei Problemen, Kontakt");
        DE.put("İstenen özelliklerin durumu: oldu / olmadı / neden", "Status gewünschter Funktionen: erledigt / offen / warum");
        DE.put("Yayın hakkı sende olan kanalı bildir · 24-48 saatte kaldırılır", "Sender melden, dessen Rechte du hast · Entfernung in 24-48 Std.");
        DE.put("Ne zaman ne oldu: bağlantı kopması, açılmayan kanal, çökme", "Was wann passierte: Abbrüche, nicht öffnende Sender, Abstürze");
        DE.put("Play'de puan ver · uygulama daha çok kişiye ulaşsın", "Bewerte uns im Play Store · hilf der App zu wachsen");
        DE.put("Arkadaşına gönder · Play bağlantısıyla", "An Freunde senden · mit Play-Link");
        // değerler / düğmeler
        DE.put("Açık", "An");
        DE.put("Kapalı", "Aus");
        DE.put("Yok", "Keine");
        DE.put("Etkin ✓", "Aktiv ✓");
        DE.put("20 ₺ / ay", "20 ₺ / Monat");
        DE.put("Aç ›", "Öffnen ›");
        DE.put("Onar ›", "Reparieren ›");
        DE.put("Başlat ›", "Starten ›");
        DE.put("Ekle ›", "Hinzufügen ›");
        DE.put("İçe aktar ›", "Importieren ›");
        DE.put("Yönet ›", "Verwalten ›");
        DE.put("Oku ›", "Lesen ›");
        DE.put("Bildir ›", "Melden ›");
        DE.put("Paylaş ›", "Teilen ›");
    }

    /** Almanca seçiliyse metni sözlükten çevirir; yoksa aynen döndürür. */
    private String de(String s) {
        if (s == null) return s;
        String l = Prefs.uiLang(this);
        if ("tr".equals(l)) return s;
        // v10.04 (Paket C-3): 8 dilin tamamı assets/i18n.tsv tablosundan gelir.
        String v = I18n.s(this, s);
        if (v != null) return v;
        // Tabloda olmayan metinler için eski Almanca sözlük yedek olarak kalır.
        if ("de".equals(l)) {
            String d = DE.get(s);
            if (d != null) return d;
        }
        return s;
    }

    private static final int REQ_M3U = 1001;
    private static final String LEGAL_MAIL = "cengizkilic1980@gmail.com";

    private LinearLayout body;
    private ProgressDialog scan;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(18));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView back = chip(de("‹ Geri"));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        head.addView(back);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(12), 0, 0, 0);
        TextView t = new TextView(this);
        t.setText(de("Ayarlar"));
        t.setTextColor(TEXT);
        t.setTextSize(21);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        TextView sub = new TextView(this);
        sub.setText(de("Sürüm ") + version() + de(" · dokunduğun satır açılır"));
        sub.setTextColor(MUTED);
        sub.setTextSize(10);
        titles.addView(t);
        titles.addView(sub);
        // Gizli geliştirici modu: "Ayarlar" başlığına 5 kez dokun (kullanıcı bilmez).
        t.setOnClickListener(new View.OnClickListener() {
            private int n = 0;
            private long last = 0L;
            @Override public void onClick(View v) {
                long now = System.currentTimeMillis();
                if (now - last > 3000L) n = 0;
                last = now;
                if (++n < 5) return;
                n = 0;
                if (Prefs.ownerMode(SettingsActivity.this)) return;   // zaten açık
                Prefs.setOwnerMode(SettingsActivity.this, true);
                render();
                Toast.makeText(SettingsActivity.this,
                        "Geliştirici modu açıldı · reklam sayacı ve teşhis göründü",
                        Toast.LENGTH_LONG).show();
            }
        });
        head.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(head);

        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(10), 0, 0);
        root.addView(body);

        scroll.addView(root);
        AdManager.wrap(this, scroll);

        // durum cubugunun altindan basla (edge-to-edge)
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
                v.setPadding(dp(12), dp(12) + insets.getSystemWindowInsetTop(), dp(12), dp(18));
                return insets;
            }
        });
        render();
    }

    private void render() {
        body.removeAllViews();

        // v10.20: reklamsız abonelik KALDIRILDI (karar: tek gelir kanalı reklam).
        // Satın alma girişi yok, abonelik Play'den de okunmuyor; reklamsız süre
        // yalnız ödüllü reklamla (🎁 15 dk) kazanılıyor.

        long used = Prefs.todayBytes(this);
        int lim = Prefs.limitMb(this);
        int pref = Prefs.maxHeight(this);

        // --- ozet karti ---
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackground(rounded(ICONBG, 14));
        TextView c1 = new TextView(this);
        // v10.48: ana ekrandaki gibi TV + radyo ayrımı.
        long tvB = Prefs.todayTvBytes(this);
        long rdB = Prefs.todayRadioBytes(this);
        c1.setText(de("Bugün ") + Net.mb(used) + de(" internet harcandı")
                + ((tvB + rdB) > 0
                    ? "\n📺 " + Net.mb(tvB) + " + 📻 " + Net.mb(rdB)
                    : ""));
        c1.setTextColor(TEXT);
        c1.setTextSize(13);
        c1.setTypeface(c1.getTypeface(), android.graphics.Typeface.BOLD);
        card.addView(c1);
        TextView c2 = new TextView(this);
        c2.setText(de("Kalite: ") + QualityDialog.label(this)
                + (lim > 0 ? de("  ·  Limit: ") + lim + de(" MB/gün") : de("  ·  Limit yok"))
                + de("\nTahmini tüketim: 360p saatte ~300 MB, 720p saatte ~1,2 GB. "
                        + "Sayaç yalnız yayın verisini ölçer (reklamlar hariç)."));
        c2.setTextColor(MUTED);
        c2.setTextSize(10);
        c2.setPadding(0, dp(3), 0, 0);
        card.addView(c2);
        body.addView(card, marginBottom(10));

        // veri gostergesi: her ekranin altinda bugunku kullanim yazsin mi?
        row("📶", "Veri göstergesi",
                "Her ekranın altında bugün harcanan interneti gösterir",
                Prefs.showUsage(this) ? "Açık" : "Kapalı",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setShowUsage(SettingsActivity.this, !Prefs.showUsage(SettingsActivity.this));
                        recreate();
                    }
                });

        // --- P0-4: üyelik sistemi kaldırıldı (v9.21) ---

        // --- genel: ulke + dil ---
        section(Lang.t(this, "general"));
        countryValue = row("🌍", Lang.t(this, "country"), Lang.t(this, "country_sub"),
                Countries.flag(Prefs.country(this)) + " " + Countries.name(Prefs.country(this), false),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, CountryActivity.class));
                    }
                });
        row("🗣", Lang.t(this, "language"), Lang.t(this, "app_language"),
                Lang.name(Prefs.uiLang(this)), new View.OnClickListener() {
                    @Override public void onClick(View v) { langDialog(); }
                });
        // v10.17: AdMob "iptal bağlantısı" uyarısı — AB/AEA kullanıcısı reklam iznini
        // buradan geri alabilir (UMP gizlilik seçenekleri formu).
        row("🔒", "Reklam gizlilik tercihleri",
                "Reklam kişiselleştirme iznini değiştir · AB/AEA kullanıcıları",
                AdManager.hasPrivacyOptions(this) ? "Açık" : "Bu bölgede gerekli değil",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (AdManager.hasPrivacyOptions(SettingsActivity.this)) {
                            AdManager.showPrivacyOptions(SettingsActivity.this);
                        } else {
                            Toast.makeText(SettingsActivity.this,
                                    "Bu bölgede rıza formu gerekli değil",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        // --- yayin ve internet ---
        section("Yayın ve internet");
        row("🎚", "Yayın kalitesi", "Kanalın çözünürlüğü · veri tüketimini belirler",
                QualityDialog.label(this), new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        QualityDialog.show(SettingsActivity.this, new Runnable() {
                            @Override public void run() { render(); }
                        });
                    }
                });
        // MP-14: "Kapalı: kanalın en iyi kalitesi" yanlıştı — kalite 360p olabiliyor.
        // Tasarruf artık doğrudan kalite tercihini gösteriyor.
        row("💾", "Veri tasarrufu", pref < 0
                        ? de("Açık: bütün yayınlar en düşük çözünürlükte açılır")
                        : de("Kapalı: seçili kalite kullanılıyor (") + QualityDialog.label(this) + ")",
                pref < 0 ? "Açık" : "Kapalı", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setDataSaver(SettingsActivity.this, !Prefs.dataSaver(SettingsActivity.this));
                        render();
                    }
                });
        row("🪙", "Ekonomi modu",
                "Her zaman en düşük kalite + kapakta sadece ses · en az veri",
                Prefs.economy(this) ? "Açık" : "Kapalı", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setEconomy(SettingsActivity.this, !Prefs.economy(SettingsActivity.this));
                        render();
                    }
                });
        row("🎧", "Mobil veride sadece ses",
                "Wi-Fi yokken görüntü inmez, sadece ses çalar (en az veri)",
                Prefs.audioOnlyMobile(this) ? "Açık" : "Kapalı",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setAudioOnlyMobile(SettingsActivity.this,
                                !Prefs.audioOnlyMobile(SettingsActivity.this));
                        render();
                    }
                });
        row("📶", "Günlük veri limiti",
                "Limit dolunca yayın açmadan önce uyarır",
                lim == 0 ? "Yok" : lim + " MB", new View.OnClickListener() {
                    @Override public void onClick(View v) { askLimit(); }
                });
        row("📊", "Bugünkü kullanım", "Sayaç her gün otomatik sıfırlanır",
                Net.mb(used), new View.OnClickListener() {
                    @Override public void onClick(View v) { usageDialog(); }
                });

        // --- kanal listesi ---
        section("Kanal listesi");
        row("✏️", "Listeyi düzenle",
                "Çoklu seç, yukarı/aşağı taşı, numarayı değiştir, sil",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { openMain("edit", true); }
                });
        row("⇅", "Bu sekmeyi sırala",
                "Çok izlediklerini üste al · ada veya numaraya göre diz",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { openMain("sort", true); }
                });
        row("🗑", "Silinen / gizlenen kanallar",
                "Sildiklerini buradan listeye geri ekleyebilirsin",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { openMain("tab", "🗑 Gizlenenler"); }
                });
        row("🩺", "Ölü kanalları gizle",
                "3 kez açılmayan kanallar listede görünmez",
                Prefs.hideDead(this) ? "Açık" : "Kapalı", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setHideDead(SettingsActivity.this, !Prefs.hideDead(SettingsActivity.this));
                        render();
                    }
                });
        row("🧰", "Ölü kanalları onar",
                "Açılmayanları yeniden dener, yayını döneni listeye geri ekler",
                "Onar ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { repair(); }
                });
        row("🧪", "Tüm kanalları test et",
                "Her yayını dener, açılmayanları işaretler (yavaş sürer)",
                "Başlat ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { healthScan(); }
                });
        // --- geliştirici (sahip) modu: kullanıcıya GÖSTERİLMEZ ---
        // Reklam sayacı, test modu ve "reklamları kapat" yalnız bu telefonda, gizli
        // mod açıkken görünür. Play'den indiren kullanıcı bu satırları görmez.
        if (Prefs.ownerMode(this)) {
            section("Geliştirici");
            row("💰", "Reklam sayacım",
                    "Kaç reklam gördün · tahmini kazanç (bu cihaz)",
                    AdStats.shortText(this), new View.OnClickListener() {
                        @Override public void onClick(View v) { adStatsDialog(); }
                    });
            row("🚫", "Reklamları kapat",
                    "Bu telefonda hiç reklam gösterilmez (yalnız geliştirici cihazı)",
                    Prefs.adsOff(this) ? "Kapalı" : "Açık", new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            boolean yeni = !Prefs.adsOff(SettingsActivity.this);
                            AdManager.setAdsOff(SettingsActivity.this, yeni);
                            // Reklamlar yeniden açılınca SDK'yı (ve rıza akışını) baştan
                            // başlat: aksi halde süreç "kapalı" halinde kilitli kalıyor
                            // ve reklam hiç yüklenmiyordu (uygulama yeniden açılana kadar).
                            AdManager.resetForTestMode();
                            if (!yeni) AdManager.init(SettingsActivity.this);
                            Toast.makeText(SettingsActivity.this,
                                    yeni ? "Reklamlar kapatıldı · bu cihazda hiç reklam çıkmaz"
                                            : "Reklamlar açıldı",
                                    Toast.LENGTH_LONG).show();
                            recreate();
                        }
                    });
            row("🩺", "Reklam teşhisi",
                    "SDK, rıza, birim kimlikleri, son hata · para yazıyor mu?",
                    "Aç ›", new View.OnClickListener() {
                        @Override public void onClick(View v) { adDiagnosticsDialog(); }
                    });
            row("🔒", "Geliştirici modu",
                    "Kapatınca bu satırlar gizlenir (reklamlar açılır)",
                    "Açık", new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            Prefs.setOwnerMode(SettingsActivity.this, false);
                            AdManager.setAdsOff(SettingsActivity.this, false);
                            render();
                            toast(de("Geliştirici modu kapatıldı · reklamlar açık"));
                        }
                    });
        }
        // PDF-06: test modu yayinlanan APK'da gorunmez (yalniz debug derlemede).
        // Metot uzerinden bakiliyor ki derleyici blogu tamamen atmasin (surum denetimi
        // sinif sayisini karsilastiriyor; atilan blok "kod kaybi" gibi gorunuyordu).
        if (adTestUiVisible()) {
            row("🧪", "Reklam test modu",
                    "Kendi cihazında test reklamı · para yazmaz, hesap riski olmaz",
                    Prefs.adTestMode(this) ? "Açık" : "Kapalı", new View.OnClickListener() {
                        @Override public void onClick(View v) { adTestDialog(); }
                    });
        }

        // v10.51: kendi yayın adresi ekleme YALNIZ sahibin telefonunda görünür.
        // İndiren kullanıcı kendi listesini ekleyemez; ülke listeleri kullanılır.
        if (Prefs.ownerMode(this)) {
        // #102: kullanıcının kendi kanalları (M3U adresi veya dosyadan)
        row("➕", "Kendi yayın adresimi ekle",
                "M3U adresi veya kanal linki · listenin en başına gelir",
                "Ekle ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { addCustomChannel(); }
                });
        row("📄", "M3U dosyasından ekle",
                "Telefondaki .m3u listesini içe aktar",
                "İçe aktar ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { importM3u(); }
                });
        row("🗂", "Eklediğim yayınlar",
                "Eklediğin kanalları gör, listeden kaldır",
                "Yönet ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { manageCustom(); }
                });
        }

        // --- kayit ---
        section("Kayıt ve Yayın");
        row("🎬", "Kayıtlarım", "Telefona kaydettiğin yayınlar",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, RecordingsActivity.class));
                    }
                });
        row("📁", "Kayıt yeri", "Kayıtlar nereye gidiyor?",
                "Movies/TV-Kayitlari", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        new AlertDialog.Builder(SettingsActivity.this)
                                .setTitle(de("Kayıtlar nereye gidiyor?"))
                                .setMessage(de("Kayıtlar galeride:\n\nMovies / TV-Kayitlari\n\nDosya biçimi .ts (ses + görüntü birlikte).\nUygulama içinden: Ayarlar → Kayıtlarım"))
                                .setPositiveButton("Tamam", null).show();
                    }
                });

        // --- radyo ---
        section("Radyo");
        row("📻", "Radyo", "Seçili ülkenin radyoları · ekran kapalıyken de çalar",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, RadioActivity.class));
                    }
                });

        // --- hakkinda ---
        section("Hakkında");
        row("📖", "Program tanıtımı ve özellikleri",
                "A'dan Z'ye ne yapar, sorun olursa ne yapmalı, iletişim",
                "Oku ›", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new android.content.Intent(SettingsActivity.this,
                                AboutActivity.class));
                    }
                });
        row("ℹ️", "Ne var, ne yok?", "İstenen özelliklerin durumu: oldu / olmadı / neden",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, StatusActivity.class));
                    }
                });
        row("©", "Telif / içerik bildir",
                "Yayın hakkı sende olan kanalı bildir · 24-48 saatte kaldırılır",
                "Bildir ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { copyrightDialog(); }
                });
        // v10.31: uygulama içi güncelleme — yeni sürüm varsa Play sayfasını açar.
        // v10.77: satır her zaman görünür. Play paketinde kurulum izni olmadığı için
        // Update.downloadAndInstall doğrudan mağaza sayfasına gider.
        row("🔄", de("Güncelleme denetle"),
                de("Yeni sürüm varsa Play sayfasını açar"),
                "Denetle ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { checkUpdate(); }
                });
        TextView verRow = row("📱", de("Sürüm ") + version(), "UMAY Multi TV", "Ayrıntı ›",
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle(de("UMAY Multi TV"))
                        .setMessage(String.format(java.util.Locale.ROOT,
                                de("Sürüm %s\n\nCanlı TV + radyo.\nYayınlar halka açık kaynaklardan gelir; kanallar zaman zaman yayınını kaldırabilir."),
                                version())
                                + (Prefs.ownerMode(SettingsActivity.this)
                                        ? "\n\n" + de("Geliştirici modu: AÇIK (kapatmak için bu satıra uzun bas)")
                                        : ""))
                        .setPositiveButton("Tamam", null).show();
            }
        });
        int freeLeft = AdManager.adFreeMinutesLeft(this);
        row("📢", "Reklamlar",
                freeLeft > 0
                        ? "Reklamsız sürüyor · " + freeLeft + " dakika kaldı"
                        : "Banner her zaman · 15 dakikada bir ve her 3 kanal değişiminde reklam",
                freeLeft > 0 ? (freeLeft + " dk") : "Reklamsız ›",
                new View.OnClickListener() {
                    @Override public void onClick(View v) { adDialog(); }
                });
        // v10.18: reklam tanılama — birim listeleri, rıza, hazır reklamlar ve son 50 olay.
        row("🔧", de("Reklam tanılama"),
                de("Hangi birim doldu/boş döndü · son 50 reklam olayı"),
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { adDiagnosticsDialog(); }
                });
        row("🐞", "Hata günlüğü",
                "Ne zaman ne oldu: bağlantı kopması, açılmayan kanal, çökme",
                "Aç ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { errorLogDialog(); }
                });
        row("⭐", "Bizi değerlendir",
                "Play'de puan ver · uygulama daha çok kişiye ulaşsın",
                "Play ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { openStore(); }
                });
        // v10.24: kullanıcı isteği/önerisi doğrudan e-posta ile bize düşsün.
        row("💬", "Bize yaz · istek & öneri",
                "Kanal isteği, öneri veya şikâyet · mesajın e-posta olarak bize gider",
                "Yaz ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { writeUs(); }
                });
        row("📤", "Uygulamayı paylaş",
                "Arkadaşına gönder · Play bağlantısıyla",
                "Paylaş ›", new View.OnClickListener() {
                    @Override public void onClick(View v) { shareApp(); }
                });
    }

    /**
     * Hata günlüğü: cihazda biriken olaylar (açılış, bağlantı kopması, ölü kanal,
     * oynatıcı hata kodu, reklam yükleme hatası) zaman damgasıyla okunur.
     */
    private void errorLogDialog() {
        final String log = CrashLog.report(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(8), dp(14), 0);

        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText(wrapLog(log));
        tv.setTextSize(10);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        tv.setHorizontallyScrolling(false);
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(tv);
        box.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300)));
        // En yeni olay en altta: pencere açılınca sona kaydır.
        sv.post(new Runnable() {
            @Override public void run() { sv.fullScroll(android.view.View.FOCUS_DOWN); }
        });

        final android.widget.TextView auto = new android.widget.TextView(this);
        auto.setTextSize(11);
        auto.setTextColor(ACCENT);
        auto.setPadding(0, dp(10), 0, dp(6));
        auto.setText(autoLogLabel());

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(de("Hata günlüğü"))
                .setView(box)
                .setNegativeButton("Kapat", null)
                .create();
        auto.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean yeni = !Prefs.autoLogSend(SettingsActivity.this);
                Prefs.setAutoLogSend(SettingsActivity.this, yeni);
                auto.setText(autoLogLabel());
                if (yeni) {
                    Prefs.setLastLogUpload(SettingsActivity.this, 0L);
                    CrashLog.uploadIfDue(SettingsActivity.this);
                    toast(de("Açık · günde bir kez hata günlüğü sunucuya gönderilecek"));
                } else {
                    toast(de("Kapalı · günlük yalnız bu telefonda kalır"));
                }
            }
        });
        box.addView(auto);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView bSend = chip("📧 Gönder");
        bSend.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                mailCrash(CrashLog.report(SettingsActivity.this));
            }
        });
        TextView bClear = chip("Temizle");
        bClear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                CrashLog.clear(SettingsActivity.this);
                CrashLog.clearEvents(SettingsActivity.this);
                toast(de("Hata günlüğü temizlendi"));
                dlg.dismiss();
            }
        });
        btns.addView(bSend);
        btns.addView(bClear);
        box.addView(btns);

        dlg.show();
    }

    /** Cihazda kayitli hata logunu paylasir (WhatsApp/mail ile gonderilebilir). */
    private void shareCrash() {
        final String log = CrashLog.report(this);
        new AlertDialog.Builder(this)
                .setTitle(de("Hata kaydı"))
                .setMessage(String.format(java.util.Locale.ROOT,
                        de("Uygulama sürümü, cihaz bilgisi ve son bağlantı hataları hazır.\n\nE-posta ile gönderirsen doğrudan bana ulaşır; istersen WhatsApp/mesajla da paylaşabilirsin.\n\nKayıt: %d karakter"),
                        Math.min(log.length(), 6000)))
                .setPositiveButton(de("📧 E-posta"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { mailCrash(log); }
                })
                .setNeutralButton(de("Paylaş"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { shareText(log); }
                })
                .setNegativeButton("Kapat", null).show();
    }

    /** Hata kaydını destek e-postasına gönderir (kullanıcı sadece Gönder'e basar). */
    private void mailCrash(String log) {
        try {
            String subject = "UMAY Multi TV hata kaydı · sürüm " + version();
            // Gmail EXTRA_SUBJECT'i yok sayıyor: konu/gövde mailto adresinde gider.
            Intent i = new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:"
                    + Ads.SUPPORT_EMAIL
                    + "?subject=" + android.net.Uri.encode(subject)
                    + "&body=" + android.net.Uri.encode(log)));
            i.putExtra(Intent.EXTRA_EMAIL, new String[]{Ads.SUPPORT_EMAIL});
            i.putExtra(Intent.EXTRA_SUBJECT, subject);
            i.putExtra(Intent.EXTRA_TEXT, log);
            startActivity(Intent.createChooser(i, "E-posta ile gönder"));
        } catch (Throwable t) {
            shareText(log);
        }
    }

    private void shareText(String log) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "UMAY Multi TV hata kaydı · sürüm " + version());
        i.putExtra(Intent.EXTRA_TEXT, log);
        startActivity(Intent.createChooser(i, "Hata kaydını paylaş"));
    }

    /** Reklam bilgisi + odullu "60 dk reklamsiz" + uyelik kisayolu. */
    private void adDialog() {
        int left = AdManager.adFreeMinutesLeft(this);
        String msg = "Reklamlar şuralarda: listelerin altında küçük bir banner (her zaman görünür), "
                + "izlerken 15 dakikada bir ve her 3 kanal değişiminde bir geçiş reklamı.\n\n"
                + "Kanal başına ayrı reklamsız süre yok; süre uygulama genelidir."
                + (left > 0 ? "\n\nŞu an reklamsız: " + left + " dakika kaldı." : "")
                + "\n\nİstersen kısa bir video izleyip " + Ads.REWARD_MINUTES
                + " dakika reklamsız izleyebilirsin.\n\n"
                + "Üyelik gerekmez: hiçbir özellik için giriş istemiyoruz.";
        new AlertDialog.Builder(this)
                .setTitle(de("Reklamlar ve üyelik"))
                .setMessage(msg)
                .setPositiveButton(String.format(java.util.Locale.ROOT, de("🎬 %d dk reklamsız"), Ads.REWARD_MINUTES),
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { watchRewarded(); }
                        })
                .setNegativeButton("Kapat", null).show();
    }

    private void watchRewarded() {
        if (AdManager.isAdFree(this)) {
            toast("Zaten reklamsız: " + AdManager.adFreeMinutesLeft(this) + " dakika kaldı");
            return;
        }
        AdManager.showRewarded(this, new Runnable() {
            @Override public void run() {
                toast("Teşekkürler! " + Ads.REWARD_MINUTES + " dakika reklamsız.");
                recreate();
            }
        }, new Runnable() {
            @Override public void run() {
                toast(de("Reklam henüz hazır değil, birkaç saniye sonra tekrar dene."));
            }
        });
    }

    /** #100: telif / içerik kaldırma bildirimi (24-48 saat süreç). */
    private void copyrightDialog() {
        new AlertDialog.Builder(this)
                .setTitle(de("Telif / içerik bildirimi"))
                .setMessage(String.format(java.util.Locale.ROOT,
                        de("Bir kanalın yayın haklarına sahipsen ve listeden kaldırılmasını\nistiyorsan bize yaz.\n\n• Kanallar halka açık yayın adreslerinden listelenir; uygulama yayını barındırmaz.\n• Bildirimden sonra en geç 24-48 saat içinde ilgili kanal listeden kaldırılır.\n• E-postaya kanal adı + yayın adresi + hak sahipliği bilgisini ekle.\n\n%s"),
                        LEGAL_MAIL))
                .setPositiveButton(de("E-posta gönder"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { mailLegal(); }
                })
                .setNeutralButton(de("Adresi kopyala"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                getSystemService(CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(
                                android.content.ClipData.newPlainText("e-posta", LEGAL_MAIL));
                        toast("Kopyalandı: " + LEGAL_MAIL);
                    }
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    private void mailLegal() {
        String subject = "UMAY Multi TV — Telif / içerik bildirimi";
        String body = "Kanal adı:\nYayın adresi:\nHak sahipliği:\n\nKanalın listeden kaldırılmasını talep ediyorum.";
        Intent i = new Intent(Intent.ACTION_SENDTO,
                android.net.Uri.parse("mailto:" + LEGAL_MAIL
                        + "?subject=" + android.net.Uri.encode(subject)
                        + "&body=" + android.net.Uri.encode(body)));
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.putExtra(Intent.EXTRA_TEXT, body);
        try {
            startActivity(i);
        } catch (Exception e) {
            toast("E-posta uygulaması bulunamadı. Adres: " + LEGAL_MAIL);
        }
    }

    /** #102: tek kanal (M3U adresi) ekleme. */
    private void addCustomChannel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), 0);

        final EditText name = new EditText(this);
        name.setHint(de("Kanal adı (örn: Kendi kanalım)"));
        name.setSingleLine(true);
        box.addView(name);

        final EditText url = new EditText(this);
        url.setHint(de("https://... .m3u8"));
        url.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        url.setSingleLine(true);
        box.addView(url);

        TextView note = new TextView(this);
        note.setText(de("Adres .m3u/.m3u8 listesi veya tek bir yayın linki olabilir. Eklediğin kanal listenin en başında görünür. Kaldırmak için:\nAyarlar → Eklediğim yayınlar."));
        note.setTextColor(MUTED);
        note.setTextSize(10);
        note.setPadding(0, dp(6), 0, 0);
        box.addView(note);

        new AlertDialog.Builder(this)
                .setTitle(de("Kendi yayın adresimi ekle"))
                .setView(box)
                .setPositiveButton("Ekle", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String u = url.getText().toString().trim();
                        if (!u.startsWith("http")) {
                            toast(de("Adres http:// veya https:// ile başlamalı"));
                            return;
                        }
                        Prefs.addCustomTv(SettingsActivity.this,
                                name.getText().toString().trim(), u);
                        ChannelRepo.reload(SettingsActivity.this);
                        toast(de("Kanal eklendi · listenin başında"));
                    }
                })
                .setNegativeButton(de("Vazgeç"), null)
                .show();
    }

    /** #102: eklenen kanalları listele / kaldır. */
    private void manageCustom() {
        final java.util.List<String[]> mine = Prefs.customTv(this);
        if (mine.isEmpty()) {
            toast(de("Henüz kendi kanalın yok. \"Kendi yayın adresimi ekle\" ile başla."));
            return;
        }
        final String[] names = new String[mine.size()];
        for (int i = 0; i < mine.size(); i++) names[i] = mine.get(i)[0] + "\n" + mine.get(i)[1];
        new AlertDialog.Builder(this)
                .setTitle(String.format(java.util.Locale.ROOT, de("Eklediğim yayınlar (%d)"), mine.size()))
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, final int which) {
                        new AlertDialog.Builder(SettingsActivity.this)
                                .setTitle(mine.get(which)[0])
                                .setMessage(de("Bu kanalı kendi listenden kaldıralım mı?"))
                                .setPositiveButton(de("Kaldır"), new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dd, int w) {
                                        Prefs.removeCustomTv(SettingsActivity.this, mine.get(which)[1]);
                                        ChannelRepo.reload(SettingsActivity.this);
                                        render();
                                        toast(de("Kaldırıldı"));
                                    }
                                })
                                .setNegativeButton(de("Vazgeç"), null).show();
                    }
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    /** #102: telefondaki .m3u dosyasından toplu içe aktarma. */
    private void importM3u() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_M3U);
        } catch (Exception e) {
            toast(de("Dosya seçici açılamadı"));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_M3U || res != RESULT_OK || data == null || data.getData() == null) return;
        final android.net.Uri uri = data.getData();
        toast(de("Liste okunuyor…"));
        new Thread(new Runnable() {
            @Override public void run() {
                int added = 0;
                try {
                    java.io.BufferedReader r = new java.io.BufferedReader(
                            new java.io.InputStreamReader(getContentResolver().openInputStream(uri), "UTF-8"));
                    String line, name = null;
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (line.length() == 0) continue;
                        if (line.startsWith("#EXTINF")) {
                            int comma = line.lastIndexOf(',');
                            name = comma >= 0 ? line.substring(comma + 1).trim() : "Kanal";
                        } else if (!line.startsWith("#") && line.startsWith("http")) {
                            Prefs.addCustomTv(SettingsActivity.this,
                                    name == null || name.length() == 0 ? "Kendi kanalım" : name, line);
                            added++;
                            name = null;
                        }
                    }
                    r.close();
                } catch (Exception ignored) { }
                final int n = added;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        ChannelRepo.reload(SettingsActivity.this);
                        toast(n == 0 ? "Listede uygun kanal bulunamadı"
                                : n + " kanal eklendi · listenin başında");
                    }
                });
            }
        }, "m3u-import").start();
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show();
    }

    /** Arayuz dili secimi. */
    private void langDialog() {
        final String[] names = new String[Lang.CODES.length];
        int cur = 0;
        for (int i = 0; i < Lang.CODES.length; i++) {
            names[i] = Lang.name(Lang.CODES[i]);
            if (Lang.CODES[i].equals(Prefs.uiLang(this))) cur = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(de("Dil / Language"))
                .setSingleChoiceItems(names, cur, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        Prefs.setUiLang(SettingsActivity.this, Lang.CODES[which]);
                        d.dismiss();
                        recreate();
                    }
                })
                .setNegativeButton("✕", null)
                .show();
    }

    /** Play magaza sayfasini acar (market://, yoksa web). */
    private void openStore() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse("market://details?id=" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://play.google.com/store/apps/details?id="
                                + getPackageName())));
            } catch (Exception e2) {
                Toast.makeText(this, de("Play Store açılamadı"), Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * v10.24: "Bize yaz" — kullanıcı uygulamanın içinde yazar, mesaj e-posta
     * olarak cengizkilic1980@gmail.com adresine gider. Cihaz/sürüm bilgisi
     * otomatik eklenir ki "hangi telefonda, hangi sürümde" sorusu sorulmasın.
     */
    private void writeUs() {
        final EditText msg = new EditText(this);
        msg.setHint(de("Kanal isteği, öneri ya da sorun…"));
        msg.setMinLines(4);
        msg.setGravity(Gravity.TOP | Gravity.START);
        msg.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));

        new AlertDialog.Builder(this)
                .setTitle(de("Bize yaz"))
                .setMessage(de("Mesajın " + Ads.SUPPORT_EMAIL + " adresine gider. İstersen telefon "
                        + "modelini ve istediğin kanalı yaz; cihaz bilgisi otomatik eklenir."))
                .setView(msg)
                .setPositiveButton(de("Gönder"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        sendUserMessage(msg.getText().toString());
                    }
                })
                .setNegativeButton(de("Vazgeç"), null)
                .show();
    }

    private void sendUserMessage(String text) {
        String body = text == null ? "" : text.trim();
        if (body.length() < 3) {
            toast(de("Birkaç kelime yaz, sonra Gönder'e bas."));
            return;
        }
        String ver = "?";
        try {
            ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) { }
        body += "\n\n---\nSürüm: " + ver
                + "\nCihaz: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                + " · Android " + android.os.Build.VERSION.RELEASE
                + "\nÜlke listesi: " + Prefs.country(this);

        // v10.29: Gmail, ACTION_SENDTO'da EXTRA_SUBJECT/EXTRA_TEXT'i yok sayıyordu
        // (giden posta boş konu + boş gövdeyle düşüyordu). Konu ve gövde artık
        // mailto adresinin kendisine yazılıyor; extras geriye dönük olarak duruyor.
        String subject = "UMAY Multi TV · istek / öneri";
        Intent mail = new Intent(Intent.ACTION_SENDTO,
                android.net.Uri.parse("mailto:" + Ads.SUPPORT_EMAIL
                        + "?subject=" + android.net.Uri.encode(subject)
                        + "&body=" + android.net.Uri.encode(body)));
        mail.putExtra(Intent.EXTRA_SUBJECT, subject);
        mail.putExtra(Intent.EXTRA_TEXT, body);
        try {
            startActivity(mail);
        } catch (Exception e) {
            // Cihazda e-posta uygulaması yoksa: metni paylaşacak herhangi bir uygulama.
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_EMAIL, new String[]{Ads.SUPPORT_EMAIL});
            send.putExtra(Intent.EXTRA_SUBJECT, "UMAY Multi TV · istek / öneri");
            send.putExtra(Intent.EXTRA_TEXT, body);
            try {
                startActivity(Intent.createChooser(send, de("Mesajı gönder")));
            } catch (Exception e2) {
                toast(de("E-posta uygulaması bulunamadı"));
            }
        }
    }

    /** Uygulamayi Play baglantisiyla paylasir. */
    private void shareApp() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        int tv = ChannelRepo.all(this).size();
        i.putExtra(Intent.EXTRA_TEXT, "UMAY Multi TV — " + tv + " canlı TV kanalı ve radyo:\n"
                + "https://play.google.com/store/apps/details?id=" + getPackageName());
        try {
            startActivity(Intent.createChooser(i, "Uygulamayı paylaş"));
        } catch (Exception ignored) { }
    }

    private void usageDialog() {
        long used = Prefs.todayBytes(this);
        new AlertDialog.Builder(this)
                .setTitle(de("Bugünkü kullanım"))
                .setMessage(de("Bugün: ") + Net.mb(used)
                        + de("\nKalite: ") + QualityDialog.label(this)
                        + de("\n\nSayaç her gece otomatik sıfırlanır."))
                .setPositiveButton(de("Bugünü sıfırla"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Prefs.resetToday(SettingsActivity.this);
                        render();
                    }
                })
                .setNeutralButton(de("Tüm sayaçları sıfırla"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Prefs.resetAllUsage(SettingsActivity.this);
                        render();
                        Toast.makeText(SettingsActivity.this, de("Sayaçlar sıfırlandı"), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Kapat", null).show();
    }

    private void askLimit() {
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setHint(de("örn: 2000 (0 = sınırsız)"));
        et.setText(String.valueOf(Prefs.limitMb(this)));
        new AlertDialog.Builder(this)
                .setTitle(de("Günlük mobil veri limiti (MB)"))
                .setMessage(de("Limit dolunca kanal açmadan önce uyarı verir."))
                .setView(et)
                .setPositiveButton(I18n.t(this, "Kaydet"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        try {
                            Prefs.setLimitMb(SettingsActivity.this,
                                    Integer.parseInt(et.getText().toString().trim()));
                        } catch (Exception e) {
                            Prefs.setLimitMb(SettingsActivity.this, 0);
                        }
                        render();
                    }
                }).setNegativeButton(de("Vazgeç"), null).show();
    }

    private void repair() {
        scan = new ProgressDialog(this);
        scan.setMessage(de("Ölü kanallar yeniden deneniyor…"));
        scan.setCancelable(false);
        scan.show();
        Repair.run(this, new Repair.Callback() {
            @Override public void done(final int tested, final int revived) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (scan != null && scan.isShowing()) scan.dismiss();
                        render();
                        String msg = tested == 0
                                ? "Onarılacak ölü kanal yok — hepsi sağlam görünüyor."
                                : tested + " ölü kanal denendi, " + revived + " tanesi geri geldi.";
                        Toast.makeText(SettingsActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void adStatsDialog() {
        new AlertDialog.Builder(this)
                .setTitle(de("Reklam sayacım (tahmini)"))
                .setMessage(AdStats.summary(this))
                .setPositiveButton("Kapat", null)
                .setNeutralButton("Sıfırla", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        AdStats.reset(SettingsActivity.this);
                        render();
                    }
                }).show();
    }

    // v10.20: subscriptionDialog() kaldırıldı — abonelik satışı yok, Play Billing
    // kütüphanesi de bağımlılıklardan çıkarıldı (mağazada "uygulama içi satın alma" görünmesin).

    /**
     * AdMob test cihazı: reklam kimliğini gösterir, tek dokunuşla test modunu açar.
     * Test modunda reklamlar açılır ve ödüller tetiklenir; gelir yazmaz, geçersiz trafik riski olmaz.
     */
    private void adTestDialog() {
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(de("Reklam test modu"))
                .setMessage(de("Reklam kimliği okunuyor…"))
                .setPositiveButton("Kapat", null)
                .setNegativeButton(de("Kimliği kopyala"), null)
                .setNeutralButton(Prefs.adTestMode(this) ? "Testi kapat" : "Testi aç", null)
                .create();
        dlg.show();
        new Thread(new Runnable() {
            @Override public void run() {
                final String id = AdsTest.gaid(SettingsActivity.this);
                final String hash = id == null ? null : AdsTest.md5(id.toUpperCase(java.util.Locale.ROOT));
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (id == null) {
                            dlg.setMessage(de("Reklam kimliği okunamadı.\n\nAndroid Ayarlar → Google → Reklamlar bölümünden kişiselleştirilmiş reklamları açıp tekrar dene."));
                            dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
                            return;
                        }
                        String msg = "Açıkken reklamlar TEST reklamı olur: reklam açılır, "
                                + "ödül çalışır, ama para yazmaz ve hesabın risk almaz.\n\n"
                                + "Reklam kimliğin (AdMob konsoluna eklemek için):\n" + id + "\n\n"
                                + "AdMob → Ayarlar → Test cihazları → Android → bu kimliği yapıştır.\n\n"
                                + "Uygulama içi test için aşağıdaki düğme yeterli.";
                        dlg.setMessage(msg);
                        dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(
                                new View.OnClickListener() {
                                    @Override public void onClick(View v) {
                                        try {
                                            android.content.ClipboardManager cm =
                                                    (android.content.ClipboardManager)
                                                            getSystemService(CLIPBOARD_SERVICE);
                                            cm.setPrimaryClip(android.content.ClipData
                                                    .newPlainText("advertising id", id));
                                            Toast.makeText(SettingsActivity.this,
                                                    "Reklam kimliği kopyalandı",
                                                    Toast.LENGTH_SHORT).show();
                                        } catch (Exception ignored) { }
                                    }
                                });
                        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(
                                new View.OnClickListener() {
                                    @Override public void onClick(View v) {
                                        boolean yeni = !Prefs.adTestMode(SettingsActivity.this);
                                        Prefs.setAdTestMode(SettingsActivity.this, yeni);
                                        if (hash != null) {
                                            Prefs.setAdTestHashed(SettingsActivity.this, hash);
                                        }
                                        Toast.makeText(SettingsActivity.this,
                                                yeni ? "Test modu açık · reklamlar test reklamı "
                                                        + "olarak gelir (para yazmaz)"
                                                        : "Test modu kapalı · gerçek reklamlar",
                                                Toast.LENGTH_LONG).show();
                                        dlg.dismiss();
                                        render();
                                        // RequestConfiguration yeniden okunsun
                                        AdManager.resetForTestMode();
                                        recreate();
                                    }
                                });
                    }
                });
            }
        }, "adtest").start();
    }

    private void healthScan() {
        scan = new ProgressDialog(this);
        scan.setMessage(de("Kanallar test ediliyor..."));
        scan.setCancelable(false);
        scan.show();
        // v10.40: tarama mantığı ChannelScan'de. Elle testte de 1 hata yazılır:
        // bir yayının o anki ağ kesintisi kanalı hemen gizlemesin. İki taramada da
        // açılmayan yayın gizlenir (TV ve radyo aynı kural).
        ChannelScan.run(this, 1, new ChannelScan.Done() {
            @Override public void done(final int ok, final int bad, final int rOk, final int rBad) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (scan != null && scan.isShowing()) scan.dismiss();
                        render();
                        // v10.40: TV ve radyo ayrı ayrı yazılır (kullanıcı ikisini de test ediyor).
                        Toast.makeText(SettingsActivity.this, String.format(java.util.Locale.ROOT,
                                de("Tarama bitti · TV: %d çalışıyor, %d ölü · Radyo: %d çalışıyor, %d ölü"),
                                ok, bad, rOk, rBad), Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void openMain(String key, Object value) {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (value instanceof Boolean) i.putExtra(key, ((Boolean) value).booleanValue());
        else if (value instanceof String) i.putExtra(key, (String) value);
        startActivity(i);
        finish();
    }

    private void section(String title) {
        TextView t = new TextView(this);
        t.setText(de(title).toUpperCase(java.util.Locale.getDefault()));
        t.setTextColor(ACCENT);
        t.setTextSize(10);
        t.setLetterSpacing(0.08f);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(dp(4), dp(14), 0, dp(6));
        body.addView(t);
    }

    /** Satırı ekler ve sağdaki değer TextView'ini döndürür (onResume'da tazelemek için). */
    private TextView row(String icon, String title, String desc, String value,
                     final View.OnClickListener click) {
        // v10.04 (Paket C-2): görünen metinler tek noktadan çevrilir
        title = de(title);
        desc = de(desc);
        value = de(value);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(9), dp(10), dp(9));
        row.setBackground(rounded(CARD, 14));
        row.setClickable(true);

        TextView ic = new TextView(this);
        ic.setText(icon);
        ic.setTextSize(16);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(rounded(ICONBG, 11));
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        row.addView(ic);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.setMargins(dp(10), 0, dp(6), 0);
        TextView n = new TextView(this);
        n.setText(title);
        n.setTextColor(TEXT);
        n.setTextSize(13);
        n.setSingleLine(true);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        n.setTypeface(n.getTypeface(), android.graphics.Typeface.BOLD);
        TextView m = new TextView(this);
        m.setText(desc);
        m.setTextColor(MUTED);
        m.setTextSize(10);
        m.setMaxLines(2);
        m.setEllipsize(android.text.TextUtils.TruncateAt.END);
        m.setPadding(0, dp(2), 0, 0);
        col.addView(n);
        col.addView(m);
        row.addView(col, clp);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(ACCENT);
        v.setTextSize(11);
        v.setGravity(Gravity.END);
        // MP-28: "Bugünkü kullanım" gibi uzun değerler satırı ekran dışına itiyordu.
        v.setSingleLine(true);
        v.setMaxLines(1);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.setMaxWidth(dp(120));
        row.addView(v);

        if (click != null) {
            // v10.64: kullanıcı kuralı — her işlemde kısa bilgi mesajı.
            // Dokunulan satırın adı ekranda görünür, sonra işlem çalışır.
            final String ad = title;
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Toast.makeText(SettingsActivity.this, ad, Toast.LENGTH_SHORT).show();
                    click.onClick(v);
                }
            });
        }
        body.addView(row, marginBottom(6));
        return v;
    }

    @Override protected void onResume() {
        super.onResume();
        // v10.20: abonelik kaldırıldı → Play'den durum okuma da yok.
        // HATA: ülke ekranından dönünce satır hâlâ eski ülkeyi gösteriyordu
        // (değer yalnız onCreate'de yazılıyordu).
        if (countryValue != null) {
            String cc = Prefs.country(this);
            countryValue.setText(Countries.flag(cc) + " " + Countries.name(cc, false));
        }
    }

    private LinearLayout.LayoutParams marginBottom(int d) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(d));
        return lp;
    }

    /** v10.31: sürüm denetle → yeni sürüm varsa indir/kur akışı. */
    private void checkUpdate() {
        final ProgressDialog pd = ProgressDialog.show(this, "",
                de("Sürüm denetleniyor…"), true, false);
        Update.check(this, new Update.Cb() {
            @Override public void onResult(final org.json.JSONObject info, String error) {
                if (!isFinishing()) try { pd.dismiss(); } catch (Exception ignored) { }
                if (info == null) {
                    toast(de("Güncelleme sunucusuna ulaşılamadı") + (error != null ? " · " + error : ""));
                    return;
                }
                if (!Update.newer(SettingsActivity.this, info)) {
                    toast(de("En son sürümü kullanıyorsun") + " (" + version() + ")");
                    return;
                }
                final String name = info.optString("versionName", "?");
                String notes = info.optString("notes", "").trim();
                // v10.77: Play paketinde APK indirilmez; düğme mağaza sayfasını açar.
                final boolean playOnly = BuildConfig.PLAY_ONLY;
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle(de("Güncelleme hazır") + " · " + name)
                        .setMessage(de("Kurulu sürüm") + ": " + version()
                                + "\n" + de("Yeni sürüm") + ": " + name
                                + (notes.length() > 0 ? "\n\n" + notes : "")
                                + "\n\n" + de(playOnly
                                        ? "Yeni sürüm Google Play'de. Mağaza sayfası açılacak."
                                        : "İndirilip kurulum ekranı açılacak; kurulumu sen onaylayacaksın."))
                        .setNegativeButton(de("Vazgeç"), null)
                        .setPositiveButton(de(playOnly ? "Play'de aç" : "İndir ve kur"),
                                new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                Update.downloadAndInstall(SettingsActivity.this, info);
                            }
                        }).show();
            }
        });
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    private TextView chip(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(TEXT);
        t.setTextSize(12);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        t.setBackground(rounded(ICONBG, 16));
        return t;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onDestroy() {
        // HATA (tur 2): tarama sürerken geri çıkılırsa ProgressDialog pencere sızıntısı
        // (WindowLeaked) ve kapanmış ekrana Toast/dismiss → BadTokenException oluyordu.
        if (scan != null && scan.isShowing()) {
            try { scan.dismiss(); } catch (Exception ignored) { }
        }
        scan = null;
        super.onDestroy();
    }

    /** Test modu satırı: debug derlemede veya gizli geliştirici modunda görünür. */
    private boolean adTestUiVisible() {
        return BuildConfig.DEBUG || Prefs.ownerMode(this);
    }

    /** Uzun adresleri satır sonuyla böler: günlük penceresinde sağa taşmasın. */
    private String wrapLog(String log) {
        StringBuilder out = new StringBuilder();
        for (String line : log.split("\n")) {
            while (line.length() > 70) {
                int cut = 70;
                // adresin ortasından değil, en yakın "/" veya boşluktan böl
                int slash = line.lastIndexOf('/', cut);
                int sp = line.lastIndexOf(' ', cut);
                int at = Math.max(slash, sp);
                if (at < 30) at = cut;
                out.append(line.substring(0, at + 1)).append('\n');
                line = line.substring(at + 1);
            }
            out.append(line).append('\n');
        }
        return out.toString();
    }

    /**
     * v10.18: reklam tanılama penceresi (AdManager.diagnostics + son 50 olay).
     * Kaydırılabilir + kopyalanabilir: uzun günlük kırpılmadan görünsün.
     */
    private void adDiagnosticsDialog() {
        final String text = AdManager.diagnostics(this);
        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText(text);
        tv.setTextSize(10);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        tv.setPadding(dp(8), dp(6), dp(8), dp(6));
        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(de("Reklam tanılama"))
                .setView(sv)
                .setPositiveButton("Kapat", null)
                .setNeutralButton("Sayacı aç", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { adStatsDialog(); }
                })
                .setNegativeButton("Kopyala", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                getSystemService(CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(
                                android.content.ClipData.newPlainText("reklam-tanilama", text));
                        toast("Kopyalandı");
                    }
                }).show();
    }

    private String autoLogLabel() {
        return Prefs.autoLogSend(this)
                ? "Günlük gönderimi: AÇIK · günde bir, yalnız hata kayıtları (dokun → kapat)"
                : "Günlük gönderimi: kapalı · dokun → aç (günde bir, yalnız hata kayıtları)";
    }
}
