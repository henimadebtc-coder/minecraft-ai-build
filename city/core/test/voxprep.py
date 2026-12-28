"""palette.txt -> palette.bin for vox.c: every block state as up to 12 coloured boxes plus light level.
Usage: python3 voxprep.py <dir with palette.txt>"""
import sys, os, struct, json
import os; PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "tools", "preview"); sys.path.insert(0, PREVIEW)
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import vanilla_colors as vc
try: import mcr                      # reads real Yuushya models; without that jar the vanilla fallbacks are shown
except ImportError: mcr = None
A = os.environ.get("YUUSHYA_ASSETS", PREVIEW + "/x/assets")
AB = PREVIEW + "/../../mod/src/main/resources/assets"
MOD = {"mekanism": (92, 104, 110), "mekanismgenerators": (110, 120, 126)}
def exists(ns, n): return ns in MOD and "MEK" in os.environ or mcr is not None and os.path.exists(f"{A}/{ns}/blockstates/{n}.json")
def resolve(s):
    if s.startswith("?"): m, _, r = s[1:].partition("?"); return r.split("|")[0 if exists(m, "") else 1]
    for alt in s.split("|"):
        ns, rest = alt.split(":", 1)
        if ns in ("minecraft", "amancity") or exists(ns, rest.split("[")[0]): return alt
    return s.split("|")[-1]
LIGHT = {"sea_lantern": 15, "glowstone": 15, "shroomlight": 15, "lantern": 15, "soul_lantern": 10, "campfire": 15, "torch": 14, "wall_torch": 14, "end_rod": 14, "redstone_lamp": 15, "froglight": 15, "candle": 9,
         "jack_o_lantern": 15, "redstone_torch": 7, "magma_block": 3, "beacon": 15}
GLOW = {"sea_lantern": (235, 245, 240), "glowstone": (255, 224, 150), "shroomlight": (255, 190, 110), "lantern": (255, 206, 120)}
FULL = [(0, 0, 0, 16, 16, 16)]
def shape(n, p):
    if n.endswith("_slab"): return FULL if p.get("type") == "double" else [(0, 8, 0, 16, 16, 16)] if p.get("type") == "top" else [(0, 0, 0, 16, 8, 16)]
    if n.endswith("_stairs"):
        top = p.get("half") == "top"; b = [(0, 8, 0, 16, 16, 16)] if top else [(0, 0, 0, 16, 8, 16)]
        y0, y1 = (0, 8) if top else (8, 16)
        return b + [{"north": (0, y0, 0, 16, y1, 8), "south": (0, y0, 8, 16, y1, 16), "west": (0, y0, 0, 8, y1, 16), "east": (8, y0, 0, 16, y1, 16)}[p.get("facing", "north")]]
    if n.endswith("_fence") or n.endswith("_wall") and "torch" not in n:
        w = 2 if n.endswith("_fence") else 4; b = [(8 - w, 0, 8 - w, 8 + w, 16, 8 + w)]
        for d, q in (("north", (7, 6, 0, 9, 15, 8)), ("south", (7, 6, 8, 9, 15, 16)), ("west", (0, 6, 7, 8, 15, 9)), ("east", (8, 6, 7, 16, 15, 9))):
            if p.get(d) in ("true", "low", "tall"): b.append(q)
        return b
    if n.endswith("_pane") or n == "iron_bars":
        b = [(7, 0, 7, 9, 16, 9)]
        for d, q in (("north", (7, 0, 0, 9, 16, 8)), ("south", (7, 0, 8, 9, 16, 16)), ("west", (0, 0, 7, 8, 16, 9)), ("east", (8, 0, 7, 16, 16, 9))):
            if p.get(d) == "true": b.append(q)
        return b
    if n.endswith("_trapdoor"):
        if p.get("open") == "true": return [{"north": (0, 0, 13, 16, 16, 16), "south": (0, 0, 0, 16, 16, 3), "west": (13, 0, 0, 16, 16, 16), "east": (0, 0, 0, 3, 16, 16)}[p.get("facing", "north")]]
        return [(0, 13, 0, 16, 16, 16)] if p.get("half") == "top" else [(0, 0, 0, 16, 3, 16)]
    if n.endswith("_door"): return [{"north": (0, 0, 13, 16, 16, 16), "south": (0, 0, 0, 16, 16, 3), "west": (13, 0, 0, 16, 16, 16), "east": (0, 0, 0, 3, 16, 16)}[p.get("facing", "north")]]
    if n == "campfire": return [(0, 0, 0, 16, 7, 16)]
    if n.endswith("_carpet") or "pressure_plate" in n or n.endswith("rail") or n == "lily_pad" or n == "redstone_wire": return [(0, 0, 0, 16, 1, 16)]
    if n.endswith("_bed"): return [(0, 3, 0, 16, 9, 16)]
    if "lantern" in n and n != "sea_lantern" and "jack" not in n: return [(5, 1, 5, 11, 9, 11)]
    if n in ("chain", "lightning_rod", "end_rod") or n.endswith("candle"): return [(6.5, 0, 6.5, 9.5, 16, 9.5)]
    if n.startswith("potted_") or n == "flower_pot": return [(5, 0, 5, 11, 6, 11), (6, 6, 6, 10, 14, 10)]
    if n.endswith("_button") or n.endswith("_sign") or n.endswith("_banner") or n == "ladder": return [{"north": (0, 2, 14, 16, 14, 16), "south": (0, 2, 0, 16, 14, 2), "west": (14, 2, 0, 16, 14, 16), "east": (0, 2, 0, 2, 14, 16)}.get(p.get("facing"), (1, 0, 7, 15, 16, 9))]
    if n in ("bamboo",): return [(6, 0, 6, 10, 16, 10)]
    if n in ("grass", "short_grass", "fern", "wheat", "poppy", "dandelion", "cornflower", "oxeye_daisy", "allium", "torch", "carrots", "potatoes"): return [(5, 0, 5, 11, 10, 11)]
    if n == "farmland" or n == "dirt_path": return [(0, 0, 0, 16, 15, 16)]
    if n == "snow": return [(0, 0, 0, 16, 2 * int(p.get("layers", 1)), 16)]
    if n in ("bell", "flower_pot", "cauldron", "campfire", "lectern", "brewing_stand", "grindstone", "stonecutter", "decorated_pot"): return [(2, 0, 2, 14, 12, 14)]
    if n == "enchanting_table": return [(0, 0, 0, 16, 12, 16)]
    if n == "water": return [(0, 0, 0, 16, 14, 16)]
    return FULL
