package com.henima.amancity.core;

/** Building kit for the industrial district, and the Mekanism multiblocks. Every machine is written as
 *  "mekanism:x|minecraft:y": with Mekanism (and Mekanism Generators) installed the reactors, turbine, matrix, evaporation
 *  tower and phase shifter are complete structures that form and work once fuelled; without it they are models. */
final class Plant {
    private Plant() {}
    static final String AIR = Parts.AIR, WHITE = "minecraft:white_concrete", LG = "minecraft:light_gray_concrete", GR = "minecraft:gray_concrete", ORANGE = "minecraft:orange_concrete", YEL = "minecraft:yellow_concrete",
            GRATE = "minecraft:iron_trapdoor[half=top,open=false]", LAMP = "minecraft:sea_lantern", STEEL = "mekanism:steel_casing|minecraft:iron_block", GLASS = "mekanism:structural_glass|minecraft:glass", RGLASS = "mekanismgenerators:reactor_glass|minecraft:light_blue_stained_glass";
    static String mek(String id, Dir facing, String fallback) { return "mekanism:" + id + "[facing=" + facing.id + "]|" + fallback; }
    static String gen(String id, String fallback) { return "mekanismgenerators:" + id + "|" + fallback; }

    interface Cells { boolean in(int u, int v); }
    /** a steel walkway at height y with railings along every edge that does not lead on to `open` ground */
    static void walk(Frame f, int u0, int v0, int u1, int v1, int y, Cells in, Cells open) {
        for (int u = u0 - 1; u <= u1 + 1; u++) for (int v = v0 - 1; v <= v1 + 1; v++) {
            if (!f.touches(u, v, u, v)) continue;
            if (u >= u0 && u <= u1 && v >= v0 && v <= v1 && in.in(u, v)) { f.set(u, y, v, GRATE); f.box(u, y + 1, v, u, y + 3, v, AIR); continue; }
            boolean a = inside(in, u + 1, v, u0, v0, u1, v1) || inside(in, u - 1, v, u0, v0, u1, v1), b = inside(in, u, v + 1, u0, v0, u1, v1) || inside(in, u, v - 1, u0, v0, u1, v1);
            if ((a || b) && !open.in(u, v)) f.set(u, y + 1, v, "minecraft:iron_bars[" + (a && b ? "north=true,south=true,east=true,west=true" : f.along(!a)) + "]");
        }
    }
    private static boolean inside(Cells in, int u, int v, int u0, int v0, int u1, int v1) { return u >= u0 && u <= u1 && v >= v0 && v <= v1 && in.in(u, v); }
    static final Cells NONE = (u, v) -> false;
    /** a straight stair, w wide, climbing from height y0 at (u, v) in local direction dir to height y1 */
    static void flight(Frame f, int u, int v, int dir, int y0, int y1, int w) {
        int du = dir == Frame.RIGHT ? 1 : dir == Frame.LEFT ? -1 : 0, dv = dir == Frame.BACK ? 1 : dir == Frame.FRONT ? -1 : 0;
        for (int k = 0; k < y1 - y0; k++) for (int i = 0; i < w; i++) {
            int a = u + du * k + (du == 0 ? i : 0), b = v + dv * k + (dv == 0 ? i : 0); f.set(a, y0 + 1 + k, b, "minecraft:polished_andesite_stairs[facing=" + f.f(dir) + "]"); f.box(a, y0 + 2 + k, b, a, y0 + 5 + k, b, AIR); if (k > 0) f.set(a, y0 + k, b, "minecraft:polished_andesite_stairs[facing=" + f.dir(dir).opp().id + ",half=top]");
        }
    }
    static void cyl(Frame f, double cu, double cv, double r, int y0, int y1, String s, boolean hollow) {
        int R = (int) Math.ceil(r); for (int a = (int) Math.floor(cu - R); a <= cu + R; a++) for (int b = (int) Math.floor(cv - R); b <= cv + R; b++) { double d = Math.hypot(a - cu, b - cv); if (d > r || !f.touches(a, b, a, b)) continue; if (!hollow || d > r - 1.3) f.box(a, y0, b, a, y1, b, s); }
    }
    static void ball(Frame f, double cu, double cy, double cv, double r, String s, String inner, boolean upper) {
        int R = (int) Math.ceil(r); for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) { int u = (int) Math.round(cu) + a, v = (int) Math.round(cv) + b; if (!f.touches(u, v, u, v)) continue; for (int y = upper ? 0 : -R; y <= R; y++) { double d = Math.sqrt(a * a + b * b + y * y); if (d <= r) { if (d > r - 1.35) f.set(u, (int) cy + y, v, s); else if (inner != null) f.set(u, (int) cy + y, v, inner); } } }
    }
    /** a horizontal cylinder along u */
    static void drum(Frame f, int u0, int u1, double cy, double cv, double r, String s, String band) {
        int R = (int) Math.ceil(r); for (int u = u0; u <= u1; u++) for (int b = -R; b <= R; b++) { int v = (int) Math.round(cv) + b; if (!f.touches(u, v, u, v)) continue; for (int y = -R; y <= R; y++) { double d = Math.hypot(b, y); if (d <= r) f.set(u, (int) cy + y, v, (u - u0) % 6 == 0 ? band : s); } }
    }
    static void shell(Frame f, int u0, int y0, int v0, int u1, int y1, int v1, String edge, String face, String bottom) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) { if (!f.touches(u, v, u, v)) continue; for (int y = y0; y <= y1; y++) { int n = (u == u0 || u == u1 ? 1 : 0) + (v == v0 || v == v1 ? 1 : 0) + (y == y0 || y == y1 ? 1 : 0); f.set(u, y, v, n == 0 ? AIR : n >= 2 ? edge : y == y0 ? bottom : face); } }
    }
    static void chimney(Frame f, int cu, int cv, int h, double r) { for (int y = 1; y <= h; y++) cyl(f, cu, cv, r - y * .4 * r / h, y, y, y > h - 9 && (y / 3) % 2 == 0 ? "minecraft:red_concrete" : WHITE, y > 2); f.box(cu, h - 6, cv, cu, h - 6, cv, "minecraft:hay_block[axis=y]"); f.set(cu, h - 5, cv, "minecraft:campfire[lit=true,signal_fire=true]"); f.box(cu - 1, h - 7, cv - 1, cu + 1, h - 7, cv + 1, LG); }
    /** lattice pylon with insulators */
    static void pylon(Frame f, int cu, int cv, int h) {
        for (int y = 1; y <= h; y++) { int k = (h - y) * 4 / h + 1; for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) f.set(cu + s * k, y, cv + t * k, LG); if (y % 5 == 0) { f.box(cu - k, y, cv - k, cu + k, y, cv - k, "minecraft:iron_bars[" + f.along(true) + "]"); f.box(cu - k, y, cv + k, cu + k, y, cv + k, "minecraft:iron_bars[" + f.along(true) + "]"); } }
        for (int y : new int[]{h - 2, h - 8}) { f.box(cu - 8, y, cv, cu + 8, y, cv, LG); for (int s : new int[]{-8, -4, 4, 8}) { f.set(cu + s, y - 1, cv, "minecraft:chain[axis=y]"); f.set(cu + s, y - 2, cv, "minecraft:lightning_rod"); } }
    }
    static void truck(Frame f, int u, int v, int len, String color) { f.box(u, 1, v, u + len, 1, v + 2, "minecraft:black_concrete"); f.box(u + 4, 2, v, u + len, 4, v + 2, color); f.box(u, 2, v, u + 2, 3, v + 2, "minecraft:red_concrete"); f.box(u, 3, v, u, 3, v + 2, "minecraft:black_stained_glass"); }
    static void container(Frame f, int u, int y, int v, String c) { for (int a = 0; a < 7; a++) f.box(u + a, y, v, u + a, y + 2, v + 2, "minecraft:" + c + (a % 2 == 0 ? "_concrete" : "_terracotta")); }

    // ------------------------------------------------------------------ Mekanism structures; (u, y, v) = lowest front-left corner
    /** fission reactor w x h x w: frame of casing, glass sides, fuel columns under control rods, four ports */
    static void fission(Frame f, int u, int y, int v, int w, int h) {
        String c = gen("fission_reactor_casing", "minecraft:gray_concrete"), port = "mekanismgenerators:fission_reactor_port[mode=input]|minecraft:light_gray_glazed_terracotta"; shell(f, u, y, v, u + w - 1, y + h - 1, v + w - 1, c, RGLASS, c);
        f.box(u + 1, y + h - 1, v + 1, u + w - 2, y + h - 1, v + w - 2, c);
        for (int a = 2; a < w - 2; a++) for (int b = 2; b < w - 2; b++) if ((a + b) % 2 == 0) { f.box(u + a, y + 1, v + b, u + a, y + h - 4, v + b, gen("fission_fuel_assembly", (a + b) % 4 == 0 ? LAMP : "minecraft:verdant_froglight[axis=y]")); f.set(u + a, y + h - 3, v + b, gen("control_rod_assembly", "minecraft:iron_block")); }
        int m = w / 2; f.set(u + m, y + 2, v, port); f.set(u + m, y + 2, v + w - 1, port); f.set(u, y + 2, v + m, port); f.set(u + w - 1, y + 2, v + m, port); f.set(u + m, y + h - 1, v + m, gen("fission_reactor_logic_adapter", "minecraft:redstone_lamp"));
    }
    /** industrial turbine 15 x 17 x 15 with rotor, dispersers, coils, condensers and vents */
    static void turbine(Frame f, int u, int y, int v) {
        int w = 15, h = 17, m = 7, d = 10; String c = gen("turbine_casing", "minecraft:light_gray_concrete"), vent = gen("turbine_vent", "minecraft:light_gray_glazed_terracotta"), valve = gen("turbine_valve", "minecraft:iron_block");
        shell(f, u, y, v, u + w - 1, y + h - 1, v + w - 1, c, GLASS, c); f.box(u + 1, y + h - 1, v + 1, u + w - 2, y + h - 1, v + w - 2, vent);
        for (int a = 1; a < w - 1; a++) for (int b = 1; b < w - 1; b++) { if (a == m && b == m) continue; f.set(u + a, y + d, v + b, "mekanism:pressure_disperser|minecraft:light_gray_concrete"); if (Math.max(Math.abs(a - m), Math.abs(b - m)) > 4) f.set(u + a, y + d + 2, v + b, gen("saturating_condenser", "minecraft:cyan_terracotta")); }
        f.box(u + m, y + 1, v + m, u + m, y + d - 1, v + m, gen("turbine_rotor", "minecraft:quartz_pillar[axis=y]")); f.set(u + m, y + d, v + m, gen("rotational_complex", "minecraft:iron_block"));
        f.box(u + m - 2, y + d + 1, v + m - 2, u + m + 2, y + d + 1, v + m + 2, gen("electromagnetic_coil", "minecraft:waxed_copper_block"));
        for (int s = 0; s < 2; s++) { f.set(u + m, y + 1, s == 0 ? v : v + w - 1, valve); f.set(s == 0 ? u : u + w - 1, y + 1, v + m, valve); }
    }
    private static final int[][] SPS = {{0, 0, 1, 1, 1, 0, 0}, {0, 1, 2, 2, 2, 1, 0}, {1, 2, 2, 2, 2, 2, 1}, {1, 2, 2, 2, 2, 2, 1}, {1, 2, 2, 2, 2, 2, 1}, {0, 1, 2, 2, 2, 1, 0}, {0, 0, 1, 1, 1, 0, 0}};
    private static final int[][] FUSION = {{0, 0, 1, 0, 0}, {0, 1, 2, 1, 0}, {1, 2, 2, 2, 1}, {0, 1, 2, 1, 0}, {0, 0, 1, 0, 0}};
    /** the hollow rounded cube of the phase shifter and the fusion reactor: 1 frame, 2 panel, 0 empty corner; -1 inside */
    private static int cell(int[][] g, int a, int b, int c) {
        int n = g.length - 1; boolean x = a == 0 || a == n, y = b == 0 || b == n, z = c == 0 || c == n; if (!x && !y && !z) return -1; if (x && y || y && z || x && z) return x && y ? g[0][c] : y && z ? g[0][a] : g[0][b]; return x ? g[b][c] : y ? g[a][c] : g[a][b];
    }
    /** supercritical phase shifter, 7 x 7 x 7, six ports with their coils */
    static void sps(Frame f, int u, int y, int v) {
        for (int a = 0; a < 7; a++) for (int b = 0; b < 7; b++) for (int c = 0; c < 7; c++) {
            int k = cell(SPS, a, b, c); int mid = (a == 3 ? 1 : 0) + (b == 3 ? 1 : 0) + (c == 3 ? 1 : 0); String s = k == 0 ? null : k == 1 ? "mekanism:sps_casing|minecraft:purpur_block" : k == 2 ? mid == 2 ? "mekanism:sps_port|minecraft:crying_obsidian" : "mekanism:structural_glass|minecraft:purple_stained_glass" : AIR;
            if (k == -1 && mid == 2 && (a == 1 || a == 5 || b == 1 || b == 5 || c == 1 || c == 5)) s = "mekanism:supercharged_coil[facing=" + (b == 1 ? "up" : b == 5 ? "down" : a == 1 ? f.f(Frame.RIGHT) : a == 5 ? f.f(Frame.LEFT) : c == 1 ? f.f(Frame.BACK) : f.f(Frame.FRONT)) + "]|minecraft:sea_lantern";
            if (s != null) f.set(u + a, y + b, v + c, s);
        }
        f.set(u + 3, y + 3, v + 3, CORE);
    }
    /** what floats in the middle: empty with Mekanism (the structure must be hollow), a glowing core without */
    /* "?mod?a|b": a when the mod is installed, else b */ static final String CORE = "?mekanism?minecraft:air|minecraft:pearlescent_froglight[axis=y]";
    static void fusion(Frame f, int u, int y, int v) {
        for (int a = 0; a < 5; a++) for (int b = 0; b < 5; b++) for (int c = 0; c < 5; c++) {
            int k = cell(FUSION, a, b, c); if (k == 0) continue; boolean mid = (a == 2 ? 1 : 0) + (b == 2 ? 1 : 0) + (c == 2 ? 1 : 0) == 2;
            String s = k == -1 ? (a == 2 && b == 2 && c == 2 ? "?mekanismgenerators?minecraft:air|minecraft:ochre_froglight[axis=y]" : AIR) : b == 4 && a == 2 && c == 2 ? gen("fusion_reactor_controller", "minecraft:iron_block") : k == 1 ? gen("fusion_reactor_frame", "minecraft:waxed_copper_block") : mid ? b == 0 ? gen("fusion_reactor_frame", "minecraft:waxed_copper_block") : a == 2 ? gen("laser_focus_matrix", "minecraft:orange_stained_glass") : gen("fusion_reactor_port", "minecraft:iron_block") : RGLASS;
            f.set(u + a, y + b, v + c, s);
        }
    }
    /** thermal evaporation tower 4 x h x 4, open at the top */
    static void evaporation(Frame f, int u, int y, int v, int h) {
        String b = "mekanism:thermal_evaporation_block|minecraft:waxed_cut_copper"; for (int k = 0; k < h; k++) for (int a = 0; a < 4; a++) for (int c = 0; c < 4; c++) { boolean e = a == 0 || a == 3 || c == 0 || c == 3; f.set(u + a, y + k, v + c, e || k == 0 ? k == 1 && a == 1 && c == 0 ? "mekanism:thermal_evaporation_controller[facing=" + f.f(Frame.FRONT) + "]|minecraft:redstone_lamp" : k == 1 && (a == 2 && c == 0 || a == 0 && c == 1 || a == 3 && c == 1) ? "mekanism:thermal_evaporation_valve|minecraft:iron_block" : b : AIR); }
    }
    /** induction matrix w x h x w filled with cells and providers */
    static void matrix(Frame f, int u, int y, int v, int w, int h) {
        String c = "mekanism:induction_casing|minecraft:cyan_terracotta"; shell(f, u, y, v, u + w - 1, y + h - 1, v + w - 1, c, GLASS, c);
        for (int a = 2; a < w - 2; a += 2) for (int b = 2; b < w - 2; b += 2) for (int k = 1; k < h - 1; k++) f.set(u + a, y + k, v + b, k == h / 2 ? "mekanism:basic_induction_provider|minecraft:lime_concrete" : "mekanism:basic_induction_cell|minecraft:sea_lantern");
        for (int s = 0; s < 2; s++) f.set(u + w / 2, y + 1, s == 0 ? v : v + w - 1, "mekanism:induction_port|minecraft:iron_block");
    }
}
