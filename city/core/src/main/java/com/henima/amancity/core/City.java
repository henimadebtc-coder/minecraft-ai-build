package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.List;

/** One city. Three layouts:
 *  RING    - round city, street grid inside a ring road, green belt;
 *  SQUARE  - square city (Tokyo / Beijing): grid with elevated ring expressways, or for Chinese cities an
 *            old walled town with moat and gate towers inside an outer expressway;
 *  TERRAIN - hillside city (ancient Xianyang): every block is a terrace at its own height, streets climb
 *            between them on slab ramps, stairs lead up and down, stone retaining walls.
 *  Four cultures decide the buildings: jp (Japan), nordic, hk (Hong Kong), cn (China).
 *  Everything follows from (seed, position, terrain samples), so any chunk can draw its own slice. */
public final class City {
    public enum Layout { RING, SQUARE, TERRAIN }
    public static final int P = 56, BLEND = 48;
    public static final String ASPHALT = "yuushya:asphalt|minecraft:gray_concrete", WALK = "minecraft:smooth_stone", CURB = "minecraft:polished_andesite";
    static final String BRICK = "yuushya:gray_tile|minecraft:stone_bricks";
    public final int cx, cz, R, G;
    public final long seed;
    public final String culture;
    public final Layout layout;
    final double ring;
    final int kOut, kIn;                     // SQUARE: expressway lines (and wall line for cn), 0 = none
    final int[][] node;                      // TERRAIN: terrace heights at street crossings
    final int nOff;
    final String[] sector = new String[8];
    final List<int[]> supers = new ArrayList<>();     // {bi0, bj0, bi1, bj1, kind}
    static final int CIVIC = 0, STADIUM = 1, PARK = 2, SENSOJI = 3, PALACE = 4, CHAPEL = 5, CNTEMPLE = 6, DRUM = 7, GARDEN = 8;

