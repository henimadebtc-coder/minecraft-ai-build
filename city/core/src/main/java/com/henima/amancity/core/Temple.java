package com.henima.amancity.core;

/** Asakusa Senso-ji: Kaminarimon gate with the giant red lantern, the Nakamise shopping street,
 *  the two-storey Hozomon, incense burner, five-storey pagoda and the great main hall. Also reusable
 *  pieces: Buddhist gate, pagoda. Lot: about 100 x 156, front (street) = the approach. */
public final class Temple {
    private Temple() {}
    static final String RED = "minecraft:red_concrete", WHITE = "minecraft:white_concrete", WOOD = "minecraft:dark_oak_planks";
    static final String STONE = "minecraft:polished_andesite", PAVE = "minecraft:smooth_stone", WARM = "minecraft:shroomlight";

    /** Buddhist gate: pillars, side bays with guardian figures, one or two storeys, hipped tile roof(s), big lantern */
    public static void gate(Frame f, int cu, int v0, int hw, int dep, boolean twoStory, String roof, Rand r) {
        int u0 = cu - hw, u1 = cu + hw, v1 = v0 + dep - 1, ph = 8;
        f.box(u0 - 1, 0, v0 - 1, u1 + 1, 0, v1 + 1, STONE);
        int[] cols = {u0, cu - 3, cu + 3, u1};
        for (int u : cols) for (int v : new int[]{v0, (v0 + v1) / 2, v1}) f.box(u, 1, v, u, ph, v, RED);
        // side bays: lattice front and back, guardian figures inside
        for (int side = -1; side <= 1; side += 2) {
            int a = side < 0 ? u0 + 1 : cu + 4, b = side < 0 ? cu - 4 : u1 - 1;
            for (int u = a; u <= b; u++) {
                for (int y = 1; y <= 5; y++) { f.set(u, y, v0, "minecraft:spruce_fence"); f.set(u, y, v1, "minecraft:spruce_fence"); }
                f.box(u, 6, v0, u, ph, v0, WHITE); f.box(u, 6, v1, u, ph, v1, WHITE);
            }
            int gu = (a + b) / 2, gv = (v0 + v1) / 2;
            f.box(gu, 1, gv, gu, 3, gv, side < 0 ? "minecraft:green_concrete" : "minecraft:red_terracotta");
            f.set(gu, 4, gv, "minecraft:gold_block");
            f.set(gu - 1, 3, gv, side < 0 ? "minecraft:green_concrete" : "minecraft:red_terracotta");
            f.set(gu + 1, 3, gv, side < 0 ? "minecraft:green_concrete" : "minecraft:red_terracotta");
            for (int v = v0 + 1; v < v1; v++) { f.box(a - 1 + (side < 0 ? 0 : 0), 1, v, a - 1, ph, v, side < 0 ? WHITE : RED); }
        }
        // beams and bracket course
        for (int u = u0; u <= u1; u++) { f.set(u, ph, v0, RED); f.set(u, ph, v1, RED); f.set(u, ph + 1, v0 - 1, WOOD); f.set(u, ph + 1, v1 + 1, WOOD); }
        for (int v = v0; v <= v1; v++) { f.set(u0, ph, v, RED); f.set(u1, ph, v, RED); f.set(u0 - 1, ph + 1, v, WOOD); f.set(u1 + 1, ph + 1, v, WOOD); }
        f.box(u0, ph + 1, v0, u1, ph + 1, v1, WOOD);
        Parts.bigLantern(f.o, f.x(cu, (v0 + v1) / 2), f.y0 + ph - 5, f.z(cu, (v0 + v1) / 2));
        int top;
        if (twoStory) {
            Parts.tileHip(f, u0 - 3, v0 - 3, u1 + 3, v1 + 3, ph + 2, roof);
            int y2 = ph + 4;
            for (int y = y2; y <= y2 + 6; y++) for (int u = u0 + 1; u <= u1 - 1; u++) for (int v = v0 + 1; v <= v1 - 1; v++) {
                boolean edge = u == u0 + 1 || u == u1 - 1 || v == v0 + 1 || v == v1 - 1;
                if (!edge) { f.set(u, y, v, Parts.AIR); continue; }
                boolean post = (u - u0) % 4 == 1 || v == v0 + 1 && (u == u0 + 1 || u == u1 - 1);
                f.set(u, y, v, post || y == y2 + 6 || y == y2 ? RED : y == y2 + 3 ? WOOD : "minecraft:white_terracotta");
            }
            Parts.line(f, "minecraft:spruce_fence", true, u0, u1, v0, y2);
            Parts.line(f, "minecraft:spruce_fence", true, u0, u1, v1, y2);
            f.box(u0, y2 - 1, v0, u1, y2 - 1, v1, WOOD);
            f.box(u0, y2 + 7, v0, u1, y2 + 7, v1, WOOD);
            top = Parts.tileHip(f, u0 - 3, v0 - 3, u1 + 3, v1 + 3, y2 + 8, roof);
        } else {
            top = Parts.tileHip(f, u0 - 3, v0 - 3, u1 + 3, v1 + 3, ph + 2, roof);
        }
        f.set(cu, top, (v0 + v1) / 2, "minecraft:gold_block");
    }

