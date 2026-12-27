package com.henima.amancity.core;

/** High-rise towers described by a shape function instead of boxes: twisting, tapering, stacked, bundled, crescent, portal
 *  and twin towers, terraced towers with hanging gardens. Every storey is reachable (stairs and lift) and furnished. */
public final class Sky {
    private Sky() {}
    interface Shape { double d(double p, double q, int y); }     // > 0 inside; roughly the distance to the facade
    public static final String[] SHAPES = {"twist", "shard", "gherkin", "stack", "bundle", "portal", "twin", "sail", "terrace", "notch", "hex", "wave"};
    /** frame, glass, second glass, accent */
    static final String[][] PAL = {
            {"smooth_quartz", "light_blue_stained_glass", "cyan_stained_glass", "white_concrete"}, {"white_concrete", "cyan_stained_glass", "light_blue_stained_glass", "light_gray_concrete"},
            {"light_gray_concrete", "blue_stained_glass", "light_blue_stained_glass", "white_concrete"}, {"gray_concrete", "light_blue_stained_glass", "gray_stained_glass", "orange_terracotta"},
            {"black_concrete", "brown_stained_glass", "orange_stained_glass", "waxed_cut_copper"}, {"waxed_exposed_cut_copper", "black_stained_glass", "brown_stained_glass", "waxed_cut_copper"},
            {"polished_deepslate", "cyan_stained_glass", "blue_stained_glass", "smooth_quartz"}, {"smooth_sandstone", "light_gray_stained_glass", "brown_stained_glass", "white_terracotta"},
            {"white_terracotta", "green_stained_glass", "cyan_stained_glass", "stripped_spruce_wood"}, {"iron_block", "light_blue_stained_glass", "white_stained_glass", "light_blue_concrete"},
            {"calcite", "gray_stained_glass", "black_stained_glass", "red_concrete"}, {"waxed_oxidized_cut_copper", "light_gray_stained_glass", "green_stained_glass", "smooth_quartz"},
            {"smooth_quartz", "black_stained_glass", "gray_stained_glass", "yellow_concrete"}, {"light_gray_concrete", "white_stained_glass", "light_blue_stained_glass", "blue_concrete"}};
    static final int LOBBY = 6, FH = 4;

