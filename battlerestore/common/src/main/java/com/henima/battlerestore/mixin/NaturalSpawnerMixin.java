package com.henima.battlerestore.mixin;

import com.henima.battlerestore.SpawnHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mobs that would appear by themselves inside a spawn guard's area find no place to stand. Same source for both versions. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
	@Inject(method = "isValidSpawnPostitionForType", at = @At("HEAD"), cancellable = true)
	private static void battlerestore$guard(ServerLevel level, MobCategory category, StructureManager structures, ChunkGenerator generator, MobSpawnSettings.SpawnerData data,
			BlockPos.MutableBlockPos pos, double distance, CallbackInfoReturnable<Boolean> cir) {
		if (SpawnHooks.blockNatural(level, category, pos.getX(), pos.getZ())) cir.setReturnValue(false);
	}
}
