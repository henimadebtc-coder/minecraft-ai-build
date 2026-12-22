package com.henima.amancity.core;

/** Countryside buildings for villages outside Japan: windmill, red barn, stilt house by the water, village pagoda. */
public final class Rural {
    private Rural() {}
    private static void lawn(Frame f, String s) { for (int u = 0; u < f.W; u++) for (int v = 0; v < f.D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, s); }

    /** tower mill: tapering octagonal tower, thatched cap, four sails on the front, three floors joined by ladders */
    public static void windmill(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); lawn(f, "minecraft:grass_block"); int cu = f.W / 2, cv = f.D / 2 + 2, H = 17;
        for (int y = 0; y <= H; y++) {
            double rad = 5.6 - y * .13;
            for (int du = -6; du <= 6; du++) for (int dv = -6; dv <= 6; dv++) {
                double d = Math.max(Math.max(Math.abs(du), Math.abs(dv)), (Math.abs(du) + Math.abs(dv)) * .74);
                if (d > rad) continue;
                boolean edge = d > rad - 1; boolean fl = y % 6 == 0;
                if (edge) f.set(cu + du, y, cv + dv, y == 0 ? "minecraft:cobblestone" : y < 4 ? "minecraft:cobblestone" : y % 6 == 3 && (du == 0 || dv == 0) ? "minecraft:glass" : "minecraft:white_terracotta");
                else if (fl) f.set(cu + du, y, cv + dv, "minecraft:spruce_planks"); else f.set(cu + du, y, cv + dv, Parts.AIR);
            }
        }
        f.box(cu, 1, cv - 6, cu, 2, cv - 5, Parts.AIR);
        for (int y = 1; y <= 12; y++) { f.set(cu, y, cv + 4, y > 9 ? "minecraft:white_terracotta" : "minecraft:spruce_planks"); f.set(cu, y, cv + 3, "minecraft:ladder[facing=" + f.f(Frame.FRONT) + "]"); }
        for (int k = 0; k < 5; k++) f.box(cu - 5 + k, H + 1 + k, cv - 4 + k / 2, cu + 5 - k, H + 1 + k, cv + 4 - k / 2, k == 0 ? "minecraft:dark_oak_planks" : "minecraft:hay_block[axis=" + (f.dir(Frame.RIGHT).alongX() ? "x" : "z") + "]");
        for (int y : new int[]{4, 10, 16}) f.set(cu + 1, y, cv, "minecraft:lantern[hanging=false]");
        // sails: a cross turned by a random quarter step
        int hy = H - 1, sv = cv - 6; f.box(cu, hy, sv, cu, hy, cv - 4, "minecraft:dark_oak_log[axis=" + (f.dir(Frame.FRONT).alongX() ? "x" : "z") + "]"); boolean diag = r.chance(.5);
        for (int s = 0; s < 4; s++) for (int i = 1; i <= 11; i++) {
            int du = diag ? (s < 2 ? i : -i) : s == 0 ? i : s == 1 ? -i : 0, dy = diag ? (s % 2 == 0 ? i : -i) : s == 2 ? i : s == 3 ? -i : 0;
            if (diag && i > 8) continue;
            f.set(cu + du, hy + dy, sv - 1, "minecraft:dark_oak_fence"); if (i > 2) { int ou = diag ? (s < 2 ? -1 : 1) : dy != 0 ? (dy > 0 ? 1 : -1) : 0, oy = diag ? 0 : du != 0 ? (du > 0 ? -1 : 1) : 0; f.set(cu + du + ou, hy + dy + oy, sv - 1, "minecraft:white_wool"); }
        }
        f.npc(cu + 2, 1, cv, "farmer"); f.npc(cu + 4, 1, 3, "resident");
        o.chest(f.x(cu - 2, cv + 2), lot.y + 1, f.z(cu - 2, cv + 2), f.dir(Frame.FRONT), "home");
        for (int i = 0; i < 4; i++) f.set(2 + i, 1, f.D - 3, "minecraft:hay_block[axis=y]");
    }
    /** red barn with hay loft */
    public static void barn(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); lawn(f, "minecraft:grass_block"); int u0 = 1, u1 = f.W - 2, v0 = 2, v1 = f.D - 2, m = f.W / 2;
        for (int y = 0; y <= 5; y++) for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            boolean e = u == u0 || u == u1 || v == v0 || v == v1, c = (u == u0 || u == u1) && (v == v0 || v == v1);
            f.set(u, y, v, y == 0 ? (e ? "minecraft:cobblestone" : "minecraft:coarse_dirt") : !e ? Parts.AIR : c || y == 5 ? "minecraft:white_concrete" : "minecraft:red_terracotta");
        }
        f.box(m - 1, 1, v0, m + 1, 3, v0, Parts.AIR); f.box(m - 2, 1, v0, m - 2, 4, v0, "minecraft:white_concrete"); f.box(m + 2, 1, v0, m + 2, 4, v0, "minecraft:white_concrete"); f.box(m - 1, 4, v0, m + 1, 4, v0, "minecraft:white_concrete");
        Parts.gable(f, u0, u1, v0, v1, 6, false, Parts.DARK, "minecraft:red_terracotta", 1, false);
        for (int v = v0 + 2; v < v1 - 1; v += 3) for (int s = 0; s < 2; s++) { int u = s == 0 ? u0 + 1 : u1 - 1; f.set(u, 1, v, "minecraft:hay_block[axis=y]"); if (r.chance(.6)) f.set(u, 2, v, "minecraft:hay_block[axis=y]"); f.set(s == 0 ? u + 2 : u - 2, 1, v, "minecraft:spruce_fence"); }
        f.set(m, 5, (v0 + v1) / 2, "minecraft:lantern[hanging=true]"); f.box(u0 + 1, 6, (v0 + v1) / 2, u1 - 1, 6, (v0 + v1) / 2, "minecraft:dark_oak_planks");
        f.npc(m, 1, v0 + 3, "farmer");
    }
    /** fisherman's house on stilts with a deck (Tai O) */
    public static void stilt(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); lawn(f, "minecraft:grass_block"); int u0 = 2, u1 = f.W - 3, v0 = 5, v1 = f.D - 3; String wall = r.pick("minecraft:light_blue_terracotta", "minecraft:white_terracotta", "minecraft:yellow_terracotta", "minecraft:spruce_planks");
        for (int u = 1; u < f.W - 1; u++) for (int v = 4; v < f.D - 1; v++) { f.set(u, 0, v, "minecraft:water"); f.set(u, -1, v, "minecraft:clay"); }
        for (int u = u0; u <= u1; u += 4) for (int v = v0 - 3; v <= v1; v += 4) f.box(u, 0, v, u, 2, v, "minecraft:spruce_log[axis=y]");
        f.box(u0 - 1, 3, v0 - 3, u1 + 1, 3, v1 + 1, "minecraft:spruce_planks");
        for (int y = 4; y <= 7; y++) for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            boolean e = u == u0 || u == u1 || v == v0 || v == v1; if (!e) { f.set(u, y, v, Parts.AIR); continue; }
            f.set(u, y, v, y == 5 && ((v == v0 || v == v1) && (u - u0) % 3 == 1 || (u == u0 || u == u1) && (v - v0) % 3 == 1) ? "minecraft:glass" : wall);
        }
        int m = f.W / 2; f.box(m, 4, v0, m, 5, v0, Parts.AIR);
        for (int u = u0 - 1; u <= u1 + 1; u++) if (Math.abs(u - m) > 0) f.set(u, 4, v0 - 3, "minecraft:spruce_fence");
        for (int i = 0; i < 2; i++) { f.set(m, 2 - i + 0, v0 - 4 - i + 0, "minecraft:spruce_stairs[facing=" + f.f(Frame.BACK) + "]"); f.box(m, 0, v0 - 4 - i, m, 1 - i, v0 - 4 - i, "minecraft:spruce_planks"); }
        f.set(m, 3, v0 - 3, "minecraft:spruce_stairs[facing=" + f.f(Frame.BACK) + "]");
        Parts.gable(f, u0, u1, v0, v1, 8, true, Parts.SPRUCE, wall, 1, false);
        Interior.fit(f, u0 + 1, v0 + 2, u1 - 1, v1 - 1, 3, 3, "home", r.next(), (u, v) -> u > u0 && u < u1 && v > v0 + 1 && v < v1 && Math.abs(u - m) > 0);
        f.set(m + 1, 7, (v0 + v1) / 2, "minecraft:lantern[hanging=true]"); f.npc(m, 4, v0 + 2, "resident"); f.set(u0 - 1, 4, v0 - 2, "minecraft:barrel[facing=up]"); f.set(u1 + 1, 4, v0 - 2, "minecraft:barrel[facing=up]");
    }
    /** a small brick pagoda in a walled yard */
    public static void pagoda(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); lawn(f, "minecraft:stone_bricks"); int cu = f.W / 2, cv = f.D / 2 + 2;
        China.brickPagoda(f, cu, cv, 5, 5);
        for (int u = 0; u < f.W; u++) for (int v = 0; v < f.D; v++) if ((u == 0 || v == 0 || u == f.W - 1 || v == f.D - 1) && !(v == 0 && Math.abs(u - cu) <= 1)) { f.box(u, 1, v, u, 2, v, "minecraft:red_terracotta"); f.set(u, 3, v, "minecraft:stone_brick_slab[type=bottom]"); }
        Parts.stoneLantern(o, f.x(cu - 4, 4), lot.y, f.z(cu - 4, 4)); Parts.stoneLantern(o, f.x(cu + 4, 4), lot.y, f.z(cu + 4, 4));
        Parts.tree(o, f.x(3, f.D - 4), lot.y, f.z(3, f.D - 4), r, "pine"); Parts.tree(o, f.x(f.W - 4, f.D - 4), lot.y, f.z(f.W - 4, f.D - 4), r, "ginkgo");
        f.npc(cu + 3, 1, 5, "monk"); f.npc(cu - 2, 1, 3, "resident");
    }
}
