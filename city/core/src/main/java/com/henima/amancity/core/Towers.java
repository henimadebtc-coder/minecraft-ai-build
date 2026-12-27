package com.henima.amancity.core;

/** Downtown buildings: skyscrapers, offices, apartment blocks, convenience stores. */
public final class Towers {
    private Towers() {}
    static final String[] FRAME = {"minecraft:light_gray_concrete", "minecraft:white_concrete", "minecraft:gray_concrete", "minecraft:black_concrete",
            "minecraft:smooth_quartz", "minecraft:polished_andesite", "minecraft:polished_deepslate"};
    static final String[] GLASS = {"minecraft:light_blue_stained_glass", "minecraft:cyan_stained_glass", "minecraft:gray_stained_glass", "minecraft:black_stained_glass",
            "minecraft:light_gray_stained_glass", "minecraft:blue_stained_glass", "minecraft:glass"};
    static final String PAVE = "minecraft:polished_andesite", PAVE2 = "minecraft:smooth_stone";

    static void pave(Out o, Lot lot) {
        for (int x = Math.max(lot.x0, o.minX); x <= Math.min(lot.x1, o.maxX); x++)
            for (int z = Math.max(lot.z0, o.minZ); z <= Math.min(lot.z1, o.maxZ); z++)
                o.set(x, lot.y, z, ((x + z) & 3) == 0 ? PAVE2 : PAVE);
    }

    /** Chinese crown: three shrinking storeys with gold bands, each under a glazed hip roof, gold finial */
    static void pagodaCrown(Frame f, int cu, int cv, int s, int y, Rand r) {
        String roof = r.pick("orange", "pale", "dark");
        for (int t = 0; t < 3 && s > 2; t++) {
            f.box(cu - s, y, cv - s, cu + s, y + 3, cv + s, t == 0 ? "minecraft:light_gray_concrete" : "minecraft:gold_block");
            f.box(cu - s + 1, y + 1, cv - s, cu + s - 1, y + 2, cv + s, "minecraft:yellow_stained_glass");
            f.box(cu - s, y + 1, cv - s + 1, cu + s, y + 2, cv + s - 1, "minecraft:yellow_stained_glass");
            y = Parts.tileHip(f, cu - s - 2, cv - s - 2, cu + s + 2, cv + s + 2, y + 4, roof) - 1;
            s = s * 2 / 3;
        }
        for (int k = 0; k < 8; k++) f.set(cu, y + k, cv, k % 2 == 0 ? "minecraft:gold_block" : "minecraft:iron_bars");
    }
    /** flat roof with a helipad and antennas (Hong Kong style) */
    static void helipad(Frame f, int cu, int cv, int s, int y, Rand r) {
        int rad = Math.min(6, s);
        for (int du = -rad; du <= rad; du++) for (int dv = -rad; dv <= rad; dv++) {
            double d = Math.hypot(du, dv);
            if (d > rad) continue;
            boolean ring = d > rad - 1.2, H = (Math.abs(du) == 2 && Math.abs(dv) <= 3) || (dv == 0 && Math.abs(du) <= 2);
            f.set(cu + du, y + 1, cv + dv, ring ? "minecraft:yellow_concrete" : H ? "minecraft:white_concrete" : "minecraft:gray_concrete");
        }
        f.box(cu + rad + 1, y + 2, cv - rad, cu + rad + 1, y + 12, cv - rad, "minecraft:iron_bars");
        f.set(cu + rad + 1, y + 13, cv - rad, "minecraft:redstone_block");
    }

    /** rooftop: plant room, antenna or spire, red aircraft light */
    static void crown(Frame f, int cu, int cv, int h, Rand r, boolean round) {
        int k = r.range(2, 4);
        f.box(cu - k, h + 2, cv - k, cu + k, h + 4, cv + k, "minecraft:gray_concrete");
        f.box(cu - k + 1, h + 5, cv - k + 1, cu + k - 1, h + 5, cv + k - 1, "minecraft:light_gray_concrete");
        int spire = h > 120 ? r.range(14, 26) : r.range(4, 9);
        for (int i = 6; i < 6 + spire; i++) f.set(cu, h + i, cv, i < 9 ? "minecraft:iron_block" : "minecraft:iron_bars");
        f.set(cu, h + 6 + spire, cv, "minecraft:redstone_block");
        f.set(cu, h + 7 + spire, cv, "minecraft:lightning_rod");
    }

    static final String[] WALL = {"yuushya:white_worn_concrete|minecraft:white_concrete", "yuushya:light_gray_worn_concrete|minecraft:light_gray_concrete",
            "yuushya:cream_worn_concrete|minecraft:white_terracotta", "minecraft:bricks", "minecraft:terracotta", "minecraft:smooth_sandstone",
            "minecraft:white_concrete", "minecraft:light_gray_concrete", "minecraft:mud_bricks", "minecraft:stone_bricks"};
    static final String[] AWNING = {"minecraft:red_wool", "minecraft:green_wool", "minecraft:blue_wool", "minecraft:orange_wool", "minecraft:black_wool", "minecraft:white_wool"};

