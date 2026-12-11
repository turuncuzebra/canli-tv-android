"""Play Console tarafi: test kullanicilari + uygulamanin gercekten acilip acilmadigina dair sinyaller.

1) alpha kanalindaki tester listesi (kimler tanimli)
2) Play Developer Reporting API: cokme/ANR oranlari — bu metrikler yalnizca uygulama
   acildiysa olusur, dolayisiyla "test edildi mi" sorusuna dolayli kanit verir.
3) Surum bazinda (versionCode) ayrim.

Kullanim:  python tools/play-stats.py
"""

import json
import os
import sys

from google.oauth2 import service_account
from googleapiclient.discovery import build

HERE = os.path.dirname(os.path.abspath(__file__))
SA = os.path.join(HERE, "..", "site", ".secrets", "play-service-account.json")
PKG = "com.cengiz.canlitv"

SCOPE_PUBLISHER = "https://www.googleapis.com/auth/androidpublisher"
SCOPE_REPORTING = "https://www.googleapis.com/auth/playdeveloperreporting"


def testers():
    creds = service_account.Credentials.from_service_account_file(SA, scopes=[SCOPE_PUBLISHER])
    svc = build("androidpublisher", "v3", credentials=creds, cache_discovery=False)
    edit = svc.edits().insert(packageName=PKG, body={}).execute()
    eid = edit["id"]
    out = {}
    for track in ("alpha", "beta", "production", "internal"):
        try:
            t = svc.edits().testers().get(packageName=PKG, editId=eid, track=track).execute()
            out[track] = t.get("googleGroups") or t.get("googlePlusCommunities") or t
        except Exception as e:
            out[track] = "hata: %s" % str(e)[:120]
    svc.edits().delete(packageName=PKG, editId=eid).execute()
    return out


def vitals(days=14):
    """Son N gun icin cokme/ANR metrikleri (surum bazinda)."""
    import datetime

    import google.auth.transport.requests as gt

    creds = service_account.Credentials.from_service_account_file(SA, scopes=[SCOPE_REPORTING])
    s = gt.AuthorizedSession(creds)
    end = datetime.date.today()
    start = end - datetime.timedelta(days=days)
    base = {
        "timelineSpec": {
            "aggregationPeriod": "DAILY",
            "startTime": {"year": start.year, "month": start.month, "day": start.day},
            "endTime": {"year": end.year, "month": end.month, "day": end.day},
        },
        "dimensions": ["versionCode"],
        "pageSize": 100,
    }
    res = {}
    for name, metrics in (
        ("crashRate", ["crashRate", "distinctUsers"]),
        ("anrRate", ["anrRate", "distinctUsers"]),
    ):
        body = dict(base, metrics=metrics)
        url = ("https://playdeveloperreporting.googleapis.com/v1beta1/apps/%s/%sMetricSet:query"
               % (PKG, name))
        try:
            r = s.post(url, json=body, timeout=60)
            res[name] = r.json() if r.status_code == 200 else "HTTP %s: %s" % (r.status_code, r.text[:300])
        except Exception as e:
            res[name] = "hata: %s" % str(e)[:300]
    return res


def main():
    print("== TESTER LISTESI ==")
    try:
        print(json.dumps(testers(), ensure_ascii=False, indent=2))
    except Exception as e:
        print("hata:", e)

    print("\n== VITALS (cokme/ANR) ==")
    v = vitals()
    for k, val in v.items():
        print("--", k)
        if isinstance(val, str):
            print("  ", val)
            continue
        rows = val.get("rows", [])
        if not rows:
            print("   kayit yok (uygulama bu aralikta acilmamis olabilir)")
        for row in rows[:40]:
            dims = row.get("dimensions", [])
            mets = {m["metric"]: m.get("decimalValue", m.get("int64Value"))
                    for m in row.get("metrics", [])}
            print("   ", dims, mets)


if __name__ == "__main__":
    main()
