package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.List;

/** One city: a street grid inside a ring road, districts by distance from the centre and by sector,
 *  landmark superblocks (civic centre, stadium, central park), a green belt and a blended edge.
 *  Everything is computed from (seed, position) so any chunk can draw its own slice. */
public final class City {
    public static final int P = 56, BLEND = 48;
    public static final String ASPHALT = "yuushya:asphalt|minecraft:gray_concrete", WALK = "minecraft:smooth_stone", CURB = "minecraft:polished_andesite";
    public final int cx, cz, R, G;
    public final long seed;
    public final String type;
    final double ring;
    final String[] sector = new String[8];
    final List<int[]> supers = new ArrayList<>();       // {bi0, bj0, bi1, bj1, kind}
    static final int CIVIC = 0, STADIUM = 1, PARK = 2;

    public City(int cx, int cz, int R, int G, long seed) {
        this.cx = cx; this.cz = cz; this.R = R; this.G = G; this.seed = seed;
        ring = R - 14;
        Rand r = new Rand(Rand.hash(seed, 77));
        type = r.pick("jp", "jp", "nordic", "mixed");
        for (int i = 0; i < 8; i++)
            sector[i] = type.equals("mixed") ? r.pick("jp", "nordic", "jp") : r.chance(0.8) ? type : r.pick("jp", "nordic");
        sector[r.nextInt(8)] = "villa";
        supers.add(new int[]{-1, -1, 0, 0, CIVIC});
        double a = r.d() * Math.PI * 2;
        int[] st = sb((int) Math.floor(0.5 * ring * Math.cos(a) / P) - 1, (int) Math.floor(0.5 * ring * Math.sin(a) / P), 3, 2, STADIUM);
        if (fits(st)) supers.add(st);
        double b = a + Math.PI * (0.6 + 0.6 * r.d());
        int[] pk = sb((int) Math.floor(0.36 * ring * Math.cos(b) / P), (int) Math.floor(0.36 * ring * Math.sin(b) / P), 2, 2, PARK);
        if (fits(pk)) supers.add(pk);
    }
    private static int[] sb(int bi, int bj, int w, int d, int kind) { return new int[]{bi, bj, bi + w - 1, bj + d - 1, kind}; }
    private boolean fits(int[] s) {
        for (int[] o : supers) if (s[0] <= o[2] + 1 && s[2] >= o[0] - 1 && s[1] <= o[3] + 1 && s[3] >= o[1] - 1) return false;
        int[] rc = interior(s[0], s[1], s[2], s[3]);
        return corner(rc);
    }
    static int hw(int k) { return Math.floorMod(k, 3) == 0 ? 8 : 5; }
    /** local interior rect of blocks bi0..bi1 x bj0..bj1 */
    static int[] interior(int bi0, int bj0, int bi1, int bj1) {
        return new int[]{bi0 * P + hw(bi0), bj0 * P + hw(bj0), (bi1 + 1) * P - hw(bi1 + 1) - 1, (bj1 + 1) * P - hw(bj1 + 1) - 1};
    }
    boolean corner(int[] rc) {
        double lim = ring - 8;
        return Math.hypot(rc[0], rc[1]) < lim && Math.hypot(rc[2], rc[1]) < lim && Math.hypot(rc[0], rc[3]) < lim && Math.hypot(rc[2], rc[3]) < lim;
    }
    int[] superAt(int bi, int bj) {
        for (int[] s : supers) if (bi >= s[0] && bi <= s[2] && bj >= s[1] && bj <= s[3]) return s;
        return null;
    }
    public boolean covers(int minX, int minZ, int maxX, int maxZ) {
        int ex = R + BLEND;
        return maxX >= cx - ex && minX <= cx + ex && maxZ >= cz - ex && minZ <= cz + ex;
    }

    // ------------------------------------------------------------------ surfaces
    /** road info for a local column: {onV, pV, widthV, onH, pH, widthH, edgeDistV, edgeDistH} */
    private static int near(int l) { return Math.floorDiv(l + P / 2, P); }