    public City(int cx, int cz, int R, int G, long seed, String culture, Layout layout, Sampler smp) {
        this.cx = cx; this.cz = cz; this.R = R; this.G = G; this.seed = seed; this.culture = culture; this.layout = layout;
        ring = R - 14;
        Rand r = new Rand(Rand.hash(seed, 77));
        for (int i = 0; i < 8; i++) sector[i] = culture;
        if (!culture.equals("cn")) sector[r.nextInt(8)] = "villa";
        if (culture.equals("jp") && r.chance(0.5)) sector[r.nextInt(8)] = "kyoto";
        if (layout == Layout.SQUARE) {
            int ko = (R - 24) / P;
            kOut = Math.max(3, ko);
            kIn = Math.max(2, kOut / 2);
        } else { kOut = 0; kIn = 0; }
        if (layout == Layout.TERRAIN) {
            int n = (R + BLEND) / P + 3;
            nOff = n;
            node = new int[2 * n + 1][2 * n + 1];
            int sea = smp.seaLevel();
            for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
                int raw = smp.height(cx + i * P, cz + j * P);
                node[i + n][j + n] = (int) Math.max(-28, Math.min(44, Math.round((raw - G) * 0.85)));
            }
            for (int pass = 0; pass < 8; pass++)                    // keep neighbouring terraces within 14 of each other
                for (int i = 0; i <= 2 * n; i++) for (int j = 0; j <= 2 * n; j++) {
                    int lo = Integer.MIN_VALUE, hi = Integer.MAX_VALUE;
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int a = i + d[0], b = j + d[1];
                        if (a < 0 || b < 0 || a > 2 * n || b > 2 * n) continue;
                        lo = Math.max(lo, node[a][b] - 14); hi = Math.min(hi, node[a][b] + 14);
                    }
                    node[i][j] = Math.max(lo, Math.min(hi, node[i][j]));
                }
            for (int i = 0; i <= 2 * n; i++) for (int j = 0; j <= 2 * n; j++) node[i][j] = Math.max(sea + 1, G + node[i][j]);
        } else { node = null; nOff = 0; }
        // landmark superblocks
        double a = r.d() * Math.PI * 2;
        if (culture.equals("cn")) {
            int[] best = sb(-1, -1, 2, 3, PALACE);
            if (layout == Layout.TERRAIN) {                         // the palace takes the high ground, like Xianyang
                int bh = Integer.MIN_VALUE;
                for (int bi = -3; bi <= 2; bi++) for (int bj = -3; bj <= 1; bj++) {
                    int[] c = sb(bi, bj, 2, 3, PALACE);
                    if (!fits(c)) continue;
                    int h = 0;
                    for (int i = bi; i <= bi + 2; i++) for (int j = bj; j <= bj + 3; j++) h += nodeY(i, j);
                    if (h > bh) { bh = h; best = c; }
                }
            }
            supers.add(best);
            place(CNTEMPLE, 1, 2, 0.5, a);
            place(DRUM, 1, 1, 0.4, a + 2.1);
            place(GARDEN, 1, 1, 0.45, a + 4.2);
            place(STADIUM, 3, 2, 0.8, a + 1.0);
        } else {
            supers.add(new int[]{-1, -1, 0, 0, CIVIC});
            place(STADIUM, 3, 2, 0.55, a);
            if (culture.equals("jp")) place(SENSOJI, 2, 3, 0.5, a + 2.4);
            if (culture.equals("nordic") || culture.equals("jp")) place(CHAPEL, 2, 1, 0.62, a + 3.9);
            if (culture.equals("hk")) place(CNTEMPLE, 1, 2, 0.45, a + 2.4);
            place(PARK, 2, 2, 0.38, a + 1.2);
        }
    }
    /** try a landmark at the preferred distance/angle, then nearby positions, until one fits */
    private void place(int kind, int w, int d, double f, double a) {
        for (int t = 0; t < 40; t++) {
            double ff = f + ((t % 5) - 2) * 0.07, aa = a + (t / 5) * 0.79;
            int[] s = sb(polar(ff, aa, 0) - (w - 1) / 2, polar(ff, aa, 1) - (d - 1) / 2, w, d, kind);
            if (fits(s)) { supers.add(s); return; }
        }
    }
    /** landmark rectangles in world coordinates: {x0, z0, x1, z1, kind} */
    public java.util.List<int[]> landmarks() {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int[] s : supers) { int[] rc = interior(s[0], s[1], s[2], s[3]); out.add(new int[]{cx + rc[0], cz + rc[1], cx + rc[2], cz + rc[3], s[4]}); }
        return out;
    }
    private int polar(double f, double a, int axis) {
        double rr = (layout == Layout.RING ? ring : R) * f;
        return (int) Math.floor((axis == 0 ? Math.cos(a) : Math.sin(a)) * rr / P);
    }
    private static int[] sb(int bi, int bj, int w, int d, int kind) { return new int[]{bi, bj, bi + w - 1, bj + d - 1, kind}; }
    private void add(int[] s) { if (fits(s)) supers.add(s); }
    private boolean fits(int[] s) {
        for (int[] o : supers) if (s[0] <= o[2] + 1 && s[2] >= o[0] - 1 && s[1] <= o[3] + 1 && s[3] >= o[1] - 1) return false;
        if (layout == Layout.SQUARE && kIn > 0 && culture.equals("cn") && s[4] != PALACE && s[4] != STADIUM) {
            // landmarks of the old town stay inside the wall, the stadium outside
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            if (cheb(rc) > kIn * P - hw(kIn)) return false;
        }
        if (layout == Layout.SQUARE && s[4] == STADIUM && culture.equals("cn")) {
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            int Wl = kIn * P + 10;
            if (!(rc[0] > Wl || rc[2] < -Wl || rc[1] > Wl || rc[3] < -Wl)) return false;
        }
        if (layout == Layout.SQUARE) {
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            for (int k : expressLines()) if (crossesLine(rc, k)) return false;
            if (culture.equals("cn") && s[4] != PALACE && crossesLine(rc, kIn)) return false;
        }
        return inside(interior(s[0], s[1], s[2], s[3]));
    }
    private static int cheb(int[] rc) { return Math.max(Math.max(Math.abs(rc[0]), Math.abs(rc[2])), Math.max(Math.abs(rc[1]), Math.abs(rc[3]))); }
    private static boolean crossesLine(int[] rc, int k) {
        if (k <= 0) return false;
        int L = k * P;
        for (int s : new int[]{-L, L}) if ((rc[0] < s && rc[2] > s) || (rc[1] < s && rc[3] > s)) return true;
        return false;
    }
    static int hw(int k) { return Math.floorMod(k, 3) == 0 ? 8 : 5; }
    static int[] interior(int bi0, int bj0, int bi1, int bj1) {
        return new int[]{bi0 * P + hw(bi0), bj0 * P + hw(bj0), (bi1 + 1) * P - hw(bi1 + 1) - 1, (bj1 + 1) * P - hw(bj1 + 1) - 1};
    }
    public double dist(double lx, double lz) { return layout == Layout.SQUARE ? Math.max(Math.abs(lx), Math.abs(lz)) : Math.hypot(lx, lz); }
    /** the edge of the built-up area (streets stop here) */
    double edge() { return layout == Layout.RING ? ring - 6 : R - 8; }
    boolean inside(int[] rc) {
        double lim = edge() - 3;
        return dist(rc[0], rc[1]) < lim && dist(rc[2], rc[1]) < lim && dist(rc[0], rc[3]) < lim && dist(rc[2], rc[3]) < lim;
    }
    int[] superAt(int bi, int bj) {
        for (int[] s : supers) if (bi >= s[0] && bi <= s[2] && bj >= s[1] && bj <= s[3]) return s;
        return null;
    }
    public boolean covers(int minX, int minZ, int maxX, int maxZ) {
        int ex = R + BLEND + 2;
        return maxX >= cx - ex && minX <= cx + ex && maxZ >= cz - ex && minZ <= cz + ex;
    }
    public String label() {
        String c = culture.equals("jp") ? "日式" : culture.equals("nordic") ? "北欧" : culture.equals("hk") ? "港式" : "中式";
        String l = layout == Layout.RING ? "环形城" : layout == Layout.SQUARE ? (culture.equals("cn") ? "方城(城墙+外环高架)" : "方城(内外环高架)") : "依山城";
        return c + l;
    }

    // ------------------------------------------------------------------ heights
    int nodeY(int i, int j) {
        if (node == null) return G;
        int a = Math.max(0, Math.min(node.length - 1, i + nOff)), b = Math.max(0, Math.min(node.length - 1, j + nOff));
        return node[a][b];
    }
    int blockY(int bi, int bj) {
        if (node == null) return G;
        return (nodeY(bi, bj) + nodeY(bi + 1, bj) + nodeY(bi, bj + 1) + nodeY(bi + 1, bj + 1) + 2) / 4;
    }
    int superY(int[] s) {
        if (node == null) return G;
        int t = 0, n = 0;
        for (int i = s[0]; i <= s[2] + 1; i++) for (int j = s[1]; j <= s[3] + 1; j++) { t += nodeY(i, j); n++; }
        return (t + n / 2) / n;
    }
    /** height along a street line k (the line's own coordinate is `along`) */
    double lineY(int k, int along, boolean vertical) {
        if (node == null) return G;
        int j0 = Math.floorDiv(along, P), s = along - j0 * P, h0 = hw(j0), h1 = hw(j0 + 1);
        double t = Math.max(0, Math.min(1, (s - h0) / (double) (P - h0 - h1)));
        double a = vertical ? nodeY(k, j0) : nodeY(j0, k), b = vertical ? nodeY(k, j0 + 1) : nodeY(j0 + 1, k);
        return a + (b - a) * t;
    }
    private static int near(int l) { return Math.floorDiv(l + P / 2, P); }
    boolean modernStreets() { return !(culture.equals("cn") && (layout == Layout.TERRAIN)); }
    boolean oldTown(int lx, int lz) {
        return culture.equals("cn") && (layout == Layout.TERRAIN || (layout == Layout.SQUARE && Math.max(Math.abs(lx), Math.abs(lz)) < kIn * P - 4));
    }

    /** what a column is: kind (0 green, 1 road, 2 block, 3 superblock, 4 ring road), height (double) and surface block */
    final class Col { int kind; double h; String top; }
    Col column(int lx, int lz) {
        Col c = new Col();
        double d = dist(lx, lz);
        c.h = G; c.kind = 0; c.top = "minecraft:grass_block";
        if (layout == Layout.TERRAIN) c.h = blockY(Math.floorDiv(lx, P), Math.floorDiv(lz, P));
        if (d > edge()) {
            if (layout == Layout.RING && Math.abs(Math.hypot(lx, lz) - ring) <= 6) {
                double e = Math.abs(Math.hypot(lx, lz) - ring);
                c.kind = 4;
                c.top = e > 4 ? (e > 5 ? WALK : CURB) : e < 0.5 && Math.floorMod((int) (Math.atan2(lz, lx) * ring), 8) < 4 ? "minecraft:yellow_concrete" : ASPHALT;
            }
            return c;
        }
        int bi = Math.floorDiv(lx, P), bj = Math.floorDiv(lz, P);
        int[] s = superAt(bi, bj);
        if (s != null) {
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            if (lx >= rc[0] && lx <= rc[2] && lz >= rc[1] && lz <= rc[3]) { c.kind = 3; c.h = superY(s); c.top = "minecraft:polished_andesite"; return c; }
        }
        int kx = near(lx), kz = near(lz);
        int hx = hw(kx), hz = hw(kz), dx = lx - kx * P, dz = lz - kz * P;
        boolean onV = dx >= -hx && dx < hx, onH = dz >= -hz && dz < hz;
        boolean old = oldTown(lx, lz);
        if (onV || onH) {
            c.kind = 1;
            if (onV && onH) c.h = nodeY(kx, kz);
            else c.h = onV ? lineY(kx, lz, true) : lineY(kz, lx, false);
            if (old) { c.top = ((lx + lz) & 1) == 0 ? BRICK : "minecraft:stone_bricks"; return c; }
            if (onV && onH) {
                int pv = dx + hx, ph = dz + hz;
                boolean sv = pv < 3 || pv >= 2 * hx - 3, sh = ph < 3 || ph >= 2 * hz - 3;
                c.top = sv && sh ? WALK : ASPHALT;
            } else if (onV) c.top = road(dx + hx, 2 * hx, lz, dz >= hz ? dz - hz : -hz - 1 - dz);
            else c.top = road(dz + hz, 2 * hz, lx, dx >= hx ? dx - hx : -hx - 1 - dx);
            if (layout == Layout.TERRAIN && c.top.equals(ASPHALT)) c.top = "minecraft:polished_andesite";
            return c;
        }
        c.kind = 2;
        int[] rc = interior(bi, bj, bi, bj);
        c.top = inside(rc) || layout == Layout.TERRAIN ? (old ? BRICK : WALK) : "minecraft:grass_block";
        return c;
    }
    private static String road(int p, int w, int along, int e) {
        if (p < 3 || p >= w - 3) return p == 2 || p == w - 3 ? CURB : WALK;
        if (e < 5 && e >= 1 && (p & 1) == 0) return "minecraft:white_concrete";
        if (w == 16) {
            if (p == 7 || p == 8) return e < 7 ? "minecraft:yellow_concrete" : "minecraft:grass_block";
            return ASPHALT;
        }
        if (p == w / 2 - 1 && e > 6 && Math.floorMod(along, 8) < 4) return "minecraft:white_concrete";
        return ASPHALT;
    }
    String fillMat() {
        switch (culture) {
            case "cn": return BRICK;
            case "jp": return "minecraft:stone_bricks";
            case "hk": return "minecraft:light_gray_concrete";
            default: return "minecraft:cobblestone";
        }
    }
    static String slabOf(String top) {
        if (top.contains("polished_andesite")) return "minecraft:polished_andesite_slab[type=bottom]";
        if (top.contains("stone_bricks") || top.contains("gray_tile")) return "minecraft:stone_brick_slab[type=bottom]";
        if (top.contains("smooth_stone")) return "minecraft:smooth_stone_slab[type=bottom]";
        return null;
    }

    // ------------------------------------------------------------------ chunk generation
    public void generate(Out o) {
        // 1) terrain
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int lx = x - cx, lz = z - cz;
            double d = dist(lx, lz);
            if (d > R + BLEND) continue;
            int g = o.ground(x, z);
            if (d <= R) {
                Col c = column(lx, lz);
                int t = (int) Math.floor(c.h);
                o.clearAbove(x, z, t, true);
                if (g < t) o.box(x, g + 1, z, x, t - 1, z, "minecraft:stone");
                if (layout == Layout.TERRAIN) o.box(x, t - 12, z, x, t - 1, z, fillMat());
                else if (g < t) o.box(x, Math.max(g + 1, t - 3), z, x, t - 1, z, "minecraft:dirt");
                o.set(x, t, z, c.top);
                if (c.kind == 1 && c.h - t >= 0.5) { String sl = slabOf(c.top); if (sl != null) o.set(x, t + 1, z, sl); }
            } else {
                double t = (d - R) / BLEND, s = t * t * (3 - 2 * t);
                double edgeH = layout == Layout.TERRAIN ? column(clampToEdge(lx, lz, true), clampToEdge(lx, lz, false)).h : G;
                int target = (int) Math.round(edgeH + (g - edgeH) * s);
                o.clearAbove(x, z, Math.max(g, target), false);
                if (target < g) { o.air(x, target + 1, z, x, g, z); o.set(x, target, z, "minecraft:grass_block"); }
                else if (target > g) { o.box(x, g + 1, z, x, target - 1, z, "minecraft:dirt"); o.set(x, target, z, "minecraft:grass_block"); }
                if (s < 0.9 && Math.floorMod(Rand.hash(seed, x, z), 61) == 0 && x - o.minX >= 3 && o.maxX - x >= 3 && z - o.minZ >= 3 && o.maxZ - z >= 3)
                    Parts.tree(o, x, target, z, new Rand(Rand.hash(seed, x, z, 5)), treeKind(x, z));
            }
        }
        // 2) old-town wall and moat (Chinese square city)
        if (layout == Layout.SQUARE && culture.equals("cn")) wall(o);
        // 3) street furniture, green belt trees, expressways
        for (int x = o.minX - 4; x <= o.maxX + 4; x++) for (int z = o.minZ - 4; z <= o.maxZ + 4; z++) furniture(o, x, z);
        if (layout == Layout.SQUARE) for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) expressway(o, x, z);
        // 4) buildings
        int bi0 = Math.floorDiv(o.minX - cx - 8, P), bi1 = Math.floorDiv(o.maxX - cx + 8, P);
        int bj0 = Math.floorDiv(o.minZ - cz - 8, P), bj1 = Math.floorDiv(o.maxZ - cz + 8, P);
        java.util.Set<int[]> drawn = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int bi = bi0; bi <= bi1; bi++) for (int bj = bj0; bj <= bj1; bj++) block(o, bi, bj, drawn);
    }
    private int clampToEdge(int lx, int lz, boolean xAxis) {
        double d = dist(lx, lz), k = d > 0 ? (R - 1) / d : 0;
        return (int) Math.round((xAxis ? lx : lz) * Math.min(1, k));
    }
    String treeKind(long x, long z) {
        int k = Math.floorMod(Rand.hash(x, z), 4);
        switch (culture) {
            case "jp": return k == 0 ? "sakura" : k == 1 ? "maple" : k == 2 ? "pine" : "cherry";
            case "cn": return k < 2 ? "pine" : k == 2 ? "ginkgo" : "oak";
            case "nordic": return k < 2 ? "birch" : k == 2 ? "pine" : "oak";
            default: return k < 2 ? "oak" : k == 2 ? "small" : "birch";
        }
    }

    private void furniture(Out o, int x, int z) {
        int lx = x - cx, lz = z - cz;
        double d = dist(lx, lz);
        if (d > R) return;
        if (d > edge()) {
            if (layout == Layout.RING && Math.abs(Math.hypot(lx, lz) - ring) <= 6) {
                double e = Math.abs(Math.hypot(lx, lz) - ring);
                if (Math.abs(e - 5) < 0.5 && Math.floorMod((int) Math.round(Math.atan2(lz, lx) * ring), 18) == 0 && Rand.hash(x, z) % 2 == 0) Parts.lamp(o, x, G, z);
                return;
            }
            if (d < R - 1 && d > edge() + 1 && Math.floorMod(Rand.hash(seed, x, z, 9), 37) == 0)
                Parts.tree(o, x, (int) Math.floor(column(lx, lz).h), z, new Rand(Rand.hash(seed, x, z, 3)), treeKind(x, z));
            return;
        }
        if (superAt(Math.floorDiv(lx, P), Math.floorDiv(lz, P)) != null) return;
        int kx = near(lx), kz = near(lz), hx = hw(kx), hz = hw(kz), dx = lx - kx * P, dz = lz - kz * P;
        boolean onV = dx >= -hx && dx < hx, onH = dz >= -hz && dz < hz;
        boolean old = oldTown(lx, lz);
        if (onV && onH) {
            int pv0 = dx + hx, ph0 = dz + hz;
            if (pv0 == 2 && ph0 == 2 && Math.floorMod(Rand.hash(seed, kx, kz, 41), hx == 8 && hz == 8 ? 2 : 5) == 0)
                o.npc(x, (int) Math.floor(column(lx, lz).h) + 1, z, old ? "soldier" : "police");
            // traffic lights at avenue crossings
            if (!old && hx == 8 && hz == 8 && layout != Layout.TERRAIN) {
                int pv = dx + hx, ph = dz + hz;
                if ((pv == 1 || pv == 14) && (ph == 1 || ph == 14) && !onExpressway(lx, lz)) {
                    Dir toward = pv == 1 ? Dir.W : Dir.E;
                    o.box(x, G + 1, z, x, G + 3, z, "minecraft:polished_blackstone_wall");
                    o.set(x, G + 4, z, Parts.trafficLight(toward));
                }
            }
            return;
        }
        if (!onV && !onH) return;
        int p = onV ? dx + hx : dz + hz, w = onV ? 2 * hx : 2 * hz, along = onV ? lz : lx;
        int e = onV ? (dz >= hz ? dz - hz : -hz - 1 - dz) : (dx >= hx ? dx - hx : -hx - 1 - dx);
        int y = (int) Math.floor(column(lx, lz).h);
        if (old) {
            if ((p == 0 || p == w - 1) && e > 3 && Math.floorMod(along, 14) == 7) { o.set(x, y + 1, z, "minecraft:spruce_fence"); o.set(x, y + 2, z, "minecraft:red_wool"); }
            return;
        }
        if ((p == 1 || p == w - 2) && e > 3 && Math.floorMod(along, 16) == 8) Parts.lamp(o, x, y, z);
        if (w == 16 && p == 7 && e > 8 && Math.floorMod(along, 10) == 5 && !onExpressway(lx, lz))
            Parts.tree(o, x, y, z, new Rand(Rand.hash(seed, x, z)), culture.equals("jp") ? "sakura" : "small");
    }

    // ------------------------------------------------------------------ elevated ring expressways
    int[] expressLines() {
        if (layout != Layout.SQUARE) return new int[0];
        if (culture.equals("cn")) return kOut - kIn >= 2 ? new int[]{kOut} : new int[0];
        return kOut - kIn >= 2 ? new int[]{kIn, kOut} : new int[]{kOut};
    }
    boolean onExpressway(int lx, int lz) {
        for (int k : expressLines()) {
            int L = k * P, h = hw(k);
            if (Math.abs(Math.abs(lx) - L) < h + 1 && Math.abs(lz) <= L + h) return true;
            if (Math.abs(Math.abs(lz) - L) < h + 1 && Math.abs(lx) <= L + h) return true;
        }
        return false;
    }
    private void expressway(Out o, int x, int z) {
        int lx = x - cx, lz = z - cz;
        for (int k : expressLines()) {
            int L = k * P, h = hw(k), w = 2 * h;
            for (int axis = 0; axis < 2; axis++) {
                int across = axis == 0 ? lx : lz, along = axis == 0 ? lz : lx;
                int s = Math.abs(across) - L;               // -h..h-1 inside the deck
                if (s < -h || s >= h || Math.abs(along) > L + h) continue;
                int p = (across >= 0 ? s : -s - 1) + h;   // 0..w-1
                int yd = G + 9;
                o.set(x, yd - 1, z, "minecraft:light_gray_concrete");
                String top = ASPHALT;
                if (p == 0 || p == w - 1) { top = "minecraft:light_gray_concrete"; o.set(x, yd + 1, z, "minecraft:light_gray_concrete"); }
                else if (w == 16 && (p == 7 || p == 8)) { top = "minecraft:light_gray_concrete"; o.set(x, yd + 1, z, "minecraft:smooth_stone_slab[type=bottom]"); }
                else if ((p == 4 || p == w - 5) && Math.floorMod(along, 8) < 4) top = "minecraft:white_concrete";
                o.set(x, yd, z, top);
                int ph = Math.floorMod(along, 24);
                if (ph == 12 && (p == h - 1 || p == h)) o.box(x, G + 1, z, x, yd - 2, z, "minecraft:light_gray_concrete");
                if (ph == 12 && p >= 2 && p <= w - 3) o.set(x, yd - 2, z, "minecraft:light_gray_concrete");
                if (w == 16 && p == 7 && Math.floorMod(along, 32) == 16) Parts.lamp(o, x, yd + 1, z);
                if (w != 16 && p == 0 && Math.floorMod(along, 32) == 16) Parts.lamp(o, x, yd + 1, z);
            }
        }
    }

    // ------------------------------------------------------------------ old-town wall with moat and gate towers (cn SQUARE)
    private void wall(Out o) {
        int L = kIn * P, h = hw(kIn), top = G + 12;
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int lx = x - cx, lz = z - cz;
            for (int axis = 0; axis < 2; axis++) {
                int across = axis == 0 ? lx : lz, along = axis == 0 ? lz : lx;
                int s = Math.abs(across) - L;
                if (s < -h || s >= h || Math.abs(along) > L + h) continue;
                boolean gate = Math.abs(along) <= 3;
                if (s <= -2) {                                         // wall body
                    if (gate) { o.air(x, G + 1, z, x, G + 7, z); o.box(x, G + 8, z, x, top, z, BRICK); }
                    else o.box(x, G + 1, z, x, top, z, BRICK);
                    if (s == -2 && (along & 1) == 0) o.set(x, top + 1, z, BRICK);       // crenels on the outer face
                    if (s == -h) o.set(x, top + 1, z, "minecraft:stone_brick_slab[type=bottom]");
                } else {                                                // moat
                    if (gate) { o.set(x, G, z, "minecraft:stone_bricks"); o.box(x, G - 3, z, x, G - 1, z, "minecraft:water"); }
                    else { o.air(x, G, z, x, G + 2, z); o.box(x, G - 3, z, x, G - 1, z, "minecraft:water"); o.set(x, G - 4, z, "minecraft:mud"); }
                }
            }
        }
        // gate towers on the four axes and corner towers
        int[][] at = {{0, L, 1}, {0, -L, 1}, {L, 0, 0}, {-L, 0, 0}};
        for (int[] g : at) {
            boolean alongX = g[2] == 1;           // wall runs along x at z = +-L
            int gx = cx + g[0], gz = cz + g[1];
            int hu = 13, hv = 5;
            int x0 = gx - (alongX ? hu : hv), x1 = gx + (alongX ? hu : hv), z0 = gz - (alongX ? hv : hu), z1 = gz + (alongX ? hv : hu);
            if (!o.touches(x0 - 6, z0 - 6, x1 + 6, z1 + 6)) continue;
            gateTower(o, x0, z0, x1, z1, top + 1);
            int ox = alongX ? 0 : (g[0] > 0 ? 10 : -10), oz = alongX ? (g[1] > 0 ? 10 : -10) : 0;
            o.npc(gx + ox + (alongX ? -2 : 0), G + 1, gz + oz + (alongX ? 0 : -2), "soldier");
            o.npc(gx + ox + (alongX ? 2 : 0), G + 1, gz + oz + (alongX ? 0 : 2), "soldier");
            o.npc(gx + (alongX ? hu + 3 : 0), top + 1, gz + (alongX ? 0 : hu + 3), "soldier");
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int gx = cx + sx * (L - 4), gz = cz + sz * (L - 4);
            if (!o.touches(gx - 12, gz - 12, gx + 12, gz + 12)) continue;
            o.box(gx - 5, top + 1, gz - 5, gx + 5, top + 6, gz + 5, "minecraft:red_concrete");
            o.box(gx - 6, top + 7, gz - 6, gx + 6, top + 7, gz + 6, "minecraft:dark_oak_planks");
            Parts.tileHip(o, gx - 8, gz - 8, gx + 8, gz + 8, top + 8, "gray");
        }
    }
    static void gateTower(Out o, int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            o.set(x, y - 1, z, "minecraft:dark_oak_planks");
            for (int yy = y; yy <= y + 7; yy++) {
                if (!edge) { o.set(x, yy, z, "minecraft:air"); continue; }
                boolean post = ((x - x0) % 3 == 0 && (z == z0 || z == z1)) || ((z - z0) % 3 == 0 && (x == x0 || x == x1));
                o.set(x, yy, z, post || yy == y + 7 ? "minecraft:red_concrete" : yy < y + 3 ? "minecraft:spruce_fence" : "minecraft:red_terracotta");
            }
        }
        Parts.tileHip(o, x0 - 3, z0 - 3, x1 + 3, z1 + 3, y + 8, "gray");
        o.box(x0 + 1, y + 11, z0 + 1, x1 - 1, y + 16, z1 - 1, "minecraft:red_concrete");
        o.box(x0 + 2, y + 11, z0 + 2, x1 - 2, y + 16, z1 - 2, "minecraft:air");
        Parts.tileHip(o, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y + 17, "gray");
    }

    // ------------------------------------------------------------------ blocks and lots
    private Lot lot(int lx0, int lz0, int lx1, int lz1, int y, Dir front) { return new Lot(cx + lx0, cz + lz0, cx + lx1, cz + lz1, y, front); }

    void block(Out o, int bi, int bj, java.util.Set<int[]> drawn) {
        int[] s = superAt(bi, bj);
        if (s != null) {
            if (drawn.contains(s)) return;
            drawn.add(s);
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            if (!o.touches(cx + rc[0] - 8, cz + rc[1] - 8, cx + rc[2] + 8, cz + rc[3] + 8)) return;
            int y = superY(s);
            Lot lot = lot(rc[0], rc[1], rc[2], rc[3], y, Dir.S);
            Rand r = new Rand(Rand.hash(seed, s[0], s[1], s[4]));
            switch (s[4]) {
                case CIVIC: Civic.cityHall(o, lot, r); break;
                case STADIUM: Civic.stadium(o, lot, r); break;
                case SENSOJI: Temple.sensoji(o, lot, r); break;
                case PALACE: China.palace(o, lot, r); break;
                case CHAPEL: Modern.chapel(o, lot, r); break;
                case CNTEMPLE: China.temple(o, lot, r); break;
                case DRUM: China.drumTower(o, lot, r); break;
                case GARDEN: China.garden(o, lot, r); break;
                default:
                    Civic.park(o, lot, r, !culture.equals("nordic"));
                    if (culture.equals("jp") || culture.equals("nordic")) {
                        int pw = Math.min(lot.w() - 4, 44), pd = Math.min(lot.d() - 4, 30);
                        Modern.timberPavilion(o, new Lot(lot.x1 - pw, lot.z1 - pd, lot.x1 - 2, lot.z1 - 2, y, Dir.S), r);
                    }
            }
            return;
        }
        int[] rc = interior(bi, bj, bi, bj);
        if (!o.touches(cx + rc[0] - 8, cz + rc[1] - 8, cx + rc[2] + 8, cz + rc[3] + 8)) return;
        double mx = (rc[0] + rc[2]) / 2.0, mz = (rc[1] + rc[3]) / 2.0;
        double d = dist(mx, mz) / edge();
        if (d > 1.02) return;
        int sec = (int) Math.floor((Math.atan2(mz, mx) + Math.PI) / (Math.PI * 2) * 8) & 7;
        String style = sector[sec];
        Rand r = new Rand(Rand.hash(seed, bi, bj));
        int y = blockY(bi, bj);
        int x0 = rc[0], z0 = rc[1], x1 = rc[2], z1 = rc[3], zm = (z0 + z1) / 2, xm = (x0 + x1) / 2;
        boolean full = inside(rc);
        boolean old = oldTown((int) mx, (int) mz);
        if (!full) {
            if (d < 1.0) rows(o, r, x0, z0, x1, z1, y, old ? "siheyuan" : style);
        } else if (old) {
            if (r.chance(0.08)) China.garden(o, lot(x0, z0, x1, z1, y, Dir.S), r);
            else rows(o, r, x0, z0, x1, z1, y, "siheyuan");
        } else switch (culture) {
            case "jp": jpBlock(o, r, d, style, x0, z0, x1, z1, y, bi, bj); break;
            case "nordic": nordicBlock(o, r, d, style, x0, z0, x1, z1, y, bi, bj); break;
            case "hk": hkBlock(o, r, d, style, x0, z0, x1, z1, y, bi, bj); break;
            default: cnBlock(o, r, d, style, x0, z0, x1, z1, y, bi, bj);
        }
        if (layout == Layout.TERRAIN) steps(o, bi, bj, rc, y);
    }

    private void towersOrPlaza(Out o, Rand r, double d, int x0, int z0, int x1, int z1, int y, double mult, String crown) {
        int zm = (z0 + z1) / 2;
        if (r.chance(0.1)) { Towers.plaza(o, lot(x0, z0, x1, z1, y, Dir.S), r); return; }
        int hmax = (int) ((70 + 150 * Math.pow(Math.max(0, 1 - d / 0.38), 1.3)) * mult);
        if (layout == Layout.TERRAIN) hmax = Math.min(hmax, 120);
        if (r.chance(0.5)) Towers.skyscraper(o, lot(x0, z0, x1, z1, y, r.chance(0.5) ? Dir.N : Dir.S), r, r.range(hmax * 3 / 5, hmax), crown);
        else {
            Towers.skyscraper(o, lot(x0, z0, x1, zm, y, Dir.N), new Rand(r.next()), r.range(hmax / 2, hmax), crown);
            Towers.skyscraper(o, lot(x0, zm + 1, x1, z1, y, Dir.S), new Rand(r.next()), r.range(hmax / 3, hmax * 4 / 5), crown);
        }
    }
    private void quads(Out o, Rand r, double d, int x0, int z0, int x1, int z1, int y, int bi, int bj) {
        int xm = (x0 + x1) / 2, zm = (z0 + z1) / 2;
        int fl = Math.max(3, (int) (r.range(4, 9) * (1.4 - d)));
        boolean avenue = Math.floorMod(bi, 3) == 0 || Math.floorMod(bj, 3) == 0;
        Lot[] q = {lot(x0, z0, xm, zm, y, Dir.N), lot(xm + 1, z0, x1, zm, y, Dir.N), lot(x0, zm + 1, xm, z1, y, Dir.S), lot(xm + 1, zm + 1, x1, z1, y, Dir.S)};
        for (int i = 0; i < 4; i++) {
            Rand ri = new Rand(r.next());
            if (i == 3 && ri.chance(0.25)) { Towers.konbini(o, q[i], ri); continue; }
            Towers.midrise(o, q[i], ri, fl + ri.range(-1, 2), ri.chance(0.4), avenue || ri.chance(0.3));
        }
    }
    private void jpBlock(Out o, Rand r, double d, String style, int x0, int z0, int x1, int z1, int y, int bi, int bj) {
        int zm = (z0 + z1) / 2;
        if (d < 0.36) { towersOrPlaza(o, r, d, x0, z0, x1, z1, y, 1.0, "spire"); return; }
        if (style.equals("villa") && d >= 0.5) {
            if (r.chance(0.5)) Houses.villa(o, lot(x0, z0, x1, z1, y, r.chance(0.5) ? Dir.N : Dir.S), r);
            else rows(o, r, x0, z0, x1, z1, y, "luxury");
            return;
        }
        if (r.chance(0.08)) { Civic.park(o, lot(x0, z0, x1, z1, y, Dir.S), r, true); return; }
        if (style.equals("kyoto")) { if (r.chance(0.08)) Civic.shrine(o, lot(x0, z0, x1, z1, y, Dir.S), r); else rows(o, r, x0, z0, x1, z1, y, r.chance(0.5) ? "machiya" : "jp"); return; }
        if (d < 0.62) {
            double k = r.d();
            if (k < 0.25) rows(o, r, x0, z0, x1, z1, y, "machiya");
            else if (k < 0.4) rows(o, r, x0, z0, x1, z1, y, "modern");
            else quads(o, r, d, x0, z0, x1, z1, y, bi, bj);
            return;
        }
        if (r.chance(0.05)) { Civic.shrine(o, lot(x0, z0, x1, z1, y, r.chance(0.5) ? Dir.N : Dir.S), r); return; }
        rows(o, r, x0, z0, x1, z1, y, r.chance(0.55) ? "modern" : "jp");
    }
    private void nordicBlock(Out o, Rand r, double d, String style, int x0, int z0, int x1, int z1, int y, int bi, int bj) {
        int zm = (z0 + z1) / 2;
        if (d < 0.3) { if (r.chance(0.35)) towersOrPlaza(o, r, d, x0, z0, x1, z1, y, 0.45, "flat"); else quads(o, r, d, x0, z0, x1, z1, y, bi, bj); return; }
        if (style.equals("villa") && d >= 0.5) { Houses.villa(o, lot(x0, z0, x1, z1, y, r.chance(0.5) ? Dir.N : Dir.S), r); return; }
        if (r.chance(0.08)) { Civic.park(o, lot(x0, z0, x1, z1, y, Dir.S), r, false); return; }
        if (d < 0.62 && r.chance(0.6)) {
            Houses.nordicRow(o, lot(x0, z0, x1, zm, y, Dir.N), new Rand(r.next()));
            Houses.nordicRow(o, lot(x0, zm + 1, x1, z1, y, Dir.S), new Rand(r.next()));
            return;
        }
        rows(o, r, x0, z0, x1, z1, y, r.chance(0.3) ? "modern" : "nordic");
    }
    private void hkBlock(Out o, Rand r, double d, String style, int x0, int z0, int x1, int z1, int y, int bi, int bj) {
        int zm = (z0 + z1) / 2;
        if (d < 0.32) { if (r.chance(0.7)) towersOrPlaza(o, r, d, x0, z0, x1, z1, y, 1.35, "flat"); else HongKong.estate(o, lot(x0, z0, x1, z1, y, Dir.S), r, r.range(110, 160)); return; }
        if (style.equals("villa") && d >= 0.55) { rows(o, r, x0, z0, x1, z1, y, "luxury"); return; }
        double k = r.d();
        if (k < 0.07) { Civic.park(o, lot(x0, z0, x1, z1, y, Dir.S), r, false); return; }
        if (k < 0.42) { HongKong.estate(o, lot(x0, z0, x1, z1, y, Dir.S), r, (int) (r.range(80, 140) * (1.2 - d * 0.5))); return; }
        if (k < 0.55) { HongKong.rainbow(o, lot(x0, z0, x1, z1, y, Dir.S), r); return; }
        HongKong.tongLau(o, lot(x0, z0, x1, zm, y, Dir.N), new Rand(r.next()));
        HongKong.tongLau(o, lot(x0, zm + 1, x1, z1, y, Dir.S), new Rand(r.next()));
    }
    private void cnBlock(Out o, Rand r, double d, String style, int x0, int z0, int x1, int z1, int y, int bi, int bj) {
        if (layout == Layout.TERRAIN) {                     // terraced old city
            if (r.chance(0.07)) China.garden(o, lot(x0, z0, x1, z1, y, Dir.S), r);
            else rows(o, r, x0, z0, x1, z1, y, "siheyuan");
            return;
        }
        if (d < 0.75) { towersOrPlaza(o, r, Math.max(0, d - 0.4), x0, z0, x1, z1, y, 1.1, "pagoda"); return; }
        if (r.chance(0.1)) { China.garden(o, lot(x0, z0, x1, z1, y, Dir.S), r); return; }
        if (r.chance(0.4)) { HongKong.estate(o, lot(x0, z0, x1, z1, y, Dir.S), r, r.range(60, 100)); return; }
        quads(o, r, d, x0, z0, x1, z1, y, bi, bj);
    }

    /** two rows of lots (north row faces the north street, south row the south street) */
    void rows(Out o, Rand r, int x0, int z0, int x1, int z1, int y, String kind) {
        int zm = (z0 + z1) / 2;
        int wmin = 12, wmax = 16;
        if (kind.equals("machiya")) { wmin = 7; wmax = 9; }
        if (kind.equals("siheyuan")) { wmin = 18; wmax = 22; }
        if (kind.equals("modern") || kind.equals("luxury")) { wmin = 17; wmax = 22; }
        for (int row = 0; row < 2; row++) {
            int a = x0;
            while (a <= x1) {
                int w = r.range(wmin, wmax);
                int b = Math.min(x1, a + w - 1);
                if (x1 - b < wmin) b = x1;
                Lot lot = row == 0 ? lot(a, z0, b, zm, y, Dir.N) : lot(a, zm + 1, b, z1, y, Dir.S);
                Rand ri = new Rand(r.next());
                if (!inside(new int[]{lot.x0 - cx, lot.z0 - cz, lot.x1 - cx, lot.z1 - cz})) { a = b + 1; continue; }
                String k = kind.equals("mixed") ? (ri.chance(0.5) ? "jp" : "nordic") : kind;
                switch (k) {
                    case "machiya": Houses.machiya(o, lot, ri); break;
                    case "siheyuan": China.siheyuan(o, lot, ri); break;
                    case "nordic": if (ri.chance(0.8)) Houses.nordic(o, lot, ri); else Modern.stackedMetal(o, lot, ri); break;
                    case "modern": {
                        int m = ri.nextInt(4);
                        if (m == 0) Modern.darkMonolith(o, lot, ri); else if (m == 1) Modern.stackedMetal(o, lot, ri);
                        else if (m == 2) Modern.gridHouse(o, lot, ri); else Modern.whiteTerrace(o, lot, ri);
                        break;
                    }
                    case "luxury": if (ri.chance(0.6)) Modern.whiteTerrace(o, lot, ri); else Modern.darkMonolith(o, lot, ri); break;
                    default:
                        if (lot.w() < 11) Houses.machiya(o, lot, ri);
                        else if (ri.chance(0.05) && (a == x0 || b == x1)) Towers.konbini(o, lot, ri);
                        else Houses.japanese(o, lot, ri);
                }
                a = b + 1;
            }
        }
    }

    /** TERRAIN: stair flights from the street up (or down) into the middle of each block side */
    private void steps(Out o, int bi, int bj, int[] rc, int y) {
        int[][] sides = {{(rc[0] + rc[2]) / 2, rc[1], 0, 1}, {(rc[0] + rc[2]) / 2, rc[3], 0, -1}, {rc[0], (rc[1] + rc[3]) / 2, 1, 0}, {rc[2], (rc[1] + rc[3]) / 2, -1, 0}};
        for (int[] sd : sides) {
            int lx = sd[0], lz = sd[1], ix = sd[2], iz = sd[3];
            int sy = (int) Math.floor(column(lx - ix * 2, lz - iz * 2).h);
            int diff = y - sy;
            if (diff == 0 || Math.abs(diff) > 14) continue;
            Dir inward = ix == 1 ? Dir.E : ix == -1 ? Dir.W : iz == 1 ? Dir.S : Dir.N;
            int n = Math.abs(diff);
            for (int k = 0; k < n; k++) for (int wdt = -1; wdt <= 1; wdt++) {
                int x = cx + lx + ix * k + (iz != 0 ? wdt : 0), z = cz + lz + iz * k + (ix != 0 ? wdt : 0);
                if (diff > 0) {
                    int yy = sy + 1 + k;
                    o.set(x, yy, z, "minecraft:stone_brick_stairs[facing=" + inward.id + "]");
                    o.air(x, yy + 1, z, x, yy + 4, z);
                } else {
                    int yy = sy - k;
                    o.box(x, y + 1, z, x, yy - 1, z, fillMat());
                    o.set(x, yy, z, "minecraft:stone_brick_stairs[facing=" + inward.opp().id + "]");
                    o.air(x, yy + 1, z, x, yy + 4, z);
                }
            }
        }
    }
}
