"""Block state helpers: Y() checks every Yuushya id and property against the jar, V() is vanilla, export() writes .schem and .litematic.
Reads the unpacked assets folder of the Yuushya Townscape jar: set YUUSHYA_ASSETS=/path/to/x/assets, or unzip the jar into tools/preview/x
(that folder is git-ignored: the textures are not ours to publish). Copy mod/src/main/resources/assets/amanbuild next to it."""
import json, os
BS = os.path.join(os.environ.get("YUUSHYA_ASSETS", os.path.join(os.path.dirname(os.path.abspath(__file__)), "x", "assets")), "yuushya", "blockstates")
def Y(name, **p):
    f = f"{BS}/{name}.json"
    if not os.path.exists(f): raise SystemExit(f"missing yuushya block: {name}")
    d = json.load(open(f))
    if "variants" in d:
        keys = list(d["variants"].keys())
        props = dict(kv.split("=") for kv in keys[0].split(",")) if keys[0] else {}
        props.update({k: str(v) for k, v in p.items()})
        key = ",".join(f"{k}={v}" for k, v in props.items())
        want = set(key.split(",")) if key else set()
        if not any(set(k.split(",")) == want or (not k and not want) for k in keys):
            raise SystemExit(f"bad state {name}[{key}]")
        p = props
    return f"yuushya:{name}" + ("[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]" if p else "")

def V(name, **p):
    return f"minecraft:{name}" + ("[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]" if p else "")

LEFT = {"south": (1, 0), "north": (-1, 0), "east": (0, -1), "west": (0, 1)}
def window_grid(put, cells, facing, kind="black_windows_0"):
    lx, lz = LEFT[facing]
    for (x, y, z) in cells:
        l = (x + lx, y, z + lz) in cells; r = (x - lx, y, z - lz) in cells
        pos = "middle" if l and r else "right" if l else "left" if r else "none"
        up = (x, y + 1, z) in cells; dn = (x, y - 1, z) in cells
        ypos = "middle" if up and dn else "bottom" if up else "top" if dn else "none"
        put(x, y, z, Y(kind, facing=facing, pos=pos, ypos=ypos))

import nbtlib
from nbtlib import Compound, Int, Short, ByteArray
from litemapy import Region, BlockState
def export(blocks, W, H, L, stem, name, DV=4764):
    palette = {"minecraft:air": 0}; data = bytearray()
    def varint(v):
        out = bytearray()
        while True:
            b = v & 0x7F; v >>= 7
            out.append(b | 0x80 if v else b)
            if not v: return out
    for y in range(H):
        for z in range(L):
            for x in range(W):
                b = blocks.get((x, y, z), "minecraft:air")
                if b not in palette: palette[b] = len(palette)
                data += varint(palette[b])
    schem = Compound({"Version": Int(2), "DataVersion": Int(DV), "Width": Short(W), "Height": Short(H), "Length": Short(L),
        "Offset": nbtlib.IntArray([0, 0, 0]), "PaletteMax": Int(len(palette)),
        "Palette": Compound({k: Int(v) for k, v in palette.items()}),
        "BlockData": ByteArray([b if b < 128 else b - 256 for b in data]),
        "Metadata": Compound({"Name": nbtlib.String(name)})})
    nbtlib.File(schem, root_name="Schematic").save(stem + ".schem", gzipped=True)
    reg = Region(0, 0, 0, W, H, L)
    for (x, y, z), b in blocks.items():
        n, _, p = b.partition("["); kw = {}
        if p:
            for kv in p.rstrip("]").split(","):
                k, v = kv.split("="); kw[k] = v
        reg[x, y, z] = BlockState(n, **kw)
    s = reg.as_schematic(name=name, author="Claude", description="Yuushya Townscape, MC 26.1")
    s.mc_version = DV
    s.save(stem + ".litematic")
