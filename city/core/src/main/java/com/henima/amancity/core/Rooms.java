package com.henima.amancity.core;

/** Homes people can live in: floor plans (living room with kitchen, bedrooms, bathroom, doors), stairs and furniture.
 *  Every piece stands against a wall or in the open and is only placed if all free floor in the room stays connected, so
 *  nobody is ever walled in by a wardrobe. A room is always planned as a whole and only the drawing is cut to the chunk. */
public final class Rooms {
    private Rooms() {}
    static final String AIR = Parts.AIR, TOP = "minecraft:smooth_quartz_slab[type=top]";
    static final String[] COL = {"white", "light_gray", "cyan", "brown", "light_blue", "gray", "red", "green", "orange", "blue", "yellow", "pink"};
    static final String[] WALLS = {"minecraft:white_terracotta", "minecraft:birch_planks", "minecraft:white_concrete", "minecraft:smooth_sandstone", "minecraft:light_gray_terracotta"};

    /** where a piece stands: a runs along the wall, b away from it (0 = at the wall) */
    static class Spot {
        final Room m; final int side, a0; final Dir back, along;
        Spot(Room m, int side, int a0) { this.m = m; this.side = side; this.a0 = a0; back = m.f.dir(side); along = m.f.dir(side == Frame.FRONT || side == Frame.BACK ? Frame.RIGHT : Frame.BACK); }
        int u(int a, int b) { return side == Frame.LEFT ? m.u0 + b : side == Frame.RIGHT ? m.u1 - b : m.u0 + a0 + a; }
        int v(int a, int b) { return side == Frame.FRONT ? m.v0 + b : side == Frame.BACK ? m.v1 - b : m.v0 + a0 + a; }
        void set(int a, int h, int b, String s) { m.f.set(u(a, b), m.y + h, v(a, b), s); }
    }
    interface Draw { void at(Spot s); }

