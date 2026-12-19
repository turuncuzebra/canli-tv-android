package com.cengiz.canlitv;

/**
 * AdMob kimlikleri ve reklam kurallari (tek yerden yonetilir).
 *
 * Konsol durumu (30 Kasim 2026 gece):
 *   - 11 gercek birim tanimli: banner x3, radyo banner x1, gecis x3, odullu x1,
 *     native x3 (v10.18). Mediation-lite: birim NO_FILL donerse siradaki denenir.
 *   - app-ads.txt AdMob tarafinda %100 dogrulandi
 *   - Magaza baglantisi HALA YOK: Play'de magaza sayfasi halka acik degil
 *     (kapali test), AdMob aramasi uygulamayi bulamiyor.
 *
 * Konsol durumu (23 Kasim 2026):
 *   - Hesap dogrulamasi: ONAYLANDI - "hesap bilgileriniz dogrulandi ve reklam sunumunuz etkinlestirildi"
 *   - Uygulama: UMAY Multi TV (Android) · 5042287034 · "Inceleme gerekli / sinirli reklam sunumu"
 *     (limiti kaldirmak icin Play magaza baglantisi gerekiyor)
 *   - app-ads.txt iki yerde yayinda:
 *       https://umay-multi-tv-gq3zer.freebuff.site/app-ads.txt
 *       https://turuncuzebra.com/app-ads.txt   (Play'deki "Gelistirici web sitesi")
 *     AdMob dosyayi Play Console'da yazili gelistirici sitesinin KOKUNDE arar;
 *     alan adi turuncuzebra.com ise www'lu ve www'suz adres ayni dosyayi vermeli.
 *
 * TEST_MODE: derleme duzeyinde anahtar. TEST_MODE true ise (debug) Google'in resmi
 * TEST birimleri kullanilir. v10.32: RELEASE APK'da da, ayarlardan test modu acilmissa
 * (Prefs.adTestHashed) AdMob'a "test cihazi" bildirilir; o cihaza gercek birimler test
 * reklami dondurur. Kendi gercek reklamina tiklamak AdMob hesabini kapatir.
 */
public class Ads {

    /** Reklam SDK'si bagli mi? (Gradle + play-services-ads) */
    public static final boolean SDK_READY = true;

    /**
     * v10.41 — KAPALI TEST kilidi.
     *
     * AdMob hesabi "gecersiz trafik" yuzunden askida. Kapali testte 12 kisi gercek
     * birimleri goruyordu; test kullanicisinin merakla tiklamasi ikinci ihlal olur ve
     * hesap KALICI kapanir. Bu bayrak acikken release/AAB de Google'in resmi TEST
     * birimlerini kullanir: para yazmaz, gecersiz trafik sayilmaz.
     *
     * URETIM yayini icin false. 10.42'den itibaren URETIM yayininda gercek birimler
     * kullanilir; AdMob askisi surerken bu birimler dolmaz (bos kalir), gecersiz trafik
     * yazilmaz. Yeni bir kapali test turu acilirsa bu degeri tekrar true yap.
     */
    public static final boolean CLOSED_TEST = false;

    /** Debug derlemede veya kapali testte test reklamlari gosterilir. */
    public static final boolean TEST_MODE = BuildConfig.DEBUG || CLOSED_TEST;

    /**
     * Sahibin telefonu: AdMob "test cihazi" kimligi (GAID ozetinin MD5'i).
     * Logcat'te "Use RequestConfiguration...setTestDeviceIds" satirindan alindi.
     * Bu cihazda gercek birimler TEST reklami dondurur: para yazmaz, gecersiz trafik
     * sayilmaz. v10.33: kodda sabit — uygulama silinip yeniden kurulsa da gecerli.
     * Baska cihaz eklenecekse kimlikleri virgulle ayirip listeye ekle.
     */
    public static final String[] OWNER_TEST_DEVICES = BuildConfig.DEBUG
            ? new String[]{
                    "4573C246C53ADC55412468761018A6FF"   // Cengiz'in telefonu (2506BPN68G)
            }
            : new String[0];   // v10.78: release/Play paketinde sabit test cihazi YOK.
    // Sahibin telefonu Play surumunde AdMob Konsolu -> Test Cihazlari ile korunur;
    // ya da Ayarlar -> Reklam tanilama -> "Test modu" acilip cihaz kimligi kaydedilir.

