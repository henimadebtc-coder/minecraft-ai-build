package com.henima.amancity.core;

/** Draws a {@link Metropolis}: ground, river and shore, streets, buildings, bridges and tunnels, expressways, underground. */
final class MetroDraw {
    private MetroDraw() {}
    static final int P = Metropolis.P; static final String GR = "minecraft:gray_concrete", LG = "minecraft:light_gray_concrete", W = "minecraft:white_concrete", AIR = Parts.AIR, LAMP = "minecraft:sea_lantern", GRASS = "minecraft:grass_block", DIRT = "minecraft:dirt", STONE = "minecraft:stone", Y = "minecraft:yellow_concrete";

    static void draw(Metropolis m, Out o) {
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) column(m, o, x, z);
        int i0 = Math.floorDiv(o.minX - 24, P) - m.K0, i1 = Math.floorDiv(o.maxX + 24, P) - m.K0, j0 = Math.floorDiv(o.minZ - 24, P) - m.L0, j1 = Math.floorDiv(o.maxZ + 24, P) - m.L0; java.util.TreeSet<Integer> ps = new java.util.TreeSet<>();
        for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) if (Metropolis.in(i, j) && m.plot[Metropolis.id(i, j)] >= 0) ps.add((int) m.plot[Metropolis.id(i, j)]);
        for (int n : ps) { Metropolis.Plot p = m.plots.get(n); if (!o.touches(p.x0 - 24, p.z0 - 24, p.x1 + 24, p.z1 + 24)) continue; Ground.place(o, new Lot(p.x0, p.z0, p.x1, p.z1, m.G, Dir.S), p.kind, p.seed, Math.min(o.maxY - m.G - 12, 245), p.ward); }
        furniture(m, o);
        MegaStreet.along(m, o, m.G, 0, (x, z) -> m.street(x, z));
        for (int[] l : m.links) link(m, o, l);
        for (int[] d : m.decks) deck(m, o, d);
        for (int[] t : m.tubes) Tube.draw(m, o, t);
    }

    // ------------------------------------------------------------------ ground
    /** level ground at G with firm soil under it */
    private static void base(Metropolis m, Out o, int x, int z, String top) {
        int G = m.G, g = o.ground(x, z); o.clearAbove(x, z, G, true); if (g < G - 5) o.box(x, g + 1, z, x, G - 6, z, STONE); o.box(x, G - 5, z, x, G - 4, z, STONE); o.box(x, G - 3, z, x, G - 1, z, DIRT); o.set(x, G, z, top);
    }
    private static void column(Metropolis m, Out o, int x, int z) {
        int c = m.column(x, z); if (c == Metropolis.OUT) return; double sd = m.river(x, z); int G = m.G;
        if (c >= 0) { base(m, o, x, z, m.st[m.plots.get(c).j0 * Metropolis.N + m.plots.get(c).i0] == Metropolis.FIELD ? GRASS : "minecraft:smooth_stone"); return; }
        if (c == Metropolis.STREET) { if (sd <= 5) { bank(m, o, x, z, sd); return; } base(m, o, x, z, GR); MegaStreet.surface(null, o, x, z, G, false, m.wardAt(x, z)); return; }
        if (c == Metropolis.LANE) { int a = Math.floorMod(x + P / 2, P) - P / 2, b = Math.floorMod(z + P / 2, P) - P / 2; base(m, o, x, z, sd > 3 && (a >= -2 && a < 2 || b >= -2 && b < 2) ? "minecraft:dirt_path" : GRASS); return; }
        int i = Math.floorDiv(x, P) - m.K0, j = Math.floorDiv(z, P) - m.L0; byte s = m.st[j * Metropolis.N + i];
        if (s == Metropolis.BANK) { bank(m, o, x, z, sd); return; }
        double d = m.edge(x, z); if (sd < 26 && d < 90) { wild(m, o, x, z, sd); return; } if (d > 36) return;
        int g = o.ground(x, z);
        if (g < m.W) {                                                     // sea front: promenade on a quay wall
            if (d > 5) return; base(m, o, x, z, d > 4 ? "minecraft:smooth_stone" : d < 1.5 ? "minecraft:polished_andesite" : (x + z) % 7 == 0 ? "minecraft:polished_diorite" : "minecraft:polished_andesite"); o.box(x, Math.min(G - 1, Math.max(g + 1, m.W - 7)), z, x, G - 1, z, "minecraft:stone_bricks"); if (d > 4) o.set(x, G + 1, z, "minecraft:stone_brick_wall"); return;
        }
        double t = Math.min(1, d / 34), q = t * t * (3 - 2 * t); int y = (int) Math.round(G + (g - G) * q); if (y == g) return; o.clearAbove(x, z, Math.max(g, y), false);
        if (y < g) { o.air(x, y + 1, z, x, g, z); boolean steep = g - y > 6 && (Rand.hash(x, z, 9) & 3) == 0; o.set(x, y, z, steep ? STONE : GRASS); if (!steep) o.set(x, y - 1, z, DIRT); } else { o.box(x, g + 1, z, x, y - 1, z, DIRT); o.set(x, y, z, GRASS); }
        if (d < 26 && Math.floorMod(Rand.hash(m.seed, x, z), 67) == 0 && inner(x, z)) Parts.tree(o, x, y, z, new Rand(Rand.hash(m.seed, x, z, 5)), new String[]{"oak", "birch", "maple", "pine"}[(int) Math.floorMod(Rand.hash(m.seed, x >> 6, z >> 6), 4)]);
    }
    private static boolean inner(int x, int z) { return (x & 15) >= 4 && (x & 15) <= 11 && (z & 15) >= 4 && (z & 15) <= 11; }
    /** the river and its parks inside the town */
    private static void bank(Metropolis m, Out o, int x, int z, double sd) {
        int G = m.G; if (sd < 0) { water(m, o, x, z, sd); return; }
        long h = Rand.hash(m.seed, x, z); String top = sd < 1.3 ? "minecraft:stone_bricks" : sd < 6.5 ? (Math.floorMod(x, 9) == 0 || Math.floorMod(z, 9) == 0 ? "minecraft:polished_diorite" : "minecraft:polished_andesite") : Math.abs(sd - 15 - 3 * Math.sin((x + z) / 17.0)) < 1.4 ? "minecraft:dirt_path" : GRASS;
        base(m, o, x, z, top); if (sd < 1.3) { o.box(x, m.W - 8, z, x, G - 1, z, "minecraft:stone_bricks"); o.set(x, G + 1, z, "minecraft:stone_brick_wall"); }
        else if (top.equals(GRASS) && Math.floorMod(h, 11) == 0) o.set(x, G + 1, z, new String[]{"minecraft:grass", "minecraft:poppy", "minecraft:oxeye_daisy", "minecraft:fern", "minecraft:azure_bluet"}[(int) Math.floorMod(h >> 9, 5)]);
    }
    private static void water(Metropolis m, Out o, int x, int z, double sd) { int bed = m.W - (sd < -9 ? 7 : sd < -3 ? 5 : 4), g = o.ground(x, z); if (g < bed - 3) return; o.clearAbove(x, z, bed, true); if (g < bed) o.box(x, g + 1, z, x, bed - 1, z, STONE); o.box(x, bed - 2, z, x, bed, z, Math.floorMod(Rand.hash(m.seed, x >> 2, z >> 2), 4) == 0 ? "minecraft:sand" : "minecraft:gravel"); o.box(x, bed + 1, z, x, m.W, z, "minecraft:water"); }
    /** the river just outside: grassy banks down to the water */
    private static void wild(Metropolis m, Out o, int x, int z, double sd) {
        if (sd < 0) { water(m, o, x, z, sd); return; } int g = o.ground(x, z), y = m.W + 1 + (int) (sd * (sd < 4 ? .3 : .8)); if (g <= y) return; o.clearAbove(x, z, g, false); o.air(x, y + 1, z, x, g, z); o.set(x, y, z, sd < 3 ? "minecraft:sand" : GRASS); o.set(x, y - 1, z, DIRT);
    }
    /** trees, lamps and benches along the river and the sea, small boats */
    private static void furniture(Metropolis m, Out o) {
        for (int a = Math.floorDiv(o.minX - 7, 9); a <= Math.floorDiv(o.maxX + 7, 9); a++) for (int b = Math.floorDiv(o.minZ - 7, 9); b <= Math.floorDiv(o.maxZ + 7, 9); b++) {
            long h = Rand.hash(m.seed, a, b, 31); int x = a * 9 + (int) Math.floorMod(h, 7), z = b * 9 + (int) Math.floorMod(h >> 8, 7), c = m.column(x, z); if (c != Metropolis.NATURE && c != Metropolis.STREET) continue; int i = Math.floorDiv(x, P) - m.K0, j = Math.floorDiv(z, P) - m.L0; if (!Metropolis.in(i, j) || c == Metropolis.NATURE && m.st[j * Metropolis.N + i] != Metropolis.BANK) continue; double sd = m.river(x, z); if (c == Metropolis.STREET && sd > 4) continue;
            if (sd > 8 && Math.abs(sd - 15 - 3 * Math.sin((x + z) / 17.0)) > 2.6) { if (Math.floorMod(h >> 16, 100) < 58 && o.touches(x - 6, z - 6, x + 6, z + 6)) Parts.tree(o, x, m.G, z, new Rand(h), new String[]{"sakura", "oak", "birch", "maple", "ginkgo", "cherry"}[(int) Math.floorMod(Rand.hash(m.seed, a / 5, b / 5), 6)]); }
            else if (sd > 2.4 && sd < 5.5) { if (Math.floorMod(h >> 16, 100) < 40) { if (o.touches(x - 2, z - 2, x + 2, z + 2)) Parts.lamp(o, x, m.G, z); } else if (Math.floorMod(h >> 16, 100) < 60) o.npc(x, m.G + 1, z, "resident"); else o.set(x, m.G + 1, z, "minecraft:spruce_slab[type=bottom]"); }
            else if (sd < -8 && Math.floorMod(h >> 16, 100) < 7) boat(o, x, m.W, z, h);
        }
    }
    static void boat(Out o, int x, int y, int z, long h) { String c = "minecraft:" + new String[]{"white", "red", "blue", "green"}[(int) Math.floorMod(h >> 20, 4)] + "_concrete"; boolean v = (h >> 24 & 1) == 0; for (int a = -5; a <= 5; a++) for (int b = -2; b <= 2; b++) { if (Math.abs(b) > (a > 3 ? 1 : 2)) continue; boolean e = Math.abs(b) == (a > 3 ? 1 : 2) || Math.abs(a) == 5; int u = v ? x + b : x + a, w = v ? z + a : z + b; o.set(u, y, w, e ? c : "minecraft:spruce_planks"); if (e) o.set(u, y + 1, w, c); if (a >= -3 && a <= 1 && Math.abs(b) < 2) { o.set(u, y + 1, w, Math.abs(b) == 1 || a == -3 || a == 1 ? "minecraft:glass" : AIR); o.set(u, y + 3, w, W); o.set(u, y + 2, w, Math.abs(b) == 1 || a == -3 || a == 1 ? "minecraft:glass" : AIR); } } }

    // ------------------------------------------------------------------ avenues over water, through hills
    private static void link(Metropolis m, Out o, int[] l) {
        boolean v = l[0] == 0; int L = l[1] * P, t0 = l[2] + 1, t1 = l[3] - 1, S = t1 - t0, G = m.G, st = l[4]; if (!o.touches(v ? L - 12 : t0 - 2, v ? t0 - 2 : L - 12, v ? L + 12 : t1 + 2, v ? t1 + 2 : L + 12)) return;
        int tw = Math.max(20, S / 5), top = Math.min(60, 14 + S / 6);
        for (int x = Math.max(o.minX, v ? L - 10 : t0); x <= Math.min(o.maxX, v ? L + 9 : t1); x++) for (int z = Math.max(o.minZ, v ? t0 : L - 10); z <= Math.min(o.maxZ, v ? t1 : L + 9); z++) {
            int p = (v ? x : z) - L, t = v ? z : x, e = p < 0 ? -p - 1 : p, c = m.column(x, z); if (c >= 0) continue; int g = o.ground(x, z), k = t - t0; boolean street = m.street(x, z); if (street) continue;
            if (g > G + 8 && e <= 8) {                                      // tunnel
                if (e == 8) { o.box(x, G - 1, z, x, G + 8, z, LG); continue; } o.air(x, G + 1, z, x, G + 7, z); o.set(x, G + 8, z, k % 8 == 0 && e == 3 ? LAMP : LG); road(o, x, G, z, e, t); o.set(x, G - 1, z, STONE); if (e == 7) o.set(x, G + 1, z, "minecraft:smooth_stone_slab[type=bottom]"); continue;
            }
            if (e > 7) { if (g > G) { o.clearAbove(x, z, G, true); o.box(x, G - 2, z, x, G, z, "minecraft:stone_bricks"); } continue; }
            if (g >= G - 4 && g >= m.W) { o.clearAbove(x, z, G, true); if (g < G) o.box(x, g + 1, z, x, G - 1, z, STONE); o.box(x, G - 3, z, x, G - 1, z, STONE); road(o, x, G, z, e, t); if (e == 7 && g < G - 1) o.set(x, G + 1, z, "minecraft:stone_brick_wall"); continue; }
            // bridge
            boolean meet = false; int tm = Math.floorMod(t + 8, 3 * P); if (tm < 16) for (int[] w : m.links) if (w[0] != l[0] && w[1] == Math.floorDiv(t + 8, P) && L > w[2] - 8 && L < w[3] + 8) meet = true; if (meet) { road(o, x, G, z, 1, t); o.set(x, G - 1, z, W); if (Math.floorMod(t, 28) < 2 && e == 5) o.box(x, g + 1, z, x, G - 2, z, LG); continue; }
            o.clearAbove(x, z, G - 2 < m.W ? m.W : G - 2, false); road(o, x, G, z, e, t); o.set(x, G - 1, z, W); if (e == 7) o.set(x, G + 1, z, "minecraft:iron_bars[" + (v ? "north=true,south=true" : "east=true,west=true") + "]"); if (e == 6 && k % 20 == 10) { o.box(x, G + 1, z, x, G + 4, z, "minecraft:andesite_wall"); o.set(x, G + 5, z, LAMP); }
            if ((st == 0 || st == 3) && Math.floorMod(t, 28) < 2 && (e == 2 || e == 5)) o.box(x, g + 1, z, x, G - 2, z, LG);
            if (st == 1 || st == 2) {
                String col = st == 1 ? "minecraft:red_concrete" : W; int q = Math.min(Math.abs(k - tw), Math.abs(S - tw - k)); if (q <= 1) { if (e == 7) o.box(x, g + 1, z, x, G + top, z, col); else { o.box(x, g + 1, z, x, G - 2, z, LG); for (int r : new int[]{G + 12, G + top - 2}) o.set(x, r, z, col); } }
                else if (e == 7) { int h; if (st == 1) h = k < tw ? 2 + (top - 2) * k / tw : S - k < tw ? 2 + (top - 2) * (S - k) / tw : (int) Math.round(3 + (top - 3) * Math.pow((k - S / 2.0) / (S / 2.0 - tw), 2)); else h = 0;
                    if (st == 1) { o.set(x, G + h, z, col); if (k % 6 == 0 && h > 3) o.box(x, G + 2, z, x, G + h - 1, z, "minecraft:chain[axis=y]"); }
                    else for (int f = 1; f <= 7; f++) { double reach = tw * f / 7.0, b = q / reach; if (b < 1 && (k < tw || S - k < tw || q < (S / 2.0 - tw))) o.set(x, G + 1 + (int) Math.round((top - 6) * (.35 + .65 * f / 7) * (1 - b)), z, "minecraft:quartz_block"); } }
            } else if (st == 3 && e == 7) { double h = (6 + S / 6.0) * (1 - Math.pow((k - S / 2.0) / (S / 2.0), 2)); if (h > 1) { o.set(x, G + (int) h, z, "minecraft:waxed_oxidized_cut_copper"); o.set(x, G + 1 + (int) h, z, "minecraft:waxed_oxidized_cut_copper"); if (k % 7 == 3) o.box(x, G + 2, z, x, G + (int) h - 1, z, "minecraft:chain[axis=y]"); } }
        }
        for (int n = Math.floorDiv(t0, 16); n <= Math.floorDiv(t1, 16); n++) for (int s = 0; s < 2; s++) { int t = n * 16 + 2; if (t < t0 + 2 || t > t1 - 12) continue; Rand r = new Rand(Rand.hash(m.seed, 61, l[0], l[1], n, s)); if (r.chance(.4)) MegaStreet.car(o, v, s == 0 ? L - 5 : L + 3, t, G, s == 0, r, false, Metropolis.CORE); }
    }
    private static void road(Out o, int x, int y, int z, int e, int t) { o.set(x, y, z, e >= 6 ? "minecraft:smooth_stone" : e == 0 ? Y : e == 3 && Math.floorMod(t, 6) < 3 ? W : GR); }

    // ------------------------------------------------------------------ elevated expressways
    /** height of the roadway above the street in half blocks at distance q from the end of the line */
    private static int rise(int q) { return Math.max(0, Math.min(18, q - 6)); }
    private static boolean ramp(Metropolis m, boolean v, int L, int[] d, int n, int s) { int T = n * P; if (Math.floorMod(n, 6) != 0 || T - d[2] < 60 || d[3] - T < 60) return false; for (int e = 8; e < 34; e += 5) { int a = L + s * e; if (!m.street(v ? a : T, v ? T : a)) return false; } return true; }
    private static void deck(Metropolis m, Out o, int[] d) {
        boolean v = d[0] == 0; int L = d[1] * P, G = m.G; if (!o.touches(v ? L - 34 : d[2], v ? d[2] : L - 34, v ? L + 34 : d[3], v ? d[3] : L + 34)) return;
        for (int x = Math.max(o.minX, v ? L - 8 : d[2]); x <= Math.min(o.maxX, v ? L + 7 : d[3]); x++) for (int z = Math.max(o.minZ, v ? d[2] : L - 8); z <= Math.min(o.maxZ, v ? d[3] : L + 7); z++) {
            int p = (v ? x : z) - L, t = v ? z : x, e = p < 0 ? -p - 1 : p, q = Math.min(t - d[2], d[3] - t), r = rise(q); if (e > 6 || r == 0) continue; int y = G + r / 2; boolean half = r % 2 == 1;
            boolean cross = false, open = false; for (int[] w : m.decks) if (w[0] != d[0] && t >= w[1] * P - 7 && t <= w[1] * P + 6 && L >= w[2] + 24 && L <= w[3] - 24) cross = true; int n = Math.floorDiv(t + P / 2, P); if (Math.abs(t - n * P + .5) < 2.6 && ramp(m, v, L, d, n, p < 0 ? -1 : 1)) open = true;
            if (y < G + 6) o.air(x, y + 1, z, x, y + 5, z); if (e == 6) { if (!cross && !open) { o.box(x, y - 1, z, x, y + 1, z, LG); continue; } }
            String s = cross ? GR : e == 0 ? Y : e == 5 ? W : e == 3 && Math.floorMod(t, 6) < 3 ? W : GR; o.set(x, y, z, s); if (half) o.set(x, y + 1, z, "minecraft:smooth_stone_slab[type=bottom]"); if (r < 18) o.box(x, G + 1, z, x, y - 1, z, LG); else { o.set(x, y - 1, z, LG); if ((e == 2 || e == 1) && Math.floorMod(t, 28) < 3 && Math.abs(t - n * P + .5) > 9) o.box(x, Math.min(G, o.ground(x, z)) + 1, z, x, y - 2, z, LG); if (Math.floorMod(t, 14) == 7 && e == 4) o.set(x, y - 1, z, LAMP); }
        }
        // slip roads down to the crossing avenues
        for (int n = Math.floorDiv((v ? o.minZ : o.minX) - 4, P); n <= Math.floorDiv((v ? o.maxZ : o.maxX) + 4, P) + 1; n++) for (int s = -1; s <= 1; s += 2) { if (!ramp(m, v, L, d, n, s)) continue; int T = n * P;
            for (int e = 7; e < 26; e++) for (int b = -3; b <= 2; b++) { int a = s < 0 ? L - 1 - e : L + e, x = v ? a : T + b, z = v ? T + b : a; if (!o.in(x, z)) continue; int r = 18 - (e - 7), y = G + r / 2; if (r <= 0) continue; if (b == -3 || b == 2) { o.box(x, G + 1, z, x, y + 1, z, LG); continue; } o.air(x, y + 1, z, x, y + 4, z); o.box(x, G + 1, z, x, y - 1, z, LG); if (y > G) o.set(x, y, z, GR); if (r % 2 == 1) o.set(x, y + 1, z, "minecraft:smooth_stone_slab[type=bottom]"); } }
        for (int n = Math.floorDiv((v ? o.minZ : o.minX) - 12, 14); n <= Math.floorDiv(v ? o.maxZ : o.maxX, 14); n++) for (int s = 0; s < 2; s++) { int t = n * 14 + 2; if (t - d[2] < 40 || d[3] - t < 40) continue; Rand r = new Rand(Rand.hash(m.seed, 62, d[0], d[1], n, s)); boolean cr = false; for (int[] w : m.decks) if (w[0] != d[0] && Math.abs(t + 3 - w[1] * P) < 14) cr = true; if (!cr && r.chance(.36)) MegaStreet.car(o, v, s == 0 ? L - 4 : L + 2, t, G + 9, s == 0, r, false, Metropolis.CORE); }
    }
}
