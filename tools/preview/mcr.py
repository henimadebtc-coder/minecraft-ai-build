"""Small orthographic renderer for real block models and textures: Renderer(az=-35, el=30, scale=22).render({(x,y,z): state}, path="out.png").
Reads the unpacked assets folder of the Yuushya Townscape jar: set YUUSHYA_ASSETS=/path/to/x/assets, or unzip the jar into tools/preview/x
(that folder is git-ignored: the textures are not ours to publish). Copy mod/src/main/resources/assets/amanbuild next to it."""
import json, os, math, functools
import numpy as np
from PIL import Image
ROOT = os.environ.get("YUUSHYA_ASSETS", os.path.join(os.path.dirname(os.path.abspath(__file__)), "x", "assets"))
VANILLA_COL = {"stone": (125,125,125), "cobblestone": (115,115,115), "mossy_cobblestone": (95,110,80), "mossy_stone_bricks": (100,115,90),
  "stone_bricks": (122,122,122), "gravel": (150,145,140), "grass_block": (95,140,60), "dirt": (134,96,67), "moss_block": (80,110,45),
  "dark_oak_planks": (66,44,22), "oak_planks": (162,130,78), "spruce_planks": (115,85,52), "birch_planks": (192,175,121),
  "jungle_planks": (160,115,80), "acacia_planks": (168,90,50), "bricks": (150,97,83), "glass": (200,225,235),
  "black_concrete": (20,22,26), "gray_concrete": (55,58,62), "andesite": (136,136,136), "tuff": (108,109,102),
  "smooth_stone": (158,158,158), "calcite": (222,222,216), "oak_leaves": (70,120,40), "spruce_leaves": (60,95,60),
  "dark_oak_log": (60,45,30), "water": (60,90,170), "fern": (80,130,50), "short_grass": (90,140,55), "white_wool": (233,236,236)}

@functools.lru_cache(None)
def texture(name):
    ns, path = name.split(":", 1) if ":" in name else ("minecraft", name)
    f = f"{ROOT}/{ns}/textures/{path}.png"
    if os.path.exists(f):
        im = Image.open(f).convert("RGBA"); w, h = im.size
        if h > w: im = im.crop((0, 0, w, w))
        return np.asarray(im).astype(np.float32) / 255.0
    base = path.split("/")[-1]
    col = next((v for k, v in VANILLA_COL.items() if base == k or base.startswith(k)), None) \
        or next((v for k, v in VANILLA_COL.items() if k in base), (170, 170, 170))
    rng = np.random.default_rng(abs(hash(base)) % 2**32)
    arr = np.ones((16, 16, 4), np.float32)
    arr[..., :3] = np.clip(np.array(col) / 255.0 + rng.normal(0, 0.035, (16, 16, 1)), 0, 1)
    if "glass" in base:
        arr[..., 3] = 0.35; arr[0, :, 3] = arr[-1, :, 3] = arr[:, 0, 3] = arr[:, -1, 3] = 0.9
    return arr

SIDES = ("down", "up", "north", "south", "west", "east")
def _cube(fn): return {"elements": [{"from": [0,0,0], "to": [16,16,16], "faces": {d: {"texture": fn(d), "cullface": d} for d in SIDES}}]}
BUILTIN = {"minecraft:block/cube_all": _cube(lambda d: "#all"), "minecraft:block/cube": _cube(lambda d: "#" + d),
  "minecraft:block/cube_column": _cube(lambda d: "#end" if d in ("up", "down") else "#side"),
  "minecraft:block/cube_bottom_top": _cube(lambda d: "#top" if d == "up" else "#bottom" if d == "down" else "#side"),
  "minecraft:block/block": {}, "minecraft:block/thin_block": {}, "minecraft:item/generated": {}, "minecraft:block/cross": {}}

@functools.lru_cache(None)
def raw_model(name):
    if ":" not in name: name = "minecraft:" + name
    if name in BUILTIN: return BUILTIN[name]
    ns, path = name.split(":", 1)
    f = f"{ROOT}/{ns}/models/{path}.json"
    return json.load(open(f)) if os.path.exists(f) else None