    static Shape shape(String kind, double a, double b, int h, Rand r) {
        double m = Math.min(a, b);
        switch (kind) {
            case "twist": { double T = r.range(55, 110) * Math.PI / 180 * (r.chance(.5) ? 1 : -1), s = m * .86;
                return (p, q, y) -> { double t = T * y / h, c = Math.cos(t), n = Math.sin(t), x = p * c + q * n, z = -p * n + q * c; x *= x; z *= z; return s - Math.pow(x * x + z * z, .25); }; }
            case "shard": return (p, q, y) -> { double k = 1 - .80 * Math.pow(y / (double) h, 1.2); p = Math.abs(p); q = Math.abs(q); return Math.min(Math.min(a * k - p, b * k - q), ((a + b) * k * .80 - p - q) * .7); };
            case "gherkin": return (p, q, y) -> { double t = y / (double) h, e = t < .38 ? .80 + .20 * Math.sin(t / .38 * Math.PI / 2) : Math.pow(Math.max(0, 1 - Math.pow((t - .38) / .63, 2.6)), .55); return m * e - Math.hypot(p, q); };
            case "stack": { int n = 9; double[] ox = new double[n], oz = new double[n]; int seg = r.range(5, 7) * FH;
                for (int i = 0; i < n; i++) { ox[i] = r.range(-3, 3); oz[i] = r.range(-3, 3); }
                return (p, q, y) -> { int i = y < LOBBY ? 0 : Math.min(n - 1, (y - LOBBY) / seg); boolean neck = y >= LOBBY && (y - LOBBY) % seg >= seg - FH; double c = neck ? 6 : 3; return Math.min(a - c - Math.abs(p - ox[i]), b - c - Math.abs(q - oz[i])); }; }
            case "bundle": { double[] H = new double[9]; for (int i = 0; i < 9; i++) H[i] = i == 4 ? 1 : LOBBY / (double) h + (r.range(35, 92) / 100.0) * (1 - LOBBY / (double) h);
                for (int i = 0; i < 9; i++) H[i] = LOBBY + Math.round((H[i] * h - LOBBY) / FH) * FH;
                return (p, q, y) -> { double best = -9; for (int i = 0; i < 9; i++) { if (y > H[i]) continue; double cp = (i % 3 - 1) * a * 2 / 3, cq = (i / 3 - 1) * b * 2 / 3; best = Math.max(best, Math.min(a / 3 + .5 - Math.abs(p - cp), b / 3 + .5 - Math.abs(q - cq))); }
                    if (best > 0) { double e = Math.min(a - Math.abs(p), b - Math.abs(q)); boolean all = true; for (int i = 0; i < 9; i++) all &= y <= H[i]; if (all) return e; } return best; }; }
            case "portal": { int y0 = LOBBY + (int) ((h * .74 - LOBBY) / FH) * FH, y1 = LOBBY + (int) ((h * .90 - LOBBY) / FH) * FH;
                return (p, q, y) -> { double k = 1 - .30 * Math.pow(y / (double) h, 2), ap = Math.abs(p), e = Math.min(a - ap, b * k - Math.abs(q)); if (y > y0 && y <= y1) e = Math.min(e, ap - a * .42); return e; }; }
            case "twin": { int y0 = LOBBY + (int) ((h * .52 - LOBBY) / FH) * FH;
                return (p, q, y) -> { double ap = Math.abs(p), hh = p < 0 ? h : h * .88, t = y > hh ? -9 : Math.min(Math.min(ap - a * .30, a - ap), b * .72 - Math.abs(q));
                    if (y <= LOBBY + 2 * FH) t = Math.max(t, Math.min(a - ap, b - Math.abs(q)));
                    if (y >= y0 && y <= y0 + 2 * FH) t = Math.max(t, Math.min(a * .5 - ap, b * .30 - Math.abs(q))); return t; }; }
            case "sail": return (p, q, y) -> { double w = p / a, front = -b + b * .9 * w * w, cut = h * (1 - .32 * (w + 1) / 2); if (y > cut) return Math.min(-.2, (cut - y) * .5); return Math.min(Math.min(a - Math.abs(p), b - q), (q - front) * .85); };
            case "terrace": { int st = Math.max(3, (h - LOBBY) / FH / 6);
                return (p, q, y) -> { int k = y < LOBBY ? 0 : (y - LOBBY - 1) / (st * FH); if (y <= LOBBY) k = 0; double cut = Math.min(k, 6) * a * .20; return Math.min(Math.min((k % 2 == 0 ? a - cut * .55 : a - cut * .45) - p, p + a - cut * .5), Math.min(b - Math.abs(q), q + b - cut * .35)); }; }
            case "notch": { int seg = r.range(4, 6) * FH; int sh = r.nextInt(4);
                return (p, q, y) -> { double e = Math.min(a - Math.abs(p), b - Math.abs(q)); if (y > LOBBY + seg) { int i = (y - LOBBY - 1) / seg, c = (i * 3 + sh) & 3; if ((y - LOBBY - 1) % seg < 2 * FH) { double cp = (c & 1) == 0 ? p : -p, cq = (c & 2) == 0 ? q : -q; e = Math.min(e, Math.max(a * .35 - cp, b * .35 - cq)); } } return e; }; }
            case "hex": return (p, q, y) -> { double k = y > h * .82 ? .82 : 1; p = Math.abs(p); q = Math.abs(q); return Math.min(m * k * .92 - q, (m * k * .92 - (p * .866 + q * .5))); };
            // ---- forms for lots of 90 blocks and more, used by the megacity
            case "flare": return (p, q, y) -> { double t = Math.max(0, y - 11) / (double) h, k = .27 + .73 * Math.exp(-t * 7.5), w = m * (t > .93 ? k * Math.max(.05, (1 - t) / .07 * .6 + .4) : k); double an = Math.atan2(q, p); return w * (1 - .09 * Math.pow(Math.sin(an * 4), 2)) - Math.hypot(p, q); };      // the great axis: a mountain that becomes a needle
            case "vase": return (p, q, y) -> { double t = y / (double) h, k = .80 + .20 * Math.pow(Math.abs(t - .60) / .60, 1.7); p = Math.abs(p); q = Math.abs(q); return Math.min(Math.min(a * k - p, b * k - q), (a * k * 1.72 - p - q) * .7); };
            case "empire": return (p, q, y) -> { double t = y / (double) h, k = t < .10 ? 1 : t < .26 ? .84 : t < .62 ? .62 : t < .80 ? .50 : t < .92 ? .36 : .24; p = Math.abs(p); q = Math.abs(q); double e = Math.min(a * k - p, b * k * .92 - q); return t > .10 && t < .80 ? Math.min(e, Math.max(a * k - 5 - p, b * k * .92 - 5 - q)) : e; };
            case "pagodas": { int seg = Math.max(8, h / 9 / FH) * FH; return (p, q, y) -> { double t = Math.max(0, y - 11) / (double) h, w = t < .18 ? 1 - .30 * t / .18 : .60 + .16 * (((y - (int) (.18 * h)) % seg) / (double) seg); p = Math.abs(p); q = Math.abs(q); return Math.min(Math.min(a * w - p, b * w - q), (a * w * 1.80 - p - q) * .7); }; }
            case "arch": { int y0 = LOBBY + (int) ((h * .70 - LOBBY) / FH) * FH; return (p, q, y) -> { double ap = Math.abs(p), t = y / (double) h, e = Math.min(a * (1 - .12 * t) - ap, b * (.80 - .25 * t) - Math.abs(q)); if (y <= y0) { double g = a * .50 * Math.sqrt(Math.max(0, 1 - Math.pow(y / (double) y0, 2.4))); e = Math.min(e, ap - g); } return e; }; }
            case "loop": { int y0 = LOBBY + (int) ((h * .66 - LOBBY) / FH) * FH, y1 = LOBBY + (int) ((h * .16 - LOBBY) / FH) * FH; return (p, q, y) -> { double lean = 10.0 * y / h, w = a * .36, e1 = Math.min(w - Math.abs(p + a - w - lean), w - Math.abs(q + b - w - lean)), e2 = Math.min(w - Math.abs(p - a + w + lean), w - Math.abs(q - b + w + lean)), e = Math.max(e1, e2);
                    if (y > y0) e = Math.max(e, Math.max(Math.min(Math.min(a - lean - p, p + a - lean), w * .9 - Math.abs(q + b - w - lean)), Math.min(w * .9 - Math.abs(p - a + w + lean), Math.min(b - lean - q, q + b - lean)))); if (y <= y1) e = Math.max(e, Math.max(Math.min(a - Math.abs(p), w * .9 - Math.abs(q - b + w)), Math.min(w * .9 - Math.abs(p + a - w), b - Math.abs(q)))); return e; }; }
            case "drum": { int st = 9 * FH; return (p, q, y) -> { double d = Math.hypot(p, q), k = 1 - .18 * y / h, e = m * k - d; if (y > LOBBY + 2 * FH) { e = Math.min(e, Math.max(d - m * .40, Math.max(9 - Math.max(Math.abs(p), Math.abs(q)), 3.4 - Math.min(Math.abs(p), Math.abs(q))))); int i = (y - LOBBY - 1) / st; double an = Math.atan2(q, p) + i * .9; if ((y - LOBBY - 1) % st < 3 * FH && Math.cos(an) > .80 && d > m * .40) e = Math.min(e, m * k * .62 - d); } return e; }; }
            case "ziggurat": { int st = Math.max(6, (h - LOBBY) / FH / 9) * FH; return (p, q, y) -> { int i = y <= LOBBY ? 0 : Math.min(9, (y - LOBBY - 1) / st); double k = 1 - i * .088; return Math.min(a * k - Math.abs(p), b * k - Math.abs(q)); }; }
            default: { double ph = r.d() * 6.28;                    // wave: balcony edges that ripple up the facade
                return (p, q, y) -> { int fl = y < LOBBY ? 0 : (y - LOBBY) / FH; double e1 = 2.2 * Math.sin(p * .22 + fl * .35 + ph), e2 = 2.2 * Math.sin(q * .22 - fl * .35 + ph); return Math.min(a - 2.4 + e2 - Math.abs(p), b - 2.4 + e1 - Math.abs(q)); }; }
        }
    }

