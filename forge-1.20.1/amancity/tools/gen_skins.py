"""Paints the citizen skins (64x64, player-skin layout) and a preview sheet.
Usage: python3 gen_skins.py [preview.png]"""
import os, sys, random
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "../src/main/resources/assets/amancity/textures/entity/citizen")
os.makedirs(OUT, exist_ok=True)

# box UV layout: part -> (u, v, w, h, d)
PART = {"head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "jacket": (16, 32, 8, 12, 4),
        "rarm": (40, 16, 4, 12, 4), "rsleeve": (40, 32, 4, 12, 4), "rleg": (0, 16, 4, 12, 4), "rpant": (0, 32, 4, 12, 4),
        "larm": (32, 48, 4, 12, 4), "lsleeve": (48, 48, 4, 12, 4), "lleg": (16, 48, 4, 12, 4), "lpant": (0, 48, 4, 12, 4)}
def faces(part):
    u, v, w, h, d = PART[part]
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

class Skin:
    def __init__(self, seed):
        self.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); self.px = self.im.load(); self.r = random.Random(seed)
    def put(self, x, y, c, noise=6):
        n = self.r.randint(-noise, noise) if noise else 0
        self.px[x, y] = tuple(max(0, min(255, v + n)) for v in c[:3]) + (c[3] if len(c) > 3 else 255,)
    def face(self, part, side, col, rows=None, noise=6):
        x0, y0, w, h = faces(part)[side]
        for y in range(h):
            if rows and not (rows[0] <= y < rows[1]): continue
            for x in range(w): self.put(x0 + x, y0 + y, col, noise)
    def box(self, part, col, rows=None, noise=6, sides=("top", "bottom", "right", "front", "left", "back")):
        for s in sides:
            if rows and s in ("top", "bottom"):
                if s == "top" and rows[0] != 0: continue
                if s == "bottom" and rows[1] < PART[part][3]: continue
            self.face(part, s, col, rows, noise)
    def dot(self, part, side, x, y, col, noise=3):
        x0, y0, w, h = faces(part)[side]
        if 0 <= x < w and 0 <= y < h: self.put(x0 + x, y0 + y, col, noise)
    def ring(self, part, y, col, noise=3):
        for s in ("front", "back", "left", "right"):
            x0, y0, w, h = faces(part)[s]
            for x in range(w): self.put(x0 + x, y0 + y, col, noise)

SKIN = [(244, 208, 178), (226, 182, 146), (200, 150, 110), (168, 118, 84)]
HAIR = [(30, 24, 22), (52, 36, 28), (92, 60, 36), (20, 20, 24), (150, 150, 152)]

def head(s, skin, hair, style="short", eyes=(40, 40, 46)):
    s.box("head", skin)
    # hair: top, back, upper rows of the sides and front
    s.face("head", "top", hair); s.face("head", "back", hair, (0, 7 if style == "long" else 5))
    for side in ("left", "right"): s.face("head", side, hair, (0, 6 if style == "long" else 3))
    s.face("head", "front", hair, (0, 2))
    if style == "long":
        for y in range(2, 7): s.dot("head", "front", 0, y, hair); s.dot("head", "front", 7, y, hair)
    if style == "bald":
        s.face("head", "top", tuple(int(c * 0.93) for c in skin)); s.face("head", "back", skin); s.face("head", "front", skin, (0, 2))
        for side in ("left", "right"): s.face("head", side, skin, (0, 3))
    # face: brows, eyes with whites, nose shade, mouth
    for x in (1, 2, 5, 6): s.dot("head", "front", x, 3, tuple(int(c * 0.55) for c in (hair if style != "bald" else skin)))
    s.dot("head", "front", 1, 4, (245, 245, 245)); s.dot("head", "front", 2, 4, eyes)
    s.dot("head", "front", 5, 4, eyes); s.dot("head", "front", 6, 4, (245, 245, 245))
    s.dot("head", "front", 3, 5, tuple(int(c * 0.9) for c in skin)); s.dot("head", "front", 4, 5, tuple(int(c * 0.9) for c in skin))
    s.dot("head", "front", 3, 6, (172, 96, 88)); s.dot("head", "front", 4, 6, (172, 96, 88))

def limbs(s, skin, sleeve, arm_rows, pants, shoes, pant_rows=(0, 12)):
    for a in ("rarm", "larm"):
        s.box(a, skin); s.box(a, sleeve, arm_rows)
    for l in ("rleg", "lleg"):
        s.box(l, pants, pant_rows); s.box(l, shoes, (10, 12))

