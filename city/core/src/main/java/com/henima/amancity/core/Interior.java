package com.henima.amancity.core;

/** What is inside the buildings: stair-and-lift cores that connect every floor, and furnished rooms.
 *  Furniture is laid out in small tiles, each with its own random stream, so it never depends on the chunk being drawn. */
public final class Interior {
    private Interior() {}
    public interface Room { boolean in(int u, int v); }
    static final String WARM = "minecraft:shroomlight", COOL = "minecraft:sea_lantern", AIR = Parts.AIR;

    /** Stair + lift core, 4 wide (u0..u0+3) and maxRun+4 deep (v0..), joining the slabs at heights ys (ascending).
     *  The lift is a column of elevator blocks in the lane floor: jump = up, sneak = down. Doors front and back. */
    public static void core(Frame f, int u0, int v0, int[] ys, int maxRun, String wall, boolean toRoof) { core(f, u0, v0, ys, maxRun, wall, toRoof, 3); }
    /** doors: 1 front, 2 back, 4 and 8 left and right beside the lift, 16 = doors on the top storey too */
    public static void core(Frame f, int u0, int v0, int[] ys, int maxRun, String wall, boolean toRoof, int doors) {
        int dp = maxRun + 4, u1 = u0 + 3, v1 = v0 + dp - 1, n = ys.length;
        if (!f.touches(u0, v0, u1, v1)) return;
        int yTop = ys[n - 1] + (toRoof ? 4 : 0);
        for (int y = ys[0] + 1; y <= yTop; y++) {
            f.box(u0, y, v0, u1, y, v0, wall); f.box(u0, y, v1, u1, y, v1, wall); f.box(u0, y, v0, u0, y, v1, wall); f.box(u1, y, v0, u1, y, v1, wall);
        }
        f.box(u0 + 1, ys[0] + 1, v0 + 1, u0 + 2, yTop - (toRoof ? 1 : 0), v1 - 1, AIR);
        for (int i = 0; i < n; i++) {
            f.box(u0 + 1, ys[i], v0 + 1, u0 + 2, ys[i], v1 - 1, "minecraft:smooth_stone");
            f.set(u0 + 2, ys[i], v0 + 1, Props.ELEVATOR);
            f.set(u0 + 2, ys[i], v0, COOL);
        }
        // low storeys (3 blocks) get a switchback: flights alternate between the two lanes, so there is headroom over each landing
        int hmin = 99; for (int i = 0; i + 1 < n; i++) hmin = Math.min(hmin, ys[i + 1] - ys[i]); boolean sw = hmin < 4;
        for (int i = 0; i + 1 < n; i++) {
            int h = ys[i + 1] - ys[i]; boolean back = sw && i % 2 == 1; int lane = back ? u0 + 2 : u0 + 1, from = back ? v1 - 1 : v0 + 1, st = back ? -1 : 1;
            if (h < 4) f.set(lane, ys[i + 1], from, AIR);
            for (int k = 0; k < h; k++) {
                int v = from + st * (k + 1);
                if (k + 4.3 > h) f.set(lane, ys[i + 1], v, AIR);
                f.set(lane, ys[i] + 1 + k, v, "minecraft:stone_brick_stairs[facing=" + f.f(back ? Frame.FRONT : Frame.BACK) + "]");
            }
        }
        for (int i = 0; i < n; i++) {
            if (i == n - 1 && !toRoof && (doors & 16) == 0) break;
            int a = ys[i] + 1, b = ys[i] + 2, back = sw ? u0 + 1 : u0 + 2, left = sw ? v1 - 1 : v0 + 1;
            if ((doors & 1) != 0) f.box(u0 + 2, a, v0, u0 + 2, b, v0, AIR);
            if ((doors & 2) != 0) f.box(back, a, v1, back, b, v1, AIR);
            if ((doors & 4) != 0) f.box(u0, a, left, u0, b, left, AIR);
            if ((doors & 8) != 0) f.box(u1, a, v0 + 1, u1, b, v0 + 1, AIR);
        }
        if (toRoof) f.box(u0, yTop, v0, u1, yTop, v1, wall);
    }

