package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The megacity: one endless city 4064 blocks high. Everything is a function of the seed and the position, so any chunk can
 *  be drawn on its own.
 *
 *  From top to bottom: space port 1600, cloud district 1080, sky streets 560, ground 64, undercity -400, works -860, farms
 *  and reservoirs -1320, foundations and lava -1900. Trunk towers every 336 blocks join all of them with express lifts.
 *  On the ground, wards of 672 blocks each have their own character (see {@link #ward}). */
public final class Mega implements MegaStreet.Town {
    public static final int MIN_Y = -2032, MAX_Y = 2032, P = 56, T = 336, G = 64, SEA = 61, BED = 50;
    public static final int PORT = 1600, CLOUD = 1080, SKY = 560, UNDER = -400, WORKS = -860, FARMS = -1320, ROOT = -1900, RING_Y = 1502, RING_R = 620;
    /** the four caverns: floor and underside of the slab above */
    static final int[] FLOOR = {ROOT, FARMS, WORKS, UNDER}, CEIL = {-1370, -910, -450, -60};
    public static final int CORE = 0, CBD = 1, IMPERIAL = 2, NEON = 3, HARBOR = 4, ESTATE = 5, PARK = 6, CAMPUS = 7, OLD = 8, LOW = 9;
    public static final String[] WARD = {"中枢区", "曼哈顿金融区", "皇城区", "新宿霓虹区", "港湾区", "住宅海", "中央公园区", "大学医疗城", "老城区", "低町住宅区"};
    static final int PX = 2, PZ = 4;                                              // the trunk in the middle of the pyramid city
    public final long seed;
    public Mega(long seed) { this.seed = Rand.hash(seed, 0x4D454741L); }

    // ------------------------------------------------------------------ the plan
    static int hw(int k) { return Math.floorMod(k, 3) == 0 ? 8 : 5; }
    static int fd(int a, int b) { return Math.floorDiv(a, b); }
    static int fm(int a, int b) { return Math.floorMod(a, b); }
    @Override public long h(long... v) { long[] w = new long[v.length + 1]; w[0] = seed; System.arraycopy(v, 0, w, 1, v.length); return Rand.hash(w); }
    int pct(long... v) { return (int) Math.floorMod(h(v), 100L); }

    /** character of the ward around (x, z); the eight round the centre are fixed so that everything is within reach */
    @Override public int ward(int x, int z) { return wardAt(fd(x, 2 * T), fd(z, 2 * T)); }
    int wardAt(int a, int b) {
        if (a == 0 && b == 0) return CORE; if (a == 1 && b == 0) return CBD; if (a == 0 && b == -1) return IMPERIAL; if (a == -1 && b == 0) return NEON; if (a >= 0 && a <= 1 && b >= 1 && b <= 2) return HARBOR;
        if (a == -1 && b == 1) return ESTATE; if (a == 1 && b == -1) return PARK; if (a == -1 && b == -1) return CAMPUS; if (a == -2 && b == 0) return LOW; if (a == 0 && b == -2) return OLD;
        int q = pct(1, a, b); return q < 16 ? CBD : q < 32 ? NEON : q < 41 ? IMPERIAL : q < 53 ? HARBOR : q < 71 ? ESTATE : q < 76 ? PARK : q < 83 ? CAMPUS : q < 91 ? OLD : LOW;
    }
    /** a shaft through the whole city in every fourth tile */
    static boolean pit(int ti, int tj) { return fm(ti - 1, 4) == 0 && fm(tj - 1, 4) == 0; }
    static boolean axis(int ti, int tj) { return ti == 0 && tj == 0; }
    /** platforms carried by the trunk of a tile: {height, half width} from low to high */
    static int[][] decks(int ti, int tj) {
        if (ti == PX && tj == PZ) return new int[][]{{300, 112}, {SKY, 140}, {820, 112}, {CLOUD, 84}};
        if (Math.abs(ti - PX) <= 1 && Math.abs(tj - PZ) <= 1 || fm(ti + tj, 2) != 0) return new int[0][];
        if (fm(ti, 2) != 0) return new int[][]{{SKY, 140}};
        return fm(ti, 4) == 0 && fm(tj, 4) == 0 ? new int[][]{{SKY, 140}, {CLOUD, 140}, {PORT, 196}} : new int[][]{{SKY, 140}, {CLOUD, 140}};
    }
    static boolean has(int ti, int tj, int y) { for (int[] d : decks(ti, tj)) if (d[0] == y) return true; return false; }
    static int mid(int t) { return t * T + 29; }                                  // middle of a trunk
    /** distance inside an octagonal platform; negative outside */
    static double oct(int dx, int dz, int half) { dx = Math.abs(dx); dz = Math.abs(dz); return Math.min(half - Math.max(dx, dz), (half * 1.63 - dx - dz) * .7071); }
    /** is there a deck or a bridge at height y over (x, z)? margin widens it */
    boolean deckAt(int x, int z, int y, int margin) {
        int ti = fd(x - 29 + T / 2, T), tj = fd(z - 29 + T / 2, T);
        for (int a = ti - 1; a <= ti + 1; a++) for (int b = tj - 1; b <= tj + 1; b++) for (int[] d : decks(a, b)) if (d[0] == y && oct(x - mid(a), z - mid(b), d[1]) >= -margin) return true;
        return y == SKY ? diag(x, z) <= 8 + margin : y == CLOUD && straight(x, z) <= 8 + margin;
    }
    boolean onDeck(int x, int z, int y) { int ti = fd(x - 29 + T / 2, T), tj = fd(z - 29 + T / 2, T); for (int a = ti - 1; a <= ti + 1; a++) for (int b = tj - 1; b <= tj + 1; b++) for (int[] d : decks(a, b)) if (d[0] == y && oct(x - mid(a), z - mid(b), d[1]) >= 0) return true; return false; }
    /** distance from the axis of a diagonal bridge of the sky streets, 1e9 when there is none */
    static double diag(int x, int z) {
        double best = 1e9; int ti = fd(x - 29, T), tj = fd(z - 29, T); int lx = x - mid(ti), lz = z - mid(tj);
        if (has(ti, tj, SKY) && has(ti + 1, tj + 1, SKY)) best = Math.abs(lx - lz) * .7071;
        if (has(ti + 1, tj, SKY) && has(ti, tj + 1, SKY)) best = Math.min(best, Math.abs(lx + lz - T) * .7071);
        return best;
    }
    /** the same for the long bridges between cloud decks, which follow the grid */
    static double straight(int x, int z) {
        double best = 1e9; int ti = fd(x - 29, 2 * T) * 2, tj = fd(z - 29, 2 * T) * 2; int ni = fd(x - 29 + T, 2 * T) * 2, nj = fd(z - 29 + T, 2 * T) * 2;
        if (has(ti, nj, CLOUD) && has(ti + 2, nj, CLOUD)) best = Math.abs(z - mid(nj));
        if (has(ni, tj, CLOUD) && has(ni, tj + 2, CLOUD)) best = Math.min(best, Math.abs(x - mid(ni)));
        return best;
    }
    /** how high a building on level y may grow over this rectangle */
    int cap(int x0, int z0, int x1, int z1, int y) {
        int c = y >= PORT ? MAX_Y - 40 : 1470;
        for (int d : new int[]{300, SKY, 820, CLOUD, PORT}) { if (d <= y + 20 || d - 48 > c) continue; for (int i = 0; i <= 4; i++) for (int j = 0; j <= 4; j++) if (deckAt(x0 + (x1 - x0) * i / 4, z0 + (z1 - z0) * j / 4, d, 6)) c = Math.min(c, d - 48); }
        if (Math.abs(ti(x0) - PX) <= 2 && Math.abs(ti(z0) - PZ) <= 2) c = Math.min(c, 240);          // keep clear of the pyramid's frame
        return c - y;
    }
    static int ti(int x) { return fd(x, T); }
    boolean pyramid(int x, int z) { return Math.max(Math.abs(x - mid(PX)), Math.abs(z - mid(PZ))) < 600; }

    /** a building plot on the ground: blocks k0..k1 x l0..l1 */
    static final class Plot { int k0, l0, k1, l1, id; Plot(int k0, int l0, int k1, int l1, int id) { this.k0 = k0; this.l0 = l0; this.k1 = k1; this.l1 = l1; this.id = id; }
        int x0() { return k0 * P + hw(k0); } int z0() { return l0 * P + hw(l0); } int x1() { return (k1 + 1) * P - hw(k1 + 1) - 1; } int z1() { return (l1 + 1) * P - hw(l1 + 1) - 1; }
        boolean same(Plot o) { return k0 == o.k0 && l0 == o.l0; } int n() { return (k1 - k0 + 1) * 10 + l1 - l0 + 1; } }
    static final int TRUNK = 1, SINGLE = 2, SUPER = 3, PIT = 4, AXIS = 5;
    Plot plot(int k, int l) {
        int ti = fd(k, 6), tj = fd(l, 6), a = fm(k, 6), b = fm(l, 6);
        if (a == 0 && b == 0) return new Plot(k, l, k, l, TRUNK);
        if (pit(ti, tj) || axis(ti, tj)) { if (a >= 1 && a <= 4 && b >= 1 && b <= 4) return new Plot(ti * 6 + 1, tj * 6 + 1, ti * 6 + 4, tj * 6 + 4, axis(ti, tj) ? AXIS : PIT); return new Plot(k, l, k, l, SINGLE); }
        int w = wardAt(fd(ti, 2), fd(tj, 2)); if (w == HARBOR) return new Plot(k, l, k, l, SINGLE);
        int qa = a / 3, qb = b / 3, q = pct(2, ti, tj, qa, qb), K = ti * 6 + qa * 3, L = tj * 6 + qb * 3; boolean first = qa == 0 && qb == 0;
        int full = w == IMPERIAL ? 40 : w == PARK ? 62 : w == NEON ? 15 : w == CAMPUS ? 0 : w == CBD ? 22 : w == OLD ? 12 : 0, wide = full + (w == CAMPUS ? 34 : w == CORE ? 34 : w == NEON || w == CBD ? 8 : 6), two = wide + (w == CBD ? 55 : w == CAMPUS ? 46 : w == ESTATE ? 34 : w == LOW ? 8 : 26);
        if (q < full && !first) return new Plot(K, L, K + 2, L + 2, SUPER);
        if (q < wide) { if (b % 3 >= 1) return new Plot(K, L + 1, K + 2, L + 2, SUPER); return new Plot(k, l, k, l, SINGLE); }
        if (q < two && a % 3 >= 1 && b % 3 >= 1) return new Plot(K + 1, L + 1, K + 2, L + 2, SUPER);
        return new Plot(k, l, k, l, SINGLE);
    }
    /** open water? only in harbour wards; quays along their rims, artificial islands inside */
    boolean wet(int k, int l) {
        int wa = fd(k, 12), wb = fd(l, 12); if (wardAt(wa, wb) != HARBOR) return false; int a = fm(k, 12), b = fm(l, 12); if (fm(k, 6) == 0 && fm(l, 6) == 0) return false;      // trunks stand on islands of their own
        if (a == 0 && wardAt(wa - 1, wb) != HARBOR || a == 11 && wardAt(wa + 1, wb) != HARBOR || b == 0 && wardAt(wa, wb - 1) != HARBOR || b == 11 && wardAt(wa, wb + 1) != HARBOR) return false;
        return pct(3, fd(k + 1, 3), fd(l + 1, 3)) >= 18;
    }
    /** what a ground column belongs to: null = street */
    Plot owner(int x, int z, Map<Long, Plot> memo) {
        int k = fd(x, P), l = fd(z, P), a = x - k * P, b = z - l * P, k0 = a < hw(k) ? k - 1 : k, k1 = a >= P - hw(k + 1) ? k + 1 : k, l0 = b < hw(l) ? l - 1 : l, l1 = b >= P - hw(l + 1) ? l + 1 : l;
        Plot p = memo(k0, l0, memo); if (k0 != k1 && !memo(k1, l0, memo).same(p) || l0 != l1 && !memo(k0, l1, memo).same(p) || k0 != k1 && l0 != l1 && !memo(k1, l1, memo).same(p)) return null; return p;
    }
    Plot memo(int k, int l, Map<Long, Plot> m) { return m.computeIfAbsent((long) k << 32 ^ l & 0xffffffffL, q -> plot(k, l)); }
    /** water under a street column: everything around it is water */
    boolean wetStreet(int x, int z) { int k = fd(x, P), l = fd(z, P), a = x - k * P, b = z - l * P, k0 = a < hw(k) ? k - 1 : k, k1 = a >= P - hw(k + 1) ? k + 1 : k, l0 = b < hw(l) ? l - 1 : l, l1 = b >= P - hw(l + 1) ? l + 1 : l; return wet(k0, l0) && wet(k1, l0) && wet(k0, l1) && wet(k1, l1); }

    // ------------------------------------------------------------------ names and destinations
    public static String stratum(int y) { return y >= PORT - 40 ? "天港" : y >= CLOUD - 60 ? "云上区" : y >= SKY - 60 ? "天街" : y >= CEIL[3] ? "地面城" : y >= CEIL[2] ? "下城" : y >= CEIL[1] ? "工业层" : y >= CEIL[0] ? "农水层" : "根基层"; }
    /** all stops of the express lifts in a trunk, bottom to top */
    public static int[] stops(int ti, int tj) { int[][] d = decks(ti, tj); int[] r = new int[5 + d.length]; System.arraycopy(FLOOR, 0, r, 0, 4); r[4] = G; for (int i = 0; i < d.length; i++) r[5 + i] = d[i][0]; return r; }
    /** the lobby door of the trunk of tile (ti, tj): where travellers arrive, on the pavement south of it */
    public static int[] gate(int ti, int tj) { return new int[]{ti * T + 29, tj * T + 47}; }
    /** interesting places: {tile x, tile z, level} with a name */
    public record Place(String name, int x, int y, int z) {}
    public List<Place> places(int x, int z) {
        List<Place> r = new ArrayList<>(); int ti = ti(x), tj = ti(z);
        r.add(at("中央车站前 · 天柱塔", 0, 0, G)); r.add(at("天港（航天发射场）", 0, 0, PORT)); r.add(at("云上区", 0, 0, CLOUD)); r.add(at("天街", 0, 0, SKY)); r.add(at("下城", 0, 0, UNDER)); r.add(at("工业层", 0, 0, WORKS)); r.add(at("农水层", 0, 0, FARMS)); r.add(at("根基层", 0, 0, ROOT));
        r.add(at("金融区", 2, 0, G)); r.add(at("皇城区", 0, -2, G)); r.add(at("霓虹区", -2, 0, G)); r.add(at("港湾 · 金字塔城", PX, PZ, G)); r.add(at("金字塔城空中层", PX, PZ, 820)); r.add(at("住宅海", -2, 2, G)); r.add(at("中央公园", 2, -2, G)); r.add(at("大学医疗城", -2, -2, G)); r.add(at("低町住宅区", -4, 0, G)); r.add(at("老城区", 0, -4, G)); r.add(at("天坑", 1, 1, G)); r.add(at("天坑底（生命树）", 1, 1, ROOT));
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (a != 0 || b != 0) r.add(at("附近：" + WARD[ward(mid(ti + a * 2), mid(tj + b * 2))] + (a == 0 ? "" : a > 0 ? "东" : "西") + (b == 0 ? "" : b > 0 ? "南" : "北"), ti + a * 2, tj + b * 2, G));
        return r;
    }
    private static Place at(String n, int ti, int tj, int y) { return new Place(n, gate(ti, tj)[0], y + 1, gate(ti, tj)[1]); }

    // ------------------------------------------------------------------ drawing
    public void generate(Out o) {
        Map<Long, Plot> memo = new HashMap<>(); columns(o, memo);
        Ground.lots(this, o, memo); MegaStreet.ground(this, o, memo); Depths.draw(this, o);
        int m = 200;
        for (int ti = ti(o.minX - m - 29); ti <= ti(o.maxX + m); ti++) for (int tj = ti(o.minZ - m - 29); tj <= ti(o.maxZ + m); tj++) Heights.decks(this, o, ti, tj);
        Heights.bridges(this, o); Heights.lines(this, o);
        for (int ti = ti(o.minX); ti <= ti(o.maxX); ti++) for (int tj = ti(o.minZ); tj <= ti(o.maxZ); tj++) { Trunk.draw(this, o, ti, tj); if (pit(ti, tj)) Depths.pit(this, o, ti, tj); }
        Heights.pyramid(this, o); Heights.ring(this, o);
    }
    private static final String[] ORE = {"coal", "copper", "iron", "gold", "redstone", "lapis", "diamond", "emerald"};
    /** rock between y0 and y1 with the odd vein in it */
    void rock(Out o, int x, int z, int y0, int y1) {
        for (int c = fd(y0, 4); c <= fd(y1, 4); c++) {
            long q = Rand.hash(seed, x >> 2, c, z >> 2); int v = (int) Math.floorMod(q, 41L); String base = c < 0 ? "minecraft:deepslate" : "minecraft:stone", ore = null;
            if (v == 0) { int d = (int) Math.floorMod(q >> 9, 100L); int i = c > -120 ? d < 40 ? 0 : d < 60 ? 1 : d < 90 ? 2 : 3 : d < 15 ? 0 : d < 40 ? 2 : d < 55 ? 3 : d < 75 ? 4 : d < 87 ? 5 : d < 97 ? 6 : 7; ore = "minecraft:" + (c < 0 ? "deepslate_" : "") + ORE[i] + "_ore"; }
            for (int y = Math.max(y0, c * 4); y <= Math.min(y1, c * 4 + 3); y++) o.set(x, y, z, ore != null && (Rand.hash(q, x, y, z) & 3) < 2 ? ore : base);
        }
    }
    private void columns(Out o, Map<Long, Plot> memo) {
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int ti = ti(x), tj = ti(z); double d = pit(ti, tj) ? Math.hypot(x - ti * T - 168, z - tj * T - 168) : 1e9; boolean hole = d < Depths.HOLE;
            o.set(x, MIN_Y, z, "minecraft:bedrock"); rock(o, x, z, MIN_Y + 1, ROOT - (hole ? 8 : 1));
            if (hole) continue;                                                    // the lake at the bottom is drawn with the shaft
            for (int i = 0; i < 3; i++) rock(o, x, z, CEIL[i] + 1, FLOOR[i + 1] - 1);
            Depths.floors(this, o, x, z);
            Plot p = owner(x, z, memo); boolean wet = p == null ? wetStreet(x, z) : p.id == SINGLE && wet(p.k0, p.l0);
            if (wet) { rock(o, x, z, CEIL[3] + 1, BED - 3); o.box(x, BED - 2, z, x, BED, z, Math.floorMod(Rand.hash(seed, x >> 2, z >> 2), 5) == 0 ? "minecraft:gravel" : "minecraft:sand"); o.box(x, BED + 1, z, x, SEA, z, "minecraft:water"); if (Math.floorMod(Rand.hash(seed, x, z), 23) == 0) o.set(x, BED + 1, z, "minecraft:kelp_plant"); }
            else { rock(o, x, z, CEIL[3] + 1, G - 4); o.box(x, G - 3, z, x, G - 1, z, "minecraft:dirt"); o.set(x, G, z, p == null ? "minecraft:gray_concrete" : "minecraft:smooth_stone"); }
            if (p == null) MegaStreet.surface(this, o, x, z, G, wet, ward(x, z));
            else if (!wet && p.id == SINGLE && HARBOR == ward(x, z)) quay(o, x, z, p);
        }
    }
    /** stone edge and railing where land meets water */
    private void quay(Out o, int x, int z, Plot p) { int e = Math.min(Math.min(x - p.x0(), p.x1() - x), Math.min(z - p.z0(), p.z1() - z)); if (e == 0) o.box(x, BED, z, x, G, z, "minecraft:light_gray_concrete"); }
}