    /** Ilk sahip test cihazi kimligi (eski tek-deger kullanimlari icin). */
    public static final String TEST_DEVICE =
            OWNER_TEST_DEVICES.length > 0 ? OWNER_TEST_DEVICES[0] : "";

    /** AdMob uygulama kimligi (manifest meta-data APPLICATION_ID). */
    public static final String APP_ID = "ca-app-pub-7629051535337276~5042287034";

    // --- gercek birimler ---
    //
    // MEDIATION-LITE (v10.11): her format icin BIRDEN FAZLA birim tanimlanabilir.
    // Bir birim NO_FILL donerse uygulama siradaki birimi ANINDA dener; ayni saniyede
    // farkli birimler farkli talep havuzlarina denk gelebildigi icin doluluk artar.
    // Yeni birim eklemek: AdMob konsolu -> Uygulamalar -> UMAY Multi TV -> Reklam
    // birimleri -> "Yeni reklam birimi" (ayni format) -> kimligi asagidaki listeye ekle.
    // Liste bos birakilamaz; ilk eleman her zaman kullanilir.

    /** Kanal listesinin altinda banner (video ekraninda GOSTERILMEZ). */
    private static final String[] BANNER_UNITS_REAL = {
            "ca-app-pub-7629051535337276/6107956695",   // Liste alt banner
            "ca-app-pub-7629051535337276/9261384013",   // Banner - kanal listesi 2
            "ca-app-pub-7629051535337276/6606108548",   // Banner - yedek 3 (v10.18)
    };
    /** Radyo sekmesinin KENDI banner'i (v10.18). Ayri birim = ayri talep havuzu;
     *  radyo trafigi kanal listesi trafiginden bagimsiz olculur. */
    private static final String[] RADIO_BANNER_UNITS_REAL = {
            "ca-app-pub-7629051535337276/4700844983",   // Radyo banner (v10.18)
            "ca-app-pub-7629051535337276/9261384013",   // yedek: kanal listesi 2
    };
    /** Kanal degistirirken tam ekran gecis reklami (frekans sinirli). */
    private static final String[] INTERSTITIAL_UNITS_REAL = {
            "ca-app-pub-7629051535337276/6126022588",   // Kanal gecis reklami
            "ca-app-pub-7629051535337276/9015513998",   // Gecis - kanal 2
            "ca-app-pub-7629051535337276/2279850724",   // Gecis - yedek 3 (v10.18)
    };
    /** "60 dakika reklamsiz izle" odullu reklami (kullanici kendi ister). */
    private static final String[] REWARDED_UNITS_REAL = {
            "ca-app-pub-7629051535337276/4812940915",
    };
    /** Kanal listesinde 8. kanaldan sonra native kart (banner'in 2-3 kat eBGPM).
     *  BOS = kart kapali (release varsayilani, v10.12).
     *  Acmak icin: AdMob konsolu -> UMAY Multi TV -> Reklam birimleri ->
     *  "Yeni reklam birimi" -> Native -> kimligi asagiya ekle, yeni surum cikar. */
    private static final String[] NATIVE_UNITS_REAL = {
            "ca-app-pub-7629051535337276/1654356731",   // Native - kanal karti 1 (v10.13)
            "ca-app-pub-7629051535337276/8552479568",   // Native - radyo karti 2 (v10.14)
            "ca-app-pub-7629051535337276/6081822375",   // Native - yedek 3 (v10.18)
    };

