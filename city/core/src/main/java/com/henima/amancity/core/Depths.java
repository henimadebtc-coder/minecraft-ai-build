package com.henima.amancity.core;

import static com.henima.amancity.core.Plant.*;

/** Below the ground: the neon undercity with towers hanging from its sky, the works, the farms under artificial suns, the
 *  lava and foundations at the bottom, and the great shafts that let daylight through all of it. */
final class Depths {
    private Depths() {}
    static final int HOLE = 118, RIM = 130, T = Mega.T, P = Mega.P;
    private static final String[] TOWN = {"estate:110:220*6", "tong_lau*3", "fabric:hk:8:13*8", "fabric:jp:6:11*4", "sky:110:230*4", "rainbow_estate*2", "capsule_hotel*2", "arcade*2", "market*2", "food_bank", "canteen", "clinic", "cinema", "post_office", "police", "parking", "city_school", "park"};

    /** floor surface and ceiling of the four caverns at one column */
    static void floors(Mega m, Out o, int x, int z) {
        int tx = Mega.fm(x, T), tz = Mega.fm(z, T), ex = Math.min(tx, T - tx), ez = Math.min(tz, T - tz); boolean road = ex < 8 || ez < 8; long h = Rand.hash(m.seed, x, z, 5);
        // undercity: the same street grid as above
        o.set(x, Mega.UNDER, z, "minecraft:polished_deepslate"); if (Heights.onRoad(x, z)) MegaStreet.surface(m, o, x, z, Mega.UNDER, false, Mega.NEON);
        ceil(o, x, z, Mega.CEIL[3], 24, "minecraft:gray_concrete", "minecraft:pearlescent_froglight[axis=y]", 2);
        // works: asphalt, yellow lanes
        o.set(x, Mega.WORKS, z, road ? ex == 0 || ez == 0 ? YEL : GR : tx % 14 == 0 || tz % 14 == 0 ? LG : "minecraft:smooth_stone"); ceil(o, x, z, Mega.CEIL[2], 28, LG, LAMP, 2);
        // farms: grass and lanes; the ceiling carries round suns
        o.set(x, Mega.FARMS, z, road ? ex < 5 && ez < 5 || Math.min(ex, ez) < 4 ? "minecraft:dirt_path" : "minecraft:grass_block" : "minecraft:grass_block"); for (int k = 1; k <= 3; k++) o.set(x, Mega.FARMS - k, z, "minecraft:dirt");
        double sun = Math.hypot(Mega.fm(x, 112) - 56, Mega.fm(z, 112) - 56); o.set(x, Mega.CEIL[1], z, sun < 17 ? sun < 13 ? "minecraft:ochre_froglight[axis=y]" : "minecraft:orange_stained_glass" : (x + z) % 2 == 0 ? "minecraft:light_blue_concrete" : "minecraft:light_blue_terracotta");
        // foundations: dark rock, channels of lava, blackstone columns
        double lava = Math.abs(Math.sin(x / 41.0 + 2.2 * Math.sin(z / 67.0)) + .55 * Math.sin(z / 29.0 + 1.7 * Math.sin(x / 53.0))); boolean plot = tx >= 8 && tx <= 54 && tz >= 8 && tz <= 54 || lot(tx, tz), col = pillar(tx, tz);
        if (lava < .13 && !road && !plot && !col) { o.set(x, Mega.ROOT, z, AIR); o.set(x, Mega.ROOT - 1, z, "minecraft:lava"); o.set(x, Mega.ROOT - 2, z, "minecraft:magma_block"); } else o.set(x, Mega.ROOT, z, road ? ex < 1 || ez < 1 ? "minecraft:shroomlight" : lava < .13 ? "minecraft:orange_stained_glass" : "minecraft:polished_blackstone_bricks" : lava < .19 ? "minecraft:magma_block" : Math.floorMod(h, 5) == 0 ? "minecraft:blackstone" : Math.floorMod(h, 5) == 1 ? "minecraft:smooth_basalt" : "minecraft:deepslate_tiles");
        if (road && lava < .13) o.set(x, Mega.ROOT - 1, z, "minecraft:lava"); ceil(o, x, z, Mega.CEIL[0], 56, "minecraft:polished_blackstone", "minecraft:shroomlight", 2);
        if (col && !Mega.pit(Mega.ti(x), Mega.ti(z))) { int a = Math.min(Mega.fm(tx, 112), 112 - Mega.fm(tx, 112)), b = Math.min(Mega.fm(tz, 112), 112 - Mega.fm(tz, 112)), e = Math.max(a, b); if (e >= 12) for (int y = Mega.ROOT + 1; y < Mega.CEIL[0]; y++) o.set(x, y, z, Math.floorMod(y, 60) < 2 && e == 13 ? "minecraft:shroomlight" : a == b ? "minecraft:polished_basalt[axis=y]" : Math.floorMod(a + b, 5) == 0 ? "minecraft:polished_blackstone_bricks" : "minecraft:polished_deepslate"); }
    }
    /** foundation pillars, hollow, 27 wide, on the 112 grid but not where the trunks and streets are */
    private static boolean pillar(int tx, int tz) { int a = Math.min(Mega.fm(tx, 112), 112 - Mega.fm(tx, 112)), b = Math.min(Mega.fm(tz, 112), 112 - Mega.fm(tz, 112)); return a <= 13 && b <= 13 && tx > 60 && tx < T - 60 && tz > 60 && tz < T - 60; }
    private static boolean lot(int tx, int tz) { for (int[] q : ROOTLOTS) if (tx >= q[0] - 2 && tx <= q[0] + q[2] + 2 && tz >= q[1] - 2 && tz <= q[1] + q[3] + 2) return true; return false; }
    private static void ceil(Out o, int x, int z, int y, int step, String s, String lamp, int w) { int a = Mega.fm(x, step), b = Mega.fm(z, step); o.set(x, y, z, a < w && b < w ? lamp : a == 0 || b == 0 ? "minecraft:iron_block" : s); if (a == 0 || b == 0) o.set(x, y - 1, z, "minecraft:light_gray_concrete"); }

