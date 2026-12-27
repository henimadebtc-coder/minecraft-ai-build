package com.henima.amancity.forge;

import com.henima.amancity.core.Lot;
import com.henima.amancity.core.Out;
import com.henima.amancity.core.Dir;
import com.henima.amancity.core.Rand;
import com.henima.amancity.core.Registry;
import com.henima.amancity.core.WorldPlan;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;

/** Runs only with -Damancity.selftest=... (CI, see test-server.sh):
 *  city  - checks every block id against the real 1.20.1 registry, generates the nearest city, counts its citizens, lets a
 *          monster loose next to a guard and checks that it gets killed. Guards must carry sword and bow (no TaCZ installed).
 *  guns  - the same world again with TaCZ: the guards saved earlier and those in new chunks must carry guns; then GunTest.
 *  after - the same world with TaCZ removed: everything loads and the guards are back to sword and bow.
 *  play  - PlayTest, with a real client. */
final class SelfTest {
    private SelfTest() {}
    private static MinecraftServer server;
    private static ServerLevel level;
    private static int t = -1, fails;
    private static int cx, cz;
    private static Husk husk;
    private static final String MODE = System.getProperty("amancity.selftest", "city");
    private static GunTest range;
    static void fail(String why) { fails++; log("FAIL " + why); }
    static void log(String s) { System.out.println("[selftest] " + s); }

