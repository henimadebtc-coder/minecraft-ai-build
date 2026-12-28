package com.henima.amancity.forge;

import com.henima.amancity.core.Mega;
import com.henima.amancity.core.Out;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** Fills a whole dimension with the megacity. Everything, people and chests included, is written in the noise step, so
 *  chunks are made on several threads at once. */
public class MegaGenerator extends ChunkGenerator {
    public static final Codec<MegaGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, MegaGenerator::new));
    private volatile Mega mega; private volatile long seed;
    public MegaGenerator(BiomeSource b) { super(b); }
    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState rs, long seed) { this.seed = seed; mega = new Mega(seed); return super.createState(sets, rs, seed); }
    public Mega mega() { Mega m = mega; return m != null ? m : (mega = new Mega(seed)); }

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor ex, Blender b, RandomState rs, StructureManager sm, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> { fill(chunk); return chunk; }, Util.backgroundExecutor());
    }
    private void fill(ChunkAccess chunk) {
        LevelChunkSection[] sec = chunk.getSections(); for (LevelChunkSection s : sec) s.acquire();
        try { Writer w = new Writer(chunk, sec); mega().generate(w); w.finish(); } finally { for (LevelChunkSection s : sec) s.release(); }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }
    private static final class Writer extends Out {
        private final ChunkAccess chunk; private final LevelChunkSection[] sec; private final int base; private String last; private BlockState state; private final LongOpenHashSet be = new LongOpenHashSet(); private final Map<Long, CompoundTag> data = new HashMap<>();
        Writer(ChunkAccess c, LevelChunkSection[] sec) { super(c.getPos().getMinBlockX(), c.getPos().getMinBlockZ(), c.getPos().getMaxBlockX(), c.getPos().getMaxBlockZ(), Math.max(Mega.MIN_Y, c.getMinBuildHeight()), Math.min(Mega.MAX_Y, c.getMaxBuildHeight())); chunk = c; this.sec = sec; base = c.getMinBuildHeight(); }
        @Override protected void put(int x, int y, int z, String s) {
            BlockState st = s == last ? state : ForgeOut.state(s); last = s; state = st; sec[(y - base) >> 4].setBlockState(x & 15, y & 15, z & 15, st, false);
            if (st.hasBlockEntity()) be.add(BlockPos.asLong(x, y, z));
        }
        @Override public int ground(int x, int z) { return Mega.G; }
        @Override public void clearAbove(int x, int z, int y, boolean all) {}
        @Override protected void loot(int x, int y, int z, String table) { CompoundTag t = new CompoundTag(); t.putString("id", "minecraft:chest"); t.putString("LootTable", AmanCity.MOD_ID + ":chests/" + table); t.putLong("LootTableSeed", com.henima.amancity.core.Rand.hash(x, y, z) | 1L); data.put(BlockPos.asLong(x, y, z), t); }
        @Override protected void text(int x, int y, int z, String[] lines) { CompoundTag t = CityLife.signTag(lines); t.putString("id", "minecraft:sign"); data.put(BlockPos.asLong(x, y, z), t); }
        @Override protected void spawn(int x, int y, int z, String role) {
            if (!(chunk instanceof ProtoChunk p) || role.startsWith("mob:")) return; Role r = Role.of(role); long h = com.henima.amancity.core.Rand.hash(x, y, z, 3); CompoundTag t = new CompoundTag(); t.putString("id", AmanCity.MOD_ID + ":citizen");
            ListTag pos = new ListTag(); pos.add(DoubleTag.valueOf(x + .5)); pos.add(DoubleTag.valueOf(y)); pos.add(DoubleTag.valueOf(z + .5)); t.put("Pos", pos); ListTag rot = new ListTag(); rot.add(FloatTag.valueOf(Math.floorMod(h, 360L))); rot.add(FloatTag.valueOf(0f)); t.put("Rotation", rot);
            t.putInt("Role", r.ordinal()); t.putInt("Variant", (int) Math.floorMod(h >> 9, (long) r.variants)); t.putInt("HomeX", x); t.putInt("HomeY", y); t.putInt("HomeZ", z); t.putBoolean("PersistenceRequired", true); p.addEntity(t);
        }
        void finish() {
            for (long k : be) {
                int x = BlockPos.getX(k), y = BlockPos.getY(k), z = BlockPos.getZ(k); BlockState st = sec[(y - base) >> 4].getBlockState(x & 15, y & 15, z & 15); if (!st.hasBlockEntity()) continue;
                CompoundTag t = data.get(k); if (t == null || t.getString("id").endsWith("chest") != st.is(Blocks.CHEST)) { t = new CompoundTag(); t.putString("id", "DUMMY"); } t.putInt("x", x); t.putInt("y", y); t.putInt("z", z); chunk.setBlockEntityNbt(t);
            }
        }
    }
    @Override public void buildSurface(WorldGenRegion r, StructureManager sm, RandomState rs, ChunkAccess c) {}
    @Override public void applyCarvers(WorldGenRegion r, long s, RandomState rs, BiomeManager bm, StructureManager sm, ChunkAccess c, GenerationStep.Carving step) {}
    @Override public void applyBiomeDecoration(WorldGenLevel l, ChunkAccess c, StructureManager sm) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return Mega.MAX_Y - Mega.MIN_Y; }
    @Override public int getSeaLevel() { return Mega.SEA; }
    @Override public int getMinY() { return Mega.MIN_Y; }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState rs) { return Mega.G + 1; }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState rs) { int lo = l.getMinBuildHeight(); BlockState[] c = new BlockState[l.getHeight()]; for (int i = 0; i < c.length; i++) c[i] = lo + i <= Mega.G ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(); return new NoiseColumn(lo, c); }
    @Override public void addDebugScreenInfo(List<String> info, RandomState rs, BlockPos p) { info.add("安缦立体城  " + Mega.WARD[mega().ward(p.getX(), p.getZ())] + " · " + Mega.stratum(p.getY())); }
}
