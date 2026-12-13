# -*- coding: utf-8 -*-
"""Lint XML raporunu ozetler: seviye, kural, dosya dagilimi.

Kullanim: python tools/lint-ozet.py app/build/reports/lint-results-debug.xml
"""
import collections
import os
import sys
import xml.etree.ElementTree as ET


def main():
    path = sys.argv[1] if len(sys.argv) > 1 else 'app/build/reports/lint-results-debug.xml'
    root = ET.parse(path).getroot()
    sev = collections.Counter()
    rule = collections.Counter()
    files = collections.Counter()
    for iss in root.findall('issue'):
        sev[iss.get('severity')] += 1
        rule[(iss.get('severity'), iss.get('id'))] += 1
        loc = iss.find('location')
        if loc is not None:
            files[os.path.basename(loc.get('file', ''))] += 1
    print('seviye:', dict(sev))
    print('\n-- kural --')
    for (s, i), n in rule.most_common(25):
        print('%-8s %-30s %d' % (s, i, n))
    print('\n-- dosya --')
    for f, n in files.most_common(12):
        print('%-40s %d' % (f, n))


if __name__ == '__main__':
    main()
