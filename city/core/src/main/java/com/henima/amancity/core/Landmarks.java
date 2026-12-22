package com.henima.amancity.core;

/** Big one-off buildings: broadcasting tower, funfair, shopping mall, school, hospital. */
public final class Landmarks {
    private Landmarks() {}
    static final String AIR = Parts.AIR;

    /** steel broadcasting tower on four curved legs with two observation decks, reached by lift */
    public static void tvTower(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); int W = f.W, D = f.D, cu = W / 2, cv = D / 2, H = 170;
        String a = r.pick("minecraft:orange_concrete", "minecraft:red_concrete", "minecraft:light_blue_concrete"), b = "minecraft:white_concrete";
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) f.set(u, 0, v, Math.hypot(u - cu, v - cv) % 7 < 1 ? "minecraft:light_gray_concrete" : (u < 2 || v < 2 || u > W - 3 || v > D - 3) ? "minecraft:grass_block" : "minecraft:smooth_stone");
        double base = Math.min(W, D) / 2.0 - 4;
        for (int y = 1; y <= H; y++) {
            double w = 1.6 + (base - 1.6) * Math.pow(1 - y / (double) H, 2.6); int k = (int) Math.round(w), t = y > 60 ? 0 : 1; String c = (y / 14) % 2 == 0 ? a : b;
            for (int su = -1; su <= 1; su += 2) for (int sv = -1; sv <= 1; sv += 2) for (int i = 0; i <= t; i++) for (int j = 0; j <= t; j++) f.set(cu + su * (k - i), y, cv + sv * (k - j), c);
            if (k < 2) continue;
            int period = Math.max(6, Math.min(16, 2 * k)); double ph = (y % period) / (double) period;      // X bracing between the legs
            for (int s = -1; s <= 1; s += 2) for (double q : new double[]{ph, 1 - ph}) { int e = (int) Math.round(-k + 2 * k * q); if (y > 12 || Math.abs(e) > k - 4) { f.set(cu + e, y, cv + s * k, c); f.set(cu + s * k, y, cv + e, c); } }
            if (y % period == 0) for (int e = -k; e <= k; e++) for (int s = -1; s <= 1; s += 2) { f.set(cu + e, y, cv + s * k, c); f.set(cu + s * k, y, cv + e, c); }
        }
        // foot building
        f.box(cu - 7, 1, cv - 7, cu + 7, 5, cv + 7, "minecraft:glass"); f.box(cu - 6, 1, cv - 6, cu + 6, 4, cv + 6, AIR); f.box(cu - 7, 6, cv - 7, cu + 7, 6, cv + 7, "minecraft:smooth_quartz"); f.box(cu - 6, 5, cv - 6, cu + 6, 5, cv + 6, "minecraft:smooth_quartz");
        for (int s : new int[]{-5, 5}) f.set(cu + s, 5, cv + s, "minecraft:sea_lantern");
        for (int s = -1; s <= 1; s += 2) f.box(cu - 1, 1, cv + 7 * s, cu + 1, 3, cv + 7 * s, AIR);
        // observation decks
        int[] deck = {62, 122};
        for (int q = 0; q < 2; q++) {
            int y = deck[q], rad = q == 0 ? 11 : 7;
            for (int du = -rad; du <= rad; du++) for (int dv = -rad; dv <= rad; dv++) {
                double d = Math.hypot(du, dv); if (d > rad + .3) continue; boolean e = d > rad - .9; int u = cu + du, v = cv + dv;
                f.set(u, y, v, "minecraft:smooth_quartz"); f.set(u, y + 5, v, e ? "minecraft:sea_lantern" : "minecraft:smooth_quartz"); if (e) f.set(u, y - 1, v, "minecraft:light_gray_concrete");
                for (int i = 1; i <= 4; i++) f.set(u, y + i, v, e ? "minecraft:light_blue_stained_glass" : AIR);
                if (!e && Math.floorMod(du, 5) == 2 && Math.floorMod(dv, 5) == 2) f.set(u, y + 5, v, "minecraft:shroomlight");
            }
            f.npc(cu + 4, y + 1, cv + 2, q == 0 ? "shopkeeper" : "resident");
        }
        for (int y : new int[]{0, deck[0], deck[1]}) { for (int s = -1; s <= 1; s += 2) f.box(cu + 2 * s, y + 1, cv - 1, cu + 2 * s, y + 3, cv + 1, "minecraft:glass"); f.set(cu, y, cv, Props.ELEVATOR); f.set(cu, y + 4, cv, "minecraft:sea_lantern"); }
        for (int y = 6; y < deck[1]; y++) if (y < deck[0] || y > deck[0] + 4) for (int[] q : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) f.set(cu + q[0], y, cv + q[1], (y & 7) == 0 ? "minecraft:sea_lantern" : "minecraft:light_gray_stained_glass");
        for (int y = 6; y < deck[1]; y++) if (y != deck[0] && y != deck[0] + 4 ) f.set(cu, y, cv, AIR);
        f.set(cu, deck[0], cv, Props.ELEVATOR);
        for (int i = 1; i <= 34; i++) f.set(cu, H + i, cv, i < 14 ? (i / 4 % 2 == 0 ? a : b) : i == 34 ? "minecraft:redstone_block" : "minecraft:iron_bars");
        f.npc(cu + 9, 1, 3, "resident"); f.npc(cu - 9, 1, 4, "resident"); f.npc(cu + 4, 1, cv + 3, "shopkeeper");
        for (int u = 3; u < W - 2; u += 8) for (int v : new int[]{1, D - 2}) Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, "sakura");
    }

    /** funfair: big wheel, carousel, a coaster with real rails, tents and stalls */
    public static void funfair(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); int W = f.W, D = f.D; String[] C = {"red", "yellow", "light_blue", "lime", "magenta", "orange", "white", "cyan"};
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) f.set(u, 0, v, (u + v) % 6 == 0 ? "minecraft:pink_concrete" : (u - v + 600) % 6 == 0 ? "minecraft:light_blue_concrete" : "minecraft:smooth_stone");
        int cu = Math.min(30, W / 3), cv = D - 9, R = Math.min(24, Math.min(cu - 2, 24)), hy = R + 6;
        for (int s = -2; s <= 2; s += 4) for (int y = 1; y <= hy; y++) { int k = (hy - y) * 9 / hy; f.set(cu - k, y, cv + s, "minecraft:white_concrete"); f.set(cu + k, y, cv + s, "minecraft:white_concrete"); }
        for (int s = -1; s <= 1; s += 2) for (int deg = 0; deg < 720; deg++) { double q = deg * Math.PI / 360; int u = cu + (int) Math.round(R * Math.cos(q)), y = hy + (int) Math.round(R * Math.sin(q)); f.set(u, y, cv + s, deg % 45 < 8 ? "minecraft:sea_lantern" : "minecraft:" + C[deg / 90 % 8] + "_concrete"); }
        for (int i = 0; i < 16; i++) {
            double q = i * Math.PI / 8; for (int k = 1; k < R; k++) f.set(cu + (int) Math.round(k * Math.cos(q)), hy + (int) Math.round(k * Math.sin(q)), cv + (i % 2 == 0 ? 1 : -1), "minecraft:light_gray_stained_glass");
            int u = cu + (int) Math.round(R * Math.cos(q)), y = hy + (int) Math.round(R * Math.sin(q)); String c = C[i % 8];
            f.box(u - 1, y - 3, cv - 1, u + 1, y - 3, cv + 1, "minecraft:" + c + "_concrete"); f.box(u - 1, y - 2, cv - 1, u + 1, y - 1, cv + 1, "minecraft:glass"); f.box(u, y - 2, cv, u, y - 1, cv, i % 3 == 0 ? "minecraft:shroomlight" : AIR); f.box(u - 1, y, cv, u + 1, y, cv, "minecraft:" + c + "_concrete");
        }
        f.box(cu - 1, hy - 1, cv - 2, cu + 1, hy + 1, cv + 2, "minecraft:gold_block");
        // carousel
        int pu = W - 14, pv = 12;
        for (int du = -8; du <= 8; du++) for (int dv = -8; dv <= 8; dv++) {
            double d = Math.hypot(du, dv); if (d > 8.3) continue; int sec = (int) Math.floor((Math.atan2(dv, du) + Math.PI) / (Math.PI / 4)) & 7;
            f.set(pu + du, 1, pv + dv, "minecraft:birch_slab[type=bottom]"); int y = 6 + (int) Math.round((8 - d) * .5); f.set(pu + du, y, pv + dv, "minecraft:" + (sec % 2 == 0 ? "red" : "white") + "_wool"); if (d > 7.4) f.set(pu + du, 5, pv + dv, (du + dv) % 2 == 0 ? "minecraft:sea_lantern" : "minecraft:yellow_wool");
        }
        f.box(pu, 1, pv, pu, 9, pv, "minecraft:gold_block");
        for (int i = 0; i < 8; i++) { int u = pu + (int) Math.round(5.4 * Math.cos(i * Math.PI / 4)), v = pv + (int) Math.round(5.4 * Math.sin(i * Math.PI / 4)); f.box(u, 2, v, u, 5, v, "minecraft:end_rod[facing=up]"); f.set(u, 3, v, i % 2 == 0 ? "minecraft:white_wool" : "minecraft:brown_wool"); }
        // striped tents, stalls, people
        for (int i = 0; i < 3; i++) {
            int u = cu + 26 + i * 9, v = 8, h = 4; if (u > pu - 14) break; String c = C[r.nextInt(6)];
            for (int du = -3; du <= 3; du++) for (int dv = -3; dv <= 3; dv++) { int m = Math.max(Math.abs(du), Math.abs(dv)); f.set(u + du, h + 3 - m, v + dv, "minecraft:" + ((du + dv & 1) == 0 ? c : "white") + "_wool"); if (m == 3 && !(dv == -3 && Math.abs(du) <= 1)) f.box(u + du, 1, v + dv, u + du, h - 1, v + dv, "minecraft:" + ((du + dv & 1) == 0 ? c : "white") + "_wool"); }
            f.set(u, h + 4, v, "minecraft:sea_lantern"); f.npc(u, 1, v, i % 2 == 0 ? "shopkeeper" : "chef");
        }
        // coaster loop with rails along the back
        int q0 = cu + 30, q1 = W - 4, w0 = D - 16, w1 = D - 3;
        if (q1 - q0 > 24) {
            java.util.List<int[]> t = new java.util.ArrayList<>();
            for (int u = q0; u < q1; u++) t.add(new int[]{u, w0}); for (int v = w0; v < w1; v++) t.add(new int[]{q1, v}); for (int u = q1; u > q0; u--) t.add(new int[]{u, w1}); for (int v = w1; v > w0; v--) t.add(new int[]{q0, v});
            int n = t.size(), len = q1 - q0; int[] h = new int[n];
            for (int i = 0; i < n; i++) { int a = i - 3, b = i - (len + w1 - w0) - 3; h[i] = i < len ? Math.max(1, Math.min(10, a)) : i < len + w1 - w0 + 3 ? Math.min(10, len - 4) : i < 2 * len + w1 - w0 - 2 ? Math.max(1, Math.min(10, len - 4) - Math.max(0, b)) : 1; }
            for (int i = 1; i < n; i++) h[i] = Math.max(h[i - 1] - 1, Math.min(h[i - 1] + 1, h[i]));
            for (int i = 0; i < n; i++) {
                int[] p = t.get(i), z = t.get((i + 1) % n), m = t.get((i + n - 1) % n); int du = z[0] - p[0], dv = z[1] - p[1], eu = p[0] - m[0], ev = p[1] - m[1]; Dir go = f.dir(du > 0 ? Frame.RIGHT : du < 0 ? Frame.LEFT : dv > 0 ? Frame.BACK : Frame.FRONT), from = f.dir(eu > 0 ? Frame.LEFT : eu < 0 ? Frame.RIGHT : ev > 0 ? Frame.FRONT : Frame.BACK);
                String shape; boolean st = go.opp() == from; int hn = h[(i + 1) % n], hm = h[(i + n - 1) % n];
                if (st) shape = hn > h[i] ? "ascending_" + go.id : hm > h[i] ? "ascending_" + from.id : go.alongX() ? "east_west" : "north_south";
                else { String ns = go == Dir.N || from == Dir.N ? "north" : "south", ew = go == Dir.E || from == Dir.E ? "east" : "west"; shape = ns + "_" + ew; }
                f.box(p[0], 1, p[1], p[0], h[i] - 1, p[1], i % 4 == 0 || h[i] == 1 ? "minecraft:white_concrete" : AIR);
                boolean pow = st && i % 3 == 0; f.set(p[0], h[i], p[1], pow ? "minecraft:redstone_block" : "minecraft:red_concrete");
                f.set(p[0], h[i] + 1, p[1], pow ? "minecraft:powered_rail[powered=true,shape=" + shape + "]" : "minecraft:rail[shape=" + shape + "]");
            }
            o.chest(f.x(q0 - 1, w0 - 2), lot.y + 1, f.z(q0 - 1, w0 - 2), f.dir(Frame.FRONT), "metro");
        }
        for (int i = 0; i < 9; i++) f.npc(r.range(4, W - 5), 1, r.range(2, Math.min(20, D / 2)), "resident");
        for (int u = 6; u < W; u += 12) Parts.lamp(o, f.x(u, 1), lot.y, f.z(u, 1));
    }

    /** four-storey mall around a glass-roofed atrium with stairs, galleries, a fountain and a cinema screen */
    public static void mall(Out o, Lot lot, Rand r) {
        Towers.pave(o, lot); Frame f = new Frame(o, lot); int W = f.W, D = f.D, u0 = 2, u1 = W - 3, v0 = 3, v1 = D - 3, FH = 5, n = 4, top = n * FH; long seed = r.next();
        String skin = r.pick("minecraft:white_concrete", "minecraft:smooth_quartz", "minecraft:gray_concrete", "minecraft:waxed_cut_copper"), glow = r.pick("minecraft:sea_lantern", "minecraft:pearlescent_froglight", "minecraft:ochre_froglight");
        int a0 = u0 + (u1 - u0) / 3, a1 = u1 - (u1 - u0) / 3, b0 = v0 + (v1 - v0) / 4, b1 = v1 - (v1 - v0) / 4;             // the atrium
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (!f.touches(u, v, u, v)) continue; boolean e = u == u0 || u == u1 || v == v0 || v == v1, at = u > a0 && u < a1 && v > b0 && v < b1, rim = !at && u >= a0 && u <= a1 && v >= b0 && v <= b1; int al = u == u0 || u == u1 ? v : u;
            f.set(u, 0, v, (u / 3 + v / 3) % 2 == 0 ? "minecraft:smooth_quartz" : "minecraft:polished_diorite");
            for (int y = 1; y <= top; y++) {
                boolean slab = y % FH == 0; String s;
                if (e) s = y < FH ? (al % 6 == 0 ? skin : "minecraft:glass") : slab ? skin : Math.floorMod(al + y, 9) == 0 || Math.floorMod(al - y, 9) == 0 ? glow : Math.floorMod(Rand.hash(seed, al / 3, y / FH), 3) == 0 ? "minecraft:light_blue_stained_glass" : skin;
                else if (at) s = AIR;
                else if (slab) s = y == top ? "minecraft:light_gray_concrete" : (u % 5 == 2 && v % 5 == 2) ? "minecraft:sea_lantern" : "minecraft:smooth_quartz";
                else s = AIR;
                f.set(u, y, v, s);
                if (rim && slab && y < top) f.set(u, y + 1, v, "minecraft:glass_pane[" + f.along(v == b0 || v == b1) + "]");
            }
            if (at) f.set(u, top + 1 + Math.min(3, Math.min(Math.min(u - a0, a1 - u), Math.min(v - b0, b1 - v))), v, (u % 4 == 0 || v % 4 == 0) ? "minecraft:white_concrete" : "minecraft:light_blue_stained_glass");
            else if (e || rim) f.set(u, top + 1, v, skin);
            else if ((u * 7 + v * 5) % 23 == 0) f.set(u, top + 1, v, "minecraft:smoker[facing=" + f.f(Frame.FRONT) + "]");
        }
        for (int s = 0; s < 2; s++) { int v = s == 0 ? v0 : v1; f.box(W / 2 - 2, 1, v, W / 2 + 2, 3, v, AIR); f.set(W / 2, 5, s == 0 ? v0 - 1 : v1 + 1, Parts.hanzi(r.nextInt(16), f.dir(s == 0 ? Frame.BACK : Frame.FRONT))); }
        for (int fl = 0; fl < n; fl++) { final int y = fl * FH; Interior.fit(f, u0 + 2, v0 + 2, u1 - 2, v1 - 2, y, FH - 1, fl == n - 1 ? "restaurant" : fl == 2 ? "library" : "shop", Rand.hash(seed, fl), (u, v) -> !(u >= a0 - 2 && u <= a1 + 2 && v >= b0 - 2 && v <= b1 + 2) && !(Math.abs(u - W / 2) <= 3 && y == 0) && !(u <= u0 + 7 && v <= v0 + 12) && u < u1 - 1 && v < v1 - 1); if (fl > 0 || true) { f.npc(u0 + 4, y + 1, v1 - 4, fl == n - 1 ? "chef" : "shopkeeper"); f.npc(u1 - 4, y + 1, v0 + 4, "shopkeeper"); f.npc(a0 - 1, y + 1, b0 - 1, "resident"); } }
        // fountain in the atrium, stair and lift core in the front-left corner
        int cu = (a0 + a1) / 2, cv = (b0 + b1) / 2; for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) f.set(cu + du, 1, cv + dv, Math.max(Math.abs(du), Math.abs(dv)) == 2 ? "minecraft:smooth_quartz_slab[type=bottom]" : "minecraft:water[level=0]"); f.box(cu, 1, cv, cu, 3, cv, "minecraft:sea_lantern");
        int[] ys = new int[n + 1]; for (int i = 0; i <= n; i++) ys[i] = i * FH; Interior.core(f, u0 + 2, v0 + 2, ys, FH, "minecraft:light_gray_concrete", true);
        o.chest(f.x(u1 - 3, v1 - 2), lot.y + 1, f.z(u1 - 3, v1 - 2), f.dir(Frame.FRONT), "shop");
    }

    /** school: classroom wing, gym with a curved roof, sports field with a running track */
    public static void school(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot); int W = f.W, D = f.D, v0 = D - 13, v1 = D - 3, FH = 4, n = 4, top = n * FH; long seed = r.next(); String wall = r.pick("minecraft:white_concrete", "minecraft:bricks", "yuushya:cream_worn_concrete|minecraft:white_terracotta");
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) {
            if (!f.touches(u, v, u, v)) continue; f.set(u, 0, v, v > v0 - 4 ? "minecraft:smooth_stone" : "minecraft:grass_block"); if (u == 0 || u == W - 1 || v == 0 || v == D - 1) f.set(u, 1, v, Math.abs(u - W / 2) <= 2 && v == 0 ? AIR : "minecraft:iron_bars[" + f.along(v == 0 || v == D - 1) + "]");
            double q = Math.hypot(Math.max(0, Math.abs(u - (W - 1) / 2.0) - (W / 2.0 - 13)), v - (v0 - 3) / 2.0), hr = (v0 - 6) / 2.0; if (q <= hr && q > hr - 4) f.set(u, 0, v, (int) (q * 2) % 3 == 0 ? "minecraft:white_concrete" : "minecraft:red_terracotta");
        }
        int u0 = 2, u1 = W - 16, cu = u0 + 1;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) for (int y = 0; y <= top; y++) {
            boolean e = u == u0 || u == u1 || v == v0 || v == v1, slab = y % FH == 0, cor = v == v1 - 3; String s;
            if (y == 0) s = "minecraft:birch_planks"; else if (e) s = slab ? "minecraft:light_gray_concrete" : y % FH >= 2 && (v == v0 || v == v1) && u % 5 != 0 ? "minecraft:glass" : wall; else if (slab) s = y == top ? "minecraft:light_gray_concrete" : u % 5 == 2 && (v - v0) % 4 == 2 ? "minecraft:sea_lantern" : "minecraft:birch_planks"; else if (cor && u > u0 + 5) s = (u - u0) % 9 == 7 && y % FH <= 2 ? AIR : wall; else if ((u - u0) % 9 == 5 && v < v1 - 3 && u > u0 + 4) s = wall; else s = AIR;
            f.set(u, y, v, s);
        }
        int[] ys = {0, FH, 2 * FH, 3 * FH, top};
        for (int fl = 0; fl < n; fl++) { final int y = fl * FH; Interior.fit(f, u0 + 7, v0 + 1, u1 - 1, v1 - 4, y, 3, "school", Rand.hash(seed, fl), (u, v) -> v > v0 && v < v1 - 3 && u > u0 + 5 && u < u1 && (u - u0) % 9 != 5); f.npc(u0 + 12, y + 1, v1 - 2, "resident"); }
        Interior.core(f, cu, v0 + 1, ys, FH, "minecraft:light_gray_concrete", true);
        f.box(u0 + 7, 1, v1, u0 + 8, 2, v1, AIR); f.box(u0 + 8, 1, v0, u0 + 9, 2, v0, AIR);
        f.box((u0 + u1) / 2 - 1, top - 3, v0 - 1, (u0 + u1) / 2 + 1, top - 1, v0 - 1, "minecraft:white_concrete"); f.set((u0 + u1) / 2, top - 2, v0 - 1, "minecraft:black_concrete");      // clock
        int g0 = u1 + 3, g1 = W - 3;
        for (int u = g0; u <= g1; u++) { int h = 7 + (int) Math.round(3.5 * Math.sin((u - g0) / (double) (g1 - g0) * Math.PI)); for (int v = v0 - 2; v <= v1; v++) { boolean e = u == g0 || u == g1 || v == v0 - 2 || v == v1; f.set(u, 0, v, "minecraft:spruce_planks"); if (e) f.box(u, 1, v, u, h, v, (u + v) % 3 == 0 ? "minecraft:white_concrete" : "minecraft:light_gray_concrete"); f.set(u, h + 1, v, "minecraft:waxed_oxidized_cut_copper"); if (!e && (u + v) % 6 == 0) f.set(u, h, v, "minecraft:sea_lantern"); } }
        f.box((g0 + g1) / 2, 1, v0 - 2, (g0 + g1) / 2 + 1, 3, v0 - 2, AIR);
        for (int i = 0; i < 5; i++) f.npc(r.range(8, W - 9), 1, r.range(5, v0 - 6), "resident");
        for (int u = 5; u < W - 3; u += 9) Parts.tree(o, f.x(u, 2), lot.y, f.z(u, 2), r, "cherry");
    }

    /** hospital: two connected slabs with ribbon windows, ambulance bay, red cross, rooftop helipad */
    public static void hospital(Out o, Lot lot, Rand r) {
        Towers.pave(o, lot); Frame f = new Frame(o, lot); int W = f.W, D = f.D, FH = 4; long seed = r.next(); String w = "minecraft:white_concrete", g = r.pick("minecraft:light_blue_stained_glass", "minecraft:cyan_stained_glass");
        int[][] B = {{3, W - 4, 8, Math.min(D - 14, 20), 5}, {W / 2 - 9, W / 2 + 9, Math.min(D - 13, 21), D - 4, 9}};
        for (int[] b : B) for (int u = b[0]; u <= b[1]; u++) for (int v = b[2]; v <= b[3]; v++) { if (!f.touches(u, v, u, v)) continue; for (int y = 0; y <= b[4] * FH; y++) {
            boolean e = u == b[0] || u == b[1] || v == b[2] || v == b[3], slab = y % FH == 0; String s = y == 0 ? "minecraft:smooth_quartz" : e ? slab || y % FH == 1 ? w : (u + v) % 6 == 0 ? w : g : slab ? y == b[4] * FH ? "minecraft:light_gray_concrete" : u % 5 == 2 && v % 4 == 2 ? "minecraft:sea_lantern" : "minecraft:smooth_quartz" : AIR; f.set(u, y, v, s); }
            if (u == b[0] || u == b[1] || v == b[2] || v == b[3]) f.set(u, b[4] * FH + 1, v, w); }
        int[] a = B[0], t = B[1], ys = new int[t[4] + 1]; for (int i = 0; i < ys.length; i++) ys[i] = i * FH;
        for (int fl = 0; fl < a[4]; fl++) f.box(W / 2 - 1, fl * FH + 1, a[3], W / 2 + 1, fl * FH + 3, t[2], AIR);
        for (int fl = 0; fl < t[4]; fl++) for (int q = 0; q < 2; q++) { final int[] b = B[q]; if (fl >= b[4]) continue; final int y = fl * FH; Interior.fit(f, b[0] + 1, b[2] + 1, b[1] - 1, b[3] - 1, y, 3, fl == 0 ? "lobby" : fl == 1 && q == 0 ? "office" : "hotel", Rand.hash(seed, fl, q), (u, v) -> u > b[0] + 1 && u < b[1] - 1 && v > b[2] + 1 && v < b[3] - 1 && Math.abs(u - W / 2) > 3); if (fl % 2 == 0) f.npc(b[0] + 4, y + 1, b[2] + 2, "office"); }
        Interior.core(f, W / 2 - 2, t[2] + 2, ys, FH, "minecraft:light_gray_concrete", true);
        f.box(W / 2 - 2, 1, a[2], W / 2 + 2, 3, a[2], AIR); f.box(W / 2 - 5, 4, a[2] - 4, W / 2 + 5, 4, a[2] - 1, w); for (int s : new int[]{-5, 5}) f.box(W / 2 + s, 1, a[2] - 4, W / 2 + s, 3, a[2] - 4, w);
        int y = t[4] * FH - 5; for (int i = -2; i <= 2; i++) { f.set(W / 2 + i, y, t[2] - 1, "minecraft:red_concrete"); f.set(W / 2, y + i, t[2] - 1, "minecraft:red_concrete"); }
        Towers.helipad(f, W / 2 + (t[1] - W / 2) / 2 + 1, t[3] - 4, 3, t[4] * FH, r);
        f.box(8, 1, 2, 11, 2, 3, w); f.set(8, 2, 2, g); f.set(8, 2, 3, g); f.box(9, 1, 2, 11, 1, 3, "minecraft:red_concrete"); f.set(9, 3, 2, "minecraft:sea_lantern");      // ambulance
        for (int u = 4; u < W - 3; u += 10) Parts.tree(o, f.x(u, 5), lot.y, f.z(u, 5), r, "small");
    }
}
