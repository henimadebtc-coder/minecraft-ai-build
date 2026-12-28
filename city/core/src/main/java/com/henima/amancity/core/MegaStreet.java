package com.henima.amancity.core;

import java.util.Map;

/** Streets of the megacity on any level: paving, crossings, traffic, trees, lamps, stops, and bridges over the harbour. */
final class MegaStreet {
    private MegaStreet() {}
    static final int P = Mega.P; static final String ASPH = "minecraft:gray_concrete", PAVE = "minecraft:light_gray_concrete", W = "minecraft:white_concrete", Y = "minecraft:yellow_concrete";
    private static int hw(int k) { return Mega.hw(k); }
    /** one column of street surface at height y */
    static void surface(Mega m, Out o, int x, int z, int y, boolean wet, int ward) {
        int k = near(x), l = near(z), a = x - k * P, b = z - l * P; boolean onK = a >= -hw(k) && a < hw(k), onL = b >= -hw(l) && b < hw(l);
        if (wet) { boolean bk = onK && Mega.fm(k, 6) == 0, bl = onL && Mega.fm(l, 6) == 0; if (!bk && !bl) return; bridge(o, x, z, y, bk && !(bl && !bk) ? a : b, bk ? z : x, bk && bl, bk); return; }
        String s;
        if (onK && onL) s = Math.max(Math.abs(a + .5) - hw(k), Math.abs(b + .5) - hw(l)) > -2 && Math.abs(a + .5) > hw(k) - 2 && Math.abs(b + .5) > hw(l) - 2 ? PAVE : ASPH;
        else { int p = onK ? a + hw(k) : b + hw(l), w = 2 * (onK ? hw(k) : hw(l)), al = onK ? z : x, e = Math.min(p, w - 1 - p), cr = Math.min(Mega.fm(al, P) - hw(Mega.fd(al, P)), P - hw(Mega.fd(al, P) + 1) - 1 - Mega.fm(al, P));       // cr: distance from the crossing
            if (e < 2) s = e == 1 ? "minecraft:smooth_stone" : PAVE; else if (cr <= 2 && cr >= 0) s = p % 2 == 0 ? W : ASPH; else if (w == 16 && (p == 7 || p == 8)) s = Y; else if (w == 10 && p == 4 && Mega.fm(al, 6) < 3 || w == 16 && (p == 4 || p == 11) && Mega.fm(al, 6) < 3) s = W; else s = ASPH; }
        if (ward == Mega.IMPERIAL && s.equals(PAVE)) s = "minecraft:stone_bricks"; if (ward == Mega.OLD && s.equals(ASPH)) s = "minecraft:cobblestone"; o.set(x, y, z, s);
    }
    static int fdNear(int x, int n) { return Mega.fd(x + n / 2, n); }
    static int near(int x) { return Mega.fd(x + P / 2, P); }
    /** suspension bridge: towers every 168 blocks, cables, lamps; p = offset from the axis, t = along */
    private static void bridge(Out o, int x, int z, int y, int p, int t, boolean cross, boolean v) {
        int e = p < 0 ? -p - 1 : p; o.set(x, y, z, e == 7 ? PAVE : e == 0 ? Y : e == 3 && Mega.fm(t, 6) < 3 ? W : ASPH); o.set(x, y - 1, z, PAVE); if (cross) return; int q = Mega.fm(t, 168) - 84, h = (int) Math.round(4 + 44 * Math.pow(q / 84.0, 2));
        if (e == 7) { o.set(x, y + 1, z, "minecraft:iron_bars[" + (v ? "north=true,south=true" : "east=true,west=true") + "]"); String red = "minecraft:red_concrete"; if (Math.abs(q) >= 82) { o.box(x, Mega.BED, z, x, y + 50, z, red); } else { o.set(x, y + h, z, red); if (Mega.fm(t, 6) == 0 && h > 3) o.box(x, y + 2, z, x, y + h - 1, z, "minecraft:chain[axis=y]"); } }
        if (Math.abs(q) >= 82 && e < 7) { for (int r : new int[]{18, 34, 49}) o.set(x, y + r, z, "minecraft:red_concrete"); o.box(x, Mega.BED, z, x, y - 2, z, PAVE); }
        if (e == 6 && Mega.fm(t, 21) == 10) { o.box(x, y + 1, z, x, y + 4, z, "minecraft:andesite_wall"); o.set(x, y + 5, z, "minecraft:sea_lantern"); }
    }
    /** a town that has districts and its own random numbers */
    interface Town { int ward(int x, int z); long h(long... v); }
    interface Valid { boolean road(int x, int z); }
    static void ground(Mega m, Out o, Map<Long, Mega.Plot> memo) { along(m, o, Mega.G, 0, (x, z) -> m.owner(x, z, memo) == null && !m.wetStreet(x, z)); }
    /** traffic and street furniture in numbered slots along every line near the chunk */
    static void along(Town m, Out o, int y, int level, Valid ok) {
        for (int ax = 0; ax < 2; ax++) { boolean v = ax == 0; int a0 = v ? o.minX : o.minZ, a1 = v ? o.maxX : o.maxZ, b0 = v ? o.minZ : o.minX, b1 = v ? o.maxZ : o.maxX;
            for (int k = Mega.fd(a0 - 10, P); k <= Mega.fd(a1 + 10, P) + 1; k++) { int L = k * P, h = hw(k); if (L + h + 2 < a0 || L - h - 2 > a1) continue;
                for (int n = Mega.fd(b0 - 14, 12); n <= Mega.fd(b1, 12); n++) { int al = n * 12, in = Mega.fm(al, P); if (in < 12 || in > P - 22) continue; if (!at(ok, v, L, al) || !at(ok, v, L, al + 10) || !at(ok, v, L - h, al) || !at(ok, v, L + h - 1, al + 10)) continue; slot(m, o, v, k, L, h, al, y, level, new Rand(m.h(50 + level, ax, k, n))); } } }
    }
    private static boolean at(Valid ok, boolean v, int a, int b) { return ok.road(v ? a : b, v ? b : a); }
    private static void slot(Town m, Out o, boolean v, int k, int L, int h, int al, int y, int level, Rand r) {
        int ward = level == 0 ? m.ward(v ? L : al, v ? al : L) : level == 1 ? Mega.CBD : Mega.NEON; boolean rail = Mega.fm(k, 6) == 0 && level == 0, busy = ward == Mega.CBD || ward == Mega.NEON || ward == Mega.CORE;
        if (r.chance(busy ? .62 : .40)) car(o, v, L - h + (h == 8 ? 3 : 2), al + r.nextInt(3), y, true, r, h == 8, ward); if (h == 8 && r.chance(busy ? .62 : .40)) car(o, v, L + h - 5, al + r.nextInt(3), y, false, r, true, ward);
        if (h == 8 && !rail && r.chance(.3)) car(o, v, L - 3 + r.nextInt(2) * 4, al + r.nextInt(3), y, r.chance(.5), r, false, ward);
        for (int s = 0; s < 2; s++) { int a = s == 0 ? L - h : L + h - 1; int x = v ? a : al + 6, z = v ? al + 6 : a, q = r.nextInt(100); long t = r.next(); Dir back = v ? s == 0 ? Dir.W : Dir.E : s == 0 ? Dir.N : Dir.S; boolean lamp = (Mega.fd(al, 12) & 1) == s;
            if (lamp) { if (o.touches(x - 2, z - 2, x + 2, z + 2)) Parts.lamp(o, x, y, z); }
            else if (h == 8 && q < 70 && level < 2) { o.set(x, y, z, "minecraft:grass_block"); if (o.touches(x - 6, z - 6, x + 6, z + 6)) Parts.tree(o, x, y, z, new Rand(t), ward == Mega.NEON ? "sakura" : ward == Mega.IMPERIAL ? "ginkgo" : ward == Mega.OLD ? "birch" : "small"); }
            else if (q < 78) Props.vending(o, x, y + 1, z, back, q); else if (q < 86) o.set(x, y + 1, z, Props.bin(back)); else if (q < 92) o.set(x, y + 1, z, Props.mailbox(back));
            int x2 = v ? a : al + 2, z2 = v ? al + 2 : a; if (r.chance(busy ? .34 : .18)) o.npc(x2, y + 1, z2, r.chance(.08) ? "police" : r.chance(.4) ? "office" : "resident"); }
    }
    static void car(Out o, boolean v, int a, int al, int y, boolean fwd, Rand r, boolean big, int ward) {
        int q = r.nextInt(100); String c = "minecraft:" + r.pick(Street.BODY) + "_concrete", roof = null; if (q < 22) { c = ward == Mega.IMPERIAL ? "minecraft:green_concrete" : ward == Mega.NEON ? "minecraft:black_concrete" : "minecraft:yellow_concrete"; roof = "yellow"; } boolean bus = big && q > 82, truck = q > 70 && q <= 82; int len = bus ? 9 : truck ? 7 : 5;
        if (!o.touches(v ? a : al, v ? al : a, v ? a + 1 : al + len, v ? al + len : a + 1)) return; String rc = roof != null ? roof : c.replace("minecraft:", "").replace("_concrete", ""), gl = "minecraft:black_stained_glass"; String bc = "minecraft:" + new String[]{"red", "green", "blue", "light_blue"}[q % 4] + "_concrete";
        for (int i = 0; i < len; i++) for (int j = 0; j < 2; j++) { int f = fwd ? i : len - 1 - i, x = v ? a + j : al + i, z = v ? al + i : a + j;
            if (bus) { o.set(x, y + 1, z, bc); o.set(x, y + 2, z, f % 4 == 0 && f > 0 ? bc : gl); o.set(x, y + 3, z, W); }
            else if (truck) { if (f >= 5) { o.set(x, y + 1, z, c); o.set(x, y + 2, z, gl); } else { o.set(x, y + 1, z, ASPH); o.set(x, y + 2, z, W); o.set(x, y + 3, z, W); } }
            else { o.set(x, y + 1, z, c); if (f >= 1 && f <= 3) { o.set(x, y + 2, z, gl); o.set(x, y + 3, z, "minecraft:" + rc + "_carpet"); } } }
    }
}
