package com.henima.amancity.core;

/** Life in the streets: traffic, bus stops, power lines, covered shopping streets, footbridges, expressway ramps,
 *  river bridges and boats. Everything sits in numbered slots along the street lines, so chunks always agree. */
final class Street {
    private Street() {}
    static final String BAR = "minecraft:iron_bars";
    static void draw(City c, Out o) {
        for (int axis = 0; axis < 2; axis++) {
            boolean v = axis == 0;                                             // v: the street runs along z
            int a0 = (v ? o.minX - c.cx : o.minZ - c.cz) - 12, a1 = (v ? o.maxX - c.cx : o.maxZ - c.cz) + 12, b0 = (v ? o.minZ - c.cz : o.minX - c.cx) - 26, b1 = (v ? o.maxZ - c.cz : o.maxX - c.cx) + 26;
            for (int k = c.blk(a0, v) - 1; k <= c.blk(a1, v) + 2; k++) {
                int L = c.line(k, v), h = City.hw(k);
                if (L + h < a0 || L - h > a1 || Math.abs(L) > c.R) continue;
                for (int n = Math.floorDiv(b0, 13); n <= Math.floorDiv(b1, 13) + 1; n++) slot(c, o, v, k, L, h, n);
                for (int j = c.blk(b0, !v) - 1; j <= c.blk(b1, !v) + 1; j++) segment(c, o, v, k, L, h, j);
            }
        }
        if (c.river) boats(c, o);
    }
    /** plain street surface (no crossing, river, landmark, boulevard)? */
    static boolean ok(City c, boolean v, int L, int h, int along) {
        int lx = v ? L : along, lz = v ? along : L;
        if (c.dist(lx, lz) > c.edge() - 4 || c.superAt(c.blk(lx, true), c.blk(lz, false)) != null || c.superAt(c.blk(v ? L - 1 : lx, true), c.blk(v ? lz : L - 1, false)) != null) return false;
        int j = c.blk(along, !v), e = Math.min(along - c.line(j, !v) - City.hw(j), c.line(j + 1, !v) - City.hw(j + 1) - 1 - along);
        return e > 6 && c.riverSD(lx, lz) > 14 && c.diagSD(lx, lz) > 9 && !c.oldTown(lx, lz) && !(c.culture.equals("cn") && c.layout == City.Layout.SQUARE && Math.abs(k(c, v, L)) == c.kIn);
    }
    private static int k(City c, boolean v, int L) { return c.near(L, v); }
    /** world x/z of (across a, along b) */
    static int wx(City c, boolean v, int a, int b) { return c.cx + (v ? a : b); }
    static int wz(City c, boolean v, int a, int b) { return c.cz + (v ? b : a); }

