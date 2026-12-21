package com.henima.amancity.core;

/** Contemporary architecture: Japanese minimalist houses (dark monolith with a deep-framed window,
 *  stacked metal volumes, exposed concrete grid, white terraced villa), a white chapel with a slender
 *  bell tower, and a timber canopy pavilion on stilts. */
public final class Modern {
    private Modern() {}
    static final String CHAR = "minecraft:gray_concrete", BLACK = "minecraft:black_concrete", BLACK2 = "minecraft:polished_blackstone";
    static final String CONC = "yuushya:light_gray_worn_concrete|minecraft:light_gray_concrete", WHITE = "minecraft:white_concrete", QUARTZ = "minecraft:smooth_quartz";
    static final String SILVER = "minecraft:light_gray_concrete", SILVER2 = "minecraft:polished_andesite";
    static final String GLASS = "minecraft:glass", WARM = "minecraft:shroomlight", WOOD = "minecraft:stripped_spruce_wood[axis=y]";
    static final String PAVE = "minecraft:smooth_stone";

    static void yard(Frame f, String ground) {
        for (int u = 0; u < f.W; u++) for (int v = 0; v < f.D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, ground);
    }
    /** low concrete-block wall along the street with gaps for the drive and the path */
    static void streetWall(Frame f, int gap0, int gap1, int gap2, int gap3) {
        for (int u = 0; u < f.W; u++) if ((u < gap0 || u > gap1) && (u < gap2 || u > gap3)) f.set(u, 1, 0, "minecraft:smooth_stone_slab[type=bottom]");
    }
    /** a lit window: glass at v, warm light and white back wall inside */
    static void litWindow(Frame f, int u0, int u1, int y0, int y1, int v, int inward) {
        f.box(u0, y0, v, u1, y1, v, GLASS);
        f.box(u0, y1 + 1, v + inward, u1, y1 + 1, v + inward, WARM);
    }
    static void interior(Frame f, int u0, int u1, int v0, int v1, int y, String floor) {
        f.box(u0, y, v0, u1, y, v1, floor);
    }
    static void boxWalls(Frame f, int u0, int u1, int v0, int v1, int y0, int y1, String s) {
        f.box(u0, y0, v0, u1, y1, v0, s); f.box(u0, y0, v1, u1, y1, v1, s);
        f.box(u0, y0, v0, u0, y1, v1, s); f.box(u1, y0, v0, u1, y1, v1, s);
    }
    static void hollow(Frame f, int u0, int u1, int v0, int v1, int y0, int y1) {
        if (u1 - u0 >= 2 && v1 - v0 >= 2) f.box(u0 + 1, y0, v0 + 1, u1 - 1, y1, v1 - 1, Parts.AIR);
    }
    static void carport(Frame f, int u0, int v0, Rand r) {
        for (int[] p : new int[][]{{u0, v0}, {u0, v0 + 5}}) f.box(p[0], 1, p[1], p[0], 3, p[1], "minecraft:iron_bars");
        f.box(u0, 4, v0 - 1, u0 + 4, 4, v0 + 6, "minecraft:smooth_stone_slab[type=bottom]");
        f.box(u0 + 1, 0, v0 - 4, u0 + 4, 0, v0 + 5, "minecraft:smooth_stone");
        Parts.car(f, u0 + 1, v0 + 1, r);
    }

