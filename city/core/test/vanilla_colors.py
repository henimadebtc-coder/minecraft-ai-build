"""Approximate average colours of vanilla blocks (for previews without the game's textures)."""
C16 = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
CONCRETE = [(207,213,214),(224,97,1),(169,48,159),(36,137,199),(241,175,21),(94,169,24),(214,101,143),(55,58,62),(125,125,115),(21,119,136),(100,32,156),(45,47,143),(96,60,32),(73,91,36),(142,33,33),(8,10,15)]
TERRA = [(210,178,161),(162,84,38),(150,88,109),(113,109,138),(186,133,35),(104,118,53),(162,78,79),(58,42,36),(135,107,98),(87,91,91),(118,70,86),(74,60,91),(77,51,36),(76,83,42),(143,61,47),(37,23,16)]
WOOL = [(234,236,237),(241,118,20),(190,69,180),(58,175,217),(249,198,40),(112,185,26),(238,141,172),(63,68,72),(142,142,135),(21,138,145),(122,42,173),(53,57,157),(114,72,41),(85,110,28),(161,39,35),(21,21,26)]
COL = {}
for i, c in enumerate(C16):
    COL[c + "_concrete"] = CONCRETE[i]; COL[c + "_concrete_powder"] = tuple(min(255, v + 18) for v in CONCRETE[i])
    COL[c + "_terracotta"] = TERRA[i]; COL[c + "_wool"] = WOOL[i]; COL[c + "_carpet"] = WOOL[i]
    COL[c + "_stained_glass"] = WOOL[i]; COL[c + "_stained_glass_pane"] = WOOL[i]; COL[c + "_glazed_terracotta"] = WOOL[i]
COL.update({
    "terracotta": (152,94,68), "oak_planks": (162,130,78), "spruce_planks": (115,85,49), "birch_planks": (192,175,121), "jungle_planks": (160,115,81),
    "acacia_planks": (168,90,50), "dark_oak_planks": (66,43,20), "mangrove_planks": (118,54,49), "cherry_planks": (226,178,172), "bamboo_planks": (194,173,80),
    "oak_log": (109,85,50), "spruce_log": (58,37,16), "birch_log": (216,215,210), "dark_oak_log": (60,46,26), "cherry_log": (54,33,44), "jungle_log": (85,67,25),
    "stripped_dark_oak_log": (96,76,49), "stripped_spruce_log": (115,89,52), "stripped_oak_log": (177,144,86), "stripped_birch_log": (196,176,118),
    "stripped_spruce_wood": (115,89,52), "stripped_dark_oak_wood": (96,76,49), "stripped_oak_wood": (177,144,86),
    "oak_leaves": (60,110,40), "birch_leaves": (110,150,70), "spruce_leaves": (55,90,55), "dark_oak_leaves": (52,96,30), "cherry_leaves": (237,170,198),
    "azalea_leaves": (90,125,45), "acacia_leaves": (90,130,40), "jungle_leaves": (50,120,30), "mangrove_leaves": (70,120,40),
    "quartz_block": (236,230,223), "smooth_quartz": (236,230,223), "quartz_bricks": (234,229,221), "quartz_pillar": (235,230,224), "chiseled_quartz_block": (231,226,218), "quartz": (236,230,223),
    "sandstone": (216,203,155), "smooth_sandstone": (223,214,170), "cut_sandstone": (217,206,159), "red_sandstone": (186,99,29), "smooth_red_sandstone": (181,97,31),
    "prismarine": (99,156,151), "prismarine_bricks": (99,171,158), "prismarine_brick": (99,171,158), "dark_prismarine": (51,91,75),
    "nether_bricks": (44,21,26), "nether_brick": (44,21,26), "red_nether_bricks": (90,12,14), "red_nether_brick": (90,12,14),
    "blackstone": (42,36,41), "polished_blackstone": (53,48,56), "polished_blackstone_bricks": (48,42,49), "polished_blackstone_brick": (48,42,49),
    "deepslate_tiles": (54,54,55), "deepslate_tile": (54,54,55), "polished_deepslate": (72,72,73), "deepslate_bricks": (70,70,71), "deepslate_brick": (70,70,71), "cobbled_deepslate": (77,77,80),
    "mud_bricks": (137,104,79), "mud_brick": (137,104,79), "packed_mud": (142,106,79), "bricks": (150,97,83), "brick": (150,97,83),
    "stone_bricks": (122,121,122), "stone_brick": (122,121,122), "mossy_stone_bricks": (115,121,105), "mossy_stone_brick": (115,121,105), "chiseled_stone_bricks": (119,118,119), "cracked_stone_bricks": (118,117,118),
    "cobblestone": (127,127,127), "mossy_cobblestone": (110,118,94), "andesite": (136,136,137), "polished_andesite": (132,135,134), "diorite": (188,188,188), "polished_diorite": (192,193,194),
    "granite": (149,103,85), "polished_granite": (154,106,89), "calcite": (223,224,220), "tuff": (108,109,102), "smooth_stone": (158,158,158), "stone": (125,125,125),
    "gravel": (131,127,126), "sand": (219,207,163), "dirt": (134,96,67), "coarse_dirt": (119,85,59), "dirt_path": (148,122,65), "farmland": (110,76,44), "mud": (60,57,60),
    "grass_block": (98,142,60), "moss_block": (89,110,44), "moss_carpet": (89,110,44), "podzol": (91,63,24), "snow_block": (249,254,254),
    "iron_block": (220,220,220), "gold_block": (246,208,61), "copper_block": (192,107,79), "cut_copper": (191,106,80), "exposed_cut_copper": (154,121,101),
    "weathered_cut_copper": (109,145,107), "oxidized_cut_copper": (79,153,126), "weathered_copper": (108,153,110), "oxidized_copper": (82,162,132),
    "sea_lantern": (222,236,230), "glowstone": (240,205,130), "shroomlight": (240,146,70), "redstone_block": (175,24,5), "redstone_lamp": (200,140,90),
    "hay_block": (180,148,40), "wheat": (204,184,82), "bookshelf": (117,94,59), "water": (52,88,170), "lily_pad": (40,120,40), "glass": (200,225,235), "glass_pane": (200,225,235),
    "tinted_glass": (44,38,46), "smoker": (95,95,95), "bell": (250,210,80), "barrel": (130,95,55), "composter": (120,80,40), "lantern": (230,180,80),
    "lightning_rod": (192,107,79), "iron_bars": (140,140,140), "potted_bamboo": (90,140,40), "chain": (60,60,70), "end_rod": (240,240,230),
    "poppy": (200,30,20), "dandelion": (240,220,40), "cornflower": (70,100,220), "oxeye_daisy": (230,230,230), "allium": (170,90,220),
    "white_banner": (234,236,237), "red_banner": (161,39,35), "cauldron": (70,70,70), "stone_brick_wall": (122,121,122), "andesite_wall": (136,136,137),
    "polished_blackstone_wall": (53,48,56), "mossy_stone_brick_wall": (115,121,105), "spruce_fence": (115,85,49), "dark_oak_fence": (66,43,20), "birch_fence": (192,175,121), "oak_fence": (162,130,78),
    "spruce_door": (106,80,48), "dark_oak_door": (76,51,25), "iron_door": (200,200,200), "spruce_trapdoor": (106,80,48),
})
COL.update({"ochre_froglight": (250,238,180), "verdant_froglight": (216,242,214), "pearlescent_froglight": (246,226,238), "azalea": (100,125,47), "flowering_azalea": (130,120,80), "azalea_leaves": (90,125,45),
    "flowering_azalea_leaves": (120,115,70), "fern": (90,130,60), "campfire": (230,140,50), "melon": (110,145,30), "pumpkin": (200,120,25), "powered_rail": (150,110,60), "rail": (125,112,95), "soul_lantern": (120,220,230),
    "crafting_table": (130,90,55), "loom": (150,120,90), "ladder": (125,97,55), "chest": (160,115,50), "note_block": (90,60,42), "vine": (70,110,40), "seagrass": (50,110,60), "sugar_cane": (140,190,100), "piston": (110,105,95), "furnace": (110,110,110)})