    public static final String[] GIANTS = {"vase", "empire", "pagodas", "arch", "loop", "drum", "ziggurat", "twist", "shard", "gherkin", "bundle", "stack", "twin", "notch"};
    public static void tower(Out o, Lot lot, Rand r, int h, String kind, String crown) {
        Frame f = new Frame(o, lot);
        int W = f.W, D = f.D;
        if (Math.min(W, D) < 17) { Towers.midrise(o, lot, r, Math.min(h / 4, 12), true, true); return; }
        if (kind == null) { kind = r.pick(SHAPES); if (Math.min(W, D) < 28) kind = r.pick("twist", "stack", "notch", "wave", "portal", "terrace", "shard"); }
        double cu = (W - 1) / 2.0, cv = (D - 1) / 2.0, a = W / 2.0 - 3, b = D / 2.0 - 3;
        final int H = LOBBY + Math.max(4, (h - LOBBY) / FH) * FH;              // the roof slab
        final String[] pal = PAL[r.nextInt(PAL.length)];
        final String fr = "minecraft:" + pal[0], g1 = "minecraft:" + pal[1], g2 = "minecraft:" + pal[2], ac = "minecraft:" + (pal[3].endsWith("_wood") ? pal[3] + "[axis=y]" : pal[3]);
        final Shape S = shape(kind, a, b, H, r);
        final int style = kind.equals("wave") ? 1 : r.nextInt(7), pitch = r.range(3, 4);
        final boolean led = r.chance(.45);
        final long seed = r.next();
        int zones = 2 + (H - LOBBY) / (FH * 9);
        final String[] use = new String[zones];
        for (int i = 0; i < zones; i++) use[i] = r.pick("office", "office", "home", "hotel", "office", "home");
        final int garden = r.chance(.5) ? r.range(6, 11) : 0;                   // every n-th floor is a sky garden
        // cores: wherever the plan is deep enough all the way up
        int run = LOBBY, cd = run + 4;
        int[][] cores = kind.equals("twin") ? new int[][]{{(int) Math.round(cu - a * .65 - 3), (int) Math.round(cv - cd / 2.0)}, {(int) Math.round(cu + a * .65 - 3), (int) Math.round(cv - cd / 2.0)}}
                : kind.equals("arch") ? new int[][]{{(int) Math.round(cu - a * .70 - 3), (int) Math.round(cv - cd / 2.0)}, {(int) Math.round(cu + a * .70 - 3), (int) Math.round(cv - cd / 2.0)}}
                : kind.equals("loop") ? new int[][]{{(int) Math.round(cu - a * .60 - 3), (int) Math.round(cv - b * .60 - cd / 2.0)}, {(int) Math.round(cu + a * .60 - 3), (int) Math.round(cv + b * .60 - cd / 2.0)}}
                : kind.equals("portal") ? new int[][]{{(int) Math.round(cu - a * .71 - 3), (int) Math.round(cv - cd / 2.0)}} : new int[][]{{(int) Math.round(cu - 3), (int) Math.round(cv - cd / 2.0) + (kind.equals("sail") ? (int) (b * .25) : 0)}};
        int[][] ys = new int[cores.length][];
        for (int c = 0; c < cores.length; c++) {
            int top = 0;
            for (int y = 0; y <= H; y = y == 0 ? LOBBY : y + FH) {
                boolean ok = true;
                for (int[] k : new int[][]{{0, -1}, {6, -1}, {0, cd - 1}, {6, cd - 1}}) ok &= S.d(cores[c][0] + k[0] - cu, cores[c][1] + k[1] - cv, Math.max(1, y)) > (y >= H ? .5 : 1.3);
                if (!ok) break;
                top = y;
            }
            int n = top == 0 ? 1 : 2 + (top - LOBBY) / FH;
            ys[c] = new int[n];
            for (int i = 1; i < n; i++) ys[c][i] = LOBBY + (i - 1) * FH;
        }
        final int[][] cor = cores; final double leg = kind.equals("arch") ? a * .70 : 0;
        // plaza around the tower: light paving with planting strips
        for (int x = Math.max(lot.x0, o.minX); x <= Math.min(lot.x1, o.maxX); x++) for (int z = Math.max(lot.z0, o.minZ); z <= Math.min(lot.z1, o.maxZ); z++) {
            int u = f.u(x, z), v = f.v(x, z);
            o.set(x, lot.y, z, (u % 5 == 0 || v % 5 == 0) ? "minecraft:light_gray_concrete" : "minecraft:smooth_stone");
        }
        for (int x = Math.max(lot.x0, o.minX); x <= Math.min(lot.x1, o.maxX); x++) for (int z = Math.max(lot.z0, o.minZ); z <= Math.min(lot.z1, o.maxZ); z++) {
            int u = f.u(x, z), v = f.v(x, z);
            double p = u - cu, q = v - cv;
            boolean below = true;
            for (int y = 1; y <= H + 1; y++) {
                boolean in = y <= H && S.d(p, q, y) > 0;
                if (!in) {
                    if (below && y > 1) roof(f, u, y - 1, v, p, q, S, y - 1 >= H - 1, seed, fr, H);
                    below = false;
                    continue;
                }
                boolean e1 = S.d(p + 1, q, y) <= 0, e2 = S.d(p - 1, q, y) <= 0, e3 = S.d(p, q + 1, y) <= 0, e4 = S.d(p, q - 1, y) <= 0, edge = e1 || e2 || e3 || e4;
                boolean slab = y == LOBBY || y > LOBBY && (y - LOBBY) % FH == 0;
                int fl = y < LOBBY ? 0 : 1 + (y - LOBBY) / FH;
                if (!below && y > 1 && !slab && !edge) { o.set(x, lot.y + y, z, fr); below = true; continue; }   // underside of an overhang
                below = true;
                if (!edge) {
                    if (slab) {
                        boolean lit = Math.floorMod(u - 2, 5) == 0 && Math.floorMod(v - 2, 5) == 0;
                        String us = use[Math.min(zones - 1, fl / 10)];
                        long hh = Rand.hash(seed, fl - 1, Math.floorDiv(u, 15), Math.floorDiv(v, 15));
                        o.set(x, lot.y + y, z, lit && (y == LOBBY || Math.floorMod(hh, 100) < 78) ? (us.equals("office") ? "minecraft:sea_lantern" : "minecraft:shroomlight") : floorMat(us));
                    }
                    continue;
                }
                int al = (e3 || e4) ? u : v; boolean corner = (e1 || e2) && (e3 || e4);
                if (y <= 3 && (e3 || e4) && (Math.abs(p) <= 1.6 || leg > 0 && Math.abs(Math.abs(p) - leg) <= 1.6)) continue;                                   // open entrances, front and back
                String s;
                if (y < LOBBY) s = corner || Math.floorMod(al, pitch * 2) == 0 ? fr : "minecraft:glass";
                else if (y == LOBBY) s = ac;
                else {
                    int fy = (y - LOBBY) % FH;
                    switch (style) {
                        case 0: s = Math.floorMod(al, pitch) == 0 ? fr : slab ? g2 : g1; break;                  // vertical fins
                        case 1: s = slab ? fr : fy == 1 && !kindIs(kind, "wave") ? g2 : g1; break;               // floor bands
                        case 2: s = slab || Math.floorMod(al, pitch) == 0 ? fr : g1; break;                      // grid
                        case 3: s = Math.floorMod(al + y, 12) == 0 || Math.floorMod(al - y, 12) == 0 ? fr : slab ? g2 : g1; break;   // diagrid
                        case 4: s = slab ? fr : Math.floorMod(Rand.hash(seed, Math.floorDiv(al, 2), fl), 100) < 34 ? (Math.floorMod(Rand.hash(seed, Math.floorDiv(al, 2), fl, 3), 4) == 0 ? ac : fr) : g1; break;   // shifting panels
                        case 5: s = corner ? fr : slab ? g2 : Math.floorMod(fl, 9) == 0 ? ac : g1; break;            // curtain wall with belt floors
                        default: s = slab ? fr : fy == 1 && Math.floorMod(Rand.hash(seed, Math.floorDiv(al, 3), fl), 5) < 3 ? Parts.leaves(Math.floorMod(al + fl, 3) == 0 ? "flowering_azalea" : "azalea") : Math.floorMod(al, 6) == 0 ? fr : g1;   // planted facade
                    }
                    if (led && (corner && kindIs(kind, "twist") || Math.floorMod(al - (int) Math.round(e3 || e4 ? cu : cv), 1000) == 0) && y % 3 != 0) s = "minecraft:sea_lantern";
                    if (led && y >= H - 2) s = "minecraft:sea_lantern";
                }
                o.set(x, lot.y + y, z, s);
            }
        }
        // rooms
        for (int fl = 0, y = 0; y < H; fl++, y = y == 0 ? LOBBY : y + FH) {
            final int yy = y + 1; String us = y == 0 ? "lobby" : garden > 0 && fl % garden == 0 ? "garden" : y + FH >= H ? "restaurant" : use[Math.min(zones - 1, fl / 10)];
            Interior.Room clear = (u, v) -> {
                for (int[] c : cor) if (u >= c[0] - 1 && u <= c[0] + 7 && v >= c[1] - 3 && v <= c[1] + cd + 1) return false;
                if (yy == 1 && Math.abs(u - cu) <= 2.6) return false;
                return S.d(u - cu, v - cv, yy) > 2 && S.d(u - cu, v - cv, yy + 2) > 1 && (yy == 1 || S.d(u - cu, v - cv, yy - 1) > 1);
            };
            if (us.equals("home") || us.equals("hotel")) {
                int[][] box = new int[cor.length][]; for (int c = 0; c < cor.length; c++) box[c] = new int[]{cor[c][0], cor[c][1], cor[c][0] + Interior.CW - 1, cor[c][1] + cd - 1};
                Interior.Room in = (u, v) -> { for (int k = 0; k < 3; k += 2) for (int e = 0; e < 4; e++) if (S.d(u - cu + (e == 0 ? 1 : e == 1 ? -1 : 0), v - cv + (e == 2 ? 1 : e == 3 ? -1 : 0), yy + k) <= 0) return false; return true; };
                Rooms.storey(f, 2, 2, W - 3, D - 3, box, y, FH - 1, us.equals("hotel") ? 8 : 10, Rand.hash(seed, 5, fl), in, (u, v) -> in.in(u, v) && S.d(u - cu, v - cv, yy - 1) > 1);
            } else Interior.fit(f, 2, 2, W - 3, D - 3, y, y == 0 ? LOBBY - 1 : FH - 1, us, Rand.hash(seed, 5, fl), clear);
        }
        for (int c = 0; c < cores.length; c++) {
            boolean roofed = ys[c][ys[c].length - 1] == H || S.d(cores[c][0] - cu, cores[c][1] - cv, ys[c][ys[c].length - 1] + 1) <= 0;
            Interior.core(f, cores[c][0], cores[c][1], ys[c], run, r.pick("minecraft:polished_andesite", "minecraft:light_gray_concrete", "minecraft:smooth_quartz"), roofed);
        }
        f.npc((int) cu + 3, 1, 4, "office"); f.npc((int) cu - 3, 1, 5, "office");
        if (r.chance(.6)) f.npc((int) cu + 6, 1, 1, "resident");
        // crown
        int ci = (int) Math.round(cu), cj = (int) Math.round(cv);
        if (kind.equals("shard") || kind.equals("gherkin") || kind.equals("twist") || kind.equals("hex") || kind.equals("bundle") || kind.equals("vase") || kind.equals("empire") || kind.equals("pagodas")) {
            int sp = (kind.equals("shard") ? 26 : 14) + (h > 300 ? h / 14 : 0);
            for (int i = 1; i <= sp; i++) f.set(ci + 3, H + i, cj, i < sp / 2 ? "minecraft:iron_block" : i == sp ? "minecraft:redstone_block" : "minecraft:iron_bars");
        } else if (crown.equals("pagoda") && (kind.equals("stack") || kind.equals("notch") || kind.equals("wave"))) Towers.pagodaCrown(f, ci, cj, (int) Math.min(a, b) - 6, H + 5, r);
        for (int[] t : new int[][]{{1, 1}, {W - 2, 1}, {1, D - 2}, {W - 2, D - 2}}) { f.set(t[0], 0, t[1], "minecraft:grass_block"); Parts.tree(o, f.x(t[0], t[1]), lot.y, f.z(t[0], t[1]), r, "small"); }
    }
    private static boolean kindIs(String a, String b) { return a.equals(b); }
    static String floorMat(String use) { return use.equals("office") ? "minecraft:light_gray_concrete" : use.equals("home") ? "minecraft:spruce_planks" : "minecraft:smooth_quartz"; }