    /** dark charcoal monolith cantilevered over a concrete plinth, with one deep-framed tall window */
    public static void darkMonolith(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        yard(f, "minecraft:grass_block");
        int W = f.W, D = f.D;
        int hw = Math.min(W - 6, 9), u0 = 1, u1 = u0 + hw - 1, v0 = 5, v1 = Math.min(D - 4, v0 + 10);
        streetWall(f, u0 + 2, u0 + 3, u1 + 1, W - 1);
        for (int v = 0; v < v0; v++) { f.set(u0 + 2, 0, v, PAVE); f.set(u0 + 3, 0, v, PAVE); }
        // concrete plinth: smaller than the box above, recessed entrance
        int pu1 = u0 + 4;
        f.box(u0 + 1, 1, v0 + 2, pu1, 4, v1, CONC);
        hollow(f, u0 + 1, pu1, v0 + 2, v1, 1, 4);
        f.box(u0 + 2, 1, v0 + 2, u0 + 3, 2, v0 + 2, Parts.AIR);
        Parts.door(f, "minecraft:dark_oak_door", u0 + 2, 1, v0 + 2, Frame.BACK);
        f.set(u0 + 3, 4, v0 + 1, WARM);
        f.box(u0, 1, v0, u1, 1, v0, Parts.leaves("azalea"));              // shrubs under the overhang
        f.box(u0 + 2, 1, v0, u0 + 3, 1, v0, Parts.AIR);
        // charcoal volume, taller on the left, cantilevered over the plinth
        int topL = 14, topR = 11, split = u0 + 4;
        f.box(u0, 5, v0, u1, 5, v1, CHAR);
        f.box(u0, 6, v0, split, topL, v1, CHAR);
        f.box(split + 1, 6, v0 + 1, u1, topR, v1, CHAR);
        hollow(f, u0, split, v0, v1, 6, topL - 1);
        hollow(f, split + 1, u1, v0 + 1, v1, 6, topR - 1);
        interior(f, u0 + 1, u1 - 1, v0 + 1, v1 - 1, 5, "minecraft:spruce_planks");
        f.box(u0 + 1, 10, v0 + 1, split - 1, 10, v1 - 1, "minecraft:spruce_planks");
        // the deep frame: protrudes 1 from the facade, glass recessed behind it
        int fu0 = u0 + 1, fu1 = u0 + 3;
        f.box(fu0 - 1, 6, v0 - 1, fu1 + 1, 13, v0 - 1, "minecraft:polished_deepslate");
        f.box(fu0, 7, v0 - 1, fu1, 12, v0 - 1, Parts.AIR);
        f.box(fu0, 7, v0, fu1, 12, v0, GLASS);
        f.box(fu0, 13, v0 + 1, fu1, 13, v0 + 1, WARM);
        f.box(fu0, 7, v0 + 3, fu1, 12, v0 + 3, WARM);
        // a slit window on the right block and a canopy over the door
        f.box(u1 - 1, 7, v0 + 1, u1 - 1, 10, v0 + 1, GLASS);
        f.box(u0 + 1, 4, v0 + 1, u0 + 4, 4, v0 + 1, CHAR);
        // black corrugated annex on the right, carport beyond
        if (W - u1 > 8) {
            for (int u = u1 + 1; u <= u1 + 3; u++) f.box(u, 1, v0 + 3, u, 7, v1, (u & 1) == 0 ? BLACK : BLACK2);
            carport(f, u1 + 5, v0 - 1, r);
        }
        f.set(u1 + 1, 1, v1 - 1, Parts.ac(f.dir(Frame.LEFT)));
        Parts.tree(o, f.x(W - 2, D - 2), lot.y, f.z(W - 2, D - 2), r, "maple");
        if (r.chance(0.5)) f.npc(u0 + 2, 1, 2, "resident");
    }

