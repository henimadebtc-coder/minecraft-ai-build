package com.henima.amancity.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Decides where cities and villages are, from the world seed and the natural terrain, and draws
 *  whatever falls into a given chunk. Thread-safe. */
public final class WorldPlan {
    public static final int CITY_CELL = 2400, CITY_MARGIN = 520, VILLAGE_CELL = 448, VILLAGE_MARGIN = 90;
    public final long seed;
    final Sampler sampler;
    final ConcurrentHashMap<Long, Optional<City>> cities = new ConcurrentHashMap<>();
    final ConcurrentHashMap<Long, Optional<Village>> villages = new ConcurrentHashMap<>();

    /** metropolises: 0 = none, 1 = one within walking distance of the origin and more far away, 2 = only far away (worlds that
     *  were started before there were any, so that nothing changes near places people know) */
    final int metros; public static final int METRO_CELL = 24576, METRO_HALF = Metropolis.N * Metropolis.P / 2;
    final ConcurrentHashMap<Long, Optional<int[]>> metroSites = new ConcurrentHashMap<>(); final ConcurrentHashMap<Long, Metropolis> metroPlans = new ConcurrentHashMap<>();
    public WorldPlan(long seed, Sampler sampler) { this(seed, sampler, 0); }
    public WorldPlan(long seed, Sampler sampler, int metros) { this.seed = seed; this.sampler = sampler; this.metros = metros; }
    private Optional<int[]> metroSite(int a, int b) {
        if (metros == 0 || metros == 2 && a == 0 && b == 0) return Optional.empty();
        return metroSites.computeIfAbsent(key(a, b), k -> { if (a == 0 && b == 0) return Optional.ofNullable(Metropolis.find(sampler, seed, 0, 0, 5200, 7600)); Rand r = new Rand(Rand.hash(seed, 6006, a, b)); int[] p = Metropolis.find(sampler, seed, a * METRO_CELL + r.range(-3500, 3500), b * METRO_CELL + r.range(-3500, 3500), 0, 3500); return p == null || p[2] < 215 ? Optional.empty() : Optional.of(p); });
    }
    private int[] metroCell(int x, int z, int pad) { int a = Math.floorDiv(x + METRO_CELL / 2, METRO_CELL), b = Math.floorDiv(z + METRO_CELL / 2, METRO_CELL); Optional<int[]> s = metroSite(a, b); return s.isPresent() && Math.abs(x - s.get()[0]) < METRO_HALF + pad && Math.abs(z - s.get()[1]) < METRO_HALF + pad ? new int[]{a, b} : null; }
    private Metropolis metro(int a, int b) { int[] s = metroSite(a, b).orElse(null); return s == null ? null : metroPlans.computeIfAbsent(key(a, b), k -> new Metropolis(s[0], s[1], seed, sampler, -64)); }
    /** the metropolis whose square of 7 km contains (x, z), or null */
    public Metropolis metroAt(int x, int z) { if (metros == 0) return null; int[] c = metroCell(x, z, 0); return c == null ? null : metro(c[0], c[1]); }
    /** in the town itself? */
    public Metropolis metroTown(int x, int z) { Metropolis m = metroAt(x, z); return m != null && m.contains(x, z, 30) ? m : null; }
    public Metropolis metroNear(int x, int z) {
        if (metros == 0) return null; int a = Math.floorDiv(x + METRO_CELL / 2, METRO_CELL), b = Math.floorDiv(z + METRO_CELL / 2, METRO_CELL), ba = 0, bb = 0; double d = 1e18; for (int r = 1; r <= 3 && d > 1e17; r++) for (int i = a - r; i <= a + r; i++) for (int j = b - r; j <= b + r; j++) { Optional<int[]> s = metroSite(i, j); if (s.isEmpty()) continue; double e = Math.hypot(s.get()[0] - x, s.get()[1] - z); if (e < d) { d = e; ba = i; bb = j; } } return d > 1e17 ? null : metro(ba, bb);
    }
    static long key(int a, int b) { return ((long) a << 32) ^ (b & 0xffffffffL); }

