package com.henima.amancity.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

/** -Damancity.selftest=play, for a real client on a flat world: puts guards in front of the camera and asks the script
 *  test-client.sh for screenshots with "[act] shot name". */
final class PlayTest {
    private static int t;
    private static Citizen officer, soldier;
    private static Mob husk;
    private static final int Y = -60;
    static void tick(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        ServerLevel level = server.overworld();
        t++;
        if ("mega".equals(System.getProperty("amancity.tour"))) { mega(server, p, t); return; }
        if ("metro".equals(System.getProperty("amancity.tour"))) { metro(server, p, t); return; }
        if (t == 2 && Boolean.getBoolean("amancity.tour")) t = 1101;                  // skip the guns
        if (t == 1) {
            for (String c : new String[]{"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "weather clear", "gamerule sendCommandFeedback false"}) run(server, c);
            p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities();
            run(server, "execute positioned 0 -60 14 rotated 0 0 run amancity build block_hongkong");
            view(p, 0, Y + 1.0, 2, 0, 6);
        }
        if (t == 200) {
            String[] g = {"tacz:glock_17", "tacz:hk_mp5a5", "tacz:qbz_191", "tacz:qbz_95", "tacz:type_81", "tacz:m4a1", "tacz:hk416d", "tacz:g36k", "tacz:m249", "tacz:kar98"};
            for (int i = 0; i < g.length; i++) {
                Citizen c = GunTest.guard(level, i < 2 ? Role.POLICE : Role.SOLDIER, 6.2 - i * 1.4, Y, 9.5, g[i]);
                c.setNoAi(true); face(c, 180);
            }
        }
        if (t == 420) shot("01_lineup");
        if (t == 460) view(p, 4.2, Y + 0.2, 6.2, 0, 8);
        if (t == 520) shot("02_lineup_close");
        if (t == 540) {
            run(server, "kill @e[type=amancity:citizen]"); run(server, "kill @e[type=item]");
            husk = EntityType.HUSK.create(level); husk.moveTo(-9, Y, 7, 90, 0); husk.setNoAi(true);
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); husk.setHealth(1000); level.addFreshEntity(husk);
            soldier = GunTest.guard(level, Role.SOLDIER, 4, Y, 7, "tacz:qbz_191");
            officer = GunTest.guard(level, Role.POLICE, 4, Y, 9.5, "tacz:glock_17");
            view(p, 1.6, Y + 0.3, 3.6, -35, 8);
        }
        // several, because a burst is short
        for (int i = 0; i < 6; i++) if (t == 640 + i * 23) shot("03_firing_" + i);
        if (t == 800) view(p, -4, Y + 0.5, 6.0, -80, 4);
        for (int i = 0; i < 4; i++) if (t == 840 + i * 23) shot("04_front_" + i);
        if (t == 940) {
            // a survival player walks into the line of fire
            SelfTest.log("target took " + (1000 - husk.getHealth()) + " damage"); if (husk.getHealth() >= 1000) SelfTest.fail("nobody fired");
            p.setGameMode(GameType.SURVIVAL); view(p, -3, Y, 7, -90, 0);
        }
        if (t == 960) shot("05_line_of_fire");
        if (t == 1100) {
            SelfTest.log("player in the line of fire: " + p.getHealth() + " health");
            if (p.getHealth() < 20) SelfTest.fail("the player was shot");
            p.setGameMode(GameType.CREATIVE); run(server, "kill @e[type=!player]"); run(server, "gamerule doDaylightCycle false");
        }
        if (t > 1100) tour(server, level, p, t - 1100);
    }
    // ---- 0.6: a lift ride, then the food bank, a flat, the reactor hall and the laboratory
    private static int bx, by, bz, bw;
    private static void put(MinecraftServer s, String name, int x, int y, int z) { run(s, "execute positioned " + x + " " + y + " " + z + " rotated 0 0 run amancity build " + name); bw = com.henima.amancity.core.Registry.SIZE.get(name)[0]; bx = x - bw / 2 + bw - 1; by = y - 1; bz = z + 3; }
    /** stand at local (u, y, v) of the building just made and look at another local point */
    private static void look(ServerPlayer p, double u, double y, double v, double u2, double y2, double v2) { double dx = u - u2, dy = y2 - y, dz = v2 - v; view(p, bx - u + .5, by + y - 1.62, bz + v + .5, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))); }
    /** find a bed upstairs and stand where the most of its room can be seen */
    private static void bedroom(ServerLevel l, ServerPlayer p) {
        double best = 0; BlockPos bed = null, eye = null; int seen = 0;
        for (BlockPos q : BlockPos.betweenClosed(bx - bw + 1, by + 5, bz, bx, by + 12, bz + 22)) {
            if (!(l.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.BedBlock) || ++seen > 12) continue;
            for (BlockPos e : BlockPos.betweenClosed(q.offset(-7, 1, -7), q.offset(7, 1, 7))) {
                double d = Math.sqrt(e.distSqr(q)); if (d < best || d < 3 || !l.getBlockState(e).isAir() || !l.getBlockState(e.below()).getCollisionShape(l, e.below()).isEmpty()) continue;
                net.minecraft.world.phys.Vec3 a = net.minecraft.world.phys.Vec3.atCenterOf(e), b = net.minecraft.world.phys.Vec3.atCenterOf(q).add(0, .4, 0);
                if (l.clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) { best = d; bed = q.immutable(); eye = e.immutable(); }
            }
        }
        if (bed == null) { SelfTest.fail("no bed in the flats"); return; }
        double dx = bed.getX() - eye.getX(), dz = bed.getZ() - eye.getZ(); view(p, eye.getX() + .5, eye.getY() - 1, eye.getZ() + .5, (float) Math.toDegrees(Math.atan2(-dx, dz)), 14);
    }
    private static BlockPos base; private static int[] fl; private static LiftCar car;
    private static void tour(MinecraftServer s, ServerLevel l, ServerPlayer p, int k) {
        if (k == 1) { view(p, 200, Y + 1, 190, 0, 0); put(s, "office", 200, Y, 200); }
        if (k == 80) {
            for (BlockPos q : BlockPos.betweenClosed(170, Y - 4, 200, 230, Y + 6, 230)) if (base == null && l.getBlockState(q).is(AmanCity.LIFT_CALL.get())) base = LiftBlocks.Call.base(l.getBlockState(q), q.immutable());
            if (base == null) { SelfTest.fail("no lift in the office block"); return; }
            fl = LiftCar.scan(l, base); net.minecraft.core.Direction f = l.getBlockState(base).getValue(LiftBlocks.FACING); BlockPos o = base.relative(f, 4); view(p, o.getX() + .5, fl[0], o.getZ() + .5, f.getOpposite().toYRot(), 5);
        }
        if (base == null && k > 80 && k < 400) return;
        if (k == 140) { shot("10_lift_closed"); car = LiftCar.call(l, base, fl[0]); }
        if (k == 230) shot("11_lift_open");
        if (k == 236) { net.minecraft.core.Direction f = l.getBlockState(base).getValue(LiftBlocks.FACING); view(p, car.getX(), fl[0], car.getZ(), f.toYRot() + 160, 12); }
        if (k == 262) { shot("12_lift_buttons"); SelfTest.log("lift open with the player inside: " + car.openAt(fl[0])); }
        if (k == 280) { p.closeContainer(); car.request(fl.length - 1); }
        if (k == 330) { SelfTest.log("riding: " + (p.getVehicle() == car) + " at " + p.getY()); if (p.getVehicle() != car) SelfTest.fail("the player does not ride"); shot("13_lift_ride"); p.setShiftKeyDown(true); }
        if (k == 520) { SelfTest.log("player at " + p.getY() + ", top floor " + fl[fl.length - 1] + ", still riding " + p.isPassenger()); if (Math.abs(p.getY() - fl[fl.length - 1]) > .3 || p.isPassenger()) SelfTest.fail("lift ride"); shot("14_lift_top"); }
        if (k == 540) { view(p, 400, Y + 1, 190, 0, 0); put(s, "food_bank", 400, Y, 200); }
        if (k == 640) look(p, bw / 2.0, 5, -14, bw / 2.0, 6, 10);
        if (k == 700) shot("20_food_bank");
        if (k == 705) look(p, bw / 2.0, 2.7, 6, bw / 2.0 + 3, 1.6, 20);
        if (k == 760) shot("21_food_bank_inside");
        if (k == 770) { view(p, 600, Y + 1, 190, 0, 0); put(s, "apartment", 600, Y, 200); }
        if (k == 860) bedroom(l, p);
        if (k == 920) shot("22_flat");
        if (k == 930) { view(p, 800, 5, 190, 0, 0); put(s, "reactor_hall", 800, 1, 200); }
        if (k == 1100) look(p, 100, 19, 30, 40, 4, 48);
        if (k == 1180) shot("30_reactor_hall");
        if (k == 1185) look(p, 90, 4, 31, 79, -7, 45);
        if (k == 1250) shot("31_reactor_core");
        if (k == 1255) look(p, 77, -6.4, 31.4, 81, -9, 44);
        if (k == 1320) shot("32_underwater_gallery");
        if (k == 1330) { view(p, 1100, 5, 190, 0, 0); put(s, "collider", 1100, 1, 200); }
        if (k == 1560) look(p, 105 + 22, -44 + 24.6, 84 - 6, 105, -44 + 14, 84);
        if (k == 1640) shot("40_detector");
        if (k == 1645) look(p, 105 + 2, -44 + 13.6, 84 - 10, 105, -44 + 15, 84);
        if (k == 1710) shot("41_phase_shifter");
        if (k == 1715) look(p, 105 + 71, -44 + 2.7, 84 - 12, 105 + 66, -44 + 2.5, 84 - 34);
        if (k == 1780) shot("42_ring");
        if (k == 1785) look(p, 40, 30, -30, 105, 5, 84);
        if (k == 1850) { shot("43_base"); SelfTest.log("[act] done"); SelfTest.finish(); }
    }
    // ---- 0.8: the metropolis. Camera south of each place, looking north over it: {place, height, distance back, pitch}
    private static final Object[][] VIEWS = {{"中央车站", 3, 6, -4}, {"中央广场", 26, 20, 14}, {"皇城", 46, 30, 22}, {"金融塔", 130, 175, 6}, {"中央公园", 60, 60, 20}, {"国际机场", 64, -215, 26}, {"动物园", 26, 14, 24}, {"核电站", 40, 30, 14}, {"物流园", 30, 40, 10}, {"电视塔", 60, 50, 2}, {"游乐园", 30, 20, 10}, {"中央车站", 120, 150, 30}};
    private static void metro(MinecraftServer s, ServerPlayer p, int k) {
        if (k == 1) { for (String c : new String[]{"time set 5000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear", "gamerule sendCommandFeedback false"}) run(s, c); return; }
        if (k == 40) { if (!Megas.metro(p, null)) SelfTest.fail("cannot enter"); SelfTest.log("in the metropolis at " + p.blockPosition()); until = k + 60; return; } if (k < 100) return; ServerLevel l = p.serverLevel(); com.henima.amancity.core.Metropolis m = Megas.town(l, p.getX(), p.getZ());
        if (stop < VIEWS.length) { Object[] q = VIEWS[stop]; com.henima.amancity.core.Metropolis n = Plans.get(l, l.getChunkSource().getGenerator()).metroNear(0, 0); com.henima.amancity.core.Metropolis.Spot o = n.spot((String) q[0]);
            if (phase == 0) { p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); view(p, o.x() + .5, n.G + (Integer) q[1], o.z() + (Integer) q[2], 180, (Integer) q[3]); until = k + (stop == VIEWS.length - 1 ? 800 : 650); phase = 1; }
            else if (phase == 1 && k >= until) { shot("80_" + (char) ('a' + stop)); SelfTest.log("view " + stop + ": mspt " + String.format("%.1f", s.getAverageTickTime()) + ", memory " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory() >> 20) + " MB"); phase = 2; until = k + 30; } else if (phase == 2 && k >= until) { phase = 0; stop++; } return; }
        int j = k - until; if (phase == 0) { Megas.metro(p, null); until = k; phase = 3; return; }
        if (j == 300) { Citizen c = l.getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(90), z -> z.role() == Role.CONDUCTOR).stream().findFirst().orElse(null); if (c == null) SelfTest.fail("no conductor at the central station"); else { face(c, 0); view(p, c.getX(), c.getY(), c.getZ() + 2.5, 180, 8); Megas.ask(c, p); } } if (j == 360) shot("81_travel"); if (j == 380) { p.closeContainer(); Citizen c = l.getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(9), z -> z.role() == Role.CONDUCTOR).stream().findFirst().orElse(null); if (c != null) Megas.go(c, p, 1); }
        if (j == 400) { SelfTest.log("after the ride: " + p.blockPosition() + " " + (Megas.town(l, p.getX(), p.getZ()) == null ? "outside" : Megas.town(l, p.getX(), p.getZ()).district(p.getBlockX(), p.getBlockZ()))); } if (j == 420) { Megas.enter(p); } if (j == 480) { if (!Megas.is(p.serverLevel())) SelfTest.fail("vertical city"); if (!Megas.home(p) || Megas.is(p.serverLevel())) SelfTest.fail("cannot go home"); SelfTest.log("home: " + p.blockPosition()); } if (j == 540) { SelfTest.log("[act] done"); SelfTest.finish(); }
    }

    // ---- 0.7: the megacity. Each stop waits until the client has drawn the chunks.
    private static final Object[][] STOPS = {      // name, x, y, z, yaw, pitch, ticks to wait; chosen for the seed 5 (test-client.sh)
        {"50_arrival", 29.5, 66d, 56.5, -90f, -8f, 700},
        {"51_axis_tower", 56.5, 68d, 56.5, -45f, -40f, 200},
        {"52_centre", 231.5, 92d, 274.5, 150f, 4f, 300},
        {"53_centre2", 77.5, 92d, 245.5, 165f, 4f, 300},
        {"54_sky_deck", 124.5, 605d, 213.5, -135f, 8f, 400},
        {"55_sky_deck2", 179.5, 578d, 91.5, 60f, 6f, 300},
        {"56_clouds", 125.5, 1098d, 61.5, 90f, 8f, 400},
        {"57_port", 152.5, 1618d, 97.5, -105f, 8f, 400},
        {"58_under", 31.5, -372d, 197.5, -60f, 0f, 400},
        {"58_under2", 157.5, -372d, 90.5, 90f, -6f, 300},
        {"59_works", 155.5, -842d, 61.5, 45f, 8f, 400},
        {"60_farms", 238.5, -1302d, 240.5, 45f, 8f, 400},
        {"61_root", 166.5, -1882d, 259.5, -105f, 4f, 400},
        {"62_pit", 420.5, 62d, 420.5, -45f, 35f, 700},
        {"63_tree_of_life", 460.5, -1860d, 440.5, -45f, -8f, 400},
        {"64_neon", -510.5, 82d, 149.5, 135f, 2f, 700},
        {"65_pyramid", 756.5, 92d, 1357.5, 60f, -6f, 900}};
    private static int stop = 0, until = 0, phase = 0; private static LiftCar express; private static BlockPos call; private static double from;
    private static void mega(MinecraftServer s, ServerPlayer p, int k) {
        if (k == 1) { for (String c : new String[]{"time set 5000", "gamerule doDaylightCycle false", "weather clear", "gamerule sendCommandFeedback false"}) run(s, c); return; }
        if (k == 40) { if (!Megas.enter(p)) SelfTest.fail("cannot enter"); SelfTest.log("in " + p.level().dimension().location() + " at " + p.blockPosition()); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); until = k + 60; return; }
        if (k < 100) return; ServerLevel l = p.serverLevel();
        if (stop < STOPS.length) {
            Object[] q = STOPS[stop];
            if (phase == 0) { view(p, (Double) q[1], (Double) q[2], (Double) q[3], (Float) q[4], (Float) q[5]); until = k + (Integer) q[6]; phase = 1; }
            else if (phase == 1 && k >= until) { shot((String) q[0]); SelfTest.log(q[0] + ": mspt " + String.format("%.1f", s.getAverageTickTime()) + ", memory " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory() >> 20) + " MB"); phase = 2; until = k + 30; }
            if (phase == 2 && k >= until) { phase = 0; stop++; } return;
        }
        // the conductor's list, then a ride on the express lift
        int j = k - until; int[] g = com.henima.amancity.core.Mega.gate(0, 0);
        if (phase == 0) { view(p, g[0] + .5, 65, g[1] + .5, 180, 0); until = k; phase = 3; return; }
        if (j == 500) { Citizen c = l.getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(40), z -> z.role() == Role.CONDUCTOR).stream().findFirst().orElse(null); if (c == null) { SelfTest.fail("no conductor at the gate"); } else { face(c, 0); view(p, c.getX(), c.getY(), c.getZ() + 2.5, 180, 8); Megas.ask(c, p); } }
        if (j == 560) shot("70_travel");
        if (j == 580) {
            p.closeContainer(); for (BlockPos b : BlockPos.betweenClosed(g[0] - 34, 65, g[1] - 50, g[0] + 34, 68, g[1] + 6)) { if (call != null || !l.getBlockState(b).is(AmanCity.LIFT_CALL.get())) continue; BlockPos a = LiftCar.baseOf(l, LiftBlocks.Call.base(l.getBlockState(b), b.immutable())); if (a == null) continue; int[] f = LiftCar.scan(l, a); if (f[f.length - 1] - f[0] > 3000) call = a; }
            if (call == null) { SelfTest.fail("no express lift"); SelfTest.finish(); return; } net.minecraft.core.Direction f = l.getBlockState(call.atY(65)).getValue(LiftBlocks.FACING); BlockPos o = call.atY(65).relative(f, 4); view(p, o.getX() + .5, 65, o.getZ() + .5, f.getOpposite().toYRot(), 0); express = LiftCar.call(l, call, 65);
        }
        if (j == 700) shot("71_express_door");
        if (j == 705) { view(p, express.getX(), 65, express.getZ(), l.getBlockState(call.atY(65)).getValue(LiftBlocks.FACING).toYRot() + 160, 10); p.getAbilities().flying = false; p.onUpdateAbilities(); }
        if (j == 725) { express.panel(p); } if (j == 745) shot("72_express_panel");
        if (j == 750) { p.closeContainer(); from = p.getY(); express.request(express.count() - 1); }
        if (j == 850) { SelfTest.log("express: riding " + (p.getVehicle() == express) + ", at " + (int) p.getY() + " after 100 ticks"); shot("73_express_ride"); if (p.getVehicle() != express || p.getY() < from + 150) SelfTest.fail("express ride"); }
        if (j == 1500) { SelfTest.log("express: player at " + p.getY() + ", riding " + p.isPassenger()); shot("74_express_top"); if (p.getY() < 1590) SelfTest.fail("did not get to the top"); if (!Megas.home(p) || Megas.is(p.serverLevel())) SelfTest.fail("cannot go home"); SelfTest.log("home: " + p.level().dimension().location() + " " + p.blockPosition()); }
        if (j == 1560) { SelfTest.log("[act] done"); SelfTest.finish(); }
    }
    private static void shot(String n) { SelfTest.log("[act] shot " + n); }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) { p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch); }
    private static void face(LivingEntity e, float yaw) { e.setYRot(yaw); e.yRotO = yaw; e.yBodyRot = e.yBodyRotO = yaw; e.yHeadRot = e.yHeadRotO = yaw; }
    private static void run(MinecraftServer s, String c) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c); }
}
