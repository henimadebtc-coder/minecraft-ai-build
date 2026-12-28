package com.henima.amancity.forge;

import com.henima.amancity.core.Dir;
import com.henima.amancity.core.Lot;
import com.henima.amancity.core.Rand;
import com.henima.amancity.core.Registry;
import com.henima.amancity.core.WorldPlan;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** /amancity mega              — to the metropolis of the overworld (everybody may)
 *  /amancity tower             — to the vertical city
 *  /amancity home              — back to where you came from
 *  /amancity city | village   — nearest cities / villages (click a coordinate to fill in /tp)
 *  /amancity guide            — food bank, market, farm and industry of the nearest city, and its food stock
 *  /amancity industry         — nearest industrial districts
 *  /amancity build <building> — place one building in front of you (operators only) */
public final class CityCommand {
    private CityCommand() {}
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("amancity")
                .then(Commands.literal("city").executes(c -> list(c.getSource(), true)))
                .then(Commands.literal("village").executes(c -> list(c.getSource(), false)))
                .then(Commands.literal("mega").executes(c -> Megas.metro(c.getSource().getPlayerOrException(), null) ? 1 : 0))
                .then(Commands.literal("tower").executes(c -> Megas.enter(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("home").executes(c -> { if (Megas.home(c.getSource().getPlayerOrException())) return 1; c.getSource().sendFailure(Component.literal("你不在超一线城市或立体城里 / You are not in one of the great cities")); return 0; }))
                .then(Commands.literal("guide").executes(c -> guide(c.getSource())))
                .then(Commands.literal("industry").executes(c -> industry(c.getSource())))
                .then(Commands.literal("npc").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("role", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(Role.values()).map(r -> r.id), b))
                                .executes(c -> npc(c.getSource(), StringArgumentType.getString(c, "role")))))
                .then(Commands.literal("build").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("building", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Registry.ALL.keySet(), b))
                                .executes(c -> build(c.getSource(), StringArgumentType.getString(c, "building"))))));
    }
    private static int list(CommandSourceStack src, boolean city) {
        ServerLevel level = src.getLevel();
        if (level.dimension() != Level.OVERWORLD || Megas.is(level)) {
            src.sendFailure(Component.literal("城市只在主世界生成 / Cities only generate in the overworld"));
            return 0;
        }
        WorldPlan plan = Plans.get(level, level.getChunkSource().getGenerator());
        Vec3 p = src.getPosition();
        List<int[]> found = plan.nearby((int) p.x, (int) p.z, city, 5);
        if (found.isEmpty()) {
            src.sendFailure(Component.literal(city ? "附近没有城市 / No city nearby" : "附近没有村庄 / No village nearby"));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(city ? "最近的城市（点坐标可传送）:" : "最近的村庄（点坐标可传送）:").withStyle(ChatFormatting.GOLD), false);
        for (int[] e : found) {
            int dist = (int) Math.hypot(e[0] - p.x, e[1] - p.z);
            String label = city ? plan.cityType(e[0], e[1]) : "乡村";
            String tp = "/tp @s " + e[0] + " " + (e[4] + 2) + " " + e[1];
            MutableComponent line = Component.literal("  " + label + "  半径 " + e[2] + "  距离 " + dist + "  ")
                    .append(Component.literal("[" + e[0] + ", " + e[1] + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tp))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(tp)))));
            src.sendSuccess(() -> line, false);
        }
        return found.size();
    }
    private static int guide(CommandSourceStack src) {
        if (Megas.is(src.getLevel()) && src.getPlayer() != null) { for (Component m : Megas.guide(src.getPlayer())) src.sendSuccess(() -> m, false); return 1; }
        { com.henima.amancity.core.Metropolis m = Megas.town(src.getLevel(), src.getPosition().x, src.getPosition().z); if (m != null) { for (Component q : Megas.town(m, (int) src.getPosition().x, (int) src.getPosition().z, true)) src.sendSuccess(() -> q, false); return 1; } }
        Vec3 p = src.getPosition(); java.util.Optional<com.henima.amancity.core.City> c = CityLife.city(src.getLevel(), p.x, p.z);
        if (c.isEmpty()) { src.sendFailure(Component.literal("附近没有城市 / No city nearby")); return 0; }
        for (Component m : CityLife.guide(src.getLevel(), c.get(), (int) p.x, (int) p.z, true)) src.sendSuccess(() -> m, false);
        return 1;
    }
    private static int industry(CommandSourceStack src) {
        ServerLevel level = src.getLevel(); Vec3 p = src.getPosition(); int n = 0;
        if (level.dimension() == Level.OVERWORLD && !Megas.is(level)) {
            WorldPlan plan = Plans.get(level, level.getChunkSource().getGenerator());
            for (int[] e : plan.nearby((int) p.x, (int) p.z, true, 5)) {
                com.henima.amancity.core.Site s = plan.cityNear(e[0], e[1]).flatMap(plan::siteOf).orElse(null); if (s == null) continue;
                String tp = "/tp @s " + s.gateX + " " + (s.G + 2) + " " + s.gateZ; if (n++ == 0) src.sendSuccess(() -> Component.literal("最近的工业园（点坐标可传送）:").withStyle(ChatFormatting.GOLD), false);
                src.sendSuccess(() -> Component.literal("  " + plan.cityType(e[0], e[1]) + "郊外  距离 " + (int) Math.hypot(s.gateX - p.x, s.gateZ - p.z) + "  ").append(Component.literal("[" + s.gateX + ", " + s.gateZ + "]").withStyle(q -> q.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tp)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(tp))))), false);
            }
        }
        if (n == 0) src.sendFailure(Component.literal("附近没有工业园 / No industrial district nearby")); return n;
    }
    private static int npc(CommandSourceStack src, String role) {
        ServerLevel level = src.getLevel();
        Vec3 p = src.getPosition();
        int x = (int) Math.floor(p.x), y = (int) Math.floor(p.y), z = (int) Math.floor(p.z);
        LevelOut out = new LevelOut(level, x - 1, z - 1, x + 1, z + 1);
        out.npc(x, y, z, Role.of(role).id);
        src.sendSuccess(() -> Component.literal("已召唤 " + Role.of(role).zh), true);
        return 1;
    }
    private static int build(CommandSourceStack src, String name) {
        int[] size = Registry.SIZE.get(name);
        if (size == null) { src.sendFailure(Component.literal("没有这个建筑: " + name + "  可选: " + String.join(", ", Registry.ALL.keySet()))); return 0; }
        ServerLevel level = src.getLevel();
        Vec3 p = src.getPosition();
        float yaw = src.getRotation().y;
        Dir look = Dir.values()[Math.floorMod(Math.round(yaw / 90f) + 2, 4)];       // yaw 0 = south
        int w = size[0], d = size[1], px = (int) Math.floor(p.x), pz = (int) Math.floor(p.z), gy = (int) Math.floor(p.y) - 1;
        int x0, z0, x1, z1;
        if (!look.alongX()) {
            x0 = px - w / 2; x1 = x0 + w - 1;
            if (look.dz > 0) { z0 = pz + 3; z1 = z0 + d - 1; } else { z1 = pz - 3; z0 = z1 - d + 1; }
        } else {
            z0 = pz - w / 2; z1 = z0 + w - 1;
            if (look.dx > 0) { x0 = px + 3; x1 = x0 + d - 1; } else { x1 = px - 3; x0 = x1 - d + 1; }
        }
        LevelOut out = new LevelOut(level, Math.min(x0, x1) - 30, Math.min(z0, z1) - 30, Math.max(x0, x1) + 30, Math.max(z0, z1) + 30);
        Lot lot = new Lot(x0, z0, x1, z1, gy, look.opp());
        for (int x = lot.x0; x <= lot.x1; x++) for (int z = lot.z0; z <= lot.z1; z++) out.clearAbove(x, z, gy, true);
        Registry.draw(name, out, lot, new Rand(level.getRandom().nextLong()));
        int n = out.count, people = out.npcs;
        src.sendSuccess(() -> Component.literal("已建造 " + name + "（" + n + " 个方块，" + people + " 个居民）"), true);
        return 1;
    }
}
