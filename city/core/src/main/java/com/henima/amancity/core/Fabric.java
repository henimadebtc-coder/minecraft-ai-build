package com.henima.amancity.core;

/** Street-wall city blocks: a ring of joined houses that follows the real outline of the block (straight streets, a
 *  diagonal boulevard, a curved river bank), each house with its own width, height, colour, windows and roof, around a
 *  green courtyard reached through an archway. */
public final class Fabric {
    private Fabric() {}
    /** distance to the nearest public space, positive inside the building land (local or world coordinates, caller's choice) */
    public interface Edge { double s(int x, int z); }
    static final int DP = 13, SHOP = 5, FH = 4, CORNER = 13;

    static final String[] NORDIC = {"minecraft:red_terracotta", "minecraft:yellow_terracotta", "minecraft:orange_terracotta", "minecraft:white_terracotta", "minecraft:light_blue_terracotta", "minecraft:pink_terracotta", "minecraft:smooth_sandstone", "minecraft:bricks", "minecraft:light_gray_terracotta"};
    static final String[] JP = {"yuushya:white_worn_concrete|minecraft:white_concrete", "yuushya:light_gray_worn_concrete|minecraft:light_gray_concrete", "minecraft:gray_concrete", "minecraft:brown_terracotta", "minecraft:white_concrete", "minecraft:polished_deepslate", "minecraft:light_blue_terracotta", "minecraft:bricks", "yuushya:cream_worn_concrete|minecraft:white_terracotta"};
    static final String[] HK = {"minecraft:white_terracotta", "minecraft:pink_terracotta", "minecraft:light_blue_terracotta", "minecraft:yellow_terracotta", "minecraft:cyan_terracotta", "yuushya:cream_worn_concrete|minecraft:white_terracotta", "minecraft:lime_terracotta", "minecraft:light_gray_terracotta"};
    static final String[] CN = {"yuushya:gray_tile|minecraft:stone_bricks", "minecraft:white_concrete", "minecraft:bricks", "yuushya:cream_worn_concrete|minecraft:white_terracotta", "minecraft:light_gray_terracotta", "minecraft:red_terracotta"};

    /** one house in the row */
    static final class House {
        final long id; final int w, lift, floors, top, win, roof; final String wall, trim, glass, awning, use; final boolean balcony, signs, big; final int sign;
        House(long id, int w, String culture, int fmin, int fmax, boolean busy) {
            boolean corner = w == CORNER;
            this.id = id; this.w = w; lift = corner ? 9 : w / 2; Rand r = new Rand(id);
            boolean nd = culture.equals("nordic"), jp = culture.equals("jp"), hk = culture.equals("hk");
            floors = corner ? fmax : r.range(fmin, fmax); top = SHOP + floors * FH;
            wall = r.pick(nd ? NORDIC : jp ? JP : hk ? HK : CN);
            trim = nd ? "minecraft:white_concrete" : r.pick("minecraft:light_gray_concrete", "minecraft:white_concrete", "minecraft:gray_concrete", "minecraft:smooth_stone");
            win = r.nextInt(5); glass = r.pick("minecraft:glass", "minecraft:light_blue_stained_glass", "minecraft:light_gray_stained_glass", jp ? "minecraft:cyan_stained_glass" : "minecraft:glass");
            roof = nd ? 1 + r.nextInt(2) : culture.equals("cn") ? r.nextInt(2) : r.chance(.15) ? 1 : 0;       // 0 flat, 1 dark pitched, 2 tiled red
            awning = "minecraft:" + r.pick("red", "green", "blue", "orange", "white", "yellow", "black", "cyan") + "_wool";
            balcony = r.chance(nd ? .35 : .5); signs = !nd && r.chance(busy ? .9 : .35); big = busy && !nd && r.chance(.4); sign = r.nextInt(29);
            use = r.pick("home", "home", "office", hk || jp ? "restaurant" : "home", "home");
        }
    }

