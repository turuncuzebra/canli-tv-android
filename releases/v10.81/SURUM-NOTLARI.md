# UMAY Multi TV 10.81 (193) — 27.12.2026

## Kanal listeleri
- Norvec (no) listesi eklendi: 10 kanal (2 yerel Norvec kanali + 8 Samsung TV Plus
  Norvec kanali). Her adres HTTPS ve parca indirme testiyle oynatilabilir dogrulandi.
- Olu kanallar sunucu listelerinden cikarildi:
  - de: BLK Regional TV
  - gb: Aaj Tak
  - nl: BR6 TV, Feel Good TV (720p) [Not 24/7]
  - ca: Amazing Discoveries TV, C Malayalam TV
  - in: Aaj Tak (gb ile ayni 404 adres)
- site/public/good/index.json: `no` eklendi (55 kod).

## Uygulama
- `Countries.LIST`: Norvec (no, Norveç / Norway) eklendi -> 56 ulke.
- 10.80'den gelen duzeltmeler korunur: reklamlar acik, sahip ayarlari Play paketinde yok,
  PiP kapaninca ses arka planda kalir ve donuste oynatici ayni kanalla acilir.

## Site
- Sayilarda 55/54 ulke -> 56 ulke.
- /indir sayfasi: surum 10.81, APK baglantisi GitHub release v10.81
  (gecekargosu/canli-tv-android).

## Dogrulama
- check-lists.py: TEMIZ.
- verify-apk.py / verify-aab.py: sonuclar asagida.
- Telefon: 10.81 (193) kuruldu, acilis ve Norvec listesi kontrol edildi.
