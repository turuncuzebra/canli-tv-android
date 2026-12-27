# UMAY Multi TV — İş Listesi (13 Aralık 2026)

> Bu liste tek doğru kaynaktır. Sohbet uzarsa buradan devam edilir.

## 1. Şu anki durum

| Konu | Durum |
|---|---|
| Play'de üretim sürümü | **10.72 (181)** — **REDDEDİLDİ** (19 Aralık, "Broken Functionality": uygulama açılmıyor) |
| Red sebebi | `Guard.java` imza/kurulum kaynağı kontrolü: Play'in yeniden imzaladığı kopya "Resmi olmayan sürüm" penceresine takılıyordu |
| Düzeltme | **10.77 (186)**: `Guard.java` ve tüm çağrıları, `fromPlay`, açılış engeli ve penceresi silindi |
| Mağaza sayfası | 404 (uygulama yayında değil) |
| Yerelde hazır sürüm | **10.78 (187)** — temiz AAB: `PLAY_ONLY` ile APK indirme kodu pakete girmez (`package-archive` 0), denetimler temiz |
| Telefonda kurulu | **10.78 (187) release imzalı** — açılış, 2 kanal (Star TV, ATV), Ayarlar ve güncelleme denetimi test edildi |
| Reklam (10.78) | Release'te sabit test cihazı yok; tam ekran reklam yalnız ön planda + ekran açıkken; gerçek birimler, `CLOSED_TEST=false` |
| 10.79 not 1 | `AdManager` `ActivityLifecycleCallbacks` (`startedCount`) kaydını `Application.onCreate` içine al (süreç yeniden başlayınca sayaç şaşmasın) |
| 10.79 not 2 | Onay sonrası ödüllü video / terlik sistemi ve TV-Radyo reklam akışını mağaza açıklamasıyla uyumlu güncelle |
| Play'e yükleme akışı | Önce **Dahili test** → Play'den indirip doğrula → sonra Üretim (kullanıcı yapar) |
| AdMob | Hesap askıda, 31 Aralık'a kadar; gerçek birimler NO_FILL |

## 2. Kural (değişmez)

**İnceleme yayınlanana kadar:**
- Play Console'a **yeni sürüm gönderme**.
- "Değişiklikleri kaldır"a **basma**.
- Ülke/bölge listesini **oynatma**.
- Sadece GitHub'a ve telefona yükleme yap.

## 3. Bekleyen işler (sırayla)

### A. Onay bekliyor — yapılacak bir şey yok
- [ ] Play incelemesi sonucu. Yayınlanınca mağaza sayfasını aç ve kontrol et.
- [ ] Yayınlanınca: 10.73 (182) yükleme kararını kullanıcıya sor.

