# ChatGPT — UMAY Multi TV 10.40 İncelemesi

11 Aralık 2026 · Kaynak: 11122026.zip. Statik inceleme; bu ortamda APK/AAB derlenmedi.

İnceleme üç başlıkta: hatalar, güvenilirlik/güvenlik, geliştirme önerileri. Kaynak kodunda kesin tespit edilen hatalar ile cihazda test edilmesi gereken şüpheli durumlar ayrı tutuldu.

## A. Kritik hatalar

### H-01 — Derleme betiği ZIP içinde yok (P0)
- build.sh → `bash gradle-build.sh assemblePublicApk`; make-aab.sh → `bash gradle-build.sh bundleRelease`.
- ZIP'te gradle-build.sh yok. app/build.gradle `_build/gradle/AndroidManifest.xml` kullanıyor; o da yok.
- Etki: ZIP'i açan ajan standart derleme komutlarını çalıştıramaz.
- Çözüm: gradle-build.sh yeniden oluştur, manifest kopyasını otomatik üret, Windows/Linux desteği, SDK/JDK/Gradle kontrolü, anlaşılır hata, APK ve AAB ayrı test.

### H-02 — Sürüm ve dokümantasyon uyuşmuyor (P1)
- app/build.gradle 10.40/149; IS-LISTESI 10.40/149; README 9.73; README "hata günlüğü varsayılan kapalı" derken Prefs.java true.
- README radyo sayısı, ülke sayısı ve bazı özelliklerde eski.
- Çözüm: tek sürüm kaynağı, README 10.40'a göre güncellensin, eski raporlar arşiv olarak kalsın ve başına sürüm yazılsın.

### H-03 — Hata günlüğü bilgilendirme tutarsızlığı (P1, gizlilik)
- Prefs.autoLogSend varsayılan true. CrashLog gönderdiği veriler: Android sürümü, üretici/model, uygulama sürümü, hata ve çökme kayıtları, Android ID'nin ilk 16 karakteri.
- README ve site/public/index.html "varsayılan kapalı" diyor. Gizlilik politikası "rastgele kimlik" diyor ama kod Android ID kullanıyor.
- Çözüm: ilk açılışta açık onay; reddederse gönderme; ayarlardan değiştirilebilsin; mevcut tercihler izinsiz değişmesin; kimlik geri döndürülemez olsun; politika + README + site + Play beyanı aynı olsun; kullanıcı günlükleri silebilsin.

### H-04 — Reklam yönetimi sağlamlaştırılmalı (P1)
Olumlu: resmî test birimleri var, sahibin cihazı test cihazı.
Doğrulanacaklar: reklam yüklenirken ekran kapanırsa; ekran değişiminde banner bellekte kalıyor mu; iki tam ekran aynı anda; rıza kapanmadan istek; yükleme hatasında yeniden deneme; arka plandan dönüş.
Çözüm: tek merkezden yönetim, yaşam döngüsüne bağlı temizlik, eşzamanlı istek engeli, rızasız istek yok, test/gerçek kesin ayrım, her birim için yükleme/gösterim/kapanma/hata kaydı.

### H-05 — URL hashCode çakışması (P1)
- "fail:" + url.hashCode(), "q:" + url.hashCode(). hashCode benzersiz değil.
- Etki: hata sayacı ve kalite tercihi yanlış kanala geçebilir.
- Çözüm: SHA-256 tabanlı anahtar; eski kayıtlar için geriye dönük geçiş; favoriler, sıralamalar, çoklu ekran setleri korunmalı.

## B. Orta ve düşük öncelikli teknik sorunlar

### H-06 — Oynatıcı ve servis yaşam döngüsü
Kontrol: activity kapanınca Media3 player serbest mi; çoklu ekrandan çıkınca hepsi kapanıyor mu; ekran döndürmede eski player kalıyor mu; ses odağı kaybı; bildirimden durdur/devam; kilitli ekranda gereksiz decoder.

### H-07 — Kayıt sisteminde iptal
HlsRecorder.sleep() InterruptedException'ı yutuyor. İptalde thread beklemede kalabilir.
Çözüm: interrupt durumunu koru, bağlantı ve dosya akışını kapat, yarım dosyayı bozuk kayıt olarak gösterme, depolama dolu kontrolü, uygulama kapanırsa dosya bütünlüğü.

### H-08 — Logo indirmede iptal
LogoLoader yeniden deneme öncesi Thread.sleep; iptal ve eski Activity referansı kontrol edilmeli. Önbellek sınırı, zaman aşımı.

### H-09 — Taramada çalışan kanalın ölü sayılması
TV ve radyo paralel, yedek adres deneniyor (iyi). Ama ağ gecikmesiyle çalışan kanal ölü işaretlenebilir.
Çözüm: tek başarısız denemede gizleme, zaman aşımı ve HTTP kodunu ayrı değerlendir, 24 saat kuralı, yedek çalışıyorsa aktif kal, geri getirme korunmalı.

