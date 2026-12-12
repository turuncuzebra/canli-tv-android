#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Ulke listelerindeki olu (kirik) yayinlari bulur, mumkunse tamir eder.

Kullanim:
    python tools/scan-good.py                # tarama + rapor (dosya degismez)
    python tools/scan-good.py --write        # olu kanallari listeden cikarir, raporu yazar
    python tools/scan-good.py --only tr,az    # yalniz bazi ulkeler

Ne yapar:
  1) site/public/good/*.json icindeki her yayin adresi denenir (8 sn sinir).
  2) Ayni adli baska bir listede CANLI adres varsa, kirik adres onunla degistirilir ("tamir").
  3) Tamir edilemeyen "olu" kayitlar listeden cikarilir (--write ile).
  4) Rapor: _tmp/kirik-linkler.json + ekrana ozet.

Not: Yayinci 403/404 verdiyse "olu" sayilir. Ag hatasi (timeout, DNS) "belirsiz" sayilir
ve kayit SILINMEZ; boylece gecici kesinti kanal kaybina yol acmaz.
"""
import argparse
import glob
import io
import json
import os
import socket
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

try:
    sys.stdout.reconfigure(encoding="utf-8")
except Exception:
    pass

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GOOD = os.path.join(ROOT, "site", "public", "good")
REPORT = os.path.join(ROOT, "_tmp", "kirik-linkler.json")
UA = ("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) "
      "Chrome/124.0 Mobile Safari/537.36")
TIMEOUT = 8.0

# Durumlar
OK = "canli"
DEAD = "olu"          # yayinci reddetti: 403/404/410/451, 5xx tekrarli
GONE = "yok"          # DNS/baglanti yok
UNSURE = "belirsiz"   # timeout, SSL hatasi — silinmez


def probe(url):
    """(durum, ayrinti) dondurur."""
    if not url or not url.lower().startswith(("http://", "https://")):
        return UNSURE, "adres yok"
    req = urllib.request.Request(url, headers={
        "User-Agent": UA,
        "Accept": "*/*",
        "Range": "bytes=0-2047",
    })
    try:
        with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
            body = r.read(2048)
            ctype = (r.headers.get("Content-Type") or "").lower()
            code = r.getcode()
            if code in (200, 206):
                if ".m3u8" in url.lower():
                    if b"#EXTM3U" in body[:600] or "mpegurl" in ctype:
                        return OK, "m3u8"
                    return DEAD, "m3u8 degil"
                return OK, ctype[:40] or "veri"
            return DEAD, "HTTP %s" % code
    except urllib.error.HTTPError as e:
        if e.code in (401, 403, 404, 410, 451):
            return DEAD, "HTTP %s" % e.code
        if e.code in (500, 502, 503, 504):
            return DEAD, "HTTP %s" % e.code
        return UNSURE, "HTTP %s" % e.code
    except urllib.error.URLError as e:
        reason = str(getattr(e, "reason", e))
        if isinstance(getattr(e, "reason", None), socket.gaierror):
            return GONE, "DNS yok"
        if "timed out" in reason.lower() or "timeout" in reason.lower():
            return UNSURE, "zaman asimi"
        return GONE, reason[:40]
    except Exception as e:
        name = type(e).__name__
        if "Timeout" in name:
            return UNSURE, "zaman asimi"
        if "SSL" in name or "Certificate" in name:
            return UNSURE, "sertifika"
        return UNSURE, name


IPTV_ORG = "https://iptv-org.github.io/iptv/countries/%s.m3u"


def iptv_org_map(cc):
    """iptv-org ulke listesini indirir: {normal ad: [adres...]}."""
    out = {}
    try:
        req = urllib.request.Request(IPTV_ORG % cc, headers={"User-Agent": UA})
        raw = urllib.request.urlopen(req, timeout=25).read().decode("utf-8", "replace")
    except Exception as e:
        print("  iptv-org yok (%s): %s" % (cc, type(e).__name__))
        return out
    name = None
    for line in raw.splitlines():
        line = line.strip()
        if line.startswith("#EXTINF"):
            name = line.split(",", 1)[-1].strip()
        elif line.startswith("http") and name:
            out.setdefault(norm(name), []).append(line)
            name = None
    return out


def norm(name):
    n = (name or "").strip().lower()
    for ch in "ıi̇":
        n = n.replace(ch, "i")
    for ch in "şsğgüuöoçc":
        n = n.replace(ch, ch)
    n = n.replace("hd", "").replace("fhd", "").replace("canlı", "canli")
    return " ".join(n.split())