    private static void slot(City c, Out o, boolean v, int k, int L, int h, int n) {
        int al = n * 13 + 3; Rand r = new Rand(Rand.hash(c.seed, 501, v ? 1 : 0, k, n));
        boolean exp = c.isExpress(k) && Math.abs(al) < Math.abs(L) - 12;
        if (exp) {                                                             // traffic on the elevated ring
            if (r.chance(.30)) { boolean near = r.chance(.5); vehicle(c, o, v, L, h, near ? 2 : 9, al, c.G + 9, near ^ !c.leftHand(), r, false); }
            if (r.chance(.30) && h == 8) { boolean near = r.chance(.5); vehicle(c, o, v, L, h, near ? 5 : 12, al, c.G + 9, near ^ !c.leftHand(), r, false); }
        }
        if (c.node != null || !ok(c, v, L, h, al) || !ok(c, v, L, h, al + 10)) return;
        int j = c.blk(al, !v);
        if (c.ped(v, k, j)) return;
        boolean ramp = c.onRamp(v ? L : al, v ? al : L) || c.onRamp(v ? L : al + 10, v ? al + 10 : L);
        // p: distance from the street's low edge; lanes 3-6 and 9-12 on avenues, 3-6 on side streets
        if (h == 8 && !ramp) {
            if (r.chance(.34)) vehicle(c, o, v, L, h, 3, al, c.G, !c.leftHand(), r, true);
            if (r.chance(.34)) vehicle(c, o, v, L, h, 11, al, c.G, c.leftHand(), r, true);
            if (!exp && !c.isExpress(k)) { if (r.chance(.16)) vehicle(c, o, v, L, h, 5, al, c.G, !c.leftHand(), r, false); if (r.chance(.16)) vehicle(c, o, v, L, h, 9, al, c.G, c.leftHand(), r, false); }
        } else if (h != 8 && r.chance(.22)) vehicle(c, o, v, L, h, r.chance(.5) ? 3 : 5, al, c.G, r.chance(.5), r, true);
        for (int side = 0; side < 2; side++) {                                 // pavement: bins, hydrants, letter boxes, bikes, people
            int a = L - h + (side == 0 ? 0 : 2 * h - 1), x = wx(c, v, a, al + 5), z = wz(c, v, a, al + 5); Dir back = v ? (side == 0 ? Dir.W : Dir.E) : (side == 0 ? Dir.N : Dir.S);
            int q = r.nextInt(100);
            if (q < 7) o.set(x, c.G + 1, z, Props.bin(back)); else if (q < 11) o.set(x, c.G + 1, z, Props.hydrant(back)); else if (q < 14) o.set(x, c.G + 1, z, Props.mailbox(back));
            else if (q < 22) for (int i = 0; i < 3; i++) o.set(wx(c, v, a, al + 5 + i), c.G + 1, wz(c, v, a, al + 5 + i), Props.bikeRack(back));
            else if (q < 27 && !c.culture.equals("nordic")) Props.vending(o, x, c.G + 1, z, back, q);
            else if (q < 34) o.npc(x, c.G + 1, z, r.chance(.3) ? "office" : "resident");
        }
    }

    static final String[] BODY = {"white", "black", "light_gray", "gray", "red", "blue", "white", "cyan", "black"};
    /** p = lane offset of the vehicle's low side; fwd = drives toward +along */
    static void vehicle(City c, Out o, boolean v, int L, int h, int p, int al, int y, boolean fwd, Rand r, boolean parked) {
        int kind = r.nextInt(100), len = 5, w = 2; String body = "minecraft:" + r.pick(BODY) + "_concrete", roof = null; long id = r.next();
        if (kind < 16) { body = c.culture.equals("hk") ? "minecraft:red_concrete" : c.culture.equals("cn") ? "minecraft:yellow_concrete" : c.culture.equals("jp") ? "minecraft:green_concrete" : "minecraft:black_concrete"; roof = c.culture.equals("hk") ? "light_gray" : "yellow"; }
        boolean truck = kind >= 16 && kind < 28, bus = kind >= 28 && kind < 37 && !parked && h == 8;
        if (truck) len = 7; if (bus) { len = 10; }
        int a = L - h + p;
        int x0 = wx(c, v, a, al), z0 = wz(c, v, a, al), x1 = wx(c, v, a + w - 1, al + len - 1), z1 = wz(c, v, a + w - 1, al + len - 1);
        if (!o.touches(x0, z0, x1, z1)) return;
        String glass = "minecraft:black_stained_glass", rc = roof != null ? roof : body.replace("minecraft:", "").replace("_concrete", "");
        for (int i = 0; i < len; i++) for (int j = 0; j < w; j++) {
            int f = fwd ? i : len - 1 - i, x = wx(c, v, a + j, al + i), z = wz(c, v, a + j, al + i);
            if (bus) {
                String b = new String[]{"red", "green", "blue", "yellow"}[(int) Math.floorMod(id, 4)] + "_concrete";
                o.set(x, y + 1, z, "minecraft:" + b); o.set(x, y + 2, z, f % 4 == 0 && f > 0 && f < len - 1 ? "minecraft:" + b : glass); o.set(x, y + 3, z, "minecraft:white_concrete");
            } else if (truck) {
                if (f >= 5) { o.set(x, y + 1, z, body); o.set(x, y + 2, z, glass); o.set(x, y + 3, z, "minecraft:" + rc + "_carpet"); }
                else { o.set(x, y + 1, z, f == 0 || f == 4 ? "minecraft:gray_concrete" : "minecraft:light_gray_concrete"); o.set(x, y + 2, z, "minecraft:white_concrete"); o.set(x, y + 3, z, "minecraft:white_concrete"); }
            } else {
                o.set(x, y + 1, z, body);
                if (f >= 1 && f <= 3) { o.set(x, y + 2, z, glass); o.set(x, y + 3, z, "minecraft:" + rc + "_carpet"); }
            }
        }
    }

