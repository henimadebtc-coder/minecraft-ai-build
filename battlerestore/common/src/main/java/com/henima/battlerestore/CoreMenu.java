package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * The menu of a restore core, shown as a three-row chest whose items are buttons. It lives entirely on
 * the server, so the same code serves both Minecraft versions.
 */
final class CoreMenu {
	static final int SIZE = 27;
	private static final int[] PRESETS = {1, 3, 5, 7, 9, 13, 17};

	interface Click {
		void run(boolean rightClick);
	}

	record Button(Item icon, boolean glowing, Component name, List<Component> lines, Click click) {
	}

	private final ServerPlayer player;
	private final ServerLevel level;
	final BlockPos core;
	/** Set when the menu was opened by command for a particular zone. */
	private final Zone fixed;
	private int depthIndex;
	/** The dangerous button that was clicked once, and until when a second click confirms it. */
	private int armed = -1;
	private long armedUntil;

	CoreMenu(ServerPlayer player, ServerLevel level, BlockPos core) {
		this(player, level, core, null);
	}

	CoreMenu(ServerPlayer player, ServerLevel level, BlockPos core, Zone fixed) {
		this.player = player;
		this.level = level;
		this.core = core;
		this.fixed = fixed;
	}

	static Component title() {
		return Component.translatable("battlerestore.menu.title");
	}

	boolean isValid() {
		if (ZoneManager.get() == null) return false;
		if (fixed != null) return ZoneManager.get().zone(fixed.id) == fixed;
		return Compat.levelOf(player) == level && player.blockPosition().distSqr(core) < 64 && level.getBlockState(core).getBlock() == Content.core();
	}

	private Zone zone() {
		return fixed != null ? fixed : ZoneManager.get().byCore(level, core);
	}

	Button[] buttons() {
		Button[] b = new Button[SIZE];
		Zone z = zone();
		if (z == null) unbound(b);
		else bound(b, z);
		Button blank = new Button(Compat.item("gray_stained_glass_pane"), false, Component.literal(" "), List.of(), null);
		for (int i = 0; i < SIZE; i++) if (b[i] == null) b[i] = blank;
		return b;
	}

	void click(int slot, boolean rightClick) {
		Button[] b = buttons();
		if (slot < 0 || slot >= SIZE || b[slot].click() == null) return;
		Zone before = zone();
		b[slot].click().run(rightClick);
		if (before != null) before.metaDirty = true;
	}

	// ------------------------------------------------------------------ choosing an area

	private void unbound(Button[] b) {
		ZoneManager m = ZoneManager.get();
		int depth = Selection.DEPTHS[depthIndex];
		b[4] = new Button(Content.core().asItem(), false, title("battlerestore.menu.choose"), lines("battlerestore.menu.choose.1", "battlerestore.menu.choose.2"), null);
		for (int i = 0; i < PRESETS.length; i++) {
			int n = PRESETS[i];
			Bounds box = Bounds.chunks(core, n, depth, Compat.minY(level), Compat.maxY(level));
			b[10 + i] = new Button(n <= 5 ? Compat.item("lime_concrete") : n <= 9 ? Compat.item("yellow_concrete") : Compat.item("orange_concrete"), false,
					title("battlerestore.menu.preset", n, n), List.of(line("battlerestore.menu.preset.1", box.sizeX(), box.sizeZ()), hint("battlerestore.menu.click_create")),
					r -> create(box));
		}
		Selection s = m.selection(player);
		boolean usable = s.complete() && s.dimension.equals(Compat.dimensionId(level));
		Bounds sel = usable ? s.bounds(Compat.minY(level), Compat.maxY(level)) : null;
		b[21] = usable
				? new Button(Compat.item("spyglass"), true, title("battlerestore.menu.selection"), List.of(line("battlerestore.menu.preset.1", sel.sizeX(), sel.sizeZ()),
						line("battlerestore.menu.depth.now", depthText(s.depth())), hint("battlerestore.menu.click_create")), r -> create(sel))
				: new Button(Compat.item("spyglass"), false, title("battlerestore.menu.selection"), lines("battlerestore.menu.selection.none.1", "battlerestore.menu.selection.none.2"), null);
		b[23] = new Button(Compat.item("ladder"), false, title("battlerestore.menu.depth"), List.of(line("battlerestore.menu.depth.now", depthText(depth)),
				line("battlerestore.menu.depth.1"), hint("battlerestore.menu.click_change")), r -> depthIndex = (depthIndex + 1) % Selection.DEPTHS.length);
	}

	private void create(Bounds box) {
		Component error = ZoneManager.get().create(player, level, box, core);
		if (error != null) Compat.overlay(player, error.copy().withStyle(ChatFormatting.RED));
		else ZoneManager.get().clearSelection(player);
	}

	// ------------------------------------------------------------------ running a zone

