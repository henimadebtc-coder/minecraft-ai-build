package com.henima.amancity.forge;

/** NPC jobs. radius = how far from home they wander; guard = fights monsters. */
public enum Role {
    RESIDENT("resident", "居民", 6, 18, false, false),
    SHOPKEEPER("shopkeeper", "店主", 3, 3, false, true),
    CHEF("chef", "厨师", 2, 3, false, true),
    OFFICE("office", "上班族", 3, 20, false, false),
    POLICE("police", "警察", 2, 40, true, false),
    SOLDIER("soldier", "士兵", 2, 24, true, false),
    FARMER("farmer", "农民", 2, 14, false, true),
    MONK("monk", "僧人", 2, 10, false, true),
    // new jobs go at the end: saved NPCs remember the number
    VOLUNTEER("volunteer", "志愿者", 2, 2, false, false),
    ENGINEER("engineer", "工程师", 2, 8, false, false),
    WORKER("worker", "工人", 2, 10, false, false),
    SCIENTIST("scientist", "科学家", 2, 8, false, false),
    CONDUCTOR("conductor", "站务员", 2, 2, false, false);

    public final String id, zh;
    public final int variants, radius;
    public final boolean guard, trades;
    Role(String id, String zh, int variants, int radius, boolean guard, boolean trades) {
        this.id = id; this.zh = zh; this.variants = variants; this.radius = radius; this.guard = guard; this.trades = trades;
    }
    public static Role of(String id) {
        for (Role r : values()) if (r.id.equals(id)) return r;
        return RESIDENT;
    }
}