    static void install() {
        MinecraftForge.EVENT_BUS.addListener(SelfTest::started);
        MinecraftForge.EVENT_BUS.addListener(SelfTest::tick);
    }
    private static void started(ServerStartedEvent e) {
        server = e.getServer();
        level = server.overworld();
        log("mode " + MODE + ", guns linked: " + (Guns.link() != null));
        if (MODE.equals("play")) return;
        try {
            if (Guns.link() != null != MODE.equals("guns")) fail("gun link");
            if (!MODE.equals("after")) {
            // 1) every building, drawn into nowhere, so every block string is parsed by the real registry
            Out probe = new Out(-2000, -2000, 2000, 2000, -64, 320) {
                @Override protected void put(int x, int y, int z, String s) { ForgeOut.state(s); }
                @Override public int ground(int x, int z) { return 64; }
                @Override public void clearAbove(int x, int z, int y, boolean all) {}
            };
            for (Map.Entry<String, int[]> b : Registry.SIZE.entrySet()) {
                for (Dir d : Dir.values()) Registry.draw(b.getKey(), probe, new Lot(0, 0, b.getValue()[0] - 1, b.getValue()[1] - 1, 64, d), new Rand(7));
            }
            log("buildings drawn: " + Registry.SIZE.size());
            // 1b) the lift finds its next stop, and every chest table exists
            BlockPos lp = new BlockPos(0, 250, 0);
            level.setBlock(lp, AmanCity.ELEVATOR.get().defaultBlockState(), 2); level.setBlock(lp.above(5), AmanCity.ELEVATOR.get().defaultBlockState(), 2);
            boolean lift = lp.above(5).equals(Elevator.next(level, lp, 1)) && lp.equals(Elevator.next(level, lp.above(5), -1)) && Elevator.next(level, lp, -1) == null;
            log("lift: " + lift); if (!lift) fails++;
            for (String n : new String[]{"home", "shop", "office", "metro", "temple"}) {
                net.minecraft.world.level.storage.loot.LootTable lt = server.getLootData().getLootTable(new net.minecraft.resources.ResourceLocation("amancity", "chests/" + n));
                int items = lt == net.minecraft.world.level.storage.loot.LootTable.EMPTY ? 0 : lt.getRandomItems(new net.minecraft.world.level.storage.loot.LootParams.Builder(level).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST)).size();
                log("chest table " + n + ": " + items + " stacks"); if (items == 0) fails++;
            }
            // 1c) every kind of city, so that streets, metro, river and boats are parsed too
            Out near = new Out(-420, -420, 420, 420, -64, 320) {
                @Override protected void put(int x, int y, int z, String q) { ForgeOut.state(q); }
                @Override public int ground(int x, int z) { return 64; }
                @Override public void clearAbove(int x, int z, int y, boolean all) {}
            };
            for (String c : new String[]{"jp", "nordic", "hk", "cn"}) for (com.henima.amancity.core.City.Layout l : com.henima.amancity.core.City.Layout.values()) {
                com.henima.amancity.core.Sampler flat = new com.henima.amancity.core.Sampler() { public int height(int x, int z) { return 70 + (int) (8 * Math.sin(x / 90.0)); } public int seaLevel() { return 63; } };
                new com.henima.amancity.core.City(0, 0, 330, 70, 4L, c, l, flat).generate(near);
            }
            log("cities drawn: 12, unknown blocks: " + ForgeOut.UNKNOWN.size());
            }
            // 2) the nearest city
            WorldPlan plan = Plans.get(level, level.getChunkSource().getGenerator());
            List<int[]> cities = plan.nearby(0, 0, true, 1);
            if (cities.isEmpty()) { log("FAIL no city found near spawn"); fails++; finish(); return; }
            cx = cities.get(0)[0]; cz = cities.get(0)[1];
            log("city at " + cx + "," + cz + " R=" + cities.get(0)[2] + " " + plan.cityType(cx, cz));
            log("monster ban at the centre: " + plan.protectedAt(cx, cz) + ", far outside: " + plan.protectedAt(cx + 5000, cz + 5000));
            if (!plan.protectedAt(cx, cz)) fails++;
            long t0 = System.currentTimeMillis();
            for (int dx = -4; dx <= 11; dx++) for (int dz = -4; dz <= 4; dz++) {
                level.setChunkForced((cx >> 4) + dx, (cz >> 4) + dz, true);
                level.getChunk((cx >> 4) + dx, (cz >> 4) + dz);
            }
            // more of the city, generated while TaCZ is there
            if (MODE.equals("guns")) for (int dx = -4; dx <= 11; dx++) for (int dz = 5; dz <= 12; dz++) { level.setChunkForced((cx >> 4) + dx, (cz >> 4) + dz, true); level.getChunk((cx >> 4) + dx, (cz >> 4) + dz); }
            log("generated or loaded the chunks in " + (System.currentTimeMillis() - t0) + " ms");
            t = 0;
        } catch (Throwable ex) {
            log("FAIL exception " + ex);
            ex.printStackTrace();
            fails++;
            finish();
        }
    }
    private static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (MODE.equals("play")) { try { PlayTest.tick(server); } catch (Throwable ex) { ex.printStackTrace(); fail("exception " + ex); finish(); } return; }
        if (t < 0) return;
        t++;
        try {
            if (t == 200) {
                List<Citizen> all = level.getEntitiesOfClass(Citizen.class, new AABB(cx - 72, level.getMinBuildHeight(), cz - 72, cx + 72, level.getMaxBuildHeight(), cz + 72));
                Map<String, Integer> count = new TreeMap<>();
                for (Citizen c : all) count.merge(c.role().id, 1, Integer::sum);
                log("citizens in the 9x9 chunks: " + all.size() + " " + count);
                weapons(all, "in the 9x9 chunks");
                if (MODE.equals("guns")) weapons(level.getEntitiesOfClass(Citizen.class, new AABB(cx - 72, level.getMinBuildHeight(), cz + 80, cx + 200, level.getMaxBuildHeight(), cz + 224)), "in chunks generated just now");
                if (MODE.equals("after")) { finish(); return; }
                int chests = 0, lifts = 0;
                for (int dx = -4; dx <= 11; dx++) for (int dz = -4; dz <= 4; dz++) for (net.minecraft.world.level.block.entity.BlockEntity be : level.getChunk((cx >> 4) + dx, (cz >> 4) + dz).getBlockEntities().values()) if (be instanceof net.minecraft.world.level.block.entity.ChestBlockEntity) chests++;
                for (int x = cx - 64; x < cx + 176; x++) for (int z = cz - 64; z < cz + 64; z++) for (int y = 40; y < 200; y++) if (Elevator.isLift(level, new BlockPos(x, y, z))) lifts++;
                log("chests: " + chests + ", lift stops: " + lifts); if (lifts == 0 || chests == 0) fails++;
                if (all.isEmpty()) { log("FAIL no citizens"); fails++; }
                Citizen guard = all.stream().filter(c -> c.role().guard).findFirst().orElse(null);
                if (guard == null) { log("no guard close by; spawning a police officer"); BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(cx, 0, cz));
                    LevelOut o = new LevelOut(level, cx - 2, cz - 2, cx + 2, cz + 2); o.npc(cx, p.getY(), cz, "police");
                    guard = level.getEntitiesOfClass(Citizen.class, new AABB(cx - 3, p.getY() - 3, cz - 3, cx + 3, p.getY() + 3, cz + 3)).stream().findFirst().orElse(null); }
                if (guard != null) {
                    husk = EntityType.HUSK.create(level);
                    husk.moveTo(guard.getX() + 4, guard.getY(), guard.getZ() + 1, 0, 0);
                    level.addFreshEntity(husk);
                    log("husk let loose next to a " + guard.role().id + " at " + guard.blockPosition());
                }
            }
            if (t == 220 && MODE.equals("guns")) { range = new GunTest(level, cx, cz); range.build(); }
            if (t > 220 && range != null) { if (!range.tick()) return; range = null; }
            if (t >= 900) {
                if (husk != null) { log("husk dead after 35 s: " + !husk.isAlive()); if (husk.isAlive()) fails++; }
                if (net.minecraftforge.fml.ModList.get().isLoaded("yuushya")) log("yuushya ids or properties that do not exist: " + ForgeOut.YUUSHYA.size() + " " + ForgeOut.YUUSHYA);
                if (!ForgeOut.UNKNOWN.isEmpty()) { log("unknown blocks: " + ForgeOut.UNKNOWN); fails++; }
                finish();
            }
        } catch (Throwable ex) {
            log("FAIL exception " + ex);
            ex.printStackTrace();
            fails++;
            finish();
        }
    }
    private static void weapons(List<Citizen> all, String where) {
        Map<String, Integer> held = new TreeMap<>();
        int wrong = 0;
        for (Citizen c : all) {
            boolean gun = GunTest.holdsGun(c);
            if (c.role().guard) held.merge(c.role().id + " " + (gun ? c.getMainHandItem().getOrCreateTag().getString("GunId") : c.getMainHandItem().getItem().toString()), 1, Integer::sum);
            if (gun != (c.role().guard && MODE.equals("guns"))) wrong++;
        }
        log("weapons " + where + ": " + held + ", wrong: " + wrong);
        if (wrong > 0) fail("weapons " + where);
    }
    static void finish() {
        log("RESULT " + (fails == 0 ? "PASS" : "FAIL (" + fails + ")"));
        t = -1;
        server.halt(false);
    }
}
