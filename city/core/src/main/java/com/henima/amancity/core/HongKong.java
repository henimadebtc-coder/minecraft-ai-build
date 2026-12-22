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

    static boolean plus(int du, int dv, int arm, int core) {
        return (Math.abs(du) <= core && Math.abs(dv) <= core) || (Math.abs(du) <= 2 && Math.abs(dv) <= arm) || (Math.abs(dv) <= 2 && Math.abs(du) <= arm);
    }
    /** cruciform residential tower centred at (cu, cv) from y0 to y0+h */
    static void tower(Frame f, int cu, int cv, int y0, int h, Rand r) {
        int arm = 8, core = 4;
        String body = r.pick("minecraft:white_concrete", "minecraft:white_concrete", "yuushya:cream_worn_concrete|minecraft:white_terracotta", "minecraft:light_gray_concrete");
        String accent = r.pick(PASTEL);
        for (int du = -arm; du <= arm; du++) for (int dv = -arm; dv <= arm; dv++) {
            if (!plus(du, dv, arm, core)) continue;
            boolean edge = !plus(du + 1, dv, arm, core) || !plus(du - 1, dv, arm, core) || !plus(du, dv + 1, arm, core) || !plus(du, dv - 1, arm, core);
            int u = cu + du, v = cv + dv;
            if (!f.touches(u, v, u, v)) continue;
            boolean tip = Math.abs(du) == arm || Math.abs(dv) == arm;
            for (int y = y0; y <= y0 + h; y++) {
                int k = (y - y0) % 3;
                if (!edge) { if (k == 0) f.set(u, y, v, (du % 4 == 0 && dv % 4 == 0) ? "minecraft:glowstone" : "minecraft:smooth_stone"); continue; }
                String s;
                if (k == 0) s = tip ? accent : body;
                else s = ((du + dv) & 1) == 0 ? HKGLASS : (tip ? accent : body);
                f.set(u, y, v, s);
            }
        }
        // AC units and bay windows scattered over the faces
        Rand q = new Rand(r.next());
        for (int i = 0; i < h * 2; i++) {
            int y = y0 + 1 + 3 * q.nextInt(Math.max(1, h / 3));
            int side = q.nextInt(4), t = q.range(-arm, arm);
            int du = side < 2 ? (side == 0 ? -1 : 1) * (Math.abs(t) <= 2 ? arm : core) : t;
            int dv = side >= 2 ? (side == 2 ? -1 : 1) * (Math.abs(t) <= 2 ? arm : core) : t;
            if (!plus(du, dv, arm, core)) continue;
            int ou = du == arm || (side == 1 && Math.abs(t) > 2 && du == core) ? 1 : du == -arm || (side == 0 && du == -core) ? -1 : 0;
            int ov = side == 3 ? 1 : side == 2 ? -1 : 0;
            if (side < 2) ov = 0; else ou = 0;
            Dir toward = side == 0 ? f.dir(Frame.RIGHT) : side == 1 ? f.dir(Frame.LEFT) : side == 2 ? f.dir(Frame.BACK) : f.dir(Frame.FRONT);
            f.set(cu + du + ou, y, cv + dv + ov, Parts.ac(toward));
        }
        // stairs and lift from the street through the podium to the top flat, a door to the roof garden, one flat in each arm
        int n = h / 3; int[] ys = new int[n + 4]; ys[0] = 0; ys[1] = 4; ys[2] = 8; for (int i = 0; i <= n; i++) ys[3 + i] = y0 + 3 * i;
        for (int i = 0; i <= n; i++) if (y0 + 3 * i + 2 < y0 + h) for (int a = 0; a < 4; a++) flat(f, cu, cv, y0 + 3 * i, a, Rand.hash(cu, cv, i, a) ^ h);
        Interior.core(f, cu - 2, cv - 4, java.util.Arrays.copyOf(ys, y0 + h - ys[n + 3] >= 3 ? n + 4 : n + 3), 5, body, false, 19);
        f.box(cu, y0 + 1, cv - arm, cu, y0 + 2, cv - arm, Parts.AIR); f.box(cu, y0 + 1, cv + arm, cu, y0 + 2, cv + arm, Parts.AIR);
        // crown: plant room, water tank, beacon
        f.box(cu - 3, y0 + h + 1, cv - 3, cu + 3, y0 + h + 4, cv + 3, body);
        f.box(cu - 2, y0 + h + 5, cv - 2, cu + 2, y0 + h + 7, cv + 2, "minecraft:light_gray_concrete");
        f.set(cu, y0 + h + 8, cv, "minecraft:lightning_rod");
        f.set(cu + 3, y0 + h + 3, cv - 4, Parts.sign(q.nextInt(29), f.dir(Frame.BACK)));
    }

    /** furniture in arm a (0 front, 1 right, 2 back, 3 left) of one storey */
    private static void flat(Frame f, int cu, int cv, int y, int a, long k) {
        int su = a == 1 ? 1 : a == 3 ? -1 : 0, sv = a == 0 ? -1 : a == 2 ? 1 : 0; Dir out = f.dir(a == 0 ? Frame.FRONT : a == 1 ? Frame.RIGHT : a == 2 ? Frame.BACK : Frame.LEFT);
        if (!f.touches(cu - 8, cv - 8, cu + 8, cv + 8)) return;
        String c = "minecraft:" + new String[]{"white", "cyan", "light_gray", "brown", "pink"}[(int) Math.floorMod(k, 5)];
        for (int s = -1; s <= 1; s += 2) {
            int pu = su == 0 ? s : 0, pv = sv == 0 ? s : 0;
            for (int d = 5; d <= 7; d++) {
                int u = cu + su * d + pu, v = cv + sv * d + pv; String b;
                if (s < 0) b = d == 7 ? "minecraft:snow[layers=6]" : d == 6 ? c + "_wool" : null;                                    // bed
                else switch ((int) Math.floorMod(k >> 4, 3)) { case 0: b = d == 7 ? Props.fridge(out, false) : d == 6 ? "minecraft:smooth_quartz_slab[type=top]" : null; break; case 1: b = d == 7 ? "minecraft:bookshelf" : d == 6 ? "minecraft:spruce_slab[type=top]" : null; break; default: b = d == 7 ? Props.plant(out) : d == 6 ? "minecraft:quartz_stairs[facing=" + out.id + "]" : null; }
                if (b != null) f.set(u, y + 1, v, b);
                if (s > 0 && d == 7 && Math.floorMod(k >> 4, 3) == 0) f.set(u, y + 2, v, Props.fridge(out, true));
            }
        }
        if (Math.floorMod(k >> 9, 23) == 0) f.npc(cu + su * 4, y + 1, cv + sv * 4 + (sv == 0 ? 1 : 0), "resident");
        if (Math.floorMod(k >> 15, 37) == 0) f.o.chest(f.x(cu + su * 5 + (su == 0 ? 1 : 0), cv + sv * 5 + (sv == 0 ? 1 : 0)), f.y0 + y + 1, f.z(cu + su * 5 + (su == 0 ? 1 : 0), cv + sv * 5 + (sv == 0 ? 1 : 0)), out.opp(), "home");
    }

    /** estate: podium with one to four cruciform towers */
    public static void estate(Out o, Lot lot, Rand r, int h) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, "minecraft:smooth_stone");
        int top = 12;
        podium(f, 1, W - 2, 2, D - 2, top, r); long ps = r.next();
        for (int fl = 0; fl < 3; fl++) { final int py = fl * 4; Interior.fit(f, 3, 4, W - 4, D - 4, py, 3, fl == 2 ? "restaurant" : "shop", Rand.hash(ps, fl), (u, v) -> {
            for (int[] q : at0(W, D)) if (Math.abs(u - q[0]) < 5 && Math.abs(v - q[1]) < 7) return false; return Math.abs(u - (W - 1) / 2) > 2 && u < W - 3 && v < D - 3; }); }
        int n = W >= 40 && D >= 40 ? 4 : W >= 40 ? 2 : 1;
        int[][] at = at0(W, D);
        for (int i = 0; i < n; i++) tower(f, at[i][0], at[i][1], top + 1, h - r.nextInt(Math.max(1, h / 5)), new Rand(r.next()));
    }
    private static int[][] at0(int W, int D) {
        int n = W >= 40 && D >= 40 ? 4 : W >= 40 ? 2 : 1;
        return n == 4 ? new int[][]{{W / 4, D / 4 + 1}, {3 * W / 4, D / 4 + 1}, {W / 4, 3 * D / 4}, {3 * W / 4, 3 * D / 4}}
                : n == 2 ? new int[][]{{W / 4 + 1, D / 2}, {3 * W / 4 - 1, D / 2}} : new int[][]{{W / 2, D / 2}};
    }

    /** a row of tong lau shophouses with verandahs, vertical neon signs, banners, AC units */
    public static void tongLau(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, "minecraft:smooth_stone");
        int u = 0;
        Dir wallward = f.dir(Frame.BACK);
        while (u + 4 < W) {
            int w = Math.min(W - u, r.range(6, 8));
            int u1 = u + w - 1, v0 = 1, v1 = Math.min(D - 2, 14), floors = r.range(4, 7), top = 4 + floors * 3;
            String wall = r.pick(FADED), trim = r.pick("minecraft:white_concrete", "minecraft:light_gray_concrete");
            for (int y = 1; y <= top; y++) for (int a = u; a <= u1; a++) for (int v = v0; v <= v1; v++) {
                boolean edge = a == u || a == u1 || v == v0 || v == v1;
                if (!edge) { if (y == 4 || (y > 4 && (y - 4) % 3 == 0)) f.set(a, y, v, "minecraft:spruce_planks"); else f.set(a, y, v, Parts.AIR); continue; }
                String s;
                if (v == v0) {
                    if (y <= 3) s = a == u || a == u1 ? trim : (y == 3 ? trim : "minecraft:glass");
                    else if ((y - 4) % 3 == 0) s = trim;
                    else s = (a - u) % 2 == 1 && a != u1 ? "minecraft:glass" : wall;
                } else s = (y - 4) % 3 == 0 ? trim : wall;
                f.set(a, y, v, s);
            }
            f.set(u + 1, 3, v0 + 1, "minecraft:glowstone");
            // shop: rolled-up shutter look, goods, a lit sign over the door
            f.box(u + 2, 1, v0, u + 3, 2, v0, Parts.AIR);
            if (r.chance(0.6)) f.npc(u + 2, 1, v0 + 2, r.chance(0.35) ? "chef" : "shopkeeper");
            if (r.chance(0.3)) f.npc(u + 3, 1, v0 - 2, "resident");
            // verandah balconies with railings on alternate floors
            for (int fl = 1; fl < floors; fl += 2) {
                int y = 4 + fl * 3;
                f.box(u, y, v0 - 1, u1, y, v0 - 1, "minecraft:smooth_stone_slab[type=top]");
                Parts.line(f, "minecraft:iron_bars", true, u, u1, v0 - 1, y + 1);
            }
            // vertical neon signs hanging over the street, stacked two or three high
            int su = r.chance(0.5) ? u : u1, sy = 5 + r.nextInt(4), n = r.range(2, 3), sn = r.nextInt(29);
            for (int k = 0; k < n; k++) f.set(su, sy + k, v0 - 2, Parts.sign((sn + k) % 29, wallward));
            f.set(su, sy - 1, v0 - 1, "minecraft:iron_bars");
            if (r.chance(0.6)) f.set(u + w / 2, 4, v0 - 1, Parts.hanzi(r.nextInt(16), wallward));
            for (int i = 0; i < floors; i++) if (r.chance(0.6)) f.set(u + 1 + r.nextInt(Math.max(1, w - 2)), 5 + 3 * i + 1, v0 - 1, Parts.ac(wallward));
            // roof: hut, water tank, antenna
            f.box(u + 1, top + 1, v1 - 4, u + 3, top + 3, v1 - 1, "minecraft:light_gray_concrete");
            f.box(u1 - 1, top + 1, v1 - 2, u1 - 1, top + 2, v1 - 2, "minecraft:barrel[facing=up]");
            if (r.chance(0.5)) f.box(u + 4, top + 1, v0 + 2, u + 4, top + 5, v0 + 2, "minecraft:iron_bars");
            u += w;
        }
    }

    static final String[] RAINBOW = {"minecraft:red_concrete", "minecraft:orange_concrete", "minecraft:yellow_concrete", "minecraft:lime_concrete",
            "minecraft:light_blue_concrete", "minecraft:blue_concrete", "minecraft:purple_concrete"};
    /** rainbow public housing: two slab blocks painted in rainbow bands around a basketball court */
    public static void rainbow(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, floors = r.range(14, 20), top = floors * 3;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, "minecraft:smooth_stone");
        int off = r.nextInt(7);
        for (int blk = 0; blk < 2; blk++) {
            int v0 = blk == 0 ? 2 : D - 11, v1 = v0 + 8;
            for (int u = 1; u < W - 1; u++) {
                String col = RAINBOW[(off + (u - 1) / 6) % RAINBOW.length];
                for (int v = v0; v <= v1; v++) for (int y = 1; y <= top; y++) {
                    boolean edge = u == 1 || u == W - 2 || v == v0 || v == v1;
                    int k = y % 3;
                    if (!edge) { f.set(u, y, v, k == 0 ? "minecraft:smooth_stone" : Parts.AIR); continue; }
                    boolean outer = blk == 0 ? v == v0 : v == v1, gallery = blk == 0 ? v == v1 : v == v0;
                    String s;
                    if (gallery) s = k == 0 ? "minecraft:white_concrete" : k == 1 ? "minecraft:iron_bars" : Parts.AIR;
                    else if (outer) s = k == 0 ? "minecraft:white_concrete" : (u % 3 == 1 ? "minecraft:glass" : col);
                    else s = col;
                    f.set(u, y, v, s);
                }
            }
            f.box(1, top + 1, v0, W - 2, top + 1, v1, "minecraft:white_concrete");
            f.box(W / 2 - 2, top + 2, v0 + 2, W / 2 + 2, top + 4, v1 - 2, "minecraft:light_gray_concrete");
            int ka = W / 2 - 2, kb = blk == 0 ? v0 : v1 - 6, g = blk == 0 ? v1 : v0, in = blk == 0 ? v0 : v0 + 1; int[] ys = new int[floors]; for (int i = 0; i < floors; i++) ys[i] = i * 3;
            for (int i = 0; i < floors; i++) { final int fy = i * 3; Interior.fit(f, 2, in + 1, W - 3, in + 7, fy, 2, "home", Rand.hash(off, blk, i, W), (u, v) -> u > 1 && u < W - 2 && v > in && v < in + 6 && Math.abs(u - W / 2) > 3); if (i % 3 == 1) f.npc(5 + (i * 7) % (W - 10), fy + 1, blk == 0 ? v1 - 1 : v0 + 1, "resident"); }
            Interior.core(f, ka, kb, ys, 3, "minecraft:white_concrete", false, 28);
            for (int u : new int[]{ka - 2, ka + 6}) f.box(u, 1, g, u, 2, g, Parts.AIR);
            for (int y = 3; y < top; y += 3) for (int u = 4; u < W - 3; u += 9) f.set(u, y, blk == 0 ? v1 - 1 : v0 + 1, "minecraft:glowstone");
        }
        // basketball court in the courtyard
        int c0 = 13, c1 = D - 14, cu0 = W / 2 - 8, cu1 = W / 2 + 8;
        if (c1 - c0 >= 10) {
            for (int u = cu0; u <= cu1; u++) for (int v = c0; v <= c1; v++)
                f.set(u, 0, v, u == cu0 || u == cu1 || v == c0 || v == c1 || v == (c0 + c1) / 2 ? "minecraft:white_concrete" : "minecraft:green_terracotta");
            for (int v : new int[]{c0 + 1, c1 - 1}) { f.box(W / 2, 1, v, W / 2, 4, v, "minecraft:iron_bars"); f.set(W / 2, 4, v, "minecraft:white_concrete"); }
            for (int u = 2; u < W - 2; u += 7) for (int v : new int[]{c0 - 1, c1 + 1}) Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, "small");
            f.npc(W / 2 - 3, 1, (c0 + c1) / 2 - 3, "resident"); f.npc(W / 2 + 3, 1, (c0 + c1) / 2 + 3, "resident"); f.npc(cu0 - 2, 1, c0 + 2, "resident");
        }
    }
}
