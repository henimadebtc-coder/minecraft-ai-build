package com.henima.amancity.core;

/** The underground of the metropolis: a line under every sixth street in both directions, a station at every crossing of two
 *  lines that has a pavement for the stairs. The same trains, platforms and stairs as in ordinary cities (see Metro). */
final class Tube {
    private Tube() {}
    static final int HALF = 28, P = Metropolis.P;
    static int wx(boolean v, int a, int b) { return v ? a : b; } static int wz(boolean v, int a, int b) { return v ? b : a; }
    /** floor of the track bed below the street; lines along z pass under those along x */
    static int depth(boolean v) { return v ? 30 : 22; }
    static boolean station(Metropolis m, int[] t, int q) { if (Math.floorMod(q, 6) != 0) return false; int B = q * P; if (B - t[2] < HALF + 4 || t[3] - B < HALF + 4) return false; for (int s = -1; s <= 1; s += 2) for (int d = -1; d <= 1; d += 2) if (open(m, t[0] == 0, t[1] * P, q, s, d)) return true; return false; }
    /** is there an ordinary pavement for the entrance on side s, direction d? */
    static boolean open(Metropolis m, boolean v, int L, int q, int s, int d) { for (int i = 9; i <= HALF; i += 4) { int al = q * P + d * i; if (!m.street(wx(v, L + (s < 0 ? -7 : 6), al), wz(v, L + (s < 0 ? -7 : 6), al)) || m.river(wx(v, L, al), wz(v, L, al)) < 10) return false; } return true; }
    static void draw(Metropolis m, Out o, int[] t) {
        boolean v = t[0] == 0; int k = t[1], L = k * P, D = m.G - depth(v);
        int a0 = Math.max(v ? o.minX : o.minZ, L - 9), a1 = Math.min(v ? o.maxX : o.maxZ, L + 8);
        int b0 = Math.max(v ? o.minZ : o.minX, t[2] - 1), b1 = Math.min(v ? o.maxZ : o.maxX, t[3] + 1);
        if (a0 > a1 || b0 > b1) return;
        String wall = "minecraft:light_gray_concrete", tile = "minecraft:smooth_quartz", ax = v ? "north_south" : "east_west";
        String[] band = {"red", "blue", "orange", "green", "yellow", "purple"}; String col = "minecraft:" + band[Math.floorMod(k / 6 * 2 + (v ? 0 : 1), 6)] + "_concrete";
        int sq = Integer.MIN_VALUE; boolean sv = false;
        for (int b = b0; b <= b1; b++) {
            int st = Integer.MIN_VALUE;
            { int q = Math.floorDiv(b + 3 * P, 6 * P) * 6; if (Math.abs(b - q * P) <= HALF) { if (q != sq) { sq = q; sv = station(m, t, q); } if (sv) st = q * P; } }
            boolean s = st != Integer.MIN_VALUE, end = b < t[2] || b > t[3]; int hw = s ? 8 : 4, top = s ? 7 : 5, db = b - (s ? st : 0);
            for (int a = a0; a <= a1; a++) {
                int p = a - L, e = p < 0 ? -p - 1 : p;                          // symmetric: 0,1,2.. from the axis
                int x = wx(v, a, b), z = wz(v, a, b);
                if (e > hw) continue;
                boolean cap = s && Math.abs(db) == HALF && e >= 4;
                if (e == hw || end || cap) { o.box(x, D, z, x, D + top, z, s ? tile : wall); if (s && !end) o.set(x, D + 4, z, col); continue; }
                o.set(x, D, z, wall); o.set(x, D + top, z, wall); o.air(x, D + 1, z, x, D + top - 1, z);
                if (Math.floorMod(b, 10) == 0 && e == 3 || s && Math.floorMod(b, 5) == 0 && e == 5) o.set(x, D + top, z, "minecraft:sea_lantern");
                if (e == 1) {                                                   // track, two blocks apart either side of the axis
                    boolean stop = s && Math.abs(db) <= 1, near = s && Math.abs(db) <= 4 && !stop;
                    if (stop) o.set(x, D + 1, z, "minecraft:powered_rail[powered=false,shape=" + ax + "]");
                    else if (!near && Math.floorMod(b, 6) < 1) { o.set(x, D, z, "minecraft:redstone_block"); o.set(x, D + 1, z, "minecraft:powered_rail[powered=true,shape=" + ax + "]"); }
                    else o.set(x, D + 1, z, "minecraft:rail[shape=" + ax + "]");
                    if (b == t[2] || b == t[3]) o.box(x, D + 1, z, x, D + 2, z, "minecraft:red_concrete");
                } else if (e == 0 && s) o.set(x, D + 1, z, Math.floorMod(b, 6) == 0 ? "minecraft:light_gray_concrete" : Parts.AIR);
                if (s && e >= 2) {                                              // platform
                    o.set(x, D + 1, z, e == 2 ? "minecraft:yellow_concrete" : "minecraft:polished_diorite");
                    if (e == 2 && db == 0) o.set(x, D + 2, z, "minecraft:stone_button[face=floor,facing=" + (v ? "north" : "east") + "]");
                    if (e == 4 && Math.floorMod(db, 9) == 4 && Math.abs(db) < 9) o.box(x, D + 2, z, x, D + top - 1, z, tile);
                    if (e == 5 && Math.abs(db) >= 2 && Math.abs(db) <= 4) o.set(x, D + 2, z, "minecraft:spruce_slab[type=bottom]");
                } else if (!s && e == 3) o.set(x, D + 1, z, "minecraft:smooth_stone_slab[type=bottom]");
            }
        }
        // entrances, vending machines, carts and staff
        for (int q = Math.floorDiv(b0 - 40, 6 * P) * 6; q * P <= b1 + 40; q += 6) {
            if (Math.abs(q * P - (b0 + b1) / 2) > 60 || !station(m, t, q)) continue;
            int B = q * P, hx = 8;
            for (int s = -1; s <= 1; s += 2) for (int d = -1; d <= 1; d += 2) if (open(m, v, L, q, s, d)) entrance(m, o, v, L, B, hx, s, d, D, tile, col);
            o.sign(wx(v, L - 8, B + 6), D + 5, wz(v, L - 8, B + 6), v ? Dir.E : Dir.S, name(m, wx(v, L, B), wz(v, L, B)), (v ? "南北线" : "东西线") + " " + Math.floorMod(k / 6, 20)); o.sign(wx(v, L + 7, B + 6), D + 5, wz(v, L + 7, B + 6), v ? Dir.W : Dir.N, name(m, wx(v, L, B), wz(v, L, B)), "右键站务员", "直达全城");
            for (int s = -1; s <= 1; s += 2) {
                int a = s < 0 ? L - 8 : L + 7; Dir back = v ? (s < 0 ? Dir.W : Dir.E) : (s < 0 ? Dir.N : Dir.S);
                for (int i = 0; i < 2; i++) Props.vending(o, wx(v, a, B + i), D + 2, wz(v, a, B + i), back, i + q);
                o.chest(wx(v, a, B + 3), D + 2, wz(v, a, B + 3), back.opp(), "metro");
            }
            o.npc(wx(v, L + 5, B + 2), D + 2, wz(v, L + 5, B + 2), "conductor");
            o.npc(wx(v, L + 5, B - 1), D + 2, wz(v, L + 5, B - 1), "police"); o.npc(wx(v, L - 6, B + 6), D + 2, wz(v, L - 6, B + 6), "office"); o.npc(wx(v, L + 6, B + 7), D + 2, wz(v, L + 6, B + 7), "resident");
        }
    }
    /** stairs in the outer two rows of the pavement; street level at the crossing end, going down away from it */
    private static void entrance(Metropolis m, Out o, boolean v, int L, int B, int hx, int s, int t, int D, String tile, String col) {
        int G = m.G, n = G - (D + 1), foot0 = hx + 2, y = G, b = foot0, a1 = s < 0 ? -8 : 6;      // n steps down, in the two outer pavement rows
        int first = Math.min(n, HALF - 3 - foot0);
        Dir down = v ? (t > 0 ? Dir.S : Dir.N) : (t > 0 ? Dir.E : Dir.W);
        for (int i = 0; i < first; i++, b++, y--) for (int d = 0; d < 2; d++) cell(m, o, v, L + a1 + d, B + t * b, y, d, D, tile, "minecraft:polished_andesite_stairs[facing=" + down.opp().id + "]", i);
        if (first < n) {                             // deep line: a landing, then the second flight runs back beside the first
            int a2 = s < 0 ? -6 : 4;
            for (int e = 0; e < 2; e++) for (int d = 0; d < 4; d++) cell(m, o, v, L + Math.min(a1, a2) + d, B + t * (b + e), y, -1, D, tile, "minecraft:polished_diorite", 9);
            b--;
            for (int i = first; i < n; i++, b--, y--) for (int d = 0; d < 2; d++) cell(m, o, v, L + a2 + d, B + t * b, y, d, D, tile, "minecraft:polished_andesite_stairs[facing=" + down.id + "]", 9);
        }
        // canopy
        for (int i = -1; i < 6; i++) for (int d = 0; d < 2; d++) {
            int x = wx(v, L + a1 + d, B + t * (foot0 + i)), z = wz(v, L + a1 + d, B + t * (foot0 + i));
            o.set(x, G + 4, z, i == -1 ? col : "minecraft:light_blue_stained_glass");
            boolean inner = d == (s < 0 ? 1 : 0);
            if (inner && i >= 0) { int xr = wx(v, L + a1 + (s < 0 ? 2 : -1), B + t * (foot0 + i)), zr = wz(v, L + a1 + (s < 0 ? 2 : -1), B + t * (foot0 + i)); o.set(xr, G + 1, zr, tile); if (i == 0 || i == 5) o.box(xr, G + 1, zr, xr, G + 4, zr, tile); if (i == 0) o.set(xr, G + 5, zr, "minecraft:sea_lantern"); }
            if (i == 5) o.box(x, G + 1, z, x, G + 3, z, "minecraft:glass");
        }
    }
    /** one stair cell at height y with headroom; tiled side walls while it is still above the station */
    private static void cell(Metropolis m, Out o, boolean v, int a, int b, int y, int d, int D, String tile, String block, int i) {
        int x = wx(v, a, b), z = wz(v, a, b);
        o.set(x, y, z, block); o.air(x, y + 1, z, x, i < 4 ? m.G + 3 : y + 4, z);
        if (d < 0 || y < D + 8) return;
        int w = a + (d == 0 ? -1 : 1); o.box(wx(v, w, b), y, wz(v, w, b), wx(v, w, b), Math.min(m.G - 1, y + 4), wz(v, w, b), tile);
        if (i >= 5) { o.set(x, y + 5, z, tile); if (i % 4 == 0 && d == 0) o.set(x, y + 5, z, "minecraft:sea_lantern"); }
    }
    static String name(Metropolis m, int x, int z) { Metropolis.Spot s = m.nearest(x, z); return s != null && Math.hypot(s.x() - x, s.z() - z) < 330 ? s.name() + "站" : m.district(x, z) + "站"; }
}
