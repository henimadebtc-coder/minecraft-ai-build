package com.henima.amancity.core;

/** The trunk towers: the vertical streets of the megacity. Four express lifts stop at every level of the city; between two
 *  levels a trunk is an ordinary high-rise with flats, offices, two local lifts and stairs. Lot 43 x 43, front = south. */
final class Trunk {
    private Trunk() {}
    static final int[] EXPRESS = {14, 18, 22, 26}; static final int CORE_A = 3, CORE_B = 33, CV = 23, RUN = 8, FH = 4;
    static final String LG = "minecraft:light_gray_concrete", AIR = Parts.AIR, LAMP = "minecraft:sea_lantern";
    /** distance inside the chamfered square, 0 = outer wall */
    static int in(int u, int v) { int a = Math.min(u - 1, 41 - u), b = Math.min(v - 1, 41 - v); return Math.min(Math.min(a, b), a + b - 7); }
    private static boolean wall(int u, int v) { return in(u, v) >= 0 && (in(u + 1, v) < 0 || in(u - 1, v) < 0 || in(u, v + 1) < 0 || in(u, v - 1) < 0); }

    static void draw(Mega m, Out o, int ti, int tj) {
        int x0 = ti * Mega.T + 8, z0 = tj * Mega.T + 8; if (!o.touches(x0 - 2, z0 - 2, x0 + 44, z0 + 44)) return;
        int[] st = Mega.stops(ti, tj); long s = m.h(100, ti, tj); int n = st.length;
        for (int i = 0; i < n; i++) {
            int top = i < 4 ? Mega.CEIL[i] - 1 : i + 1 < n ? st[i + 1] - 34 : st[i] + (i == 4 ? 90 + (int) Math.floorMod(s, 90L) : i == 5 ? 110 : 80); boolean roof = i == n - 1;
            if (roof) { int c = m.cap(x0, z0, x0 + 42, z0 + 42, st[i]); top = Math.min(top, st[i] + Math.max(40, c)); }
            segment(m, new Frame(o, new Lot(x0, z0, x0 + 42, z0 + 42, st[i], Dir.S)), st[i], top - st[i], Rand.hash(s, i), i, roof, i == 4 ? 5 : 0, ti, tj);
        }
        // express lifts, one frame from the lowest floor up
        Frame f = new Frame(o, new Lot(x0, z0, x0 + 42, z0 + 42, st[0], Dir.S)); int H = st[n - 1] - st[0]; int[] ys = new int[n]; for (int i = 0; i < n; i++) ys[i] = st[i] - st[0];
        for (int u = 13; u <= 28; u++) f.box(u, 1, CV, u, H + 4, CV, LG); f.box(13, 1, CV + 3, 28, H + 4, CV + 3, LG); f.box(13, H + 5, CV, 28, H + 5, CV + 3, LG); for (int u = 13; u <= 28; u++) { boolean sh = false; for (int e : EXPRESS) sh |= u == e || u == e + 1; if (!sh) f.box(u, 1, CV + 1, u, H + 4, CV + 2, LG); }
        for (int e : EXPRESS) Interior.lift(f, e, CV + 1, ys, LG);
        for (int i = 0; i < n; i++) { f.box(13, ys[i] + 4, CV - 1, 28, ys[i] + 4, CV - 1, "minecraft:blue_concrete"); f.sign(17, ys[i] + 3, CV - 1, Frame.FRONT, "高速电梯", "直达各层", Mega.stratum(st[i]), "Y " + st[i]); f.sign(25, ys[i] + 3, CV - 1, Frame.FRONT, "高速电梯", "进轿厢选层", "天港 云上 天街", "下城 工业 农水"); f.sign(6 + 1, ys[i] + 3, CV - 1, Frame.FRONT, "本段电梯", "住宅 办公"); f.sign(35, ys[i] + 3, CV - 1, Frame.FRONT, "本段电梯", "住宅 办公"); f.npc(30, ys[i] + 1, 20, "conductor"); f.npc(8, ys[i] + 1, 14, i == 4 ? "volunteer" : "office"); }
    }
    static final String[][] SKIN = {{"polished_deepslate", "orange_stained_glass", "polished_blackstone"}, {"waxed_oxidized_cut_copper", "lime_stained_glass", "smooth_quartz"}, {"gray_concrete", "yellow_stained_glass", "orange_concrete"}, {"black_concrete", "magenta_stained_glass", "purple_concrete"}, {"white_concrete", "light_blue_stained_glass", "light_gray_concrete"}, {"smooth_quartz", "cyan_stained_glass", "white_concrete"}, {"smooth_quartz", "light_blue_stained_glass", "waxed_cut_copper"}, {"white_concrete", "blue_stained_glass", "blue_concrete"}, {"white_concrete", "blue_stained_glass", "blue_concrete"}};
    static final String[][] USE = {{"bunks", "servers", "office", "lab"}, {"home", "garden", "home", "lab"}, {"servers", "office", "ops", "home"}, {"home", "capsule", "home", "arcade"}, {"home", "office", "hotel", "office"}, {"office", "hotel", "home", "restaurant"}, {"home", "hotel", "garden", "hotel"}, {"lab", "office", "hotel", "ops"}, {"lab", "office", "hotel", "ops"}};
    /** floors of a tower part: basements every 8, then lobby 6 high, then storeys of 4 */
    static int[] floors(int height, int base) { int n = Math.max(1, (height - 6 - 4) / FH + 1); int[] y = new int[base + 1 + n]; for (int i = 0; i < base; i++) y[i] = (i - base) * 8; for (int i = 0; i < n; i++) y[base + 1 + i] = 6 + i * FH; return y; }

