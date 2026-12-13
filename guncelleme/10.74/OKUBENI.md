# UMAY Multi TV 10.74 (183) — güncelleme paketi

Tarih: 13 Aralık 2026, 23:41 · Hazırlayan: Freebuff

## Bu klasörde ne var

| Dosya | Boyut | Ne için |
|---|---|---|
| `CanliTV.aab` | 7.518.845 bayt | **Play Console'a yüklenecek dosya** (sürüm 10.74, kod 183) |
| `CanliTV.apk` | 4.431.330 bayt | Telefona elle kurmak için (aynı anahtar: CN=UMAY Multi TV) |

- AAB sha256: `676dc7277b2ff105df23ac5e8665201211f23725381e7d0a3662a024a53379a7`
- `python tools/verify-aab.py guncelleme/10.74/CanliTV.aab` → **✅ TEMİZ**
- `python tools/verify-apk.py ... --prev guncelleme/10.73/CanliTV.apk` → **✅ TEMİZ**
  (sınıf +0, dosya +1, boyut −800 bayt)
- Paket manifesti (bundletool ile okundu): `allowBackup="false"`,
  `dataExtractionRules="@xml/data_extraction_rules"`, `REQUEST_INSTALL_PACKAGES` **yok**.

## 10.74'te değişenler

| # | Dosya | Değişiklik | Neden |
|---|---|---|---|
| 1 | `res/xml/data_extraction_rules.xml` (yeni) | Bulut yedeği ve cihaz transferi tüm veriler için kapalı | Android 12+ uyarısı; Play "Veri güvenliği" beyanı |
| 2 | `AndroidManifest.xml` | `android:dataExtractionRules="@xml/data_extraction_rules"` | Yukarıdaki dosyayı bağlar |
| 3 | `Update.java` | `fromPlay()` eklendi: Play'den kurulumda yalnız mağaza sayfası açılır, indirme akışına girilmez | Play politikası: uygulama kendi APK'sını kuramaz |
| 4 | `Lang.java` | Ölü hesap metinleri silindi: `password`, `pass_hint`, `forgot_hint`, `err_login` | İnceleyici "hesap sistemi" görmesin; 108 → 104 anahtar |
| 5 | `assets/channels.m3u` | KRT kaydı çıkarıldı (`raw.githubusercontent` kaynaklı) | Telif/kaynak güvenliği; `check-lists.py` artık temiz |
| 6 | `PlayerActivity.java` | Reklam kuralı yorumu koda uyduruldu | Yorum "15 dakikada bir" diyordu, kodda zamanlayıcı yok |
| 7 | `app/build.gradle` | 10.73 (182) → **10.74 (183)** | Sürüm numarası |

## Nasıl kullanılır

**Play'e yüklemek için** (10.72 / 181 yayınlandıktan sonra):

```
cd CANLI-TV-APP
python tools/play-upload.py --upload guncelleme/10.74/CanliTV.aab --track production --status completed --name "UMAY Multi TV 10.74 (183)" --notes <notlar.txt>
```

**Telefona kurmak için:**

```
adb install -r -d guncelleme/10.74/CanliTV.apk
```

## Bu turda doğrulanmayanlar

- Telefona kurulmadı (kullanıcı "sonra yükleriz" dedi). Açılış, geri tuşu, kayıt testi
  yapılmadı.
- `dataExtractionRules` ve `fromPlay()` yalnız derlemeden ve manifest denetiminden geçti;
  cihazda denenmedi.
- Play'e hiçbir şey yüklenmedi (bilerek).

## Sonraki tur için sırada

1. Lint: 93 `UnsafeOptInUsageError` için `@OptIn`, sonra `abortOnError true`.
2. 230 boş `catch` → `CrashLog.e`; 21 çıplak `new Thread` → tek havuz.
3. `SpectrumView` / `EqFader` içinde `onDraw` sırasında nesne üretimi.
4. Media3 1.4.1 → 1.11.x, UMP 3.0.1 → 4.x (ayrı sürümde).