def outfit(name, seed, skin_i=0, hair_i=0, style="short"):
    s = Skin(seed); r = s.r
    skin = SKIN[skin_i]; hair = HAIR[hair_i]
    head(s, skin, hair, style)
    if name.startswith("resident"):
        top = r.choice([(214, 64, 58), (52, 86, 160), (238, 238, 232), (70, 130, 80), (240, 196, 60), (130, 90, 160), (230, 140, 160)])
        pants = r.choice([(54, 74, 120), (60, 60, 66), (180, 160, 120), (40, 52, 90)])
        s.box("body", top); limbs(s, skin, top, (0, 4 if r.random() < 0.6 else 12), pants, (240, 240, 240) if r.random() < 0.5 else (40, 40, 44))
        if r.random() < 0.4:                                      # hoodie / jacket strings or a print
            s.dot("body", "front", 3, 2, (250, 250, 250)); s.dot("body", "front", 4, 2, (250, 250, 250))
        if style == "long" and r.random() < 0.6:                  # dress
            dress = r.choice([(200, 80, 100), (90, 130, 190), (240, 230, 210)])
            s.box("body", dress)
            for l in ("rleg", "lleg"): s.box(l, dress, (0, 6)); s.box(l, skin, (6, 10))
        s.ring("body", 11, tuple(int(c * 0.8) for c in pants))
    elif name == "shopkeeper":
        shirt = (236, 236, 230); apron = r.choice([(46, 120, 76), (170, 40, 44), (40, 70, 140)])
        s.box("body", shirt); limbs(s, skin, shirt, (0, 4), (60, 60, 66), (40, 40, 44))
        s.face("body", "front", apron, (2, 12)); s.face("body", "front", shirt, (0, 2))
        for l in ("rleg", "lleg"): s.face(l, "front", apron, (0, 5))
        s.dot("body", "front", 5, 4, (250, 250, 250)); s.dot("body", "front", 6, 4, (250, 250, 250))       # name tag
        s.ring("head", 1, (250, 250, 250)) if r.random() < 0.5 else None                                    # headband
    elif name == "chef":
        white = (244, 244, 240)
        s.box("body", white); limbs(s, skin, white, (0, 12), (40, 40, 40), (30, 30, 30))
        for y in range(2, 11, 3): s.dot("body", "front", 2, y, (60, 60, 60)); s.dot("body", "front", 5, y, (60, 60, 60))
        for l in ("rleg", "lleg"):
            for y in range(12):
                for x in range(4):
                    if (x + y) % 2 == 0: s.dot(l, "front", x, y, (230, 230, 230)); s.dot(l, "back", x, y, (230, 230, 230))
        s.box("hat", white, (0, 3)); s.face("hat", "top", white)                                             # toque
    elif name == "office":
        suit = r.choice([(36, 44, 66), (50, 50, 54), (28, 28, 32)]); tie = r.choice([(160, 30, 40), (40, 70, 150), (90, 40, 110)])
        s.box("body", suit); limbs(s, skin, suit, (0, 12), suit, (24, 24, 26))
        for y in range(0, 5): s.dot("body", "front", 3, y, (245, 245, 245)); s.dot("body", "front", 4, y, (245, 245, 245))
        for y in range(1, 6): s.dot("body", "front", 3 + (y % 2), y, tie)
        s.dot("body", "front", 3, 0, tie)
    elif name == "police":
        shirt = (58, 104, 176); navy = (24, 32, 62); gold = (232, 190, 60)
        s.box("body", shirt); limbs(s, skin, shirt, (0, 4), navy, (16, 16, 18))
        s.ring("body", 9, (20, 20, 20)); s.ring("body", 10, (20, 20, 20))
        s.dot("body", "front", 1, 3, gold); s.dot("body", "front", 6, 3, (220, 220, 230))                     # badge, name plate
        s.face("body", "front", navy, (0, 1))
        for y in range(1, 9): s.dot("body", "front", 4, y, (40, 70, 130))                                   # placket
        # cap: crown navy, black band, visor, gold emblem
        s.box("hat", navy, (0, 3)); s.face("hat", "top", navy); s.ring("hat", 2, (14, 14, 16)); s.dot("hat", "front", 3, 1, gold); s.dot("hat", "front", 4, 1, gold)
    elif name == "soldier":
        base = (88, 104, 60); spots = [(64, 78, 42), (120, 118, 78), (54, 54, 36)]
        def camo(part, rows=None):
            s.box(part, base, rows)
            fs = faces(part)
            for side, (x0, y0, w, h) in fs.items():
                for k in range(w * h // 5):
                    x, y = r.randrange(w), r.randrange(h)
                    if rows and not (rows[0] <= y < rows[1]): continue
                    s.put(x0 + x, y0 + y, r.choice(spots), 4)
        camo("body"); [camo(a, (0, 12)) for a in ("rarm", "larm")]; [camo(l) for l in ("rleg", "lleg")]
        for a in ("rarm", "larm"): s.box(a, (60, 64, 48), (10, 12))                                          # gloves
        for l in ("rleg", "lleg"): s.box(l, (34, 30, 26), (9, 12))                                           # boots
        s.ring("body", 8, (50, 44, 32)); s.dot("body", "front", 3, 8, (150, 140, 90))
        s.box("hat", (80, 92, 56), (0, 3)); s.face("hat", "top", (80, 92, 56))                              # helmet
        s.ring("hat", 3, (60, 70, 44))
    elif name == "farmer":
        shirt = r.choice([(200, 70, 60), (90, 120, 170), (236, 230, 210)]); denim = (60, 86, 140); straw = (222, 196, 112)
        s.box("body", shirt); limbs(s, skin, shirt, (0, 4), denim, (92, 64, 40))
        s.face("body", "front", denim, (4, 12)); s.face("body", "back", denim, (4, 12))
        for y in range(0, 4): s.dot("body", "front", 1, y, denim); s.dot("body", "front", 6, y, denim)        # straps
        s.dot("body", "front", 1, 4, (210, 190, 60)); s.dot("body", "front", 6, 4, (210, 190, 60))
        for p, lo in (("rarm", (0, 4)),):
            pass
        if shirt == (200, 70, 60):                                                                          # plaid
            for part in ("body", "rarm", "larm"):
                for side, (x0, y0, w, h) in faces(part).items():
                    for y in range(h):
                        for x in range(w):
                            if (x % 3 == 0 or y % 3 == 0) and s.px[x0 + x, y0 + y][:3] != denim and s.px[x0 + x, y0 + y][3] and s.px[x0 + x, y0 + y][:3] not in (skin,):
                                if abs(s.px[x0 + x, y0 + y][0] - 200) < 20: s.put(x0 + x, y0 + y, (150, 40, 36), 3)
        s.box("hat", straw, (0, 2)); s.face("hat", "top", straw); s.ring("hat", 1, (150, 60, 40))
    elif name == "monk":
        robe = r.choice([(222, 130, 40), (96, 92, 86)]); sash = (128, 60, 30) if robe[0] > 150 else (40, 38, 36)
        s.box("body", robe); limbs(s, skin, robe, (0, 10), robe, (110, 80, 50), (0, 11))
        for y in range(12): s.dot("body", "front", min(7, y * 8 // 12), y, sash); s.dot("body", "back", 7 - min(7, y * 8 // 12), y, sash)
        for y in range(6): s.dot("body", "front", 3, y + 5, tuple(int(c * 0.85) for c in robe))
    elif name == "volunteer":
        vest = r.choice([(70, 160, 80), (232, 120, 50)]); shirt = (240, 240, 236)
        s.box("body", vest); limbs(s, skin, shirt, (0, 6), (62, 72, 104), (240, 240, 240)); s.face("body", "front", shirt, (0, 1))
        for x, y in ((2, 3), (3, 3), (4, 3), (5, 3), (3, 2), (4, 2), (2, 4), (5, 4), (3, 4), (4, 4)): s.dot("body", "front", x, y, (250, 236, 190))     # a loaf on the chest
        for x in range(1, 7): s.dot("body", "back", x, 3, (250, 250, 250)); s.dot("body", "back", x, 6, (250, 250, 250))
        s.box("hat", vest, (0, 2)); s.face("hat", "top", vest)
    elif name == "conductor":
        suit = (28, 44, 84); gold = (226, 186, 74); s.box("body", suit); limbs(s, skin, suit, (0, 11), (24, 30, 52), (18, 18, 22))
        for y in range(0, 4): s.dot("body", "front", 3, y, (244, 244, 246)); s.dot("body", "front", 4, y, (244, 244, 246))
        s.dot("body", "front", 3, 2, (190, 40, 48)); s.dot("body", "front", 4, 3, (190, 40, 48))
        for y in (5, 7, 9): s.dot("body", "front", 3, y, gold)
        [s.ring(a, 9, gold) for a in ("rarm", "larm")]; s.box("hat", suit, (0, 3)); s.face("hat", "top", suit); s.ring("hat", 2, (190, 40, 48)); s.dot("hat", "front", 3, 1, gold); s.dot("hat", "front", 4, 1, gold);
    elif name in ("engineer", "worker"):
        eng = name == "engineer"; suit = (44, 92, 160) if eng else r.choice([(232, 120, 40), (70, 78, 92)]); hi = (236, 230, 90); hat = (246, 246, 246) if eng else (246, 196, 40)
        s.box("body", suit); limbs(s, skin, suit, (0, 11), suit, (46, 40, 34))
        s.ring("body", 5, hi); s.ring("body", 6, (214, 216, 220)); [s.ring(a, 5, hi) for a in ("rarm", "larm")]; [s.ring(l, 6, hi) for l in ("rleg", "lleg")]
        for y in range(0, 12): s.dot("body", "front", 3, y, tuple(int(c * .7) for c in suit))
        s.dot("body", "front", 6, 2, (250, 250, 250)); s.box("hat", hat, (0, 3)); s.face("hat", "top", hat); s.ring("hat", 2, tuple(int(c * .82) for c in hat)); s.dot("hat", "front", 3, 1, (60, 110, 200)); s.dot("hat", "front", 4, 1, (60, 110, 200))
    elif name == "scientist":
        coat = (244, 246, 248); s.box("body", coat); limbs(s, skin, coat, (0, 11), (56, 60, 74), (34, 34, 38)); inner = r.choice([(90, 130, 190), (120, 70, 140)])
        for y in range(0, 6): s.dot("body", "front", 3, y, inner); s.dot("body", "front", 4, y, inner)
        for l in ("rleg", "lleg"): s.box(l, coat, (0, 5))
        for y in range(6, 12): s.dot("body", "front", 4, y, (206, 210, 216))
        s.dot("body", "front", 1, 3, (60, 90, 200)); s.dot("body", "front", 6, 3, (230, 70, 60))
        for x in (0, 1, 2, 3, 4, 5, 6, 7): s.dot("head", "front", x, 4, (40, 40, 46)) if x in (0, 3, 4, 7) else s.dot("head", "front", x, 4, (170, 214, 236))     # glasses
    return s.im

SKINS = {
    "resident_0": ("resident", 1, 0, 0, "short"), "resident_1": ("resident", 2, 1, 2, "long"), "resident_2": ("resident", 3, 2, 1, "short"),
    "resident_3": ("resident", 4, 0, 3, "long"), "resident_4": ("resident", 5, 3, 0, "short"), "resident_5": ("resident", 6, 1, 4, "short"),
    "shopkeeper_0": ("shopkeeper", 7, 0, 1, "short"), "shopkeeper_1": ("shopkeeper", 8, 1, 0, "long"), "shopkeeper_2": ("shopkeeper", 18, 2, 2, "short"),
    "chef_0": ("chef", 9, 1, 0, "short"), "chef_1": ("chef", 19, 0, 1, "short"),
    "office_0": ("office", 10, 0, 3, "short"), "office_1": ("office", 11, 1, 1, "long"), "office_2": ("office", 20, 2, 0, "short"),
    "police_0": ("police", 12, 0, 0, "short"), "police_1": ("police", 13, 2, 1, "long"),
    "soldier_0": ("soldier", 14, 1, 0, "short"), "soldier_1": ("soldier", 15, 3, 3, "short"),
    "farmer_0": ("farmer", 16, 2, 2, "short"), "farmer_1": ("farmer", 17, 1, 4, "short"),
    "monk_0": ("monk", 21, 0, 0, "bald"), "monk_1": ("monk", 22, 2, 0, "bald"),
    "conductor_0": ("conductor", 31, 0, 1, "short"), "conductor_1": ("conductor", 32, 1, 3, "long"),
    "volunteer_0": ("volunteer", 23, 0, 1, "short"), "volunteer_1": ("volunteer", 24, 1, 0, "long"), "engineer_0": ("engineer", 25, 0, 0, "short"), "engineer_1": ("engineer", 26, 2, 1, "long"),
    "worker_0": ("worker", 27, 2, 3, "short"), "worker_1": ("worker", 28, 3, 0, "short"), "scientist_0": ("scientist", 29, 0, 4, "short"), "scientist_1": ("scientist", 30, 1, 3, "long"),
}
for fn, (kind, seed, sk, hr, st) in SKINS.items():
    outfit(kind, seed, sk, hr, st).save(os.path.join(OUT, fn + ".png"))
print("skins:", len(SKINS))

if len(sys.argv) > 1:   # front-view preview: head + hat, body, arms, legs, scaled up
    S = 12
    def front(im):
        c = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
        def blit(part, dx, dy, over=None):
            x0, y0, w, h = faces(part)["front"]
            c.alpha_composite(im.crop((x0, y0, x0 + w, y0 + h)), (dx, dy))
        blit("head", 4, 0); blit("hat", 4, 0); blit("body", 4, 8); blit("rarm", 0, 8); blit("larm", 12, 8); blit("rleg", 4, 20); blit("lleg", 8, 20)
        return c.resize((16 * S, 32 * S), Image.NEAREST)
    names = list(SKINS)
    sheet = Image.new("RGB", (len(names) * (16 * S + 20) + 20, 32 * S + 60), (236, 234, 228))
    d = ImageDraw.Draw(sheet)
    for i, n in enumerate(names):
        im = Image.open(os.path.join(OUT, n + ".png")).convert("RGBA")
        sheet.paste(front(im), (20 + i * (16 * S + 20), 20), front(im))
        d.text((20 + i * (16 * S + 20), 32 * S + 30), n, fill=(30, 30, 30))
    sheet.save(sys.argv[1])