    /** stacked metal volumes: silver corrugated box, black tower with a slit window, cantilevered black boxes on a concrete podium */
    public static void stackedMetal(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        yard(f, "minecraft:grass_block");
        int W = f.W, D = f.D, v0 = 4, v1 = Math.min(D - 3, v0 + 11);
        f.box(0, 1, v0 - 1, W - 1, 2, v1, CONC);                          // podium
        int mid = W / 2;
        for (int i = 0; i < 2; i++) f.box(mid - 1, 1 + i, v0 - 3 + i, mid + 1, 1 + i, v0 - 3 + i, "minecraft:stone_stairs[facing=" + f.f(Frame.BACK) + "]");
        // silver corrugated box (left)
        int a1 = Math.max(4, mid - 3);
        for (int u = 1; u <= a1; u++) f.box(u, 3, v0, u, 10, v1, (u & 1) == 0 ? SILVER : SILVER2);
        hollow(f, 1, a1, v0, v1, 3, 9);
        f.box(1, 10, v0, a1, 10, v1, SILVER);
        f.box(a1 - 1, 5, v0, a1 - 1, 8, v0, GLASS);
        // black tower with a tall slit window lit from inside
        int t0 = a1 + 1, t1 = Math.min(W - 2, t0 + 3);
        f.box(t0, 3, v0 + 2, t1, 19, v1 - 2, BLACK);
        hollow(f, t0, t1, v0 + 2, v1 - 2, 3, 18);
        f.box(t0 + 1, 11, v0 + 2, t0 + 2, 18, v0 + 2, GLASS);
        f.box(t0 + 1, 19, v0 + 3, t0 + 2, 19, v0 + 3, WARM);
        f.box(t0, 10, v0 + 1, t1, 10, v0 + 1, BLACK);                     // ledge under the slit
        // entrance: glowing timber soffit, glass
        f.box(t0, 3, v0, t1, 6, v0 + 1, Parts.AIR);
        f.box(t0, 7, v0, t1, 7, v0 + 1, "minecraft:spruce_planks");
        f.set(t0 + 1, 6, v0 + 1, WARM); f.set(t1 - 1, 6, v0 + 1, WARM);
        f.box(t0 + 1, 3, v0 + 2, t1 - 1, 6, v0 + 2, GLASS);
        Parts.door(f, "minecraft:dark_oak_door", t0 + 1, 3, v0 + 2, Frame.BACK);
        // black stacked boxes on the right, the upper one cantilevered
        int c0 = t1 + 1, c1 = W - 2;
        if (c1 - c0 >= 3) {
            for (int u = c0; u <= c1; u++) f.box(u, 3, v0 + 1, u, 9, v1, (u & 1) == 0 ? BLACK : BLACK2);
            hollow(f, c0, c1, v0 + 1, v1, 3, 8);
            f.box(c0 + 1, 5, v0 + 1, c1 - 1, 7, v0 + 1, GLASS);
            for (int u = c0 - 2; u <= c1; u++) f.box(u, 10, v0 - 1, u, 13, v0 + 4, (u & 1) == 0 ? BLACK : BLACK2);
            f.box(c0 - 1, 11, v0 + 1, c1 - 1, 12, v0 + 3, Parts.AIR);
            f.box(c0 + 1, 11, v0 - 1, c1 - 1, 12, v0 - 1, GLASS);
        }
        f.set(1, 3, v1 + 1, Parts.ac(f.dir(Frame.FRONT)));
        Parts.tree(o, f.x(W - 2, 1), lot.y, f.z(W - 2, 1), r, "birch");
        if (r.chance(0.5)) f.npc(mid, 3, v0 - 1, "resident");
    }

