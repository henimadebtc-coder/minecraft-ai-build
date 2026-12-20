"""Copies the 26.3 Fabric mod's assets into this Forge 1.20.1 project, adapting the layout:
item model files instead of item definitions, plural data folders, render_type for see-through models.
Run after changing mod/tools/gen_assets.py:  python3 forge-1.20.1/amanbuild/port_assets.py"""
import json, os, shutil, glob
HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "../../mod/src/main/resources")
DST = os.path.join(HERE, "src/main/resources")
for d in ("assets/amanbuild", "data"):
    shutil.rmtree(os.path.join(DST, d), ignore_errors=True)
A, B = os.path.join(SRC, "assets/amanbuild"), os.path.join(DST, "assets/amanbuild")
for sub in ("blockstates", "models/block", "textures", "lang"):
    shutil.copytree(os.path.join(A, sub), os.path.join(B, sub))
if os.path.exists(os.path.join(A, "icon.png")):
    shutil.copy(os.path.join(A, "icon.png"), os.path.join(DST, "icon.png"))
os.makedirs(os.path.join(B, "models/item"), exist_ok=True)
for f in glob.glob(os.path.join(A, "items/*.json")):
    name = os.path.basename(f)
    model = json.load(open(f))["model"]["model"]
    own = os.path.join(A, "models/item", name)
    if os.path.exists(own):
        shutil.copy(own, os.path.join(B, "models/item", name))
    else:
        json.dump({"parent": model}, open(os.path.join(B, "models/item", name), "w"), indent=2)
for f in glob.glob(os.path.join(B, "models/block/*.json")):              # glass needs the translucent layer on 1.20.1
    m = json.load(open(f))
    if "tinted_glass" in json.dumps(m):
        m["render_type"] = "minecraft:translucent"
        json.dump(m, open(f, "w"), indent=2)
shutil.copytree(os.path.join(SRC, "data/amanbuild/loot_table"), os.path.join(DST, "data/amanbuild/loot_tables"))
shutil.copytree(os.path.join(SRC, "data/minecraft/tags/block"), os.path.join(DST, "data/minecraft/tags/blocks"))
print("ported", len(glob.glob(os.path.join(B, "models/item/*.json"))), "items")
