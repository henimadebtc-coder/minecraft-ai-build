package com.henima.amancity.core;

/** Chinese architecture: Beijing siheyuan courtyard houses, an imperial palace (Forbidden City style),
 *  drum tower, brick pagoda temple, Suzhou-style garden, city wall with gate towers. */
public final class China {
    private China() {}
    static final String GRAY = "yuushya:gray_tile|minecraft:stone_bricks";        // grey Beijing brick
    static final String RED = "minecraft:red_concrete", RED2 = "minecraft:red_terracotta";
    static final String MARBLE = "minecraft:smooth_quartz", MARBLE_WALL = "minecraft:diorite_wall", WOOD = "minecraft:dark_oak_planks";
    static final String LATTICE = "minecraft:spruce_fence", DOOR = "minecraft:mangrove_door", WARM = "minecraft:shroomlight";

    /** a hall: walls u0..u1 x v0..v1, front (door side) toward `frontLocal`, red posts, lattice windows, tile gable roof */
    static int hall(Frame f, int u0, int u1, int v0, int v1, int h, int front, String roof, boolean hip) {
        boolean frontOnV = front == Frame.FRONT || front == Frame.BACK;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
            f.set(u, 0, v, GRAY);
            f.set(u, 1, v, "minecraft:spruce_planks");
            if (!edge) { f.box(u, 2, v, u, h, v, Parts.AIR); continue; }
            boolean frontFace = frontOnV ? v == (front == Frame.FRONT ? v0 : v1) : u == (front == Frame.LEFT ? u0 : u1);
            int along = frontOnV ? u - u0 : v - v0;
            boolean post = along % 3 == 0 || u == u0 && v == v0 || u == u1 && v == v1 || u == u0 && v == v1 || u == u1 && v == v0;
            for (int y = 2; y <= h; y++) {
                String s;
                if (post) s = RED;
                else if (frontFace) s = y == h ? RED : y <= 3 ? (along % 3 == 1 ? DOOR + "[facing=" + f.f(front) + ",half=" + (y == 2 ? "lower" : "upper") + ",hinge=left,open=false]" : LATTICE) : y == h - 1 ? WOOD : LATTICE;
                else s = y <= 3 ? GRAY : y == h ? RED : "minecraft:white_terracotta";
                f.set(u, y, v, s);
            }
        }
        f.set((u0 + u1) / 2, h, (v0 + v1) / 2, WARM);
        boolean alongU = (u1 - u0) >= (v1 - v0);
        if (hip) return Parts.tileHip(f, u0 - 2, v0 - 2, u1 + 2, v1 + 2, h + 1, roof);
        return Parts.tileGable(f, u0, u1, v0, v1, h + 1, alongU, roof, 1, GRAY);
    }

    /** Beijing courtyard house: gate in the front-right corner, main hall at the back, side halls, tree in the yard */
    public static void siheyuan(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, ((u + v) & 1) == 0 ? GRAY : "minecraft:stone_bricks");
        // perimeter wall with tile coping
        for (int u = 0; u < W; u++) for (int v : new int[]{0, D - 1}) { f.box(u, 1, v, u, 4, v, GRAY); f.set(u, 5, v, "minecraft:deepslate_tile_slab[type=bottom]"); }
        for (int v = 1; v < D - 1; v++) for (int u : new int[]{0, W - 1}) { f.box(u, 1, v, u, 4, v, GRAY); f.set(u, 5, v, "minecraft:deepslate_tile_slab[type=bottom]"); }
        // main hall at the back (faces the courtyard), side halls, front row
        int mv0 = D - 9, mv1 = D - 2;
        hall(f, 2, W - 3, mv0, mv1, 6, Frame.FRONT, "gray", false); furnish(f, 3, mv0 + 1, W - 4, mv1 - 1, 4, Frame.FRONT, 0, r.next());
        int sv0 = 9, sv1 = mv0 - 2;
        if (sv1 - sv0 >= 5) {
            hall(f, 1, 7, sv0, sv1, 5, Frame.RIGHT, "gray", false); furnish(f, 2, sv0 + 1, 6, sv1 - 1, 3, Frame.RIGHT, 1, r.next());
            hall(f, W - 8, W - 2, sv0, sv1, 5, Frame.LEFT, "gray", false); furnish(f, W - 7, sv0 + 1, W - 3, sv1 - 1, 3, Frame.LEFT, 1, r.next());
        }
        hall(f, 1, W - 8, 1, 6, 5, Frame.BACK, "gray", false); furnish(f, 2, 2, W - 9, 5, 3, Frame.BACK, 2, r.next());
        // gate in the front-right corner: red doors under a little roof, stone steps, lanterns
        int gu = W - 4;
        f.box(gu - 1, 1, 0, gu + 1, 4, 0, Parts.AIR);
        f.set(gu, 1, 0, DOOR + "[facing=" + f.f(Frame.BACK) + ",half=lower,hinge=left,open=false]");
        f.set(gu, 2, 0, DOOR + "[facing=" + f.f(Frame.BACK) + ",half=upper,hinge=left,open=false]");
        f.box(gu - 1, 1, 0, gu - 1, 4, 0, RED); f.box(gu + 1, 1, 0, gu + 1, 4, 0, RED);
        f.box(gu - 2, 5, -1, gu + 2, 5, 1, "minecraft:deepslate_tile_slab[type=bottom]");
        f.set(gu - 1, 4, -1, "minecraft:red_wool"); f.set(gu + 1, 4, -1, "minecraft:red_wool");          // red lanterns
        f.box(gu - 1, 0, -1, gu + 1, 0, -1, "minecraft:stone_brick_slab[type=top]");
        // courtyard: brick cross path, a tree, potted plants, a water jar
        int cu = W / 2, cv = (sv0 + mv0) / 2;
        Parts.tree(o, f.x(cu - 3, cv), lot.y, f.z(cu - 3, cv), r, r.pick("oak", "sakura", "small"));
        f.set(cu + 3, 1, cv, "minecraft:cauldron");
        f.set(cu + 3, 1, cv + 2, "minecraft:potted_bamboo"); f.set(cu - 1, 1, mv0 - 1, "minecraft:potted_red_tulip");
        if (r.chance(0.6)) f.npc(cu + 1, 1, cv - 2, "resident");
    }

    /** furnish a hall whose door side is `front`; kind 0 main hall, 1 bedroom, 2 kitchen and dining */
    static void furnish(Frame f, int u0, int v0, int u1, int v1, int head, int front, int kind, long seed) {
        if (!f.touches(u0, v0, u1, v1) || u1 - u0 < 2 || v1 - v0 < 2) return;
        Rooms.Room m = new Rooms.Room(f, u0, v0, u1, v1, 1, head, new Rand(seed)); boolean alongU = front == Frame.FRONT || front == Frame.BACK;
        for (int i = 0; i <= (alongU ? u1 - u0 : v1 - v0); i++) m.keep(alongU ? u0 + i : front == Frame.LEFT ? u0 : u1, alongU ? front == Frame.FRONT ? v0 : v1 : v0 + i);   // doors all along that side
        String c = m.r.pick("red", "white", "brown"); m.light();
        if (kind == 0) { Rooms.dining(m, "dark_oak"); Rooms.sofa(m, "red"); Rooms.books(m); Rooms.books(m); Rooms.bed(m, c, true); Rooms.wardrobe(m); Rooms.store(m, "home"); Rooms.plant(m); }
        else if (kind == 1) { Rooms.bed(m, c, true); Rooms.wardrobe(m); Rooms.desk(m); Rooms.bed(m, "white", false); Rooms.plant(m); }
        else { Rooms.kitchen(m); Rooms.dining(m, "spruce"); Rooms.store(m, "home"); Rooms.plant(m); }
    }

    /** a Chinese temple compound: red walls, gate hall, tall brick pagoda, main hall with orange-tile hip roof */
    public static void temple(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, Math.abs(u - cu) <= 2 ? "minecraft:stone_bricks" : "minecraft:gravel");
        for (int u = 0; u < W; u++) for (int v : new int[]{0, D - 1}) { f.box(u, 1, v, u, 4, v, RED); f.set(u, 5, v, "minecraft:brick_slab[type=bottom]"); }
        for (int v = 0; v < D; v++) for (int u : new int[]{0, W - 1}) { f.box(u, 1, v, u, 4, v, RED); f.set(u, 5, v, "minecraft:brick_slab[type=bottom]"); }
        hall(f, cu - 5, cu + 5, 1, 6, 6, Frame.FRONT, "orange", true);
        f.box(cu - 1, 1, 0, cu + 1, 4, 6, Parts.AIR);
        brickPagoda(f, cu, D / 2 - 2, 6, 7);
        hall(f, cu - 10, cu + 10, D - 14, D - 3, 9, Frame.FRONT, "orange", true);
        for (int i = 0; i < 6; i++) { int u = r.chance(0.5) ? 3 : W - 4, v = r.range(8, D - 16); Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, "pine"); }
        f.set(cu, 1, D / 2 + 8, "minecraft:cauldron"); f.set(cu, 2, D / 2 + 8, "minecraft:campfire[lit=true]");
        f.npc(cu - 2, 1, D / 2 + 10, "monk"); f.npc(cu + 3, 1, D - 17, "monk"); f.npc(cu + 1, 1, 9, "resident");
    }

    /** square brick pagoda (Big Wild Goose style): stepped storeys with corbelled eaves, arched windows */
    public static void brickPagoda(Frame f, int cu, int cv, int s, int tiers) {
        String brick = "minecraft:mud_bricks", eave = "minecraft:mud_brick_stairs", dark = "minecraft:packed_mud";
        f.box(cu - s - 3, 0, cv - s - 3, cu + s + 3, 2, cv + s + 3, "minecraft:stone_bricks");
        int y = 3;
        for (int t = 0; t < tiers; t++) {
            int h = s - t * s / (tiers + 2), sh = t == 0 ? 7 : 5;
            for (int k = 0; k < sh; k++) for (int u = cu - h; u <= cu + h; u++) for (int v = cv - h; v <= cv + h; v++) {
                boolean edge = Math.abs(u - cu) == h || Math.abs(v - cv) == h;
                if (!edge) continue;
                boolean win = (u == cu || v == cv) && k >= 1 && k <= (t == 0 ? 4 : 2);
                f.set(u, y + k, v, win ? Parts.AIR : ((u + v + k) % 4 == 0 ? dark : brick));
            }
            f.box(cu - h + 1, y, cv - h + 1, cu + h - 1, y + sh - 1, cv + h - 1, dark);
            y += sh;
            // corbelled eave: upside-down stairs ring then slab ring
            for (int u = cu - h - 1; u <= cu + h + 1; u++) for (int v = cv - h - 1; v <= cv + h + 1; v++) {
                if (Math.abs(u - cu) != h + 1 && Math.abs(v - cv) != h + 1) continue;
                String face = Math.abs(u - cu) == h + 1 ? (u > cu ? "west" : "east") : (v > cv ? "north" : "south");
                f.set(u, y, v, eave + "[facing=" + face + ",half=top]");
            }
            f.box(cu - h - 1, y + 1, cv - h - 1, cu + h + 1, y + 1, cv + h + 1, "minecraft:mud_brick_slab[type=bottom]");
            y += 1;
        }
        f.box(cu - 1, y, cv - 1, cu + 1, y + 1, cv + 1, brick);
        for (int k = 2; k < 8; k++) f.set(cu, y + k, cv, k % 2 == 0 ? "minecraft:gold_block" : "minecraft:iron_bars");
    }

    /** drum tower: massive grey-brick base with an arched passage, two-storey red hall with double-eaved roof */
    public static void drumTower(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2, cv = D / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, ((u + v) & 1) == 0 ? GRAY : "minecraft:stone_bricks");
        int hw = Math.min(16, W / 2 - 4), hd = Math.min(11, D / 2 - 4), bh = 11;
        f.box(cu - hw, 1, cv - hd, cu + hw, bh, cv + hd, GRAY);
        for (int y = 1; y <= 7; y++) {                                                  // arched passage
            int w = y < 6 ? 2 : y == 6 ? 1 : 0;
            f.box(cu - w, y, cv - hd, cu + w, y, cv + hd, Parts.AIR);
        }
        for (int u = cu - hw; u <= cu + hw; u++) for (int v : new int[]{cv - hd, cv + hd}) if ((u & 1) == 0) f.set(u, bh + 1, v, GRAY);
        for (int v = cv - hd; v <= cv + hd; v++) for (int u : new int[]{cu - hw, cu + hw}) if ((v & 1) == 0) f.set(u, bh + 1, v, GRAY);
        Frame g = f;
        int u0 = cu - hw + 3, u1 = cu + hw - 3, v0 = cv - hd + 3, v1 = cv + hd - 3, y0 = bh + 1;
        for (int y = y0; y <= y0 + 7; y++) for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
            if (!edge) { g.set(u, y, v, Parts.AIR); continue; }
            boolean post = (u - u0) % 3 == 0 && (v == v0 || v == v1) || (v - v0) % 3 == 0 && (u == u0 || u == u1);
            g.set(u, y, v, post || y == y0 + 7 ? RED : y == y0 ? RED : LATTICE);
        }
        Parts.tileHip(g, u0 - 3, v0 - 3, u1 + 3, v1 + 3, y0 + 8, "gray");
        int y2 = y0 + 11;
        for (int y = y2; y <= y2 + 6; y++) for (int u = u0 + 2; u <= u1 - 2; u++) for (int v = v0 + 2; v <= v1 - 2; v++) {
            boolean edge = u == u0 + 2 || u == u1 - 2 || v == v0 + 2 || v == v1 - 2;
            g.set(u, y, v, edge ? ((u - u0) % 3 == 2 || (v - v0) % 3 == 2 || y == y2 + 6 ? RED : LATTICE) : Parts.AIR);
        }
        g.set(cu, y2 + 2, cv, "minecraft:note_block");
        f.npc(cu - 4, 1, cv - hd - 2, "soldier"); f.npc(cu + 4, 1, cv - hd - 2, "soldier"); f.npc(cu, bh + 2, cv, "resident");
        Parts.tileHip(g, u0 - 1, v0 - 1, u1 + 1, v1 + 1, y2 + 7, "gray");
    }

    /** Suzhou garden: white walls with a moon gate, pond with a zig-zag bridge, rockery, pavilion, covered gallery, bamboo */
    public static void garden(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, (u * 3 + v * 7) % 11 == 0 ? "minecraft:moss_block" : "minecraft:grass_block");
        String wall = "minecraft:white_concrete";
        for (int u = 0; u < W; u++) for (int v : new int[]{0, D - 1}) { f.box(u, 1, v, u, 4, v, wall); f.set(u, 5, v, "minecraft:deepslate_tile_slab[type=bottom]"); }
        for (int v = 0; v < D; v++) for (int u : new int[]{0, W - 1}) { f.box(u, 1, v, u, 4, v, wall); f.set(u, 5, v, "minecraft:deepslate_tile_slab[type=bottom]"); }
        // moon gate
        f.box(cu - 3, 1, 0, cu + 3, 4, 0, wall);
        for (int du = -3; du <= 3; du++) for (int dy = 0; dy <= 6; dy++) if (du * du + (dy - 3) * (dy - 3) <= 9 && dy >= 1) f.set(cu + du, dy, 0, Parts.AIR);
        f.box(cu - 4, 5, 0, cu + 4, 6, 0, wall);
        f.box(cu - 5, 7, 0, cu + 5, 7, 0, "minecraft:deepslate_tile_slab[type=bottom]");
        // pond
        double pu = W * 0.45, pv = D * 0.55, ru = W * 0.28, rv = D * 0.22;
        for (int u = 2; u < W - 2; u++) for (int v = 4; v < D - 3; v++) {
            double q = Math.pow((u - pu) / ru, 2) + Math.pow((v - pv) / rv, 2) + 0.15 * Math.sin(u * 0.7) * Math.cos(v * 0.5);
            if (q < 1) { f.box(u, -2, v, u, 0, v, "minecraft:water"); f.set(u, -3, v, "minecraft:mud"); if (((u * 13 + v * 7) % 17) == 0) f.set(u, 1, v, "minecraft:lily_pad"); }
            else if (q < 1.25) f.set(u, 0, v, (u + v) % 3 == 0 ? "minecraft:mossy_cobblestone" : "minecraft:tuff");
        }
        // zig-zag bridge across the pond
        int bu = (int) pu, bv = (int) (pv - rv) - 1;
        for (int k = 0; k < (int) (rv * 2) + 2; k++) {
            int u = bu + ((k / 4) % 2 == 0 ? 0 : 3);
            f.box(u, 1, bv + k, u + 2, 1, bv + k, "minecraft:spruce_slab[type=bottom]");
            if (k % 4 == 3) f.box(bu, 1, bv + k, bu + 5, 1, bv + k, "minecraft:spruce_slab[type=bottom]");
        }
        // rockery (Taihu stones)
        for (int i = 0; i < 12; i++) {
            int u = (int) (pu + ru * 0.8) + r.range(-3, 3), v = (int) (pv - rv * 0.3) + r.range(-4, 4), h = r.range(2, 6);
            f.box(u, 1, v, u, h, v, r.pick("minecraft:tuff", "minecraft:andesite", "minecraft:calcite", "minecraft:diorite"));
        }
        // waterside pavilion on red posts with a hip roof
        int au = (int) (pu - ru) + 2, av = (int) pv;
        f.box(au - 3, 0, av - 3, au + 3, 1, av + 3, "minecraft:stone_bricks");
        for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) f.box(au + p[0], 2, av + p[1], au + p[0], 5, av + p[1], RED);
        f.box(au - 2, 6, av - 2, au + 2, 6, av + 2, WOOD);
        Parts.tileHip(f, au - 4, av - 4, au + 4, av + 4, 7, "dark");
        // covered gallery along the back wall
        for (int u = 2; u < W - 2; u++) {
            f.set(u, 0, D - 3, "minecraft:stone_bricks");
            if (u % 3 == 0) f.box(u, 1, D - 4, u, 3, D - 4, RED);
        }
        Parts.tileGable(f, 2, W - 3, D - 5, D - 2, 4, true, "dark", 1, null);
        // bamboo groves and trees
        for (int i = 0; i < 25; i++) { int u = r.range(2, W - 3), v = r.range(2, 6); f.box(u, 1, v, u, r.range(4, 7), v, "minecraft:bamboo[age=1,leaves=large,stage=0]"); }
        for (int i = 0; i < 6; i++) { int u = r.range(3, W - 4), v = r.range(8, D - 8); Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, r.pick("pine", "sakura", "maple")); }
        f.npc(au, 2, av, "resident"); f.npc(cu + 3, 1, 4, "resident"); f.npc(4, 1, D - 6, "resident");
    }

    /** imperial palace in a 2x3 superblock: red walls, Meridian Gate, golden-water stream with bridges,
     *  Hall of Supreme Harmony on a three-tier marble terrace, rear halls, side galleries, corner towers */
    public static void palace(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v))
            f.set(u, 0, v, Math.abs(u - cu) <= 2 ? MARBLE : ((u + v) % 2 == 0 ? "minecraft:stone_bricks" : "minecraft:polished_andesite"));
        String roof = "orange";
        // outer wall: red with tile coping, 3 thick
        int wh = 9;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) {
            boolean wall = u < 3 || u >= W - 3 || v >= D - 3 || (v >= 12 && v < 15);
            if (!wall || v < 12) continue;
            if (!f.touches(u, v, u, v)) continue;
            f.box(u, 1, v, u, wh, v, RED);
            f.set(u, wh + 1, v, "minecraft:brick_slab[type=bottom]");
        }
        // corner towers on the back corners
        for (int[] c : new int[][]{{4, D - 5}, {W - 5, D - 5}}) {
            f.box(c[0] - 3, wh + 1, c[1] - 3, c[0] + 3, wh + 5, c[1] + 3, RED);
            f.box(c[0] - 2, wh + 6, c[1] - 2, c[0] + 2, wh + 6, c[1] + 2, WOOD);
            Parts.tileHip(f, c[0] - 5, c[1] - 5, c[0] + 5, c[1] + 5, wh + 7, roof);
        }
        // Meridian Gate on the front wall: red base with three tunnels, hall on top
        int gv0 = 6, gv1 = 18, ghw = 22;
        f.box(cu - ghw, 1, gv0, cu + ghw, wh + 2, gv1, RED);
        for (int du : new int[]{-8, 0, 8}) for (int y = 1; y <= 7; y++) {
            int w = y < 6 ? (du == 0 ? 2 : 1) : (du == 0 && y == 6 ? 1 : 0);
            f.box(cu + du - w, y, gv0, cu + du + w, y, gv1, Parts.AIR);
        }
        f.box(cu - ghw, wh + 3, gv0, cu + ghw, wh + 3, gv1, MARBLE);
        for (int u = cu - ghw; u <= cu + ghw; u += 2) { f.set(u, wh + 4, gv0, MARBLE_WALL); f.set(u, wh + 4, gv1, MARBLE_WALL); }
        int hu0 = cu - 14, hu1 = cu + 14, hv0 = gv0 + 2, hv1 = gv1 - 2, hy = wh + 4;
        for (int y = hy; y <= hy + 7; y++) for (int u = hu0; u <= hu1; u++) for (int v = hv0; v <= hv1; v++) {
            boolean edge = u == hu0 || u == hu1 || v == hv0 || v == hv1;
            if (!edge) { f.set(u, y, v, Parts.AIR); continue; }
            f.set(u, y, v, (u - hu0) % 3 == 0 || y == hy + 7 ? RED : y < hy + 3 ? LATTICE : "minecraft:red_terracotta");
        }
        Parts.tileHip(f, hu0 - 3, hv0 - 3, hu1 + 3, hv1 + 3, hy + 8, roof);
        Parts.tileHip(f, hu0 + 1, hv0 + 1, hu1 - 1, hv1 - 1, hy + 12, roof);
        // golden-water stream with five marble bridges
        int sv = 26;
        for (int u = 6; u < W - 6; u++) {
            int v = sv + (int) Math.round(3 * Math.sin((u - cu) / (double) (W / 3) * Math.PI));
            f.box(u, -2, v, u, 0, v + 2, "minecraft:water");
            f.set(u, 0, v - 1, MARBLE); f.set(u, 0, v + 3, MARBLE);
            f.set(u, 1, v - 1, MARBLE_WALL); f.set(u, 1, v + 3, MARBLE_WALL);
        }
        for (int du : new int[]{-12, -6, 0, 6, 12}) {
            int v = sv + (int) Math.round(3 * Math.sin(du / (double) (W / 3) * Math.PI));
            f.box(cu + du - 1, 1, v - 1, cu + du + 1, 1, v + 3, MARBLE);
            f.box(cu + du - 1, 2, v - 1, cu + du + 1, 2, v + 3, Parts.AIR);
        }
        // Gate of Supreme Harmony
        int g2 = 38;
        f.box(cu - 16, 1, g2 - 1, cu + 16, 2, g2 + 9, MARBLE);
        hall(f, cu - 13, cu + 13, g2, g2 + 8, 9, Frame.FRONT, roof, true);
        f.box(cu - 1, 1, g2, cu + 1, 4, g2 + 8, Parts.AIR);
        // side galleries along the inner walls
        for (int side = 0; side < 2; side++) {
            int a = side == 0 ? 3 : W - 9, b = side == 0 ? 8 : W - 4;
            for (int v = 20; v < D - 4; v++) { f.set(a, 0, v, "minecraft:stone_bricks"); if (v % 3 == 0) f.box(side == 0 ? b : a, 1, v, side == 0 ? b : a, 4, v, RED); }
            Parts.tileGable(f, a, b, 20, D - 5, 5, false, roof, 1, null);
        }
        // three-tier marble terrace and the Hall of Supreme Harmony
        int tv0 = 58, tv1 = Math.min(D - 30, 104);
        for (int tier = 0; tier < 3; tier++) {
            int m = tier * 3, y = 1 + tier * 2;
            f.box(cu - 30 + m, y, tv0 + m, cu + 30 - m, y + 1, tv1 - m, MARBLE);
            for (int u = cu - 30 + m; u <= cu + 30 - m; u++) { f.set(u, y + 2, tv0 + m, MARBLE_WALL); f.set(u, y + 2, tv1 - m, MARBLE_WALL); }
            for (int v = tv0 + m; v <= tv1 - m; v++) { f.set(cu - 30 + m, y + 2, v, MARBLE_WALL); f.set(cu + 30 - m, y + 2, v, MARBLE_WALL); }
        }
        for (int k = 0; k < 6; k++) for (int u = cu - 3; u <= cu + 3; u++) f.set(u, 1 + k, tv0 - 6 + k, "minecraft:quartz_stairs[facing=" + f.f(Frame.BACK) + "]");
        f.box(cu - 3, 3, tv0, cu + 3, 8, tv0 + 6, Parts.AIR);
        for (int k = 0; k < 6; k++) for (int u = cu - 3; u <= cu + 3; u++) f.set(u, 1 + k, tv0 + k, "minecraft:quartz_stairs[facing=" + f.f(Frame.BACK) + "]");
        int ty = 7, hv = tv0 + 12;
        Frame up = new Frame(o, new Lot(lot.x0, lot.z0, lot.x1, lot.z1, lot.y + ty - 1, lot.front));
        hall(up, cu - 20, cu + 20, hv, hv + 18, 12, Frame.FRONT, roof, true);
        Parts.tileHip(up, cu - 16, hv + 3, cu + 16, hv + 15, 18, roof);
        // rear halls
        int rv = tv1 + 4;
        if (rv + 14 < D - 4) {
            hall(f, cu - 12, cu + 12, rv, rv + 10, 8, Frame.FRONT, roof, true);
            hall(f, cu - 22, cu - 15, rv + 2, rv + 10, 6, Frame.RIGHT, roof, false);
            hall(f, cu + 15, cu + 22, rv + 2, rv + 10, 6, Frame.LEFT, roof, false);
        }
        for (int du : new int[]{-10, -4, 4, 10}) f.npc(cu + du, 1, 3, "soldier");
        f.npc(cu - 5, 1, g2 - 3, "soldier"); f.npc(cu + 5, 1, g2 - 3, "soldier");
        f.npc(cu - 8, 7, tv0 + 8, "soldier"); f.npc(cu + 8, 7, tv0 + 8, "soldier");
        f.npc(cu - 3, 1, sv + 8, "office"); f.npc(cu + 3, 1, sv + 10, "office"); f.npc(cu, 7, hv + 9, "monk");
        // bronze cauldrons and pines in the outer courts
        for (int du : new int[]{-24, 24}) { f.set(cu + du, 1, tv0 - 4, "minecraft:cauldron"); }
        for (int i = 0; i < 8; i++) { int u = r.chance(0.5) ? r.range(10, 18) : r.range(W - 19, W - 11), v = r.range(30, 54); Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, "pine"); }
    }

    /** city wall segment helper: draws wall columns for a world rectangle (used by City along the inner ring) */
    public static void wallColumn(Out o, int x, int z, int y, int h, boolean outerFace, boolean crenel) {
        o.box(x, y + 1, z, x, y + h, z, GRAY);
        if (crenel) o.set(x, y + h + 1, z, GRAY);
    }
}
