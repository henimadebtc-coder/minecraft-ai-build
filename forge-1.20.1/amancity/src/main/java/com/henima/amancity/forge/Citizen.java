package com.henima.amancity.forge;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/** A city dweller: residents, shopkeepers, chefs, office workers, police, soldiers, farmers, monks.
 *  Police and soldiers hunt every monster near their post, with guns when TaCZ is installed (see Guns), otherwise with
 *  sword and bow; everyone else runs from monsters.
 *  Shopkeepers, chefs, farmers and monks trade; volunteers hand out food (CityLife); the others say something when you talk to them. */
public class Citizen extends PathfinderMob implements Merchant, RangedAttackMob {
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    @Nullable private BlockPos home;
    @Nullable private Player tradingPlayer;
    @Nullable private MerchantOffers offers;
    private long lastRestock;
    @Nullable private Guns.Gun gun;         // null = sword, bow or nothing
    private boolean drawn;

    public Citizen(EntityType<? extends Citizen> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) { nav.setCanOpenDoors(true); nav.setCanPassDoors(true); }
        setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 2);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, 0);
        entityData.define(VARIANT, 0);
    }
    public Role role() { return Role.values()[Math.floorMod(entityData.get(ROLE), Role.values().length)]; }
    public int variant() { return entityData.get(VARIANT); }

    /** called once when the NPC is created by the city generator or a command */
    public void setup(Role r, BlockPos home, RandomSource rnd) {
        entityData.set(ROLE, r.ordinal());
        entityData.set(VARIANT, rnd.nextInt(r.variants));
        this.home = home;
        setPersistenceRequired();
        applyRole();
        setHealth(getMaxHealth());
    }

    private void applyRole() {
        Role r = role();
        if (home != null) restrictTo(home, r.radius);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(r == Role.SOLDIER ? 50 : r == Role.POLICE ? 40 : 24);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(r == Role.POLICE ? 7 : r == Role.SOLDIER ? 6 : 2);
        getAttribute(Attributes.ARMOR).setBaseValue(r == Role.SOLDIER ? 10 : r == Role.POLICE ? 6 : 2);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(r.guard ? 0.55 : 0.5);
        setCustomName(Component.literal(r.zh));
        setCustomNameVisible(false);
        equip(Guns.issue(this));
    }
    /** null = the weapon or tool of the job without guns */
    void equip(@Nullable Guns.Armed a) {
        Role r = role();
        gun = a == null ? null : a.gun();
        drawn = false;
        setItemSlot(EquipmentSlot.MAINHAND, a != null ? a.stack() : r == Role.POLICE ? new ItemStack(Items.IRON_SWORD) : r == Role.SOLDIER ? new ItemStack(Items.BOW)
                : r == Role.FARMER ? new ItemStack(Items.IRON_HOE) : ItemStack.EMPTY);
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        rebuildGoals();
    }

    @Nullable Guns.Gun gun() { return gun; }
    /** true the first time this gun is used since the NPC was loaded */
    boolean firstDraw() { boolean first = !drawn; drawn = true; return first; }

    @Override protected void registerGoals() { rebuildGoals(); }

    private void rebuildGoals() {
        if (level() == null || level().isClientSide) return;
        goalSelector.removeAllGoals(g -> true);
        targetSelector.removeAllGoals(g -> true);
        Role r = role();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        if (r == Role.POLICE) {
            goalSelector.addGoal(2, gun != null ? new GunAttackGoal(this) : new MeleeAttackGoal(this, 0.85, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(Citizen.class));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 3, gun != null, false, e -> e instanceof Enemy && (gun != null || !(e instanceof Creeper))));
        } else if (r == Role.SOLDIER) {
            goalSelector.addGoal(2, gun != null ? new GunAttackGoal(this) : new RangedAttackGoal(this, 0.8, 20, 24f));
            targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(Citizen.class));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 3, gun != null, false, e -> e instanceof Enemy));
        } else {
            goalSelector.addGoal(1, new PanicGoal(this, 0.9));
            goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Mob.class, 14f, 0.7, 0.95, e -> e instanceof Enemy));
            if (r == Role.FARMER) goalSelector.addGoal(4, new FarmGoal(this));
        }
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, r.guard ? 0.55 : 0.45));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    /** guards never turn on players, villagers or each other */
    @Override public boolean canAttack(LivingEntity t) {
        if (t instanceof Player || t instanceof Citizen || t instanceof AbstractVillager) return false;
        return super.canAttack(t);
    }

    private boolean asleep; private Boolean crowded;
    /** lives in one of the two great cities, where thousands of people are loaded at once? */
    private boolean crowded() { if (crowded == null) crowded = Megas.is(level()) || Megas.town(level(), getX(), getZ()) != null; return crowded; }
    /** the megacity has people on eight levels; those with no player near them stand still and cost nothing */
    @Override public void tick() {
        if (!level().isClientSide && (tickCount + getId()) % 20 == 0) asleep = crowded() && getTarget() == null && level().getNearestPlayer(this, 72) == null;
        if (asleep && !level().isClientSide && tickCount > 40) return;
        super.tick();
    }
    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (tickCount % 40 == 0 && getHealth() < getMaxHealth() && getTarget() == null) heal(1f);
        if (gun != null && tickCount % 20 == 0) {
            Guns.Link l = Guns.link();
            if (l == null) applyRole();                                      // the link failed: back to sword and bow
            else if (drawn && getTarget() == null) try { l.rest(this); } catch (LinkageError e) { Guns.broken(e); }
        }
        if (tradingPlayer != null && (!tradingPlayer.isAlive() || tradingPlayer.distanceToSqr(this) > 64)) tradingPlayer = null;
        if (tradingPlayer != null) { getNavigation().stop(); getLookControl().setLookAt(tradingPlayer, 30f, 30f); }
        // people go home after dark and stay in; the guards keep walking their beat
        if (home != null && !role().guard && tickCount % 40 == 5) restrictTo(home, level().isNight() ? 4 : role().radius);
        long day = level().getDayTime() / 24000L;
        if (offers != null && day != lastRestock) { lastRestock = day; for (MerchantOffer o : offers) o.resetUses(); }
    }

    @Override public void performRangedAttack(LivingEntity target, float power) {
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power);
        double dx = target.getX() - getX(), dy = target.getY(0.3333) - arrow.getY(), dz = target.getZ() - getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + d * 0.2, dz, 1.6f, 2f);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(4.0);
        playSound(SoundEvents.SKELETON_SHOOT, 1f, 1f / (getRandom().nextFloat() * 0.4f + 0.8f));
        level().addFreshEntity(arrow);
    }

    private static final String[][] LINES = {
            {"今天天气不错。", "这条街晚上也很安全。", "听说城东新开了一家店。", "你是新来的吗？欢迎！"},
            {}, {}, {"加班中……", "下午还有个会。", "地铁又晚点了。", "坐电梯：按门边的按钮，进去选楼层。"},
            {"城市治安良好，有事找我。", "夜里请注意安全，怪物交给我们。", "需要帮忙吗？"},
            {"阵地稳固。", "城墙上一切正常。", "我们负责城市的安全。"}, {}, {}, {},
            {"水下那片蓝光，是燃料照出来的，隔着这么深的水很安全。", "冷却塔冒的是水蒸气，不是烟。", "参观请走铁桥，不要翻栏杆。", "反应堆里没有装燃料。想发电，要自己接管道、加核燃料。", "汽轮机厂房尽头那台是真的能转的。"},
            {"矿石从这头进去，锭子从那头出来。", "食堂在仓库旁边，免费的。", "戴好安全帽！", "今天这批锇矿成色不错。"},
            {"环形隧道绕一圈差不多四百五十步。", "移相器在正中间，周围那些橙色的是磁线圈。", "钋丸加上巨量的电，就能出反物质。", "18 号机库？那里只有气象气球。"}, {}};

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        Role r = role();
        if (r == Role.CONDUCTOR) { if (player instanceof net.minecraft.server.level.ServerPlayer sp) Megas.ask(this, sp); return InteractionResult.CONSUME; }
        if (r == Role.VOLUNTEER) { if (player instanceof net.minecraft.server.level.ServerPlayer sp) CityLife.serve(this, sp); return InteractionResult.CONSUME; }
        if (r.trades && tradingPlayer == null && !getOffers().isEmpty()) {
            setTradingPlayer(player);
            openTradingScreen(player, Component.literal(r.zh), 1);
            return InteractionResult.CONSUME;
        }
        if (!r.guard && level().isNight() && getRandom().nextInt(3) > 0) { player.sendSystemMessage(Component.literal("<" + r.zh + "> 这么晚了，早点休息吧。")); return InteractionResult.CONSUME; }
        String[] ls = LINES[r.ordinal()];
        if (ls.length > 0) player.sendSystemMessage(Component.literal("<" + r.zh + "> " + ls[getRandom().nextInt(ls.length)]));
        return InteractionResult.CONSUME;
    }

    // ---- Merchant
    @Override public void setTradingPlayer(@Nullable Player p) { tradingPlayer = p; }
    @Nullable @Override public Player getTradingPlayer() { return tradingPlayer; }
    @Override public MerchantOffers getOffers() { if (offers == null) offers = Trades.make(role(), getRandom()); return offers; }
    @Override public void overrideOffers(MerchantOffers o) { offers = o; }
    @Override public void notifyTrade(MerchantOffer o) { o.increaseUses(); playSound(SoundEvents.VILLAGER_YES, 0.6f, 1.2f); }
    @Override public void notifyTradeUpdated(ItemStack s) {}
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) {}
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.VILLAGER_YES; }
    @Override public boolean isClientSide() { return level().isClientSide; }

    // ---- sounds, persistence
    @Override protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.PLAYER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Role", entityData.get(ROLE));
        t.putInt("Variant", entityData.get(VARIANT));
        if (home != null) { t.putInt("HomeX", home.getX()); t.putInt("HomeY", home.getY()); t.putInt("HomeZ", home.getZ()); }
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(ROLE, t.getInt("Role"));
        entityData.set(VARIANT, t.getInt("Variant"));
        if (t.contains("HomeX")) home = new BlockPos(t.getInt("HomeX"), t.getInt("HomeY"), t.getInt("HomeZ"));
        applyRole();
    }
}
