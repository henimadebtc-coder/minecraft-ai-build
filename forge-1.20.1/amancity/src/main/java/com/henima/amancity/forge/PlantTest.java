package com.henima.amancity.forge;

import com.henima.amancity.core.Site;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** With Mekanism and Mekanism Generators: generates a whole industrial district and checks that its reactors, turbine,
 *  matrix, evaporation towers and phase shifter are complete multiblocks. */
final class PlantTest {
    private final ServerLevel l; private final Site s; private int t; private final long t0 = System.currentTimeMillis(); private int cx, cz;
    PlantTest(ServerLevel l, Site s) { this.l = l; this.s = s; cx = s.x0 >> 4; cz = s.z0 >> 4; }
    boolean tick() {
        if (cz <= s.z1 >> 4) { for (int k = 0; k < 6 && cz <= s.z1 >> 4; k++) { l.setChunkForced(cx, cz, true); l.getChunk(cx, cz); if (++cx > s.x1 >> 4) { cx = s.x0 >> 4; cz++; } } if (cz > s.z1 >> 4) SelfTest.log("district generated in " + (System.currentTimeMillis() - t0) / 1000 + " s"); return false; }
        if (++t < 260) return false;
        Map<String, int[]> n = new TreeMap<>(); int be = 0; Map<String, BlockPos> bad = new TreeMap<>();
        for (int a = s.x0 >> 4; a <= s.x1 >> 4; a++) for (int b = s.z0 >> 4; b <= s.z1 >> 4; b++) for (BlockEntity e : l.getChunk(a, b).getBlockEntities().values()) {
            be++; String c = e.getClass().getSimpleName(); if (!c.startsWith("TileEntity")) continue;
            try { Object m = e.getClass().getMethod("getMultiblock").invoke(e); boolean f = m != null && (Boolean) m.getClass().getMethod("isFormed").invoke(m); int[] k = n.computeIfAbsent(c.replace("TileEntity", ""), q -> new int[2]); k[f ? 0 : 1]++; if (!f) bad.putIfAbsent(c.replace("TileEntity", ""), e.getBlockPos()); }
            catch (NoSuchMethodException ignored) {} catch (ReflectiveOperationException ex) { SelfTest.fail(c + " " + ex); }
        }
        SelfTest.log("block entities: " + be); n.forEach((k, v) -> SelfTest.log("multiblock " + k + ": " + v[0] + " formed, " + v[1] + " not" + (v[1] > 0 ? ", e.g. " + bad.get(k) + " = lot " + where(bad.get(k)) : "")));
        for (String want : new String[]{"FissionReactorCasing", "TurbineCasing", "FusionReactorController", "SPSCasing", "ThermalEvaporationController", "InductionCasing"}) { int[] v = n.get(want); if (v == null || v[0] == 0 || v[1] > 0) SelfTest.fail(want); }
        SelfTest.log("ids or properties of installed mods that do not exist: " + ForgeOut.YUUSHYA); if (!ForgeOut.UNKNOWN.isEmpty()) SelfTest.fail("unknown blocks " + ForgeOut.UNKNOWN);
        SelfTest.log("mspt with the whole district loaded: " + String.format("%.1f", l.getServer().getAverageTickTime())); return true;
    }
    private String where(BlockPos p) { return (p.getX() - s.x0) + "," + (p.getY() - s.G) + "," + (p.getZ() - s.z0) + " front " + s.front; }
}
