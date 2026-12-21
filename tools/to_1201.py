"""Convert Sponge .schem files made for 26.x into Minecraft 1.20.1 ones: rename the few vanilla blocks
that were renamed since 1.20.1 and set DataVersion 3465. Yuushya and amanbuild block states are the same.
Usage: python3 to_1201.py in.schem [more.schem ...] --out DIR"""
import sys, os, nbtlib
from nbtlib import Int, Compound
RENAME = {"minecraft:short_grass": "minecraft:grass", "minecraft:iron_chain": "minecraft:chain"}
def fix(name):
    base, _, props = name.partition("[")
    base = RENAME.get(base, base)
    return base + ("[" + props if props else "")
args = sys.argv[1:]
out = args[args.index("--out") + 1]; files = args[:args.index("--out")]
os.makedirs(out, exist_ok=True)
for f in files:
    s = nbtlib.load(f)
    root = s.get("Schematic", s)
    pal = root["Palette"]
    newpal = Compound({fix(k): v for k, v in pal.items()})
    if len(newpal) != len(pal):
        raise SystemExit("palette collision in " + f)
    root["Palette"] = newpal
    root["DataVersion"] = Int(3465)
    dst = os.path.join(out, os.path.basename(f).replace(".schem", "_1.20.1.schem"))
    s.save(dst, gzipped=True)
    print(dst, len(newpal), "states")
