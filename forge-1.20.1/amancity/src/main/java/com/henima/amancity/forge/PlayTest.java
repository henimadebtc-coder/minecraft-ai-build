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
            SelfTest.log("[act] done");
            SelfTest.finish();
        }
    }
    private static void shot(String n) { SelfTest.log("[act] shot " + n); }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) { p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch); }
    private static void face(LivingEntity e, float yaw) { e.setYRot(yaw); e.yRotO = yaw; e.yBodyRot = e.yBodyRotO = yaw; e.yHeadRot = e.yHeadRotO = yaw; }
    private static void run(MinecraftServer s, String c) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c); }
}
