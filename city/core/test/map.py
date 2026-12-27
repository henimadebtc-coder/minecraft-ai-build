"""Top-down map of a city made by TestRun. Usage: python3 map.py <dir> <out.png> [scale]"""
import sys, os, numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import vanilla_colors as vc
d, out = sys.argv[1], sys.argv[2]
raw = np.fromfile(d + "/top.bin", dtype=">i2"); W, L = np.frombuffer(raw[4:8].tobytes(), dtype=">i4"); a = raw[8:].reshape(L, W, 2); y = a[..., 0].astype(np.float32); t = a[..., 1]
pal = open(d + "/palette.txt", encoding="utf-8").read().splitlines(); col = np.zeros((len(pal), 3), np.float32)
for i, s in enumerate(pal):
    n = s.split("|")[-1].split("[")[0].split(":")[-1]; c = vc.lookup(n); col[i] = c if c else (150, 140, 130)
    if n == "water": col[i] = (58, 100, 170)
im = col[t]; sh = np.zeros_like(y); sh[1:, 1:] = np.clip((y[1:, 1:] - y[:-1, :-1]), -6, 6) * 7
im = np.clip(im + sh[..., None], 0, 255).astype(np.uint8); I = Image.fromarray(im)
if len(sys.argv) > 3: k = float(sys.argv[3]); I = I.resize((int(W * k), int(L * k)), Image.BOX)
I.save(out); print(out, I.size)
