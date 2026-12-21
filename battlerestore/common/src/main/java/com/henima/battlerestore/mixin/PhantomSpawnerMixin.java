package com.henima.battlerestore.mixin;

import com.henima.battlerestore.SpawnHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** No phantoms over a spawn guard's area, however long the players have not slept. */
@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
	private void battlerestore$guard(ServerLevel level, Entity phantom) {
		if (!SpawnHooks.blockNatural(level, phantom)) level.addFreshEntityWithPassengers(phantom);
	}
}
