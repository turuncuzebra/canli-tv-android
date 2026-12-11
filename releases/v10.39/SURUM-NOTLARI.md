# UMAY Multi TV — 10.39 (148)

Tarih: 11 Aralık 2026

## Radyo

- **Etiketler gerçek codec'e göre düzeltildi.** Radyo 7 (MP3 → AAC+),
  POWERTÜRK SLOW ve Kalp FM (AAC+ → AAC). Etiketler artık yayının kendi
  `Content-Type` başlığıyla uyumlu.
- **NTV Radyo** `.pls` çalma listesi yerine doğrudan akış adresini kullanıyor
  (`http://46.20.3.207/;`). Ölçüm: HTTP 200, `audio/aacp`, 131 kbps.
- **Veri sayacı yalnız radyoyu sayıyor.** Eskiden `TrafficStats` uygulamanın tüm
  trafiğini (TV, reklam) radyoya yazıyordu. Artık radyo oynatıcısına bağlı
  `CountingDataSource` yalnız kendi okuduğu baytları ekliyor.
- **Yayın yoksa vazgeçmiyor.** 80 denemeden (~10 dk) sonra "şu an yok" deyip
  duruyordu; artık 30 saniyede bir sessizce denemeye devam ediyor ve yayın geri
  gelince kendiliğinden çalıyor.

## Kanallar

- **Otomatik kanal taraması** (`ChannelScan`): uygulama açılışta, 6 saatte en
  fazla bir kez, yalnız Wi-Fi'de tüm kanalları test eder.
  - Açılan kanalın hata sayacı sıfırlanır.
  - Açılmayana 1 hata yazılır; ikinci taramada da açılmazsa gizlenir.
  - Ana adres açılmazsa yedek adresler de denenir (oyuncunun kullandığı yedek).
  - Sonuç hata günlüğüne `scan` olayı olarak yazılır.
- Ayarlar → "Tüm kanalları test et" aynı motoru kullanır; elle testte 3 hata
  yazılır, kanal hemen gizlenir.

## Doğrulama (telefon 2506BPN68G)

- Tarama: 124 kanal, 105 çalışıyor, 19 açılmadı (23 sn).
- TRT Radyo 1: hazır ~1,2 sn, ekolayzır 5 bant, ön plan servisi açık.
- NTV Radyo (yeni adres): hazır ~1,8 sn.
- Veri sayacı: radyo ~1,5 MB/dk yazıyor; ekran boşta beklerken sayaç artmıyor.
- Kapasite denetimi: sınıf +3, dosya +0, imza `f3996c67…b8d5` — temiz.

## Notlar

- Tablet bu sürümde test edilmedi (şarjda, sonra kurulacak).
- AdMob hesabı 31 Aralık 2026'ya kadar askıda; reklamlar `NO_FILL` dönüyor.
