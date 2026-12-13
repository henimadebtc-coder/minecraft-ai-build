"""Renders the site master plan (aman_kyoto_site.json) as a top-down blueprint PNG.
Terrace heights are derived from the nearest building/garden, so retaining walls appear
where neighbouring areas sit on different levels. Usage: python3 render_blueprint.py [out.png]"""
import json, sys, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))
plan = json.load(open(os.path.join(HERE, "aman_kyoto_site.json"), encoding="utf-8"))
W, L = plan["size"]
S = 1.5                                   # pixels per block
FONT = "/usr/share/fonts/opentype/noto/NotoSansCJK-Medium.ttc"
f_big, f_mid, f_small = (ImageFont.truetype(FONT, n, index=2) for n in (30, 17, 13))   # index 2 = SC

def rect(b):
    (cx, cz), (lx, lz) = b["c"], b["size"]
    if b.get("rot") == 90:
        lx, lz = lz, lx
    return cx - lx / 2, cz - lz / 2, cx + lx / 2, cz + lz / 2

# ---------------------------------------------------------------- terrace levels (nearest feature)
lab = Image.new("I", (W, L), 0)
d = ImageDraw.Draw(lab)
levels = [0]
for b in plan["buildings"]:
    levels.append(b["level"]); d.rectangle(rect(b), fill=len(levels) - 1)
for g in plan["gardens"]:
    levels.append(g["level"]); d.polygon([tuple(p) for p in g["poly"]], fill=len(levels) - 1)
for r in plan["roads"][:1]:                                   # main road sits on the lowest terrace near the entrance
    levels.append(0); d.line([tuple(p) for p in r["pts"][:3]], fill=len(levels) - 1, width=10)
lab = np.array(lab)
_, (iy, ix) = ndimage.distance_transform_edt(lab == 0, return_indices=True)
lvl = np.array(levels)[lab[iy, ix]].astype(float)

feat = Image.new("L", (W, L), 0)                               # site = everything within forest_margin of a feature
fd = ImageDraw.Draw(feat)
for b in plan["buildings"]: fd.rectangle(rect(b), fill=255)
for g in plan["gardens"]: fd.polygon([tuple(p) for p in g["poly"]], fill=255)
for r in plan["roads"]: fd.line([tuple(p) for p in r["pts"]], fill=255, width=r["w"])
inside = ndimage.distance_transform_edt(np.array(feat) == 0) <= plan.get("forest_margin", 40)
stream = Image.new("L", (W, L), 0)
ImageDraw.Draw(stream).line([tuple(p) for p in plan["stream"]["pts"]], fill=255, width=plan["stream"]["w"])
stream = np.array(stream) > 0

# ---------------------------------------------------------------- base raster (1 px per block, scaled later)
TERRACE = {0: (222, 216, 196), 5: (216, 214, 188), 10: (208, 212, 180), 15: (200, 208, 172), 20: (192, 204, 164), 28: (184, 198, 158)}
img = np.zeros((L, W, 3), np.uint8)
img[:] = (46, 74, 50)                                         # forest
rng = np.random.default_rng(3)
img[rng.random((L, W)) < 0.25] = (58, 90, 58)
for k, col in TERRACE.items():
    img[inside & (lvl == k)] = col
edge = inside & ((np.diff(lvl, axis=0, prepend=lvl[:1]) != 0) | (np.diff(lvl, axis=1, prepend=lvl[:, :1]) != 0))
img[ndimage.binary_dilation(edge, iterations=1)] = (120, 112, 96)     # retaining walls
img[stream] = (92, 140, 176)
base = Image.fromarray(img).resize((int(W * S), int(L * S)), Image.NEAREST)
dr = ImageDraw.Draw(base)
P = lambda p: (p[0] * S, p[1] * S)

for r in plan["roads"]:
    pts = [P(p) for p in r["pts"]]
    dr.line(pts, fill=(150, 132, 100), width=int(r["w"] * S) + 4, joint="curve")
    dr.line(pts, fill=(232, 214, 168), width=int(r["w"] * S), joint="curve")

GCOL = {"lawn+boulders": (150, 184, 112), "maple terrace": (196, 120, 80), "raked gravel": (214, 210, 200),
        "pond": (110, 160, 190), "statue": (150, 150, 150), "gravel court": (226, 222, 210)}
for g in plan["gardens"]:
    dr.polygon([P(p) for p in g["poly"]], fill=GCOL[g["kind"]], outline=(90, 90, 80))
