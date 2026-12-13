# TURUNCU ZEBRA — Ekran Tasarımı Analizi (referans: `1`, `2`, `3`)

Kaynak görseller: `CANLI-TV-APP/1`, `CANLI-TV-APP/2`, `CANLI-TV-APP/3` (her biri 1536×1024 PNG,
içinde 2×3 düzeninde **6 ekran** var → toplam **18 kare**). Görseller ChatGPT ile üretilmiş
konsept/tasarım önizlemeleridir; ölçü ve metinler gözle okunmuştur, piksel-hassas spec değildir.

---

## 0. Tek cümlelik özet

Siyah zemin + tek bir turuncu vurgu rengi (#FF6E01) üzerine kurulu, **cam (glassmorphism)
paneller**, ince neon çizgiler, HUD köşe parantezleri ve **3B neon zebra** görselleriyle
"teknoloji stüdyosu" hissi veren, tek sayfa + modal detaylı bir portföy/ürün sitesi.
Ürünler (4 uygulama) merkezde, navigasyon ya altta yüzen hap çubuk (hero) ya da üstte klasik bar (iç sayfalar).

---

## 1. Renk paleti (görsellerden örneklendi)

| Rol | Renk | Kullanım |
|---|---|---|
| Zemin | `#000000` – `#050505` | Tüm sayfa, panellerin arkası |
| Panel cam | `rgba(12,12,12,.55)` + `backdrop-blur` | Kartlar, navigasyon, modallar |
| Panel kenar | `rgba(255,110,1,.22–.45)` 1px | Cam panellerin çerçevesi |
| Ana vurgu | `#FF6E01` (hue 26°, sat 100, val 100) | Butonlar, aktif nav, yüzdeler, ikonlar |
| Vurgu açık | `#FF8E01` | Gradient üst ucu, parlamalar |
| Vurgu koyu | `#D45802` | Gradient alt ucu, gölgeler |
| Derin turuncu | `#903402` | Zebra çizgilerinin gölge tonu, glow çekirdeği |
| Metin 1 | `#F2F2F2` | Başlıklar |
| Metin 2 | `#A6A6A6` | Paragraflar, alt başlık |
| Metin 3 | `#6E6E6E` | Ticker, mikro etiketler |
| Soğuk karşıtlık | `#0E1A22` / `#16303B` | Gece şehir haritası, panel içi koyu mavi-siyah |

Gradient kuralı: **turuncu → koyu turuncu** dikey (`#FF8E01 → #D45802`); parlaklık için
`box-shadow: 0 0 24px rgba(255,110,1,.45)`.

---

## 2. Tipografi

- Aile: geometrik/neo-grotesk sans (Inter / Space Grotesk / Manrope sınıfı). Türkçe karakter tam.
- Marka: `TURUNCU ZEBRA` — büyük harf, **kalın (700–800)**, sıkı harf aralığı; iki satırda
  birinci kelime beyaz-gri, ikinci kelime turuncu gradient.
- Başlıklar: 44–64 px, 700; ikinci satır vurgulu (ör. "Her Yerde, **Her Zaman**",
  "Etkileşimle **Yaşayan Site**").
- Gövde: 15–17 px, 400, satır yüksekliği 1.6, `#A6A6A6`.
- Mikro etiket / ticker: 11–12 px, **geniş harf aralığı (.18em)**, büyük harf, gri.
- Sayısal veri (yüzdeler) aynı ailede tabular figür hissi verecek şekilde.

---

## 3. Ortak iskelet / ızgara

- 16:9 masaüstü tuval; içerik genişliği ~1240–1280 px, yan boşluk 48–64 px.
- Dikey ritim: 12 px taban, kart içi padding 20–24 px, bloklar arası 40–64 px.
- Yuvarlaklık: kartlar 16–20 px, butonlar ve navigasyon **999 px (hap)**, ikon kutuları 10–12 px.
- **HUD detayları**: köşe parantezleri, 1 px turuncu ayraç çizgileri, çizgi uçlarında parlayan
  nokta, hero'nun altında ince "ilerleme" çubuğu.
- Sağda sabit **dikey sosyal ray** (56 px genişlik, cam panel): LinkedIn, GitHub, Instagram
  (turuncu çerçeveli/aktif), TikTok, Facebook.
- Hero sağ üstte iki ikon: **ses** (aç/kapa) ve **işaret/çapa** ikonu.
- Görsel dili: sahne fotoğrafı/3B render + üstünde koyu radyal vinyet + alttan yukarı koyu
  gradyan (metin okunabilirliği için), önünde turuncu çizgi/parçacık efektleri.

---

## 4. GÖRSEL 1 — 6 kare (keşif akışı)

### 1.1 Ana ekran (hero)
- Tam ekran zebra-savan görseli (gün batımı, turuncu çizgili zebra), sol yarı görsel, sağ yarı koyu.
- Üst sol: 3 çizgili zebra **logo markası** (yuvarlak kare içinde) + `TURUNCU ZEBRA` wordmark.
- Sağ blok: `TURUNCU` (beyaz-gri) / `ZEBRA` (turuncu, iri) + `Yapay Zeka ve Teknoloji Mühendisliği`.
- Alt: **yüzen hap navigasyon** (cam): Uygulamalar (aktif — turuncu dolgu, yuvarlak hap),
  Projeler, Hizmetler, Hakkımızda, İletişim; her maddede ince çizgi ikon.
- En alt: ticker `YAPAY ZEKA • YAZILIM • OTOMASYON • DİJİTAL ÜRÜNLER`, iki yanda ince turuncu çizgi.
- Duygu: sinematik, sakin, "premium teknoloji" — metin görselin karanlık bölgesine oturuyor.

### 1.2 Hero — etkileşim durumu
- Aynı sahne, daha parlak/doygun; zebra ayaklarının altında **eş merkezli turuncu halkalar**
  (fare konumuna tepki veren dalga), büyük **imleç oku**, sağda dikey **hologram glif kolonları**
  (0/1 veri yağmuru).
- Sağda cam etiket: `LIVE INTERACTION` (turuncu kenarlı hap).
- Anlam: hero statik değil; fare hareketiyle halka/parçacık tepkisi olan bir sahne.

### 1.3 Uygulamalar (merkez düğüm)
- Dört uygulama kartı merkezdeki **parlayan düğüme** bağlanıyor:
  sol üst `Umay Multi TV`, sağ üst `Umay PDF Reader`, sol alt `Crew Intel`, sağ alt `Zebra AI`.
- Kartlar: cam panel, turuncu ikon kutusu, beyaz kalın başlık, kavisli turuncu bağlantı çizgileri.
- Aktif nav maddesi: Uygulamalar (dolgulu hap yerine **turuncu kenarlı** hap — sayfa içi durum).
- Arka plan: koyu, merkezde ışık huzmesi; zebra silueti sağda çok koyu.

### 1.4 Platform dağılımı
- Sol: 4 uygulama çipi (ikon + ad), alt alta.
- Sağ: platform çipleri + **tamamlama yüzdesi ve mini sparkline**:
  Android %84, MacOS %85, iOS `Yakında` (gri/pasif), Android %90, MacOS %72.
- Uygulamalardan platformlara turuncu kavisli bağlantı çizgileri (ağaç/akış şeması).
- Arka plan: dikey ikili sayı yağmuru.

### 1.5 Uygulama detay modalı
- Koyu modal, sağ üstte `×`. Başlık: ikon + `Umay Multi TV — Android`.
- Sağ üstte iki çıkış çipi: `Google Play`, `Github`.
- Sol: büyük önizleme (zebra savan ekran görüntüsü) + turuncu **oynat** butonu.
- Sağ: küçük ekran görüntüsü ızgarası (6–8 kare), `Özellikler` / `Sürüm Notları` sekmeleri,
  açıklama: *"Umay Multi TV, gelişmiş IPTV ve medya deneyimi sunan modern bir uygulamadır."*
- Alt: 5 turuncu yıldız + `4.8 (12.5K değerlendirme)`, sağda kalp `12.5K` ve paylaş ikonu.

### 1.6 Cihazlar / mobil vitrin
- Sol: logo + `TURUNCU ZEBRA`, tagline, `Teknolojiyi keşfet, geleceği inşa et.`
- Sağ: iki telefon mockup'ı; öndeki uygulama hero'su, arkadaki menü ekranı
  (Uygulamalar, Projeler, Hizmetler, Hakkımızda + Android/MacOS indirme kartları).
- Öndeki telefonun altında **mini hap tab bar** (5 ikon) — aynı navigasyon mobilde de var.

---

## 5. GÖRSEL 2 — 6 kare (iç sayfalar)

### 2.1 Projelerimiz
- Üst bar navigasyonu (logo sol, menü orta, ses + işaret sağ) — hero'daki alt hap yerine **üst bar**.
- Sol: `Projelerimiz` + *"Yapay zeka ve teknolojiyle geleceği şekillendiriyoruz."* +
  `Tüm Projeleri Gör →` (turuncu dolgulu buton).
- Sağ: cam istatistik kartı — Tamamlanan **12+**, Devam Eden **8**, Planlanan **5**
  (her satırda turuncu ikon kutusu).
- Alt: 4 proje kartı — Umay Multi TV **%95**, Umay PDF Reader **%90**, Crew Intel **%72**,
  Zebra AI **%5**; her kartta turuncu ilerleme yüzdesi + sağda yuvarlak ok.
- Sağ yarıda büyük **neon 3B zebra** (koyu zeminde turuncu çizgiler).

### 2.2 Hizmetlerimiz
- Sol: başlık + *"Teknolojinin gücünü projelerimize taşıyoruz."* + `Teklif Al →`.
- Sağ: **5 altıgen (petek)** karo: Web Tasarımı (küre), Otomasyon (dişli), Otonom Sistemler (robot),
  Özel Programlar ve Yazılımlar (`</>`), Sosyal Medya ve Dijital Çözümler (paylaş).
  Altıgenler cam + turuncu kenar, ikonlar turuncu; hover'da parlama.
- Sağ kenarda neon zebra tüy dokusu.

### 2.3 Proje detay modalı (geniş)
- Solda dikey **ikon rayı** (oynat, görsel, dişli, yıldız) — turuncu aktif madde.
- Ortada laptop mockup + üstünde oynat butonu; sağda `Umay Multi TV`,
  *"Türkiye'nin en kapsamlı TV ve Radyo uygulaması. 300+ TV kanalı ve 49 radyo istasyonu ile
  her yerde, her zaman."*
- Platform çipleri: Android / iOS / Masaüstü; `%95 Tamamlandı` + turuncu ilerleme çubuğu.
- Butonlar: `Google Play` (dolgulu turuncu) ve `GitHub` (kenarlıklı).
- Alt: `4.9 (12.5K değerlendirme)`, yıldızlar, sağda küçük görsel karuseli (`‹ ›` okları).

### 2.4 Hizmet detayı — Web Tasarımı
- Sol: `Web Tasarımı`, *"Markanızı dijital dünyada benzersiz kılın."*
- Turuncu tikli liste: Modern ve Özgün Tasarım · Mobil Uyumlu Yapı · SEO Dostu Alt Yapı · Hızlı Teslimat.
- `Teklif Al →`. Sağda iki laptop mockup'ı (site önizlemeleri) + küçük thumbnail şeridi.

### 2.5 Hakkımızda
- Sol: sırtında zebra logosu olan kapüşonlu figür, yol/gün batımı sahnesi, turuncu glow.
- Metin: *"Teknolojiye tutku, geleceğe vizyon..."* + stüdyo tanıtımı; `CV İndir ↓`.
- Alt şerit: 3 küçük fotoğraf (eğitim/atölye kareleri).
- Orta kart: **AI & Teknoloji Radar** — radar/donut grafik, etiketler: Python, PyTorch, LLM,
  Otomasyon, Web; turuncu noktalı legend.
- Sağ kart: **GitHub Aktivitesi** — turuncu sütun grafik + `+247 Commit`.
- Alt kart: **Gelişim Zaman Çizelgesi** — 2025 Eğitim → 2026 Projeler → 2027 Turuncu Zebra.

### 2.6 İletişim
- Zemin: gece şehir kuş bakışı harita; turuncu **konum pini** + cam etiket
  `İstanbul Rumeli Üniversitesi`.
- Sol: `İletişim`, *"Bizimle her zaman iletişime geçin."*, `Mesaj Gönder →`.
- Üç çip: Mesaj Gönder (E-posta) · WhatsApp Chat (Anında Destek) · Konumumuz (3D Harita).
- Sol altta yeşil WhatsApp balonu: *"Merhaba! Size nasıl yardımcı olabilirim?"*
- Sağda dikey sosyal ray tekrar. Altta **marquee footer**: Uygulamalar ▸ Umay Multi TV ▸
  Umay PDF Reader ▸ Crew Intel ▸ Zebra AI ▸ Turuncu Zebra, sağda `© 2026 Turuncu Zebra`.

---

## 6. GÖRSEL 3 — 6 kare (deneyim / etkileşim)

### 3.1 Açılış (splash / yükleniyor)
- Ortada zebra + dev **turuncu güneş/eklip** diski; üstte ince satır `Yapay Zeka ve Teknoloji Mühendisliği`.
- `Turuncu Zebra` / `Dijital Dünyaya Hoşgeldiniz...` ortalanmış.
- Halka şeklinde ilerleme: içinde `%100`, altında `Hazırız...`; en altta ince turuncu ilerleme çubuğu.
- İşlev: yükleme ekranı (parçacık sahnesi hazır olana kadar), sonra hero'ya geçiş.

### 3.2 "Her Yerde, Her Zaman"
- Sol: `Her Yerde,` (beyaz) / `Her Zaman` (turuncu), *"Turuncu Zebra deneyimini tüm cihazlarda yaşayın."*
- Üç mağaza çipi: Google Play İndir · App Store iOS · GitHub; turuncu `Mobil Deneyimi Keşfet →`.
- Sağ: üç telefon perspektifli katman — (a) uygulama hero, (b) menü listesi, (c) harita/iletişim.
  Aralarında turuncu ışık çizgileri; cihazlar havada duruyor.

### 3.3 "Etkileşimle Yaşayan Site"
- Sol: `Etkileşimle` + turuncu `Yaşayan Site`, *"Fare hareketlerinize duyarlı özel efektler,
  gerçek zamanlı kod dalgalanmaları ve dinamik arka planlar."*, `Deneyimi Keşfet →`.
- Sağ: etkileşim paneli — eş merkezli turuncu halkalar + büyük imleç, cam kart
  `Anlık Etkileşim Aktif...` + mini ekolayzer çubukları, perspektif zemin ızgarası.
- Bu kare sitenin "imza" efekti: **imleç takipli halka + veri dalgası**.

### 3.4 "Kontrol Sende" (ayar paneli)
- Sol: `Kontrol Sende`, *"Ses, animasyon ve görüntü ayarlarını dilediğin gibi yönet."*
- Cam kart içinde 4 anahtar satırı: **Ses Efektleri** (hoparlör), **Arka Plan Müziği** (nota),
  **Hareket Efektleri** (göz), **Karanlık Mod** (ay) — her biri turuncu switch.
- Sağ üstte cam panel: `Performans Modu` / *"Düşük donanımda daha akıcı deneyim."* + `Otomatik ⌄`.
- Sağ: neon zebra başı, turuncu **ekolayzer** dalgası ve yuvarlak hoparlör butonu.
- İşlev: ziyaretçiye gerçek ayarlar (ses, hareket azaltma, performans) — erişilebilirlik kancası.

### 3.5 "İletişime Geçin" + AI asistan
- Sol: başlık, açıklama, `Mesaj Gönder →`, üç çip (WhatsApp Chat, E-Posta, Konum / Harita).
- Sağ: **sohbet kartı** — `Turuncu Zebra AI Asistanı`, avatar, *"Merhaba! 👋 Size nasıl
  yardımcı olabilirim?"*, hızlı yanıt çipleri `Teklif Al` / `Uygulamalar` / `Destek`,
  altta `Mesaj yazın...` + turuncu gönder butonu.
- Zemin: gece şehir haritası + pin (`İstanbul Rumeli Üniversitesi`).

### 3.6 Kapanış (outro)
- Dev neon zebra, ayaklarında kor/parçacık; sağda `TURUNCU ZEBRA` (beyaz + turuncu gradient),
  tagline, ince ayraç, `turuncuzebra.com` (turuncu).
- En altta geniş harf aralıklı mikro yazı: `DİJİTAL DÜNYANIN YENİ ÇİZGİSİ`.
- İşlev: sayfa sonu imzası; sosyal ray yok, sade.

---

## 7. Hareket / etkileşim envanteri (görsellerden çıkan)

1. İmleç takipli eş merkezli halkalar + parçacık tepkisi (hero ve "Yaşayan Site").
2. Hero'da yavaş paralaks / Ken Burns; zebra çizgilerinde nabız gibi parlaklık.
3. Bağlantı çizgilerinin çizilmesi (Uygulamalar → platformlar ağacı).
4. Yüzde sayacı (0 → 95) ve ilerleme çubuklarının dolması; sparkline animasyonu.
5. Hap navigasyonda aktif maddenin kayan turuncu dolgusu (layoutId hissi).
6. Ticker/marquee (üst şerit ve footer).
7. Kart hover: 4–6 px yukarı kalkma + turuncu kenar parlaması + arkada radial glow.
8. Alltıgen (petek) karolarında hover'da dolgu/parlama.
9. Modal açılış: karartma + ölçek 0.96→1 + blur.
10. Yükleme ekranı: %0→%100 halka, sonra sahne içeri fade.
11. Ayar anahtarları gerçek: ses (ambient), hareket azaltma, performans modu, tema.
12. Veri yağmuru (0/1 kolonları) — düşük opaklıkta, hero'da ve platform bölümünde.

---

## 8. Bilgi mimarisi (tek sayfa + modal)

```
Hero (ana ekran)            → marka + 4 ürün + 5 hizmet girişi
├─ Uygulamalar              → 4 ürün, merkez düğüm haritası → ürün modalı
├─ Projeler                 → ilerleme %'leri + istatistikler → proje modalı
├─ Hizmetler                → 5 altıgen → hizmet detayı (Web Tasarımı örneği)
├─ Hakkımızda               → anlatı + radar + GitHub + zaman çizelgesi + CV
├─ İletişim                 → harita + 3 kanal + AI asistan sohbeti
└─ Footer                   → marquee + telif
Ekranlar: açılış/yükleme · "Her Yerde Her Zaman" (mobil vitrin) · ayar paneli · kapanış
```

---

## 9. Tutarsızlıklar / uygularken düzeltilmesi gerekenler

1. **Platform yüzdeleri çelişkili**: Android iki kez (%84 ve %90), MacOS iki kez (%85 ve %72);
   iOS yalnız "Yakında". Tek bir gerçek veri tablosundan üretilmeli.
2. **Puan çelişkisi**: aynı uygulama bir yerde `4.8 (12.5K)`, başka yerde `4.9 (12.5K)`.
3. **Navigasyon konumu iki farklı**: hero'da alt hap, iç sayfalarda üst bar. İkisi aynı anda
   kullanılacaksa kural net olmalı (ör. hero'da alt hap → scroll'da üst bara dönüşür).
4. **Sosyal ray** hero ve iç sayfalarda var, kapanışta yok — tutarlı kılınmalı.
5. **Marka adı**: "Umay" (uygulama) vs "Turuncu Zebra" (stüdyo) karışabiliyor; metinlerde
   "Umay Multi TV — Turuncu Zebra" gibi net sahiplik verilmeli.
6. Ekran görüntüsü küçük resimleri temsilî; gerçek uygulama ekranlarıyla değiştirilmeli.
7. `%100` splash gerçek yükleme ile bağlanmalı (sahte yüzde kullanılmamalı) — en azından
   gerçek asset yüklemesine bağlanmalı.

---

## 10. Bu analizin siteye dönüşmesi için gereken malzeme

- **Görseller**: neon zebra 3B render'lar (hero, hizmet, hakkımızda, kapanış). Mevcut projede
  `turuncuzebra/` ve `web-tasarim/` altında zebra görselleri/WebGL sahnesi (C-1) var;
  aynı dilde üretmek için kullanılabilir.
- **Ürün verisi**: 4 uygulama (Umay Multi TV, Umay PDF Reader, Crew Intel, Zebra AI) —
  açıklama, platform, yüzde, mağaza linki, ekran görüntüleri.
- **Hizmet listesi**: 5 hizmet + kısa açıklama.
- **İletişim**: WhatsApp/e-posta/adres + harita konumu.
- **Teknik**: statik HTML/CSS/JS yeterli; etkileşim için `requestAnimationFrame` + CSS
  custom property'ler, mouse takibi; ağır 3B gerekmiyorsa video/render görsel + CSS efekt.
