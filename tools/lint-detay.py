# -*- coding: utf-8 -*-
"""Belirli lint kurallarinin ayrintisini yazar.

Kullanim: python tools/lint-detay.py <xml> KURAL1 KURAL2 ...
"""
import sys
import xml.etree.ElementTree as ET


def main():
    path = sys.argv[1]
    want = set(sys.argv[2:])
    root = ET.parse(path).getroot()
    for iss in root.findall('issue'):
        if want and iss.get('id') not in want:
            continue
        loc = iss.find('location')
        where = ''
        if loc is not None:
            f = loc.get('file', '')
            f = f.split('CANLI-TV-APP')[-1].replace('/', '\\')
            where = '%s:%s' % (f, loc.get('line', ''))
        print('%-8s %-28s %s' % (iss.get('severity'), iss.get('id'), where))
        print('   ', (iss.get('message') or '')[:200])


if __name__ == '__main__':
    main()
