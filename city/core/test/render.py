"""Render TestRun output: top-down map (top.bin) and 3D views of voxel areas (areaN.bin)."""
import sys, struct, numpy as np, os
from PIL import Image
import os; PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "tools", "preview"); sys.path.insert(0, PREVIEW)
import mcr
OUT = sys.argv[1]
pal = open(OUT + "/palette.txt", encoding="utf-8").read().splitlines()
YJ = os.environ.get("YUUSHYA_ASSETS", PREVIEW + "/x/assets")
def resolve(s):
    for alt in s.split("|"):
        ns = alt.split(":")[0]
        if ns == "minecraft": return alt
        name = alt.split(":")[1].split("[")[0]
        if os.path.exists(f"{YJ}/{ns}/blockstates/{name}.json"): return alt
    return s.split("|")[-1]
pal = [resolve(p) for p in pal]
KW = [("water", (60, 100, 170)), ("cherry_leaves", (236, 170, 196)), ("maple_leaves", (190, 70, 40)), ("spruce_leaves", (50, 80, 50)), ("birch_leaves", (110, 150, 70)),
      ("leaves", (70, 115, 50)), ("grass_block", (100, 145, 62)), ("moss", (88, 118, 48)), ("asphalt", (58, 58, 62)), ("gray_concrete", (62, 64, 68)),
      ("yellow_concrete", (230, 190, 40)), ("white_concrete", (226, 228, 228)), ("smooth_stone", (165, 165, 165)), ("polished_andesite", (135, 138, 136)),
      ("hay", (196, 164, 50)), ("wheat", (200, 180, 80)), ("farmland", (110, 76, 44)), ("dirt_path", (150, 122, 72)), ("gravel", (140, 134, 130)),
      ("glass", (150, 190, 205)), ("deepslate_tile", (54, 54, 58)), ("blackstone", (40, 36, 40)), ("copper", (90, 160, 130)), ("quartz", (234, 228, 222)),
      ("terracotta", (160, 100, 80)), ("red_", (160, 40, 36)), ("spruce", (110, 80, 50)), ("dark_oak", (66, 44, 26)), ("oak", (160, 130, 80)), ("birch", (200, 190, 140)),
      ("light_gray", (160, 160, 160)), ("bricks", (150, 90, 70)), ("stone", (125, 125, 125)), ("sea_lantern", (200, 220, 220)), ("iron", (210, 210, 210))]
def col(n):
    for k, c in KW:
        if k in n: return c
    return (150, 140, 130)
if len(sys.argv) > 2 and sys.argv[2] == "top":
    b = open(OUT + "/top.bin", "rb").read()
    x0, z0, W, L = struct.unpack(">iiii", b[:16])
    a = np.frombuffer(b[16:], ">i2").reshape(L, W, 2)
    ty, tid = a[..., 0].astype(float), a[..., 1]
    lut = np.array([col(p) for p in pal], float)
    img = lut[tid]
    gz, gx = np.gradient(ty)
    img *= np.clip(1 + 0.06 * (-gx - gz), 0.5, 1.5)[..., None]
    sc = float(sys.argv[3]) if len(sys.argv) > 3 else 1
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
    if sc != 1: im = im.resize((int(W * sc), int(L * sc)), Image.LANCZOS)
    im.save(OUT + "/top.png"); print(im.size, x0, z0)
else:
    k = int(sys.argv[2]); az = float(sys.argv[3]) if len(sys.argv) > 3 else -35; el = float(sys.argv[4]) if len(sys.argv) > 4 else 32
    sc = float(sys.argv[5]) if len(sys.argv) > 5 else 6; ymin = int(sys.argv[6]) if len(sys.argv) > 6 else 60
    raw = np.fromfile(OUT + f"/area{k}.bin", dtype=np.dtype([("x", ">i4"), ("y", ">i2"), ("z", ">i4"), ("s", ">i2")]))
    raw = raw[raw["y"] >= ymin]
    occ = set(zip(raw["x"].tolist(), raw["y"].tolist(), raw["z"].tolist()))
    blocks = {}
    for x, y, z, s in zip(raw["x"].tolist(), raw["y"].tolist(), raw["z"].tolist(), raw["s"].tolist()):
        if all(n in occ for n in ((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1))): continue
        blocks[(x, y, z)] = pal[s]
    print(len(blocks))
    mcr.Renderer(az=az, el=el, scale=sc).render(blocks, path=OUT + f"/area{k}.png")
