"""Top-down map from scan_world.py output: colour = top block (Yuushya textures averaged when available),
shaded by terrain slope.  Usage: python3 render_map.py <scan_dir> <out.png> [x0 z0 x1 z1 scale]"""
import sys, json, numpy as np
from PIL import Image
import os; PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "tools", "preview"); sys.path.insert(0, PREVIEW)
import mcr
d = json.load(open(sys.argv[1] + "/blocks.json"))
s = np.load(sys.argv[1] + "/surface.npz")
top, hgt = s["top"], s["height"].astype(float)
names = {int(k): v for k, v in d["names"].items()}
KW = [("water", (64, 100, 170)), ("grass_block", (100, 140, 62)), ("short_grass", (100, 140, 62)), ("tall_grass", (100, 140, 62)),
      ("leaves", (60, 104, 44)), ("dirt_path", (160, 132, 82)), ("farmland", (110, 76, 44)), ("wheat", (190, 170, 80)),
      ("dirt", (124, 90, 60)), ("sand", (214, 200, 150)), ("gravel", (140, 136, 130)), ("stone", (122, 122, 122)),
      ("snow", (240, 244, 248)), ("planks", (150, 116, 70)), ("log", (100, 78, 50)), ("wood", (100, 78, 50)), ("hay", (200, 170, 60)),
      ("asphalt", (60, 60, 64)), ("concrete", (170, 170, 170)), ("quartz", (232, 228, 222)), ("terracotta", (160, 100, 80)),
      ("wool", (220, 220, 220)), ("glass", (180, 210, 220)), ("rail", (110, 100, 90)), ("fern", (90, 130, 60)), ("flower", (200, 180, 90)),
      ("moss", (90, 112, 50)), ("podzol", (100, 70, 40)), ("coarse", (110, 80, 55)), ("mud", (70, 60, 55)), ("clay", (150, 150, 165))]
def colour(n):
    if n.startswith("yuushya:"):
        try:
            ms = mcr.state_models(n)
            for els, tx, _, _ in ms:
                for e in els:
                    f = e["faces"].get("up") or next(iter(e["faces"].values()))
                    t = f["texture"]; t = tx.get(t[1:]) if t.startswith("#") else t
                    if t and t.startswith("yuushya:"):
                        a = mcr.texture(t); m = a[..., 3] > 0.5
                        if m.any(): return tuple(int(v) for v in (a[..., :3][m].mean(0) * 255))
        except Exception:
            pass
    for k, c in KW:
        if k in n: return c
    return (150, 140, 120)
lut = np.zeros((max(names) + 2, 3), np.uint8)
for i, n in names.items():
    lut[i] = colour(n)
img = lut[np.where(top >= 0, top, len(lut) - 1)].astype(float)
img[top < 0] = (20, 20, 24)
gz, gx = np.gradient(np.where(hgt > -999, hgt, np.nan))
shade = np.clip(1 + 0.08 * np.nan_to_num(-gx - gz), 0.6, 1.35)
img = np.clip(img * shade[..., None], 0, 255).astype(np.uint8)
im = Image.fromarray(img)
if len(sys.argv) > 3:
    x0, z0, x1, z1, sc = map(float, sys.argv[3:8])
    im = im.crop((int(x0), int(z0), int(x1), int(z1)))
    im = im.resize((int(im.width * sc), int(im.height * sc)), Image.NEAREST)
im.save(sys.argv[2])
print(im.size, "origin", s["origin"])
