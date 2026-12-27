package com.henima.amancity.forge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The lift's floor buttons: server -> client "show the panel of car id", client -> server "floor n, please". */
public final class Net {
    private Net() {}
    private static final String V = "1";
    static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(new ResourceLocation(AmanCity.MOD_ID, "main"), () -> V, V::equals, V::equals);
    public static final int CLOSE = -1;
    record Panel(int car) {}
    record Choose(int car, int floor) {}
    static void init() {
        CH.messageBuilder(Panel.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> b.writeVarInt(m.car)).decoder(b -> new Panel(b.readVarInt()))
                .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.henima.amancity.forge.client.LiftScreen.open(m.car))).add();
        CH.messageBuilder(Choose.class, 1, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> { b.writeVarInt(m.car); b.writeVarInt(m.floor); }).decoder(b -> new Choose(b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, c) -> { ServerPlayer p = c.get().getSender(); if (p == null) return; Entity e = p.level().getEntity(m.car); if (e instanceof LiftCar l && l.holds(p)) { if (m.floor == CLOSE) l.hurry(); else l.request(m.floor); } }).add();
    }
    static void openPanel(ServerPlayer p, int car) { CH.send(PacketDistributor.PLAYER.with(() -> p), new Panel(car)); }
    public static void choose(int car, int floor) { CH.sendToServer(new Choose(car, floor)); }
}
