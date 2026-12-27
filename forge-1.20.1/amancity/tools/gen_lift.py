"""Textures, block models and block states of the lift. Usage: python3 gen_lift.py"""
import os, json, random
from PIL import Image, ImageDraw
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/resources/assets/amancity"); T = A + "/textures/block"; M = A + "/models/block"; S = A + "/blockstates"
R = random.Random(5)
def steel(w, h, base=(176, 182, 188), n=5):           # brushed: noise along the columns
    im = Image.new("RGBA", (w, h)); p = im.load(); col = [R.randint(-n, n) for _ in range(w)]
    for x in range(w):
        for y in range(h): d = col[x] + R.randint(-2, 2); p[x, y] = tuple(max(0, min(255, c + d)) for c in base) + (255,)
    return im
def shade(im, box, k): p = im.load(); [p.__setitem__((x, y), tuple(max(0, min(255, int(c * k))) for c in p[x, y][:3]) + (255,)) for x in range(box[0], box[2]) for y in range(box[1], box[3])]
def save(im, n): im.save(f"{T}/{n}.png")
# landing door, one leaf 16 x 32 cut in two halves; the seam is on the inner edge
d = steel(16, 32); shade(d, (0, 0, 1, 32), 1.14); shade(d, (15, 0, 16, 32), .55); shade(d, (0, 0, 16, 1), .7); shade(d, (0, 31, 16, 32), .6); shade(d, (3, 4, 4, 28), 1.12); shade(d, (4, 4, 5, 28), .86)
save(d.crop((0, 0, 16, 16)), "lift_door_upper"); save(d.crop((0, 16, 16, 32)), "lift_door_lower")
# cabin: warm wood panels between steel strips, stone floor, ceiling with light panels
w = steel(32, 32, (150, 112, 74), 7); [shade(w, (x, 0, x + 1, 32), .62) for x in (10, 21)]; dr = ImageDraw.Draw(w); dr.rectangle((0, 0, 31, 2), fill=(182, 188, 194, 255)); dr.rectangle((0, 27, 31, 31), fill=(150, 156, 162, 255)); dr.line((0, 26, 31, 26), fill=(96, 100, 106, 255)); save(w, "lift_wall")
f = steel(32, 32, (74, 78, 86), 3); [shade(f, (0, y, 32, y + 1), .7) for y in (0, 16)]; [shade(f, (x, 0, x + 1, 32), .7) for x in (0, 16)]; save(f, "lift_floor")
c = steel(32, 32, (200, 204, 208), 2); dr = ImageDraw.Draw(c)
for x in (4, 18): dr.rectangle((x, 4, x + 9, 27), fill=(255, 250, 232, 255), outline=(150, 154, 160, 255))
save(c, "lift_ceiling")
# panel in the cabin
q = steel(16, 32, (120, 126, 134), 2); dr = ImageDraw.Draw(q); dr.rectangle((3, 2, 12, 7), fill=(16, 18, 22, 255)); dr.line((7, 3, 7, 6), fill=(255, 140, 60, 255)); dr.line((8, 3, 8, 6), fill=(255, 140, 60, 255))
for y in range(10, 29, 3):
    for x in (3, 7, 11): dr.rectangle((x, y, x + 1, y + 1), fill=(250, 240, 200, 255) if (x, y) != (7, 25) else (120, 240, 150, 255))
save(q, "lift_panel")
# call button 6 x 12 in a 16 x 16 sheet, dark and lit
for n, on in (("lift_call", 0), ("lift_call_on", 1)):
    q = steel(16, 16, (150, 156, 164), 2); dr = ImageDraw.Draw(q); dr.rectangle((5, 3, 10, 14), outline=(92, 96, 104, 255)); dr.rectangle((6, 4, 9, 6), fill=(16, 18, 22, 255)); dr.point([(7, 5), (8, 5)], fill=(255, 140, 60, 255))
    k = (255, 176, 70, 255) if on else (232, 236, 240, 255); dr.rectangle((7, 8, 8, 9), fill=k); dr.rectangle((7, 11, 8, 12), fill=k); save(q, n)
