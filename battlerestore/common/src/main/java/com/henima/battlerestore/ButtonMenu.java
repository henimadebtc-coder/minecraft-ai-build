package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/** A menu shown as a three-row chest whose items are buttons. It lives entirely on the server. */
abstract class ButtonMenu {
	static final int SIZE = 27;

	interface Click {
		void run(boolean rightClick);
	}

	record Button(Item icon, boolean glowing, Component name, List<Component> lines, Click click) {
	}

	/** The dangerous button that was clicked once, and until when a second click confirms it. */
	private int armed = -1;
	private long armedUntil;

	abstract Component menuTitle();

	abstract boolean isValid();

	abstract void fill(Button[] buttons);

	/** Called after any click. */
	void changed() {
	}

	final Button[] buttons() {
		Button[] b = new Button[SIZE];
		fill(b);
		Button blank = new Button(Compat.item("gray_stained_glass_pane"), false, Component.literal(" "), List.of(), null);
		for (int i = 0; i < SIZE; i++) if (b[i] == null) b[i] = blank;
		return b;
	}

	final void click(int slot, boolean rightClick) {
		Button[] b = buttons();
		if (slot < 0 || slot >= SIZE || b[slot].click() == null) return;
		b[slot].click().run(rightClick);
		changed();
	}

	/** Needs two clicks within five seconds. */
	void dangerous(int slot, Runnable action) {
		if (isArmed(slot)) {
			armed = -1;
			action.run();
		} else {
			armed = slot;
			armedUntil = ZoneManager.get().clock() + 100;
		}
	}

	boolean isArmed(int slot) {
		return armed == slot && ZoneManager.get().clock() < armedUntil;
	}

	Component confirm(int slot) {
		return isArmed(slot) ? Component.translatable("battlerestore.menu.confirm").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)) : hint("battlerestore.menu.click_twice");
	}

	/**
	 * The first page of a weather station or spawn guard: whole chunks around the block, or the marked rectangle; always
	 * from the bottom of the world to the top.
	 * @param keys battlerestore.station or battlerestore.guard: their .choose, .choose.1 and .click_create texts
	 * @param create makes the area and answers an error, or null
	 */
	static void areaChoices(Button[] b, ServerPlayer player, ServerLevel level, BlockPos at, Item icon, String keys, Function<Bounds, Component> create) {
		ZoneManager m = ZoneManager.get();
		b[4] = new Button(icon, false, title(keys + ".choose"), lines(keys + ".choose.1", "battlerestore.menu.choose.2"), null);
		for (int i = 0; i < CoreMenu.PRESETS.length; i++) {
			int n = CoreMenu.PRESETS[i];
			Bounds box = Bounds.chunks(at, n, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level));
			b[10 + i] = new Button(Compat.item(n <= 5 ? "lime_concrete" : n <= 9 ? "yellow_concrete" : "orange_concrete"), false, title("battlerestore.menu.preset", n, n),
					List.of(line("battlerestore.station.preset.1", box.sizeX(), box.sizeZ()), hint(keys + ".click_create")), r -> make(player, create, box));
		}
		Selection s = m.selection(player);
		boolean usable = s.complete() && s.dimension.equals(Compat.dimensionId(level));
		Bounds sel = usable ? Bounds.of(s.a, s.b, Integer.MAX_VALUE, Compat.minY(level), Compat.maxY(level)) : null;
		b[22] = usable
				? new Button(Compat.item("spyglass"), true, title("battlerestore.menu.selection"), List.of(line("battlerestore.station.preset.1", sel.sizeX(), sel.sizeZ()), hint(keys + ".click_create")), r -> make(player, create, sel))
				: new Button(Compat.item("spyglass"), false, title("battlerestore.menu.selection"), lines("battlerestore.menu.selection.none.1", "battlerestore.menu.selection.none.2"), null);
	}

	private static void make(ServerPlayer player, Function<Bounds, Component> create, Bounds box) {
		Component error = create.apply(box);
		if (error != null) Compat.overlay(player, error.copy().withStyle(ChatFormatting.RED));
		else ZoneManager.get().clearSelection(player);
	}

	static int cycle(int[] values, int now, int step) {
		int at = 0;
		for (int i = 0; i < values.length; i++) if (values[i] <= now) at = i;
		return values[Math.floorMod(at + step, values.length)];
	}


	// ------------------------------------------------------------------ text

	static Component timeText(int seconds) {
		return seconds < 60 ? Component.translatable("battlerestore.time.seconds", seconds)
				: seconds % 60 == 0 ? Component.translatable("battlerestore.time.minutes", seconds / 60)
				: Component.translatable("battlerestore.time.both", seconds / 60, seconds % 60);
	}

	static Component depthText(int depth) {
		return depth == Integer.MAX_VALUE ? Component.translatable("battlerestore.depth.bottom") : Component.translatable("battlerestore.depth.blocks", depth);
	}

	static MutableComponent styled(ChatFormatting color, String key, Object... args) {
		return Component.translatable(key, args).withStyle(s -> s.withItalic(false).withColor(color));
	}

	static Component title(String key, Object... args) {
		return styled(ChatFormatting.WHITE, key, args);
	}

	static Component line(String key, Object... args) {
		return styled(ChatFormatting.GRAY, key, args);
	}

	static Component hint(String key) {
		return styled(ChatFormatting.DARK_AQUA, key);
	}

	static List<Component> lines(String... keys) {
		List<Component> l = new ArrayList<>();
		for (String k : keys) l.add(line(k));
		return l;
	}

	static Component value(Component text) {
		return styled(ChatFormatting.YELLOW, "battlerestore.menu.value", text);
	}

	static Component onOff(boolean on) {
		return styled(on ? ChatFormatting.GREEN : ChatFormatting.RED, on ? "battlerestore.menu.on" : "battlerestore.menu.off");
	}

	static Component good(MutableComponent text) {
		return text.withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN));
	}
}
