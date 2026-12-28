package com.henima.amancity.forge;

import com.henima.amancity.core.City;
import com.henima.amancity.core.Site;
import com.henima.amancity.core.WorldPlan;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** What keeps a city going: the food banks with their stock, and the notice that tells newcomers where to eat. */
final class CityLife {
    private CityLife() {}
    static final int FOODBANK = 11, MARKET = 12, FARM = 13;
    /** ticks between two food parcels for one player; much less for somebody who is starving */
    static final int AGAIN = 6000, HUNGRY = 600, DAILY = 160, FULL = 640;
    private static final Map<UUID, Long> SEEN = new ConcurrentHashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(CityLife::tick);
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SEEN.remove(e.getEntity().getUUID()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> { if (e.getOriginal().getPersistentData().contains("amancity_food")) e.getEntity().getPersistentData().putLong("amancity_food", e.getOriginal().getPersistentData().getLong("amancity_food")); });
    }
    /** meals in store, per city */
    static final class Stock extends SavedData {
        private final Map<Long, int[]> m = new HashMap<>();          // city -> {meals, last day a delivery came}
        static Stock of(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(Stock::load, Stock::new, "amancity_food"); }
        static Stock load(CompoundTag t) { Stock s = new Stock(); for (String k : t.getAllKeys()) { int[] v = t.getIntArray(k); if (v.length == 2) try { s.m.put(Long.parseLong(k), v); } catch (NumberFormatException ignored) {} } return s; }
        @Override public CompoundTag save(CompoundTag t) { m.forEach((k, v) -> t.putIntArray(Long.toString(k), v)); return t; }
        /** food lorries come every morning */
        int[] at(City c, Level l) {
            int day = (int) (l.getDayTime() / 24000L); int[] v = m.computeIfAbsent(BlockPos.asLong(c.cx, 0, c.cz), k -> new int[]{FULL, day});
            if (day != v[1]) { v[0] = Math.min(FULL, v[0] + DAILY * Math.max(1, Math.min(4, day - v[1]))); v[1] = day; setDirty(); } return v;
        }
        void add(City c, Level l, int n) { int[] v = at(c, l); v[0] = Math.max(0, Math.min(FULL * 2, v[0] + n)); setDirty(); }
    }
    static Optional<City> city(ServerLevel l, double x, double z) { return l.dimension() == Level.OVERWORLD && !Megas.is(l) && Megas.town(l, x, z) == null ? Plans.get(l, l.getChunkSource().getGenerator()).cityNear((int) x, (int) z) : Optional.empty(); }
    static void harvest(Citizen c, int n) { if (c.level() instanceof ServerLevel l) city(l, c.getX(), c.getZ()).ifPresent(k -> Stock.of(l).add(k, l, n)); }

    /** a volunteer is asked for food. Holding food while sneaking gives it to the food bank instead */
    static void serve(Citizen v, ServerPlayer p) {
        ServerLevel l = p.serverLevel(); Optional<City> c = city(l, v.getX(), v.getZ()); Stock s = Stock.of(l); ItemStack held = p.getMainHandItem();
        if (p.isShiftKeyDown() && held.isEdible()) {
            int n = held.getCount(); held.shrink(n); c.ifPresent(k -> s.add(k, l, n)); p.giveExperiencePoints(Math.min(20, 1 + n / 4)); say(v, p, "谢谢你捐的 " + n + " 份食物！会有人吃到的。"); return;
        }
        long now = l.getGameTime(), last = p.getPersistentData().contains("amancity_food") ? p.getPersistentData().getLong("amancity_food") : -99999; int hunger = p.getFoodData().getFoodLevel(); long wait = (hunger <= 6 ? HUNGRY : AGAIN) - (now - last);
        if (wait > 0 && now >= last) { say(v, p, "刚领过啦，" + (wait >= 1200 ? wait / 1200 + 1 + " 分钟" : wait / 20 + " 秒") + "后再来，后面还有人排队。"); return; }
        p.getPersistentData().putLong("amancity_food", now); int left = c.map(k -> s.at(k, l)[0]).orElse(FULL); boolean plenty = left >= 10;
        give(p, new ItemStack(Items.BREAD, plenty ? 6 : 4));
        if (plenty) { ItemStack[] hot = {new ItemStack(Items.COOKED_CHICKEN, 4), new ItemStack(Items.BAKED_POTATO, 6), new ItemStack(Items.COOKED_COD, 5), new ItemStack(Items.PUMPKIN_PIE, 3)}; give(p, hot[v.getRandom().nextInt(hot.length)]); give(p, new ItemStack(Items.APPLE, 3)); }
        c.ifPresent(k -> s.add(k, l, plenty ? -10 : -left)); v.swing(InteractionHand.MAIN_HAND);
        say(v, p, plenty ? hunger <= 6 ? "饿坏了吧？先吃这个，不够再来。" : "拿好，免费的。慢慢吃！" : "今天的热饭发完了，面包还有，明早会补货。");
    }
    private static void give(Player p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    static void say(Citizen c, Player p, String s) { p.sendSystemMessage(Component.literal("<" + c.role().zh + "> " + s)); }

    private static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 100 != 50 || p.serverLevel().dimension() != Level.OVERWORLD || Megas.is(p.serverLevel())) return;
        WorldPlan plan = Plans.get(p.serverLevel(), p.serverLevel().getChunkSource().getGenerator()); int x = p.getBlockX(), z = p.getBlockZ(); if (plan.metroTown(x, z) != null) return;
        Optional<City> c = plan.cityNear(x, z); if (c.isEmpty()) return; City k = c.get();
        if (k.dist(x - k.cx, z - k.cz) > k.R && !plan.siteOf(k).map(s -> s.contains(x, z, 0)).orElse(false)) return;
        long id = BlockPos.asLong(k.cx, 0, k.cz); if (Long.valueOf(id).equals(SEEN.put(p.getUUID(), id))) return;
        for (Component m : guide(p.serverLevel(), k, x, z, false)) p.sendSystemMessage(m);
    }
    /** where to find what, seen from (x, z) */
    static List<Component> guide(ServerLevel l, City c, int x, int z, boolean full) {
        List<Component> r = new java.util.ArrayList<>(); r.add(Component.literal("── 欢迎来到" + c.label() + " ──").withStyle(ChatFormatting.GOLD));
        r.add(place("食物银行", "免费领饭，右键志愿者", at(c, FOODBANK, x, z), x, z)); if (full) { r.add(place("菜市场", "买卖食材", at(c, MARKET, x, z), x, z)); r.add(place("垂直农场", "作物随便摘", at(c, FARM, x, z), x, z)); }
        Optional<Site> s = Plans.get(l, l.getChunkSource().getGenerator()).siteOf(c); r.add(place("安缦工业园", "核电站、反物质研究所、工厂", s.map(t -> new int[]{t.gateX, t.gateZ}).orElse(null), x, z));
        if (full) { int n = Stock.of(l).at(c, l)[0]; r.add(Component.literal("  粮食库存 " + n + " 份，每天早上补货 " + DAILY + " 份，农民收割也会入库").withStyle(ChatFormatting.GRAY)); } else r.add(Component.literal("  随时输入 /amancity guide 再看一次").withStyle(ChatFormatting.GRAY));
        r.removeIf(java.util.Objects::isNull); return r;
    }
    private static final String[] WAY = {"南", "西南", "西", "西北", "北", "东北", "东", "东南"};
    private static Component place(String name, String what, int[] p, int x, int z) {
        if (p == null) return null; int dx = p[0] - x, dz = p[1] - z, d = (int) Math.hypot(dx, dz); String way = WAY[Math.floorMod((int) Math.round(Math.atan2(-dx, dz) / (Math.PI / 4)), 8)];
        MutableComponent m = Component.literal("  " + name).withStyle(ChatFormatting.GREEN).append(Component.literal("（" + what + "）").withStyle(ChatFormatting.GRAY)); return m.append(Component.literal(d < 12 ? " 就在这里" : " " + way + " " + d + " 格 [" + p[0] + ", " + p[1] + "]").withStyle(ChatFormatting.WHITE));
    }
    /** middle of the closest landmark of a kind */
    static int[] at(City c, int kind, int x, int z) { int[] b = null; for (int[] m : c.landmarks()) if (m[4] == kind) { int[] q = {(m[0] + m[2]) / 2, (m[1] + m[3]) / 2}; if (b == null || Math.hypot(q[0] - x, q[1] - z) < Math.hypot(b[0] - x, b[1] - z)) b = q; } return b; }

    /** the four lines of a sign the generator just placed. Goes through NBT because during world generation the block
     *  entity has no level yet */
    static void sign(net.minecraft.world.level.block.entity.BlockEntity be, String[] lines) {
        if (be instanceof net.minecraft.world.level.block.entity.SignBlockEntity) be.load(signTag(lines));
    }
    static CompoundTag signTag(String[] lines) {
        net.minecraft.nbt.ListTag m = new net.minecraft.nbt.ListTag(); for (int i = 0; i < 4; i++) m.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal(i < lines.length ? lines[i] : ""))));
        CompoundTag f = new CompoundTag(); f.put("messages", m); f.putString("color", "white"); f.putBoolean("has_glowing_text", true); CompoundTag t = new CompoundTag(); t.put("front_text", f); t.putBoolean("is_waxed", true); return t;
    }
}
