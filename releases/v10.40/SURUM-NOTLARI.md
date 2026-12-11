# UMAY Multi TV — 10.40 (149)

Tarih: 11 Aralık 2026

## Kanallar + radyo birlikte test edilir

- "Tüm kanalları test et" (Ayarlar) artık **TV kanallarını ve radyo istasyonlarını
  birlikte** dener. Sonuç iki ayrı sayı olarak yazılır:
  `TV: 103 çalışıyor, 21 ölü · Radyo: 29 çalışıyor, 1 ölü`.
- Otomatik tarama (açılışta, 6 saatte bir, Wi-Fi'de) da ikisini birlikte tarar.
- Radyo istasyonu için yeni hata sayacı: `Prefs.radioFails` (24 saat geçerli).
  2 hatadan sonra istasyon listede gizlenir; radyo "Gizlenenler" sekmesinde
  görünür ve menüden "Listeye geri ekle" ile döner.
- Radyo yedek adresi (`assets/backup_radio.json`) varsa o da denenir; yedeği
  çalışan istasyon ölü sayılmaz.
- "Ölü kanalları onar" artık radyoyu da kapsar: yayını dönen istasyon
  kendiliğinden geri gelir.
- **Eşik yumuşatıldı:** elle test de 1 hata yazar (eskiden 3). Böylece o anki ağ
  kesintisi yüzünden çalışan bir yayın hemen gizlenmiyor. İki taramada da
  açılmayan yayın gizlenir (TV ve radyo aynı kural).

## Doğrulama (telefon 2506BPN68G)

- Elle tarama: TV 124 adres → 103 çalışıyor / 21 ölü; radyo 30 adres →
  29 çalışıyor / 1 ölü (36 saniye).
- Kapasite denetimi: sınıf +1, dosya +0, imza `f3996c67…b8d5` — temiz.
- AAB: `releases/v10.40/app-release.aab` (7.495.115 bayt).

## Play Console durumu (11 Aralık 2026)

- **Veri güvenliği beyanı tamamlanmış** (26 Kasım 2026). İçerik: kilitlenme
  günlükleri (toplanır, şifreli), cihaz kimliği (toplanır + paylaşılır, reklam
  ve analiz), hesap oluşturma yok, veri silme bağlantısı gizlilik sayfası.
- Uygulama içeriğinde bekleyen beyan yok (12/12 tamam).
- Üretime başvuru düğmesi şu an pasif: 12 test kullanıcısı 13 gündür kayıtlı;
  14 gün dolunca açılır.