    /** one high-rise part standing on level y0 (local y = 0) */
    static void segment(Mega m, Frame f, int y0, int height, long s, int kind, boolean roof, int base, int ti, int tj) {
        int[] ys = floors(height, base); int nf = ys.length, top = ys[nf - 1] + (roof ? 0 : 4), full = roof ? top : height; String[] K = SKIN[Math.min(kind, SKIN.length - 1)]; String fr = "minecraft:" + K[0], gl = "minecraft:" + K[1], ac = "minecraft:" + K[2]; boolean street = base > 0;
        boolean[] slab = new boolean[full + 2 - ys[0]]; for (int y : ys) if (y - ys[0] < slab.length) slab[y - ys[0]] = true;
        for (int u = 1; u <= 41; u++) for (int v = 1; v <= 41; v++) {
            if (!f.touches(u, v, u, v)) continue; int d = in(u, v); if (d < 0) { if (d > -9) f.set(u, 0, v, "minecraft:polished_andesite"); continue; } boolean w = wall(u, v); int al = u <= 1 || u >= 41 ? v : u; boolean rib = al % 6 == 3 || d == 0 && Math.min(u - 1, 41 - u) > 0 && Math.min(v - 1, 41 - v) > 0;
            boolean strip = (u == 21 || v == 21) && w, gate = w && (Math.abs(u - 21) <= 2 || Math.abs(v - 21) <= 2);
            for (int y = ys[0]; y <= full; y++) {
                boolean sl = slab[y - ys[0]]; String b;
                if (y == 0 || sl) b = w && y != 0 ? ac : d % 5 == 2 && (u + v) % 5 == 0 ? LAMP : y == 0 ? "minecraft:polished_diorite" : y < 0 ? "minecraft:smooth_quartz" : "minecraft:light_gray_concrete";
                else if (y > top) b = w || d % 4 == 1 && (u + v) % 4 == 0 ? fr : AIR;
                else if (!w) b = AIR;
                else if (y < 0) b = "minecraft:smooth_quartz";
                else if (y <= 4 && gate) b = AIR;
                else b = y <= 5 ? rib ? fr : "minecraft:glass" : strip ? y % 3 == 0 ? LAMP : ac : rib ? fr : y % 40 < 2 ? ac : gl;
                f.set(u, y, v, b);
            }
            if (roof && w) f.set(u, full + 1, v, "minecraft:smooth_quartz_slab[type=bottom]"); else if (roof && d == 5 && (u + v) % 3 == 0) f.set(u, full, v, LAMP);
        }
        int[][] box = {{CORE_A, CV, CORE_B + 6, CV + RUN + 3}}; Interior.Room inside = (u, v) -> in(u, v) >= 1, room = (u, v) -> in(u, v) >= 1;
        for (int i = 0; i + (roof ? 1 : 0) < nf; i++) { int y = ys[i], head = i + 1 < nf ? ys[i + 1] - y - 1 : 3; boolean open = y <= 0 || street && (y == 14 || y == 22) || kind == 3 && (y == 330 || y == 298); String us = USE[Math.min(kind, USE.length - 1)][(int) Math.floorMod(Rand.hash(s, 3, i / 8), 4L)];
            if (y < 0) us = new String[]{"lobby", "shop", "restaurant", "shop", "arcade"}[(int) Math.floorMod(Rand.hash(s, 5, i), 5L)]; else if (open) us = "lobby"; head = Math.min(head, open ? 6 : 4);
            long q = Rand.hash(s, 9, i); final boolean gnd = y == 0;
            if (us.equals("home") || us.equals("hotel")) Rooms.storey(f, 2, 2, 40, 40, box, y, 3, us.equals("hotel") ? 8 : 11, q, inside, room);
            else { Interior.Room c = (u, v) -> in(u, v) >= 2 && !(v >= CV - 3 && v <= CV + RUN + 4) && !(gnd && Math.abs(u - 21) <= 3) && !(open && (u >= 10 && u <= 12 || u >= 29 && u <= 32)); Services.room(f, 3, 3, 39, CV - 4, y, head, us, q, c); Services.room(f, 3, CV + RUN + 5, 39, 39, y, head, us.equals("capsule") || us.equals("servers") || us.equals("bunks") ? "office" : us, q + 1, c); }
        }
        Interior.core(f, CORE_A, CV, ys, RUN, LG, roof, 1); Interior.core(f, CORE_B, CV, ys, RUN, LG, roof, 1);
        if (street) for (int y : new int[]{-40, 14, 22}) { boolean ns = y != 14; if (ns) f.box(1, y + 1, 21, 1, y + 3, 22, AIR); }      // doors to the stations on the line west of the tower
        if (kind == 3) for (int y : new int[]{330, 298}) { f.box(41, y + 1, 21, 41, y + 3, 22, AIR); f.sign(29, y + 3, CV - 1, Frame.FRONT, "倒挂塔", "往东过桥"); }      // bridge to the hanging towers
        if (street) { for (int y : new int[]{-24, 14}) f.box(10, y + 1, 41, 12, y + 3, 41, AIR); f.sign(4, -21, 23 - 1, Frame.FRONT, "B3 地铁", "东西线 北门"); f.sign(4, -37, 22, Frame.FRONT, "B5 地铁", "南北线 西门"); }
        // a tower that ends here wears a helipad and a mast
        if (roof) { for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++) { double d = Math.hypot(a, b); if (d < 6.4) f.set(21 + a, full, 12 + b, d > 5.2 ? "minecraft:yellow_concrete" : Math.abs(a) == 2 && Math.abs(b) < 4 || b == 0 && Math.abs(a) < 2 ? "minecraft:white_concrete" : "minecraft:gray_concrete"); } f.box(21, full + 6, CV + 2, 21, full + 26, CV + 2, "minecraft:iron_block"); f.set(21, full + 27, CV + 2, "minecraft:redstone_block"); }
    }
    /** a tower hanging from the roof of the undercity, joined to its neighbours by two bridges */
    static void hanging(Mega m, Out o, int x0, int z0, long s, int prevX, int nextX) {
        Frame f = new Frame(o, new Lot(x0, z0, x0 + 42, z0 + 42, Mega.UNDER, Dir.S)); int hi = 6 + 4 * 81, n = 18 + (int) Math.floorMod(s, 5L) * 7, lo = hi - 4 * n; int[] ys = new int[n + 1]; for (int i = 0; i <= n; i++) ys[i] = lo + i * 4; int[] br = {hi, hi - 32};
        String[] K = new String[][]{{"black_concrete", "magenta_stained_glass"}, {"gray_concrete", "cyan_stained_glass"}, {"red_terracotta", "yellow_stained_glass"}, {"polished_blackstone", "lime_stained_glass"}}[(int) Math.floorMod(s >> 4, 4L)]; String fr = "minecraft:" + K[0], gl = "minecraft:" + K[1];
        for (int u = 1; u <= 41; u++) for (int v = 1; v <= 41; v++) { if (!f.touches(u, v, u, v)) continue; int d = in(u, v); if (d < 0) continue; boolean w = wall(u, v); int al = u <= 1 || u >= 41 ? v : u;
            for (int y = lo; y <= 340; y++) { boolean sl = y <= hi && (y - lo) % 4 == 0; f.set(u, y, v, sl ? w ? fr : d % 5 == 2 && (u + v) % 5 == 0 ? LAMP : "minecraft:polished_deepslate" : y > hi + 3 ? fr : !w ? AIR : al % 6 == 3 ? fr : gl); }
            int dp = Math.min(16, d + 1); for (int k = 1; k <= dp; k++) f.set(u, lo - k, v, k == dp && d % 4 == 3 ? LAMP : fr); }
        int[][] box = {{CORE_A, CV, CORE_A + 6, CV + RUN + 3}}; for (int i = 0; i < n + 1; i++) { boolean b = ys[i] == br[0] || ys[i] == br[1]; if (b) { Interior.Room c = (u, v) -> in(u, v) >= 2 && !(v >= CV - 3 && (u <= 11 || v <= CV)); Services.room(f, 3, 3, 39, 39, ys[i], 3, i % 3 == 0 ? "restaurant" : i % 3 == 1 ? "shop" : "arcade", Rand.hash(s, i), c); } else Rooms.storey(f, 2, 2, 40, 40, box, ys[i], 3, 10, Rand.hash(s, i), (u, v) -> in(u, v) >= 1, (u, v) -> in(u, v) >= 1); }
        Interior.core(f, CORE_A, CV, ys, RUN, fr, false, 1);
        for (int y : br) for (int e = 0; e < 2; e++) { int a = e == 0 ? prevX - x0 : 41, b = e == 0 ? 1 : nextX - x0; f.box(e == 0 ? 1 : 41, y + 1, 21, e == 0 ? 1 : 41, y + 3, 22, AIR); if (e == 0) { f.box(a, y, 20, b, y, 23, "minecraft:polished_blackstone"); f.box(a + 1, y + 1, 20, b - 1, y + 3, 20, gl); f.box(a + 1, y + 1, 23, b - 1, y + 3, 23, gl); f.box(a + 1, y + 4, 20, b - 1, y + 4, 23, fr); f.box(a, y + 1, 21, b, y + 3, 22, AIR); for (int q = a + 3; q < b; q += 5) f.set(q, y + 4, 21, LAMP); } }
    }
}
