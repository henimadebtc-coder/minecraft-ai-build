package com.henima.battlerestore;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** /br — the same things as the core's menu, for use from afar or from the server console. */
public final class BrCommands {
	private interface Action {
		Component run(Zone z, CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
	}

	private BrCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		for (String name : new String[] {"br", "battlerestore"}) {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(name).executes(BrCommands::list);
			root.then(Commands.literal("list").executes(BrCommands::list));
			root.then(Commands.literal("menu").then(zoneArg().executes(c -> act(c, (z, x) -> {
				Compat.openMenu(x.getSource().getPlayerOrException(), new CoreMenu(x.getSource().getPlayerOrException(), ZoneManager.get().level(z), z.core, z));
				return null;
			}))));
			root.then(Commands.literal("now").then(zoneArg().executes(c -> act(c, (z, x) -> {
				z.restoreNow();
				return Component.translatable("battlerestore.cmd.now", z.name);
			}))));
			root.then(Commands.literal("auto").then(zoneArg().executes(c -> act(c, (z, x) -> {
				z.automatic = !z.automatic;
				z.metaDirty = true;
				return Component.translatable(z.automatic ? "battlerestore.cmd.auto_on" : "battlerestore.cmd.auto_off", z.name);
			}))));
			root.then(Commands.literal("rename").then(zoneArg().then(Commands.argument("name", StringArgumentType.greedyString()).executes(c -> act(c, (z, x) -> {
				String n = StringArgumentType.getString(x, "name").strip();
				z.name = n.length() > 32 ? n.substring(0, 32) : n;
				z.metaDirty = true;
				return Component.translatable("battlerestore.cmd.renamed", z.id, z.name);
			})))));
			root.then(Commands.literal("delay").then(zoneArg().then(Commands.argument("seconds", IntegerArgumentType.integer(5, 86400)).executes(c -> act(c, (z, x) -> {
				z.delaySeconds = IntegerArgumentType.getInteger(x, "seconds");
				z.metaDirty = true;
				return Component.translatable("battlerestore.cmd.delay", z.name, CoreMenu.timeText(z.delaySeconds));
			})))));
			root.then(Commands.literal("speed").then(zoneArg().then(Commands.argument("blocks", IntegerArgumentType.integer(1, 10000)).executes(c -> act(c, (z, x) -> {
				z.speed = IntegerArgumentType.getInteger(x, "blocks");
				z.metaDirty = true;
				return Component.translatable("battlerestore.cmd.speed", z.name, z.speed);
			})))));
			root.then(weatherCommands());
			root.then(guardCommands());
			d.register(root);
		}
	}

	private interface WeatherAction {
		Component run(WeatherZone z, CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
	}

