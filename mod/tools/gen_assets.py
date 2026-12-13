"""Generates every resource file for the 安缦建材 (amanbuild) mod.
Run from the mod folder:  python3 tools/gen_assets.py
To add a block: register it in ModBlocks.java, then add an entry to BLOCKS below."""
import json, os, shutil
import numpy as np
from PIL import Image

NS = "amanbuild"
ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
A, D = os.path.join(ROOT, "assets", NS), os.path.join(ROOT, "data")
for p in (A, os.path.join(D, NS)):
    shutil.rmtree(p, ignore_errors=True)

def W(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(obj, Image.Image):
        obj.save(path)
    else:
        with open(path, "w", encoding="utf-8") as f:
            json.dump(obj, f, ensure_ascii=False, indent=2)

rng = np.random.default_rng(7)
def img(a):
    a = np.clip(a, 0, 255).astype(np.uint8)
    if a.shape[2] == 3:
        a = np.concatenate([a, np.full(a.shape[:2] + (1,), 255, np.uint8)], 2)
    return Image.fromarray(a, "RGBA")
def noise(s): return rng.normal(0, s, (16, 16, 1))
def fluted(base, shades, grain):
    a = np.zeros((16, 16, 3))
    for x in range(16):
        a[:, x] = np.array(base) * shades[x % len(shades)]
    return a + noise(grain)

# ------------------------------------------------------------------ textures
T = os.path.join(A, "textures", "block")
BLACK, HINOKI = (46, 47, 50), (214, 170, 112)
W(f"{T}/fluted_black_concrete.png", img(fluted(BLACK, [0.70, 0.95, 1.08, 1.0, 0.86, 0.62], 3.0)))
W(f"{T}/black_concrete.png", img(np.ones((16, 16, 3)) * BLACK + noise(2.5)))
hk = fluted(HINOKI, [0.80, 0.95, 1.04, 1.0, 0.92, 0.74], 2.0)
W(f"{T}/fluted_hinoki.png", img(hk))
hp = np.ones((16, 16, 3)) * HINOKI + noise(2.0)
hp[:, ::3] *= 0.95
W(f"{T}/hinoki.png", img(hp))
g = np.zeros((16, 16, 4)); g[..., :3] = (58, 72, 78); g[..., 3] = 110   # translucent -> renders in the translucent layer
g[0, :, 3] = g[-1, :, 3] = 150
W(f"{T}/tinted_glass.png", Image.fromarray(g.astype(np.uint8), "RGBA"))

def door_half(base, groove, handle, top):
    a = np.ones((16, 16, 3)) * base + noise(1.5)
    for x in range(16):
        a[:, x] *= 1 + 0.025 * np.sin(x * 2.3)
    a[:, 0] = a[:, 15] = groove
    a[0 if top else 15, :] = groove
    if not top:
        a[3:13, 12] = handle                    # slim pull on the latch side
    return img(a)
for name, base, groove, handle in (("black_door", (24, 24, 26), (10, 10, 11), (70, 70, 74)),
                                   ("hinoki_door", (206, 162, 106), (150, 112, 70), (40, 40, 42))):
    W(f"{T}/{name}_top.png", door_half(base, groove, handle, True))
    W(f"{T}/{name}_bottom.png", door_half(base, groove, handle, False))
    icon = np.zeros((16, 16, 4), np.uint8)
    icon[1:15, 4:12, :3] = base; icon[1:15, 4:12, 3] = 255
    icon[1:15, 4, :3] = icon[1:15, 11, :3] = groove
    icon[8:11, 10, :3] = handle
    W(os.path.join(A, "textures", "item", f"{name}.png"), Image.fromarray(icon, "RGBA"))

s = np.zeros((16, 16, 3)); s[:, :] = (176, 136, 92); s[2:14, 3:13] = (236, 231, 218)
for (y, x) in [(4, 11), (5, 10), (6, 10), (6, 9), (7, 8), (8, 8), (8, 7), (9, 6), (10, 6), (10, 5), (11, 5), (7, 9), (9, 9), (12, 5)]:
    s[y, x] = (40, 38, 36)
for (y, x) in [(5, 9), (7, 7), (9, 8), (11, 6), (6, 11)]:
    s[y, x] = (196, 92, 96)
s[0:2], s[14:16] = (60, 44, 30), (60, 44, 30)
W(f"{T}/scroll_plum.png", img(s + noise(1.2)))
ic = Image.open(f"{T}/fluted_black_concrete.png").resize((64, 64), Image.NEAREST)
W(os.path.join(A, "icon.png"), ic)

# ------------------------------------------------------------------ models
M = os.path.join(A, "models", "block")
def tx(n): return f"{NS}:block/{n}"
def box(f, t, texture, faces="north south east west up down"):
    return {"from": f, "to": t, "faces": {d: {"texture": texture} for d in faces.split()}}
def column(side, end): return {"parent": "minecraft:block/cube_column", "textures": {"side": tx(side), "end": tx(end)}}
def slats(fin):
    els = [box([x, 0, 0], [x + 2, 16, 6], "#fin") for x in (1, 5, 9, 13)]
    els.append(box([0, 0, 8], [16, 16, 9], "#glass", "north south"))
    return {"parent": "minecraft:block/block", "textures": {"fin": tx(fin), "glass": tx("tinted_glass"), "particle": tx(fin)}, "elements": els}
W(f"{M}/fluted_black_concrete.json", column("fluted_black_concrete", "black_concrete"))
W(f"{M}/fluted_hinoki.json", column("fluted_hinoki", "hinoki"))
W(f"{M}/black_concrete_slats.json", slats("black_concrete"))
W(f"{M}/hinoki_slats.json", slats("fluted_hinoki"))
W(f"{M}/scroll_plum.json", {"parent": "minecraft:block/block", "textures": {"s": tx("scroll_plum"), "particle": tx("scroll_plum")},
                            "elements": [box([4, 1, 0], [12, 31, 0.6], "#s")]})
DOOR_PARTS = ["bottom_left", "bottom_left_open", "bottom_right", "bottom_right_open", "top_left", "top_left_open", "top_right", "top_right_open"]
for door in ("black_door", "hinoki_door"):
    for part in DOOR_PARTS:
        W(f"{M}/{door}_{part}.json", {"parent": f"minecraft:block/door_{part}",
                                      "textures": {"bottom": tx(f"{door}_bottom"), "top": tx(f"{door}_top")}})

# ------------------------------------------------------------------ blockstates
BS = os.path.join(A, "blockstates")
FACE_Y = {"north": 0, "east": 90, "south": 180, "west": 270}
def facing(model):
    return {"variants": {f"facing={f}": dict({"model": f"{NS}:block/{model}"}, **({"y": y} if y else {})) for f, y in FACE_Y.items()}}
def single(model): return {"variants": {"": {"model": f"{NS}:block/{model}"}}}
DOOR_BASE_Y = {"east": 0, "south": 90, "west": 180, "north": 270}    # vanilla door convention
def door_states(door):
    v = {}
    for f, by in DOOR_BASE_Y.items():
        for half, part in (("lower", "bottom"), ("upper", "top")):
            for hinge in ("left", "right"):
                for opened in ("false", "true"):
                    y = by
                    if opened == "true":
                        y = (by + (90 if hinge == "left" else 270)) % 360
                    m = f"{NS}:block/{door}_{part}_{hinge}" + ("_open" if opened == "true" else "")
                    v[f"facing={f},half={half},hinge={hinge},open={opened}"] = dict({"model": m}, **({"y": y} if y else {}))
    return {"variants": v}

# name -> (zh, en, blockstate, item-model, tool, door?)
BLOCKS = {
    "fluted_black_concrete": ("竖纹黑混凝土", "Fluted Black Concrete", single("fluted_black_concrete"), "block", "pickaxe"),
    "black_concrete_slats": ("竖格栅玻璃·黑混凝土", "Black Concrete Slat Glazing", facing("black_concrete_slats"), "block", "pickaxe"),
    "fluted_hinoki": ("竖纹桧木墙板", "Fluted Hinoki Panel", single("fluted_hinoki"), "block", "axe"),
    "hinoki_slats": ("竖格栅玻璃·桧木", "Hinoki Slat Glazing", facing("hinoki_slats"), "block", "axe"),
    "black_door": ("纯黑木门", "Black Wood Door", door_states("black_door"), "flat", "axe"),
    "hinoki_door": ("桧木门", "Hinoki Door", door_states("hinoki_door"), "flat", "axe"),
    "scroll_plum": ("梅花挂轴", "Plum Blossom Hanging Scroll", facing("scroll_plum"), "block", None),
}
zh, en = {"itemGroup.amanbuild.main": "安缦建材"}, {"itemGroup.amanbuild.main": "Aman Build"}
tools = {"pickaxe": [], "axe": []}
for n, (z, e, bs, item, tool) in BLOCKS.items():
    W(f"{BS}/{n}.json", bs)
    if item == "flat":
        W(os.path.join(A, "models", "item", f"{n}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{n}"}})
        item_model = f"{NS}:item/{n}"
    else:
        item_model = f"{NS}:block/{n}"
    W(os.path.join(A, "items", f"{n}.json"), {"model": {"type": "minecraft:model", "model": item_model}})
    zh[f"block.{NS}.{n}"], en[f"block.{NS}.{n}"] = z, e
    entry = {"type": "minecraft:item", "name": f"{NS}:{n}"}
    if "door" in n:
        entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"{NS}:{n}", "properties": {"half": "lower"}}]
    W(os.path.join(D, NS, "loot_table", "blocks", f"{n}.json"),
      {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    if tool:
        tools[tool].append(f"{NS}:{n}")
W(os.path.join(A, "lang", "zh_cn.json"), zh)
W(os.path.join(A, "lang", "en_us.json"), en)
for tool, vals in tools.items():
    W(os.path.join(D, "minecraft", "tags", "block", "mineable", f"{tool}.json"), {"replace": False, "values": vals})
print("generated", len(BLOCKS), "blocks")
