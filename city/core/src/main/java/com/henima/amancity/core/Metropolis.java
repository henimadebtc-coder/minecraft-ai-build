package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/** A metropolis of the size of Beijing or Tokyo in the ordinary overworld: up to 6.7 km across, grown over the natural land.
 *  It spreads from its centre as far as the ground lets it, stops at the sea and at mountains, keeps hills as parks, fills
 *  small waters and has one river of its own that follows the natural ones. The whole plan (128 x 128 blocks of 56 m) is
 *  made once from quick terrain estimates; after that every chunk can be drawn on its own.
 *
 *  Block = one mesh of the street grid; line k runs at x = k * 56 (global), every third line is a wide avenue. */
public final class Metropolis implements MegaStreet.Town {
    static final int N = 128, C = 64, P = 56;
    static final byte SEA = 0, WILD = 1, HILL = 2, BUILT = 3, FIELD = 4, BANK = 5;
    /** districts; the first ten are those of the megacity, so their building tables are shared */
    static final int CORE = 0, CBD = 1, IMPERIAL = 2, NEON = 3, HARBOR = 4, ESTATE = 5, PARK = 6, CAMPUS = 7, OLD = 8, LOW = 9, TECH = 10, INDUSTRY = 11, FARM = 12, MEDICAL = 13, OLYMPIC = 14, SUBURB = 15, AIRPORT = 16, ARMY = 17;
    public static final String[] WARD = {"城中区", "金融区", "皇城", "霓虹区", "港区", "住宅区", "中央公园", "大学城", "老城", "低町", "科技园", "工业区", "城郊农田", "医疗城", "奥体中心", "近郊", "机场", "军区"};
    public final int cx, cz, G, W; public final long seed; final int minY;
    final int K0, L0;                                               // global number of block (0,0) of the plan
    final byte[] st = new byte[N * N], ward = new byte[N * N]; final short[] mean = new short[N * N], plot = new short[N * N]; final float[] wf = new float[N * N], cost = new float[N * N], sky = new float[N * N];
    /** a building plot: blocks i0..i1 x j0..j1 */
    static final class Plot { int i0, j0, i1, j1, ward; String kind; long seed; int x0, z0, x1, z1; }
    final List<Plot> plots = new ArrayList<>();
    /** a place people want to go to */
    public record Spot(String name, String what, int x, int z) {}
    public final List<Spot> spots = new ArrayList<>();
    private double[][] pts; final double[][] river; final List<int[]>[] near;                // points {x, z, half width}; segments near each block
    /** road across water, a valley or a hill between two ends of an avenue: {axis (0 = along z), line, from, to, style, on expressway} */
    final List<int[]> links = new ArrayList<>();
    /** elevated expressways: {axis, line, from, to} */
    final List<int[]> decks = new ArrayList<>();
    /** underground lines: {axis, line, from, to} */
    final List<int[]> tubes = new ArrayList<>();
    final int[][] anchors;

