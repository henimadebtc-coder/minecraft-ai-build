package com.henima.amancity.core;

/** Two working underground lines (minecart rails on permanent power) under two avenues, with stations at every avenue
 *  crossing: stairs from the pavement, platforms, a stopping rail with a start button, shops and staff. */
final class Metro {
    private final int[] ends = {0, 0};
    final City c; final int kx, kz;             // the avenue lines: x = line(kx) runs along z; z = line(kz) runs along x
    static final int HALF = 28;
    Metro(City c, int kx, int kz) { this.c = c; this.kx = kx; this.kz = kz; }
    int depth(boolean v) { return v ? 24 : 16; }           // floor of the track bed below G (the lines cross at different depths)
    /** half length of a line: as far as both ends stay under town */
    int reach(boolean v) {
        int i = v ? 0 : 1; if (ends[i] == 0) { int L = c.line(v ? kx : kz, v), t = 60; while (t < c.R * 1.25 && c.dist(v ? L : t, v ? t : L) < c.edge() - 20 && c.dist(v ? L : -t, v ? -t : L) < c.edge() - 20) t += 4; ends[i] = t; }
        return ends[i];
    }
    /** does the line at crossing k have a station? */
    boolean station(boolean v, int k) {
        if (Math.floorMod(k, 3) != 0) return false;
        int L = c.line(v ? kx : kz, v), b = c.line(k, !v);
        if (Math.abs(b) > reach(v) - HALF - 2) return false;
        int n = 0; for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) { if (c.riverSD(v ? L + s * 7 : b + t * 26, v ? b + t * 26 : L + s * 7) < 12) return false; if (open(v, k, s, t)) n++; }
        return n > 0;
    }
    /** is there an ordinary pavement for the entrance on side s, direction t? */
    boolean open(boolean v, int k, int s, int t) {
        int L = c.line(v ? kx : kz, v), b = c.line(k, !v);
        for (int i = City.hw(k) + 1; i <= HALF; i += 3) {
            int al = b + t * i, lx = v ? L + (s < 0 ? -7 : 6) : al, lz = v ? al : L + (s < 0 ? -7 : 6);
            if (c.dist(lx, lz) > c.edge() - 3 || c.riverSD(lx, lz) < 9 || c.diagSD(lx, lz) < 3 || c.oldTown(lx, lz) || c.onRamp(v ? L : al, v ? al : L) || c.column(lx, lz).kind != 1) return false;
        }
        return true;
    }
    void draw(Out o) { line(o, true, kx); line(o, false, kz); }
    private void line(Out o, boolean v, int k) {
        int L = c.line(k, v), D = c.G - depth(v), re = reach(v);
        int a0 = Math.max(v ? o.minX - c.cx : o.minZ - c.cz, L - 9), a1 = Math.min(v ? o.maxX - c.cx : o.maxZ - c.cz, L + 8);
        int b0 = Math.max(v ? o.minZ - c.cz : o.minX - c.cx, -re - 1), b1 = Math.min(v ? o.maxZ - c.cz : o.maxX - c.cx, re + 1);
        if (a0 > a1 || b0 > b1) return;
        String wall = "minecraft:light_gray_concrete", tile = "minecraft:smooth_quartz", ax = v ? "north_south" : "east_west";
        String[] band = {"red", "blue", "orange", "green", "yellow", "purple"}; String col = "minecraft:" + band[Math.floorMod((v ? 0 : 1) + (int) Math.floorMod(c.seed, 3) * 2, 6)] + "_concrete";
        for (int b = b0; b <= b1; b++) {
            int st = Integer.MIN_VALUE;
            for (int q = c.blk(b, !v) - 1; q <= c.blk(b, !v) + 2; q++) if (Math.abs(b - c.line(q, !v)) <= HALF && station(v, q)) st = c.line(q, !v);
            boolean s = st != Integer.MIN_VALUE, end = Math.abs(b) > re; int hw = s ? 8 : 4, top = s ? 7 : 5, db = b - (s ? st : 0);
            for (int a = a0; a <= a1; a++) {
                int p = a - L, m = p < 0 ? -p - 1 : p;                          // symmetric: 0,1,2.. from the axis
                int x = Street.wx(c, v, a, b), z = Street.wz(c, v, a, b);
                if (m > hw) continue;
                boolean cap = s && Math.abs(db) == HALF && m >= 4;
                if (m == hw || end || cap) { o.box(x, D, z, x, D + top, z, s ? tile : wall); if (s && !end) o.set(x, D + 4, z, col); continue; }
                o.set(x, D, z, wall); o.set(x, D + top, z, wall); o.air(x, D + 1, z, x, D + top - 1, z);
                if (Math.floorMod(b, 10) == 0 && m == 3 || s && Math.floorMod(b, 5) == 0 && m == 5) o.set(x, D + top, z, "minecraft:sea_lantern");
                if (m == 1) {                                                   // track, two blocks apart either side of the axis
                    boolean stop = s && Math.abs(db) <= 1, near = s && Math.abs(db) <= 4 && !stop;
                    if (stop) o.set(x, D + 1, z, "minecraft:powered_rail[powered=false,shape=" + ax + "]");
                    else if (!near && Math.floorMod(b, 6) < 1) { o.set(x, D, z, "minecraft:redstone_block"); o.set(x, D + 1, z, "minecraft:powered_rail[powered=true,shape=" + ax + "]"); }
                    else o.set(x, D + 1, z, "minecraft:rail[shape=" + ax + "]");
                    if (Math.abs(b) == re) o.box(x, D + 1, z, x, D + 2, z, "minecraft:red_concrete");
                } else if (m == 0 && s) o.set(x, D + 1, z, Math.floorMod(b, 6) == 0 ? "minecraft:light_gray_concrete" : Parts.AIR);
                if (s && m >= 2) {                                              // platform
                    o.set(x, D + 1, z, m == 2 ? "minecraft:yellow_concrete" : "minecraft:polished_diorite");
                    if (m == 2 && db == 0) o.set(x, D + 2, z, "minecraft:stone_button[face=floor,facing=" + (v ? "north" : "east") + "]");
                    if (m == 4 && Math.floorMod(db, 9) == 4 && Math.abs(db) < 9) o.box(x, D + 2, z, x, D + top - 1, z, tile);
                    if (m == 5 && Math.abs(db) >= 2 && Math.abs(db) <= 4) o.set(x, D + 2, z, "minecraft:spruce_slab[type=bottom]");
                } else if (!s && m == 3) o.set(x, D + 1, z, "minecraft:smooth_stone_slab[type=bottom]");
            }
        }
        // entrances, vending machines, carts and staff
        for (int q = c.blk(b0 - 40, !v) - 1; q <= c.blk(b1 + 40, !v) + 2; q++) {
            if (!station(v, q)) continue;
            int B = c.line(q, !v), hx = City.hw(q);
            for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) if (open(v, q, s, t)) entrance(o, v, L, B, hx, s, t, D, tile, col);
            for (int s = -1; s <= 1; s += 2) {
                int a = s < 0 ? L - 8 : L + 7; Dir back = v ? (s < 0 ? Dir.W : Dir.E) : (s < 0 ? Dir.N : Dir.S);
                for (int i = 0; i < 2; i++) Props.vending(o, Street.wx(c, v, a, B + i), D + 2, Street.wz(c, v, a, B + i), back, i + q);
                o.chest(Street.wx(c, v, a, B + 3), D + 2, Street.wz(c, v, a, B + 3), back.opp(), "metro");
            }
            o.npc(Street.wx(c, v, L + 5, B + 2), D + 2, Street.wz(c, v, L + 5, B + 2), "conductor");
            o.npc(Street.wx(c, v, L + 5, B - 1), D + 2, Street.wz(c, v, L + 5, B - 1), "police"); o.npc(Street.wx(c, v, L - 6, B + 6), D + 2, Street.wz(c, v, L - 6, B + 6), "office"); o.npc(Street.wx(c, v, L + 6, B + 7), D + 2, Street.wz(c, v, L + 6, B + 7), "resident");
        }
    }
    /** stairs in the outer two rows of the pavement; street level at the crossing end, going down away from it */
    private void entrance(Out o, boolean v, int L, int B, int hx, int s, int t, int D, String tile, String col) {
        int G = c.G, n = G - (D + 1), foot0 = hx + 2, y = G, b = foot0, a1 = s < 0 ? -8 : 6;      // n steps down, in the two outer pavement rows
        int first = Math.min(n, HALF - 3 - foot0);
        Dir down = v ? (t > 0 ? Dir.S : Dir.N) : (t > 0 ? Dir.E : Dir.W);
        for (int i = 0; i < first; i++, b++, y--) for (int d = 0; d < 2; d++) cell(o, v, L + a1 + d, B + t * b, y, d, D, tile, "minecraft:polished_andesite_stairs[facing=" + down.opp().id + "]", i);
        if (first < n) {                             // deep line: a landing, then the second flight runs back beside the first
            int a2 = s < 0 ? -6 : 4;
            for (int e = 0; e < 2; e++) for (int d = 0; d < 4; d++) cell(o, v, L + Math.min(a1, a2) + d, B + t * (b + e), y, -1, D, tile, "minecraft:polished_diorite", 9);
            b--;
            for (int i = first; i < n; i++, b--, y--) for (int d = 0; d < 2; d++) cell(o, v, L + a2 + d, B + t * b, y, d, D, tile, "minecraft:polished_andesite_stairs[facing=" + down.id + "]", 9);
        }
        // canopy
        for (int i = -1; i < 6; i++) for (int d = 0; d < 2; d++) {
            int x = Street.wx(c, v, L + a1 + d, B + t * (foot0 + i)), z = Street.wz(c, v, L + a1 + d, B + t * (foot0 + i));
            o.set(x, G + 4, z, i == -1 ? col : "minecraft:light_blue_stained_glass");
            boolean inner = d == (s < 0 ? 1 : 0);
            if (inner && i >= 0) { int xr = Street.wx(c, v, L + a1 + (s < 0 ? 2 : -1), B + t * (foot0 + i)), zr = Street.wz(c, v, L + a1 + (s < 0 ? 2 : -1), B + t * (foot0 + i)); o.set(xr, G + 1, zr, tile); if (i == 0 || i == 5) o.box(xr, G + 1, zr, xr, G + 4, zr, tile); if (i == 0) o.set(xr, G + 5, zr, "minecraft:sea_lantern"); }
            if (i == 5) o.box(x, G + 1, z, x, G + 3, z, "minecraft:glass");
        }
    }
    /** one stair cell at height y with headroom; tiled side walls while it is still above the station */
    private void cell(Out o, boolean v, int a, int b, int y, int d, int D, String tile, String block, int i) {
        int x = Street.wx(c, v, a, b), z = Street.wz(c, v, a, b);
        o.set(x, y, z, block); o.air(x, y + 1, z, x, i < 4 ? c.G + 3 : y + 4, z);
        if (d < 0 || y < D + 8) return;
        int w = a + (d == 0 ? -1 : 1); o.box(Street.wx(c, v, w, b), y, Street.wz(c, v, w, b), Street.wx(c, v, w, b), Math.min(c.G - 1, y + 4), Street.wz(c, v, w, b), tile);
        if (i >= 5) { o.set(x, y + 5, z, tile); if (i % 4 == 0 && d == 0) o.set(x, y + 5, z, "minecraft:sea_lantern"); }
    }
}
