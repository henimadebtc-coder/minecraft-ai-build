package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.List;

/** The industrial district of a city: a fenced site on the flattest land outside town, with its own ground level, a road
 *  into the city (bridges over water, cuttings and banks elsewhere) and the plants of {@link Industry} along two inner roads. */
public final class Site {
    public static final int W = 460, D = 400, BLEND = 40, ROAD = 6;
    private static final int S0 = 222, S1 = 237, X0 = 160, X1 = 171;       // spine road and cross road, local coordinates
    private static final String ASPHALT = "minecraft:gray_concrete", LG = "minecraft:light_gray_concrete", YEL = "minecraft:yellow_concrete";
    /** id, u0, v0, wide, deep */
    private static final Object[][] PLAN = {
        {"solar_field", 10, 10, 60, 60}, {"wind_turbine", 20, 76, 40, 40}, {"wind_turbine", 20, 118, 40, 40}, {"ore_works", 86, 10, 130, 80}, {"depot", 116, 97, 100, 60},
        {"refinery", 242, 10, 130, 80}, {"fusion_hall", 380, 12, 70, 70}, {"solar_field", 242, 97, 60, 60}, {"solar_field", 308, 97, 60, 60}, {"wind_turbine", 396, 104, 40, 40},
        {"containment", 20, 186, 64, 64}, {"reactor_hall", 96, 175, 120, 90}, {"turbine_hall", 96, 273, 120, 56}, {"switchyard", 2, 268, 90, 60}, {"cooling_tower", 14, 337, 60, 60}, {"cooling_tower", 84, 337, 60, 60}, {"cooling_tower", 154, 337, 60, 60},
        {"collider", 244, 176, 210, 168}, {"wind_turbine", 246, 354, 40, 40}, {"wind_turbine", 330, 354, 40, 40}, {"wind_turbine", 414, 354, 40, 40}};
    public final int x0, z0, x1, z1, G; public final long seed; public final Dir front;
    public final int gateX, gateZ;
    private final Lot lot; private final List<Lot> lots = new ArrayList<>();
    private final int len, rx, rz; private final Dir out; private final double[] prof;          // the road: from (rx, rz) at the city's edge, len blocks in direction out