    /** draws every column of the block that lies in this chunk; (ox, oz) = world position of the local origin */
    public static void block(Out o, int ox, int oz, int[] rc, int G, Edge e, long seed, String culture, int fmin, int fmax, boolean busy) {
        boolean nd = culture.equals("nordic");
        int base = nd ? 9 : culture.equals("cn") ? 14 : busy ? 8 : 9;
        int[] w = new int[4], off = new int[4]; Rand r0 = new Rand(seed);
        for (int i = 0; i < 4; i++) { w[i] = base + r0.nextInt(4); off[i] = r0.nextInt(w[i]); }
        int gate = (rc[0] + rc[2]) / 2;                                  // archway through the south row
        java.util.HashMap<Long, House> houses = new java.util.HashMap<>();
        int x0 = Math.max(rc[0], o.minX - ox - 1), x1 = Math.min(rc[2], o.maxX - ox + 1), z0 = Math.max(rc[1], o.minZ - oz - 1), z1 = Math.min(rc[3], o.maxZ - oz + 1);
        if (x0 > x1 || z0 > z1) return;
        for (int lx = x0; lx <= x1; lx++) for (int lz = z0; lz <= z1; lz++) {
            double s = e.s(lx, lz);
            int x = ox + lx, z = oz + lz;
            if (s < 0) continue;
            if (s >= DP) { court(o, x, z, G, s, seed, culture); continue; }
            long[] q = seat(e, rc, lx, lz, w, off, seed);
            House h = houses.computeIfAbsent(q[0], k -> new House(k, (int) q[3], culture, fmin, fmax, busy));
            int t = (int) q[2]; Dir out = Dir.values()[(int) q[1]];
            boolean arch = q[1] == 2 && Math.abs(lx - gate) <= 1;
            if (s < 1) { front(o, x, z, G, h, t, out, arch, culture); continue; }
            // which neighbours are outside this house?
            boolean fr = s < 2, bk = s >= DP - 1, party = false;
            int over = 999;                                                // a lower neighbour on the other side: wall above its roof
            for (int k = 0; k < 4; k++) {
                int ax = lx + (k == 0 ? 1 : k == 2 ? -1 : 0), az = lz + (k == 1 ? 1 : k == 3 ? -1 : 0); double s2 = e.s(ax, az);
                if (s2 < 1 || s2 >= DP) continue;
                long[] n = seat(e, rc, ax, az, w, off, seed);
                if (n[0] == q[0]) continue;
                if (k < 2) party = true; else { House g = houses.computeIfAbsent(n[0], i -> new House(i, (int) n[3], culture, fmin, fmax, busy)); if (g.top < h.top) over = Math.min(over, g.top); }
            }
            boolean lift = !fr && !bk && !party && t == h.lift && s >= 7 && s < 8, edge = fr || bk || party;
            // pitched roofs: a ridge in the middle of the depth
            double rise = h.roof == 0 ? 0 : Math.min(Math.min(s - 1, DP - s), 6) * (h.roof == 1 ? .9 : .7);
            for (int y = 0; y <= h.top; y++) {
                boolean shop = y < SHOP, slab = y == 0 || y >= SHOP && (y - SHOP) % FH == 0;
                String b;
                if (arch && y >= 1 && y <= 4) { o.set(x, G + y, z, y == 4 && s < 2 ? h.trim : Parts.AIR); continue; }
                if (y == 0) b = lift ? Props.ELEVATOR : arch ? "minecraft:stone_bricks" : s < 2 ? "minecraft:polished_andesite" : shop && h.use.equals("home") ? "minecraft:spruce_planks" : "minecraft:smooth_quartz";
                else if (fr) b = shop ? shopFront(h, t, y) : facade(h, t, y, slab);
                else if (party || y > over) b = h.wall;
                else if (bk) b = slab ? h.trim : (y - SHOP) % FH == 2 && Math.floorMod(t, 3) == 1 && !shop ? h.glass : h.wall;
                else if (slab) b = lift ? Props.ELEVATOR : Math.floorMod(t, 4) == 2 && ((int) s == 4 || (int) s == 9) ? (Math.floorMod(Rand.hash(h.id, y, (int) s), 10) < 7 ? "minecraft:shroomlight" : "minecraft:sea_lantern") : y == h.top ? "minecraft:light_gray_concrete" : "minecraft:spruce_planks";
                else b = Parts.AIR;
                if (b != Parts.AIR || !edge) if (b != Parts.AIR) o.set(x, G + y, z, b);
            }
            if (h.roof == 0) {
                if (edge || over < 999) o.set(x, G + h.top + 1, z, h.trim);
                else if (lift) { o.set(x, G + h.top, z, Props.ELEVATOR); }
                else clutter(o, x, z, G + h.top + 1, h, t, s, out, culture);
            } else {
                int half = (int) Math.round(rise * 2), ry = h.top + half / 2;
                String full = h.roof == 1 ? "minecraft:deepslate_tiles" : "minecraft:bricks", sl = h.roof == 1 ? "minecraft:deepslate_tile_slab[type=bottom]" : "minecraft:brick_slab[type=bottom]";
                if (party || over < 999) for (int y = h.top + 1; y <= ry; y++) o.set(x, G + y, z, h.wall);
                o.set(x, G + ry, z, full); if (ry > h.top + 1) o.set(x, G + ry - 1, z, full);
                if ((half & 1) == 1) o.set(x, G + ry + 1, z, sl);
                boolean dormer = h.roof == 1 && t % 4 == 2 && s >= 2 && s < 3;
                if (dormer) { o.set(x, G + h.top + 1, z, h.trim); o.set(x, G + h.top + 2, z, "minecraft:glass"); o.set(x, G + h.top + 3, z, full); }
                if (t == 1 && s >= 6 && s < 7) for (int y = ry; y <= ry + 3; y++) o.set(x, G + y, z, "minecraft:bricks");
            }
            if (lift) {                                                   // a lamp over the lift in the shop and the keeper beside it
                o.set(x, G + SHOP - 1, z, "minecraft:lantern[hanging=true]");
                if (Math.floorMod(h.id, 10) < 6) o.npc(x + (out.alongX() ? 0 : 1), G + 1, z + (out.alongX() ? 1 : 0), Math.floorMod(h.id, 3) == 0 ? "chef" : "shopkeeper");
                if (Math.floorMod(h.id >> 5, 10) < 5) o.npc(x + (out.alongX() ? 0 : 1), G + SHOP + 1, z + (out.alongX() ? 1 : 0), h.use.equals("office") ? "office" : "resident");
            }
        }
        // furniture, one storey at a time
        Frame f = new Frame(o, new Lot(ox + rc[0], oz + rc[1], ox + rc[2], oz + rc[3], G, Dir.N));
        for (int y = 0, fl = 0; y < SHOP + fmax * FH; y = y == 0 ? SHOP : y + FH, fl++) {
            final int yy = y; String kind = fl == 0 ? (Math.floorMod(seed, 3) == 0 ? "restaurant" : "shop") : Math.floorMod(Rand.hash(seed, fl), 4) == 0 ? "office" : "home";
            Interior.fit(f, 0, 0, f.W - 1, f.D - 1, y, 3, kind, Rand.hash(seed, 9, fl), (u, v) -> {
                int lx = f.x(u, v) - ox, lz = f.z(u, v) - oz; double s = e.s(lx, lz);
                if (s < 3 || s >= DP - 2 || s >= 6 && s < 9) return false;   // keep a corridor past the lift
                if (Math.abs(lx - gate) <= 2 && lz > (rc[1] + rc[3]) / 2) return false;
                long[] q = seat(e, rc, lx, lz, w, off, seed);
                House h = houses.get(q[0]); if (h == null) h = new House(q[0], (int) q[3], culture, fmin, fmax, busy);
                int t = (int) q[2];
                return t > 0 && t < h.w - 1 && Math.abs(t - h.lift) > 1 && yy < h.top && (yy == 0 || (yy - SHOP) % FH == 0);
            });
        }
    }
    /** {house id, side the house faces (Dir ordinal), position along its front, width}. Block corners belong to one corner house. */
    private static long[] seat(Edge e, int[] rc, int x, int z, int[] w, int[] off, long seed) {
        double gx = e.s(x + 1, z) - e.s(x - 1, z), gz = e.s(x, z + 1) - e.s(x, z - 1);
        int side; int along;
        if (Math.abs(gx) > Math.abs(gz) + 1e-6) { side = gx > 0 ? 3 : 1; along = z; } else { side = gz > 0 ? 0 : 2; along = x; }
        int cx = Math.min(x - rc[0], rc[2] - x), cz = Math.min(z - rc[1], rc[3] - z);
        if (cx < CORNER && cz < CORNER) {
            int qx = x - rc[0] < rc[2] - x ? rc[0] : rc[2], qz = z - rc[1] < rc[3] - z ? rc[1] : rc[3];
            if (e.s(qx, qz) >= 0 && Math.abs(e.s(x, z) - Math.min(cx, cz)) < .5)          // a corner that no river or boulevard cuts off
                return new long[]{Rand.hash(seed, 77, qx, qz), side, side == 1 || side == 3 ? cz : cx, CORNER};
        }
        int n = Math.floorDiv(along + off[side], w[side]);
        return new long[]{Rand.hash(seed, side, n), side, Math.floorMod(along + off[side], w[side]), w[side]};
    }
    private static String shopFront(House h, int t, int y) {
        if (t == 0) return h.trim;
        if (t == h.w / 2 && y <= 2) return Parts.AIR;
        if (y == 4) return h.trim;
        return y == 1 && Math.floorMod(h.id, 3) == 0 ? h.wall : "minecraft:glass";
    }
    private static String facade(House h, int t, int y, boolean slab) {
        if (y == h.top) return h.trim;
        int fy = (y - SHOP) % FH;
        if (h.big && y > SHOP + 1 && y < SHOP + 2 * FH && t > 1 && t < h.w - 2) return screen(h, t, y);
        if (t == 0) return h.win == 2 ? h.trim : h.wall;
        switch (h.win) {
            case 0: return fy >= 2 && t % 3 != 0 ? h.glass : slab ? h.trim : h.wall;                 // pairs of windows
            case 1: return fy >= 2 && t % 2 == 1 ? h.glass : fy == 1 && t % 2 == 1 ? h.trim : h.wall;    // tall sashes with sills
            case 2: return slab ? h.trim : h.glass;                                                      // ribbon glass
            case 3: return fy == 0 ? h.wall : t % 4 == 0 ? h.wall : h.glass;                              // big studio windows
            default: return fy == 2 && t % 3 == 1 ? h.glass : fy == 0 && t % 3 == 1 ? h.trim : h.wall;    // small punched windows
        }
    }
    /** a glowing advertising screen: a few bold graphics in lamp blocks and concrete */
    private static String screen(House h, int t, int y) {
        int k = Math.floorMod(h.sign, 5), yy = y - SHOP - 2; double c = (t - (h.w - 1) / 2.0), d = yy - 2.5;
        String[] A = {"red", "blue", "magenta", "lime", "orange"}, G = {"minecraft:sea_lantern", "minecraft:ochre_froglight", "minecraft:pearlescent_froglight", "minecraft:verdant_froglight", "minecraft:sea_lantern"};
        String a = "minecraft:" + A[k] + "_concrete", g = G[k];
        switch (Math.floorMod(h.sign / 5, 4)) {
            case 0: return Math.hypot(c, d) < 2.3 ? g : a;                                  // disc
            case 1: return Math.floorMod(t + yy, 4) < 2 ? g : a;                            // stripes
            case 2: return yy < 2 ? a : Math.hypot(c, d + .5) < 2 ? "minecraft:ochre_froglight" : "minecraft:light_blue_concrete";   // sunrise
            default: return yy % 2 == 0 ? a : Math.floorMod(Rand.hash(h.id, t, yy), 5) == 0 ? a : g;   // lines of text
        }
    }
    /** the metre of pavement in front of the house: awnings, balconies, signs, air conditioners, planters */
    private static void front(Out o, int x, int z, int G, House h, int t, Dir out, boolean arch, String culture) {
        boolean nd = culture.equals("nordic"); Dir in = out.opp();
        if (!arch) o.set(x, G + 4, z, nd ? "minecraft:" + "dark_oak_slab[type=top]" : h.awning);
        if (h.balcony && t > 0 && t < h.w - 1 && h.win != 2 && !h.big) for (int y = SHOP + FH; y < h.top; y += FH) if ((y / FH + h.id) % 2 == 0 || nd) {
            o.set(x, G + y, z, "minecraft:smooth_stone_slab[type=top]"); o.set(x, G + y + 1, z, "minecraft:iron_bars[" + (out.alongX() ? "north=true,south=true" : "east=true,west=true") + "]");
        }
        long k = Rand.hash(h.id, t);
        if (!arch && t % 4 == 2 && t != h.w / 2) o.set(x, G + 3, z, "minecraft:lantern[hanging=true]");
        if (!nd && t > 0 && Math.floorMod(k, 5) == 0 && !h.big) { int y = SHOP + 1 + FH * (int) Math.floorMod(k >> 4, (long) h.floors); if (!h.balcony) o.set(x, G + y, z, Parts.ac(in)); }
        if (h.signs && t == h.w - 1) { int n = Math.min(h.top - SHOP - 2, 4 + (int) Math.floorMod(h.id >> 9, 6)); for (int i = 0; i < n; i++) o.set(x, G + SHOP + 1 + i, z, Parts.sign((h.sign + i / 2) % 29, in)); }
        if (h.signs && t == h.w / 2) o.set(x, G + SHOP, z, Parts.hanzi((int) Math.floorMod(h.id, 16), in));
        if (!arch && t == 1 && Math.floorMod(h.id, 4) == 0) o.set(x, G + 1, z, Props.plant(in));
        if (!arch && t == h.w - 2 && Math.floorMod(h.id, 5) == 1 && !nd) Props.vending(o, x, G + 1, z, in, h.sign);
        if (nd && t % 3 == 1 && !arch) { o.set(x, G + SHOP + 1, z, "minecraft:spruce_trapdoor[facing=" + out.id + ",half=top,open=false]"); o.set(x, G + SHOP + 2, z, Math.floorMod(k, 2) == 0 ? "minecraft:poppy" : "minecraft:allium"); }
    }
    private static void clutter(Out o, int x, int z, int y, House h, int t, double s, Dir out, String culture) {
        int d = (int) s;
        switch ((int) Math.floorMod(h.id >> 13, 5)) {
            case 0: if (t >= 2 && t <= 4 && d >= 9 && d <= 11) { o.set(x, y, z, "minecraft:iron_bars"); o.set(x, y + 1, z, "minecraft:light_gray_concrete"); o.set(x, y + 2, z, "minecraft:light_gray_concrete"); } break;   // water tank
            case 1: if (d % 3 == 0 && t % 3 == 1) o.set(x, y, z, "minecraft:smoker[facing=" + out.id + "]"); break;
            case 2: if (d >= 3 && d <= 10) { o.set(x, y - 1, z, "minecraft:grass_block"); if ((t * 5 + d * 3) % 7 < 3) o.set(x, y, z, Parts.leaves("azalea")); } break;                                          // roof garden
            case 3: if (d == 6 && t > 1 && t < h.w - 2) { for (int i = 0; i < 5; i++) o.set(x, y + 1 + i, z, i == 0 ? "minecraft:iron_bars" : (t + i) % 3 == 0 ? "minecraft:sea_lantern" : h.awning.replace("wool", "concrete")); o.set(x, y, z, "minecraft:iron_bars"); } break;   // roof billboard
            default: if (d == 5 && t == 2) for (int i = 0; i < 6; i++) o.set(x, y + i, z, "minecraft:iron_bars");
        }
    }
    private static void court(Out o, int x, int z, int G, double s, long seed, String culture) {
        long k = Rand.hash(seed, x, z, 4);
        boolean path = s < DP + 1.5;
        o.set(x, G, z, path ? "minecraft:stone_bricks" : "minecraft:grass_block");
        if (path) { if (Math.floorMod(k, 23) == 0) o.set(x, G + 1, z, Props.bikeRack(Dir.N)); return; }
        if (Math.floorMod(k, 9) == 0) o.set(x, G + 1, z, Math.floorMod(k >> 8, 2) == 0 ? "minecraft:azalea" : "minecraft:oxeye_daisy");
    }
    /** trees and lamps in the courtyard; called with a margin so that crowns cross chunk borders */
    public static void courtTrees(Out o, int ox, int oz, int[] rc, int G, Edge e, long seed, String kind) {
        for (int x = rc[0] + DP + 3; x <= rc[2] - DP - 3; x += 6) for (int z = rc[1] + DP + 3; z <= rc[3] - DP - 3; z += 6) {
            if (!o.touches(ox + x - 6, oz + z - 6, ox + x + 6, oz + z + 6) || e.s(x, z) < DP + 3) continue;
            long k = Rand.hash(seed, x, z, 8);
            if (Math.floorMod(k, 4) == 0) Parts.lamp(o, ox + x, G, oz + z); else Parts.tree(o, ox + x, G, oz + z, new Rand(k), kind);
            if (Math.floorMod(k, 7) == 1) o.npc(ox + x + 1, G + 1, oz + z + 1, "resident");
        }
    }
    /** a plain rectangular lot (gallery, tests) */
    public static void lot(Out o, Lot l, Rand r, String culture, int fmin, int fmax, boolean busy) {
        int[] rc = {0, 0, l.w() - 1, l.d() - 1}; long seed = r.next();
        Edge e = (x, z) -> Math.min(Math.min(x, l.w() - 1 - x), Math.min(z, l.d() - 1 - z));
        block(o, l.x0, l.z0, rc, l.y, e, seed, culture, fmin, fmax, busy);
        courtTrees(o, l.x0, l.z0, rc, l.y, e, seed, culture.equals("jp") ? "sakura" : "birch");
    }
}
