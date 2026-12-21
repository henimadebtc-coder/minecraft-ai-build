package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The menu of a spawn guard (防刷怪装置). */
final class GuardMenu extends ButtonMenu {
	private final ServerPlayer player;
	private final ServerLevel level;
	final BlockPos device;
	private final GuardZone fixed;

	GuardMenu(ServerPlayer player, ServerLevel level, BlockPos device, GuardZone fixed) {
		this.player = player;
		this.level = level;
		this.device = device;
		this.fixed = fixed;
	}

	@Override
	Component menuTitle() {
		return Component.translatable("battlerestore.guard.title");
	}

	@Override
	boolean isValid() {
		ZoneManager m = ZoneManager.get();
		if (m == null) return false;
		if (fixed != null) return m.guards().zone(fixed.id) == fixed;
		return Compat.levelOf(player) == level && player.blockPosition().distSqr(device) < 64 && level.getBlockState(device).getBlock() == Content.guard();
	}

	private GuardZone zone() {
		return fixed != null ? fixed : ZoneManager.get().guards().byDevice(level, device);
	}

	@Override
	void fill(Button[] b) {
		GuardZone z = zone();
		if (z == null) areaChoices(b, player, level, device, Content.guard().asItem(), "battlerestore.guard", box -> ZoneManager.get().guards().create(player, level, box, device));
		else bound(b, z);
	}

	@Override
	void changed() {
		ZoneManager.get().guards().changed();
	}

	private void bound(Button[] b, GuardZone z) {
		Guards g = ZoneManager.get().guards();
		boolean edit = g.mayEdit(z, player);
		int inside = g.monstersInside(z).size();
		List<Component> status = new ArrayList<>();
		status.add(line("battlerestore.station.size", z.bounds.sizeX(), z.bounds.sizeZ()));
		status.add(value(summary(z)));
		status.add(line("battlerestore.guard.inside", inside));
		status.add(edit ? styled(ChatFormatting.DARK_GRAY, "battlerestore.guard.rename", z.id) : line("battlerestore.menu.readonly", z.ownerName));
		b[4] = new Button(Content.guard().asItem(), z.monsters || z.animals, Component.literal(z.name).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN)), status, null);
		if (!edit) return;

		b[10] = toggle("zombie_head", "battlerestore.guard.monsters", z.monsters, r -> z.monsters = !z.monsters);
		b[11] = toggle("egg", "battlerestore.guard.animals", z.animals, r -> z.animals = !z.animals);
		b[12] = toggle("spawner", "battlerestore.guard.spawners", z.spawners, r -> z.spawners = !z.spawners);
		b[13] = toggle("iron_sword", "battlerestore.guard.sweep", z.sweep, r -> z.sweep = !z.sweep);
		b[15] = new Button(Compat.item("tnt"), false, title("battlerestore.guard.clear"),
				List.of(line("battlerestore.guard.inside", inside), line("battlerestore.guard.clear.1"), line("battlerestore.guard.named"), hint("battlerestore.guard.click_clear")),
				r -> Compat.overlay(player, good(Component.translatable("battlerestore.guard.cleared", g.clear(z)))));
		b[18] = new Button(Compat.item("name_tag"), false, title("battlerestore.menu.access"), List.of(value(Component.translatable(z.everyoneMayEdit ? "battlerestore.menu.access.all" : "battlerestore.menu.access.owner", z.ownerName)), hint("battlerestore.menu.click_change")),
				r -> z.everyoneMayEdit = !z.everyoneMayEdit);
		b[25] = new Button(Compat.item("soul_torch"), z.showUntil > ZoneManager.get().clock(), title("battlerestore.menu.show"), lines("battlerestore.guard.show.1"), r -> z.showUntil = ZoneManager.get().clock() + 600);
		b[26] = new Button(Compat.item("barrier"), isArmed(26), title("battlerestore.guard.delete"), List.of(line("battlerestore.guard.delete.1"), confirm(26)), r -> dangerous(26, () -> g.delete(z)));
	}

	/** A switch: its name, on or off, two lines of explanation, and what a click does. */
	private static Button toggle(String icon, String key, boolean on, Click click) {
		return new Button(Compat.item(icon), on, title(key), List.of(onOff(on), line(key + ".1"), line(key + ".2"), hint("battlerestore.menu.click_change")), click);
	}

	/** "怪物、刷怪笼" — what is kept out. */
	static Component summary(GuardZone z) {
		List<String> keys = new ArrayList<>();
		if (z.monsters) keys.add("battlerestore.guard.kind.monsters");
		if (z.animals) keys.add("battlerestore.guard.kind.animals");
		if (z.spawners) keys.add("battlerestore.guard.kind.spawners");
		if (keys.isEmpty()) return Component.translatable("battlerestore.guard.blocks_nothing");
		var list = Component.translatable(keys.get(0));
		for (int i = 1; i < keys.size(); i++) list.append(Component.translatable("battlerestore.guard.and")).append(Component.translatable(keys.get(i)));
		return Component.translatable("battlerestore.guard.blocks", list);
	}
}
