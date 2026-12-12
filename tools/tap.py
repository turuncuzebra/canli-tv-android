#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Metne gore dokunma yardimcisi (cihaz testi icin).

Kullanim:
    python tools/tap.py "Uyku"            # icinde "Uyku" gecen ilk ogeye dokun
    python tools/tap.py "Uyku" --desc     # content-desc icinde ara
    python tools/tap.py --list            # ekrandaki yazilari listele
"""
import os
import io
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ADB = os.environ.get("ADB", r"C:/Users/isitm/AppData/Local/Android/Sdk/platform-tools/adb.exe")
DEV = os.environ.get("DEV", "Z5R87DU8V4LBSOVG")


def sh(*args):
    return subprocess.run([ADB, "-s", DEV] + list(args), capture_output=True,
                          text=True, encoding="utf-8", errors="replace").stdout


def dump():
    sh("shell", "uiautomator", "dump", "/sdcard/tap.xml")
    xml = sh("shell", "cat", "/sdcard/tap.xml")
    i = xml.find("<?xml")
    return ET.fromstring(xml[i:])


def center(bounds):
    m = re.match(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", bounds)
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def main():
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except Exception:
        pass
    args = [a for a in sys.argv[1:]]
    if not args or args[0] == "--list":
        root = dump()
        for n in root.iter("node"):
            t = (n.get("text") or "").strip()
            d = (n.get("content-desc") or "").strip()
            if t or d:
                print("%-30s %-30s %s" % (t[:30], d[:30], n.get("bounds")))
        return
    want = args[0]
    use_desc = "--desc" in args
    root = dump()
    for n in root.iter("node"):
        value = n.get("content-desc") if use_desc else n.get("text")
        if value and want.lower() in value.lower():
            x, y = center(n.get("bounds"))
            sh("shell", "input", "tap", str(x), str(y))
            print("dokundu: %s @ %d,%d" % (value.strip()[:40], x, y))
            return
    print("BULUNAMADI:", want)
    sys.exit(1)


if __name__ == "__main__":
    main()
