# UMAY Multi TV — çalışma kuralları (her oturumda uyulacak)

Bu dosya, bu klasörde çalışan herkes (insan veya ajan) için **zorunlu** kuralları yazar.

> **Önce iş listesini oku:** `docs/IS-LISTESI-2026-12-13.md`
> Durum, bekleyen işler ve kural orada yazar. Yeni liste açmadan önce onu güncelle.

## 1. Her güncellemede: kapasite (bit/bayt) denetimi — KESİN KURAL

Sürüm derledikten sonra, yayınlamadan **önce** şu komut çalıştırılır:

```bash
cd CANLI-TV-APP
python tools/verify-apk.py CanliTV.apk --prev releases/v<önceki>/CanliTV.apk --expect-version <yeni>
```

Bu araç şunları yazar ve karşılaştırır:

| Ölçüm | Neden |
|---|---|
| APK bayt | Dosya gerçekten büyüdü/küçüldü mü |
| zip dosya sayısı | Kaynak/varlık kaybı (ör. bir ekran, bir ses dosyası) |
| açılmış (uncompressed) bayt | Sıkıştırma yanıltmasın |
| `classes*.dex` sınıf sayısı | **Kod kaybı** — düşerse hata verir |
| imza SHA-256 | Yanlış anahtar / farklı APK karışması |
| versionName / versionCode | Yanlış sürüm numarası |

- **Sınıf sayısı veya dosya sayısı düştüyse sürüm yayınlanmaz.** Önce neden düştüğü bulunur.
- Sonuçlar `releases/apk-kapasite.json` defterine otomatik yazılır; sürümler arası
  fark oradan da izlenebilir.
- "Güncelleme sonrası veri kaybı" şüphesinde ilk bakılacak yer bu defterdir.

## 1b. Yayın kuralı — KESİN (13 Aralık 2026'dan itibaren)

Play Console'da **10.72 (181) incelemesi yayınlanana kadar** yeni bir inceleme gönderimi
YAPILMAZ. Yeni sürüm yüklenirse inceleme baştan başlar.

İnceleme yayınlanana kadar sürümün yapılacağı yerler yalnız ikisi:

1. **GitHub'a yükle** (commit + push).
2. **Telefona yükle** (`adb install -r -d CanliTV.apk`).

Play Console'a yükleme, "incelemeye gönder" veya "yayınla" adımı **kapalıdır**.

## 2. Her sürümde: dört parça birlikte

1. `releases/vX.YY/` → `CanliTV.apk`, `app-release.aab`, `SURUM-NOTLARI.md`,
   (istenirse) `UMAY-MULTI-TV-X.YY-tablet.apk`
2. GitHub release `vX.YY` (APK eki)
3. Site `/indir` bağlantısı yeni sürüme güncel + deploy
4. `docs/MASTER-IS-LISTESI-2026-11-24.md` → madde satırı + oturum raporu

## 3. Her oturum sonunda: liste disiplini

- Bitirdiğin her maddenin **altına ne yaptığını yaz** (dosya, davranış, test).
- Doğrulayamadıklarını `docs/DOGRULANACAKLAR.md` içine **kanıtıyla** yaz;
  "geçti" deme, "kısmen" veya "yapılamadı + neden" yaz.
- Oturum raporunda: kaç madde bitti, toplam kaç madde kaldı, sonraki oturum ne yapacak.

## 4. Cihaz testi

- Telefon: MIUI `Z5R87DU8V4LBSOVG`, `adb install -r -d CanliTV.apk`.
- Release APK'da `run-as` yoktur; tercihler ekrandan/günlükten doğrulanır.
- MIUI `adb shell svc wifi disable` komutunu yok sayar; ağ kesme testi **elle uçak moduyla**.
- Reklam davranışı 15 dakikalık döngüde olduğu için reklam testleri ayrı oturumda yapılır.

## 5. Derleme

```bash
MSYS_NO_PATHCONV=1 bash build.sh      # CanliTV.apk (debug anahtarı, üzerine kurulabilir)
MSYS_NO_PATHCONV=1 bash make-aab.sh   # Play için CanliTV.aab
MSYS_NO_PATHCONV=1 bash tools/claude-zip.sh
```

## 6. Yedek ve Play sürümü klasörü — KESİN KURAL

### 6a. Yedek

Her oturumun başında ve büyük bir değişiklikten önce yedek alınır:

```bash
bash tools/yedek-al.sh
```

Çıktı: `YEDEK/UMAY-MULTI-TV-<sürüm>-<tarih>/` klasörü ve aynı adla `.tar.gz` arşivi.
Yedek, çalışma klasörünün kopyasıdır: kaynak, XML, veri, belgeler, betikler.
İçinde **keystore ve şifre dosyası olmaz**.

### 6b. Play'e yüklenen sürüm ayrı klasörde durur

Play Console'a yüklenen her sürüm, proje kökünde şu adla saklanır ve **silinmez**:

```
GOOGLE-A-YUKLENEN-<sürüm adı>-<sürüm kodu>-<tarih>-SILME/
```

Örnek (yayındaki sürüm): `GOOGLE-A-YUKLENEN-10.72-181-2026-12-13-SILME/`.

- Bu klasör **yalnız okunur referanstır**. Yeni çalışma orada yapılmaz.
- İçine `00-OKU-BENI-SILME.md` konur: sürüm, kod, tarih, commit.
- Yeni bir sürüm Play'e çıkınca **yeni klasör** açılır; eskisi kalır.

```bash
# Play'deki sürümün kopyası (o günkü commit'ten)
git archive <commit> | tar -x -C "GOOGLE-A-YUKLENEN-<ad>-<kod>-<tarih>-SILME"
```

## 5. Derleme
