# UMAY Multi TV 10.79 (191) — yeni görünüm

Tarih: 27 Aralık 2026 · Kaynak: 10.78 (187) üzerine görsel yenileme

## Ne değişti
- Yeni koyu palet: arka plan #0B0F19, kart #151C2C + 1dp ince kenar #243047, turuncu vurgu #FF7A18 → #FF4D00 geçişi.
- Emoji yerine Material Symbols Rounded (Apache-2.0) vektör ikonlar: 65 ikon `res/drawable/ic_*.xml`.
- Yeni `UmayIcons` yardımcısı: ikon boyama, satır içi (ImageSpan) ikon+yazı, eski emoji→ikon eşlemesi.
- Ana ekran: vektör üst bar düğmeleri (çoklu ekran, radyo, ülke, kayıt, ayarlar, ödüllü reklam), marka kartı çerçeveli, başlık beyaz + turuncu hale.
- Sekmeler ve Düzenle düğmesi vektör ikonlu; seçili sekme turuncu geçişli.
- Arama kutusu: içeride arama ikonu, çerçeveli kutu; Git düğmesi turuncu geçişli.
- Kanal satırı: çerçeveli kart, turuncu numara kutusu, yuvarlak oynat düğmesi, favori kalbi, düzenleme modunda onay kutusu + ok düğmeleri.
- Ayarlar: satır ikonları vektör (turuncu, koyu kutu içinde), kartlar çerçeveli; özet kartında TV/Radyo yazısı.
- Radyo listesi ve radyo çalar: vektör ikonlu sekmeler, satırlar ve düğmeler; oynat/duraklat/önceki/sonraki ikonları.
- TV oynatıcı: üst bar ve alt bar düğmeleri vektör ikonlu (kalite düğmesi artık ikonunu kaybetmiyor), PiP düğmeleri ikonlu.
- Çoklu ekran, ülke, kayıtlar, hakkında, durum ekranları: yeni palet ve vektör ikonlar.
- Veri şeridi: emoji yerine "TV … Radyo … = …" yazısı.
- Sürüm: 10.79 (191). İmza: üretim anahtarı (f3996c67…), 10.78 / 11.00 ile aynı.

## Doğrulama
- `tools/verify-apk.py CanliTV.apk --prev releases/v10.78/CanliTV.apk --expect-version 10.79` → TEMİZ (488 dosya, 7370 sınıf, 4.472.127 bayt).
- Telefon (Z5R87DU8V4LBSOVG, Android 16): `adb install -r -d` → Success; 11.00 (190) üzerine 10.79 (191) kuruldu, veriler korundu.
- Telefonda gezilen ekranlar: Ana ekran, Radyo listesi, Radyo çalar (TRT FM çalıyor), Çoklu ekran (3 kanal), Ülke, Kayıtlar, Ayarlar, TV oynatıcı (ATV 720p), Düzenleme modu, kanal menüsü. Crash yok.

## Yapılmayanlar
- GitHub push/commit, Play AAB ve site güncellemesi bu oturumda yapılmadı.
