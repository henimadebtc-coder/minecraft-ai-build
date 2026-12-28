package com.henima.amancity.core;

import static com.henima.amancity.core.Grand.*;

/** International airport, about 1440 x 600: forecourt with car parks and hotel, a terminal of two storeys (arrivals below, check-in,
 *  security, shops and gates above), four piers with aircraft at the gates, tower, hangars, freight, two runways. */
final class Airport {
    private Airport() {}
    static final String BLUEC = Grand.BLUEC;
    static final int TV0 = 104, TV1 = 164, PV = 300;                   // terminal, end of the piers
    static void draw(Out o, Lot l, long s) {
        Frame f = new Frame(o, l); final int W = f.W, D = f.D, T0 = 260, T1 = W - 260, r2 = D - 176, r1 = D - 58; int n = 5, step = (T1 - T0) / n;
        each(f, 0, 0, W - 1, D - 1, (u, v) -> f.set(u, 0, v, ground(u, v, W, D, r1, r2, s)));
        each(f, 60, r2, W - 61, r1 + 44, (u, v) -> { boolean a = v == r2 || v == r2 + 44 || v == r1 || v == r1 + 44; if (a && u % 14 == 0) f.set(u, 1, v, "minecraft:sea_pickle[pickles=4,waterlogged=false]"); });
        // terminal
        each(f, T0, TV0, T1, TV1, (u, v) -> terminal(f, u, v, T0, T1, s));
        for (int k = 0; k < n; k++) { int m = T0 + step / 2 + k * step; pier(f, m, s + k); f.sign(m - 5, 4, TV0 - 1, Frame.FRONT, "国际机场", (k + 1) + " 号门"); for (int i = 0; i < 6; i++) { f.npc(m - 20 + i * 8, 1, TV0 + 8 + i % 3 * 5, i % 3 == 0 ? "office" : "resident"); f.npc(m - 18 + i * 7, 8, TV0 + 20 + i % 2 * 9, i == 0 ? "police" : i == 1 ? "conductor" : "resident"); } stairs(f, m + 24); stairs(f, m - 27); }
        // forecourt: taxis, car parks, hotel, station staff
        for (int k = 0; k < 4; k++) { int u = 270 + k * 240; if (f.touches(u - 4, 6, u + 50, 56)) { if (k == 1) Services.canteen(o, f.sub(u, 8, u + 43, 51, 0, 0), new Rand(s + 40)); else if (k == 2) Sky.tower(o, f.sub(u, 8, u + 45, 53, 0, 0), new Rand(s + 41), 78, "sail", "helipad"); else Services.parking(o, f.sub(u, 8, u + 43, 51, 0, 0), new Rand(s + 42 + k)); } }
        for (int k = 0; k < 40; k++) { int u = T0 + 12 + k * ((T1 - T0 - 24) / 40); if (Math.floorMod(Rand.hash(s, k), 3) > 0) taxi(f, u, 88); if (k % 3 == 0 && f.touches(u - 2, 78, u + 2, 82)) Parts.lamp(o, f.x(u, 80), l.y, f.z(u, 80)); }
        for (int k = 0; k < 10; k++) for (int j = 0; j < 2; j++) { int u = 40 + k * 20 + (k > 4 ? W - 300 : 0), v = 14 + j * 24; if (f.touches(u - 6, v - 6, u + 6, v + 6)) Parts.tree(o, f.x(u, v), l.y, f.z(u, v), new Rand(Rand.hash(s, k, j)), j == 0 ? "ginkgo" : "small"); }
        // west: freight and fire station; east: hangars; tower beside the terminal
        if (f.touches(T0 - 70, TV0, T0 - 10, TV0 + 60)) Services.control(o, f.sub(T0 - 62, TV0 + 6, T0 - 19, TV0 + 49, 0, Frame.FRONT), new Rand(s + 50)); if (f.touches(T1 + 10, TV0, T1 + 70, TV0 + 60)) Services.fire(o, f.sub(T1 + 16, TV0 + 6, T1 + 59, TV0 + 49, 0, Frame.FRONT), new Rand(s + 51));
        for (int k = 0; k < 3; k++) { int u0 = 24 + k * 62, v0 = 200; hall(f, u0, v0, u0 + 56, v0 + 52, 20, WH, BLUEC, GL, 6); if (f.touches(u0 - 4, v0 + 40, u0 + 60, v0 + 60)) f.box(u0 + 4, 1, v0 + 52, u0 + 52, 16, v0 + 52, A); plane(f, u0 + 28, v0 + 4, 2, k, false); f.npc(u0 + 10, 1, v0 + 40, "engineer"); f.npc(u0 + 40, 1, v0 + 30, "engineer"); }
        for (int k = 0; k < 3; k++) { int u0 = W - 214 + k * 64, v0 = 200; hall(f, u0, v0, u0 + 58, v0 + 44, 13, PAVE, "minecraft:orange_concrete", GL, 3); if (f.touches(u0 - 4, v0 + 30, u0 + 60, v0 + 60)) for (int g = 0; g < 4; g++) f.box(u0 + 5 + g * 14, 1, v0 + 44, u0 + 10 + g * 14, 5, v0 + 44, A); final int uu = u0, K = k; each(f, u0 + 4, v0 + 6, u0 + 54, v0 + 36, (u, v) -> { if ((v - v0) % 6 < 3 && (u - uu) % 13 > 3) for (int y = 1; y <= 5; y++) if (Math.floorMod(Rand.hash(s, K, u, y, v), 5) > 0) f.set(u, y, v, y % 3 == 0 ? "minecraft:iron_block" : Math.floorMod(Rand.hash(s, u / 3, y / 3, v / 3), 2) == 0 ? "minecraft:barrel[facing=up]" : "minecraft:brown_terracotta"); }); f.npc(u0 + 20, 1, v0 + 40, "worker"); plane(f, u0 + 28, v0 + 56, 0, k + 3, true); }
        for (int k = 0; k < 6; k++) if (f.touches(20 + k * 22, 120, 44 + k * 22, 150)) { Plant.cyl(f, 34 + k * 22, 134, 8, 1, 11, WH, true); Plant.cyl(f, 34 + k * 22, 134, 8, 12, 12, "minecraft:light_gray_concrete", false); }
        // one taking off, one landing, two taxiing
        plane(f, 210, r1 + 22, 1, 7, true); plane(f, W - 420, r2 + 22, 3, 8, true); plane(f, W / 2 + 90, r1 - 40, 1, 9, true);
        air(f, W - 170, r1 + 22, 62, 10);
        each(f, 0, 0, W - 1, D - 1, (u, v) -> { if ((u == 0 || u == W - 1 || v == D - 1) && v > 96 || v == 96 && (u < T0 - 80 || u > T1 + 80)) f.box(u, 1, v, u, 2, v, "minecraft:iron_bars[" + f.along(v == D - 1 || v == 96) + "]"); });
    }
    private static String ground(int u, int v, int W, int D, int r1, int r2, long s) {
        for (int k = 0; k < 2; k++) { int r = k == 0 ? r1 : r2, a = v - r; if (a >= 0 && a <= 44 && u >= 60 && u < W - 60) { int e = Math.min(u - 60, W - 61 - u); if (a == 2 || a == 42) return WH; if (e >= 6 && e < 26 && a > 5 && a < 39 && (a - 6) % 6 < 3) return WH; if (a >= 21 && a <= 23 && e > 40 && u % 30 < 17) return WH; if (e >= 60 && e < 76 && (a > 8 && a < 14 || a > 30 && a < 36)) return WH; return ASPH; } }
        int t1 = r1 - 40, t2 = r2 - 34; for (int t : new int[]{t1, t2}) if (Math.abs(v - t) <= 10 && u >= 60 && u < W - 60) return v == t ? YEL : ASPH;
        for (int k = 0; k < 7; k++) { int c = 80 + k * (W - 160) / 6; if (Math.abs(u - c) <= 10 && v >= PV + 10 && v <= r1 + 10) return u == c ? YEL : ASPH; }
        if (v >= TV1 && v < t2 + 4 && u > 16 && u < W - 17) return (v == PV + 14) ? YEL : u % 16 == 0 || v % 16 == 0 ? PAVE : STO;
        if (v < 96) { if (v >= 82 && v < 96 || v >= 60 && v < 70) return v == 65 || v == 89 ? Math.floorMod(u, 6) < 3 ? WH : ASPH : ASPH; if (v >= 70 && v < 82 || v < 4) return (u + v) % 6 == 0 ? DIOR : PAVE; if (u > 250 && u < W - 250) return u % 6 == 0 || v % 6 == 0 ? PAVE : STO; return GRASS; }
        return v < TV1 + 30 ? u % 12 == 0 || v % 12 == 0 ? PAVE : STO : GRASS;
    }
    /** one column of the terminal; a wave-shaped roof on white columns, glass all round */
    private static void terminal(Frame f, int u, int v, int T0, int T1, long s) {
        int a = u - T0, b = v - TV0, w = T1 - T0, d = TV1 - TV0; boolean e = a == 0 || b == 0 || a == w || b == d; int roof = 19 + (int) Math.round(3.5 * Math.sin(a / 21.0) + 2 * Math.cos(b / 14.0)); for (int y = 1; y < roof; y++) f.set(u, y, v, A);
        f.set(u, 0, v, a % 12 == 0 || b % 12 == 0 ? "minecraft:smooth_quartz" : DIOR); f.set(u, roof, v, a % 12 == 0 ? WH : (a % 6 == 3 && b % 6 == 3) ? LMP : a % 12 < 4 ? BLUE : WH); f.set(u, roof + 1, v, a % 12 < 4 ? A : "minecraft:smooth_quartz_slab[type=bottom]");
        if (e) { boolean door = b == 0 && a % 36 >= 14 && a % 36 <= 20; for (int y = 1; y < roof; y++) f.set(u, y, v, door && y < 5 ? A : a % 12 == 0 && (b == 0 || b == d) || (a == 0 || a == w) && b % 12 == 0 ? WH : y == 7 || y == 5 && door ? "minecraft:light_gray_concrete" : BLUE); return; }
        if (a % 24 == 0 && (b == 18 || b == 42)) { f.box(u, 1, v, u, roof - 1, v, WH); return; }
        boolean up = b >= 14; if (up) f.set(u, 7, v, a % 8 == 4 && b % 8 == 4 ? LMP : a % 10 == 0 ? PAVE : "minecraft:polished_andesite"); if (b == 14) f.set(u, 8, v, "minecraft:glass_pane[" + f.along(true) + "]"); long h = Rand.hash(s, a / 6, b / 6);
        // ground floor: baggage belts, hire cars, cafe
        if (b >= 20 && b <= 52) { int p = a % 40, q = b - 20; if (p >= 6 && p <= 26 && q >= 4 && q <= 14) { boolean rim = p == 6 || p == 26 || q == 4 || q == 14; if (rim) { f.set(u, 1, v, "minecraft:black_concrete"); if (Math.floorMod(Rand.hash(s, u, v), 5) == 0) f.set(u, 2, v, new String[]{"minecraft:brown_terracotta", "minecraft:blue_terracotta", "minecraft:barrel[facing=up]"}[(int) Math.floorMod(h, 3)]); } else if (q == 9) f.set(u, 1, v, "minecraft:gray_concrete"); } else if (q > 22 && p > 4 && p < 34 && p % 5 == 0 && q % 4 == 0) f.set(u, 1, v, "minecraft:spruce_slab[type=bottom]"); }
        if (!up) return;                                                    // upper floor
        int p = a % 40; if (b >= 18 && b <= 26) { if (b == 21 && p > 5 && p < 34 && p % 3 != 0) f.set(u, 8, v, "minecraft:smooth_quartz"); if (b == 21 && p > 5 && p < 34 && p % 3 == 1) f.set(u, 9, v, Props.monitor(f.dir(Frame.FRONT))); if (b == 23 && p > 5 && p < 34) f.set(u, 8, v, "minecraft:black_concrete"); if (b == 24 && p > 5 && p < 34) f.box(u, 8, v, u, 11, v, p % 9 == 0 ? BLUEC : WH); }
        else if (b == 31) { if (p % 8 != 4 && p % 8 != 5) f.box(u, 8, v, u, 9, v, GL); else if (p % 8 == 4) {} } else if (b >= 34 && b <= 40) { int c = a / 13; if (a % 13 == 0) f.box(u, 8, v, u, 11, v, WH); else if (b == 40) f.box(u, 8, v, u, 11, v, "minecraft:" + new String[]{"red", "blue", "lime", "orange", "purple"}[Math.floorMod(c, 5)] + "_concrete"); else if (b == 38 && a % 3 != 0) f.set(u, 8, v, Props.goods(c + a, f.dir(Frame.BACK))); else if (b == 35 && a % 13 < 8 && a % 13 > 3) f.set(u, 8, v, "minecraft:smooth_quartz_slab[type=top]"); f.set(u, 12, v, WH); }
        else if (b >= 45 && b < d - 3 && p % 10 > 1 && p % 10 < 8 && b % 4 == 1) f.set(u, 8, v, Props.seat(f.dir(Frame.FRONT), "warped"));
    }
    /** broad steps from the arrivals hall to the upper floor */
    private static void stairs(Frame f, int u0) { if (!f.touches(u0 - 1, TV0 + 5, u0 + 4, TV0 + 16)) return; for (int i = 0; i < 7; i++) for (int k = 0; k < 4; k++) { f.set(u0 + k, 1 + i, TV0 + 8 + i, "minecraft:quartz_stairs[facing=" + f.f(Frame.BACK) + "]"); if (i > 0) f.box(u0 + k, 1, TV0 + 8 + i, u0 + k, i, TV0 + 8 + i, WH); f.box(u0 + k, 2 + i, TV0 + 8 + i, u0 + k, 5 + i + 1, TV0 + 8 + i, A); } }
    private static void pier(Frame f, int m, long s) {
        if (!f.touches(m - 66, TV1 - 1, m + 66, PV + 40)) return; each(f, m - 11, TV1, m + 11, PV, (u, v) -> { int a = u - m, b = v - TV1; boolean e = Math.abs(a) == 11 || v == PV; if (v == TV1) { f.box(u, 8, v, u, 12, v, e ? BLUE : A); f.set(u, 7, v, PAVE); return; } int roof = 14 - a * a / 40; f.set(u, 7, v, e ? WH : a % 5 == 0 && b % 8 == 4 ? LMP : Math.abs(a) <= 2 ? "minecraft:light_gray_concrete" : "minecraft:polished_andesite"); if (Math.abs(a) == 9 && b % 14 == 7) f.box(u, 1, v, u, 6, v, WH); f.set(u, 6, v, PAVE); for (int y = 8; y < roof; y++) f.set(u, y, v, e ? b % 8 == 0 ? WH : BLUE : A); f.set(u, roof, v, b % 8 < 2 || e ? WH : BLUE); if (!e && Math.abs(a) >= 5 && Math.abs(a) <= 8 && b % 5 == 2 && b % 46 > 9) f.set(u, 8, v, Props.seat(f.dir(a < 0 ? Frame.RIGHT : Frame.LEFT), "warped")); });
        for (int k = 0; k < 2; k++) for (int side = -1; side <= 1; side += 2) { int v = TV1 + 34 + k * 58; gate(f, m, v, side, k * 2 + (side > 0 ? 1 : 0), s); }
        f.npc(m, 8, TV1 + 20, "resident"); f.npc(m + 3, 8, TV1 + 70, "office"); f.npc(m - 3, 8, TV1 + 100, "conductor");
    }
    /** boarding bridge and the aircraft at it, nose towards the terminal */
    private static void gate(Frame f, int m, int v, int side, int k, long s) {
        int pu = m + side * 40; plane(f, pu, v - 14, 2, k + (int) Math.floorMod(s, 9), true);            // nose at v - 14, cabin door 8 further
        int door = v - 14 + 8, a0 = 11, a1 = 36; if (!f.touches(Math.min(m + side * a0, m + side * a1) - 2, door - 3, Math.max(m + side * a0, m + side * a1) + 2, door + 3)) return;
        for (int a = a0; a <= a1; a++) { int u = m + side * a, y = a < 34 ? 7 : 6; for (int b = -2; b <= 2; b++) { boolean e = Math.abs(b) == 2; f.set(u, y, door + b, PAVE); f.set(u, y + 4, door + b, WH); if (a == a0) { if (!e) f.box(u, 8, door + b, u, 10, door + b, A); } else f.box(u, y + 1, door + b, u, y + 3, door + b, e ? (a % 5 == 0 ? WH : BLUE) : A); if (a == 34 && !e) { f.set(u, 7, door + b, A); f.set(u, 11, door + b, WH); f.set(u, 7, door + b, "minecraft:smooth_stone_slab[type=bottom]"); } } } f.box(m + side * 30, 1, door, m + side * 30, 6, door, "minecraft:gray_concrete"); f.sign(m + side * 10, 9, door - 3, side > 0 ? Frame.LEFT : Frame.RIGHT, "登机口 " + (char) ('A' + k) + (1 + Math.floorMod(s, 9)), new String[]{"东京", "上海", "伦敦", "香港"}[k % 4]);
    }
    private static final String[] LIVERY = {"red", "blue", "light_blue", "orange", "green", "purple", "cyan", "yellow"};
    /** an airliner of 46 blocks. dir: 0 nose to the front, 1 right, 2 tail away from the front (nose at v, body behind), 3 left. (u, v) is the nose; the cabin can be entered 8 blocks behind it on both sides */
    static void plane(Frame f, int u, int v, int dir, int k, boolean gear) { body(f, u, v, dir, k, 0); }
    private static void air(Frame f, int u, int v, int y, int k) { body(f, u, v, 3, k, y); }
    private static void body(Frame f, int nu, int nv, int dir, int k, int lift) {
        int L = 46, S = 22; int du = dir == 1 ? -1 : dir == 3 ? 1 : 0, dv = dir == 2 ? 1 : dir == 0 ? -1 : 0; if (dir == 0) nv += L; if (!f.touches(nu + (du != 0 ? Math.min(0, du * L) : -S), nv + (dv != 0 ? Math.min(0, dv * L) : -S), nu + (du != 0 ? Math.max(0, du * L) : S), nv + (dv != 0 ? Math.max(0, dv * L) : S))) return;
        String c = "minecraft:" + LIVERY[Math.floorMod(k, 8)] + "_concrete"; int Y = 8 + lift;
        for (int a = 0; a < L; a++) for (int b = -S; b <= S; b++) { int u = nu + du * a + (du == 0 ? b : 0), v = nv + dv * a + (dv == 0 ? b : 0); if (!f.touches(u, v, u, v)) continue; int e = Math.abs(b); double r = a < 5 ? 1.3 + a * .42 : a > 33 ? 3.4 - (a - 33) * .23 : 3.4, up = a > 33 ? (a - 33) * .12 : 0;
            if (e <= 3) for (int y = -4; y <= 5; y++) { double d = Math.hypot(b, y - up); if (d > r) continue; boolean skin = d > r - 1.15 || a == 0 || a == L - 1; String s; if (!skin) s = y < -2 ? WH : y == -2 ? "minecraft:light_gray_concrete" : A; else s = a <= 3 && y >= 0 && y <= 1 ? "minecraft:black_stained_glass" : y == 0 && a > 6 && a < 34 && e >= 3 && a % 2 == 0 ? "minecraft:light_blue_stained_glass" : y < -1 ? "minecraft:light_gray_concrete" : a > 36 ? c : y == -1 ? c : WH; if (e >= 3 && a >= 7 && a <= 9 && y >= -1 && y <= 1 && lift == 0) s = A; f.set(u, Y + y, v, s); }
            if (e < 3 && a > 11 && a < 33 && a % 2 == 1 && (e == 1 || e == 2)) f.set(u, Y - 1, v, Props.seat(f.dir(dir == 2 ? Frame.BACK : dir == 0 ? Frame.FRONT : dir == 1 ? Frame.LEFT : Frame.RIGHT), "warped")); if (b == 0 && a % 6 == 5 && a > 8 && a < 33) f.set(u, Y - 2, v, LMP);
            if (e >= 3) { double sweep = 14 + (e - 3) * .52, back = 24 + (e - 3) * .22; if (a >= sweep && a <= back) f.set(u, Y - 2 + (e > 13 ? 1 : 0), v, e > 20 ? c : WH); if ((e == 9 || e == 10) && a >= 15 && a <= 20) f.box(u, Y - 4, v, u, Y - 3, v, a == 15 ? "minecraft:gray_concrete" : c); }
            if (e >= 1 && e <= 9 && a >= 38 + e * .5 && a <= 43 + e * .2) f.set(u, Y + 1, v, WH); if (b == 0 && a >= 36) { int h = Math.min(11, (a - 35) * 2); for (int y = 3; y <= h; y++) if (a >= 36 + (y - 3) * .7) f.set(u, Y + y, v, c); }
            if (lift == 0 && (b == 0 && a == 6 || e == 3 && a >= 21 && a <= 22)) f.box(u, 1, v, u, Y - 4, v, "minecraft:black_concrete"); }
    }
    private static void taxi(Frame f, int u, int v) { f.box(u, 1, v, u + 4, 1, v + 1, YEL); f.box(u + 1, 2, v, u + 3, 2, v + 1, "minecraft:black_stained_glass"); f.box(u + 1, 3, v, u + 3, 3, v + 1, "minecraft:yellow_carpet"); }
}
