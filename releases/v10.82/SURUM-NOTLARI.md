# UMAY Multi TV 10.82 (194) — 28.12.2026

## Uygulama
- Radyo gunluk veri limiti duzeltmesi (v10.82):
  - `AudioService.limitExceeded(c)`, `allowOverLimit()`, `overLimitAllowed()` eklendi.
  - `RadioPlayerActivity`: gunluk limit dolunca radyo sessizce durmuyor; TV'deki gibi
    "Gunluk veri limiti doldu / Limit / Kullanilan / Devam edilsin mi?" penceresi cikar.
    "Devam et" -> bu oturumda calar; "Durdur" -> radyoyu durdurur ve ekran kapanir.
  - Yeni metinler `assets/i18n.tsv` icinde 8 dilde zaten var.
- Surum: 10.81 (193) -> 10.82 (194). Baska kod degisikligi yok.

## Dogrulama
- verify-apk.py: TEMIZ (488 dosya, 7370 sinif, onceki 10.81 ile sinif +0 / dosya +0 / +352 bayt).
- Telefon (Z5R87DU8V4LBSOVG): 10.82 kuruldu.
  - Acilis + ana liste (ATV, Star TV, TV8, Show TV, Kanal D...) sorunsuz.
  - ATV oynatildi (goruntu geldi).
  - Radyo -> TRT FM: gunluk limit (400 MB) dolu oldugu icin 10.82 penceresi cikti;
    "Devam et" ile "CANLI YAYIN / Baglanti iyi - caliyor" dogrulandi.
  - Ayarlar: "Surum 10.82". Dil penceresi 8 dili listeledi (Turkce, English, Deutsch,
    Francais, Espanol, Русский, العربية, Portugues). Ingilizceye gecis ve geri donus calisti.
- Tablet emulator (Umay_Tablet_API_37, 2560x1600): kurulum denendi; emulator sistem
  servisi kararsiz (system_server yeniden basliyor), tablet testi tamamlanamadi.

## Site
- /indir: surum 10.82, APK baglantisi GitHub release v10.82.