    /** features that belong to a whole street segment between two crossings */
    private static void segment(City c, Out o, boolean v, int k, int L, int h, int j) {
        int b0 = c.line(j, !v) + City.hw(j), b1 = c.line(j + 1, !v) - City.hw(j + 1) - 1, mid = (b0 + b1) / 2, w = 2 * h;
        if (!o.touches(wx(c, v, L - h - 2, b0 - 8), wz(c, v, L - h - 2, b0 - 8), wx(c, v, L + h + 2, b1 + 8), wz(c, v, L + h + 2, b1 + 8))) return;
        if (c.node != null) return;
        boolean all = ok(c, v, L, h, b0 + 7) && ok(c, v, L, h, mid) && ok(c, v, L, h, b1 - 7);
        Rand r = new Rand(Rand.hash(c.seed, 502, v ? 1 : 0, k, j));
        if (all && c.ped(v, k, j)) { arcade(c, o, v, L, h, b0, b1, r); return; }
        double ed = c.eff(v ? L : mid, v ? mid : L);
        if (all && h == 5 && ed > .42 && !c.culture.equals("nordic")) wires(c, o, v, L, h, b0, b1);
        if (!all || h != 8 || c.isExpress(k) || c.onRamp(v ? L : mid, v ? mid : L)) return;
        int q = r.nextInt(100);
        if (q < 26 && ed < .75 && !c.culture.equals("nordic")) footbridge(c, o, v, L, h, mid, r);
        else if (q < 70) for (int side = 0; side < 2; side++) busStop(c, o, v, L, h, side, mid - 14 + side * 22);
    }

