package com.henima.amancity.core;

/** Small reusable pieces: trees, lamps, lanterns, cars, roofs, fences, doors. */
public final class Parts {
    private Parts() {}
    public static final String AIR = "minecraft:air";
    public static String leaves(String id) { return "minecraft:" + id + "_leaves[persistent=true]"; }
    public static final String MAPLE = "yuushya:big_maple_leaves[facing=north]|minecraft:acacia_leaves[persistent=true]";
    public static final String MAPLE2 = "yuushya:average_maple_leaves[facing=east]|minecraft:acacia_leaves[persistent=true]";

    /** tree standing on ground block (x, y, z) */
    public static void tree(Out o, int x, int y, int z, Rand parent, String kind) {
        // always take exactly one number from the caller, or buildings would differ between chunks
        Rand r = new Rand(parent.next());
        if (!o.touches(x - 6, z - 6, x + 6, z + 6)) return;
        String log, leaf, leaf2;
        int h, rad;
        switch (kind) {
            case "birch": log = "minecraft:birch_log"; leaf = leaf2 = leaves("birch"); h = r.range(6, 8); rad = 2; break;
            case "cherry": log = "minecraft:cherry_log"; leaf = leaf2 = leaves("cherry"); h = r.range(5, 7); rad = 3; break;
            case "maple": log = "minecraft:dark_oak_log"; leaf = MAPLE; leaf2 = MAPLE2; h = r.range(5, 7); rad = 3; break;
            case "ginkgo": log = "minecraft:oak_log"; leaf = "yuushya:average_gold_blooming_leaves[facing=north]|minecraft:birch_leaves[persistent=true]"; leaf2 = "minecraft:birch_leaves[persistent=true]"; h = r.range(8, 10); rad = 3; break;
            case "sakura": log = "minecraft:cherry_log"; leaf = sakura(); leaf2 = leaves("cherry"); h = r.range(5, 6); rad = 3; break;
            case "pine": pine(o, x, y, z, r); return;
            case "small": log = "minecraft:oak_log"; leaf = leaf2 = leaves("oak"); h = 4; rad = 1; break;
            default: log = "minecraft:oak_log"; leaf = leaves("oak"); leaf2 = leaves("dark_oak"); h = r.range(5, 7); rad = r.range(2, 3);
        }
        long seed = r.next();
        Rand q = new Rand(seed);
        for (int dy = -2; dy <= 2; dy++) {
            double rr = rad + 0.5 - Math.max(0, dy) * 0.9 - (dy == -2 ? 0.6 : 0);
            int ri = (int) Math.ceil(rr);
            for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
                double dd = dx * dx + dz * dz;
                if (dd <= rr * rr + q.d() * 1.2) o.set(x + dx, y + h + dy, z + dz, q.chance(0.7) ? leaf : leaf2);
            }
        }
        for (int i = 1; i <= h; i++) o.set(x, y + i, z, log + "[axis=y]");
    }
    static void pine(Out o, int x, int y, int z, Rand r) {
        int h = r.range(9, 13);
        String leaf = leaves("spruce");
        for (int i = 3; i <= h + 1; i++) {
            int rad = (h + 2 - i) / 3 + ((i & 1) == 0 ? 1 : 0);
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++)
                if (Math.abs(dx) + Math.abs(dz) <= rad + 1) o.set(x + dx, y + i, z + dz, leaf);
        }
        o.set(x, y + h + 2, z, leaf);
        for (int i = 1; i <= h; i++) o.set(x, y + i, z, "minecraft:spruce_log[axis=y]");
    }
    /** modern street lamp on ground (x,y,z) */
    public static void lamp(Out o, int x, int y, int z) {
        for (int i = 1; i <= 4; i++) o.set(x, y + i, z, "minecraft:polished_blackstone_wall");
        o.set(x, y + 5, z, "minecraft:lantern[hanging=false]");
    }
    /** Japanese stone lantern (ishidoro) */
    public static void stoneLantern(Out o, int x, int y, int z) {
        o.set(x, y + 1, z, "minecraft:stone_brick_wall");
        o.set(x, y + 2, z, "minecraft:lantern[hanging=false]");
        o.set(x, y + 3, z, "minecraft:stone_brick_slab[type=bottom]");
    }
    static final String[] CAR = {"minecraft:white_concrete", "minecraft:black_concrete", "minecraft:red_concrete", "minecraft:light_gray_concrete",
            "minecraft:blue_concrete", "minecraft:gray_concrete", "minecraft:white_concrete", "minecraft:yellow_concrete"};
    /** 4x2 car, u..u+3 along the street, v..v+1 */
    public static void car(Frame f, int u, int v, Rand r) {
        String c = r.pick(CAR);
        f.box(u, 1, v, u + 3, 1, v + 1, c);
        f.box(u + 1, 2, v, u + 2, 2, v + 1, "minecraft:black_stained_glass");
    }
    public static String door(String id, Frame f, int facingLocal, boolean upper, boolean hingeRight) {
        return id + "[facing=" + f.f(facingLocal) + ",half=" + (upper ? "upper" : "lower") + ",hinge=" + (hingeRight ? "right" : "left") + ",open=false]";
    }
    public static void door(Frame f, String id, int u, int y, int v, int facingLocal) {
        f.set(u, y, v, door(id, f, facingLocal, false, false));
        f.set(u, y + 1, v, door(id, f, facingLocal, true, false));
    }

    /** roof material: stairs, slab, full block */
    public static final class Roof {
        final String stairs, slab, full;
        public Roof(String stairs, String slab, String full) { this.stairs = stairs; this.slab = slab; this.full = full; }
        String st(String facing, boolean top) { return stairs + "[facing=" + facing + ",half=" + (top ? "top" : "bottom") + "]"; }
    }
    public static final Roof TILE = new Roof("minecraft:deepslate_tile_stairs", "minecraft:deepslate_tile_slab[type=bottom]", "minecraft:deepslate_tiles");
    public static final Roof BLACK = new Roof("minecraft:polished_blackstone_brick_stairs", "minecraft:polished_blackstone_brick_slab[type=bottom]", "minecraft:polished_blackstone_bricks");
    public static final Roof SPRUCE = new Roof("minecraft:spruce_stairs", "minecraft:spruce_slab[type=bottom]", "minecraft:spruce_planks");
    public static final Roof DARK = new Roof("minecraft:dark_oak_stairs", "minecraft:dark_oak_slab[type=bottom]", "minecraft:dark_oak_planks");
    public static final Roof COPPER = new Roof("minecraft:waxed_weathered_cut_copper_stairs", "minecraft:waxed_weathered_cut_copper_slab[type=bottom]", "minecraft:waxed_weathered_cut_copper");
    public static final Roof GREEN = new Roof("minecraft:waxed_oxidized_cut_copper_stairs", "minecraft:waxed_oxidized_cut_copper_slab[type=bottom]", "minecraft:waxed_oxidized_cut_copper");
    public static final Roof BRICK = new Roof("minecraft:brick_stairs", "minecraft:brick_slab[type=bottom]", "minecraft:bricks");
    public static final Roof REDROOF = new Roof("minecraft:red_nether_brick_stairs", "minecraft:red_nether_brick_slab[type=bottom]", "minecraft:red_nether_bricks");
    public static final Roof MUD = new Roof("minecraft:mud_brick_stairs", "minecraft:mud_brick_slab[type=bottom]", "minecraft:mud_bricks");

    /** Gable roof over walls u0..u1 x v0..v1 whose top course is at height y-1.
     *  ridgeAlongU: ridge parallel to the street. steep: rise 2 per step (Nordic / gassho) instead of 1.
     *  gable: material filling the triangular end walls. */
    public static void gable(Frame f, int u0, int u1, int v0, int v1, int y, boolean ridgeAlongU, Roof m, String gable, int oh, boolean steep) {
        int a0 = ridgeAlongU ? v0 : u0, a1 = ridgeAlongU ? v1 : u1;      // across the slope
        int b0 = ridgeAlongU ? u0 : v0, b1 = ridgeAlongU ? u1 : v1;      // along the ridge
        int lowSide = ridgeAlongU ? Frame.FRONT : Frame.LEFT, highSide = ridgeAlongU ? Frame.BACK : Frame.RIGHT;
        int rise = steep ? 2 : 1;
        for (int t = 0; ; t++) {
            int p = a0 - oh + t, q = a1 + oh - t, yy = y + t * rise;
            if (p > q) {                                   // even width: cap the two last rows
                for (int b = b0 - oh; b <= b1 + oh; b++) {
                    put(f, ridgeAlongU, b, yy, p - 1, m.slab);
                    put(f, ridgeAlongU, b, yy, q + 1, m.slab);
                }
                break;
            }
            for (int b = b0 - oh; b <= b1 + oh; b++) {
                if (p == q) {                              // odd width: ridge row
                    for (int k = -1; k <= rise - 2; k++) put(f, ridgeAlongU, b, yy + k, p, m.full);
                    put(f, ridgeAlongU, b, yy + rise - 1, p, m.slab);
                } else {
                    int top = yy + rise - 1;               // the stair sits on top of the course
                    put(f, ridgeAlongU, b, top, p, m.st(f.f(highSide), false));
                    put(f, ridgeAlongU, b, top, q, m.st(f.f(lowSide), false));
                    for (int k = (t > 0 ? -1 : 0); k < rise - 1; k++) {
                        put(f, ridgeAlongU, b, yy + k, p, m.full);
                        put(f, ridgeAlongU, b, yy + k, q, m.full);
                    }
                }
            }
            for (int a = Math.max(p + 1, a0); a <= Math.min(q - 1, a1); a++)   // gable end walls under this course
                for (int k = 0; k < rise; k++) {
                    put(f, ridgeAlongU, b0, yy + k, a, gable);
                    put(f, ridgeAlongU, b1, yy + k, a, gable);
                }
            if (p == q) break;
        }
    }
    /** low-pitch roof of alternating bottom/top slabs (rise half a block per block), typical for Japanese houses */
    public static void gentle(Frame f, int u0, int u1, int v0, int v1, int y, boolean ridgeAlongU, Roof m, String gable, int oh) {
        int a0 = ridgeAlongU ? v0 : u0, a1 = ridgeAlongU ? v1 : u1;
        int b0 = ridgeAlongU ? u0 : v0, b1 = ridgeAlongU ? u1 : v1;
        String base = m.slab.split("\\[")[0];
        for (int a = a0 - oh; a <= a1 + oh; a++) {
            int hs = Math.min(a - (a0 - oh), (a1 + oh) - a);
            int yy = y + hs / 2;
            String s = base + "[type=" + ((hs & 1) == 0 ? "bottom" : "top") + "]";
            for (int b = b0 - oh; b <= b1 + oh; b++) put(f, ridgeAlongU, b, yy, a, s);
            if (a >= a0 && a <= a1) for (int k = y; k < yy; k++) { put(f, ridgeAlongU, b0, k, a, gable); put(f, ridgeAlongU, b1, k, a, gable); }
        }
    }

    // ------------------------------------------------------------------ Yuushya tile roofs (gentle 22.5 degree glazed tiles)
    /** tile colours available: dark, gray, blue, orange, pale */
    static String tileSlab(String color) {
        switch (color) {
            case "gray": return "minecraft:polished_andesite_slab";
            case "blue": return "minecraft:dark_prismarine_slab";
            case "orange": return "minecraft:brick_slab";
            case "pale": return "minecraft:smooth_sandstone_slab";
            default: return "minecraft:deepslate_tile_slab";
        }
    }
    public static String tile(String color, boolean upper, String facing, String pos) {
        return "yuushya:" + color + "_tile_" + (upper ? "upper" : "lower") + "[facing=" + facing + ",form=0,pos=" + pos + "]|" + tileSlab(color) + "[type=" + (upper ? "top" : "bottom") + "]";
    }
    public static String tileCorner(String color, boolean upper, String facing) {
        return "yuushya:" + color + "_tile_outer_corner_" + (upper ? "upper" : "lower") + "[facing=" + facing + "]|" + tileSlab(color) + "[type=" + (upper ? "top" : "bottom") + "]";
    }
    public static String ridgeCap(String color, String facing, String pos) {
        return "yuushya:" + color + "_tile_ridge_upper[facing=" + facing + ",pos=" + pos + "]|" + tileSlab(color) + "[type=bottom]";
    }

    /** Hipped tile roof over the world rectangle x0..x1, z0..z1 (eaves included); tiles start at height y.
     *  Returns the y of the ridge cap. Odd sizes are widened by one so every slope ends in an upper tile. */
    public static int tileHip(Out o, int x0, int z0, int x1, int z1, int y, String color) {
        if (((x1 - x0) & 1) == 0) x1++;
        if (((z1 - z0) & 1) == 0) z1++;
        int W = x1 - x0 + 1, D = z1 - z0 + 1;
        int top = Math.min(W, D) / 2 - 1, off = (top & 1) == 0 ? 1 : 0;
        if (!o.touches(x0, z0, x1, z1)) return y + (top + off) / 2 + 1;
        String[] Q = {"east", "south", "west", "north"};       // NW, NE, SE, SW corner pieces
        for (int x = Math.max(x0, o.minX); x <= Math.min(x1, o.maxX); x++)
            for (int z = Math.max(z0, o.minZ); z <= Math.min(z1, o.maxZ); z++) {
                int dN = z - z0, dS = z1 - z, dW = x - x0, dE = x1 - x;
                int m = Math.min(Math.min(dN, dS), Math.min(dW, dE));
                int k = m + off;
                boolean up = (k & 1) == 1;
                int yy = y + k / 2;
                boolean n = dN == m, s = dS == m, w = dW == m, e = dE == m;
                int cnt = (n ? 1 : 0) + (s ? 1 : 0) + (w ? 1 : 0) + (e ? 1 : 0);
                if (cnt >= 2 && (n || s) && (w || e)) {
                    int q = n ? (w ? 0 : 1) : (e ? 2 : 3);
                    o.set(x, yy, z, tileCorner(color, up, Q[q]));
                } else {
                    String f = n ? "south" : s ? "north" : w ? "east" : "west";
                    o.set(x, yy, z, tile(color, up, f, "middle"));
                    // ridge cap along the long axis, on the top row of the south (or east) slope
                    if (W > D && s && !w && !e && dS == D / 2 - 1) o.set(x, yy + 1, z, ridgeCap(color, "north", x == x0 + D / 2 ? "left" : x == x1 - D / 2 ? "right" : "middle"));
                    if (D > W && e && !n && !s && dE == W / 2 - 1) o.set(x, yy + 1, z, ridgeCap(color, "west", "middle"));
                }
            }
        return y + (top + off) / 2 + 1;
    }
    /** hip roof in lot coordinates */
    public static int tileHip(Frame f, int u0, int v0, int u1, int v1, int y, String color) {
        int xa = f.x(u0, v0), za = f.z(u0, v0), xb = f.x(u1, v1), zb = f.z(u1, v1);
        return tileHip(f.o, Math.min(xa, xb), Math.min(za, zb), Math.max(xa, xb), Math.max(za, zb), f.y0 + y, color) - f.y0;
    }

    /** Gable tile roof over walls u0..u1, v0..v1 (lot coords), eaves `oh` beyond, tiles starting at height y.
     *  gable: material for the triangular end walls (null = none). Returns the ridge height. */
    public static int tileGable(Frame f, int u0, int u1, int v0, int v1, int y, boolean ridgeAlongU, String color, int oh, String gable) {
        int a0 = (ridgeAlongU ? v0 : u0) - oh, a1 = (ridgeAlongU ? v1 : u1) + oh;
        int b0 = (ridgeAlongU ? u0 : v0) - oh, b1 = (ridgeAlongU ? u1 : v1) + oh;
        if (((a1 - a0) & 1) == 0) a1++;
        int n = (a1 - a0 + 1) / 2, off = ((n - 1) & 1) == 0 ? 1 : 0;
        int up = ridgeAlongU ? Frame.BACK : Frame.RIGHT, down = ridgeAlongU ? Frame.FRONT : Frame.LEFT;
        int wall0 = ridgeAlongU ? u0 : v0, wall1 = ridgeAlongU ? u1 : v1, in0 = ridgeAlongU ? v0 : u0, in1 = ridgeAlongU ? v1 : u1;
        for (int t = 0; t < n; t++) {
            int k = t + off, yy = y + k / 2;
            boolean upper = (k & 1) == 1;
            for (int b = b0; b <= b1; b++) {
                String pos = b == b0 ? "left" : b == b1 ? "right" : "middle";
                put(f, ridgeAlongU, b, yy, a0 + t, tile(color, upper, f.f(up), pos));
                put(f, ridgeAlongU, b, yy, a1 - t, tile(color, upper, f.f(down), pos));
                if (t == n - 1) put(f, ridgeAlongU, b, yy + 1, a1 - t, ridgeCap(color, f.f(down), pos));
            }
            if (gable != null)
                for (int a : new int[]{a0 + t, a1 - t})
                    if (a >= in0 && a <= in1) for (int yw = y; yw < yy; yw++) { put(f, ridgeAlongU, wall0, yw, a, gable); put(f, ridgeAlongU, wall1, yw, a, gable); }
        }
        return y + (n - 1 + off) / 2 + 1;
    }

    /** big hanging paper lantern (chochin) 3x3x4, red with black bands, hanging from y+5 */
    public static void bigLantern(Out o, int x, int y, int z) {
        for (int dy = 0; dy < 4; dy++)
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) == 2 && (dy == 0 || dy == 3)) continue;
                o.set(x + dx, y + dy, z + dz, dy == 0 || dy == 3 ? "minecraft:black_concrete" : (dy == 2 && dx == 0) ? "minecraft:black_concrete" : "minecraft:red_wool");
            }
        o.set(x, y + 4, z, "minecraft:chain");
    }
    /** AC outdoor unit mounted on a wall; towardWall = direction from the unit to the wall */
    public static String ac(Dir towardWall) { return "yuushya:air_conditioning_condenser[facing=" + towardWall.id + ",form=0]|minecraft:smoker[facing=" + towardWall.opp().id + "]"; }
    /** projecting shop sign mounted on a wall */
    public static String sign(int n, Dir towardWall) { return "yuushya:sign_" + n + "[facing=" + towardWall.id + "]|minecraft:" + new String[]{"red", "yellow", "lime", "light_blue", "magenta", "orange"}[n % 6] + "_stained_glass"; }
    /** Chinese-character banner flat on a wall */
    public static String hanzi(int n, Dir towardWall) { return "yuushya:hanzi_banner_" + n + "[facing=" + towardWall.id + "]|minecraft:air"; }
    /** wall-mounted traffic light */
    public static String trafficLight(Dir towardBack) { return "yuushya:traffic_lights_2[facing=" + towardBack.id + "]|minecraft:redstone_lamp"; }
    /** big Yuushya blossom/foliage clusters, with vanilla leaves as fallback */
    public static String sakura() { return "yuushya:big_sakura[facing=north]|minecraft:cherry_leaves[persistent=true]"; }

    private static void put(Frame f, boolean ridgeAlongU, int b, int y, int a, String s) {
        if (ridgeAlongU) f.set(b, y, a, s); else f.set(a, y, b, s);
    }

    /** flat roof with parapet over u0..u1, v0..v1 at height y */
    public static void flatRoof(Frame f, int u0, int u1, int v0, int v1, int y, String slab, String parapet) {
        f.box(u0, y, v0, u1, y, v1, slab);
        for (int u = u0; u <= u1; u++) { f.set(u, y + 1, v0, parapet); f.set(u, y + 1, v1, parapet); }
        for (int v = v0; v <= v1; v++) { f.set(u0, y + 1, v, parapet); f.set(u1, y + 1, v, parapet); }
    }
    /** fence / iron bars / pane line along u (alongU) or v, from a0 to a1 at fixed b */
    public static void line(Frame f, String id, boolean alongU, int a0, int a1, int b, int y) {
        String s = id + "[" + f.along(alongU) + "]";
        for (int a = a0; a <= a1; a++) { if (alongU) f.set(a, y, b, s); else f.set(b, y, a, s); }
    }
    /** hedge of leaves */
    public static void hedge(Frame f, int u0, int v0, int u1, int v1, int h) {
        f.box(u0, 1, v0, u1, h, v1, leaves("oak"));
    }
}