### H-10 — Kaynak doğrulaması
Doğrulanan: channels.m3u 124 kanal/124 URL, radios.m3u 31/31, ikisinde yinelenen URL yok, 2'şer HTTP adres; 61 JSON ve 6 XML sözdizimi geçti. Bu canlı yayın kanıtı değil.
Çözüm: HTTP'leri HTTPS'e taşı, cleartext kurallarını doğrula, görüntü/ses üretimini test et, yalnız HTTP 200'e bakma.

### H-11 — Günlük dosyası yönetimi
512 KB sınırı ve tek yedek iyi; toplam boyut, eski kayıt silme, tekrar azaltma, başarısız gönderimde tekrar deneme, kullanıcı silme gerekli.

### H-12 — Ayarlar banner ölçüsü
28.11 emülatör raporunda "Ad size will not fit on screen" (228×128 dp alan, 411×64 dp istek), 10.10 sürümü. 10.40'ta cihazda doğrulanmalı; banner boyutu ekran genişliğine göre hesaplanmalı.

## C. Mağaza, güvenlik, hukuk

### H-13 — Yayın hakları
Üçüncü taraf akışlara bağlanmak tek başına güvence değil. Resmî yayıncı kaynakları, izni belirsizleri işaretle, telif bildirimi korunmalı, talepte hızlı kaldırma, kayıt özelliğinin hukuki kapsamı ayrıca incelensin.

### H-14 — Guard fail-open
Guard.java catch (Throwable t) { return true; }. Play Integrity sunucu tarafında doğrulanmalı; imza ve bütünlük ayrılmalı; geçici Google hatasında engel yok; atlatma kaydı tutulmalı.

### H-15 — Play ve site bilgileri eşleşmiyor
Veri güvenliği formu, gizlilik politikası, kullanım koşulları ve uygulama içi bilgilendirme tek veri envanterinden üretilmeli. site/public/index.html "varsayılan kapalı" diyor, kod açık.

## D. Geliştirme önerileri
Ö-01 ana ekran profesyonelleştirme (logo, favori, kategori, arama, tutarlı tasarım)
Ö-02 akıllı oynatıcı (otomatik yedek kaynak, durum göstergesi, hıza göre kalite)
Ö-03 ayarları 5 gruba ayırma (hiçbir özellik silinmeden)
Ö-04 çoklu ekran: kayıtlı düzen, sürükle-bırak, ses seçimi, büyütme
Ö-05 veri kullanım merkezi (günlük/haftalık/aylık, TV ve radyo ayrı, limit, uyarı)
Ö-06 radyo deneyimi (favoriler, son dinlenenler, arka plan, spektrum)
Ö-07 anonim analiz · Ö-08 Remote Config · Ö-09 sunucudan liste güncelleme · Ö-10 tablet/Android TV · Ö-11 erişilebilirlik ve D-pad · Ö-12 bellek/pil optimizasyonu · Ö-13 açılma ve ilk kare ölçümü · Ö-14 hata paneli · Ö-15 çeviri denetimi · Ö-16 kanal talep/hata bildirimi · Ö-17 kademeli güncelleme ve geri dönüş · Ö-18 uygulama içi yardım

Öncelik: önce kararlılık ve güvenlik, sonra oynatıcı ve veri yönetimi, en son görsel ve yeni özellik.

## E. Dikkat çekenler
- Test kapsamı: son iş listesine göre 10.40 telefonda doğrulandı; tablet 10.32'de kaldı; eski raporlar 10.08–10.10.
- Statik kontroller geçti; gerçek derleme yapılmadı.
- En önemli beş iş: derleme altyapısı, gizlilik/günlük davranışı, URL kimliklendirme, yaşam döngüsü ve kaynak tüketimi testleri, 10.40 telefon+tablet regresyon.

## F. Freebuff için düzeltme talimatı (özet)
Değiştirilmez kurallar: çalışan özellik silme, ekran/ayar kaldırma, kanal ve radyo listesi kaybetme, favori/sıra/set/ayar/geçmiş korunmalı, SharedPreferences anahtarlarında geriye dönük uyum, tasarım kimliği korunmalı, Media3 gereksiz değişmesin, AdMob kimlikleri ve test cihazları bozulmasın, imza/gizli bilgi kaynak koda yazılmasın, "derleme geçti" yeterli değil, yapılmayan test yapılmış gibi raporlanmasın.

Bölümler: kritik hatalar (H-01…H-05), kararlılık/performans (H-06…H-12), güvenlik (Guard, Play Integrity, HTTPS, dışa açık bileşenler, sunucu uç noktaları), 30 maddelik test planı, ek geliştirme önerileri, yayın öncesi zorunlu kontroller (APK+AAB, imza SHA-256, sürüm, önceki sürümle karşılaştırma, R8, manifest, kurulum/güncelleme, veri kaybı, site metinleri), son rapor tabloları (A–G).

Son talimat: çalışan özellikleri koru, büyük çaplı yeniden yazım yapma, önce kritik hataları gider, sonra test et; bir düzeltme başka özelliği bozuyorsa tamamlanmış sayma.