    /** three-storey exposed concrete-block grid with olive siding, open balconies and slab edges that run past the facade */
    public static void gridHouse(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        yard(f, "minecraft:grass_block");
        int W = f.W, D = f.D;
        int bay = 4, nb = Math.max(2, Math.min(3, (W - 3) / bay)), nd = Math.max(2, Math.min(3, (D - 8) / bay));
        int u0 = (W - nb * bay - 1) / 2, v0 = 5, u1 = u0 + nb * bay, v1 = v0 + nd * bay;
        String frame = CONC, block = "minecraft:stone_bricks", olive = "minecraft:green_terracotta";
        for (int v = 0; v < v0; v++) f.set(u0 + bay / 2 + 1, 0, v, PAVE);
        for (int v = 1; v < v0; v += 2) f.box(u0 + nb * bay - 3, 0, v, u0 + nb * bay, 0, v, PAVE);
        Rand q = new Rand(r.next());
        for (int fl = 0; fl < 3; fl++) {
            int y0 = 1 + fl * 4;
            // slab, projecting one block past every facade
            f.box(u0 - 1, y0 + 3, v0 - 1, u1 + 1, y0 + 3, v1 + 1, frame);
            for (int bu = 0; bu < nb; bu++) for (int side = 0; side < 4; side++) {
                int kind = q.nextInt(5);         // 0,1 olive siding with window, 2 block wall, 3 glass, 4 balcony
                if (fl == 0 && side == 0 && bu == 0) kind = 3;
                for (int i = 1; i < bay; i++) for (int y = y0; y < y0 + 3; y++) {
                    int u, v;
                    if (side == 0) { u = u0 + bu * bay + i; v = v0; } else if (side == 2) { u = u0 + bu * bay + i; v = v1; }
                    else if (side == 1) { if (bu >= nd) continue; u = u1; v = v0 + bu * bay + i; } else { if (bu >= nd) continue; u = u0; v = v0 + bu * bay + i; }
                    String s;
                    switch (kind) {
                        case 0: case 1: s = (i == 2 && y == y0 + 1) || (i == 2 && y == y0 + 2 && kind == 1) ? GLASS : olive; break;
                        case 2: s = (i == 2 && y == y0 + 1) ? GLASS : block; break;
                        case 3: s = GLASS; break;
                        default: s = side == 0 && fl > 0 ? Parts.AIR : GLASS;
                    }
                    f.set(u, y, v, s);
                }
                if (kind == 4 && side == 0 && fl > 0) {
                    int ua = u0 + bu * bay + 1;
                    f.box(ua, y0, v0 + 1, ua + 2, y0 + 2, v0 + 1, GLASS);
                    Parts.line(f, "minecraft:iron_bars", true, ua, ua + 2, v0, y0);
                }
            }
            // columns
            for (int bu = 0; bu <= nb; bu++) for (int bv = 0; bv <= nd; bv++) {
                int u = u0 + bu * bay, v = v0 + bv * bay;
                if (bu == 0 || bu == nb || bv == 0 || bv == nd) f.box(u, y0, v, u, y0 + 2, v, frame);
            }
            f.box(u0 + 1, y0 - 1 + (fl == 0 ? 0 : 0), v0 + 1, u1 - 1, y0 - 1, v1 - 1, fl == 0 ? "minecraft:spruce_planks" : frame);
            f.set(u0 + 2, y0 + 2, v0 + 2, WARM);
        }
        // big picture window on the top floor
        f.box(u0 + 1, 10, v0, u0 + bay * 2 - 1, 11, v0, GLASS);
        f.set(u0 + 2, 1, v0, Parts.AIR); f.set(u0 + 2, 2, v0, Parts.AIR);
        Parts.door(f, "minecraft:spruce_door", u0 + 2, 1, v0, Frame.BACK);
        // roof: parapet, skylight disc
        Parts.flatRoof(f, u0 - 1, u1 + 1, v0 - 1, v1 + 1, 13, frame, "minecraft:smooth_stone_slab[type=bottom]");
        f.box(u0 + 3, 13, v0 + 3, u0 + 4, 13, v0 + 4, GLASS);
        f.set(u1 + 1, 1, v1 - 1, Parts.ac(f.dir(Frame.LEFT)));
        Parts.tree(o, f.x(u0 + 1, v0 - 3), lot.y, f.z(u0 + 1, v0 - 3), r, "small");
        if (r.chance(0.5)) f.npc(u0 + 3, 1, v0 - 2, "resident");
    }