    private Site(City c, Dir out, int line, int gap, int[] end, int G, Sampler smp) {
        this.out = out; front = out.opp(); seed = Rand.hash(c.seed, 6100); this.G = G; int[] r = rect(c, out, line, gap); lot = new Lot(r[0], r[1], r[2], r[3], G, front); x0 = lot.x0; z0 = lot.z0; x1 = lot.x1; z1 = lot.z1;
        Frame f = new Frame(null, lot); for (Object[] p : PLAN) { int u = (Integer) p[1], v = (Integer) p[2]; lots.add(f.sub(u, v, u + (Integer) p[3] - 1, v + (Integer) p[4] - 1, 0, Frame.FRONT)); }
        gateX = f.x((S0 + S1) / 2, -4); gateZ = f.z((S0 + S1) / 2, -4);
        rx = end[0]; rz = end[1]; len = end[2]; prof = new double[len + 1]; int sea = smp.seaLevel(); double a = end[3], b = G;
        for (int i = 0; i <= len; i += 8) { double h = Math.max(sea + 3, smp.height(rx + out.dx * i, rz + out.dz * i)); for (int k = i; k < i + 8 && k <= len; k++) prof[k] = h; }
        double sl = Math.max(1 / 7.0, Math.abs(a - b) / Math.max(1, len - 8) * 1.05); for (int i = 0; i <= len; i++) prof[i] = Math.max(Math.max(a - sl * i, b - sl * (len - i)), Math.min(Math.min(a + sl * i, b + sl * (len - i)), prof[i]));
        for (int pass = 0; pass < 160; pass++) { double prev = prof[0]; for (int i = 1; i < len; i++) { double cur = prof[i]; prof[i] = (prev + cur * 2 + prof[i + 1]) / 4; prev = cur; } prof[0] = a; prof[len] = b; }
    }
    /** x0, z0, x1, z1 of the site lying in direction out of the city with its gate opposite street line `line` */
    private static int[] rect(City c, Dir out, int line, int gap) {
        boolean ax = out.alongX(); int lat = (ax ? c.cz : c.cx) + c.line(line, !ax), near = c.extent() + City.BLEND + BLEND + gap; Dir right = out.cw(); int s = ax ? right.dz : right.dx;      // lateral position of local u = 0
        int l0 = lat - s * ((S0 + S1 + 1) / 2), l1 = l0 + s * (W - 1), n0 = (ax ? c.cx + out.dx * near : c.cz + out.dz * near), n1 = n0 + (ax ? out.dx : out.dz) * (D - 1);
        return ax ? new int[]{Math.min(n0, n1), Math.min(l0, l1), Math.max(n0, n1), Math.max(l0, l1)} : new int[]{Math.min(l0, l1), Math.min(n0, n1), Math.max(l0, l1), Math.max(n0, n1)};
    }
    /** the best place for this city inside its own map cell */
    static Site find(City c, int cellX, int cellZ, int cell, Sampler smp) {
        double best = 1e18; Object[] b = null; int sea = smp.seaLevel(), m = BLEND + 12;
        for (Dir d : new Dir[]{Dir.E, Dir.S, Dir.W, Dir.N}) for (int gap : new int[]{0, 90, 180}) for (int line : new int[]{0, 3, -3}) {
            int[] r = rect(c, d, line, gap); if (r[0] - m < cellX || r[1] - m < cellZ || r[2] + m >= cellX + cell || r[3] + m >= cellZ + cell) continue;
            int[] end = road(c, d, line, gap); if (end == null) continue;
            int[] h = new int[20]; int n = 0, wet = 0; for (int i = 0; i < 5; i++) for (int j = 0; j < 4; j++) { int y = smp.height(r[0] + (r[2] - r[0]) * i / 4, r[1] + (r[3] - r[1]) * j / 3); h[n++] = y; if (y < sea) wet++; }
            java.util.Arrays.sort(h); int g = Math.max(sea + 2, h[9]); double cost = 0; for (int y : h) cost += Math.min(60, Math.abs(y - g)); cost += wet * 14 + gap * .5 + Math.abs(g - end[3]) * 2 + (line == 0 ? 0 : 6) + Math.max(0, g - 110) * 3;
            if (cost < best) { best = cost; b = new Object[]{d, line, gap, end, g}; }
        }
        return b == null ? null : new Site(c, (Dir) b[0], (Integer) b[1], (Integer) b[2], (int[]) b[3], (Integer) b[4], smp);
    }
    /** where the road leaves the city: {x, z, length to the gate, height}, or null if the river or a lake is in the way */
    private static int[] road(City c, Dir d, int line, int gap) {
        boolean ax = d.alongX(); int far = c.extent() + City.BLEND + BLEND + gap, lat = c.line(line, !ax); double lim = c.layout == City.Layout.RING ? c.ring + 5 : c.edge() + 1;
        for (int k = far; k > 60; k--) { int lx = ax ? d.dx * k : lat, lz = ax ? lat : d.dz * k; if (c.river && Math.min(c.lakeSD(lx, lz), Math.abs(c.riverSD(lx, lz))) < 16) return null; if (c.dist(lx, lz) <= lim) return new int[]{c.cx + lx, c.cz + lz, far - k, c.layout == City.Layout.TERRAIN ? (int) Math.round(c.landY(lx, lz)) : c.G}; }
        return null;
    }
    public boolean covers(int ax, int az, int bx, int bz) { return inRect(ax, az, bx, bz, BLEND) || onRoad(ax, az, bx, bz, ROAD + 24); }
    private boolean inRect(int ax, int az, int bx, int bz, int m) { return bx >= x0 - m && ax <= x1 + m && bz >= z0 - m && az <= z1 + m; }
    private boolean onRoad(int ax, int az, int bx, int bz, int m) { int ex = rx + out.dx * len, ez = rz + out.dz * len; return bx >= Math.min(rx, ex) - m && ax <= Math.max(rx, ex) + m && bz >= Math.min(rz, ez) - m && az <= Math.max(rz, ez) + m; }
    /** inside the fence or on the road */
    public boolean contains(int x, int z, int m) { return inRect(x, z, x, z, m) || onRoad(x, z, x, z, ROAD + m); }

