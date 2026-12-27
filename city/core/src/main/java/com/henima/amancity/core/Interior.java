package com.henima.amancity.core;

/** What is inside the buildings: stair-and-lift cores that connect every floor, and furnished rooms.
 *  Furniture is laid out in small tiles, each with its own random stream, so it never depends on the chunk being drawn. */
public final class Interior {
    private Interior() {}
    public interface Room { boolean in(int u, int v); }
    static final String WARM = "minecraft:shroomlight", COOL = "minecraft:sea_lantern", AIR = Parts.AIR;

    /** Width of a core. */
    public static final int CW = 7;
    /** Stair and lift core, CW wide (u0..u0+6) and maxRun+4 deep (v0..), joining the slabs at heights ys (ascending).
     *  Left half: stairs in the lane at u0+1, openings in front (v0) and behind. Right half: a 2x2 lift shaft whose doors
     *  are in the front wall at u0+4 and u0+5 on every storey, a call button beside them, and a small store room behind. */
    public static void core(Frame f, int u0, int v0, int[] ys, int maxRun, String wall, boolean toRoof) { core(f, u0, v0, ys, maxRun, wall, toRoof, 3); }
    /** doors: 1 front, 2 back, 4 left beside the first step */
    public static void core(Frame f, int u0, int v0, int[] ys, int maxRun, String wall, boolean toRoof, int doors) {
        int dp = maxRun + 4, um = u0 + 3, u1 = u0 + CW - 1, v1 = v0 + dp - 1, n = ys.length;
        if (!f.touches(u0 - 1, v0 - 1, u1 + 1, v1 + 1)) return;
        int yTop = ys[n - 1] + (toRoof ? 4 : 3);
        f.box(u0, ys[0] + 1, v0, u1, yTop, v0, wall); f.box(u0, ys[0] + 1, v1, u1, yTop, v1, wall); f.box(u0, ys[0] + 1, v0, u0, yTop, v1, wall); f.box(u1, ys[0] + 1, v0, u1, yTop, v1, wall); f.box(um, ys[0] + 1, v0, um, yTop, v1, wall);
        f.box(u0 + 1, ys[0] + 1, v0 + 1, u0 + 2, yTop - (toRoof ? 1 : 0), v1 - 1, AIR);
        f.box(um + 1, ys[0] + 1, v0 + 3, um + 2, yTop - (toRoof ? 1 : 0), v0 + 3, wall); f.box(um + 1, ys[0] + 1, v0 + 4, um + 2, yTop - (toRoof ? 1 : 0), v1 - 1, AIR);
        for (int i = 0; i < n; i++) {
            f.box(u0 + 1, ys[i], v0 + 1, u0 + 2, ys[i], v1 - 1, "minecraft:smooth_stone"); f.set(u0 + 2, ys[i], v0, COOL);
            f.box(um + 1, ys[i], v0 + 4, um + 2, ys[i], v1 - 1, "minecraft:polished_andesite");
        }
        for (int i = 0; i + 1 < n; i++) {
            int h = ys[i + 1] - ys[i];
            for (int k = 0; k < h; k++) {
                int v = v0 + 2 + k;
                if (k + 4.3 > h) f.set(u0 + 1, ys[i + 1], v, AIR);
                f.set(u0 + 1, ys[i] + 1 + k, v, "minecraft:stone_brick_stairs[facing=" + f.f(Frame.BACK) + "]");
            }
        }
        for (int i = 0; i < n; i++) {
            int a = ys[i] + 1, b = ys[i] + 2;
            if ((doors & 1) != 0) f.box(u0 + 2, a, v0, u0 + 2, b, v0, AIR);
            if ((doors & 2) != 0) f.box(u0 + 2, a, v1, u0 + 2, b, v1, AIR);
            if ((doors & 4) != 0) f.box(u0, a, v0 + 1, u0, b, v0 + 1, AIR);
            // store room behind the shaft, entered from the stair landing
            f.box(um, a, v0 + 5, um, b, v0 + 5, AIR); f.set(um + 2, ys[i] + 3, v1 - 1, "minecraft:lantern[hanging=true]");
            f.set(um + 2, a, v0 + 4, "minecraft:barrel[facing=up]"); f.set(um + 1, a, v1 - 1, i % 2 == 0 ? Props.washer(f.dir(Frame.BACK)) : "minecraft:composter");
        }
        if (toRoof) f.box(u0, yTop, v0, u1, yTop, v1, wall);
        lift(f, um + 1, v0 + 1, ys, wall);
        // a lamp over the landing in front of the lift is part of the corridor ceiling
    }
    /** a 2x2 lift shaft (u, v are its front-left cell) with doors in the wall in front of it at every height in ys */
    public static void lift(Frame f, int u, int v, int[] ys, String wall) {
        int n = ys.length; if (!f.touches(u - 1, v - 2, u + 2, v + 2)) return;
        f.box(u, ys[0], v, u + 1, ys[0], v + 1, "minecraft:iron_block");
        f.box(u, ys[0] + 1, v, u + 1, ys[n - 1] + 3, v + 1, "amancity:lift_shaft[facing=" + f.f(Frame.FRONT) + ",rail=false]|minecraft:air");
        f.box(u, ys[0] + 1, v + 1, u + 1, ys[n - 1] + 3, v + 1, "amancity:lift_shaft[facing=" + f.f(Frame.FRONT) + ",rail=true]|minecraft:air");
        f.box(u, ys[n - 1] + 4, v, u + 1, ys[n - 1] + 4, v + 1, wall);
        for (int y : ys) {
            for (int s = 0; s < 2; s++) for (int h = 0; h < 2; h++) f.set(u + s, y + 1 + h, v - 1, "amancity:lift_door[facing=" + f.f(Frame.FRONT) + ",half=" + (h == 0 ? "lower" : "upper") + ",hinge=" + (s == 0 ? "left" : "right") + ",open=false]|minecraft:air");
            f.set(u - 1, y + 2, v - 2, "amancity:lift_call[facing=" + f.f(Frame.FRONT) + ",ground=" + (y == 0) + "]|minecraft:air");
        }
    }

