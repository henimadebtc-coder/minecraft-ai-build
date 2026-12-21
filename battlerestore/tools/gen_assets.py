#!/usr/bin/env python3
"""Draws the textures and writes models, language files, recipes and loot tables for both versions."""
import json, os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
COMMON = os.path.join(ROOT, "common/src/main/resources")
FABRIC = os.path.join(ROOT, "fabric-26.3/src/main/resources")
FORGE = os.path.join(ROOT, "forge-1.20.1/src/main/resources")
A = "assets/battlerestore/"


def save_json(base, path, data):
    p = os.path.join(base, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent="\t")
        f.write("\n")


def save_png(path, img):
    p = os.path.join(COMMON, A, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


# ---------------------------------------------------------------- block textures
# one colour ramp per mode: waiting for an area (amber), guarding (cyan), rebuilding (green)
MODES = [("8a4b0c", "e08a1e", "ffc75a", "fff1c4"), ("0b5568", "19a7c4", "5fe3f2", "dcfdff"), ("17602a", "35b04a", "7df07c", "e4ffdb")]


def metal(seed, base="3d434b", spread=5):
    r = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    b = rgb(base)
    for y in range(16):
        row = r.randint(-spread, spread) // 2
        for x in range(16):
            d = row + r.randint(-spread, spread) // 2
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in b) + (255,))
    return img


def frame(img, x0, y0, x1, y1, light="6b747f", dark="23272c"):
    for x in range(x0, x1 + 1):
        img.putpixel((x, y0), rgb(light) + (255,))
        img.putpixel((x, y1), rgb(dark) + (255,))
    for y in range(y0, y1 + 1):
        img.putpixel((x0, y), rgb(light) + (255,))
        img.putpixel((x1, y), rgb(dark) + (255,))


def base_texture():
    img = metal(1)
    frame(img, 0, 0, 15, 15)
    frame(img, 1, 1, 14, 14, "4d555e", "30353b")
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel((x, y), rgb("9aa4ae") + (255,))
        img.putpixel((x, y + (1 if y < 8 else -1)), rgb("23272c") + (255,))
    # hazard stripes on the rim (the part the sides of the base plate show)
    for x in range(1, 15):
        for y in (12, 13):
            stripe = (x + y) // 2 % 2 == 0
            img.putpixel((x, y), rgb("c79a2b" if stripe else "24272b") + (255,))
    return img


def side_texture(mode):
    """The body shows x 3..12, y 5..11 of this: a screen with a small skyline."""
    d, m, l, w = MODES[mode]
    img = metal(2, "464d56")
    frame(img, 3, 5, 12, 11, "7a8490", "2a2e34")
    for x in range(4, 12):
        for y in range(6, 11):
            img.putpixel((x, y), rgb("11161b") + (255,))
    heights = [2, 4, 3, 5, 2, 4, 3, 1]
    for i, h in enumerate(heights):
        for k in range(h):
            img.putpixel((4 + i, 10 - k), rgb(l if k == h - 1 else m) + (255,))
    return img


def top_texture():
    img = metal(3, "464d56")
    frame(img, 3, 3, 12, 12, "7a8490", "2a2e34")
    frame(img, 4, 4, 11, 11, "2a2e34", "5c6570")
    return img


def lens_texture(mode):
    d, m, l, w = MODES[mode]
    img = Image.new("RGBA", (16, 16), rgb(m) + (255,))
    for y in range(16):
        for x in range(16):
            edge = min(x - 5, 10 - x, 99)
            c = w if edge >= 2 else l if edge == 1 else m
            if y % 5 == 4:
                c = d if edge < 1 else m
            img.putpixel((x, y), rgb(c) + (255,))
    return img


