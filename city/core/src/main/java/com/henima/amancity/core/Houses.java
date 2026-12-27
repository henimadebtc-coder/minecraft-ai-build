package com.henima.amancity.core;

/** Homes: Japanese houses and Kyoto machiya, Nordic cottages and harbour row houses, modern villas,
 *  gassho-zukuri farmhouses. */
public final class Houses {
    private Houses() {}

    static void ground(Frame f, String s) {
        for (int u = 0; u < f.W; u++) for (int v = 0; v < f.D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, s);
    }
    /** walls of a box u0..u1, v0..v1 from y0 to y1; window(u or v index along wall, y) decides glass */
    static void walls(Frame f, int u0, int u1, int v0, int v1, int y0, int y1, String wall, String corner, String glass, int winEvery) {
        for (int y = y0; y <= y1; y++) {
            boolean winRow = (y - y0) % 4 == 1 || (y - y0) % 4 == 2;
            for (int u = u0; u <= u1; u++) for (int v : new int[]{v0, v1}) {
                boolean c = u == u0 || u == u1;
                f.set(u, y, v, c ? corner : winRow && (u - u0) % winEvery == winEvery / 2 + 0 && u < u1 - 1 ? glass : wall);
            }
            for (int v = v0 + 1; v < v1; v++) for (int u : new int[]{u0, u1})
                f.set(u, y, v, winRow && (v - v0) % winEvery == winEvery / 2 ? glass : wall);
        }
    }

    static final String[][] JP_STYLE = {
            {"yuushya:white_worn_concrete|minecraft:white_concrete", "minecraft:dark_oak_log[axis=y]", "minecraft:white_concrete"},
            {"minecraft:dark_oak_planks", "minecraft:stripped_dark_oak_log[axis=y]", "minecraft:white_terracotta"},
            {"yuushya:light_gray_worn_concrete|minecraft:light_gray_concrete", "minecraft:spruce_log[axis=y]", "minecraft:spruce_planks"},
            {"minecraft:white_terracotta", "minecraft:dark_oak_log[axis=y]", "minecraft:dark_oak_planks"},
            {"yuushya:cream_worn_concrete|minecraft:smooth_sandstone", "minecraft:spruce_log[axis=y]", "minecraft:white_concrete"}};