    static final int[][] ROOTLOTS = {{140, 20, 44, 44}, {240, 20, 44, 44}, {20, 140, 44, 44}, {20, 240, 44, 44}, {140, 140, 56, 56}, {240, 240, 60, 60}};
    static void draw(Mega m, Out o) {
        // ---- undercity
        java.util.Map<Long, Mega.Plot> none = null;
        for (int k = Mega.fd(o.minX - 24, P); k <= Mega.fd(o.maxX + 24, P); k++) for (int l = Mega.fd(o.minZ - 24, P); l <= Mega.fd(o.maxZ + 24, P); l++) {
            int a = Mega.fm(k, 6), b = Mega.fm(l, 6), ti = Mega.fd(k, 6), tj = Mega.fd(l, 6); if (a == 0 && b == 0 || Mega.pit(ti, tj) && a >= 1 && a <= 4 && b >= 1 && b <= 4) continue;
            Lot q = new Lot(k * P + Mega.hw(k), l * P + Mega.hw(l), (k + 1) * P - Mega.hw(k + 1) - 1, (l + 1) * P - Mega.hw(l + 1) - 1, Mega.UNDER, Dir.S); if (!o.touches(q.x0 - 20, q.z0 - 6, q.x1 + 6, q.z1 + 6)) continue; long s = m.h(400, k, l);
            Ground.place(o, q, Ground.pick(TOWN, s), s, b == 0 ? 130 : 270, Mega.NEON);
            if (b == 0) Trunk.hanging(m, o, q.x0, q.z0, s, a == 1 ? ti * T + 8 + 41 : (k - 1) * P + Mega.hw(k - 1) + 41, 0);
            else if (Math.floorMod(s >> 9, 3) == 0) neon(o, q, s);
        }
        MegaStreet.along(m, o, Mega.UNDER, 2, (x, z) -> Heights.onRoad(x, z) && !holeNear(x, z));
        // ---- works, farms and foundations are planned per tile
        for (int ti = Mega.ti(o.minX - 8); ti <= Mega.ti(o.maxX + 8); ti++) for (int tj = Mega.ti(o.minZ - 8); tj <= Mega.ti(o.maxZ + 8); tj++) {
            int x = ti * T, z = tj * T; long s = m.h(500, ti, tj); boolean pit = Mega.pit(ti, tj); works(o, x, z, s, pit, Mega.axis(ti, tj) ? 0 : Mega.fm(ti + 2 * tj, 4)); farms(o, x, z, s, pit, Mega.axis(ti, tj) ? 0 : Mega.fm(ti * 3 + tj, 4)); roots(m, o, x, z, s, pit);
        }
    }
    private static boolean holeNear(int x, int z) { int ti = Mega.ti(x), tj = Mega.ti(z); return Mega.pit(ti, tj) && Math.hypot(x - ti * T - 168, z - tj * T - 168) < RIM + 4; }
    /** a sheet of neon letters hung over the street from the facades */
    private static void neon(Out o, Lot q, long s) { String[] C = {"magenta", "cyan", "lime", "orange", "red", "light_blue", "yellow"}; for (int i = 0; i < 3; i++) { long t = Rand.hash(s, i); int x = q.x0 + 4 + (int) Math.floorMod(t, 34L), y = Mega.UNDER + 8 + (int) Math.floorMod(t >> 6, 20L), n = 7 + (int) Math.floorMod(t >> 12, 8L); String c = "minecraft:" + C[(int) Math.floorMod(t >> 20, 7L)]; for (int k = 0; k < n; k++) for (int w = 0; w < 3; w++) o.set(x, y + k, q.z1 + 1 + w, w == 1 && k % 2 == 1 ? LAMP : k == 0 || k == n - 1 || w != 1 ? c + "_concrete" : c + "_stained_glass"); } }