	private static LiteralArgumentBuilder<CommandSourceStack> weatherCommands() {
		LiteralArgumentBuilder<CommandSourceStack> w = Commands.literal("weather").executes(BrCommands::listWeather);
		w.then(Commands.literal("menu").then(stationArg().executes(c -> weatherAct(c, (z, x) -> {
			ServerPlayer p = x.getSource().getPlayerOrException();
			Compat.openMenu(p, new StationMenu(p, ZoneManager.get().server.getLevel(Compat.dimensionKey(z.dimension)), z.station, z));
			return null;
		}))));
		var setArg = stationArg();
		for (WeatherZone.Weather weather : WeatherZone.Weather.values())
			setArg.then(Commands.literal(weather.name().toLowerCase()).executes(c -> weatherAct(c, (z, x) -> {
				z.weather = weather;
				return Component.translatable("battlerestore.cmd.weather", z.name, Component.translatable("battlerestore.weather." + weather.name().toLowerCase()));
			})));
		w.then(Commands.literal("set").then(setArg));
		var seasonArg = stationArg();
		for (int i = 0; i < 4; i++) {
			int season = i;
			seasonArg.then(Commands.literal(WeatherZone.SEASONS[i]).executes(c -> weatherAct(c, (z, x) -> {
				z.pickSeason(season);
				return Component.translatable("battlerestore.cmd.season", z.name, Component.translatable("battlerestore.season." + WeatherZone.SEASONS[season]));
			})));
		}
		w.then(Commands.literal("season").then(seasonArg));
		w.then(Commands.literal("auto").then(stationArg().executes(c -> weatherAct(c, (z, x) -> {
			z.autoSeasons = !z.autoSeasons;
			return Component.translatable(z.autoSeasons ? "battlerestore.cmd.seasons_auto_on" : "battlerestore.cmd.seasons_auto_off", z.name);
		}))));
		w.then(Commands.literal("rename").then(stationArg().then(Commands.argument("name", StringArgumentType.greedyString()).executes(c -> weatherAct(c, (z, x) -> {
			String n = StringArgumentType.getString(x, "name").strip();
			z.name = n.length() > 32 ? n.substring(0, 32) : n;
			return Component.translatable("battlerestore.cmd.renamed_station", z.id, z.name);
		})))));
		return w;
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> stationArg() {
		return Commands.argument("station", IntegerArgumentType.integer(1)).suggests((c, b) -> {
			if (ZoneManager.get() != null) for (WeatherZone z : ZoneManager.get().weather().zones()) b.suggest(z.id, Component.literal(z.name));
			return b.buildFuture();
		});
	}

	private static int weatherAct(CommandContext<CommandSourceStack> c, WeatherAction action) throws CommandSyntaxException {
		CommandSourceStack src = c.getSource();
		ZoneManager m = ZoneManager.get();
		WeatherZone z = m == null ? null : m.weather().zone(IntegerArgumentType.getInteger(c, "station"));
		if (z == null) {
			src.sendFailure(Component.translatable("battlerestore.cmd.no_station"));
			return 0;
		}
		ServerPlayer p = src.getPlayer();
		if (p != null && !m.weather().mayEdit(z, p)) {
			src.sendFailure(Component.translatable("battlerestore.menu.readonly", z.ownerName));
			return 0;
		}
		Component done = action.run(z, c);
		m.weather().changed();
		if (done != null) src.sendSuccess(() -> done, true);
		return 1;
	}

	private static int listWeather(CommandContext<CommandSourceStack> c) {
		CommandSourceStack src = c.getSource();
		ZoneManager m = ZoneManager.get();
		if (m == null || m.weather().zones().isEmpty()) {
			src.sendSuccess(() -> Component.translatable("battlerestore.cmd.no_stations"), false);
			return 0;
		}
		for (WeatherZone z : m.weather().zones()) {
			MutableComponent line = Component.literal("[" + z.id + "] ").withStyle(ChatFormatting.AQUA)
					.append(Component.literal(z.name + " ").withStyle(ChatFormatting.WHITE))
					.append(Component.translatable("battlerestore.cmd.weather_line", z.bounds.sizeX(), z.bounds.sizeZ(),
							Component.translatable("battlerestore.weather." + z.weather.name().toLowerCase()), StationMenu.seasonText(z)).withStyle(ChatFormatting.GRAY))
					.append(" ").append(Compat.runCommand(Component.translatable("battlerestore.cmd.open").withStyle(ChatFormatting.GREEN), "/br weather menu " + z.id));
			src.sendSuccess(() -> line, false);
		}
		return m.weather().zones().size();
	}

	private interface GuardAction {
		Component run(GuardZone z, CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
	}

	private static LiteralArgumentBuilder<CommandSourceStack> guardCommands() {
		LiteralArgumentBuilder<CommandSourceStack> g = Commands.literal("guard").executes(BrCommands::listGuards);
		g.then(Commands.literal("menu").then(guardArg().executes(c -> guardAct(c, (z, x) -> {
			ServerPlayer p = x.getSource().getPlayerOrException();
			Compat.openMenu(p, new GuardMenu(p, ZoneManager.get().guards().level(z), z.device, z));
			return null;
		}))));
		g.then(Commands.literal("clear").then(guardArg().executes(c -> guardAct(c, (z, x) ->
				Component.translatable("battlerestore.cmd.guard_cleared", z.name, ZoneManager.get().guards().clear(z))))));
		g.then(Commands.literal("rename").then(guardArg().then(Commands.argument("name", StringArgumentType.greedyString()).executes(c -> guardAct(c, (z, x) -> {
			String n = StringArgumentType.getString(x, "name").strip();
			z.name = n.length() > 32 ? n.substring(0, 32) : n;
			return Component.translatable("battlerestore.cmd.renamed_guard", z.id, z.name);
		})))));
		return g;
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> guardArg() {
		return Commands.argument("guard", IntegerArgumentType.integer(1)).suggests((c, b) -> {
			if (ZoneManager.get() != null) for (GuardZone z : ZoneManager.get().guards().zones()) b.suggest(z.id, Component.literal(z.name));
			return b.buildFuture();
		});
	}

	private static int guardAct(CommandContext<CommandSourceStack> c, GuardAction action) throws CommandSyntaxException {
		CommandSourceStack src = c.getSource();
		ZoneManager m = ZoneManager.get();
		GuardZone z = m == null ? null : m.guards().zone(IntegerArgumentType.getInteger(c, "guard"));
		if (z == null) {
			src.sendFailure(Component.translatable("battlerestore.cmd.no_guard"));
			return 0;
		}
		ServerPlayer p = src.getPlayer();
		if (p != null && !m.guards().mayEdit(z, p)) {
			src.sendFailure(Component.translatable("battlerestore.menu.readonly", z.ownerName));
			return 0;
		}
		Component done = action.run(z, c);
		m.guards().changed();
		if (done != null) src.sendSuccess(() -> done, true);
		return 1;
	}

	private static int listGuards(CommandContext<CommandSourceStack> c) {
		CommandSourceStack src = c.getSource();
		ZoneManager m = ZoneManager.get();
		if (m == null || m.guards().zones().isEmpty()) {
			src.sendSuccess(() -> Component.translatable("battlerestore.cmd.no_guards"), false);
			return 0;
		}
		for (GuardZone z : m.guards().zones()) {
			MutableComponent line = Component.literal("[" + z.id + "] ").withStyle(ChatFormatting.GREEN)
					.append(Component.literal(z.name + " ").withStyle(ChatFormatting.WHITE))
					.append(Component.translatable("battlerestore.cmd.guard_line", z.bounds.sizeX(), z.bounds.sizeZ(), GuardMenu.summary(z)).withStyle(ChatFormatting.GRAY))
					.append(" ").append(Compat.runCommand(Component.translatable("battlerestore.cmd.open").withStyle(ChatFormatting.GREEN), "/br guard menu " + z.id));
			src.sendSuccess(() -> line, false);
		}
		return m.guards().zones().size();
	}

	private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> zoneArg() {
		return Commands.argument("zone", IntegerArgumentType.integer(1)).suggests((c, b) -> {
			if (ZoneManager.get() != null) for (Zone z : ZoneManager.get().zones()) b.suggest(z.id, Component.literal(z.name));
			return b.buildFuture();
		});
	}

	private static int act(CommandContext<CommandSourceStack> c, Action action) throws CommandSyntaxException {
		CommandSourceStack src = c.getSource();
		ZoneManager m = ZoneManager.get();
		Zone z = m == null ? null : m.zone(IntegerArgumentType.getInteger(c, "zone"));
		if (z == null) {
			src.sendFailure(Component.translatable("battlerestore.cmd.no_zone"));
			return 0;
		}
		ServerPlayer p = src.getPlayer();
		if (p != null && !m.mayEdit(z, p)) {
			src.sendFailure(Component.translatable("battlerestore.menu.readonly", z.ownerName));
			return 0;
		}
		Component done = action.run(z, c);
		if (done != null) src.sendSuccess(() -> done, true);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> c) {
		CommandSourceStack src = c.getSource();
		ZoneManager m = ZoneManager.get();
		if (m == null || m.zones().isEmpty()) {
			src.sendSuccess(() -> Component.translatable("battlerestore.cmd.none"), false);
			return 0;
		}
		for (Zone z : m.zones()) {
			BlockPos p = z.core;
			MutableComponent line = Component.literal("[" + z.id + "] ").withStyle(ChatFormatting.AQUA)
					.append(Component.literal(z.name + " ").withStyle(ChatFormatting.WHITE))
					.append(Component.translatable("battlerestore.cmd.line", z.bounds.sizeX(), z.bounds.sizeZ(), p.getX(), p.getY(), p.getZ(), z.damage()).withStyle(ChatFormatting.GRAY))
					.append(" ").append(Compat.runCommand(Component.translatable("battlerestore.cmd.open").withStyle(ChatFormatting.GREEN), "/br menu " + z.id));
			src.sendSuccess(() -> line, false);
		}
		return m.zones().size();
	}
}