    /** two-storey Japanese suburban house with garden, wall or hedge, parking */
    public static void japanese(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        ground(f, "minecraft:grass_block");
        String[] st = JP_STYLE[r.nextInt(JP_STYLE.length)];
        Parts.Roof roof = r.pick(Parts.TILE, Parts.TILE, Parts.BLACK, Parts.SPRUCE);
        int hw = Math.min(f.W - 4, r.range(11, 13)), hd = Math.min(f.D - 8, r.range(10, 12));
        int u0 = r.chance(0.5) ? 2 : f.W - 2 - hw, u1 = u0 + hw - 1, v0 = 4, v1 = v0 + hd - 1;
        // boundary: concrete block wall or hedge, gate gap at the front
        boolean hedge = r.chance(0.5);
        int gate = u0 + hw / 2;
        for (int u = 0; u < f.W; u++) if (Math.abs(u - gate) > 1 && (u < 1 || u > 5 || u0 > 5 || true)) {
            if (hedge) f.set(u, 1, 0, Parts.leaves("oak")); else f.set(u, 1, 0, "minecraft:smooth_stone");
        }
        for (int v = 1; v < f.D; v++) for (int u : new int[]{0, f.W - 1}) f.set(u, 1, v, hedge ? Parts.leaves("oak") : "minecraft:smooth_stone");
        for (int u = 0; u < f.W; u++) f.set(u, 1, f.D - 1, hedge ? Parts.leaves("oak") : "minecraft:smooth_stone");
        // parking beside the house
        int pu = u0 > 5 ? 1 : u1 + 2;
        if (pu + 3 < f.W - 1) {
            f.box(pu, 0, 1, Math.min(f.W - 2, pu + 3), 0, 6, "minecraft:gravel");
            f.box(pu, 1, 0, Math.min(f.W - 2, pu + 3), 1, 0, Parts.AIR);
            if (r.chance(0.6)) Parts.car(f, pu, 2, r);
        }
        // path from gate to door
        for (int v = 0; v < v0; v++) f.set(gate, 0, v, "minecraft:polished_andesite");
        // house: floors at y1 (ground) and y5
        f.box(u0, 1, v0, u1, 1, v1, "minecraft:spruce_planks");
        walls(f, u0, u1, v0, v1, 2, 8, st[0], st[1], "minecraft:glass", 3);
        for (int u = u0; u <= u1; u++) for (int v : new int[]{v0, v1}) f.set(u, 5, v, st[2]);           // floor band
        for (int v = v0; v <= v1; v++) for (int u : new int[]{u0, u1}) f.set(u, 5, v, st[2]);
        f.box(u0 + 1, 5, v0 + 1, u1 - 1, 5, v1 - 1, "minecraft:spruce_planks");
        Rooms.house(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, new int[]{1, 5}, new int[]{3, 3}, gate, v0, r.next());
        Parts.door(f, "minecraft:spruce_door", gate, 2, v0, Frame.BACK); f.set(gate, 1, v0 - 1, "minecraft:stone_brick_slab[type=bottom]");
        f.box(gate - 1, 4, v0 - 1, gate + 1, 4, v0 - 1, roof.slab);                                  // door canopy
        boolean along = r.chance(0.6);
        if (r.chance(0.6)) Parts.gentle(f, u0, u1, v0, v1, 9, along, roof, st[0], 1);
        else Parts.gable(f, u0, u1, v0, v1, 9, along, roof, st[0], 1, false);
        // engawa and garden at the back
        f.box(u0, 1, v1 + 1, u1, 1, v1 + 1, "minecraft:spruce_slab[type=bottom]");
        if (f.D - v1 > 4) {
            Parts.tree(o, f.x(u1 - 1, v1 + 3), lot.y, f.z(u1 - 1, v1 + 3), r, "maple");
            Parts.stoneLantern(o, f.x(u0 + 1, v1 + 3), lot.y, f.z(u0 + 1, v1 + 3));
            f.box(u0, 0, v1 + 2, u1 - 2, 0, v1 + 2, "minecraft:moss_block");
        }
        f.set(u1 + 1, 1, v0 + 1, "minecraft:smoker[facing=" + f.f(Frame.RIGHT) + "]");               // AC outdoor unit
        if (r.chance(0.45)) f.npc(gate + 1, 2, v0 + 2, "resident");
    }

