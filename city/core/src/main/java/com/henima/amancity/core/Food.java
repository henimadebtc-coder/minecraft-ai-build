package com.henima.amancity.core;

/** How the city eats: food banks that hand out meals for free, a covered market, greenhouses, allotments and a farm tower.
 *  All crops are real and ripe, so anybody can also just pick something. */
public final class Food {
    private Food() {}
    static final String AIR = Parts.AIR, FARM = "minecraft:farmland[moisture=7]";
    static final String[] CROP = {"minecraft:wheat[age=7]", "minecraft:carrots[age=7]", "minecraft:potatoes[age=7]", "minecraft:beetroots[age=3]"};
    /** a field with water channels every seven rows; kind picks the crop */
    static void field(Frame f, int u0, int v0, int u1, int v1, int y, int kind) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if ((v - v0) % 7 == 3) { f.set(u, y, v, "minecraft:water"); f.set(u, y - 1, v, "minecraft:smooth_stone"); continue; }
            if (kind >= 4) { boolean fruit = (u - u0 + (v - v0)) % 2 == 0; f.set(u, y, v, fruit ? "minecraft:dirt" : FARM); f.set(u, y + 1, v, fruit ? kind == 4 ? "minecraft:pumpkin" : "minecraft:melon" : kind == 4 ? "minecraft:pumpkin_stem[age=7]" : "minecraft:melon_stem[age=7]"); }
            else { f.set(u, y, v, FARM); f.set(u, y + 1, v, CROP[kind & 3]); }
        }
    }
    /** a loaf of bread, drawn as a picture `h` rows high on a wall */
    private static final String[] LOAF = {"...ooooooooo...", "..oyyoyyoyyoo..", ".oyyoyyoyyoyyo.", ".oyoyyoyyoyyoo.", ".oyyyyyyyyyyyo.", "..obbbbbbbbbo..", "...ooooooooo..."};
    private static void loaf(Frame f, int cu, int y, int v) {
        for (int i = 0; i < LOAF.length; i++) for (int j = 0; j < LOAF[i].length(); j++) { char c = LOAF[i].charAt(j); if (c != '.') f.set(cu - 7 + j, y + LOAF.length - 1 - i, v, c == 'o' ? "minecraft:brown_terracotta" : c == 'y' ? "minecraft:yellow_terracotta" : "minecraft:orange_terracotta"); }
    }

    /** food bank: a warm timber hall with a serving counter, long tables, a store room and a loading bay */
    public static void bank(Out o, Lot lot, Rand r) {
        Towers.pave(o, lot); Frame f = new Frame(o, lot); int W = f.W, D = f.D, cu = W / 2, u0 = 3, u1 = W - 4, v0 = 8, v1 = D - 4, H = 9;
        String wall = "minecraft:white_concrete", post = "minecraft:stripped_spruce_log[axis=y]";
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (!f.touches(u, v, u, v)) continue; boolean e = u == u0 || u == u1 || v == v0 || v == v1; int al = u == u0 || u == u1 ? v : u;
            f.set(u, 0, v, (u + v) % 2 == 0 ? "minecraft:birch_planks" : "minecraft:oak_planks");
            for (int y = 1; y <= H; y++) f.set(u, y, v, !e ? AIR : al % 5 == 0 ? post : y >= 2 && y <= 6 ? "minecraft:glass" : wall);
            int ry = H + 1 + Math.min(v - v0, v1 - v) / 3; f.set(u, ry, v, "minecraft:spruce_planks"); if (e) f.box(u, H + 1, v, u, ry, v, wall);
            if (u % 6 == 2 && v % 6 == 2 && !e) { f.set(u, ry - 1, v, "minecraft:chain[axis=y]"); f.set(u, ry - 2, v, "minecraft:lantern[hanging=true]"); }
        }
        f.box(cu - 9, H + 1, v0, cu + 9, H + 9, v0, "minecraft:lime_terracotta"); loaf(f, cu, H + 2, v0 - 1);
        f.box(cu - 2, 1, v0, cu + 2, 3, v0, AIR); f.box(cu - 5, 5, v0 - 4, cu + 5, 5, v0 - 1, "minecraft:lime_concrete"); for (int s = -5; s <= 5; s += 10) f.box(cu + s, 1, v0 - 4, cu + s, 4, v0 - 4, post);
        f.sign(cu - 3, 2, v0 - 1, Frame.FRONT, "食物银行", "免费领餐", "向志愿者点右键", "每人都有份"); f.sign(cu + 3, 2, v0 - 1, Frame.FRONT, "FOOD BANK", "Free meals", "Right-click", "a volunteer");
        // serving counter across the hall, volunteers behind it
        int cv = v0 + 9; for (int u = u0 + 4; u <= u1 - 4; u++) { f.set(u, 1, cv, u % 7 == 0 ? "minecraft:barrel[facing=up]" : "minecraft:smooth_quartz"); f.set(u, 2, cv, u % 3 == 0 ? "minecraft:cake" : u % 3 == 1 ? "minecraft:white_carpet" : "minecraft:flower_pot"); f.set(u, 5, cv, "minecraft:lime_wool"); }
        for (int k = 0; k < 4; k++) f.npc(u0 + 7 + k * (u1 - u0 - 14) / 3, 1, cv + 1, "volunteer");
        for (int u = u0 + 6; u <= u1 - 6; u += 8) { f.box(u, 1, cv - 5, u, 1, cv - 2, "minecraft:spruce_fence[" + f.along(false) + "]"); }                     // queue rails
        // kitchen line and open shelves behind the counter
        int sv = cv + 4; for (int u = u0 + 2; u <= u1 - 2; u++) { int k = u % 6; f.set(u, 1, sv, k == 0 ? "minecraft:smoker[facing=" + f.f(Frame.FRONT) + "]" : k == 1 ? Props.sink(f.dir(Frame.BACK)) : k == 2 ? "minecraft:furnace[facing=" + f.f(Frame.FRONT) + "]" : "minecraft:smooth_quartz"); f.box(u, 1, sv + 1, u, 4, sv + 1, u % 6 == 3 ? AIR : wall); }
        for (int u = u0 + 5; u < u1; u += 12) { f.box(u - 2, 1, sv, u - 2, 1, sv, AIR); f.box(u - 2, 1, sv + 1, u - 2, 2, sv + 1, AIR); }
        for (int u = u0 + 2; u <= u1 - 2; u += 3) for (int v = sv + 4; v <= v1 - 3; v += 4) for (int y = 1; y <= 3; y++) f.set(u, y, v, y == 2 && (u + v) % 4 == 0 ? "minecraft:hay_block[axis=x]" : (u + y) % 3 == 0 ? "minecraft:melon" : (u + y) % 3 == 1 ? "minecraft:pumpkin" : "minecraft:barrel[facing=up]");
        for (int i = 0; i < 4; i++) f.o.chest(f.x(u0 + 6 + i * 8, v1 - 1), f.y0 + 1, f.z(u0 + 6 + i * 8, v1 - 1), f.dir(Frame.FRONT), "food");
        // tables outside the queue, loading bay at the back
        for (int s = 0; s < 2; s++) for (int k = 0; k < 2; k++) { int u = s == 0 ? u0 + 3 : u1 - 8, v = v0 + 2 + k * 4; f.box(u, 1, v, u + 5, 1, v, "minecraft:spruce_slab[type=top]"); for (int i = 0; i < 6; i += 2) { f.set(u + i, 1, v - 1, Props.seat(f.dir(Frame.FRONT), "spruce")); f.set(u + i, 1, v + 1, Props.seat(f.dir(Frame.BACK), "spruce")); } }
        f.box(u1 - 8, 1, v1, u1 - 3, 4, v1, AIR); f.box(u1 - 8, 4, v1, u1 - 3, 4, v1, "minecraft:smooth_stone_slab[type=top]");
        for (int k = 0; k < 5; k++) f.npc(cu - 6 + k * 3, 1, cv - 3 - k % 2, "resident");
        for (int u = 4; u < W - 3; u += 9) if (Math.abs(u - cu) > 6) Parts.tree(o, f.x(u, 3), lot.y, f.z(u, 3), r, "cherry");
    }

    /** covered market: rows of stalls under a steel and glass roof, every trade with its keeper */
    public static void market(Out o, Lot lot, Rand r) {
        Towers.pave(o, lot); Frame f = new Frame(o, lot); int W = f.W, D = f.D, u0 = 2, u1 = W - 3, v0 = 3, v1 = D - 4, H = 7;
        String[] C = {"red", "green", "blue", "orange", "yellow", "cyan"}; String iron = "minecraft:light_gray_concrete";
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (!f.touches(u, v, u, v)) continue; boolean e = u == u0 || u == u1 || v == v0 || v == v1; f.set(u, 0, v, (u / 2 + v / 2) % 2 == 0 ? "minecraft:smooth_stone" : "minecraft:polished_andesite");
            if (e && (u + v) % 6 == 0) f.box(u, 1, v, u, H, v, iron); int wave = (int) Math.round(2.2 * Math.abs(Math.sin((u - u0) * Math.PI / 13))); f.set(u, H + 1 + wave, v, v % 5 == 0 || u % 13 == 2 ? iron : "minecraft:light_blue_stained_glass"); if (e) f.box(u, H, v, u, H + 1 + wave, v, iron);
        }
        f.box(W / 2 - 6, H + 2, v0 - 1, W / 2 + 6, H + 5, v0 - 1, "minecraft:red_concrete"); f.set(W / 2, H + 3, v0 - 2, Parts.hanzi(3, f.dir(Frame.BACK))); f.sign(W / 2 - 7, 2, v0 - 1, Frame.FRONT, "菜市场", "肉 菜 鱼 熟食");
        int n = 0;
        for (int v = v0 + 4; v + 5 < v1; v += 9) for (int u = u0 + 3; u + 6 < u1; u += 9, n++) {
            String c = C[(n + r.nextInt(2)) % 6]; int kind = n % 5;
            for (int a = 0; a < 7; a++) for (int b = 0; b < 4; b++) { boolean e = a == 0 || a == 6 || b == 0; f.set(u + a, 4, v + b, "minecraft:" + (a % 2 == 0 ? c : "white") + "_wool"); if (e && b < 3 && !(a == 6 && b == 2)) { f.set(u + a, 1, v + b, "minecraft:spruce_planks"); f.set(u + a, 2, v + b, goods(kind, a + b)); } }
            for (int a = 0; a <= 6; a += 6) f.box(u + a, 1, v + 3, u + a, 3, v + 3, "minecraft:spruce_fence"); f.set(u + 3, 3, v + 1, "minecraft:lantern[hanging=true]");
            f.npc(u + 3, 1, v + 2, kind == 1 || kind == 4 ? "chef" : kind == 0 ? "farmer" : "shopkeeper"); if (n % 3 == 0) f.npc(u + 3, 1, v - 2, "resident");
        }
        for (int u = u0 + 6; u < u1; u += 12) f.set(u, H, (v0 + v1) / 2, "minecraft:sea_lantern");
        f.o.chest(f.x(u1 - 2, v1 - 1), f.y0 + 1, f.z(u1 - 2, v1 - 1), f.dir(Frame.FRONT), "food");
    }
    private static String goods(int kind, int k) {
        switch (kind) {
            case 0: return k % 3 == 0 ? "minecraft:melon" : k % 3 == 1 ? "minecraft:pumpkin" : "minecraft:hay_block[axis=y]";
            case 1: return k % 2 == 0 ? "minecraft:cake" : "minecraft:flower_pot";
            case 2: return k % 2 == 0 ? "minecraft:barrel[facing=up]" : "minecraft:red_carpet";
            case 3: return k % 3 == 0 ? "minecraft:light_blue_stained_glass" : "minecraft:snow[layers=3]";
            default: return k % 3 == 0 ? "minecraft:cauldron" : "minecraft:white_carpet";
        }
    }

    /** glasshouses with beds of vegetables */
    public static void greenhouse(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); int W = f.W, D = f.D, n = Math.max(1, (W - 2) / 15), w = (W - 2) / n; f.box(0, 0, 0, W - 1, 0, D - 1, "minecraft:gravel"); int k0 = r.nextInt(6);
        for (int i = 0; i < n; i++) {
            int a = 1 + i * w, b = a + w - 2, v0 = 3, v1 = D - 4;
            for (int u = a; u <= b; u++) { int h = 3 + (int) Math.round(Math.sqrt(Math.max(0, 1 - Math.pow((u - (a + b) / 2.0) / ((b - a) / 2.0), 2))) * 4); for (int v = v0; v <= v1; v++) { if (!f.touches(u, v, u, v)) continue; boolean rib = v % 5 == 0; if (u == a || u == b) f.box(u, 1, v, u, h, v, rib ? "minecraft:white_concrete" : "minecraft:glass"); else if (v == v0 || v == v1) f.box(u, 1, v, u, h, v, "minecraft:glass"); f.set(u, h + 1, v, rib ? "minecraft:white_concrete" : "minecraft:glass"); } }
            int m = (a + b) / 2; f.box(m, 1, v0, m, 2, v0, AIR); f.box(m, 1, v1, m, 2, v1, AIR);
            field(f, a + 1, v0 + 1, m - 1, v1 - 1, 0, (k0 + i * 2) % 6); field(f, m + 1, v0 + 1, b - 1, v1 - 1, 0, (k0 + i * 2 + 1) % 6); f.box(m, 0, v0, m, 0, v1, "minecraft:smooth_stone");
            for (int v = v0 + 4; v < v1; v += 8) f.set(m, 7, v, "minecraft:lantern[hanging=true]"); f.npc(m, 1, D / 2, "farmer");
        }
        f.sign(W / 2 + 2, 2, 2, Frame.FRONT, "社区温室", "熟了就可以摘");
    }
    /** allotment gardens: little plots with sheds, fences and scarecrows */
    public static void allotments(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); int W = f.W, D = f.D; f.box(0, 0, 0, W - 1, 0, D - 1, "minecraft:dirt_path"); int n = Math.max(2, W / 14), m = Math.max(2, D / 14), pw = W / n, pd = D / m;
        for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
            int a = i * pw + 1, b = a + pw - 3, c = j * pd + 1, d = c + pd - 3, kind = r.nextInt(6); boolean shed = r.chance(.45); String wood = r.pick("spruce", "oak", "birch"), rf = r.pick("red", "blue", "green");
            field(f, a + 1, c + 1, b - 1, d - 1, 0, kind); for (int u = a; u <= b; u++) for (int v : new int[]{c, d}) if (Math.abs(u - (a + b) / 2) > 0) f.set(u, 1, v, "minecraft:" + wood + "_fence[" + f.along(true) + "]"); for (int v = c; v <= d; v++) for (int u : new int[]{a, b}) f.set(u, 1, v, "minecraft:" + wood + "_fence[" + f.along(false) + "]");
            if (shed) { f.box(a + 1, 0, d - 4, a + 4, 0, d - 1, "minecraft:" + wood + "_planks"); f.box(a + 1, 1, d - 4, a + 4, 3, d - 1, "minecraft:" + wood + "_planks"); f.box(a + 2, 1, d - 3, a + 3, 3, d - 2, AIR); f.box(a + 2, 1, d - 4, a + 2, 2, d - 4, AIR); f.box(a + 1, 4, d - 4, a + 4, 4, d - 1, "minecraft:" + rf + "_wool"); f.set(a + 3, 1, d - 2, "minecraft:composter"); f.set(a + 2, 1, d - 2, "minecraft:barrel[facing=up]"); }
            else { f.set(b - 2, 1, c + 2, "minecraft:spruce_fence"); f.set(b - 2, 2, c + 2, "minecraft:hay_block[axis=y]"); f.set(b - 2, 3, c + 2, "minecraft:carved_pumpkin[facing=" + f.f(Frame.FRONT) + "]"); }
            if ((i + j) % 3 == 0) f.npc((a + b) / 2, 1, c == 1 ? c : c - 1, "farmer");
        }
        f.sign(W / 2, 2, 0, Frame.FRONT, "市民菜园"); f.set(W / 2, 1, 1, "minecraft:spruce_planks"); f.set(W / 2, 2, 1, "minecraft:spruce_planks");
    }
    /** farm tower: ten glazed storeys of crops under lamps around a stair and lift core */
    public static void tower(Out o, Lot lot, Rand r) {
        Towers.pave(o, lot); Frame f = new Frame(o, lot); int W = f.W, D = f.D, FH = 6, n = 9, top = n * FH, u0 = 4, u1 = W - 5, v0 = 4, v1 = D - 5, cu = W / 2, kv = D / 2 - 5; String w = "minecraft:white_concrete";
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (!f.touches(u, v, u, v)) continue; boolean e = u == u0 || u == u1 || v == v0 || v == v1; int al = u == u0 || u == u1 ? v : u;
            for (int y = 0; y <= top; y++) { boolean s = y % FH == 0; int fl = y / FH; if (e) f.set(u, y, v, s ? w : y % FH == 1 && fl > 0 ? Parts.leaves((al + fl) % 5 < 2 ? "flowering_azalea" : "azalea") : al % 8 == 0 ? w : "minecraft:glass"); else if (s) f.set(u, y, v, y > 0 && u % 4 == 2 && v % 4 == 2 ? "minecraft:sea_lantern" : "minecraft:smooth_stone"); }
            f.set(u, top + 1, v, e ? w : AIR);
        }
        int[] ys = new int[n + 1]; for (int i = 0; i <= n; i++) ys[i] = i * FH;
        for (int i = 1; i <= n; i++) {                                    // raised beds, two blocks above the slab's lamps below
            int y = i * FH + (i == n ? 1 : 1), k = (i + r.nextInt(3)) % 6; for (int s = 0; s < 2; s++) { int a = s == 0 ? u0 + 2 : cu + 7, b = s == 0 ? cu - 7 : u1 - 2; bed(f, a, v0 + 2, b, v1 - 2, y, (k + s) % 6); }
            bed(f, cu - 4, v0 + 2, cu + 4, kv - 4, y, (k + 2) % 6); if (i % 2 == 1) f.npc(cu - 5, y, kv - 3, "farmer");
        }
        Interior.core(f, cu - 3, kv, ys, FH, "minecraft:light_gray_concrete", true);
        f.box(cu - 1, 1, v0, cu + 1, 3, v0, AIR); f.sign(cu - 2, 2, v0 - 1, Frame.FRONT, "垂直农场", "电梯上楼", "每层都能摘"); f.npc(cu + 6, 1, v0 + 4, "volunteer"); f.npc(cu - 6, 1, v0 + 5, "shopkeeper"); f.sign(cu + 2, 2, v0 - 1, Frame.FRONT, "一楼有志愿者", "免费发餐");
        for (int s = 0; s < 2; s++) for (int v = v0 + 5; v < v1 - 4; v += 5) for (int a = 0; a < 5; a++) { int u = (s == 0 ? u0 + 3 : u1 - 7) + a; f.set(u, 1, v, a % 2 == 0 ? "minecraft:pumpkin" : "minecraft:hay_block[axis=y]"); if (a == 2) f.set(u, 2, v, "minecraft:melon"); }
        f.o.chest(f.x(cu + 7, v0 + 2), f.y0 + 1, f.z(cu + 7, v0 + 2), f.dir(Frame.FRONT), "food");
    }
    private static void bed(Frame f, int u0, int v0, int u1, int v1, int y, int kind) {
        if (u1 - u0 < 3 || v1 - v0 < 3) return; f.box(u0, y, v0, u1, y, v1, "minecraft:spruce_planks"); field(f, u0 + 1, v0 + 1, u1 - 1, v1 - 1, y, kind);
        for (int u = u0 + 1; u < u1; u++) for (int v = v0 + 4; v < v1; v += 7) f.set(u, y - 1, v, "minecraft:smooth_stone");
    }
}
