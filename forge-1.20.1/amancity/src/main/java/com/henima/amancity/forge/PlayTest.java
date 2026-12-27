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
    private static void shot(String n) { SelfTest.log("[act] shot " + n); }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) { p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch); }
    private static void face(LivingEntity e, float yaw) { e.setYRot(yaw); e.yRotO = yaw; e.yBodyRot = e.yBodyRotO = yaw; e.yHeadRot = e.yHeadRotO = yaw; }
    private static void run(MinecraftServer s, String c) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c); }
}