	private void bound(Button[] b, Zone z) {
		ZoneManager m = ZoneManager.get();
		boolean edit = m.mayEdit(z, player);
		b[4] = new Button(Content.core().asItem(), z.isRestoring(), Component.literal(z.name).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)), status(z, edit), null);
		if (!edit) return;

		b[10] = new Button(Compat.item("clock"), false, title("battlerestore.menu.delay"), List.of(value(timeText(z.delaySeconds)), line("battlerestore.menu.delay.1"), hint("battlerestore.menu.left_right")),
				r -> z.delaySeconds = cycle(Zone.DELAYS, z.delaySeconds, r ? -1 : 1));
		b[11] = new Button(Compat.item("bricks"), false, title("battlerestore.menu.speed"), List.of(value(Component.translatable("battlerestore.menu.speed.value", z.speed)), line("battlerestore.menu.speed.1"), hint("battlerestore.menu.left_right")),
				r -> z.speed = cycle(Zone.SPEEDS, z.speed, r ? -1 : 1));
		b[12] = new Button(z.automatic ? Compat.item("lime_dye") : Compat.item("gray_dye"), z.automatic, title("battlerestore.menu.auto"), List.of(onOff(z.automatic), line("battlerestore.menu.auto.1"), line("battlerestore.menu.auto.2"), hint("battlerestore.menu.click_change")),
				r -> z.automatic = !z.automatic);
		b[13] = new Button(Compat.item("emerald"), true, title("battlerestore.menu.now"), lines("battlerestore.menu.now.1", "battlerestore.menu.now.2"), r -> z.restoreNow());
		b[14] = new Button(Compat.item("chest"), z.restoreContents, title("battlerestore.menu.contents"), List.of(onOff(z.restoreContents), line("battlerestore.menu.contents.1"), line("battlerestore.menu.contents.2"), hint("battlerestore.menu.click_change")),
				r -> z.restoreContents = !z.restoreContents);
		b[15] = new Button(Compat.item("name_tag"), false, title("battlerestore.menu.access"), List.of(value(Component.translatable(z.everyoneMayEdit ? "battlerestore.menu.access.all" : "battlerestore.menu.access.owner", z.ownerName)), hint("battlerestore.menu.click_change")),
				r -> z.everyoneMayEdit = !z.everyoneMayEdit);
		b[16] = new Button(Compat.item("soul_torch"), z.showUntil > m.clock(), title("battlerestore.menu.show"), lines("battlerestore.menu.show.1"), r -> z.showUntil = m.clock() + 600);

		if (z.status == Zone.Status.CAPTURING) return;
		List<Component> again = new ArrayList<>(lines("battlerestore.menu.again.1", "battlerestore.menu.again.2"));
		if (z.damage() > 0) again.add(Component.translatable("battlerestore.menu.again.warn", z.damage()).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
		again.add(confirm(21));
		b[21] = new Button(Compat.item("writable_book"), isArmed(21), title("battlerestore.menu.again"), again, r -> dangerous(21, z::startCapture));
		if (m.hasPrevious(z)) b[22] = new Button(Compat.item("book"), isArmed(22), title("battlerestore.menu.undo"), List.of(line("battlerestore.menu.undo.1"), confirm(22)), r -> dangerous(22, () -> m.undoRemember(z)));
		b[23] = new Button(Compat.item("barrier"), isArmed(23), title("battlerestore.menu.delete"), List.of(line("battlerestore.menu.delete.1"), confirm(23)), r -> dangerous(23, () -> m.delete(z)));
	}

	private List<Component> status(Zone z, boolean edit) {
		List<Component> l = new ArrayList<>();
		l.add(line("battlerestore.menu.size", z.bounds.sizeX(), z.bounds.sizeZ(), z.bounds.minY()));
		switch (z.status) {
			case CAPTURING -> l.add(good(Component.translatable("battlerestore.menu.capturing", Math.round(z.captureProgress() * 100))));
			case BROKEN -> l.add(Component.translatable("battlerestore.menu.broken").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED)));
			case READY -> {
				l.add(line("battlerestore.menu.blocks", z.blockCount));
				int damage = z.damage(), wait = z.secondsToRestore(ZoneManager.get().clock());
				if (damage == 0) l.add(good(Component.translatable("battlerestore.menu.intact")));
				else {
					l.add(Component.translatable("battlerestore.menu.damage", damage).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
					if (z.isRestoring()) l.add(good(Component.translatable("battlerestore.menu.restoring", Math.round(z.restoreProgress() * 100))));
					else if (!z.automatic) l.add(line("battlerestore.menu.manual"));
					else if (wait >= 0) l.add(line("battlerestore.menu.wait", timeText(wait)));
				}
			}
		}
		l.add(edit ? styled(ChatFormatting.DARK_GRAY, "battlerestore.menu.rename", z.id) : line("battlerestore.menu.readonly", z.ownerName));
		return l;
	}

	/** Needs two clicks within five seconds. */
	private void dangerous(int slot, Runnable action) {
		if (isArmed(slot)) {
			armed = -1;
			action.run();
		} else {
			armed = slot;
			armedUntil = ZoneManager.get().clock() + 100;
		}
	}

	private boolean isArmed(int slot) {
		return armed == slot && ZoneManager.get().clock() < armedUntil;
	}

	private Component confirm(int slot) {
		return isArmed(slot) ? Component.translatable("battlerestore.menu.confirm").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.RED).withBold(true)) : hint("battlerestore.menu.click_twice");
	}

	private static int cycle(int[] values, int now, int step) {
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

	private static MutableComponent styled(ChatFormatting color, String key, Object... args) {
		return Component.translatable(key, args).withStyle(s -> s.withItalic(false).withColor(color));
	}

	private static Component title(String key, Object... args) {
		return styled(ChatFormatting.WHITE, key, args);
	}

	private static Component line(String key, Object... args) {
		return styled(ChatFormatting.GRAY, key, args);
	}

	private static Component hint(String key) {
		return styled(ChatFormatting.DARK_AQUA, key);
	}

	private static List<Component> lines(String... keys) {
		List<Component> l = new ArrayList<>();
		for (String k : keys) l.add(line(k));
		return l;
	}

	private static Component value(Component text) {
		return styled(ChatFormatting.YELLOW, "battlerestore.menu.value", text);
	}

	private static Component onOff(boolean on) {
		return styled(on ? ChatFormatting.GREEN : ChatFormatting.RED, on ? "battlerestore.menu.on" : "battlerestore.menu.off");
	}

	private static Component good(MutableComponent text) {
		return text.withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN));
	}
}
