package com.henima.amancity.forge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** The car of a lift. It exists only while it is used: the first call puts it a few floors away in the shaft, and it goes
 *  when the chunk unloads. It speeds up and slows down smoothly, stops at every floor that was asked for on its way, opens
 *  the landing doors only where it stands, and carries the players inside as standing passengers, so nobody can fall through
 *  or be left behind when the server lags. */
public class LiftCar extends Entity {
    static final double PLATE = 0.0625;
    /** ordinary lifts do 18 m/s; the express lifts of the megacity, whose floors are hundreds of blocks apart, 80 */
    private double vmax() { return express() ? 4 : 0.9; }
    private double acc() { return express() ? 0.055 : 0.03; }
    private boolean express() { return floors.length > 1 && floors[floors.length - 1] - floors[0] > 700; }
    private static final EntityDataAccessor<Integer> FLOOR = SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.INT), COUNT = SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.INT),
            GROUND = SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.INT), TARGET = SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.INT), FACE = SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.BOOLEAN);
    @Nullable private BlockPos base;                         // front-left column of the shaft, seen from the landing
    private int[] floors = {};                                // height at which people stand, per floor
    private final TreeSet<Integer> calls = new TreeSet<>();
    private final Set<UUID> prompted = new HashSet<>();
    private final Map<Integer, Vec3> places = new HashMap<>();
    private boolean moving; private double speed; private int dir = 1, target, timer, delay;
    private int lerpSteps; private double lx, ly, lz;
    public float door, doorO;

    public LiftCar(EntityType<? extends LiftCar> type, Level level) { super(type, level); noPhysics = true; blocksBuilding = false; }
    @Override protected void defineSynchedData() { entityData.define(FLOOR, 0); entityData.define(COUNT, 0); entityData.define(GROUND, 0); entityData.define(TARGET, -1); entityData.define(FACE, 2); entityData.define(OPEN, false); }
    public Direction facing() { return Direction.from2DDataValue(entityData.get(FACE)); }
    public int floor() { return entityData.get(FLOOR); }
    public int count() { return entityData.get(COUNT); }
    /** 1, 2, 3 ... from the entrance floor up, B1, B2 ... below it */
    public String label(int i) { if (express() && i >= 0 && i < floors.length && Megas.is(level())) { int y = floors[i] - 1; for (int k = 0; k < STRATA.length; k++) if (STRATA[k] == y) return com.henima.amancity.core.Mega.stratum(y) + "  " + y; return "Y " + y; } int g = i - entityData.get(GROUND); return g >= 0 ? String.valueOf(g + 1) : "B" + -g; }
    public boolean isMoving() { return entityData.get(TARGET) >= 0; }

    // ------------------------------------------------------------------ shaft geometry
    static boolean inShaft(Level l, BlockPos p) { return l.getBlockState(p).getBlock() instanceof LiftBlocks.Shaft; }
    private static boolean shaft(Level l, BlockPos p, Direction f) { BlockState s = l.getBlockState(p); return s.getBlock() instanceof LiftBlocks.Shaft && s.getValue(LiftBlocks.FACING) == f; }
    /** front-left column of the shaft this block belongs to */
    @Nullable static BlockPos baseOf(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p); if (!(s.getBlock() instanceof LiftBlocks.Shaft)) return null;
        Direction f = s.getValue(LiftBlocks.FACING); if (s.getValue(LiftBlocks.RAIL)) p = p.relative(f);
        BlockPos q = p.relative(f.getClockWise()); return shaft(l, q, f) ? q : p;
    }
    /** standing heights of all landings, bottom to top */
    static int[] scan(Level l, BlockPos base) {
        BlockState s = l.getBlockState(base); if (!(s.getBlock() instanceof LiftBlocks.Shaft)) return new int[0];
        Direction f = s.getValue(LiftBlocks.FACING); int lo = base.getY(), hi = lo; List<Integer> r = new ArrayList<>();
        while (shaft(l, base.atY(lo - 1), f)) lo--; while (shaft(l, base.atY(hi + 1), f)) hi++;
        for (int y = lo; y <= hi; y++) { BlockState d = l.getBlockState(base.atY(y).relative(f)); if (d.getBlock() instanceof LiftBlocks.Door && d.getValue(LiftBlocks.HALF) == DoubleBlockHalf.LOWER) r.add(y); }
        return r.stream().mapToInt(i -> i).toArray();
    }
    private static Vec3 centre(BlockPos base, Direction f) { Direction r = f.getCounterClockWise(); return new Vec3(base.getX() + .5 + (r.getStepX() - f.getStepX()) * .5, 0, base.getZ() + .5 + (r.getStepZ() - f.getStepZ()) * .5); }
    @Nullable static LiftCar find(Level l, BlockPos base) {
        BlockState s = l.getBlockState(base); if (!(s.getBlock() instanceof LiftBlocks.Shaft)) return null;
        Vec3 c = centre(base, s.getValue(LiftBlocks.FACING)); List<LiftCar> all = l.getEntitiesOfClass(LiftCar.class, new AABB(c.x - .4, l.getMinBuildHeight(), c.z - .4, c.x + .4, l.getMaxBuildHeight(), c.z + .4), LiftCar::isAlive);
        for (LiftCar car : all) if (car.floors.length > 0 && base.getY() >= car.floors[0] - 1 && base.getY() <= car.floors[car.floors.length - 1] + 3) return car;
        return null;
    }
    /** somebody pressed the button at the landing with standing height y */
    @Nullable static LiftCar call(Level l, BlockPos base, int y) {
        int[] fl = scan(l, base); int at = index(fl, y); if (at < 0) return null;
        LiftCar car = find(l, base);
        if (car == null) {
            car = AmanCity.LIFT_CAR.get().create(l); if (car == null) return null;
            Direction f = l.getBlockState(base).getValue(LiftBlocks.FACING); Vec3 c = centre(base, f); int from = at > 0 ? Math.max(0, at - 2) : Math.min(fl.length - 1, 2);
            car.base = base; car.entityData.set(FACE, f.get2DDataValue()); car.entityData.set(FLOOR, from); car.setPos(c.x, fl[from] - PLATE, c.z); car.rescan();
            if (Math.abs(fl[at] - fl[from]) > 60) { car.dir = fl[from] < fl[at] ? 1 : -1; car.setPos(c.x, fl[at] - car.dir * 50 - PLATE, c.z); car.moving = true; car.target = at; car.calls.add(at); car.entityData.set(TARGET, at); }      // a long way off: it is already coming
            l.addFreshEntity(car);
        }
        car.request(at); return car;
    }
    private static int index(int[] a, int y) { for (int i = 0; i < a.length; i++) if (a[i] == y) return i; return -1; }
    private boolean rescan() {
        if (base == null) return false; int[] f = scan(level(), base); if (f.length == 0) return false;
        if (!java.util.Arrays.equals(f, floors)) {
            floors = f; calls.removeIf(i -> i >= f.length); target = Math.min(target, f.length - 1); entityData.set(COUNT, f.length); entityData.set(FLOOR, nearest(getY() + PLATE)); int g = 0;
            for (int i = 0; i < f.length; i++) { BlockState s = level().getBlockState(LiftBlocks.Call.at(base, facing(), f[i])); if (s.getBlock() instanceof LiftBlocks.Call && s.getValue(LiftBlocks.GROUND)) g = i; }
            entityData.set(GROUND, g);
        }
        return true;
    }
    private int nearest(double y) { int b = 0; for (int i = 0; i < floors.length; i++) if (Math.abs(floors[i] - y) < Math.abs(floors[b] - y)) b = i; return b; }

    // ------------------------------------------------------------------ passengers
    private AABB cabin() { return new AABB(getX() - .95, getY() - .1, getZ() - .95, getX() + .95, getY() + 2.45, getZ() + .95); }
    boolean holds(Entity e) { return e.getVehicle() == this || cabin().contains(e.getX(), e.getY() + .2, e.getZ()); }
    boolean openAt(int y) { return !moving && entityData.get(OPEN) && floors.length > floor() && floors[floor()] == y; }
    private List<Player> inside() { return level().getEntitiesOfClass(Player.class, cabin(), p -> !p.isSpectator() && holds(p)); }
    private static final int[] STRATA = {com.henima.amancity.core.Mega.ROOT, com.henima.amancity.core.Mega.FARMS, com.henima.amancity.core.Mega.WORKS, com.henima.amancity.core.Mega.UNDER, com.henima.amancity.core.Mega.G, com.henima.amancity.core.Mega.SKY, com.henima.amancity.core.Mega.CLOUD, com.henima.amancity.core.Mega.PORT};
    void panel(Player p) { if (p instanceof ServerPlayer s) { List<String> n = new ArrayList<>(); for (int i = 0; i < floors.length; i++) n.add(label(i)); Net.openPanel(s, getId(), n); } }
    /** ask for a floor, from the landing or from the panel inside */
    public void request(int i) {
        if (i < 0 || i >= floors.length) return;
        if (!moving && i == floor()) { if (!entityData.get(OPEN)) doors(true); timer = Math.max(timer, 70); return; }
        calls.add(i); lamp(i, true); if (entityData.get(OPEN)) timer = Math.min(timer, 14);
    }
    /** close the doors at once */
    public void hurry() { if (entityData.get(OPEN) && !calls.isEmpty()) timer = 0; }
    private void lamp(int i, boolean on) { BlockPos p = LiftBlocks.Call.at(base, facing(), floors[i]); BlockState s = level().getBlockState(p); if (s.getBlock() instanceof LiftBlocks.Call && s.getValue(LiftBlocks.LIT) != on) level().setBlock(p, s.setValue(LiftBlocks.LIT, on), 3); }
    private void doors(boolean open) { entityData.set(OPEN, open); if (floor() < floors.length) LiftBlocks.Door.set(level(), base.atY(floors[floor()]).relative(facing()), facing(), open); if (open) timer = Math.max(timer, 70); else delay = 12; }

    private static Vec3 clamp(double x, double z) { return new Vec3(Math.max(-.6, Math.min(.6, x)), 0, Math.max(-.6, Math.min(.6, z))); }
    @Override protected boolean canAddPassenger(Entity e) { return e instanceof Player; }
    @Override protected void addPassenger(Entity e) { places.put(e.getId(), clamp(e.getX() - getX(), e.getZ() - getZ())); super.addPassenger(e); }
    @Override protected void removePassenger(Entity e) { super.removePassenger(e); places.remove(e.getId()); }
    @Override protected void positionRider(Entity e, Entity.MoveFunction f) { Vec3 o = places.getOrDefault(e.getId(), Vec3.ZERO); f.accept(e, getX() + o.x, getY() + PLATE, getZ() + o.z); }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) { Vec3 o = clamp(e.getX() - getX(), e.getZ() - getZ()); return new Vec3(getX() + o.x, getY() + PLATE, getZ() + o.z); }
    @Override public boolean shouldRiderSit() { return false; }

    // ------------------------------------------------------------------ every tick
    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) { setPos(getX() + (lx - getX()) / lerpSteps, getY() + (ly - getY()) / lerpSteps, getZ() + (lz - getZ()) / lerpSteps); lerpSteps--; }
            doorO = door; door = Math.max(0f, Math.min(1f, door + (entityData.get(OPEN) ? .11f : -.11f))); return;
        }
        if (tickCount % 20 == 1 || floors.length == 0) if (!rescan()) { ejectPassengers(); discard(); return; }
        if (moving) travel(); else wait_();
    }
    private void wait_() {
        List<Player> in = inside(); Direction f = facing();
        if (entityData.get(OPEN)) {
            Set<UUID> now = new HashSet<>(); for (Player p : in) { now.add(p.getUUID()); if (prompted.add(p.getUUID())) panel(p); } prompted.retainAll(now);
            Vec3 d = new Vec3(getX() + f.getStepX() * 1.5, getY(), getZ() + f.getStepZ() * 1.5); double a = f.getAxis() == Direction.Axis.X ? .45 : 1, b = 1.45 - a;
            boolean blocked = !level().getEntitiesOfClass(LivingEntity.class, new AABB(d.x - a, d.y, d.z - b, d.x + a, d.y + 2, d.z + b)).isEmpty();
            if (blocked) timer = Math.max(timer, 12); else if (calls.isEmpty() && !in.isEmpty()) timer = Math.max(timer, 6); else timer--;
            if (timer <= 0) doors(false);
        } else if (delay > 0) delay--; else if (!calls.isEmpty()) depart(in);
    }
    private void depart(List<Player> in) {
        int at = floor(); if (calls.remove(at)) { lamp(at, false); doors(true); return; }
        Integer up = calls.higher(at), down = calls.lower(at); if (up == null || down != null && dir < 0) { dir = -1; target = down; } else { dir = 1; target = up; }
        moving = true; speed = 0; entityData.set(TARGET, target); for (Player p : in) board(p);
        level().playSound(null, getX(), getY() + 1, getZ(), SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, .12f, .7f);
    }
    private void board(Player p) { if (p.isPassenger()) p.stopRiding(); p.startRiding(this, true); show(p); }
    private void show(Player p) { p.displayClientMessage(Component.translatable(dir > 0 ? "amancity.lift.up" : "amancity.lift.down", label(floor()), label(target)), true); }
    private void travel() {
        double y = getY();
        for (int c : calls) { double d = (floors[c] - PLATE - y) * dir; if (d >= speed * speed / (2 * acc()) && d < (floors[target] - PLATE - y) * dir) { target = c; entityData.set(TARGET, c); } }      // somebody on the way
        double d = (floors[target] - PLATE - y) * dir; speed = Math.max(.012, Math.min(vmax(), Math.min(speed + acc(), Math.sqrt(2 * acc() * Math.max(0, d))))); boolean there = speed >= d; double ny = there ? floors[target] - PLATE : y + dir * speed;
        List<Entity> others = level().getEntities(this, cabin(), e -> !(e instanceof LiftCar) && !e.isPassenger() && !e.isSpectator());
        setPos(getX(), ny, getZ());
        for (Entity e : others) if (e instanceof Player p) board(p); else { e.setPos(e.getX(), ny + PLATE, e.getZ()); e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0, 1)); e.resetFallDistance(); }      // mobs and dropped items just stand on the floor
        int n = nearest(ny + PLATE); if (n != floor()) { entityData.set(FLOOR, n); for (Entity e : getPassengers()) if (e instanceof Player p) show(p); }
        if (there) arrive();
    }
    private void arrive() {
        moving = false; speed = 0; entityData.set(FLOOR, target); entityData.set(TARGET, -1); calls.remove(target); lamp(target, false);
        for (Entity e : new ArrayList<>(getPassengers())) { prompted.add(e.getUUID()); e.stopRiding(); if (e instanceof Player p) p.displayClientMessage(Component.translatable("amancity.lift.here", label(target)), true); }
        level().playSound(null, getX(), getY() + 1, getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, .5f, 1.2f); timer = 0; doors(true);
    }

    // ------------------------------------------------------------------ entity plumbing
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) { lx = x; ly = y; lz = z; lerpSteps = 3; }
    @Override public boolean canBeCollidedWith() { return isAlive(); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return isAlive(); }
    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public boolean skipAttackInteraction(Entity e) { return true; }
    @Override public boolean isAttackable() { return false; }
    @Override public InteractionResult interact(Player p, InteractionHand h) { if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (!level().isClientSide && holds(p)) panel(p); return InteractionResult.sidedSuccess(level().isClientSide); }
    @Override public AABB getBoundingBoxForCulling() { return cabin().inflate(.3); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}

    // ------------------------------------------------------------------ events
    /** nobody steps out between two floors */
    static void onMount(EntityMountEvent e) {
        if (e.isDismounting() && !e.getLevel().isClientSide() && e.getEntityBeingMounted() instanceof LiftCar c && c.isAlive() && c.moving && e.getEntityMounting() instanceof Player p && p.isAlive() && p.isShiftKeyDown()) e.setCanceled(true);
    }
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity().getVehicle() instanceof LiftCar) { e.getEntity().setShiftKeyDown(false); e.getEntity().stopRiding(); putOut(e.getEntity()); } }
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { putOut(e.getEntity()); }
    /** from inside a shaft to the nearest landing */
    private static void putOut(Player p) {
        Level l = p.level(); BlockPos b = baseOf(l, p.blockPosition()); if (b == null) return; int[] f = scan(l, b); if (f.length == 0) return;
        int y = f[0]; for (int k : f) if (Math.abs(k - p.getY()) < Math.abs(y - p.getY())) y = k;
        Direction d = l.getBlockState(b).getValue(LiftBlocks.FACING); BlockPos o = b.relative(d, 2); p.teleportTo(o.getX() + .5, y, o.getZ() + .5);
    }
}