    /** Kyoto machiya: narrow two-storey wooden town house with lattice front, built to the street */
    public static void machiya(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        ground(f, "minecraft:gravel");
        int u0 = 0, u1 = f.W - 1, v0 = 0, v1 = Math.min(f.D - 4, 14);
        String wood = "minecraft:dark_oak_planks", post = "minecraft:stripped_dark_oak_log[axis=y]", plaster = r.pick("minecraft:white_terracotta", "minecraft:white_concrete", "minecraft:light_gray_terracotta");
        f.box(u0, 1, v0, u1, 1, v1, "minecraft:spruce_planks");
        for (int y = 2; y <= 8; y++) {
            for (int u = u0; u <= u1; u++) {
                boolean c = u == u0 || u == u1;
                String front = c ? post : y <= 4 ? (y == 2 || y == 3 ? "minecraft:spruce_fence" : wood) : y == 5 ? wood : (y == 6 || y == 7) && u > u0 + 1 && u < u1 - 1 ? "minecraft:dark_oak_fence" : plaster;
                f.set(u, y, v0, front);
                f.set(u, y, v1, c ? post : plaster);
            }
            for (int v = v0 + 1; v < v1; v++) { f.set(u0, y, v, y == 5 ? wood : plaster); f.set(u1, y, v, y == 5 ? wood : plaster); }
        }
        f.box(u0 + 1, 5, v0 + 1, u1 - 1, 5, v1 - 1, "minecraft:spruce_planks");
        Rooms.house(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, new int[]{1, 5}, new int[]{3, 3}, u0 + 2, v0, r.next());
        Parts.door(f, "minecraft:spruce_door", u0 + 2, 2, v0, Frame.BACK); f.set(u0 + 2, 1, v0 - 1, "minecraft:stone_brick_slab[type=bottom]");
        // first-floor eave (hisashi) along the street
        for (int u = u0 - 0; u <= u1; u++) f.set(u, 5, v0 - 1, "minecraft:deepslate_tile_stairs[facing=" + f.f(Frame.BACK) + "]");
        f.set(u1 - 1, 2, v0 - 1, "minecraft:potted_bamboo");
        if (r.chance(0.5)) f.npc(u0 + 2, 2, v0 + 3, r.chance(0.5) ? "shopkeeper" : "resident");
        Parts.gentle(f, u0, u1, v0, v1, 9, true, Parts.TILE, plaster, 1);
        // small courtyard garden behind
        if (f.D - v1 > 2) { f.box(u0, 0, v1 + 1, u1, 0, f.D - 1, "minecraft:moss_block"); Parts.stoneLantern(o, f.x(u0 + 1, v1 + 2), lot.y, f.z(u0 + 1, v1 + 2)); }
    }

    static final String[] NORDIC = {"minecraft:red_terracotta", "minecraft:yellow_terracotta", "minecraft:white_terracotta", "minecraft:light_blue_terracotta",
            "minecraft:orange_terracotta", "minecraft:red_terracotta", "minecraft:cyan_terracotta", "minecraft:light_gray_terracotta"};

    /** Scandinavian cottage: coloured timber walls, white trim, steep dark roof, picket fence, flower garden */
    public static void nordic(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        ground(f, "minecraft:grass_block");
        String wall = r.pick(NORDIC), trim = "minecraft:white_concrete";
        Parts.Roof roof = r.pick(Parts.BLACK, Parts.DARK, Parts.REDROOF, Parts.TILE);
        int hw = Math.min(f.W - 3, r.range(11, 13)), hd = Math.min(f.D - 8, r.range(10, 12));
        int u0 = (f.W - hw) / 2, u1 = u0 + hw - 1, v0 = 4, v1 = v0 + hd - 1;
        Parts.line(f, "minecraft:birch_fence", true, 0, f.W - 1, 0, 1);
        f.set(u0 + hw / 2, 1, 0, Parts.AIR);
        for (int v = 0; v < v0; v++) f.set(u0 + hw / 2, 0, v, "minecraft:gravel");
        for (int u = 1; u < f.W - 1; u++) if (u != u0 + hw / 2 && r.chance(0.5)) f.set(u, 1, 1, r.pick("minecraft:poppy", "minecraft:dandelion", "minecraft:cornflower", "minecraft:oxeye_daisy", "minecraft:allium"));
        f.box(u0, 1, v0, u1, 1, v1, "minecraft:spruce_planks");
        walls(f, u0, u1, v0, v1, 2, 8, wall, trim, "minecraft:glass", 3);
        for (int y = 5; y <= 9; y += 4) { for (int u = u0; u <= u1; u++) for (int v : new int[]{v0, v1}) f.set(u, y, v, trim); for (int v = v0; v <= v1; v++) for (int u : new int[]{u0, u1}) f.set(u, y, v, trim); }
        f.box(u0 + 1, 9, v0 + 1, u1 - 1, 9, v1 - 1, "minecraft:spruce_planks");
        Rooms.house(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, new int[]{1, 5}, new int[]{3, 3}, u0 + hw / 2, v0, r.next()); Rooms.attic(f, u0 + 1, v0 + 1, 5, 9, v1);
        Parts.door(f, "minecraft:spruce_door", u0 + hw / 2, 2, v0, Frame.BACK); f.set(u0 + hw / 2, 1, v0 - 1, "minecraft:stone_brick_slab[type=bottom]");
        if (r.chance(0.45)) f.npc(u0 + 2, 2, v0 + 2, "resident");
        boolean gableToStreet = r.chance(0.5);
        Parts.gable(f, u0, u1, v0, v1, 10, !gableToStreet, roof, wall, 1, false);
        // window in the gable
        if (gableToStreet) f.set(u0 + hw / 2, 11, v0, "minecraft:glass"); else f.set(u0, 11, (v0 + v1) / 2, "minecraft:glass");
        // brick chimney
        f.box(u1 - 2, 10, v1 - 2, u1 - 2, 11 + hd / 2, v1 - 2, "minecraft:bricks");
        if (f.D - v1 > 4) Parts.tree(o, f.x(u0 > 3 ? 2 : f.W - 3, v1 + 3), lot.y, f.z(u0 > 3 ? 2 : f.W - 3, v1 + 3), r, r.pick("birch", "pine", "oak"));
    }

