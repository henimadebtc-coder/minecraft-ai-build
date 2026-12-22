package com.henima.amancity.core;

/** Countryside hamlet: a lane with farmhouses (some gassho-zukuri), a shrine, rice paddies around. */
public final class Village {
    public static final int BLEND = 24;
    public final int cx, cz, R, G;
    public final long seed;
    final boolean alongX;
    final java.util.List<Lot> lots = new java.util.ArrayList<>();
    final java.util.List<String> kinds = new java.util.ArrayList<>();

    public final String culture;
    public Village(int cx, int cz, int R, int G, long seed, String culture) {
        this.culture = culture;
        this.cx = cx; this.cz = cz; this.R = R; this.G = G; this.seed = seed;
        Rand r = new Rand(Rand.hash(seed, 31));
        alongX = r.chance(0.5);
        // lots on both sides of the main lane, then a shrine at the end of a side lane
        int reach = (int) (R * 0.62);
        for (int side = -1; side <= 1; side += 2) {
            int a = -reach;
            while (a + 13 <= reach) {
                int w = culture.equals("cn") ? r.range(18, 21) : r.range(14, 18);
                if (side < 0 && a <= 4 && a + w - 1 >= -4) { a = 5; continue; }   // keep the side lane free
                int d0 = side < 0 ? -2 - 15 : 3, d1 = d0 + 14;
                Dir front = side < 0 ? (alongX ? Dir.S : Dir.E) : (alongX ? Dir.N : Dir.W);
                lots.add(alongX ? new Lot(cx + a, cz + d0, cx + a + w - 1, cz + d1, G, front) : new Lot(cx + d0, cz + a, cx + d1, cz + a + w - 1, G, front));
                switch (culture) {
                    case "cn": kinds.add("siheyuan"); break;
                    case "nordic": kinds.add(r.chance(.3) ? "barn" : "nordic"); break;
                    case "hk": kinds.add(r.chance(.5) ? "stilt" : "tonglau"); break;
                    default: kinds.add(r.chance(0.45) ? "gassho" : "jp");
                }
                a += w + r.range(2, 6);
            }
        }
        int sv = -(int) (R * 0.55);
        lots.add(alongX ? new Lot(cx - 10, cz + sv - 24, cx + 10, cz + sv, G, Dir.S) : new Lot(cx + sv - 24, cz - 10, cx + sv, cz + 10, G, Dir.E));
        kinds.add(culture.equals("jp") ? "shrine" : culture.equals("nordic") ? "windmill" : "pagoda");
    }
    public boolean covers(int minX, int minZ, int maxX, int maxZ) {
        int ex = R + BLEND;
        return maxX >= cx - ex && minX <= cx + ex && maxZ >= cz - ex && minZ <= cz + ex;
    }
    boolean inLot(int x, int z, int m) {
        for (Lot l : lots) if (x >= l.x0 - m && x <= l.x1 + m && z >= l.z0 - m && z <= l.z1 + m) return true;
        return false;
    }

