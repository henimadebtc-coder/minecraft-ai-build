"""Render Gallery output. Usage: python3 gallery.py <in.txt> <out.png> [az el scale]"""
import sys, os
import os; PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "tools", "preview"); sys.path.insert(0, PREVIEW)
import mcr
YJ = os.environ.get("YUUSHYA_ASSETS", PREVIEW + "/x/assets")
def resolve(s):
    for alt in s.split("|"):
        ns = alt.split(":")[0]
        if ns == "minecraft": return alt
        name = alt.split(":")[1].split("[")[0]
        if os.path.exists(f"{YJ}/{ns}/blockstates/{name}.json"): return alt
    return s.split("|")[-1]
az = float(sys.argv[3]) if len(sys.argv) > 3 else -35
el = float(sys.argv[4]) if len(sys.argv) > 4 else 30
sc = float(sys.argv[5]) if len(sys.argv) > 5 else 10
blocks = {}
for line in open(sys.argv[1], encoding="utf-8"):
    x, y, z, s = line.split(" ", 3)
    s = resolve(s.strip())
    if s != "minecraft:air": blocks[(int(x), int(y), int(z))] = s
occ = set(blocks)
vis = {p: s for p, s in blocks.items() if not all(n in occ for n in ((p[0]+1,p[1],p[2]),(p[0]-1,p[1],p[2]),(p[0],p[1]+1,p[2]),(p[0],p[1]-1,p[2]),(p[0],p[1],p[2]+1),(p[0],p[1],p[2]-1))) and p[1] >= 62}
mcr.Renderer(az=az, el=el, scale=sc).render(vis, path=sys.argv[2])
print(len(vis))
