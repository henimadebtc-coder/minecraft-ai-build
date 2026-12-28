package com.henima.amancity.core;

/** Where blocks go. One Out covers one chunk column (minX..maxX, minZ..maxZ inclusive); everything
 *  outside is silently ignored, so building code can draw whole buildings without caring about chunks.
 *  Block states are strings like "minecraft:oak_stairs[facing=north]"; "a|b" means use a if that block
 *  exists in this game, otherwise b. */
public abstract class Out {
    public final int minX, minZ, maxX, maxZ, minY, maxY;
    protected Out(int minX, int minZ, int maxX, int maxZ, int minY, int maxY) {
        this.minX = minX; this.minZ = minZ; this.maxX = maxX; this.maxZ = maxZ; this.minY = minY; this.maxY = maxY;
    }
    protected abstract void put(int x, int y, int z, String state);
    /** highest solid natural block (ignores leaves, logs, plants, snow layers and fluids) */
    public abstract int ground(int x, int z);
    /** remove everything above y in this column; all=false keeps fluids and solid terrain (only plants/trees go) */
    public abstract void clearAbove(int x, int z, int y, boolean all);

    public final boolean in(int x, int z) { return x >= minX && x <= maxX && z >= minZ && z <= maxZ; }
    public final boolean touches(int x0, int z0, int x1, int z1) {
        return Math.max(x0, x1) >= minX && Math.min(x0, x1) <= maxX && Math.max(z0, z1) >= minZ && Math.min(z0, z1) <= maxZ;
    }
    public final void set(int x, int y, int z, String s) {
        if (x >= minX && x <= maxX && z >= minZ && z <= maxZ && y >= minY && y < maxY) put(x, y, z, s);
    }
    public final void box(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        int ax = Math.max(Math.min(x0, x1), minX), bx = Math.min(Math.max(x0, x1), maxX);
        int az = Math.max(Math.min(z0, z1), minZ), bz = Math.min(Math.max(z0, z1), maxZ);
        int ay = Math.max(Math.min(y0, y1), minY), by = Math.min(Math.max(y0, y1), maxY - 1);
        for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) for (int y = ay; y <= by; y++) put(x, y, z, s);
    }
    /** ask for a city NPC standing with its feet at (x, y, z); roles: resident, shopkeeper, chef, office,
     *  police, soldier, farmer, monk ... or "mob:cow" for an animal. Only positions inside this chunk are used, so each NPC appears once. */
    public final void npc(int x, int y, int z, String role) {
        if (x >= minX && x <= maxX && z >= minZ && z <= maxZ && y > minY && y < maxY - 2) spawn(x, y, z, role);
    }
    /** the game adapter creates the entity here; previews ignore it */
    protected void spawn(int x, int y, int z, String role) {}
    /** a chest with random loot: home, shop, office, metro, temple */
    public final void chest(int x, int y, int z, Dir front, String table) {
        if (x >= minX && x <= maxX && z >= minZ && z <= maxZ && y > minY && y < maxY - 1) { put(x, y, z, "minecraft:chest[facing=" + front.id + "]"); loot(x, y, z, table); }
    }
    protected void loot(int x, int y, int z, String table) {}
    /** a wall sign facing `front` (readable from there) hung on the block behind it; up to four short lines */
    public final void sign(int x, int y, int z, Dir front, String... lines) {
        if (x >= minX && x <= maxX && z >= minZ && z <= maxZ && y > minY && y < maxY - 1) { put(x, y, z, "minecraft:oak_wall_sign[facing=" + front.id + "]"); text(x, y, z, lines); }
    }
    protected void text(int x, int y, int z, String[] lines) {}
    public final void air(int x0, int y0, int z0, int x1, int y1, int z1) { box(x0, y0, z0, x1, y1, z1, "minecraft:air"); }
}