for g in plan["gardens"]:
    xs = [p[0] for p in g["poly"]]; zs = [p[1] for p in g["poly"]]
    cx, cz = sum(xs) / len(xs), sum(zs) / len(zs)
    dr.text(P((cx, cz)), g["zh"], font=f_small, fill=(40, 46, 34), anchor="mm")

for b in plan["buildings"]:
    x0, z0, x1, z1 = rect(b)
    col = (226, 218, 196) if b.get("open") else (38, 38, 42)
    dr.rectangle([P((x0, z0)), P((x1, z1))], fill=col, outline=(200, 170, 110) if b.get("built") else (12, 12, 14), width=3 if b.get("built") else 1)
    if b.get("units"):
        uw = (x1 - x0) / b["units"]
        for i in range(1, b["units"]):
            dr.line([P((x0 + i * uw, z0)), P((x0 + i * uw, z1))], fill=(90, 90, 96), width=1)
    cx, cz = b["c"]
    tcol = (40, 40, 40) if b.get("open") else (240, 236, 226)
    lx, lz = (b["size"] if b.get("rot") != 90 else b["size"][::-1])
    if lx * S > 90:
        dr.text(P((cx, cz)), b["zh"], font=f_mid, fill=tcol, anchor="mm")
        dr.text((cx * S, z1 * S + 9), f"{b['size'][0]}×{b['size'][1]} · {b['floors']}层 · +{b['level']}", font=f_small, fill=(30, 34, 28), anchor="mm")
    else:
        dr.text((cx * S, z0 * S - 12), b["zh"], font=f_mid, fill=(24, 28, 22), anchor="mm")
        dr.text((cx * S, z1 * S + 9), f"{b['size'][0]}×{b['size'][1]} · +{b['level']}", font=f_small, fill=(30, 34, 28), anchor="mm")

for (x, z, t) in [(16, 520, "入口"), (380, 440, "溪流"), (150, 70, "往天峰")]:
    dr.text(P((x, z)), t, font=f_mid, fill=(250, 250, 244), anchor="lm")

# title, legend, north arrow, scale bar
dr.rectangle([16, 14, 760, 98], fill=(34, 52, 38))
dr.text((30, 24), "安缦京都 · 园区总图 v2（游戏比例，单位：方块）", font=f_big, fill=(250, 250, 244))
dr.text((30, 66), "地块约 1060×590 方块，建筑共 14 栋；金框 = 已建成的建筑；数字 +N = 所在台地高度", font=f_mid, fill=(232, 236, 224))
lx0, ly0 = int(W * S) - 330, int(L * S) - 250
dr.rectangle([lx0, ly0, lx0 + 300, ly0 + 228], fill=(250, 248, 240), outline=(90, 90, 80))
y = ly0 + 14
for k, col in TERRACE.items():
    dr.rectangle([lx0 + 14, y, lx0 + 38, y + 16], fill=col, outline=(120, 112, 96))
    dr.text((lx0 + 48, y + 8), f"台地 +{k}：{plan['terraces'][str(k)]}", font=f_small, fill=(30, 30, 30), anchor="lm")
    y += 24
dr.line([lx0 + 14, y + 10, lx0 + 38, y + 10], fill=(120, 112, 96), width=3)
dr.text((lx0 + 48, y + 10), "挡土石墙 / 台阶", font=f_small, fill=(30, 30, 30), anchor="lm")
y += 24
dr.rectangle([lx0 + 14, y + 2, lx0 + 38, y + 18], fill=(92, 140, 176))
dr.text((lx0 + 48, y + 10), "溪流", font=f_small, fill=(30, 30, 30), anchor="lm")
nx, ny = int(W * S) - 70, 60
dr.polygon([(nx, ny - 30), (nx - 12, ny + 10), (nx + 12, ny + 10)], fill=(250, 250, 244))
dr.text((nx, ny + 26), "北", font=f_mid, fill=(250, 250, 244), anchor="mm")
sx, sy = 40, int(L * S) - 40
dr.rectangle([sx, sy, sx + 100 * S, sy + 8], fill=(250, 250, 244))
dr.text((sx + 50 * S, sy - 14), "100 方块", font=f_small, fill=(250, 250, 244), anchor="mm")

out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "aman_kyoto_blueprint_v2.png")
base.save(out)
print("saved", out, base.size)
