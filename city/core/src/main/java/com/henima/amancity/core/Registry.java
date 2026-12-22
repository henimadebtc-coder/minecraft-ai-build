package com.henima.amancity.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Every building by name, for previews and the /amancity build command. */
public final class Registry {
    public interface Gen { void draw(Out o, Lot lot, Rand r); }
    public static final Map<String, Gen> ALL = new LinkedHashMap<>();
    /** suggested lot size for each name: {width, depth} */
    public static final Map<String, int[]> SIZE = new LinkedHashMap<>();
    static void add(String n, int w, int d, Gen g) { ALL.put(n, g); SIZE.put(n, new int[]{w, d}); }
    static {
        add("skyscraper", 44, 44, (o, l, r) -> Towers.skyscraper(o, l, r, 140));
        add("apartment", 22, 22, (o, l, r) -> Towers.midrise(o, l, r, 7, false, true));
        add("office", 22, 22, (o, l, r) -> Towers.midrise(o, l, r, 8, true, false));
        add("konbini", 20, 22, Towers::konbini);
        add("plaza", 40, 40, Towers::plaza);
        add("japanese_house", 15, 22, Houses::japanese);
        add("machiya", 8, 22, Houses::machiya);
        add("nordic_house", 15, 22, Houses::nordic);
        add("nordic_row", 40, 18, Houses::nordicRow);
        add("villa", 44, 44, Houses::villa);
        add("gassho", 18, 15, Houses::gassho);
        add("dark_monolith", 22, 21, Modern::darkMonolith);
        add("stacked_metal", 22, 21, Modern::stackedMetal);
        add("grid_house", 18, 22, Modern::gridHouse);
        add("white_terrace", 22, 23, Modern::whiteTerrace);
        add("chapel", 62, 40, Modern::chapel);
        add("timber_pavilion", 44, 30, Modern::timberPavilion);
        add("city_hall", 102, 102, Civic::cityHall);
        add("stadium", 155, 100, Civic::stadium);
        add("park", 44, 44, (o, l, r) -> Civic.park(o, l, r, true));
        add("shrine", 44, 44, Civic::shrine);
        add("sensoji", 102, 158, Temple::sensoji);
        add("siheyuan", 22, 26, China::siheyuan);
        add("cn_temple", 44, 60, China::temple);
        add("drum_tower", 44, 44, China::drumTower);
        add("cn_garden", 44, 44, China::garden);
        add("palace", 102, 158, China::palace);
        add("hk_estate", 44, 44, (o, l, r) -> HongKong.estate(o, l, r, 120));
        add("tong_lau", 40, 18, HongKong::tongLau);
        add("tv_tower", 44, 44, Landmarks::tvTower);
        add("funfair", 100, 46, Landmarks::funfair);
        add("mall", 46, 46, Landmarks::mall);
        add("school", 48, 46, Landmarks::school);
        add("hospital", 46, 46, Landmarks::hospital);
        add("block_nordic", 50, 46, (o, l, r) -> Fabric.lot(o, l, r, "nordic", 3, 5, false));
        add("block_neon", 50, 46, (o, l, r) -> Fabric.lot(o, l, r, "jp", 4, 10, true));
        add("block_hongkong", 50, 46, (o, l, r) -> Fabric.lot(o, l, r, "hk", 5, 9, true));
        add("block_china", 50, 46, (o, l, r) -> Fabric.lot(o, l, r, "cn", 3, 5, false));
        for (String k : Sky.SHAPES) add("tower_" + k, 44, 44, (o, l, r) -> Sky.tower(o, l, r, 150, k, "spire"));
        add("windmill", 21, 25, Rural::windmill);
        add("barn", 16, 15, Rural::barn);
        add("stilt_house", 16, 15, Rural::stilt);
        add("village_pagoda", 21, 25, Rural::pagoda);
        add("rainbow_estate", 44, 44, HongKong::rainbow);
    }
    public static boolean draw(String name, Out o, Lot lot, Rand r) {
        Gen g = ALL.get(name);
        if (g == null) return false;
        g.draw(o, lot, r);
        return true;
    }
}
