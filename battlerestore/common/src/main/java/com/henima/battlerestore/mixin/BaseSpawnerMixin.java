package com.henima.battlerestore.mixin;

import com.henima.battlerestore.SpawnHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Monster spawners inside a spawn guard's area stand still. */
@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerMixin {
	@Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
	private void battlerestore$guard(ServerLevel level, BlockPos pos, CallbackInfo ci) {
		if (SpawnHooks.blockSpawner(level, pos)) ci.cancel();
	}
}
