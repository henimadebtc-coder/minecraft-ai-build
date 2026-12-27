package com.henima.amancity.forge;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.eventbus.api.EventPriority;

/** The only class that touches TaCZ (it calls its API; no code or assets are copied). Loaded by Guns.init when TaCZ is installed. */
final class TaczGuns implements Guns.Link {
    private static final int SPARE = 600;           // virtual spare rounds in the gun itself, so an NPC needs no inventory to reload

    TaczGuns() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, EntityHurtByGunEvent.Pre.class, TaczGuns::onHurt);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, AmmoHitBlockEvent.class, TaczGuns::onHitBlock);
    }

    /** guards never hurt players, townspeople, pets, golems, item frames ... */
    private static void onHurt(EntityHurtByGunEvent.Pre e) {
        if (e.getAttacker() instanceof Citizen c && !Guns.mayHurt(c, e.getHurtEntity())) e.setCanceled(true);
    }
    /** TaCZ bullets shatter glass; a guard's bullet just stops there, or every fight would cost the city its windows */
    private static void onHitBlock(AmmoHitBlockEvent e) {
        Projectile bullet = e.getAmmo();
        Entity owner = bullet.getOwner();
        BlockState s = e.getState();
        if (!(owner instanceof Citizen) || !(s.is(Tags.Blocks.GLASS) || s.is(Tags.Blocks.GLASS_PANES) || s.getSoundType() == SoundType.GLASS)) return;
        e.setCanceled(true);
        bullet.discard();
    }

    @Override public ItemStack make(Guns.Gun gun) {
        ResourceLocation id = new ResourceLocation(gun.id());
        GunData d = TimelessAPI.getCommonGunIndex(id).map(i -> i.getGunData()).orElse(null);
        if (d == null) return ItemStack.EMPTY;
        FireMode mode = d.getFireModeSet().contains(FireMode.AUTO) ? FireMode.AUTO : d.getFireModeSet().contains(FireMode.SEMI) ? FireMode.SEMI : d.getFireModeSet().get(0);
        ItemStack s = GunItemBuilder.create().setId(id).setAmmoCount(d.getAmmoAmount()).setAmmoInBarrel(d.getBolt() != Bolt.OPEN_BOLT).setFireMode(mode).build();
        if (s.getItem() instanceof IGun g) stock(g, s);
        return s;
    }
    private static void stock(IGun g, ItemStack s) {
        g.setMaxDummyAmmoAmount(s, SPARE);
        g.setDummyAmmoAmount(s, SPARE);
    }

    @Override public void draw(Citizen c) {
        IGunOperator op = IGunOperator.fromLivingEntity(c);
        op.initialData();
        op.draw(c::getMainHandItem);
    }
    @Override public void aim(Citizen c, boolean on) { IGunOperator.fromLivingEntity(c).aim(on); }

    @Override public boolean fire(Citizen c, float pitch, float yaw) {
        IGunOperator op = IGunOperator.fromLivingEntity(c);
        ShootResult r = op.shoot(() -> pitch, () -> yaw);
        if (r == ShootResult.SUCCESS) return true;
        if (r == ShootResult.NEED_BOLT) op.bolt();
        else if (r == ShootResult.NO_AMMO) reload(c, op);
        else if (r == ShootResult.IS_SPRINTING) c.setSprinting(false);
        else if (r == ShootResult.NOT_DRAW || r == ShootResult.NOT_GUN) draw(c);
        return false;
    }
    private static void reload(Citizen c, IGunOperator op) {
        ItemStack s = c.getMainHandItem();
        if (!(s.getItem() instanceof IGun g)) return;
        if (!op.getSynReloadState().getStateType().isReloading()) stock(g, s);
        op.reload();
    }
    private static int rounds(ItemStack s) { return s.getItem() instanceof IGun g ? g.getCurrentAmmoCount(s) + (g.hasBulletInBarrel(s) ? 1 : 0) : 0; }

    @Override public void tend(Citizen c) {
        IGunOperator op = IGunOperator.fromLivingEntity(c);
        if (rounds(c.getMainHandItem()) == 0) reload(c, op);
        else op.bolt();                              // does nothing unless it is a bolt-action rifle with an empty chamber
    }
    @Override public void rest(Citizen c) {
        IGunOperator op = IGunOperator.fromLivingEntity(c);
        op.aim(false);
        ItemStack s = c.getMainHandItem();
        if (!(s.getItem() instanceof IGun g)) return;
        int full = TimelessAPI.getCommonGunIndex(g.getGunId(s)).map(i -> i.getGunData().getAmmoAmount()).orElse(0);
        if (rounds(s) * 2 < full) reload(c, op); else tend(c);
    }
}