    String surface(int lx, int lz) {
        double d = Math.hypot(lx, lz);
        if (d > ring + 6) return "minecraft:grass_block";
        if (Math.abs(d - ring) <= 6) {
            double e = Math.abs(d - ring);
            return e > 4 ? (e > 5 ? WALK : CURB) : e < 0.5 && Math.floorMod((int) (Math.atan2(lz, lx) * ring), 8) < 4 ? "minecraft:yellow_concrete" : ASPHALT;
        }
        int bi = Math.floorDiv(lx, P), bj = Math.floorDiv(lz, P);
        int[] s = superAt(bi, bj);
        if (s != null) {
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            if (lx >= rc[0] && lx <= rc[2] && lz >= rc[1] && lz <= rc[3]) return "minecraft:polished_andesite";
        }
        int kx = near(lx), kz = near(lz);
        int hx = hw(kx), hz = hw(kz), dx = lx - kx * P, dz = lz - kz * P;
        boolean onV = dx >= -hx && dx < hx, onH = dz >= -hz && dz < hz;
        if (onV && onH) {
            int pv = dx + hx, ph = dz + hz;
            boolean sv = pv < 3 || pv >= 2 * hx - 3, sh = ph < 3 || ph >= 2 * hz - 3;
            return sv && sh ? WALK : ASPHALT;
        }
        if (onV) return road(dx + hx, 2 * hx, lz, dz >= hz ? dz - hz : -hz - 1 - dz);
        if (onH) return road(dz + hz, 2 * hz, lx, dx >= hx ? dx - hx : -hx - 1 - dx);
        int[] rc = interior(bi, bj, bi, bj);
        return corner(rc) ? WALK : "minecraft:grass_block";
    }
    /** p = position across the road (0..w-1), along = coordinate along it, e = distance from the crossing street's edge */
    private static String road(int p, int w, int along, int e) {
        if (p < 3 || p >= w - 3) return p == 2 || p == w - 3 ? CURB : WALK;
        if (e < 5 && e >= 1 && (p & 1) == 0) return "minecraft:white_concrete";          // zebra crossing
        if (w == 16) {
            if (p == 7 || p == 8) return e < 7 ? "minecraft:yellow_concrete" : "minecraft:grass_block";  // median
            return ASPHALT;
        }
        if (p == w / 2 - 1 && e > 6 && Math.floorMod(along, 8) < 4) return "minecraft:white_concrete";
        return ASPHALT;
    }