def rot(b, q):
    x0, y0, z0, x1, y1, z1 = b
    for _ in range(q % 4): x0, z0, x1, z1 = 16 - z1, x0, 16 - z0, x1
    return (x0, y0, z0, x1, y1, z1)
OUT = sys.argv[1]
pal = open(OUT + "/palette.txt", encoding="utf-8").read().splitlines()
unknown = set()
with open(OUT + "/palette.bin", "wb") as f:
    f.write(struct.pack("<i", len(pal)))
    for s in pal:
        s = resolve(s); bid, _, ps = s.partition("["); ns, n = bid.split(":")
        p = dict(kv.split("=") for kv in ps.rstrip("]").split(",")) if ps else {}
        boxes = []; light = 0
        if n.endswith("air"): pass
        elif ns == "minecraft":
            c = vc.lookup(n)
            if c is None: unknown.add(n); c = (150, 140, 130)
            key = n
            light = next((v for k, v in LIGHT.items() if k == n or (n.endswith(k) and k in ("froglight", "candle"))), 0)
            if n == "redstone_lamp" and p.get("lit") != "true": light = 0
            if n.endswith("candle") and p.get("lit") != "true": light = 0
            if n in GLOW: c = GLOW[n]
            kind = 1 if ("glass" in n and "tinted" not in n) else 2 if n == "water" else 3 if n.endswith("leaves") else 0
            boxes = [(b, c, kind) for b in shape(n, p)]
        elif ns == "amancity":
            if n == "lift_door": boxes = [((0, 0, 7, 16, 16, 9) if p.get("facing") in ("north", "south") else (7, 0, 0, 9, 16, 16), (176, 184, 190), 0)]
            elif n == "lift_call": boxes = [((5, 3, 5, 11, 13, 11), (240, 170, 60), 0)]; light = 6
            elif n == "lift_shaft": boxes = []
            else: boxes = [(FULL[0], (90, 200, 230), 0)]; light = 9
        elif ns in MOD: boxes = [(FULL[0], (90, 160, 90) if "glass" in n else (60, 200, 90) if "fuel" in n or "coil" in n else MOD[ns], 1 if "glass" in n else 0)]
        else:
            if n in ("oriental_lantern", "road_light", "street_light", "cove_light", "hinoki_lamp_niche"): light = 13
            if n.startswith(("sign_", "traffic")): light = 9
            for els, tx, xr, yr in mcr.state_models(s):
                els = sorted(els, key=lambda e: -((e["to"][0]-e["from"][0])*(e["to"][1]-e["from"][1]) + (e["to"][2]-e["from"][2])*(e["to"][1]-e["from"][1]) + (e["to"][0]-e["from"][0])*(e["to"][2]-e["from"][2])))
                for e in els[:12 - len(boxes)]:
                    cs = []; al = []
                    for fc in e["faces"].values():
                        t = fc["texture"]; t = tx.get(t[1:]) if t.startswith("#") else t
                        if not t: continue
                        a = mcr.texture(t); m = a[..., 3] > .3
                        if m.any(): cs.append(a[..., :3][m].mean(0) * 255); al.append(m.mean())
                    if not cs: continue
                    c = sum(cs) / len(cs)
                    b = [max(0, min(16, v)) for v in e["from"]] + [max(0, min(16, v)) for v in e["to"]]
                    for i in range(3):
                        if b[i + 3] - b[i] < .6: b[i + 3] = min(16, b[i] + .6); b[i] = b[i + 3] - .6
                    boxes.append((rot(b, yr // 90), tuple(c), 3 if "leaves" in n or "sakura" in n or sum(al) / len(al) < .6 else 0))
        f.write(struct.pack("<ii", len(boxes), light))
        for b, c, k in boxes[:12]: f.write(struct.pack("<9f i", *[v / 16 for v in b], *[v / 255 for v in c], k))
if unknown: print("no colour for:", sorted(unknown))