    /** apartment (balconies) or office (ribbon windows) block of `floors` floors */
    public static void midrise(Out o, Lot lot, Rand r, int floors, boolean office, boolean shops) {
        pave(o, lot);
        Frame f = new Frame(o, lot);
        String wall = r.pick(WALL), glass = office ? r.pick(GLASS) : "minecraft:glass", trim = r.pick("minecraft:gray_concrete", "minecraft:smooth_stone", "minecraft:polished_andesite", "minecraft:dark_oak_planks");
        int FH = 4;
        int u0 = 1, u1 = f.W - 2, v0 = 2, v1 = f.D - 2;
        int top = floors * FH + (shops ? 1 : 0);
        int base = shops ? 5 : 1;               // shops occupy y1..y4
        for (int y = 1; y <= top; y++) {
            boolean shop = shops && y < 5;
            int fy = shop ? 0 : (y - base) % FH;
            boolean slab = shop ? y == 4 : fy == 0;
            if (slab) {
                f.box(u0 + 1, y, v0 + 1, u1 - 1, y, v1 - 1, "minecraft:smooth_stone");
                for (int u = u0 + 3; u < u1 - 1; u += 5) for (int v = v0 + 3; v < v1 - 1; v += 5) f.set(u, y, v, "minecraft:glowstone");
            }
            for (int u = u0; u <= u1; u++) for (int side = 0; side < 2; side++) {
                int v = side == 0 ? v0 : v1;
                String s;
                if (u == u0 || u == u1) s = trim;
                else if (shop) s = (side == 0 && !slab) ? "minecraft:glass" : slab ? trim : wall;
                else if (slab) s = office ? trim : wall;
                else if (office) s = glass;
                else s = fy >= 2 && ((u - u0) % 4 == 1 || (u - u0) % 4 == 2) ? glass : wall;
                f.set(u, y, v, s);
            }
            for (int v = v0 + 1; v < v1; v++) for (int side = 0; side < 2; side++) {
                int u = side == 0 ? u0 : u1;
                String s = slab ? trim : (office && (v - v0) % 3 != 0) ? glass : (!office && fy >= 2 && (v - v0) % 4 == 2) ? glass : wall;
                f.set(u, y, v, s);
            }
        }
        // balconies on the street facade
        if (!office) {
            for (int y = base + FH; y <= top - 1; y += FH)
                for (int u = u0 + 1; u + 3 <= u1; u += 8) {
                    f.box(u, y, v0 - 1, u + 2, y, v0 - 1, "minecraft:smooth_stone_slab[type=top]");
                    Parts.line(f, "minecraft:iron_bars", true, u, u + 2, v0 - 1, y + 1);
                }
        }
        Parts.flatRoof(f, u0, u1, v0, v1, top + 1, trim, trim);
        // roof clutter: water tank, AC units
        if (r.chance(0.7)) { int u = r.range(u0 + 2, Math.max(u0 + 2, u1 - 4)); f.box(u, top + 2, v0 + 2, u + 2, top + 4, v0 + 4, "minecraft:spruce_planks"); }
        for (int i = 0; i < 3; i++) f.set(r.range(u0 + 2, u1 - 2), top + 2, r.range(v0 + 2, v1 - 2), "minecraft:smoker[facing=" + f.f(Frame.FRONT) + "]");
        // entrance and shop awnings
        int mid = (u0 + u1) / 2;
        if (shops) { f.npc(u0 + 3, 1, v0 + 2, r.chance(0.3) ? "chef" : "shopkeeper"); if (r.chance(0.4)) f.npc(u1 - 3, 1, v0 + 2, "shopkeeper"); }
        f.npc(mid, base + 1, office ? v0 + 3 : v1 - 10, office ? "office" : "resident");
        {   // stairs and lift at the back, a corridor in front of them, flats or offices
            int[] ys = new int[floors + 3]; int n = 0; if (shops) ys[n++] = 0; for (int y = base; y <= top - 2; y += FH) ys[n++] = y; ys[n++] = top + 1; int run = 4; for (int i = 1; i < n; i++) run = Math.max(run, ys[i] - ys[i - 1]);
            final int ku = mid - 3, kv = v1 - run - 3; long ks = Rand.hash(lot.x0, lot.z0, floors);
            for (int i = 0; i < n - 1; i++) {
                if (office || shops && i == 0) Interior.fit(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, ys[i], FH - 1, shops && i == 0 ? "shop" : "office", Rand.hash(ks, i), (u, v) -> u > u0 && u < u1 && v > v0 + 1 && v < v1 && !(u >= ku - 1 && u <= ku + 7 && v >= kv - 2) && !(v < kv && Math.abs(u - ku - 3) <= 1));
                else Rooms.storey(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, new int[][]{{ku, kv, ku + 6, v1}}, ys[i], FH - 1, 10, Rand.hash(ks, i), (u, v) -> u > u0 && u < u1 && v > v0 && v < v1, (u, v) -> u > u0 && u < u1 && v > v0 && v < v1);
            }
            Interior.core(f, ku, kv, java.util.Arrays.copyOf(ys, n), run, "minecraft:light_gray_concrete", true, 1);
            if (!shops && !office) { f.box(mid, 1, v0 + 1, mid + 1, 3, kv - 1, Parts.AIR); for (int s = -1; s <= 2; s += 3) f.box(mid + s, base + 1, v0 + 1, mid + s, base + 3, kv - 3, "minecraft:white_terracotta"); }
        }
        if (shops) {
            String aw = r.pick(AWNING);
            for (int u = u0; u <= u1; u++) f.set(u, 4, v0 - 1, aw);
            for (int u = u0 + 2; u < u1 - 1; u += 6) { f.box(u, 1, v0, u + 1, 2, v0, Parts.AIR); }
        } else {
            f.box(mid, 1, v0, mid + 1, 3, v0, Parts.AIR); f.box(mid, 1, v0, mid + 1, 1, v0, "minecraft:stone_brick_stairs[facing=" + f.f(Frame.BACK) + "]");
            f.box(mid - 1, 4, v0 - 2, mid + 2, 4, v0 - 1, trim);
        }
    }

