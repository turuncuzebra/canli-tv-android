# UMAY Multi TV 10.83 (195) — 28.12.2026

## Uygulama
- Veri sayaci duzeltmesi (v10.83):
  - `AudioService.flushUsage`: `Prefs.addUsage(..., !tvBackground)`.
  - Onceden TV sesi arka planda calisirken (yuzen pencere kapatildi veya ekran kapandi)
    harcanan veri yanlislikla "Radyo" hanesine yaziliyordu; TV sayaci artmiyor gibi
    gorunuyordu. Artik bu baytlar TV hanesine yazilir. Radyo davranisi ayni.
- Surum: 10.82 (194) -> 10.83 (195). Baska kod degisikligi yok.

## Dogrulama
- verify-apk.py: TEMIZ (488 dosya, 7370 sinif, onceki 10.82 ile sinif +0 / dosya +0 / +140 bayt).
- verify-aab.py: TEMIZ (7.548.888 bayt, 497 dosya, PLAY_ONLY, 10.83 / 195).
- Telefon testi (10.83): YAPILAMADI — telefon bu oturumda bilgisayardan ayrildi (adb cihazi gormedi).
  Onceki 10.82'de canli olculdu: TV oynatirken TV 6,68 -> 6,69 GB (30 sn); radyo TRT FM
  Radyo 146,7 -> 147,0 -> 147,5 -> 148,5 MB; ana ekran radyo arka planda calarken 148,1 -> 148,5 MB.
- Emulator (Umay_Tablet_API_37): tablet testi ayrica denendi; sonuc oturum raporunda.

## Site / update
- update.json: 10.83, release v10.83 baglantisi.
- site/worker.js + site/public/index.html: 10.83.
