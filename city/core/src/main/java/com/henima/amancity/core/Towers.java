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

    public static void skyscraper(Out o, Lot lot, Rand r, int h) { skyscraper(o, lot, r, h, "spire"); }
    /** glass skyscraper, height h above ground; crown: spire, flat (helipad) or pagoda (Chinese tiered roofs) */
    public static void skyscraper(Out o, Lot lot, Rand r, int h, String crownType) {
        pave(o, lot);
        Frame f = new Frame(o, lot);
        String frame = r.pick(FRAME), glass = r.pick(GLASS);
        if (frame.contains("black") && glass.equals("minecraft:glass")) glass = "minecraft:gray_stained_glass";
        int m = r.range(3, 4);
        int u0 = m, u1 = f.W - 1 - m, v0 = m, v1 = f.D - 1 - m;
        int shape = r.nextInt(4);                        // 0 box, 1 setbacks, 2 round, 3 slender + podium
        int pitch = r.range(2, 3);
        boolean bands = r.chance(0.5);
        // planters with trees in the plaza corners
        for (int[] c : new int[][]{{1, 1}, {f.W - 2, 1}}) {
            f.set(c[0], 0, c[1], "minecraft:grass_block");
            Parts.tree(o, f.x(c[0], c[1]), lot.y, f.z(c[0], c[1]), r, "small");
        }
        if (shape == 2 && Math.min(u1 - u0, v1 - v0) >= 16) {
            round(f, (u0 + u1) / 2.0, (v0 + v1) / 2.0, Math.min(u1 - u0, v1 - v0) / 2.0, 1, h, frame, glass, pitch, r);
            if (crownType.equals("pagoda")) pagodaCrown(f, (u0 + u1) / 2, (v0 + v1) / 2, Math.min(u1 - u0, v1 - v0) / 2 - 2, h + 2, r);
            else crown(f, (u0 + u1) / 2, (v0 + v1) / 2, h, r, true);
            return;
        }
        if (shape == 3 && Math.min(u1 - u0, v1 - v0) >= 18) {
            prism(f, u0, v0, u1, v1, 1, 12, frame, glass, pitch, bands, r);
            Parts.flatRoof(f, u0, u1, v0, v1, 13, frame, frame);
            int k = (u1 - u0) / 4;
            u0 += k; u1 -= k; v0 += k / 2; v1 -= k / 2;
            prism(f, u0, v0, u1, v1, 13, h, frame, glass, pitch, bands, r);
        } else if (shape == 1 && Math.min(u1 - u0, v1 - v0) >= 16) {
            int h1 = (int) (h * 0.55), h2 = (int) (h * 0.8);
            prism(f, u0, v0, u1, v1, 1, h1, frame, glass, pitch, bands, r);
            Parts.flatRoof(f, u0, u1, v0, v1, h1 + 1, frame, frame);
            prism(f, u0 + 3, v0 + 3, u1 - 3, v1 - 3, h1 + 2, h2, frame, glass, pitch, bands, r);
            Parts.flatRoof(f, u0 + 3, u1 - 3, v0 + 3, v1 - 3, h2 + 1, frame, frame);
            u0 += 6; u1 -= 6; v0 += 6; v1 -= 6;
            prism(f, u0, v0, u1, v1, h2 + 2, h, frame, glass, pitch, bands, r);
        } else {
            prism(f, u0, v0, u1, v1, 1, h, frame, glass, pitch, bands, r);
        }
        Parts.flatRoof(f, u0, u1, v0, v1, h + 1, frame, frame);
        // entrance on the street side
        int mid = (u0 + u1) / 2;
        f.box(mid - 1, 1, v0, mid + 1, 3, v0, Parts.AIR);
        f.box(mid - 2, 4, v0 - 2, mid + 2, 4, v0 - 1, frame);           // canopy
        f.npc(mid, 1, v0 + 3, "office");
        if (r.chance(0.5)) f.npc(mid + 2, 1, v0 - 2, "office");
        if (crownType.equals("pagoda")) pagodaCrown(f, (u0 + u1) / 2, (v0 + v1) / 2, Math.min(u1 - u0, v1 - v0) / 2 - 1, h + 2, r);
        else if (crownType.equals("flat")) helipad(f, (u0 + u1) / 2, (v0 + v1) / 2, Math.min(u1 - u0, v1 - v0) / 2 - 1, h + 1, r);
        else crown(f, (u0 + u1) / 2, (v0 + v1) / 2, h, r, false);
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

    /** box body from y0 to y1 (inclusive); floors every 4, frame columns every `pitch` */
    static void prism(Frame f, int u0, int v0, int u1, int v1, int y0, int y1, String frame, String glass, int pitch, boolean bands, Rand r) {
        if (!f.touches(u0 - 1, v0 - 1, u1 + 1, v1 + 1)) return;
        for (int y = y0; y <= y1; y++) {
            boolean floor = (y - 1) % 4 == 0;
            if (floor) {
                f.box(u0 + 1, y, v0 + 1, u1 - 1, y, v1 - 1, "minecraft:smooth_stone");
                for (int u = u0 + 3; u < u1 - 1; u += 6) for (int v = v0 + 3; v < v1 - 1; v += 6) f.set(u, y, v, "minecraft:sea_lantern");
            }
            for (int u = u0; u <= u1; u++) {
                boolean col = u == u0 || u == u1 || (u - u0) % pitch == 0;
                String s = col || (floor && bands) ? frame : floor ? frame : glass;
                f.set(u, y, v0, s); f.set(u, y, v1, s);
            }
            for (int v = v0 + 1; v < v1; v++) {
                boolean col = (v - v0) % pitch == 0;
                String s = col || floor ? frame : glass;
                f.set(u0, y, v, s); f.set(u1, y, v, s);
            }
        }
    }
    static void round(Frame f, double cu, double cv, double rad, int y0, int y1, String frame, String glass, int pitch, Rand r) {
        int R = (int) Math.ceil(rad);
        for (int du = -R; du <= R; du++) for (int dv = -R; dv <= R; dv++) {
            double d = Math.hypot(du, dv);
            if (d > rad) continue;
            int u = (int) Math.round(cu + du), v = (int) Math.round(cv + dv);
            boolean edge = d > rad - 1.2;
            double ang = Math.atan2(dv, du) * rad;
            boolean col = Math.floorMod((int) Math.round(ang), pitch * 2) == 0;
            for (int y = y0; y <= y1; y++) {
                boolean floor = (y - 1) % 4 == 0;
                if (edge) f.set(u, y, v, col || floor ? frame : glass);
                else if (floor) f.set(u, y, v, (Math.floorMod(du, 6) == 3 && Math.floorMod(dv, 6) == 3) ? "minecraft:sea_lantern" : "minecraft:smooth_stone");
            }
            f.set(u, y1 + 1, v, frame);
            if (edge) f.set(u, y1 + 2, v, frame);
        }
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
        int FH = office ? 4 : 3;
        int u0 = 1, u1 = f.W - 2, v0 = office ? 2 : 3, v1 = f.D - 2;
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
                else s = ((u - u0) % 4 == 1 || (u - u0) % 4 == 2) ? glass : wall;
                f.set(u, y, v, s);
            }
            for (int v = v0 + 1; v < v1; v++) for (int side = 0; side < 2; side++) {
                int u = side == 0 ? u0 : u1;
                String s = slab ? trim : (office && (v - v0) % 3 != 0) ? glass : (!office && (v - v0) % 5 == 2) ? glass : wall;
                f.set(u, y, v, s);
            }
        }
        // balconies on the street facade
        if (!office) {
            for (int y = base + FH; y <= top - 1; y += FH)
                for (int u = u0 + 1; u + 3 <= u1; u += 4) {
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
        f.npc(mid, base + 1, v0 + 3, office ? "office" : "resident");
        {   // stairs, lift and furniture
            int[] ys = new int[floors + 3]; int n = 0; if (shops) ys[n++] = 0; for (int y = base; y <= top - 2; y += FH) ys[n++] = y; ys[n++] = top + 1; int run = 3; for (int i = 1; i < n; i++) run = Math.max(run, ys[i] - ys[i - 1]);
            int ku = mid - 1, kv = v1 - run - 4; long ks = Rand.hash(lot.x0, lot.z0, floors); final int kw = kv;
            for (int i = 0; i < n - 1; i++) Interior.fit(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, ys[i], FH - 1, shops && i == 0 ? "shop" : office ? "office" : "home", Rand.hash(ks, i), (u, v) -> u > u0 && u < u1 && v > v0 + 1 && v < v1 && !(u >= ku - 1 && u <= ku + 4 && v >= kw - 2));
            Interior.core(f, ku, kv, java.util.Arrays.copyOf(ys, n), run, "minecraft:light_gray_concrete", true, 5);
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
