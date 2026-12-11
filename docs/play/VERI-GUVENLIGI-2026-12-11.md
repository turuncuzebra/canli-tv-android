# Play "Veri güvenliği" formu — 11 Aralık 2026 (sürüm 10.35 / 144)

Bu dosya, Play Console'daki **Veri güvenliği** formuna **birebir** girilecek cevapları verir.
Cevaplar uygulamanın 10.35'teki gerçek davranışıyla eşleşir. Kod tarafı doğrulandı:

- `Prefs.autoLogSend` varsayılanı **true** (günlük gönderimi açık).
- `CrashLog.uploadIfDue` günde en fazla 1 kez, `POST /api/log` (Cloudflare) — 200 döndüğü test edildi.
- Gönderilen alanlar: sürüm kodu/adı, cihaz modeli + Android sürümü, olay satırları, çökme metni,
  `Android ID`'nin ilk 16 karakteri. Reklam kimliği gönderilmez.
- `ChannelReport`: kullanıcı "kanal çalışmıyor" derse kanal adı + adres + sebep gönderilir.
- Reklamlar: yalnız Google AdMob SDK; AD_ID yalnız Google tarafında işlenir.
- Abonelik / uygulama içi satın alma **yok**.
- Konum, kişi, mikrofon, kamera, fotoğraf/video izni **istenmez**.

## 1. Genel sorular

| Soru | Cevap |
|---|---|
| Uygulamanız kullanıcı verisi topluyor veya paylaşıyor mu? | **Evet** |
| Tüm kullanıcı verileri aktarım sırasında şifreleniyor mu? | **Evet** (HTTPS) |
| Kullanıcı verilerinin silinmesini talep edebiliyor mu? | **Evet** → `cengizkilic1980@gmail.com` |
| Veriler bağımsız olarak doğrulanmış bir güvenlik standardına göre işleniyor mu? | Hayır |
| Play Families politikasına uygun mu? | Hayır (13+ genel kitle) |

## 2. Toplanan veri türleri

| # | Kategori | Veri türü | Toplanıyor | Paylaşılıyor | İşleme amacı | İsteğe bağlı mı |
|---|---|---|---|---|---|---|
| 1 | Uygulama bilgisi ve performans | **Çökme günlükleri** | Evet | Hayır | Uygulama işlevi, hata ayıklama | **Hayır** (varsayılan açık, kapatılabilir) |
| 2 | Uygulama bilgisi ve performans | **Tanılama** (olay günlüğü) | Evet | Hayır | Uygulama işlevi, hata ayıklama | Hayır (varsayılan açık) |
| 3 | Cihaz veya diğer kimlikler | **Cihaz veya diğer kimlikler** | Evet | Hayır | Uygulama işlevi, hata ayıklama | Hayır (varsayılan açık) |
| 4 | Cihaz veya diğer kimlikler | **Reklam kimliği (AD_ID)** | Evet | **Evet (Google AdMob)** | Reklam veya pazarlama | Evet (AB/AEA'da rıza ekranı) |

**Toplanmayanlar (formda boş bırakılacak):** konum, ad, e-posta, telefon, adres, kişiler, takvim,
fotoğraf/video, ses, dosyalar, mesajlar, sağlık, finans, tarama geçmişi, uygulama içi arama
geçmişi, uygulama etkileşimleri (izleme geçmişi cihazda kalır).

Not: "Uygulama etkinlikleri → Uygulama etkileşimleri" **Hayır**. Favoriler, son izlenenler ve veri
sayaçları yalnız cihazda tutulur, sunucuya gitmez.

## 3. Reklam beyanı

| Soru | Cevap |
|---|---|
| Uygulama reklam içeriyor mu? | **Evet** |
| Reklam ağı | Google AdMob (`ca-app-pub-7629051535337276`) |
| Çocuklara yönelik mi? | Hayır; hedef kitle 13+ |
| Aile politikası | Hayır |

## 4. Gizlilik politikası

- URL: `https://umay-multi-tv-gq3zer.freebuff.site/gizlilik-politikasi`
- Sürüm 2.1 · 11 Aralık 2026. Hata günlüğünün **varsayılan açık** olduğu, kapatılabildiği,
  90 gün saklama ve silme hakkı yazılı.
- Abonelik bölümü kaldırıldı (uygulamada abonelik yok).
- **Site yeniden yayınlanmadan canlı sayfa eski metni gösterir.** Yükleme yapılmadan Play'e
  başvurulmamalı.

## 5. Yayın öncesi kalan işler

1. Siteyi yeniden yayınla (gizlilik + kullanım koşulları güncel metin).
2. Play Console → Veri güvenliği: yukarıdaki tabloyu gir.
3. Mağaza metninde abonelik geçmesin (`docs/play/magaza-kaydi.md` güncellendi).
4. `REQUEST_INSTALL_PACKAGES` izni: uygulama kendi APK'sını kurabiliyor (Ayarlar → Güncelleme
   denetle). Play politikası kendi kendini güncellemeye izin verir; ancak Play'den kurulan
   sürümde bu düğmenin gizlenmesi inceleme riskini düşürür.
