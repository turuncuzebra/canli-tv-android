# UMAY Multi TV — 10.44 (153)

Tarih: 11 Aralık 2026

Radyo ve ana ekran düzeni: kayan yazı, ülke seçimi, tek ekrana sığan radyo oynatıcı.

## 1. Ana ekran: kayan yazı + radyo düğmesi

- Marka kartındaki başlık artık **kayan yazı**. Radyo çalarken aynı satırda
  "🎧 TRT FM çalıyor · UMAY CANLI MULTI TV VE RADYO" yazar.
- Kartın sağında **⏹** düğmesi çıkar: radyoyu durdurur, yazı marka adına döner.
- Ayrı "radyo çalıyor / Kapat" şeridi kaldırıldı: yer kaplamıyor, düğme doğru yerde.
- Yazıya dokunmak radyo listesini açar (radyo çalarken).

## 2. Radyo listesi

- Üst karta **ülke bayrağı** düğmesi eklendi (ana ekrandaki gibi). Ülke değişince
  o ülkenin radyo listesi gelir.
- Sıra: logo · başlık · ülke · ⏹ Durdur · ‹ Geri.

## 3. Radyo oynatıcı tek ekrana sığdı

- Halka kutusu 214dp → 150dp, istasyon adı 19sp → 17sp.
- Ekolayzır görseli 96dp → 64dp, fader alanı 150dp → 104dp.
- "Tekrar dene / Sonraki kanal" satırı kaldırıldı: tekrar denemek için durum yazısına
  dokunulur, sonraki kanal alttaki ⏭ düğmesinde.
- "Çık" düğmesi kaldırıldı (uygulamayı kapatan düğme radyoda da yok).
- Sonuç: üst düğmeler, halka, ekolayzır, hazır ayarlar ve alt oynat düğmeleri
  kaydırmadan tek ekranda görünüyor.

## Doğrulama (telefon 2506BPN68G, Android 15)

- 10.44 kuruldu; radyo listesinde bayrak düğmesi göründü.
- TRT FM açıldı: oynatıcı ekranı kaydırmadan sığdı.
- Geri → liste → ‹ Geri → ana ekran: marka kartında kayan yazı ve ⏹ düğmesi göründü.
- ⏹ → radyo durdu, yazı marka adına döndü.

## Notlar

- Bu sürüm **yalnız telefonda** ve yerel git deposunda. GitHub'a ve Play'e
  onay verilmeden yüklenmedi.
- Reklam alanı: AdMob askıda olduğu için iki başarısız denemeden sonra alan gizleniyor
  (v10.04 kararı). Reklam gelince kendiliğinden geri açılır.