    /** white villa of stacked cantilevered slabs, glass railings, dark slat screen, carport under the first slab */
    public static void whiteTerrace(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        yard(f, "minecraft:grass_block");
        int W = f.W, D = f.D;
        int u0 = 2, u1 = W - 3, v0 = 6, v1 = Math.min(D - 4, v0 + 12);
        String slab = QUARTZ, slats = "amanbuild:black_concrete_slats[facing=" + f.f(Frame.FRONT) + "]|minecraft:polished_blackstone_wall";
        // front fence with horizontal dark boards, entry steps
        for (int u = 0; u < W; u++) if (u < u0 + 1 || u > u0 + 6) { f.set(u, 1, 0, "minecraft:polished_deepslate_slab[type=bottom]"); }
        for (int u = u0 + 1; u <= u0 + 6; u++) for (int v = 0; v < v0; v++) f.set(u, 0, v, PAVE);
        // ground floor: carport on the left, glass and slats on the right
        int cu = u0 + 6;
        f.box(cu + 1, 1, v0 + 1, u1, 4, v1, GLASS);
        hollow(f, cu + 1, u1, v0 + 1, v1, 1, 4);
        f.box(cu + 1, 1, v0 + 1, cu + 2, 4, v0 + 1, "minecraft:polished_blackstone_bricks");
        for (int u = cu + 4; u <= u1 - 1; u += 2) f.box(u, 1, v0 + 1, u, 4, v0 + 1, slats);
        f.box(u0, 1, v1 - 2, cu, 4, v1, "minecraft:polished_blackstone_bricks");
        Parts.car(f, u0 + 1, v0 + 2, r);
        f.box(u0, 1, v0 + 1, u0, 4, v0 + 1, "minecraft:smooth_quartz");
        for (int i = 1; i <= 3; i++) f.box(u0, 4, v0 + 1 + i, u0, 4, v0 + 1 + i, Parts.AIR);
        for (int u = u0 + 1; u < cu; u += 2) f.set(u, 4, v0 + 3, "minecraft:sea_lantern");
        // first slab: deep cantilever, glass balustrade
        f.box(u0 - 1, 5, v0 - 2, u1 + 1, 5, v1, slab);
        Parts.line(f, "minecraft:glass_pane", true, u0 - 1, u1 + 1, v0 - 2, 6);
        // second storey set back, full-height glass, slats on the right
        int s0 = u0 + 1, s1 = u1;
        f.box(s0, 6, v0 + 1, s1, 9, v1, GLASS);
        hollow(f, s0, s1, v0 + 1, v1, 6, 9);
        f.box(s1 - 2, 6, v0, s1, 13, v0, slats);
        f.box(s0, 6, v1, s1, 9, v1, WHITE);
        f.box(s0 + 1, 6, v0 + 1, s0 + 2, 6, v0 + 1, Parts.leaves("azalea"));                         // planters
        // second slab, slightly narrower, glass railing; third storey smaller
        f.box(u0, 10, v0 - 1, u1, 10, v1, slab);
        Parts.line(f, "minecraft:glass_pane", true, u0, u1 - 3, v0 - 1, 11);
        f.box(u0 + 2, 11, v0 + 2, u1 - 3, 13, v1 - 2, GLASS);
        hollow(f, u0 + 2, u1 - 3, v0 + 2, v1 - 2, 11, 13);
        f.box(u0 + 2, 11, v1 - 2, u1 - 3, 13, v1 - 2, WHITE);
        // roof plate with a deep overhang and recessed downlights
        f.box(u0 - 1, 14, v0 - 2, u1 + 1, 14, v1, slab);
        for (int u = u0 + 1; u < u1; u += 3) { f.set(u, 9, v0 + 2, "minecraft:sea_lantern"); f.set(u, 13, v0 + 3, "minecraft:sea_lantern"); }
        for (int y : new int[]{5, 10}) f.box(u0 + 1, y, v0 + 1, u1 - 1, y, v1 - 1, "minecraft:smooth_quartz");
        Parts.door(f, "minecraft:dark_oak_door", cu + 3, 1, v0 + 1, Frame.BACK);
        Parts.tree(o, f.x(1, D - 2), lot.y, f.z(1, D - 2), r, "pine");
        Parts.tree(o, f.x(W - 2, 2), lot.y, f.z(W - 2, 2), r, "small");
        if (r.chance(0.6)) f.npc(cu + 3, 1, v0 - 2, "resident");
    }