    static int size(String kind) {
        switch (kind) {
            case "office": return 6;
            case "home": case "hotel": case "lobby": return 7;
            case "garden": return 4;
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
            case "home": case "hotel": {
                if (r.chance(.07) && m.in(a + 4, b)) f.o.chest(f.x(a + 4, b), f.y0 + y + 1, f.z(a + 4, b), F, "home");
                // walls on two sides with door gaps; rooms take turns
                String w = "minecraft:white_terracotta";
                for (int i = 0; i < T; i++) if (i != 2 && i != 3) for (int k = 1; k <= head; k++) { put(f, m, a + T - 1, y + k, b + i, w); put(f, m, a + i, y + k, b + T - 1, w); }
                String c = r.pick("white", "light_gray", "cyan", "brown", "light_blue", "gray");
                if (kind.equals("hotel") || q < 34) {            // bedroom: bed of wool, headboard, lamps, wardrobe, rug
                    for (int i = 1; i <= 2; i++) { put(f, m, a + i, y + 1, b + 1, "minecraft:snow[layers=6]"); for (int k = 2; k <= 3; k++) put(f, m, a + i, y + 1, b + k, "minecraft:" + c + "_wool"); put(f, m, a + i, y + 1, b, "minecraft:spruce_planks"); }
                    put(f, m, a, y + 1, b, wood); put(f, m, a + 3, y + 1, b, wood);
                    if (m.in(a, b)) f.set(a, y + 2, b, "minecraft:lantern[hanging=false]");
                    put(f, m, a + 5, y + 1, b + 1, "minecraft:bookshelf"); put(f, m, a + 5, y + 2, b + 1, "minecraft:bookshelf");
                    for (int i = 3; i <= 4; i++) put(f, m, a + i, y + 1, b + 2, "minecraft:" + c + "_carpet");
                } else if (q < 64) {                             // living room: sofa, table, television
                    for (int i = 1; i <= 3; i++) { put(f, m, a + i, y + 1, b + 4, "minecraft:quartz_stairs[facing=" + B.id + "]"); put(f, m, a + i, y + 1, b, dark); put(f, m, a + i, y + 1, b + 2, i == 2 ? "minecraft:spruce_slab[type=bottom]" : "minecraft:" + c + "_carpet"); }
                    if (m.in(a + 2, b)) f.set(a + 2, y + 2, b, Props.tv(F));
                    put(f, m, a + 5, y + 1, b, Props.plant(F));
                } else if (q < 86) {                             // kitchen and dining
                    put(f, m, a, y + 1, b, Props.fridge(F, false)); put(f, m, a, y + 2, b, Props.fridge(F, true));
                    put(f, m, a + 1, y + 1, b, "minecraft:smoker[facing=" + B.id + "]"); put(f, m, a + 2, y + 1, b, top); put(f, m, a + 3, y + 1, b, Props.sink(F)); put(f, m, a + 4, y + 1, b, top);
                    put(f, m, a + 2, y + 1, b + 3, wood); put(f, m, a + 3, y + 1, b + 3, wood); put(f, m, a + 1, y + 1, b + 3, Props.seat(L, "spruce")); put(f, m, a + 4, y + 1, b + 3, Props.seat(Rr, "spruce"));
                } else {                                         // bathroom
                    put(f, m, a, y + 1, b, Props.toilet(F)); put(f, m, a + 1, y + 1, b, Props.sink(F)); put(f, m, a + 4, y + 1, b, Props.washer(F));
                    for (int i = 0; i < 3; i++) put(f, m, a, y + 1, b + 2 + i, i == 0 ? "minecraft:quartz_slab[type=top]" : "minecraft:smooth_quartz_slab[type=bottom]");
                }
                break; }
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