    static void busStop(City c, Out o, boolean v, int L, int h, int side, int b) {
        int a = side == 0 ? L - h : L + h - 1, in = side == 0 ? 1 : -1, G = c.G; Dir back = v ? (side == 0 ? Dir.W : Dir.E) : (side == 0 ? Dir.N : Dir.S);
        String line = v ? "north=true,south=true" : "east=true,west=true";
        for (int i = 0; i < 6; i++) {
            int x = wx(c, v, a, b + i), z = wz(c, v, a, b + i), x2 = wx(c, v, a + in, b + i), z2 = wz(c, v, a + in, b + i);
            for (int y = 1; y <= 2; y++) o.set(x, G + y, z, i == 5 ? (y == 1 ? "minecraft:light_blue_concrete" : "minecraft:sea_lantern") : "minecraft:glass_pane[" + line + "]");
            o.set(x, G + 3, z, "minecraft:smooth_quartz_slab[type=bottom]"); o.set(x2, G + 3, z2, "minecraft:smooth_quartz_slab[type=bottom]");
            if (i >= 1 && i <= 3) o.set(x2, G + 1, z2, "minecraft:spruce_stairs[facing=" + back.id + "]");
        }
        o.npc(wx(c, v, a + in, b + 4), G + 1, wz(c, v, a + in, b + 4), "resident");
    }
    static void wires(City c, Out o, boolean v, int L, int h, int b0, int b1) {
        int a = L - h, G = c.G, first = b0 + 4, last = b1 - 4, n = Math.max(1, (last - first) / 17); double st = (last - first) / (double) n;
        for (int i = 0; i <= n; i++) {
            int b = first + (int) Math.round(i * st), x = wx(c, v, a, b), z = wz(c, v, a, b);
            o.box(x, G + 1, z, x, G + 9, z, "minecraft:andesite_wall");
            for (int s = -1; s <= 1; s++) o.set(wx(c, v, a + s, b), G + 9, wz(c, v, a + s, b), "minecraft:spruce_fence");
            if (i % 2 == 1) o.set(wx(c, v, a + 1, b), G + 7, wz(c, v, a + 1, b), "minecraft:light_gray_concrete");              // transformer
        }
        for (int b = first; b <= last; b++) {
            boolean pole = false; for (int i = 0; i <= n; i++) pole |= b == first + (int) Math.round(i * st);
            if (!pole) for (int s : new int[]{-1, 1}) o.set(wx(c, v, a + s, b), G + 9, wz(c, v, a + s, b), "minecraft:chain[axis=" + (v ? "z" : "x") + "]");
        }
    }
    /** pedestrian shopping street: glass-roofed arcade (Japan, Hong Kong) or trees and cafe tables */
    static void arcade(City c, Out o, boolean v, int L, int h, int b0, int b1, Rand r) {
        boolean roof = !c.culture.equals("nordic"); int G = c.G, w = 2 * h; String rib = r.pick("minecraft:smooth_quartz", "minecraft:red_concrete", "minecraft:light_gray_concrete");
        for (int b = b0; b <= b1; b++) {
            boolean beam = Math.floorMod(b - b0, 7) == 0 || b == b1;
            if (roof) for (int p = 0; p < w; p++) {
                int rise = Math.min(Math.min(p, w - 1 - p), 3), x = wx(c, v, L - h + p, b), z = wz(c, v, L - h + p, b);
                o.set(x, G + 9 + rise, z, beam ? rib : "minecraft:light_blue_stained_glass");
                if (beam && (p == 0 || p == w - 1)) o.box(x, G + 1, z, x, G + 8, z, rib);
                if (beam && p == w / 2) { o.set(x, G + 11, z, "minecraft:chain[axis=y]"); o.set(x, G + 10, z, "minecraft:shroomlight"); }
                if (beam && (p == 2 || p == w - 3)) { o.set(x, G + 9, z, "minecraft:chain[axis=y]"); o.set(x, G + 8, z, "minecraft:" + new String[]{"red", "yellow", "white"}[Math.floorMod(b, 3)] + "_wool"); }
            }
        }
        for (int b = b0 + 4, i = 0; b < b1 - 3; b += 6, i++) {
            int x = wx(c, v, L, b), z = wz(c, v, L, b), q = r.nextInt(100); long t = r.next();
            if (!roof && i % 2 == 0) { o.set(x, G, z, "minecraft:grass_block"); Parts.tree(o, x, G, z, new Rand(t), "birch"); }
            else if (q < 45) {                                                  // market stall with a striped awning
                for (int s = -1; s <= 1; s++) for (int d = 0; d < 2; d++) { int sx = wx(c, v, L + d, b + s), sz = wz(c, v, L + d, b + s); o.set(sx, G + 3, sz, "minecraft:" + ((s & 1) == 0 ? "white" : q % 2 == 0 ? "red" : "blue") + "_wool"); if (d == 0) o.set(sx, G + 1, sz, Props.goods(q + s, v ? Dir.E : Dir.S)); if (s != 0 && d == 1) o.box(sx, G + 1, sz, sx, G + 2, sz, "minecraft:spruce_fence"); }
                o.npc(wx(c, v, L + 1, b), G + 1, wz(c, v, L + 1, b), q % 3 == 0 ? "chef" : "shopkeeper");
            } else if (q < 75) {                                                 // cafe table under a parasol
                o.set(x, G + 1, z, "minecraft:spruce_fence"); o.set(x, G + 2, z, "minecraft:spruce_pressure_plate");
                o.set(wx(c, v, L, b - 1), G + 1, wz(c, v, L, b - 1), "minecraft:birch_stairs[facing=" + (v ? "north" : "west") + "]"); o.set(wx(c, v, L, b + 1), G + 1, wz(c, v, L, b + 1), "minecraft:birch_stairs[facing=" + (v ? "south" : "east") + "]");
            } else o.set(x, G + 1, z, "minecraft:" + "potted_flowering_azalea_bush");
            if (r.chance(.5)) o.npc(wx(c, v, L + (i % 2 == 0 ? 3 : -3), b + 2), G + 1, wz(c, v, L + (i % 2 == 0 ? 3 : -3), b + 2), "resident");
        }
    }
    /** pedestrian bridge over an avenue, stairs down along both pavements */
    static void footbridge(City c, Out o, boolean v, int L, int h, int mid, Rand r) {
        int G = c.G, H = 6; String deck = "minecraft:light_gray_concrete", rail = r.pick("minecraft:light_blue_stained_glass", "minecraft:glass", "minecraft:lime_stained_glass");
        for (int a = L - h; a < L + h; a++) for (int b = mid - 1; b <= mid + 2; b++) {
            int x = wx(c, v, a, b), z = wz(c, v, a, b); boolean side = b == mid - 1 || b == mid + 2;
            o.set(x, G + H, z, deck); o.air(x, G + H + 1, z, x, G + H + 3, z); if (side && !(b == mid - 1 && (a < L - h + 2 || a >= L + h - 2))) o.set(x, G + H + 1, z, rail);
        }
        for (int s = 0; s < 2; s++) for (int d = 0; d < 2; d++) {
            int a = s == 0 ? L - h + d : L + h - 1 - d;
            for (int i = 0; i < H; i++) {                                        // climbs toward +along, arriving on the deck
                int b = mid - 1 - H + i, x = wx(c, v, a, b), z = wz(c, v, a, b);
                o.air(x, G + 1, z, x, G + 9, z);
                o.box(x, G + 1, z, x, G + 1 + i, z, deck);
                o.set(x, G + 1 + i, z, "minecraft:polished_andesite_stairs[facing=" + (v ? "south" : "east") + "]");
            }
        }
        for (int a : new int[]{L - 1, L}) { int x = wx(c, v, a, mid), z = wz(c, v, a, mid); o.box(x, G + 1, z, x, G + H - 1, z, deck); }
        o.set(wx(c, v, L, mid + 2), G + H + 2, wz(c, v, L, mid + 2), "minecraft:sea_lantern");
    }

