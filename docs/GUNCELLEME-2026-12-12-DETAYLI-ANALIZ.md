# UMAY Multi TV — Detaylı Kod Analizi ve Güncelleme Dosyası

12 Aralık 2026 · sürüm **10.72 (181)** · paket `com.cengiz.canlitv`
Kapsam: `src/` altındaki **58 Java dosyası, 19.291 satır**, `AndroidManifest.xml`,
`app/build.gradle`, `assets/`, `site/public/good/*.json` ve yayınlanmış `CanliTV.aab`.

Bu belge **ölçüme** dayanır. Her bulgunun yanında dosya:satır veya komut çıktısı var.
"Derleme geçti" tek başına kanıt sayılmadı.

---

## 1. Bu turda yapılan ölçümler

| Ölçüm | Komut | Sonuç |
|---|---|---|
| Android Lint (debug) | `bash gradle-build.sh lint` | **BUILD SUCCESSFUL**, rapor üretildi |
| Lint özeti | `python tools/lint-ozet.py app/build/reports/lint-results-debug.xml` | **98 Error, 85 Warning** |
| Lint kural dağılımı | `python tools/lint-detay.py … <kural>` | Tablo §2 |
| AAB denetimi | `python tools/verify-aab.py CanliTV.aab --expect-version 10.72` | **TEMİZ** · 7.519.277 bayt · 444 dosya |
| Kod kokusu taraması | `grep` sayaçları (§3) | Tablo §3 |
| Ağ adresi taraması | `site/public/good/*.json` | Çıplak IP **0**, `http://` **0** (2 kayıt bu turda çıkarıldı) |
| Kanal sayısı | `assets/channels.m3u` | 117 kanal · 31 radyo |

Not: Lint **hata ayıklama** varyantını tarar. Release varyantında `minifyEnabled true`
(R8) olduğu için bazı uyarılar orada görünmez; bu yüzden ayrıca `verify-aab.py` ile
AAB içeriği denetlendi.

---

## 2. Lint bulguları (98 hata / 85 uyarı)

