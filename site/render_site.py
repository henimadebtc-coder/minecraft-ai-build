"""Previews for gen_site.py output: top-down map (top block colour + hill shading) and
3D renders of chosen areas with the textured renderer. Usage: python3 render_site.py <outdir>"""
import sys, json, numpy as np
from PIL import Image
import os; PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "tools", "preview"); sys.path.insert(0, PREVIEW)
import mcr
OUT = sys.argv[1]
vol = np.load(OUT + "/site_vol.npy", mmap_mode="r")
inv = json.load(open(OUT + "/site_palette.json"))
H, L, W = vol.shape
nz = vol != 0
topy = H - 1 - np.argmax(nz[::-1], axis=0)
topid = np.take_along_axis(np.asarray(vol), topy[None], 0)[0]
KW = [("spruce_leaves", (40, 70, 44)), ("maple_leaves", (196, 70, 40)), ("oak_leaves", (70, 120, 50)), ("slab", (140, 140, 136)), ("water", (64, 110, 170)), ("spruce_leaves", (40, 70, 44)), ("maple_leaves", (196, 70, 40)), ("oak_leaves", (70, 120, 50)),
      ("grass_block", (98, 140, 60)), ("moss", (88, 118, 48)), ("podzol", (96, 70, 40)), ("coarse", (110, 80, 55)),
      ("gravel", (150, 146, 140)), ("concrete_powder", (200, 200, 196)), ("egg_cobble", (170, 166, 156)), ("andesite", (150, 150, 148)),
      ("stone_brick", (122, 122, 118)), ("cobble", (110, 110, 106)), ("dirt_path", (160, 132, 82)), ("black", (30, 30, 34)),
      ("lily", (60, 120, 40)), ("lantern", (230, 200, 120)), ("planks", (120, 90, 60)), ("fern", (80, 120, 50)), ("short_grass", (98, 140, 60)),
      ("stone", (125, 125, 125)), ("tuff", (110, 110, 100)), ("mud", (70, 60, 55)), ("hinoki", (200, 160, 110)), ("tile", (210, 200, 180))]
def col(n):
    for k, c in KW:
        if k in n: return c
    return (160, 150, 130)
lut = np.array([col(n) for n in inv], float)
img = lut[topid]
gz, gx = np.gradient(topy.astype(float))
img *= np.clip(1 + 0.07 * (-gx - gz), 0.55, 1.4)[..., None]
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).resize((W * 3 // 2, L * 3 // 2), Image.NEAREST).save(OUT + "/site_top.png")

def render_area(x0, z0, x1, z1, name, az=-35, el=32, scale=4):
    sub = np.asarray(vol[:, z0:z1, x0:x1])
    s = sub != 0
    exposed = s.copy()
    inner = np.zeros_like(s)
    inner[1:-1, 1:-1, 1:-1] = s[2:, 1:-1, 1:-1] & s[:-2, 1:-1, 1:-1] & s[1:-1, 2:, 1:-1] & s[1:-1, :-2, 1:-1] & s[1:-1, 1:-1, 2:] & s[1:-1, 1:-1, :-2]
    exposed &= ~inner
    ys, zs, xs = np.nonzero(exposed)
    keep = ys > max(0, ys.min() + 0)
    blocks = {(int(x), int(y), int(z)): inv[sub[y, z, x]] for y, z, x in zip(ys, zs, xs) if not inv[sub[y, z, x]].startswith("minecraft:stone") or y > 20}
    mcr.Renderer(az=az, el=el, scale=scale).render(blocks, path=OUT + f"/site_{name}.png")
    print(name, len(blocks))
if len(sys.argv) > 2:
    for spec in sys.argv[2:]:
        n, a, b, c, d = spec.split(",")
        render_area(int(a), int(b), int(c), int(d), n)
