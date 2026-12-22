package com.henima.amancity.core;

/** Furniture and street props. Yuushya pieces face their BACK (the wall side), so every helper takes the back direction. */
public final class Props {
    private Props() {}
    public static final String ELEVATOR = "amancity:elevator";
    static String y(String name, Dir back, String extra, String fallback) { return "yuushya:" + name + "[facing=" + back.id + extra + "]|" + fallback; }
    public static String chair(Dir back) { return y("gaming_chair", back, "", "minecraft:dark_oak_stairs[facing=" + back.id + "]"); }
    public static String seat(Dir back, String wood) { return "minecraft:" + wood + "_stairs[facing=" + back.id + "]"; }
    public static String monitor(Dir back) { return y("monitor_with_keyboard_and_mouse", back, ",form=0", "minecraft:light_weighted_pressure_plate"); }
    public static String laptop(Dir back) { return y("laptop", back, ",form=0", "minecraft:heavy_weighted_pressure_plate"); }
    public static String plant(Dir any) { return y("potted_tall_oak", any, "", "minecraft:potted_azalea_bush"); }
    static final String[] GOODS = {"candy", "potatochip", "soft_drink", "snack", "books", "milk", "wine", "jam", "magazine", "shampoo", "mug", "small_soft_drink"};
    public static String goods(int n, Dir back) { return y("goods_shelf_" + GOODS[Math.floorMod(n, GOODS.length)], back, ",form=0", "minecraft:barrel[facing=up]"); }
    public static String bin(Dir any) { return y("recycle_bin_1", any, ",form=0", "minecraft:composter"); }
    public static String hydrant(Dir any) { return y("fire_hydrant", any, "", "minecraft:red_nether_brick_wall"); }
    public static String mailbox(Dir any) { return y("vertical_mailbox", any, ",form=0", "minecraft:red_nether_brick_wall"); }
    public static String bikeRack(Dir any) { return y("bicycle_stop", any, "", "minecraft:iron_bars"); }
    public static String toilet(Dir back) { return y("toilet", back, "", "minecraft:quartz_stairs[facing=" + back.id + "]"); }
    public static String sink(Dir back) { return y("sink", back, "", "minecraft:cauldron"); }
    public static String washer(Dir back) { return y("washing_machine", back, "", "minecraft:smoker[facing=" + back.opp().id + "]"); }
    public static String fridge(Dir back, boolean upper) { return y("refrigerator", back, ",pos=" + (upper ? "top" : "bottom"), "minecraft:iron_block"); }
    public static String tv(Dir back) { return y("tv_online", back, ",form=0,pos=none", "minecraft:black_concrete"); }
    public static String till(Dir back) { return y("checkout_computer", back, "", "minecraft:heavy_weighted_pressure_plate"); }
    public static String umbrella(int n, Dir any) { return y("umbrella_" + new String[]{"red", "blue", "orange"}[Math.floorMod(n, 3)], any, "", "minecraft:" + new String[]{"red", "blue", "orange"}[Math.floorMod(n, 3)] + "_carpet"); }
    /** two blocks tall, bottom at y */
    public static void vending(Out o, int x, int y, int z, Dir back, int n) {
        String c = new String[]{"blue", "red", "gray"}[Math.floorMod(n, 3)];
        o.set(x, y, z, y("vending_machine_" + c + "_v", back, ",pos=bottom", "minecraft:" + (c.equals("gray") ? "light_gray" : c) + "_concrete"));
        o.set(x, y + 1, z, y("vending_machine_" + c + "_v", back, ",pos=top", "minecraft:sea_lantern"));
    }
}
