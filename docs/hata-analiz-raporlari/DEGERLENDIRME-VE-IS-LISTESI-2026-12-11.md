# AI Raporları — Doğrulama, İş Listesi ve Değerlendirme

11 Aralık 2026 · v10.40 (149) · Kaynak: proje dosyaları (zip değil) + derlenmiş `CanliTV.aab`

Bu belge iki AI raporunun (Claude, ChatGPT) iddialarını **kendi ölçümlerimle** karşılaştırır.
Bu turda **hiçbir kod değişikliği yapılmadı**.

---

## 1. Doğrulanan bulgular (gerçekten var)

| # | Bulgu | Ölçüm / kanıt | Durum |
|---|---|---|---|
| D-1 | Ülke listeleri ham: lisanslı marka, çıplak IP, http, harici logo | 55 dosya, **3.489 kanal**, **379 çıplak IP**, **568 http**, **3.333 harici logo**, marka adı taraması **252**, çocuk adı **69** (`_tmp/liste_sayim.py`) | ✅ Var (Claude'un ~302/~120'si geniş liste; yön doğru) |
| D-2 | Hata günlüğü varsayılan AÇIK | `Prefs.autoLogSend` → `getBoolean("autoLogSend", true)` | ✅ Var |
| D-3 | Belgeler "varsayılan kapalı" diyor | `README.md` ("varsayılan **kapalı**"), `site/public/index.html` ("varsayılan kapalı"), `CrashLog.uploadIfDue` yorumu ("varsayılan KAPALI") | ✅ Çelişki gerçek |
| D-4 | Cihaz kimliği Android ID | `CrashLog.deviceId` → `ANDROID_ID` ilk 16 karakter | ✅ Var. Politika kaynağı doğru yazıyor ama önüne "rastgele" demiş → düzeltilmeli |
| D-5 | AAB'de kendini güncelleme izni | `CanliTV.aab` manifestinde `REQUEST_INSTALL_PACKAGES` **yok**, `package-archive` **yok**, FileProvider **yok** | ✅ Doğru yapılmış (ChatGPT'nin H-01 endişesi burada geçersiz) |
| D-6 | Kapalı testte gerçek reklam birimleri | `Ads.TEST_MODE = BuildConfig.DEBUG` → release kapalı testte **gerçek** birimler | ✅ Risk gerçek (AdMob askısı sürüyor) |
| D-7 | URL `hashCode()` anahtar | `fail:`, `failAt:`, `rfail:`, `q:`, `no:` + `url.hashCode()` | ✅ Var (çakışma olasılığı düşük ama gerçek; `use:`/`useS:` zaten tam URL'ye taşınmış) |
| D-8 | Harici logo indirme | `LogoLoader` imgur / wikimedia / axios vb. adreslere doğrudan istek atıyor | ✅ Var |
| D-9 | `HlsRecorder.sleep()` interrupt'ı yutuyor | `catch (InterruptedException ignored) { }` (satır 290) | ✅ Var |
| D-10 | `Guard` fail-open | `check()` → `catch (Throwable t) { return true; }` | ✅ Var (bilinçli tercih, yine de yazılmalı) |
| D-11 | README eski | README "Son APK: v9.73", radyo 32 (gerçek 31), ülke 50 | ✅ Var |
| D-12 | Radyo sayaç atfı | `AudioService` tek `currentUrl` ile `Prefs.addUsage` çağırıyor; istasyon değişiminde bayt yeni istasyona yazılabilir | ✅ Küçük sapma |
| D-13 | Logolu ülkeler bayat | `us.json` updated 2026-11-24 | ✅ Var |

## 2. Yanlış veya abartılı bulgular

| İddia | Gerçek | Sonuç |
|---|---|---|
| H-01 "gradle-build.sh ZIP'te yok, derleme kırılır" | Dosya projede **var** ve çalışıyor; zip'e konmamış | Proje hatası değil, **zip içeriği** hatası. Yalnız incelemeyi zorlaştırdı |
| H-09 "tek başarısız denemede kanal gizleniyor" | Gizleme eşiği `Prefs.fails >= 2` (`ChannelFilter`); elle tarama 1 strike yazıyor, otomatik tarama daha fazla | **Yanlış.** Davranış zaten korumalı |
| H-12 "ayarlar banner'ı sabit 411×64" | `AdManager` `getCurrentOrientationAnchoredAdaptiveBannerAdSize` kullanıyor | Muhtemelen **çözülmüş**; yalnız cihazda gözle doğrulama gerekir |
| P0-5 "AAB'de izin kalabilir" | AAB temiz | Risk yok, yine de `verify-apk.py`'ye kontrol eklenebilir |
| H-04 "reklam yönetimi bozuk olabilir" | Kodda yaşam döngüsü temizliği var; sorun **kanıtlanmadı** | Şüphe listesi; acele değişiklik gereksiz |

## 3. Raportlar değerli mi? (kendi görüşüm)

**Evet, değerli — ama seçici.** Değeri şurada:

1. **Ülke listeleri (D-1).** İkisi de aynı yeri işaret etti ve sayı doğru. Bu, uygulamanın en büyük tek riski: lisanslı marka + ham IP + http. Play şikâyeti, AdMob kazancı ve hesabın tamamı buradan gider. **Bu madde parayla satın alınamayacak kadar önemli.**
2. **Gizlilik/günlük çelişkisi (D-2…D-4).** Küçük kod işi, büyük itibar riski. AB kullanıcısı + Veri Güvenliği formu = inceleme sorusu.
3. **Kapalı testte gerçek reklam (D-6).** AdMob ikinci ihlalde kalıcı kapatır. Test aşamasında gerçek reklamın hiçbir faydası yok.
4. **hashCode (D-7).** Ucuz düzeltme, veri karışmasını kökten bitirir.

Değeri **düşük** olanlar: reklam yaşam döngüsü spekülasyonu, "segmentleri bölme", Firebase/Remote Config, "ana ekranı profesyonelleştirme" (Ö-01) gibi görsel işler. Bunlar yayından sonra, gerçek kullanıcı yorumu geldikten sonra.

ChatGPT'nin raporu **daha temiz yazılmış**, Claude'un raporu **daha doğru risk haritası** çıkarmış. Claude'un sayıları biraz şişkin (marka 302, çocuk 120), ama sonuç aynı. ChatGPT'nin en büyük katkısı "çalışan özelliği bozma" kuralı; en büyük hatası H-01'i proje hatası sanması.

---

## 4. İş listesi (öncelik sırasıyla)

### P0 — Üretimden önce (Google/hesap riski)

| No | İş | Dosya | Etki | Süre |
|---|---|---|---|---|
| P0-1 | Ülke listelerini temizle: `rights` alanı zorunlu, http/çıplak IP/harici logo/lisanslı marka/çocuk kanalı çıkarma, ülke başına 10–25 doğrulanmış kanal | `site/public/good/*.json`, `site/public/kanallar.json`, yeni `tools/good-uret.py` | Play kaldırma riskini **kökten** keser; "açılmayan kanal" şikâyetini düşürür | 1–2 gün |
| P0-2 | Kapalı testte zorunlu test reklamı (`CLOSED_TEST` bayrağı) + testerlere "tıklama" uyarısı | `Ads.java`, `AdManager.java`, `AdsTest.java` | AdMob kalıcı kapanma riskini keser | 2–3 saat |
| P0-3 | Günlük gönderimi: varsayılan kapalı veya ilk açılışta onay; rastgele UUID; metinler aynı | `Prefs.java`, `CrashLog.java`, `README.md`, `site/public/index.html`, gizlilik politikası | Veri Güvenliği uyuşmazlığı + AB itibar riski | 3–4 saat |
| P0-4 | Geri tuşu: Android 16'da arka plan sesi kalmasın (dispatcher veya `enableOnBackInvokedCallback` netleştir) | `PlayerActivity`, `MultiActivity`, `AndroidManifest.xml` | Kullanıcı şikâyeti + "ses kapanmıyor" 1 yıldız | 2 saat + cihaz testi |
| P0-5 | `verify-apk.py` AAB'de `REQUEST_INSTALL_PACKAGES`/FileProvider/package-archive arasın, bulursa dursun | `tools/verify-apk.py` | Gelecekteki sürümlerde kaza önlenir | 1 saat |

### P1 — Kapalı test sırasında (beğeni ve performans)

| No | İş | Etki |
|---|---|---|
| P1-1 | Sunucu listelerini günlük otomatik tara (GitHub Actions + `check-lists.py`); 7 günden eski liste "eski" sayılsın | Ölü kanal sayısı düşer → "kanal açılmıyor" yorumu azalır |
| P1-2 | Logoyu varsayılan kapat / baş harf rozeti; ya da logoları kendi sunucundan ver | Sayfa açılışı hızlanır, üçüncü taraf isteği biter, marka riski düşer |
| P1-3 | Çocuk kanallarını listeden çıkar (politika "13+, çocuk kanalı yok" diyor) | Hedef kitle/IARC çelişkisi kapanır |
| P1-4 | Canlı gecikme: `targetOffsetMs` 10–12 sn | "Yayın 30 sn geriden" şikâyeti biter — **beğeniye en hızlı etki eden madde** |
| P1-5 | URL anahtarlarını SHA-256'ya taşı, eski kayıtları göç ettir | Sayaç/kalite karışması biter |
| P1-6 | Radyo sayacını kaynağa bağla (tek `currentUrl` yerine baytı okuyan kaynak) | Veri sayacı doğru olur |
| P1-7 | `HlsRecorder` iptal/interrupt düzeltmesi, yarım dosya işaretleme | Kayıt iptali hatası biter |
| P1-8 | README + sürüm notlarını 10.40'a güncelle, eski raporlara sürüm başlığı | Yeni ajanlar yanlış bilgiyle çalışmaz |

### P2 — Yayın sonrası (beğeni/gelir büyütme)
- Açılma süresi ve ilk kare ölçümü (P1-4 ile birlikte ölç, sayı yaz).
- Tablet + yatay + D-pad/kumanda turu (kullanıcı tablet işini en sona bıraktı).
- Ayarları 5 gruba toplama (kullanıcı onayı bekliyor).
- Radyo ekranı: favoriler + son dinlenenler (elde var olanlarla, yeni altyapı yok).
- Erişilebilirlik: TalkBack etiketleri + dokunma hedefi 48 dp.
- Remote Config / analiz / mediation: **şimdilik gerekmez**.

---

## 5. Yapmazsak ne olur?

| Madde | Yapmazsak |
|---|---|
| P0-1 | ABD/Almanya gibi ülkelerde lisanslı marka akışı yayınlanır. Tek şikâyette uygulama kaldırılır, AdMob kazancı iptal edilir, aynı hesapla yeni uygulama açmak zorlaşır. Ayrıca 568 http + 379 IP adresi zaten oynamaz → yorumlar düşer |
| P0-2 | Kapalı testte 12 kişi gerçek reklama tıklar. AdMob ikinci ihlalde kalıcı kapatır; o zaman gelir modeli sıfırlanır |
| P0-3 | AB/İngiltere kullanıcısı için izinsiz tanımlayıcı gönderimi. Veri Güvenliği formu ile kod çelişirse inceleme sorusu; itibar kaybı |
| P0-4 | Android 16'da geri tuşunda radyo/ses çalmaya devam eder. "Uygulama kapanmıyor" yorumu |
| P1-1 | Kanal adresleri 2–4 haftada ölür. Uygulama içi tarama yalnız gizler, düzeltmez → liste sessizce küçülür |
| P1-4 | Yayın 30+ sn geriden gelir. Canlı spor/haber için bu, tek başına 1 yıldız sebebi |

---

## 6. Google ile sorun yaşamamak için kontrol listesi

1. **İçerik hakkı:** Her kanalda `rights` alanı; `unknown` üretime girmesin. Şikâyet akışı 48 saatte çalışsın (`telif-bildirimi.html` var).
2. **Meta veri:** "50 ülke", "resmî akış" gibi ifadeler kalksın. Yalnız **hazır** ülke sayısı yazılsın.
3. **Hedef kitle:** 13+ beyanı ile çocuk kanalları çelişmesin. Çocuk kanallarını çıkar.
4. **Reklam:** Kapalı testte test birimi. Banner ile düğme arası ≥16 dp. Reklamı video başlamadan göstermeme kuralı korunsun.
5. **Veri güvenliği:** Politika + site + README + Console formu **aynı cümleyi** yazsın. Android ID → rastgele UUID.
6. **Ön plan servisi:** `mediaPlayback` beyanı Console'da dolu ve açıklaması gerçek davranışla uyumlu olsun.
7. **app-ads.txt:** Kendi alan adında (`turuncuzebra.com`) doğrulansın; AdMob'da "doğrulandı" görünsün.
8. **Kapalı test:** 12 tester 14 gün kesintisiz. Sayı 12'nin altına düşmesin.
9. **Kendi kendini güncelleme:** AAB'de izin yok (doğrulandı). Her sürümde `verify-apk.py` bunu denetlesin.
10. **Aile/çocuk programı:** Başvurulmasın; uygulama 13+ kalsın.

---

## 7. Hangi ajanla yapılmalı?

- **Kod yazma ve cihazda doğrulama:** ben (Freebuff). Depo, ADB, derleme, imza ve ölçüm bende. Başka ajan burada çalışamaz.
- **GPT-6 / Luna / Haiku:** Rapor okuma ve metin üretmede iyi; ama projeyi derleyemez, telefona kuramaz, ölçüm yapamaz. Kararı onlara bırakmak "yaptım" diyen ama kanıtı olmayan iş üretir.
- **Doğru kullanım:** Bir işi ben yaparım, sonra **Claude veya GPT'ye yalnız "bu diff'i denetle, çalışan özelliği bozuyor mu" diye** verirsin. İkinci göz olarak değerli; birinci el olarak değil.
- **Sıra:** P0-1 → P0-2 → P0-3 → P0-4 → P1 turu. Her sürümde `verify-apk.py` çıktısı + cihaz testi.
