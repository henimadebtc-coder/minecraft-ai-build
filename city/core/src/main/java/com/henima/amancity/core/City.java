package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.List;

/** One city. Three layouts:
 *  The edge of town is irregular (see Outline): dist() says how far out a place is, R being the last block of town.
 *  RING    - street grid inside a ring road that follows the edge of town, green belt;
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
    final Outline out; private int riverP, riverN;       // riverP/N: where the river leaves town
    final int kOut, kIn;                     // SQUARE: expressway lines (and wall line for cn), 0 = none
    final int[][] node;                      // TERRAIN: terrace heights at street crossings
    final int nOff;
    final String[] sector = new String[8];
    final List<int[]> supers = new ArrayList<>();     // {bi0, bj0, bi1, bj1, kind}
    // irregular street grid, river, boulevard, sub-centres
    final int[] px = new int[66], pz = new int[66];                 // position of street line k (index k + 32) on each axis
    final boolean river, riverX; static final int RW = 13; private double rc0, ra1, rw1, rp1, ra2, rw2, rp2;
    final boolean diag; private double dgx, dgz, dux, duz, dlen;
    final List<double[]> centres = new ArrayList<>();               // {x, z, weight}
    final Metro metro;
    static final int TVTOWER = 9, FUNFAIR = 10;
    static final int CIVIC = 0, STADIUM = 1, PARK = 2, SENSOJI = 3, PALACE = 4, CHAPEL = 5, CNTEMPLE = 6, DRUM = 7, GARDEN = 8, FOODBANK = 11, MARKET = 12, FARM = 13;

    public City(int cx, int cz, int R, int G, long seed, String culture, Layout layout, Sampler smp) {
        this.cx = cx; this.cz = cz; this.R = R; this.G = G; this.seed = seed; this.culture = culture; this.layout = layout;
        ring = R - 14;
        Rand r = new Rand(Rand.hash(seed, 77));
        for (int i = 0; i < 66; i++) px[i] = pz[i] = (i - 32) * P;
        for (int i = 0; i < 8; i++) sector[i] = culture;
        if (!culture.equals("cn")) sector[r.nextInt(8)] = "villa";
        if (culture.equals("jp") && r.chance(0.5)) sector[r.nextInt(8)] = "kyoto";
        if (layout == Layout.SQUARE) {
            boolean cn = culture.equals("cn");
            kOut = Math.max(3, (int) Math.round(R * (cn ? .68 : .46) / P));
            kIn = cn ? Math.max(2, (kOut + 1) / 2) : Math.max(2, kOut / 2);
        } else { kOut = 0; kIn = 0; }
        if (layout == Layout.TERRAIN) {
            int n = (int) (R * 1.28 + BLEND) / P + 3;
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
        out = new Outline(Rand.hash(seed, 500), R, G, layout == Layout.TERRAIN, layout == Layout.SQUARE ? kOut * P + 14 : 0, smp, cx, cz);
        // river and boulevard first: landmarks keep clear of them
        boolean flat = layout != Layout.TERRAIN && !(culture.equals("cn") && layout == Layout.SQUARE);
        river = flat && R >= 270 && r.chance(.85); riverX = r.chance(.5);
        int rs = r.chance(.5) ? 1 : -1;
        ra1 = r.range(14, 24); rw1 = r.range(95, 130); rp1 = r.d() * 6.28; ra2 = r.range(4, 9); rw2 = r.range(38, 52); rp2 = r.d() * 6.28;
        rc0 = rs * r.range(56 + 34 + (int) (ra1 + ra2), Math.max(150, (int) (R * .52)));
        diag = flat && r.chance(.75);
        for (int s = -1; s <= 1; s += 2) { int t = 0; while (t < R * 1.3 && dist(riverX ? s * t : riverC(s * t), riverX ? riverC(s * t) : s * t) < R - 14) t += 2; if (s > 0) riverP = t; else riverN = t; }
        {   // from the civic square to the edge, on the side away from the river
            double q = riverX ? (rs > 0 ? -1 : 1) : (r.chance(.5) ? 1 : -1), w = riverX ? (r.chance(.5) ? 1 : -1) : (rs > 0 ? -1 : 1), an = Math.toRadians(r.range(33, 57));
            dux = Math.cos(an) * w; duz = Math.sin(an) * q; dgx = 52 * w; dgz = 52 * q;
            double len = 0; while (len < R * 1.3 && dist(dgx + dux * (len + 4), dgz + duz * (len + 4)) < edge() - 12) len += 4; dlen = len;
        }
        centres.add(new double[]{0, 0, 1});
        int subs = flat || culture.equals("cn") ? r.range(1, 2) : 0;
        for (int i = 0; i < subs; i++) { double an = r.d() * 6.28, rr = R * (.55 + .12 * r.d()); if (dist(Math.cos(an) * rr, Math.sin(an) * rr) < edge() - 40) centres.add(new double[]{Math.cos(an) * rr, Math.sin(an) * rr, .55}); }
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
        place(FOODBANK, 1, 1, .24, a + .5); place(TVTOWER, 1, 1, .42, a + 5.0); place(MARKET, 1, 1, .42, a + 3.3); place(FARM, 1, 1, .52, a + 1.9); place(FOODBANK, 1, 1, .62, a + 3.8);
        if (!culture.equals("cn") || layout != Layout.TERRAIN) place(FUNFAIR, 2, 1, .7, a + 2.9);
        // bend the grid: every line that no landmark, wall or expressway depends on moves a little
        if (layout != Layout.TERRAIN) for (int ax = 0; ax < 2; ax++) for (int k = -30; k <= 30; k++) {
            boolean fixed = Math.abs(k) == kOut && kOut > 0 || Math.abs(k) == kIn && kIn > 0 || kOut > 0 && (Math.abs(k) == kOut - 1 || Math.abs(k) == kIn - 1);
            for (int[] u : supers) fixed |= k >= u[ax] && k <= u[ax + 2] + 1;
            if (!fixed) (ax == 0 ? px : pz)[k + 32] += (int) Math.floorMod(Rand.hash(seed, 88, ax, k), 15) - 7;
        }
        if (layout == Layout.TERRAIN) metro = null;
        else if (culture.equals("cn") && layout == Layout.SQUARE) { int k = Math.floorDiv(kIn, 3) * 3 + 3; metro = k < kOut + 1 && k > kIn ? new Metro(this, r.chance(.5) ? k : -k, r.chance(.5) ? k : -k) : null; }
        else {      // the avenue nearest to the centre on each axis that the river does not swallow
            int m1 = 3, m2 = 3; if (river) { if (riverX) m2 = rs > 0 ? -3 : 3; else m1 = rs > 0 ? -3 : 3; }
            if (!river || riverX) m1 = r.chance(.5) ? 3 : -3; if (!river || !riverX) m2 = r.chance(.5) ? 3 : -3;
            metro = new Metro(this, m1, m2);
        }
    }

    // ------------------------------------------------------------------ grid, river, boulevard geometry (local coordinates)
    int line(int k, boolean xAxis) { return (xAxis ? px : pz)[Math.max(0, Math.min(65, k + 32))]; }
    /** index of the block that holds coordinate l */
    int blk(int l, boolean xAxis) { int k = Math.floorDiv(l, P); while (l < line(k, xAxis)) k--; while (l >= line(k + 1, xAxis)) k++; return k; }
    int near(int l, boolean xAxis) { int k = blk(l, xAxis); return l - line(k, xAxis) < line(k + 1, xAxis) - l ? k : k + 1; }
    double riverC(double t) { return rc0 + ra1 * Math.sin(t / rw1 + rp1) + ra2 * Math.sin(t / rw2 + rp2); }
    /** signed offset from mid-river */
    double riverT(int lx, int lz) {
        double t = riverX ? lx : lz, a = riverX ? lz : lx, sl = ra1 / rw1 * Math.cos(t / rw1 + rp1) + ra2 / rw2 * Math.cos(t / rw2 + rp2);
        return (a - riverC(t)) / Math.sqrt(1 + sl * sl);
    }
    int riverEnd(double t) { return t > 0 ? riverP : riverN; }
    double lakeSD(double lx, double lz) { double t = riverX ? lx : lz, a = riverX ? lz : lx, e = t > 0 ? riverP : -riverN; return Math.hypot((t - e) * 1.15, a - riverC(e)) - 25; }
    /** distance to the water's edge: negative on the water */
    double riverSD(int lx, int lz) {
        if (!river) return 999;
        double al = riverX ? lx : lz, t = Math.abs(al), d = Math.abs(riverT(lx, lz)) - RW;
        if (t > riverEnd(al)) d = Math.max(d, t - riverEnd(al));
        return Math.min(d, lakeSD(lx, lz));
    }
    static final int DHW = 9;
    /** distance to the edge of the diagonal boulevard: negative on it */
    double diagSD(int lx, int lz) {
        if (!diag) return 999;
        double x = lx - dgx, z = lz - dgz, t = Math.max(0, Math.min(dlen, x * dux + z * duz));
        return Math.hypot(x - dux * t, z - duz * t) - DHW;
    }
    double diagAlong(int lx, int lz) { return (lx - dgx) * dux + (lz - dgz) * duz; }
    double diagAcross(int lx, int lz) { return -(lx - dgx) * duz + (lz - dgz) * dux; }
    boolean leftHand() { return culture.equals("jp") || culture.equals("hk"); }
    boolean isExpress(int k) { for (int e : expressLines()) if (Math.abs(k) == e) return true; return false; }
    /** does street line k (running across the river) have a bridge? */
    boolean bridged(int k) { return hw(k) == 8 || Math.floorMod(Rand.hash(seed, 61, k), 100) < 45; }
    int bridgeType(int k) { int t = (int) Math.floorMod(Rand.hash(seed, 62, k), 3); return hw(k) == 8 ? (t == 2 ? 1 : t) : 2; }
    /** is this side-street segment a pedestrian shopping street? */
    boolean ped(boolean v, int k, int j) {
        if (node != null || hw(k) == 8) return false;
        int L = line(k, v), m = (line(j, !v) + line(j + 1, !v)) / 2; double e = eff(v ? L : m, v ? m : L);
        return e > .2 && e < .52 && Math.floorMod(Rand.hash(seed, 63, v ? 1 : 0, k, j), 100) < 24;
    }
    /** 0 at a centre, 1 at the edge of town; sub-centres pull it down around them */
    double eff(double lx, double lz) {
        double b = 9;
        for (double[] q : centres) b = Math.min(b, (q[2] == 1 ? radial(lx, lz) / edge() : .16 + Math.hypot(lx - q[0], lz - q[1]) / edge() * 1.7));
        return b;
    }
    /** ramps climb from the avenues at +-3 to the elevated rings; returns {position across, steps from the foot} or null */
    int[] rampAt(int lx, int lz) {
        for (int k : expressLines()) {
            int foot = k * P - hw(k) - Street.RAMP - 1;
            for (int ax = 0; ax < 2; ax++) {
                int al = ax == 0 ? lz : lx, ac = ax == 0 ? lx : lz, i = Math.abs(al) - foot;
                if (i < 0 || i > Street.RAMP) continue;
                for (int m : rampAves(k)) {
                    int L = line(m, ax == 0), p = ac - L + 8;
                    if (p < 0 || p > 15) continue;
                    int mid = (al > 0 ? 1 : -1) * (foot + 18), qx = ax == 0 ? L : mid, qz = ax == 0 ? mid : L; boolean free = true;
                    for (int s = -1; s <= 1; s += 2) free &= superAt(blk(ax == 0 ? L + s * 14 : mid, true), blk(ax == 0 ? mid : L + s * 14, false)) == null;
                    for (int s = -20; s <= 20; s += 10) free &= riverSD(ax == 0 ? L : mid + s, ax == 0 ? mid + s : L) > 12 && diagSD(ax == 0 ? L : mid + s, ax == 0 ? mid + s : L) > 9;
                    if (free) return new int[]{p, i, ax};
                }
            }
        }
        return null;
    }
    /** the avenues that get ramps up to ring k: the inner ring is met by the central avenue, the outer one by those at +-3 */
    static int[] rampAves(int k) { return k <= 3 ? new int[]{0} : new int[]{-3, 3}; }
    boolean onRamp(int lx, int lz) { return rampAt(lx, lz) != null; }
    /** distance from public space inside the block with interior rc */
    double landSD(int[] rc, int lx, int lz) {
        double s = Math.min(Math.min(lx - rc[0], rc[2] - lx), Math.min(lz - rc[1], rc[3] - lz));
        if (river) s = Math.min(s, riverSD(lx, lz) - 7.5);
        if (diag) s = Math.min(s, diagSD(lx, lz) - .5);
        return Math.min(s, edge() - 2 - dist(lx, lz));
    }
    /** 0 whole, 1 cut by river, boulevard or the edge of town, 2 almost nothing left */
    int cut(int[] rc) {
        int in = 0, n = 0; boolean c = false;
        for (int x = rc[0]; x <= rc[2]; x += Math.max(1, (rc[2] - rc[0]) / 8)) for (int z = rc[1]; z <= rc[3]; z += Math.max(1, (rc[3] - rc[1]) / 8)) {
            n++; if (riverSD(x, z) < 7.5 || diagSD(x, z) < .5) c = true; if (landSD(rc, x, z) > 5) in++;
        }
        return !c ? 0 : in < 5 ? 2 : 1;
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
        int[] rr = interior(s[0], s[1], s[2], s[3]);
        for (int x = rr[0]; x <= rr[2]; x += 6) for (int z = rr[1]; z <= rr[3]; z += 6) if (riverSD(x, z) < 11 || diagSD(x, z) < 3) return false;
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
    int[] interior(int bi0, int bj0, int bi1, int bj1) {
        return new int[]{line(bi0, true) + hw(bi0), line(bj0, false) + hw(bj0), line(bi1 + 1, true) - hw(bi1 + 1) - 1, line(bj1 + 1, false) - hw(bj1 + 1) - 1};
    }
    /** R minus the distance to the edge of town */
    public double dist(double lx, double lz) { return R - out.at(lx, lz); }
    /** plain distance from the centre */
    double radial(double lx, double lz) { return layout == Layout.SQUARE ? Math.max(Math.abs(lx), Math.abs(lz)) : Math.hypot(lx, lz); }
    /** farthest built-up place from the centre */
    public int extent() { return Math.max(Math.max(-out.x0, out.x1), Math.max(-out.z0, out.z1)); }
    /** the edge of the built-up area (streets stop here) */
    double edge() { return layout == Layout.RING ? ring - 6 : R - 8; }
    boolean inside(int[] rc) {
        double lim = edge() - 3;
        int nx = 1 + (rc[2] - rc[0]) / 24, nz = 1 + (rc[3] - rc[1]) / 24;
        for (int i = 0; i <= nx; i++) for (int j = 0; j <= nz; j++) if (dist(rc[0] + (rc[2] - rc[0]) * i / nx, rc[1] + (rc[3] - rc[1]) * j / nz) >= lim) return false;
        return true;
    }
    int[] superAt(int bi, int bj) {
        for (int[] s : supers) if (bi >= s[0] && bi <= s[2] && bj >= s[1] && bj <= s[3]) return s;
        return null;
    }
    public boolean covers(int minX, int minZ, int maxX, int maxZ) {
        int ex = BLEND + (river ? 34 : 4);
        return maxX >= cx + out.x0 - ex && minX <= cx + out.x1 + ex && maxZ >= cz + out.z0 - ex && minZ <= cz + out.z1 + ex;
    }
    /** for previews: what this city has */
    public String features() { return (river ? "river " + (riverX ? "x " : "z ") + (int) rc0 : "no river") + (diag ? ", boulevard " + (int) (dux * 100) + "/" + (int) (duz * 100) : "") + (metro != null ? ", metro x=" + line(metro.kx, true) + " z=" + line(metro.kz, false) : "") + ", centres " + centres.size(); }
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
        int j0 = blk(along, !vertical), s = along - line(j0, !vertical), h0 = hw(j0), h1 = hw(j0 + 1);
        double t = Math.max(0, Math.min(1, (s - h0) / (double) (line(j0 + 1, !vertical) - line(j0, !vertical) - h0 - h1)));
        double a = vertical ? nodeY(k, j0) : nodeY(j0, k), b = vertical ? nodeY(k, j0 + 1) : nodeY(j0 + 1, k);
        return a + (b - a) * t;
    }
    /** TERRAIN, outside the streets: the terraces smoothed into a hillside */
    double landY(int lx, int lz) {
        int i = blk(lx, true), j = blk(lz, false); double u = (lx - line(i, true)) / (double) (line(i + 1, true) - line(i, true)), v = (lz - line(j, false)) / (double) (line(j + 1, false) - line(j, false));
        return (nodeY(i, j) * (1 - u) + nodeY(i + 1, j) * u) * (1 - v) + (nodeY(i, j + 1) * (1 - u) + nodeY(i + 1, j + 1) * u) * v;
    }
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
        if (layout == Layout.TERRAIN) c.h = d > edge() ? landY(lx, lz) : blockY(blk(lx, true), blk(lz, false));
        if (d > edge()) {
            if (layout == Layout.RING && Math.abs(dist(lx, lz) - ring) <= 6) {
                double e = Math.abs(dist(lx, lz) - ring);
                c.kind = 4;
                c.top = e > 4 ? (e > 5 ? WALK : CURB) : e < 0.5 && Math.floorMod((int) (Math.atan2(lz, lx) * ring), 8) < 4 ? "minecraft:yellow_concrete" : ASPHALT;
            }
            return c;
        }
        int bi = blk(lx, true), bj = blk(lz, false);
        int[] s = superAt(bi, bj);
        if (s != null) {
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            if (lx >= rc[0] && lx <= rc[2] && lz >= rc[1] && lz <= rc[3]) { c.kind = 3; c.h = superY(s); c.top = "minecraft:polished_andesite"; return c; }
        }
        int kx = near(lx, true), kz = near(lz, false);
        int hx = hw(kx), hz = hw(kz), dx = lx - line(kx, true), dz = lz - line(kz, false);
        boolean onV = dx >= -hx && dx < hx, onH = dz >= -hz && dz < hz;
        boolean old = oldTown(lx, lz);
        if (river && riverSD(lx, lz) < 7) {                       // the river and its banks; only bridges carry streets across
            int k = riverX ? kx : kz; boolean across = riverX ? onV : onH;
            if (!(across && bridged(k) && Math.abs(line(k, riverX)) < riverEnd(line(k, riverX)) - 34)) { c.kind = 5; return c; }
            c.kind = 6; int w = 2 * hw(k), p = (riverX ? dx : dz) + hw(k); c.top = road(p, w, riverX ? lz : lx, 99); if (w == 16 && (p == 7 || p == 8)) c.top = "minecraft:yellow_concrete"; return c;
        }
        if (diag && diagSD(lx, lz) < 0) {                         // boulevard: pavements, two lanes each way, tram tracks on grass
            double ac = Math.abs(diagAcross(lx, lz)); int al = (int) Math.floor(diagAlong(lx, lz));
            c.kind = 7;
            c.top = onV || onH ? (onV && Math.min(dx + hx, hx - 1 - dx) < 3 && onH && Math.min(dz + hz, hz - 1 - dz) < 3 ? WALK : ASPHALT) : ac > 6.6 ? (((lx + lz) & 1) == 0 ? "minecraft:bricks" : "minecraft:stone_bricks") : ac > 5.6 ? CURB : ac > 2.2 ? (ac > 3.8 && ac < 4.4 && Math.floorMod(al, 8) < 4 ? "minecraft:white_concrete" : ASPHALT) : "minecraft:grass_block";
            return c;
        }
        if (onV != onH && ped(onV, onV ? kx : kz, onV ? blk(lz, false) : blk(lx, true))) {
            c.kind = 1; int p = onV ? dx + hx : dz + hz, q = onV ? lz : lx;
            c.top = p == 0 || p == 9 ? "minecraft:polished_andesite" : old && (Math.floorMod(q + p, 6) == 0 || Math.floorMod(q - p, 6) == 0) ? BRICK : Math.floorMod(q + p, 6) == 0 || Math.floorMod(q - p, 6) == 0 ? "minecraft:smooth_quartz" : old ? "minecraft:stone_bricks" : culture.equals("jp") ? "minecraft:polished_granite" : "minecraft:bricks"; return c;
        }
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
        c.top = inside(rc) ? (old ? BRICK : WALK) : "minecraft:grass_block";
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
            double lk = river ? lakeSD(lx, lz) : 999;
            if (d > R + BLEND && lk > BLEND + 3) continue;
            int g = o.ground(x, z);
            if (river && (d <= R && riverSD(lx, lz) < 7 || lk < 7)) { bank(o, x, z, lx, lz, g); continue; }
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
                double t = Math.max(0, Math.min(1, Math.min(d - R, lk - 6) / BLEND)), s = t * t * (3 - 2 * t);
                double edgeH = layout == Layout.TERRAIN ? landY(lx, lz) : G;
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
        int bi0 = blk(o.minX - cx - 8, true), bi1 = blk(o.maxX - cx + 8, true);
        int bj0 = blk(o.minZ - cz - 8, false), bj1 = blk(o.maxZ - cz + 8, false);
        java.util.Set<int[]> drawn = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int bi = bi0; bi <= bi1; bi++) for (int bj = bj0; bj <= bj1; bj++) block(o, bi, bj, drawn);
        // 5) traffic, arcades, footbridges, boats; the underground last, so its stairs stay open
        Street.draw(this, o);
        if (metro != null) metro.draw(o);
    }

    /** river bed, quay walls, promenade, and the bridge deck where a street crosses */
    private void bank(Out o, int x, int z, int lx, int lz, int g) {
        double sd = riverSD(lx, lz), rt = riverT(lx, lz); int al = riverX ? lx : lz; boolean lake = lakeSD(lx, lz) < 1, city = dist(lx, lz) <= edge();
        Col c = city ? column(lx, lz) : null; boolean deck = c != null && c.kind == 6;
        o.clearAbove(x, z, G - 9, true);
        if (g < G - 10) o.box(x, g + 1, z, x, G - 10, z, "minecraft:stone");
        o.set(x, G - 9, z, "minecraft:gravel");
        String wall = culture.equals("cn") ? BRICK : culture.equals("nordic") ? "minecraft:cobblestone" : "minecraft:stone_bricks";
        boolean quay = !lake && rt > 0 && sd >= -4 && sd < 0 && Math.abs(al) < riverEnd(al) - 30; int m = Math.floorMod(al, 56);
        if (sd < 0) {
            if (quay && !deck) {                                   // low quay one block above the water, with steps down from the street
                o.box(x, G - 9, z, x, G - 4, z, wall); o.set(x, G - 3, z, sd < -3 ? "minecraft:polished_andesite" : "minecraft:stone_bricks");
                if (sd >= -1 && m >= 20 && m < 23) { int y = G - (m - 20); o.box(x, G - 3, z, x, y - 1, z, wall); o.set(x, y, z, "minecraft:stone_brick_stairs[facing=" + (riverX ? "west" : "north") + "]"); }
                if (sd >= -1 && m == 19) o.box(x, G - 3, z, x, G, z, wall);
                if (sd < -3 && m % 14 == 5) { o.set(x, G - 2, z, "minecraft:stone_brick_wall"); o.set(x, G - 1, z, "minecraft:lantern[hanging=false]"); }
            } else o.box(x, G - 8, z, x, G - 4, z, "minecraft:water");
        } else {
            o.box(x, G - 9, z, x, G - 1, z, wall);
            String top = sd < 1 ? CURB : sd < 6 ? (((lx / 2 + lz / 2) & 1) == 0 ? "minecraft:smooth_stone" : "minecraft:stone_bricks") : "minecraft:grass_block";
            o.set(x, G, z, top);
            if (!deck) {
                if (sd < 1 && !(rt > 0 && !lake && m == 19)) o.set(x, G + 1, z, m % 8 == 0 ? "minecraft:andesite_wall" : "minecraft:iron_bars[" + (riverX ? "east=true,west=true" : "north=true,south=true") + "]");
                if (sd >= 4 && sd < 5 && m % 9 == 4) o.set(x, G + 1, z, "minecraft:spruce_stairs[facing=" + (riverX ? (rt > 0 ? "south" : "north") : (rt > 0 ? "east" : "west")) + "]");
                if (sd >= 1 && sd < 2 && m % 14 == 7) Parts.lamp(o, x, G, z);
                if (sd >= 3 && sd < 4 && m == 40 && Math.floorMod(Rand.hash(seed, al, 5), 3) > 0) o.npc(x, G + 1, z, "resident");
            }
        }
        double rd = layout == Layout.RING ? dist(lx, lz) - ring : 99;
        if (Math.abs(rd) <= 6) {                                   // the ring road crosses the river mouth on a low bridge
            double e = Math.abs(rd);
            o.set(x, G, z, e > 5 ? WALK : e > 4 ? CURB : e < .5 && Math.floorMod((int) (Math.atan2(lz, lx) * ring), 8) < 4 ? "minecraft:yellow_concrete" : ASPHALT); o.set(x, G - 1, z, "minecraft:light_gray_concrete");
            o.set(x, G + 1, z, e > 5 && sd < 1 ? "minecraft:stone_brick_wall" : Parts.AIR);
            if (sd < 0 && Math.floorMod((int) Math.round(rt), 8) == 4 && e < 5) o.box(x, G - 9, z, x, G - 2, z, wall);
        }
        if (deck) {
            o.set(x, G, z, c.top); int k = riverX ? near(lx, true) : near(lz, false), p = (riverX ? lx - line(k, true) : lz - line(k, false)) + hw(k);
            Street.bridge(this, o, x, z, p, 2 * hw(k), rt, bridgeType(k), riverX);
        }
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
            if (layout == Layout.RING && Math.abs(dist(lx, lz) - ring) <= 6) {
                double e = Math.abs(dist(lx, lz) - ring);
                if (Math.abs(e - 5) < 0.5 && Math.floorMod((int) Math.round(Math.atan2(lz, lx) * ring), 18) == 0 && Rand.hash(x, z) % 2 == 0) Parts.lamp(o, x, G, z);
                return;
            }
            if (d < R - 1 && d > edge() + 1 && Math.floorMod(Rand.hash(seed, x, z, 9), 37) == 0)
                Parts.tree(o, x, (int) Math.floor(column(lx, lz).h), z, new Rand(Rand.hash(seed, x, z, 3)), treeKind(x, z));
            return;
        }
        if (superAt(blk(lx, true), blk(lz, false)) != null) return;
        int kx = near(lx, true), kz = near(lz, false), hx = hw(kx), hz = hw(kz), dx = lx - line(kx, true), dz = lz - line(kz, false);
        boolean onV = dx >= -hx && dx < hx, onH = dz >= -hz && dz < hz;
        boolean old = oldTown(lx, lz);
        if (river && riverSD(lx, lz) < 7.5) {                      // trees along the promenade
            if (riverSD(lx, lz) >= 6 && Math.floorMod(riverX ? lx : lz, 9) == 0 && !(riverX ? onV : onH)) Parts.tree(o, x, G, z, new Rand(Rand.hash(seed, x, z)), culture.equals("jp") ? "sakura" : culture.equals("cn") ? "ginkgo" : "birch");
            return;
        }
        if (diag && diagSD(lx, lz) < 0) {                          // avenue trees, lamps and tram rails on the boulevard
            if (onV || onH) return;
            double ac = diagAcross(lx, lz); int al = (int) Math.floor(diagAlong(lx, lz));
            if (Math.abs(Math.abs(ac) - 7.6) < .5 && Math.floorMod(al, 9) == 0 && Math.floorMod(lx, 2) == 0) Parts.tree(o, x, G, z, new Rand(Rand.hash(seed, x, z)), culture.equals("jp") ? "sakura" : "ginkgo");
            else if (Math.abs(Math.abs(ac) - 5.9) < .4 && Math.floorMod(al, 18) == 4 && Math.floorMod(lx, 2) == 0) Parts.lamp(o, x, G, z);
            return;
        }
        if (onV != onH && ped(onV, onV ? kx : kz, onV ? blk(lz, false) : blk(lx, true))) return;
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
        if (w == 16 && p == 7 && e > 8 && Math.floorMod(along, 10) == 5 && !onExpressway(lx, lz) && !onRamp(lx, lz))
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
        int[] rp = Math.max(Math.abs(lx), Math.abs(lz)) > 100 ? rampAt(lx, lz) : null;
        if (rp != null) Street.ramp(this, o, x, z, rp[0], rp[1], rp[2] == 0);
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
                boolean gap = (p == 0 || p == w - 1) && s < 0 && rampAt(axis == 0 ? (across > 0 ? L - h - 1 : -L + h) : along, axis == 0 ? along : (across > 0 ? L - h - 1 : -L + h)) != null
                        && Math.abs(along - line(k <= 3 ? 0 : along > 0 ? 3 : -3, axis != 0)) < 3;
                if (gap) top = ASPHALT;
                else if (p == 0 || p == w - 1) { top = "minecraft:light_gray_concrete"; o.set(x, yd + 1, z, "minecraft:light_gray_concrete"); }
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
                case TVTOWER: Landmarks.tvTower(o, lot, r); break;
                case FUNFAIR: Landmarks.funfair(o, lot, r); break;
                case FOODBANK: Food.bank(o, lot, r); break;
                case MARKET: Food.market(o, lot, r); break;
                case FARM: Food.tower(o, lot, r); break;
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
        double de = dist(mx, mz) / edge(), d = eff(mx, mz);
        if (de > 1.02) return;
        int sec = (int) Math.floor((Math.atan2(mz, mx) + Math.PI) / (Math.PI * 2) * 8) & 7;
        String style = sector[sec];
        Rand r = new Rand(Rand.hash(seed, bi, bj));
        int y = blockY(bi, bj);
        int x0 = rc[0], z0 = rc[1], x1 = rc[2], z1 = rc[3], zm = (z0 + z1) / 2, xm = (x0 + x1) / 2;
        boolean full = inside(rc);
        boolean old = oldTown((int) mx, (int) mz);
        int ct = node == null ? cut(rc) : 0;
        if (ct == 2) grove(o, rc, y);
        else if (ct == 1) fabric(o, rc, y, r.next(), d);
        else if (!full) {
            if (!old && !(cultureOld()) && !style.equals("villa") && r.chance(.6)) fabric(o, rc, y, r.next(), d);
            else if (de < 1.0) rows(o, r, x0, z0, x1, z1, y, old ? "siheyuan" : style.equals("hk") ? "modern" : style);
        } else if (old) {
            if (r.chance(0.08)) China.garden(o, lot(x0, z0, x1, z1, y, Dir.S), r);
            else rows(o, r, x0, z0, x1, z1, y, "siheyuan");
        } else modernBlock(o, r, d, style, rc, y, bi, bj);
        if (layout == Layout.TERRAIN) steps(o, rc, y);
    }
    private boolean cultureOld() { return culture.equals("cn") && layout == Layout.TERRAIN; }
    /** joined houses along the real outline of the block */
    private void fabric(Out o, int[] rc0, int y, long sd, double d) {
        int lo = culture.equals("nordic") ? 2 : 3, hi = d < .36 ? 9 : d < .6 ? 6 : 4;
        if (culture.equals("nordic")) hi = d < .5 ? 5 : 3; if (culture.equals("hk")) { lo++; hi += 2; }
        final int[] rc = node == null ? rc0 : new int[]{rc0[0] + 2, rc0[1] + 2, rc0[2] - 2, rc0[3] - 2};      // on a hillside the steps need a wider pavement
        Fabric.Edge e = (lx, lz) -> landSD(rc, lx, lz);
        Fabric.block(o, cx, cz, rc, y, e, sd, culture, lo, hi, d < .58);
        Fabric.courtTrees(o, cx, cz, rc, y, e, sd, culture.equals("jp") ? "maple" : culture.equals("nordic") ? "birch" : "oak");
    }
    /** a leftover corner: lawn and trees */
    private void grove(Out o, int[] rc, int y) {
        for (int x = Math.max(rc[0], o.minX - cx); x <= Math.min(rc[2], o.maxX - cx); x++) for (int z = Math.max(rc[1], o.minZ - cz); z <= Math.min(rc[3], o.maxZ - cz); z++) if (landSD(rc, x, z) >= 1) o.set(cx + x, y, cz + z, "minecraft:grass_block");
        for (int x = rc[0] + 3; x <= rc[2] - 3; x += 6) for (int z = rc[1] + 3; z <= rc[3] - 3; z += 6) if (landSD(rc, x, z) >= 2.5) Parts.tree(o, cx + x, y, cz + z, new Rand(Rand.hash(seed, x, z, 6)), treeKind(x, z));
    }
    private int height(Rand r, double d, double mult) {
        int h = (int) ((64 + 165 * Math.pow(Math.max(0, 1 - d / .40), 1.25)) * mult);
        if (layout == Layout.TERRAIN) h = Math.min(h, 125);
        return r.range(h * 3 / 5, Math.min(h, 290 - G));
    }
    /** a downtown block: one tower, two towers, a mall or a plaza */
    private void downtown(Out o, Rand r, double d, int[] rc, int y, double mult, String crown) {
        int x0 = rc[0], z0 = rc[1], x1 = rc[2], z1 = rc[3], zm = (z0 + z1) / 2, q = r.nextInt(100);
        if (q < 6) Towers.plaza(o, lot(x0, z0, x1, z1, y, Dir.S), r);
        else if (q < 15) Landmarks.mall(o, lot(x0, z0, x1, z1, y, Dir.S), r);
        else if (q < 24) fabric(o, rc, y, r.next(), .2);
        else if (q < 80 || z1 - z0 < 38) Sky.tower(o, lot(x0, z0, x1, z1, y, r.chance(.5) ? Dir.N : Dir.S), r, height(r, d, mult), null, crown);
        else { Sky.tower(o, lot(x0, z0, x1, zm, y, Dir.N), new Rand(r.next()), height(r, d, mult * .8), null, crown); Sky.tower(o, lot(x0, zm + 1, x1, z1, y, Dir.S), new Rand(r.next()), height(r, d, mult * .65), null, crown); }
    }
    private void modernBlock(Out o, Rand r, double d, String style, int[] rc, int y, int bi, int bj) {
        int x0 = rc[0], z0 = rc[1], x1 = rc[2], z1 = rc[3], zm = (z0 + z1) / 2; Lot all = lot(x0, z0, x1, z1, y, Dir.S); int q = r.nextInt(100);
        boolean cn = culture.equals("cn"), jp = culture.equals("jp"), hk = culture.equals("hk"), nd = culture.equals("nordic");
        if (cn && layout == Layout.TERRAIN) { if (q < 7) China.garden(o, all, r); else rows(o, r, x0, z0, x1, z1, y, "siheyuan"); return; }
        if (cn && layout == Layout.SQUARE) {   // the new business district hugs one side of the old wall and thins out round the corners
            double a0 = Math.floorMod(Rand.hash(seed, 71), 628) / 100.0, side = Math.cos(Math.atan2((z0 + z1) / 2.0, (x0 + x1) / 2.0) - a0);
            d = Math.min(d < .34 ? .4 : d, Math.max(.1, Math.abs(radial((x0 + x1) / 2.0, (z0 + z1) / 2.0) / P - kIn - 1.2) * .15) + Math.max(0, .75 - side) * .45);
        }
        if (d < (nd ? .22 : hk ? .33 : .34)) { downtown(o, r, d, rc, y, nd ? .62 : hk ? 1.12 : 1, cn ? "pagoda" : hk ? "flat" : "spire"); return; }
        if (style.equals("villa") && d >= .5) { if (q < 45) Houses.villa(o, lot(x0, z0, x1, z1, y, r.chance(.5) ? Dir.N : Dir.S), r); else rows(o, r, x0, z0, x1, z1, y, "luxury"); return; }
        if (q < 6) { if (cn) China.garden(o, all, r); else Civic.park(o, all, r, !nd); return; }
        if (q < 10) { Landmarks.school(o, all, r); return; }
        if (q < 13) { Landmarks.hospital(o, all, r); return; }
        if (q < (d > .55 ? 21 : 15)) { if (r.chance(.6)) Food.allotments(o, all, r); else Food.greenhouse(o, all, r); return; }      // farming inside the city
        int k = r.nextInt(100);
        if (d < .62) {                                             // inner city
            if (nd) { if (k < 78) fabric(o, rc, y, r.next(), d); else if (k < 88) Landmarks.mall(o, all, r); else { Houses.nordicRow(o, lot(x0, z0, x1, zm, y, Dir.N), new Rand(r.next())); Houses.nordicRow(o, lot(x0, zm + 1, x1, z1, y, Dir.S), new Rand(r.next())); } }
            else if (hk) { if (k < 45) fabric(o, rc, y, r.next(), d); else if (k < 72) HongKong.estate(o, all, r, r.range(80, 130)); else if (k < 82) HongKong.rainbow(o, all, r); else if (k < 90) Landmarks.mall(o, all, r); else quads(o, r, d, x0, z0, x1, z1, y, bi, bj); }
            else if (cn) { if (k < 45) fabric(o, rc, y, r.next(), d); else if (k < 65) HongKong.estate(o, all, r, r.range(60, 100)); else if (k < 75) Landmarks.mall(o, all, r); else quads(o, r, d, x0, z0, x1, z1, y, bi, bj); }
            else { if (style.equals("kyoto")) rows(o, r, x0, z0, x1, z1, y, "machiya"); else if (k < 50) fabric(o, rc, y, r.next(), d); else if (k < 62) rows(o, r, x0, z0, x1, z1, y, "machiya"); else if (k < 70) Landmarks.mall(o, all, r); else quads(o, r, d, x0, z0, x1, z1, y, bi, bj); }
            return;
        }
        if (jp) { if (k < 6) Civic.shrine(o, lot(x0, z0, x1, z1, y, r.chance(.5) ? Dir.N : Dir.S), r); else if (style.equals("kyoto")) rows(o, r, x0, z0, x1, z1, y, k < 55 ? "machiya" : "jp"); else rows(o, r, x0, z0, x1, z1, y, k < 48 ? "modern" : "jp"); }
        else if (nd) { if (k < 25) fabric(o, rc, y, r.next(), d); else rows(o, r, x0, z0, x1, z1, y, k < 45 ? "modern" : "nordic"); }
        else if (hk) { if (k < 40) HongKong.estate(o, all, r, r.range(70, 110)); else if (k < 70) fabric(o, rc, y, r.next(), d); else if (k < 82) HongKong.rainbow(o, all, r); else rows(o, r, x0, z0, x1, z1, y, "luxury"); }
        else { if (k < 45) HongKong.estate(o, all, r, r.range(50, 85)); else if (k < 80) fabric(o, rc, y, r.next(), d); else quads(o, r, d, x0, z0, x1, z1, y, bi, bj); }
    }
    private void quads(Out o, Rand r, double d, int x0, int z0, int x1, int z1, int y, int bi, int bj) {
        int zm = (z0 + z1) / 2;
        int fl = Math.max(3, (int) (r.range(5, 10) * (1.4 - d)));
        boolean avenue = Math.floorMod(bi, 3) == 0 || Math.floorMod(bj, 3) == 0;
        Lot[] q = {lot(x0, z0, x1, zm, y, Dir.N), lot(x0, zm + 1, x1, z1, y, Dir.S)};
        for (int i = 0; i < 2; i++) {
            Rand ri = new Rand(r.next());
            if (i == 1 && ri.chance(0.12)) { Towers.konbini(o, q[i], ri); continue; }
            Towers.midrise(o, q[i], ri, fl + ri.range(-1, 2), ri.chance(0.4), avenue || ri.chance(0.3));
        }
    }

    /** two rows of lots (north row faces the north street, south row the south street) */
    void rows(Out o, Rand r, int x0, int z0, int x1, int z1, int y, String kind) {
        int zm = (z0 + z1) / 2;
        int wmin = 15, wmax = 19;
        if (kind.equals("machiya")) { wmin = 10; wmax = 13; }
        if (kind.equals("siheyuan")) { wmin = 24; wmax = 28; }
        if (kind.equals("modern") || kind.equals("luxury")) { wmin = 21; wmax = 25; }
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

    /** TERRAIN: on every side of a block a flight of steps along the retaining wall, in the block's outermost row */
    private void steps(Out o, int[] rc, int y) {
        for (int sd = 0; sd < 4; sd++) {
            boolean ax = sd < 2; int row = sd == 0 ? rc[1] : sd == 1 ? rc[3] : sd == 2 ? rc[0] : rc[2], out = sd % 2 == 0 ? -2 : 2, a0 = ((ax ? rc[0] + rc[2] : rc[1] + rc[3]) / 2) - 6, a1 = ax ? rc[2] : rc[3];
            int a = a0, h = (int) Math.floor(column(ax ? a : row + out, ax ? row + out : a).h);
            boolean up = y > h; int n = Math.abs(y - h);
            if (n == 0 || n > 16) continue;
            for (int k = 0; k < n && a + k < a1; k++) {
                int lx = ax ? a + k : row, lz = ax ? row : a + k, x = cx + lx, z = cz + lz, yy = up ? h + 1 + k : h - k;
                Dir f = ax ? Dir.E : Dir.S;
                if (!up) { o.box(x, y + 1, z, x, yy - 1, z, fillMat()); }
                o.set(x, yy, z, "minecraft:stone_brick_stairs[facing=" + (up ? f : f.opp()).id + "]");
                o.air(x, yy + 1, z, x, yy + 3, z);
            }
        }
    }
}
