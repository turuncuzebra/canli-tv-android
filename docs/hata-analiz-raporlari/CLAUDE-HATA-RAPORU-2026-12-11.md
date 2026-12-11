# Claude — Hata Listesi, Ülke Listesi Analizi ve Google Uyarıları

11 Aralık 2026 · Kaynak: 11122026.zip (v10.40, versionCode 149). APK/AAB pakette yok; derlenmiş çıktı ve cihaz incelenmedi. Hukuki tavsiye değildir.

## 0. Özet
Yapı olgun: 8 dilli arayüz (564 anahtar), RecyclerView, ExoPlayer, UMP, Play'e özel manifest filtresi, kayıt yalnız kamu yayıncılarında, ağ güvenliği yalnız HTTPS (4 alan adı istisna). En büyük risk yanda: sunucudaki ülke listeleri (site/public/good/*.json) hâlâ ham, filtrelenmemiş listeler.

| # | Öncelik | Konu |
|---|---|---|
| 1 | P0 | 55 ülke listesinde 3.489 kanal: 379 çıplak IP, 568 http, ~302 lisanslı marka, ~120 çocuk kanalı |
| 2 | P0 | AdMob hesabı geçersiz trafik yüzünden 29 gün askıda; kapalı testte 12 kişi gerçek reklam görüyor |
| 3 | P0 | Hata günlüğü varsayılan AÇIK ve Android ID gönderiyor (AB için izin / Veri Güvenliği sorunu) |
| 4 | P0 | Geri tuşu: onBackPressed Android 16 + targetSdk 36'da çağrılmayabilir (arka plan sesi kalır) |
| 5 | P0 | Play'e özel derleme: kendi kendini güncelleme kodu ve REQUEST_INSTALL_PACKAGES AAB'ye girmemeli |
| 6 | P1 | Harici logolar (imgur/Wikipedia): üçüncü taraf istek + marka hakkı, politikada yok |
| 7 | P1 | Sunucu listeleri bayat (24–30 Kasım); günlük tarama (cron) yok |
| 8 | P1 | Çocuk kanalı ve "13+" beyanı çelişiyor |

## 1. P0 — Üretimden önce

### P0-1. Ülke listeleri
Bulgu (ölçtüm): index.json 55 ülke. Dosyalar iptv-org tarzı ham listeler: toplam 3.489 kanal, 379 çıplak IP, 568 http, 3.333 harici logo, ~302 lisanslı marka, ~120 çocuk kanalı. assets/intl.m3u başlığı "BBC, RTL, ABC, NBC, FOX vb. TELİF nedeniyle eklenmez" diyor; sunucu listeleri bu kuralı çiğniyor.

Ülke örnekleri: ABD 290 kanal (23 çıplak IP, 30 http, 51 lisanslı isim, ABC KAAL/KATC gibi yerel yayınlar), Almanya 120 (Disney Channel, Comedy Central, Eurosport), İngiltere 115 (BBC One, Channel 4), Kanada 102, Fransa 120, Hollanda 119, İsviçre 62, Avusturya 43.

Neden önemli:
- Bu akışlar büyük olasılıkla yetkisiz yeniden yayın. ABD'de DMCA rutin; Play kaldırma + AdMob kazanç iptali + hesap kapatma zinciri tek şikâyetle başlayabilir.
- Hesap tüm uygulamaların ortak zemini.
- Politika "çocuk kanalı yoktur", mağaza metni "resmî akışlar" diyor; liste ikisine de aykırı → yanıltıcı beyan.
- 568 http adres ve çıplak IP'lerin çoğu zaten oynamaz (ağ güvenliği yalnız 4 alan adına HTTP veriyor).