def block_assets():
    save_png("textures/block/restore_core_base.png", base_texture())
    save_png("textures/block/restore_core_top.png", top_texture())
    for i in range(3):
        save_png(f"textures/block/restore_core_side_{i}.png", side_texture(i))
        save_png(f"textures/block/restore_core_lens_{i}.png", lens_texture(i))

    def faces(tex, uv_side, uv_top, cull=False):
        f = {s: {"uv": uv_side, "texture": tex[0]} for s in ("north", "south", "east", "west")}
        f["up"] = {"uv": uv_top, "texture": tex[1]}
        f["down"] = {"uv": uv_top, "texture": tex[1]}
        if cull:
            f["down"]["cullface"] = "down"
        return f

    save_json(COMMON, A + "models/block/restore_core.json", {
        "parent": "block/block",
        "textures": {"particle": "battlerestore:block/restore_core_base", "base": "battlerestore:block/restore_core_base", "top": "battlerestore:block/restore_core_top"},
        "elements": [
            {"from": [1, 0, 1], "to": [15, 4, 15], "faces": faces(("#base", "#base"), [1, 11, 15, 15], [1, 1, 15, 11], True)},
            {"from": [3, 4, 3], "to": [13, 11, 13], "faces": faces(("#side", "#top"), [3, 5, 13, 12], [3, 3, 13, 13])},
            {"from": [5, 11, 5], "to": [11, 12, 11], "faces": faces(("#base", "#top"), [5, 1, 11, 2], [5, 5, 11, 11])},
            {"from": [6, 12, 6], "to": [10, 16, 10], "shade": False, "light_emission": 13, "faces": faces(("#lens", "#lens"), [5, 0, 11, 5], [6, 0, 10, 4])},
        ],
    })
    for i in range(3):
        save_json(COMMON, A + f"models/block/restore_core_{i}.json", {
            "parent": "battlerestore:block/restore_core",
            "textures": {"side": f"battlerestore:block/restore_core_side_{i}", "lens": f"battlerestore:block/restore_core_lens_{i}"}})
    save_json(COMMON, A + "blockstates/restore_core.json", {"variants": {f"mode={i}": {"model": f"battlerestore:block/restore_core_{i}"} for i in range(3)}})
    station_assets(faces)
    guard_assets(faces)


def guard_assets(faces):
    """防刷怪装置: a base, a short column and a caged lamp on top (amber: no area yet, green: keeping mobs out)."""
    els = [
        {"from": [2, 0, 2], "to": [14, 3, 14], "faces": faces(("#base", "#base"), [2, 11, 14, 14], [2, 2, 14, 14], True)},
        {"from": [4, 3, 4], "to": [12, 5, 12], "faces": faces(("#base", "#top"), [4, 1, 12, 3], [4, 4, 12, 12])},
        {"from": [6, 5, 6], "to": [10, 11, 10], "faces": faces(("#pole", "#pole"), [6, 0, 10, 6], [6, 6, 10, 10])},
        {"from": [5, 11, 5], "to": [11, 15, 11], "shade": False, "light_emission": 13, "faces": faces(("#lens", "#lens"), [5, 0, 11, 4], [5, 5, 11, 11])},
        {"from": [4, 15, 4], "to": [12, 16, 12], "faces": faces(("#base", "#top"), [4, 1, 12, 2], [4, 4, 12, 12])},
    ]
    for x, z in ((4, 4), (11, 4), (4, 11), (11, 11)):
        els.append({"from": [x, 11, z], "to": [x + 1, 15, z + 1], "faces": faces(("#pole", "#pole"), [7, 0, 8, 4], [7, 7, 8, 8])})
    save_json(COMMON, A + "models/block/spawn_guard.json", {
        "parent": "block/block",
        "textures": {"particle": "battlerestore:block/restore_core_base", "base": "battlerestore:block/restore_core_base",
                     "top": "battlerestore:block/restore_core_top", "pole": "battlerestore:block/weather_station_pole"},
        "elements": els})
    for i, lens in ((0, 0), (1, 2)):
        save_json(COMMON, A + f"models/block/spawn_guard_{i}.json", {"parent": "battlerestore:block/spawn_guard", "textures": {"lens": f"battlerestore:block/restore_core_lens_{lens}"}})
    save_json(COMMON, A + "blockstates/spawn_guard.json", {"variants": {f"mode={i}": {"model": f"battlerestore:block/spawn_guard_{min(i, 1)}"} for i in range(3)}})
    save_json(COMMON, A + "models/item/spawn_guard.json", {"parent": "battlerestore:block/spawn_guard_1"})
    save_json(COMMON, A + "items/spawn_guard.json", {"model": {"type": "minecraft:model", "model": "battlerestore:item/spawn_guard"}})


