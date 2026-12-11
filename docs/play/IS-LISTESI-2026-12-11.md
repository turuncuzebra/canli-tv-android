# İş listesi — 11 Aralık 2026

Sürüm: **10.40 (149)** · Telefonda kurulu ve doğrulandı · Tablet 10.32'de bekliyor.

> Play Console kontrolü (11 Aralık): veri güvenliği beyanı **zaten tamam** (26 Kasım 2026),
> 12/12 beyan bitti. Üretime başvuru düğmesi 14 gün dolunca açılacak
> (12 test kullanıcısı 13 gündür kayıtlı).

---

## 1. Yayına çıkmadan ÖNCE (engel)

| # | İş | Kim | Durum |
|---|---|---|---|
| 1 | Play Console → **Veri güvenliği** formu | — | ✅ tamam (26 Kas) |
| 2 | Mağaza metninde abonelik geçmediğini doğrula | Sen | ⬜ |
| 3 | "Uygulama reklam içeriyor" = Evet, hedef kitle 13+ | Sen | ⬜ |
| 4 | **Tüm kanalları test et** (Ayarlar) → ölü kanallar listeden düşsün | Ben | ✅ 10.39 |
| 5 | 10.39'u tablete kur (tablet şarjda, bağlanınca) | Ben, senin onayınla | ⬜ |
| 6 | Kapalı test 14 gün dolunca "Üretime başvur" (12 tester 13 gündür kayıtlı) | Sen | ⏳ 1 gün |

## 2. Yayından hemen sonra

| # | İş | Not |
|---|---|---|
| 7 | AdMob askısının açılmasını bekle (~31 Aralık). O gün reklam gelirini kontrol et | Şu an NO_FILL |
| 8 | AdMob'a Play mağaza bağlantısını ekle ("sınırlı reklam" uyarısı kalksın) | Mağaza yayına girince |
| 9 | Gelen hata günlüklerini incele (artık otomatik geliyor) | Ben, düzenli |

## 3. Teknik borç (yayın engeli değil)

| # | İş | Not |
|---|---|---|
| 10 | **ATV** için sağlam kaynak bul. Şu an yedeğe düşüyor | En görünür eksik |
| 11 | TRT 3 ve TRT EBA kaynakta ölü; listede tutmanın anlamı yok | Yayıncı tarafı |
| 12 | Ölü kanal adresleri | ✅ 10.39: tarama 124 adresin 19'unu ölü buldu, gizlendi |
| 13 | Ayarlar ekranını 5 gruba topla (silmeden, sadece yer değiştir) | Senin onayınla |
| 14 | Canlı yayın "geri sarma" (deja vu) düzeltmesi: hedef gecikme 36 sn → 8 sn | Kod hazır değil |
| 15 | Radyo etiketleri: "MP3" yazan bazı istasyonlar AAC yayınlıyor | ✅ 10.39: codec'ler ölçülüp düzeltildi |
| 16 | Radyo veri sayacı uygulamanın tüm trafiğini sayıyor (TV dahil) | ✅ 10.39: yalnız radyo baytları |
| 17 | Kanal talebi ekranı: şu an e-posta ile çalışıyor; istenirse uygulama içi forma çevrilir | Yeni özellik |
| 20 | Kanallar gün içinde kendiliğinden test edilsin | ✅ 10.39: 6 saatte bir, Wi-Fi'de, sessiz |
| 23 | Tarama radyoyu da kapsasın | ✅ 10.40: TV + radyo; radyo 29/1, ayrı sayaç, onarım dahil |
| 21 | Yayın 10 dakika gelmezse "şu an yok" deyip duruyordu | ✅ 10.39: 30 sn'de bir denemeye devam |
| 22 | NTV Radyo .pls çalma listesi (kırılgan) | ✅ 10.39: doğrudan akış adresi |

## 4. Hukuki / telif

| # | İş | Not |
|---|---|---|
| 18 | Telif bildirimi sayfası yayında; gelen talebe 24-48 saatte cevap ver | Yükümlülük |
| 19 | Yayın hakları riski sürüyor: bir yayıncı şikâyet ederse uygulama kaldırılabilir | Risk kabulü senin |

---

## Bu oturumda tamamlananlar

- TV8 kaynağı düzeltildi (10.32)
- AdMob test cihazı koda sabitlendi (10.34)
- DMAX / TLC kaynakları düzeltildi (10.34)
- Ölü kanal arka plan onarımı eklendi (10.35)
- Hata günlüğü varsayılan AÇIK (10.35)
- Gizlilik politikası 2.1 + kullanım koşulları yayınlandı (site)
- Play'den kurulumda "Güncelleme denetle" gizlendi (10.37)
- **Radyo: 3 hata düzeltildi** (10.38) — eksik istasyonlar, sonsuz hata döngüsü, bildirim düğmeleri
- **10.39**: radyo etiketleri (Radyo 7, POWER, Kalp FM), NTV Radyo doğrudan akış,
  radyo veri sayacı yalnız radyo, 10 dk sonra vazgeçme kaldırıldı, otomatik kanal taraması
  (ChannelScan), elle tarama yedek adresleri de deniyor.
  Telefonda doğrulandı: tarama 124 kanal / 105 çalışıyor / 19 ölü (23 sn);
  radyo 1,5 MB/dk sayıyor, boşta sayaç artmıyor; NTV Radyo 1,8 sn'de hazır.