    /** white chapel / concert hall: long white volume with a rising shed roof, warm timber-fin facade, slender bell tower */
    public static void chapel(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v)) f.set(u, 0, v, ((u / 4 + v) & 3) == 0 ? "minecraft:light_gray_concrete" : PAVE);
        int L = Math.min(W - 14, 40), u0 = 3, u1 = u0 + L - 1, v0 = 8, v1 = Math.min(D - 5, v0 + 15);
        String white = QUARTZ;
        // main hall: roof rises from 9 to 18 toward the tower end
        for (int u = u0; u <= u1; u++) {
            int h2 = 18 + (u - u0) * 18 / L;           // height in half blocks
            int h = h2 / 2;
            for (int v = v0; v <= v1; v++) {
                boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
                f.box(u, 1, v, u, h, v, edge ? white : Parts.AIR);
                f.set(u, h + 1, v, (h2 & 1) == 1 ? "minecraft:smooth_quartz_slab[type=bottom]" : Parts.AIR);
                f.set(u, h, v, white);
            }
            // timber fins over warm glass on the long facade (left two thirds)
            if (u < u0 + L * 2 / 3 && u > u0) {
                boolean fin = ((u - u0) & 1) == 0;
                for (int y = 4; y <= h - 2; y++) {
                    f.set(u, y, v0 - 1, fin ? "minecraft:stripped_dark_oak_wood[axis=y]" : Parts.AIR);
                    if (!fin) f.set(u, y, v0, GLASS);
                }
                if (!fin) f.set(u, h - 1, v0 + 1, WARM);
            }
            if (u > u0 && u < u1) f.box(u, 1, v0, u, 2, v0, GLASS);               // glazed ground band
        }
        for (int u = u0 + 3; u < u1; u += 5) f.set(u, 1, v0 + 3, WARM);
        f.box(u0 + 1, 0, v0 + 1, u1 - 1, 0, v1 - 1, "minecraft:polished_diorite");
        // tall back plane (the light-grey sloped roof behind)
        for (int u = u0 + 6; u <= u1 - 6; u++) {
            int h = 11 + (u - u0 - 6) * 8 / Math.max(1, L - 12);
            f.box(u, 1, v1 + 1, u, h, v1 + 4, "minecraft:light_gray_concrete");
        }
        // entrance recess with glass doors
        int eu = u0 + L * 3 / 4;
        f.box(eu, 1, v0, eu + 3, 3, v0, Parts.AIR);
        f.box(eu, 1, v0 + 1, eu + 3, 3, v0 + 1, GLASS);
        f.box(eu - 1, 4, v0 - 2, eu + 4, 4, v0 - 1, white);
        // bell tower: slender white shaft, louvred belfry, a lit slot
        int tu = u1 + 4, tv = v0 - 1, th = 46;
        f.box(tu, 1, tv, tu + 3, th, tv + 3, white);
        f.box(tu + 1, 1, tv + 1, tu + 2, th - 1, tv + 2, Parts.AIR);
        f.box(tu + 1, 14, tv, tu + 2, 30, tv, GLASS);
        f.box(tu + 1, 31, tv + 1, tu + 2, 31, tv + 1, WARM);
        for (int y = th - 9; y <= th - 2; y++) for (int i = 0; i < 4; i++) {
            if (i == 1 || i == 2) { f.set(tu + i, y, tv, "minecraft:spruce_fence"); f.set(tu + i, y, tv + 3, "minecraft:spruce_fence"); f.set(tu, y, tv + i, "minecraft:spruce_fence"); f.set(tu + 3, y, tv + i, "minecraft:spruce_fence"); }
        }
        f.set(tu + 1, th - 6, tv + 1, "minecraft:bell[attachment=ceiling,facing=" + f.f(Frame.FRONT) + "]");
        f.box(tu, th + 1, tv, tu + 3, th + 1, tv + 3, white);
        Parts.tree(o, f.x(1, 2), lot.y, f.z(1, 2), r, "birch");
        Parts.tree(o, f.x(W - 2, D - 3), lot.y, f.z(W - 2, D - 3), r, "birch");
        f.npc(eu + 1, 1, v0 + 3, "monk"); f.npc(u0 + 8, 1, v0 - 3, "resident"); f.npc(u0 + 14, 1, v0 - 4, "resident");
    }

    /** timber pavilion on stilts with diagonal braces, a glazed grid box, roof deck and a slatted canopy */
    public static void timberPavilion(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        String post = "minecraft:stripped_spruce_log[axis=y]", beam = "minecraft:stripped_spruce_wood[axis=y]", plank = "minecraft:spruce_planks";
        yard(f, "minecraft:moss_block");
        int L = Math.min(W - 6, 34), u0 = (W - L) / 2, u1 = u0 + L - 1, vb = D - 10, v0 = 4, v1 = Math.min(D - 4, v0 + 10);
        // curved stone wall and standing rocks (rock garden) behind
        for (int u = u0; u <= u1; u++) {
            int v = D - 2 - (int) (2 * Math.sin((u - u0) / 6.0));
            f.box(u, 1, v, u, 3, v, (u & 3) == 0 ? "minecraft:mossy_cobblestone" : "minecraft:cobblestone");
        }
        for (int i = 0; i < 9; i++) {
            int u = u0 + r.nextInt(L), v = vb + r.range(-2, 4);
            f.box(u, 1, v, u, r.range(2, 5), v, r.pick("minecraft:andesite", "minecraft:tuff", "minecraft:polished_deepslate"));
        }
        int deck = 10;
        // stilts every 6 on two lines, braced diagonally toward the cantilevered front
        for (int u = u0 + 3; u <= u1 - 3; u += 6) {
            for (int v : new int[]{v0 + 5, v1}) f.box(u, 1, v, u, deck - 1, v, post);
            for (int i = 0; i < 5; i++) f.set(u, deck - 5 + i, v0 + 5 - i, beam);                           // brace
        }
        // stair tower under the box
        int su = u0 + L / 2 - 1;
        for (int y = 1; y < deck; y++) { f.set(su + (y % 4 < 2 ? 0 : 1), y, v0 + 6 + (y % 2), "minecraft:spruce_slab[type=bottom]"); }
        f.box(su - 1, 1, v0 + 5, su - 1, deck - 1, v0 + 8, GLASS);
        // glazed box with a timber grid
        f.box(u0, deck, v0, u1, deck, v1, plank);
        for (int u = u0; u <= u1; u++) for (int y = deck + 1; y <= deck + 6; y++) {
            boolean grid = (u - u0) % 3 == 0 || y == deck + 3 || y == deck + 6;
            for (int v : new int[]{v0, v1}) f.set(u, y, v, grid ? beam : GLASS);
        }
        for (int v = v0 + 1; v < v1; v++) for (int y = deck + 1; y <= deck + 6; y++) {
            boolean grid = (v - v0) % 3 == 0 || y == deck + 3 || y == deck + 6;
            f.set(u0, y, v, grid ? beam : GLASS); f.set(u1, y, v, grid ? beam : GLASS);
        }
        f.box(u0, deck + 7, v0, u1, deck + 7, v1, plank);                                              // roof deck
        for (int u = u0 + 2; u < u1; u += 4) f.set(u, deck + 6, (v0 + v1) / 2, WARM);
        Parts.line(f, "minecraft:glass_pane", true, u0, u1, v0, deck + 8);
        Parts.line(f, "minecraft:glass_pane", true, u0, u1, v1, deck + 8);
        Parts.line(f, "minecraft:glass_pane", false, v0 + 1, v1 - 1, u0, deck + 8);
        Parts.line(f, "minecraft:glass_pane", false, v0 + 1, v1 - 1, u1, deck + 8);
        // slatted canopy on slender posts, overhanging far beyond the deck
        int cy = deck + 12, oh = 4;
        for (int u = u0 + 2; u <= u1 - 2; u += 6) for (int v : new int[]{v0 + 2, v1 - 2}) f.box(u, deck + 8, v, u, cy - 1, v, "minecraft:spruce_fence");
        for (int u = u0 - oh; u <= u1 + oh; u++) for (int v = v0 - oh; v <= v1 + oh; v++) {
            boolean rim = u == u0 - oh || u == u1 + oh || v == v0 - oh || v == v1 + oh;
            if (rim) f.set(u, cy, v, beam);
            else if ((u & 1) == 0) f.set(u, cy, v, "minecraft:spruce_slab[type=top]");
        }
        f.box(u0 - oh, cy + 1, v0 - oh, u1 + oh, cy + 1, v0 - oh, "minecraft:dark_oak_slab[type=bottom]");
        f.box(u0 - oh, cy + 1, v1 + oh, u1 + oh, cy + 1, v1 + oh, "minecraft:dark_oak_slab[type=bottom]");
        Parts.tree(o, f.x(u0 - 2, v1 + 2), lot.y, f.z(u0 - 2, v1 + 2), r, "maple");
        Parts.tree(o, f.x(u1 + 2, v1 + 1), lot.y, f.z(u1 + 2, v1 + 1), r, "oak");
        Parts.tree(o, f.x(u0 + 4, 1), lot.y, f.z(u0 + 4, 1), r, "maple");
        f.npc(u0 + 6, deck + 8, (v0 + v1) / 2, "resident"); f.npc(u0 + 8, 1, 2, "resident");
    }
}
