package com.henima.amancity.forge;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.registries.ForgeRegistries;

/** Part of the self test, only with TaCZ installed: a shooting range high above the city. Every gun a guard can carry has
 *  a lane with a tough husk at the far end, glass behind it and a villager beside it or right in the line of fire; next to
 *  the range a police officer and a soldier fight live monsters with a villager and a cat around. In the last lane a soldier
 *  is made to shoot straight at a villager and at the glass, which must do nothing.
 *  With -Damancity.selftest.old (an older TaCZ) guns that its pack does not have yet are skipped, otherwise they are an error. */
final class GunTest {
    private static final int LEN = 18, W = 6, LIMIT = 2000;
    private final ServerLevel level;
    private final int x0, y, z0;
    private int t, shots;
    private Citizen clumsy;
    private Mob victim;
    private final List<Lane> lanes = new ArrayList<>();
    private final List<Mob> monsters = new ArrayList<>();
    private final List<LivingEntity> friends = new ArrayList<>();
    private static final class Lane { Guns.Gun gun; Citizen shooter; Mob husk, villager; boolean inLine, reloaded; int dead = -1; }

    GunTest(ServerLevel level, int cx, int cz) { this.level = level; x0 = cx - 34; y = 240; z0 = cz - 50; }
    private static void log(String s) { SelfTest.log(s); }
    static boolean holdsGun(LivingEntity e) { return "tacz".equals(ForgeRegistries.ITEMS.getKey(e.getMainHandItem().getItem()).getNamespace()); }
    private void set(int x, int yy, int z, BlockState s) { level.setBlock(new BlockPos(x, yy, z), s, 2); }

    static Citizen guard(ServerLevel level, Role r, double x, double y, double z, String gun) {
        Citizen c = AmanCity.CITIZEN.get().create(level);
        c.moveTo(x, y, z, 0, 0);
        c.setup(r, BlockPos.containing(x, y, z), level.getRandom());
        if (gun != null) for (Guns.Gun g : Guns.ALL) if (g.id().equals(gun)) {
            ItemStack s = Guns.link().make(g);
            if (s.isEmpty()) SelfTest.fail("the gun pack has no " + gun); else c.equip(new Guns.Armed(g, s));
        }
        level.addFreshEntity(c);
        return c;
    }
    private <T extends Mob> T mob(EntityType<T> type, double x, double z, boolean ai) {
        T m = type.create(level);
        m.moveTo(x, y + 1, z, 180, 0);
        m.setNoAi(!ai); m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }

    void build() {
        BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState(), wall = Blocks.STONE_BRICKS.defaultBlockState(), glass = Blocks.GLASS.defaultBlockState();
        List<Guns.Gun> guns = new ArrayList<>(Guns.ALL);
        guns.removeIf(g -> {
            if (!Guns.link().make(g).isEmpty()) return false;
            if (System.getProperty("amancity.selftest.old") != null) log("not in this gun pack, skipped: " + g.id()); else SelfTest.fail("the gun pack has no " + g.id());
            return true;
        });
        int n = guns.size();
        for (int x = x0; x <= x0 + (n + 1) * W; x++) for (int z = z0; z <= z0 + LEN; z++) {
            set(x, y, z, floor);
            for (int h = 1; h <= 5; h++) set(x, y + h, z, Blocks.AIR.defaultBlockState());
            for (int h = 1; h <= 4; h++) if ((x - x0) % W == 0 || z == z0) set(x, y + h, z, wall); else if (z == z0 + LEN) set(x, y + h, z, glass);
        }
        for (int i = 0; i < n; i++) {
            Lane l = new Lane();
            l.gun = guns.get(i); l.inLine = i % 2 == 1;
            double mx = x0 + i * W + 3.5;
            l.husk = mob(EntityType.HUSK, mx, z0 + 16.5, false);
            l.husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(l.gun.id().endsWith("m249") ? 700 : 300);
            l.husk.setHealth(l.husk.getMaxHealth());
            l.villager = l.inLine ? mob(EntityType.VILLAGER, mx, z0 + 9.5, false) : mob(EntityType.VILLAGER, mx + 1.4, z0 + 15.5, false);
            l.shooter = guard(level, i < 2 ? Role.POLICE : Role.SOLDIER, mx, y + 1, z0 + 2.5, l.gun.id());
            lanes.add(l);
        }
        clumsy = guard(level, Role.SOLDIER, x0 + n * W + 3.5, y + 1, z0 + 2.5, "tacz:m4a1");
        clumsy.setNoAi(true);
        victim = mob(EntityType.VILLAGER, x0 + n * W + 3.5, z0 + 9.5, false);
        // the open fight
        int fx = x0 + 20, fz = z0 + LEN + 12;
        for (int x = fx; x <= fx + 28; x++) for (int z = fz; z <= fz + 28; z++) {
            set(x, y, z, floor);
            if (x == fx || z == fz || x == fx + 28 || z == fz + 28) for (int h = 1; h <= 4; h++) set(x, y + h, z, wall);
        }
        friends.add(guard(level, Role.POLICE, fx + 12.5, y + 1, fz + 5.5, null));
        friends.add(guard(level, Role.SOLDIER, fx + 16.5, y + 1, fz + 5.5, null));
        friends.add(guard(level, Role.RESIDENT, fx + 14.5, y + 1, fz + 8.5, null));
        friends.add(mob(EntityType.VILLAGER, fx + 11.5, fz + 12.5, true));
        friends.add(mob(EntityType.CAT, fx + 17.5, fz + 12.5, true));
        for (int i = 0; i < 4; i++) monsters.add(mob(EntityType.HUSK, fx + 6.5 + i * 5, fz + 24.5, true));
        monsters.add(mob(EntityType.CREEPER, fx + 14.5, fz + 25.5, true));

        Citizen c = lanes.get(0).shooter;
        boolean rule = Guns.mayHurt(c, lanes.get(0).husk) && !Guns.mayHurt(c, lanes.get(0).villager) && !Guns.mayHurt(c, lanes.get(1).shooter)
                && !Guns.mayHurt(c, friends.get(4)) && !Guns.mayHurt(c, FakePlayerFactory.getMinecraft(level)) && !Guns.mayHurt(c, null);
        log("guards may hurt monsters only: " + rule);
        if (!rule) SelfTest.fail("wrong idea of who may be hurt");
        log("shooting range ready: " + n + " guns; in the open fight: " + friends.get(0).getMainHandItem().getTag() + " and " + friends.get(1).getMainHandItem().getTag());
    }

