"""Aman Kyoto site generator v1.
Reads aman_kyoto_site.json (master plan v2) and builds the whole estate as Sponge schematics:
hillside terrain, stone-walled terraces, roads with slab ramps, the stream, gardens, a cedar/maple
forest, path lanterns, the finished Hotaru (v4) plus Susuki/Kaede built from Hotaru units, and
simple pavilion shells for the other buildings (to be replaced one by one).

Output: out/site/aman_site_full.schem and tiles aman_site_<i>_<j>.schem.
Every tile carries its offset, so standing on ONE spot and running //schem load + //paste for each
tile assembles the estate.  Usage: python3 gen_site.py [outdir]"""
import json, math, os, sys, pickle, gzip, random
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

import os; PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "tools", "preview"); sys.path.insert(0, PREVIEW)
from common import Y, V, LEFT

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "out")
os.makedirs(OUT, exist_ok=True)
plan = json.load(open(os.path.join(HERE, "aman_kyoto_site.json"), encoding="utf-8"))
W, L = plan["size"]
H = 120
G0 = 12                                   # y of the entrance road surface inside the schematic
HMAX = 68                                 # highest hill above the entrance
rng = np.random.default_rng(7)
random.seed(7)

def A(name, **p):
    return f"amanbuild:{name}" + ("[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]" if p else "")

# ------------------------------------------------------------------ palette / volume
pal = {"minecraft:air": 0}
def P(s):
    if s not in pal:
        pal[s] = len(pal)
    return pal[s]
vol = np.zeros((H, L, W), np.uint16)                       # [y, z, x]
AIR = 0

def rect(b):
    (cx, cz), (lx, lz) = b["c"], b["size"]
    if b.get("rot") == 90:
        lx, lz = lz, lx
    x0, z0 = int(round(cx - lx / 2)), int(round(cz - lz / 2))
    return x0, z0, x0 + lx - 1, z0 + lz - 1

def draw_mask(fn):
    im = Image.new("L", (W, L), 0)
    fn(ImageDraw.Draw(im))
    return np.array(im) > 0

# ------------------------------------------------------------------ terrace levels (nearest feature), as in the blueprint
lab = Image.new("I", (W, L), 0)
d = ImageDraw.Draw(lab)
levels = [0]
for b in plan["buildings"]:
    levels.append(b["level"]); x0, z0, x1, z1 = rect(b); d.rectangle((x0 - 3, z0 - 3, x1 + 3, z1 + 3), fill=len(levels) - 1)
for g in plan["gardens"]:
    levels.append(g["level"]); d.polygon([tuple(p) for p in g["poly"]], fill=len(levels) - 1)
levels.append(0); d.line([tuple(p) for p in plan["roads"][0]["pts"][:3]], fill=len(levels) - 1, width=10)
lab = np.array(lab)
_, (iy, ix) = ndimage.distance_transform_edt(lab == 0, return_indices=True)
lvl = np.array(levels)[lab[iy, ix]].astype(float)

feat = draw_mask(lambda dr: ([dr.rectangle(rect(b), fill=255) for b in plan["buildings"]],
                             [dr.polygon([tuple(p) for p in g["poly"]], fill=255) for g in plan["gardens"]],
                             [dr.line([tuple(p) for p in r["pts"]], fill=255, width=r["w"]) for r in plan["roads"]]))
dist_out = ndimage.distance_transform_edt(~feat)
inside = dist_out <= plan.get("forest_margin", 45)

road_masks = []
for r in plan["roads"]:
    m = draw_mask(lambda dr, r=r: dr.line([tuple(p) for p in r["pts"]], fill=255, width=r["w"], joint="curve"))
    road_masks.append((r, m))
road_any = np.zeros((L, W), bool)
for _, m in road_masks:
    road_any |= m