def load_lists(only=None):
    out = {}
    for p in sorted(glob.glob(os.path.join(GOOD, "*.json"))):
        cc = os.path.splitext(os.path.basename(p))[0]
        if only and cc not in only:
            continue
        try:
            d = json.load(io.open(p, encoding="utf-8"))
        except Exception as e:
            print("OKUNAMADI", p, e)
            continue
        out[cc] = d
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--only", default="")
    ap.add_argument("--workers", type=int, default=24)
    a = ap.parse_args()
    only = set(x.strip() for x in a.only.split(",") if x.strip()) or None

    lists = load_lists(only)
    urls = []
    seen = set()
    for d in lists.values():
        for it in d.get("items", []):
            u = it.get("url")
            if u and u not in seen:
                seen.add(u)
                urls.append(u)
    print("liste: %d   adres: %d   basliyor..." % (len(lists), len(urls)))
    t0 = time.time()
    result = {}
    with ThreadPoolExecutor(max_workers=a.workers) as ex:
        for u, (st, why) in zip(urls, ex.map(probe, urls)):
            result[u] = [st, why]
    print("tarama bitti: %.0f sn" % (time.time() - t0))

    # Ad → canli adres havuzu (tamir icin)
    pool = {}
    for d in lists.values():
        for it in d.get("items", []):
            st = result.get(it.get("url"), [UNSURE])[0]
            if st == OK:
                pool.setdefault(norm(it.get("name")), it["url"])

    report = {"tarih": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
              "liste": {}, "toplam": len(urls)}
    tot = {OK: 0, DEAD: 0, GONE: 0, UNSURE: 0}
    for cc, d in lists.items():
        items = d.get("items", [])
        kirik, tamir, fixmap = [], [], {}
        for it in items:
            u = it.get("url")
            st, why = result.get(u, [UNSURE, ""])
            tot[st] = tot.get(st, 0) + 1
            if st == OK:
                continue
            alt = pool.get(norm(it.get("name")))
            if alt and alt != u:
                fixmap[u] = alt
                tamir.append({"name": it.get("name"), "eski": u, "yeni": alt, "kaynak": "baska liste"})
            else:
                kirik.append({"name": it.get("name"), "url": u, "durum": st, "neden": why})

        # 3. adim: iptv-org listesinde ayni adla CANLI bir adres var mi? (tamir)
        if kirik:
            m = iptv_org_map(cc)
            for k in list(kirik):
                fixed = None
                for cu in m.get(norm(k["name"]), [])[:8]:
                    if cu == k["url"]:
                        continue
                    if cu not in result:
                        result[cu] = list(probe(cu))
                    if result[cu][0] == OK:
                        fixed = cu
                        break
                if fixed:
                    fixmap[k["url"]] = fixed
                    tamir.append({"name": k["name"], "eski": k["url"], "yeni": fixed,
                                  "kaynak": "iptv-org"})
                    kirik.remove(k)

        kalan = []
        for it in items:
            u = it.get("url")
            if u in fixmap:
                it2 = dict(it)
                it2["url"] = fixmap[u]
                it2["tamir"] = u
                kalan.append(it2)
            elif result.get(u, [UNSURE])[0] == OK:
                kalan.append(it)
        report["liste"][cc] = {"kirik": kirik, "tamir": tamir}
        if a.write:
            d["items"] = kalan
            d["checked"] = True
            d["updated"] = report["tarih"]
            io.open(os.path.join(GOOD, cc + ".json"), "w", encoding="utf-8",
                    newline="\n").write(json.dumps(d, ensure_ascii=False, indent=1) + "\n")
        print("%-5s toplam %3d  olu %3d  tamir %2d  kalan %3d"
              % (cc, len(items), len(kirik), len(tamir), len(kalan)))

    os.makedirs(os.path.dirname(REPORT), exist_ok=True)
    io.open(REPORT, "w", encoding="utf-8", newline="\n").write(
        json.dumps(report, ensure_ascii=False, indent=1) + "\n")
    print("\ncanli %d | olu %d | yok %d | belirsiz %d" %
          (tot.get(OK, 0), tot.get(DEAD, 0), tot.get(GONE, 0), tot.get(UNSURE, 0)))
    print("rapor:", REPORT)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("iptal")
