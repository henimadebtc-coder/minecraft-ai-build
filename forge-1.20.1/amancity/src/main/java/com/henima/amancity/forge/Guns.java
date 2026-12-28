package com.henima.amancity.forge;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.fml.ModList;

/** Which gun a guard carries, and the optional link to the gun mod TaCZ (永恒枪械工坊：零).
 *  This class never names a TaCZ class: those are all in TaczGuns, which is only loaded when TaCZ is installed.
 *  Without TaCZ, or if a TaCZ version turns out to be incompatible, guards keep their swords and bows. */
public final class Guns {
    private Guns() {}

    /** what a gun mod has to be able to do for an NPC */
    interface Link {
        /** a loaded gun, or an empty stack when the installed gun packs do not have it */
        ItemStack make(Gun gun);
        /** take the gun in hand (once, before the first shot) */
        void draw(Citizen c);
        void aim(Citizen c, boolean on);
        /** pull the trigger; true when a shot left the barrel. Reloads and works the bolt when that is what is missing. */
        boolean fire(Citizen c, float pitch, float yaw);
        /** between bursts: work the bolt, change an empty magazine */
        void tend(Citizen c);
        /** no enemy around: lower the gun and top it up */
        void rest(Citizen c);
    }

    /** @param burst shots per burst, pause: ticks between bursts, range: opens fire within this many blocks, spread: aiming error in degrees */
    record Gun(String id, int weight, int burst, int pause, float range, float spread) {}

    private static final Gun
            GLOCK = new Gun("tacz:glock_17", 7, 2, 12, 20, 1.3f), MP5 = new Gun("tacz:hk_mp5a5", 3, 4, 14, 22, 1.4f),
            QBZ191 = new Gun("tacz:qbz_191", 9, 3, 14, 30, 1.0f), QBZ95 = new Gun("tacz:qbz_95", 6, 3, 14, 30, 1.0f), TYPE81 = new Gun("tacz:type_81", 2, 3, 16, 30, 1.2f),
            M4A1 = new Gun("tacz:m4a1", 8, 3, 14, 30, 1.0f), HK416 = new Gun("tacz:hk416d", 8, 3, 14, 30, 1.0f), G36K = new Gun("tacz:g36k", 5, 3, 14, 30, 1.0f),
            M249 = new Gun("tacz:m249", 2, 8, 18, 30, 1.4f),
            KAR98 = new Gun("tacz:kar98", 2, 1, 14, 40, 0.4f), SVD = new Gun("tacz:svd", 2, 1, 26, 40, 0.5f), M700 = new Gun("tacz:m700", 2, 1, 14, 40, 0.4f);
    // no gun that explodes or sets fire (rpg7, m320 ...): it would take the city apart
    private static final List<Gun> POLICE = List.of(GLOCK, MP5);
    private static final Map<String, List<Gun>> SOLDIER = Map.of(
            "cn", List.of(QBZ191, QBZ95, TYPE81, SVD, M249),
            "jp", List.of(HK416, M4A1, M249, M700),
            "hk", List.of(M4A1, HK416, M249, KAR98),
            "nordic", List.of(HK416, G36K, M249, KAR98));
    static final List<Gun> ALL = List.of(GLOCK, MP5, QBZ191, QBZ95, TYPE81, M4A1, HK416, G36K, M249, KAR98, SVD, M700);

    @Nullable private static volatile Link link;
    @Nullable static Link link() { return link; }

    /** once, while the mods load */
    static void init() {
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            link = (Link) Class.forName("com.henima.amancity.forge.TaczGuns").getDeclaredConstructor().newInstance();
            LogUtils.getLogger().info("[amancity] TaCZ found: police and soldiers carry guns");
        } catch (Throwable t) { broken(t); }
    }
    /** a TaCZ version this link does not fit: say so once and go back to swords and bows instead of crashing */
    static void broken(Throwable t) {
        link = null;
        LogUtils.getLogger().error("[amancity] this TaCZ version does not work with city guards; they use swords and bows instead", t);
    }

    record Armed(Gun gun, ItemStack stack) {}

    /** the gun this guard carries: always the same one for the same guard, in the style of the nearest city. null = no guns */
    @Nullable static Armed issue(Citizen c) {
        Link l = link;
        Role r = c.role();
        if (l == null || !r.guard) return null;
        List<Gun> list = r == Role.POLICE ? POLICE : SOLDIER.getOrDefault(culture(c), SOLDIER.get("hk"));
        int total = 0;
        for (Gun g : list) total += g.weight();
        int roll = Math.floorMod(c.getUUID().hashCode() * 0x9E3779B1 >>> 8, total), start = 0;
        while (roll >= list.get(start).weight()) roll -= list.get(start++).weight();
        try {
            for (int i = 0; i < list.size(); i++) {                 // a server may have removed guns from the pack: take the next one
                Gun g = list.get((start + i) % list.size());
                ItemStack s = l.make(g);
                if (!s.isEmpty()) return new Armed(g, s);
            }
        } catch (LinkageError e) { broken(e); }
        return null;
    }
    private static String culture(Citizen c) {
        if (!(c.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || Megas.is(level)) return "";
        return Plans.get(level, level.getChunkSource().getGenerator()).cultureNear(c.getBlockX(), c.getBlockZ());
    }

    /** the only things a guard's bullet may hurt: monsters, and whoever the guard is defending itself against */
    static boolean mayHurt(Citizen c, @Nullable Entity e) {
        if (e instanceof PartEntity<?> p) e = p.getParent();
        if (e == null || !(e instanceof net.minecraft.world.entity.LivingEntity le) || !c.canAttack(le)) return false;
        return e instanceof Enemy || e == c.getTarget();
    }
}