    static int size(String kind) {
        switch (kind) {
            case "office": return 6;
            case "lobby": return 7;
            case "garden": case "ward": return 4;
            default: return 5;
        }
    }
    /** furnish one storey: floor slab at y, headroom of `head` blocks above it */
    public static void fit(Frame f, int u0, int v0, int u1, int v1, int y, int head, String kind, long seed, Room room) {
        int T = size(kind);
        for (int a = u0, i = 0; a + T - 1 <= u1 + 1; a += T, i++) for (int b = v0, j = 0; b + T - 1 <= v1 + 1; b += T, j++) {
            if (!f.touches(a, b, a + T, b + T)) continue;
            tile(f, a, b, T, y, head, kind, new Rand(Rand.hash(seed, i, j)), room);
        }
    }
    private static void put(Frame f, Room room, int u, int y, int v, String s) { if (room.in(u, v)) f.set(u, y, v, s); }
    private static void tile(Frame f, int a, int b, int T, int y, int head, String kind, Rand r, Room m) {
        Dir F = f.dir(Frame.FRONT), B = f.dir(Frame.BACK), L = f.dir(Frame.LEFT), Rr = f.dir(Frame.RIGHT);
        String top = "minecraft:smooth_quartz_slab[type=top]", wood = "minecraft:spruce_slab[type=top]", dark = "minecraft:dark_oak_slab[type=top]";
        int q = r.nextInt(100);
        switch (kind) {
            case "office":
                if (r.chance(.05) && m.in(a + 4, b + 4)) f.o.chest(f.x(a + 4, b + 4), f.y0 + y + 1, f.z(a + 4, b + 4), F, "office");
                if (q < 62) {                                    // four desks back to back
                    for (int i = 0; i < 4; i++) { put(f, m, a + i, y + 1, b + 1, i == 1 || i == 3 ? top : top); put(f, m, a + i, y + 1, b + 2, top); }
                    for (int i : new int[]{0, 2}) {
                        put(f, m, a + i, y + 1, b, Props.chair(F)); put(f, m, a + i, y + 1, b + 3, Props.chair(B));
                        if (m.in(a + i, b + 1)) f.set(a + i, y + 2, b + 1, Props.monitor(B));
                        if (m.in(a + i, b + 2)) f.set(a + i, y + 2, b + 2, r.chance(.7) ? Props.monitor(F) : Props.laptop(F));
                    }
                } else if (q < 80) {                             // meeting table
                    for (int i = 1; i < 4; i++) { put(f, m, a + i, y + 1, b + 1, dark); put(f, m, a + i, y + 1, b + 2, dark); put(f, m, a + i, y + 1, b, Props.chair(F)); put(f, m, a + i, y + 1, b + 3, Props.chair(B)); }
                    if (m.in(a + 2, b + 1)) f.set(a + 2, y + 2, b + 1, Props.laptop(B));
                } else if (q < 90) { put(f, m, a, y + 1, b, Props.plant(F)); for (int i = 1; i < 4; i++) { put(f, m, a + i, y + 1, b, "minecraft:bookshelf"); put(f, m, a + i, y + 2, b, "minecraft:bookshelf"); } }
                break;
            case "shop":
                if (q < 80) for (int i = 0; i < 4; i++) { put(f, m, a + i, y + 1, b + 1, Props.goods(q + i / 2, B)); put(f, m, a + i, y + 1, b + 2, Props.goods(q + 5 + i / 2, F)); }
                else { if (q > 92 && m.in(a + 3, b + 1)) f.o.chest(f.x(a + 3, b + 1), f.y0 + y + 1, f.z(a + 3, b + 1), F, "shop"); for (int i = 0; i < 3; i++) put(f, m, a + i, y + 1, b + 1, top); if (m.in(a + 1, b + 1)) f.set(a + 1, y + 2, b + 1, Props.till(F)); }
                break;
            case "restaurant":
                if (q < 82) {
                    put(f, m, a + 1, y + 1, b + 1, wood); put(f, m, a + 2, y + 1, b + 1, wood); put(f, m, a, y + 1, b + 1, Props.seat(L, "dark_oak")); put(f, m, a + 3, y + 1, b + 1, Props.seat(Rr, "dark_oak"));
                    if (m.in(a + 1, b + 1)) f.set(a + 1, y + head, b + 1, "minecraft:lantern[hanging=true]");
                } else { for (int i = 0; i < 4; i++) put(f, m, a + i, y + 1, b + 1, i == 1 ? "minecraft:smoker[facing=" + F.id + "]" : "minecraft:barrel[facing=up]"); }
                break;
            case "ward":                                         // two hospital beds with a curtain and a trolley
                for (int i = 0; i < 4; i += 2) { put(f, m, a + i, y + 1, b, "minecraft:white_bed[facing=" + F.id + ",part=head]"); put(f, m, a + i, y + 1, b + 1, "minecraft:white_bed[facing=" + F.id + ",part=foot]"); }
                put(f, m, a + 1, y + 1, b, top); if (m.in(a + 1, b)) f.set(a + 1, y + 2, b, "minecraft:lantern[hanging=false]"); if (q < 40) put(f, m, a + 3, y + 1, b, Props.sink(F));
                break;
            case "library":
                for (int i = 0; i < 4; i++) for (int k = 1; k <= Math.min(3, head); k++) put(f, m, a + i, y + k, b + 1, "minecraft:bookshelf");
                if (q < 40) { put(f, m, a + 1, y + 1, b + 3, wood); put(f, m, a + 2, y + 1, b + 3, wood); }
                break;
            case "school":
                for (int i : new int[]{0, 2}) for (int k : new int[]{0, 2}) { put(f, m, a + i, y + 1, b + k, Props.y("classroom_desk", F, "", "minecraft:birch_slab[type=top]")); put(f, m, a + i, y + 1, b + k + 1, Props.y("classroom_chair", B, "", "minecraft:birch_stairs[facing=" + B.id + "]")); }
                break;
            case "garden":
                for (int i = 0; i < T; i++) for (int k = 0; k < T; k++) if (m.in(a + i, b + k) && !(i == 3 || k == 3)) {
                    f.set(a + i, y, b + k, "minecraft:grass_block");
                    if (r.chance(.45)) f.set(a + i, y + 1, b + k, r.pick("minecraft:azalea", "minecraft:flowering_azalea", "minecraft:fern", "minecraft:allium", "minecraft:oxeye_daisy", Parts.leaves("oak")));
                }
                if (q < 35 && m.in(a + 1, b + 1)) { f.set(a + 1, y, b + 1, "minecraft:grass_block"); f.set(a + 1, y + 1, b + 1, "minecraft:jungle_log[axis=y]"); f.set(a + 1, y + 2, b + 1, Parts.leaves("jungle")); }
                break;
            default:                                             // lobby
                if (q < 45) { for (int i = 1; i <= 3; i++) { put(f, m, a + i, y + 1, b + 4, "minecraft:quartz_stairs[facing=" + B.id + "]"); put(f, m, a + i, y + 1, b + 1, "minecraft:quartz_stairs[facing=" + F.id + "]"); put(f, m, a + i, y + 1, b + 2, "minecraft:light_gray_carpet"); } put(f, m, a, y + 1, b + 1, Props.plant(F)); }
                else if (q < 60) { put(f, m, a + 2, y + 1, b + 2, Props.plant(F)); put(f, m, a + 4, y + 1, b + 4, Props.plant(B)); }
        }
    }
}