def station_assets(faces):
    """气象站: a base plate, a mast with an anemometer, and a lamp on top (amber: no area yet, cyan: running)."""
    pole = metal(7, "5a636e", 4)
    for y in range(16):
        pole.putpixel((7, y), rgb("8c97a3") + (255,))
        pole.putpixel((8, y), rgb("3a4149") + (255,))
    save_png("textures/block/weather_station_pole.png", pole)
    cup = Image.new("RGBA", (16, 16), rgb("d9dee3") + (255,))
    for x in range(16):
        for y in range(16):
            if (x + y) % 5 == 0:
                cup.putpixel((x, y), rgb("aab3bc") + (255,))
    save_png("textures/block/weather_station_cup.png", cup)
    els = [
        {"from": [2, 0, 2], "to": [14, 3, 14], "faces": faces(("#base", "#base"), [2, 11, 14, 14], [2, 2, 14, 14], True)},
        {"from": [7, 3, 7], "to": [9, 12, 9], "faces": faces(("#pole", "#pole"), [7, 0, 9, 9], [7, 7, 9, 9])},
        {"from": [3, 10, 7.5], "to": [13, 11, 8.5], "faces": faces(("#pole", "#pole"), [3, 0, 13, 1], [3, 7, 13, 8])},
        {"from": [7.5, 10, 3], "to": [8.5, 11, 13], "faces": faces(("#pole", "#pole"), [3, 0, 13, 1], [7, 3, 8, 13])},
    ]
    for x, z in ((2, 7), (12, 7), (7, 2), (7, 12)):
        els.append({"from": [x, 9.5, z], "to": [x + 2, 11.5, z + 2], "faces": faces(("#cup", "#cup"), [0, 0, 2, 2], [0, 0, 2, 2])})
    els.append({"from": [6, 12, 6], "to": [10, 16, 10], "shade": False, "light_emission": 13, "faces": faces(("#lens", "#lens"), [5, 0, 11, 5], [6, 0, 10, 4])})
    save_json(COMMON, A + "models/block/weather_station.json", {
        "parent": "block/block",
        "textures": {"particle": "battlerestore:block/restore_core_base", "base": "battlerestore:block/restore_core_base",
                     "pole": "battlerestore:block/weather_station_pole", "cup": "battlerestore:block/weather_station_cup"},
        "elements": els})
    for i in range(2):
        save_json(COMMON, A + f"models/block/weather_station_{i}.json", {"parent": "battlerestore:block/weather_station", "textures": {"lens": f"battlerestore:block/restore_core_lens_{i}"}})
    save_json(COMMON, A + "blockstates/weather_station.json", {"variants": {f"mode={i}": {"model": f"battlerestore:block/weather_station_{min(i, 1)}"} for i in range(3)}})
    save_json(COMMON, A + "models/item/weather_station.json", {"parent": "battlerestore:block/weather_station_1"})
    save_json(COMMON, A + "items/weather_station.json", {"model": {"type": "minecraft:model", "model": "battlerestore:item/weather_station"}})


# ---------------------------------------------------------------- the surveying tool: a hand-held range finder
MARKER = """
................
...........ddd..
..........dCWCd.
.........dkCCkd.
........dgkkkd..
.......dglgkd...
......dglsgd....
.....dgloogd....
....dglsgdkd....
...dglggd.dkd...
...dkggd...dkd..
....dkkd....dd..
....dkkd........
...dkkd.........
...dkkd.........
...dddd.........
"""
PALETTE = {"d": "1c2025", "k": "3a4149", "g": "5a636e", "l": "8c97a3", "s": "c3ccd4", "o": "e08a1e", "C": "19a7c4", "W": "dcfdff"}


def item_assets():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(MARKER.strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), rgb(PALETTE[c]) + (255,))
    save_png("textures/item/zone_marker.png", img)
    save_json(COMMON, A + "models/item/zone_marker.json", {"parent": "item/handheld", "textures": {"layer0": "battlerestore:item/zone_marker"}})
    save_json(COMMON, A + "models/item/restore_core.json", {"parent": "battlerestore:block/restore_core_1"})
    # 26.3 looks items up here; 1.20.1 ignores this folder
    save_json(COMMON, A + "items/zone_marker.json", {"model": {"type": "minecraft:model", "model": "battlerestore:item/zone_marker"}})
    save_json(COMMON, A + "items/restore_core.json", {"model": {"type": "minecraft:model", "model": "battlerestore:item/restore_core"}})

    icon = Image.new("RGBA", (16, 16), rgb("11161b") + (255,))
    d, m, l, w = MODES[1]
    for i, h in enumerate([4, 7, 5, 10, 6, 8, 4]):
        for k in range(h):
            for dx in range(2):
                broken = i >= 4 and k >= h - 2
                c = MODES[2][2] if broken else (l if k == h - 1 else m)
                if broken and (dx + k) % 2:
                    continue
                icon.putpixel((1 + i * 2 + dx, 13 - k), rgb(c) + (255,))
    for x in range(1, 15):
        icon.putpixel((x, 14), rgb("8c97a3") + (255,))
    save_png("icon.png", icon.resize((128, 128), Image.NEAREST))