    public void generate(Out o) {
        if (onRoad(o.minX, o.minZ, o.maxX, o.maxZ, ROAD + 24)) road(o);
        if (!inRect(o.minX, o.minZ, o.maxX, o.maxZ, BLEND)) return;
        Frame f = new Frame(o, lot);
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int u = f.u(x, z), v = f.v(x, z), a = Math.max(Math.max(-u, u - W + 1), 0), b = Math.max(Math.max(-v, v - D + 1), 0); double d = Math.hypot(a, b); if (d > BLEND) continue;
            if (v < 0 && Math.abs(across(x, z)) <= ROAD) continue;                                          // the road keeps its own level
            int g = o.ground(x, z); double t = d / BLEND, s = t * t * (3 - 2 * t); int target = d == 0 ? G : (int) Math.round(G + (g - G) * s);
            o.clearAbove(x, z, d == 0 ? G : Math.max(g, target), d == 0); if (target < g) o.air(x, target + 1, z, x, g, z); else if (target > g) o.box(x, g + 1, z, x, target - 1, z, d == 0 ? "minecraft:stone" : "minecraft:dirt");
            if (d > 0) { if (target != g) o.set(x, target, z, target < 63 ? "minecraft:sand" : "minecraft:grass_block"); continue; }
            o.set(x, G - 1, z, "minecraft:dirt"); o.set(x, G, z, ground(u, v));
        }
        for (int i = 0; i < PLAN.length; i++) { Lot l = lots.get(i); if (o.touches(l.x0 - 8, l.z0 - 8, l.x1 + 8, l.z1 + 8)) Registry.ALL.get((String) PLAN[i][0]).draw(o, l, new Rand(Rand.hash(seed, i))); }
        furniture(f);
    }
    private static boolean spine(int u) { return u >= S0 && u <= S1; }
    private static String ground(int u, int v) {
        if (spine(u)) { int k = u - S0; if (v >= X0 && v <= X1) return ASPHALT; return k <= 2 || k >= 13 ? k == 2 || k == 13 ? "minecraft:smooth_stone" : LG : (k == 7 || k == 8) && v % 8 < 4 ? YEL : ASPHALT; }
        if (v >= X0 && v <= X1) { int k = v - X0; return k <= 1 || k >= 10 ? LG : (k == 5 || k == 6) && u % 8 < 4 ? YEL : ASPHALT; }
        boolean lane = v >= 3 && v <= 8 || v >= 91 && v <= 95 && u > 72 || v >= 266 && v <= 271 && u < S0 || v >= 330 && v <= 335 && u < S0 || v >= 346 && v <= 350 && u > S1 || (u >= 75 && u <= 81) && v < X0 || (u >= 455 && u <= 458); return lane ? ASPHALT : "minecraft:grass_block";
    }
    private void furniture(Frame f) {
        for (int u = 0; u < W; u++) for (int v : new int[]{0, D - 1}) if (!(v == 0 && u >= S0 - 1 && u <= S1 + 1)) f.box(u, 1, v, u, u % 6 == 0 ? 4 : 3, v, u % 6 == 0 ? LG : "minecraft:iron_bars[" + f.along(true) + "]");
        for (int v = 0; v < D; v++) for (int u : new int[]{0, W - 1}) f.box(u, 1, v, u, v % 6 == 0 ? 4 : 3, v, v % 6 == 0 ? LG : "minecraft:iron_bars[" + f.along(false) + "]");
        // gate: a steel portal, guard houses, name board
        f.box(S0 - 3, 1, 1, S0 - 2, 11, 2, "minecraft:blue_concrete"); f.box(S1 + 2, 1, 1, S1 + 3, 11, 2, "minecraft:blue_concrete"); f.box(S0 - 3, 9, 1, S1 + 3, 11, 2, "minecraft:blue_concrete"); f.box(S0 - 3, 12, 1, S1 + 3, 12, 2, YEL); for (int u = S0; u <= S1; u += 3) f.set(u, 8, 1, "minecraft:sea_lantern");
        for (int s = 0; s < 2; s++) { int a = s == 0 ? S0 - 10 : S1 + 5; f.box(a, 0, 1, a + 5, 0, 2 + 4, "minecraft:smooth_stone"); f.box(a, 1, 2, a + 5, 4, 7, "minecraft:white_concrete"); f.box(a + 1, 1, 3, a + 4, 3, 6, Parts.AIR); f.box(a + 1, 2, 2, a + 4, 3, 2, "minecraft:glass"); f.set(a + 2, 4, 4, "minecraft:sea_lantern"); int du = s == 0 ? a + 5 : a; f.box(du, 1, 4, du, 2, 5, Parts.AIR); f.npc(a + 2, 1, 4, "soldier"); }
        f.sign(S0 - 3, 3, 0, Frame.FRONT, "安缦工业园", "全天开放参观", "左 核电站", "右 反物质研究所"); f.sign(S1 + 3, 3, 0, Frame.FRONT, "职工食堂免费", "左侧仓库旁", "矿石 化工 聚变", "请走铁桥参观");
        for (int v = 14; v < D - 6; v += 18) { if (v > X0 - 4 && v < X1 + 4) continue; for (int u : new int[]{S0 + 1, S1 - 1}) Parts.lamp(f.o, f.x(u, v), G, f.z(u, v)); if (v % 36 == 14) f.npc(S0 + 1, 1, v + 4, v % 72 == 14 ? "worker" : "engineer"); }
        for (int u = 10; u < W - 8; u += 18) if (!spine(u) && !spine(u + 3) && !spine(u - 3)) Parts.lamp(f.o, f.x(u, X0), G, f.z(u, X0));
        // steel visitors' bridge over the cross road from the reactor hall to the laboratory gate, with pipes slung below
        Plant.walk(f, 160, X0 + 8, 330, X0 + 10, 9, (u, v) -> true, Plant.NONE); for (int u = 160; u <= 330; u += 17) if (!spine(u)) { f.box(u, 1, X0 + 9, u, 8, X0 + 9, LG); f.box(u, 8, X0 + 8, u, 8, X0 + 10, LG); }
        String[] P = {"red", "yellow", "lime"}; for (int k = 0; k < 3; k++) f.box(161, 7, X0 + 8 + k, 329, 7, X0 + 8 + k, "minecraft:" + P[k] + "_concrete"); for (int u = 160; u <= 330; u += 17) if (!spine(u)) f.box(u, 1, X0 + 9, u, 8, X0 + 9, LG);
        Plant.flight(f, 150, X0 + 8, Frame.RIGHT, 0, 9, 3); f.box(159, 9, X0 + 8, 159, 9, X0 + 10, Plant.GRATE); f.box(159, 10, X0 + 8, 159, 10, X0 + 10, Parts.AIR); Plant.flight(f, 340, X0 + 8, Frame.LEFT, 0, 9, 3); f.box(331, 9, X0 + 8, 331, 9, X0 + 10, Plant.GRATE); f.box(331, 10, X0 + 8, 331, 10, X0 + 10, Parts.AIR);
        // trees in the green strips, vans on the lanes
        Rand r = new Rand(Rand.hash(seed, 7)); for (int k = 0; k < 60; k++) { int u = 4 + r.nextInt(W - 8), v = 4 + r.nextInt(D - 8); long h = r.next(); boolean free = ground(u, v).endsWith("grass_block"); for (Object[] p : PLAN) free &= u < (Integer) p[1] - 3 || v < (Integer) p[2] - 3 || u > (Integer) p[1] + (Integer) p[3] + 2 || v > (Integer) p[2] + (Integer) p[4] + 2; if (free && f.touches(u - 4, v - 4, u + 4, v + 4)) Parts.tree(f.o, f.x(u, v), G, f.z(u, v), new Rand(h), "birch"); }
        Plant.truck(f, 180, X0 + 2, 11, "minecraft:white_concrete"); Plant.truck(f, 300, X0 + 2, 11, "minecraft:orange_concrete"); Plant.truck(f, 120, 91, 11, "minecraft:light_blue_concrete");
    }
    /** signed distance from the middle of the road */
    private int across(int x, int z) { return (x - rx) * out.cw().dx + (z - rz) * out.cw().dz; }
    private void road(Out o) {
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int s = (x - rx) * out.dx + (z - rz) * out.dz, c = across(x, z), e = Math.abs(c); if (s < 0 || s >= len || e > ROAD + 18) continue;
            double h = prof[s]; int t = (int) Math.floor(h); int g = o.ground(x, z); boolean bridge = natural(o, s, t);
            if (e <= ROAD) {
                if (g > t) o.air(x, t + 1, z, x, g, z); o.clearAbove(x, z, t, true);
                String top = e == ROAD ? LG : e == 0 && s % 8 < 4 ? YEL : ASPHALT; o.set(x, t, z, top); if (h - t >= .5) o.set(x, t + 1, z, e == ROAD ? "minecraft:smooth_stone_slab[type=bottom]" : "minecraft:deepslate_tile_slab[type=bottom]");
                if (bridge) { o.box(x, t - 1, z, x, t - 1, z, LG); if (e == ROAD) { o.set(x, t + 1, z, "minecraft:stone_brick_wall"); } if (s % 16 == 8 && (e == 4 || e == 5) && g < t - 2) o.box(x, g, z, x, t - 2, z, LG); }
                else if (g < t) o.box(x, g + 1, z, x, t - 1, z, "minecraft:dirt");
            } else if (!bridge && s < len - 2) {
                double q = Math.min(1, (e - ROAD) / 17.0); q = q * q * (3 - 2 * q); int y = (int) Math.round(t + (g - t) * q); if (y == g) continue; if (s < 60 && y > g + 6) continue;
                o.clearAbove(x, z, Math.max(g, y), false); if (y < g) o.air(x, y + 1, z, x, g, z); else o.box(x, g + 1, z, x, y - 1, z, "minecraft:dirt"); o.set(x, y, z, "minecraft:grass_block");
            }
        }
        for (int s = 10; s < len - 4; s += 20) for (int c : new int[]{-ROAD - 1, ROAD + 1}) { int x = rx + out.dx * s + out.cw().dx * c, z = rz + out.dz * s + out.cw().dz * c, t = (int) Math.floor(prof[s]); if (o.touches(x - 2, z - 2, x + 2, z + 2)) { o.set(x, t, z, LG); Parts.lamp(o, x, t, z); } }
    }
    /** does this stretch need a bridge? decided from the road's own profile and sampled terrain, never from the chunk */
    private boolean natural(Out o, int s, int t) { return low[Math.min(low.length - 1, s / 8)] < t - 5; }
    private int[] low;
    Site sample(Sampler smp) { low = new int[len / 8 + 2]; for (int i = 0; i < low.length; i++) low[i] = smp.height(rx + out.dx * (i * 8 + 4), rz + out.dz * (i * 8 + 4)); return this; }
}
