# Slow, polite Commons fetcher: resolves search queries via API, downloads a ~1600px thumb.
import json, sys, time, subprocess, urllib.parse, os
UA = "SchloteDeckBuilder/1.0 (non-commercial school presentation)"
OUT = sys.argv[1]; JOBS = json.load(open(sys.argv[2]))
log = open(os.path.join(OUT, "_log.jsonl"), "a")
def get(url, dest=None, tries=6):
    wait = 20
    for i in range(tries):
        args = ["curl", "-s", "-A", UA, "-w", "\n%{http_code}", url]
        if dest: args = ["curl", "-s", "-A", UA, "-o", dest, "-w", "%{http_code}", url]
        r = subprocess.run(args, capture_output=True, text=not dest)
        out = r.stdout if not dest else r.stdout.decode()
        code = out.strip().split("\n")[-1]
        if code == "200":
            return out.rsplit("\n", 1)[0] if not dest else True
        time.sleep(wait); wait = min(wait * 2, 240)
    return None
API = "https://commons.wikimedia.org/w/api.php?"
for key, q in JOBS.items():
    if any(f.startswith(key + ".") for f in os.listdir(OUT)): continue
    p = {"action": "query", "format": "json", "generator": "search", "gsrsearch": q + " filetype:bitmap", "gsrnamespace": 6,
         "gsrlimit": 8, "prop": "imageinfo", "iiprop": "url|extmetadata|size|mime"}
    txt = get(API + urllib.parse.urlencode(p))
    time.sleep(15)
    if not txt: log.write(json.dumps({"key": key, "err": "api"}) + "\n"); log.flush(); continue
    pages = sorted(json.loads(txt).get("query", {}).get("pages", {}).values(), key=lambda x: x.get("index", 99))
    cands = []
    for pg in pages:
        ii = (pg.get("imageinfo") or [{}])[0]; md = ii.get("extmetadata", {})
        cands.append({"title": pg["title"], "url": ii.get("url"), "bytes": ii.get("size"), "mime": ii.get("mime"), "w": ii.get("width"), "h": ii.get("height"),
                      "lic": md.get("LicenseShortName", {}).get("value"), "artist": md.get("Artist", {}).get("value", "")[:200],
                      "date": md.get("DateTimeOriginal", {}).get("value", "")[:80]})
    log.write(json.dumps({"key": key, "q": q, "cands": cands}, ensure_ascii=False) + "\n"); log.flush()
    good = [c for c in cands if c.get("url") and c.get("mime") in ("image/jpeg", "image/png") and (c.get("bytes") or 0) < 12_000_000]
    if good:
        ext = os.path.splitext(good[0]["url"].split("?")[0])[1].lower() or ".jpg"
        ok = get(good[0]["url"], os.path.join(OUT, key + ext))
        time.sleep(15)
print("done")
