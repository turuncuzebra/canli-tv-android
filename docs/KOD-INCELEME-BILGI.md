# UMAY Multi TV — dış kod incelemesi için özet

Bu belge, `bash tools/claude-zip.sh` ile üretilen zip'in içindedir. Amaç: uygulamayı
tanımayan bir inceleyicinin kodu hızlı anlaması.

Zip **yalnız okunabilir kaynağı** içerir: Java, XML, gradle, veri dosyaları, belgeler.
Resim, video, APK, AAB, keystore ve şifre dosyaları **yoktur**.

## Uygulama

| | |
|---|---|
| Ad | UMAY Multi TV: Canlı TV Radyo |
| Paket | `com.cengiz.canlitv` |
| Sürüm | 10.73 (versionCode 182) |
| Dil | Java, Android SDK 36 (minSdk 26, targetSdk 36, compileSdk 36) |
| Yapı | Gradle 8.14.3, tek modül (`app`) |
| Kütüphaneler | Media3 (ExoPlayer) 1.4.1, AppCompat, RecyclerView 1.3.2, Google UMP 3.0.1, AdMob |
| Play durumu | 10.72 (181) incelemede; 10.73 (182) yerelde hazır |

## Ne yapar

- 970 canlı TV kanalı + radyo, 54 hazır ülke. Liste `assets/` içindeki M3U/JSON'dan gelir.
- Reklam davranışı: geçiş reklamı her **3. kanal değişiminde** (zamanlayıcı reklam yok);
  oynatıcı bannerı **5 dk görünür / 5 dk gizli**.
- Sunucudan güncel liste çeker (site ve CDN bu zip'te yok).
- ExoPlayer ile HLS/TS oynatır: PiP, tam ekran, kayıt, çoklu pencere.
- AdMob banner/geçiş/ödüllü reklam. Ödüllü izleyince 15 dakika reklamsız.
- İzleme ve kayıt sayaçları yerelde tutulur.

## Dosya düzeni

```
src/com/cengiz/canlitv/   58 Java dosyası (~19.300 satır)
  PlayerActivity.java     oynatıcı, ~2.100 satır (en riskli dosya)
  MultiActivity.java      çoklu ekran
  MainActivity.java       kanal listesi
  Prefs.java              tüm ayarlar ve sayaçlar
  StreamRecorder.java     kayıt
  GlowTicker.java         kayan yazı (özel View)
  Ads.java                reklam yönetimi
AndroidManifest.xml
app/build.gradle          sürüm, imza, bağımlılıklar
res/                      yalnız XML (layout, values, xml)
assets/                   kanal listeleri, i18n.tsv
tools/*.py                yardımcı betikler (AAB/APK denetimi, Play yükleme)
docs/*.md                 ölçüm ve analiz belgeleri
```

## Derleme

```bash
bash gradle-build.sh bundleRelease   # app/build/outputs/bundle/release/app-release.aab
bash build.sh                        # imzalı APK
bash gradle-build.sh lint            # lint raporu
```

`keystore.properties` ve `local.properties` bilerek çıkarıldı. Derleme için gerekmez;
imza ve SDK yolu makineye özeldir.

## Bilinen sorunlar (son lint: 98 hata / 85 uyarı)

1. 93 × `UnsafeOptInUsageError` — Media3 `@UnstableApi` kullanımı, `@OptIn` eksik.
2. `PlayerActivity:1932`, `MultiActivity:1348` — `onBackPressed` yerine
   `OnBackInvokedCallback` (Android 13+). Manifest'te
   `enableOnBackInvokedCallback="true"` yeni açıldı.
3. `PlayerActivity:116` — `static CURRENT` Activity referansı; `onDestroy`'da null'lanıyor.
4. `GlowTicker`, `SpectrumView`, `EqFader` — `onDraw` içinde nesne üretimi.
   `GlowTicker` 10.73'te düzeltildi, diğer ikisi duruyor.
5. Bağımlılıklar eski: media3 1.4.1 → 1.11.x, UMP 3.0.1 → 4.x, recyclerview 1.3.2.
6. `MainActivity` ve `AboutActivity` portre kilidi — tablet/yatay desteği yok.
7. 230 yutulan istisna (`catch` içinde log yok), 21 çıplak `new Thread`.
8. `lint { abortOnError false }` — lint hatası derlemeyi durdurmuyor.

## İncelenmesini istediğimiz başlıklar

1. **Oynatıcı yaşam döngüsü:** ExoPlayer, kayıt, PiP ve reklam geçişleri aynı Activity'de.
   Sızıntı veya çökme riski var mı?
2. **İş parçacıkları:** 21 `new Thread`, çok sayıda `postDelayed`. Yarış koşulu kalan yer var mı?
3. **Kayıt (`StreamRecorder`):** çoklu pencere ve kanal değişiminde dosya bozulması riski.
4. **Reklam akışı (`Ads`):** UMP onayı, ödüllü sayaç, SDK hazır değilken davranış.
5. **Gizlilik:** `allowBackup="false"`, `dataExtractionRules` yok. Play politikası riski?
6. **Tablet/yatay:** portre kilidini kaldırmanın en az riskli yolu nedir?
7. **Media3 1.11'e yükseltme:** kırılma beklenen API'ler ve doğru sıra.

## Zip'e girmeyenler

`site/`, `releases/`, `GUNCELLEMELER/`, `YEDEK/`, `pazarlama/`, `tanitim/` klasörleri
girmez. Onlar veri, arşiv ve pazarlama malzemesidir; kod incelemesi için gerekmez.
