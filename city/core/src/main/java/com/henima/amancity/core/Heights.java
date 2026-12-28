package com.henima.amancity.core;

/** Above the roofs: the sky platforms and the bridges between them, the railways, the pyramid city, the ring in the sky. */
final class Heights {
    private Heights() {}
    static final int T = Mega.T, P = Mega.P; static final String LAMP = "minecraft:sea_lantern", W = "minecraft:white_concrete", LG = "minecraft:light_gray_concrete", GR = "minecraft:gray_concrete", AIR = Parts.AIR, GL = "minecraft:light_blue_stained_glass";
    private static final String[] SKYTOWN = {"sky:70:210*7", "mall*2", "city_school", "hospital", "police", "food_bank*2", "market", "park*4", "fabric:jp:4:7*3", "fabric:nordic:4:6*2", "cinema", "library", "hotel*2", "canteen", "fire_station", "sports_hall", "arcade", "farm_tower", "bank", "tv_tower"},
            CLOUDS = {"villa*6", "park*6", "cn_garden*3", "rows:modern*3", "greenhouse*2", "hotel", "theatre", "museum", "shrine", "sky:60:130*2", "canteen", "timber_pavilion", "clinic", "library"},
            SPACE = {"rocket*5", "shuttle*4", "control_tower", "laboratory*3", "data_center", "capsule_hotel", "canteen", "hangar*3", "solar*2", "post_office", "clinic"},
            LOFT = {"sky:60:150*4", "park*3", "mall", "canteen", "market", "fabric:jp:4:6*2", "city_school", "clinic", "sports_hall"};

