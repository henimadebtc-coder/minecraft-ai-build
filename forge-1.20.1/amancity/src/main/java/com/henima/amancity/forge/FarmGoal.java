package com.henima.amancity.forge;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Farmers walk to ripe crops near home, harvest them and replant. */
final class FarmGoal extends Goal {
    private final Citizen c;
    private BlockPos target;
    private int cooldown, ticks;
    FarmGoal(Citizen c) { this.c = c; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
    @Override public boolean canUse() {
        if (--cooldown > 0) return false;
        cooldown = 80 + c.getRandom().nextInt(80);
        Level level = c.level();
        BlockPos base = c.blockPosition();
        for (int i = 0; i < 40; i++) {
            BlockPos p = base.offset(c.getRandom().nextInt(17) - 8, c.getRandom().nextInt(3) - 1, c.getRandom().nextInt(17) - 8);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s) && c.isWithinRestriction(p)) { target = p; return true; }
        }
        return false;
    }
    @Override public void start() { ticks = 0; c.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.6); }
    @Override public boolean canContinueToUse() { return target != null && ticks < 200; }
    @Override public void tick() {
        ticks++;
        c.getLookControl().setLookAt(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        if (c.distanceToSqr(target.getX() + 0.5, target.getY(), target.getZ() + 0.5) < 4.5) {
            BlockState s = c.level().getBlockState(target);
            if (s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s)) {
                c.swing(c.getUsedItemHand());
                c.level().setBlock(target, crop.getStateForAge(0), 3);
                CityLife.harvest(c, 1);
            }
            target = null;
        }
    }
    @Override public void stop() { target = null; c.getNavigation().stop(); }
}
