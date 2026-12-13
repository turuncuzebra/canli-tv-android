#!/bin/bash
# Claude (veya benzeri bir kod inceleme aracina) verilecek zip'i uretir.
# Resim, video, APK, AAB, keystore ve sifre dosyalari DISARIDA kalir.
#
# Kullanim:  bash tools/claude-zip.sh [surum]
# Ornek:     bash tools/claude-zip.sh 10.73
#
# Cikti: ~/Desktop/UMAY-MULTI-TV-<surum>-<tarih>-Kod-Inceleme.zip
set -e

APP="$(cd "$(dirname "$0")/.." && pwd)"
VER="${1:-$(grep -m1 "versionName" "$APP/app/build.gradle" | sed "s/.*'\(.*\)'.*/\1/")}"
DATE="$(date +%Y-%m-%d)"
NAME="UMAY-MULTI-TV-${VER}-${DATE}-Kod-Inceleme"
STAGE="$(mktemp -d)/$NAME"
OUT="$(cygpath -u "$USERPROFILE")/Desktop/$NAME.zip"

rm -rf "$STAGE"
mkdir -p "$STAGE"
cd "$APP"

# 1) Kaynak kod
mkdir -p "$STAGE/src"
cp -r src/com "$STAGE/src/"

# 2) Manifest, gradle, derleme betikleri
cp AndroidManifest.xml build.gradle settings.gradle gradle.properties "$STAGE/"
mkdir -p "$STAGE/app"
cp app/build.gradle app/proguard-rules.pro "$STAGE/app/"
cp build.sh gradle-build.sh make-aab.sh "$STAGE/" 2>/dev/null || true

# 3) Kaynaklar: yalniz XML (resim yok)
find res -type f -name "*.xml" | while IFS= read -r f; do
  mkdir -p "$STAGE/$(dirname "$f")"
  cp "$f" "$STAGE/$f"
done

# 4) Uygulama verisi (kanal listeleri, i18n)
cp -r assets "$STAGE/assets"

# 5) Araclar
mkdir -p "$STAGE/tools"
cp tools/*.py "$STAGE/tools/" 2>/dev/null || true

# 6) Belgeler: yalniz .md
mkdir -p "$STAGE/docs"
find docs -maxdepth 1 -type f -name "*.md" | while IFS= read -r f; do
  cp "$f" "$STAGE/docs/"
done
cp README.md RELEASES.md AGENTS.md "$STAGE/" 2>/dev/null || true

# 7) Gizli ve ikili dosyalari temizle (son guvenlik kapisi)
find "$STAGE" -type f \( -name "*.jks" -o -name "*.keystore" -o -name "keystore.properties" \
  -o -name "local.properties" -o -name "*.png" -o -name "*.jpg" -o -name "*.webp" \
  -o -name "*.gif" -o -name "*.mp4" -o -name "*.apk" -o -name "*.aab" -o -name "*.zip" \) -delete

# 8) Zip (Windows'ta zip komutu yok; python kullanilir)
python -c "import os,sys,zipfile;s,o=sys.argv[1:3];z=zipfile.ZipFile(o,'w',zipfile.ZIP_DEFLATED,compresslevel=9);[z.write(os.path.join(r,f),os.path.relpath(os.path.join(r,f),s)) for r,d,fs in os.walk(s) for f in sorted(fs)];z.close();print('ZIP :',o);print('boyut:',os.path.getsize(o),'bayt')" \
  "$(cygpath -w "$STAGE")" "$(cygpath -w "$OUT")"

echo "HAZIR: $OUT"