# ---------------------------------------------------------------- data
def data_assets():
    for block in ("restore_core", "weather_station", "spawn_guard"):
        loot = {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "battlerestore:" + block}],
                                                      "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
        save_json(FABRIC, f"data/battlerestore/loot_table/blocks/{block}.json", loot)
        save_json(FORGE, f"data/battlerestore/loot_tables/blocks/{block}.json", loot)
    tag = {"values": ["battlerestore:restore_core", "battlerestore:weather_station", "battlerestore:spawn_guard"]}
    save_json(FABRIC, "data/minecraft/tags/block/mineable/pickaxe.json", tag)
    save_json(FORGE, "data/minecraft/tags/blocks/mineable/pickaxe.json", tag)
    core = (["ORO", "ICI", "OOO"], {"O": "obsidian", "R": "redstone_block", "I": "iron_ingot", "C": "clock"})
    marker = (["R", "I", "S"], {"R": "redstone", "I": "iron_ingot", "S": "stick"})
    station = (["GLG", "IRI", "III"], {"G": "glass", "L": "lightning_rod", "I": "iron_ingot", "R": "redstone"})
    guard = (["GSG", "IRI", "III"], {"G": "glass", "S": "soul_lantern", "I": "iron_ingot", "R": "redstone"})
    for name, (pattern, key) in {"restore_core": core, "zone_marker": marker, "weather_station": station, "spawn_guard": guard}.items():
        save_json(FABRIC, f"data/battlerestore/recipe/{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: "minecraft:" + v for k, v in key.items()}, "result": {"id": "battlerestore:" + name}})
        save_json(FORGE, f"data/battlerestore/recipes/{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": "minecraft:" + v} for k, v in key.items()}, "result": {"item": "battlerestore:" + name}})


