package com.henima.amancity.forge;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

/** The lift: elevator blocks stacked in the same column. Jump on one to go to the next one above, sneak to go down. */
final class Elevator {
    private Elevator() {}
    static final int REACH = 72;
    private static final Map<UUID, Boolean> SNEAKING = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    static boolean isLift(Level l, BlockPos p) { return l.getBlockState(p).is(AmanCity.ELEVATOR.get()); }
    /** the lift block under this player's feet, or null */
    private static BlockPos under(ServerPlayer p) {
        BlockPos b = BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
        if (isLift(p.level(), b)) return b;
        b = b.below();                                        // already half a block up in a jump
        return isLift(p.level(), b) && p.getY() - b.getY() < 2.1 ? b : null;
    }
    /** next stop in the direction, or null; a stop needs two blocks of free space above it */
    static BlockPos next(Level l, BlockPos from, int dir) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int i = 0; i < REACH; i++) {
            m.move(0, dir, 0);
            if (l.isOutsideBuildHeight(m)) return null;
            if (isLift(l, m)) return free(l, m.above()) && free(l, m.above(2)) ? m.immutable() : null;
        }
        return null;
    }
    private static boolean free(Level l, BlockPos p) { BlockState s = l.getBlockState(p); return s.getCollisionShape(l, p).isEmpty(); }

    private static void ride(ServerPlayer p, int dir) {
        long now = p.level().getGameTime(); Long last = LAST.get(p.getUUID());
        if (last != null && now - last < 5 && now >= last) return;
        BlockPos at = under(p); if (at == null) return;
        BlockPos to = next(p.level(), at, dir); if (to == null) return;
        LAST.put(p.getUUID(), now);
        p.teleportTo(to.getX() + 0.5, to.getY() + 1, to.getZ() + 0.5);
        p.fallDistance = 0;
        p.level().playSound(null, to.above(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.5f, dir > 0 ? 1.4f : 1.0f);
        hint(p, to);
    }
    /** "3 / 38" above the hotbar */
    private static void hint(ServerPlayer p, BlockPos at) {
        int below = 0, above = 0;
        for (BlockPos b = next(p.level(), at, -1); b != null && below < 99; b = next(p.level(), b, -1)) below++;
        for (BlockPos b = next(p.level(), at, 1); b != null && above < 99; b = next(p.level(), b, 1)) above++;
        p.displayClientMessage(Component.translatable("amancity.elevator.hint", below + 1, below + above + 1), true);
    }
    static void onJump(LivingEvent.LivingJumpEvent e) { if (e.getEntity() instanceof ServerPlayer p) ride(p, 1); }
    static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        boolean s = p.isShiftKeyDown(); Boolean was = SNEAKING.put(p.getUUID(), s);
        if (s && !Boolean.TRUE.equals(was) && p.onGround()) ride(p, -1);
        else if (p.tickCount % 20 == 0 && p.onGround()) { BlockPos at = under(p); if (at != null) hint(p, at); }
    }
}