# ------------------------------------------------------------------ height field
def smooth_noise(scale, amp):
    n = rng.standard_normal((L // scale + 3, W // scale + 3))
    n = ndimage.zoom(n, scale, order=3)[:L, :W]
    return n * amp
zz = np.arange(L)[:, None] / L
xx = np.arange(W)[None, :] / W
d_in = ndimage.distance_transform_edt(~inside)               # distance into the forest
slope = 0.22 + 0.42 * (1 - zz) + 0.12 * xx                    # steeper to the north (mountain) and east
hill = lvl + d_in * slope + smooth_noise(48, 6) * np.minimum(1, d_in / 25) + smooth_noise(12, 1.5) * np.minimum(1, d_in / 10)
hill = ndimage.gaussian_filter(hill, 3)
hill = np.clip(hill, 0, HMAX)
Hf = np.where(inside, lvl, np.maximum(hill, lvl))
# roads climb between terraces on smoothed ramps
ramp = ndimage.gaussian_filter(np.where(inside, lvl, Hf), 7)
road_zone = ndimage.binary_dilation(road_any, iterations=1)
Hf = np.where(road_zone & inside, ramp, Hf)
Hf = np.where(road_zone & ~inside, np.minimum(Hf, ndimage.gaussian_filter(Hf, 4)), Hf)
Ht = np.floor(Hf).astype(int) + G0
frac = Hf - np.floor(Hf)

# ------------------------------------------------------------------ stream: monotone water level, carved channel
st = plan["stream"]
stream = draw_mask(lambda dr: dr.line([tuple(p) for p in st["pts"]], fill=255, width=st["w"], joint="curve"))
banks = ndimage.binary_dilation(stream, iterations=2) & ~stream
pts = np.array(st["pts"], float)
samples = []
for (a, b) in zip(pts[:-1], pts[1:]):
    n = int(np.hypot(*(b - a)))
    for t in np.linspace(0, 1, n, endpoint=False):
        samples.append(a + (b - a) * t)
samples = np.array(samples + [pts[-1]])
sx = np.clip(samples[:, 0].astype(int), 0, W - 1); sz = np.clip(samples[:, 1].astype(int), 0, L - 1)
terr = ndimage.minimum_filter(Ht, size=9)[sz, sx]
wl = np.minimum.accumulate(terr[::-1])[::-1] - 1             # never higher than any bank downstream... upstream-monotone
wl = np.maximum.accumulate(np.minimum(wl, terr - 1))          # rises (or stays) going upstream (east)
tree_s = ndimage.distance_transform_edt(~stream, return_indices=True)[1]
idx_map = np.full((L, W), -1)
# nearest sample for every stream pixel
from scipy.spatial import cKDTree
kd = cKDTree(np.c_[sx, sz])
szz, sxx = np.nonzero(stream | banks)
_, nn = kd.query(np.c_[sxx, szz])
WL = np.zeros((L, W), int)
WL[szz, sxx] = wl[nn]

# ------------------------------------------------------------------ fill terrain
STONE, DIRT = P("minecraft:stone"), P("minecraft:dirt")
GRASS, MOSS = P("minecraft:grass_block[snowy=false]"), P("minecraft:moss_block")
surface = np.where(rng.random((L, W)) < 0.55, MOSS, GRASS).astype(np.uint16)
forest_floor = rng.choice([GRASS, GRASS, MOSS, P("minecraft:podzol[snowy=false]"), P("minecraft:coarse_dirt")], size=(L, W))
surface = np.where(inside, surface, forest_floor).astype(np.uint16)
surface[rng.random((L, W)) < 0.02] = P("minecraft:mossy_cobblestone")
for y in range(H):
    layer = np.where(y <= Ht - 4, STONE, np.where(y < Ht, DIRT, np.where(y == Ht, surface, AIR)))
    vol[y] = layer
vol[0] = P("minecraft:stone")

# retaining walls and exposed rock
nmin = ndimage.minimum_filter(Ht, footprint=np.array([[0, 1, 0], [1, 1, 1], [0, 1, 0]]))
drop = Ht - nmin
WALLMIX = [P(s) for s in ("minecraft:mossy_stone_bricks", "minecraft:mossy_cobblestone", "minecraft:mossy_cobblestone",
                          "minecraft:cobblestone", "minecraft:stone", "minecraft:andesite", "minecraft:mossy_stone_bricks")]
ROCK = [P(s) for s in ("minecraft:stone", "minecraft:andesite", "minecraft:tuff", "minecraft:stone", "minecraft:cobblestone")]
wallcol = inside & (drop >= 2)
rockcol = ~inside & (drop >= 3)
for y in range(H):
    band = (y > nmin) & (y < Ht)
    m = wallcol & band
    if m.any():
        vol[y][m] = np.array(WALLMIX)[rng.integers(0, len(WALLMIX), m.sum())]
    m = rockcol & band
    if m.any():
        vol[y][m] = np.array(ROCK)[rng.integers(0, len(ROCK), m.sum())]
tz_, tx_ = np.nonzero(wallcol)
vol[Ht[tz_, tx_], tz_, tx_] = MOSS

# stream
WATER = P("minecraft:water[level=0]")
BED = [P("minecraft:gravel"), P("minecraft:mud"), P("minecraft:gravel"), P("minecraft:cobblestone")]
cz_, cx_ = np.nonzero(stream)
for z, x in zip(cz_, cx_):
    w_ = WL[z, x]
    top = max(Ht[z, x], w_)
    vol[w_ - 2:top + 1, z, x] = AIR
    vol[w_ - 2, z, x] = BED[rng.integers(4)]
    vol[w_ - 1:w_ + 1, z, x] = WATER
    Ht[z, x] = w_ - 2
bz_, bx_ = np.nonzero(banks)
for z, x in zip(bz_, bx_):
    w_ = WL[z, x]
    if Ht[z, x] < w_ + 1:                                 # make sure water is contained
        vol[Ht[z, x]:w_ + 2, z, x] = ROCK[rng.integers(len(ROCK))]
        Ht[z, x] = w_ + 1
    if rng.random() < 0.35:
        vol[Ht[z, x], z, x] = P(random.choice(["minecraft:mossy_cobblestone", "minecraft:andesite", "minecraft:moss_block"]))

# ------------------------------------------------------------------ roads
occupied = np.zeros((L, W), bool)                       # nothing (trees, grass) may grow here
ROAD = {
    10: (["minecraft:polished_andesite", "minecraft:polished_andesite", "minecraft:andesite"], "minecraft:polished_andesite_slab[type=bottom,waterlogged=false]", "minecraft:mossy_cobblestone"),
    7: ([Y("egg_cobblestone"), Y("egg_cobblestone"), "minecraft:stone_bricks"], "minecraft:stone_brick_slab[type=bottom,waterlogged=false]", "minecraft:moss_block"),
    5: ([Y("egg_cobblestone"), "minecraft:stone_bricks", "minecraft:mossy_stone_bricks"], "minecraft:stone_brick_slab[type=bottom,waterlogged=false]", "minecraft:moss_block"),
    3: (["minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:dirt_path"], None, None),
}
for r, m in sorted(road_masks, key=lambda t: t[0]["w"]):          # wide roads drawn last, on top
    mats, slab, edge = ROAD[r["w"]]
    mats = [P(s) for s in mats]
    edge_m = m & ~ndimage.binary_erosion(m, iterations=1) if edge else np.zeros_like(m)
    zs, xs = np.nonzero(m & ~stream)
    for z, x in zip(zs, xs):
        y = Ht[z, x]
        vol[y + 1:, z, x] = AIR
        vol[y, z, x] = P(edge) if edge_m[z, x] else mats[rng.integers(len(mats))]
        if slab and frac[z, x] >= 0.5 and not edge_m[z, x]:
            vol[y + 1, z, x] = P(slab)
    # bridges where a road crosses the stream
    zs, xs = np.nonzero(m & stream)
    for z, x in zip(zs, xs):
        y = max(WL[z, x] + 2, int(round(ramp[z, x])) + G0)
        vol[y, z, x] = P("minecraft:spruce_planks")
        Ht[z, x] = y
    occupied |= m

# ------------------------------------------------------------------ gardens
def poly_mask(g):
    return draw_mask(lambda dr: dr.polygon([tuple(p) for p in g["poly"]], fill=255))
def set_top(m, mat):
    zs, xs = np.nonzero(m)
    vol[Ht[zs, xs], zs, xs] = mat if np.isscalar(mat) else mat[rng.integers(len(mat), size=len(zs))]
extra = {}                                              # (x, y, z) -> state, placed after terrain
def put(x, y, z, s):
    if 0 <= x < W and 0 <= y < H and 0 <= z < L:
        extra[(x, y, z)] = s
def boulder(x, z, r):
    y0 = Ht[z, x]
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            for dy in range(0, r + 1):
                if dx * dx + dz * dz + (dy * 1.6) ** 2 <= r * r + random.random() * 1.5:
                    put(x + dx, y0 + dy, z + dz, random.choice(["minecraft:andesite", "minecraft:tuff", "minecraft:stone", "minecraft:mossy_cobblestone"]))
maple_spots, cedar_spots = [], []
for g in plan["gardens"]:
    m = poly_mask(g)
    zs, xs = np.nonzero(m)
    cx, cz = int(xs.mean()), int(zs.mean())
    occupied |= m
    k = g["kind"]
    if k == "lawn+boulders":
        set_top(m, GRASS)
        for _ in range(9):
            i = rng.integers(len(xs)); boulder(xs[i], zs[i], random.randint(1, 3))
        for _ in range(6):
            i = rng.integers(len(xs)); maple_spots.append((xs[i], zs[i]))
    elif k == "maple terrace":
        set_top(m, MOSS)
        for i in rng.choice(len(xs), 7, replace=False):
            maple_spots.append((xs[i], zs[i]))
    elif k == "raked gravel":
        rows = (np.arange(L)[:, None] % 2 == 0) & m
        set_top(m, P("minecraft:gravel")); set_top(rows, P("minecraft:light_gray_concrete_powder"))
        for (fx, fz, r) in ((0.3, 0.4, 3), (0.65, 0.6, 2), (0.8, 0.3, 2)):
            x = int(xs.min() + fx * (xs.max() - xs.min())); z = int(zs.min() + fz * (zs.max() - zs.min()))
            ring = (np.hypot(np.arange(W)[None, :] - x, np.arange(L)[:, None] - z) <= r + 1.5) & m
            set_top(ring, MOSS); boulder(x, z, r)
    elif k == "pond":
        inner = ndimage.binary_erosion(m, iterations=1)
        set_top(m & ~inner, P("minecraft:mossy_cobblestone"))
        zi, xi = np.nonzero(inner)
        for z, x in zip(zi, xi):
            y = Ht[z, x]
            vol[y - 3, z, x] = P("minecraft:mud"); vol[y - 2:y + 1, z, x] = WATER
            if random.random() < 0.12:
                put(x, y + 1, z, "minecraft:lily_pad")
    elif k == "statue":
        set_top(m, MOSS)
        y = Ht[cz, cx]
        for dy, r in ((1, 2), (2, 2), (3, 1), (4, 1), (5, 1), (6, 0), (7, 0)):
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    put(cx + dx, y + dy, cz + dz, "minecraft:polished_andesite" if dy > 2 else "minecraft:mossy_stone_bricks")
        put(cx, y + 8, cz, "minecraft:chiseled_stone_bricks")
    elif k == "gravel court":
        set_top(m, P("minecraft:gravel"))
        ring = (np.hypot(np.arange(W)[None, :] - cx, np.arange(L)[:, None] - cz) <= 4) & m
        set_top(ring, MOSS)
        rim = (np.hypot(np.arange(W)[None, :] - cx, np.arange(L)[:, None] - cz) <= 5) & m & ~ring
        set_top(rim, P("minecraft:mossy_stone_bricks"))
        maple_spots.append((cx, cz))

# ------------------------------------------------------------------ buildings
FLIP_X = {"east": "west", "west": "east", "left": "right", "right": "left", "inner_left": "inner_right",
          "inner_right": "inner_left", "outer_left": "outer_right", "outer_right": "outer_left"}
R180 = {"north": "south", "south": "north", "east": "west", "west": "east"}
def tf_state(s, mirror, rot):
    if "[" not in s:
        return s
    n, _, ps = s.partition("[")
    kv = dict(p.split("=") for p in ps.rstrip("]").split(","))
    out = {}
    for k, v in kv.items():
        if mirror:
            if k in ("facing", "hinge", "pos", "shape"):
                v = FLIP_X.get(v, v)
            if k in ("east", "west"):
                k = FLIP_X[k]
        if rot:
            if k == "facing":
                v = R180.get(v, v)
            if k in R180:
                k = R180[k]
        out[k] = v
    return n + "[" + ",".join(f"{k}={v}" for k, v in out.items()) + "]"

HW, HH, HL, HB = pickle.load(open(PREVIEW + "/out/hotaru3.pkl", "rb"))
HX0, HX1, HZ0, HZ1 = 6, 106, 15, 40                     # crop around the building (core x 8..104, z 20..37)
SKIP = ("_log", "leaves", "fern", "short_grass")
hot = {(x, y, z): s for (x, y, z), s in HB.items() if HX0 <= x <= HX1 and HZ0 <= z <= HZ1 and not any(k in s for k in SKIP)}
def hotaru_row(n):
    """n units side by side: left end + (n-2) middle units + right end, in crop coordinates (core starts at x=2, z=5)"""
    out = {}
    for (x, y, z), s in hot.items():
        cx, cz = x - HX0, z - HZ0
        if x < 40:
            out[(cx, y, cz)] = s
        elif x < 72:
            for k in range(n - 2):
                out[(cx + 32 * k, y, cz)] = s
        else:
            out[(cx + 32 * (n - 3), y, cz)] = s
    w = (40 - HX0) + 32 * (n - 2) + (HX1 - 72 + 1)
    return out, w, HZ1 - HZ0 + 1, (2, 5, 2 + 32 * n, 22)       # blocks, width, depth, core rect (inclusive)

def entrance_side(b):
    """face the nearest path: compare walkway pixels just north vs south (or west/east) of the building"""
    x0, z0, x1, z1 = rect(b)
    best, side = 1e9, "south"
    for s, (zs, xs) in {"north": (slice(max(0, z0 - 40), z0 - 1), slice(x0, x1 + 1)), "south": (slice(z1 + 2, z1 + 40), slice(x0, x1 + 1)),
                        "west": (slice(z0, z1 + 1), slice(max(0, x0 - 40), x0 - 1)), "east": (slice(z0, z1 + 1), slice(x1 + 2, x1 + 40))}.items():
        sub = road_any[zs, xs]
        if sub.any():
            zz_, xx_ = np.nonzero(sub)
            dd = {"north": sub.shape[0] - zz_, "south": zz_ + 1, "west": sub.shape[1] - xx_, "east": xx_ + 1}[s].min()
            if dd < best:
                best, side = dd, s
    return side

def place_dict(blocks, ox, oy, oz):
    for (x, y, z), s in blocks.items():
        put(ox + x, oy + y, oz + z, s)

def clear_box(x0, z0, x1, z1, y0, y1):
    vol[y0:y1, max(0, z0):z1 + 1, max(0, x0):x1 + 1] = AIR

def pavilion(lx, lz, floors, face, open_=False, kind="pavilion"):
    """Kerry Hill style shell: stone plinth, fluted black concrete columns, full-height glazing,
    hinoki slat screens, flat roof with deep eave and hinoki soffit, cove lights. Local coords, entrance on `face`."""
    b = {}
    def p(x, y, z, s):
        b[(x, y, z)] = s
    E = 3                                        # eave overhang
    FH = 6
    top = 1 + FH * floors                        # roof slab y
    out = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
    for x in range(-1, lx + 1):                  # plinth
        for z in range(-1, lz + 1):
            p(x, 0, z, Y("smooth_dark_stonetile"))
    for x in range(lx):
        for z in range(lz):
            edge = x in (0, lx - 1) or z in (0, lz - 1)
            for f in range(floors):
                fy = 1 + FH * f
                if f > 0:
                    p(x, fy - 1, z, "minecraft:black_concrete")
                p(x, fy, z, A("beige_stone_tile") if kind != "dining" else A("fluted_hinoki"))
                if not edge:
                    p(x, fy + FH - 1, z, A("hinoki_slat_ceiling"))
            if edge and open_:
                continue
    def wall_side(side, cells):
        dx, dz = out[side]
        col = lambda i: i % 4 == 0 or i == len(cells) - 1
        for i, (x, z) in enumerate(cells):
            for f in range(floors):
                fy = 1 + FH * f
                for y in range(fy + 1, fy + FH):
                    if col(i):
                        p(x, y, z, A("fluted_black_concrete"))
                    elif open_:
                        continue
                    elif side == face or side in ("north", "south") and lx >= lz or side in ("east", "west") and lz > lx:
                        p(x, y, z, "GLASS:" + side)
                    else:
                        p(x, y, z, A("hinoki_slats", facing=side) if (i // 4) % 2 else A("black_concrete_slats", facing=side))
                if not col(i):
                    p(x, fy + FH - 1, z, A("cove_light", facing={"north": "south", "south": "north", "east": "west", "west": "east"}[side]) if not open_ else A("hinoki_slat_ceiling"))
    wall_side("north", [(x, 0) for x in range(lx)])
    wall_side("south", [(x, lz - 1) for x in range(lx)])
    wall_side("west", [(0, z) for z in range(1, lz - 1)])
    wall_side("east", [(lx - 1, z) for z in range(1, lz - 1)])
    # columns at corners run full height
    for x, z in ((0, 0), (lx - 1, 0), (0, lz - 1), (lx - 1, lz - 1)):
        for y in range(1, top):
            p(x, y, z, A("fluted_black_concrete"))
    # glazing -> Yuushya frames with proper pos/ypos
    for side in ("north", "south", "west", "east"):
        cells = {(x, y, z) for (x, y, z), s in b.items() if s == "GLASS:" + side}
        lxv, lzv = LEFT[side]
        for (x, y, z) in cells:
            l = (x + lxv, y, z + lzv) in cells; r = (x - lxv, y, z - lzv) in cells
            pos = "middle" if l and r else "right" if l else "left" if r else "none"
            up = (x, y + 1, z) in cells; dn = (x, y - 1, z) in cells
            ypos = "middle" if up and dn else "bottom" if up else "top" if dn else "none"
            b[(x, y, z)] = Y("black_windows_0", facing=side, pos=pos, ypos=ypos)
    # entrance: double black door in the middle of the entrance side
    if not open_:
        dx, dz = out[face]
        if face in ("north", "south"):
            zc = 0 if face == "north" else lz - 1
            mid = lx // 2 if (lx // 2) % 4 else lx // 2 + 1
            cells = [(mid, zc), (mid + 1, zc)]
        else:
            xc = 0 if face == "west" else lx - 1
            mid = lz // 2 if (lz // 2) % 4 else lz // 2 + 1
            cells = [(xc, mid), (xc, mid + 1)]
        inward = R180[face]
        rx, rz = LEFT[inward]
        for (x, z) in cells:
            other = [c for c in cells if c != (x, z)][0]
            hinge = "right" if (x - other[0], z - other[1]) == (rx, rz) else "left"
            for y in range(2, 6):
                b.pop((x, y, z), None)
            b[(x, 2, z)] = A("black_door", facing=inward, half="lower", hinge=hinge, open="false")
            b[(x, 3, z)] = A("black_door", facing=inward, half="upper", hinge=hinge, open="false")
            b[(x, 4, z)] = A("fluted_black_concrete"); b[(x, 5, z)] = A("fluted_black_concrete")
            b[(x, 1, z)] = Y("smooth_dark_stonetile")
            b[(x + dx, 1, z + dz)] = Y("smooth_dark_stonetile")
    # roof: black slab, deep eave, hinoki soffit, gravel ballast, black fascia
    for x in range(-E, lx + E):
        for z in range(-E, lz + E):
            under = x < 0 or z < 0 or x >= lx or z >= lz
            if under:
                p(x, top - 1, z, A("hinoki_slat_ceiling"))
            p(x, top, z, "minecraft:black_concrete")
            if x in (-E, lx + E - 1) or z in (-E, lz + E - 1):
                p(x, top + 1, z, Y("slab_black_concrete", type="bottom"))
            else:
                p(x, top + 1, z, "minecraft:gravel" if not under else "minecraft:black_concrete")
    # a few hinoki lamp niches and furniture-free interior (to be furnished building by building)
    return b

PLACED = []
for b in plan["buildings"]:
    x0, z0, x1, z1 = rect(b)
    G = G0 + b["level"]
    face = entrance_side(b)
    if b.get("type") == "hotaru_unit" or b["id"] == "hotaru":
        n = b.get("units", 3)
        blocks, bw, bd, core = hotaru_row(n)
        mirror = bool(b.get("mirror"))
        rot = face == "south"
        if face not in ("north", "south"):
            rot = False
        tb = {}
        for (x, y, z), s in blocks.items():
            if mirror:
                x = bw - 1 - x
            if rot:
                x, z = bw - 1 - x, bd - 1 - z
            tb[(x, y, z)] = tf_state(s, mirror, rot)
        cx0, cz0, cx1, cz1 = core
        if mirror: cx0, cx1 = bw - 1 - cx1, bw - 1 - cx0
        if rot: cx0, cx1, cz0, cz1 = bw - 1 - cx1, bw - 1 - cx0, bd - 1 - cz1, bd - 1 - cz0
        ox, oz = x0 - cx0, z0 - cz0
        clear_box(ox, oz, ox + bw - 1, oz + bd - 1, G + 1, H)
        place_dict(tb, ox, G, oz)
        occupied[max(0, oz):oz + bd, max(0, ox):ox + bw] = True
        PLACED.append((b["zh"], face, "Hotaru units ×%d%s" % (n, " mirrored" if mirror else "")))
    else:
        lx, lz = x1 - x0 + 1, z1 - z0 + 1
        if b["id"] in ("gate", "main_gate"):
            blk = {}
            for x in range(lx):
                for z in range(lz):
                    if x in (0, 1, lx - 2, lx - 1):
                        for y in range(1, 7):
                            blk[(x, y, z)] = A("fluted_black_concrete")
            for x in range(-2, lx + 2):
                for z in range(-2, lz + 2):
                    blk[(x, 6, z)] = A("hinoki_slat_ceiling"); blk[(x, 7, z)] = "minecraft:black_concrete"
                    blk[(x, 8, z)] = Y("slab_black_concrete", type="bottom")
            for x in (3, lx - 4):
                blk[(x, 5, lz // 2)] = A("cove_light", facing="north")
        else:
            blk = pavilion(lx, lz, b.get("floors", 1), face, open_=b.get("open", False),
                           kind="dining" if b.get("open") else "pavilion")
        clear_box(x0 - 4, z0 - 4, x1 + 4, z1 + 4, G + 1, H)
        place_dict(blk, x0, G, z0)
        occupied[max(0, z0 - 4):z1 + 5, max(0, x0 - 4):x1 + 5] = True
        PLACED.append((b["zh"], face, "pavilion shell" if b["id"] not in ("gate", "main_gate") else "gate"))

# ------------------------------------------------------------------ trees
MAPLE = [Y("big_maple_leaves", facing=f) for f in ("north", "east")] + [Y("average_maple_leaves", facing="south"), Y("cluster_maple_leaves", facing="west")]
GREEN = ["minecraft:oak_leaves[distance=1,persistent=true,waterlogged=false]"]
SPRUCE_L = "minecraft:spruce_leaves[distance=1,persistent=true,waterlogged=false]"
forest_red = 0.6
def maple(x, z, h=None, r=None):
    h = h or random.randint(7, 11); r = r or random.randint(3, 5)
    y0 = Ht[z, x]
    for y in range(1, h + 1):
        put(x, y0 + y, z, "minecraft:dark_oak_log[axis=y]")
    red = forest_red if inside[z, x] else 0.2
    leaves = MAPLE if random.random() < red else GREEN
    for dx in range(-r, r + 1):
        for dy in range(-3, 3):
            for dz in range(-r, r + 1):
                rr = r * (1 - max(0, dy) / 3.2) * (1 - max(0, -dy - 1) / 3.5)
                if dx * dx + dz * dz <= rr * rr + random.random() * 2 and (x + dx, y0 + h + dy, z + dz) not in extra:
                    put(x + dx, y0 + h + dy, z + dz, random.choice(leaves))
def cedar(x, z):
    h = random.randint(14, 22)
    y0 = Ht[z, x]
    for y in range(1, h + 1):
        put(x, y0 + y, z, "minecraft:spruce_log[axis=y]")
    for y in range(6, h + 3):
        r = (h + 2 - y) / (h - 4) * 3.2 + 0.6
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if dx * dx + dz * dz <= r * r + random.random() and (dx, dz) != (0, 0) or (dx, dz) == (0, 0) and y > h:
                    if (x + dx, y0 + y, z + dz) not in extra:
                        put(x + dx, y0 + y, z + dz, SPRUCE_L)
free = ~occupied & ~stream & ~banks & ~ndimage.binary_dilation(road_any, iterations=2)
for (x, z) in maple_spots:
    maple(int(x), int(z), random.randint(5, 8), random.randint(2, 3))
step = 6
for gz in range(3, L - 3, step):
    for gx in range(3, W - 3, step):
        x = gx + random.randint(-2, 2); z = gz + random.randint(-2, 2)
        if not (0 <= x < W and 0 <= z < L) or not free[z, x]:
            continue
        near = ndimage.distance_transform_edt if False else None
        if inside[z, x]:
            if dist_out[z, x] < 6 or random.random() > 0.35:      # sparse in the estate
                continue
            maple(x, z)
        else:
            if Ht[z, x] + 27 >= H:
                continue
            if random.random() < 0.82:
                cedar(x, z)
            else:
                maple(x, z)
# ground cover
for _ in range(60000):
    x, z = random.randrange(W), random.randrange(L)
    if free[z, x] and (x, Ht[z, x] + 1, z) not in extra and vol[Ht[z, x], z, x] in (GRASS, MOSS, forest_floor[z, x]):
        put(x, Ht[z, x] + 1, z, random.choice(["minecraft:fern", "minecraft:short_grass", "minecraft:fern", "minecraft:moss_carpet"]))

# path lanterns (stone base + Yuushya oriental lantern) every ~14 blocks along walkways
for r, m in road_masks:
    if r["w"] > 7:
        continue
    ptsr = np.array(r["pts"], float)
    acc = 0
    for a, bpt in zip(ptsr[:-1], ptsr[1:]):
        seg = bpt - a; n = np.hypot(*seg); u = seg / n; nrm = np.array([-u[1], u[0]])
        for t in np.arange(0, n, 1.0):
            acc += 1
            if acc % 14:
                continue
            q = a + u * t + nrm * (r["w"] / 2 + 1.5)
            x, z = int(q[0]), int(q[1])
            if 0 <= x < W and 0 <= z < L and not occupied[z, x] and not stream[z, x] and not banks[z, x]:
                if True:
                    y = Ht[z, x]
                    put(x, y + 1, z, "minecraft:mossy_stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]")
                    put(x, y + 2, z, Y("oriental_lantern", facing="north"))

# ------------------------------------------------------------------ write extra blocks into the volume
for (x, y, z), s in extra.items():
    if ("leaves" in s or s.endswith(("fern", "short_grass", "moss_carpet"))) and vol[y, z, x] != AIR:
        continue
    vol[y, z, x] = AIR if s == "minecraft:air" else P(s)

# ------------------------------------------------------------------ export
inv = [None] * len(pal)
for k, v in pal.items():
    inv[v] = k
def varint_bytes(ids):
    ids = ids.astype(np.int64)
    small = ids < 128
    if small.all():
        return ids.astype(np.uint8).tobytes()
    lo = (ids & 0x7F) | np.where(small, 0, 0x80)
    hi = ids >> 7
    out = np.empty(len(ids) * 2, np.int64)
    out[0::2] = lo; out[1::2] = np.where(small, -1, hi)
    out = out[out >= 0]
    return out.astype(np.uint8).tobytes()
import nbtlib
from nbtlib import Compound, Int, Short, ByteArray, IntArray, String
def save_schem(sub, path, name, off):
    h, l, w = sub.shape
    used = np.unique(sub)
    remap = np.zeros(len(pal), np.uint16); remap[used] = np.arange(len(used))
    data = b"".join(varint_bytes(remap[sub[y]].reshape(-1)) for y in range(h))
    schem = Compound({"Version": Int(2), "DataVersion": Int(4764), "Width": Short(w), "Height": Short(h), "Length": Short(l),
                      "Offset": IntArray([0, 0, 0]), "PaletteMax": Int(len(used)),
                      "Palette": Compound({inv[u]: Int(i) for i, u in enumerate(used)}),
                      "BlockData": ByteArray(np.frombuffer(data, np.int8)),
                      "Metadata": Compound({"Name": String(name), "WEOffsetX": Int(off[0]), "WEOffsetY": Int(off[1]), "WEOffsetZ": Int(off[2])})})
    nbtlib.File(schem, root_name="Schematic").save(path, gzipped=True)

np.save(os.path.join(OUT, "site_vol.npy"), vol)
json.dump(inv, open(os.path.join(OUT, "site_palette.json"), "w"))
pickle.dump({"Ht": Ht, "inside": inside, "G0": G0}, open(os.path.join(OUT, "site_meta.pkl"), "wb"))
save_schem(vol, os.path.join(OUT, "aman_site_full.schem"), "Aman Kyoto site v1 (full)", (0, -G0 - 1, 0))
TX, TZ = 4, 2
xs_ = np.linspace(0, W, TX + 1).astype(int); zs_ = np.linspace(0, L, TZ + 1).astype(int)
for i in range(TX):
    for j in range(TZ):
        sub = vol[:, zs_[j]:zs_[j + 1], xs_[i]:xs_[i + 1]]
        save_schem(sub, os.path.join(OUT, f"aman_site_{i}_{j}.schem"), f"Aman Kyoto site v1 tile {i},{j}", (int(xs_[i]), -G0 - 1, int(zs_[j])))
print("palette", len(pal), "non-air", int((vol > 0).sum()), "volume", vol.shape)
for row in PLACED:
    print(*row)
