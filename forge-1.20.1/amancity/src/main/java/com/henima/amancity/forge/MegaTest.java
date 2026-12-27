package com.henima.amancity.forge;

import com.henima.amancity.core.Mega;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/** The megacity on a real server: generation, people, chests, signs, size of what is sent to players, an express lift from
 *  the lowest level to the highest; with Mekanism also the plants of the works level. */
final class MegaTest {
    private final ServerLevel l; private final int R; private int t; private LiftTest lift; private boolean tried;
    static MegaTest start(net.minecraft.server.MinecraftServer s) {
        ServerLevel l = s.getLevel(Megas.KEY); boolean world = Megas.is(s.overworld()); if (world) l = s.overworld();
        if (l == null || Megas.of(l) == null) { SelfTest.fail("no megacity dimension"); return null; }
        SelfTest.log("megacity " + l.dimension().location() + " from " + l.getMinBuildHeight() + " to " + l.getMaxBuildHeight() + ", spawn " + l.getSharedSpawnPos());
        if (l.getMinBuildHeight() != Mega.MIN_Y || l.getMaxBuildHeight() != Mega.MAX_Y) SelfTest.fail("height"); int[] g = Mega.gate(0, 0);
        if (world && !l.getSharedSpawnPos().equals(new BlockPos(g[0], Mega.G + 1, g[1]))) SelfTest.fail("spawn"); return new MegaTest(l, net.minecraftforge.fml.ModList.get().isLoaded("mekanism") ? 11 : 4);
    }
    private MegaTest(ServerLevel l, int R) {
        this.l = l; this.R = R; int[] g = Mega.gate(0, 0); int cx = R > 4 ? 10 : g[0] >> 4, cz = R > 4 ? 10 : g[1] >> 4; long t0 = System.currentTimeMillis(), worst = 0; X = cx; Z = cz;
        for (int x = cx - R; x <= cx + R; x++) for (int z = cz - R; z <= cz + R; z++) { long a = System.currentTimeMillis(); l.setChunkForced(x, z, true); l.getChunk(x, z); worst = Math.max(worst, System.currentTimeMillis() - a); }
        int n = (2 * R + 1) * (2 * R + 1); long d = System.currentTimeMillis() - t0; SelfTest.log(n + " chunks of the centre in " + d + " ms, " + d / n + " each, longest wait " + worst + " ms");
        if (!ForgeOut.UNKNOWN.isEmpty()) SelfTest.fail("unknown blocks " + ForgeOut.UNKNOWN);
    }
    private final int X, Z;
    boolean tick() {
        if (lift != null) { if (!lift.tick()) return false; lift = null; SelfTest.log("mspt with the city loaded: " + String.format("%.1f", l.getServer().getAverageTickTime())); return true; }
        if (++t < (R > 4 ? 900 : 200)) return false; if (tried) return true; tried = true;
        Map<String, Integer> who = new TreeMap<>(), layers = new TreeMap<>(); int chests = 0, signs = 0, other = 0, max = 0, maxAt = 0; Map<String, int[]> plants = new TreeMap<>();
        for (Entity e : l.getAllEntities()) if (e instanceof Citizen c) { who.merge(c.role().id, 1, Integer::sum); layers.merge(Mega.stratum(c.getBlockY()), 1, Integer::sum); }
        for (int x = X - R; x <= X + R; x++) for (int z = Z - R; z <= Z + R; z++) {
            LevelChunk c = l.getChunk(x, z);
            for (BlockEntity b : c.getBlockEntities().values()) { if (b instanceof ChestBlockEntity) chests++; else if (b instanceof SignBlockEntity) signs++; else other++; if (R > 4) plant(b, plants); }
            FriendlyByteBuf b = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); new ClientboundLevelChunkWithLightPacket(c, l.getLightEngine(), null, null).write(b); if (b.readableBytes() > max) { max = b.readableBytes(); maxAt = x * 1000 + z; } b.release();
        }
        SelfTest.log("people " + who + " on the levels " + layers); SelfTest.log("chests " + chests + ", signs " + signs + ", other block entities " + other + "; largest chunk packet " + max / 1024 + " KB before compression");
        if (who.getOrDefault("conductor", 0) == 0 || who.getOrDefault("volunteer", 0) == 0 || chests == 0) SelfTest.fail("somebody or something is missing"); if (max > 7_000_000) SelfTest.fail("chunk packet too large for the network: " + maxAt);
        int[] g = Mega.gate(0, 0); for (int y : Mega.stops(0, 0)) { BlockPos p = new BlockPos(g[0], y + 1, g[1]); boolean free = l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty(), floor = !l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty();
            SelfTest.log("arrival at " + y + " " + Mega.stratum(y) + ": light " + l.getBrightness(LightLayer.BLOCK, p) + "/" + l.getBrightness(LightLayer.SKY, p)); if (!free || !floor) SelfTest.fail("cannot stand there: " + l.getBlockState(p.below()) + " " + l.getBlockState(p) + " " + l.getBlockState(p.above())); }
        plants.forEach((k, v) -> SelfTest.log("multiblock " + k + ": " + v[0] + " formed, " + v[1] + " not"));
        for (String k : new String[]{"FissionReactorCasing", "TurbineCasing", "FusionReactorController", "SPSCasing"}) if (R > 4 && (!plants.containsKey(k) || plants.get(k)[0] == 0)) SelfTest.log("note: no complete " + k + " in this part");
        if (R > 4) { SelfTest.log("mspt with the city loaded: " + String.format("%.1f", l.getServer().getAverageTickTime())); return true; }
        for (BlockPos p : BlockPos.betweenClosed(g[0] - 34, Mega.G + 1, g[1] - 50, g[0] + 34, Mega.G + 4, g[1] + 6)) {
            if (!l.getBlockState(p).is(AmanCity.LIFT_CALL.get())) continue; BlockPos b = LiftCar.baseOf(l, LiftBlocks.Call.base(l.getBlockState(p), p.immutable())); if (b == null) continue; int[] fl = LiftCar.scan(l, b);
            if (fl.length > 4 && fl[fl.length - 1] - fl[0] > 3000) { SelfTest.log("express lift stops at " + java.util.Arrays.toString(fl)); lift = LiftTest.at(l, p.immutable()); break; }
        }
        if (lift == null) { SelfTest.fail("no express lift"); return true; } return false;
    }
    private static void plant(BlockEntity e, Map<String, int[]> n) {
        String c = e.getClass().getSimpleName(); if (!c.startsWith("TileEntity")) return;
        try { Object m = e.getClass().getMethod("getMultiblock").invoke(e); boolean f = m != null && (Boolean) m.getClass().getMethod("isFormed").invoke(m); n.computeIfAbsent(c.replace("TileEntity", ""), q -> new int[2])[f ? 0 : 1]++; } catch (ReflectiveOperationException ignored) {}
    }
}
