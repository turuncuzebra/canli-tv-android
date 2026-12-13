# UMAY Multi TV — İş Listesi (13 Aralık 2026)

> Bu liste tek doğru kaynaktır. Sohbet uzarsa buradan devam edilir.

## 1. Şu anki durum

| Konu | Durum |
|---|---|
| Play'de üretim sürümü | **10.72 (181)** — incelemeye gönderildi, **henüz YAYINLANMADI** |
| Yönetilen yayınlama | **Kapalı** → onay gelince otomatik yayınlanır |
| Mağaza sayfası | 404 (uygulama yayında değil) |
| Yerelde hazır sürüm | **10.73 (182)** — AAB + APK derlendi, denetim temiz |
| Telefonda kurulu | Hayır (telefon bağlı değildi) |
| AdMob | Hesap askıda, 31 Aralık'a kadar; gerçek birimler NO_FILL |

## 2. Kural (değişmez)

**İnceleme yayınlanana kadar:**
- Play Console'a **yeni sürüm gönderme**.
- "Değişiklikleri kaldır"a **basma**.
- Ülke/bölge listesini **oynatma**.
- Sadece GitHub'a ve telefona yükleme yap.

## 3. Bekleyen işler (sırayla)

### A. Onay bekliyor — yapılacak bir şey yok
- [ ] Play incelemesi sonucu. Yayınlanınca mağaza sayfasını aç ve kontrol et.
- [ ] Yayınlanınca: 10.73 (182) yükleme kararını kullanıcıya sor.

### B. Telefon (bağlanınca)
- [ ] `adb devices` ile cihazı gör (`Z5R87DU8V4LBSOVG`).
- [ ] `adb install -r -d guncelleme/10.73/CanliTV.apk`
- [ ] Açılış testi, geri tuşu testi (`enableOnBackInvokedCallback`), kayıt testi.

### C. Derleme gerektirmeyen düzeltmeler (bugün yapılabilir)
- [ ] `docs/KOD-INCELEME-BILGI.md` sayıları yanlış: minSdk **26**, targetSdk **36**,
      kanal **971 / 54 ülke**, geçiş reklamı **3 kanalda bir**, banner **5 dk açık / 5 dk kapalı**.
- [ ] `PlayerActivity.java:511` yorumu yanlış: "her kanal değişiminde ve 15 dakikada bir"
      → gerçek: 3 kanalda bir, zamanlayıcı yok.
- [ ] `channels.m3u` içinde KRT kaydı `raw.githubusercontent` kaynaklı → değiştir veya çıkar.
      (`python tools/check-lists.py` ile doğrula)

### D. 31 Aralık'tan önce — reklam riski
- [ ] Kapalı test kanalı için `Ads.CLOSED_TEST = true` derlemesi hazırla (test reklamı).
- [ ] Üretim sürümü gerçek reklamla kalsın.
- [ ] 12 test kullanıcısına uyarı: "Reklamlara dokunmayın."
- [ ] Askı bitince ilk hafta her gün AdMob politika merkezini kontrol et.
- [ ] Claude'un önerdiği uzaktan `testAds` bayrağı **yapılmayacak** — kodda böyle bir
      mekanizma yok, sıfırdan ağ katmanı gerekir. Yukarıdaki iki derleme yolu yeterli.

### E. 10.74 sürümüne (acele yok)
- [ ] `dataExtractionRules` ekle (Android 12+ uyarısı).
- [ ] `tools/verify-aab.py` AAB içinde `package-archive` / `DownloadManager` arasın.
- [ ] Lint: 93 `UnsafeOptInUsageError` için `@OptIn`, sonra `abortOnError true`.
- [ ] Ölü `Lang.java` metinleri (password, err_login…) sil.
- [ ] `Update.java`: Play'de yalnız mağaza sayfası açsın.
- [ ] ~230 boş `catch`, 21 çıplak `new Thread` → merkezi `CrashLog.e` / tek Executor.

### F. Yapılmayacaklar (şimdilik)
- Ödül sistemi → gerçek kullanıcı ve reklam geliri verisi gelmeden başlanmaz.
- Media3 1.4.1 → 1.11.x ve UMP 3.0.1 → 4.x → yayın sonrası, ayrı sürümde.
- Product flavor ayrımı → D maddesindeki `verify-aab.py` kontrolü aynı işi daha ucuza yapar.

## 4. Tamamlananlar
- [x] 10.73 (182) kod düzeltmeleri (GlowTicker Paint, Prefs.addUsage synchronized,
      StreamRecorder Locale.ROOT, manifest `enableOnBackInvokedCallback`).
- [x] `make-aab.sh` + `build.sh` başarılı, `verify-aab.py` → TEMİZ (7.518.662 bayt).
- [x] `guncelleme/10.73/`: AAB, APK, OKUBENI.md.
- [x] Claude inceleme zip'i: `UMAY-MULTI-TV-10.73-2026-12-13-Kod-Inceleme.zip` (147 dosya).
- [x] Yedek: `YEDEK/UMAY-MULTI-TV-10.73-2026-12-13/` + `.tar.gz`.
- [x] Play sürüm klasörü: `GOOGLE-A-YUKLENEN-10.72-181-2026-12-13-SILME/`.
- [x] `AGENTS.md` §1b ve §6, `.gitignore`, commit `7d47bf1` push edildi.
- [x] Liste denetimi çalıştırıldı: 971 kanal / 54 ülke, tek sorun KRT.