| Seviye | Kural | Sayı | Değerlendirme |
|---|---|---|---|
| Error | `UnsafeOptInUsageError` | 93 | Media3 `@UnstableApi` ve ads SDK işaretleri. Çalışmayı bozmaz; **kod okunurluğunu** bozar. `@OptIn(markerClass = UnstableApi.class)` ile susturulur veya lint baseline'a alınır |
| Error | `GestureBackNavigation` | 2 | `PlayerActivity:1932`, `MultiActivity:1348` → `onBackPressed` hâlâ duruyor. Kod ayrıca `OnBackInvokedCallback` kaydediyor, yani **çalışıyor**; ama Google'ın yeni standardı `OnBackPressedDispatcher`. Manifest'te `enableOnBackInvokedCallback` yok |
| Error | `UnspecifiedRegisterReceiverFlag` | 1 | `Update.java:193`. **Yanlış pozitif**: hemen altında API 33+ için `RECEIVER_EXPORTED` veriliyor |
| Error | `SuspiciousIndentation` | 1 | `MultiActivity:1306`. Yalnızca girinti hatası; `rows.add` döngünün içinde, `continue` öncesinde … **davranış doğru**, kozmetik |
| Error | `PropertyEscape` | 1 | `local.properties:1` — Windows `\` kaçışı. Makineye özel dosya, depoda değil |
| Warning | `SetTextI18n` | 28 | Kodda birleştirilen metinler. Çeviri tablosu (`assets/i18n.tsv`) var, bu satırlar tabloyu atlıyor |
| Warning | `ObsoleteSdkInt` | 11 | `minSdk 26` olduğu için `SDK_INT` kontrolleri gereksiz (ölü dal) |
| Warning | `HardcodedText` | 7 | Hepsi `res/layout/widget_umay.xml` (widget metinleri) |
| Warning | `DrawAllocation` | 5 | `onDraw` içinde nesne üretimi: `GlowTicker:287/294/321`, `SpectrumView:54`, `EqFader:99` |
| Warning | `SmallSp` | 4 | Widget'ta 9sp yazı (erişilebilirlik sınırı 11sp) |
| Warning | `LockedOrientationActivity` + `DiscouragedApi` | 2+2 | `MainActivity` ve `AboutActivity` **portre kilidi**. Android 16'da bu kilit zaten yok sayılıyor |
| Warning | `GradleDependency` | 5 | media3 1.4.1 → 1.11.1, UMP 3.0.1 → 4.0.0, recyclerview 1.3.2 → 1.4.0 |
| Warning | `StaticFieldLeak` | 1 | `PlayerActivity:116` `static CURRENT`. `onDestroy` içinde `null` yapılıyor → risk **düşük** |
| Warning | `PictureInPictureIssue` | 1 | `setAutoEnterEnabled(true)` + `setSourceRectHint` öneriliyor |
| Warning | `DataExtractionRules` | 1 | `allowBackup` yerine `dataExtractionRules` bekleniyor (yedekleme politikası) |
| Warning | `DefaultLocale` | 1 | `StreamRecorder:93` `toLowerCase()` yerine `toLowerCase(Locale.ROOT)` |
| Warning | `NotifyDataSetChanged` | 2 | `MainActivity:642/876` tüm listeyi yeniliyor (küçük performans kaybı) |
| Warning | Diğer | 12 | `UnusedResources`, `RtlSymmetry`, `NestedWeights`, `InternalInsetResource`, `DisableBaselineAlignment` |

---

## 3. Kod kokusu sayaçları

| Ölçüm | Sayı | Yorum |
|---|---|---|
| Yutulan istisna (`catch (… ignored)`) | **230** | En büyük teknik borç. Bir hata sessizce kaybolur; `Hata günlüğü`ne de düşmez |
| `new Thread(...)` | 21 | Yönetilmeyen iş parçacıkları. `ExecutorService` daha güvenli |
| `postDelayed` / `removeCallbacks` | 51 / 32 | 19 yerde temizleme yok → ekran kapandıktan sonra çalışan `Runnable` |
| `Log.*` çağrısı | 43 | Release'te de derleniyor (R8 çoğunu atar ama hepsi değil) |
| `static` alan | 21 | Çoğu sabit; 4 tanesi nesne tutuyor (`interstitial`, `rewarded`, `CURRENT`, `Guard.cached`) |
| `TODO / FIXME` | 0 | İyi |
| `System.out` / `printStackTrace` | 1 | Tek kaçak |
| `.commit()` (ana iş parçacığı diski) | 0 | İyi: hepsi `apply()` |

---

## 4. Senaryo doğruluk kontrolü

Her satır: **akış → kodda ne oluyor → doğru mu**.

| # | Senaryo | Dayanak | Sonuç |
|---|---|---|---|
| 1 | TV oynatıcıda geri tuşu (Android 16) | `PlayerActivity:1937 registerBackHandler()` → `goHome()` → `AudioService.stop` + `finish` | ✅ Doğru |
| 2 | Çoklu ekranda geri tuşu | `MultiActivity:1355` aynı desen → `stopAllAndClose()` | ✅ Doğru |
| 3 | Kayıt durdurma donması | `stopRecordingAsync()` ayrı iş parçacığında | ✅ Doğru (10.72'de düzeltildi) |
| 4 | Veri sayacı kümülatif | `Prefs.addUsage:462` gün kontrolü yok, hep ekler | ✅ Doğru |
| 5 | Veri sayacı eşzamanlılık | Aynı metot oku-sonra-yaz yapıyor (`getLong` → `putLong`). İki iş parçacığı aynı anda çağırırsa bir güncelleme kaybolur | ⚠️ Küçük sapma → `synchronized` |
| 6 | Reklam açık/kapalı | `Prefs.adsOff` varsayılan `false`; `Ads.CLOSED_TEST=false` → gerçek birim | ✅ Doğru |
| 7 | Kendi reklamına tıklama koruması | `OWNER_TEST_DEVICES` sabit listede | ✅ Doğru |
| 8 | Güncelleme indirme bildirimi | `Update:192` API 33+ için `RECEIVER_EXPORTED` | ✅ Doğru (lint yanlış pozitif) |
| 9 | Play paketinde kendini kurma | AAB'de `REQUEST_INSTALL_PACKAGES` ve FileProvider **yok** | ✅ Doğru |
| 10 | Ülke listesi gelmezse | `Prefs.markCountryMiss` + `isCountryMiss` (tekrar denemeyi keser) | ✅ Doğru |
| 11 | Kayan yazı ANR'i | Bitmap önbelleği + kaydırma; her karede harf çizimi yok | ✅ Doğru — **ama** `onDraw` içinde `new Paint()` var (`GlowTicker:292`) → her karede çöp üretimi |
| 12 | PiP pencere oranı | `videoW/videoH` ile `setAspectRatio` | ✅ Doğru; `setAutoEnterEnabled` eksik |
| 13 | Ağ yokken uygulama | `Guard.check()` hata durumunda `true` döner (fail-open) | ⚠️ Bilinçli; belgede yazılı |
| 14 | Depolama izni | `WRITE/READ_EXTERNAL_STORAGE` yalnız `maxSdkVersion=28` | ✅ Doğru |
| 15 | Yedekleme | `allowBackup=false` | ✅ Doğru; `dataExtractionRules` önerilir |

**Cihazda denenmeyenler (dürüst liste):** radyo HTTPS geri dönüşü (D-02), hızlı zap yarışı (D-03),
reklam sonrası canlıya dönüş (D-05), uçak modu sonrası liste damgası (D-06), 30'dan az kanallı ülke
etiketi (D-08), hata bildir e-postası (D-09), çoklu ekran + kayıt + uyku regresyonu (D-12),
tablet/yatay/D-pad turu.

---

## 5. Güncelleme listesi (10.73 için)

Öncelik: **P0 = kullanıcıyı/hesabı doğrudan etkiler**, P1 = kalite ve Google puanı, P2 = hijyen.

| No | P | İş | Dosya | Etki | Süre |
|---|---|---|---|---|---|
| G-1 | P0 | `onDraw` içindeki `new Paint()` alanlara taşı (`haloPaint`, `scrollPaint`) | `GlowTicker.java:287-321` | Kayan yazıda GC duraklaması / mikro takılma biter | 20 dk |
| G-2 | P0 | `Prefs.addUsage` → `synchronized` + tek `Editor` | `Prefs.java:462` | Sayaç kaybı biter | 10 dk |
| G-3 | P0 | 230 yutulan istisnayı `CrashLog.note(...)` ile günlüğe bağla (en az `Player`, `AudioService`, `Update`) | 6 dosya | Sessiz hata yerine kayıt; destek hızlanır | 1–2 saat |
| G-4 | P1 | `android:enableOnBackInvokedCallback="true"` + `OnBackPressedDispatcher`'a geçiş | `AndroidManifest.xml`, `PlayerActivity`, `MultiActivity` | Android 14–16'da geri tuşu garantisi | 1 saat + cihaz testi |
| G-5 | P1 | `MainActivity`/`AboutActivity` portre kilidini kaldır, yatay düzen ekle | manifest + `res/layout` | **Google büyük ekran/tablet kalite puanı** | 3–4 saat |
| G-6 | P1 | `setAutoEnterEnabled(true)` + `setSourceRectHint` (PiP) | `PlayerActivity` | PiP geçişi pürüzsüz | 30 dk |
| G-7 | P1 | `dataExtractionRules` ekle, `allowBackup` kaldır | `res/xml`, manifest | Yedekleme politikası net | 20 dk |
| G-8 | P1 | Lint kapısı: `abortOnError true` (en az `error`), baseline dosyası üret | `app/build.gradle`, `lint-baseline.xml` | Yeni hata sürüme giremez | 30 dk |
| G-9 | P1 | `media3 1.4.1 → 1.11.1`, `UMP 3.0.1 → 4.0.0`, `recyclerview 1.4.0` | `app/build.gradle` | Oynatıcı hata düzeltmeleri + Play uyumu | 1 saat + test |
| G-10 | P2 | Widget metinlerini `@string`'e taşı, 9sp → 11sp | `res/layout/widget_umay.xml` | Erişilebilirlik | 30 dk |
| G-11 | P2 | `StreamRecorder:93` `Locale.ROOT` | `StreamRecorder.java` | Arapça/Rusça cihazda dosya adı hatası biter | 5 dk |
| G-12 | P2 | 11 `ObsoleteSdkInt` ölü dalını sil | `AudioService`, `PlayerActivity`, `Update` | Temiz kod | 30 dk |
| G-13 | P2 | `largeHeap="true"` kaldır (ölç: bellek yeterli mi) | manifest | Gereksiz bellek talebi biter | 15 dk + ölçüm |
| G-14 | P2 | 19 sahipsiz `postDelayed` için `removeCallbacks` | 5 dosya | Ekran kapandıktan sonra iş bitmez | 1 saat |
| G-15 | P2 | `SetTextI18n` (28) metinlerini `i18n.tsv`'ye taşı | 4 dosya | 8 dilde tutarlılık | 2 saat |

**Kabul kriteri (her sürümde aynı):**
1. `bash gradle-build.sh bundleRelease` → hata yok.
2. `python tools/verify-aab.py CanliTV.aab --expect-version <yeni>` → **TEMİZ**.
3. `bash gradle-build.sh lint` → yeni `Error` yok.
4. Cihazda: açılış, TV8 aç, kanal değiştir, kayıt başlat/durdur, geri tuşu, çoklu ekran, radyo
   arka plan, ülke değiştir, ayarlar → çökme **0**, ANR **0** (`adb logcat` + `dumpsys dropbox`).

---

## 6. "Google bizi öne çıkarsın" — ne yapıldı, ne eksik

Google sıralamasında tek bir "sihirli kod" yok. Etki sırası: **yorum/puan + kurulum + tutundurma
(Play Console verisi)**, sonra teknik kalite. Teknik tarafta yapılanlar zaten tamam:

| Kriter | Durum |
|---|---|
| `targetSdk 36` (Android 16) | ✅ |
| App Bundle (AAB) | ✅ 7,5 MB |
| 64-bit uyumu | ✅ (native kod yok) |
| `minSdk 26` | ✅ (Android 8+) |
| Ağ güvenliği (`cleartext=false`) | ✅ |
| İzinsiz takip yok, `allowBackup=false` | ✅ |
| 8 dilde mağaza metni + ekran görüntüsü | ✅ |
| Kapalı test → üretim erişimi | ✅ onaylandı |
| **Büyük ekran (tablet/yatay) desteği** | ❌ portre kilidi (G-5) |
| **Predictive back (Android 13+)** | ❌ manifest opt-in yok (G-4) |
| **Uygulama içi "puan ver" akışı** | ❌ yok — puan sayısını doğrudan artırır |
| **Android Vitals takibi** (çökme/ANR oranı) | ❌ ölçüm yok (G-3, G-8 ile başlar) |
| Mağaza anahtar kelimeleri | ◐ başlık/kısa açıklama iyi; "canlı tv", "radyo" geçiyor |

Önerilen sıra (yayından **sonra**, çünkü her kod değişikliği yeni sürüm = yeni inceleme):
1. G-1, G-2, G-3 → çökme/ANR oranını düşür (Vitals puanı).
2. G-5, G-4 → tablet + yeni Android sürümleri (Google'ın "large screen" ve "predictive back"
   önerileri; mağaza vitrininde tablet cihazlarda görünme).
3. Uygulama içi puan akışı: `Play In-App Review API` (`com.google.android.play:review`).
   Yalnız olumlu deneyimden sonra (ör. 5 kanal başarıyla açıldı) göster; her açılışta sorma.
4. AdMob mağaza bağlantısı + `app-ads.txt` doğrulaması → reklam geliri.

**Bugün yapmadım:** G-1…G-15 kod değişikliklerini uygulamadım. Sebep: 181 numaralı sürüm
Google incelemesinde. Yeni bir AAB (182) yüklemek incelemeyi baştan başlatır. 181 yayınlandıktan
sonra bu liste tek sürümde (10.73 / 182) uygulanır ve aynı kabul kriterleriyle doğrulanır.

---

## 7. Bu turda yapılan değişiklikler (kod)

| Dosya | Değişiklik |
|---|---|
| `site/public/good/tr.json` | `http://` 2 kayıt çıkarıldı (120 → 118 kanal). Dosya JSON olarak doğrulandı |
| `README.md` | Eski sayılar düzeltildi: 10.41 → 10.72, 124 → 117 kanal, 54 → 56 ülke, "günlük varsayılan açık" → kapalı |
| `tools/lint-ozet.py` | Yeni: lint XML'ini seviye/kural/dosya olarak özetler |
| `tools/lint-detay.py` | Yeni: seçilen kuralların dosya:satır ayrıntısını yazar |