    /** n-storey pagoda centred at (cu, cv), base half-size s */
    public static void pagoda(Frame f, int cu, int cv, int s, int tiers, String roof) {
        f.box(cu - s - 2, 0, cv - s - 2, cu + s + 2, 1, cv + s + 2, "minecraft:stone_bricks");
        int y = 2;
        for (int t = 0; t < tiers; t++) {
            int h = s - t / 2;
            int wy = t == 0 ? 5 : 3;
            for (int k = 0; k < wy; k++) for (int u = cu - h; u <= cu + h; u++) for (int v = cv - h; v <= cv + h; v++) {
                boolean edge = Math.abs(u - cu) == h || Math.abs(v - cv) == h;
                if (!edge) continue;
                boolean corner = Math.abs(u - cu) == h && Math.abs(v - cv) == h, mid = u == cu || v == cv;
                f.set(u, y + k, v, corner ? RED : mid && k < 2 ? "minecraft:red_terracotta" : k == wy - 1 ? RED : WHITE);
            }
            f.box(cu - h + 1, y, cv - h + 1, cu + h - 1, y + wy - 1, cv + h - 1, WOOD);
            int ry = y + wy;
            f.box(cu - h - 1, ry, cv - h - 1, cu + h + 1, ry, cv + h + 1, WOOD);              // bracket course
            int top = Parts.tileHip(f, cu - h - 3, cv - h - 3, cu + h + 3, cv + h + 3, ry + 1, roof);
            y = top - 1;
        }
        // sorin spire with nine rings
        for (int k = 0; k < 12; k++) f.set(cu, y + k, cv, k % 2 == 1 && k < 10 ? "minecraft:gold_block" : "minecraft:iron_bars");
        f.set(cu, y + 12, cv, "minecraft:lightning_rod");
    }

    /** one row of Nakamise shops along v (street on the `streetSide` of the row) */
    static void shopRow(Frame f, int ua, int ub, int va, int vb, boolean streetRight, Rand r) {
        int us = streetRight ? ub : ua;              // shop front column
        Dir towardWall = f.dir(streetRight ? Frame.LEFT : Frame.RIGHT);
        String[] goods = {"minecraft:barrel[facing=up]", "minecraft:red_wool", "minecraft:white_wool", "minecraft:yellow_wool", "minecraft:pink_wool",
                "minecraft:bookshelf", "minecraft:hay_block", "minecraft:pumpkin", "minecraft:melon", "minecraft:light_blue_wool", "minecraft:cyan_terracotta"};
        for (int v = va; v <= vb; v++) {
            boolean post = (v - va) % 5 == 0 || v == vb;
            for (int u = ua; u <= ub; u++) {
                boolean front = u == us, back = u == (streetRight ? ua : ub), end = v == va || v == vb;
                for (int y = 1; y <= 8; y++) {
                    String s;
                    if (front) s = post ? RED : y <= 4 ? Parts.AIR : y == 5 ? RED : y == 8 ? RED : (y == 6 || y == 7) && (v - va) % 5 == 2 ? "minecraft:glass" : WHITE;
                    else if (back || end) s = y == 5 || y == 8 ? RED : WHITE;
                    else s = y == 5 ? WOOD : y == 4 ? (((u + v) & 3) == 0 ? WARM : WOOD) : Parts.AIR;
                    f.set(u, y, v, s);
                }
            }
            if (!post) {
                int uc = streetRight ? us - 1 : us + 1, ug = streetRight ? us - 3 : us + 3;
                f.set(uc, 1, v, "minecraft:spruce_slab[type=top]");
                f.set(ug, 1, v, goods[r.nextInt(goods.length)]);
                f.set(ug, 2, v, goods[r.nextInt(goods.length)]);
                if ((v - va) % 5 == 2) f.set(streetRight ? us + 1 : us - 1, 4, v, "yuushya:oriental_lantern|minecraft:lantern[hanging=true]");
                if ((v - va) % 10 == 3) f.set(streetRight ? us + 1 : us - 1, 7, v, Parts.hanzi(r.nextInt(16), towardWall));
            }
            f.set(streetRight ? us + 1 : us - 1, 5, v, "minecraft:deepslate_tile_slab[type=bottom]");
            if ((v - va) % 5 == 2) f.npc(streetRight ? us - 2 : us + 2, 1, v, (v - va) % 15 == 2 ? "chef" : "shopkeeper");
        }
        Parts.tileGable(f, ua, ub, va, vb, 9, false, "dark", 1, WHITE);
    }

