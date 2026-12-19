package com.henima.battlerestore.mixin;

import com.henima.battlerestore.LeafTint;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Every colour registered for leaves (also by other mods) is wrapped, so the seasons can change it. */
@Mixin(BlockColors.class)
public abstract class BlockColorsMixin {
	@ModifyVariable(method = "register", at = @At("HEAD"), argsOnly = true)
	private BlockColor battlerestore$wrap(BlockColor color, BlockColor same, Block[] blocks) {
		for (Block b : blocks) if (b instanceof LeavesBlock || b == Blocks.VINE) return LeafTint.wrap(color);
		return color;
	}
}