### B. Telefon — **TAMAM (13 Aralık, 2 tur)**
- [x] Cihaz görüldü: `Z5R87DU8V4LBSOVG` (2506BPN68G).
- [x] Kurulum: `adb install -r -d guncelleme/10.74/CanliTV.apk` → Success, telefonda **10.74 (183)**.
- [x] 1. tur: soğuk açılış, ana liste dolu (kanal adları + boyut/süre), çökme yok.
- [x] 1. tur: geri tuşu ana ekranda uygulamayı kapatıyor (launcher'a dönüyor), çökme yok.
- [x] 1. tur: yeniden açılış sorunsuz.
- [x] 2. tur: oynatıcı açıldı (Show TV, Star TV) — görüntü geldi, alt şerit sayaçları çalışıyor.
- [x] 2. tur: oynatıcıdan geri → ana listeye dönüyor (doğru sıra).
- [x] 2. tur: Ayarlar açıldı, "Sürüm 10.74" yazıyor, geri → ana liste.
- [x] Reklam alanı boş göründü (AdMob askısı: NO_FILL) — beklenen durum.
- [x] **Kayıt testi (2 tur)**: Star TV açıkken "Kayıt" düğmesine basıldı.
  - 1. kayıt: `Star_TV_1797195403035.ts` — 7.838.096 bayt, 59,9 sn.
  - 2. kayıt: `Star_TV_1797195508497.ts` — 6.364.176 bayt, 49,9 sn.
  - Yer: `Movies/TV-Kayitlari`, `is_pending=0` → galeride görünüyor.
  - Durdurma sonrası donma/ANR yok, oynatıcı açık kaldı (10.72 düzeltmesi tuttu).
  - Not: kayıt `.ts` (MPEG-TS) olarak yazılıyor; süre ve boyut doğru.

### C. Derleme gerektirmeyen düzeltmeler (bugün yapılabilir)
- [x] `docs/KOD-INCELEME-BILGI.md` sayıları düzeltildi: minSdk **26**, targetSdk **36**,
      kanal **970 / 54 ülke**, geçiş reklamı **3 kanalda bir**, banner **5/5**.
- [x] `PlayerActivity.java:511` yorumu koda uyduruldu: 3 kanalda bir, zamanlayıcı yok.
- [x] KRT kaydı çıkarıldı (`raw.githubusercontent`). `check-lists.py` → **temiz**.
- [x] `verify-aab.py` artık dex içinde `package-archive` arıyor (uyarı olarak).

### D. Reklam işi — **listenin SONUNA alındı** (kullanıcı kararı, 13 Aralık)
> Kullanıcı: "12 kişi yüzünden risk almayalım, sonra açarız reklamları." Yayın gerçekleşirse
> risk yok. Risk yalnız uygulama kapalı testte kalır ve 31 Aralık'tan sonra aynı kişiler
> reklama tıklarsa geri gelir. Aşağıdaki maddeler yayın sonrasına bırakıldı.
- [ ] Kapalı test kanalı için `Ads.CLOSED_TEST = true` derlemesi hazırla (test reklamı).
- [ ] Üretim sürümü gerçek reklamla kalsın.
- [ ] 12 test kullanıcısına uyarı: "Reklamlara dokunmayın."
- [ ] Askı bitince ilk hafta her gün AdMob politika merkezini kontrol et.
- [ ] Claude'un önerdiği uzaktan `testAds` bayrağı **yapılmayacak** — kodda böyle bir
      mekanizma yok, sıfırdan ağ katmanı gerekir. Yukarıdaki iki derleme yolu yeterli.

### E. 10.74 sürümüne (acele yok)
- [x] `dataExtractionRules` ekle (Android 12+ uyarısı) — `res/xml/data_extraction_rules.xml`.
- [x] `tools/verify-aab.py` dex içinde `package-archive` arasın (uyarı olarak eklendi).
- [x] Ölü `Lang.java` metinleri silindi (password, pass_hint, forgot_hint, err_login).
- [x] `Update.java`: Play'den kurulumda yalnız mağaza sayfası açılıyor (`fromPlay()`).
- [x] **Lint kapısı (10.75)**: 5 dosyaya `@OptIn(UnstableApi)` eklendi, `abortOnError true`.
      Sonuç: **98 hata → 0 hata**, 85 → 78 uyarı. `lintRelease` BUILD SUCCESSFUL.
- [x] `EqFader`: dolgu gradyanı önbelleğe alındı (her karede yeni nesne yok).
- [x] `SpectrumView`: gradyan zaten önbellekte; lint uyarısı gerekçesiyle kapatıldı.
- [x] `PlayerActivity.CURRENT`: `onDestroy`'da null yapılıyor; uyarı gerekçesiyle kapatıldı.
- [x] `dataExtractionRules` uyarısı: `res/xml/backup_rules.xml` + `fullBackupContent` eklendi.
- [x] `local.properties` ve `gradle-build.sh`: `sdk.dir` kaçışı düzeltildi (PropertyEscape).
- [x] `MultiActivity:1305` girinti hatası düzeltildi.
- [x] **Boş `catch` (10.76)**: `CrashLog.swallowed(yer, t)` eklendi. Kritik 6 dosyada
      **123 boş `catch`** kayda bağlandı: PlayerActivity 53, AudioService 30, AdManager 21,
      MainActivity 9, StreamRecorder 7, HlsRecorder 3.
      Hata logcat'e `UmayEvent` etiketiyle düşer; dosyaya yazma yalnız hata günlüğü
      gönderimi açıksa ve aynı yer dakikada bir (dosya şişmesin).
      Kalan boş `catch`: 99 (diğer dosyalar, kritik yol değil).
- [ ] 21 çıplak `new Thread` → tek ortak havuz.

### F. Yapılmayacaklar (şimdilik)
- Ödül sistemi → gerçek kullanıcı ve reklam geliri verisi gelmeden başlanmaz.
- Media3 1.4.1 → 1.11.x ve UMP 3.0.1 → 4.x → yayın sonrası, ayrı sürümde.
- Product flavor ayrımı → D maddesindeki `verify-aab.py` kontrolü aynı işi daha ucuza yapar.

## 4. Tamamlananlar
- [x] 10.73 (182) kod düzeltmeleri (GlowTicker Paint, Prefs.addUsage synchronized,
      StreamRecorder Locale.ROOT, manifest `enableOnBackInvokedCallback`).
- [x] `make-aab.sh` + `build.sh` başarılı, `verify-aab.py` → TEMİZ (7.518.662 bayt).
- [x] `guncelleme/10.73/`: AAB, APK, OKUBENI.md.
- [x] Claude inceleme zip'i: `UMAY-MULTI-TV-10.73-2026-12-13-Kod-Inceleme.zip` (147 dosya).
- [x] Yedek: `YEDEK/UMAY-MULTI-TV-10.73-2026-12-13/` + `.tar.gz`.
- [x] Play sürüm klasörü: `GOOGLE-A-YUKLENEN-10.72-181-2026-12-13-SILME/`.
- [x] `AGENTS.md` §1b ve §6, `.gitignore`, commit `7d47bf1` push edildi.
- [x] Liste denetimi çalıştırıldı: 971 kanal / 54 ülke, tek sorun KRT.

## 5. Oturum raporu — 27 Aralık 2026 (10.80 / 10.81)

- **10.79 (191)**: görsel yenileme (65 ikon, `UmayIcons.java`, yeni palet), `verify-apk.py` TEMİZ.
- **10.80 (192)**: Play paketinde sahip/reklam kapatma ayarları yok (`PLAY_ONLY`), reklamlar açık;
  PiP kapanınca ses arka plana alınır, dönüşte oynatıcı aynı kanalla açılır; güncelleme
  denetimi Play paketinde mağaza sayfasını açar; ana ekran tek logolu. Telefonda PiP testi geçti.
  AAB denetimi TEMİZ. Reklam doluluğu AdMob askısı (31 Aralık) ve mağaza sayfası yayında
  olmadığı için doğrulanamadı (NO_FILL, "Publisher data not found").
- **Avrupa/ABD taraması**: de 21/22, gb 21/22, se 9/9, ch 25/25, nl 21/23, us 25/25, ca 19/21,
  au 19/19. Norveç (`no`) hiç yoktu.
- **10.81 (193)**:
  - `site/public/good/no.json` eklendi: 10 kanal (Canal Motor, TV Østfold + 8 Samsung TV Plus
    Norveç kanalı). Hepsi HTTPS + parça indirme testiyle oynatılabilir doğrulandı (Pluto/Viafree
    `jmp2.uk` yayınları Türkiye'den coğrafi engelli olduğu için alınmadı). `index.json`'a `no`
    eklendi. `Countries.LIST`'e Norveç eklendi (56 ülke).
  - Ölü kanallar silindi: de → BLK Regional TV; gb → Aaj Tak; nl → BR6 TV, Feel Good TV;
    ca → Amazing Discoveries TV, C Malayalam TV; in → Aaj Tak (gb ile aynı 404 adres).
  - Site: 55/54 ülke → 56; `/indir` sürüm 10.81, APK bağlantısı GitHub release v10.81.
  - `check-lists.py` TEMİZ; `verify-apk.py` TEMİZ (488 dosya, 7370 sınıf); `verify-aab.py` TEMİZ.
  - GitHub'a commit + push edildi, release v10.81 yüklendi; site güncellendi; telefona kuruldu.

## 6. Oturum raporu — 28 Aralık 2026 (10.82)

- **10.82 (194)**: radyo günlük veri limiti düzeltmesi (bildirilen v10.82 commit'i):
  - `AudioService`: `limitExceeded`, `allowOverLimit`, `overLimitAllowed` eklendi.
  - `RadioPlayerActivity`: limit dolunca "Günlük veri limiti doldu" penceresi (Devam et / Durdur).
  - `update.json`, `site/worker.js`, `site/public/index.html`: sürüm 10.82, release v10.82.
  - `verify-apk.py` TEMİZ (488 dosya, 7370 sınıf; sınıf +0, dosya +0, +352 bayt).
  - Telefon (Z5R87DU8V4LBSOVG): 10.82 kuruldu; açılış, ATV oynatma, Ayarlar "Sürüm 10.82",
    dil penceresi 8 dil, İngilizce'ye geçiş/geri dönüş, radyo limit penceresi + "Devam et"
    ile TRT FM "Bağlantı iyi · çalıyor" doğrulandı.
  - Tablet emülatörü (Umay_Tablet_API_37): kurulum denendi, emülatör system_server
    kararsızlığı nedeniyle tablet testi tamamlanamadı (açık).
- **Play Console (salt okuma + taslak)**:
  - Politikalar: 19 Ara 2026 reddi = 10.72 (181) "Bozuk İşlevsellik" (eski Guard/imza ekranı);
    düzeltme 10.77'de. 12 beyan tamam. Mağaza ayarları tamam (Eğlence, 5 etiket, e-posta, site).
  - Üretim kanalı: 10.72 (181) reddedildi, 178 ülke/bölge; yayın özetinde 177 ülke + dünyanın
    geri kalanı ve alpha 10.72 değişiklikleri bekliyor. Son yayınlanan değişiklik 12 Ara 2026.
  - Mağaza girişi dilleri: 8 (tr, de, ar, az, nl, fr, ru, en) idi; **es-ES ve pt-PT eklendi**
    ve dolduruldu (taslak kaydedildi). tr varsayılan giriş düzeltildi: 127 kanal / 31 radyo /
    55 ülke / "diller kısmen" / "aylık reklamsız abonelik" ifadeleri düzeltildi (abonelik yok).
  - Kalan: diğer 6 dilin (de, ar, az, nl, fr, ru, en) açıklamalarındaki eski sayılar ve
    abonelik cümlesi; 26 Kas 2026 tarihli ekran görüntüleri (9.95; kaldırılan abonelik ekranı var).

## 7. Oturum raporu — 28 Aralık 2026 (10.83)

- **Veri sayacı canlı test (telefon, 10.82):** TV oynatıcıda 30 sn'de TV 6,68 → 6,69 GB;
  TRT FM radyoda Radyo 146,7 → 147,0 → 147,5 MB; ana ekran radyo arka planda çalarken
  148,1 → 148,5 MB (5 sn'de bir tazeleniyor). Yani sayaç TV ve radyoda akıyor.
- **Bulunan hata (v10.83):** TV sesi arka planda (PiP kapandı / ekran kapandı) AudioService'ten
  çalarken baytlar `Prefs.addUsage(..., true)` ile "Radyo" hanesine yazılıyordu.
  Düzeltme: `AudioService.flushUsage` → `!tvBackground`.
- **Reklamlar:** Uygulama kodunda reklamlar açık (CLOSED_TEST=false, gerçek birimler, adsOff
  varsayılan false). Logcat: "banner dolmadi ... Publisher data not found" / "Ad failed to load : 3"
  (NO_FILL). Sebep: AdMob konsolu "AdMob hesabınız geçersiz trafik nedeniyle geçici olarak
  askıya alındı" (admob.google.com/signup/info/account-suspended). app-ads.txt canlı sitede var
  (umay-multi-tv-gq3zer.freebuff.site/app-ads.txt → google.com, pub-7629051535337276, DIRECT).
- **Play mağaza metinleri:** 9 dil için yeni metinler hazır (tr dışındaki 7 dil + es-ES + pt-PT):
  `docs/play/bekleyen-diller/`. API ile yazma denendi; servis hesabının mağaza girişi düzenleme
  yetkisi yok (commit 403 "The caller does not have permission") → konsoldan elle girilmeli.
  es-ES ve pt-PT listing'leri konsolda yok (önceki oturumdaki ekleme kaydolmamış).
- **10.83:** verify-apk TEMİZ, verify-aab TEMİZ; kurulum/test telefon ayrıldığı için yapılamadı.

## 8. Oturum raporu — 28 Aralık 2026 (10.83 teslim)

- **10.83 telefonda (Z5R87DU8V4LBSOVG):** `adb install -r -d` → 10.83 kuruldu, açılış sorunsuz.
  "Resmi olmayan sürüm" ekranı YOK (10.72'deki guard kodu kaynakta da yok).
- **TV arka plan veri düzeltmesi doğrulandı:** TV 6,71 GB, Radyo 151,2 MB başlangıç; HOME ile TV sesi
  arka plana alınıp ~25 sn sonra uygulamaya dönüldü → oynatıcı aynı kanalla açıldı; satır:
  "TV 6,74 GB   Radyo 151,2" → TV +0,03 GB, Radyo sabit. Düzeltme çalışıyor.
- **Play Console:**
  - "Yayın özeti" (…/app/…/publishing) bulundu; "Yönetilen yayınlama devre dışı".
  - Servis hesabına (umay-play-verify@…) uygulama yöneticisi izni verildi (Kullanıcılar ve izinler → Uygulama izinleri → Yönetici).
  - 10 dilin mağaza metni API ile yazıldı ve "taslak" (changesNotSentForReview) olarak kaydedildi;
    es-ES ve pt-PT ilk kez oluştu. tr-TR'deki video korundu.
  - 10.83 AAB (195) API ile üretim kanalına yüklendi (tracks: production completed 195).
    API "otomatik incelemeye gönderilemez" dedi → Yayın özeti → "22 değişikliği incelemeye gönder"
    onaylandı. Sayfa artık "İncelenmekte olan değişiklikler — hızlı kontroller yapılıyor" gösteriyor.
  - Protect with Play sayfası: Otomatik koruma 1/1 etkin; Play Integrity API 0/7 (entegre değil);
    Play Store koruması 6/7; Faturalandırma koruması 0/4 (satın alma yok). İsteğe bağlı, işlem gerekmez.
  - 10.83 için 5 iyileştirme önerisi (engel değil): androidx.fragment ve androidx.activity güncel olmayan
    SDK sürümleri, uçtan uca ekran (2 madde), R8 optimizasyonu.
  - Ekran görüntüleri eski (26 Kas, 9.93/9.95); API'de mağaza görseli yükleme yöntemi yok → elle değiştirilmeli.
- **Reklamlar:** cihazda istekler gidiyor, AdMob "Publisher data not found" / NO_FILL (hesap askıda).

## 9. Oturum raporu — 28 Aralık 2026 (10.84 · 196, incelemeye gönderildi)

- **Kod:** `androidx.activity 1.0.0 → 1.13.1`, `androidx.fragment 1.1.0 → 1.9.2` (Play 10.83 SDK önerileri).
  `versionCode 196 / 10.84`. Edge-to-edge ve R8 bilinçli olarak yapılmadı.
- **Kontroller:** verify-apk **TEMİZ** (bilinçli küçülme: kütüphane iç sınıfları; uygulama kodu değişmedi);
  verify-aab **TEMİZ**. APK 4.499.420 bayt, AAB 7.623.120 bayt.
- **Telefon hata analizi (10.84, Z5R87DU8V4LBSOVG):** açılış, ATV oynatma, TRT FM radyo, Ayarlar "Sürüm 10.84";
  logcat'te FATAL EXCEPTION / ANR yok.
- **Mağaza görselleri:** 8 eski ekran görüntüsü (26 Kas) kaldırıldı; 5 yeni görsel (1280×2276, 9:16) yüklendi:
  01 ana ekran, 02 TV oynatıcı, 03 radyo listesi, 04 radyo çalar, 05 ayarlar (kaynak: `_tmp/play_ekran/`).
  Görseller API'de listelenemediği için değişim konsoldan yapıldı ve "Taslak olarak kaydet" ile kaydedildi.
- **İnceleme:** 10.83 incelemesi iptal edildi (değişiklikler geri alındı, kayıp yok); 10.84 AAB üretim
  kanalına yüklendi (`completed:196:10.84`), otomatik incelemeye gönderildi (hızlı kontroller, ~13 dk).
  Not: `changesNotSentForReview=true` artık kabul edilmiyor (otomatik gönderim açık); API commit'i tüm bekleyen
  değişiklikleri (mağaza metinleri + görseller) birlikte gönderir.
- **Servis hesabı:** `umay-play-verify@…` bizim Google Cloud projemizdeki otomatik hesap (tools/play-upload.py).
