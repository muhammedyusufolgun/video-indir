import concurrent.futures, json, pathlib, subprocess, sys
sources=json.loads(pathlib.Path("ci/cc0-sources.json").read_text())
engine=sys.argv[1]
def verify(item):
    try:
        result=subprocess.run([sys.executable,engine,"--simulate","--no-playlist","--no-plugin-dirs","--no-remote-components","--socket-timeout","15","--retries","1","--user-agent","VideoIndir/1.3 (https://github.com/muhammedyusufolgun/video-indir)","--print","%(id)s %(ext)s %(resolution)s",item["url"]],capture_output=True,text=True,timeout=35)
        return item["title"], result.returncode==0, (result.stdout+result.stderr).strip()
    except Exception as exc:
        return item["title"], False,str(exc)
with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
    results=list(pool.map(verify,sources))
for title,ok,detail in results:
    print(("PASS" if ok else "FAIL"),title,detail)
if not all(ok for _,ok,_ in results):
    raise SystemExit(1)