Çözüm:
1. Tek kaynak: site/public/kanallar.json; her kanalda rights (public/permission/unknown), host, checked. good/<cc>.json yalnız buradan üretilsin; unknown satır üretime girmesin.
2. good/*.json içeriğini şimdi kısa, doğrulanmış listeyle değiştir: HTTPS, çıplak IP yok, harici logo yok, lisanslı marka yok, çocuk kanalı yok.
3. ABD 10–20 kanalı geçmesin (kamu, NASA TV, uluslararası). Almanya için DW + uluslararası + Türkçe TV; ARD/ZDF şartlarına bakılmadan eklenmesin.
4. Hazır olmayan ülkeler "Yakında" kalsın; index.json yalnız vetted ülkeleri ready göstersin.
5. Telif şablonu: şikâyette 48 saat içinde çıkar, good/* yeniden üret, yayınla.

Kabul: (a) grep -E 'https?://[0-9]+\.[0-9]+' good/*.json boş, (b) http:// boş, (c) lisanslı marka taraması boş, (d) her satırda rights ve terms, (e) hiçbir ülke ekranında "indirilemedi".

### P0-2. AdMob geçersiz trafik ve kapalı test
Bulgu: AdManager.java yorumu: sahibin kendi tıklaması "geçersiz trafik" sayıldı, hesap Aralık 2026'da 29 gün askıya alındı (birimler NO_FILL). Kapalı testteki 12 kişi gerçek reklam birimlerini görüyor.

Çözüm:
1. Kapalı test sürümünde herkese test reklamı: Ads.java'da CLOSED_TEST bayrağı; açıkken adTestMode zorunlu, Google'ın resmî test birimleri. Gerçek birimler yalnız üretimde.
2. Test kullanıcılarına yazılı uyarı: "Reklamlara tıklama."
3. Banner ile video/düğme arası en az 16–24 dp boşluk.
4. Askı kalkınca ilk hafta Politika merkezi günlük izlensin; kendi cihazında gerçek reklam açma.
5. OWNER_TEST_DEVICES yalnız sahibin cihazında etkin olsun.

Kabul: Kapalı test AAB ağ izinde yalnız test birimi kimliği.

### P0-3. Hata günlüğü: varsayılan açık + Android ID
Bulgu: Prefs.autoLogSend varsayılan true. CrashLog.deviceId Android ID'nin ilk 16 karakterini /api/log'a gönderiyor.

Çözüm: (1) Varsayılanı kapat, ilk hatadan sonra sor; (2) Android ID yerine kurulumda üretilen rastgele UUID; (3) Worker tarafında boyut/hız sınırı, 30 gün sonra silme; (4) politika ve Veri Güvenliği aynı cümlelerle güncellensin.

### P0-4. Geri tuşu (Android 16)
Bulgu: PlayerActivity.onBackPressed() → goHome(); MultiActivity de aynı. Manifestte enableOnBackInvokedCallback yok; targetSdk 36'da Android 16'da onBackPressed varsayılan olarak çağrılmaz.

Çözüm: android:enableOnBackInvokedCallback="true" + OnBackPressedDispatcher/OnBackInvokedCallback ile goHome() bağla. Cihazda sına: oynat → geri → bildirim/ses kapanmalı.

### P0-5. Play AAB'sinde kendini güncelleme
Bulgu: Update.java APK indiriyor (DownloadManager, package-archive, canRequestPackageInstalls). tools/play-manifest-filter.py izni ve FileProvider'ı çıkarıyor; gradle-build.sh pakette yok, çağrının çalıştığını doğrulayamadım.

Çözüm: İki ürün çeşidi (play, direct). play çeşidinde Update.java yalnız Play sayfasını açsın. verify-apk.py AAB'de REQUEST_INSTALL_PACKAGES, FileProvider, package-archive izini arasın ve bulursa derlemeyi durdursun.

## 2. P1 — Kapalı test sırasında
- P1-1. Harici logolar: 3.333 logo imgur/Wikipedia'dan; kullanıcı IP'si üçüncü tarafa gider, marka logosu hakkı. LogoLoader varsayılan kapalı, baş harf rozeti.
- P1-2. Bayat sunucu listeleri: good/*.json 24 ve 30 Kasım tarihli. GitHub Actions günde bir check-lists.py çalıştırsın; 7 günden eski dosya yok sayılsın.
- P1-3. Çocuk içeriği: ~120 çocuk adlı kanal; politika "çocuk kanalı yok, 13+". Çıkar ya da politikayı ve IARC cevaplarını uydur (öneri: çıkar).
- P1-4. Palestina paketi (ps.m3u, 13 kanal): hepsi imgur logolu; siyasi yayıncı olabilir; sahibini belgele, şüpheliyi çıkar.
- P1-5. Canlı gecikme ~36 sn: LiveConfiguration.targetOffsetMs ile 10–12 sn.
- P1-6. ATV zaman aşımı, TRT 3 / EBA kaynakta ölü: birincil kaynakları yenile, yedek adresi her kanala yay (M-31).
- P1-7. Radyo veri sayacı: tek currentUrl; radyo çalarken TV izlenirse baytlar karışabilir.
- P1-8. 188 catch (Throwable ignored): kritik yollarda CrashLog'a kısa kayıt.
- P1-9. app/build.gradle içindeki Billing/abonelik yorumları: kodda Billing yok, yalnız yorumları temizle; Console'da "Uygulama içi satın alma: Hayır" doğrula.

## 3. P2 — Yayın sonrası
Tablet/yatay test, Firebase Analytics (rıza ile), AdMob mediation, büyük Activity'leri bölme, 16 KB sayfa boyutu, 303 çeviri anahtarının ölü olup olmadığı denetimi.

## 4. Ülke listesi stratejisi
1. Diaspora modu: DE, NL, FR, AT, CH, GB, US, AU, CA'da cihaz diline bakmadan Türkiye listesi varsayılan.
2. Yabancı kanallarda yalnız rights=public: DW, France 24, TRT World, NASA TV. Ülke başına 10–25 kanal.
3. Coğrafi kısıtı test et: yurtdışı IP'den Türk kanalları açılıyor mu.
4. Mağaza dili: EN, DE, NL, FR ayrı listing; yalnız vetted kanal sayısını yaz.
5. Ülke seçimi: hazır olmayan ülkeyi "Yakında" göster.

## 5. Çoklu dil analizi
- Güçlü: 564 anahtar × 8 dil dolu; yalnız 17 satır Türkçeyle aynı; RTL açık.
- Eksik: (a) Update.java 9 sabit Türkçe metin (yalnız direct sürümde kalmalı), MultiActivity ve StatusActivity küçük parçalar; (b) 303 tablo anahtarı kodda bulunmadı; (c) sunucu listelerindeki grup adları çevrilmiyor; (d) mağaza metni 8 dilde olmalı.

## 6. Google/Play uyarıları
| Alan | Risk | Önlem |
|---|---|---|
| Fikri mülkiyet | Şikâyet → kaldırma → hesap kapatma | P0-1 |
| Reklam politikası | Geçersiz trafik, beklenmedik tam ekran, yanlış tıklatma | P0-2 |
| Kullanıcı verisi | Android ID, otomatik gönderim, harici logo istekleri, Veri Güvenliği uyuşmazlığı | P0-3, P1-1 |
| Cihaz ve ağ kötüye kullanımı | Kendi kendini güncelleme | P0-5 |
| Meta veri | "50 ülke", "resmî akış" abartısı | Yalnız hazır ülke sayısı |
| Hedef kitle 13+ | Çocuk kanalı varken Aileler politikası | P1-3 |
| Yeni kişisel hesap | 12 kullanıcı 14 gün kesintisiz kapalı test | 12'nin altına düşme |
| Ön plan servisi | mediaPlayback beyan formu | Console'da doldur |
| AB rızası (UMP) | Reklam isteği rıza öncesi | VPN/emülatör ile dene |
| app-ads.txt | Alt alan adı doğrulanmayabilir | Kendi alan adına taşı |
| Hesap sağlığı | Tek hesap = tüm uygulamalar | P0-1 olmadan üretime çıkma |

## 7. Öneriler (nedenleriyle)
1. Ülke listelerini üretimden önce temizle. Neden: tek şikâyet hesabı götürür.
2. Kapalı testte test reklamı kullan. Neden: AdMob'un ikinci ihlali kalıcıdır.
3. Önce Türkiye + diaspora. Neden: en doğru içerik bu.
4. Günlük otomatik tarama (GitHub Actions). Neden: adresler haftalar içinde ölür.
5. Hata günlüğü opt-in. Neden: AB'de izin sorununu baştan kapatır.
6. PDF okuyucu/diğer uygulamaları TV'den önce çıkar. Neden: hesap ortak risk altında.
7. Telif için avukat görüşü (TR ve ABD/AB).

## 8. Freebuff'a verilecek sıra
1. P0-1 → 2. P0-2 → 3. P0-3 → 4. P0-4 → 5. P0-5 → 6. P1-1…P1-3 → 7. P1-4…P1-9 → 8. P2.
Her görevde: değişen dosyalar, grep/betik kanıtı, Android 16 cihaz testi, sürüm notu, verify-apk.py çıktısı.
