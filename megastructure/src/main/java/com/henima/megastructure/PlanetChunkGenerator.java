package com.henima.megastructure;

import com.henima.megastructure.gen.Planet;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Chunk generator for the 巨构 planet: alien steppe terrain plus grammar-composed megastructures. */
public class PlanetChunkGenerator extends ChunkGenerator {
	public static final MapCodec<PlanetChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)
	).apply(i, PlanetChunkGenerator::new));

	private volatile Planet planet;

	public PlanetChunkGenerator(BiomeSource biomeSource) {
		super(biomeSource);
	}

	public Planet planet(long seed) {
		Planet p = planet;
		if (p == null || p.seed != seed) {
			p = new Planet(seed);
			planet = p;
		}
		return p;
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState,
			StructureManager structureManager, BiomeManager biomeManager, WorldGenRegion region, Set<Holder<Biome>> biomes) {
		Planet p = planet(randomState.seed());
		int minY = chunk.getMinY();
		int maxY = minY + chunk.getHeight() - 1;
		LevelChunkSection[] sections = chunk.getSections();
		for (LevelChunkSection s : sections) s.acquire();
		Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
		try {
			p.fillChunk(chunk.getPos().x(), chunk.getPos().z(), minY, maxY, (lx, y, lz, code) -> {
				BlockState st = Palette.state(code, bx + lx, y, bz + lz);
				LevelChunkSection sec = sections[chunk.getSectionIndex(y)];
				sec.setBlockState(lx, y & 15, lz, st, false);
				if (!st.isAir()) {
					ocean.update(lx, y, lz, st);
					surface.update(lx, y, lz, st);
				}
			});
		} finally {
			for (LevelChunkSection s : sections) s.release();
		}
		return CompletableFuture.completedFuture(chunk);
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion region) {
	}

	@Override
	public int getGenDepth() {
		return 2096;
	}

	@Override
	public int getSeaLevel() {
		return Planet.SEA;
	}

	@Override
	public int getMinY() {
		return Planet.MIN_Y;
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
		int h = planet(randomState.seed()).surface(x, z);
		if (type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG) return h + 1;
		return Math.max(h, Planet.SEA) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
		int h = planet(randomState.seed()).surface(x, z);
		int minY = level.getMinY();
		BlockState[] col = new BlockState[level.getHeight()];
		for (int i = 0; i < col.length; i++) {
			int y = minY + i;
			col[i] = y <= h - 4 ? Blocks.STONE.defaultBlockState()
					: y <= h ? Blocks.DIRT.defaultBlockState()
					: y <= Planet.SEA ? Blocks.WATER.defaultBlockState()
					: Blocks.AIR.defaultBlockState();
		}
		return new NoiseColumn(minY, col);
	}

	@Override
	public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos, SamplerContext context) {
		Planet p = planet(randomState.seed());
		int cx = Math.floorDiv(pos.getX(), Planet.CELL), cz = Math.floorDiv(pos.getZ(), Planet.CELL);
		String d = p.describe(cx, cz);
		info.add("巨构 site " + cx + "," + cz + ": " + (d == null ? "(open steppe)" : d));
		var c = p.nearestColossus(pos.getX(), pos.getZ());
		if (c != null) info.add("主巨构 " + c.kind + " — " + c.purpose + String.format(" @ %d, %d (%.0f m)",
				(int) c.xf.ox, (int) c.xf.oz, Math.hypot(c.xf.ox - pos.getX(), c.xf.oz - pos.getZ())));
	}
}