# ---------------------------------------------------------------- language: key -> (中文, English)
LANG = {
    "itemGroup.battlerestore.main": ("战场复原", "Battle Restore"),
    "block.battlerestore.restore_core": ("战场复原核心", "Restore Core"),
    "item.battlerestore.zone_marker": ("战区标定仪", "Zone Marker"),
    "item.battlerestore.zone_marker.tip1": ("右键两个方块：标出战区的两个对角（隔远也能点）", "Right-click two blocks: opposite corners of the zone (works at a distance)"),
    "item.battlerestore.zone_marker.tip2": ("潜行+右键：切换向下保护多深", "Sneak + right-click: change how deep it reaches"),
    "item.battlerestore.zone_marker.tip3": ("拿在手里能看到战区边界；标好后右键复原核心", "Hold it to see zone borders; then right-click a Restore Core"),
    "block.battlerestore.weather_station": ("气象站", "Weather Station"),
    "battlerestore.station.title": ("气象站", "Weather Station"),
    "battlerestore.station.choose": ("圈一块天气区", "Choose an area"),
    "battlerestore.station.choose.1": ("第一排：以气象站为中心，圈几乘几个区块", "First row: whole chunks around this station"),
    "battlerestore.station.preset.1": ("%s×%s 格，从地底到天顶", "%s×%s blocks, from bedrock to the sky"),
    "battlerestore.station.click_create": ("点击：这里的天气和季节归这个气象站管", "Click: this station takes over the weather here"),
    "battlerestore.station.size": ("%s×%s 格", "%s×%s blocks"),
    "battlerestore.station.rename": ("改名：/br weather rename %s 新名字", "Rename: /br weather rename %s <name>"),
    "battlerestore.station.now_on": ("正在用", "Active"),
    "battlerestore.station.arriving": ("正在过渡……", "Changing…"),
    "battlerestore.station.click_pick": ("点击切换到这个天气", "Click to switch"),
    "battlerestore.station.click_season": ("点击：树叶用 3 分钟慢慢变过去", "Click: leaves change over 3 minutes"),
    "battlerestore.station.auto": ("季节自动轮换", "Seasons change by themselves"),
    "battlerestore.station.auto.1": ("每个季节 %s，春夏秋冬循环", "Each season lasts %s"),
    "battlerestore.station.length": ("每个季节多长", "Length of a season"),
    "battlerestore.station.length.1": ("20 分钟 = 游戏里一天", "20 min = one Minecraft day"),
    "battlerestore.station.delete": ("拆掉天气区", "Remove the weather area"),
    "battlerestore.station.delete.1": ("天气和季节恢复成和外面一样", "Weather and season go back to normal"),
    "battlerestore.station.season": ("季节：%s", "Season: %s"),
    "battlerestore.station.season_auto": ("季节：%s（过了 %s%%，自动轮换中）", "Season: %s (%s%% through, changing by itself)"),
    "battlerestore.station.season_coming": ("季节：正在变成%s", "Season: turning into %s"),
    "battlerestore.weather.follow": ("跟随世界", "Same as the world"),
    "battlerestore.weather.follow.1": ("外面下雨这里也下；冬天下雨会变成下雪", "Rains when the world does; snows in winter"),
    "battlerestore.weather.clear": ("强制晴天", "Always clear"),
    "battlerestore.weather.clear.1": ("外面下雨，这里照样晴", "Dry even when it rains outside"),
    "battlerestore.weather.rain": ("下雨", "Rain"),
    "battlerestore.weather.rain.1": ("冬天会变成下雪", "Turns to snow in winter"),
    "battlerestore.weather.thunder": ("雷暴", "Thunderstorm"),
    "battlerestore.weather.thunder.1": ("大雨加闪电。闪电只吓人，不会点火伤人", "Heavy rain and lightning that only looks dangerous"),
    "battlerestore.weather.snow": ("下雪", "Snow"),
    "battlerestore.weather.snow.1": ("地面和树上慢慢积雪，停了以后会融化", "Snow settles, and melts again afterwards"),
    "battlerestore.weather.fog": ("浓雾", "Thick fog"),
    "battlerestore.weather.fog.1": ("二十来格外就看不清", "You see about 20 blocks"),
    "battlerestore.weather.sandstorm": ("沙尘暴", "Sandstorm"),
    "battlerestore.weather.sandstorm.1": ("黄色的沙尘，视野更短", "Yellow dust, even shorter sight"),
    "battlerestore.season.spring": ("春", "Spring"),
    "battlerestore.season.spring.1": ("嫩绿的新叶", "Fresh green leaves"),
    "battlerestore.season.summer": ("夏", "Summer"),
    "battlerestore.season.summer.1": ("原版的颜色", "The usual colours"),
    "battlerestore.season.autumn": ("秋", "Autumn"),
    "battlerestore.season.autumn.1": ("变黄、变橙、变红，叶子飘落", "Yellow, orange and red, leaves falling"),
    "battlerestore.season.winter": ("冬", "Winter"),
    "battlerestore.season.winter.1": ("深色的残叶；下雨会变成下雪", "Dark, withered leaves; rain turns to snow"),
    "battlerestore.error.overlap_weather": ("和气象站「%s」的区域重叠了", "Overlaps the weather area \"%s\""),
    "battlerestore.cmd.no_station": ("没有这个编号的气象站，用 /br weather 查看", "No such weather station; see /br weather"),
    "battlerestore.cmd.no_stations": ("还没有气象站。放一个气象站，右键它", "No weather stations yet. Place one and right-click it"),
    "battlerestore.cmd.weather_line": ("%s×%s 格，%s，%s", "%s×%s blocks, %s, %s"),
    "battlerestore.cmd.weather": ("「%s」天气：%s", "\"%s\": weather %s"),
    "battlerestore.cmd.season": ("「%s」正在变成%s", "\"%s\" is turning into %s"),
    "battlerestore.cmd.seasons_auto_on": ("「%s」季节自动轮换：开", "\"%s\": seasons change by themselves"),
    "battlerestore.cmd.seasons_auto_off": ("「%s」季节自动轮换：关", "\"%s\": seasons stay"),
    "battlerestore.cmd.renamed_station": ("气象站 %s 改名为「%s」", "Weather station %s is now called \"%s\""),
    "block.battlerestore.spawn_guard": ("防刷怪装置", "Spawn Guard"),
    "battlerestore.guard.title": ("防刷怪装置", "Spawn Guard"),
    "battlerestore.guard.choose": ("圈一块不刷怪的区域", "Choose an area"),
    "battlerestore.guard.choose.1": ("第一排：以这个装置为中心，圈几乘几个区块", "First row: whole chunks around this device"),
    "battlerestore.guard.click_create": ("点击：这里不再自己刷怪", "Click: nothing spawns here by itself any more"),
    "battlerestore.guard.inside": ("区域里现在有 %s 只敌对怪物", "%s hostile mobs inside now"),
    "battlerestore.guard.rename": ("改名：/br guard rename %s 新名字", "Rename: /br guard rename %s <name>"),
    "battlerestore.guard.monsters": ("挡住敌对怪物", "Keep hostile mobs out"),
    "battlerestore.guard.monsters.1": ("僵尸、骷髅、苦力怕、幻翼、巡逻队，其它 mod 的也算", "Zombies, skeletons, creepers, phantoms, patrols, other mods' too"),
    "battlerestore.guard.monsters.2": ("刷怪蛋和指令照样能放怪", "Spawn eggs and /summon still work"),
    "battlerestore.guard.animals": ("也挡住动物", "Keep animals out too"),
    "battlerestore.guard.animals.1": ("猪牛羊、蝙蝠、鱼和鱿鱼不再自己出现", "No new farm animals, bats, fish or squid"),
    "battlerestore.guard.animals.2": ("已经在里面的动物不受影响", "Animals already here stay"),
    "battlerestore.guard.spawners": ("停用区域里的刷怪笼", "Stop spawners inside"),
    "battlerestore.guard.spawners.1": ("开着时，刷怪笼不再出怪", "On: spawners make nothing"),
    "battlerestore.guard.spawners.2": ("关掉它，刷怪笼就照常工作", "Off: spawners work as usual"),
    "battlerestore.guard.sweep": ("赶走闯进来的怪", "Remove mobs that walk in"),
    "battlerestore.guard.sweep.1": ("每秒把区域里的敌对怪物清掉", "Every second, hostile mobs inside vanish"),
    "battlerestore.guard.sweep.2": ("刷怪蛋放的也会被清，起了名字的不会", "Spawn-egg ones too; named ones stay"),
    "battlerestore.guard.clear": ("立即清除区域里的怪物", "Clear hostile mobs now"),
    "battlerestore.guard.clear.1": ("直接消失，不掉东西", "They vanish without drops"),
    "battlerestore.guard.named": ("用命名牌起了名字的怪会留下", "Mobs with a name tag stay"),
    "battlerestore.guard.click_clear": ("点击清除", "Click to clear"),
    "battlerestore.guard.cleared": ("清除了 %s 只怪物", "Removed %s mobs"),
    "battlerestore.guard.show.1": ("用绿色粒子标出边界 30 秒", "Green sparkles along the border for 30 s"),
    "battlerestore.guard.delete": ("拆掉防刷怪区", "Remove the guarded area"),
    "battlerestore.guard.delete.1": ("这里恢复正常刷怪", "Mobs spawn here again"),
    "battlerestore.guard.kind.monsters": ("敌对怪物", "hostile mobs"),
    "battlerestore.guard.kind.animals": ("动物", "animals"),
    "battlerestore.guard.kind.spawners": ("刷怪笼", "spawners"),
    "battlerestore.guard.and": ("、", ", "),
    "battlerestore.guard.blocks": ("挡住：%s", "Keeps out: %s"),
    "battlerestore.guard.blocks_nothing": ("什么都没挡（开关全关了）", "Keeps nothing out (all switches off)"),
    "battlerestore.error.overlap_guard": ("和防刷怪区「%s」重叠了", "Overlaps the guarded area \"%s\""),
    "battlerestore.cmd.no_guard": ("没有这个编号的防刷怪装置，用 /br guard 查看", "No such spawn guard; see /br guard"),
    "battlerestore.cmd.no_guards": ("还没有防刷怪装置。放一个，右键它", "No spawn guards yet. Place one and right-click it"),
    "battlerestore.cmd.guard_line": ("%s×%s 格，%s", "%s×%s blocks, %s"),
    "battlerestore.cmd.guard_cleared": ("「%s」清除了 %s 只怪物", "\"%s\": removed %s mobs"),
    "battlerestore.cmd.renamed_guard": ("防刷怪装置 %s 改名为「%s」", "Spawn guard %s is now called \"%s\""),
    "battlerestore.prefix": ("[战场复原] ", "[Battle Restore] "),
    "battlerestore.marker.first": ("第一个角：%s, %s, %s —— 再点对角", "First corner: %s, %s, %s — now the opposite one"),
    "battlerestore.marker.second": ("选区 %s×%s 格 —— 现在右键复原核心，选「用标定仪的选区」", "Selected %s×%s blocks — now right-click a Restore Core"),
    "battlerestore.marker.depth": ("向下保护：%s", "Depth: %s"),
    "battlerestore.depth.blocks": ("地面以下 %s 格", "%s blocks below ground"),
    "battlerestore.depth.bottom": ("一直到世界底部", "down to the bottom of the world"),
    "battlerestore.time.seconds": ("%s 秒", "%s s"),
    "battlerestore.time.minutes": ("%s 分钟", "%s min"),
    "battlerestore.time.both": ("%s 分 %s 秒", "%s min %s s"),
    "battlerestore.error.too_big": ("%s×%s 格太大了，最多大约 720×720 格", "%s×%s blocks is too big; the limit is about 720×720"),
    "battlerestore.error.overlap": ("和已有的战区「%s」重叠了", "Overlaps the zone \"%s\""),
    "battlerestore.msg.remembered": ("战区「%s」已记住，共 %s 个方块。可以开打了", "Zone \"%s\" remembered: %s blocks. Have fun"),
    "battlerestore.msg.enter": ("进入战区「%s」：停火 %s 后，这里的改动都会复原", "Entering zone \"%s\": %s after the last shot, everything changed here is undone"),
    "battlerestore.msg.start": ("战区「%s」开始复原，共 %s 处损坏", "Zone \"%s\" is being rebuilt: %s blocks"),
    "battlerestore.msg.done": ("战区「%s」已经完全复原", "Zone \"%s\" is whole again"),
    "battlerestore.menu.title": ("战场复原核心", "Restore Core"),
    "battlerestore.menu.value": ("当前：%s", "Now: %s"),
    "battlerestore.menu.on": ("已开启", "On"),
    "battlerestore.menu.off": ("已关闭", "Off"),
    "battlerestore.menu.click_change": ("点击切换", "Click to change"),
    "battlerestore.menu.click_create": ("点击：圈起来并记住现在的样子", "Click: protect it and remember how it looks now"),
    "battlerestore.menu.click_twice": ("需要连点两次", "Click twice"),
    "battlerestore.menu.confirm": ("再点一次确认", "Click again to confirm"),
    "battlerestore.menu.left_right": ("左键增加，右键减少", "Left-click: more, right-click: less"),
    "battlerestore.menu.choose": ("圈一块战区", "Choose an area"),
    "battlerestore.menu.choose.1": ("第一排：以这个核心为中心，圈几乘几个区块", "First row: whole chunks around this core"),
    "battlerestore.menu.choose.2": ("或者用战区标定仪标出任意矩形", "Or mark any rectangle with a Zone Marker"),
    "battlerestore.menu.preset": ("%s×%s 区块", "%s×%s chunks"),
    "battlerestore.menu.preset.1": ("%s×%s 格，向上到天顶", "%s×%s blocks, up to the sky"),
    "battlerestore.menu.selection": ("用标定仪的选区", "Use the marked area"),
    "battlerestore.menu.selection.none.1": ("还没有选区", "Nothing marked yet"),
    "battlerestore.menu.selection.none.2": ("拿战区标定仪右键两个对角，再回来点这里", "Right-click two corners with a Zone Marker first"),
    "battlerestore.menu.depth": ("向下保护多深", "Depth"),
    "battlerestore.menu.depth.now": ("当前：%s", "Now: %s"),
    "battlerestore.menu.depth.1": ("要比弹坑深。只影响上面一排", "Deeper than your craters. Applies to the row above"),
    "battlerestore.menu.size": ("%s×%s 格，从 Y=%s 到天顶", "%s×%s blocks, from Y=%s to the sky"),
    "battlerestore.menu.blocks": ("记住了 %s 个方块", "%s blocks remembered"),
    "battlerestore.menu.capturing": ("正在记忆…… %s%%", "Remembering… %s%%"),
    "battlerestore.menu.broken": ("记忆文件读不出来，请看服务器日志", "The memory file cannot be read; see the server log"),
    "battlerestore.menu.intact": ("完好无损", "Intact"),
    "battlerestore.menu.damage": ("损坏 %s 处", "%s blocks damaged"),
    "battlerestore.menu.restoring": ("正在复原…… %s%%", "Rebuilding… %s%%"),
    "battlerestore.menu.manual": ("自动复原已关闭，等你点「立即复原」", "Automatic rebuilding is off; use \"Rebuild now\""),
    "battlerestore.menu.wait": ("停火 %s 后开始复原", "Rebuilding starts after %s of quiet"),
    "battlerestore.menu.readonly": ("只有 %s 和管理员能操作", "Only %s and operators can change this"),
    "battlerestore.menu.rename": ("改名：/br rename %s 新名字", "Rename: /br rename %s <name>"),
    "battlerestore.menu.delay": ("停火多久后开始复原", "Quiet time before rebuilding"),
    "battlerestore.menu.delay.1": ("附近再有破坏，就重新计时", "New damage nearby restarts the timer"),
    "battlerestore.menu.speed": ("复原速度", "Rebuilding speed"),
    "battlerestore.menu.speed.value": ("每秒 %s 块", "%s blocks per second"),
    "battlerestore.menu.speed.1": ("附近没人时会快速补完", "Faster when nobody is nearby"),
    "battlerestore.menu.auto": ("自动复原", "Automatic rebuilding"),
    "battlerestore.menu.auto.1": ("关掉后只记录破坏，不会自己长回来", "Off: damage stays until you ask"),
    "battlerestore.menu.auto.2": ("平时要在这里施工，也先关掉它", "Also turn it off while you build here"),
    "battlerestore.menu.now": ("立即复原", "Rebuild now"),
    "battlerestore.menu.now.1": ("不等停火，全区快速复原", "Whole zone, at full speed, without waiting"),
    "battlerestore.menu.now.2": ("给核心一个红石信号也一样", "A redstone signal to the core does the same"),
    "battlerestore.menu.contents": ("还原容器里的东西", "Restore container contents"),
    "battlerestore.menu.contents.1": ("被毁的箱子重建时，带回记忆里的物品", "Destroyed chests come back with their items"),
    "battlerestore.menu.contents.2": ("生存服怕刷物品就关掉", "Turn off to prevent item duplication"),
    "battlerestore.menu.access": ("谁能操作", "Who may change this"),
    "battlerestore.menu.access.all": ("所有人", "Everyone"),
    "battlerestore.menu.access.owner": ("%s 和管理员", "%s and operators"),
    "battlerestore.menu.show": ("显示边界", "Show borders"),
    "battlerestore.menu.show.1": ("用蓝色火焰标出边界 30 秒", "Blue flames along the border for 30 s"),
    "battlerestore.menu.again": ("更新记忆", "Remember again"),
    "battlerestore.menu.again.1": ("把现在的样子当成新的原样", "Make the way it looks now the new original"),
    "battlerestore.menu.again.2": ("改建完城区后用", "Use this after rebuilding on purpose"),
    "battlerestore.menu.again.warn": ("注意：现在有 %s 处和记忆不同，也会被记住！", "Careful: %s differences would be remembered too!"),
    "battlerestore.menu.undo": ("撤销上次更新", "Undo the last update"),
    "battlerestore.menu.undo.1": ("换回更新之前的那份记忆", "Go back to the memory from before"),
    "battlerestore.menu.delete": ("取消战区", "Remove the zone"),
    "battlerestore.menu.delete.1": ("忘掉这片区域，方块保持现在的样子", "Forget this area; its blocks stay as they are"),
    "battlerestore.cmd.none": ("还没有战区。放一个战场复原核心，右键它", "No zones yet. Place a Restore Core and right-click it"),
    "battlerestore.cmd.no_zone": ("没有这个编号的战区，用 /br 查看", "No such zone; see /br"),
    "battlerestore.cmd.line": ("%s×%s 格，核心在 %s %s %s，损坏 %s 处", "%s×%s blocks, core at %s %s %s, %s damaged"),
    "battlerestore.cmd.open": ("[打开菜单]", "[menu]"),
    "battlerestore.cmd.now": ("战区「%s」立即复原", "Rebuilding zone \"%s\" now"),
    "battlerestore.cmd.auto_on": ("战区「%s」自动复原：开", "Zone \"%s\": automatic rebuilding on"),
    "battlerestore.cmd.auto_off": ("战区「%s」自动复原：关", "Zone \"%s\": automatic rebuilding off"),
    "battlerestore.cmd.renamed": ("战区 %s 改名为「%s」", "Zone %s is now called \"%s\""),
    "battlerestore.cmd.delay": ("战区「%s」停火 %s 后开始复原", "Zone \"%s\": rebuilds after %s of quiet"),
    "battlerestore.cmd.speed": ("战区「%s」每秒复原 %s 块", "Zone \"%s\": %s blocks per second"),
}


