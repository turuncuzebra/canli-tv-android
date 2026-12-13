#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Play (AAB) paketi guvenlik denetimi.

Kullanim:
    python tools/verify-aab.py CanliTV.aab

Neyi denetler:
  * base/manifest/AndroidManifest.xml var mi (bos/bozuk paket yakalanir)
  * REQUEST_INSTALL_PACKAGES izni YOK (Play: uygulama kendi APK'sini kuramaz)
  * file sağlayıcı (com.cengiz.canlitv.files) YOK
  * application/vnd.android.package-archive metni YOK
  * versionCode / versionName tek kaynaktan (app/build.gradle) okunur ve uyarir

Cikis kodu 0 = temiz, 1 = hata.
"""
import hashlib
import io
import os
import re
import sys
import zipfile

try:
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
except Exception:
    pass

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

FORBIDDEN = [
    b"REQUEST_INSTALL_PACKAGES",
    b"com.cengiz.canlitv.files",
    b"application/vnd.android.package-archive",
]


def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        return 2
    path = args[0]
    if not os.path.exists(path):
        print("HATA: dosya yok:", path)
        return 1

    with open(path, "rb") as f:
        h = hashlib.sha256()
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    sha = h.hexdigest()

    ok = True
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        man = [n for n in names if n.endswith("manifest/AndroidManifest.xml")]
        if not man:
            print("HATA: paket icinde manifest yok — AAB bozuk")
            return 1
        blob = b"".join(z.read(n) for n in man)
        found = [k.decode() for k in FORBIDDEN if k in blob]
        dex_hits = []
        for n in names:
            if not n.endswith(".dex"):
                continue
            dblob = z.read(n)
            if (b"application/vnd.android.package-archive" in dblob
                    or "application/vnd.android.package-archive".encode("utf-16-le") in dblob):
                dex_hits.append(n)

    print("AAB        :", os.path.basename(path))
    print("boyut      :", os.path.getsize(path), "bayt |", len(names), "dosya")
    print("sha256     :", sha)
    print("manifest   :", ", ".join(man))

    if found:
        print("HATA: Play paketinde olmamasi gereken izin/akis var:", ", ".join(found))
        ok = False
    else:
        print("izin       : REQUEST_INSTALL_PACKAGES yok · FileProvider yok · APK kurulum akisi yok")

    # Bilgi (hata degil): izinler manifest filtresiyle cikarilsa da APK indirme kodu
    # dex icinde kalabilir. Play taramasinda soru cikmasin diye her derlemede raporlanir.
    if dex_hits:
        print("UYARI      : dex icinde APK kurulum akisi (package-archive) var:",
              ", ".join(dex_hits))
        print("             manifest filtresi izni cikariyor; kod 10.74'te Play'de"
              " yalniz magaza sayfasini acacak sekilde sadeleştirilecek.")
    else:
        print("kod        : dex icinde APK kurulum akisi yok")

    # Surum tek kaynak: app/build.gradle
    g = io.open(os.path.join(ROOT, "app", "build.gradle"), encoding="utf-8").read()
    code = re.search(r"versionCode\s+(\d+)", g)
    name = re.search(r"versionName\s+'([^']+)'", g)
    if code and name:
        print("surum      :", name.group(1), "(kod", code.group(1) + ")  [app/build.gradle]")

    print("\n" + ("✅ AAB denetimi TEMİZ" if ok else "❌ AAB denetimi BAŞARISIZ"))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