COL.update({"deepslate": (80,80,84), "bedrock": (60,60,60), "amethyst_block": (133,97,191), "anvil": (68,68,68), "beetroots": (110,60,50), "bone_block": (229,226,208), "brain_coral_block": (207,91,159), "brewing_stand": (122,100,80), "cake": (240,225,215), "carrots": (90,130,40), "potatoes": (95,140,50),
    "coal_ore": (105,105,105), "copper_ore": (124,125,120), "iron_ore": (136,129,122), "gold_ore": (145,133,106), "deepslate_coal_ore": (74,74,76), "crimson_planks": (101,48,70), "warped_planks": (43,104,99), "crying_obsidian": (60,20,100), "decorated_pot": (140,72,56), "enchanting_table": (128,75,85), "flower_pot": (124,68,53), "heavy_weighted_pressure_plate": (220,220,220), "light_weighted_pressure_plate": (246,208,61),
    "iron_trapdoor": (200,200,200), "jungle_wood": (85,67,25), "kelp_plant": (86,130,42), "lava": (212,96,20), "magma_block": (142,63,31), "mangrove_door": (112,48,46), "oak_wall_sign": (162,130,78), "polished_basalt": (98,98,100), "smooth_basalt": (72,72,78), "potted_red_tulip": (150,60,40), "sculk_sensor": (7,71,92), "skeleton_skull": (220,220,210), "cobblestone": (127,127,127), "packed_mud": (142,106,79), "chiseled_stone_bricks": (119,118,119), "cracked_stone_bricks": (118,117,118), "gilded_blackstone": (55,42,38), "blackstone": (42,36,41), "deepslate_tiles": (54,54,55)})
COL.update({c + "_bed": COL[c + "_wool"] for c in C16 if c + "_wool" in COL})
def lookup(base):
    b = base.replace("waxed_", "")
    if b in COL: return COL[b]
    for suf in ("_stairs", "_slab", "_wall", "_fence", "_button", "_pressure_plate"):
        if b.endswith(suf):
            s = b[: -len(suf)]
            for cand in (s, s + "s", s + "_block", s + "_planks"):
                if cand in COL: return COL[cand]
    for cand in (b + "s", b + "_block", b + "_planks"):
        if cand in COL: return COL[cand]
    best = None
    for k in COL:
        if k in b and (best is None or len(k) > len(best)): best = k
    return COL[best] if best else None
