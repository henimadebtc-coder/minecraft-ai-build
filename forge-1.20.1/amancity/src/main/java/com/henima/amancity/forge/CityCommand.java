package com.henima.amancity.forge;

import com.henima.amancity.core.WorldPlan;
import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** /amancity city  — nearest cities;  /amancity village — nearest villages. Click a result to fill in a /tp command. */
public final class CityCommand {
    private CityCommand() {}
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("amancity")
                .then(Commands.literal("city").executes(c -> list(c.getSource(), true)))
                .then(Commands.literal("village").executes(c -> list(c.getSource(), false))));
    }
    private static int list(CommandSourceStack src, boolean city) {
        ServerLevel level = src.getLevel();
        if (level.dimension() != Level.OVERWORLD) {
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
            String type = city ? plan.cityType(e[0], e[1]) : "";
            String label = city ? (type.equals("jp") ? "日式城市" : type.equals("nordic") ? "北欧城市" : "混合城市") : "乡村";
            String tp = "/tp @s " + e[0] + " " + (e[4] + 2) + " " + e[1];
            MutableComponent line = Component.literal("  " + label + "  半径 " + e[2] + "  距离 " + dist + "  ")
                    .append(Component.literal("[" + e[0] + ", " + e[1] + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tp))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(tp)))));
            src.sendSuccess(() -> line, false);
        }
        return found.size();
    }
}
