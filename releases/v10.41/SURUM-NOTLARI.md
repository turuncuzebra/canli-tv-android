# UMAY Multi TV — 10.41 (150)

Tarih: 11 Aralık 2026

Bu sürüm yeni özellik eklemez. Play'den kaldırılma ve AdMob kapanma riskini
kaldırır, gizlilik metinlerini kodla eşitler.

## 1. Ülke listeleri temizlendi (en önemli madde)

Sunucudaki ülke listeleri ham veriydi: lisanslı marka adları, çıplak IP adresleri,
http adresleri, çocuk kanalları ve harici (imgur/Wikipedia) logo adresleri vardı.

- Yeni araç: `tools/good-temizle.py`. Kuralları: yalnız https, çıplak IP yok,
  ticari/lisanslı marka yok, çocuk/yetiskin içerik yok, ülke engelli ("Geo-blocked") yok,
  harici logo yok, ülke başına en fazla 25 kanal.
- Sonuç: **3.489 kanal → 1.003 kanal**, 55 ülke → **54 hazır ülke**.
  Çıplak IP 379 → **0**, http 568 → **0**, harici logo 3.333 → **0** (Türkiye hariç).
- Türkiye listesi (`good/tr.json`, 124 kanal) **bilerek dokunulmadı**: elden geçirilmiş
  liste ve uygulamanın ana içeriği.
- `good/index.json` yalnız 5+ kanalı olan ülkeleri "hazır" gösteriyor; diğerleri
  "Yakında" kalıyor.

## 2. Kapalı testte gerçek reklam istenmiyor

- `Ads.CLOSED_TEST = true`. Bu bayrak açıkken **release/AAB de** Google'ın resmî test
  birimlerini kullanır. Para yazmaz, geçersiz trafik sayılmaz.
- Neden: AdMob hesabı geçersiz trafik yüzünden askıda. Test kullanıcısının tıklaması
  ikinci ihlal olur ve hesap kalıcı kapanır.
- Üretim yayınına geçerken `CLOSED_TEST` **false** yapılmalı ve yeni sürüm çıkmalı.

## 3. Gizlilik: kimlik artık rastgele

- `CrashLog.deviceId` Android ID'nin ilk 16 karakterini göndermiyor. Uygulama ilk
  açılışta kendine rastgele bir kimlik üretiyor, yalnız kendi verisinde saklıyor;
  uygulama silinince kimlik de gidiyor.
- Gizlilik politikası, site ana sayfası ve README aynı davranışı yazıyor
  (gönderim varsayılan açık; Ayarlar → Hata günlüğü'nden kapatılır).

## 4. Kanal anahtarı: hashCode → SHA-256

- Ölü kanal sayacı, radyo sayacı, kalite tercihi ve kumanda numarası artık adresin
  SHA-256 özetiyle saklanıyor. İki farklı adresin aynı anahtara düşmesi bitti.
- Eski kayıtlar ilk okumada yeni anahtara taşınıyor: favoriler, sıralar, numaralar
  ve sayaçlar kaybolmuyor.

## 5. Kullanıcıyı etkileyen küçük düzeltmeler

- Radyo veri sayacı: istasyon değiştirildiğinde önceki istasyonun baytları artık yeni
  istasyona yazılmıyor (ayrı `usageUrl`).
- Kayıt (`HlsRecorder`) iptalinde bekleme kesiliyor, iş parçacığı beklemede kalmıyor.
- Yeni denetim aracı: `tools/verify-aab.py` — AAB'de `REQUEST_INSTALL_PACKAGES`,
  FileProvider ve APK kurulum akışı varsa hata verir.

## 6. Değişmeyen kararlar

- Arka plan sesi, radyo, çoklu ekran, kayıt, uyku zamanlayıcısı, veri limiti: aynı.
- Canlı yayın gecikmesi bu sürümde **değiştirilmedi** (riskli, cihazda ölçüm gerekir).
- Tablet testi ayrı tur: `docs/hata-analiz-raporlari/DEGERLENDIRME-VE-IS-LISTESI-2026-12-11.md`.

## Doğrulama

- Kapasite: `python tools/verify-apk.py CanliTV.apk --prev releases/v10.40/CanliTV.apk --expect-version 10.41`
- AAB: `python tools/verify-aab.py CanliTV.aab`
- Telefon: kurulum + TV/radyo/açılış kontrolü (aşağıdaki satır bu turda dolduruldu).
