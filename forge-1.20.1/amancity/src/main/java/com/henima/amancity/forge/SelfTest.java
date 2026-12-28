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
 *  mega  - MegaTest, the vertical city (its own dimension).
 *  metro - MetroTest, the metropolis of the overworld.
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
    private static PlantTest mek; private static MegaTest mega; private static MetroTest metro;
    private static LiftTest lift;
    static void fail(String why) { fails++; log("FAIL " + why); }
    static void log(String s) { System.out.println("[selftest] " + s); }

    /** real overworld terrain for planning cities outside the game: quick estimate every 16 blocks, 20 x 20 km, one file per seed;
     *  and how far the estimate is from the exact height */
    private static void heights() throws java.io.IOException {
        net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator g = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator) level.getChunkSource().getGenerator(); int N = 1280;
        for (long seed : new long[]{1, 2, 3, 4, 5, 6}) {
            net.minecraft.world.level.levelgen.RandomState rs = net.minecraft.world.level.levelgen.RandomState.create(g.generatorSettings().value(), server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.NOISE), seed); long t0 = System.nanoTime(); short[] h = new short[N * N];
            java.util.stream.IntStream.range(0, N).parallel().forEach(j -> { for (int i = 0; i < N; i++) h[j * N + i] = (short) Plans.depth(rs, (i - N / 2) * 16, (j - N / 2) * 16); });
            java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(h.length * 2); for (short v : h) b.putShort(v); java.nio.file.Files.write(java.nio.file.Path.of("heights-" + seed + ".bin"), b.array()); long t1 = System.nanoTime();
            StringBuilder q = new StringBuilder(); java.util.Random r = new java.util.Random(seed); double e = 0, ab = 0; int n = 2500, wet = 0; int[] ds = new int[n];
            for (int k = 0; k < n; k++) { int i = r.nextInt(N), j = r.nextInt(N), t = g.getBaseHeight((i - N / 2) * 16, (j - N / 2) * 16, Heightmap.Types.OCEAN_FLOOR_WG, level, rs) - 1, a = h[j * N + i]; ds[k] = a - t; e += a - t; ab += Math.abs(a - t); if (a < 62 != t < 62) wet++; q.append(i).append(' ').append(j).append(' ').append(t).append(' ').append(a).append('\n'); }
            java.nio.file.Files.writeString(java.nio.file.Path.of("exact-" + seed + ".txt"), q); java.util.Arrays.sort(ds);
            log("heights " + seed + ": " + N * N + " estimates in " + (t1 - t0) / 1000000 + " ms; " + n + " exact ones in " + (System.nanoTime() - t1) / 1000000 + " ms; error mean " + String.format("%.1f", e / n) + " abs " + String.format("%.1f", ab / n) + ", 5% " + ds[n / 20] + " 50% " + ds[n / 2] + " 95% " + ds[n * 19 / 20] + ", land/water wrong " + wet);
        }
    }

    static void install() {
        MinecraftForge.EVENT_BUS.addListener(SelfTest::started);
        MinecraftForge.EVENT_BUS.addListener(SelfTest::tick);
    }
    private static void started(ServerStartedEvent e) {
        server = e.getServer();
        level = server.overworld();
        log("mode " + MODE + ", guns linked: " + (Guns.link() != null));
        if (MODE.equals("play")) return;
        if (MODE.equals("heights")) { try { heights(); } catch (Exception ex) { ex.printStackTrace(); fail("" + ex); } finish(); return; }
        if (MODE.equals("metro")) { try { metro = MetroTest.start(server); } catch (Throwable ex) { ex.printStackTrace(); fail("exception " + ex); } if (metro == null) finish(); else t = 0; return; }
        if (MODE.equals("mega")) { try { mega = MegaTest.start(server); } catch (Throwable ex) { ex.printStackTrace(); fail("exception " + ex); } if (mega == null) finish(); else t = 0; return; }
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
            // 1b) the old lift block (cities of 0.5 and before) finds its next stop, and every chest table exists
            BlockPos lp = new BlockPos(0, 250, 0);
            level.setBlock(lp, AmanCity.ELEVATOR.get().defaultBlockState(), 2); level.setBlock(lp.above(5), AmanCity.ELEVATOR.get().defaultBlockState(), 2);
            boolean lift = lp.above(5).equals(Elevator.next(level, lp, 1)) && lp.equals(Elevator.next(level, lp.above(5), -1)) && Elevator.next(level, lp, -1) == null;
            log("lift: " + lift); if (!lift) fails++;
            for (String n : new String[]{"home", "shop", "office", "metro", "temple", "food"}) {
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
            if (MODE.equals("mek")) { mek = new PlantTest(level, plan.cityNear(0, 0).flatMap(plan::siteOf).orElseThrow()); t = 0; return; }
            List<int[]> cities = plan.nearby(0, 0, true, 1);
            if (cities.isEmpty()) { log("FAIL no city found near spawn"); fails++; finish(); return; }
            cx = cities.get(0)[0]; cz = cities.get(0)[1];
            log("city at " + cx + "," + cz + " R=" + cities.get(0)[2] + " " + plan.cityType(cx, cz));
            log("monster ban at the centre: " + plan.protectedAt(cx, cz) + ", far outside: " + plan.protectedAt(cx + 5000, cz + 5000));
            if (!plan.protectedAt(cx, cz)) fails++;
            com.henima.amancity.core.Site site = plan.cityNear(cx, cz).flatMap(plan::siteOf).orElse(null);
            if (site == null) fail("no industrial site"); else { log("industrial site at " + site.x0 + "," + site.z0 + " .. " + site.x1 + "," + site.z1 + " height " + site.G + ", gate " + site.gateX + "," + site.gateZ + ", monster ban " + plan.protectedAt(site.gateX, site.gateZ));
                site.generate(new Out(site.x0 - 300, site.z0 - 300, site.x1 + 300, site.z1 + 300, -64, 320) {
                    @Override protected void put(int x, int y, int z, String q) { ForgeOut.state(q); }
                    @Override public int ground(int x, int z) { return 64; }
                    @Override public void clearAbove(int x, int z, int y, boolean all) {}
                }); }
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
            if (metro != null) { if (metro.tick()) { metro = null; t = -1; finish(); } return; }
            if (mega != null) { if (mega.tick()) { mega = null; t = -1; finish(); } return; }
            if (mek != null) { if (mek.tick()) finish(); return; }
            if (lift != null && lift.tick()) lift = null;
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
                for (int x = cx - 64; x < cx + 176; x++) for (int z = cz - 64; z < cz + 64; z++) for (int y = 40; y < 200; y++) if (level.getBlockState(new BlockPos(x, y, z)).is(AmanCity.LIFT_CALL.get())) { lifts++; if (lift == null) lift = LiftTest.at(level, new BlockPos(x, y, z)); }
                log("chests: " + chests + ", lift stops: " + lifts); if (lifts == 0 || chests == 0) fails++;
                if (lift == null) fail("no lift with four floors");
                food();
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
            if (t >= 900 && lift == null) {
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
    /** a volunteer feeds a hungry player once, tells him to wait the second time, and takes donations */
    private static void food() {
        net.minecraftforge.common.util.FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level); p.getInventory().clearContent();
        BlockPos b = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(cx, 0, cz)); LevelOut o = new LevelOut(level, cx - 1, cz - 1, cx + 1, cz + 1); o.npc(cx, b.getY(), cz, "volunteer");
        Citizen v = level.getEntitiesOfClass(Citizen.class, new AABB(cx - 2, b.getY() - 2, cz - 2, cx + 2, b.getY() + 3, cz + 2), c -> c.role() == Role.VOLUNTEER).stream().findFirst().orElse(null);
        if (v == null) { fail("no volunteer"); return; }
        com.henima.amancity.core.City c = CityLife.city(level, cx, cz).orElseThrow(); int before = CityLife.Stock.of(level).at(c, level)[0];
        CityLife.serve(v, p); int one = count(p); CityLife.serve(v, p); int two = count(p); int after = CityLife.Stock.of(level).at(c, level)[0];
        p.getInventory().selected = 0; p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 5)); p.setShiftKeyDown(true); CityLife.serve(v, p); p.setShiftKeyDown(false); int given = CityLife.Stock.of(level).at(c, level)[0]; v.discard();
        int[] bank = CityLife.at(c, CityLife.FOODBANK, cx, cz); log("food: parcel of " + one + " pieces, again at once: " + (two - one) + ", stock " + before + " -> " + after + " -> " + given + ", food bank at " + java.util.Arrays.toString(bank));
        for (net.minecraft.network.chat.Component m : CityLife.guide(level, c, cx, cz, true)) log("guide " + m.getString());
        if (one < 5 || two != one || after >= before || given != after + 5 || bank == null) fail("food bank");
    }
    private static int count(net.minecraft.world.entity.player.Player p) { int n = 0; for (net.minecraft.world.item.ItemStack s : p.getInventory().items) if (s.isEdible()) n += s.getCount(); return n; }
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
