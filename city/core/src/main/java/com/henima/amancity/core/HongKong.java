package com.henima.amancity.core;

/** Hong Kong: cruciform residential towers on a retail podium, tong lau shophouse rows hung with signs and
 *  AC units, and a rainbow-coloured public housing estate around a basketball court. */
public final class HongKong {
    private HongKong() {}
    static final String[] PASTEL = {"minecraft:light_blue_concrete", "minecraft:yellow_concrete", "minecraft:pink_concrete", "minecraft:lime_concrete",
            "minecraft:cyan_concrete", "minecraft:orange_concrete"};
    static final String[] FADED = {"minecraft:white_terracotta", "minecraft:light_blue_terracotta", "minecraft:pink_terracotta", "minecraft:yellow_terracotta",
            "minecraft:cyan_terracotta", "minecraft:light_gray_terracotta", "minecraft:white_concrete"};
    static final String HKGLASS = "minecraft:light_blue_stained_glass";

    /** retail podium: glazed shopfronts, signs, roof garden deck */
    static void podium(Frame f, int u0, int u1, int v0, int v1, int top, Rand r) {
        String wall = r.pick("minecraft:light_gray_concrete", "minecraft:white_concrete", "minecraft:smooth_stone");
        for (int y = 1; y <= top; y++) for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
            if (!edge) { if ((y - 1) % 4 == 3) f.set(u, y, v, ((u + v) % 6 == 0) ? "minecraft:sea_lantern" : "minecraft:smooth_stone"); continue; }
            boolean band = (y - 1) % 4 == 3;
            f.set(u, y, v, band ? wall : y <= 3 && (u + v) % 7 == 0 ? wall : HKGLASS);
        }
        // signs on the street face
        for (int u = u0 + 2; u < u1 - 1; u += 4) f.set(u, 4 + r.nextInt(5), v0 - 1, Parts.sign(r.nextInt(29), f.dir(Frame.BACK)));
        f.box(u0, top + 1, v0, u1, top + 1, v1, "minecraft:smooth_stone");
        for (int u = u0; u <= u1; u++) { f.set(u, top + 2, v0, "minecraft:glass_pane[" + f.along(true) + "]"); f.set(u, top + 2, v1, "minecraft:glass_pane[" + f.along(true) + "]"); }
        int mid = (u0 + u1) / 2;
        f.box(mid - 1, 1, v0, mid + 1, 3, v0, Parts.AIR);
        f.set(mid, 4, v0 - 1, Parts.hanzi(r.nextInt(16), f.dir(Frame.BACK)));
        f.npc(u0 + 3, 1, v0 + 3, "shopkeeper"); f.npc(u1 - 3, 1, v0 + 3, r.chance(0.5) ? "chef" : "shopkeeper");
        f.npc(mid, 1, v0 - 2, "resident"); f.npc(mid + 4, top + 2, (v0 + v1) / 2, "resident");
    }

    static boolean plus(int du, int dv, int reach, int half) { return Math.abs(du) <= half && Math.abs(dv) <= reach || Math.abs(dv) <= half && Math.abs(du) <= reach; }
    /** cruciform residential tower centred at (cu, cv) from the podium deck y0 up: one or two flats in every wing around the
     *  stair and lift core, which also serves the podium below */
    static void tower(Frame f, int cu, int cv, int reach, int y0, int floors, int[] below, Rand r) {
        final int half = 7, FH = 4, h = floors * FH, run = 5, c0 = cv - 4, c1 = cv + 4; int[] core = {cu - 3, c0, cu + 3, c1};
        String body = r.pick("minecraft:white_concrete", "minecraft:white_concrete", "yuushya:cream_worn_concrete|minecraft:white_terracotta", "minecraft:light_gray_concrete");
        String accent = r.pick(PASTEL); long seed = r.next();
        for (int du = -reach; du <= reach; du++) for (int dv = -reach; dv <= reach; dv++) {
            if (!plus(du, dv, reach, half)) continue; int u = cu + du, v = cv + dv; if (!f.touches(u, v, u, v)) continue;
            boolean eu = !plus(du + 1, dv, reach, half) || !plus(du - 1, dv, reach, half), ev = !plus(du, dv + 1, reach, half) || !plus(du, dv - 1, reach, half), edge = eu || ev, tip = Math.max(Math.abs(du), Math.abs(dv)) >= reach - 1;
            int al = Math.floorMod(ev ? du : dv, 5);
            for (int y = 0; y <= h; y++) {
                int k = y % FH; boolean slab = k == 0;
                if (!edge) { if (slab) f.set(u, y0 + y, v, (Math.abs(dv) == 5 || Math.abs(dv) == 6) && Math.floorMod(du, 5) == 0 ? "minecraft:sea_lantern" : "minecraft:smooth_stone"); continue; }
                f.set(u, y0 + y, v, slab ? (tip ? accent : body) : eu && ev ? body : k >= 2 && (al == 1 || al == 2 || al == 4) ? HKGLASS : tip ? accent : body);
            }
            if (edge) f.set(u, y0 + h + 1, v, body);
        }
        for (int i = 0; i < floors; i++) Rooms.storey(f, cu - reach + 1, cv - reach + 1, cu + reach - 1, cv + reach - 1, new int[][]{core}, y0 + i * FH, FH - 1, 11, Rand.hash(seed, i),
                (u, v) -> plus(u - cu, v - cv, reach - 1, half - 1), (u, v) -> plus(u - cu, v - cv, reach - 1, half - 1));
        int[] ys = java.util.Arrays.copyOf(below, below.length + floors + 1); for (int i = 0; i <= floors; i++) ys[below.length + i] = y0 + i * FH;
        Interior.core(f, core[0], core[1], ys, run, body, true);
        for (int s = -1; s <= 1; s += 2) { f.box(cu - half, y0 + 1, cv + s * 5, cu - half, y0 + 2, cv + s * 5, Parts.AIR); }      // doors to the roof garden
        // air conditioners and drying racks outside the windows
        for (int i = 0; i < floors; i++) for (int a = 0; a < 4; a++) for (int t = -half + 1; t < half; t += 3) {
            if (Math.floorMod(Rand.hash(seed, i, a, t), 3) != 0) continue; int du = a == 0 ? -reach - 1 : a == 1 ? reach + 1 : t, dv = a == 2 ? -reach - 1 : a == 3 ? reach + 1 : t;
            f.set(cu + du, y0 + i * FH + 1, cv + dv, Parts.ac(f.dir(a == 0 ? Frame.RIGHT : a == 1 ? Frame.LEFT : a == 2 ? Frame.BACK : Frame.FRONT)));
        }
        f.box(cu - 5, y0 + h + 1, cv + 6, cu + 5, y0 + h + 4, cv + 9, "minecraft:light_gray_concrete");       // water tanks and mast
        f.box(cu + 5, y0 + h + 1, cv - 6, cu + 5, y0 + h + 9, cv - 6, "minecraft:iron_bars"); f.set(cu + 5, y0 + h + 10, cv - 6, "minecraft:lightning_rod");
    }

    /** estate: a shopping podium with a big cruciform tower on its roof garden */
    public static void estate(Out o, Lot lot, Rand r, int h) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, top = 12, cu = W / 2, cv = D / 2 + 1, reach = Math.min(20, Math.min(W, D) / 2 - 3), y0 = top + 1; int[] below = {0, 4, 8};
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, "minecraft:smooth_stone");
        podium(f, 1, W - 2, 2, D - 2, top, r); long ps = r.next();
        for (int fl = 0; fl < 3; fl++) { final int py = fl * 4; Interior.fit(f, 3, 4, W - 4, D - 4, py, 3, fl == 2 ? "restaurant" : "shop", Rand.hash(ps, fl), (u, v) ->
                !(Math.abs(u - cu) <= 4 && v >= cv - 7 && v <= cv + 6) && !(py == 0 && Math.abs(u - (W - 1) / 2) <= 2 && v < cv) && u < W - 3 && v < D - 3); }
        tower(f, cu, cv, reach, y0, Math.max(5, h / 4), below, new Rand(r.next()));
    }

    /** a block of tong lau shophouses hung with signs and air conditioners */
    public static void tongLau(Out o, Lot lot, Rand r) { Fabric.lot(o, lot, r, "hk", 4, 6, true); }

    static final String[] RAINBOW = {"minecraft:red_concrete", "minecraft:orange_concrete", "minecraft:yellow_concrete", "minecraft:lime_concrete",
            "minecraft:light_blue_concrete", "minecraft:blue_concrete", "minecraft:purple_concrete"};
    /** rainbow public housing: two gallery-access slab blocks painted in rainbow bands around a basketball court */
    public static void rainbow(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, floors = r.range(12, 17);
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, "minecraft:smooth_stone");
        int off = r.nextInt(7); long seed = r.next();
        gallery(f, D - 13, floors, off, Rand.hash(seed, 1)); gallery(f.flip(), D - 13, floors, off + 3, Rand.hash(seed, 2));
        // basketball court in the courtyard
        int c0 = 14, c1 = D - 15, cu0 = W / 2 - 8, cu1 = W / 2 + 8;
        if (c1 - c0 >= 10) {
            for (int u = cu0; u <= cu1; u++) for (int v = c0; v <= c1; v++)
                f.set(u, 0, v, u == cu0 || u == cu1 || v == c0 || v == c1 || v == (c0 + c1) / 2 ? "minecraft:white_concrete" : "minecraft:green_terracotta");
            for (int v : new int[]{c0 + 1, c1 - 1}) { f.box(W / 2, 1, v, W / 2, 4, v, "minecraft:iron_bars"); f.set(W / 2, 4, v, "minecraft:white_concrete"); }
            for (int u = 2; u < W - 2; u += 7) for (int v : new int[]{c0 - 1, c1 + 1}) Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, "small");
            f.npc(W / 2 - 3, 1, (c0 + c1) / 2 - 3, "resident"); f.npc(W / 2 + 3, 1, (c0 + c1) / 2 + 3, "resident"); f.npc(cu0 - 2, 1, c0 + 2, "resident");
        }
    }
    /** one slab block behind row g0: an open gallery along the court, flats of two or three rooms, stairs and lift in the middle */
    private static void gallery(Frame f, int g0, int floors, int off, long seed) {
        int W = f.W, FH = 4, top = floors * FH, wall = g0 + 2, v1 = g0 + 11, ka = W / 2 - 3; String white = "minecraft:white_concrete";
        for (int u = 1; u < W - 1; u++) { String col = RAINBOW[Math.floorMod(off + (u - 1) / 6, RAINBOW.length)]; for (int v = g0; v <= v1; v++) { if (!f.touches(u, v, u, v)) continue; for (int y = 0; y <= top; y++) {
            int k = y % FH; boolean end = u == 1 || u == W - 2; String s;
            if (k == 0) s = v == g0 || v == v1 ? white : v == g0 + 1 && u % 8 == 4 ? "minecraft:sea_lantern" : "minecraft:smooth_stone";
            else if (v < wall) s = y > FH && k == 1 && v == g0 ? "minecraft:iron_bars[" + f.along(true) + "]" : Parts.AIR;
            else if (end || v == wall) s = v == wall && !end && k == 2 && u % 4 == 3 ? "minecraft:glass" : col;
            else if (v == v1) s = k >= 2 && u % 4 != 0 ? "minecraft:glass" : col;
            else s = Parts.AIR;
            f.set(u, y, v, s);
        } f.set(u, top + 1, v, v == g0 || v == v1 || u == 1 || u == W - 2 ? white : Parts.AIR); } }
        int[] ys = new int[floors + 1]; for (int i = 0; i <= floors; i++) ys[i] = i * FH;
        for (int i = 0; i < floors; i++) {
            Rooms.row(f, 2, wall + 1, ka - 1, v1 - 1, i * FH, FH - 1, 9, wall, Frame.BACK, Rand.hash(seed, i, 0), white); Rooms.row(f, ka + 7, wall + 1, W - 3, v1 - 1, i * FH, FH - 1, 9, wall, Frame.BACK, Rand.hash(seed, i, 1), white);
            if (i % 3 == 1) f.npc(5 + (i * 7) % (W - 10), i * FH + 1, g0 + 1, "resident");
        }
        f.box(ka, 1, v1 - 1, ka + 6, top, v1 - 1, white); Interior.core(f, ka, wall, ys, FH, white, true, 1);
    }
}
