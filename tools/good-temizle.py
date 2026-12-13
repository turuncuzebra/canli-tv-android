#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Ulke kanal listelerini (site/public/good/*.json) uretim icin temizler.

Neden: liste iptv-org tarzi ham veriden geliyordu. Icinde lisansli marka adlari,
ciplak IP adresleri, http adresleri, cocuk kanallari ve harici (imgur/Wikipedia)
logo adresleri vardi. Bunlar telif sikayeti, "acilmayan kanal" sikayeti ve
ucuncu taraf istek riski demek.

Kurallar (tr.json HARIC — Turkiye listesi elden gecirilmis, dokunulmaz):
  * http:// adres atilir (yalniz https kalir)
  * ciplak IP adresi atilir
  * lisansli/ticari marka adi atilir (kamu yayincilari korunur)
  * cocuk ve yetiskin icerik atilir
  * logo alani bosaltilir (harici istek ve marka logosu yok)
  * ulke basina en fazla LIMIT kanal kalir

Kullanim:
    python tools/good-temizle.py            # temizle ve yaz
    python tools/good-temizle.py --kuru     # yalniz rapor, dosyaya dokunma
    python tools/good-temizle.py --dry-run  # ayni sey (eski aliskanlik icin)

UYARI (v10.74): 13 Aralik 2026'ya kadar bilinmeyen secenek sessizce yok sayiliyordu;
`--dry-run` yazan kisi farkinda olmadan dosyalari YAZIYORDU. Artik bilinmeyen
secenek hata verir ve kip ekrana acikca yazilir.
"""
import glob
import io
import json
import os
import re
import sys

try:
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
except Exception:
    pass

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GOOD = os.path.join(ROOT, "site", "public", "good")
LIMIT = 25
DOKUNMA = {"tr"}

# Ticari/lisansli markalar. Kamu yayincilari (TRT, DW, France 24, NHK World,
# Al Jazeera, NASA, CNA, KBS World, Arirang) listede YOK: bunlar serbest yayin yapar.
MARKA = [
    "disney", "comedy central", "eurosport", "discovery", "nickelodeon", "nick jr",
    "cartoon network", "boomerang", "hbo", "cnn", "bbc", "sky ", "sky news", "sky sport",
    "paramount", "tnt", "amc", "history channel", "national geographic", "nat geo",
    "fox ", "fox sports", "nbc", "cbs", "abc ", "itv", "channel 4", "channel 5",
    "rtl", "prosieben", "sat.1", "kabel eins", "vox", "orf", "srf", "3sat", "arte",
    "ard", "zdf", "espn", "dazn", "mtv", "tlc", "dmax", "animal planet", "e! ",
    "syfy", "universal", "warner", "sony", "axn", "starz", "showtime", "cinemax",
    "bravo", "usa network", "tbs", "truetv", "food network", "hgtv", "travel channel",
    "autentic",
]
# Cocuk ve yetiskin icerik: hedef kitle 13+ beyaniyla celismesin.
COCUK = ["kids", "child", "cartoon", "junior", "baby", "boomerang", "cocuk", "çocuk",
         "pocoyo", "peppa", "lego", "nick", "disney", "toon"]
YETISKIN = ["adult", "xxx", "erotic", "erotik", "porn", "playboy", "18+", "hustler"]

IP_RE = re.compile(r"^https?://\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}")


def yasak(nm, grp, url):
    """Satir uretime girmesin mi? (True = at)"""
    lo = (nm or "").lower()
    lg = (grp or "").lower()
    if not url or not url.lower().startswith("https://"):
        return "http/boş"
    if IP_RE.match(url):
        return "çıplak IP"
    if "geo-blocked" in lo or "geo blocked" in lo:
        return "ülke engelli"          # yurt dışından açılmaz: kullanıcıya ölü kanal görünür
    for w in YETISKIN:
        if w in lo or w in lg:
            return "yetiskin"
    for w in COCUK:
        if w in lo or w in lg:
            return "çocuk"
    for w in MARKA:
        if w in lo:
            return "marka"
    return None


def temizle(dosya, kuru):
    cc = os.path.basename(dosya)[:-5]
    if cc in DOKUNMA:
        return None
    try:
        data = json.load(io.open(dosya, encoding="utf-8"))
    except Exception as e:
        print("HATA: ayrıştırılamadı", dosya, e)
        return None
    items = data.get("items") or []
    kept, dropped = [], {}
    for it in items:
        if not isinstance(it, dict):
            continue
        nm = it.get("name") or ""
        url = (it.get("url") or "").strip()
        neden = yasak(nm, it.get("group"), url)
        if neden:
            dropped[neden] = dropped.get(neden, 0) + 1
            continue
        kept.append({
            "name": nm,
            "group": it.get("group") or "",
            "logo": "",                      # v10.41: harici logo yok
            "url": url,
            "rights": "public",              # v10.41: yalnız kamuya açık adres
        })
    kept.sort(key=lambda x: x["name"].lower())
    kept = kept[:LIMIT]
    if not kuru:
        data["items"] = kept
        data["updated"] = "2026-12-11T00:00:00Z"
        data["checked"] = len(kept)
        data["filtered"] = True
        with io.open(dosya, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
    return cc, len(items), len(kept), dropped


def main():
    args = [a for a in sys.argv[1:] if a.strip()]
    bilinen = {"--kuru", "--dry-run", "--dry", "-n"}
    bilinmeyen = [a for a in args if a not in bilinen]
    if bilinmeyen:
        print("HATA: bilinmeyen seçenek:", " ".join(bilinmeyen))
        print("      Yalniz rapor için: --kuru   (eski ad: --dry-run)")
        print("      Hiçbir dosya değiştirilmedi.")
        return 2
    kuru = any(a in bilinen for a in args)
    print("kip    :", "YALNIZ RAPOR (dosyaya dokunulmaz)" if kuru else
          "YAZMA (site/public/good/*.json güncellenecek)")
    print("cc    önce  sonra  atılanlar")
    hazir = []
    for f in sorted(glob.glob(os.path.join(GOOD, "*.json"))):
        if os.path.basename(f) == "index.json":
            continue
        r = temizle(f, kuru)
        if not r:
            continue
        cc, before, after, dropped = r
        if after > 0:
            hazir.append((cc, after))
        if before != after:
            print("%-5s %5d %6d  %s" % (cc, before, after,
                                        ", ".join("%s %d" % (k, v) for k, v in sorted(dropped.items()))))
    # index.json: yalnız yeterli kanalı olan ülkeler "hazır" sayılır
    MIN = 5
    kodlar = sorted(cc for cc, n in hazir if n >= MIN)
    if not kuru:
        with io.open(os.path.join(GOOD, "index.json"), "w", encoding="utf-8", newline="\n") as f:
            f.write(json.dumps({"codes": kodlar}, ensure_ascii=False, separators=(",", ":")))
    print("\nhazır ülke:", len(kodlar), "| toplam kanal:",
          sum(n for cc, n in hazir if n >= MIN))
    print("kodlar:", ",".join(kodlar))
    return 0


if __name__ == "__main__":
    sys.exit(main())
