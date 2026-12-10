# Commons fetcher v2: direct original-file downloads (md5 path) or API search; very slow, 429-aware.
import json, sys, time, subprocess, urllib.parse, os, hashlib
UA = "SchloteDeckBuilder/1.0 (non-commercial school presentation; contact via GitHub)"
OUT, JOBS = sys.argv[1], json.load(open(sys.argv[2]))
GAP = 45
log = open(os.path.join(OUT, "_log2.jsonl"), "a")
def L(**k): log.write(json.dumps(k, ensure_ascii=False) + "\n"); log.flush()
def curl(url, dest=None):
    tmp = dest + ".part" if dest else None
    args = ["curl", "-s", "-A", UA, "-w", "%{http_code}", "-o", tmp or "/dev/stdout", url]
    if not dest: args = ["curl", "-s", "-A", UA, "-w", "\n%{http_code}", url]
    r = subprocess.run(args, capture_output=True)
    out = r.stdout.decode("utf8", "replace")
    code = out.strip().split("\n")[-1][-3:]
    if dest:
        if code == "200": os.replace(tmp, dest)
        elif os.path.exists(tmp): os.remove(tmp)
        return code, None
    return code, out.rsplit("\n", 1)[0]
def patient(url, dest=None):
    wait = 90
    for i in range(8):
        code, body = curl(url, dest)
        if code != "429": return code, body
        L(wait=wait, url=url[:120]); time.sleep(wait); wait = min(wait * 1.6, 600)
    return "429", None
def orig_url(name):
    name = name.replace(" ", "_"); h = hashlib.md5(name.encode()).hexdigest()
    return f"https://upload.wikimedia.org/wikipedia/commons/{h[0]}/{h[:2]}/{urllib.parse.quote(name)}"
for key, spec in JOBS.items():
    if any(f.startswith(key + ".") for f in os.listdir(OUT)): continue
    files = spec.get("files", [])
    done = False
    for f in files:
        ext = os.path.splitext(f)[1].lower()
        code, _ = patient(orig_url(f), os.path.join(OUT, key + ext))
        L(key=key, file=f, code=code); time.sleep(GAP)
        if code == "200": done = True; break
    if done or not spec.get("q"): continue
    p = {"action": "query", "format": "json", "generator": "search", "gsrsearch": spec["q"] + " filetype:bitmap", "gsrnamespace": 6,
         "gsrlimit": 10, "prop": "imageinfo", "iiprop": "url|extmetadata|size|mime"}
    code, txt = patient("https://commons.wikimedia.org/w/api.php?" + urllib.parse.urlencode(p))
    time.sleep(GAP)
    if code != "200": L(key=key, err="api " + code); continue
    pages = sorted(json.loads(txt).get("query", {}).get("pages", {}).values(), key=lambda x: x.get("index", 99))
    cands = []
    for pg in pages:
        ii = (pg.get("imageinfo") or [{}])[0]; md = ii.get("extmetadata", {})
        cands.append({"title": pg["title"], "url": ii.get("url"), "bytes": ii.get("size"), "mime": ii.get("mime"), "w": ii.get("width"), "h": ii.get("height"),
                      "lic": md.get("LicenseShortName", {}).get("value"), "artist": md.get("Artist", {}).get("value", "")[:160]})
    L(key=key, q=spec["q"], cands=cands)
    good = [c for c in cands if c["url"] and c["mime"] in ("image/jpeg", "image/png") and (c["bytes"] or 0) < 15_000_000]
    if good:
        ext = os.path.splitext(good[0]["url"].split("?")[0])[1].lower()
        code, _ = patient(good[0]["url"].split("?")[0], os.path.join(OUT, key + ext)); L(key=key, got=good[0]["title"], code=code); time.sleep(GAP)
print("done")
