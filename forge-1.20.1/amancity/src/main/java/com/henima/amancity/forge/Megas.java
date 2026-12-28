package com.henima.amancity.forge;

import com.henima.amancity.core.Mega;
import com.henima.amancity.core.Metropolis;
import com.henima.amancity.core.WorldPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;

/** Getting to the two great cities, about in them and home again: the station staff (conductors), /amancity mega (the metropolis
 *  of the overworld, class Metropolis) and /amancity tower (the vertical city, a dimension of its own, class Mega). */
public final class Megas {
    private Megas() {}
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(AmanCity.MOD_ID, "megacity"));
    private static final Map<UUID, String> AT = new ConcurrentHashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(Megas::tick);
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> AT.remove(e.getEntity().getUUID()));
        // a world that is nothing but city: newcomers and the dead arrive at the central trunk, not on the highest roof
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.CreateSpawnPosition e) -> { if (e.getLevel() instanceof ServerLevel l && is(l)) { int[] g = Mega.gate(0, 0); e.getSettings().setSpawn(new BlockPos(g[0], Mega.G + 1, g[1]), 0f); e.setCanceled(true); } });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && is(p.serverLevel()) && !p.getPersistentData().getBoolean("amancity_arrived")) { p.getPersistentData().putBoolean("amancity_arrived", true); if (p.getRespawnPosition() == null) arrive(p, p.serverLevel(), 0, 0); } });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && is(p.serverLevel()) && p.getRespawnPosition() == null) arrive(p, p.serverLevel(), 0, 0); });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> { CompoundTag a = e.getOriginal().getPersistentData(), b = e.getEntity().getPersistentData(); if (a.contains("amancity_home")) b.put("amancity_home", a.getCompound("amancity_home").copy()); if (a.contains("amancity_arrived")) b.putBoolean("amancity_arrived", true); });
    }
    /** is this dimension the megacity (its own dimension, or a whole world made with the megacity world type)? */
    public static boolean is(Level l) { return l instanceof ServerLevel s && s.getChunkSource().getGenerator() instanceof MegaGenerator; }
    @Nullable static Mega of(ServerLevel l) { return l.getChunkSource().getGenerator() instanceof MegaGenerator g ? g.mega() : null; }

    private static void arrive(ServerPlayer p, ServerLevel l, int ti, int tj) { int[] g = Mega.gate(ti, tj); p.teleportTo(l, g[0] + .5, Mega.G + 1, g[1] + .5, 0f, 0f); p.resetFallDistance(); }
    private static WorldPlan plan(ServerLevel l) { return Plans.get(l, l.getChunkSource().getGenerator()); }
    /** the metropolis of the overworld at this place, or null */
    @Nullable static Metropolis town(Level l, double x, double z) { return l instanceof ServerLevel s && s.dimension() == Level.OVERWORLD && !is(s) ? plan(s).metroTown((int) Math.floor(x), (int) Math.floor(z)) : null; }
    private static boolean away(ServerPlayer p) { return is(p.serverLevel()) || town(p.level(), p.getX(), p.getZ()) != null; }
    private static void remember(ServerPlayer p) { if (away(p)) return; CompoundTag t = new CompoundTag(); t.putString("dim", p.serverLevel().dimension().location().toString()); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); p.getPersistentData().put("amancity_home", t); }
    /** from anywhere to the vertical city (its own dimension); remembers the way home */
    static boolean enter(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(KEY); if (l == null) { p.sendSystemMessage(Component.literal("这个存档里没有立体城维度，请检查服务器上的 mod 版本。").withStyle(ChatFormatting.RED)); return false; }
        remember(p); arrive(p, l, 0, 0); return true;
    }
    /** to a place in the metropolis of the overworld */
    static boolean metro(ServerPlayer p, @Nullable String place) {
        ServerLevel l = p.server.overworld(); if (is(l)) { arrive(p, l, 0, 0); return true; } boolean here = p.serverLevel() == l; Metropolis m = plan(l).metroNear(here ? p.getBlockX() : 0, here ? p.getBlockZ() : 0);
        if (m == null) { p.sendSystemMessage(Component.literal("这个世界里没有超一线城市（超平坦等特殊地形不生成）。").withStyle(ChatFormatting.RED)); return false; }
        remember(p); int[] d = m.door(m.spot(place == null ? "中央车站" : place)); l.getChunk(d[0] >> 4, d[2] >> 4); BlockPos b = new BlockPos(d[0], d[1], d[2]);
        search: for (int r = 0; r < 7; r++) for (int a = -r; a <= r; a++) for (int c = -r; c <= r; c++) { BlockPos q = b.offset(a, 0, c); if (Math.max(Math.abs(a), Math.abs(c)) == r && l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() && !l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty()) { b = q; break search; } }
        p.teleportTo(l, b.getX() + .5, b.getY(), b.getZ() + .5, 180f, 0f); p.resetFallDistance(); return true;
    }
    static boolean home(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound("amancity_home"); if (!away(p)) return false; ServerLevel l = null; if (t.contains("dim")) l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("dim"))));
        if (l != null) { p.teleportTo(l, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), p.getYRot(), p.getXRot()); p.resetFallDistance(); return true; }
        l = p.server.overworld(); if (is(l)) { arrive(p, l, 0, 0); return true; } BlockPos s = l.getSharedSpawnPos(); p.teleportTo(l, s.getX() + .5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX(), s.getZ()) + 1, s.getZ() + .5, 0f, 0f); return true;
    }

    // ------------------------------------------------------------------ station staff
    private record Trip(String name, Runnable go) {}
    private static List<Trip> trips(ServerPlayer p) {
        List<Trip> r = new ArrayList<>(); Mega v = of(p.serverLevel()); Metropolis m = town(p.level(), p.getX(), p.getZ()); boolean back = p.getPersistentData().contains("amancity_home");
        if (v != null) { r.add(new Trip(back || !is(p.server.overworld()) ? "◀ 回原来的地方" : "◀ 回中央车站", () -> home(p))); if (!is(p.server.overworld())) r.add(new Trip("▶ 超一线城市", () -> metro(p, null))); for (Mega.Place q : v.places(p.getBlockX(), p.getBlockZ())) r.add(new Trip(q.name(), () -> { p.teleportTo(p.serverLevel(), q.x() + .5, q.y(), q.z() + .5, 0f, 0f); p.resetFallDistance(); })); return r; }
        if (m != null) { if (back) r.add(new Trip("◀ 回原来的地方", () -> home(p))); for (Metropolis.Spot q : m.spots) r.add(new Trip(q.name(), () -> metro(p, q.name()))); } else if (p.serverLevel() != p.server.overworld() || plan(p.serverLevel()).metroNear(p.getBlockX(), p.getBlockZ()) != null) r.add(new Trip("▶ 磁悬浮：超一线城市", () -> metro(p, null)));
        r.add(new Trip("▶ 立体城（另一个维度）", () -> enter(p))); return r;
    }
    /** a conductor is asked: where to? */
    static void ask(Citizen c, ServerPlayer p) { List<String> n = new ArrayList<>(); for (Trip t : trips(p)) n.add(t.name); Net.openTravel(p, c.getId(), n); }
    static void go(Citizen c, ServerPlayer p, int i) { if (c.role() != Role.CONDUCTOR || c.distanceToSqr(p) > 100) return; List<Trip> t = trips(p); if (i >= 0 && i < t.size()) t.get(i).go.run(); }

    // ------------------------------------------------------------------ names of places on the screen
    private static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 30 != 7) return; Mega m = of(p.serverLevel()); if (m == null) { street(p); return; }
        String layer = Mega.stratum(p.getBlockY()), ward = Mega.WARD[m.ward(p.getBlockX(), p.getBlockZ())], now = layer + "|" + ward, old = AT.put(p.getUUID(), now); if (now.equals(old)) return;
        if (old == null) for (Component c : guide(p)) p.sendSystemMessage(c);
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 36, 12)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(ward + "   Y " + p.getBlockY()).withStyle(ChatFormatting.GRAY))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(layer).withStyle(ChatFormatting.GOLD)));
    }
    /** districts of the metropolis */
    private static void street(ServerPlayer p) {
        Metropolis m = town(p.level(), p.getX(), p.getZ()); if (m == null) { if (p.tickCount % 600 == 7) AT.remove(p.getUUID()); return; } String d = m.district(p.getBlockX(), p.getBlockZ()); if (d == null) return; String old = AT.get(p.getUUID()); if (("m|" + d).equals(old)) return; AT.put(p.getUUID(), "m|" + d);
        if (old == null || !old.startsWith("m|")) for (Component c : town(m, p.getBlockX(), p.getBlockZ(), false)) p.sendSystemMessage(c);
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 30, 12)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("安缦超一线城市").withStyle(ChatFormatting.GRAY))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(d).withStyle(ChatFormatting.GOLD)));
    }
    private static final String[] WAY = {"南", "西南", "西", "西北", "北", "东北", "东", "东南"};
    static List<Component> town(Metropolis m, int x, int z, boolean full) {
        List<Component> r = new ArrayList<>(); r.add(Component.literal("── 安缦超一线城市 ──").withStyle(ChatFormatting.GOLD)); String[][] s = {{"地铁", "每隔 336 格一站，站里、车站大厅都有站务员，右键直接送到"}, {"吃饭", "食物银行、公共食堂里的志愿者，右键免费领"}, {"回去", "找站务员，或输入 /amancity home"}}; for (String[] q : s) r.add(Component.literal("  " + q[0]).withStyle(ChatFormatting.GREEN).append(Component.literal("  " + q[1]).withStyle(ChatFormatting.WHITE)));
        if (!full) { r.add(Component.literal("  输入 /amancity guide 看全部地点").withStyle(ChatFormatting.GRAY)); return r; } List<Metropolis.Spot> l = new ArrayList<>(m.spots); l.sort(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x() - x, q.z() - z)));
        for (Metropolis.Spot q : l) { int dx = q.x() - x, dz = q.z() - z; r.add(Component.literal("  " + q.name()).withStyle(ChatFormatting.AQUA).append(Component.literal((q.what().isEmpty() ? "" : "（" + q.what() + "）") + " " + WAY[Math.floorMod((int) Math.round(Math.atan2(-dx, dz) / (Math.PI / 4)), 8)] + " " + (int) Math.hypot(dx, dz) + " 格").withStyle(ChatFormatting.GRAY))); } return r;
    }
    static List<Component> guide(ServerPlayer p) {
        String[][] s = {{"擎天柱", "每隔 336 格一根，里面的高速电梯上下直达每一层"}, {"站务员", "大厅、站台和街上都有，右键选地方，直接送到"}, {"吃饭", "每根柱子的地面大厅有志愿者，右键免费领；公共食堂、食物银行也行"}, {"层", "天港 1600 · 云上 1080 · 天街 560 · 地面 64 · 下城 -400 · 工业 -860 · 农水 -1320 · 根基 -1900"}, {"回家", "找站务员，或输入 /amancity home"}};
        List<Component> r = new ArrayList<>(); r.add(Component.literal("── 安缦立体城 ──").withStyle(ChatFormatting.GOLD)); for (String[] q : s) r.add(Component.literal("  " + q[0]).withStyle(ChatFormatting.GREEN).append(Component.literal("  " + q[1]).withStyle(ChatFormatting.WHITE))); return r;
    }
}
