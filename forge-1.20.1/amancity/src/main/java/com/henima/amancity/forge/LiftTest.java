package com.henima.amancity.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Takes a real lift of the generated city: call it, load a citizen, ride to the top, stop on the way down for a second call. */
final class LiftTest {
    private final ServerLevel l; private final BlockPos base; private final int[] fl; private final Direction f; private LiftCar car; private Citizen rider; private int step, t, since; private double last = -999;
    private LiftTest(ServerLevel l, BlockPos base, int[] fl) { this.l = l; this.base = base; this.fl = fl; f = l.getBlockState(base).getValue(LiftBlocks.FACING); }
    static LiftTest at(ServerLevel l, BlockPos panel) {
        BlockPos b = LiftBlocks.Call.base(l.getBlockState(panel), panel); if (LiftCar.baseOf(l, b) == null) { SelfTest.fail("no shaft behind the button at " + panel); return null; }
        if (!b.equals(LiftCar.baseOf(l, b))) { SelfTest.fail("shaft geometry at " + panel + ": " + b + " / " + LiftCar.baseOf(l, b)); return null; }
        int[] fl = LiftCar.scan(l, b); return fl.length < 4 ? null : new LiftTest(l, b, fl);
    }
    private boolean open(int i) { BlockState s = l.getBlockState(base.atY(fl[i]).relative(f)); return s.getBlock() instanceof LiftBlocks.Door && s.getValue(LiftBlocks.OPEN); }
    private void next() { SelfTest.log("lift step " + step + " after " + (t - since) + " ticks, car at " + String.format("%.2f", car.getY())); step++; since = t; }
    boolean tick() {
        t++; int top = fl.length - 1;
        if (t == 1) { SelfTest.log("lift at " + base + " with " + fl.length + " floors"); car = LiftCar.call(l, base, fl[0]); if (car == null) { SelfTest.fail("lift does not come"); return true; } return false; }
        if (t - since > 900 + (fl[top] - fl[0]) / 3 || !car.isAlive()) { SelfTest.fail("lift stuck in step " + step + ", car at " + car.getY()); if (rider != null) rider.discard(); return true; }
        for (int i = 0; i < fl.length; i++) if (open(i) && !car.openAt(fl[i])) { SelfTest.fail("door " + i + " open without the car"); return true; }
        switch (step) {
            case 0: if (open(0)) { LevelOut o = new LevelOut(l, base.getX() - 3, base.getZ() - 3, base.getX() + 3, base.getZ() + 3); rider = AmanCity.CITIZEN.get().create(l); rider.setup(Role.WORKER, base, l.getRandom()); rider.setNoAi(true); rider.moveTo(car.getX(), fl[0], car.getZ()); l.addFreshEntity(rider); car.request(top); next(); } break;
            case 1: if (car.isMoving() && Math.abs(rider.getY() - car.getY()) > 1.2) { SelfTest.fail("the rider was left behind at " + rider.getY() + ", car " + car.getY()); return true; }
                if (open(top)) { SelfTest.log("rider arrived at " + rider.getY() + ", top floor is " + fl[top]); if (Math.abs(rider.getY() - fl[top]) > .2) SelfTest.fail("rider not at the top"); car.request(0); LiftCar.call(l, base, fl[1]); next(); } break;
            case 2: if (open(0)) { SelfTest.fail("did not stop on the way"); return true; } if (open(1)) next(); break;
            case 3: if (open(0)) next(); break;
            case 4: rider.discard(); if (!open(0)) { next(); return true; } break;
            default:
        }
        return false;
    }
}