    public static void sensoji(Out o, Lot lot, Rand r) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D, cu = W / 2;
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) if (f.touches(u, v, u, v))
            f.set(u, 0, v, Math.abs(u - cu) <= 3 ? "minecraft:stone_bricks" : ((u + v) % 9 == 0 ? "minecraft:andesite" : PAVE));
        int kv = 3, hzv = (int) (D * 0.5), hondoV = D - 40;
        // green belt around the grounds
        for (int u = 0; u < W; u++) for (int v = 0; v < D; v++) {
            boolean belt = u < 5 || u >= W - 5 || (v > hzv + 8 && (u < 12 || u >= W - 12)) || v >= D - 3;
            if (belt && f.touches(u, v, u, v)) f.set(u, 0, v, ((u * 7 + v * 3) % 5 == 0) ? "minecraft:moss_block" : "minecraft:grass_block");
        }
        for (int v = 8; v < D - 4; v += 9) for (int u : new int[]{2, W - 3}) Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, r.pick("pine", "cherry", "maple", "ginkgo"));
        // Kaminarimon
        gate(f, cu, kv, 9, 7, false, "dark", r);
        // Nakamise shopping street: two rows of shops, cross alleys every 26
        int n0 = kv + 12, n1 = hzv - 6;
        for (int a = n0; a <= n1; a += 26) {
            int b = Math.min(n1, a + 22);
            if (b - a < 6) break;
            shopRow(f, cu - 12, cu - 4, a, b, true, new Rand(r.next()));
            shopRow(f, cu + 4, cu + 12, a, b, false, new Rand(r.next()));
        }
        // Hozomon (two storeys)
        gate(f, cu, hzv, 11, 9, true, "dark", r);
        // incense burner (jokoro) on the axis
        int iv = hzv + 20;
        f.box(cu - 2, 1, iv - 2, cu + 2, 1, iv + 2, "minecraft:polished_andesite");
        f.set(cu, 2, iv, "minecraft:cauldron");
        f.set(cu, 3, iv, "minecraft:campfire[lit=true]");
        for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) f.box(cu + p[0], 2, iv + p[1], cu + p[0], 5, iv + p[1], "minecraft:iron_bars");
        Parts.tileHip(f, cu - 3, iv - 3, cu + 3, iv + 3, 6, "dark");
        // stone lanterns along the axis
        for (int v = hzv + 12; v < hondoV - 6; v += 8) { Parts.stoneLantern(o, f.x(cu - 6, v), lot.y, f.z(cu - 6, v)); Parts.stoneLantern(o, f.x(cu + 6, v), lot.y, f.z(cu + 6, v)); }
        // five-storey pagoda to the west of the courtyard
        pagoda(f, cu - 30, hzv + 24, 5, 5, "dark");
        // bell house on the east
        int bu = cu + 30, bv = hzv + 22;
        f.box(bu - 4, 0, bv - 4, bu + 4, 3, bv + 4, "minecraft:stone_bricks");
        for (int[] p : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) f.box(bu + p[0], 4, bv + p[1], bu + p[0], 9, bv + p[1], RED);
        f.set(bu, 8, bv, "minecraft:bell[attachment=ceiling,facing=" + f.f(Frame.FRONT) + "]");
        f.box(bu - 3, 10, bv - 3, bu + 3, 10, bv + 3, WOOD);
        Parts.tileHip(f, bu - 6, bv - 6, bu + 6, bv + 6, 11, "dark");
        // main hall (Hondo) on a stone platform
        int hu0 = cu - 18, hu1 = cu + 18, hv0 = hondoV, hv1 = Math.min(D - 5, hondoV + 26);
        f.box(hu0, 1, hv0, hu1, 3, hv1, "minecraft:stone_bricks");
        for (int i = 0; i < 3; i++) for (int u = cu - 7; u <= cu + 7; u++) f.set(u, 1 + i, hv0 - 3 + i, "minecraft:stone_brick_stairs[facing=" + f.f(Frame.BACK) + "]");
        int b0 = hu0 + 2, b1 = hu1 - 2, c0 = hv0 + 2, c1 = hv1 - 1, py = 4, pt = 15;
        for (int u = b0; u <= b1; u++) for (int v = c0; v <= c1; v++) {
            boolean edge = u == b0 || u == b1 || v == c0 || v == c1;
            f.set(u, py - 1, v, "minecraft:spruce_planks");
            if (!edge) continue;
            boolean post = (u - b0) % 4 == 0 || (v - c0) % 4 == 0 && (u == b0 || u == b1);
            for (int y = py; y < pt; y++) {
                String s;
                if (post) s = RED;
                else if (v == c0) s = y < py + 7 ? (Math.abs(u - cu) <= 6 ? Parts.AIR : "minecraft:spruce_fence") : y == py + 7 ? RED : WHITE;
                else s = y == py + 7 ? RED : WHITE;
                f.set(u, y, v, s);
            }
        }
        // inner sanctum glow and lantern
        f.box(cu - 3, py, c1 - 3, cu + 3, py + 3, c1 - 1, "minecraft:gold_block");
        f.box(cu - 2, py + 4, c1 - 2, cu + 2, py + 4, c1 - 2, WARM);
        for (int u = b0 + 2; u < b1; u += 6) f.set(u, pt - 1, (c0 + c1) / 2, WARM);
        Parts.bigLantern(o, f.x(cu, c0 + 2), lot.y + py + 4, f.z(cu, c0 + 2));
        f.box(b0 - 1, pt, c0 - 1, b1 + 1, pt, c1 + 1, WOOD);
        f.box(b0 - 2, pt + 1, c0 - 2, b1 + 2, pt + 1, c1 + 2, WOOD);
        int top = Parts.tileHip(f, hu0 - 4, hv0 - 4, hu1 + 4, hv1 + 3, pt + 2, "dark");
        f.set(cu - 12, top, (hv0 + hv1) / 2, "minecraft:gold_block"); f.set(cu + 12, top, (hv0 + hv1) / 2, "minecraft:gold_block");
        f.npc(cu - 2, py, c1 - 6, "monk"); f.npc(cu + 2, py, c1 - 6, "monk"); f.npc(cu + 4, 1, iv + 3, "monk");
        f.npc(cu + 6, 1, kv + 9, "police");
        for (int k = 0; k < 8; k++) f.npc(cu + (k % 2 == 0 ? -1 : 1) * (1 + k % 3), 1, n0 + 6 + k * (n1 - n0) / 8, "resident");
        for (int k = 0; k < 4; k++) f.npc(cu + (k - 2) * 5, 1, iv - 6 + (k % 2) * 12, "resident");
        // trees: ginkgo and pines around the courtyard and behind the hall
        for (int i = 0; i < 14; i++) {
            int u = r.chance(0.5) ? r.range(2, cu - 20) : r.range(cu + 20, W - 3), v = r.range(hzv + 12, D - 4);
            if (Math.abs(u - (cu - 30)) < 9 && Math.abs(v - (hzv + 24)) < 9) continue;
            if (Math.abs(u - (cu + 30)) < 8 && Math.abs(v - (hzv + 22)) < 8) continue;
            if (u > hu0 - 5 && u < hu1 + 5 && v > hv0 - 6) continue;
            Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, r.pick("ginkgo", "pine", "maple", "cherry"));
        }
        for (int i = 0; i < 6; i++) {
            int u = r.chance(0.5) ? r.range(2, cu - 15) : r.range(cu + 15, W - 3), v = r.range(n0, n1);
            Parts.tree(o, f.x(u, v), lot.y, f.z(u, v), r, r.pick("cherry", "pine"));
        }
    }
}