r = steel(16, 16, (126, 132, 140), 4); save(r, "lift_rail")
def face(t, uv=(0, 0, 16, 16)): return {"texture": "#" + t, "uv": list(uv)}
def el(a, b, tex, uv=(0, 0, 16, 16), only=None, shade=True): e = {"from": list(a), "to": list(b), "faces": {k: face(tex, uv) for k in (only or ("north", "south", "east", "west", "up", "down"))}}; e.update({} if shade else {"shade": False}); return e
def model(n, tex, els): json.dump({"textures": {k: "amancity:block/" + v for k, v in tex.items()}, "elements": els}, open(f"{M}/{n}.json", "w"), indent=1)
a, b = -7.5, 23.5
def low(els):      # model coordinates end at 32, so the cabin (40 high) starts at -15; LiftRenderer lifts it again
    for e in els: e["from"][1] -= 15; e["to"][1] -= 15
    return els
model("lift_cabin", {"particle": "lift_wall", "w": "lift_wall", "f": "lift_floor", "c": "lift_ceiling", "p": "lift_panel", "s": "lift_rail"}, low([
    el((a, -1, a), (b, 0, b), "f"), el((a, 39, a), (b, 40, b), "c", shade=False), el((a, 0, b - 1), (b, 39, b), "w"), el((a, 0, a + 1), (a + 1, 39, b - 1), "w"), el((b - 1, 0, a + 1), (b, 39, b - 1), "w"),
    el((a, 32, a), (b, 39, a + 1), "s"), el((a + 3, 15, b - 2.5), (b - 3, 16, b - 1.5), "s"), el((a + 5, 15, b - 1.5), (a + 6, 16, b - 1), "s"), el((b - 6, 15, b - 1.5), (b - 5, 16, b - 1), "s"),
    el((b - 1.6, 12, -4), (b - 1, 28, 4), "p", only=("west", "up", "down", "north", "south"))]))
model("lift_cabin_left", {"particle": "lift_wall", "l": "lift_door_lower", "u": "lift_door_upper"}, [el((8, 0, a), (b, 16, a + .8), "l"), el((8, 16, a), (b, 32, a + .8), "u")])
model("lift_cabin_right", {"particle": "lift_wall", "l": "lift_door_lower", "u": "lift_door_upper"}, [el((a, 0, a), (8, 16, a + .8), "l", (16, 0, 0, 16)), el((a, 16, a), (8, 32, a + .8), "u", (16, 0, 0, 16))])
# landing doors: facing north = landing on the north side, the plate sits at the shaft side
for half in ("lower", "upper"):
    for hinge, uv in (("left", (0, 0, 16, 16)), ("right", (16, 0, 0, 16))):
        model(f"lift_door_{half}_{hinge}", {"particle": "lift_door_" + half, "t": "lift_door_" + half}, [el((0, 0, 12), (16, 16, 15), "t", uv)])
json.dump({"textures": {"particle": "amancity:block/lift_rail"}, "elements": []}, open(f"{M}/lift_empty.json", "w"))
model("lift_rail", {"particle": "lift_rail", "s": "lift_rail"}, [el((7, 0, 15.6), (9, 16, 16), "s", (7, 0, 9, 16)), el((7.6, 0, 15.2), (8.4, 16, 15.6), "s", (7, 0, 8, 16))])
for n in ("lift_call", "lift_call_on"): model(n, {"particle": "lift_rail", "t": n, "s": "lift_rail"}, [{"from": [5, 1, 15], "to": [11, 13, 16], "faces": {"north": face("t", (5, 3, 11, 15)), **{k: face("s", (0, 0, 1, 12)) for k in ("east", "west", "up", "down")}}}])
Y = {"north": 0, "east": 90, "south": 180, "west": 270}
def states(n, v): json.dump({"variants": v}, open(f"{S}/{n}.json", "w"), indent=1)
def ref(m, f): return {"model": "amancity:block/" + m, **({"y": Y[f]} if Y[f] else {})}
states("lift_shaft", {f"facing={f},rail={r}": ref("lift_rail" if r == "true" else "lift_empty", f) for f in Y for r in ("true", "false")})
states("lift_door", {f"facing={f},half={h},hinge={g},open={o}": ref("lift_empty" if o == "true" else f"lift_door_{h}_{g}", f) for f in Y for h in ("lower", "upper") for g in ("left", "right") for o in ("true", "false")})
states("lift_call", {f"facing={f},ground={g},lit={l}": ref("lift_call_on" if l == "true" else "lift_call", f) for f in Y for g in ("true", "false") for l in ("true", "false")})
print("lift assets written")
