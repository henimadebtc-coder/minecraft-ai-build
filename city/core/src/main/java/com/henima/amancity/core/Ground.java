package com.henima.amancity.core;

import java.util.Map;

/** What stands on the plots of the megacity: a table of buildings per ward, and the parks and squares between them. */
final class Ground {
    private Ground() {}
    private static final int P = Mega.P, G = Mega.G;
    /** single blocks of a ward. "sky:a:b" tower between a and b high, "fabric:style:min:max" perimeter block, "rows:name", otherwise a Registry name; "*n" = n times as often */
    static final String[][] ONE = {
            {"sky:140:330*8", "mall*2", "bank", "police", "fire_station", "museum", "food_bank*2", "market", "cinema", "post_office", "canteen", "park*2", "fabric:jp:6:11*3", "hotel*2", "arcade"},                                       // core
            {"sky:180:460*14", "fabric:nordic:7:12*4", "bank*3", "mall*2", "data_center", "parking", "police", "canteen", "post_office", "park", "sports_hall", "hotel*2", "court"},                                                      // Manhattan
            {"rows:siheyuan*8", "fabric:cn:3:6*4", "cn_garden", "drum_tower", "museum", "food_bank", "market", "canteen", "estate:70:120*3", "police", "city_school", "clinic", "theatre", "sky:140:300*3"},                             // imperial
            {"fabric:jp:6:13*8", "sky:120:300*6", "arcade*2", "cinema*2", "capsule_hotel*2", "mall*2", "konbini4", "tv_tower", "police", "food_bank", "rows:machiya", "shrine", "parking", "canteen"},                                    // neon
            {"port*7", "depot2", "fabric:hk:5:9*2", "sky:120:260*2", "market", "fire_station", "canteen", "park", "sports_hall"},                                                                                                        // harbour
            {"estate:120:250*8", "tong_lau*2", "rainbow_estate*2", "fabric:hk:7:12*4", "city_school*2", "clinic", "market*2", "food_bank", "park*2", "farm_tower", "allotments", "police", "sports_hall", "post_office", "library"},    // estates
            {"park*4", "sky:260:470*4", "museum", "theatre", "library", "greenhouse", "cn_garden", "hotel*2", "villa"},                                                                                                                  // central park
            {"hospital*2", "clinic", "laboratory*4", "library", "city_school", "sports_hall*2", "data_center", "park*2", "estate:80:130*2", "canteen", "fabric:nordic:4:7*2", "police", "sky:120:240*2"},                               // campus
            {"fabric:nordic:4:6*8", "rows:nordic_house", "nordicrow*2", "market", "library", "theatre", "police", "park*2", "food_bank", "post_office", "museum", "funfair2", "sky:90:160"},                                            // old town
            {"rows:japanese_house*6", "rows:machiya*3", "rows:modern*4", "rows:nordic_house*2", "allotments", "shrine*2", "city_school", "clinic", "fire_station", "park*2", "greenhouse", "konbini4", "food_bank", "estate:60:100"},     // low-rise homes
            // from here on: only in the metropolis of the overworld
            {"sky:1:2*7", "data_center*3", "laboratory*4", "fabric:nordic:4:7*2", "canteen", "park*2", "parking", "hotel", "food_bank", "sports_hall", "estate:1:2"},                                                                    // science park
            {"depot2*8", "warehouse*4", "data_center", "geothermal", "canteen*2", "fire_station", "parking", "farm_tower", "food_bank", "solar_field", "clinic", "estate:1:2*2"},                                                        // industry
            {"field"},                                                                                                                                                                                                                 // farmland, see FARMS
            {"hospital*3", "clinic*3", "laboratory*2", "park*2", "hotel", "estate:1:2*2", "canteen", "food_bank", "library", "rows:modern"},                                                                                           // medical
            {"sports_hall*4", "park*3", "hotel*2", "estate:1:2*2", "canteen", "mall", "parking*2", "food_bank", "sky:1:2*2", "arcade"},                                                                                                  // olympic park
            {"rows:japanese_house*4", "rows:modern*5", "rows:nordic_house*5", "villa*4", "nordicrow*2", "rows:siheyuan*2", "allotments*2", "city_school", "clinic", "food_bank", "market", "park*2", "greenhouse", "konbini4", "shrine", "police", "fire_station"},      // suburbs
            {"depot2*3", "warehouse*3", "hotel*4", "parking*3", "canteen", "food_bank", "police", "fire_station"},                                                                                                                     // round the airport
            {"police*2", "depot2*2", "garrison*4", "sports_hall", "canteen", "clinic", "park", "warehouse", "estate:1:2"}};                                                                                                           // garrison
    /** blocks of farmland round the metropolis */
    static final String[] FARMS = {"field*16", "pasture*4", "orchard*3", "greenhouse*2", "allotments", "farmstead*4", "farm_tower", "solar_field*2", "wind_turbine*2", "ponds*2"};
    /** plots of 2 x 2 blocks (99 x 99) */
    static final String[][] FOUR = {
            {"city_hall", "station"}, {"giant:420:1340*7", "station"}, {"giant:300:560:vase", "cn_temple2", "city_hall", "giant:240:400:pagodas"}, {"giant:260:620*4", "tv2", "station"}, {"port"}, {"giant:160:320:drum", "giant:160:320:ziggurat", "giant:200:380:notch", "incinerator2", "waterworks2"},
            {"giant:480:1100*2", "greenland"}, {"university*3", "city_hall", "giant:160:260:ziggurat"}, {"city_hall", "chapel2", "university"}, {"greenland*2", "incinerator2", "sensoji2"},
            {"giant:1:2*3", "university", "greenland"}, {"ore_works2", "refinery2", "logistics2*2", "turbine2"}, {"greenland"}, {"university", "greenland"}, {"greenland", "station", "arena2"}, {"greenland*3", "chapel2", "cn_temple2", "sensoji2"}, {"logistics2", "greenland"}, {"logistics2", "greenland"}};
    /** 3 blocks wide, 2 deep (152 x 99) */
    static final String[][] SIX = {{"stadium", "stationwide"}, {"stationwide", "stadium"}, {"stadium"}, {"stationwide"}, {"port"}, {"stadium", "works3"}, {"stadium"}, {"stadium*2", "campus3"}, {"funfair3", "stadium"}, {"stadium", "works3"}, {"campus3"}, {"works3", "logistics3*3"}, {"stadium"}, {"medical"}, {"stadium"}, {"stadium", "greenland*2"}, {"logistics3"}, {"logistics3"}};
    /** 3 x 3 blocks (152 x 152) */
    static final String[][] NINE = {{"greenland"}, {"supertall*3", "greenland"}, {"palace*3", "greenland"}, {"sensoji*2", "supertall"}, {"port"}, {"greenland"}, {"greenland*4", "supertall"}, {"greenland"}, {"greenland", "palace"}, {"greenland"}, {"greenland"}, {"logistics9"}, {"greenland"}, {"greenland"}, {"greenland", "stadium9"}, {"greenland*3", "sensoji", "palace"}, {"logistics9"}, {"greenland"}};