@functools.lru_cache(None)
def model(name):
    m = raw_model(name)
    if m is None: return None
    chain = []
    while m is not None:
        chain.append(m); p = m.get("parent"); m = raw_model(p) if p else None
    textures, elements = {}, None
    for m in reversed(chain):
        textures.update(m.get("textures", {}))
        if "elements" in m: elements = m["elements"]
    def res(t, depth=0):
        while t and t.startswith("#") and depth < 10: t = textures.get(t[1:]); depth += 1
        return t
    return elements or [], {k: res(v) for k, v in textures.items()}

def box_el(f, t, tex): return {"from": f, "to": t, "faces": {d: {"texture": tex} for d in SIDES}}
def vanilla_model(bid, props):
    n = bid.split(":")[1]; tex = "minecraft:block/" + n
    if n.endswith("_slab"):
        tex = "minecraft:block/" + n[:-5]; t = props.get("type", "bottom")
        if t == "double": return [box_el([0,0,0], [16,16,16], tex)], {}
        return [box_el([0, 0 if t == "bottom" else 8, 0], [16, 8 if t == "bottom" else 16, 16], tex)], {}
    if n.endswith("_stairs"):
        tex = "minecraft:block/" + n[:-7]; f = props.get("facing", "north"); top = props.get("half") == "top"
        hb = {"north": ([0,0,0],[16,16,8]), "south": ([0,0,8],[16,16,16]), "west": ([0,0,0],[8,16,16]), "east": ([8,0,0],[16,16,16])}[f]
        return [box_el([0, 8 if top else 0, 0], [16, 16 if top else 8, 16], tex),
                box_el([hb[0][0], 0 if top else 8, hb[0][2]], [hb[1][0], 8 if top else 16, hb[1][2]], tex)], {}
    if n == "lantern":
        h = props.get("hanging") == "true"; return [box_el([5, 1 if h else 0, 5], [11, 8 if h else 7, 11], tex)], {}
    if n.endswith("glass_pane"):
        ew = props.get("east") == "true" or props.get("west") == "true"
        return [box_el([0,0,7],[16,16,9], "minecraft:block/glass") if ew else box_el([7,0,0],[9,16,16], "minecraft:block/glass")], {}
    if n.endswith("_carpet"): return [box_el([0,0,0],[16,1,16], tex.replace("_carpet", "_wool"))], {}
    if n in ("short_grass", "fern", "tall_grass"):
        return [box_el([4,0,8],[12,10,8.01], "minecraft:block/fern"), box_el([8,0,4],[8.01,10,12], "minecraft:block/fern")], {}
    return [{"from": [0,0,0], "to": [16,16,16], "faces": {d: {"texture": tex, "cullface": d} for d in SIDES}}], {}

@functools.lru_cache(None)
def blockstate_json(bid):
    ns, n = bid.split(":"); f = f"{ROOT}/{ns}/blockstates/{n}.json"
    return json.load(open(f)) if os.path.exists(f) else None

def parse(state):
    bid, _, p = state.partition("["); props = {}
    if p:
        for kv in p.rstrip("]").split(","): k, v = kv.split("="); props[k] = v
    return (bid if ":" in bid else "minecraft:" + bid), props

def _match(c, props):
    if "OR" in c: return any(_match(x, props) for x in c["OR"])
    if "AND" in c: return all(_match(x, props) for x in c["AND"])
    return all(props.get(k) in str(v).split("|") for k, v in c.items())

@functools.lru_cache(None)
def state_models(state):
    bid, props = parse(state); bs = blockstate_json(bid)
    if bs is None:
        els, tx = vanilla_model(bid, props); return [(els, tx, 0, 0)]
    picks = []
    if "variants" in bs:
        best = None
        for key, v in bs["variants"].items():
            if all(props.get(kv.split("=")[0]) in (None, kv.split("=")[1]) for kv in key.split(",") if key):
                best = v; break
        best = best or list(bs["variants"].values())[0]
        picks.append(best[0] if isinstance(best, list) else best)
    else:
        for part in bs["multipart"]:
            if "when" not in part or _match(part["when"], props):
                a = part["apply"]; picks.append(a[0] if isinstance(a, list) else a)
    out = []
    for v in picks:
        m = model(v["model"])
        if m: out.append((m[0], m[1], v.get("x", 0), v.get("y", 0)))
    return out

