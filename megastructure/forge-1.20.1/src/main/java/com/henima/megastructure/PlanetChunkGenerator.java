package com.henima.megastructure;

import com.henima.megastructure.gen.Colossi;
import com.henima.megastructure.gen.Planet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Chunk generator for the 巨构 planet (1.20.1). The whole column — steppe and megastructures — is written in
 * the surface step, where the world seed is at hand; the noise step leaves the chunk empty.
 */
public class PlanetChunkGenerator extends ChunkGenerator {
	public static final Codec<PlanetChunkGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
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
	protected Codec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState randomState, long seed) {
		planet(seed); // the level is being created: remember its seed for heights asked before any chunk exists
		return super.createState(sets, randomState, seed);
	}

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState,
			StructureManager structureManager, ChunkAccess chunk) {
		return CompletableFuture.completedFuture(chunk);
	}

	@Override
	public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
		Planet p = planet(region.getSeed());
		int minY = chunk.getMinBuildHeight();
		int maxY = minY + chunk.getHeight() - 1;
		LevelChunkSection[] sections = chunk.getSections();
		for (LevelChunkSection s : sections) s.acquire();
		Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
		try {
			p.fillChunk(chunk.getPos().x, chunk.getPos().z, minY, maxY, (lx, y, lz, code) -> {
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
	}

	@Override
	public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
			StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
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
		Planet p = planet;
		if (p == null) return Planet.SEA + 1;
		int h = p.surface(x, z);
		if (type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG) return h + 1;
		return Math.max(h, Planet.SEA) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
		Planet p = planet;
		int h = p == null ? Planet.SEA : p.surface(x, z);
		int minY = level.getMinBuildHeight();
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
	public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
		Planet p = planet;
		if (p == null) return;
		int cx = Math.floorDiv(pos.getX(), Planet.CELL), cz = Math.floorDiv(pos.getZ(), Planet.CELL);
		String d = p.describe(cx, cz);
		info.add("巨构 site " + cx + "," + cz + ": " + (d == null ? "(open steppe)" : d));
		Colossi.Colossus c = p.nearestColossus(pos.getX(), pos.getZ());
		if (c != null) info.add("主巨构 " + c.kind + " — " + c.purpose + String.format(" @ %d, %d (%.0f m)",
				(int) c.xf.ox, (int) c.xf.oz, Math.hypot(c.xf.ox - pos.getX(), c.xf.oz - pos.getZ())));
	}
}