    static String pick(String[] t, long h) {
        int n = 0; for (String s : t) n += weight(s); int q = (int) Math.floorMod(h, (long) n); for (String s : t) { q -= weight(s); if (q < 0) return s.contains("*") ? s.substring(0, s.indexOf('*')) : s; } return t[0];
    }
    private static int weight(String s) { int i = s.indexOf('*'); return i < 0 ? 1 : Integer.parseInt(s.substring(i + 1)); }

    static void lots(Mega m, Out o, Map<Long, Mega.Plot> memo) {
        for (int k = Mega.fd(o.minX - 24, P); k <= Mega.fd(o.maxX + 24, P); k++) for (int l = Mega.fd(o.minZ - 24, P); l <= Mega.fd(o.maxZ + 24, P); l++) {
            Mega.Plot p = m.memo(k, l, memo);
            if (p.id == Mega.TRUNK || p.id == Mega.PIT) continue;
            boolean own = k == p.k0 && l == p.l0 || k == Math.max(p.k0, Mega.fd(o.minX - 24, P)) && l == Math.max(p.l0, Mega.fd(o.minZ - 24, P)); if (!own) continue;      // each plot once per chunk
            if (!o.touches(p.x0() - 6, p.z0() - 6, p.x1() + 6, p.z1() + 24)) continue;
            Lot lot = new Lot(p.x0(), p.z0(), p.x1(), p.z1(), G, Dir.S); long s = m.h(10, p.k0, p.l0); int ward = m.ward(p.x0(), p.z0());
            if (p.id == Mega.AXIS) { Sky.tower(o, lot, new Rand(s), 1906, "flare", "spire"); continue; }
            if (m.wet(p.k0, p.l0)) { ship(o, lot, new Rand(s)); continue; }
            int cap = m.cap(p.x0(), p.z0(), p.x1(), p.z1(), G); String[][] t = p.id == Mega.SINGLE ? ONE : p.n() == 22 ? FOUR : p.n() == 33 ? NINE : SIX; place(o, lot, pick(t[ward], s), s, cap, ward);
        }
    }
    static final Dir[] SIDE = {Dir.S, Dir.N, Dir.E, Dir.W};
    static Lot centre(Lot l, int w, int d) { w = Math.min(w, l.w()); d = Math.min(d, l.d()); int x = l.x0 + (l.w() - w) / 2, z = l.z0 + (l.d() - d) / 2; return new Lot(x, z, x + w - 1, z + d - 1, l.y, l.front); }
    private static final String[] CROWN = {"spire", "helipad", "pagoda"};
    /** draw building `kind` on a lot. All random numbers come from s. */
    static void place(Out o, Lot l, String kind, long s, int cap, int ward) {
        Rand r = new Rand(s); r.next(); String[] a = kind.split(":"); Lot f = new Lot(l.x0, l.z0, l.x1, l.z1, l.y, SIDE[(int) Math.floorMod(s >> 7, 4L)]);
        switch (a[0]) {
            case "sky": case "hotel": { int lo = a.length > 1 ? Integer.parseInt(a[1]) : 90, hi = a.length > 1 ? Integer.parseInt(a[2]) : 200, h = Math.min(lo + r.nextInt(hi - lo), cap); if (h < 40) { park(o, l, s, 1); return; } Sky.tower(o, f, r, h, null, r.pick(CROWN)); return; }
            case "giant": { int lo = Integer.parseInt(a[1]), hi = Integer.parseInt(a[2]), h = Math.min(lo + r.nextInt(hi - lo), cap); if (h < 90) { park(o, l, s, 1); return; } String k = a.length > 3 ? a[3] : r.pick(Sky.GIANTS); if (h > 700 && (k.equals("ziggurat") || k.equals("drum") || k.equals("twist"))) k = "vase"; Sky.tower(o, l, r, h, k, "spire"); return; }
            case "supertall": { park(o, l, s, 0); Lot c = room(o, centre(l, 104, 104)); int h = Math.min(700 + r.nextInt(690), cap); if (h > 100) Sky.tower(o, c, r, h, r.pick("vase", "empire", "shard", "gherkin", "loop", "arch"), "spire"); return; }
            case "fabric": Fabric.lot(o, l, r, a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]), ward == Mega.NEON || ward == Mega.ESTATE || ward == Mega.CBD); return;
            case "estate": { int lo = Integer.parseInt(a[1]), hi = Integer.parseInt(a[2]); HongKong.estate(o, l, r, Math.min(cap - 20, lo + r.nextInt(hi - lo))); return; }
            case "rows": rows(o, l, a[1], s); return;
            case "park": park(o, l, s, 1); return;
            case "greenland": park(o, l, s, 0); return;
            case "konbini4": { int mx = l.cx(), mz = l.cz(); for (int i = 0; i < 4; i++) { Lot q = new Lot(i % 2 == 0 ? l.x0 : mx + 1, i < 2 ? l.z0 : mz + 1, i % 2 == 0 ? mx : l.x1, i < 2 ? mz : l.z1, l.y, i < 2 ? Dir.N : Dir.S); long t = r.next(); if (i == 0) Towers.konbini(o, q, new Rand(t)); else Towers.midrise(o, q, new Rand(t), 6 + (int) Math.floorMod(t, 7), i % 2 == 0, true); } return; }
            case "nordicrow": { int mz = l.cz(); Houses.nordicRow(o, new Lot(l.x0, l.z0, l.x1, mz, l.y, Dir.N), new Rand(r.next())); Houses.nordicRow(o, new Lot(l.x0, mz + 1, l.x1, l.z1, l.y, Dir.S), new Rand(r.next())); return; }
            case "depot2": fabricated(o, l, r); return;
            case "tv2": park(o, l, s, 1); Landmarks.tvTower(o, room(o, centre(l, 44, 44)), r); return;
            case "cn_temple2": park(o, l, s, 0); China.temple(o, room(o, centre(l, 44, 60)), r); return;
            case "chapel2": park(o, l, s, 0); Modern.chapel(o, room(o, centre(l, 62, 40)), r); return;
            case "sensoji2": park(o, l, s, 0); Civic.shrine(o, room(o, centre(l, 44, 44)), r); return;
            case "funfair2": Civic.park(o, l, r, false); return;
            case "funfair3": park(o, l, s, 0); Landmarks.funfair(o, room(o, centre(l, 100, 46)), r); return;
            case "stationwide": { park(o, l, s, 1); Services.station(o, room(o, centre(l, 99, 99)), r); return; }
            case "campus3": { Lot u = new Lot(l.x0, l.z0, l.x0 + 98, l.z1, l.y, Dir.S), h = new Lot(l.x0 + 104, l.z0, l.x1, l.z0 + 46, l.y, Dir.E), q = new Lot(l.x0 + 104, l.z0 + 52, l.x1, l.z1, l.y, Dir.E); long x = r.next(), y = r.next(), z = r.next(); Services.university(o, u, new Rand(x)); Landmarks.hospital(o, h, new Rand(y)); Services.lab(o, q, new Rand(z)); return; }
            case "incinerator2": park(o, l, s, 1); Services.incinerator(o, room(o, new Lot(l.x0, l.z1 - 59, l.x1, l.z1, l.y, Dir.S)), r); return;
            case "waterworks2": park(o, l, s, 1); Services.waterworks(o, room(o, new Lot(l.x0, l.z1 - 54, l.x1, l.z1, l.y, Dir.S)), r); return;
            case "works3": { long x = r.next(), y = r.next(); Services.incinerator(o, new Lot(l.x0, l.z0, l.x0 + 98, l.z0 + 59, l.y, Dir.N), new Rand(x)); Services.fire(o, new Lot(l.x0 + 104, l.z0, l.x1, l.z0 + 46, l.y, Dir.E), new Rand(y)); park(o, new Lot(l.x0, l.z0 + 62, l.x1, l.z1, l.y, Dir.S), s, 1); return; }
            case "palace": case "sensoji": { park(o, l, s, 0); Lot c = centre(l, 102, 152); Lot q = room(o, new Lot(c.x0, c.z0, c.x1, c.z1, l.y, Dir.S)); if (a[0].equals("palace")) China.palace(o, q, r); else Temple.sensoji(o, q, r); return; }
            case "stadium": Civic.stadium(o, new Lot(l.x0, l.z0, l.x1, l.z1, l.y, Dir.S), r); return;
            default: { if (Grand.draw(kind, o, l, s, cap)) return; int[] z = Registry.SIZE.get(a[0]); if (z == null) throw new IllegalArgumentException(kind); Registry.draw(a[0], o, z[0] > 60 || z[1] > 60 ? l : f, r); }
        }
    }
    /** a building in a park: take away the trees and flowers where it is going to stand */
    private static Lot room(Out o, Lot c) { o.box(c.x0, c.y + 1, c.z0, c.x1, c.y + 18, c.z1, Parts.AIR); o.box(c.x0, c.y, c.z0, c.x1, c.y, c.z1, "minecraft:smooth_stone"); return c; }
    private static void fabricated(Out o, Lot l, Rand r) { Frame f = new Frame(o, l); Services.apron(f, "minecraft:yellow_concrete", "minecraft:gray_concrete"); Industry.hall(f, 2, 18, f.W - 3, f.D - 3, 11, "minecraft:light_gray_concrete", "minecraft:orange_concrete", "minecraft:glass", 3); f.box(8, 1, 18, 16, 6, 18, Parts.AIR); for (int u = 6; u < f.W - 6; u += 5) for (int v = 24; v < f.D - 5; v++) for (int y = 1; y <= 6; y++) f.set(u, y, v, y % 3 == 0 ? "minecraft:orange_concrete" : (u * v + y) % 3 == 0 ? "minecraft:barrel[facing=up]" : (u + v + y) % 4 == 0 ? Parts.AIR : "minecraft:spruce_planks"); Plant.truck(f, 6, 6, 11, "minecraft:white_concrete"); f.npc(12, 1, 20, "worker"); f.npc(24, 1, 12, "worker"); }

    /** two rows of houses back to back */
    static void rows(Out o, Lot l, String name, long s) {
        int w = name.equals("machiya") ? 11 : name.equals("siheyuan") ? 22 : name.equals("modern") ? 22 : 15, n = Math.max(1, l.w() / w), mz = l.cz(); Rand r = new Rand(s);
        for (int row = 0; row < 2; row++) for (int i = 0; i < n; i++) {
            Lot q = new Lot(l.x0 + l.w() * i / n, row == 0 ? l.z0 : mz + 1, l.x0 + l.w() * (i + 1) / n - 1, row == 0 ? mz : l.z1, l.y, row == 0 ? Dir.N : Dir.S); long t = r.next(); if (!o.touches(q.x0 - 4, q.z0 - 4, q.x1 + 4, q.z1 + 4)) continue; Rand e = new Rand(t);
            switch (name) { case "machiya": Houses.machiya(o, q, e); break; case "siheyuan": China.siheyuan(o, q, e); break; case "nordic_house": Houses.nordic(o, q, e); break; case "japanese_house": Houses.japanese(o, q, e); break;
                default: { int c = e.nextInt(4); if (c == 0) Modern.darkMonolith(o, q, e); else if (c == 1) Modern.stackedMetal(o, q, e); else if (c == 2) Modern.whiteTerrace(o, q, e); else Modern.gridHouse(o, q, e); } }
        }
    }
    /** park of any size: lawns, a winding lake, paths, groves, benches; kind 1 = small square with a fountain */
    static void park(Out o, Lot l, long s, int kind) {
        int cx = l.cx(), cz = l.cz(); double ph = Math.floorMod(s, 628L) / 100.0, R = Math.min(l.w(), l.d()) / 2.0;
        for (int x = Math.max(l.x0, o.minX); x <= Math.min(l.x1, o.maxX); x++) for (int z = Math.max(l.z0, o.minZ); z <= Math.min(l.z1, o.maxZ); z++) {
            int e = Math.min(Math.min(x - l.x0, l.x1 - x), Math.min(z - l.z0, l.z1 - z)); double dx = x - cx, dz = z - cz, d = Math.hypot(dx, dz), an = Math.atan2(dz, dx); long q = Rand.hash(s, x, z); String g = "minecraft:grass_block", up = null;
            double lake = kind == 0 ? Math.hypot(dx * .8 + R * .25 * Math.sin(ph), dz + R * .2 * Math.cos(ph)) - R * (.42 + .10 * Math.sin(an * 3 + ph) + .06 * Math.sin(an * 5)) : 1e9, path = Math.abs(Math.sin((dx * Math.cos(ph) + dz * Math.sin(ph)) / 21 + Math.sin(dz / 27) * .8));
            if (e < 2) g = "minecraft:light_gray_concrete"; else if (lake < 0) { int dp = lake < -6 ? 3 : 1; o.box(x, l.y - dp, z, x, l.y, z, "minecraft:water"); o.set(x, l.y - dp - 1, z, "minecraft:sand"); if (Math.floorMod(q, 31) == 0) o.set(x, l.y + 1, z, "minecraft:lily_pad"); continue; }
            else if (lake < 2) g = "minecraft:sand"; else if (kind == 1 && d < 9) { g = d < 6 && d >= 5 || d < 1.5 ? "minecraft:smooth_quartz" : d < 5 ? "minecraft:water" : "minecraft:polished_andesite"; if (d < 6 && d >= 5) up = "minecraft:smooth_quartz_slab[type=bottom]"; if (d < .8) o.box(x, l.y + 1, z, x, l.y + 4, z, "minecraft:smooth_quartz"); if (d < 1.5 && d >= .8) up = "minecraft:sea_lantern"; }
            else if (path < .10 || kind == 1 && (Math.abs(dx) < 2 || Math.abs(dz) < 2)) g = "minecraft:dirt_path"; else if (Math.floorMod(q, 9) == 0) up = new String[]{"minecraft:grass", "minecraft:poppy", "minecraft:oxeye_daisy", "minecraft:cornflower", "minecraft:azalea", "minecraft:fern"}[(int) Math.floorMod(q >> 8, 6)];
            o.set(x, l.y, z, g); if (up != null) o.set(x, l.y + 1, z, up);
        }
        String[] T = {"sakura", "maple", "oak", "birch", "ginkgo", "pine", "cherry"};
        for (int a = l.x0 + 6; a < l.x1 - 5; a += 11) for (int b = l.z0 + 6; b < l.z1 - 5; b += 11) {
            long q = Rand.hash(s, a, b, 7); int x = a + (int) Math.floorMod(q, 5), z = b + (int) Math.floorMod(q >> 5, 5); double dx = x - cx, dz = z - cz, an = Math.atan2(dz, dx); if (kind == 0 && Math.hypot(dx * .8 + R * .25 * Math.sin(ph), dz + R * .2 * Math.cos(ph)) - R * (.42 + .10 * Math.sin(an * 3 + ph) + .06 * Math.sin(an * 5)) < 4 || kind == 1 && Math.hypot(dx, dz) < 13) continue;
            if (Math.floorMod(q >> 12, 100) < 62 && o.touches(x - 6, z - 6, x + 6, z + 6)) Parts.tree(o, x, l.y, z, new Rand(q), T[(int) Math.floorMod(Rand.hash(s, a / 33, b / 33), 7)]); else if (Math.floorMod(q >> 12, 100) < 74) { if (o.touches(x - 2, z - 2, x + 2, z + 2)) Parts.lamp(o, x, l.y, z); } else if (Math.floorMod(q >> 12, 100) < 84) o.npc(x, l.y + 1, z, "resident");
        }
    }
    /** ships on the open water */
    private static void ship(Out o, Lot l, Rand r) {
        int q = r.nextInt(100); if (q >= 42) return; Frame f = new Frame(o, l); int y = Mega.SEA - Mega.G, c = f.W / 2, len = f.D - 4, w = q < 22 ? 6 : 3; String hull = "minecraft:" + r.pick("red_terracotta", "blue_concrete", "black_concrete", "green_terracotta"); long s = r.next(); String[] C = {"red", "blue", "green", "orange", "yellow", "light_gray", "cyan"};
        if (w == 3) len = 20; int v0 = 2;
        for (int v = 0; v < len; v++) { int hw = Math.min(w, v < 6 ? v / (w == 3 ? 2 : 1) : w); for (int a = -hw; a <= hw; a++) { boolean rim = Math.abs(a) == hw || v == len - 1; if (rim) f.box(c + a, y - 2, v0 + v, c + a, y + (w == 6 ? 3 : 1), v0 + v, hull); else { f.box(c + a, y - 2, v0 + v, c + a, y - 2, v0 + v, hull); f.box(c + a, y - 1, v0 + v, c + a, y + 1, v0 + v, Parts.AIR); f.set(c + a, y + (w == 6 ? 2 : 0), v0 + v, "minecraft:spruce_planks"); } } }
        if (w == 6) { for (int v = 8; v + 8 < len - 9; v += 8) for (int a = -5; a <= 3; a += 3) for (int k = 0; k < 1 + Math.floorMod(Rand.hash(s, v, a), 3); k++) { String col = C[(int) Math.floorMod(Rand.hash(s, v, a, k), 7)]; f.box(c + a, y + 3 + k * 3, v0 + v, c + a + 2, y + 5 + k * 3, v0 + v + 6, "minecraft:" + col + "_concrete"); } f.box(c - 5, y + 3, v0 + len - 9, c + 5, y + 14, v0 + len - 3, "minecraft:white_concrete"); f.box(c - 5, y + 11, v0 + len - 9, c + 5, y + 12, v0 + len - 9, "minecraft:black_stained_glass"); f.box(c - 1, y + 15, v0 + len - 6, c + 1, y + 18, v0 + len - 5, hull); }
        else { f.box(c - 2, y + 1, v0 + 7, c + 2, y + 3, v0 + 16, "minecraft:white_concrete"); f.box(c - 2, y + 2, v0 + 8, c + 2, y + 2, v0 + 15, "minecraft:light_blue_stained_glass"); f.box(c - 1, y + 1, v0 + 8, c + 1, y + 2, v0 + 15, Parts.AIR); f.box(c, y + 4, v0 + 11, c, y + 6, v0 + 11, "minecraft:white_concrete"); }
    }
}
