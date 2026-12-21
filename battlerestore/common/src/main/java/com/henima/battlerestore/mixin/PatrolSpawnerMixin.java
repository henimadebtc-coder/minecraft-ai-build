package com.henima.battlerestore.mixin;

import com.henima.battlerestore.SpawnHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No pillager patrols inside a spawn guard's area. */
@Mixin(PatrolSpawner.class)
public abstract class PatrolSpawnerMixin {
	@Inject(method = "spawnPatrolMember", at = @At("HEAD"), cancellable = true)
	private void battlerestore$guard(ServerLevel level, BlockPos pos, RandomSource random, boolean leader, CallbackInfoReturnable<Boolean> cir) {
		if (SpawnHooks.blockNatural(level, MobCategory.MONSTER, pos.getX(), pos.getZ())) cir.setReturnValue(false);
	}
}
