# UMAY Multi TV 10.73 (182) — güncelleme paketi

Tarih: 13 Aralık 2026, 02:12 · Hazırlayan: Freebuff

## Bu klasörde ne var

| Dosya | Boyut | Ne için |
|---|---|---|
| `CanliTV.aab` | 7.518.662 bayt | **Play Console'a yüklenecek dosya** (sürüm 10.73, kod 182) |
| `CanliTV.apk` | 4.432.130 bayt | Telefona elle kurmak için (Play imzasıyla aynı anahtar: CN=UMAY Multi TV) |

AAB denetimi: `python tools/verify-aab.py CanliTV.aab --expect-version 10.73` → **TEMİZ**
(izin yok, FileProvider yok, kendini kurma akışı yok).

## 10.73'te düzeltilenler

| # | Dosya | Değişiklik | Neden |
|---|---|---|---|
| 1 | `GlowTicker.java` | `onDraw` içinde her karede `new Paint()` yerine iki kalıcı `Paint` alanı | Kayan yazıda çöp toplama baskısı ve mikro takılma |
| 2 | `Prefs.java` | `addUsage(...)` artık `synchronized` | İki iş parçacığı aynı anda yazınca sayaç kaybolmuyor |
| 3 | `StreamRecorder.java` | `toLowerCase(Locale.ROOT)` | Arapça/Rusça cihazda kayıt dosyası türü yanlış seçilmiyor |
| 4 | `AndroidManifest.xml` | `android:enableOnBackInvokedCallback="true"` | Android 13–16 geri tuşu; kod zaten `OnBackInvokedCallback` kaydediyor |
| 5 | `app/build.gradle` | sürüm 10.72 (181) → **10.73 (182)** | Play sürüm numarası zorunlu |

## Nasıl kullanılır (yarın)

**Play'e yüklemek için** (181 yayınlandıktan sonra):

```
cd CANLI-TV-APP
python tools/play-upload.py --upload guncelleme/10.73/CanliTV.aab --track production --status completed --name "UMAY Multi TV 10.73 (182)" --notes <notlar.txt>
```

Not: 181 numaralı sürüm hâlâ incelemede. Onaylanıp yayınlanmadan 182 yüklemeyin; inceleme
baştan başlar.

**Telefona kurmak için:**

```
adb install -r guncelleme/10.73/CanliTV.apk
```

## Bu turda doğrulanmayanlar

- Telefon bağlı değildi: APK cihaza kurulmadı, açılış/kayıt/geri tuşu denenmedi.
- Yeni manifest ayarı (`enableOnBackInvokedCallback`) yalnız derlemeden geçti; cihazda
  geri tuşu testi yarın yapılmalı.
- Play yüklemesi yapılmadı (bilerek).

## Sonraki tur (10.74) için sırada

1. Tablet/yatay desteği (portre kilidini kaldır) — Google büyük ekran puanı.
2. `Play In-App Review` ile "puan ver" akışı.
3. 230 yutulan istisnayı `CrashLog`'a bağla.
4. Media3 1.4.1 → 1.11.1, UMP 3.0.1 → 4.0.0.
5. Lint kapısı: `abortOnError true` + baseline.

Ayrıntı: `docs/GUNCELLEME-2026-12-12-DETAYLI-ANALIZ.md`
