package com.henima.amancity.forge;

import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A guard with a gun: walk up until the monster is in range and in sight, stand, aim, fire short bursts, reload.
 *  Backs away from creepers, and holds fire (and steps aside) while somebody friendly is in the way. */
final class GunAttackGoal extends Goal {
    private final Citizen me;
    private int seen, burst, wait, blocked, path;

    GunAttackGoal(Citizen me) { this.me = me; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

    @Override public boolean canUse() {
        LivingEntity t = me.getTarget();
        return t != null && t.isAlive() && me.gun() != null && Guns.link() != null;
    }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() {
        me.setAggressive(true);
        seen = burst = blocked = path = 0;
        wait = 4 + me.getRandom().nextInt(8);        // a moment to react, so a squad does not fire as one
        guarded(l -> { if (me.firstDraw()) l.draw(me); });
    }
    @Override public void stop() {
        me.setAggressive(false);
        me.getNavigation().stop();
        guarded(l -> l.aim(me, false));
    }

    @Override public void tick() {
        LivingEntity t = me.getTarget();
        Guns.Gun gun = me.gun();
        if (t == null || gun == null) return;
        boolean see = me.getSensing().hasLineOfSight(t);
        double d = me.distanceTo(t);
        seen = see ? seen + 1 : 0;
        me.getLookControl().setLookAt(t, 40f, 40f);
        walk(t, d, see, gun);
        boolean ready = see && d <= gun.range();
        guarded(l -> l.aim(me, ready));
        if (wait > 0) wait--;
        if (!ready || wait > 0) { if (me.tickCount % 5 == 0) guarded(l -> l.tend(me)); return; }
        if (seen < 5) return;

        Vec3 eye = me.getEyePosition(), at = aimPoint(t, eye), v = at.subtract(eye);
        float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f, pitch = (float) -(Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG);
        if (me.getNavigation().isDone()) me.lookAt(t, 40f, 40f);
        if (Math.abs(Mth.wrapDegrees(yaw - me.getYHeadRot())) > 20f) return;                  // still turning round
        if (friendInTheWay(eye, at)) { if (++blocked % 8 == 0) stepAside(v); return; }
        blocked = 0;
        if (burst <= 0) burst = gun.burst() + me.getRandom().nextInt(gun.burst() / 2 + 1);
        float p = pitch + (float) me.getRandom().nextGaussian() * gun.spread() * 0.6f, y = yaw + (float) me.getRandom().nextGaussian() * gun.spread();
        guarded(l -> { if (l.fire(me, p, y) && --burst <= 0) wait = gun.pause() + me.getRandom().nextInt(gun.pause() / 2 + 1); });
    }

    private void walk(LivingEntity t, double d, boolean see, Guns.Gun gun) {
        if (--path > 0) return;
        path = 8;
        if (see && d < (t instanceof Creeper ? 8 : 3)) {
            Vec3 away = DefaultRandomPos.getPosAway(me, 9, 4, t.position());
            if (away != null && me.getNavigation().moveTo(away.x, away.y, away.z, 0.95)) path = 16;
        } else if (!see || d > gun.range() * 0.9) me.getNavigation().moveTo(t, 0.85);
        else if (seen > 6) me.getNavigation().stop();
    }
    private void stepAside(Vec3 v) {
        Vec3 side = new Vec3(-v.z, 0, v.x).normalize().scale((me.getRandom().nextBoolean() ? 1 : -1) * (1.5 + me.getRandom().nextFloat() * 1.5));
        if (me.getNavigation().moveTo(me.getX() + side.x, me.getY(), me.getZ() + side.z, 0.8)) path = 14;
    }
    /** the chest, or the head when only that shows above a wall */
    private Vec3 aimPoint(LivingEntity t, Vec3 eye) {
        Vec3 lead = new Vec3(t.getX() - t.xo, 0, t.getZ() - t.zo), chest = new Vec3(t.getX(), t.getY(0.6), t.getZ());
        HitResult h = me.level().clip(new ClipContext(eye, chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me));
        return (h.getType() == HitResult.Type.MISS ? chest : t.getEyePosition()).add(lead);
    }
    private boolean friendInTheWay(Vec3 eye, Vec3 at) {
        Vec3 end = at.add(at.subtract(eye).normalize().scale(3));
        for (Entity e : me.level().getEntities(me, new AABB(eye, end).inflate(1), e -> e.isPickable() && !e.isSpectator() && !Guns.mayHurt(me, e)))
            if (e.getBoundingBox().inflate(0.35).clip(eye, end).isPresent()) return true;
        return false;
    }

    private static void guarded(java.util.function.Consumer<Guns.Link> action) {
        Guns.Link l = Guns.link();
        if (l == null) return;
        try { action.accept(l); } catch (LinkageError e) { Guns.broken(e); }
    }
}