def is_full(state):
    ms = state_models(state)
    if len(ms) != 1 or len(ms[0][0]) != 1: return False
    e = ms[0][0][0]; tx = ms[0][1]
    if e["from"] != [0,0,0] or e["to"] != [16,16,16] or "rotation" in e: return False
    for f in e["faces"].values():
        t = f["texture"]; t = tx.get(t[1:]) if t.startswith("#") else t
        if t is None or "glass" in t or "leaves" in t or texture(t)[..., 3].min() < 0.9: return False
    return True

DIRS = {"north": (0,0,-1), "south": (0,0,1), "west": (-1,0,0), "east": (1,0,0), "up": (0,1,0), "down": (0,-1,0)}
def face_corners(d, a, b):
    x1, y1, z1 = a; x2, y2, z2 = b
    return {"north": [(x2,y2,z1),(x1,y2,z1),(x1,y1,z1),(x2,y1,z1)], "south": [(x1,y2,z2),(x2,y2,z2),(x2,y1,z2),(x1,y1,z2)],
            "west": [(x1,y2,z1),(x1,y2,z2),(x1,y1,z2),(x1,y1,z1)], "east": [(x2,y2,z2),(x2,y2,z1),(x2,y1,z1),(x2,y1,z2)],
            "up": [(x1,y2,z1),(x2,y2,z1),(x2,y2,z2),(x1,y2,z2)], "down": [(x1,y1,z2),(x2,y1,z2),(x2,y1,z1),(x1,y1,z1)]}[d]
def default_uv(d, a, b):
    x1, y1, z1 = a; x2, y2, z2 = b
    return {"down": [x1,16-z2,x2,16-z1], "up": [x1,z1,x2,z2], "north": [16-x2,16-y2,16-x1,16-y1],
            "south": [x1,16-y2,x2,16-y1], "west": [z1,16-y2,z2,16-y1], "east": [16-z2,16-y2,16-z1,16-y1]}[d]
def rot_pt(p, axis, ang, o):
    a = math.radians(ang); c, s = math.cos(a), math.sin(a)
    x, y, z = p[0]-o[0], p[1]-o[1], p[2]-o[2]
    if axis == "x": y, z = y*c - z*s, y*s + z*c
    elif axis == "y": x, z = x*c + z*s, -x*s + z*c
    else: x, y = x*c - y*s, x*s + y*c
    return (x+o[0], y+o[1], z+o[2])
def rot_dir(d, xr, yr):
    v = rot_pt(rot_pt(DIRS[d], "x", -xr, (0,0,0)), "y", -yr, (0,0,0)); v = tuple(round(c) for c in v)
    return next((k for k, vv in DIRS.items() if vv == v), d)