    private static void boats(City c, Out o) {
        for (int n = -9; n <= 9; n++) {
            Rand r = new Rand(Rand.hash(c.seed, 503, n)); int t = n * 44 + r.range(-8, 8);
            if (Math.abs(t) > c.R - 50 || !r.chance(.62)) continue;
            int a = (int) Math.round(c.riverC(t)) - 4; boolean v = !c.riverX; int kind = r.nextInt(3), y = c.G - 4, len = 13;
            if (!o.touches(wx(c, v, a - 5, t - 10), wz(c, v, a - 5, t - 10), wx(c, v, a + 5, t + 10), wz(c, v, a + 5, t + 10))) continue;
            String hull = "minecraft:" + r.pick("dark_oak_planks", "white_concrete", "red_terracotta", "spruce_planks");
            for (int i = 0; i < len; i++) { int hwd = i == 0 || i == len - 1 ? 0 : i == 1 || i == len - 2 ? 1 : 2;
                for (int s = -hwd; s <= hwd; s++) {
                    int x = wx(c, v, a + s, t + i), z = wz(c, v, a + s, t + i); boolean rim = Math.abs(s) == hwd;
                    if (c.riverSD(x - c.cx, z - c.cz) > -3) continue;
                    o.set(x, y, z, hull); if (rim) o.set(x, y + 1, z, hull);
                    if (kind == 0 && i > 2 && i < len - 3) { if (rim) o.set(x, y + 2, z, i % 2 == 0 ? "minecraft:red_wool" : "minecraft:glass"); o.set(x, y + 3, z, "minecraft:dark_oak_slab[type=bottom]"); if (i == 6 && s == 0) o.set(x, y + 1, z, "minecraft:shroomlight"); }   // covered pleasure boat
                    if (kind == 1 && i > 1 && i < 8 && !rim) o.box(x, y + 1, z, x, y + 1 + (i % 3 == 0 ? 0 : 1), z, i < 5 ? "minecraft:blue_concrete" : "minecraft:orange_concrete");                                                                              // container barge
                    if (kind == 2 && i > 7 && i < 11 && !rim) { o.set(x, y + 1, z, "minecraft:glass"); o.set(x, y + 2, z, "minecraft:white_concrete"); }                                                                                          // launch
                } }
        }
    }

