"""Lista los partidos guardados en la web de FUTWATCH (lectura pública). Uso: python3 partidos.py [AAAA-MM-DD]"""
import json,sys,subprocess,collections
from datetime import datetime
from zoneinfo import ZoneInfo
U="https://firestore.googleapis.com/v1/projects/futwatch-b53a8/databases/(default)/documents/partidos?pageSize=300"
P=[];t=""
while True:
    r=json.loads(subprocess.check_output(["curl","-sS","-m","40","-g",U+("&pageToken="+t if t else "")]))
    if "error" in r: sys.exit(r["error"])
    P+=[json.loads(d["fields"]["datos"]["stringValue"]) for d in r.get("documents",[])]
    t=r.get("nextPageToken")
    if not t: break
P.sort(key=lambda p:p["start"])
f=lambda p:datetime.fromtimestamp(p["start"]/1000,ZoneInfo("Europe/Madrid"))
for n,p in enumerate(P,1):
    if len(sys.argv)>1 and f(p).strftime("%Y-%m-%d")!=sys.argv[1]: continue
    G=p["goals"];m=collections.Counter(g["t"] for g in G)
    dur=f", {round((p['end']-p['start'])/60000)} min" if p.get("end") else ", sin terminar"
    print(f"\nJORNADA {n}: {f(p):%d/%m/%Y %H:%M}, Blanco {m['B']} - Color {m['C']}{dur}")
    for k,e in(("b","Blanco"),("c","Color")):
        print(f"  {e}: "+"; ".join(f"{j} ({sum(g.get('s')==j and not g.get('og') for g in G)}G {sum(g.get('a')==j for g in G)}A)" for j in p[k]))
    for g in G: print("   ",json.dumps(g,ensure_ascii=False))
