package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