    /** what lies on an exposed deck at height y: parapet, garden terrace or plant */
    private static void roof(Frame f, int u, int y, int v, double p, double q, Shape S, boolean main, long seed, String fr, int H) {
        boolean rim = S.d(p + 1, q, y) <= 0 || S.d(p - 1, q, y) <= 0 || S.d(p, q + 1, y) <= 0 || S.d(p, q - 1, y) <= 0;
        f.set(u, y, v, fr);
        long k = Rand.hash(seed, u, v, y);
        if (rim) { f.set(u, y + 1, v, "minecraft:smooth_quartz_slab[type=bottom]"); return; }
        double d = S.d(p, q, y);
        if (main) { if (Math.floorMod(Math.floorDiv(u, 4) * 7 + Math.floorDiv(v, 4) * 3, 11) == 0 && d > 3) f.set(u, y + 1, v, "minecraft:light_gray_concrete"); return; }
        if (d < 1.2) return;
        f.set(u, y, v, "minecraft:grass_block");
        if (S.d(p, q, y + 1) > -1.6) { f.set(u, y, v, "minecraft:smooth_stone"); return; }
        if (Math.floorMod(k, 10) < 5) f.set(u, y + 1, v, new String[]{Parts.leaves("azalea"), Parts.leaves("oak"), "minecraft:azalea", "minecraft:oxeye_daisy", "minecraft:fern"}[(int) Math.floorMod(k >> 8, 5)]);
    }
}