def block_quads(state, pos, nfull):
    for els, tx, xr, yr in state_models(state):
        for e in els:
            a, b = e["from"], e["to"]
            for d, f in e["faces"].items():
                cf = f.get("cullface")
                if cf and nfull(rot_dir(cf, xr, yr)): continue
                t = f.get("texture", ""); t = tx.get(t[1:]) if t.startswith("#") else t
                if not t: continue
                tex = texture(t); u1, v1, u2, v2 = f.get("uv") or default_uv(d, a, b)
                cs = face_corners(d, a, b)
                if "rotation" in e:
                    r = e["rotation"]; cs = [rot_pt(c, r["axis"], r["angle"], r["origin"]) for c in cs]
                uvc = [(u1,v1),(u2,v1),(u2,v2),(u1,v2)]; k = (f.get("rotation", 0)//90) % 4
                uvc = [uvc[(i-k) % 4] for i in range(4)]
                out = []
                for c in cs:
                    c = rot_pt(rot_pt(c, "x", -xr, (8,8,8)), "y", -yr, (8,8,8))
                    out.append((pos[0]+c[0]/16, pos[1]+c[1]/16, pos[2]+c[2]/16))
                yield out, [(u/16, v/16) for u, v in uvc], tex

class Renderer:
    def __init__(self, az=-35, el=32, scale=16, light=(0.5, 1.0, 0.7)):
        az, el = math.radians(az), math.radians(el)
        self.right = np.array([math.cos(az), 0, -math.sin(az)])
        self.fwd = np.array([-math.sin(az)*math.cos(el), -math.sin(el), -math.cos(az)*math.cos(el)])
        self.up = np.cross(self.right, self.fwd); self.scale = scale
        L = np.array(light, float); self.light = L / np.linalg.norm(L)
    def render(self, blocks, bg=(236,238,240), path=None, pad=30):
        full = {p for p, s in blocks.items() if is_full(s)}
        quads = []
        for p, s in blocks.items():
            quads.extend(block_quads(s, p, lambda d, p=p: (p[0]+DIRS[d][0], p[1]+DIRS[d][1], p[2]+DIRS[d][2]) in full))
        Vv = np.array([q[0] for q in quads], np.float64)
        sx = Vv @ self.right * self.scale; sy = -(Vv @ self.up) * self.scale; sz = Vv @ self.fwd
        x0, y0 = sx.min()-pad, sy.min()-pad; W = int(sx.max()-x0+pad); H = int(sy.max()-y0+pad); sx -= x0; sy -= y0
        img = np.zeros((H, W, 3), np.float32); img[:] = np.array(bg)/255; zb = np.full((H, W), np.inf); trans = []
        for i, (verts, uvs, tex) in enumerate(quads):
            v = np.array(verts); n = np.cross(v[1]-v[0], v[3]-v[0]); nn = np.linalg.norm(n)
            if nn < 1e-9: continue
            shade = 0.55 + 0.45*max(0.0, float((n/nn) @ self.light))
            P = np.stack([sx[i], sy[i], sz[i]], 1); UV = np.array(uvs); al = tex[..., 3]
            istrans = bool(((al > 0.05) & (al < 0.9)).any())
            for tri in ((0,1,2), (0,2,3)):
                self._tri(img, zb, P[list(tri)], UV[list(tri)], tex, shade, False)
                if istrans: trans.append((P[list(tri)], UV[list(tri)], tex, shade))
        trans.sort(key=lambda t: -t[0][:, 2].mean())
        for P, UV, tex, shade in trans: self._tri(img, zb, P, UV, tex, shade, True)
        out = Image.fromarray((np.clip(img, 0, 1)*255).astype(np.uint8))
        if path: out.save(path)
        return out
    def _tri(self, img, zb, P, UV, tex, shade, blend):
        H, W = zb.shape
        xmin = max(int(math.floor(P[:,0].min())), 0); xmax = min(int(math.ceil(P[:,0].max())), W-1)
        ymin = max(int(math.floor(P[:,1].min())), 0); ymax = min(int(math.ceil(P[:,1].max())), H-1)
        if xmin > xmax or ymin > ymax: return
        (x0,y0),(x1,y1),(x2,y2) = P[:, :2]; den = (y1-y2)*(x0-x2) + (x2-x1)*(y0-y2)
        if abs(den) < 1e-9: return
        xs, ys = np.meshgrid(np.arange(xmin, xmax+1)+0.5, np.arange(ymin, ymax+1)+0.5)
        w0 = ((y1-y2)*(xs-x2) + (x2-x1)*(ys-y2))/den; w1 = ((y2-y0)*(xs-x2) + (x0-x2)*(ys-y2))/den; w2 = 1-w0-w1
        m = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
        if not m.any(): return
        z = w0*P[0,2] + w1*P[1,2] + w2*P[2,2]; sub = zb[ymin:ymax+1, xmin:xmax+1]; m &= z < sub - 1e-4
        if not m.any(): return
        u = w0*UV[0,0] + w1*UV[1,0] + w2*UV[2,0]; v = w0*UV[0,1] + w1*UV[1,1] + w2*UV[2,1]
        th, tw = tex.shape[:2]
        c = tex[np.clip((v*th).astype(int), 0, th-1), np.clip((u*tw).astype(int), 0, tw-1)]; a = c[..., 3]
        m &= ((a > 0.05) & (a < 0.9)) if blend else (a >= 0.9)
        if not m.any(): return
        reg = img[ymin:ymax+1, xmin:xmax+1]; col = c[..., :3]*shade
        if blend:
            aa = a[..., None]; reg[m] = (reg*(1-aa) + col*aa)[m]
        else:
            reg[m] = col[m]; sub[m] = z[m]