    static void decks(Mega m, Out o, int ti, int tj) {
        int cx = Mega.mid(ti), cz = Mega.mid(tj);
        for (int[] d : Mega.decks(ti, tj)) {
            int y = d[0], half = d[1]; if (!o.touches(cx - half, cz - half, cx + half, cz + half)) continue; long s = m.h(200, ti, tj, y); int style = y == Mega.PORT ? 2 : y == Mega.CLOUD ? 1 : 0;
            for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
                int dx = x - cx, dz = z - cz; double e = Mega.oct(dx, dz, half); if (e < 0) continue; double r = Math.hypot(dx, dz), an = Math.atan2(dz, dx); boolean rib = Math.abs(Math.sin(an * 6)) * r < 1.6 || Math.abs(r % 28 - 14) < 1;
                int th = 5 + (int) Math.min(34, 34 * Math.pow(Math.max(0, 1 - r / (half * .9)), 1.4)) + (rib ? 3 : 0); if (e < 2) th = 9;
                for (int k = 1; k <= th; k++) o.set(x, y - k, z, k == th ? rib ? Math.floorMod((int) r, 9) == 0 ? LAMP : LG : Math.floorMod(x, 14) == 0 && Math.floorMod(z, 14) == 0 ? "minecraft:pearlescent_froglight[axis=y]" : W : e < 2 ? k % 4 == 2 ? GL : W : k < 4 ? "minecraft:stone" : GR);
                boolean road = onRoad(x, z), rim = e < 14; String g = e < 1 ? W : rim ? (int) e % 5 == 0 ? "minecraft:smooth_quartz" : style == 1 ? "minecraft:grass_block" : "minecraft:polished_diorite" : !road ? "minecraft:grass_block" : null;
                if (g != null) o.set(x, y, z, g); else if (style == 1) o.set(x, y, z, Math.abs(Mega.fm(x + 28, P) - 28) < 2 || Math.abs(Mega.fm(z + 28, P) - 28) < 2 ? "minecraft:smooth_quartz" : "minecraft:grass_block"); else MegaStreet.surface(m, o, x, z, y, false, Mega.CORE);
                if (e < 1 && !(y == Mega.SKY && Mega.diag(x, z) < 7) && !(y == Mega.CLOUD && Mega.straight(x, z) < 7)) { o.set(x, y + 1, z, "minecraft:glass"); o.set(x, y + 2, z, Math.floorMod(x + z, 8) == 0 ? LAMP : "minecraft:glass_pane[north=true,south=true,east=true,west=true]"); }
                else if (!rim && !road && (x & 15) > 3 && (x & 15) < 12 && (z & 15) > 3 && (z & 15) < 12 && Math.floorMod(Rand.hash(s, x, z, 3), 70) == 0 && corner(ti, tj, x, z, half)) Parts.tree(o, x, y, z, new Rand(Rand.hash(s, x, z)), style == 1 ? "sakura" : "birch");
                else if (rim && e >= 5 && e < 6 && Math.floorMod(x * 3 + z * 5, 17) == 0) { o.set(x, y, z, "minecraft:grass_block"); if ((x & 15) > 3 && (x & 15) < 12 && (z & 15) > 3 && (z & 15) < 12) Parts.tree(o, x, y, z, new Rand(Rand.hash(s, x, z)), style == 1 ? "sakura" : "small"); }
            }
            int R = half / P; for (int a = -R - 1; a <= R + 1; a++) for (int b = -R - 1; b <= R + 1; b++) {
                if (a == 0 && b == 0) continue; int k = ti * 6 + a, l = tj * 6 + b, x0 = k * P + Mega.hw(k), z0 = l * P + Mega.hw(l), x1 = (k + 1) * P - Mega.hw(k + 1) - 1, z1 = (l + 1) * P - Mega.hw(l + 1) - 1;
                if (!o.touches(x0 - 6, z0 - 6, x1 + 6, z1 + 6)) continue; double q = Math.min(Math.min(Mega.oct(x0 - cx, z0 - cz, half), Mega.oct(x1 - cx, z0 - cz, half)), Math.min(Mega.oct(x0 - cx, z1 - cz, half), Mega.oct(x1 - cx, z1 - cz, half))); if (q < 3) continue;
                if (ti == 0 && tj == 0 && x1 > 168 - 62 && z1 > 168 - 62 && x0 < 168 + 62 && z0 < 168 + 62) { if (x0 > 80 && z0 > 80) continue; }
                long t = Rand.hash(s, a, b); String[] tab = style == 2 ? SPACE : style == 1 ? CLOUDS : y == Mega.SKY ? SKYTOWN : LOFT; String kind = Ground.pick(tab, t); if (style == 2 && Math.abs(a) + Math.abs(b) == 1) kind = a == 1 ? "control_tower" : a == -1 ? "canteen" : b == 1 ? "laboratory" : "capsule_hotel"; if (style == 0 && a == 1 && b == 0) kind = "food_bank";
                Lot lot = new Lot(x0, z0, x1, z1, y, Dir.S); int cap = m.cap(x0, z0, x1, z1, y);
                if (kind.equals("hangar")) { Frame f = new Frame(o, lot); Services.apron(f, "minecraft:yellow_concrete", GR); Industry.hangar(f, 3, 3, f.W - 8, f.D - 7, t); if (Math.floorMod(t >> 5, 3) == 0) Industry.saucer(f, f.W / 2 - 2, 1, f.D / 2, 9); }
                else if (kind.equals("solar")) Industry.solar(o, lot, new Rand(t)); else Ground.place(o, lot, kind, t, cap, style == 1 ? Mega.PARK : Mega.CORE);
            }
            if (style != 1) MegaStreet.along(m, o, y, style == 2 ? 3 : 1, (x, z) -> { double e = Mega.oct(x - cx, z - cz, half); return e >= 16 && onRoad(x, z); });
        }
    }
    /** is this column on a plot that the edge of the platform cuts, so that nothing is built there? */
    private static boolean corner(int ti, int tj, int x, int z, int half) { int k = Mega.fd(x, P), l = Mega.fd(z, P), cx = Mega.mid(ti), cz = Mega.mid(tj), x0 = k * P + Mega.hw(k), z0 = l * P + Mega.hw(l), x1 = (k + 1) * P - Mega.hw(k + 1) - 1, z1 = (l + 1) * P - Mega.hw(l + 1) - 1; return Math.min(Math.min(Mega.oct(x0 - cx, z0 - cz, half), Mega.oct(x1 - cx, z0 - cz, half)), Math.min(Mega.oct(x0 - cx, z1 - cz, half), Mega.oct(x1 - cx, z1 - cz, half))) < 3; }
    static boolean onRoad(int x, int z) { int k = MegaStreet.near(x), l = MegaStreet.near(z), a = x - k * P, b = z - l * P; return a >= -Mega.hw(k) && a < Mega.hw(k) || b >= -Mega.hw(l) && b < Mega.hw(l); }

    /** truss bridges between the platforms */
    static void bridges(Mega m, Out o) {
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            double d = Mega.diag(x, z); if (d <= 8.3 && !m.onDeck(x, z, Mega.SKY)) span(o, x, z, Mega.SKY, d, x - z, x + z, true);
            d = Mega.straight(x, z); if (d <= 8.3 && !m.onDeck(x, z, Mega.CLOUD)) span(o, x, z, Mega.CLOUD, d, x, z, false);
        }
    }
    private static void span(Out o, int x, int z, int y, double d, int p, int q, boolean diag) {
        int t = diag ? Math.floorMod(p, 24) == 0 || Math.floorMod(q, 24) == 0 ? 0 : 1 : Math.floorMod(x, 16) == 0 || Math.floorMod(z, 16) == 0 ? 0 : 1; o.set(x, y - 1, z, W); o.set(x, y, z, d > 6.6 ? W : d < 1.4 ? "minecraft:glass" : d < 2.4 ? LAMP : "minecraft:polished_diorite"); if (d < 1.4) o.set(x, y - 1, z, "minecraft:glass");
        if (d > 7.2) { o.set(x, y + 1, z, "minecraft:glass"); o.set(x, y + 5, z, W); if (t == 0) o.box(x, y + 1, z, x, y + 5, z, W); o.set(x, y - 6, z, LG); if (t == 0) o.box(x, y - 6, z, x, y - 2, z, LG); }
        if (t == 0) { o.set(x, y + 6 + (int) Math.round(3 - d * d / 24), z, W); if (d < 1) o.set(x, y + 8, z, LAMP); } else if (d < 7.3) o.set(x, y + 6 + (int) Math.round(3 - d * d / 24), z, "minecraft:light_blue_stained_glass");
    }

    // ------------------------------------------------------------------ railways on the 336 grid
    static void lines(Mega m, Out o) {
        for (int v = 0; v < 2; v++) { int a0 = v == 1 ? o.minX : o.minZ, a1 = v == 1 ? o.maxX : o.maxZ; for (int n = Mega.fd(a0 - 10, T); n <= Mega.fd(a1 + 10, T); n++) { int L = n * T; if (L + 9 < a0 || L - 9 > a1) continue; rail(m, o, v == 1, L, v == 1 ? Mega.G + 22 : Mega.G + 14, false); rail(m, o, v == 1, L, v == 1 ? Mega.G - 40 : Mega.G - 24, true); } }
    }
    /** v: the line runs along z at x = L. Two usable tracks outside, a maglev guideway with trains in the middle. Stations beside every trunk */
    private static void rail(Mega m, Out o, boolean v, int L, int y, boolean tube) {
        String ax = v ? "north_south" : "east_west", tile = "minecraft:smooth_quartz", col = "minecraft:" + (v ? "red" : "blue") + "_concrete";
        for (int a = Math.max(v ? o.minX : o.minZ, L - 9); a <= Math.min(v ? o.maxX : o.maxZ, L + 9); a++) for (int b = v ? o.minZ : o.minX; b <= (v ? o.maxZ : o.maxX); b++) {
            int x = v ? a : b, z = v ? b : a, p = a - L, e = Math.abs(p), al = Mega.fm(b, T); boolean st = al >= 6 && al <= 52, plat = st && p >= 5; if (e > 6 && !(st && p >= 5 && p <= 8)) { if (!tube) continue; if (e > 7 || st && p > 0) continue; }
            int hw = 6;
            if (tube) { if (p == 9) continue; boolean shell = p == -7 || p == 7 && !st || !st && e == 7; if (shell) { o.box(x, y, z, x, y + 7, z, LG); continue; } if (st && (al == 6 || al == 52) && p >= 7) { o.box(x, y, z, x, y + 7, z, tile); continue; } o.box(x, y + 1, z, x, y + 6, z, AIR); o.set(x, y + 7, z, b % 6 == 0 && (e == 3 || p == 6) ? LAMP : LG); }
            else { if (e == 6 && !plat) { o.box(x, y - 1, z, x, y + 1, z, W); continue; } o.set(x, y - 1, z, W); if (e < 2 && Math.floorMod(b, 28) < 2 && Mega.fm(b, P) >= 12 && Mega.fm(b, P) <= P - 10) o.box(x, v ? Mega.BED : Mega.BED, z, x, y - 2, z, LG); if (e <= 5 && Math.floorMod(b, 28) < 2) o.set(x, y - 2, z, LG); }
            o.set(x, y, z, tube ? GR : LG);
            if (p == 0) { o.set(x, y + 1, z, "minecraft:black_concrete"); } else if (e == 1) o.set(x, y + 1, z, "minecraft:smooth_stone");
            if (e == 4) { boolean stop = st && p > 0 && al == 29, near = st && Math.abs(al - 29) <= 5; if (stop) o.set(x, y + 1, z, "minecraft:powered_rail[powered=false,shape=" + ax + "]"); else if (!near && Mega.fm(b, 7) == 0) { o.set(x, y, z, "minecraft:redstone_block"); o.set(x, y + 1, z, "minecraft:powered_rail[powered=true,shape=" + ax + "]"); } else o.set(x, y + 1, z, "minecraft:rail[shape=" + ax + "]"); }
            if (plat) { if (p == 5) { o.set(x, y + 1, z, "minecraft:yellow_concrete"); if (al == 29) o.set(x, y + 2, z, "minecraft:stone_button[face=floor,facing=" + (v ? "north" : "east") + "]"); } else { o.set(x, y, z, "minecraft:polished_diorite"); o.set(x, y - 1, z, W); }
                if (!tube) { o.set(x, y + 6, z, "minecraft:glass"); if (al % 11 == 6 && p == 8) { o.box(x, y + 1, z, x, y + 5, z, W); o.set(x, y + 5, z, LAMP); } if ((al == 6 || al == 52)) o.box(x, y + 1, z, x, y + 2, z, "minecraft:glass"); if (p == 8 && al % 11 != 6 && !(v && al >= 28 && al <= 29) && !(!v && al >= 18 && al <= 20) && (al < 9 || al > 49)) o.box(x, y + 1, z, x, y + 2, z, "minecraft:glass"); }
                if (p == 7 && al % 9 == 4) o.set(x, y + 1, z, "minecraft:spruce_slab[type=bottom]"); if (tube && p == 8 && al > 6 && al < 52 && !(v && al >= 26 && al <= 31) && !(!v && al >= 16 && al <= 22)) { o.set(x, y + 4, z, col); } }
        }
        // standing trains on the guideway, conductors on the platforms
        int b0 = v ? o.minZ : o.minX, b1 = v ? o.maxZ : o.maxX; for (int n = Mega.fd(b0 - 60, 112); n <= Mega.fd(b1, 112); n++) { long s = m.h(300, v ? 1 : 0, L, n, tube ? 1 : 0); if (Math.floorMod(s, 100L) >= 42) continue; int st = n * 112 + 20 + (int) Math.floorMod(s >> 8, 30L), len = 52; String c = new String[]{"light_blue", "red", "lime", "orange", "blue"}[(int) Math.floorMod(s >> 16, 5L)];
            for (int k = 0; k < len; k++) { int b = st + k; if (b < b0 || b > b1) continue; int nose = Math.max(0, 3 - Math.min(k, len - 1 - k)); for (int p = -2; p <= 2; p++) { int x = v ? L + p : b, z = v ? b : L + p; if (k % 13 == 12 && nose == 0) { if (Math.abs(p) < 2) o.box(x, y + 2, z, x, y + 3, z, "minecraft:black_concrete"); continue; } boolean e = Math.abs(p) == 2; o.set(x, y + 1, z, W); o.set(x, y + 2, z, e ? "minecraft:" + c + "_concrete" : W); if (nose < 3) o.set(x, y + 3, z, e || nose > 0 ? "minecraft:black_stained_glass" : AIR); if (nose < 2) o.set(x, y + 4, z, e ? W : nose > 0 ? W : k % 5 == 0 ? LAMP : W); } } }
        for (int t = Mega.fd(b0, T); t <= Mega.fd(b1, T); t++) { int b = t * T; o.npc(v ? L + 7 : b + 34, y + 1, v ? b + 34 : L + 7, "conductor"); o.npc(v ? L + 7 : b + 40, y + 1, v ? b + 40 : L + 7, "resident"); }
    }

    // ------------------------------------------------------------------ pyramid city over the bay
    private static final int BASE = 560, APEX = 1290;
    static void pyramid(Mega m, Out o) {
        int cx = Mega.mid(Mega.PX), cz = Mega.mid(Mega.PZ); if (!o.touches(cx - 600, cz - 600, cx + 600, cz + 600)) return; int n = 6, y0 = Mega.BED; double[] h = new double[n + 1], w = new double[n + 1]; for (int i = 0; i <= n; i++) { h[i] = i == 0 ? y0 : 64 + i * 204.4; w[i] = BASE * (APEX - h[i]) / (double) (APEX - y0); }
        int[][] C = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}; int seg = 0;
        for (int i = 0; i < n; i++) for (int c = 0; c < 4; c++) {
            int[] a = C[c], b = C[(c + 1) & 3]; double mx = (a[0] + b[0]) / 2.0, mz = (a[1] + b[1]) / 2.0;
            strut(o, cx + a[0] * w[i], h[i], cz + a[1] * w[i], cx + a[0] * w[i + 1], h[i + 1], cz + a[1] * w[i + 1], 8, W);                                     // edge
            strut(o, cx + a[0] * w[i + 1], h[i + 1], cz + a[1] * w[i + 1], cx + b[0] * w[i + 1], h[i + 1], cz + b[1] * w[i + 1], 5, LG);                          // ring beam
            strut(o, cx + a[0] * w[i], h[i], cz + a[1] * w[i], cx + mx * w[i + 1], h[i + 1], cz + mz * w[i + 1], 4, LG); strut(o, cx + b[0] * w[i], h[i], cz + b[1] * w[i], cx + mx * w[i + 1], h[i + 1], cz + mz * w[i + 1], 4, LG);
            node(o, cx + a[0] * w[i + 1], h[i + 1], cz + a[1] * w[i + 1], 15); node(o, cx + mx * w[i + 1], h[i + 1], cz + mz * w[i + 1], 11);
        }
        for (int[] d : Mega.decks(Mega.PX, Mega.PZ)) if (d[0] < Mega.CLOUD) for (int[] c : C) { double k = BASE * (APEX - d[0]) / (double) (APEX - y0); strut(o, cx + c[0] * d[1] * .74, d[0] - 5, cz + c[1] * d[1] * .74, cx + c[0] * k, d[0] - 5, cz + c[1] * k, 3, W); }
    }
    /** a round beam; stepped along its whole length from the start, so every chunk sees the same beam */
    private static void strut(Out o, double x0, double y0, double z0, double x1, double y1, double z1, double r, String s) {
        int R = (int) Math.ceil(r) + 1; if (!o.touches((int) Math.min(x0, x1) - R, (int) Math.min(z0, z1) - R, (int) Math.max(x0, x1) + R, (int) Math.max(z0, z1) + R)) return;
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, L2 = dx * dx + dy * dy + dz * dz, L = Math.sqrt(L2);
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            // the closest approach in plan tells which heights can matter
            double h2 = dx * dx + dz * dz, a = h2 < 1 ? 0 : ((x - x0) * dx + (z - z0) * dz) / h2, pd = Math.hypot(x - x0 - dx * a, z - z0 - dz * a); if (pd > r) continue; double yc = y0 + dy * a, sp = r * L / Math.max(1, Math.sqrt(h2)) + 1; if (sp > 400) sp = 400;
            for (int y = (int) Math.max(Math.min(y0, y1) - r, yc - sp); y <= Math.min(Math.max(y0, y1) + r, yc + sp); y++) { double t = Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy + (z - z0) * dz) / L2)), d = Math.sqrt(Math.pow(x - x0 - dx * t, 2) + Math.pow(y - y0 - dy * t, 2) + Math.pow(z - z0 - dz * t, 2)); if (d > r) continue; int q = (int) (t * L); if (d > r - 1.7) o.set(x, y, z, q % 24 < 1 ? LAMP : q % 12 < 2 ? GR : s); else if (r < 6) o.set(x, y, z, GR); }
        }
    }
    private static void node(Out o, double cx, double cy, double cz, int r) { if (!o.touches((int) cx - r, (int) cz - r, (int) cx + r, (int) cz + r)) return; for (int x = Math.max(o.minX, (int) cx - r); x <= Math.min(o.maxX, (int) cx + r); x++) for (int z = Math.max(o.minZ, (int) cz - r); z <= Math.min(o.maxZ, (int) cz + r); z++) for (int y = (int) cy - r; y <= cy + r; y++) { double d = Math.sqrt(Math.pow(x - cx, 2) + Math.pow(y - cy, 2) + Math.pow(z - cz, 2)); if (d <= r && d > r - 1.6) o.set(x, y, z, Math.floorMod(y, 5) == 0 ? LAMP : Math.floorMod(y, 5) < 3 ? GL : W); } }

    // ------------------------------------------------------------------ the ring in the sky
    /** a park 40 wide and almost 4 km long under a glass roof, hung from the great axis by four covered bridges */
    static void ring(Mega m, Out o) {
        int c = 168, R = Mega.RING_R, y0 = Mega.RING_Y; if (!o.touches(c - R - 24, c - R - 24, c + R + 24, c + R + 24)) return;
        for (int x = o.minX; x <= o.maxX; x++) for (int z = o.minZ; z <= o.maxZ; z++) {
            double q = Math.hypot(x - c, z - c), d = q - R, an = Math.atan2(z - c, x - c); int arc = (int) Math.floor((an + Math.PI) * R);
            if (Math.abs(d) <= 20) { double e = Math.sqrt(1 - d * d / 420.0), i = Math.abs(d) < 19 ? Math.sqrt(1 - d * d / 370.0) : 0; int up = (int) Math.round(17 * e), dn = (int) Math.round(11 * e), iu = i > 0 ? (int) Math.round(15.4 * i) : 0; boolean rib = Math.floorMod(arc, 18) < 2;
                for (int k = 1; k <= dn; k++) o.set(x, y0 - k, z, k >= dn - 1 ? Math.floorMod(arc, 36) < 2 ? LAMP : W : GR); for (int k = 1; k <= up; k++) o.set(x, y0 + k, z, k > iu || Math.abs(d) >= 19 ? rib ? W : k == up || Math.abs(d) >= 18 ? "minecraft:light_blue_stained_glass" : GL : AIR);
                double wob = d + 5 * Math.sin(arc / 37.0); long h = Rand.hash(m.seed, x, z, 77); String g = Math.abs(wob) < 2 ? "minecraft:smooth_quartz" : d > 9 && d < 14 && Math.floorMod(arc, 220) < 120 ? "minecraft:water" : "minecraft:grass_block"; o.set(x, y0, z, g);
                if (g.endsWith("grass_block") && Math.abs(d) < 16) { if (Math.floorMod(h, 11) == 0) o.set(x, y0 + 1, z, new String[]{"minecraft:grass", "minecraft:poppy", "minecraft:allium", "minecraft:azalea", "minecraft:oxeye_daisy"}[(int) Math.floorMod(h >> 9, 5)]); if (Math.abs(d) < 11 && Math.abs(wob) > 5 && Math.floorMod(h >> 20, 90) == 0 && (x & 15) > 3 && (x & 15) < 12 && (z & 15) > 3 && (z & 15) < 12) Parts.tree(o, x, y0, z, new Rand(h), new String[]{"sakura", "small", "birch"}[(int) Math.floorMod(h >> 30, 3)]); }
                if (Math.abs(Math.abs(wob) - 2.6) < .5 && Math.floorMod(arc, 14) == 0) o.set(x, y0 + 1, z, LAMP); if (Math.abs(wob) < .6 && Math.floorMod(h >> 33, 40) == 0) o.npc(x, y0 + 1, z, "resident"); }
            int a = Math.min(Math.abs(x - c), Math.abs(z - c)), l = Math.max(Math.abs(x - c), Math.abs(z - c));
            if (a <= 4 && l > 9 && q < R - 8) { boolean in = l < 36; o.set(x, y0, z, a == 4 ? W : a == 0 ? LAMP : "minecraft:polished_diorite"); if (a < 4) o.box(x, y0 + 1, z, x, y0 + 4, z, AIR); else if (!in) o.box(x, y0 + 1, z, x, y0 + 4, z, l % 12 == 0 ? W : "minecraft:glass"); if (!in) { o.set(x, y0 + 5, z, l % 12 == 0 ? W : GL); o.set(x, y0 - 1, z, W); if (a == 4 && l % 12 < 6) o.set(x, y0 - 2 - l % 12, z, LG); } }
        }
    }
}