    public void generate(Out o) {
        int sv = -(int) (R * 0.55);
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            int lx = x - cx, lz = z - cz;
            double d = Math.hypot(lx, lz);
            if (d > R + BLEND) continue;
            int g = o.ground(x, z);
            int target;
            if (d <= R) target = G;
            else { double t = (d - R) / BLEND, s = t * t * (3 - 2 * t); target = (int) Math.round(G + (g - G) * s); }
            o.clearAbove(x, z, Math.max(g, target), false);
            if (target < g) o.air(x, target + 1, z, x, g, z);
            else if (target > g) o.box(x, g + 1, z, x, target - 1, z, "minecraft:dirt");
            String top = "minecraft:grass_block";
            int a = alongX ? lx : lz, b = alongX ? lz : lx;
            boolean lane = Math.abs(b) <= 1 && Math.abs(a) < R - 2;
            boolean side = Math.abs(a) <= 1 && b <= 0 && b >= sv;
            if (d <= R) {
                if (lane || side) top = "minecraft:dirt_path";
                else if (!inLot(x, z, 1) && d < R - 3) {
                    // rice paddies: 9x6 plots separated by grass bunds, a water channel through each plot
                    int pa = Math.floorMod(a, 9), pb = Math.floorMod(b, 6);
                    if (pa == 0 || pb == 0) top = "minecraft:grass_block";
                    else if (culture.equals("nordic") && Math.floorMod(Rand.hash(seed, Math.floorDiv(a, 27), Math.floorDiv(b, 18), 3), 3) == 0) {   // fenced sheep pasture in place of wheat
                        boolean fence = Math.floorMod(a, 27) == 1 || Math.floorMod(b, 18) == 1; if (Math.floorMod(Rand.hash(x, z), 5) == 0) o.set(x, target + 1, z, "minecraft:grass"); if (fence && Math.floorMod(a, 27) != 13) o.set(x, target + 1, z, "minecraft:spruce_fence"); }
                    else if (pb == 3) top = "minecraft:water";
                    else {
                        top = "minecraft:farmland[moisture=7]";
                        long h = Rand.hash(seed, Math.floorDiv(a, 9), Math.floorDiv(b, 6));
                        int age = Math.floorMod(h, 4) == 0 ? 7 : 3 + (int) Math.floorMod(h >> 8, 4);
                        o.set(x, target + 1, z, "minecraft:wheat[age=" + age + "]");
                    }
                }
            }
            if (top.equals("minecraft:dirt_path") || top.equals("minecraft:water")) o.set(x, target - 1, z, "minecraft:dirt");
            o.set(x, target, z, top);
        }
        for (int i = 0; i < lots.size(); i++) {
            Lot l = lots.get(i);
            if (!o.touches(l.x0 - 6, l.z0 - 6, l.x1 + 6, l.z1 + 6)) continue;
            Rand r = new Rand(Rand.hash(seed, i));
            switch (kinds.get(i)) {
                case "gassho": Houses.gassho(o, l, r); break;
                case "shrine": Civic.shrine(o, l, r); break;
                case "siheyuan": China.siheyuan(o, l, r); break;
                case "nordic": Houses.nordic(o, l, r); break;
                case "tonglau": HongKong.tongLau(o, l, r); break;
                case "barn": Rural.barn(o, l, r); break;
                case "stilt": Rural.stilt(o, l, r); break;
                case "windmill": Rural.windmill(o, l, r); break;
                case "pagoda": Rural.pagoda(o, l, r); break;
                default: Houses.japanese(o, l, r);
            }
        }
        // farmers out in the paddies
        Rand fr = new Rand(Rand.hash(seed, 77));
        for (int k = 0; k < 4; k++) {
            double a = fr.d() * Math.PI * 2, rr = R * (0.6 + 0.3 * fr.d());
            int x = cx + (int) (Math.cos(a) * rr), z = cz + (int) (Math.sin(a) * rr);
            if (!inLot(x, z, 2)) o.npc(x, G + 1, z, "farmer");
        }
        // a few cherry and pine trees along the lane, utility poles
        for (int k = -R + 6; k < R - 6; k += 11) {
            long h = Rand.hash(seed, k);
            int a = k, b = (h & 1) == 0 ? 3 : -3;
            int x = cx + (alongX ? a : b), z = cz + (alongX ? b : a);
            if (inLot(x, z, 1) || !o.touches(x - 4, z - 4, x + 4, z + 4)) continue;
            if (Math.floorMod(h, 3) == 0) Parts.tree(o, x, G, z, new Rand(h), culture.equals("jp") ? ((h & 2) == 0 ? "cherry" : "pine") : culture.equals("nordic") ? ((h & 2) == 0 ? "birch" : "pine") : culture.equals("cn") ? ((h & 2) == 0 ? "ginkgo" : "pine") : "oak");
            else { o.box(x, G + 1, z, x, G + 7, z, "minecraft:spruce_fence"); o.set(x, G + 8, z, "minecraft:lantern[hanging=false]"); }
        }
    }
}
