package com.henima.amancity.forge;

import com.henima.amancity.core.Mega;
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

/** Getting to the megacity, about in it and home again: the station staff (conductors) and /amancity mega. */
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
    /** from anywhere to the central trunk; remembers the way home */
    static boolean enter(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(KEY); if (l == null) { p.sendSystemMessage(Component.literal("这个存档里没有超一线城市维度，请检查服务器上的 mod 版本。").withStyle(ChatFormatting.RED)); return false; }
        if (!is(p.serverLevel())) { CompoundTag t = new CompoundTag(); t.putString("dim", p.serverLevel().dimension().location().toString()); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); p.getPersistentData().put("amancity_home", t); }
        arrive(p, l, 0, 0); return true;
    }
    static boolean home(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound("amancity_home"); if (!is(p.serverLevel())) return false; ServerLevel l = null; if (t.contains("dim")) l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("dim"))));
        if (l != null) { p.teleportTo(l, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), p.getYRot(), p.getXRot()); p.resetFallDistance(); return true; }
        l = p.server.overworld(); if (is(l)) { arrive(p, l, 0, 0); return true; } BlockPos s = l.getSharedSpawnPos(); p.teleportTo(l, s.getX() + .5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX(), s.getZ()) + 1, s.getZ() + .5, 0f, 0f); return true;
    }

    // ------------------------------------------------------------------ station staff
    private static List<Mega.Place> places(ServerPlayer p) { Mega m = of(p.serverLevel()); return m == null ? List.of() : m.places(p.getBlockX(), p.getBlockZ()); }
    /** a conductor is asked: where to? */
    static void ask(Citizen c, ServerPlayer p) {
        List<String> n = new ArrayList<>(); if (is(p.serverLevel())) { n.add(p.getPersistentData().contains("amancity_home") || !is(p.server.overworld()) ? "◀ 回原来的世界" : "◀ 回中央车站"); for (Mega.Place q : places(p)) n.add(q.name()); } else n.add("▶ 磁悬浮直达：超一线城市");
        Net.openTravel(p, c.getId(), n);
    }
    static void go(Citizen c, ServerPlayer p, int i) {
        if (c.role() != Role.CONDUCTOR || c.distanceToSqr(p) > 100) return;
        if (!is(p.serverLevel())) { if (i == 0) enter(p); return; }
        if (i == 0) { home(p); return; } List<Mega.Place> l = places(p); if (i < 1 || i > l.size()) return; Mega.Place q = l.get(i - 1); p.teleportTo(p.serverLevel(), q.x() + .5, q.y(), q.z() + .5, 0f, 0f); p.resetFallDistance();
    }

    // ------------------------------------------------------------------ names of places on the screen
    private static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 30 != 7) return; Mega m = of(p.serverLevel()); if (m == null) { AT.remove(p.getUUID()); return; }
        String layer = Mega.stratum(p.getBlockY()), ward = Mega.WARD[m.ward(p.getBlockX(), p.getBlockZ())], now = layer + "|" + ward, old = AT.put(p.getUUID(), now); if (now.equals(old)) return;
        if (old == null) for (Component c : guide(p)) p.sendSystemMessage(c);
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 36, 12)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(ward + "   Y " + p.getBlockY()).withStyle(ChatFormatting.GRAY))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(layer).withStyle(ChatFormatting.GOLD)));
    }
    static List<Component> guide(ServerPlayer p) {
        String[][] s = {{"擎天柱", "每隔 336 格一根，里面的高速电梯上下直达每一层"}, {"站务员", "大厅、站台和街上都有，右键选地方，直接送到"}, {"吃饭", "每根柱子的地面大厅有志愿者，右键免费领；公共食堂、食物银行也行"}, {"层", "天港 1600 · 云上 1080 · 天街 560 · 地面 64 · 下城 -400 · 工业 -860 · 农水 -1320 · 根基 -1900"}, {"回家", "找站务员，或输入 /amancity home"}};
        List<Component> r = new ArrayList<>(); r.add(Component.literal("── 安缦超一线城市 ──").withStyle(ChatFormatting.GOLD)); for (String[] q : s) r.add(Component.literal("  " + q[0]).withStyle(ChatFormatting.GREEN).append(Component.literal("  " + q[1]).withStyle(ChatFormatting.WHITE))); return r;
    }
}
