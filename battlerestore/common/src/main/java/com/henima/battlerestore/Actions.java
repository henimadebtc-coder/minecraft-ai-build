package com.henima.battlerestore;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** What the blocks and the item of this mod do when used. The loader-specific block and item classes only forward here. */
final class Actions {
	private Actions() {
	}

	static void useCore(ServerPlayer p, ServerLevel level, BlockPos pos) {
		if (ZoneManager.get() != null) Compat.openMenu(p, new CoreMenu(p, level, pos.immutable()));
	}

	static void useStation(ServerPlayer p, ServerLevel level, BlockPos pos) {
		if (ZoneManager.get() != null) Compat.openMenu(p, new StationMenu(p, level, pos.immutable(), null));
	}

	static void useGuard(ServerPlayer p, ServerLevel level, BlockPos pos) {
		if (ZoneManager.get() != null) Compat.openMenu(p, new GuardMenu(p, level, pos.immutable(), null));
	}

	/** A redstone pulse on a core means "the round is over, rebuild now". */
	static void coreSignal(ServerLevel level, BlockPos pos) {
		ZoneManager m = ZoneManager.get();
		Zone z = m == null ? null : m.byCore(level, pos);
		if (z != null) z.restoreNow();
	}

	static void markCorner(ServerPlayer p, ServerLevel level, BlockPos pos) {
		ZoneManager m = ZoneManager.get();
		if (m == null) return;
		Selection s = m.selection(p);
		String dimension = Compat.dimensionId(level);
		if (s.a == null || s.b != null || !s.dimension.equals(dimension)) {
			s.dimension = dimension;
			s.a = pos.immutable();
			s.b = null;
			say(p, Component.translatable("battlerestore.marker.first", pos.getX(), pos.getY(), pos.getZ()));
			return;
		}
		s.b = pos.immutable();
		Bounds b = s.bounds(Compat.minY(level), Compat.maxY(level));
		if (b.chunkCount() > ZoneManager.MAX_CHUNKS) Compat.overlay(p, Component.translatable("battlerestore.error.too_big", b.sizeX(), b.sizeZ()).withStyle(ChatFormatting.RED));
		else say(p, Component.translatable("battlerestore.marker.second", b.sizeX(), b.sizeZ()));
	}

	static void cycleDepth(ServerPlayer p) {
		ZoneManager m = ZoneManager.get();
		if (m == null) return;
		Selection s = m.selection(p);
		s.depthIndex = (s.depthIndex + 1) % Selection.DEPTHS.length;
		say(p, Component.translatable("battlerestore.marker.depth", CoreMenu.depthText(s.depth())));
	}

	private static void say(ServerPlayer p, Component text) {
		Compat.overlay(p, text);
	}
}
