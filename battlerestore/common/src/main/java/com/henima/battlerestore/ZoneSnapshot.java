package com.henima.battlerestore;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The remembered state of a whole zone, and its file format. Block states are written as text
 * ("minecraft:oak_stairs[facing=north,…]"), so a snapshot survives game and mod updates.
 */
final class ZoneSnapshot {
	private static final int MAGIC = 0x42525A31; // "BRZ1"

	final int minSection, sectionCount;
	final Map<Long, ChunkSnapshot> chunks = new HashMap<>();

	ZoneSnapshot(int minSection, int sectionCount) {
		this.minSection = minSection;
		this.sectionCount = sectionCount;
	}

	long countBlocks() {
		long n = 0;
		for (ChunkSnapshot c : chunks.values()) for (SectionSnapshot s : c.sections) n += s.nonAirBlocks();
		return n;
	}

	long bytes() {
		long n = 0;
		for (ChunkSnapshot c : chunks.values()) for (SectionSnapshot s : c.sections) n += s.bytes();
		return n;
	}

	/** Writes to a temporary file first, so a crash half way never damages the previous snapshot. */
	void write(Path file) throws IOException {
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp), 1 << 16), 1 << 16))) {
			Map<BlockState, Integer> ids = new IdentityHashMap<>();
			List<BlockState> states = new ArrayList<>();
			for (ChunkSnapshot c : chunks.values())
				for (SectionSnapshot s : c.sections)
					for (BlockState b : s.palette)
						if (b != null && ids.putIfAbsent(b, states.size()) == null) states.add(b);
			out.writeInt(MAGIC);
			out.writeInt(minSection);
			out.writeInt(sectionCount);
			out.writeInt(states.size());
			for (BlockState b : states) out.writeUTF(Compat.stateToString(b));
			out.writeInt(chunks.size());
			for (ChunkSnapshot c : chunks.values()) {
				out.writeInt(c.cx);
				out.writeInt(c.cz);
				for (SectionSnapshot s : c.sections) {
					out.writeByte(s.shift);
					out.writeShort(s.palette.length);
					for (BlockState b : s.palette) out.writeInt(b == null ? -1 : ids.get(b));
					for (long l : s.data) out.writeLong(l);
				}
				out.writeInt(c.blockEntities.size());
				for (Map.Entry<Integer, CompoundTag> e : c.blockEntities.entrySet()) {
					out.writeInt(e.getKey());
					NbtIo.write(e.getValue(), out);
				}
				out.writeInt(c.decorations.size());
				for (ChunkSnapshot.Decoration d : c.decorations) {
					out.writeLong(d.uuid().getMostSignificantBits());
					out.writeLong(d.uuid().getLeastSignificantBits());
					NbtIo.write(d.data(), out);
				}
			}
		}
		Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
	}

	static ZoneSnapshot read(Path file, Function<String, BlockState> parser) throws IOException {
		try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file), 1 << 16), 1 << 16))) {
			if (in.readInt() != MAGIC) throw new IOException("not a zone snapshot: " + file);
			ZoneSnapshot z = new ZoneSnapshot(in.readInt(), in.readInt());
			BlockState[] states = new BlockState[in.readInt()];
			for (int i = 0; i < states.length; i++) states[i] = parser.apply(in.readUTF());
			int n = in.readInt();
			for (int k = 0; k < n; k++) {
				ChunkSnapshot c = new ChunkSnapshot(in.readInt(), in.readInt(), new SectionSnapshot[z.sectionCount]);
				for (int s = 0; s < z.sectionCount; s++) {
					int shift = in.readByte();
					BlockState[] palette = new BlockState[in.readUnsignedShort()];
					for (int i = 0; i < palette.length; i++) {
						int id = in.readInt();
						palette[i] = id < 0 ? null : states[id];
					}
					long[] data = new long[shift < 0 ? 0 : 64 << shift];
					for (int i = 0; i < data.length; i++) data[i] = in.readLong();
					c.sections[s] = new SectionSnapshot(palette, shift, data);
				}
				int be = in.readInt();
				for (int i = 0; i < be; i++) {
					int key = in.readInt();
					c.blockEntities.put(key, NbtIo.read(in));
				}
				int de = in.readInt();
				for (int i = 0; i < de; i++) {
					UUID id = new UUID(in.readLong(), in.readLong());
					c.decorations.add(new ChunkSnapshot.Decoration(id, NbtIo.read(in)));
				}
				z.chunks.put(Zone.key(c.cx, c.cz), c);
			}
			return z;
		}
	}
}