Bu dört değişiklik **APK/AAB içeriğini değiştirmez** (biri yalnız sunucu verisi, biri belge,
ikisi geliştirici aracı).

### 10.73 (182) — hazırlanan güncelleme paketi

Ayrıca G-1, G-2, G-4, G-11 maddeleri uygulandı ve sürüm **10.73 (182)** olarak derlendi:

| Dosya | Değişiklik |
|---|---|
| `GlowTicker.java` | `onDraw` içindeki iki `new Paint()` kalıcı alana taşındı |
| `Prefs.java` | `addUsage` `synchronized` |
| `StreamRecorder.java` | `toLowerCase(Locale.ROOT)` |
| `AndroidManifest.xml` | `enableOnBackInvokedCallback="true"` |
| `app/build.gradle` | 10.73 (182) |

Çıktılar: `guncelleme/10.73/CanliTV.aab` (7.518.662 bayt, **denetim TEMİZ**),
`guncelleme/10.73/CanliTV.apk` (4.432.130 bayt), `guncelleme/10.73/OKUBENI.md`.
Cihaz bağlı olmadığı için APK telefona **kurulmadı**; geri tuşu testi yapılmadı.

---

## 8. Riskler

| Risk | Etki | Önlem |
|---|---|---|
| 230 yutulan istisna | Sessiz bozulma, teşhis zorluğu | G-3 |
| Lint kapısı kapalı (`abortOnError false`) | Yeni hata fark edilmez | G-8 |
| Media3 1.4.1 (eski) | Yeni cihazlarda oynatma hatası | G-9 + cihaz testi |
| AdMob hesabı askıda | Reklam geliri yok | Play yayını + AdMob incelemesi |
| Ülke listelerinde lisanslı marka | Play kaldırma riski | `rights=public` filtresi (yapıldı) + şikâyet akışı |