def check_lang():
    """Every key used in the code exists, and placeholders match between the languages."""
    import re, glob
    used = set()
    for f in glob.glob(ROOT + "/**/*.java", recursive=True):
        used |= set(re.findall(r'"((?:battlerestore|item\.battlerestore|itemGroup\.battlerestore)\.[a-z_.0-9A-Z]+)"', open(f, encoding="utf-8").read()))
    used = {k for k in used if not k.endswith(".tip") and k != "battlerestore.selftest"}
    # keys built in the code: a prefix plus ".choose", or a switch's key plus ".1" and ".2"
    prefixes = tuple(u + "." for u in used if u not in LANG and any(k.startswith(u + ".") for k in LANG))
    missing = {k for k in used - set(LANG) if not k.endswith(".") and not any(p == k + "." for p in prefixes)}
    built = {k for k in LANG if k.startswith(prefixes) or k[-2:] in (".1", ".2") and k[:-2] in used}
    unused = {k for k in LANG if k not in used and k not in built and ".tip" not in k and not k.startswith(("block.", "item.", "battlerestore.weather.", "battlerestore.season."))}
    assert not missing, missing
    assert not unused, unused
    for k, (a, b) in LANG.items():
        assert a.count("%s") == b.count("%s"), k


if __name__ == "__main__":
    block_assets()
    item_assets()
    data_assets()
    check_lang()
    save_json(COMMON, A + "lang/zh_cn.json", {k: v[0] for k, v in LANG.items()})
    save_json(COMMON, A + "lang/en_us.json", {k: v[1] for k, v in LANG.items()})
    print("ok")
