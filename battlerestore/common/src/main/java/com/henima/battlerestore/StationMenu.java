package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The menu of a weather station. */
final class StationMenu extends ButtonMenu {
	private static final String[] WEATHER_ICONS = {"clock", "sunflower", "water_bucket", "lightning_rod", "snowball", "white_wool", "sand"};
	private static final String[] SEASON_ICONS = {"pink_tulip", "oak_leaves", "orange_dye", "snow_block"};

	private final ServerPlayer player;
	private final ServerLevel level;
	final BlockPos station;
	private final WeatherZone fixed;

	StationMenu(ServerPlayer player, ServerLevel level, BlockPos station, WeatherZone fixed) {
		this.player = player;
		this.level = level;
		this.station = station;
		this.fixed = fixed;
	}

	@Override
	Component menuTitle() {
		return Component.translatable("battlerestore.station.title");
	}

	@Override
	boolean isValid() {
		ZoneManager m = ZoneManager.get();
		if (m == null) return false;
		if (fixed != null) return m.weather().zone(fixed.id) == fixed;
		return Compat.levelOf(player) == level && player.blockPosition().distSqr(station) < 64 && level.getBlockState(station).getBlock() == Content.station();
	}

	private WeatherZone zone() {
		return fixed != null ? fixed : ZoneManager.get().weather().byStation(level, station);
	}

	@Override
	void fill(Button[] b) {
		WeatherZone z = zone();
		if (z == null) unbound(b);
		else bound(b, z);
	}

	@Override
	void changed() {
		ZoneManager.get().weather().changed();
	}

	private void unbound(Button[] b) {
		ZoneManager m = ZoneManager.get();
		b[4] = new Button(Content.station().asItem(), false, title("battlerestore.station.choose"), lines("battlerestore.station.choose.1", "battlerestore.menu.choose.2"), null);
		for (int i = 0; i < CoreMenu.PRESETS.length; i++) {
			int n = CoreMenu.PRESETS[i];
			Bounds box = Bounds.chunks(station, n, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level));
			b[10 + i] = new Button(Compat.item(n <= 5 ? "lime_concrete" : n <= 9 ? "yellow_concrete" : "orange_concrete"), false, title("battlerestore.menu.preset", n, n),
					List.of(line("battlerestore.station.preset.1", box.sizeX(), box.sizeZ()), hint("battlerestore.station.click_create")), r -> create(box));
		}
		Selection s = m.selection(player);
		boolean usable = s.complete() && s.dimension.equals(Compat.dimensionId(level));
		Bounds sel = usable ? Bounds.of(s.a, s.b, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)) : null;
		b[22] = usable
				? new Button(Compat.item("spyglass"), true, title("battlerestore.menu.selection"), List.of(line("battlerestore.station.preset.1", sel.sizeX(), sel.sizeZ()), hint("battlerestore.station.click_create")), r -> create(sel))
				: new Button(Compat.item("spyglass"), false, title("battlerestore.menu.selection"), lines("battlerestore.menu.selection.none.1", "battlerestore.menu.selection.none.2"), null);
	}

	private void create(Bounds box) {
		Component error = ZoneManager.get().weather().create(player, level, box, station);
		if (error != null) Compat.overlay(player, error.copy().withStyle(ChatFormatting.RED));
		else ZoneManager.get().clearSelection(player);
	}

	private void bound(Button[] b, WeatherZone z) {
		Weathers w = ZoneManager.get().weather();
		boolean edit = w.mayEdit(z, player);
		List<Component> status = new ArrayList<>();
		status.add(line("battlerestore.station.size", z.bounds.sizeX(), z.bounds.sizeZ()));
		status.add(value(Component.translatable("battlerestore.weather." + z.weather.name().toLowerCase())));
		status.add(value(seasonText(z)));
		status.add(edit ? styled(ChatFormatting.DARK_GRAY, "battlerestore.station.rename", z.id) : line("battlerestore.menu.readonly", z.ownerName));
		b[4] = new Button(Content.station().asItem(), z.changing(), Component.literal(z.name).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)), status, null);
		if (!edit) return;

		WeatherZone.Weather[] all = WeatherZone.Weather.values();
		for (int i = 0; i < all.length; i++) {
			WeatherZone.Weather weather = all[i];
			boolean on = z.weather == weather;
			String key = "battlerestore.weather." + weather.name().toLowerCase();
			b[10 + i] = new Button(Compat.item(WEATHER_ICONS[i]), on, title(key), List.of(line(key + ".1"), on ? styled(ChatFormatting.GREEN, "battlerestore.station.now_on") : hint("battlerestore.station.click_pick")),
					r -> z.weather = weather);
		}
		for (int i = 0; i < 4; i++) {
			int season = i;
			boolean on = z.season() == i;
			String key = "battlerestore.season." + WeatherZone.SEASONS[i];
			b[19 + i] = new Button(Compat.item(SEASON_ICONS[i]), on, title(key), List.of(line(key + ".1"), on ? styled(ChatFormatting.GREEN, z.changing() ? "battlerestore.station.arriving" : "battlerestore.station.now_on")
					: hint("battlerestore.station.click_season")), r -> z.pickSeason(season));
		}
		b[23] = new Button(Compat.item(z.autoSeasons ? "lime_dye" : "gray_dye"), z.autoSeasons, title("battlerestore.station.auto"),
				List.of(onOff(z.autoSeasons), line("battlerestore.station.auto.1", timeText(z.seasonMinutes * 60)), hint("battlerestore.menu.click_change")), r -> z.autoSeasons = !z.autoSeasons);
		b[24] = new Button(Compat.item("clock"), false, title("battlerestore.station.length"),
				List.of(value(timeText(z.seasonMinutes * 60)), line("battlerestore.station.length.1"), hint("battlerestore.menu.left_right")),
				r -> z.seasonMinutes = cycle(WeatherZone.SEASON_MINUTES, z.seasonMinutes, r ? -1 : 1));
		b[18] = new Button(Compat.item("name_tag"), false, title("battlerestore.menu.access"), List.of(value(Component.translatable(z.everyoneMayEdit ? "battlerestore.menu.access.all" : "battlerestore.menu.access.owner", z.ownerName)), hint("battlerestore.menu.click_change")),
				r -> z.everyoneMayEdit = !z.everyoneMayEdit);
		b[25] = new Button(Compat.item("soul_torch"), z.showUntil > ZoneManager.get().clock(), title("battlerestore.menu.show"), lines("battlerestore.menu.show.1"), r -> z.showUntil = ZoneManager.get().clock() + 600);
		b[26] = new Button(Compat.item("barrier"), isArmed(26), title("battlerestore.station.delete"), List.of(line("battlerestore.station.delete.1"), confirm(26)), r -> dangerous(26, () -> w.delete(z)));
	}

	static Component seasonText(WeatherZone z) {
		Component season = Component.translatable("battlerestore.season." + WeatherZone.SEASONS[z.season()]);
		if (z.changing()) return Component.translatable("battlerestore.station.season_coming", season);
		if (z.autoSeasons) return Component.translatable("battlerestore.station.season_auto", season, Math.round((z.phase - Math.floor(z.phase)) * 100));
		return Component.translatable("battlerestore.station.season", season);
	}

}
