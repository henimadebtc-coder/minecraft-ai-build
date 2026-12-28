package com.henima.amancity.forge;

import com.henima.amancity.core.Metropolis;
import com.henima.amancity.core.WorldPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/** The metropolis in a normal overworld on a real server: is there one, do its places generate, how long does it take, are
 *  people and animals there; and that worlds started before 0.8 keep the land they know. */
final class MetroTest {
    private final ServerLevel l; private final Metropolis m; private final List<Metropolis.Spot> todo = new ArrayList<>(); private int t, at; private final List<long[]> forced = new ArrayList<>();
    static MetroTest start(net.minecraft.server.MinecraftServer s) {
        ServerLevel l = s.overworld(); WorldPlan p = Plans.get(l, l.getChunkSource().getGenerator()); boolean old = Boolean.getBoolean("amancity.selftest.old"); long t0 = System.nanoTime(); Metropolis m = p.metroNear(0, 0); long ms = (System.nanoTime() - t0) / 1000000;
        if (m == null) { SelfTest.fail("no metropolis"); return null; } int d = Math.max(Math.abs(m.cx), Math.abs(m.cz)); SelfTest.log("metropolis at " + m.cx + "," + m.cz + ", ground " + m.G + ", " + m.spots.size() + " places, planned in " + ms + " ms" + (old ? ", old world" : ""));
        if (old ? d < 12000 : d > 7700) SelfTest.fail("wrong distance " + d); if (m.spots.size() < 25) SelfTest.fail("only " + m.spots.size() + " places"); List<int[]> near = p.nearby(0, 0, true, 5); SelfTest.log("first in the list of cities: " + p.cityType(near.get(0)[0], near.get(0)[1]) + " " + near.get(0)[0] + "," + near.get(0)[1]);
        if (old) { if (p.metroAt(3000, 3000) != null) SelfTest.fail("metropolis near the start of an old world"); return null; } return new MetroTest(l, m);
    }
    private MetroTest(ServerLevel l, Metropolis m) { this.l = l; this.m = m; for (String n : new String[]{"中央广场", "中央车站", "国际机场", "动物园", "核电站", "金融塔", "物流园", "中央公园"}) todo.add(m.spot(n)); }
    boolean tick() {
        if (t++ % 60 != 0) return false; if (at < todo.size()) { visit(todo.get(at++)); return false; }
        Map<String, Integer> who = new TreeMap<>(); int chests = 0, signs = 0; for (Entity e : l.getAllEntities()) { if (e instanceof Citizen c) who.merge(c.role().id, 1, Integer::sum); else if (e instanceof net.minecraft.world.entity.animal.Animal || e instanceof net.minecraft.world.entity.animal.WaterAnimal) who.merge("animal " + net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath(), 1, Integer::sum); }
        for (long[] f : forced) for (var b : l.getChunk((int) f[0], (int) f[1]).getBlockEntities().values()) { if (b instanceof ChestBlockEntity) chests++; if (b instanceof SignBlockEntity) signs++; }
        SelfTest.log("who is there: " + who); SelfTest.log("chests " + chests + ", signs " + signs + "; mspt with " + forced.size() + " chunks loaded " + String.format("%.1f", l.getServer().getAverageTickTime()));
        if (!ForgeOut.UNKNOWN.isEmpty()) SelfTest.fail("unknown blocks " + ForgeOut.UNKNOWN); if (!who.containsKey("conductor") || !who.containsKey("animal panda") || !who.containsKey("soldier") || chests == 0 || signs == 0) SelfTest.fail("somebody or something is missing");
        int wild = 0; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); String where = "";
        for (long[] f : forced) { var c = l.getChunk((int) f[0], (int) f[1]); for (int i = 0; i < 256; i++) { int x = (int) f[0] * 16 + i % 16, z = (int) f[1] * 16 + i / 16; if (!MetropolisFeature.built(m, x, z)) continue; for (int y = m.G - 6; y < m.G + 90; y++) if (MetropolisFeature.wild(c.getBlockState(q.set(x, y, z)))) { if (wild++ == 0) where = q.toShortString(); } } }
        SelfTest.log("leaves of wild trees left in the city: " + wild + " " + where); if (wild > 0) SelfTest.fail("wild leaves in the metropolis");
        for (long[] f : forced) l.setChunkForced((int) f[0], (int) f[1], false); return true;
    }
    private void visit(Metropolis.Spot s) {
        int cx = s.x() >> 4, cz = (s.z() - 24) >> 4, R = 4; long t0 = System.nanoTime(), worst = 0; for (int x = cx - R; x <= cx + R; x++) for (int z = cz - R; z <= cz + R; z++) { long a = System.nanoTime(); l.setChunkForced(x, z, true); l.getChunk(x, z); worst = Math.max(worst, System.nanoTime() - a); forced.add(new long[]{x, z}); }
        int n = (2 * R + 1) * (2 * R + 1); long ms = (System.nanoTime() - t0) / 1000000; int[] d = m.door(s); BlockPos p = new BlockPos(d[0], d[1], d[2]); l.getChunk(d[0] >> 4, d[2] >> 4); boolean ok = !l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty();
        SelfTest.log(s.name() + ": " + n + " chunks in " + ms + " ms, longest wait " + worst / 1000000 + " ms; district " + m.district(s.x(), s.z()) + ", arrival " + p.toShortString() + " on " + l.getBlockState(p.below()).getBlock().getDescriptionId()); if (!ok) SelfTest.fail("no ground at the door of " + s.name()); if (!Plans.get(l, l.getChunkSource().getGenerator()).protectedAt(d[0], d[2])) SelfTest.fail("monsters allowed at " + s.name());
    }
}