    private static void put(Out o, int x, int z, int y, int u, int v, String name, Dir d, long s) { int[] q = Registry.SIZE.get(name); int w = d.alongX() ? q[1] : q[0], l = d.alongX() ? q[0] : q[1]; put(o, new Lot(x + u, z + v, x + u + w - 1, z + v + l - 1, y, d), name, s); }
    private static void put(Out o, Lot l, String name, long s) { if (o.touches(l.x0 - 8, l.z0 - 8, l.x1 + 8, l.z1 + 24)) Registry.draw(name, o, l, new Rand(Rand.hash(s, l.x0, l.z0))); }
    private static void works(Out o, int x, int z, long s, boolean pit, int kind) {
        int y = Mega.WORKS; Dir S = Dir.S, N = Dir.N;
        if (pit) { for (int i = 0; i < 5; i++) { put(o, x, z, y, 62 + i * 52, 9, i % 2 == 0 ? "data_center" : "laboratory", S, s); put(o, x, z, y, 62 + i * 52, 284, i % 2 == 0 ? "parking" : "canteen", N, s); } return; }
        switch (kind) {
            case 0: put(o, x, z, y, 62, 12, "reactor_hall", S, s); put(o, x, z, y, 194, 24, "containment", S, s); put(o, x, z, y, 266, 24, "cooling_tower", S, s); put(o, x, z, y, 12, 112, "turbine_hall", S, s); put(o, x, z, y, 142, 112, "switchyard", S, s); put(o, x, z, y, 266, 100, "cooling_tower", S, s); put(o, x, z, y, 240, 176, "cooling_tower", S, s); put(o, x, z, y, 12, 190, "geothermal", S, s); put(o, x, z, y, 66, 190, "data_center", S, s); put(o, x, z, y, 120, 190, "laboratory", S, s); put(o, x, z, y, 12, 256, "depot", N, s); put(o, x, z, y, 124, 256, "depot", N, s); put(o, x, z, y, 236, 262, "waterworks", N, s); break;
            case 1: put(o, x, z, y, 112, 12, "collider", S, s); put(o, x, z, y, 12, 70, "fusion_hall", S, s); put(o, x, z, y, 12, 150, "laboratory", S, s); put(o, x, z, y, 12, 206, "refinery", N, s); put(o, x, z, y, 154, 206, "ore_works", N, s); put(o, x, z, y, 290, 200, "data_center", S, s); break;
            case 2: put(o, x, z, y, 62, 12, "refinery", S, s); put(o, x, z, y, 196, 12, "ore_works", S, s); put(o, x, z, y, 12, 110, "incinerator", S, s); put(o, x, z, y, 124, 110, "waterworks", S, s); put(o, x, z, y, 230, 108, "depot", S, s); put(o, x, z, y, 12, 190, "reactor_hall", N, s); put(o, x, z, y, 144, 190, "containment", S, s); put(o, x, z, y, 220, 186, "switchyard", S, s); put(o, x, z, y, 12, 292, "canteen", N, s); put(o, x, z, y, 140, 264, "turbine_hall", N, s); put(o, x, z, y, 268, 262, "cooling_tower", N, s); break;
            default: for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) { if (i == 0 && j == 0) continue; String n = new String[]{"depot2", "data_center", "parking", "post_office", "laboratory", "canteen", "depot2", "geothermal", "clinic", "capsule_hotel"}[(int) Math.floorMod(Rand.hash(s, i, j), 10L)]; Lot l = new Lot(x + 12 + i * 64, z + 12 + j * 64, x + 12 + i * 64 + 45, z + 12 + j * 64 + 45, y, S); if (o.touches(l.x0 - 4, l.z0 - 4, l.x1 + 4, l.z1 + 4)) Ground.place(o, l, n, Rand.hash(s, i, j, 1), 300, Mega.CORE); }
        }
        for (int k = 0; k < 4; k++) { int u = 70 + k * 66; Frame f = new Frame(o, new Lot(x + u, z + 2, x + u + 13, z + 6, y, S)); truck(f, 1, 1, 11, k % 2 == 0 ? WHITE : ORANGE); }
    }
    private static void farms(Out o, int x, int z, long s, boolean pit, int kind) {
        int y = Mega.FARMS; Dir S = Dir.S; if (pit) { for (int i = 0; i < 5; i++) { put(o, x, z, y, 62 + i * 52, 9, i % 2 == 0 ? "greenhouse" : "allotments", S, s); put(o, x, z, y, 62 + i * 52, 284, "greenhouse", Dir.N, s); } return; }
        if (kind == 3) { cistern(o, x, z, s); return; }
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            if (i == 0 && j == 0) continue; Lot l = new Lot(x + 11 + i * 64, z + 11 + j * 64, x + 11 + i * 64 + 57, z + 11 + j * 64 + 57, y, S); if (!o.touches(l.x0 - 6, l.z0 - 6, l.x1 + 6, l.z1 + 6)) continue; long t = Rand.hash(s, i, j); int q = (int) Math.floorMod(t, 100L);
            if (kind == 1 && q < 40 || q < 8) { Lot g = new Lot(l.x0 + 6, l.z0 + 6, l.x0 + 49, l.z0 + 49, y, S); Registry.draw(q % 3 == 0 ? "farm_tower" : "greenhouse", o, g, new Rand(t)); }
            else if (q < 18) { Rand r = new Rand(t); Rural.windmill(o, new Lot(l.x0, l.z0, l.x0 + 20, l.z0 + 24, y, S), r); Rural.barn(o, new Lot(l.x0 + 28, l.z0, l.x0 + 43, l.z0 + 14, y, S), r); for (int k = 0; k < 3; k++) Houses.gassho(o, new Lot(l.x0 + k * 19, l.z0 + 36, l.x0 + k * 19 + 17, l.z0 + 51, y, S), new Rand(t + k)); }
            else if (kind == 2 && q < 60) terrace(o, l, t); else crops(o, l, (int) Math.floorMod(t >> 8, 6L), t);
        }
    }
    /** a field with grow lamps in its water channels, a fence, a scarecrow and a farmer */
    private static void crops(Out o, Lot l, int kind, long s) {
        Frame f = new Frame(o, l); Food.field(f, 1, 1, f.W - 2, f.D - 2, 0, kind); for (int v = 4; v < f.D - 2; v += 7) for (int u = 3; u < f.W - 1; u += 6) f.set(u, 0, v, LAMP);
        for (int u = 0; u < f.W; u++) for (int v = 0; v < f.D; v++) if (u == 0 || v == 0 || u == f.W - 1 || v == f.D - 1) f.set(u, 0, v, "minecraft:dirt_path"); int m = f.W / 2; f.box(m, 0, 1, m + 1, 0, f.D - 2, "minecraft:dirt_path"); f.box(m, 1, 1, m + 1, 1, f.D - 2, AIR);
        f.set(m + 4, 1, 10, "minecraft:oak_fence"); f.set(m + 4, 2, 10, "minecraft:hay_block[axis=y]"); f.set(m + 4, 3, 10, "minecraft:carved_pumpkin[facing=" + f.f(Frame.FRONT) + "]"); f.set(m, 0, 20, LAMP); f.set(m, 0, 40, LAMP); f.npc(m, 1, 12, "farmer"); if (Math.floorMod(s, 2) == 0) f.npc(m, 1, 40, "farmer");
    }
    /** a round hill of rice terraces */
    private static void terrace(Out o, Lot l, long s) { int cx = l.cx(), cz = l.cz(); for (int x = Math.max(l.x0, o.minX); x <= Math.min(l.x1, o.maxX); x++) for (int z = Math.max(l.z0, o.minZ); z <= Math.min(l.z1, o.maxZ); z++) { double an = Math.atan2(z - cz, x - cx), d = Math.hypot(x - cx, z - cz) + 2.5 * Math.sin(an * 3 + s % 6); int h = (int) Math.max(0, (28 - d) / 3.2), lip = (int) Math.max(0, (28 - d - 1) / 3.2); if (d > 28.8) continue; o.box(x, l.y, z, x, l.y + h * 2, z, "minecraft:dirt"); if (lip < h) o.set(x, l.y + h * 2, z, "minecraft:grass_block"); else if (h == 8) { o.set(x, l.y + h * 2, z, "minecraft:grass_block"); if (x == cx && z == cz) Parts.tree(o, x, l.y + h * 2, z, new Rand(s), "maple"); } else o.set(x, l.y + h * 2, z, Math.floorMod(x * 3 + z, 23) == 0 ? LAMP : "minecraft:water"); } o.npc(cx + 24, l.y + 5, cz, "farmer"); }
    /** the water temple: a flooded hall on giant columns, like the storm drains under Tokyo */
    private static void cistern(Out o, int x, int z, long s) {
        int y = Mega.FARMS, u0 = 60, u1 = T - 14, H = 58; for (int a = Math.max(o.minX, x + u0); a <= Math.min(o.maxX, x + u1); a++) for (int b = Math.max(o.minZ, z + u0); b <= Math.min(o.maxZ, z + u1); b++) {
            int u = a - x - u0, v = b - z - u0, w = u1 - u0; boolean e = u == 0 || v == 0 || u == w || v == w, walk = u % 52 < 4 || v % 52 < 4; int p = u % 26, q = v % 26; boolean col = p >= 11 && p <= 15 && q >= 8 && q <= 18;
            if (e) { boolean door = (Math.abs(u - w / 2) < 5 || Math.abs(v - w / 2) < 5); for (int k = 1; k <= H; k++) o.set(a, y + k, b, door && k < 9 ? AIR : k % 12 == 0 ? LAMP : LG); o.set(a, y, b, LG); continue; }
            o.box(a, y - 5, b, a, y - 5, b, (u + v) % 9 == 0 ? LAMP : LG); if (col) o.box(a, y - 4, b, a, y + H, b, "minecraft:light_gray_concrete"); else if (walk) { o.box(a, y - 4, b, a, y - 1, b, LG); o.set(a, y, b, "minecraft:smooth_stone"); } else { o.box(a, y - 4, b, a, y - 1, b, "minecraft:water"); o.set(a, y, b, AIR); }
            o.set(a, y + H, b, p == 0 && q == 0 ? LAMP : LG); if (col && q == 13 && (p == 11 || p == 15)) for (int k = 6; k < H; k += 12) o.set(a, y + k, b, LAMP);
        }
        o.npc(x + u0 + 2, y + 1, z + u0 + 2, "engineer"); o.npc(x + u0 + 54, y + 1, z + u0 + 54, "worker"); Frame f = new Frame(o, new Lot(x + 10, z + 150, x + 56, z + 196, y, Dir.S)); Services.clinic(o, new Lot(x + 10, z + 240, x + 53, z + 283, y, Dir.S), new Rand(s));
    }
    private static void roots(Mega m, Out o, int x, int z, long s, boolean pit) {
        if (pit) return; int y = Mega.ROOT; for (int i = 0; i < ROOTLOTS.length; i++) { int[] q = ROOTLOTS[i]; Lot l = new Lot(x + q[0], z + q[1], x + q[0] + q[2] - 1, z + q[1] + q[3] - 1, y, Dir.S); if (!o.touches(l.x0 - 6, l.z0 - 6, l.x1 + 6, l.z1 + 6)) continue; long t = Rand.hash(s, i, 9);
            if (i == 4) shelter(o, l, t); else if (i == 5) { if (Math.floorMod(t, 3) == 0) ruin(o, l, t); else Registry.draw("containment", o, l, new Rand(t)); } else Ground.place(o, l, Ground.pick(new String[]{"geothermal*5", "depot2*2", "capsule_hotel", "canteen", "laboratory", "data_center"}, t), t, 200, Mega.CORE); }
    }
    /** doomsday shelter: a round blast door in a concrete block, bunks, greenhouse, stores, workshop */
    static void shelter(Out o, Lot l, long s) {
        Frame f = new Frame(o, l); int W = f.W, D = f.D, H = 26; for (int u = 0; u < W; u++) for (int v = 4; v < D; v++) { if (!f.touches(u, v, u, v)) continue; int e = Math.min(Math.min(u, W - 1 - u), Math.min(v - 4, D - 1 - v)); for (int k = 0; k <= H; k++) { boolean sl = k % 6 == 0; f.set(u, k, v, e < 3 ? (u + k) % 11 == 0 ? "minecraft:iron_block" : "minecraft:gray_concrete" : sl ? (u % 6 == 3 && v % 6 == 3) ? LAMP : k == H ? "minecraft:gray_concrete" : "minecraft:smooth_stone" : AIR); } }
        f.box(3, H - 2, 7, W - 4, H, D - 4, "minecraft:gray_concrete"); int c = W / 2; for (int a = -5; a <= 5; a++) for (int k = 0; k <= 10; k++) { double d = Math.hypot(a, k - 5); for (int v = 4; v < 7; v++) if (d < 4.3 && k > 0) f.set(c + a, k, v, AIR); else if (d < 5.6) f.set(c + a, Math.max(0, k), v, "minecraft:yellow_concrete"); double e = Math.hypot(a, k - 5); if (e < 4.6 && k > 0) f.set(c + 10 + a, k, 3, e > 3.6 ? "minecraft:iron_block" : e < 1.2 ? "minecraft:yellow_concrete" : (a + k) % 3 == 0 ? "minecraft:light_gray_concrete" : "minecraft:iron_block"); }
        int[] ys = {0, 6, 12, 18}; String[] use = {"lobby", "bunks", "garden", "servers"}; final int cv = D - 15; for (int i = 0; i < 4; i++) { final int y = ys[i]; Interior.Room r = (u, v) -> u > 4 && u < W - 5 && v > 9 && v < D - 5 && !(u >= c - 5 && u <= c + 5 && v >= cv - 3) && Math.abs(u - c) > 1; Services.room(f, 4, 9, W - 5, D - 5, y, 5, use[i], Rand.hash(s, i), r); } Interior.core(f, c - 3, cv, ys, 6, "minecraft:gray_concrete", false, 1);
        f.sign(c - 7, 3, 3, Frame.FRONT, "末日避难所", "欢迎入住", "食物 空气 水", "全部自给"); f.o.chest(f.x(5, 10), f.y0 + 1, f.z(5, 10), f.dir(Frame.RIGHT), "food"); f.npc(c + 4, 1, 12, "volunteer"); f.npc(c - 4, 1, 14, "engineer"); f.npc(8, 7, 12, "resident"); f.npc(8, 13, 12, "farmer");
    }
    /** a broken temple older than the city */
    private static void ruin(Out o, Lot l, long s) { Frame f = new Frame(o, l); int W = f.W, D = f.D; for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) { if (!f.touches(u, v, u, v)) continue; int e = Math.min(Math.min(u, W - 1 - u), Math.min(v, D - 1 - v)), st = Math.min(5, e / 3); for (int k = 0; k <= st; k++) f.set(u, k, v, Math.floorMod(Rand.hash(s, u, v, k), 6) == 0 ? "minecraft:mossy_stone_bricks" : Math.floorMod(Rand.hash(s, u, v, k), 6) == 1 ? "minecraft:cracked_stone_bricks" : "minecraft:stone_bricks"); if (e >= 16 && e < 19 && (u % 8 < 3) && (v % 8 < 3)) { int h = 6 + (int) Math.floorMod(Rand.hash(s, u / 8, v / 8), 16L); for (int k = 6; k <= h; k++) f.set(u, k, v, "minecraft:chiseled_stone_bricks"); } } int c = W / 2; f.box(c - 2, 6, D / 2 - 2, c + 2, 6, D / 2 + 2, "minecraft:gilded_blackstone"); f.box(c - 1, 7, D / 2 - 1, c + 1, 9, D / 2 + 1, "minecraft:crying_obsidian"); f.set(c, 10, D / 2, "minecraft:soul_lantern[hanging=false]"); }

    // ------------------------------------------------------------------ the great shaft
    static void pit(Mega m, Out o, int ti, int tj) {
        int cx = ti * T + 168, cz = tj * T + 168; if (!o.touches(cx - RIM - 14, cz - RIM - 14, cx + RIM + 14, cz + RIM + 14)) return; int[] lo = {Mega.CEIL[0], Mega.CEIL[1], Mega.CEIL[2], Mega.CEIL[3]}, hi = {Mega.FARMS, Mega.WORKS, Mega.UNDER, Mega.G};
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            double d = Math.hypot(x - cx, z - cz), an = Math.atan2(z - cz, x - cx); int arc = (int) Math.floor((an + Math.PI) * 124); boolean br = Math.abs(z - cz) <= 1, rail = Math.abs(z - cz) == 2;
            if (d < HOLE) {
                double fall = 9; for (double q : new double[]{1.0, 2.6, -1.9}) fall = Math.min(fall, Math.abs(Math.atan2(Math.sin(an - q), Math.cos(an - q))) * 115); if (d > 112 && fall < 4.5) o.box(x, Mega.ROOT + 1, z, x, Mega.G - 1, z, "minecraft:water[level=8]");
                for (int i = 0; i < 4; i++) for (int y = hi[i] - 24; y > lo[i] + 6; y -= 48) { if (br) { o.set(x, y, z, z == cz && Math.floorMod(x, 9) == 0 ? LAMP : GRATE); } else if (rail) { o.set(x, y, z, LG); o.set(x, y + 1, z, "minecraft:iron_bars[east=true,west=true]"); } }
                // lake and the island of the great tree
                if (d < 24) { int h = (int) Math.round(5 * Math.sqrt(Math.max(0, 1 - d * d / 576))); o.box(x, Mega.ROOT - 7, z, x, Mega.ROOT + h - 1, z, "minecraft:dirt"); o.set(x, Mega.ROOT + h, z, "minecraft:grass_block"); if (Math.floorMod(Rand.hash(m.seed, x, z), 6) == 0 && d > 8) o.set(x, Mega.ROOT + h + 1, z, Math.floorMod(x + z, 3) == 0 ? "minecraft:flowering_azalea" : "minecraft:grass"); }
                else { o.set(x, Mega.ROOT - 7, z, Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0 ? LAMP : "minecraft:sand"); o.box(x, Mega.ROOT - 6, z, x, Mega.ROOT, z, "minecraft:water"); if (br || rail) { o.set(x, Mega.ROOT + (br ? 0 : 1), z, br ? "minecraft:dark_oak_planks" : "minecraft:dark_oak_fence[east=true,west=true]"); if (rail) o.set(x, Mega.ROOT, z, "minecraft:dark_oak_planks"); } }
                continue;
            }
            if (d > RIM + 12) continue;
            for (int i = 0; i < 4; i++) {                                       // terraces cut into the slabs between the levels
                if (d <= RIM) for (int y = hi[i]; y > lo[i] + 1; y--) { int k = (hi[i] - y) % 8; boolean w = d > RIM - 1; o.set(x, y, z, k == 0 ? d < HOLE + 1 ? WHITE : "minecraft:polished_diorite" : k == 1 && !w ? Math.floorMod(arc, 9) == 0 && d > RIM - 4 ? LAMP : "minecraft:smooth_quartz" : w ? Math.floorMod(arc, 12) < 2 ? WHITE : k > 5 ? new String[]{"minecraft:orange_stained_glass", "minecraft:light_blue_stained_glass", "minecraft:white_stained_glass"}[Math.floorMod(arc / 12 + y / 8, 3)] : k == 2 ? LAMP : LG : k == 7 && d < HOLE + 1 && !(br && (hi[i] - y + 1) % 48 == 24) ? "minecraft:iron_bars[north=true,south=true,east=true,west=true]" : AIR); if (k == 7 && d > RIM - 3.2 && d < RIM - 2 && Math.floorMod(arc, 12) == 5) o.set(x, y, z, "minecraft:potted_azalea_bush"); }
                int f = hi[i]; o.set(x, f, z, d < HOLE + 1 ? WHITE : (int) d % 4 == 0 ? "minecraft:smooth_quartz" : "minecraft:polished_diorite"); if (d < HOLE + 1) o.set(x, f + 1, z, "minecraft:iron_bars[north=true,south=true,east=true,west=true]"); if (d > RIM + 7 && d < RIM + 8 && Math.floorMod(arc, 16) == 0) o.set(x, f + 1, z, LAMP);
            }
            o.set(x, Mega.ROOT, z, d < HOLE + 2 && !br ? "minecraft:sand" : "minecraft:polished_diorite");
            // twelve columns carry the edges of the slabs
            if (d >= RIM - 5 && d <= RIM + 1 && Math.floorMod(arc, 65) < 7) for (int i = 0; i < 4; i++) for (int y = Mega.FLOOR[i] + 1; y <= Mega.CEIL[i]; y++) o.set(x, y, z, Math.floorMod(y, 24) == 0 ? LAMP : WHITE);
        }
        Rand r = new Rand(m.h(600, ti, tj)); int R = Mega.ROOT + 4; for (int k = 0; k < 96; k++) cylW(o, cx, cz, 5.5 - k * .03 + (k < 8 ? (8 - k) * .7 : 0), R + k, "minecraft:jungle_wood[axis=y]");      // the tree of life
        for (int i = 0; i < 9; i++) { double a = i * Math.PI * 2 / 9, q = i % 2 == 0 ? 22 : 15; int by = R + 70 + (i * 7) % 26; for (int k = 0; k < q; k++) ballW(o, cx + Math.cos(a) * k, by + k / 2, cz + Math.sin(a) * k, 1.8, "minecraft:jungle_wood[axis=y]"); ballW(o, cx + Math.cos(a) * q, by + q / 2 + 4, cz + Math.sin(a) * q, 11, Parts.leaves(i % 3 == 0 ? "flowering_azalea" : "azalea")); } ballW(o, cx, R + 104, cz, 17, Parts.leaves("azalea")); r.next();
        // glass lift on the east side, stopping at every terrace
        java.util.TreeSet<Integer> ys = new java.util.TreeSet<>(); for (int i = 0; i < 4; i++) { ys.add(Mega.FLOOR[i] - Mega.ROOT); for (int y = hi[i]; y > lo[i] + 7; y -= 8) ys.add(y - Mega.ROOT); } int[] st = ys.stream().mapToInt(q -> q).toArray(); Frame f = new Frame(o, new Lot(cx + 120, cz + 8, cx + 128, cz + 16, Mega.ROOT, Dir.N)); int H = st[st.length - 1] + 4;
        f.box(3, 1, 3, 3, H, 6, "minecraft:glass"); f.box(6, 1, 3, 6, H, 6, "minecraft:glass"); f.box(3, 1, 6, 6, H, 6, "minecraft:glass"); f.box(4, 1, 3, 5, H, 3, "minecraft:glass"); Interior.lift(f, 4, 4, st, WHITE); for (int y : st) { f.box(3, y, 0, 6, y, 2, "minecraft:polished_diorite"); f.box(3, y + 1, 1, 6, y + 3, 2, AIR); f.set(3, y + 2, 2, "minecraft:glass"); f.set(3, y + 2, 2, WHITE); }
        for (int y : st) { f.set(3, y + 2, 2, AIR); f.set(3, y + 2, 2, "amancity:lift_call[facing=" + f.f(Frame.FRONT) + ",ground=" + (y == Mega.G - Mega.ROOT) + "]|minecraft:air"); f.sign(6, y + 3, 2, Frame.FRONT, "天坑观光梯", Mega.stratum(y + Mega.ROOT), "Y " + (y + Mega.ROOT)); }
        for (int i = 0; i < 4; i++) { o.npc(cx - 124, hi[i] + 1, cz + 6, i == 3 ? "conductor" : "resident"); o.npc(cx + 4, hi[i] - 23, cz, "resident"); } o.npc(cx + 10, Mega.ROOT + 5, cz + 3, "monk");
    }
    private static void cylW(Out o, int cx, int cz, double r, int y, String s) { int R = (int) Math.ceil(r); if (!o.touches(cx - R, cz - R, cx + R, cz + R)) return; for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) if (Math.hypot(a, b) <= r) o.set(cx + a, y, cz + b, s); }
    private static void ballW(Out o, double cx, double cy, double cz, double r, String s) { int R = (int) Math.ceil(r), X = (int) Math.round(cx), Y = (int) Math.round(cy), Z = (int) Math.round(cz); if (!o.touches(X - R, Z - R, X + R, Z + R)) return; for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) { if (!o.in(X + a, Z + b)) continue; for (int c = -R; c <= R; c++) if (a * a + b * b + c * c <= r * r) o.set(X + a, Y + c, Z + b, s); } }
}
