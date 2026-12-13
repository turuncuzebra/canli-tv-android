#!/bin/bash
# Projenin calisma yedegini alir.
#
# Kullanim:  bash tools/yedek-al.sh
# Cikti    : YEDEK/UMAY-MULTI-TV-<surum>-<tarih>/  ve ayni adla .tar.gz
#
# Disarida kalanlar: .git, derleme ciktilari (build, app/build, _build, _tmp),
# eski yedekler (YEDEK), buyuk arsivler (releases, tanitim, pazarlama),
# keystore/sifre dosyalari. Geri kalan her sey kopyalanir.
set -e

APP="$(cd "$(dirname "$0")/.." && pwd)"
VER="$(grep -m1 "versionName" "$APP/app/build.gradle" | sed "s/.*'\(.*\)'.*/\1/")"
DATE="$(date +%Y-%m-%d)"
NAME="UMAY-MULTI-TV-${VER}-${DATE}"
DEST="$APP/YEDEK/$NAME"

cd "$APP"

rm -rf "$DEST"
mkdir -p "$DEST"

tar -cf - \
  --exclude='./.git' --exclude='./app/build' --exclude='./build' --exclude='./build_aab' \
  --exclude='./_build' --exclude='./_tmp' --exclude='./YEDEK' --exclude='./releases' \
  --exclude='./tanitim' --exclude='./pazarlama' \
  --exclude='./GOOGLE-A-YUKLENEN-*' \
  --exclude='*.idsig' --exclude='keystore.properties' --exclude='local.properties' \
  --exclude='*.jks' --exclude='*.keystore' --exclude='./1' --exclude='./2' --exclude='./3' \
  . | tar -xf - -C "$DEST"

rm -f "$APP/YEDEK/$NAME.tar.gz"
tar -czf "$APP/YEDEK/$NAME.tar.gz" -C "$APP/YEDEK" "$NAME"

echo "YEDEK klasoru : $DEST  ($(du -sh "$DEST" | cut -f1))"
echo "YEDEK arsiv   : $APP/YEDEK/$NAME.tar.gz  ($(du -h "$APP/YEDEK/$NAME.tar.gz" | cut -f1))"
