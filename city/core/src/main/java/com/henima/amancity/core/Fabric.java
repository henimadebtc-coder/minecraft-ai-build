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
        int[] rect; boolean measured;                                         // largest rectangle of free floor {x0, z0, x1, z1}, see plan()
        final long id; final int w, floors, top, win, roof; final String wall, trim, glass, awning, use; final boolean balcony, signs, big; final int sign;
        House(long id, int w, String culture, int fmin, int fmax, boolean busy) {
            boolean corner = w == CORNER;
            this.id = id; this.w = w; Rand r = new Rand(id);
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
        int base = nd ? 13 : culture.equals("cn") ? 15 : 13;
        int[] w = new int[4], off = new int[4]; Rand r0 = new Rand(seed);
        for (int i = 0; i < 4; i++) { int run = (i % 2 == 0 ? rc[2] - rc[0] : rc[3] - rc[1]) + 1 - 2 * CORNER; off[i] = Math.max(1, run); w[i] = Math.max(1, (int) Math.round(run / (double) (base + r0.nextInt(3)))); }     // off: free length between the corners, w: houses on it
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
            if (!h.measured) plan(h, e, rc, lx, lz, w, off, seed, side(e, rc, q[0], (int) q[1], lx, lz));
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
            boolean edge = fr || bk || party;
            // pitched roofs: a ridge in the middle of the depth
            double rise = h.roof == 0 ? 0 : Math.min(Math.min(s - 1, DP - s), 6) * (h.roof == 1 ? .9 : .7);
            for (int y = 0; y <= h.top; y++) {
                boolean shop = y < SHOP, slab = y == 0 || y >= SHOP && (y - SHOP) % FH == 0;
                String b;
                if (arch && y >= 1 && y <= 4) { o.set(x, G + y, z, y == 4 && s < 2 ? h.trim : Parts.AIR); continue; }
                if (y == 0) b = arch ? "minecraft:stone_bricks" : s < 2 ? "minecraft:polished_andesite" : shop && h.use.equals("home") ? "minecraft:spruce_planks" : "minecraft:smooth_quartz";
                else if (fr) b = shop ? shopFront(h, t, y) : facade(h, t, y, slab);
                else if (party || y > over) b = h.wall;
                else if (bk) b = slab ? h.trim : (y - SHOP) % FH == 2 && Math.floorMod(t, 3) == 1 && !shop ? h.glass : h.wall;
                else if (slab) b = Math.floorMod(t, 4) == 2 && ((int) s == 4 || (int) s == 9) ? (Math.floorMod(Rand.hash(h.id, y, (int) s), 10) < 7 ? "minecraft:shroomlight" : "minecraft:sea_lantern") : y == h.top ? "minecraft:light_gray_concrete" : "minecraft:spruce_planks";
                else b = Parts.AIR;
                if (b != Parts.AIR || !edge) if (b != Parts.AIR) o.set(x, G + y, z, b);
            }
            if (h.roof == 0) {
                if (edge || over < 999) o.set(x, G + h.top + 1, z, h.trim);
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
        }
        for (House h : houses.values()) rooms(o, ox, oz, rc, G, e, h, w, off, seed, gate, culture);
    }
    /** stairs along one party wall from a street door to the top floor; a shop below, a flat on every storey above */
    private static void rooms(Out o, int ox, int oz, int[] rc, int G, Edge e, House h, int[] w, int[] off, long seed, int gate, String culture) {
        int[] q = h.rect; if (q == null || q[2] - q[0] < 6 || q[3] - q[1] < 6 || !o.touches(ox + q[0] - 3, oz + q[1] - 3, ox + q[2] + 3, oz + q[3] + 3)) return;
        Dir side = Dir.values()[q[4]]; Frame f = new Frame(o, new Lot(ox + q[0], oz + q[1], ox + q[2], oz + q[3], G, side)); int W = f.W, D = f.D;
        boolean arch = q[4] == 2 && q[0] <= gate + 1 && q[2] >= gate - 1; int gu = arch ? f.u(ox + gate, oz + q[3]) : -99; if (arch && gu < 5) { if (W - gu < 6) return; }
        boolean shift = arch && gu < 5; int su = shift ? gu + 2 : 0; if (W - su < 8 && su > 0) return; if (D < SHOP + 2) return;
        int[] ys = new int[h.floors]; for (int i = 0; i < h.floors; i++) ys[i] = i == 0 ? 0 : SHOP + (i - 1) * FH; String wall = "minecraft:white_terracotta"; Rand r = new Rand(Rand.hash(h.id, 5));
        // ground floor: stair hall and shop
        int L0 = su + 3; f.box(su + 2, 1, 0, su + 2, SHOP - 1, D - 1, wall); f.box(su, 1, D - 1, su + 1, SHOP - 1, D - 1, wall);
        for (int v = -1; v >= -3; v--) { int lx = f.x(su + 1, v) - ox, lz = f.z(su + 1, v) - oz; double s = e.s(lx, lz); if (s >= 2) { f.box(su + 1, 1, v, su + 1, 3, v, AIR0); continue; } if (s >= 1) Rooms.door(f, su + 1, 1, v, Frame.BACK); break; }
        final int g0 = gu; String kind = h.use.equals("restaurant") ? "restaurant" : "shop"; long fs = Rand.hash(h.id, 9);
        Interior.fit(f, L0, 0, W - 1, D - 1, 0, SHOP - 1, kind, fs, (u, v) -> u >= L0 && u < W && v >= 1 && v < D && Math.abs(u - g0) > 2 && !(u == f.u(ox + (q[0] + q[2]) / 2, oz + (q[1] + q[3]) / 2)));
        f.set((L0 + W) / 2, SHOP - 1, D / 2, "minecraft:lantern[hanging=true]");
        if (Math.floorMod(h.id, 10) < 6 && Math.abs((L0 + W) / 2 - g0) > 2) f.npc((L0 + W) / 2, 1, 0, Math.floorMod(h.id, 3) == 0 ? "chef" : "shopkeeper");
        for (int i = 1; i < h.floors; i++) {
            int y = ys[i]; f.box(su, y, 0, su + 1, y, D - 1, "minecraft:smooth_stone"); f.box(su + 2, y + 1, 0, su + 2, y + FH - 1, D - 1, wall); int dv = 0; f.set(su + 1, y + 3, 0, "minecraft:lantern[hanging=true]");
            if (su > 0) { f.box(su - 1, y + 1, 0, su - 1, y + FH - 1, D - 1, wall); if (su >= 5) { Rooms.door(f, su - 1, y + 1, D - 1, Frame.LEFT); Rooms.flat(f, 0, 0, su - 2, D - 1, y, FH - 1, su - 1, D - 1, r.next()); } }
            if (h.use.equals("office") && i < 4) { Rooms.door(f, su + 2, y + 1, dv, Frame.RIGHT); Interior.fit(f, L0, 1, W - 1, D - 1, y, FH - 1, "office", r.next(), (u, v) -> u > L0 && u < W && v >= 1 && v < D); }
            else { Rooms.door(f, su + 2, y + 1, dv, Frame.RIGHT); Rooms.flat(f, L0, 0, W - 1, D - 1, y, FH - 1, su + 2, dv, r.next()); }
            if (Math.floorMod(h.id >> 5, 10) < 5 && i == 1) f.npc(su + 1, y + 1, 1, h.use.equals("office") ? "office" : "resident");
        }
        Rooms.stairs(f, su, Math.max(0, D - 2 - SHOP), ys, "spruce");
    }
    private static final String AIR0 = Parts.AIR;
    /** the largest rectangle of free floor of this house; the same whatever chunk asks */
    private static void plan(House h, Edge e, int[] rc, int x, int z, int[] w, int[] off, long seed, int side) {
        h.measured = true; boolean ax = side == 0 || side == 2; int R = h.w + 2, x0 = Math.max(rc[0], x - (ax ? R : 60)), x1 = Math.min(rc[2], x + (ax ? R : 60)), z0 = Math.max(rc[1], z - (ax ? 60 : R)), z1 = Math.min(rc[3], z + (ax ? 60 : R));
        int W = x1 - x0 + 1, D = z1 - z0 + 1; boolean[][] in = new boolean[W][D]; int bx0 = 999, bx1 = -999, bz0 = 999, bz1 = -999;
        for (int a = 0; a < W; a++) for (int b = 0; b < D; b++) { double s = e.s(x0 + a, z0 + b); if (s < 2 || s >= DP - 1) continue; in[a][b] = mine(h, e, rc, x0 + a, z0 + b, w, off, seed, side) && mine(h, e, rc, x0 + a + 1, z0 + b, w, off, seed, side) && mine(h, e, rc, x0 + a, z0 + b + 1, w, off, seed, side); }
        // largest rectangle by area (columns of heights)
        int[] up = new int[W]; int best = 0; int[] q = null;
        for (int b = 0; b < D; b++) for (int a = 0; a < W; a++) up[a] = in[a][b] ? up[a] + 1 : 0;
        java.util.Arrays.fill(up, 0);
        for (int b = 0; b < D; b++) { for (int a = 0; a < W; a++) up[a] = in[a][b] ? up[a] + 1 : 0; for (int a = 0; a < W; a++) { int m = up[a]; for (int c = a; c < W && m > 0; c++) { m = Math.min(m, up[c]); int area = m * (c - a + 1); if (area > best && m >= 5 && c - a >= 4) { best = area; q = new int[]{x0 + a, z0 + b - m + 1, x0 + c, z0 + b, side}; } } } }
        h.rect = q;
    }
    /** does this cell belong to the house, or lie outside every house (the back or front wall)? */
    private static boolean mine(House h, Edge e, int[] rc, int x, int z, int[] w, int[] off, long seed, int side) { double s = e.s(x, z); if (s < 1 || s >= DP) return true; return seat(e, rc, x, z, w, off, seed)[0] == h.id; }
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
        int p = along - (side % 2 == 0 ? rc[0] : rc[1]) - CORNER, run = off[side], N = w[side];
        if (p < 0) return new long[]{Rand.hash(seed, side, -1), side, p + CORNER, CORNER}; if (p >= run) return new long[]{Rand.hash(seed, side, 99), side, p - run, CORNER};
        int n = p * N / run; while (n > 0 && p < run * n / N) n--; while (p >= run * (n + 1) / N) n++; int a = run * n / N;
        return new long[]{Rand.hash(seed, side, n), side, p - a, run * (n + 1) / N - a};
    }
    /** which street the stairs of a house open to: its own side, for a corner house always the north or south street */
    private static int side(Edge e, int[] rc, long id, int side, int x, int z) {
        int cx = Math.min(x - rc[0], rc[2] - x), cz = Math.min(z - rc[1], rc[3] - z); if (cx < CORNER && cz < CORNER) return z - rc[1] < rc[3] - z ? 0 : 2; return side;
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
        if (!arch && t == 4 && t != h.w / 2 && Math.floorMod(h.id, 4) == 0) o.set(x, G + 1, z, Props.plant(in));
        if (!arch && t == h.w - 5 && t != h.w / 2 && Math.floorMod(h.id, 5) == 1 && !nd) Props.vending(o, x, G + 1, z, in, h.sign);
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
