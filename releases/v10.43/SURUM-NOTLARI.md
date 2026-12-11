# UMAY Multi TV — 10.43 (152)

Tarih: 11 Aralık 2026

Radyo ekranı ana ekranla aynı ölçülere getirildi; gezinme ve düğme karışıklığı giderildi.

## 1. Radyo ekranında gezinme

- Üst çubuğa **"‹ Geri"** eklendi. Geri'ye basınca radyo **çalmaya devam eder**;
  ana ekranda "🎧 … çalıyor / Kapat" şeridi görünür.
- **"⏹ Durdur"** ayrı düğme. Yalnız radyo çalarken görünür, basınca yayın durur.
- Uygulamayı tamamen kapatan **⏻ düğmesi kaldırıldı** (yanlışlıkla basılıp uygulama
  kapanıyordu). Çıkış için Ayarlar kullanılır.
- "Durdur" görünüp kaybolurken "Geri" yerinden oynamıyor (sıra sabit: Durdur, Geri).

## 2. Üst çubuk ve boşluk

- Radyo üst çubuğu ana ekranın marka kartıyla aynı: 56dp kart, 38dp logo, 18sp başlık.
- Alt başlık tek satır: "30 istasyon". "Kilit ekranında da çalar" yazısı ilk açılış
  bilgi penceresine taşındı; üstteki bir parmak boşluk kalktı.

## 3. Düğme ve satır ölçüleri

- Düğmeler 44dp yükseklik, 13sp yazı (tek ikon 28sp) — ana ekranla aynı.
- Kategori çipleri ana ekrandaki sekmeler gibi: ikon + kısa yazı, 44dp kutu.
- Satır oynat dairesi 34dp → 44dp; kanal adı 15sp, alt bilgi 12sp.
- Radyo üstündeki 🎁 "15 dk" kısayolu kaldırıldı: alttaki turuncu şerit aynı işi yapıyor.

## 4. Boş liste mesajı

- Boş kategori, boş favori, boş gizlenenler ve boş arama için ayrı mesaj yazılıyor.
  Eskiden hepsinde "Aramanı temizle / ülke değiştir" yazıyordu.

## 5. İpucu

- Alttaki iki satırlık ipucu kaldırıldı. Yerine ilk açılışta bir kez bilgi penceresi
  gösterilir (uzun bas → gizle/favori, gizlenenler sekmesi, arka planda çalma).

## Doğrulama (telefon 2506BPN68G, Android 15)

- Kurulum 10.43; radyo listesi açıldı, üst kart ve düğmeler göründü.
- TRT FM çalındı → geri tuşu → liste; "Durdur" göründü, "Geri" yerinde kaldı.
- "‹ Geri" → ana ekran; "🎧 TRT FM çalıyor" şeridi göründü (radyo devam etti).
- "⏹ Durdur" → yayın durdu, ana ekrandaki şerit kayboldu.
- Kapasite: sınıf -1 (bilinçli: kaldırılan iki düğmenin dinleyicileri), dosya +0.
- AAB: `REQUEST_INSTALL_PACKAGES` yok, FileProvider yok.

## Notlar

- Play'e bu sürüm **henüz yüklenmedi**; üretim erişimi onayı bekleniyor.
- Reklamlar: AdMob askısı sürdüğü için gerçek birimler boş dönüyor; banner alanı
  bu yüzden boş kalabilir.