    static final class Room {
        final Frame f; final int u0, v0, u1, v1, y, head; final Rand r; final boolean[][] used, keep;
        Room(Frame f, int u0, int v0, int u1, int v1, int y, int head, Rand r) { this.f = f; this.u0 = u0; this.v0 = v0; this.u1 = u1; this.v1 = v1; this.y = y; this.head = head; this.r = r; used = new boolean[Math.max(1, u1 - u0 + 1)][Math.max(1, v1 - v0 + 1)]; keep = new boolean[used.length][used[0].length]; }
        int w() { return u1 - u0 + 1; }
        int d() { return v1 - v0 + 1; }
        boolean in(int u, int v) { return u >= u0 && u <= u1 && v >= v0 && v <= v1; }
        boolean open(int u, int v) { return in(u, v) && !used[u - u0][v - v0] && !keep[u - u0][v - v0]; }
        void use(int u, int v) { if (in(u, v)) used[u - u0][v - v0] = true; }
        /** keep the way clear (in front of doors and stairs) */
        void keep(int u, int v) { if (in(u, v)) keep[u - u0][v - v0] = true; }
        /** a door in the wall cell (u, v): the cells beside it stay free */
        void door(int u, int v) { keep(u + 1, v); keep(u - 1, v); keep(u, v + 1); keep(u, v - 1); }
        private boolean connected() {
            int W = w(), D = d(), n = 0, s = -1; boolean[][] seen = new boolean[W][D]; int[] q = new int[W * D];
            for (int i = 0; i < W; i++) for (int j = 0; j < D; j++) if (!used[i][j]) { n++; if (s < 0) s = i * D + j; }
            if (n == 0) return false;
            int h = 0, t = 0; q[t++] = s; seen[s / D][s % D] = true;
            while (h < t) { int k = q[h++], i = k / D, j = k % D; for (int e = 0; e < 4; e++) { int a = i + (e == 0 ? 1 : e == 1 ? -1 : 0), b = j + (e == 2 ? 1 : e == 3 ? -1 : 0); if (a < 0 || b < 0 || a >= W || b >= D || used[a][b] || seen[a][b]) continue; seen[a][b] = true; q[t++] = a * D + b; } }
            return t == n;
        }
        private boolean take(Spot s, int w, int d, boolean front) {
            for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) if (!open(s.u(a, b), s.v(a, b))) return false;
            if (front) for (int a = 0; a < w; a++) { int u = s.u(a, d), v = s.v(a, d); if (!in(u, v) || used[u - u0][v - v0]) return false; }
            for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) use(s.u(a, b), s.v(a, b));
            if (connected()) { if (front) for (int a = 0; a < w; a++) keep(s.u(a, d), s.v(a, d)); return true; }
            for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) used[s.u(a, b) - u0][s.v(a, b) - v0] = false;
            return false;
        }
        /** a piece w wide and d deep against any wall; front = somebody must be able to stand before all of it */
        boolean wall(int w, int d, boolean front, Draw draw) {
            int s0 = r.nextInt(4), o0 = r.nextInt(97);
            for (int i = 0; i < 4; i++) {
                int side = (s0 + i) & 3, n = (side == Frame.FRONT || side == Frame.BACK ? w() : d()) - w + 1;
                for (int k = 0; k < n; k++) {
                    int a = k < 2 ? (((o0 + k) & 1) == 0 ? 0 : n - 1) : (o0 + k) % n;      // corners first
                    Spot s = new Spot(this, side, a);
                    if (take(s, w, d, front)) { draw.at(s); return true; }
                }
            }
            return false;
        }
        /** a piece in the open: w along the street, d deep */
        boolean floor(int w, int d, Draw draw) {
            int n = Math.max(0, (w() - w + 1)) * Math.max(0, d() - d + 1); if (n == 0) return false; int o0 = r.nextInt(n), nu = w() - w + 1;
            for (int k = 0; k < Math.min(n, 24); k++) {
                int j = (o0 + k * 7) % n, a = j % nu, b = j / nu; Spot s = new Spot(this, Frame.FRONT, a) { @Override int v(int aa, int bb) { return m.v0 + b + bb; } };
                if (take(s, w, d, false)) { draw.at(s); return true; }
            }
            return false;
        }
        void floorAll(String s) { f.box(u0, y, v0, u1, y, v1, s); }
        /** a lamp hanging in the middle, or set into a low ceiling */
        void light() { int u = (u0 + u1) / 2, v = (v0 + v1) / 2; if (head >= 4) { f.set(u, y + head, v, "minecraft:chain[axis=y]"); f.set(u, y + head - 1, v, "minecraft:lantern[hanging=true]"); } else if (head == 3) f.set(u, y + 3, v, "minecraft:lantern[hanging=true]"); else f.set(u, y + head + 1, v, "minecraft:shroomlight"); if (Math.max(w(), d()) > 9) { int a = w() > d() ? u0 + 1 : u, b = w() > d() ? v : v0 + 1; f.set(a, y + head, b, "minecraft:lantern[hanging=true]"); a = w() > d() ? u1 - 1 : u; b = w() > d() ? v : v1 - 1; f.set(a, y + head, b, "minecraft:lantern[hanging=true]"); } }
    }

    // ------------------------------------------------------------------ furniture
    static void bed(Room m, String c, boolean dbl) {
        if (dbl && m.wall(4, 2, false, s -> { nightstand(s, 0); for (int a = 1; a < 3; a++) one(s, a, c); nightstand(s, 3); })) return;
        if (dbl && m.wall(2, 2, false, s -> { one(s, 0, c); one(s, 1, c); })) return;
        if (!m.wall(2, 2, false, s -> { one(s, 0, c); nightstand(s, 1); })) m.wall(1, 2, false, s -> one(s, 0, c));
    }
    private static void one(Spot s, int a, String c) { s.set(a, 1, 0, "minecraft:" + c + "_bed[facing=" + s.back.id + ",part=head]"); s.set(a, 1, 1, "minecraft:" + c + "_bed[facing=" + s.back.id + ",part=foot]"); }
    private static void nightstand(Spot s, int a) { s.set(a, 1, 0, "minecraft:spruce_slab[type=top]"); s.set(a, 2, 0, "minecraft:lantern[hanging=false]"); s.set(a, 1, 1, "minecraft:light_gray_carpet"); }
    static void wardrobe(Room m) { m.wall(2, 1, true, s -> { for (int a = 0; a < 2; a++) for (int h = 1; h <= 2; h++) s.set(a, h, 0, "minecraft:stripped_spruce_wood[axis=y]"); }); }
    static void books(Room m) { m.wall(2, 1, true, s -> { for (int a = 0; a < 2; a++) for (int h = 1; h <= 2; h++) s.set(a, h, 0, "minecraft:bookshelf"); }); }
    static void desk(Room m) {
        m.wall(2, 2, false, s -> { s.set(0, 1, 0, "minecraft:spruce_slab[type=top]"); s.set(1, 1, 0, "minecraft:spruce_slab[type=top]"); s.set(0, 2, 0, Props.laptop(s.back)); s.set(1, 2, 0, "minecraft:lantern[hanging=false]"); s.set(0, 1, 1, Props.chair(s.back.opp())); s.set(1, 1, 1, "minecraft:gray_carpet"); });
    }
    static void plant(Room m) { m.wall(1, 1, false, s -> s.set(0, 1, 0, Props.plant(s.back))); }
    static void store(Room m, String table) { m.wall(1, 1, true, s -> m.f.o.chest(m.f.x(s.u(0, 0), s.v(0, 0)), m.f.y0 + m.y + 1, m.f.z(s.u(0, 0), s.v(0, 0)), s.back.opp(), table)); }
    static void kitchen(Room m) {
        Draw big = s -> { s.set(0, 1, 0, Props.fridge(s.back, false)); s.set(0, 2, 0, Props.fridge(s.back, true)); s.set(1, 1, 0, "minecraft:smooth_quartz"); s.set(2, 1, 0, Props.sink(s.back)); s.set(3, 1, 0, "minecraft:smoker[facing=" + s.back.opp().id + "]"); s.set(4, 1, 0, "minecraft:crafting_table");
            if (m.head >= 3) for (int a = 1; a < 5; a++) s.set(a, 3, 0, a == 3 ? "minecraft:smooth_quartz_slab[type=top]" : "minecraft:spruce_trapdoor[facing=" + s.back.opp().id + ",half=top,open=true]"); };
        if (!m.wall(5, 1, true, big) && !m.wall(3, 1, true, s -> { s.set(0, 1, 0, Props.fridge(s.back, false)); s.set(0, 2, 0, Props.fridge(s.back, true)); s.set(1, 1, 0, Props.sink(s.back)); s.set(2, 1, 0, "minecraft:smoker[facing=" + s.back.opp().id + "]"); }))
            m.wall(2, 1, true, s -> { s.set(0, 1, 0, Props.sink(s.back)); s.set(1, 1, 0, "minecraft:smoker[facing=" + s.back.opp().id + "]"); });
    }
    static void sofa(Room m, String c) {
        m.wall(3, 2, false, s -> { for (int a = 0; a < 3; a++) { s.set(a, 1, 0, "minecraft:quartz_stairs[facing=" + s.back.id + "]"); s.set(a, 1, 1, "minecraft:" + c + "_carpet"); } });
    }
    static void tv(Room m) { m.wall(2, 1, true, s -> { s.set(0, 1, 0, "minecraft:dark_oak_slab[type=top]"); s.set(1, 1, 0, "minecraft:dark_oak_slab[type=top]"); s.set(0, 2, 0, Props.tv(s.back)); s.set(1, 2, 0, Props.plant(s.back)); }); }
    static void dining(Room m, String wood) {
        Dir L = m.f.dir(Frame.LEFT), R = m.f.dir(Frame.RIGHT); String t = "minecraft:" + wood + "_slab[type=top]";
        if (!m.floor(4, 2, s -> { for (int b = 0; b < 2; b++) { s.set(0, 1, b, Props.seat(L, wood)); s.set(1, 1, b, t); s.set(2, 1, b, t); s.set(3, 1, b, Props.seat(R, wood)); } s.set(1, 2, 0, "minecraft:potted_azalea_bush"); }))
            m.floor(3, 1, s -> { s.set(0, 1, 0, Props.seat(L, wood)); s.set(1, 1, 0, t); s.set(2, 1, 0, Props.seat(R, wood)); });
    }
    /** toilet, basin, bath tub, washing machine */
    static void bath(Room m) {
        m.floorAll("minecraft:polished_diorite"); m.light();
        m.wall(1, 1, true, s -> s.set(0, 1, 0, Props.toilet(s.back))); m.wall(1, 1, true, s -> s.set(0, 1, 0, Props.sink(s.back)));
        if (!m.wall(2, 1, false, s -> { s.set(0, 1, 0, "minecraft:water_cauldron[level=3]"); s.set(1, 1, 0, "minecraft:quartz_stairs[facing=" + s.along.opp().id + "]"); })) m.wall(1, 1, false, s -> s.set(0, 1, 0, "minecraft:water_cauldron[level=3]"));
        m.wall(1, 1, true, s -> s.set(0, 1, 0, Props.washer(s.back)));
    }
    static void bedroom(Room m, boolean dbl) {
        String c = m.r.pick(COL); m.light(); bed(m, c, dbl); wardrobe(m); if (m.w() * m.d() >= 20) desk(m); if (m.w() * m.d() >= 30) books(m); plant(m);
    }
    /** living room with kitchen and dining corner; a one-room flat gets the bed too */
    static void living(Room m, boolean bed) {
        String c = m.r.pick(COL), wood = m.r.pick("spruce", "dark_oak", "birch"); int A = m.w() * m.d(); m.light();
        kitchen(m); if (bed) bed(m, c, A >= 26); if (!bed || A >= 26) sofa(m, c); if (A >= 14) tv(m); if (A >= 24) dining(m, wood); if (bed && A >= 30) wardrobe(m);
        if (m.r.chance(.3)) store(m, "home"); if (A >= 36) books(m); plant(m); if (A >= 60) { desk(m); plant(m); }
    }

    // ------------------------------------------------------------------ flats
    /** One flat inside u0..u1 x v0..v1 (free cells between the walls); (du, dv) is the wall cell with its front door.
     *  p runs along the longer side, away from the end with the door; q across. */
    static void flat(Frame f, int u0, int v0, int u1, int v1, int y, int head, int du, int dv, long seed) {
        if (!f.touches(u0 - 1, v0 - 1, u1 + 1, v1 + 1)) return;
        Rand r = new Rand(seed); String wall = r.pick(WALLS), fl = r.pick("minecraft:spruce_planks", "minecraft:oak_planks", "minecraft:birch_planks", "minecraft:stripped_oak_wood[axis=x]");
        f.box(u0, y, v0, u1, y, v1, fl);
        final boolean au = u1 - u0 >= v1 - v0; int L = au ? u1 - u0 + 1 : v1 - v0 + 1, S = au ? v1 - v0 + 1 : u1 - u0 + 1; final boolean flip = (au ? du - u0 : dv - v0) > (L - 1) / 2.0;
        Plan p = new Plan(f, au, flip, u0, v0, L, y, head, wall, r);
        if (S < 3 || L < 4) { Room m = new Room(f, u0, v0, u1, v1, y, head, r); m.door(du, dv); plant(m); return; }
        if (L < 8 || L * S < 40) { Room m = p.room(0, 0, L - 1, S - 1); m.door(du, dv); living(m, true); return; }
        int far = Math.max(4, Math.min(7, (int) Math.round(L * .42)));
        if (S < 7) {                                                       // narrow: living | bath and passage | bedroom
            if (L < 11) { p.wallP(L - far - 1, 0, S - 1); int q = S / 2; p.doorP(L - far - 1, q); Room a = p.room(0, 0, L - far - 2, S - 1), b = p.room(L - far, 0, L - 1, S - 1); a.door(du, dv); p.mark(a, L - far - 1, q); p.mark(b, L - far - 1, q); living(a, false); bedroom(b, S >= 5); return; }
            int m0 = L - 4 - 3; p.wallP(m0 - 1, 0, S - 1); p.wallP(m0 + 2, 0, S - 1); p.wallQ(S - 3, m0, m0 + 1); int q = S - 1; p.doorP(m0 - 1, q); p.doorP(m0 + 2, q); p.doorQ(S - 3, m0);
            Room a = p.room(0, 0, m0 - 2, S - 1), b = p.room(m0 + 3, 0, L - 1, S - 1), c = p.room(m0, 0, m0 + 1, S - 4); a.door(du, dv); p.mark(a, m0 - 1, q); p.mark(b, m0 + 2, q); p.mark(c, m0, S - 3); living(a, false); bedroom(b, S >= 5); bath(c); return;
        }
        int w = L - far - 1; p.wallP(w, 0, S - 1); Room a = p.room(0, 0, w - 1, S - 1); a.door(du, dv); boolean two = S >= 12;
        int[][] q = two ? new int[][]{{0, (S - 5) / 2 - 1, 0}, {(S - 5) / 2 + 1, (S - 5) / 2 + 3, 1}, {(S - 5) / 2 + 5, S - 1, 0}} : r.chance(.5) ? new int[][]{{0, S - 5, 0}, {S - 3, S - 1, 1}} : new int[][]{{0, 2, 1}, {4, S - 1, 0}};
        for (int i = 0; i < q.length; i++) { if (i > 0) p.wallQ(q[i][0] - 1, w + 1, L - 1); int m = (q[i][0] + q[i][1]) / 2; p.doorP(w, m); Room b = p.room(w + 1, q[i][0], L - 1, q[i][1]); p.mark(a, w, m); p.mark(b, w, m); if (q[i][2] == 1) bath(b); else bedroom(b, i == 0 || !two); }
        living(a, false);
    }
    /** turns (p, q) into lot coordinates and draws partition walls */
    private static final class Plan {
        final Frame f; final boolean au, flip; final int u0, v0, L, y, head; final String wall; final Rand r;
        Plan(Frame f, boolean au, boolean flip, int u0, int v0, int L, int y, int head, String wall, Rand r) { this.f = f; this.au = au; this.flip = flip; this.u0 = u0; this.v0 = v0; this.L = L; this.y = y; this.head = head; this.wall = wall; this.r = r; }
        int pp(int p) { return flip ? L - 1 - p : p; }
        int u(int p, int q) { return u0 + (au ? pp(p) : q); }
        int v(int p, int q) { return v0 + (au ? q : pp(p)); }
        Room room(int p0, int q0, int p1, int q1) { int a = u(p0, q0), b = u(p1, q1), c = v(p0, q0), d = v(p1, q1); return new Room(f, Math.min(a, b), Math.min(c, d), Math.max(a, b), Math.max(c, d), y, head, new Rand(r.next())); }
        void wallP(int p, int q0, int q1) { f.box(u(p, q0), y + 1, v(p, q0), u(p, q1), y + head, v(p, q1), wall); }
        void wallQ(int q, int p0, int p1) { f.box(u(p0, q), y + 1, v(p0, q), u(p1, q), y + head, v(p1, q), wall); }
        void doorP(int p, int q) { door(f, u(p, q), y + 1, v(p, q), au ? (flip ? Frame.LEFT : Frame.RIGHT) : flip ? Frame.FRONT : Frame.BACK); }
        void doorQ(int q, int p) { door(f, u(p, q), y + 1, v(p, q), au ? Frame.FRONT : Frame.LEFT); }
        void mark(Room m, int p, int q) { m.door(u(p, q), v(p, q)); }
    }
    static void door(Frame f, int u, int y, int v, int facing) { Parts.door(f, "minecraft:spruce_door", u, y, v, facing); }

    // ------------------------------------------------------------------ whole storeys of a tower
    /** Flats on one storey around the cores: corridors in front of and behind them, flats of about `unit` blocks along the
     *  facade. inside: every cell between the facades; room: cells deep enough for furniture. */
    static void storey(Frame f, int u0, int v0, int u1, int v1, int[][] cores, int y, int head, int unit, long seed, Interior.Room inside, Interior.Room room) {
        int c0 = cores[0][1], c1 = cores[0][3]; String wall = new Rand(seed).pick(WALLS);
        java.util.List<int[]> z = new java.util.ArrayList<>();                 // {u0, v0, u1, v1, wall row, door faces}
        if (c0 - 4 - v0 >= 3) z.add(new int[]{u0, v0, u1, c0 - 4, c0 - 3, Frame.FRONT});
        if (v1 - (c1 + 4) >= 3) z.add(new int[]{u0, c1 + 4, u1, v1, c1 + 3, Frame.BACK});
        int a = u0; for (int i = 0; i <= cores.length; i++) { int b = i < cores.length ? cores[i][0] - 1 : u1; if (b - a >= 4) z.add(new int[]{a, c0 + 1, b, Math.min(v1, c1 - 1), c0, Frame.BACK, i}); if (i < cores.length) a = cores[i][2] + 1; }
        for (int[] q : z) {
            boolean side = q.length > 6; int len = q[2] - q[0] + 1, n = Math.max(1, (int) Math.round((len + 1) / (double) (unit + 1)));
            if (side && c1 + 3 <= v1) for (int u = q[0]; u <= q[2]; u++) if (inside.in(u, c1)) f.box(u, y + 1, c1, u, y + head, c1, wall);
            for (int i = 0; i < n; i++) {
                int a0 = q[0] + (len + 1) * i / n, a1 = q[0] + (len + 1) * (i + 1) / n - 2; if (!f.touches(a0 - 2, Math.min(q[1], q[4]) - 2, a1 + 2, Math.max(q[3], q[4]) + 2)) continue; int[] b = {a0, q[1], a1, q[3]}; boolean ok = true;
                for (int it = 0; ; it++) {                             // trim to the largest rectangle inside the facade
                    int[] bad = new int[4]; int t = 0;
                    if (b[2] - b[0] < 3 || b[3] - b[1] < 2) { ok = false; break; }
                    for (int u = b[0]; u <= b[2]; u++) { if (!room.in(u, b[1])) { bad[1]++; t++; } if (!room.in(u, b[3])) { bad[3]++; t++; } }
                    for (int v = b[1]; v <= b[3]; v++) { if (!room.in(b[0], v)) { bad[0]++; t++; } if (!room.in(b[2], v)) { bad[2]++; t++; } }
                    if (t == 0) break;
                    int k = 0; double best = -1; for (int j = 0; j < 4; j++) { double s = bad[j] / (double) (j % 2 == 0 ? b[3] - b[1] + 1 : b[2] - b[0] + 1); if (s > best) { best = s; k = j; } }
                    int step = 1; if (best >= .999) for (int g = 8; g > 1; g /= 2) {               // a side far outside: move it in bigger steps
                        boolean out = true; for (int e = 0; e <= 6 && out; e++) { int uu = k % 2 == 0 ? b[k] + (k < 2 ? g : -g) : b[0] + (b[2] - b[0]) * e / 6, vv = k % 2 == 0 ? b[1] + (b[3] - b[1]) * e / 6 : b[k] + (k < 2 ? g : -g); out = !room.in(uu, vv); }
                        if (out) { step = g; break; } }
                    b[k] += k < 2 ? step : -step;
                }
                long sd = Rand.hash(seed, q[1], i, q[0]);
                if (ok) { int row = q[4], near = q[5] == Frame.FRONT ? b[3] : b[1]; if (Math.abs(near - row) > 3) ok = false; }
                if (!ok) continue;                                            // too small for a flat: left open to the corridor
                for (int u = a0 - 1; u <= a1 + 1; u++) if (inside.in(u, q[4])) f.box(u, y + 1, q[4], u, y + head, q[4], wall);
                for (int e = 0; e < 2; e++) { int u = e == 0 ? a0 - 1 : a1 + 1; for (int v = q[1]; v <= q[3]; v++) if (inside.in(u, v)) f.box(u, y + 1, v, u, y + head, v, wall); }
                int du = b[0] + 1; door(f, du, y + 1, q[4], q[5]);
                flat(f, b[0], b[1], b[2], b[3], y, head, du, q[4], sd);
                if (y < 40 && Math.floorMod(sd, 13) == 0) f.npc(du, y + 1, q[5] == Frame.FRONT ? q[4] + 1 : q[4] - 1, "resident");
            }
        }
    }

    // ------------------------------------------------------------------ houses with stairs
    /** Stairs in two lanes u and u+1 starting at row v (going back): every flight is in lane u, lane u+1 leads round to the
     *  next one. ys: floor heights, ascending. Needs max(rise) + 2 rows. */
    static void stairs(Frame f, int u, int v, int[] ys, String wood) {
        for (int i = 0; i + 1 < ys.length; i++) {
            int h = ys[i + 1] - ys[i];
            for (int k = 0; k < h; k++) {
                int vv = v + 1 + k; f.set(u, ys[i] + 1 + k, vv, "minecraft:" + wood + "_stairs[facing=" + f.f(Frame.BACK) + "]");
                if (k + 4.3 > h) f.set(u, ys[i + 1], vv, AIR);
                for (int y = ys[i] + 2 + k; y < ys[i + 1]; y++) f.set(u, y, vv, AIR);
            }
            if (ys.length > i + 1) f.set(u + 1, ys[i + 1] + 1, v + h, "minecraft:" + (wood.equals("stone_brick") ? "stone_brick_wall" : wood + "_fence") + "[" + f.along(false) + "]");
        }
    }
    /** A family house on the free cells u0..u1 x v0..v1 with floors at ys (the last one may be a roof terrace: open=true).
     *  Ground floor: living room, kitchen, bathroom; upstairs bedrooms along a hall. (du, dv) = front door. */
    static void house(Frame f, int u0, int v0, int u1, int v1, int[] ys, int[] heads, int du, int dv, long seed) { int[][] rc = new int[ys.length][]; java.util.Arrays.fill(rc, new int[]{u0, v0, u1, v1}); house(f, rc, ys, heads, du, dv, seed); }
    /** the same with a rectangle {u0, v0, u1, v1} per storey; the stairs stand where all of them overlap */
    static void house(Frame f, int[][] rc, int[] ys, int[] heads, int du, int dv, long seed) {
        int su = -999, vmin = -999, vmax = 999, n = ys.length, rise = 0; boolean near = false;
        for (int[] q : rc) { su = Math.max(su, q[0]); vmin = Math.max(vmin, q[1]); vmax = Math.min(vmax, q[3]); near |= f.touches(q[0] - 1, q[1] - 1, q[2] + 1, q[3] + 1); }
        if (!near) return;
        for (int i = 1; i < n; i++) rise = Math.max(rise, ys[i] - ys[i - 1]);
        Rand r = new Rand(seed); String wood = r.pick("spruce", "oak", "dark_oak"), wall = r.pick(WALLS); int sv = n > 1 ? Math.max(vmin, vmax - rise - 1) : vmin;   // stairs near the back of the left wall
        for (int i = 0; i < n; i++) {
            int u0 = rc[i][0], v0 = rc[i][1], u1 = rc[i][2], v1 = rc[i][3], W = u1 - u0 + 1, D = v1 - v0 + 1, wu = su + 2;
            f.box(u0, ys[i], v0, u1, ys[i], v1, "minecraft:" + wood + "_planks"); int h = i + 1 < n ? ys[i + 1] - ys[i] : 0, hd = heads[i];
            if (i == 0 || u1 - wu < 3) {
                boolean bath = W >= 8 && D >= 7 && i == 0; int bu = u1 - 2, bv = v1 - 2; Rand q = new Rand(r.next());
                Room m = new Room(f, u0, v0, u1, v1, ys[i], hd, q); if (i == 0) m.door(du, dv);
                if (n > 1) block(m, su, sv, h, i, ys);
                if (bath) { f.box(bu - 1, ys[i] + 1, bv - 1, bu - 1, ys[i] + hd, v1, wall); f.box(bu - 1, ys[i] + 1, bv - 1, u1, ys[i] + hd, bv - 1, wall); door(f, bu - 1, ys[i] + 1, bv + 1, Frame.RIGHT); Room b = new Room(f, bu, bv, u1, v1, ys[i], hd, new Rand(q.next())); b.door(bu - 1, bv + 1); bath(b); for (int u = bu - 1; u <= u1; u++) for (int v = bv - 1; v <= v1; v++) m.use(u, v); m.door(bu - 1, bv + 1); }
                if (i == 0) living(m, n == 1); else bedroom(m, W >= 5);
                continue;
            }
            // hall with the stairs on the left, rooms to the right of a wall
            int k = Math.max(1, Math.min(3, (D + 1) / 5)); Room hall = new Room(f, u0, v0, su + 1, v1, ys[i], hd, new Rand(r.next())); hall.light(); hall.keep(su + 1, v0); block(hall, su, sv, h, i, ys); if (hall.w() > 2) books(hall); plant(hall);
            f.box(wu, ys[i] + 1, v0, wu, ys[i] + hd, v1, wall);
            for (int j = 0; j < k; j++) {
                int a = v0 + (D + 1) * j / k, b = v0 + (D + 1) * (j + 1) / k - 2, m = (a + b) / 2; if (j > 0) f.box(wu + 1, ys[i] + 1, a - 1, u1, ys[i] + hd, a - 1, wall);
                door(f, wu, ys[i] + 1, m, Frame.RIGHT); Room q = new Room(f, wu + 1, a, u1, b, ys[i], hd, new Rand(r.next())); q.door(wu, m);
                if (k == 3 && j == 1) bath(q); else bedroom(q, j == 0);
            }
        }
        if (n > 1) stairs(f, su, sv, ys, wood);
    }
    /** a ladder from the hall of the top floor (at height y) to an attic floor at height ya; u0, v0 = first free cell of the house */
    static void attic(Frame f, int u0, int v0, int y, int ya, int v1) {
        f.box(u0 + 1, y + 1, v0, u0 + 1, ya, v0, "minecraft:ladder[facing=" + f.f(Frame.BACK) + "]"); for (int k = 0; k < 2; k++) f.set(u0 + 3 + k, ya + 1, v1 - 2, "minecraft:barrel[facing=up]"); f.set(u0 + 4, ya + 1, (v0 + v1) / 2, "minecraft:lantern[hanging=false]");
    }
    /** a straight row of flats: free cells u0..u1 x v0..v1, front doors in the wall row `row` on the side `facing` opens from */
    static void row(Frame f, int u0, int v0, int u1, int v1, int y, int head, int unit, int row, int facing, long seed, String wall) {
        int len = u1 - u0 + 1, n = Math.max(1, (int) Math.round((len + 1) / (double) (unit + 1)));
        for (int i = 0; i < n; i++) {
            int a0 = u0 + (len + 1) * i / n, a1 = u0 + (len + 1) * (i + 1) / n - 2, du = a0 + 1; if (i > 0) f.box(a0 - 1, y + 1, v0, a0 - 1, y + head, v1, wall);
            door(f, du, y + 1, row, facing); long sd = Rand.hash(seed, i); flat(f, a0, v0, a1, v1, y, head, du, row, sd);
        }
    }
    /** keep furniture away from the stairs that start on this floor and the hole they arrive through */
    static void block(Room m, int u, int v, int h, int i, int[] ys) {
        if (h > 0) { for (int k = 1; k <= h; k++) m.use(u, v + k); m.keep(u, v); m.keep(u, v - 1); m.keep(u + 1, v); }
        if (i > 0) { int g = ys[i] - ys[i - 1]; for (int k = g - 3; k <= g; k++) m.use(u, v + k); m.keep(u, v + g + 1); m.keep(u + 1, v + g + 1); for (int k = 0; k <= g + 1; k++) m.keep(u + 1, v + k); }
        if (h > 0) for (int k = 0; k <= h; k++) m.keep(u + 1, v + k);
    }
}