    /** row of narrow, tall, gable-fronted Nordic harbour houses (Bryggen style), one per 6-8 blocks */
    public static void nordicRow(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        ground(f, "minecraft:gravel");
        int u = 0;
        while (u + 8 < f.W) {
            int w = Math.min(f.W - u, r.range(9, 12));
            if (w % 2 == 0) w--;                      // odd width gives a sharp ridge
            int u1 = u + w - 1, v0 = 1, v1 = Math.min(f.D - 2, r.range(11, 14));
            String wall = r.pick(NORDIC), trim = "minecraft:white_concrete";
            int floors = r.range(2, 3), top = 1 + floors * 4;
            f.box(u, 1, v0, u1, 1, v1, "minecraft:spruce_planks");
            for (int y = 2; y <= top; y++) for (int a = u; a <= u1; a++) {
                boolean c = a == u || a == u1;
                boolean win = (y - 2) % 4 == 1 || (y - 2) % 4 == 2;
                f.set(a, y, v0, c ? trim : win && (a - u) % 2 == 1 ? "minecraft:glass" : wall);
                f.set(a, y, v1, c ? trim : wall);
            }
            for (int v = v0 + 1; v < v1; v++) for (int y = 2; y <= top; y++) { f.set(u, y, v, wall); f.set(u1, y, v, wall); }
            for (int y = 5; y <= top; y += 4) f.box(u + 1, y, v0 + 1, u1 - 1, y, v1 - 1, "minecraft:spruce_planks");
            int[] ys = new int[floors], hd = new int[floors]; for (int i = 0; i < floors; i++) { ys[i] = 1 + 4 * i; hd[i] = 3; }
            Rooms.house(f, u + 1, v0 + 1, u1 - 1, v1 - 1, ys, hd, u + w / 2, v0, r.next());
            Parts.door(f, "minecraft:spruce_door", u + w / 2, 2, v0, Frame.BACK); f.set(u + w / 2, 1, v0 - 1, "minecraft:stone_brick_slab[type=bottom]");
            if (r.chance(0.35)) f.npc(u + 2, 2, v0 + 3, r.chance(0.4) ? "shopkeeper" : "resident");
            f.box(u, top, v0, u1, top, v1, trim); f.box(u + 1, top, v0 + 1, u1 - 1, top, v1 - 1, "minecraft:spruce_planks"); Parts.gable(f, u, u1, v0, v1, top + 1, false, r.pick(Parts.BLACK, Parts.DARK, Parts.TILE), wall, 0, true);
            Rooms.attic(f, u + 1, v0 + 1, ys[floors - 1], top, v1); f.set(u + w / 2, top + 3, v0, "minecraft:glass");
            u += w;
        }
    }