    static final String[][] KONBINI = {{"minecraft:white_concrete", "minecraft:green_concrete", "minecraft:blue_concrete"},
            {"minecraft:white_concrete", "minecraft:orange_concrete", "minecraft:red_concrete"}, {"minecraft:white_concrete", "minecraft:light_blue_concrete", "minecraft:blue_concrete"}};
    /** convenience store with a small car park */
    public static void konbini(Out o, Lot lot, Rand r) {
        pave(o, lot);
        Frame f = new Frame(o, lot);
        String[] c = KONBINI[r.nextInt(KONBINI.length)];
        int u0 = 1, u1 = Math.min(f.W - 2, 16), v0 = Math.min(7, f.D / 3), v1 = Math.min(f.D - 2, v0 + 11);
        for (int u = u0; u <= u1; u += 3) f.box(u, 0, 1, u, 0, v0 - 2, "minecraft:white_concrete");      // parking lines
        if (r.chance(0.7)) Parts.car(f, u0 + 1, 2, r);
        for (int y = 1; y <= 5; y++) for (int u = u0; u <= u1; u++) {
            f.set(u, y, v0, y <= 3 && u > u0 && u < u1 ? "minecraft:glass" : y == 4 ? c[1] : y == 5 ? c[2] : c[0]);
            f.set(u, y, v1, c[0]);
        }
        for (int y = 1; y <= 5; y++) for (int v = v0; v <= v1; v++) { f.set(u0, y, v, c[0]); f.set(u1, y, v, c[0]); }
        f.box(u0 + 1, 0, v0 + 1, u1 - 1, 0, v1 - 1, "minecraft:white_concrete");
        f.box(u0, 6, v0, u1, 6, v1, "minecraft:light_gray_concrete");
        for (int u = u0 + 2; u < u1; u += 3) for (int v = v0 + 2; v < v1; v += 3) f.set(u, 5, v, "minecraft:sea_lantern");
        for (int v = v0 + 2; v < v1 - 1; v += 2) f.box(u0 + 3, 1, v, u1 - 3, 2, v, "minecraft:bookshelf");   // shelves
        f.box(u0 + 2, 1, v0 + 1, u0 + 2, 1, v0 + 1, Parts.AIR);
        int mid = (u0 + u1) / 2;
        f.box(mid, 1, v0, mid + 1, 2, v0, Parts.AIR);
        f.npc(u0 + 2, 1, v0 + 2, "shopkeeper");
    }

    /** small plaza with benches and a fountain */
    public static void plaza(Out o, Lot lot, Rand r) {
        pave(o, lot);
        Frame f = new Frame(o, lot);
        int cu = f.W / 2, cv = f.D / 2;
        int rad = Math.min(4, Math.min(f.W, f.D) / 4);
        for (int du = -rad; du <= rad; du++) for (int dv = -rad; dv <= rad; dv++) {
            double d = Math.hypot(du, dv);
            if (d <= rad) {
                f.set(cu + du, 0, cv + dv, d > rad - 1 ? "minecraft:smooth_quartz" : "minecraft:water");
                if (d > rad - 1) f.set(cu + du, 1, cv + dv, "minecraft:smooth_quartz_slab[type=bottom]");
            }
        }
        f.box(cu, 1, cv, cu, 3, cv, "minecraft:quartz_pillar[axis=y]");
        f.npc(2, 1, cv, "resident"); f.npc(f.W - 3, 1, cv + 2, "resident");
        for (int[] t : new int[][]{{2, 2}, {f.W - 3, 2}, {2, f.D - 3}, {f.W - 3, f.D - 3}}) {
            f.set(t[0], 0, t[1], "minecraft:grass_block");
            Parts.tree(o, f.x(t[0], t[1]), lot.y, f.z(t[0], t[1]), r, r.pick("cherry", "oak", "birch"));
        }
    }
}
