# UMAY Multi TV 10.80 (192) — 27.12.2026

## Reklam ve Play paketi
- Play (AAB) paketinde sahip/gelistirici ayarlari tamamen kaldirildi: "Reklamlari kapat",
  "Reklam sayacim", "Reklam teshisi", "Gelistirici modu", "Reklam test modu" ve
  kendi M3U/kanal ekleme satirlari Play paketinde YOKTUR.
- Play paketinde reklamlar her zaman acik: `Prefs.adsOff` ve `AdManager.setAdsOff`
  PLAY_ONLY derlemesinde etkisizdir.
- "Reklam tanilama" satiri Play paketinde gizlendi (yalniz public/owner APK'da).
- Reklam birimleri, banner/gecis/odullu akisi ve izin kapisi degismedi.

## Yuzen ekran (PiP) hatasi
- PiP kapatildiginda TV sesi artik gizli kalmaz: ses arka plan servisine (AudioService)
  alinir, oynatici duraklatilir. Uygulamaya donunce oynatici ayni kanalla geri acilir
  (goruntu + ses). Boylece ana listede hayalet ses kalmaz.
- PiP'teki turuncu X (uygulama dugmesi) ve sistem X farkli davranir: uygulama X'i sesi
  tamamen durdurur; sistem X'i arka plan sesi + geri donuste oynatici.
- PlayerActivity 1 sn'lik sayac PiP kapanisini yakalar (MIUI'de onPause/onStop PiP
  modunu gec bildirebiliyor).

## Guncelleme denetleme
- Play (AAB) paketinde "Guncelleme denetle" dogrudan Google Play magaza sayfasini acar.
- Public APK'da eski akis (update.json -> APK indir/kur) korunur; update.json 10.80/192.

## Dogrulama
- verify-apk.py: TEMIZ (sinif +0, dosya +0, 488 dosya, 7370 sinif, uretim imzasi).
- verify-aab.py: TEMIZ (REQUEST_INSTALL_PACKAGES yok, FileProvider yok, APK kurulum yok).
- AAB dex icinde "Reklamlari kapat / Reklam sayacim / Reklam teshisi / Reklam tanilama"
  metinleri yok.
- Telefon: 10.80 (192) kuruldu; PiP kapat -> uygulamaya don -> oynatici ayni kanalla
  acildi (ATV, goruntu var, ses arka plan servisinden ExoPlayer'a dondu).