    public Optional<City> city(int ci, int cj) {
        return cities.computeIfAbsent(key(ci, cj), k -> Optional.ofNullable(makeCity(ci, cj)));
    }
    private City makeCity(int ci, int cj) {
        Rand r = new Rand(Rand.hash(seed, 1001, ci, cj));
        boolean home = ci == 0 && cj == 0;
        if (!home && !r.chance(0.6)) return null;
        for (int t = 0; t < (home ? 10 : 5); t++) { City c = tryCity(ci, cj, home, t, r); if (c != null) return metros > 0 && metroCell(c.cx, c.cz, c.extent() + City.BLEND + 60) != null ? null : c; }      // look for a site the terrain allows
        return null;
    }
    private City tryCity(int ci, int cj, boolean home, int t, Rand r) {
        int cx = ci * CITY_CELL + r.range(CITY_MARGIN, CITY_CELL - CITY_MARGIN);
        int cz = cj * CITY_CELL + r.range(CITY_MARGIN, CITY_CELL - CITY_MARGIN);
        if (home) { cx = r.range(500, 850 + t * 100); cz = r.range(500, 850 + t * 100); }
        int R = r.range(280, 430);
        int[] h = new int[25];
        int n = 0;
        h[n++] = sampler.height(cx, cz);
        for (int ring = 1; ring <= 3; ring++)
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + ring * 0.3, rr = R * (ring == 1 ? 0.35 : ring == 2 ? 0.7 : 1.0);
                h[n++] = sampler.height(cx + (int) (Math.cos(a) * rr), cz + (int) (Math.sin(a) * rr));
            }
        int sea = sampler.seaLevel(), wet = 0;
        for (int v : h) if (v < sea) wet++;
        int[] s = h.clone();
        java.util.Arrays.sort(s);
        int spread = s[20] - s[4];
        if (wet > 5 || spread > 70) return null;
        int[] inner = java.util.Arrays.copyOfRange(h, 0, 17);
        java.util.Arrays.sort(inner);
        int G = Math.max(sea + 2, inner[8]);
        // culture and layout: hilly sites become terraced hillside cities, flat ones ring or square cities
        double c = r.d();
        String culture = c < 0.32 ? "jp" : c < 0.56 ? "cn" : c < 0.78 ? "hk" : "nordic";
        City.Layout layout;
        if (spread > 30 || (spread > 16 && r.chance(0.45))) layout = City.Layout.TERRAIN;
        else if (culture.equals("cn")) layout = r.chance(0.8) ? City.Layout.SQUARE : City.Layout.RING;
        else if (culture.equals("nordic")) layout = r.chance(0.75) ? City.Layout.RING : City.Layout.SQUARE;
        else layout = r.chance(0.5) ? City.Layout.SQUARE : City.Layout.RING;
        if (layout != City.Layout.TERRAIN && (spread > 34 || wet > 4)) return null;
        if (layout == City.Layout.SQUARE) R = Math.min(R, 400);
        return new City(cx, cz, R, G, Rand.hash(seed, 2002, ci, cj), culture, layout, sampler);
    }

    final ConcurrentHashMap<Long, Optional<Site>> sites = new ConcurrentHashMap<>();
    /** the industrial district that belongs to the city of this cell */
    public Optional<Site> site(int ci, int cj) {
        Optional<City> c = city(ci, cj); if (c.isEmpty()) return Optional.empty();
        return sites.computeIfAbsent(key(ci, cj), k -> Optional.ofNullable(Site.find(c.get(), ci * CITY_CELL, cj * CITY_CELL, CITY_CELL, sampler)).filter(s -> metros == 0 || metroCell((s.x0 + s.x1) / 2, (s.z0 + s.z1) / 2, 330) == null).map(s -> s.sample(sampler)));
    }

    public Optional<Village> village(int vi, int vj) {
        return villages.computeIfAbsent(key(vi, vj), k -> Optional.ofNullable(makeVillage(vi, vj)));
    }
    private Village makeVillage(int vi, int vj) {
        Rand r = new Rand(Rand.hash(seed, 3003, vi, vj));
        if (!r.chance(0.5)) return null;
        int cx = vi * VILLAGE_CELL + r.range(VILLAGE_MARGIN, VILLAGE_CELL - VILLAGE_MARGIN);
        int cz = vj * VILLAGE_CELL + r.range(VILLAGE_MARGIN, VILLAGE_CELL - VILLAGE_MARGIN);
        int R = r.range(46, 70);
        int ci = Math.floorDiv(cx, CITY_CELL), cj = Math.floorDiv(cz, CITY_CELL);
        for (int a = ci - 1; a <= ci + 1; a++) for (int b = cj - 1; b <= cj + 1; b++) {
            Optional<City> c = city(a, b);
            if (c.isPresent() && Math.hypot(c.get().cx - cx, c.get().cz - cz) < c.get().extent() + City.BLEND + R + Village.BLEND + 60) return null;
        }
        Metropolis town = metroAt(cx, cz); if (town != null && town.contains(cx, cz, 55) || town != null && (town.contains(cx - 80, cz, 40) || town.contains(cx + 80, cz, 40) || town.contains(cx, cz - 80, 40) || town.contains(cx, cz + 80, 40) || town.river(cx, cz) < 130)) return null;
        Optional<Site> site = site(ci, cj); if (site.isPresent() && site.get().contains(cx, cz, R + Village.BLEND + Site.BLEND)) return null;
        int sea = sampler.seaLevel();
        int[] h = new int[9];
        int n = 0;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) h[n++] = sampler.height(cx + i * R * 2 / 3, cz + j * R * 2 / 3);
        int[] s = h.clone();
        java.util.Arrays.sort(s);
        if (s[0] < sea + 1 || s[8] - s[0] > 12) return null;
        // the countryside shares the culture of the nearest city
        String cul = "jp"; double best = 1e18;
        for (int a = ci - 1; a <= ci + 1; a++) for (int b = cj - 1; b <= cj + 1; b++) { Optional<City> c = city(a, b); if (c.isPresent()) { double d = Math.hypot(c.get().cx - cx, c.get().cz - cz); if (d < best) { best = d; cul = c.get().culture; } } }
        return new Village(cx, cz, R, s[4], Rand.hash(seed, 4004, vi, vj), cul);
    }

    /** the metropolis is drawn separately, after the natural plants, so that no wild trees grow on its lawns and roofs. Returns
     *  the metropolis if this chunk belongs to it */
    public Metropolis generateMetro(Out o) { Metropolis m = metroAt((o.minX + o.maxX) / 2, (o.minZ + o.maxZ) / 2); if (m != null) m.generate(o); return m; }

    /** draw everything else that touches this chunk column */
    public void generate(Out o) {
        int ci0 = Math.floorDiv(o.minX, CITY_CELL), cj0 = Math.floorDiv(o.minZ, CITY_CELL);
        for (int a = ci0 - 1; a <= ci0 + 1; a++) for (int b = cj0 - 1; b <= cj0 + 1; b++) {
            Optional<City> c = city(a, b);
            if (c.isPresent() && c.get().covers(o.minX, o.minZ, o.maxX, o.maxZ)) c.get().generate(o);
        }
        Optional<Site> s = site(ci0, cj0); if (s.isPresent() && s.get().covers(o.minX, o.minZ, o.maxX, o.maxZ)) s.get().generate(o);
        int vi0 = Math.floorDiv(o.minX, VILLAGE_CELL), vj0 = Math.floorDiv(o.minZ, VILLAGE_CELL);
        for (int a = vi0 - 1; a <= vi0 + 1; a++) for (int b = vj0 - 1; b <= vj0 + 1; b++) {
            Optional<Village> v = village(a, b);
            if (v.isPresent() && v.get().covers(o.minX, o.minZ, o.maxX, o.maxZ)) v.get().generate(o);
        }
    }

    /** is (x, z) inside a city or village (where monsters must not spawn)? */
    public boolean protectedAt(int x, int z) {
        if (metroTown(x, z) != null) return true;
        int ci = Math.floorDiv(x, CITY_CELL), cj = Math.floorDiv(z, CITY_CELL);
        for (int a = ci - 1; a <= ci + 1; a++) for (int b = cj - 1; b <= cj + 1; b++) {
            Optional<City> c = city(a, b);
            if (c.isPresent() && Math.abs(x - c.get().cx) < c.get().extent() + 40 && Math.abs(z - c.get().cz) < c.get().extent() + 40 && c.get().dist(x - c.get().cx, z - c.get().cz) <= c.get().R + 16) return true;
        }
        Optional<Site> s = site(ci, cj); if (s.isPresent() && s.get().contains(x, z, 12)) return true;
        int vi = Math.floorDiv(x, VILLAGE_CELL), vj = Math.floorDiv(z, VILLAGE_CELL);
        for (int a = vi - 1; a <= vi + 1; a++) for (int b = vj - 1; b <= vj + 1; b++) {
            Optional<Village> v = village(a, b);
            if (v.isPresent() && Math.hypot(x - v.get().cx, z - v.get().cz) <= v.get().R + 16) return true;
        }
        return false;
    }

    /** nearest cities/villages to (x, z), for the locate command: each entry {x, z, radius, isCity} */
    public List<int[]> nearby(int x, int z, boolean cityWanted, int count) {
        List<int[]> out = new ArrayList<>();
        if (cityWanted) {
            Metropolis m = metroNear(x, z); if (m != null) { int[] d = m.door(m.spot("中央广场")); out.add(new int[]{d[0], d[2], 2800, 2, m.G}); }
            int ci = Math.floorDiv(x, CITY_CELL), cj = Math.floorDiv(z, CITY_CELL);
            for (int a = ci - 3; a <= ci + 3; a++) for (int b = cj - 3; b <= cj + 3; b++)
                city(a, b).ifPresent(c -> out.add(new int[]{c.cx, c.cz, c.R, 1, c.G}));
        } else {
            int vi = Math.floorDiv(x, VILLAGE_CELL), vj = Math.floorDiv(z, VILLAGE_CELL);
            for (int a = vi - 4; a <= vi + 4; a++) for (int b = vj - 4; b <= vj + 4; b++)
                village(a, b).ifPresent(v -> out.add(new int[]{v.cx, v.cz, v.R, 0, v.G}));
        }
        out.sort((p, q) -> Double.compare(Math.hypot(p[0] - x, p[1] - z), Math.hypot(q[0] - x, q[1] - z)));
        return out.size() > count ? out.subList(0, count) : out;
    }
    /** the culture of the city nearest to (x, z), "" if there is none in the neighbouring cells */
    public String cultureNear(int x, int z) {
        if (metroTown(x, z) != null) return "cn";
        int ci = Math.floorDiv(x, CITY_CELL), cj = Math.floorDiv(z, CITY_CELL);
        String cul = ""; double best = 1e18;
        for (int a = ci - 1; a <= ci + 1; a++) for (int b = cj - 1; b <= cj + 1; b++) {
            Optional<City> c = city(a, b);
            if (c.isEmpty()) continue;
            double d = Math.hypot(c.get().cx - x, c.get().cz - z);
            if (d < best) { best = d; cul = c.get().culture; }
        }
        return cul;
    }
    /** the closest city, looking at the neighbouring cells too */
    public Optional<City> cityNear(int x, int z) {
        City r = null; int ci = Math.floorDiv(x, CITY_CELL), cj = Math.floorDiv(z, CITY_CELL);
        for (int a = ci - 1; a <= ci + 1; a++) for (int b = cj - 1; b <= cj + 1; b++) { Optional<City> c = city(a, b); if (c.isPresent() && (r == null || Math.hypot(c.get().cx - x, c.get().cz - z) < Math.hypot(r.cx - x, r.cz - z))) r = c.get(); }
        return Optional.ofNullable(r);
    }
    public Optional<Site> siteOf(City c) { return site(Math.floorDiv(c.cx, CITY_CELL), Math.floorDiv(c.cz, CITY_CELL)); }
    public String cityType(int x, int z) {
        if (metroAt(x, z) != null) return "超一线城市";
        for (int a = Math.floorDiv(x, CITY_CELL) - 1; a <= Math.floorDiv(x, CITY_CELL) + 1; a++)
            for (int b = Math.floorDiv(z, CITY_CELL) - 1; b <= Math.floorDiv(z, CITY_CELL) + 1; b++) {
                Optional<City> c = city(a, b);
                if (c.isPresent() && c.get().cx == x && c.get().cz == z) return c.get().label();
            }
        return "";
    }
}