    /** true when finished */
    boolean tick() {
        t++;
        if (t == 5) Guns.link().draw(clumsy);
        if (t > 40 && t < 400 && Guns.link().fire(clumsy, t % 60 < 30 ? 3.4f : 0f, t % 60 < 30 ? 0f : 7f)) shots++;
        boolean all = true;
        for (Lane l : lanes) {
            if (l.dead >= 0) continue;
            if (!l.husk.isAlive()) { l.dead = t; continue; }
            all = false;
            var tag = l.shooter.getMainHandItem().getTag();
            if (tag != null && tag.contains("DummyAmmo") && tag.getInt("DummyAmmo") < 600) l.reloaded = true;
        }
        if ((!all || monsters.stream().anyMatch(Entity::isAlive)) && t < LIMIT) return false;
        for (Lane l : lanes) {
            boolean villager = l.villager.isAlive() && l.villager.getHealth() >= l.villager.getMaxHealth();
            boolean ok = l.dead >= 0 && villager && (l.reloaded || l.gun.id().endsWith("m249"));
            log((ok ? "ok   " : "FAIL ") + l.gun.id() + ": husk " + (l.dead >= 0 ? "dead after " + l.dead / 20 + " s" : "still has " + l.husk.getHealth() + " health")
                    + ", reloaded " + l.reloaded + ", villager " + (l.inLine ? "in the line of fire" : "beside the target") + " unhurt " + villager
                    + (ok ? "" : "; gun " + l.shooter.getMainHandItem().getTag() + " target " + l.shooter.getTarget() + " at " + l.shooter.position()));
            if (!ok) SelfTest.fail(l.gun.id());
        }
        boolean unhurt = victim.isAlive() && victim.getHealth() >= victim.getMaxHealth();
        log("soldier made to shoot at a villager and at glass: " + shots + " shots, villager unhurt " + unhurt);
        if (shots < 40 || !unhurt) SelfTest.fail("friendly fire");
        int broken = 0;
        for (int x = x0; x < x0 + (lanes.size() + 1) * W; x++) for (int h = 1; h <= 4; h++) if ((x - x0) % W != 0 && !level.getBlockState(new BlockPos(x, y + h, z0 + LEN)).is(Blocks.GLASS)) broken++;
        log("glass panes shot out behind the targets: " + broken);
        if (broken > 0) SelfTest.fail("glass");
        long left = monsters.stream().filter(Entity::isAlive).count();
        log("open fight: monsters left " + left + " of " + monsters.size() + ", health of police/soldier/resident/villager/cat: "
                + friends.stream().map(f -> f.isAlive() ? f.getHealth() + "/" + f.getMaxHealth() : "dead").toList());
        if (left > 0 || friends.stream().anyMatch(f -> !f.isAlive())) SelfTest.fail("open fight");
        for (Entity e : level.getEntities((Entity) null, new AABB(x0 - 5, y - 5, z0 - 5, x0 + 90, y + 20, z0 + 70), e -> !(e instanceof net.minecraft.world.entity.player.Player))) e.discard();
        return true;
    }
}
