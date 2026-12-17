package com.henima.battlerestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** Everything remembered about the part of a zone that lies in one chunk column. */
final class ChunkSnapshot {
	/** A painting, item frame, armour stand or display entity. */
	record Decoration(UUID uuid, CompoundTag data) {
	}

	final int cx, cz;
	final SectionSnapshot[] sections;
	/** Block entity data keyed by {@link Zone#packLocal}. */
	final Map<Integer, CompoundTag> blockEntities = new HashMap<>();
	final List<Decoration> decorations = new ArrayList<>();

	ChunkSnapshot(int cx, int cz, SectionSnapshot[] sections) {
		this.cx = cx;
		this.cz = cz;
		this.sections = sections;
	}
}
