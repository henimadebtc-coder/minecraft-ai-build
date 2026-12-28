package com.henima.amancity.forge;

import com.henima.amancity.core.Out;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes a building straight into a loaded world (for /amancity build). */
public final class LevelOut extends Out {
    private final ServerLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    int count;
    LevelOut(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
        super(minX, minZ, maxX, maxZ, level.getMinBuildHeight(), level.getMaxBuildHeight());
        this.level = level;
    }
    @Override protected void put(int x, int y, int z, String s) { level.setBlock(pos.set(x, y, z), ForgeOut.state(s), 2); count++; }
    @Override protected void loot(int x, int y, int z, String table) {
        net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(level, level.getRandom(), new BlockPos(x, y, z), new net.minecraft.resources.ResourceLocation(AmanCity.MOD_ID, "chests/" + table));
    }

    @Override protected void text(int x, int y, int z, String[] lines) { CityLife.sign(level.getBlockEntity(new BlockPos(x, y, z)), lines); level.getChunkSource().blockChanged(new BlockPos(x, y, z)); }
    @Override protected void spawn(int x, int y, int z, String role) {
        if (role.startsWith("mob:")) { ForgeOut.animal(level, level, x, y, z, role.substring(4)); return; }
        Citizen c = AmanCity.CITIZEN.get().create(level);
        if (c == null) return;
        BlockPos p = new BlockPos(x, y, z);
        c.moveTo(x + 0.5, y, z + 0.5, level.getRandom().nextFloat() * 360f, 0f);
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.COMMAND, null, null);
        c.setup(Role.of(role), p, level.getRandom());
        level.addFreshEntity(c);
        npcs++;
    }
    int npcs;
    @Override public int ground(int x, int z) { return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1; }
    @Override public void clearAbove(int x, int z, int y, boolean all) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        for (int yy = top; yy > y; yy--) {
            BlockState s = level.getBlockState(pos.set(x, yy, z));
            if (!s.isAir() && (all || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.canBeReplaced())) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
