# UMAY Multi TV — 10.42 (151)

Tarih: 11 Aralık 2026

Üretim (Play) yayını için hazırlanan sürüm. Yeni özellik yok; 10.41'in
üretim ayarlarıyla derlenmiş hâli.

## 1. Üretimde gerçek reklam birimleri

- `Ads.CLOSED_TEST = false`. Kapalı testte kullanılan Google test birimleri kapandı;
  üretim yayınında gerçek AdMob birimleri kullanılır.
- AdMob hesabı hâlâ askıda olduğu için reklamlar şu an **dolmaz** (boş kalır).
  Askı kalkınca aynı sürüm reklam göstermeye başlar; kod değişmez.
- Test kullanıcısı kendi reklamına tıklamaz: geçersiz trafik hesabı kalıcı kapatır.

## 2. Kalan içerik 10.41 ile aynı

- Ülke listeleri temiz (marka/çocuk kanalı, çıplak IP, harici logo yok).
- Gizlilik: günlük kimliği cihazın kendi ürettiği rastgele değer.
- Kanal anahtarı SHA-256; eski kayıtlar taşınıyor.
- Radyo sayaç atfı ve kayıt iptali düzeltmeleri.

## Doğrulama

- `python tools/verify-apk.py releases/v10.42/CanliTV.apk --prev releases/v10.41/CanliTV.apk --expect-version 10.42`
- `python tools/verify-aab.py releases/v10.42/CanliTV.aab`
- Play: üretim erişimi onayı bekleniyor. Onay gelince AAB üretim kanalına yüklenir.
