package com.henima.amancity.core;

/** Landmarks: city hall with civic plaza, stadium, parks, Shinto shrine. */
public final class Civic {
    private Civic() {}

    /** City hall at the back of a large lot; the rest is the civic plaza. */
    public static void cityHall(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++)
            if (f.touches(u, v, u, v)) f.set(u, 0, v, ((u / 3 + v / 3) & 1) == 0 ? "minecraft:polished_andesite" : "minecraft:smooth_stone");
        // building block
        int bw = Math.min(W - 16, 64), bd = 20;
        int u0 = cu - bw / 2, u1 = cu + bw / 2, v1 = D - 8, v0 = v1 - bd;
        String wall = "minecraft:smooth_quartz", trim = "minecraft:quartz_bricks", glass = "minecraft:light_blue_stained_glass";
        // podium and grand stair
        f.box(u0 - 3, 1, v0 - 3, u1 + 3, 2, v1 + 3, "minecraft:stone_bricks");
        for (int i = 0; i < 2; i++) for (int u = cu - 10; u <= cu + 10; u++)
            f.set(u, 1 + i, v0 - 5 + i, "minecraft:stone_brick_stairs[facing=" + f.f(Frame.BACK) + "]");
        f.box(cu - 10, 1, v0 - 3, cu + 10, 1, v0 - 4, "minecraft:stone_bricks");
        int FH = 5, floors = 4, top = 3 + FH * floors;
        for (int y = 3; y <= top; y++) {
            boolean floor = (y - 3) % FH == 0;
            if (floor) f.box(u0 + 1, y, v0 + 1, u1 - 1, y, v1 - 1, "minecraft:polished_diorite");
            for (int u = u0; u <= u1; u++) {
                String s = floor ? trim : (u - u0) % 4 == 0 ? wall : glass;
                f.set(u, y, v0, s); f.set(u, y, v1, s);
            }
            for (int v = v0 + 1; v < v1; v++) {
                String s = floor ? trim : (v - v0) % 4 == 0 ? wall : glass;
                f.set(u0, y, v, s); f.set(u1, y, v, s);
            }
        }
        for (int u = u0 + 3; u < u1; u += 6) for (int v = v0 + 3; v < v1; v += 6) for (int y = 3 + FH; y < top; y += FH) f.set(u, y, v, "minecraft:sea_lantern");
        // doors, offices on every floor, stairs and lift
        f.box(cu - 2, 4, v0, cu + 2, 6, v0, Parts.AIR); f.box(cu - 2, 3, v0 - 1, cu + 2, 3, v0 - 1, "minecraft:quartz_stairs[facing=" + f.f(Frame.BACK) + "]"); long cs = r.next(); final int hu = cu, hv = v1 - 8;
        for (int i = 0; i < floors; i++) Interior.fit(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, 3 + i * FH, FH - 1, i == 0 ? "lobby" : i == 2 ? "library" : "office", Rand.hash(cs, i), (u, v) -> Math.abs(u - hu) > 5 && v > v0 + 1 && v < v1 - 1 && u > u0 + 1 && u < u1 - 1);
        Interior.core(f, cu - 3, hv, new int[]{3, 8, 13, 18}, FH, wall, false, 1); f.npc(cu + 4, 4, v0 + 4, "office"); f.npc(cu - 4, 4, v0 + 5, "police");
        // colonnade portico in front of the central bay
        int pu0 = cu - 13, pu1 = cu + 13, pv = v0 - 3;
        for (int u = pu0; u <= pu1; u += 2) f.box(u, 3, pv, u, 13, pv, "minecraft:quartz_pillar[axis=y]");
        f.box(pu0 - 1, 14, pv - 1, pu1 + 1, 15, v0, trim);
        for (int i = 0; i <= 6; i++) f.box(cu - 12 + 2 * i, 16 + i, pv - 1, cu + 12 - 2 * i, 16 + i, pv - 1, wall);   // pediment
        // roof with balustrade
        Parts.flatRoof(f, u0, u1, v0, v1, top + 1, trim, "minecraft:quartz_slab[type=bottom]");
        // central clock tower with green copper dome
        int tu0 = cu - 5, tu1 = cu + 5, tv0 = v0 + 4, tv1 = tv0 + 10, tt = top + 26;
        for (int y = top + 2; y <= tt; y++) for (int u = tu0; u <= tu1; u++) for (int v = tv0; v <= tv1; v++) {
            boolean edge = u == tu0 || u == tu1 || v == tv0 || v == tv1;
            if (!edge) continue;
            boolean corner = (u == tu0 || u == tu1) && (v == tv0 || v == tv1);
            f.set(u, y, v, corner || (y - top) % 6 == 0 ? trim : (u == cu || v == (tv0 + tv1) / 2) && y > top + 6 ? glass : wall);
        }
        // clock faces
        for (int dy = -2; dy <= 2; dy++) for (int d = -2; d <= 2; d++) {
            if (Math.abs(dy) + Math.abs(d) > 3) continue;
            String face = (dy == 0 && d >= 0) || (d == 0 && dy >= 0) ? "minecraft:black_concrete" : "minecraft:white_concrete";
            f.set(cu + d, tt - 5 + dy, tv0, face);
            f.set(cu + d, tt - 5 + dy, tv1, face);
        }
        double dr = 6.5;
        for (int du = -7; du <= 7; du++) for (int dv = -7; dv <= 7; dv++) for (int dy = 0; dy <= 7; dy++) {
            double d = Math.sqrt(du * du + dv * dv + dy * dy * 1.0);
            if (d <= dr && d > dr - 1.3) f.set(cu + du, tt + 1 + dy, (tv0 + tv1) / 2 + dv, "minecraft:waxed_oxidized_copper");
        }
        f.box(cu, tt + 9, (tv0 + tv1) / 2, cu, tt + 12, (tv0 + tv1) / 2, "minecraft:gold_block");
        // fountain and reflecting pool on the plaza axis
        int fv = v0 - 22;
        for (int du = -7; du <= 7; du++) for (int dv = -7; dv <= 7; dv++) {
            double d = Math.hypot(du, dv);
            if (d <= 7) {
                f.set(cu + du, 0, fv + dv, d > 6 ? "minecraft:smooth_quartz" : "minecraft:water");
                if (d > 6) f.set(cu + du, 1, fv + dv, "minecraft:smooth_quartz_slab[type=bottom]");
                else f.set(cu + du, -1, fv + dv, "minecraft:light_blue_terracotta");
            }
        }
        f.box(cu, 1, fv, cu, 4, fv, "minecraft:quartz_pillar[axis=y]");
        f.set(cu, 5, fv, "minecraft:sea_lantern");
        for (int v = 4; v < fv - 9; v++) for (int u = cu - 3; u <= cu + 3; u++)
            f.set(u, 0, v, Math.abs(u - cu) == 3 ? "minecraft:smooth_quartz" : "minecraft:water");
        // tree rows, lamps and flagpoles
        for (int v = 4; v < v0 - 6; v += 8)
            for (int u : new int[]{cu - 14, cu + 14, cu - 24, cu + 24}) {
                if (u < 2 || u > W - 3) continue;
                f.box(u - 1, 0, v - 1, u + 1, 0, v + 1, "minecraft:grass_block");
                Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, "oak");
            }
        f.npc(cu - 9, 1, fv, "police"); f.npc(cu + 9, 1, fv, "police"); f.npc(cu, 1, fv - 10, "police");
        f.npc(cu - 4, 3, v0 - 2, "soldier"); f.npc(cu + 4, 3, v0 - 2, "soldier");
        f.npc(cu - 6, 1, fv + 10, "office"); f.npc(cu + 6, 1, fv + 12, "office"); f.npc(cu + 14, 1, fv - 4, "resident"); f.npc(cu - 14, 1, fv - 6, "resident");
        for (int i = -2; i <= 2; i++) {
            int u = cu + i * 4, v = v0 - 8;
            f.box(u, 1, v, u, 12, v, "minecraft:iron_bars");
            f.box(u, 10, v + 1, u, 12, v + 3, i == 0 ? "minecraft:red_wool" : i % 2 == 0 ? "minecraft:blue_wool" : "minecraft:white_wool");
        }
    }

    /** open-air stadium filling a superblock */
    public static void stadium(Out o, Lot lot, Rand r) {
        int cx = lot.cx(), cz = lot.cz(), y = lot.y;
        boolean longX = lot.w() >= lot.d();
        int A0 = 33, B0 = 22;                 // inner ellipse (track edge) radii
        if (!longX) { int t = A0; A0 = B0; B0 = t; }
        String seatA = r.pick("minecraft:quartz_stairs", "minecraft:polished_andesite_stairs");
        String seatB = r.pick("minecraft:dark_prismarine_stairs", "minecraft:red_nether_brick_stairs", "minecraft:prismarine_brick_stairs");
        for (int x = Math.max(lot.x0, o.minX); x <= Math.min(lot.x1, o.maxX); x++)
            for (int z = Math.max(lot.z0, o.minZ); z <= Math.min(lot.z1, o.maxZ); z++) {
                int dx = x - cx, dz = z - cz;
                double s = Math.sqrt(dx * dx + (dz * (double) A0 / B0) * (dz * (double) A0 / B0)) - A0;   // offset from the inner ellipse
                if (s < -6) {                                   // pitch
                    boolean line = Math.abs(longX ? dx : dz) == 0 || Math.abs(s + 6) < 0.8 || Math.abs(Math.hypot(dx, dz) - 8) < 0.6;
                    o.set(x, y, z, line ? "minecraft:white_concrete" : (((longX ? dx : dz) / 4) & 1) == 0 ? "minecraft:grass_block" : "minecraft:moss_block");
                } else if (s < 0) {
                    o.set(x, y, z, "minecraft:terracotta");    // running track
                } else if (s < 18) {
                    int row = (int) s;
                    int hy = y + 1 + row;
                    boolean gate = (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) && row < 4;
                    for (int yy = y; yy < hy; yy++) o.set(x, yy, z, gate && yy > y ? Parts.AIR : "minecraft:light_gray_concrete");
                    // stairs face away from the field (their high back is outward)
                    double gx = dx / (double) (A0 * A0), gz = dz / (double) (B0 * B0);
                    String facing = Math.abs(gx) > Math.abs(gz) ? (gx > 0 ? "east" : "west") : (gz > 0 ? "south" : "north");
                    if (!gate) o.set(x, hy, z, ((row / 3 + (int) (Math.atan2(dz, dx) * 6)) & 1) == 0 ? seatA + "[facing=" + facing + "]" : seatB + "[facing=" + facing + "]");
                } else if (s < 21) {
                    o.box(x, y, z, x, y + 18, z, "minecraft:light_gray_concrete");                 // concourse
                } else if (s < 22.5) {
                    for (int yy = y + 1; yy <= y + 28; yy++) {                                  // facade lattice
                        boolean lat = Math.floorMod((int) (Math.atan2(dz, dx) * 40) + yy, 6) == 0 || Math.floorMod((int) (Math.atan2(dz, dx) * 40) - yy, 6) == 0;
                        boolean gate = (Math.abs(dx) <= 3 || Math.abs(dz) <= 3) && yy <= y + 5;
                        o.set(x, yy, z, gate ? Parts.AIR : lat || yy > y + 25 ? "minecraft:white_concrete" : "minecraft:light_blue_stained_glass");
                    }
                    o.set(x, y, z, "minecraft:polished_andesite");
                } else {                                       // fan plaza: paving in rays, planters with trees, flags, kiosks
                    double an = Math.atan2(dz, dx); int ray = Math.floorMod((int) Math.floor(an * 14 / Math.PI + 28), 2);
                    boolean ringLine = Math.floorMod((int) s, 9) == 4;
                    o.set(x, y, z, ringLine ? "minecraft:smooth_quartz" : ray == 0 ? "minecraft:polished_andesite" : "minecraft:light_gray_concrete");
                }
                if (s >= 7 && s < 22 && Math.floorMod((int) (an(dx, dz) * 24), 6) == 0 && (int) s % 5 == 2) o.set(x, y + 28, z, "minecraft:sea_lantern");
                if (s >= -1 && s < 0 && Math.floorMod((int) (an(dx, dz) * 30), 7) == 0 && !(Math.abs(dx) <= 3 || Math.abs(dz) <= 3)) o.set(x, y, z, "minecraft:sea_lantern");
                // roof canopy over the upper stands
                if (s >= 7 && s < 22.5) o.set(x, y + 29, z, (Math.floorMod((int) (Math.atan2(dz, dx) * 30), 4) == 0) ? "minecraft:white_concrete" : "minecraft:white_stained_glass");
            }
        for (int i = 0; i < 4; i++) o.npc(cx - 10 + i * 6, y + 1, cz + (i % 2 == 0 ? 4 : -4), "resident");
        o.npc(cx + (longX ? A0 + 30 : 0), y + 1, cz + (longX ? 0 : A0 + 30), "police");
        // the grounds: trees in planters, lamps, food stalls, flags by the main gate
        for (int x = lot.x0 + 5; x <= lot.x1 - 5; x += 11) for (int z = lot.z0 + 5; z <= lot.z1 - 5; z += 11) {
            int dx = x - cx, dz = z - cz; double s = Math.sqrt(dx * dx + (dz * (double) A0 / B0) * (dz * (double) A0 / B0)) - A0;
            if (s < 31 || Math.abs(dx) < 6 || Math.abs(dz) < 6 || !o.touches(x - 5, z - 5, x + 5, z + 5)) continue;
            long k = Rand.hash(x, z, 21);
            switch ((int) Math.floorMod(k, 6)) {
                case 0: Parts.lamp(o, x, y, z); break;
                case 1: {
                    String c = "minecraft:" + new String[]{"red", "blue", "orange"}[(int) Math.floorMod(k >> 6, 3)];
                    o.box(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, "minecraft:spruce_planks"); o.box(x, y + 1, z, x, y + 1, z + 1, Parts.AIR);
                    for (int i = 0; i < 4; i++) o.box(x + (i < 2 ? -1 : 1), y + 2, z + (i % 2 == 0 ? -1 : 1), x + (i < 2 ? -1 : 1), y + 3, z + (i % 2 == 0 ? -1 : 1), "minecraft:spruce_fence");
                    for (int a = -2; a <= 2; a++) o.box(x + a, y + 4, z - 2, x + a, y + 4, z + 2, a % 2 == 0 ? c + "_wool" : "minecraft:white_wool");
                    o.npc(x, y + 1, z, "chef"); break; }
                default: o.box(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, "minecraft:polished_andesite_slab[type=bottom]"); o.set(x, y, z, "minecraft:grass_block"); o.set(x, y + 1, z, Parts.AIR); Parts.tree(o, x, y, z, new Rand(k), "small");
            }
        }
        for (int i = -6; i <= 6; i += 2) { int fx = longX ? lot.x0 + 3 : cx + i * 2, fz = longX ? cz + i * 2 : lot.z0 + 3; o.box(fx, y + 1, fz, fx, y + 8, fz, "minecraft:iron_bars"); o.box(fx, y + 7, fz, fx, y + 8, fz + 1, Math.abs(i) % 4 == 0 ? "minecraft:red_wool" : "minecraft:white_wool"); }
        // floodlight masts
        for (int[] q : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            int mx = cx + q[0] * (int) ((A0 + 19) * 0.72), mz = cz + q[1] * (int) ((B0 + 19 * B0 / (double) A0) * 0.72);
            o.box(mx, y + 1, mz, mx, y + 36, mz, "minecraft:iron_block");
            o.box(mx - 1, y + 37, mz - 1, mx + 1, y + 39, mz + 1, "minecraft:sea_lantern");
        }
    }

    private static double an(int dx, int dz) { return Math.atan2(dz, dx); }
    /** park: lawn, cross paths, pond, trees, benches, lamps */
    public static void park(Out o, Lot lot, Rand r, boolean japanese) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) {
            if (!f.touches(u, v, u, v)) continue;
            boolean path = Math.abs(u - W / 2) <= 1 || Math.abs(v - D / 2) <= 1 || u == 0 || v == 0 || u == W - 1 || v == D - 1;
            f.set(u, 0, v, path ? "minecraft:gravel" : "minecraft:grass_block");
        }
        // pond in one quadrant
        int qu = r.chance(0.5) ? W / 4 : 3 * W / 4, qv = r.chance(0.5) ? D / 4 : 3 * D / 4;
        double pr = Math.min(W, D) / 7.0;
        for (int du = -(int) pr - 1; du <= pr + 1; du++) for (int dv = -(int) pr - 1; dv <= pr + 1; dv++) {
            double d = Math.hypot(du, dv * 1.3);
            if (d <= pr) {
                f.set(qu + du, 0, qv + dv, "minecraft:water");
                f.set(qu + du, -1, qv + dv, "minecraft:water");
                if (Rand.hash(du, dv) % 9 == 0) f.set(qu + du, 1, qv + dv, "minecraft:lily_pad");
            } else if (d <= pr + 1) f.set(qu + du, 0, qv + dv, japanese ? "minecraft:mossy_cobblestone" : "minecraft:sand");
        }
        // trees on a jittered grid, away from paths and the pond
        String[] kinds = japanese ? new String[]{"cherry", "maple", "pine", "cherry"} : new String[]{"oak", "birch", "oak", "cherry"};
        for (int u = 3; u < W - 3; u += 6) for (int v = 3; v < D - 3; v += 6) {
            int tu = u + r.range(-1, 1), tv = v + r.range(-1, 1);
            String k = r.pick(kinds);
            if (Math.abs(tu - W / 2) <= 3 || Math.abs(tv - D / 2) <= 3) continue;
            if (Math.hypot(tu - qu, (tv - qv) * 1.3) < pr + 3) continue;
            Parts.tree(o, f.x(tu, tv), lot.y, f.z(tu, tv), r, k);
        }
        // benches and lamps along the cross paths
        for (int a = 4; a < Math.max(W, D) - 4; a += 9) {
            if (a < W - 4) { f.set(a, 1, D / 2 + 2, "minecraft:oak_stairs[facing=" + f.f(Frame.BACK) + "]"); Parts.lamp(o, f.x(a + 3, D / 2 - 2), lot.y, f.z(a + 3, D / 2 - 2)); }
            if (a < D - 4) f.set(W / 2 + 2, 1, a, "minecraft:oak_stairs[facing=" + f.f(Frame.RIGHT) + "]");
        }
        if (japanese) for (int[] p : new int[][]{{W / 2 - 3, 3}, {W / 2 + 3, 3}}) Parts.stoneLantern(o, f.x(p[0], p[1]), lot.y, f.z(p[0], p[1]));
        f.npc(W / 2, 1, D / 2 - 4, "resident"); f.npc(W / 2 + 6, 1, D / 2, "resident"); if (r.chance(0.5)) f.npc(4, 1, D / 2, "resident");
    }

    /** Shinto shrine: torii, stone path, lanterns, hall with copper roof, sacred tree */
    public static void shrine(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, (u + v) % 7 == 0 ? "minecraft:moss_block" : "minecraft:gravel");
        for (int v = 0; v < D - 2; v++) f.box(cu - 1, 0, v, cu + 1, 0, v, "minecraft:polished_andesite");
        // torii
        for (int t = 0; t < 2; t++) {
            int v = 2 + t * 6;
            if (v + 12 > D) break;
            String red = "minecraft:red_concrete";
            f.box(cu - 3, 1, v, cu - 3, 6, v, red); f.box(cu + 3, 1, v, cu + 3, 6, v, red);
            f.box(cu - 4, 5, v, cu + 4, 5, v, red);
            f.box(cu - 5, 7, v, cu + 5, 7, v, "minecraft:black_concrete");
            f.set(cu - 5, 8, v, "minecraft:black_concrete"); f.set(cu + 5, 8, v, "minecraft:black_concrete");
            f.set(cu, 6, v, red);
        }
        for (int v = 10; v < D - 12; v += 4) { Parts.stoneLantern(o, f.x(cu - 3, v), lot.y, f.z(cu - 3, v)); Parts.stoneLantern(o, f.x(cu + 3, v), lot.y, f.z(cu + 3, v)); }
        // hall
        int hw = 4, v0 = D - 11, v1 = D - 3;
        f.box(cu - hw - 1, 1, v0 - 1, cu + hw + 1, 1, v1 + 1, "minecraft:stone_bricks");
        f.box(cu - hw, 2, v0, cu + hw, 2, v1, "minecraft:dark_oak_planks");
        for (int y = 3; y <= 6; y++) for (int u = cu - hw; u <= cu + hw; u++) for (int v = v0; v <= v1; v++) {
            boolean edge = u == cu - hw || u == cu + hw || v == v0 || v == v1;
            if (!edge) continue;
            boolean post = (u == cu - hw || u == cu + hw) && (v == v0 || v == v1) || (v == v0 && (u - cu) % 2 == 0);
            f.set(u, y, v, post ? "minecraft:red_concrete" : v == v0 ? (y < 6 ? "minecraft:spruce_fence" : "minecraft:white_concrete") : "minecraft:white_terracotta");
        }
        f.box(cu - 1, 3, v0, cu + 1, 5, v0, Parts.AIR);
        f.set(cu, 5, v0 - 1, "minecraft:bell[attachment=ceiling,facing=" + f.f(Frame.FRONT) + "]");
        Parts.gable(f, cu - hw, cu + hw, v0, v1, 7, true, Parts.COPPER, "minecraft:dark_oak_planks", 2, false);
        f.npc(cu, 3, (v0 + v1) / 2, "monk"); f.npc(cu + 2, 1, v0 - 4, "resident");
        // sacred tree
        Parts.tree(o, f.x(W - 4, D - 6), lot.y, f.z(W - 4, D - 6), r, "oak");
        Parts.tree(o, f.x(3, D - 6), lot.y, f.z(3, D - 6), r, "cherry");
    }
}