    // ------------------------------------------------------------------ chunk generation
    public void generate(Out o) {
        // 1) terrain: flatten the city, blend the edge back into nature
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int lx = x - cx, lz = z - cz;
            double d = Math.hypot(lx, lz);
            if (d > R + BLEND) continue;
            int g = o.ground(x, z);
            if (d <= R) {
                o.clearAbove(x, z, G, true);
                if (g < G) { o.box(x, g + 1, z, x, G - 4, z, "minecraft:stone"); o.box(x, Math.max(g + 1, G - 3), z, x, G - 1, z, "minecraft:dirt"); }
                o.set(x, G, z, surface(lx, lz));
                if (g > G) o.set(x, G - 1, z, "minecraft:dirt");
            } else {
                double t = (d - R) / BLEND, s = t * t * (3 - 2 * t);
                int target = (int) Math.round(G + (g - G) * s);
                o.clearAbove(x, z, Math.max(g, target), false);
                if (target < g) { o.air(x, target + 1, z, x, g, z); o.set(x, target, z, "minecraft:grass_block"); }
                else if (target > g) { o.box(x, g + 1, z, x, target - 1, z, "minecraft:dirt"); o.set(x, target, z, "minecraft:grass_block"); }
                if (s < 0.9 && Math.floorMod(Rand.hash(seed, x, z), 61) == 0 && x - o.minX >= 3 && o.maxX - x >= 3 && z - o.minZ >= 3 && o.maxZ - z >= 3)
                    Parts.tree(o, x, target, z, new Rand(Rand.hash(seed, x, z, 5)), Math.floorMod(Rand.hash(x, z), 3) == 0 ? "birch" : "oak");
            }
        }
        // 2) street furniture: lamps, median trees, green-belt trees (looked up a little beyond the chunk so canopies continue)
        for (int x = o.minX - 4; x <= o.maxX + 4; x++) for (int z = o.minZ - 4; z <= o.maxZ + 4; z++) {
            int lx = x - cx, lz = z - cz;
            double d = Math.hypot(lx, lz);
            if (d > R) continue;
            if (d > ring + 7) {
                if (d < R - 1 && Math.floorMod(Rand.hash(seed, x, z, 9), 37) == 0)
                    Parts.tree(o, x, G, z, new Rand(Rand.hash(seed, x, z, 3)), Math.floorMod(Rand.hash(x, z, 1), 2) == 0 ? "cherry" : "oak");
                continue;
            }
            if (Math.abs(d - ring) <= 6) {
                if (Math.abs(Math.abs(d - ring) - 5) < 0.5 && Math.floorMod((int) Math.round(Math.atan2(lz, lx) * ring), 18) == 0 && Rand.hash(x, z) % 2 == 0)
                    Parts.lamp(o, x, G, z);
                continue;
            }
            if (superAt(Math.floorDiv(lx, P), Math.floorDiv(lz, P)) != null) continue;
            int kx = near(lx), kz = near(lz), hx = hw(kx), hz = hw(kz), dx = lx - kx * P, dz = lz - kz * P;
            boolean onV = dx >= -hx && dx < hx, onH = dz >= -hz && dz < hz;
            if (onV == onH) continue;
            int p = onV ? dx + hx : dz + hz, w = onV ? 2 * hx : 2 * hz, along = onV ? lz : lx;
            int e = onV ? (dz >= hz ? dz - hz : -hz - 1 - dz) : (dx >= hx ? dx - hx : -hx - 1 - dx);
            if ((p == 1 || p == w - 2) && e > 3 && Math.floorMod(along, 16) == 8) Parts.lamp(o, x, G, z);
            if (w == 16 && p == 7 && e > 8 && Math.floorMod(along, 10) == 5)
                Parts.tree(o, x, G, z, new Rand(Rand.hash(seed, x, z)), "small");
        }
        // 3) buildings
        int bi0 = Math.floorDiv(o.minX - cx - 8, P), bi1 = Math.floorDiv(o.maxX - cx + 8, P);
        int bj0 = Math.floorDiv(o.minZ - cz - 8, P), bj1 = Math.floorDiv(o.maxZ - cz + 8, P);
        java.util.Set<int[]> drawn = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int bi = bi0; bi <= bi1; bi++) for (int bj = bj0; bj <= bj1; bj++) block(o, bi, bj, drawn);
    }

    private Lot lot(int lx0, int lz0, int lx1, int lz1, Dir front) { return new Lot(cx + lx0, cz + lz0, cx + lx1, cz + lz1, G, front); }

    void block(Out o, int bi, int bj, java.util.Set<int[]> drawn) {
        int[] s = superAt(bi, bj);
        if (s != null) {
            if (drawn.contains(s)) return;
            drawn.add(s);
            int[] rc = interior(s[0], s[1], s[2], s[3]);
            if (!o.touches(cx + rc[0] - 8, cz + rc[1] - 8, cx + rc[2] + 8, cz + rc[3] + 8)) return;
            Lot lot = lot(rc[0], rc[1], rc[2], rc[3], Dir.S);
            Rand r = new Rand(Rand.hash(seed, s[0], s[1], s[4]));
            switch (s[4]) {
                case CIVIC: Civic.cityHall(o, lot, r); break;
                case STADIUM: Civic.stadium(o, lot, r); break;
                default: Civic.park(o, lot, r, !type.equals("nordic"));
            }
            return;
        }
        int[] rc = interior(bi, bj, bi, bj);
        if (!o.touches(cx + rc[0] - 8, cz + rc[1] - 8, cx + rc[2] + 8, cz + rc[3] + 8)) return;
        double mx = (rc[0] + rc[2]) / 2.0, mz = (rc[1] + rc[3]) / 2.0;
        double d = Math.hypot(mx, mz) / ring;
        int sec = (int) Math.floor((Math.atan2(mz, mx) + Math.PI) / (Math.PI * 2) * 8) & 7;
        String style = sector[sec];
        Rand r = new Rand(Rand.hash(seed, bi, bj));
        int x0 = rc[0], z0 = rc[1], x1 = rc[2], z1 = rc[3], zm = (z0 + z1) / 2, xm = (x0 + x1) / 2;
        if (!corner(rc)) {                                                   // cut by the ring road: only the lots that fit
            if (d * ring < ring - 12) rows(o, r, x0, z0, x1, z1, 12, 16, style.equals("villa") || style.equals("mixed") ? "jp" : style);
            return;
        }
        if (d < 0.36) {                                                       // downtown
            if (r.chance(0.1)) { Towers.plaza(o, lot(x0, z0, x1, z1, Dir.S), r); return; }
            int hmax = (int) (70 + 150 * Math.pow(1 - d / 0.36, 1.3));
            if (r.chance(0.5)) Towers.skyscraper(o, lot(x0, z0, x1, z1, r.chance(0.5) ? Dir.N : Dir.S), r, r.range(hmax * 3 / 5, hmax));
            else {
                Towers.skyscraper(o, lot(x0, z0, x1, zm, Dir.N), new Rand(r.next()), r.range(hmax / 2, hmax));
                Towers.skyscraper(o, lot(x0, zm + 1, x1, z1, Dir.S), new Rand(r.next()), r.range(hmax / 3, hmax * 4 / 5));
            }
            return;
        }
        if (d < 0.62 && !style.equals("villa")) {                            // midtown
            if (r.chance(0.08)) { Civic.park(o, lot(x0, z0, x1, z1, Dir.S), r, !style.equals("nordic")); return; }
            if (style.equals("nordic") && r.chance(0.55)) {
                Houses.nordicRow(o, lot(x0, z0, x1, zm, Dir.N), new Rand(r.next()));
                Houses.nordicRow(o, lot(x0, zm + 1, x1, z1, Dir.S), new Rand(r.next()));
                return;
            }
            if (style.equals("jp") && r.chance(0.35)) { rows(o, r, x0, z0, x1, z1, 7, 9, "machiya"); return; }
            int fl = Math.max(3, (int) (r.range(4, 9) * (1.4 - d)));
            boolean avenueV = Math.floorMod(bi, 3) == 0, avenueH = Math.floorMod(bj, 3) == 0;
            Lot[] q = {lot(x0, z0, xm, zm, Dir.N), lot(xm + 1, z0, x1, zm, Dir.N), lot(x0, zm + 1, xm, z1, Dir.S), lot(xm + 1, zm + 1, x1, z1, Dir.S)};
            for (int i = 0; i < 4; i++) {
                Rand ri = new Rand(r.next());
                if (i == 3 && ri.chance(0.25)) { Towers.konbini(o, q[i], ri); continue; }
                Towers.midrise(o, q[i], ri, fl + ri.range(-1, 2), ri.chance(0.4), avenueH || avenueV || ri.chance(0.3));
            }
            return;
        }
        if (style.equals("villa") && d >= 0.55) {                            // rich district: one estate per block
            Houses.villa(o, lot(x0, z0, x1, z1, r.chance(0.5) ? Dir.N : Dir.S), new Rand(r.next()));
            return;
        }
        if (r.chance(0.09)) { Civic.park(o, lot(x0, z0, x1, z1, Dir.S), r, !style.equals("nordic")); return; }
        if (!style.equals("nordic") && r.chance(0.06)) { Civic.shrine(o, lot(x0, z0, x1, z1, r.chance(0.5) ? Dir.N : Dir.S), r); return; }
        rows(o, r, x0, z0, x1, z1, 12, 16, style.equals("villa") ? "jp" : style);
    }

    /** two rows of lots (north row faces north street, south row faces south street) */
    void rows(Out o, Rand r, int x0, int z0, int x1, int z1, int wmin, int wmax, String kind) {
        int zm = (z0 + z1) / 2;
        for (int row = 0; row < 2; row++) {
            int a = x0;
            while (a <= x1) {
                int w = r.range(wmin, wmax);
                int b = Math.min(x1, a + w - 1);
                if (x1 - b < wmin) b = x1;
                Lot lot = row == 0 ? lot(a, z0, b, zm, Dir.N) : lot(a, zm + 1, b, z1, Dir.S);
                Rand ri = new Rand(r.next());
                if (!corner(new int[]{lot.x0 - cx, lot.z0 - cz, lot.x1 - cx, lot.z1 - cz})) { a = b + 1; continue; }
                String k = kind.equals("mixed") ? (ri.chance(0.5) ? "jp" : "nordic") : kind;
                if (k.equals("machiya") || (k.equals("jp") && lot.w() < 11)) Houses.machiya(o, lot, ri);
                else if (k.equals("jp") && ri.chance(0.05) && (a == x0 || b == x1)) Towers.konbini(o, lot, ri);
                else if (k.equals("jp")) Houses.japanese(o, lot, ri);
                else Houses.nordic(o, lot, ri);
                a = b + 1;
            }
        }
    }
}