    /** modern villa: white boxes, glass ground floor, cantilevered upper floor, infinity pool, hedges */
    public static void villa(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        ground(f, "minecraft:grass_block");
        int W = f.W, D = f.D;
        Parts.hedge(f, 0, 0, W - 1, 0, 2); Parts.hedge(f, 0, 0, 0, D - 1, 2); Parts.hedge(f, W - 1, 0, W - 1, D - 1, 2); Parts.hedge(f, 0, D - 1, W - 1, D - 1, 2);
        int gu = W / 2 - 2;
        f.box(gu, 1, 0, gu + 3, 2, 0, Parts.AIR);
        for (int v = 0; v < 9; v++) f.box(gu, 0, v, gu + 3, 0, v, "minecraft:smooth_stone");                  // driveway
        if (r.chance(0.8)) Parts.car(f, gu, 3, r);
        String white = "minecraft:white_concrete", glass = r.pick("minecraft:glass", "minecraft:light_gray_stained_glass");
        String accent = r.pick("minecraft:dark_oak_planks", "minecraft:stripped_spruce_wood[axis=y]", "minecraft:polished_deepslate", "minecraft:smooth_sandstone");
        int u0 = 3, u1 = Math.min(W - 4, u0 + r.range(15, 20)), v0 = 10, v1 = Math.min(D - 12, v0 + r.range(10, 13));
        // ground floor: glass pavilion on a stone plinth
        f.box(u0, 1, v0, u1, 1, v1, "minecraft:smooth_quartz");
        for (int y = 2; y <= 4; y++) for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
            if (!edge) continue;
            boolean post = (u == u0 || u == u1) && (v == v0 || v == v1);
            f.set(u, y, v, post ? white : (u == u1 && v < v0 + 4) ? accent : glass);
        }
        f.box(u0, 5, v0, u1, 5, v1, white);
        for (int u = u0 + 3; u < u1; u += 5) f.set(u, 5, (v0 + v1) / 2, "minecraft:sea_lantern");
        // upper floor: white box, shifted and cantilevered toward the garden
        int s = 2;
        int a0 = u0 + s, a1 = Math.min(W - 3, u1 + s - 2), b0 = v0 + 2, b1 = v1 + 3;
        for (int y = 6; y <= 9; y++) for (int u = a0; u <= a1; u++) for (int v = b0; v <= b1; v++) {
            boolean edge = u == a0 || u == a1 || v == b0 || v == b1;
            if (edge) f.set(u, y, v, (y == 7 || y == 8) && (v == b1 || v == b0) && u > a0 && u < a1 ? glass : white);
        }
        f.box(a0 + 1, 6, b0 + 1, a1 - 1, 6, b1 - 1, "minecraft:smooth_quartz");
        f.box(a0, 10, b0, a1, 10, b1, white);
        f.box(a0 + 1, 11, b0 + 1, a1 - 1, 11, b1 - 1, "minecraft:moss_block");                               // green roof
        for (int u = a0 + 2; u < a1; u += 5) f.set(u, 9, (b0 + b1) / 2, "minecraft:sea_lantern");
        Rooms.house(f, new int[][]{{u0 + 1, v0 + 1, u1 - 1, v1 - 1}, {a0 + 1, b0 + 1, a1 - 1, b1 - 1}}, new int[]{1, 6}, new int[]{3, 3}, u0 + 8, v0, r.next());
        Parts.door(f, "minecraft:dark_oak_door", u0 + 8, 2, v0, Frame.BACK); f.set(u0 + 8, 1, v0 - 1, "minecraft:smooth_quartz_slab[type=bottom]");
        // pool and deck behind the house
        int pv0 = Math.min(b1 + 3, D - 9), pv1 = Math.min(D - 3, pv0 + 5), pu0 = 3, pu1 = Math.min(W - 4, pu0 + r.range(10, 14));
        f.box(pu0 - 1, 0, pv0 - 1, pu1 + 1, 0, pv1 + 1, "minecraft:smooth_quartz");
        f.box(pu0, -2, pv0, pu1, -2, pv1, "minecraft:light_blue_concrete");
        f.box(pu0, -1, pv0, pu1, 0, pv1, "minecraft:water");
        for (int u = pu0; u <= pu1; u += 4) f.set(u, -2, pv0, "minecraft:sea_lantern");
        for (int u = pu1 + 2; u < W - 2; u++) f.box(u, 0, pv0, u, 0, pv1, "minecraft:birch_planks");
        Parts.tree(o, f.x(W - 4, 4), lot.y, f.z(W - 4, 4), r, r.pick("birch", "oak", "cherry"));
        f.npc(u0 + 4, 2, v0 + 3, "resident");
        if (r.chance(0.5)) f.npc(pu1 + 2 > W - 2 ? 3 : pu1 + 2, 1, pv0 - 2, "resident");
        Parts.tree(o, f.x(2, D - 3), lot.y, f.z(2, D - 3), r, r.pick("birch", "pine"));
    }

    /** gassho-zukuri farmhouse with steep thatched roof (Shirakawa-go) */
    public static void gassho(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        ground(f, "minecraft:grass_block");
        int hw = Math.min(f.W - 3, r.range(13, 16)), hd = Math.min(f.D - 4, 11);
        int u0 = (f.W - hw) / 2, u1 = u0 + hw - 1, v0 = 2, v1 = v0 + hd - 1;
        String wood = "minecraft:dark_oak_planks", post = "minecraft:dark_oak_log[axis=y]", panel = "minecraft:white_terracotta";
        f.box(u0, 1, v0, u1, 1, v1, "minecraft:spruce_planks");
        for (int y = 2; y <= 4; y++) {
            for (int u = u0; u <= u1; u++) for (int v : new int[]{v0, v1}) {
                boolean c = u == u0 || u == u1 || (u - u0) % 4 == 0;
                f.set(u, y, v, c ? post : y == 3 && (u - u0) % 4 == 2 ? "minecraft:glass" : y == 4 ? wood : panel);
            }
            for (int v = v0 + 1; v < v1; v++) for (int u : new int[]{u0, u1}) f.set(u, y, v, y == 4 ? wood : panel);
        }
        Rooms.house(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, new int[]{1}, new int[]{3}, u0 + hw / 2, v0, r.next());
        Parts.door(f, "minecraft:spruce_door", u0 + hw / 2, 2, v0, Frame.BACK); f.set(u0 + hw / 2, 1, v0 - 1, "minecraft:spruce_slab[type=bottom]");
        String hay = "minecraft:hay_block[axis=y]";
        // steep A-frame thatch: each step in 1, up 2
        for (int t = 0; ; t++) {
            int p = v0 - 1 + t, q = v1 + 1 - t, y = 5 + 2 * t;
            if (p > q) break;
            for (int u = u0 - 1; u <= u1 + 1; u++) {
                f.set(u, y, p, hay); f.set(u, y + 1, p, hay);
                f.set(u, y, q, hay); f.set(u, y + 1, q, hay);
            }
            for (int v = p + 1; v < q; v++) for (int k = 0; k < 2; k++) {        // gable ends: timber with small windows
                boolean win = k == 0 && v == (v0 + v1) / 2 && t > 0 && t < 4;
                f.set(u0, y + k, v, win ? "minecraft:glass" : wood);
                f.set(u1, y + k, v, win ? "minecraft:glass" : wood);
            }
            if (p == q) { for (int u = u0 - 1; u <= u1 + 1; u++) f.set(u, y + 2, p, "minecraft:dark_oak_log[axis=" + (f.right.alongX() ? "x" : "z") + "]"); break; }
        }
        f.set(u1 + 1, 1, v1 - 1, "minecraft:composter");
        f.npc(u0 + 3, 2, v0 + 3, "resident");
        f.npc(u1 + 2 < f.W ? u1 + 1 : u0 - 1, 1, v0 + 2, "farmer");
        f.box(u0 - 1, 1, v1 + 1, u0 + 1, 1, v1 + 1, "minecraft:oak_log[axis=" + (f.right.alongX() ? "x" : "z") + "]");                    // woodpile
    }
}