    /** superstructure of a river bridge at a street column; p = position across (0..w-1), t = distance from mid-river along the street */
    static void bridge(City c, Out o, int x, int z, int p, int w, double t, int type, boolean v) {
        int G = c.G, rw = City.RW; boolean side = p == 0 || p == w - 1; double at = Math.abs(t);
        o.set(x, G - 1, z, "minecraft:light_gray_concrete");
        if (type == 2) { double arch = 4.2 * Math.sqrt(Math.max(0, 1 - Math.pow((((t % 13) + 13 + 6.5) % 13 - 6.5) / 6.2, 2))); for (int y = G - 2; y >= G - 6 + (int) arch; y--) o.set(x, y, z, "minecraft:stone_bricks"); }   // stone arches
        else if (at > rw - 2.2 && at < rw - .8) o.box(x, G - 9, z, x, G - 2, z, "minecraft:light_gray_concrete");
        if (!side) return;
        String red = c.culture.equals("nordic") || c.culture.equals("hk") ? "minecraft:white_concrete" : "minecraft:red_concrete";
        o.set(x, G + 1, z, type == 2 ? "minecraft:stone_brick_wall" : BAR + "[" + (v ? "north=true,south=true" : "east=true,west=true") + "]");
        if (type == 0 && at <= rw + 5) {                                        // cable stayed: one pylon, fan of cables
            if (at < 1) o.box(x, G + 1, z, x, G + 24, z, "minecraft:smooth_quartz");
            else for (int q = 0; q < 3; q++) { double y = 23 - q * 6 - at * (23 - q * 6) / (rw + 5 - q * 5.0); if (at < rw + 5 - q * 5 && y > 1) o.set(x, G + (int) Math.round(y), z, "minecraft:white_stained_glass"); }
        }
        if (type == 1 && at <= rw + 2) {                                        // tied arch
            int y = 1 + (int) Math.round(11 * (1 - Math.pow(at / (rw + 2), 2))); o.set(x, G + y, z, red); if (y > 2) o.set(x, G + y - 1, z, red);
            if (((int) Math.floor(t + 100)) % 4 == 0) for (int yy = 2; yy < y - 1; yy++) o.set(x, G + yy, z, "minecraft:chain[axis=y]");
        }
        if (type == 2 && ((int) Math.floor(t + 104)) % 7 == 0) { o.set(x, G + 2, z, "minecraft:stone_brick_wall"); o.set(x, G + 3, z, "minecraft:lantern[hanging=false]"); }
    }
    static final int RAMP = 36;
    /** ramp from an avenue up to the elevated ring; i = 0 at the foot .. RAMP at the deck */
    static void ramp(City c, Out o, int x, int z, int p, int i, boolean v) {
        if (p < 5 || p > 10) return;
        int G = c.G, h2 = i * 18 / RAMP, y = G + h2 / 2; boolean half = (h2 & 1) == 1, wall = p == 5 || p == 10;
        if (y - G < 4) o.box(x, G, z, x, y, z, "minecraft:light_gray_concrete"); else { o.set(x, y - 1, z, "minecraft:light_gray_concrete"); if (i % 8 == 0 && (p == 7 || p == 8)) o.box(x, G + 1, z, x, y - 2, z, "minecraft:light_gray_concrete"); }
        o.air(x, y + 1, z, x, y + 5, z);
        o.set(x, y, z, wall ? "minecraft:light_gray_concrete" : half ? "minecraft:light_gray_concrete" : "minecraft:gray_concrete");
        if (wall) o.set(x, y + 1, z, "minecraft:light_gray_concrete"); else if (half) o.set(x, y + 1, z, "minecraft:smooth_stone_slab[type=bottom]");
    }
}
