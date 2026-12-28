package com.henima.amancity.forge;

import com.henima.amancity.core.Out;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

/** Writes the generator's blocks into one chunk during world generation. */
public final class ForgeOut extends Out {
    private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();
    private final WorldGenLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    boolean changed;

    ForgeOut(WorldGenLevel level, int chunkX, int chunkZ) {
        super(chunkX * 16, chunkZ * 16, chunkX * 16 + 15, chunkZ * 16 + 15, level.getMinBuildHeight(), level.getMaxBuildHeight());
        this.level = level;
    }

    @Override
    protected void put(int x, int y, int z, String state) {
        level.setBlock(pos.set(x, y, z), state(state), 2);
        changed = true;
    }

    @Override protected void loot(int x, int y, int z, String table) {
        net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(level, level.getRandom(), new BlockPos(x, y, z), new net.minecraft.resources.ResourceLocation(AmanCity.MOD_ID, "chests/" + table));
    }

    @Override protected void text(int x, int y, int z, String[] lines) { CityLife.sign(level.getBlockEntity(new BlockPos(x, y, z)), lines); }
    /** animals of the farms and the zoo; they stay for good */
    static void animal(net.minecraft.world.level.ServerLevelAccessor acc, net.minecraft.server.level.ServerLevel l, int x, int y, int z, String id) {
        net.minecraft.world.entity.EntityType<?> t = net.minecraft.world.entity.EntityType.byString("minecraft:" + id).orElse(null); if (t == null) { UNKNOWN.add("animal " + id); return; } net.minecraft.world.entity.Entity e = t.create(l); if (e == null) return; e.moveTo(x + .5, y, z + .5, acc.getRandom().nextFloat() * 360f, 0f);
        if (e instanceof net.minecraft.world.entity.Mob m) { m.finalizeSpawn(acc, acc.getCurrentDifficultyAt(new BlockPos(x, y, z)), MobSpawnType.STRUCTURE, null, null); m.setPersistenceRequired(); } acc.addFreshEntity(e);
    }
    /** create a citizen NPC during world generation (like village villagers) */
    @Override protected void spawn(int x, int y, int z, String role) {
        if (role.startsWith("mob:")) { animal(level, level.getLevel(), x, y, z, role.substring(4)); return; }
        Citizen c = AmanCity.CITIZEN.get().create(level.getLevel());
        if (c == null) return;
        BlockPos p = new BlockPos(x, y, z);
        c.moveTo(x + 0.5, y, z + 0.5, level.getRandom().nextFloat() * 360f, 0f);
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
        c.setup(Role.of(role), p, level.getRandom());
        level.addFreshEntity(c);
    }

    /** unknown block ids met so far (for the self test) */
    public static final java.util.Set<String> UNKNOWN = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** the same for the blocks of installed optional mods (Yuushya, Mekanism), which have fallbacks */
    static final java.util.Set<String> YUUSHYA = new java.util.concurrent.ConcurrentSkipListSet<>();

    /** "id[props]|fallback[props]" -> BlockState; unknown properties are ignored, unknown blocks fall back. */
    public static BlockState state(String s) {
        BlockState st = STATES.get(s);
        if (st == null) { st = parse(s); STATES.put(s, st); }
        return st;
    }
    private static boolean optional(ResourceLocation rl) { return !rl.getNamespace().equals("amancity") && !rl.getNamespace().equals("minecraft") && net.minecraftforge.fml.ModList.get().isLoaded(rl.getNamespace()); }
    private static BlockState parse(String s) {
        if (s.startsWith("?")) { int q = s.indexOf('?', 1); return parse(s.substring(q + 1).split("\\|")[net.minecraftforge.fml.ModList.get().isLoaded(s.substring(1, q)) ? 0 : 1]); }      // "?mod?with it|without it"
        for (String alt : s.split("\\|")) {
            int b = alt.indexOf('[');
            String id = b < 0 ? alt : alt.substring(0, b);
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null || !ForgeRegistries.BLOCKS.containsKey(rl)) { if (rl != null && optional(rl)) YUUSHYA.add(id); continue; }
            Block block = ForgeRegistries.BLOCKS.getValue(rl);
            BlockState st = block.defaultBlockState();
            if (b >= 0) for (String kv : alt.substring(b + 1, alt.length() - 1).split(",")) {
                String[] p = kv.split("=");
                if (p.length != 2) continue;
                Property<?> prop = block.getStateDefinition().getProperty(p[0]);
                if (prop != null && prop.getValue(p[1]).isPresent()) st = with(st, prop, p[1]);
                else if (rl.getNamespace().equals("minecraft")) UNKNOWN.add("bad property " + alt);
                else if (optional(rl)) YUUSHYA.add(id + "[" + kv + "]");
            }
            return st;
        }
        UNKNOWN.add(s);
        return Blocks.STONE.defaultBlockState();
    }
    private static <T extends Comparable<T>> BlockState with(BlockState st, Property<T> prop, String v) {
        return prop.getValue(v).map(val -> st.setValue(prop, val)).orElse(st);
    }

    private static boolean soft(BlockState s) {
        return s.isAir() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.canBeReplaced()
                || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.BAMBOO)
                || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.SNOW) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.BEE_NEST);
    }
    private int scanTop(int x, int z) {
        int h = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
        return Math.min(maxY - 1, h + 32);
    }
    @Override
    public int ground(int x, int z) {
        for (int y = scanTop(x, z); y > minY; y--) if (!soft(level.getBlockState(pos.set(x, y, z)))) return y;
        return minY;
    }
    @Override
    public void clearAbove(int x, int z, int y, boolean all) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int yy = scanTop(x, z); yy > y; yy--) {
            BlockState s = level.getBlockState(pos.set(x, yy, z));
            if (s.isAir()) continue;
            if (all || (soft(s) && s.getFluidState().isEmpty())) { level.setBlock(pos, air, 2); changed = true; }
        }
    }
}