    // --- Google'in resmi test birimleri (debug) ---
    /** Radyo banner listesi (test modunda resmi test birimi). */
    private static final String[] RADIO_BANNER_UNITS_TEST = {
            "ca-app-pub-3940256099942544/6300978111"};
    private static final String[] BANNER_UNITS_TEST = {"ca-app-pub-3940256099942544/6300978111"};
    private static final String[] INTERSTITIAL_UNITS_TEST = {"ca-app-pub-3940256099942544/1033173712"};
    private static final String[] REWARDED_UNITS_TEST = {"ca-app-pub-3940256099942544/5224354917"};
    private static final String[] NATIVE_UNITS_TEST = {"ca-app-pub-3940256099942544/2247696110"};

    public static final String[] BANNER_UNITS = TEST_MODE ? BANNER_UNITS_TEST : BANNER_UNITS_REAL;
    public static final String[] RADIO_BANNER_UNITS =
            TEST_MODE ? RADIO_BANNER_UNITS_TEST : RADIO_BANNER_UNITS_REAL;
    public static final String[] INTERSTITIAL_UNITS =
            TEST_MODE ? INTERSTITIAL_UNITS_TEST : INTERSTITIAL_UNITS_REAL;
    public static final String[] REWARDED_UNITS =
            TEST_MODE ? REWARDED_UNITS_TEST : REWARDED_UNITS_REAL;
    public static final String[] NATIVE_UNITS =
            TEST_MODE ? NATIVE_UNITS_TEST : NATIVE_UNITS_REAL;

    /** Ilk birim (raporlama/uyumluluk icin). */
    public static final String BANNER = BANNER_UNITS[0];
    public static final String INTERSTITIAL = INTERSTITIAL_UNITS[0];
    public static final String REWARDED = REWARDED_UNITS[0];

    /** Listedeki i. birimi doner; liste kisa ise basa sarar. */
    public static String unit(String[] units, int i) {
        if (units == null || units.length == 0) return "";
        int n = Math.abs(i) % units.length;
        return units[n];
    }

    public static String bannerUnit(int i) { return unit(BANNER_UNITS, i); }
    public static String interstitialUnit(int i) { return unit(INTERSTITIAL_UNITS, i); }
    public static String rewardedUnit(int i) { return unit(REWARDED_UNITS, i); }

    /** Native kart acik mi? (kimlik tanimliysa) */
    public static boolean nativeEnabled() {
        return NATIVE_UNITS.length > 0 && NATIVE_UNITS[0] != null
                && NATIVE_UNITS[0].length() > 0;
    }

    public static String nativeUnit(int i) { return unit(NATIVE_UNITS, i); }

    // --- politika kurallari (AdMob "yaniltici/zorlayici tik" ihlali olmasin diye) ---
    /** Art arda hızlı kanal değişiminde reklamlar üst üste binmesin (en az süre). */
    public static final long INTERSTITIAL_GAP_MS = 180L * 1000L;
    /** Kaç kanal değişiminde bir geçiş reklamı gösterilir (3 zap = 1 reklam). */
    public static final int ZAPS_BEFORE_INTERSTITIAL = 3;
    /** Odullu reklam karsiligi reklamsiz sure (uygulama geneli, kanal bazli değil). */
    public static final int REWARD_MINUTES = 15;
    /** Radyoda kac dakika sonra "reklamsiz devam?" teklifi gosterilir (zorlamasiz). */
    public static final int ADFREE_OFFER_MINUTES = 60;   // v10.51: 60 dakikada bir teklif

    /** Hata kaydı / destek e-postası (gizlilik politikasındaki adres). */
    public static final String SUPPORT_EMAIL = "cengizkilic1980@gmail.com";
    /** Uygulama acilisinda reklam gosterilmez (acilis reklami kapali). */
    public static final boolean APP_OPEN_AD = false;
}
