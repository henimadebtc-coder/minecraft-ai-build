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
        add("apartment", 42, 22, (o, l, r) -> Towers.midrise(o, l, r, 7, false, true));
        add("office", 42, 22, (o, l, r) -> Towers.midrise(o, l, r, 8, true, false));
        add("konbini", 20, 22, Towers::konbini);
        add("plaza", 40, 40, Towers::plaza);
        add("japanese_house", 17, 23, Houses::japanese);
        add("machiya", 11, 22, Houses::machiya);
        add("nordic_house", 17, 23, Houses::nordic);
        add("nordic_row", 40, 18, Houses::nordicRow);
        add("villa", 44, 44, Houses::villa);
        add("gassho", 18, 16, Houses::gassho);
        add("dark_monolith", 23, 22, Modern::darkMonolith);
        add("stacked_metal", 23, 22, Modern::stackedMetal);
        add("grid_house", 18, 22, Modern::gridHouse);
        add("white_terrace", 23, 23, Modern::whiteTerrace);
        add("chapel", 62, 40, Modern::chapel);
        add("timber_pavilion", 44, 30, Modern::timberPavilion);
        add("city_hall", 102, 102, Civic::cityHall);
        add("stadium", 155, 100, Civic::stadium);
        add("park", 44, 44, (o, l, r) -> Civic.park(o, l, r, true));
        add("shrine", 44, 44, Civic::shrine);
        add("sensoji", 102, 158, Temple::sensoji);
        add("siheyuan", 26, 26, China::siheyuan);
        add("cn_temple", 44, 60, China::temple);
        add("drum_tower", 44, 44, China::drumTower);
        add("cn_garden", 44, 44, China::garden);
        add("palace", 102, 158, China::palace);
        add("hk_estate", 44, 44, (o, l, r) -> HongKong.estate(o, l, r, 120));
        add("tong_lau", 44, 44, HongKong::tongLau);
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
        add("food_bank", 44, 44, Food::bank);
        add("market", 44, 44, Food::market);
        add("greenhouse", 44, 44, Food::greenhouse);
        add("allotments", 44, 44, Food::allotments);
        add("farm_tower", 44, 44, Food::tower);
        add("reactor_hall", 120, 90, Industry::reactorHall);
        add("containment", 64, 64, Industry::containment);
        add("cooling_tower", 60, 60, Industry::coolingTower);
        add("turbine_hall", 120, 56, Industry::turbineHall);
        add("switchyard", 90, 60, Industry::switchyard);
        add("collider", 210, 168, Industry::collider);
        add("fusion_hall", 70, 70, Industry::fusionHall);
        add("refinery", 130, 80, Industry::refinery);
        add("ore_works", 130, 80, Industry::oreWorks);
        add("depot", 100, 60, Industry::depot);
        add("wind_turbine", 40, 40, Industry::windTurbine);
        add("solar_field", 60, 60, Industry::solar);
        add("police", 44, 44, Services::police);
        add("fire_station", 44, 44, Services::fire);
        add("court", 44, 44, Services::court);
        add("bank", 44, 44, Services::bank);
        add("library", 44, 44, Services::library);
        add("museum", 44, 44, Services::museum);
        add("cinema", 44, 44, Services::cinema);
        add("theatre", 44, 44, Services::theatre);
        add("sports_hall", 44, 44, Services::sports);
        add("parking", 44, 44, Services::parking);
        add("data_center", 44, 44, Services::data);
        add("capsule_hotel", 44, 44, Services::capsule);
        add("laboratory", 44, 44, Services::lab);
        add("post_office", 44, 44, Services::post);
        add("arcade", 44, 44, Services::arcade);
        add("clinic", 44, 44, Services::clinic);
        add("city_school", 44, 44, Services::school);
        add("canteen", 44, 44, Services::canteen);
        add("port", 44, 44, Services::port);
        add("rocket", 44, 44, Services::rocket);
        add("shuttle", 44, 44, Services::shuttle);
        add("control_tower", 44, 44, Services::control);
        add("geothermal", 44, 44, Services::geothermal);
        add("university", 99, 99, Services::university);
        add("station", 99, 99, Services::station);
        add("incinerator", 99, 60, Services::incinerator);
        add("waterworks", 99, 60, Services::waterworks);
        for (String k : Sky.GIANTS) add("giant_" + k, 99, 99, (o, l, r) -> Sky.tower(o, l, r, 230, k, "spire"));
        add("giant_flare", 214, 214, (o, l, r) -> Sky.tower(o, l, r, 230, "flare", "spire"));
        for (String[] g : new String[][]{{"forbidden", "214", "326"}, {"square", "214", "158"}, {"jingshan", "214", "102"}, {"cityhall2", "99", "43"}, {"culture", "152", "99"}, {"expo", "211", "99"}, {"medical", "152", "99"}, {"circuit", "379", "264"}, {"zoo", "211", "152"}, {"nuclear", "326", "208"}, {"chemical", "267", "208"}, {"logistics", "211", "99"}, {"launch", "152", "152"}, {"barracks", "211", "152"}, {"garrison", "44", "44"}, {"prison", "99", "99"}, {"warehouse", "44", "44"}, {"arena2", "99", "99"}, {"field", "46", "46"}, {"pasture", "46", "46"}, {"orchard", "46", "46"}, {"farmstead", "46", "46"}, {"ponds", "46", "46"}}) { String k = g[0]; add(k, Integer.parseInt(g[1]), Integer.parseInt(g[2]), (o, l, r) -> Grand.draw(k, o, l, r.next(), 240)); }
        add("rainbow_estate", 44, 44, HongKong::rainbow);
    }
    public static boolean draw(String name, Out o, Lot lot, Rand r) {
        Gen g = ALL.get(name);
        if (g == null) return false;
        g.draw(o, lot, r);
        return true;
    }
}
