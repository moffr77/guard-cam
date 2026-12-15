#!/usr/bin/env python3
"""يقرأ KV بتاع Worker كاشف اللصوص ويطبع المفاتيح المهمة وآخر قيمها.

الاستخدام: python3 kvcheck.py
"""
import json
import time
import urllib.parse
import urllib.request

ACC = "eb3de8e6d4e09e6f9496a7aa8815eae2"
NS = "7c43dd9f1361405dbef18ce1d88ad3f9"
BASE = "https://api.cloudflare.com/client/v4/accounts/%s/storage/kv/namespaces/%s" % (ACC, NS)
SINCE = 1797347820000  # 2026-12-15 17:57 القاهرة بالتوقيت بالميلي ثانية


def token():
    with open("/home/sandbox/guardcam/.cf_token") as f:
        return f.read().strip()


def api(path):
    req = urllib.request.Request(BASE + path, headers={"Authorization": "Bearer " + token()})
    return urllib.request.urlopen(req, timeout=25).read().decode("utf-8", "replace")


def main():
    raw = json.loads(api("/keys"))
    items = raw.get("result", raw) if isinstance(raw, dict) else raw
    names = [k["name"] if isinstance(k, dict) else str(k) for k in items]
    print("total keys:", len(names))
    for n in sorted(names):
        print(" ", n)
    print("---- values ----")
    for n in sorted(names):
        if n.startswith(("diag:", "rej:", "to:", "v:", "dev:", "email:")):
            val = api("/values/" + urllib.parse.quote(n, safe=""))
            short = val if len(val) < 900 else val[:900] + "…"
            print("==", n, "=>", short)
    print("---- newest ----")
    newest = []
    for n in names:
        if n.startswith(("rej:", "to:")):
            v = api("/values/" + urllib.parse.quote(n, safe="")).strip()
            try:
                ts = int(v)
            except ValueError:
                continue
            newest.append((ts, n))
    for ts, n in sorted(newest, reverse=True)[:8]:
        mark = "جديد" if ts >= SINCE else ""
        print(" ", time.strftime("%Y-%m-%d %H:%M:%S", time.gmtime(ts / 1000.0)), "UTC", n, mark)


if __name__ == "__main__":
    main()
