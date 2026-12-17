package com.henima.battlerestore;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** 战区标定仪: right-click two corners; sneak + right-click changes the depth. Also reaches distant blocks. */
public class MarkerItem extends Item {
	private static final double REACH = 160;

	public MarkerItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext c) {
		if (c.getPlayer() instanceof ServerPlayer p && c.getLevel() instanceof ServerLevel s) {
			if (c.isSecondaryUseActive()) Actions.cycleDepth(p);
			else Actions.markCorner(p, s, c.getClickedPos());
		}
		return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer p && level instanceof ServerLevel s) {
			if (p.isSecondaryUseActive()) Actions.cycleDepth(p);
			else if (p.pick(REACH, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) Actions.markCorner(p, s, hit.getBlockPos());
		}
		return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
		for (int i = 1; i <= 3; i++) lines.add(Component.translatable("item.battlerestore.zone_marker.tip" + i).withStyle(ChatFormatting.GRAY));
	}
}