    // ------------------------------------------------------------------ choosing a site
    /** the best place for a metropolis with its centre between r0 and r1 from (ox, oz) */
    public static int[] find(Sampler s, long seed, int ox, int oz, int r0, int r1) {
        int S = 96, R = r1 + 3400, n = 2 * R / S + 1; float[][] a = new float[n + 1][n + 1]; int sea = s.seaLevel();
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) { int h = s.rough(ox - R + i * S, oz - R + j * S) + 1; a[j + 1][i + 1] = a[j][i + 1] + a[j + 1][i] - a[j][i] + (h >= sea - 5 && h <= sea + 32 ? 1 : h > sea + 60 ? -.6f : 0); }
        double best = -1e9; int[] r = null;
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            int x = ox - R + i * S, z = oz - R + j * S; int d = Math.max(Math.abs(x - ox), Math.abs(z - oz)); if (d < r0 || d > r1) continue;
            double v = box(a, i, j, 9) * 1.6 + box(a, i, j, 20) * 1.5 + box(a, i, j, 32); if (box(a, i, j, 9) < .72) v -= 1.5; v += Math.floorMod(Rand.hash(seed, i, j), 100L) * .0004; if (v > best) { best = v; r = new int[]{x, z}; }
        }
        if (r == null) return null; r[0] = Math.floorDiv(r[0], P * 6) * P * 6; r[1] = Math.floorDiv(r[1], P * 6) * P * 6; return new int[]{r[0], r[1], (int) (best * 100)};
    }
    private static double box(float[][] a, int i, int j, int w) { int n = a.length - 1, i0 = Math.max(0, i - w), i1 = Math.min(n, i + w), j0 = Math.max(0, j - w), j1 = Math.min(n, j + w); return (a[j1][i1] - a[j0][i1] - a[j1][i0] + a[j0][i0]) / ((i1 - i0) * (double) (j1 - j0)); }

    static int id(int i, int j) { return j * N + i; }
    static boolean in(int i, int j) { return i >= 0 && j >= 0 && i < N && j < N; }
    static double vn(long s, double x, double z) { int a = (int) Math.floor(x), b = (int) Math.floor(z); double u = x - a, v = z - b; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); return (c(s, a, b) * (1 - u) + c(s, a + 1, b) * u) * (1 - v) + (c(s, a, b + 1) * (1 - u) + c(s, a + 1, b + 1) * u) * v; }
    private static double c(long s, int a, int b) { return (Rand.hash(s, a, b) >>> 11) * 0x1.0p-53 * 2 - 1; }
    static int hw(int k) { return Math.floorMod(k, 3) == 0 ? 8 : 5; }
    int pct(long... v) { long[] w = new long[v.length + 1]; w[0] = seed; System.arraycopy(v, 0, w, 1, v.length); return (int) Math.floorMod(Rand.hash(w), 100L); }

    // ------------------------------------------------------------------ the plan
    @SuppressWarnings("unchecked")
    public Metropolis(int cx, int cz, long seed, Sampler s, int minY) {
        this.cx = cx; this.cz = cz; this.seed = Rand.hash(seed, 0x4D4554524FL, cx, cz); this.minY = minY; K0 = Math.floorDiv(cx, P) - C; L0 = Math.floorDiv(cz, P) - C; int sea = s.seaLevel(); W = sea - 1;
        // 1) what the ground is like
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) { int sum = 0, wet = 0; for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) { int h = s.rough((K0 + i) * P + 7 + a * 14, (L0 + j) * P + 7 + b * 14) + 1; sum += h; if (h < sea) wet++; } mean[id(i, j)] = (short) Math.round(sum / 16f); wf[id(i, j)] = wet / 16f; }
        int[] hs = new int[41 * 41]; int n = 0; for (int j = C - 20; j <= C + 20; j++) for (int i = C - 20; i <= C + 20; i++) if (wf[id(i, j)] < .4f) hs[n++] = mean[id(i, j)]; Arrays.sort(hs, 0, n); G = Math.max(sea + (sea < 0 ? 2 : 3), Math.min(sea + 9, n == 0 ? sea + 3 : hs[n / 2]));
        for (int c = 0; c < N * N; c++) st[c] = wf[c] >= .5f ? SEA : mean[c] > G + 26 ? HILL : WILD;
        for (byte t : new byte[]{SEA, HILL}) for (int[] comp : parts(t)) { boolean small = comp.length <= (t == SEA ? 16 : 2); if (!small) continue; int lo = 999, hi = -999; for (int c : comp) { lo = Math.min(lo, mean[c]); hi = Math.max(hi, mean[c]); } if (t == SEA ? lo > sea - 14 : hi < G + 42) for (int c : comp) st[c] = WILD; }
        for (int pass = 0; pass < 2; pass++) { byte[] o = st.clone(); for (int j = 1; j < N - 1; j++) for (int i = 1; i < N - 1; i++) { int c = id(i, j), m = 0; if (o[c] != SEA || mean[c] < sea - 13) continue; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (o[id(i + a, j + b)] != SEA) m++; if (m >= 5) st[c] = WILD; } }      // creeks and coves get filled in
        for (int j = C - 14; j <= C + 8; j++) for (int i = C - 6; i <= C + 6; i++) if (mean[id(i, j)] > sea - 22) st[id(i, j)] = WILD;
        // 2) growth from the centre: cheap over land, dear over water and hills
        Arrays.fill(cost, 1e9f); PriorityQueue<double[]> q = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0])); cost[id(C, C)] = 0; q.add(new double[]{0, C, C});
        while (!q.isEmpty()) { double[] e = q.poll(); int i = (int) e[1], j = (int) e[2]; if (e[0] > cost[id(i, j)] + 1e-6) continue; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { int u = i + a, v = j + b; if (a == 0 && b == 0 || !in(u, v)) continue; int c = id(u, v); double w = (st[c] == SEA ? mean[c] > sea - 10 ? 2.0 : 3.0 : st[c] == HILL ? 2.6 : 1) * (a != 0 && b != 0 ? 1.414 : 1), d = e[0] + w; if (d < cost[c]) { cost[c] = (float) d; q.add(new double[]{d, u, v}); } } }
        for (int j = 3; j < N - 3; j++) for (int i = 3; i < N - 3; i++) { int c = id(i, j); if (st[c] != WILD) continue; double R = 47 + 11 * vn(this.seed, i / 15.0, j / 15.0) + 5 * vn(this.seed + 1, i / 5.0, j / 5.0); if (cost[c] < R) st[c] = BUILT; }
        for (int pass = 0; pass < 2; pass++) { byte[] o = st.clone(); for (int j = 1; j < N - 1; j++) for (int i = 1; i < N - 1; i++) { int c = id(i, j), m = 0; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if ((a != 0 || b != 0) && o[id(i + a, j + b)] == BUILT) m++; if (o[c] == BUILT && m < 3) st[c] = WILD; else if (m >= 6 && (o[c] == WILD || o[c] == SEA && mean[c] > sea - 12)) st[c] = BUILT; } }
        for (int[] comp : parts(BUILT)) if (comp.length < 14) for (int c : comp) st[c] = wf[c] >= .5f ? SEA : WILD;
        // 3) the river, 4) districts, 5) plots
        near = new List[N * N]; river = river(); if (river != null) for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) { int c = id(i, j); if (st[c] != BUILT || near[c] == null) continue; double d = 1e9; for (int a = 0; a <= 4; a++) for (int b = 0; b <= 4; b++) d = Math.min(d, river((K0 + i) * P + a * P / 4, (L0 + j) * P + b * P / 4)); if (d < 7) st[c] = BANK; }
        anchors = anchors(); districts(); Arrays.fill(plot, (short) -1); landmarks(); fields(); mesh(); roads();
    }
    /** connected groups of blocks of one kind */
    private List<int[]> parts(byte t) {
        List<int[]> r = new ArrayList<>(); boolean[] seen = new boolean[N * N]; int[] stack = new int[N * N];
        for (int c = 0; c < N * N; c++) { if (seen[c] || st[c] != t) continue; int sp = 0, n = 0; int[] out = new int[N * N]; stack[sp++] = c; seen[c] = true; while (sp > 0) { int e = stack[--sp]; out[n++] = e; int i = e % N, j = e / N; for (int k = 0; k < 4; k++) { int u = i + (k == 0 ? 1 : k == 1 ? -1 : 0), v = j + (k == 2 ? 1 : k == 3 ? -1 : 0); if (in(u, v) && !seen[id(u, v)] && st[id(u, v)] == t) { seen[id(u, v)] = true; stack[sp++] = id(u, v); } } } r.add(Arrays.copyOf(out, n)); } return r;
    }
    // ------------------------------------------------------------------ river
    /** cheapest way for a river between two blocks */
    private List<int[]> way(int i0, int j0, java.util.function.IntPredicate goal) {
        float[] d = new float[N * N]; int[] from = new int[N * N]; Arrays.fill(d, 1e9f); Arrays.fill(from, -1); PriorityQueue<double[]> q = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0])); d[id(i0, j0)] = 0; q.add(new double[]{0, id(i0, j0)});
        while (!q.isEmpty()) { double[] e = q.poll(); int c = (int) e[1]; if (e[0] > d[c] + 1e-5) continue; if (c != id(i0, j0) && goal.test(c)) { List<int[]> r = new ArrayList<>(); for (int x = c; x >= 0; x = from[x]) r.add(0, new int[]{x % N, x / N}); return r; }
            int i = c % N, j = c / N; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { int u = i + a, v = j + b; if (a == 0 && b == 0 || !in(u, v)) continue; int m = id(u, v); double w = st[m] == HILL ? 9 : st[m] == SEA ? .5 : wf[m] > .2 ? .5 : 1.7 + .8 * vn(seed + 7, u / 4.0, v / 4.0); if (u >= C - 7 && u <= C + 6 && v >= C - 15 && v <= C + 7) w += 60; w *= a != 0 && b != 0 ? 1.414 : 1; if (d[c] + w < d[m]) { d[m] = (float) (d[c] + w); from[m] = c; q.add(new double[]{d[m], m}); } } }
        return List.of();
    }
    private double[][] river() {
        if (G - 14 < minY || W < 0) return null; double a = Math.floorMod(seed >> 5, 628L) / 100.0; int wi = 0, wj = 0; for (int t = 0; t < 24; t++) { double b = a + t * Math.PI / 12; int i = C + (int) Math.round(12 * Math.cos(b)), j = C + (int) Math.round(12 * Math.sin(b)); if (st[id(i, j)] == BUILT && (Math.abs(i - C) > 8 || j - C > 8 || j - C < -15)) { wi = i; wj = j; break; } } if (wi == 0) return null;
        boolean[] big = new boolean[N * N]; for (int[] p : parts(SEA)) if (p.length >= 40) for (int c : p) big[c] = true; final int fi = wi, fj = wj;
        List<int[]> one = way(wi, wj, c -> big[c] || c % N < 2 || c % N > N - 3 || c / N < 2 || c / N > N - 3); if (one.size() < 6) return null; int[] e = one.get(one.size() - 1); double ea = Math.atan2(e[1] - fj, e[0] - fi);
        List<int[]> two = way(wi, wj, c -> { boolean end = big[c] || c % N < 2 || c % N > N - 3 || c / N < 2 || c / N > N - 3; if (!end) return false; double t = Math.abs(Math.atan2(c / N - fj, c % N - fi) - ea); if (t > Math.PI) t = 2 * Math.PI - t; return t > 1.9; });
        List<double[]> p = new ArrayList<>(); for (int k = one.size() - 1; k >= 0; k--) p.add(pt(one.get(k))); for (int k = 1; k < two.size(); k++) p.add(pt(two.get(k)));
        for (int t = 0; t < 3; t++) { List<double[]> r = new ArrayList<>(); r.add(p.get(0)); for (int k = 0; k + 1 < p.size(); k++) { double[] u = p.get(k), v = p.get(k + 1); if (t == 0) { r.add(new double[]{(u[0] + v[0]) / 2, (u[1] + v[1]) / 2}); } else { r.add(new double[]{u[0] * .75 + v[0] * .25, u[1] * .75 + v[1] * .25}); r.add(new double[]{u[0] * .25 + v[0] * .75, u[1] * .25 + v[1] * .75}); } } r.add(p.get(p.size() - 1)); p = r; }
        double[][] R = new double[p.size()][]; pts = R; for (int k = 0; k < R.length; k++) { double[] u = p.get(k); R[k] = new double[]{u[0], u[1], 25 + 7 * vn(seed + 9, k / 22.0, .5)}; }
        for (int k = 0; k + 1 < R.length; k++) { int i0 = Math.floorDiv((int) (Math.min(R[k][0], R[k + 1][0]) - 100), P) - K0, i1 = Math.floorDiv((int) (Math.max(R[k][0], R[k + 1][0]) + 100), P) - K0, j0 = Math.floorDiv((int) (Math.min(R[k][1], R[k + 1][1]) - 100), P) - L0, j1 = Math.floorDiv((int) (Math.max(R[k][1], R[k + 1][1]) + 100), P) - L0; for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) if (in(i, j)) { if (near[id(i, j)] == null) near[id(i, j)] = new ArrayList<>(); near[id(i, j)].add(new int[]{k}); } }
        return R;
    }
    private double[] pt(int[] c) { return new double[]{(K0 + c[0] + .5 + .35 * vn(seed + 3, c[0] * .7, c[1] * .7)) * P, (L0 + c[1] + .5 + .35 * vn(seed + 4, c[0] * .7, c[1] * .7)) * P}; }
    /** distance from the water of the river: negative in it, 1e9 far away */
    double river(int x, int z) {
        int i = Math.floorDiv(x, P) - K0, j = Math.floorDiv(z, P) - L0; if (!in(i, j) || near[id(i, j)] == null) return 1e9; double b = 1e9;
        for (int[] e : near[id(i, j)]) { double[] u = pts[e[0]], v = pts[e[0] + 1]; double dx = v[0] - u[0], dz = v[1] - u[1], t = Math.max(0, Math.min(1, ((x + .5 - u[0]) * dx + (z + .5 - u[1]) * dz) / (dx * dx + dz * dz + 1e-9))); b = Math.min(b, Math.hypot(x + .5 - u[0] - dx * t, z + .5 - u[1] - dz * t) - u[2] - (v[2] - u[2]) * t); } return b;
    }
    

    // ------------------------------------------------------------------ districts
    boolean solid(int i, int j, int r) { int m = 0, n = 0; for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) { n++; if (in(i + a, j + b) && st[id(i + a, j + b)] == BUILT) m++; } return m * 10 >= n * 7; }
    /** the built-up block nearest to a wished place, preferably with town all round */
    private int[] spot(double i, double j, int r) { int[] b = null; double d = 1e9; for (int v = 2; v < N - 2; v++) for (int u = 2; u < N - 2; u++) { if (st[id(u, v)] != BUILT) continue; double e = Math.hypot(u - i, v - j) + (solid(u, v, r) ? 0 : 14); if (e < d) { d = e; b = new int[]{u, v}; } } return b == null ? new int[]{C, C} : b; }
    private int[][] anchors() {
        double sx = 0, sz = 0; for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) if (st[id(i, j)] == SEA) { double d = Math.hypot(i - C, j - C); if (d > 8 && d < 58) { sx += (i - C) / d / d; sz += (j - C) / d / d; } } double s = Math.hypot(sx, sz) < 1e-6 ? 1 : Math.atan2(sz, sx);
        double[][] w = {      // district, direction from the sea side, distance, size
                {IMPERIAL, 9, 0, 9.5}, {CBD, .35, 19, 8.5}, {CBD, 2.2, 17, 7}, {NEON, 3.4, 16, 8}, {NEON, -1.1, 26, 5.5}, {OLD, -.45, 17, 7}, {CAMPUS, 2.9, 32, 8.5}, {TECH, 1.9, 34, 8}, {MEDICAL, -2.1, 24, 5}, {OLYMPIC, -2.7, 34, 7.5}, {INDUSTRY, -.9, 44, 10}, {HARBOR, .1, 40, 11}, {ARMY, -1.9, 44, 5}, {ESTATE, 1.2, 30, 9}, {ESTATE, -1.6, 34, 8}, {LOW, 2.6, 44, 9}};
        int[][] r = new int[w.length][]; for (int k = 0; k < w.length; k++) { int[] p = w[k][1] == 9 ? new int[]{C, C - 4} : spot(C + Math.cos(s + w[k][1]) * w[k][2], C + Math.sin(s + w[k][1]) * w[k][2], k == 10 || k == 11 ? 1 : 2); r[k] = new int[]{(int) w[k][0], p[0], p[1], (int) (w[k][3] * 10)}; } return r;
    }
    private void districts() {
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            int c = id(i, j); double b = 1, wob = 2.2 * vn(seed + 11, i / 5.0, j / 5.0) + 1.2 * vn(seed + 12, i / 2.0, j / 2.0); int w = -1; double tall = 0;
            for (int[] a : anchors) { double d = Math.hypot(i - a[1], j - a[2]) + wob, q = d / (a[3] / 10.0); if (q < b) { b = q; w = a[0]; } double e = Math.hypot(i - a[1], j - a[2]); if (a[0] == CBD) tall = Math.max(tall, 235 * Math.exp(-e * e / 62)); else if (a[0] == NEON) tall = Math.max(tall, 150 * Math.exp(-e * e / 50)); else if (a[0] == TECH) tall = Math.max(tall, 110 * Math.exp(-e * e / 50)); }
            double r = cost[c] / 50, m = vn(seed + 13, i / 6.0, j / 6.0); if (w < 0) w = r < .5 ? m > .25 ? OLD : m < -.35 ? ESTATE : CORE : r < .78 ? m > .1 ? LOW : m < -.4 ? CORE : ESTATE : m > -.25 ? SUBURB : LOW; ward[c] = (byte) w; sky[c] = (float) Math.max(tall, 62 - 34 * Math.min(1, r) + 22 * m);
            if (Math.abs(i - C) < 7 && j > C - 13 && j < C + 5) sky[c] = Math.min(sky[c], 30);                 // nothing may look down on the palace
        }
    }

    // ------------------------------------------------------------------ plots
    private Plot take(int i0, int j0, int w, int d, String kind, boolean force) {
        Plot p = new Plot(); p.i0 = i0; p.j0 = j0; p.i1 = i0 + w - 1; p.j1 = j0 + d - 1; p.kind = kind; p.x0 = (K0 + i0) * P + hw(K0 + i0); p.z0 = (L0 + j0) * P + hw(L0 + j0); p.x1 = (K0 + p.i1 + 1) * P - hw(K0 + p.i1 + 1) - 1; p.z1 = (L0 + p.j1 + 1) * P - hw(L0 + p.j1 + 1) - 1; p.seed = Rand.hash(seed, 77, i0, j0); p.ward = ward[id(i0 + w / 2, j0 + d / 2)];
        for (int i = i0; i <= p.i1; i++) for (int j = j0; j <= p.j1; j++) { plot[id(i, j)] = (short) plots.size(); if (force) st[id(i, j)] = BUILT; } plots.add(p); return p;
    }
    private boolean free(int i0, int j0, int w, int d) { for (int i = i0; i < i0 + w; i++) for (int j = j0; j < j0 + d; j++) if (!in(i, j) || i < 2 || j < 2 || i > N - 3 || j > N - 3 || st[id(i, j)] != BUILT || plot[id(i, j)] >= 0) return false; return true; }
    /** put something big as close as possible to (i, j); mod3: first line it may start on (-1 = any) */
    private Plot big(String name, String what, String kind, int w, int d, double i, double j) {
        double b = 1e9; int bi = -1, bj = -1; for (int v = 3; v + d < N - 3; v++) for (int u = 3; u + w < N - 3; u++) { double e = Math.hypot(u + w / 2.0 - i, v + d / 2.0 - j); if (e >= b || !free(u, v, w, d)) continue; b = e; bi = u; bj = v; } if (bi < 0) return null;
        Plot p = take(bi, bj, w, d, kind, false); if (name != null) mark(name, what, p); return p;
    }
    /** a place for visitors: the street south of the plot */
    private void mark(String name, String what, Plot p) { spots.add(new Spot(name, what, (p.x0 + p.x1) / 2, p.z1 + 3)); }
    private int[] at(int k) { return anchors[k]; }
    private void landmarks() {
        // the axis of the capital: gate, square, palace, hill, drum tower
        Plot p = take(C - 2, C - 8, 4, 6, "forbidden", true); mark("皇城", "宫殿、角楼、护城河", p); p = take(C - 2, C - 2, 4, 3, "square", true); mark("中央广场", "纪念碑、博物馆", p); take(C - 2, C - 10, 4, 2, "jingshan", true); take(C - 1, C - 11, 1, 1, "drum_tower", true); take(C, C - 11, 1, 1, "museum", true); take(C - 1, C + 2, 2, 1, "cityhall2", true);
        airport(); int[] a = at(1), b = at(2), n1 = at(3);
        big("中央车站", "站务员能送你去任何地方", "stationwide", 3, 2, C + 6, C + 3); for (int k = 0; k < 4; k++) { double t = k * Math.PI / 2; big(new String[]{"东站", "南站", "西站", "北站"}[k], "火车站", "stationwide", 3, 2, C + 27 * Math.cos(t), C + 27 * Math.sin(t)); }
        Plot park = big("中央公园", "草坪、湖、树林", "greenland", 3, 14, b[1] + 4, b[2]); if (park == null) park = big("中央公园", "草坪、湖、树林", "greenland", 3, 8, b[1] + 4, b[2]); if (park != null) for (int i = park.i0 - 2; i <= park.i1 + 2; i++) for (int j = park.j0 - 2; j <= park.j1 + 2; j++) if (in(i, j) && ward[id(i, j)] != IMPERIAL) { ward[id(i, j)] = (byte) PARK; sky[id(i, j)] = Math.max(sky[id(i, j)], 150); }
        big("金融塔", "全城最高的楼", "giant:236:240:vase", 2, 2, a[1], a[2]); big(null, null, "giant:225:235:shard", 2, 2, a[1], a[2]); big(null, null, "giant:215:230:empire", 2, 2, a[1], a[2]); big("国贸大厦", "第二金融区", "giant:220:236:twin", 2, 2, b[1], b[2]); big(null, null, "giant:210:225:loop", 2, 2, b[1], b[2]);
        big("电视塔", "可以上去看全城", "tv2", 2, 2, n1[1] + 4, n1[2] + 4); big("浅草寺", "雷门、五重塔、商店街", "sensoji", 3, 3, at(4)[1], at(4)[2]); big("市政厅", "办事", "city_hall", 2, 2, C + 8, C - 3); big("大剧院广场", "剧院、图书馆", "culture", 3, 2, C - 9, C + 3);
        int[] u = at(6), t = at(7), m = at(8), y = at(9), f = at(10), h = at(11), g = at(12), o = at(5); big("安缦大学", "教学楼、图书馆", "university", 2, 2, u[1], u[2]); big("理工大学", "实验室", "university", 2, 2, u[1], u[2]); big("师范大学", "", "university", 2, 2, u[1], u[2]); big(null, null, "campus3", 3, 2, u[1], u[2]);
        big("科技园总部", "环形大楼", "giant:60:70:drum", 2, 2, t[1], t[2]); big("会展中心", "四个展馆", "expo", 4, 2, t[1], t[2]); big("中心医院", "住院、急诊", "medical", 3, 2, m[1], m[2]); big("国家体育场", "看台、跑道", "stadium", 3, 2, y[1], y[2]); big("足球场", "", "stadium", 3, 2, y[1], y[2]); big("国际赛车场", "一圈一千多米", "circuit", 7, 5, y[1], y[2] - 3);
        big("游乐园", "摩天轮、过山车", "funfair3", 3, 2, o[1] - 3, o[2] + 5); big("动物园", "熊猫、北极熊、海洋馆", "zoo", 4, 3, (C + y[1]) / 2.0, (C + y[2]) / 2.0); big("大教堂", "", "chapel2", 2, 2, o[1], o[2]); big("天坛", "", "cn_temple2", 2, 2, C + 3, C + 11);
        big("核电站", "反应堆大厅、冷却塔", "nuclear", 6, 4, f[1], f[2]); big("对撞机研究所", "地下环形隧道", "collider4", 4, 4, f[1], f[2]); big("石化工业园", "炼化、冶炼、聚变", "chemical", 5, 4, f[1], f[2]); big("垃圾焚烧发电厂", "楼顶能滑草", "incinerator2", 2, 2, f[1], f[2]); big("自来水厂", "", "waterworks2", 2, 2, f[1], f[2]); big("第二水厂", "", "waterworks2", 2, 2, u[1], u[2] + 6);
        big("物流园", "仓库", "logistics", 4, 2, h[1], h[2]); big("航天发射场", "火箭、航天飞机", "launch", 3, 3, h[1] + 6, h[2]); big("军营", "操场、停机坪", "barracks", 4, 3, g[1], g[2]); big("监狱", "", "prison", 2, 2, g[1] + 4, g[2]);
        // food banks near everybody are in the tables; markets too
    }
    /** the airport wants 26 x 11 blocks: rather new land in shallow water or fields than half a district */
    private void airport() {
        double b = 1e9; int bi = -1, bj = -1, w = 26, d = 11; for (int j = 3; j + d < N - 3; j++) for (int i = 3; i + w < N - 3; i++) { double e = 0; int touch = 0; for (int u = i - 2; u < i + w + 2 && e < b; u++) for (int v = j - 2; v < j + d + 2; v++) { int c = id(u, v); boolean rim = u < i || v < j || u >= i + w || v >= j + d; if (rim) { if (in(u, v) && st[c] == BUILT) touch++; continue; } if (plot[c] >= 0 || near[c] != null) { e += 1e6; break; } e += st[c] == BUILT ? 1.0 + Math.max(0, 30 - cost[c]) * .2 : st[c] == SEA ? .25 + Math.max(0, W - 14 - mean[c]) * .07 : Math.max(0, Math.abs(mean[c] - G) - 8) * .12; } if (e >= b) continue; e += Math.hypot(i + w / 2 - C, j + d / 2 - C) * 1.6 + (touch < 6 ? 150 : 0); if (e < b) { b = e; bi = i; bj = j; } }
        if (bi < 0 || b > 1e5) return; Plot p = take(bi, bj, w, d, "airport", true); for (int i = bi; i < bi + w; i++) for (int j = bj; j < bj + d; j++) ward[id(i, j)] = (byte) AIRPORT; p.ward = AIRPORT; spots.add(new Spot("国际机场", "航站楼、两条跑道", (p.x0 + p.x1) / 2, p.z1 + 3));
        for (int i = bi - 1; i <= bi + w; i++) for (int j = bj - 1; j <= bj + d; j++) if (st[id(i, j)] != BUILT && st[id(i, j)] != HILL && (j == bj + d || i >= bi - 1 && i <= bi || i >= bi + w - 1) && !(j < bj)) { if (st[id(i, j)] == SEA && j != bj + d) continue; st[id(i, j)] = BUILT; ward[id(i, j)] = SUBURB; }
    }
    /** farmland round the town on ground that is flat enough */
    private void fields() {
        for (int pass = 0; pass < 7; pass++) { byte[] o = st.clone(); for (int j = 2; j < N - 2; j++) for (int i = 2; i < N - 2; i++) { int c = id(i, j); if (o[c] != WILD || Math.abs(mean[c] - G) > 7 || wf[c] > .3) continue; int m = 0; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (o[id(i + a, j + b)] == BUILT || o[id(i + a, j + b)] == FIELD) m++; if (m >= 3 && vn(seed + 21, i / 5.0, j / 5.0) > -.45 + pass * .12) { st[c] = FIELD; ward[c] = FARM; } } }
    }
    private void mesh() {
        for (int j = 0; j < N; j += 1) for (int i = 0; i < N; i += 1) {      // superblocks between avenues first
            if (Math.floorMod(K0 + i, 3) != 0 || Math.floorMod(L0 + j, 3) != 0) continue; int w = ward[id(Math.min(N - 1, i + 1), Math.min(N - 1, j + 1))], q = pct(2, i, j);
            int full = w == PARK ? 18 : w == IMPERIAL ? 10 : w == CAMPUS || w == OLYMPIC ? 12 : w == LOW || w == SUBURB ? 4 : 3, wide = full + (w == CORE ? 9 : w == CAMPUS || w == OLYMPIC ? 16 : w == INDUSTRY ? 26 : 5), two = wide + (w == CBD ? 34 : w == CAMPUS || w == TECH ? 34 : w == INDUSTRY ? 40 : w == NEON ? 14 : w == ESTATE ? 20 : 13);
            if (q < full && free(i, j, 3, 3)) take(i, j, 3, 3, null, false); else if (q < wide && free(i, j + 1, 3, 2)) take(i, j + 1, 3, 2, null, false); else if (q < two && free(i + 1, j + 1, 2, 2)) take(i + 1, j + 1, 2, 2, null, false);
        }
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) if (plot[id(i, j)] < 0 && (st[id(i, j)] == BUILT || st[id(i, j)] == FIELD)) take(i, j, 1, 1, null, false);
        for (Plot p : plots) if (p.kind == null) p.kind = kind(p);
    }
    private String kind(Plot p) {
        int c = id((p.i0 + p.i1) / 2, (p.j0 + p.j1) / 2), w = p.i1 - p.i0 + 1, d = p.j1 - p.j0 + 1; if (st[c] == FIELD) return Ground.pick(Ground.FARMS, p.seed >>> 3); double s = sky[c]; boolean shore = false; if (ward[c] == HARBOR) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) shore |= in(p.i0 + a, p.j0 + b) && st[id(p.i0 + a, p.j0 + b)] == SEA;
        if (shore && w == 1) return "quay:" + (st[id(p.i0 + 1, p.j0)] == SEA ? "E" : st[id(p.i0 - 1, p.j0)] == SEA ? "W" : st[id(p.i0, p.j0 + 1)] == SEA ? "S" : "N");
        String k = Ground.pick((w == 1 ? Ground.ONE : w == 2 ? Ground.FOUR : d == 3 ? Ground.NINE : Ground.SIX)[ward[c]], p.seed >>> 3); Rand r = new Rand(p.seed + 5); int h = (int) (s * (.55 + .55 * r.d()));
        if (k.startsWith("sky")) return h < 38 ? "fabric:" + r.pick("nordic", "jp", "cn", "hk") + ":" + (ward[c] == IMPERIAL ? "3:4" : "4:8") : "sky:" + h + ":" + (h + 8); if (k.startsWith("hotel")) return "sky:" + Math.max(40, h) + ":" + (Math.max(40, h) + 8);
        if (k.startsWith("giant")) { if (h < 70) return w == 1 ? "park" : w == 2 ? r.pick("greenland", "city_hall", "station") : "greenland"; String[] a = k.split(":"); return "giant:" + (int) Math.min(236, h * 1.12) + ":" + (int) Math.min(240, h * 1.12 + 8) + (a.length > 3 ? ":" + a[3] : ""); }
        if (k.startsWith("supertall")) return s < 110 ? "greenland" : "supertall"; if (k.startsWith("estate")) { int e = (int) Math.max(48, Math.min(150, s * 1.5 + 40 * r.d())); return "estate:" + e + ":" + (e + 24); } return k;
    }

    // ------------------------------------------------------------------ what is where
    /** kinds of ground columns: inside plot n: n >= 0 */
    static final int STREET = -1, LANE = -2, NATURE = -3, OUT = -4;
    public int column(int x, int z) {
        int k = Math.floorDiv(x, P), l = Math.floorDiv(z, P), a = x - k * P, b = z - l * P, i0 = (a < hw(k) ? k - 1 : k) - K0, i1 = (a >= P - hw(k + 1) ? k + 1 : k) - K0, j0 = (b < hw(l) ? l - 1 : l) - L0, j1 = (b >= P - hw(l + 1) ? l + 1 : l) - L0; if (i0 < 0 || j0 < 0 || i1 >= N || j1 >= N) return OUT;
        int p = plot[id(i0, j0)]; if (p >= 0 && plot[id(i1, j0)] == p && plot[id(i0, j1)] == p && plot[id(i1, j1)] == p) return p; if (i0 == i1 && j0 == j1) return NATURE;
        byte s0 = st[id(i0, j0)], s1 = st[id(i1, j0)], s2 = st[id(i0, j1)], s3 = st[id(i1, j1)]; if (s0 == BUILT || s1 == BUILT || s2 == BUILT || s3 == BUILT) return STREET; return s0 == FIELD || s1 == FIELD || s2 == FIELD || s3 == FIELD ? LANE : NATURE;
    }
    boolean street(int x, int z) { return column(x, z) == STREET && river(x, z) > 5; }
    boolean level(int i, int j) { return in(i, j) && st[id(i, j)] >= BUILT; }
    /** distance from the nearest levelled ground (blocks with their streets), up to one block away */
    double edge(int x, int z) {
        int k = Math.floorDiv(x, P), l = Math.floorDiv(z, P); double b = 1e9; for (int u = k - 1; u <= k + 1; u++) for (int v = l - 1; v <= l + 1; v++) { if (!level(u - K0, v - L0)) continue; int x0 = u * P - hw(u), x1 = (u + 1) * P + hw(u + 1) - 1, z0 = v * P - hw(v), z1 = (v + 1) * P + hw(v + 1) - 1, dx = Math.max(0, Math.max(x0 - x, x - x1)), dz = Math.max(0, Math.max(z0 - z, z - z1)); b = Math.min(b, Math.hypot(dx, dz)); } return b;
    }
    public boolean covers(int x0, int z0, int x1, int z1) { return x1 >= K0 * P && x0 < (K0 + N) * P && z1 >= L0 * P && z0 < (L0 + N) * P; }
    /** in town, or within m blocks of it? */
    public boolean contains(int x, int z, int m) { return covers(x - m, z - m, x + m, z + m) && (column(x, z) >= LANE || edge(x, z) <= m); }
    public String district(int x, int z) { int i = Math.floorDiv(x, P) - K0, j = Math.floorDiv(z, P) - L0; return !in(i, j) || !contains(x, z, 24) ? null : st[id(i, j)] == BANK ? "滨江公园" : st[id(i, j)] == HILL ? "山地公园" : st[id(i, j)] == SEA ? "海滨" : WARD[ward[id(i, j)]]; }
    @Override public int ward(int x, int z) { return wardAt(x, z); }
    @Override public long h(long... v) { long[] w = new long[v.length + 1]; w[0] = seed; System.arraycopy(v, 0, w, 1, v.length); return Rand.hash(w); }
    int wardAt(int x, int z) { int i = Math.floorDiv(x, P) - K0, j = Math.floorDiv(z, P) - L0; return in(i, j) ? ward[id(i, j)] : SUBURB; }

    // ------------------------------------------------------------------ avenues over water and hills, expressways, underground
    private void roads() {
        for (int v = 0; v < 2; v++) for (int i = 0; i <= N; i++) {
            int k = (v == 0 ? K0 : L0) + i, o = (v == 0 ? L0 : K0) * P; if (Math.floorMod(k, 3) != 0) continue; int L = k * P, last = Integer.MIN_VALUE, first = Integer.MIN_VALUE, end = 0; boolean blocked = false, six = Math.floorMod(k, 6) == 0, ex = Math.floorMod(k, 6) == 3 && (Math.abs(i - C) == 15 || Math.abs(i - C) == 33); List<int[]> runs = new ArrayList<>(); int from = 0;
            for (int t = o + 1; t < o + N * P; t++) {
                int c = v == 0 ? column(L, t) : column(t, L); boolean open = c == STREET && (v == 0 ? river(L, t) : river(t, L)) > 6; if (c >= 0) blocked = true;
                if (open) { if (last != t - 1) { boolean link = false; if (last != Integer.MIN_VALUE && !blocked) { int gap = t - last; if (gap <= (ex ? 640 : six ? 460 : 130)) { links.add(new int[]{v, k, last, t, 0, ex ? 1 : 0}); link = true; } } if (!link) { if (last != Integer.MIN_VALUE) runs.add(new int[]{from, last}); from = t; } } if (first == Integer.MIN_VALUE) first = t; last = t; end = t; blocked = false; }
            }
            if (last != Integer.MIN_VALUE) runs.add(new int[]{from, last});
            if (ex) for (int[] r : runs) { int a = r[0], b = r[1]; if (Math.abs(i - C) == 33) { int mid = (v == 0 ? L0 : K0) * P + C * P; a = Math.max(a, mid - 33 * P - 6); b = Math.min(b, mid + 33 * P + 5); } if (b - a > 420) decks.add(new int[]{v, k, a, b}); }
            if (six && G - 40 > minY && first != Integer.MIN_VALUE && end - first > 700) tubes.add(new int[]{v, k, first, end});
        }
        for (int[] l : links) { boolean wet = true; int n = 0, w = 0; for (int t = l[2] + 8; t < l[3] - 4; t += 9) { int x = l[0] == 0 ? l[1] * P : t, z = l[0] == 0 ? t : l[1] * P, i = Math.floorDiv(x, P) - K0, j = Math.floorDiv(z, P) - L0; n++; if (river(x, z) < 0 || in(i, j) && st[id(i, j)] == SEA) w++; } wet = w * 2 >= n; int len = l[3] - l[2]; l[4] = !wet || l[5] == 1 ? 0 : len > 130 ? 1 + Math.floorMod((int) Rand.hash(seed, l[1], l[2]), 2) : len > 50 ? 3 : 0; }      // 1 suspension, 2 cable-stayed, 3 arch
    }
    /** a piece of pavement or street close to a place, where a traveller can be put down */
    public int[] door(Spot s) { for (int r = 0; r < 260; r += 3) for (int a = -r; a <= r; a += 3) for (int k = 0; k < 4; k++) { int x = s.x + (k < 2 ? a : k == 2 ? r : -r), z = s.z + (k == 0 ? r : k == 1 ? -r : a); if (street(x, z) && street(x + 2, z) && street(x - 2, z) && street(x, z + 2) && street(x, z - 2)) return new int[]{x, G + 1, z}; } return new int[]{s.x, G + 2, s.z}; }
    public Spot spot(String name) { for (Spot s : spots) if (s.name.equals(name)) return s; return spots.get(0); }
    /** nearest crossing of two underground lines with stairs to the street, or null */
    public Spot nearest(int x, int z) { Spot b = null; for (Spot s : spots) if (b == null || Math.hypot(s.x - x, s.z - z) < Math.hypot(b.x - x, b.z - z)) b = s; return b; }

    // ------------------------------------------------------------------ drawing
    public void generate(Out o) { MetroDraw.draw(this, o); }
}
